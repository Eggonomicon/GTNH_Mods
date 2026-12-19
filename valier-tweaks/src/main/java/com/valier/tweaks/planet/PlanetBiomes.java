package com.valier.tweaks.planet;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;

import com.valier.tweaks.TweaksConfig;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.planet.PlanetBiome.Life;

import cpw.mods.fml.common.Loader;

/**
 * 2.9.0: the biomes of Mars (14), Phobos (6) and Deimos (6), made on both sides when Galacticraft (and, for the moons,
 * GalaxySpace) is loaded and their IDs are free, so a player's F3 names them. The new terrain on each is the server's
 * own setting (off by default), as the Moon's is.
 */
public final class PlanetBiomes {

    private PlanetBiomes() {}

    /** A biome map for a planet whose world doesn't use one (the self-test's out-of-world generators). */
    static PlanetBiomeMap map(World w, Planet p) {
        return p == Planet.MARS ? new PlanetBiomeMap.Mars(w) : p == Planet.PHOBOS ? new PlanetBiomeMap.Phobos(w) : new PlanetBiomeMap.Deimos(w);
    }

    public static void make() {
        boolean gc = Loader.isModLoaded("GalacticraftCore") && Loader.isModLoaded("GalacticraftMars");
        boolean gs = Loader.isModLoaded("GalaxySpace");
        boolean dev = "biomes".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
        Planet.MARS.enabled = TweaksConfig.marsBiomes;
        Planet.PHOBOS.enabled = TweaksConfig.phobosBiomes;
        Planet.DEIMOS.enabled = TweaksConfig.deimosBiomes;
        for (Planet p : Planet.ALL) p.size = TweaksConfig.planetBiomeSize;
        if (Boolean.getBoolean("valiertweaks.selftest")) { // the pack's biome table, to pick free IDs
            StringBuilder t = new StringBuilder();
            BiomeGenBase[] list = BiomeGenBase.getBiomeGenArray();
            for (int id = 0; id < list.length; id++) if (list[id] != null) t.append(id).append('=').append(list[id].biomeName).append("; ");
            ValierTweaks.LOG.info("Biome IDs in use: " + t);
        }
        if (gc || dev) mars(dev ? devIds(14) : TweaksConfig.marsBiomeIds);
        if (gc && gs || dev) {
            phobos(dev ? devIds(6) : TweaksConfig.phobosBiomeIds);
            deimos(dev ? devIds(6) : TweaksConfig.deimosBiomeIds);
        }
        if (gc) Gc.link(gs);
        for (Planet p : Planet.ALL) if (p.made) ValierTweaks.LOG.info(p.title + " biomes made (" + p.all.length + "); new " + p.title
            + " terrain " + (p.enabled ? "on" : "off (" + p.key + "Biomes=false)"));
    }

    /** The dev client (no EndlessIDs, so 256 biomes): the next n free IDs from 40. */
    private static int[] devIds(int n) {
        BiomeGenBase[] list = BiomeGenBase.getBiomeGenArray();
        int[] ids = new int[n];
        for (int id = 40, k = 0; id < list.length && k < n; id++) if (list[id] == null) ids[k++] = id;
        return ids;
    }

    /** The IDs are free and not used twice (here or by the other planets); else logs why and some free IDs. */
    private static boolean free(Planet p, int[] ids, int n) {
        BiomeGenBase[] list = BiomeGenBase.getBiomeGenArray();
        List<String> taken = new ArrayList<>();
        if (ids.length < n) taken.add(n + " IDs needed, " + ids.length + " given");
        for (int i = 0; i < Math.min(n, ids.length); i++) {
            int id = ids[i];
            if (id < 0 || id >= list.length) taken.add(id + " (out of range 0-" + (list.length - 1) + ")");
            else if (list[id] != null) taken.add(id + " (taken by " + list[id].biomeName + ")");
            for (int k = 0; k < i; k++) if (ids[k] == id) taken.add(id + " (twice)");
        }
        if (taken.isEmpty()) return true;
        StringBuilder spare = new StringBuilder();
        for (int id = 40, k = 0; id < list.length && k < 32; id++) if (list[id] == null) spare.append(k++ == 0 ? "" : ", ").append(id);
        ValierTweaks.LOG.error(p.title + " biomes are off: biome IDs " + taken + " can't be used (set " + p.key + "BiomeIds in "
            + "valiertweaks.cfg; some free IDs: " + spare + ")");
        return false;
    }

    private static PlanetBiome b(Planet p, int[] ids, int i, String name, int map, int weight, Life life) {
        return new PlanetBiome(p, ids[i], name, map, weight, life);
    }

