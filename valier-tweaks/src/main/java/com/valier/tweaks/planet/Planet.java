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
    public static final Planet[] ALL = { MARS, PHOBOS, DEIMOS, CERES, EUROPA, GANYMEDE, CALLISTO, ROSS128B };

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
