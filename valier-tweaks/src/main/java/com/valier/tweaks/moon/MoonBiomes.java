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

    public static final String[] NAMES = { "Lunar Highlands", "Mare", "Crater Fields", "Rilles", "Highland Peaks",
        "Shadowed Basins", "Starglass Fields", "Moonbloom Hollows" };
    public static MoonBiome[] all = new MoonBiome[0];
    public static MoonBiome highlands, mare, craterFields, rilles, peaks, basins, starglass, moonbloom;
    private static boolean made;

    private MoonBiomes() {}

    /** The new terrain is used: the setting is on and every biome was made. */
    public static boolean active() {
        return TweaksConfig.moonBiomes && made;
    }

    public static boolean made() {
        return made;
    }

    /** At init: make the eight biomes, if Galacticraft is loaded and every ID is free. */
    public static void make() {
        if (!Loader.isModLoaded("GalacticraftCore")) return;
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
        MoonBiome.Surface turf = MoonBiome.Surface.TURF;
        // id, name, map colour, weight, base, hills, peaks, rille, basin, craters, crater size, depth, rim, top, ice, starglass, moonbloom
        highlands = new MoonBiome(ids[0], NAMES[0], 0xB8B8B8, 30, 64, 7, 0, 0, 0, 1.6, 0.7, 1.0, 1.0, turf, false, false, false);
        mare = new MoonBiome(ids[1], NAMES[1], 0x4A4A50, 20, 59, 1.5, 0, 0, 0, 0.3, 1.0, 0.8, 0.8, MoonBiome.Surface.MARE, false, false, false);
        craterFields = new MoonBiome(ids[2], NAMES[2], 0x9A9A9A, 15, 63, 3, 0, 0, 0, 3.0, 1.6, 1.1, 1.8, turf, false, false, false);
        rilles = new MoonBiome(ids[3], NAMES[3], 0x8C8C8C, 12, 68, 4, 0, 1, 0, 0.6, 1.0, 1.0, 1.0, turf, false, false, false);
        peaks = new MoonBiome(ids[4], NAMES[4], 0xE0E0E0, 12, 72, 10, 78, 0, 0, 0.5, 0.8, 1.0, 1.0, turf, false, false, false);
        basins = new MoonBiome(ids[5], NAMES[5], 0x5A6A80, 5, 60, 3, 0, 0, 1, 1.2, 1.3, 1.6, 1.0, turf, true, false, false);
        starglass = new MoonBiome(ids[6], NAMES[6], 0x7FD8E8, 3, 62, 3, 0, 0, 0, 0.8, 1.0, 1.0, 1.0, turf, false, true, false);
        moonbloom = new MoonBiome(ids[7], NAMES[7], 0x9A86C8, 3, 57, 4, 0, 0, 0, 0.6, 1.2, 1.0, 1.0, MoonBiome.Surface.MOSS, false, false, true);
        all = new MoonBiome[] { highlands, mare, craterFields, rilles, peaks, basins, starglass, moonbloom };
        Gc.link(all);
        for (MoonBiome b : all) {
            BiomeDictionary.registerBiomeType(b, BiomeDictionary.Type.COLD, BiomeDictionary.Type.DRY, BiomeDictionary.Type.DEAD);
            if (b.starglass || b.moonbloom) BiomeDictionary.registerBiomeType(b, BiomeDictionary.Type.MAGICAL);
        }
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
            // Moon villages: Galacticraft's list is fixed-size, so it's replaced by a copy with the two plain biomes.
            List<BiomeGenBase> villages = new ArrayList<>(
                micdoodle8.mods.galacticraft.core.world.gen.MapGenVillageMoon.villageSpawnBiomes);
            villages.add(highlands);
            villages.add(mare);
            micdoodle8.mods.galacticraft.core.world.gen.MapGenVillageMoon.villageSpawnBiomes = villages;
        }
    }
}