    private static void mars(int[] id) {
        Planet p = Planet.MARS;
        if (!free(p, id, 14)) return;
        PlanetBiome dunes = b(p, id, 0, "Rust Dunes", 0xD07040, 14, Life.RUST_DUNES).land(88, 3, 0).shape(0, 7, 0, 0).craters(0.2, 1, 1, 1)
            .colours(0xE09050, 0xD88848, 0xA05030);
        PlanetBiome mesas = b(p, id, 1, "Ochre Mesas", 0xE09040, 14, Life.OCHRE_MESAS).land(96, 26, 0).shape(0, 0, 0, 1).craters(0.2, 1, 1, 1)
            .colours(0xE8A050, 0xE0A060, 0xB06030);
        PlanetBiome scrub = b(p, id, 2, "Crimson Scrublands", 0xC04030, 14, Life.CRIMSON_SCRUB).land(90, 6, 0).colours(0xD04838, 0xC84040, 0x903028);
        PlanetBiome canyons = b(p, id, 3, "Valles Canyons", 0xA05030, 14, Life.VALLES_CANYONS).land(98, 5, 0).cut(42, 0.09, 0)
            .colours(0xC87850, 0xB070C0, 0x805040);
        PlanetBiome basins = b(p, id, 4, "Dust Basins", 0xC09070, 14, Life.DUST_BASINS).land(84, 2, 0).cut(5, 0.05, 0).craters(0.3, 1, 1, 1)
            .colours(0xC89870, 0xC09070, 0x8A5A30);
        PlanetBiome frost = b(p, id, 5, "Frost Caps", 0xE8F0FF, 14, Life.FROST_CAPS).land(86, 5, 0).cut(0, 0.03, 14).wet(2)
            .colours(0xF0F4FF, 0xE8F0FF, 0xD0E8FF);
        PlanetBiome ember = b(p, id, 6, "Emberwood Forest", 0xE07030, 8, Life.EMBERWOOD).land(92, 6, 0).colours(0xE07838, 0xF09040, 0x907050);
        PlanetBiome olympus = b(p, id, 7, "Olympus Highlands", 0x806050, 8, Life.OLYMPUS).land(100, 8, 0).shape(100, 0, 0, 0)
            .colours(0xA08070, 0xA08070, 0x705048);
        PlanetBiome lichen = b(p, id, 8, "Lichen Hollows", 0x40B0A0, 8, Life.LICHEN_HOLLOWS).land(90, 4, 0).craters(3.0, 1.5, 1.2, 1.6)
            .colours(0x50C8B0, 0x48D0C0, 0x30A0A0);
        PlanetBiome rivers = b(p, id, 9, "Ancient Riverbeds", 0xB08860, 8, Life.RIVERBEDS).land(90, 3, 0).cut(9, 0.06, 0)
            .colours(0xD09060, 0xA0C060, 0x4080A0);
        PlanetBiome blood = b(p, id, 10, "Bloodglass Wastes", 0xB01020, 5, Life.BLOODGLASS).land(92, 4, 0).craters(0.6, 1, 1, 1)
            .colours(0xD03040, 0xE03050, 0xB01020);
        PlanetBiome spore = b(p, id, 11, "Sporeheart Jungle", 0x9040C0, 5, Life.SPOREHEART).land(92, 5, 0).colours(0xC060E0, 0xB050D0, 0x8040A0);
        PlanetBiome sky = b(p, id, 12, "Skyrock Spires", 0x7090B0, 5, Life.SKYROCK).land(98, 4, 0).cut(0, 0.03, 40)
            .colours(0xD08860, 0xC09070, 0x7090B0);
        PlanetBiome ruins = b(p, id, 13, "Ruins of the First Ones", 0xC0A070, 5, Life.RUINS).land(90, 3, 0).colours(0xC8A070, 0xC0A078, 0x807050);
        p.all = new PlanetBiome[] { dunes, mesas, scrub, canyons, basins, frost, ember, olympus, lichen, rivers, blood, spore, sky, ruins };
        p.fallback = basins;
        reg(dunes, Type.HOT, Type.DRY, Type.SANDY);
        reg(mesas, Type.HOT, Type.DRY, Type.MESA);
        reg(scrub, Type.HOT, Type.DRY, Type.PLAINS);
        reg(canyons, Type.DRY, Type.HILLS);
        reg(basins, Type.DRY, Type.WASTELAND);
        reg(frost, Type.COLD, Type.SNOWY);
        reg(ember, Type.FOREST, Type.MAGICAL);
        reg(olympus, Type.MOUNTAIN, Type.DRY);
        reg(lichen, Type.WET, Type.MAGICAL);
        reg(rivers, Type.DRY, Type.RIVER);
        reg(blood, Type.MAGICAL, Type.SPOOKY);
        reg(spore, Type.MUSHROOM, Type.JUNGLE, Type.MAGICAL);
        reg(sky, Type.MAGICAL, Type.MOUNTAIN);
        reg(ruins, Type.DRY, Type.MAGICAL);
        p.made = true;
    }

