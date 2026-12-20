package com.valier.tweaks.planet;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

/**
 * 2.9.0: one of the worlds that gets living biomes after the Moon: Mars, Phobos and Deimos; from 2.10.0 the band I
 * worlds too (Ceres, Europa, Ganymede, Callisto, Ross 128 b). It holds the world's dimension, its biomes (made by
 * {@link PlanetBiomes}), its terrain limits, and its own rock, dirt and turf (from Galacticraft or GalaxySpace, linked
 * when they are loaded). GregTech's ores on each form only in that rock, so {@link PlanetTerrain} keeps everything
 * under the top 4 blocks as it. From 2.10.0 it also holds what used to be written out per world: its people, its
 * village palette, what its wet biomes fill with, and its floating islands.
 */
public final class Planet {

    /** The world's people (a Galacticraft alien villager subclass), made for its villages. */
    public interface People {

        Entity make(World w);
    }

    public static final Planet MARS = new Planet("mars", "Mars", 29, 52, 84, 0x4D415253L);
    public static final Planet PHOBOS = new Planet("phobos", "Phobos", 38, 40, 62, 0x50484F42L);
    public static final Planet DEIMOS = new Planet("deimos", "Deimos", 40, 40, 66, 0x4445494DL);
    // 2.10.0: band I. Ceres' GalaxySpace dungeon is at y 30, as Mars' is, so its ground stays above 52.
    public static final Planet CERES = new Planet("ceres", "Ceres", 42, 52, 80, 0x43455245L);
    public static final Planet EUROPA = new Planet("europa", "Europa", 35, 40, 70, 0x4555524FL);
    public static final Planet GANYMEDE = new Planet("ganymede", "Ganymede", 43, 40, 66, 0x47414E59L);
    public static final Planet CALLISTO = new Planet("callisto", "Callisto", 45, 40, 66, 0x43414C4CL);
    /** Ross 128 b keeps vanilla's terrain and biome map; its six biomes go into that map ({@link PlanetRoss}). */
    public static final Planet ROSS128B = new Planet("ross128b", "Ross 128 b", 64, 0, 63, 0x524F5353L);
    // 2.11.0: band II. Io, Enceladus and Proteus keep GalaxySpace's dungeons (deep, as Ceres'), so their ground stays above 52.
    public static final Planet IO = new Planet("io", "Io", 36, 52, 66, 0x494F2020L);
    public static final Planet MERCURY = new Planet("mercury", "Mercury", 37, 40, 66, 0x4D455243L);
    public static final Planet VENUS = new Planet("venus", "Venus", 39, 40, 66, 0x56454E55L);
    public static final Planet ENCELADUS = new Planet("enceladus", "Enceladus", 41, 52, 68, 0x454E4345L);
    public static final Planet TITAN = new Planet("titan", "Titan", 44, 0, 64, 0x54495441L);
    public static final Planet OBERON = new Planet("oberon", "Oberon", 46, 40, 66, 0x4F424552L);
    public static final Planet MIRANDA = new Planet("miranda", "Miranda", 86, 40, 66, 0x4D495241L);
    public static final Planet ROSS128BA = new Planet("ross128ba", "Ross 128 ba", 63, 40, 66, 0x524F5342L);
    public static final Planet PROTEUS = new Planet("proteus", "Proteus", 47, 52, 66, 0x50524F54L);
    public static final Planet TRITON = new Planet("triton", "Triton", 48, 40, 66, 0x54524954L);
    public static final Planet[] BAND2 = { IO, MERCURY, VENUS, ENCELADUS, TITAN, OBERON, MIRANDA, ROSS128BA, PROTEUS, TRITON };
    // 2.12.0: band III, GalaxySpace's far worlds. Pluto keeps its GalaxySpace dungeon (deep, as Io's), so its ground stays above 52; T Ceti E's sea is at 110.
    public static final Planet MAKEMAKE = new Planet("makemake", "Makemake", 25, 40, 66, 0x4D414B45L);
    public static final Planet PLUTO = new Planet("pluto", "Pluto", 49, 52, 66, 0x504C5554L);
    public static final Planet HAUMEA = new Planet("haumea", "Haumea", 83, 40, 66, 0x4841554DL);
    public static final Planet ACENTAURI = new Planet("acentauri", "Alpha Centauri Bb", 31, 40, 66, 0x41434542L);
    public static final Planet BARNARDA_E = new Planet("barnardae", "Barnarda E", 81, 40, 66, 0x42415245L);
    public static final Planet BARNARDA_F = new Planet("barnardaf", "Barnarda F", 82, 40, 66, 0x42415246L);
    public static final Planet VEGA_B = new Planet("vegab", "Vega B", 84, 40, 66, 0x56454742L);
    public static final Planet TCETI_E = new Planet("tcetie", "T Ceti E", 85, 0, 110, 0x54434554L);
    public static final Planet[] BAND3 = { MAKEMAKE, PLUTO, HAUMEA, ACENTAURI, BARNARDA_E, BARNARDA_F, VEGA_B, TCETI_E };
    // 2.13.0: Amun-Ra's worlds (band III, rocket tier 9). Seth's sea is at 120, under its ice.
    public static final Planet NEPER = new Planet("neper", "Neper", 90, 30, 48, 0x4E455045L);
    public static final Planet MAAHES = new Planet("maahes", "Maahes", 91, 36, 53, 0x4D414148L);
    public static final Planet ANUBIS = new Planet("anubis", "Anubis", 92, 40, 66, 0x414E5542L);
    public static final Planet HORUS = new Planet("horus", "Horus", 93, 32, 56, 0x484F5255L);
    public static final Planet SETH = new Planet("seth", "Seth", 94, 0, 120, 0x53455448L);
    public static final Planet[] AMUNRA = { NEPER, MAAHES, ANUBIS, HORUS, SETH };
    public static final Planet[] ALL = { MARS, PHOBOS, DEIMOS, CERES, EUROPA, GANYMEDE, CALLISTO, ROSS128B, IO, MERCURY, VENUS, ENCELADUS, TITAN,
        OBERON, MIRANDA, ROSS128BA, PROTEUS, TRITON, MAKEMAKE, PLUTO, HAUMEA, ACENTAURI, BARNARDA_E, BARNARDA_F, VEGA_B, TCETI_E,
        NEPER, MAAHES, ANUBIS, HORUS, SETH };

