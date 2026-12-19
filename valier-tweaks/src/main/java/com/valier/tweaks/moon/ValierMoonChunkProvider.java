package com.valier.tweaks.moon;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

import com.valier.tweaks.ModBlocks;

import micdoodle8.mods.galacticraft.core.blocks.GCBlocks;
import micdoodle8.mods.galacticraft.core.world.gen.ChunkProviderMoon;

/**
 * The Moon's terrain with biomes (2.6.0). Galacticraft's {@code provideChunk} still runs it all, in its order, so its
 * caves, moon dungeons and villages, and its decoration in {@code populate}, are unchanged; only these steps are ours:
 * <ul>
 * <li>{@link #generateTerrain}: moon rock up to a height map blended between the biomes, as the Overworld blends its
 * biomes, with the biome's hills, mountains, rilles, basins and craters (with raised rims). The ground never goes below
 * y {@value #FLOOR}, so moon dungeons (y 25 to about 36) stay buried and whole.</li>
 * <li>{@link #createCraters}: nothing (the craters are in the height map).</li>
 * <li>{@link #replaceBlocksForBiome}: bedrock, then the biome's top block (alien grass, lunar moss, mare soil or moon
 * turf) over three blocks of moon dirt, as Galacticraft's. Everything under that is moon rock, the only rock
 * GregTech's Moon ores replace. Frost Hollows fill their low ground with packed ice up to y {@value #ICE_TOP}, Mare
 * Lakes (and any low ground) with still water up to y {@value #WATER_TOP}; Crystal Grove gets patches of impact glass.</li>
 * </ul>
 * {@link #provideChunk} also writes the chunk's biomes, so clients (whose worlds have no seed) are sent the real ones,
 * and {@link #populate} adds what grows in each biome ({@link MoonFeatures}) after Galacticraft's own decoration.
 */
public class ValierMoonChunkProvider extends ChunkProviderMoon {

    /** The ground never goes below FLOOR; low ground fills with still water up to WATER_TOP (the Moon's one water table, as
     * the Overworld's sea level, so no lake ends in a wall of water), or with packed ice in Frost Hollows. */
    public static final int FLOOR = 44, WATER_TOP = 56, ICE_TOP = WATER_TOP;
    private static final byte TURF = 5, DIRT = 3, ROCK = 4;

    private final World world;
    private final long seed;
    private final ValierMoonChunkManager manager;
    private final MoonNoise rolling, ridge, rilleNoise, rilleDepth, warp, basinNoise, patches;
    private final Random rand = new Random();

    private int hx = Integer.MIN_VALUE, hz = Integer.MIN_VALUE;
    private final int[] height = new int[256];
    private final double[] craterDelta = new double[256];
    private final double[] field = new double[256];
    private BiomeGenBase[] columns = new BiomeGenBase[256], coarse = new BiomeGenBase[81];
    private final double[][] node = new double[5][25];

    public ValierMoonChunkProvider(World world, long seed, boolean features) {
        super(world, seed, features);
        this.world = world;
        this.seed = seed;
        this.manager = world.getWorldChunkManager() instanceof ValierMoonChunkManager
            ? (ValierMoonChunkManager) world.getWorldChunkManager()
            : new ValierMoonChunkManager(world);
        Random r = new Random(seed ^ 0x4D4F4F4E42494F4DL); // "MOONBIOM"
        rolling = new MoonNoise(r.nextLong());
        ridge = new MoonNoise(r.nextLong());
        rilleNoise = new MoonNoise(r.nextLong());
        rilleDepth = new MoonNoise(r.nextLong());
        warp = new MoonNoise(r.nextLong());
        basinNoise = new MoonNoise(r.nextLong());
        patches = new MoonNoise(r.nextLong());
    }

    private static int index(int x, int y, int z) {
        return (x * 16 + z) * 256 + y;
    }

