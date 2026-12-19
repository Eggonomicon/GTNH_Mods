package com.valier.tweaks.moon;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;

/**
 * One of the Moon's biomes (2.6.0). It carries the terrain numbers {@link ValierMoonChunkProvider} blends, and the
 * same mob lists as Galacticraft's one Moon biome, so evolved mobs spawn as before.
 */
public final class MoonBiome extends BiomeGenBase {

    /** Top block: moon turf, dark mare regolith, or lunar moss. */
    public enum Surface {
        TURF,
        MARE,
        MOSS
    }

    /** Ground height, rolling hills, mountain height, rilles (0 or 1) and basins (0 or 1). */
    public final double base, hills, peaks, rille, basin;
    /** Craters: how many, how big, how deep, how high the rim. */
    public final double craters, craterSize, craterDepth, rim;
    public final Surface surface;
    /** Shadowed Basins: packed ice fills the low ground up to {@link ValierMoonChunkProvider#ICE_TOP}. */
    public final boolean ice;
    /** Starglass Fields and Moonbloom Hollows: the two rare fantasy biomes. */
    public final boolean starglass, moonbloom;
    public final int weight;

    MoonBiome(int id, String name, int color, int weight, double base, double hills, double peaks, double rille,
        double basin, double craters, double craterSize, double craterDepth, double rim, Surface surface, boolean ice,
        boolean starglass, boolean moonbloom) {
        super(id);
        setBiomeName(name);
        setColor(color);
        setDisableRain();
        this.weight = weight;
        this.base = base;
        this.hills = hills;
        this.peaks = peaks;
        this.rille = rille;
        this.basin = basin;
        this.craters = craters;
        this.craterSize = craterSize;
        this.craterDepth = craterDepth;
        this.rim = rim;
        this.surface = surface;
        this.ice = ice;
        this.starglass = starglass;
        this.moonbloom = moonbloom;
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

    @Override
    public float getSpawningChance() {
        return 0.1F; // as Galacticraft's Moon biome
    }
}