    public final String key, title;
    public final int dim;
    /** The ground never goes below floor (Mars: its dungeon, y 30 to about 41, stays buried); low ground of a wet
     * biome fills to waterTop. */
    public final int floor, waterTop;
    final long salt;

    public PlanetBiome[] all = new PlanetBiome[0];
    PlanetBiome fallback;
    boolean made, enabled;
    int size = 7;
    Block rock, dirt, turf;
    int rockMeta, dirtMeta, turfMeta;
    /** What a wet biome's low ground fills with (Mars: packed ice). */
    Block wetBlock = Blocks.water;
    /** Floating islands: the biome they hang over (null: none), their turf and their body (null: the planet's rock). */
    PlanetBiome.Life islands;
    Block islandTop, islandBody;
    int islandTopMeta, islandBodyMeta;
    /** Village palette: what Galacticraft's tin walls, logs, planks and glass become (null: kept). */
    Block wall, log, planks, glass;
    int wallMeta;
    People people;

    private Planet(String key, String title, int dim, int floor, int waterTop, long salt) {
        this.key = key;
        this.title = title;
        this.dim = dim;
        this.floor = floor;
        this.waterTop = waterTop;
        this.salt = salt;
    }

    /** The new terrain is used: the setting is on and every biome was made. */
    public boolean active() {
        return enabled && made;
    }

    public boolean made() {
        return made;
    }

    public static Planet of(int dim) {
        for (Planet p : ALL) if (p.dim == dim) return p;
        return null;
    }

    public PlanetBiome biome(String name) {
        for (PlanetBiome b : all) if (b.biomeName.equalsIgnoreCase(name)) return b;
        return null;
    }

    Planet palette(Block wall, int wallMeta, Block log, Block planks, Block glass) {
        this.wall = wall;
        this.wallMeta = wallMeta;
        this.log = log;
        this.planks = planks;
        this.glass = glass;
        return this;
    }
}
