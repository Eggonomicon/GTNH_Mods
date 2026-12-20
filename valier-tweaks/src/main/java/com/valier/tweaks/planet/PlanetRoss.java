package com.valier.tweaks.planet;

import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.layer.GenLayer;
import net.minecraft.world.gen.layer.GenLayerFuzzyZoom;
import net.minecraft.world.gen.layer.GenLayerSmooth;
import net.minecraft.world.gen.layer.GenLayerVoronoiZoom;
import net.minecraft.world.gen.layer.GenLayerZoom;
import net.minecraft.world.gen.layer.IntCache;

import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * 2.10.0: Ross 128 b keeps the Overworld's biome map and terrain (BartWorks made it so); its six new biomes are swapped
 * into about a quarter of its land. {@link Manager} is vanilla's chunk manager with one more step: a mask of large
 * patches, from its own GenLayer stack, chooses where one of the six replaces the vanilla land biome (never oceans,
 * rivers, beaches or mushroom islands). The terrain is vanilla's, so it follows each biome's height and blocks, and the
 * biomes decorate themselves ({@link PlanetBiome#decorate}). Only new chunks change: the old ones keep their biomes.
 * {@link Provider} is BartWorks' generator with the Hearthkin's villages added.
 */
public final class PlanetRoss {

    private PlanetRoss() {}

    /** The share of land swapped: the mask's "keep" weight against the six biomes' weights (58). */
    static final int KEEP = 170;

    public static final class Manager extends WorldChunkManager {

        public Manager(World world) {
            super(world);
            GenLayer gen = ReflectionHelper.getPrivateValue(WorldChunkManager.class, this, "genBiomes", "field_76944_d");
            long seed = world.getSeed();
            GenLayer mask = new Mask(1L);
            mask = new GenLayerFuzzyZoom(2000L, mask);
            for (int i = 1; i < 6; i++) mask = new GenLayerZoom(2100L + i, mask);
            mask = new GenLayerSmooth(1100L, mask);
            GenLayer swapped = new Swap(gen, mask), index = new GenLayerVoronoiZoom(10L, swapped);
            swapped.initWorldGenSeed(seed);
            index.initWorldGenSeed(seed);
            mask.initWorldGenSeed(seed ^ Planet.ROSS128B.salt);
            ReflectionHelper.setPrivateValue(WorldChunkManager.class, this, swapped, "genBiomes", "field_76944_d");
            ReflectionHelper.setPrivateValue(WorldChunkManager.class, this, index, "biomeIndex", "field_76945_e");
        }
    }

    /** Patches: -1 to keep vanilla's biome, else one of the six by weight. */
    static final class Mask extends GenLayer {

        private long world;

        Mask(long seed) {
            super(seed);
        }

        @Override
        public void initWorldGenSeed(long seed) {
            super.initWorldGenSeed(seed);
            world = seed;
        }

        @Override
        public int[] getInts(int x, int z, int w, int h) {
            int[] out = IntCache.getIntCache(w * h);
            int total = KEEP;
            for (PlanetBiome b : Planet.ROSS128B.all) total += b.weight;
            for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
                long hh = world ^ (x + i) * 0x9E3779B97F4A7C15L ^ (z + j) * 0xC2B2AE3D27D4EB4FL;
                hh = (hh ^ hh >>> 30) * 0xBF58476D1CE4E5B9L;
                hh = (hh ^ hh >>> 27) * 0x94D049BB133111EBL;
                int roll = (int) Math.floorMod(hh ^ hh >>> 31, (long) total) - KEEP, id = -1;
                if (roll >= 0) for (PlanetBiome b : Planet.ROSS128B.all) {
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

    /** Vanilla's biome, or the mask's where the mask has one and vanilla's is land. */
    static final class Swap extends GenLayer {

        private final GenLayer mask;

        Swap(GenLayer vanilla, GenLayer mask) {
            super(0L);
            this.parent = vanilla;
            this.mask = mask;
        }

        @Override
        public void initWorldGenSeed(long seed) {
            parent.initWorldGenSeed(seed); // the mask keeps its own seed
        }

        static boolean land(int id) {
            int base = id & 127;
            return id >= 0 && id < 256 && base != 0 && base != 7 && base != 10 && base != 11 && base != 14 && base != 15 && base != 16
                && base != 24 && base != 25 && base != 26;
        }

        @Override
        public int[] getInts(int x, int z, int w, int h) {
            int[] v = parent.getInts(x, z, w, h), m = mask.getInts(x, z, w, h), out = IntCache.getIntCache(w * h);
            for (int i = 0; i < w * h; i++) out[i] = m[i] >= 0 && land(v[i]) ? m[i] : v[i];
            return out;
        }
    }

    /** BartWorks' Ross 128 b generator, unchanged, with villages of the Hearthkin. */
    public static class Provider extends bwcrossmod.galacticraft.planets.ross128b.ChunkProviderRoss128b {

        private final World world;
        private final long seed;
        final VaultDungeon vault = new VaultDungeon(3, 28);
        private final PlanetVillages.Gen villages = new PlanetVillages.Gen(Planet.ROSS128B);
        private final Random rand = new Random();

        public Provider(World world, long seed, boolean features) {
            super(world, seed, features);
            this.world = world;
            this.seed = seed;
        }

        @Override
        public Chunk provideChunk(int cx, int cz) {
            Chunk c = super.provideChunk(cx, cz);
            vault.carve(world, c); // 2.10.0: the Flare Bunker
            villages.provide(this, world, cx, cz, null);
            return c;
        }

        @Override
        public void populate(IChunkProvider provider, int cx, int cz) {
            super.populate(provider, cx, cz);
            rand.setSeed(seed ^ (cx * 0x9E3779B97F4A7C15L + cz * 0xC2B2AE3D27D4EB4FL));
            villages.place(world, rand, cx, cz);
            vault.handleTileEntities(rand);
            PlanetBosses.populate(world, Planet.ROSS128B, cx, cz, rand);
        }

        /** BartWorks spawns no mobs on Ross 128 b; Valier's adds only the Flare Hound, where it roams. */
        @Override
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public java.util.List getPossibleCreatures(net.minecraft.entity.EnumCreatureType type, int x, int y, int z) {
            return PlanetBosses.creatures(super.getPossibleCreatures(type, x, y, z), world.getBiomeGenForCoords(x, z), type);
        }

        @Override
        public void recreateStructures(int cx, int cz) {
            super.recreateStructures(cx, cz);
            villages.provide(this, world, cx, cz, null);
        }
    }

    /** For the self-test: the biome Ross 128 b's map gives a block column. */
    static BiomeGenBase at(World w, int x, int z) {
        return w.getWorldChunkManager().getBiomeGenAt(x, z);
    }
}
