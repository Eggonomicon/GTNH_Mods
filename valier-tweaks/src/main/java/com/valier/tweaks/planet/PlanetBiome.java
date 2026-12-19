package com.valier.tweaks.planet;

import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;

import com.valier.tweaks.moon.BiomeTints;

/**
 * 2.9.0: one biome of Mars, Phobos or Deimos. Like the Moon's ({@link com.valier.tweaks.moon.MoonBiome}) it carries
 * the terrain numbers {@link PlanetTerrain} blends between biomes, its top block, what grows there ({@link Life}, see
 * {@link PlanetFeatures}), its grass, foliage and water colours, and its world's mob lists (copied from the planet's
 * own one biome, so evolved mobs spawn as before).
 */
public final class PlanetBiome extends BiomeGenBase implements BiomeTints.Tinted {

    /** What grows and stands there: one per biome. */
    public enum Life {
        // Mars
        RUST_DUNES,
        OCHRE_MESAS,
        CRIMSON_SCRUB,
        VALLES_CANYONS,
        DUST_BASINS,
        FROST_CAPS,
        EMBERWOOD,
        OLYMPUS,
        LICHEN_HOLLOWS,
        RIVERBEDS,
        BLOODGLASS,
        SPOREHEART,
        SKYROCK,
        RUINS,
        // Phobos
        GROOVE_PLAINS,
        STICKNEY,
        RUBBLE,
        MARSGLOW,
        SHATTERED_HALO,
        DREAMING_HOLLOW,
        // Deimos
        DUST_MANTLE,
        SHALLOW_BOWLS,
        PALE_FERNLANDS,
        DUSKWILLOW,
        MIRROR_POOLS,
        MONOLITHS
    }

    public final Planet planet;
    public final Life life;
    public final int weight;
    /** Ground height, rolling hills, ridged mountains, shield domes, dunes, grooves. */
    double base, hills, peaks, dome, dunes, grooves;
    /** Canyons (depth in blocks; width as a share of the canyon noise), basins (depth in blocks), mesa terraces (step). */
    double canyon, canyonWidth = 0.03, basin, terrace;
    /** Craters: how many, how big, how deep, how high the rim. */
    double craters = 0.4, craterSize = 1, craterDepth = 1, rim = 1;
    /** Low ground fills with water (1) or packed ice (2) up to the planet's water line; blended, so shores are smooth. */
    double wet;
    /** Top block (null: the planet's own turf), set when the planet's mod is linked. */
    Block top;
    int topMeta;

    PlanetBiome(Planet planet, int id, String name, int color, int weight, Life life) {
        super(id);
        this.planet = planet;
        this.life = life;
        this.weight = weight;
        setBiomeName(name);
        setColor(color);
        setDisableRain();
        rainfall = 0F;
    }

    PlanetBiome land(double base, double hills, double peaks) {
        this.base = base;
        this.hills = hills;
        this.peaks = peaks;
        return this;
    }

    PlanetBiome shape(double dome, double dunes, double grooves, double terrace) {
        this.dome = dome;
        this.dunes = dunes;
        this.grooves = grooves;
        this.terrace = terrace;
        return this;
    }

    PlanetBiome cut(double canyon, double width, double basin) {
        this.canyon = canyon;
        this.canyonWidth = width;
        this.basin = basin;
        return this;
    }

    PlanetBiome craters(double n, double size, double depth, double rim) {
        craters = n;
        craterSize = size;
        craterDepth = depth;
        this.rim = rim;
        return this;
    }

    PlanetBiome wet(double wet) {
        this.wet = wet;
        return this;
    }

    void top(Block b, int meta) {
        top = b;
        topMeta = meta;
    }

    /** The planet's mob lists, copied (they are filled when its biome is made, before ours). */
    void copySpawns(BiomeGenBase from) {
        for (EnumCreatureType type : EnumCreatureType.values()) {
            java.util.List<SpawnListEntry> to = getSpawnableList(type), src = from.getSpawnableList(type);
            if (to == null) continue;
            to.clear();
            if (src != null) to.addAll(src);
        }
        temperature = from.temperature;
    }

    int grassTint = 0xFFFFFF, foliageTint = 0xFFFFFF;

    PlanetBiome colours(int grass, int foliage, int water) {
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
        return 0.1F;
    }
}