    @Override
    public void generateTerrain(int cx, int cz, Block[] ids, byte[] meta) {
        heights(cx, cz);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int h = height[x * 16 + z];
            for (int y = 0; y <= h; y++) {
                ids[index(x, y, z)] = GCBlocks.blockMoon;
                meta[index(x, y, z)] = ROCK;
            }
        }
    }

    @Override
    public void createCraters(int cx, int cz, Block[] ids, byte[] meta) {}

    @Override
    public void replaceBlocksForBiome(int cx, int cz, Block[] ids, byte[] meta, BiomeGenBase[] biomes) {
        heights(cx, cz);
        rand.setSeed(cx * 341873128712L + cz * 132897987541L ^ seed);
        int x0 = cx << 4, z0 = cz << 4;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int c = x * 16 + z, top = height[c];
            MoonBiome b = columns[z * 16 + x] instanceof MoonBiome ? (MoonBiome) columns[z * 16 + x] : MoonBiomes.meadows;
            Block topBlock = GCBlocks.blockMoon;
            byte topMeta = TURF;
            if (b.surface == MoonBiome.Surface.MARE) {
                topBlock = ModBlocks.mareSoil;
                topMeta = 0;
            } else if (b.surface == MoonBiome.Surface.MOSS) {
                topBlock = ModBlocks.lunarMoss;
                topMeta = 0;
            } else if (b.surface == MoonBiome.Surface.GRASS && (b.life != MoonBiome.Life.PEAKS || top <= 100)) {
                topBlock = ModBlocks.alienGrass; // bare turf on the high peaks
                topMeta = 0;
            }
            if (b.life == MoonBiome.Life.CRYSTAL && (craterDelta[c] < -3 || patches.fbm((x0 + x) / 24.0, (z0 + z) / 24.0, 2) > 0.42)) {
                topBlock = ModBlocks.impactGlass;
                topMeta = 0;
            }
            ids[index(x, top, z)] = topBlock;
            meta[index(x, top, z)] = topMeta;
            for (int y = top - 1; y >= top - 3 && y > 0; y--) meta[index(x, y, z)] = DIRT;
            int bedrock = rand.nextInt(5);
            for (int y = 0; y <= bedrock; y++) {
                ids[index(x, y, z)] = Blocks.bedrock;
                meta[index(x, y, z)] = 0;
            }
            if (b.ice) for (int y = top + 1; y <= ICE_TOP; y++) ids[index(x, y, z)] = Blocks.packed_ice;
            else for (int y = top + 1; y <= WATER_TOP; y++) {
                ids[index(x, y, z)] = Blocks.water;
                meta[index(x, y, z)] = 0;
            }
        }
    }

    @Override
    public Chunk provideChunk(int cx, int cz) {
        Chunk chunk = super.provideChunk(cx, cz);
        // Galacticraft leaves the biomes unset; set them now, so they are saved and sent to clients.
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) chunk.getBiomeGenForWorldCoords(x, z, manager);
        return chunk;
    }

    @Override
    public void populate(IChunkProvider provider, int cx, int cz) {
        super.populate(provider, cx, cz);
        int x0 = (cx << 4) + 8, z0 = (cz << 4) + 8;
        BiomeGenBase g = manager.getBiomeGenAt(x0 + 8, z0 + 8);
        if (!(g instanceof MoonBiome)) return;
        rand.setSeed(seed ^ (cx * 0x9E3779B97F4A7C15L + cz * 0xC2B2AE3D27D4EB4FL));
        switch (((MoonBiome) g).life) {
            case FOREST:
                for (int i = 0, n = 3 + rand.nextInt(4); i < n; i++) tree(x0, z0, false);
                MoonFeatures.plants(world, rand, x0, z0, 10, ModBlocks.alienFern);
                MoonFeatures.plants(world, rand, x0, z0, 2, ModBlocks.starbloom);
                break;
            case GLOWCAP:
                for (int i = 0, n = 1 + rand.nextInt(2); i < n; i++) for (int t = 0; t < 3; t++) {
                    int x = x0 + rand.nextInt(16), z = z0 + rand.nextInt(16);
                    if (MoonFeatures.glowcap(world, rand, x, world.getHeightValue(x, z), z)) break;
                }
                MoonFeatures.plants(world, rand, x0, z0, 6, ModBlocks.alienFern);
                MoonFeatures.plants(world, rand, x0, z0, 2, ModBlocks.starbloom);
                break;
            case MEADOW:
                MoonFeatures.plants(world, rand, x0, z0, 18, ModBlocks.starbloom);
                MoonFeatures.plants(world, rand, x0, z0, 8, ModBlocks.alienFern);
                if (rand.nextInt(8) == 0) tree(x0, z0, false);
                break;
            case CRYSTAL:
                for (int n = rand.nextInt(3), i = 0; i < n; i++) spire(x0 + rand.nextInt(16), z0 + rand.nextInt(16), 4 + rand.nextInt(6), true);
                for (int n = 3 + rand.nextInt(4), i = 0; i < n; i++) spire(x0 + rand.nextInt(16), z0 + rand.nextInt(16), 1 + rand.nextInt(2), false);
                MoonFeatures.plants(world, rand, x0, z0, 4, ModBlocks.starbloom);
                MoonFeatures.plants(world, rand, x0, z0, 3, ModBlocks.alienFern);
                break;
            case LAKES:
                MoonFeatures.reeds(world, rand, x0, z0, 24);
                MoonFeatures.pads(world, rand, x0, z0, 12);
                MoonFeatures.plants(world, rand, x0, z0, 2, ModBlocks.alienFern);
                break;
            case MOSS_CRATERS:
                MoonFeatures.wallVines(world, rand, x0, z0, 24);
                MoonFeatures.plants(world, rand, x0, z0, 3, ModBlocks.alienFern);
                break;
            case RILLE_GARDEN:
                MoonFeatures.wallVines(world, rand, x0, z0, 36);
                MoonFeatures.plants(world, rand, x0, z0, 8, ModBlocks.alienFern);
                MoonFeatures.plants(world, rand, x0, z0, 3, ModBlocks.starbloom);
                break;
            case FROST:
                MoonFeatures.plants(world, rand, x0, z0, 10, ModBlocks.frostFern);
                break;
            case PEAKS:
                if (rand.nextBoolean()) tree(x0, z0, true);
                MoonFeatures.plants(world, rand, x0, z0, 2, ModBlocks.alienFern);
                break;
            default: // Barren Regolith: Galacticraft's bare Moon
        }
    }

    private void tree(int x0, int z0, boolean twisted) {
        int x = x0 + rand.nextInt(16), z = z0 + rand.nextInt(16);
        MoonFeatures.silverwood(world, rand, x, world.getHeightValue(x, z), z, twisted);
    }

    /** A starglass spire (with a shorter crystal or two beside it) or a small shard, on solid ground. */
    private void spire(int x, int z, int tall, boolean big) {
        int y = world.getHeightValue(x, z);
        if (y <= 1 || y + tall >= 255 || !world.getBlock(x, y - 1, z).isOpaqueCube()) return;
        for (int i = 0; i < tall; i++) world.setBlock(x, y + i, z, ModBlocks.starglass, 0, 2);
        if (!big) return;
        for (int s = 0; s < 4; s++) {
            if (rand.nextInt(3) == 0) continue;
            int sx = x + (s == 0 ? 1 : s == 1 ? -1 : 0), sz = z + (s == 2 ? 1 : s == 3 ? -1 : 0);
            int sy = world.getHeightValue(sx, sz), st = 1 + rand.nextInt(Math.max(1, tall / 2));
            if (sy <= 1 || sy + st >= 255 || !world.getBlock(sx, sy - 1, sz).isOpaqueCube()) continue;
            for (int i = 0; i < st; i++) world.setBlock(sx, sy + i, sz, ModBlocks.starglass, 0, 2);
        }
    }

    /** The ground heights of a chunk (index x * 16 + z), before caves and dungeons; for the self-test. */
    public int[] groundHeights(int cx, int cz) {
        hx = Integer.MIN_VALUE;
        heights(cx, cz);
        int[] out = height.clone();
        hx = Integer.MIN_VALUE;
        return out;
    }

    /** The chunk's ground heights and biomes, worked out once per chunk. */
    private void heights(int cx, int cz) {
        if (cx == hx && cz == hz) return;
        hx = cx;
        hz = cz;
        int x0 = cx << 4, z0 = cz << 4;
        columns = manager.loadBlockGeneratorData(columns, x0, z0, 16, 16);
        // Blend the biomes' numbers at every 4 blocks from the 1:4 map, as the Overworld does, then between those.
        coarse = manager.getBiomesForGeneration(coarse, (cx << 2) - 2, (cz << 2) - 2, 9, 9);
        for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) {
            double wsum = 0, base = 0, hills = 0, peaks = 0, rille = 0, basin = 0;
            for (int di = -2; di <= 2; di++) for (int dj = -2; dj <= 2; dj++) {
                BiomeGenBase g = coarse[(i + 2 + di) + (j + 2 + dj) * 9];
                MoonBiome b = g instanceof MoonBiome ? (MoonBiome) g : MoonBiomes.meadows;
                double w = 10 / Math.sqrt(di * di + dj * dj + 0.2);
                wsum += w;
                base += b.base * w;
                hills += b.hills * w;
                peaks += b.peaks * w;
                rille += b.rille * w;
                basin += b.basin * w;
            }
            int n = i * 5 + j;
            node[0][n] = base / wsum;
            node[1][n] = hills / wsum;
            node[2][n] = peaks / wsum;
            node[3][n] = rille / wsum;
            node[4][n] = basin / wsum;
        }
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            double fx = x / 4.0, fz = z / 4.0;
            int ix = Math.min(3, (int) fx), iz = Math.min(3, (int) fz);
            double tx = fx - ix, tz = fz - iz;
            double base = lerp(0, ix, iz, tx, tz), hills = lerp(1, ix, iz, tx, tz), peaks = lerp(2, ix, iz, tx, tz);
            double rille = lerp(3, ix, iz, tx, tz), basin = lerp(4, ix, iz, tx, tz);
            double X = x0 + x, Z = z0 + z;
            double h = base + hills * rolling.fbm(X / 160, Z / 160, 3);
            if (peaks > 0.5) {
                double r = Math.max(0, (ridge.ridged(X / 240, Z / 240, 3) - 0.3) / 0.7);
                h += peaks * Math.pow(r, 1.6);
            }
            if (rille > 0.02) {
                double wx = X + 40 * warp.noise(X / 120, Z / 120), wz = Z + 40 * warp.noise(Z / 120 + 50, X / 120 + 50);
                double a = Math.abs(rilleNoise.noise(wx / 420, wz / 420)), width = 0.03;
                if (a < width) {
                    double t = Math.min(1, (1 - a / width) * 1.8);
                    t = t * t * (3 - 2 * t);
                    h -= rille * (8 + 5 * (0.5 + 0.5 * rilleDepth.noise(X / 600, Z / 600))) * t; // floors stay over the water
                }
            }
            if (basin > 0.02) {
                double t = Math.min(1, Math.max(0, (basinNoise.fbm(X / 180, Z / 180, 2) + 0.1) / 0.5));
                h -= basin * 26 * t * t * (3 - 2 * t);
            }
            field[x * 16 + z] = h;
            craterDelta[x * 16 + z] = 0;
        }
        craters(cx, cz);
        for (int c = 0; c < 256; c++) height[c] = (int) Math.max(FLOOR, Math.min(250, field[c] + craterDelta[c]));
    }

    private double lerp(int p, int ix, int iz, double tx, double tz) {
        double[] v = node[p];
        double a = v[ix * 5 + iz] + (v[(ix + 1) * 5 + iz] - v[ix * 5 + iz]) * tx;
        double b = v[ix * 5 + iz + 1] + (v[(ix + 1) * 5 + iz + 1] - v[ix * 5 + iz + 1]) * tx;
        return a + (b - a) * tz;
    }

    /**
     * Craters from every chunk cell within 3 chunks: each cell's count, spots and sizes come from its own seed and the
     * biome at its middle, so a crater is the same whichever chunk draws its part. A parabolic bowl with a raised rim.
     */
    private void craters(int cx, int cz) {
        int x0 = cx << 4, z0 = cz << 4;
        Random r = new Random();
        for (int gx = cx - 3; gx <= cx + 3; gx++) for (int gz = cz - 3; gz <= cz + 3; gz++) {
            r.setSeed(gx * 341873128712L + gz * 132897987541L ^ seed ^ 0x6372617465724CL);
            BiomeGenBase g = manager.getBiomeGenAt((gx << 4) + 8, (gz << 4) + 8);
            MoonBiome b = g instanceof MoonBiome ? (MoonBiome) g : MoonBiomes.meadows;
            double expect = 0.35 * b.craters;
            int count = (int) expect + (r.nextDouble() < expect - (int) expect ? 1 : 0);
            for (int k = 0; k < count; k++) {
                double px = (gx << 4) + r.nextDouble() * 16, pz = (gz << 4) + r.nextDouble() * 16, u = r.nextDouble();
                double radius = u < 0.75 ? 3 + r.nextDouble() * 6 : u < 0.95 ? 9 + r.nextDouble() * 10 : 20 + r.nextDouble() * 22;
                radius = Math.min(46, radius * b.craterSize);
                double depth = Math.max(2, radius * 0.32 * b.craterDepth), rim = depth * 0.3 * b.rim, reach = radius * 1.45;
                if (px + reach < x0 || px - reach > x0 + 16 || pz + reach < z0 || pz - reach > z0 + 16) continue;
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                    double dx = x0 + x - px, dz = z0 + z - pz, d = Math.sqrt(dx * dx + dz * dz) / radius;
                    if (d >= 1.45) continue;
                    double e = (d - 1) / 0.2;
                    craterDelta[x * 16 + z] += (d < 1 ? -depth * (1 - d * d) : 0) + rim * Math.exp(-e * e);
                }
            }
        }
    }
}
