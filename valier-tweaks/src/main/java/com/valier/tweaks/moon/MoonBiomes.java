package com.valier.tweaks.moon;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import com.valier.tweaks.TweaksConfig;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.Loader;

/**
 * The Moon's biomes (2.6.0). They are made on both sides whenever Galacticraft is loaded and their IDs are free, so a
 * player's F3 names them; the new terrain itself is the server's {@code moonBiomes} setting (off by default).
 */
public final class MoonBiomes {

    public static final String[] NAMES = { "Silverwood Forest", "Glowcap Jungle", "Starbloom Meadows", "Crystal Grove",
        "Mare Lakes", "Moss Craters", "Rille Gardens", "Frost Hollows", "Highland Peaks", "Barren Regolith" };
    public static MoonBiome[] all = new MoonBiome[0];
    public static MoonBiome forest, glowcap, meadows, crystal, lakes, mossCraters, rilleGardens, frost, peaks, barren;
    private static boolean made;

    private MoonBiomes() {}

    /** The new terrain is used: the setting is on and every biome was made. */
    public static boolean active() {
        return TweaksConfig.moonBiomes && made;
    }

    public static boolean made() {
        return made;
    }

    /** At init: make the ten biomes, if Galacticraft is loaded and every ID is free. */
    public static void make() {
        boolean gc = Loader.isModLoaded("GalacticraftCore");
        // 2.8.0: the dev client's biome-colour scene makes them without Galacticraft (only to show their colours)
        if (!gc && !"biomes".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"))) return;
        int[] ids = TweaksConfig.moonBiomeIds;
        BiomeGenBase[] list = BiomeGenBase.getBiomeGenArray();
        List<String> taken = new ArrayList<>();
        for (int i = 0; i < NAMES.length; i++) {
            int id = i < ids.length ? ids[i] : -1;
            if (id < 0 || id >= list.length) taken.add(NAMES[i] + " " + id + " (out of range 0-" + (list.length - 1) + ")");
            else if (list[id] != null) taken.add(NAMES[i] + " " + id + " (taken by " + list[id].biomeName + ")");
            for (int k = 0; k < i; k++) if (ids[k] == id) taken.add(NAMES[i] + " " + id + " (twice)");
        }
        if (!taken.isEmpty()) {
            StringBuilder free = new StringBuilder();
            for (int id = 40, n = 0; id < list.length && n < 16; id++) if (list[id] == null) {
                free.append(n++ == 0 ? "" : ", ").append(id);
            }
            ValierTweaks.LOG.error("Moon biomes are off: biome IDs " + taken + " can't be used (set moonBiomeIds in "
                + "valiertweaks.cfg; some free IDs: " + free + ")");
            return;
        }
        MoonBiome.Surface grass = MoonBiome.Surface.GRASS, moss = MoonBiome.Surface.MOSS, turf = MoonBiome.Surface.TURF;
        // id, name, map colour, weight, life, top, base, hills, peaks, rille, basin, craters, crater size, depth, rim, ice
        forest = new MoonBiome(ids[0], NAMES[0], 0x6FA8C8, 16, MoonBiome.Life.FOREST, grass, 65, 6, 0, 0, 0, 0.8, 0.8, 1.0, 1.0, false);
        glowcap = new MoonBiome(ids[1], NAMES[1], 0x8A6FD0, 10, MoonBiome.Life.GLOWCAP, moss, 63, 5, 0, 0, 0, 0.6, 1.0, 1.0, 1.0, false);
        meadows = new MoonBiome(ids[2], NAMES[2], 0x9FD8B0, 16, MoonBiome.Life.MEADOW, grass, 64, 4, 0, 0, 0, 0.4, 0.8, 0.7, 0.8, false);
        crystal = new MoonBiome(ids[3], NAMES[3], 0x7FD8E8, 6, MoonBiome.Life.CRYSTAL, grass, 63, 3, 0, 0, 0, 0.8, 1.0, 1.0, 1.0, false);
        lakes = new MoonBiome(ids[4], NAMES[4], 0x3A4A68, 12, MoonBiome.Life.LAKES, MoonBiome.Surface.MARE, 54, 2, 0, 0, 0.35, 0.3, 1.0, 0.8, 0.8, false);
        mossCraters = new MoonBiome(ids[5], NAMES[5], 0x6E9A86, 12, MoonBiome.Life.MOSS_CRATERS, moss, 63, 3, 0, 0, 0, 3.0, 1.6, 1.1, 1.8, false);
        rilleGardens = new MoonBiome(ids[6], NAMES[6], 0x5E9A6A, 9, MoonBiome.Life.RILLE_GARDEN, grass, 70, 4, 0, 1, 0, 0.6, 1.0, 1.0, 1.0, false);
        frost = new MoonBiome(ids[7], NAMES[7], 0xB8D8F0, 6, MoonBiome.Life.FROST, turf, 60, 3, 0, 0, 1, 1.2, 1.3, 1.6, 1.0, true);
        peaks = new MoonBiome(ids[8], NAMES[8], 0xE0E0E0, 9, MoonBiome.Life.PEAKS, grass, 72, 10, 78, 0, 0, 0.5, 0.8, 1.0, 1.0, false);
        barren = new MoonBiome(ids[9], NAMES[9], 0xB8B8B8, 4, MoonBiome.Life.BARREN, turf, 64, 7, 0, 0, 0, 1.6, 0.7, 1.0, 1.0, false);
        all = new MoonBiome[] { forest, glowcap, meadows, crystal, lakes, mossCraters, rilleGardens, frost, peaks, barren };
        // 2.8.0: grass, foliage and water colours (client side; blended across edges, see BiomeTints)
        forest.colours(0xD8E4FF, 0xE0E8FF, 0x90B8F0); // silver-blue Silverwood
        glowcap.colours(0xF098FF, 0xE888FF, 0xB060E0); // violet
        meadows.colours(0xFFF070, 0xFFE878, 0x60D090); // gold-green Starbloom Meadows
        crystal.colours(0x98FFFF, 0x90F8FF, 0x40E0F0); // cyan
        lakes.colours(0x8C9C9C, 0x90A8A0, 0x1A2440); // ink-dark Mare Lakes water
        mossCraters.colours(0xA8FFD0, 0xA0F0C0, 0x40A080); // teal moss
        rilleGardens.colours(0xFFFFFF, 0xF0FFF0, 0x3F76E4); // the art's own lush green
        frost.colours(0xE8FAFF, 0xE0F8FF, 0xC0F0FF); // pale cyan Frost Hollows
        peaks.colours(0xD0D8E8, 0xD0D8E8, 0x7090C0);
        barren.colours(0xC8B898, 0xC8B890, 0x808070);
        if (gc) Gc.link(all);
        BiomeDictionary.Type cold = BiomeDictionary.Type.COLD, magic = BiomeDictionary.Type.MAGICAL;
        BiomeDictionary.registerBiomeType(forest, cold, magic, BiomeDictionary.Type.FOREST, BiomeDictionary.Type.LUSH);
        BiomeDictionary.registerBiomeType(glowcap, cold, magic, BiomeDictionary.Type.MUSHROOM, BiomeDictionary.Type.JUNGLE, BiomeDictionary.Type.LUSH);
        BiomeDictionary.registerBiomeType(meadows, cold, magic, BiomeDictionary.Type.PLAINS);
        BiomeDictionary.registerBiomeType(crystal, cold, magic, BiomeDictionary.Type.SPARSE);
        BiomeDictionary.registerBiomeType(lakes, cold, magic, BiomeDictionary.Type.WET, BiomeDictionary.Type.RIVER);
        BiomeDictionary.registerBiomeType(mossCraters, cold, magic, BiomeDictionary.Type.HILLS);
        BiomeDictionary.registerBiomeType(rilleGardens, cold, magic, BiomeDictionary.Type.LUSH);
        BiomeDictionary.registerBiomeType(frost, cold, magic, BiomeDictionary.Type.SNOWY);
        BiomeDictionary.registerBiomeType(peaks, cold, BiomeDictionary.Type.MOUNTAIN, BiomeDictionary.Type.SPARSE);
        BiomeDictionary.registerBiomeType(barren, cold, BiomeDictionary.Type.DRY, BiomeDictionary.Type.DEAD, BiomeDictionary.Type.WASTELAND);
        made = true;
        ValierTweaks.LOG.info("Moon biomes made, IDs " + java.util.Arrays.toString(ids) + "; new Moon terrain "
            + (TweaksConfig.moonBiomes ? "on" : "off (moonBiomes=false)"));
    }

    /** At server start: the biomes still hold their IDs (a later mod could have written over one). */
    public static void checkIds() {
        if (!made) return;
        for (MoonBiome b : all) if (BiomeGenBase.getBiomeGenArray()[b.biomeID] != b) {
            made = false;
            ValierTweaks.LOG.error("Moon biomes are off: biome ID " + b.biomeID + " (" + b.biomeName + ") was taken by "
                + BiomeGenBase.getBiomeGenArray()[b.biomeID] + "; set moonBiomeIds in valiertweaks.cfg");
            return;
        }
    }

    /** Galacticraft's classes, only touched when it is loaded. */
    static final class Gc {

        static void link(MoonBiome[] all) {
            BiomeGenBase flat = micdoodle8.mods.galacticraft.core.world.gen.BiomeGenBaseMoon.moonFlat;
            for (MoonBiome b : all) b.copySpawns(flat);
            // Moon villages: Galacticraft's list is fixed-size, so it's replaced by a copy with the two open biomes.
            List<BiomeGenBase> villages = new ArrayList<>(
                micdoodle8.mods.galacticraft.core.world.gen.MapGenVillageMoon.villageSpawnBiomes);
            villages.add(meadows);
            villages.add(barren);
            micdoodle8.mods.galacticraft.core.world.gen.MapGenVillageMoon.villageSpawnBiomes = villages;
        }
    }
}
