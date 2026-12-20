package com.valier.tweaks.planet;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

/**
 * 2.13.0: Seth's terrain with biomes, as band III's: Amun-Ra's own generator still runs it all (its world generators, ores and
 * GregTech's ores); only the ground, the surface, the stored biomes and what grows are ours.
 */
public class ValierSethChunkProvider extends de.katzenpapst.amunra.world.seth.SethChunkProvider {

    private final World world;
    private final long seed;
    private final PlanetTerrain terrain;
    final VaultDungeon vault = VaultDungeon.of("seth");
    private final PlanetVillages.Gen villages = new PlanetVillages.Gen(Planet.SETH);
    private final Random rand = new Random();

    public ValierSethChunkProvider(World world, long seed, boolean features) {
        super(world, seed, features);
        this.world = world;
        this.seed = seed;
        this.terrain = new PlanetTerrain(world, seed, Planet.SETH);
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
        BandFour.sethIce(terrain, cx, cz, ids, meta);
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
        PlanetBosses.populate(world, Planet.SETH, cx, cz, rand);
        BiomeGenBase g = terrain.manager().getBiomeGenAt((cx << 4) + 16, (cz << 4) + 16);
        if (g instanceof PlanetBiome) PlanetFeatures.populate(world, terrain, Planet.SETH, (PlanetBiome) g, cx, cz, rand);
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
