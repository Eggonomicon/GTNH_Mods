package com.valier.tweaks.planet;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

/**
 * 2.10.0: Ceres' terrain with biomes, as Phobos' ({@link ValierPhobosChunkProvider}). GalaxySpace's Ceres generator still runs it all, in its order, so its ore decorator, GregTech's ores and its dungeon (with the Blaze Boss and the Tier 4 key) are unchanged. Only these steps are ours: the ground ({@link PlanetTerrain}), no extra craters
 * (they are in the height map), the biome's surface, the chunk's stored biomes (so clients are sent them), villages of
 * its own people ({@link PlanetVillages}), and what grows in each biome ({@link PlanetFeatures}).
 */
public class ValierCeresChunkProvider extends galaxyspace.SolarSystem.planets.ceres.dimension.ChunkProviderCeres {

    private final World world;
    private final long seed;
    private final PlanetTerrain terrain;
    private final PlanetVillages.Gen villages = new PlanetVillages.Gen(Planet.CERES);
    private final Random rand = new Random();

    public ValierCeresChunkProvider(World world, long seed, boolean features) {
        super(world, seed, features);
        this.world = world;
        this.seed = seed;
        this.terrain = new PlanetTerrain(world, seed, Planet.CERES);
    }

    public PlanetTerrain terrain() {
        return terrain;
    }

    @Override
    public void generateTerrain(int cx, int cz, Block[] ids, byte[] meta) {
        terrain.rock(cx, cz, ids, meta);
    }

    @Override
    public void createCraters(int cx, int cz, Block[] ids, byte[] meta) {}

    @Override
    public void replaceBlocksForBiome(int cx, int cz, Block[] ids, byte[] meta, BiomeGenBase[] biomes) {
        terrain.surface(cx, cz, ids, meta);
    }

    @Override
    public void onChunkProvide(int cx, int cz, Block[] ids, byte[] meta) {
        super.onChunkProvide(cx, cz, ids, meta);
        villages.provide(this, world, cx, cz, ids);
    }

    @Override
    public Chunk provideChunk(int cx, int cz) {
        Chunk chunk = super.provideChunk(cx, cz);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) chunk.getBiomeGenForWorldCoords(x, z, terrain.manager());
        return chunk;
    }

    @Override
    public void populate(IChunkProvider provider, int cx, int cz) {
        super.populate(provider, cx, cz);
        rand.setSeed(seed ^ (cx * 0x9E3779B97F4A7C15L + cz * 0xC2B2AE3D27D4EB4FL));
        villages.place(world, rand, cx, cz);
        BiomeGenBase g = terrain.manager().getBiomeGenAt((cx << 4) + 16, (cz << 4) + 16);
        if (g instanceof PlanetBiome) PlanetFeatures.populate(world, terrain, Planet.CERES, (PlanetBiome) g, cx, cz, rand);
        PlanetBosses.populate(world, Planet.CERES, cx, cz, rand); // 2.10.0: the Brine Ancient's lairs
    }

    @Override
    public void recreateStructures(int cx, int cz) {
        super.recreateStructures(cx, cz);
        villages.provide(this, world, cx, cz, null);
    }
}
