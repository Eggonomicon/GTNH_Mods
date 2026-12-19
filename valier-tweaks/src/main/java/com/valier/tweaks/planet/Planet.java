package com.valier.tweaks.planet;

import net.minecraft.block.Block;

/**
 * 2.9.0: one of the planets that gets living biomes after the Moon: Mars, Phobos and Deimos. It holds the world's
 * dimension, its biomes (made by {@link PlanetBiomes}), its terrain limits, and its own rock, dirt and turf (from
 * Galacticraft or GalaxySpace, linked when they are loaded). GregTech's ores on each form only in that rock, so
 * {@link PlanetTerrain} keeps everything under the top 4 blocks as it.
 */
public final class Planet {

    public static final Planet MARS = new Planet("mars", "Mars", 29, 52, 84, 0x4D415253L);
    public static final Planet PHOBOS = new Planet("phobos", "Phobos", 38, 40, 62, 0x50484F42L);
    public static final Planet DEIMOS = new Planet("deimos", "Deimos", 40, 40, 66, 0x4445494DL);
    public static final Planet[] ALL = { MARS, PHOBOS, DEIMOS };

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
}
