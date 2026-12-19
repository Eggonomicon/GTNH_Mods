package com.valier.tweaks.moon;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import net.minecraft.world.ChunkPosition;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeCache;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.gen.layer.GenLayer;
import net.minecraft.world.gen.layer.GenLayerFuzzyZoom;
import net.minecraft.world.gen.layer.GenLayerSmooth;
import net.minecraft.world.gen.layer.GenLayerVoronoiZoom;
import net.minecraft.world.gen.layer.GenLayerZoom;
import net.minecraft.world.gen.layer.IntCache;

import com.valier.tweaks.TweaksConfig;

/**
 * The Moon's biome map (2.6.0): a GenLayer stack from the world's seed, zoomed and smoothed as the Overworld's is.
 * Each first cell is a biome by weight (rare ones are rare); {@code moonBiomeSize} zooms make it 4 x 2^size blocks
 * across (7: 512), and neighbours of the same biome join into larger ones.
 */
public class ValierMoonChunkManager extends WorldChunkManager {

    private final GenLayer genBiomes, biomeIndex;
    private final BiomeCache cache = new BiomeCache(this);
    private final List<BiomeGenBase> spawnBiomes = new ArrayList<>();

    /** Galacticraft makes it with the world (WorldProviderSpace#registerWorldChunkManager). Only this constructor. */
    public ValierMoonChunkManager(World world) {
        long seed = world.getSeed();
        GenLayer l = new Base(1L);
        l = new GenLayerFuzzyZoom(2000L, l);
        for (int i = 1; i < Math.max(1, TweaksConfig.moonBiomeSize); i++) l = new GenLayerZoom(2001L + i, l);
        l = new GenLayerSmooth(1000L, l);
        GenLayer index = new GenLayerVoronoiZoom(10L, l);
        l.initWorldGenSeed(seed);
        index.initWorldGenSeed(seed);
        genBiomes = l;
        biomeIndex = index;
        spawnBiomes.add(MoonBiomes.highlands);
        spawnBiomes.add(MoonBiomes.mare);
    }

    static BiomeGenBase biome(int id) {
        BiomeGenBase b = id >= 0 && id < BiomeGenBase.getBiomeGenArray().length ? BiomeGenBase.getBiomeGenArray()[id] : null;
        return b != null ? b : MoonBiomes.highlands;
    }

    @Override
    public List<BiomeGenBase> getBiomesToSpawnIn() {
        return spawnBiomes;
    }

    @Override
    public BiomeGenBase getBiomeGenAt(int x, int z) {
        return cache.getBiomeGenAt(x, z);
    }

    @Override
    public float[] getRainfall(float[] out, int x, int z, int w, int h) {
        if (out == null || out.length < w * h) out = new float[w * h];
        Arrays.fill(out, 0, w * h, 0F);
        return out;
    }

    @Override
    public float getTemperatureAtHeight(float t, int y) {
        return t;
    }

    @Override
    public BiomeGenBase[] getBiomesForGeneration(BiomeGenBase[] out, int x, int z, int w, int h) {
        IntCache.resetIntCache();
        if (out == null || out.length < w * h) out = new BiomeGenBase[w * h];
        int[] ids = genBiomes.getInts(x, z, w, h);
        for (int i = 0; i < w * h; i++) out[i] = biome(ids[i]);
        return out;
    }

    @Override
    public BiomeGenBase[] loadBlockGeneratorData(BiomeGenBase[] out, int x, int z, int w, int h) {
        return getBiomeGenAt(out, x, z, w, h, true);
    }

    @Override
    public BiomeGenBase[] getBiomeGenAt(BiomeGenBase[] out, int x, int z, int w, int h, boolean useCache) {
        IntCache.resetIntCache();
        if (out == null || out.length < w * h) out = new BiomeGenBase[w * h];
        if (useCache && w == 16 && h == 16 && (x & 15) == 0 && (z & 15) == 0) {
            System.arraycopy(cache.getCachedBiomes(x, z), 0, out, 0, w * h);
            return out;
        }
        int[] ids = biomeIndex.getInts(x, z, w, h);
        for (int i = 0; i < w * h; i++) out[i] = biome(ids[i]);
        return out;
    }

    @Override
    @SuppressWarnings("rawtypes")
    public boolean areBiomesViable(int x, int z, int radius, List allowed) {
        IntCache.resetIntCache();
        int x0 = x - radius >> 2, z0 = z - radius >> 2, x1 = x + radius >> 2, z1 = z + radius >> 2;
        int w = x1 - x0 + 1, h = z1 - z0 + 1;
        int[] ids = genBiomes.getInts(x0, z0, w, h);
        for (int i = 0; i < w * h; i++) if (!allowed.contains(biome(ids[i]))) return false;
        return true;
    }

    @Override
    @SuppressWarnings("rawtypes")
    public ChunkPosition findBiomePosition(int x, int z, int radius, List allowed, Random rand) {
        IntCache.resetIntCache();
        int x0 = x - radius >> 2, z0 = z - radius >> 2, x1 = x + radius >> 2, z1 = z + radius >> 2;
        int w = x1 - x0 + 1, h = z1 - z0 + 1;
        int[] ids = genBiomes.getInts(x0, z0, w, h);
        ChunkPosition found = null;
        int seen = 0;
        for (int i = 0; i < w * h; i++) {
            if (allowed.contains(biome(ids[i])) && (found == null || rand.nextInt(seen + 1) == 0)) {
                found = new ChunkPosition(x0 + i % w << 2, 0, z0 + i / w << 2);
                seen++;
            }
        }
        return found;
    }

    @Override
    public void cleanupCache() {
        cache.cleanupCache();
    }

    /** The first cells: one Moon biome each, by weight. */
    static final class Base extends GenLayer {

        Base(long seed) {
            super(seed);
        }

        @Override
        public int[] getInts(int x, int z, int w, int h) {
            int[] out = IntCache.getIntCache(w * h);
            int total = 0;
            for (MoonBiome b : MoonBiomes.all) total += b.weight;
            for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
                initChunkSeed(x + i, z + j);
                int roll = nextInt(total), id = MoonBiomes.highlands.biomeID;
                for (MoonBiome b : MoonBiomes.all) {
                    if (roll < b.weight) {
                        id = b.biomeID;
                        break;
                    }
                    roll -= b.weight;
                }
                out[i + j * w] = id;
            }
            return out;
        }
    }
}
