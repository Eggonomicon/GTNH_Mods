package com.valier.tweaks.planet;

import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;

import com.valier.tweaks.moon.BiomeTints;

/**
 * 2.9.0: one biome of Mars, Phobos or Deimos (2.10.0: or a band I world). Like the Moon's ({@link com.valier.tweaks.moon.MoonBiome}) it carries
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
        MONOLITHS,
        // 2.10.0: Ceres
        REGOLITH_PLAINS,
        CERES_HIGHLANDS,
        LANDSLIDE_LOBES,
        SALTGLOW,
        MUDFROST,
        SALTSPIRE,
        GEODE_HOLLOW,
        // Europa
        LINEAE,
        CHAOS,
        GEYSER_FIELDS,
        RIME_DUNES,
        RIMEGLASS,
        BRINE_POOLS,
        DOUBLE_RIDGES,
        ABYSSAL_WINDOWS,
        DROWNED_SPIRES,
        // Ganymede
        GROOVE_TERRAIN,
        DARK_REGIO,
        RAY_CRATERS,
        AURORA_STEPPE,
        LODESTONE_THICKET,
        PALIMPSEST,
        FLOATING_LODESTONES,
        HALL_OF_CURRENTS,
        // Callisto
        CRATERFIELD,
        DUST_SLUMP,
        RING_BASIN,
        FROST_PINNACLES,
        OLD_MOSS,
        STILLWOOD,
        ELDER_CAIRNS,
        // Ross 128 b (vanilla terrain)
        REDLIGHT,
        COPPERLEAF,
        EMBER_STEPPE,
        DIMROOT,
        FLARESCAR,
        STARWELL,
        // 2.11.0: band II
        IO_SULPHUR,
        IO_ASH,
        IO_LAVA_BASINS,
        IO_PLUMES,
        IO_BRIMCAP,
        IO_RIFTS,
        IO_SALT_FROST,
        IO_EMBER_CHOIR,
        IO_GLASSFIRE,
        MER_SCORCHED,
        MER_CALORIS,
        MER_SCARPS,
        MER_HOLLOWS,
        MER_TWILIGHT,
        MER_IRON_GLASS,
        MER_SHADOWFROST,
        MER_SOLAR_FORGE,
        VEN_BASALT,
        VEN_DOMES,
        VEN_TESSERA,
        VEN_HAZE,
        VEN_ACID,
        VEN_CORONA,
        VEN_SCORCHWOOD,
        VEN_THUNDERGLASS,
        VEN_CINDERBLOOM,
        VEN_CALDERA,
        ENC_SNOWGLARE,
        ENC_STRIPES,
        ENC_RIDGES,
        ENC_PLUME_GARDENS,
        ENC_CRYSTALS,
        ENC_BRINE,
        ENC_RINGSHADOW,
        ENC_BREATHING_DEEP,
        TIT_SEAS,
        TIT_DUNES,
        TIT_HAZE,
        TIT_MARSH,
        TIT_CRYOVOLCANO,
        TIT_TARWOOD,
        TIT_RIVERS,
        TIT_LANTERN_MIRE,
        TIT_AMBER,
        TIT_STILL_SEA,
        OBE_DARK_FLOOR,
        OBE_RUSSET,
        OBE_RAYS,
        OBE_MOUNTAIN,
        OBE_DUSKCAP,
        OBE_HOLLOW_CROWN,
        OBE_GLOAMWATER,
        MIR_PATCHWORK,
        MIR_UPLANDS,
        MIR_CHEVRON,
        MIR_RUPES,
        MIR_SHARDGRASS,
        MIR_STITCHED,
        MIR_VEIL_FALLS,
        RBA_REGOLITH,
        RBA_RIDGES,
        RBA_EMBER_CRATERS,
        RBA_PLANETSHINE,
        RBA_CINDER_THORNS,
        RBA_RED_GLASS,
        RBA_HANGING_EMBERS,
        PRO_PHAROS,
        PRO_SOOT,
        PRO_ANGULAR,
        PRO_GLOOMGRASS,
        PRO_SLIMEWELL,
        PRO_GEL_CATHEDRAL,
        PRO_NIGHTROOT,
        TRI_CANTALOUPE,
        TRI_FROST,
        TRI_POLAR_CAP,
        TRI_GEYSERS,
        TRI_FROSTLAKE,
        TRI_RETROGRADE,
        TRI_GLASSHEART,
        TRI_STARFALL,
        // 2.12.0: band III
        MAK_FROST, MAK_DUNES, MAK_EMBER_ICE, MAK_FEATHERFROST, MAK_RUBY, MAK_SKY_EGG,
        PLU_ROSE, PLU_TAN, PLU_GREY, PLU_WHITE, PLU_HEART, PLU_BLADES, PLU_DARK_BELT, PLU_HEARTGLASS, PLU_BARROWS,
        HAU_CRYSTAL, HAU_SPIN, HAU_RED_SPOT, HAU_RINGLIGHT, HAU_SHATTER, HAU_PRISM,
        ACE_WASTES, ACE_FLATS, ACE_SLAG, ACE_FIRETHORN, ACE_MOLTEN, ACE_BRASS, ACE_DRAGONBONE, ACE_SUNWELL,
        BRE_PRESSED, BRE_FOLDS, BRE_FOG, BRE_IRON_FERN, BRE_GOLD_VEIN, BRE_GARDENS, BRE_ANVIL,
        BRF_PALE, BRF_LICHEN, BRF_SHATTERED, BRF_RADIANT, BRF_ENDER, BRF_EYE, BRF_STARBRIDGE,
        VEG_GLARE, VEG_GLASS_DUNES, VEG_SHIMMER, VEG_PRISM_FOREST, VEG_BLUE_FIRE, VEG_MIRROR, VEG_LIGHTFALL, VEG_SPECTRUM,
        TCE_OPEN_SEA, TCE_ISLANDS, TCE_KELP, TCE_REEF, TCE_STORM_COAST, TCE_KELP_MATS, TCE_BAY, TCE_ARCH, TCE_ABYSS,
        // 2.13.0: Amun-Ra
        NEP_MEADOWS, NEP_ORCHARDS, NEP_RIVERS, NEP_CONCRETE, NEP_MOONLIT, NEP_TERRACES, NEP_LOTUS, NEP_HANGING, NEP_STARSEED, NEP_CITY,
        MAA_JUNGLE, MAA_PODS, MAA_BASALT, MAA_BUGS, MAA_GIANT_POD, MAA_MIRE, MAA_BREATHING, MAA_GLOWPOD, MAA_HIVE,
        ANU_DUST, ANU_REGOLITH, ANU_FLOWS, ANU_RIME, ANU_SCARS, ANU_COLD_LIGHT, ANU_MIRROR, ANU_GATE,
        HOR_DUNES, HOR_GLASS, HOR_VOLCANIC, HOR_DELTA, HOR_COLUMNS, HOR_EMBER, HOR_EYE, HOR_LIBRARY,
        SET_SHELF, SET_CORAL, SET_CLAY, SET_CRACKS, SET_CRYSTAL, SET_VENTS, SET_LANTERN, SET_CROWN, SET_DARK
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
        if (planet == Planet.ROSS128B) { // 2.10.0: it has air and weather
            temperature = 0.8F;
            rainfall = 0.4F;
            theBiomeDecorator.treesPerChunk = -999;
            theBiomeDecorator.flowersPerChunk = 0;
            theBiomeDecorator.grassPerChunk = 0;
        } else {
            setDisableRain();
            rainfall = 0F;
        }
    }

    /** 2.10.0: a biome on vanilla terrain (Ross 128 b): its height, spread and top and filler blocks. */
    PlanetBiome vanilla(float root, float variation, Block top, Block filler) {
        rootHeight = root;
        heightVariation = variation;
        topBlock = top;
        fillerBlock = filler;
        return this;
    }

    /** 2.10.0: Ross 128 b decorates through its biomes (vanilla's way): vanilla's lakes, sand and clay, then ours. */
    @Override
    public void decorate(net.minecraft.world.World w, java.util.Random r, int x, int z) {
        super.decorate(w, r, x, z);
        if (planet == Planet.ROSS128B) PlanetFeatures.populate(w, null, planet, this, x >> 4, z >> 4, r);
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
