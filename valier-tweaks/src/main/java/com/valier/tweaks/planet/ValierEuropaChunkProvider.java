package com.valier.tweaks.planet;

import java.util.Arrays;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

import com.valier.tweaks.moon.MoonNoise;

/**
 * 2.10.0: Europa with biomes. Unlike the other band I worlds, its ground stays GalaxySpace's: the ice crust over the
 * hidden ocean, its geysers, its ores and GregTech's. GalaxySpace lays the crust as it always has (given its own one
 * biome, which its code expects); then each biome shapes only the top of the crust: frost-moss crack lines, frost
 * dunes, paired ice ridges, tilted ice rafts, pools where the ocean breaks through, clear ice windows over it, and the
 * spires' brine lakes. Villages, plants, trees and caches follow, as on the other worlds.
 */
public class ValierEuropaChunkProvider extends galaxyspace.SolarSystem.moons.europa.dimension.ChunkProviderEuropa {

    private final World world;
    private final long seed;
    private final PlanetTerrain terrain;
    final VaultDungeon vault = new VaultDungeon(0, 25);
    private final PlanetVillages.Gen villages = new PlanetVillages.Gen(Planet.EUROPA);
    private final Random rand = new Random();
    private final MoonNoise lines, dunes, ridges, pools;
    private final BiomeGenBase[] space = new BiomeGenBase[256];
    private BiomeGenBase[] columns = new BiomeGenBase[256];

    public ValierEuropaChunkProvider(World world, long seed, boolean features) {
        super(world, seed, features);
        this.world = world;
        this.seed = seed;
        this.terrain = new PlanetTerrain(world, seed, Planet.EUROPA);
        Random r = new Random(seed ^ 0x4555524FL);
        lines = new MoonNoise(r.nextLong());
        dunes = new MoonNoise(r.nextLong());
        ridges = new MoonNoise(r.nextLong());
        pools = new MoonNoise(r.nextLong());
        Arrays.fill(space, galaxyspace.core.world.GSBiomeGenBase.SPACE);
    }

    public PlanetTerrain terrain() {
        return terrain;
    }

    private static int index(int x, int y, int z) {
        return (x * 16 + z) * 256 + y;
    }

    private static boolean solid(Block b) {
        return b != null && b != Blocks.air && b != Blocks.water;
    }

