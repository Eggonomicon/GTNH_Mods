package com.valier.tweaks.planet;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

/**
 * 2.11.0: Enceladus's terrain with biomes, as Ganymede's ({@link ValierGanymedeChunkProvider}). Its own generator still runs it all, in its
 * order, so its caves, dungeon, ore decorator and GregTech's ores are unchanged; only the ground, the surface, the stored biomes, villages,
 * its new dungeon and what grows are ours.
 */
public class ValierEnceladusChunkProvider extends galaxyspace.SolarSystem.moons.enceladus.dimension.ChunkProviderEnceladus {

    private final World world;
    private final long seed;
    private final PlanetTerrain terrain;
    final VaultDungeon vault = VaultDungeon.of("enceladus");
    private final PlanetVillages.Gen villages = new PlanetVillages.Gen(Planet.ENCELADUS);
    private final Random rand = new Random();

    public ValierEnceladusChunkProvider(World world, long seed, boolean features) {
        super(world, seed, features);
        this.world = world;
        this.seed = seed;
        this.terrain = new PlanetTerrain(world, seed, Planet.ENCELADUS);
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
        if (vault != null) vault.carve(world, chunk);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) chunk.getBiomeGenForWorldCoords(x, z, terrain.manager());
        return chunk;
    }

    @Override
    public void populate(IChunkProvider provider, int cx, int cz) {
        super.populate(provider, cx, cz);
        rand.setSeed(seed ^ (cx * 0x9E3779B97F4A7C15L + cz * 0xC2B2AE3D27D4EB4FL));
        villages.place(world, rand, cx, cz);
        if (vault != null) vault.handleTileEntities(rand);
        PlanetBosses.populate(world, Planet.ENCELADUS, cx, cz, rand);
        BiomeGenBase g = terrain.manager().getBiomeGenAt((cx << 4) + 16, (cz << 4) + 16);
        if (g instanceof PlanetBiome) PlanetFeatures.populate(world, terrain, Planet.ENCELADUS, (PlanetBiome) g, cx, cz, rand);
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
