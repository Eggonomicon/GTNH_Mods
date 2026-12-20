package com.valier.tweaks.planet;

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

/**
 * 2.9.0: a planet's biome map, as the Moon's ({@link com.valier.tweaks.moon.ValierMoonChunkManager}): a GenLayer stack
 * from the world's seed, zoomed and smoothed as the Overworld's is; each first cell is a biome by weight (the rare ones
 * are rare) and is 4 x 2^size blocks across. Galacticraft makes it with the world, by its one (World) constructor, so
 * each planet has its own small subclass below.
 */
public class PlanetBiomeMap extends WorldChunkManager {

    public final Planet planet;
    private final GenLayer genBiomes, biomeIndex;
    private final BiomeCache cache = new BiomeCache(this);
    private final List<BiomeGenBase> spawnBiomes = new ArrayList<>();

    PlanetBiomeMap(World world, Planet planet) {
        this.planet = planet;
        long seed = world.getSeed() ^ planet.salt;
        GenLayer l = new Base(1L, planet);
        l = new GenLayerFuzzyZoom(2000L, l);
        for (int i = 1; i < Math.max(1, planet.size); i++) l = new GenLayerZoom(2001L + i, l);
        l = new GenLayerSmooth(1000L, l);
        GenLayer index = new GenLayerVoronoiZoom(10L, l);
        l.initWorldGenSeed(seed);
        index.initWorldGenSeed(seed);
        genBiomes = l;
        biomeIndex = index;
        spawnBiomes.add(planet.fallback);
    }

    public static final class Mars extends PlanetBiomeMap {

        public Mars(World world) {
            super(world, Planet.MARS);
        }
    }

    public static final class Phobos extends PlanetBiomeMap {

        public Phobos(World world) {
            super(world, Planet.PHOBOS);
        }
    }

    public static final class Deimos extends PlanetBiomeMap {

        public Deimos(World world) {
            super(world, Planet.DEIMOS);
        }
    }

    // 2.10.0: band I
    public static final class Ceres extends PlanetBiomeMap {

        public Ceres(World world) {
            super(world, Planet.CERES);
        }
    }

    public static final class Europa extends PlanetBiomeMap {

        public Europa(World world) {
            super(world, Planet.EUROPA);
        }
    }

    public static final class Ganymede extends PlanetBiomeMap {

        public Ganymede(World world) {
            super(world, Planet.GANYMEDE);
        }
    }

    public static final class Callisto extends PlanetBiomeMap {

        public Callisto(World world) {
            super(world, Planet.CALLISTO);
        }
    }

    BiomeGenBase biome(int id) {
        BiomeGenBase b = id >= 0 && id < BiomeGenBase.getBiomeGenArray().length ? BiomeGenBase.getBiomeGenArray()[id] : null;
        return b != null ? b : planet.fallback;
    }

