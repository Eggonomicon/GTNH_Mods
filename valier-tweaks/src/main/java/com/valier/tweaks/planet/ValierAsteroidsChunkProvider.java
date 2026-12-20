package com.valier.tweaks.planet;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import com.valier.tweaks.ModBlocks;

/**
 * 2.10.0: the Asteroids with asteroid kinds (asteroidKinds). Galacticraft makes every rock as before (count, sizes,
 * hollows, its ores and dense ice; GregTech's own asteroids come later, in population, untouched). Then each rock's
 * outer face, and only its plain asteroid stone, is given a kind by the 32-block cell it sits in:
 * <ul>
 * <li>plain rubble (common): as it was;</li>
 * <li>frost-shell (common): a crust of dense ice;</li>
 * <li>moss cap (uncommon): lunar moss on its upper faces, ferns and starblooms on that;</li>
 * <li>crystal studs (uncommon): starglass set into its faces;</li>
 * <li>drift-tree (rare): one Silverwood tree on its top;</li>
 * <li>shard halo (rare): a still ring of small starglass shards round it.</li>
 * </ul>
 * In about one large rock per 32 x 32 chunks the Kobolds of Phobos keep a drift-camp on its top: two or three small
 * rooms with a lantern and a rope bridge, and its miners, who trade. Nothing ticks.
 */
public class ValierAsteroidsChunkProvider extends micdoodle8.mods.galacticraft.planets.asteroids.world.gen.ChunkProviderAsteroids {

    public static final int PLAIN = 0, FROST = 1, MOSS = 2, STUDS = 3, TREE = 4, HALO = 5;
    static final String[] KINDS = { "plain rubble", "frost-shell", "moss cap", "crystal studs", "drift-tree", "shard halo" };
    private static final int[] WEIGHTS = { 40, 28, 14, 10, 4, 4 };

    private final World world;
    private final long seed;
    private final Random rand = new Random();

    public ValierAsteroidsChunkProvider(World world, long seed, boolean features) {
        super(world, seed, features);
        this.world = world;
        this.seed = seed;
    }

    /** The kind of the rocks in the 32-block cell holding x, y, z. */
    public int kindAt(int x, int y, int z) {
        long h = seed ^ Math.floorDiv(x, 32) * 0x9E3779B97F4A7C15L ^ Math.floorDiv(y, 32) * 0xD6E8FEB86659FD93L ^ Math.floorDiv(z, 32) * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        int roll = (int) Math.floorMod(h ^ h >>> 31, 100L);
        for (int k = 0; k < WEIGHTS.length; k++) {
            if (roll < WEIGHTS[k]) return k;
            roll -= WEIGHTS[k];
        }
        return PLAIN;
    }

    private static boolean rock(Block b, int m) {
        return b == micdoodle8.mods.galacticraft.planets.asteroids.blocks.AsteroidBlocks.blockBasic && m <= 2;
    }

    @Override
    public Chunk provideChunk(int cx, int cz) {
        Chunk c = super.provideChunk(cx, cz);
        skin(c, cx, cz);
        return c;
    }

    private static Block get(Chunk c, int x, int y, int z) {
        if (y < 0 || y > 255) return Blocks.air;
        ExtendedBlockStorage s = c.getBlockStorageArray()[y >> 4];
        return s == null ? Blocks.air : s.getBlockByExtId(x, y & 15, z);
    }