    private static void phobos(int[] id) {
        Planet p = Planet.PHOBOS;
        if (!free(p, id, 6)) return;
        PlanetBiome grooves = b(p, id, 0, "Groove Plains", 0xA05040, 16, Life.GROOVE_PLAINS).land(72, 3, 0).shape(0, 0, 5, 0)
            .colours(0xC05838, 0xC86040, 0xB08030);
        PlanetBiome stickney = b(p, id, 1, "Stickney Basin", 0xC0A090, 14, Life.STICKNEY).land(74, 2, 0).cut(0, 0.03, 18).craters(0.4, 1, 1, 2.5)
            .colours(0xD8B8A0, 0xD0B098, 0xB08030);
        PlanetBiome rubble = b(p, id, 2, "Rubble Fields", 0x906050, 16, Life.RUBBLE).land(74, 10, 0).craters(0.6, 1, 1, 1)
            .colours(0xB86040, 0xB06848, 0xB08030);
        PlanetBiome thicket = b(p, id, 3, "Marsglow Thicket", 0xD04030, 9, Life.MARSGLOW).land(73, 4, 0).colours(0xE04838, 0xF05040, 0xB08030);
        PlanetBiome halo = b(p, id, 4, "Shattered Halo", 0xC08060, 4, Life.SHATTERED_HALO).land(72, 3, 0).craters(1.5, 2.0, 1.2, 1.5)
            .colours(0xC87858, 0xD08060, 0xB08030);
        PlanetBiome hollow = b(p, id, 5, "Dreaming Hollow", 0x9060E0, 4, Life.DREAMING_HOLLOW).land(70, 3, 0).cut(0, 0.03, 14)
            .colours(0xB070F0, 0xA060E8, 0x8050C0);
        p.all = new PlanetBiome[] { grooves, stickney, rubble, thicket, halo, hollow };
        p.fallback = grooves;
        reg(grooves, Type.DRY, Type.PLAINS);
        reg(stickney, Type.DRY, Type.WASTELAND);
        reg(rubble, Type.DRY, Type.HILLS);
        reg(thicket, Type.FOREST, Type.MAGICAL);
        reg(halo, Type.MAGICAL, Type.SPOOKY);
        reg(hollow, Type.MAGICAL, Type.MUSHROOM);
        p.made = true;
    }

    private static void deimos(int[] id) {
        Planet p = Planet.DEIMOS;
        if (!free(p, id, 6)) return;
        PlanetBiome mantle = b(p, id, 0, "Dust Mantle", 0xD0D0D8, 16, Life.DUST_MANTLE).land(74, 4, 0).colours(0xE0E0E4, 0xD8D8E0, 0xC0D0E0);
        PlanetBiome bowls = b(p, id, 1, "Shallow Bowls", 0xB8C0D0, 14, Life.SHALLOW_BOWLS).land(73, 2, 0).craters(1.2, 1.2, 0.5, 0.6)
            .colours(0xC8D0DC, 0xC0C8D8, 0xC0D0E0);
        PlanetBiome ferns = b(p, id, 2, "Pale Fernlands", 0xE8F0F8, 14, Life.PALE_FERNLANDS).land(76, 9, 0).colours(0xF0F4F8, 0xE8F0F8, 0xC0D0E0);
        PlanetBiome glades = b(p, id, 3, "Duskwillow Glades", 0x8090B0, 9, Life.DUSKWILLOW).land(74, 4, 0).colours(0xA0B0C8, 0x8898B8, 0xC0D0E0);
        PlanetBiome mirror = b(p, id, 4, "Mirror Pools", 0xE0E8FF, 4, Life.MIRROR_POOLS).land(58, 1, 0).cut(0, 0.03, 4).wet(1)
            .colours(0xE0E8F8, 0xD8E0F0, 0xE8F0FF);
        PlanetBiome monoliths = b(p, id, 5, "Whispering Monoliths", 0x404860, 4, Life.MONOLITHS).land(74, 2, 0)
            .colours(0xF8F8FF, 0xE0E8FF, 0xC0D0E0);
        p.all = new PlanetBiome[] { mantle, bowls, ferns, glades, mirror, monoliths };
        p.fallback = mantle;
        reg(mantle, Type.COLD, Type.PLAINS);
        reg(bowls, Type.COLD, Type.WET);
        reg(ferns, Type.COLD, Type.LUSH);
        reg(glades, Type.COLD, Type.FOREST);
        reg(mirror, Type.COLD, Type.WET, Type.MAGICAL);
        reg(monoliths, Type.COLD, Type.MAGICAL, Type.SPOOKY);
        p.made = true;
    }