    /** The middle of the first cell holding block x,z, and that cell's own biome (rare biomes' one cache each). */
    public int[] cellMiddle(int x, int z) {
        int cell = 4 << Math.max(1, planet.size);
        return new int[] { Math.floorDiv(x, cell) * cell + cell / 2, Math.floorDiv(z, cell) * cell + cell / 2, cell };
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

    /** The first cells: one of the planet's biomes each, by weight. */
    static final class Base extends GenLayer {

        private final Planet planet;

        Base(long seed, Planet planet) {
            super(seed);
            this.planet = planet;
        }

        private long world;

        @Override
        public void initWorldGenSeed(long seed) {
            super.initWorldGenSeed(seed);
            world = seed;
        }

        /** An even roll for a cell (GenLayer's own nextInt favours some values for a modulus like 136). */
        int roll(int x, int z, int total) {
            long h = world ^ x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL;
            h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
            h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
            h ^= h >>> 31;
            return (int) Math.floorMod(h, (long) total);
        }

        @Override
        public int[] getInts(int x, int z, int w, int h) {
            int[] out = IntCache.getIntCache(w * h);
            int total = 0;
            for (PlanetBiome b : planet.all) total += b.weight;
            for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
                int roll = roll(x + i, z + j, total), id = planet.fallback.biomeID;
                for (PlanetBiome b : planet.all) {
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

    /** 2.11.0 */
    public static final class Io extends PlanetBiomeMap {

        public Io(World world) {
            super(world, Planet.IO);
        }
    }

    /** 2.11.0 */
    public static final class Mercury extends PlanetBiomeMap {

        public Mercury(World world) {
            super(world, Planet.MERCURY);
        }
    }

    /** 2.11.0 */
    public static final class Venus extends PlanetBiomeMap {

        public Venus(World world) {
            super(world, Planet.VENUS);
        }
    }

    /** 2.11.0 */
    public static final class Enceladus extends PlanetBiomeMap {

        public Enceladus(World world) {
            super(world, Planet.ENCELADUS);
        }
    }

    /** 2.11.0 */
    public static final class Titan extends PlanetBiomeMap {

        public Titan(World world) {
            super(world, Planet.TITAN);
        }
    }

    /** 2.11.0 */
    public static final class Oberon extends PlanetBiomeMap {

        public Oberon(World world) {
            super(world, Planet.OBERON);
        }
    }

    /** 2.11.0 */
    public static final class Miranda extends PlanetBiomeMap {

        public Miranda(World world) {
            super(world, Planet.MIRANDA);
        }
    }

    /** 2.11.0 */
    public static final class Ross128ba extends PlanetBiomeMap {

        public Ross128ba(World world) {
            super(world, Planet.ROSS128BA);
        }
    }

    /** 2.11.0 */
    public static final class Proteus extends PlanetBiomeMap {

        public Proteus(World world) {
            super(world, Planet.PROTEUS);
        }
    }

    /** 2.11.0 */
    public static final class Triton extends PlanetBiomeMap {

        public Triton(World world) {
            super(world, Planet.TRITON);
        }
    }

    /** 2.12.0 */
    public static final class Makemake extends PlanetBiomeMap {

        public Makemake(World world) {
            super(world, Planet.MAKEMAKE);
        }
    }

    /** 2.12.0 */
    public static final class Pluto extends PlanetBiomeMap {

        public Pluto(World world) {
            super(world, Planet.PLUTO);
        }
    }

    /** 2.12.0 */
    public static final class Haumea extends PlanetBiomeMap {

        public Haumea(World world) {
            super(world, Planet.HAUMEA);
        }
    }

    /** 2.12.0 */
    public static final class ACentauri extends PlanetBiomeMap {

        public ACentauri(World world) {
            super(world, Planet.ACENTAURI);
        }
    }

    /** 2.12.0 */
    public static final class BarnardaE extends PlanetBiomeMap {

        public BarnardaE(World world) {
            super(world, Planet.BARNARDA_E);
        }
    }

    /** 2.12.0 */
    public static final class BarnardaF extends PlanetBiomeMap {

        public BarnardaF(World world) {
            super(world, Planet.BARNARDA_F);
        }
    }

    /** 2.12.0 */
    public static final class VegaB extends PlanetBiomeMap {

        public VegaB(World world) {
            super(world, Planet.VEGA_B);
        }
    }

    /** 2.12.0 */
    public static final class TCetiE extends PlanetBiomeMap {

        public TCetiE(World world) {
            super(world, Planet.TCETI_E);
        }
    }

    /** 2.13.0 */
    public static final class Neper extends PlanetBiomeMap {

        public Neper(World world) {
            super(world, Planet.NEPER);
        }
    }

    /** 2.13.0 */
    public static final class Maahes extends PlanetBiomeMap {

        public Maahes(World world) {
            super(world, Planet.MAAHES);
        }
    }

    /** 2.13.0 */
    public static final class Anubis extends PlanetBiomeMap {

        public Anubis(World world) {
            super(world, Planet.ANUBIS);
        }
    }

    /** 2.13.0 */
    public static final class Horus extends PlanetBiomeMap {

        public Horus(World world) {
            super(world, Planet.HORUS);
        }
    }

    /** 2.13.0 */
    public static final class Seth extends PlanetBiomeMap {

        public Seth(World world) {
            super(world, Planet.SETH);
        }
    }
}