    @Override
    public void replaceBlocksForBiome(int cx, int cz, Block[] ids, byte[] meta, BiomeGenBase[] biomes) {
        super.replaceBlocksForBiome(cx, cz, ids, meta, space); // GalaxySpace's crust, as without biomes
        columns = terrain.manager().getBiomeGenAt(columns, cx << 4, cz << 4, 16, 16, true);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            BiomeGenBase g = columns[x + z * 16];
            if (!(g instanceof PlanetBiome)) continue;
            int wx = (cx << 4) + x, wz = (cz << 4) + z, top = 255;
            while (top > 0 && !solid(ids[index(x, top, z)])) top--;
            if (top < 20 || top > 240) continue;
            switch (((PlanetBiome) g).life) {
                case LINEAE:
                    if (Math.abs(lines.noise(wx / 48.0, wz / 48.0)) < 0.035 || Math.abs(lines.noise(wx / 23.0 + 50, wz / 23.0)) < 0.02) {
                        set(ids, meta, x, top, z, PlanetBlocks.frostMoss, 0);
                    }
                    break;
                case RIMEGLASS:
                case GEYSER_FIELDS:
                    if (lines.noise(wx / 9.0, wz / 9.0) > 0.25) set(ids, meta, x, top, z, PlanetBlocks.frostMoss, 0);
                    break;
                case RIME_DUNES: {
                    double d = Math.sin((wx * 0.8 + wz * 0.6) / 7.0 + dunes.noise(wx / 40.0, wz / 40.0) * 3);
                    int h = (int) Math.round(1.5 + 1.8 * d + dunes.noise(wx / 13.0, wz / 13.0));
                    for (int k = 1; k <= h && top + k < 250; k++) set(ids, meta, x, top + k, z, Blocks.snow, 0);
                    break;
                }
                case DOUBLE_RIDGES: {
                    double a = Math.abs(ridges.noise(wx / 70.0, wz / 70.0));
                    if (a > 0.05 && a < 0.14) {
                        int h = (int) Math.round(7 - Math.abs(a - 0.095) * 110);
                        for (int k = 1; k <= h && top + k < 250; k++) set(ids, meta, x, top + k, z, Blocks.packed_ice, 0);
                    }
                    break;
                }
                case CHAOS: {
                    int gx = Math.floorDiv(wx, 7), gz = Math.floorDiv(wz, 7);
                    long hsh = gx * 341873128712L + gz * 132897987541L ^ seed;
                    hsh = (hsh ^ hsh >>> 29) * 0xBF58476D1CE4E5B9L;
                    int lift = (int) Math.floorMod(hsh >>> 8, 4L), tilt = (int) Math.floorMod(hsh >>> 20, 3L) - 1;
                    int h = lift + tilt * (Math.floorMod(wx, 7) - 3) / 2;
                    for (int k = 1; k <= h && top + k < 250; k++) set(ids, meta, x, top + k, z, Blocks.packed_ice, 0);
                    break;
                }
                case BRINE_POOLS:
                    if (pools.noise(wx / 22.0, wz / 22.0) > 0.3) open(ids, meta, x, top, z, Blocks.water);
                    break;
                case DROWNED_SPIRES:
                    if (pools.noise(wx / 30.0, wz / 30.0) > 0.0) open(ids, meta, x, top, z, Blocks.water);
                    break;
                case ABYSSAL_WINDOWS:
                    if (pools.noise(wx / 26.0, wz / 26.0) > -0.35) {
                        int bottom = open(ids, meta, x, top, z, Blocks.ice);
                        if (bottom > 0 && Math.floorMod(wx * 31 + wz * 17 ^ (int) seed, 23) == 0) fronds(ids, meta, x, bottom, z);
                    }
                    break;
                default:
            }
        }
    }

    private static void set(Block[] ids, byte[] meta, int x, int y, int z, Block b, int m) {
        ids[index(x, y, z)] = b;
        meta[index(x, y, z)] = (byte) m;
    }

    /**
     * Opens the crust from its top down to the ocean (at most 30 blocks), filled with b (water: a pool; ice: a clear
     * window), and returns the y of the ocean's top under it, or -1 if there is no ocean within reach (then nothing is
     * changed).
     */
    private static int open(Block[] ids, byte[] meta, int x, int top, int z, Block b) {
        int y = top;
        while (y > top - 30 && y > 9 && ids[index(x, y, z)] != Blocks.water) y--;
        if (ids[index(x, y, z)] != Blocks.water) return -1;
        for (int k = y + 1; k <= top; k++) set(ids, meta, x, k, z, b, 0);
        return y;
    }

    /** Lumen fronds of glowing rimeglass growing up from the ocean floor under a window. */
    private static void fronds(Block[] ids, byte[] meta, int x, int ocean, int z) {
        int y = ocean;
        while (y > 9 && ids[index(x, y, z)] == Blocks.water) y--;
        for (int k = 1; k <= 5 && y + k < ocean - 1; k++) set(ids, meta, x, y + k, z, PlanetBlocks.rimeglassLeaves, 0);
    }

    private static final net.minecraft.world.biome.WorldChunkManager GS_MAP = new galaxyspace.core.dimension.WorldChunkManagerSpaceGS();

    /** GalaxySpace's crust reads its rock from its own one-biome map (it casts the biome), so it gets that map while it runs. */
    @Override
    public void generateTerrain(int cx, int cz, Block[] ids, byte[] meta) {
        net.minecraft.world.biome.WorldChunkManager ours = world.provider.worldChunkMgr;
        world.provider.worldChunkMgr = GS_MAP;
        try {
            super.generateTerrain(cx, cz, ids, meta);
        } finally {
            world.provider.worldChunkMgr = ours;
        }
    }

    @Override
    public void onChunkProvide(int cx, int cz, Block[] ids, byte[] meta) {
        super.onChunkProvide(cx, cz, ids, meta);
        villages.provide(this, world, cx, cz, ids);
    }

    @Override
    public Chunk provideChunk(int cx, int cz) {
        Chunk chunk = super.provideChunk(cx, cz);
        vault.carve(world, chunk); // 2.10.0: its new dungeon
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) chunk.getBiomeGenForWorldCoords(x, z, terrain.manager());
        return chunk;
    }

    @Override
    public void populate(IChunkProvider provider, int cx, int cz) {
        super.populate(provider, cx, cz);
        rand.setSeed(seed ^ (cx * 0x9E3779B97F4A7C15L + cz * 0xC2B2AE3D27D4EB4FL));
        villages.place(world, rand, cx, cz);
        vault.handleTileEntities(rand);
        PlanetBosses.populate(world, Planet.EUROPA, cx, cz, rand);
        BiomeGenBase g = terrain.manager().getBiomeGenAt((cx << 4) + 16, (cz << 4) + 16);
        if (g instanceof PlanetBiome) PlanetFeatures.populate(world, terrain, Planet.EUROPA, (PlanetBiome) g, cx, cz, rand);
    }

    @Override
    public void recreateStructures(int cx, int cz) {
        super.recreateStructures(cx, cz);
        villages.provide(this, world, cx, cz, null);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public java.util.List getPossibleCreatures(net.minecraft.entity.EnumCreatureType type, int x, int y, int z) {
        return PlanetBosses.creatures(super.getPossibleCreatures(type, x, y, z), world.getBiomeGenForCoords(x, z), type);
    }
}