    private static void reg(PlanetBiome b, Type... types) {
        BiomeDictionary.registerBiomeType(b, types);
    }

    /** At server start: the biomes still hold their IDs. */
    public static void checkIds() {
        for (Planet p : Planet.ALL) {
            if (!p.made) continue;
            for (PlanetBiome b : p.all) if (BiomeGenBase.getBiomeGenArray()[b.biomeID] != b) {
                p.made = false;
                ValierTweaks.LOG.error(p.title + " biomes are off: biome ID " + b.biomeID + " (" + b.biomeName + ") was taken by "
                    + BiomeGenBase.getBiomeGenArray()[b.biomeID] + "; set " + p.key + "BiomeIds in valiertweaks.cfg");
                break;
            }
        }
    }

    /** Galacticraft's and GalaxySpace's classes, only touched when they are loaded. */
    static final class Gc {

        static void link(boolean gs) {
            Planet m = Planet.MARS;
            m.rock = micdoodle8.mods.galacticraft.planets.mars.blocks.MarsBlocks.marsBlock;
            m.rockMeta = 9;
            m.dirt = m.rock;
            m.dirtMeta = 6;
            m.turf = m.rock;
            m.turfMeta = 5;
            List<BiomeGenBase> villages = new ArrayList<>(micdoodle8.mods.galacticraft.core.world.gen.MapGenVillageMoon.villageSpawnBiomes);
            if (m.made) {
                BiomeGenBase flat = micdoodle8.mods.galacticraft.planets.mars.world.gen.BiomeGenBaseMars.marsFlat;
                for (PlanetBiome b : m.all) b.copySpawns(flat);
                m.biome("Crimson Scrublands").top(PlanetBlocks.redMoss, 0);
                m.biome("Lichen Hollows").top(PlanetBlocks.redMoss, 0);
                m.biome("Sporeheart Jungle").top(PlanetBlocks.redMoss, 0);
                m.biome("Emberwood Forest").top(PlanetBlocks.rustGrass, 0);
                m.biome("Ancient Riverbeds").top(PlanetBlocks.rustGrass, 0);
                m.biome("Frost Caps").top(PlanetBlocks.marsFrost, 0);
                m.biome("Dust Basins").top(m.dirt, m.dirtMeta);
                for (String v : new String[] { "Crimson Scrublands", "Dust Basins", "Emberwood Forest" }) villages.add(m.biome(v));
            }
            if (gs) {
                Planet p = Planet.PHOBOS, d = Planet.DEIMOS;
                p.rock = p.dirt = p.turf = galaxyspace.core.register.GSBlocks.PhobosBlocks;
                p.rockMeta = 2;
                p.dirtMeta = 1;
                p.turfMeta = 0;
                d.rock = d.dirt = d.turf = galaxyspace.core.register.GSBlocks.DeimosBlocks;
                d.rockMeta = 1;
                d.dirtMeta = 1;
                d.turfMeta = 0;
                BiomeGenBase space = galaxyspace.core.world.GSBiomeGenBase.SPACE;
                if (p.made) {
                    for (PlanetBiome b : p.all) b.copySpawns(space);
                    for (String g : new String[] { "Groove Plains", "Rubble Fields", "Marsglow Thicket", "Dreaming Hollow" }) p.biome(g).top(PlanetBlocks.phobosGrass, 0);
                    for (String v : new String[] { "Groove Plains", "Stickney Basin" }) villages.add(p.biome(v));
                }
                if (d.made) {
                    for (PlanetBiome b : d.all) b.copySpawns(space);
                    for (String g : new String[] { "Dust Mantle", "Shallow Bowls", "Pale Fernlands", "Duskwillow Glades", "Whispering Monoliths" }) {
                        d.biome(g).top(PlanetBlocks.deimosGrass, 0);
                    }
                    for (String v : new String[] { "Dust Mantle", "Pale Fernlands" }) villages.add(d.biome(v));
                }
            }
            micdoodle8.mods.galacticraft.core.world.gen.MapGenVillageMoon.villageSpawnBiomes = villages;
        }
    }
}
