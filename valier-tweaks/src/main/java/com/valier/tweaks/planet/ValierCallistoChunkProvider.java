package com.valier.tweaks.planet;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

/**
 * 2.10.0: Callisto's terrain with biomes, as Phobos' ({@link ValierPhobosChunkProvider}). GalaxySpace's Callisto generator still runs it all, in its order, so its ore decorator and GregTech's ores are unchanged. Only these steps are ours: the ground ({@link PlanetTerrain}), no extra craters
 * (they are in the height map), the biome's surface, the chunk's stored biomes (so clients are sent them), villages of
 * its own people ({@link PlanetVillages}), and what grows in each biome ({@link PlanetFeatures}).
 */
public class ValierCallistoChunkProvider extends galaxyspace.SolarSystem.moons.callisto.dimension.ChunkProviderCallisto {

    private final World world;
    private final long seed;
    private final PlanetTerrain terrain;
    final VaultDungeon vault = new VaultDungeon(2, 25);
    private final PlanetVillages.Gen villages = new PlanetVillages.Gen(Planet.CALLISTO);
    private final Random rand = new Random();

    public ValierCallistoChunkProvider(World world, long seed, boolean features) {
        super(world, seed, features);
        this.world = world;
        this.seed = seed;
        this.terrain = new PlanetTerrain(world, seed, Planet.CALLISTO);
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
        PlanetBosses.populate(world, Planet.CALLISTO, cx, cz, rand);
        BiomeGenBase g = terrain.manager().getBiomeGenAt((cx << 4) + 16, (cz << 4) + 16);
        if (g instanceof PlanetBiome) PlanetFeatures.populate(world, terrain, Planet.CALLISTO, (PlanetBiome) g, cx, cz, rand);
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
