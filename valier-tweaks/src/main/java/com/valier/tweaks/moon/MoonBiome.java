package com.valier.tweaks.moon;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;

/**
 * One of the Moon's biomes (2.6.0). It carries the terrain numbers {@link ValierMoonChunkProvider} blends, what grows
 * there ({@link Life}, see {@link MoonFeatures}), and the same mob lists as Galacticraft's one Moon biome, so evolved
 * mobs spawn as before.
 */
public final class MoonBiome extends BiomeGenBase implements BiomeTints.Tinted {

    /** Top block: alien grass, lunar moss, dark mare soil, or bare moon turf. */
    public enum Surface {
        GRASS,
        MOSS,
        MARE,
        TURF
    }

    /** What grows and stands on the ground, one per biome. */
    public enum Life {
        FOREST,
        GLOWCAP,
        MEADOW,
        CRYSTAL,
        LAKES,
        MOSS_CRATERS,
        RILLE_GARDEN,
        FROST,
        PEAKS,
        BARREN
    }

    /** Ground height, rolling hills, mountain height, rilles (0 or 1) and basins (0 to 1). */
    public final double base, hills, peaks, rille, basin;
    /** Craters: how many, how big, how deep, how high the rim. */
    public final double craters, craterSize, craterDepth, rim;
    public final Surface surface;
    public final Life life;
    /** Frost Hollows: packed ice fills the low ground up to {@link ValierMoonChunkProvider#ICE_TOP}, not water. */
    public final boolean ice;
    public final int weight;

    MoonBiome(int id, String name, int color, int weight, Life life, Surface surface, double base, double hills,
        double peaks, double rille, double basin, double craters, double craterSize, double craterDepth, double rim,
        boolean ice) {
        super(id);
        setBiomeName(name);
        setColor(color);
        setDisableRain();
        this.weight = weight;
        this.life = life;
        this.surface = surface;
        this.base = base;
        this.hills = hills;
        this.peaks = peaks;
        this.rille = rille;
        this.basin = basin;
        this.craters = craters;
        this.craterSize = craterSize;
        this.craterDepth = craterDepth;
        this.rim = rim;
        this.ice = ice;
        this.rainfall = 0F;
    }

    /** Galacticraft's Moon biome's mob lists, copied (they are filled when it is made, before ours). */
    void copySpawns(BiomeGenBase from) {
        for (EnumCreatureType type : EnumCreatureType.values()) {
            java.util.List<SpawnListEntry> to = getSpawnableList(type), src = from.getSpawnableList(type);
            if (to == null) continue;
            to.clear();
            if (src != null) to.addAll(src);
        }
        this.temperature = from.temperature;
    }

    /** 2.8.0: grass and foliage tints (see {@link BiomeTints}); water colour in {@code waterColorMultiplier}. */
    int grassTint = 0xFFFFFF, foliageTint = 0xFFFFFF;

    MoonBiome colours(int grass, int foliage, int water) {
        grassTint = grass;
        foliageTint = foliage;
        waterColorMultiplier = water;
        return this;
    }

    @Override
    public int grassTint() {
        return grassTint;
    }

    @Override
    public int foliageTint() {
        return foliageTint;
    }

    @Override
    public int getBiomeGrassColor(int x, int y, int z) {
        return grassTint;
    }

    @Override
    public int getBiomeFoliageColor(int x, int y, int z) {
        return foliageTint;
    }

    @Override
    public float getSpawningChance() {
        return 0.1F; // as Galacticraft's Moon biome
    }
}