    /** Gives each rock's exposed plain stone (air beside it inside the chunk) its cell's kind. */
    private void skin(Chunk c, int cx, int cz) {
        Block frost = micdoodle8.mods.galacticraft.planets.asteroids.blocks.AsteroidBlocks.blockDenseIce;
        Random r = new Random(seed ^ cx * 341873128712L ^ cz * 132897987541L);
        for (ExtendedBlockStorage s : c.getBlockStorageArray()) {
            if (s == null || s.isEmpty()) continue;
            int y0 = s.getYLocation();
            for (int ly = 0; ly < 16; ly++) for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                Block b = s.getBlockByExtId(x, ly, z);
                if (!rock(b, s.getExtBlockMetadata(x, ly, z))) continue;
                int y = y0 + ly;
                boolean up = get(c, x, y + 1, z) == Blocks.air, open = up || get(c, x, y - 1, z) == Blocks.air
                    || x > 0 && get(c, x - 1, y, z) == Blocks.air || x < 15 && get(c, x + 1, y, z) == Blocks.air
                    || z > 0 && get(c, x, y, z - 1) == Blocks.air || z < 15 && get(c, x, y, z + 1) == Blocks.air;
                if (!open) continue;
                switch (kindAt((cx << 4) + x, y, (cz << 4) + z)) {
                    case FROST:
                        s.func_150818_a(x, ly, z, frost);
                        s.setExtBlockMetadata(x, ly, z, 0);
                        break;
                    case MOSS:
                        if (!up) break;
                        s.func_150818_a(x, ly, z, ModBlocks.lunarMoss);
                        s.setExtBlockMetadata(x, ly, z, 0);
                        if (y < 254 && r.nextInt(5) == 0) c.func_150807_a(x, y + 1, z, r.nextInt(3) == 0 ? ModBlocks.starbloom : ModBlocks.alienFern, 0);
                        break;
                    case STUDS:
                        if (r.nextInt(6) != 0) break;
                        s.func_150818_a(x, ly, z, ModBlocks.starglass);
                        s.setExtBlockMetadata(x, ly, z, 0);
                        break;
                    default:
                }
            }
        }
    }

    @Override
    public void populate(IChunkProvider provider, int cx, int cz) {
        super.populate(provider, cx, cz);
        rand.setSeed(seed ^ (cx * 0x9E3779B97F4A7C15L + cz * 0xC2B2AE3D27D4EB4FL));
        int x0 = (cx << 4) + 8, z0 = (cz << 4) + 8;
        // the highest plain-stone top in the populate area, for trees, halos and camps
        int bx = 0, by = -1, bz = 0;
        for (int i = 0; i < 24; i++) {
            int x = x0 + rand.nextInt(16), z = z0 + rand.nextInt(16), y = world.getHeightValue(x, z) - 1;
            if (y > by && y > 4 && y < 240) {
                Block b = world.getBlock(x, y, z);
                if (rock(b, world.getBlockMetadata(x, y, z)) || b == ModBlocks.lunarMoss || b == micdoodle8.mods.galacticraft.planets.asteroids.blocks.AsteroidBlocks.blockDenseIce) {
                    bx = x;
                    by = y;
                    bz = z;
                }
            }
        }
        if (VaultDungeon.hollowVaultAt(seed, cx, cz)) { // 2.10.0: the Hollow Vault, in its own small rock
            VaultDungeon.hollowVault(world, x0 + 8, 100 + rand.nextInt(40), z0 + 8, rand);
            return;
        }
        if (by < 0) return;
        int kind = kindAt(bx, by, bz);
        if (camp(cx, cz)) driftCamp(bx, by, bz);
        else if (kind == TREE && rand.nextInt(2) == 0) driftTree(bx, by + 1, bz);
        else if (kind == HALO && rand.nextInt(3) == 0) halo(bx, by, bz);
    }

    /** One chunk per 32 x 32 chunks, by the seed, holds a camp (if it has a rock top). */
    public boolean camp(int cx, int cz) {
        int gx = Math.floorDiv(cx, 32), gz = Math.floorDiv(cz, 32);
        Random r = new Random(seed ^ gx * 0x4B4F424FL ^ gz * 0x4C44L);
        return Math.floorMod(cx, 32) == 4 + r.nextInt(24) && Math.floorMod(cz, 32) == 4 + r.nextInt(24);
    }

    private void set(int x, int y, int z, Block b, int m) {
        if (y > 0 && y < 255) world.setBlock(x, y, z, b, m, 2);
    }

    /** A Silverwood tree whose roots hang down the rock's side into the void. */
    private void driftTree(int x, int y, int z) {
        int h = 4 + rand.nextInt(3);
        for (int i = 0; i < h; i++) set(x, y + i, z, ModBlocks.silverLog, 0);
        for (int ax = -2; ax <= 2; ax++) for (int az = -2; az <= 2; az++) for (int ay = h - 2; ay <= h + 1; ay++) {
            int rr = ay > h ? 1 : 2;
            if (ax * ax + az * az > rr * rr + 1 || !world.isAirBlock(x + ax, y + ay, z + az)) continue;
            set(x + ax, y + ay, z + az, ModBlocks.silverLeaves, 0);
        }
        for (int d = 0; d < 4; d++) { // roots over the edge
            int dx = d == 0 ? 1 : d == 1 ? -1 : 0, dz = d == 2 ? 1 : d == 3 ? -1 : 0;
            for (int k = 1; k < 6; k++) {
                int rx = x + dx * k, rz = z + dz * k;
                if (!world.isAirBlock(rx, y - 1, rz)) continue;
                for (int j = 0, len = 2 + rand.nextInt(4); j < len && world.isAirBlock(rx, y - 1 - j, rz); j++) set(rx, y - 1 - j, rz, ModBlocks.glowVine, 0);
                break;
            }
        }
    }

    /** A still ring of small starglass shards round the rock's top. */
    private void halo(int x, int y, int z) {
        int n = 10 + rand.nextInt(6);
        double rad = 6 + rand.nextDouble() * 3;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            int sx = x + (int) Math.round(Math.cos(a) * rad), sz = z + (int) Math.round(Math.sin(a) * rad), sy = y - 1 + (int) Math.round(Math.sin(a * 2) * 1.5);
            if (world.isAirBlock(sx, sy, sz)) set(sx, sy, sz, ModBlocks.starglass, 0);
        }
    }

    /** A Kobold drift-camp: rooms of Marsglow planks on the rock, a lantern, a rope bridge out, and three miners. */
    private void driftCamp(int x, int y, int z) {
        int rooms = 2 + rand.nextInt(2);
        for (int k = 0; k < rooms; k++) {
            int ox = x - 2 + k * 5, oz = z - 2;
            for (int ax = 0; ax <= 4; ax++) for (int az = 0; az <= 4; az++) {
                boolean wall = ax == 0 || az == 0 || ax == 4 || az == 4;
                set(ox + ax, y + 1, oz + az, PlanetBlocks.marsglowPlanks, 0); // floor
                for (int ay = 2; ay <= 4; ay++) {
                    boolean door = az == 0 && ax == 2 && ay <= 3 || ax == 0 && az == 2 && ay <= 3 && k > 0 || ax == 4 && az == 2 && ay <= 3 && k < rooms - 1;
                    set(ox + ax, y + ay, oz + az, wall && !door ? PlanetBlocks.marsglowPlanks : Blocks.air, 0);
                }
                set(ox + ax, y + 5, oz + az, PlanetBlocks.marsglowLog, 0); // roof
            }
            set(ox + 2, y + 4, oz + 2, Blocks.glowstone, 0); // the lantern
        }
        for (int k = 1; k <= 8; k++) { // a rope bridge out of the first door
            set(x, y + 1, z - 2 - k, PlanetBlocks.marsglowPlanks, 0);
            set(x - 1, y + 2, z - 2 - k, Blocks.fence, 0);
            set(x + 1, y + 2, z - 2 - k, Blocks.fence, 0);
        }
        for (int i = 0; i < 3; i++) {
            EntityKobold k = new EntityKobold(world);
            k.setLocationAndAngles(x + 0.5 + (i % rooms) * 5, y + 2, z + 0.5, rand.nextFloat() * 360F, 0F);
            k.func_110163_bv(); // stays
            world.spawnEntityInWorld(k);
        }
    }

    /** The Drift Wyrm roams among the rocks. */
    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public java.util.List getPossibleCreatures(net.minecraft.entity.EnumCreatureType type, int x, int y, int z) {
        return PlanetBosses.asteroidCreatures(super.getPossibleCreatures(type, x, y, z), type);
    }
}
