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
 * 2.9.0: the biomes of Mars (14), Phobos (6) and Deimos (6), and from 2.10.0 band I's (Ceres 7, Europa 9, Ganymede 8,
 * Callisto 7, Ross 128 b 6), made on both sides when Galacticraft (and, for the moons,
 * GalaxySpace) is loaded and their IDs are free, so a player's F3 names them. The new terrain on each is the server's
 * own setting (off by default), as the Moon's is.
 */
public final class PlanetBiomes {

    private PlanetBiomes() {}

    /** A biome map for a planet whose world doesn't use one (the self-test's out-of-world generators). */
    static PlanetBiomeMap map(World w, Planet p) {
        return new PlanetBiomeMap(w, p);
    }

    public static void make() {
        boolean gc = Loader.isModLoaded("GalacticraftCore") && Loader.isModLoaded("GalacticraftMars");
        boolean gs = Loader.isModLoaded("GalaxySpace");
        boolean dev = "biomes".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
        Planet.MARS.enabled = TweaksConfig.marsBiomes;
        Planet.PHOBOS.enabled = TweaksConfig.phobosBiomes;
        Planet.DEIMOS.enabled = TweaksConfig.deimosBiomes;
        for (Planet p : Planet.ALL) p.size = TweaksConfig.planetBiomeSize;
        // 2.10.0: band I, one switch and one ID list each
        Planet[] band1 = { Planet.CERES, Planet.EUROPA, Planet.GANYMEDE, Planet.CALLISTO, Planet.ROSS128B };
        for (int i = 0; i < band1.length; i++) band1[i].enabled = TweaksConfig.band1Biomes[i];
        Planet.ROSS128B.size = 6; // its patches are swapped into vanilla's map: 256 blocks before zooming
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
        if (gc && gs || dev) {
            ceres(dev ? devIds(7) : TweaksConfig.band1BiomeIds[0]);
            europa(dev ? devIds(9) : TweaksConfig.band1BiomeIds[1]);
            ganymede(dev ? devIds(8) : TweaksConfig.band1BiomeIds[2]);
            callisto(dev ? devIds(7) : TweaksConfig.band1BiomeIds[3]);
        }
        if (Loader.isModLoaded("gregtech") || dev) ross(dev ? devIds(6) : TweaksConfig.band1BiomeIds[4]);
        // 2.11.0: band II, one switch and one ID list each
        for (int i = 0; i < Planet.BAND2.length; i++) {
            Planet.BAND2[i].enabled = TweaksConfig.band2Biomes[i];
            if (gc && gs || dev) BandTwo.make(Planet.BAND2[i], dev ? devIds(TweaksConfig.BAND2_COUNTS[i]) : TweaksConfig.band2BiomeIds[i]);
        }
        // 2.12.0: band III
        for (int i = 0; i < Planet.BAND3.length; i++) {
            Planet.BAND3[i].enabled = TweaksConfig.band3Biomes[i];
            if (gc && gs || dev) BandThree.make(Planet.BAND3[i], dev ? devIds(TweaksConfig.BAND3_COUNTS[i]) : TweaksConfig.band3BiomeIds[i]);
        }
        // 2.13.0: Amun-Ra's worlds
        boolean ar = Loader.isModLoaded("GalacticraftAmunRa");
        for (int i = 0; i < Planet.AMUNRA.length; i++) {
            Planet.AMUNRA[i].enabled = TweaksConfig.amunraBiomes[i];
            if (gc && ar || dev) BandFour.make(Planet.AMUNRA[i], dev ? devIds(TweaksConfig.AMUNRA_COUNTS[i]) : TweaksConfig.amunraBiomeIds[i]);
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
    static boolean free(Planet p, int[] ids, int n) {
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

    static PlanetBiome b(Planet p, int[] ids, int i, String name, int map, int weight, Life life) {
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

    // ---- 2.10.0: band I -----------------------------------------------------------------------------------------

    private static void ceres(int[] id) {
        Planet p = Planet.CERES;
        if (!free(p, id, 7)) return;
        PlanetBiome plains = b(p, id, 0, "Regolith Plains", 0x9A9A94, 16, Life.REGOLITH_PLAINS).land(84, 3, 0).craters(0.5, 1, 1, 1)
            .colours(0xA8A8A0, 0xA0A098, 0x8A9090);
        PlanetBiome high = b(p, id, 1, "Cratered Highlands", 0x7A746C, 16, Life.CERES_HIGHLANDS).land(92, 12, 0).craters(1.6, 1.2, 1.2, 1.4)
            .colours(0x8C847A, 0x847C72, 0x8A9090);
        PlanetBiome lobes = b(p, id, 2, "Landslide Lobes", 0xA89880, 16, Life.LANDSLIDE_LOBES).land(88, 6, 0).shape(0, 5, 0, 0).craters(0.3, 1, 1, 1)
            .colours(0xB0A088, 0xA89880, 0x909494);
        PlanetBiome faculae = b(p, id, 3, "Saltglow Faculae", 0xF0F0EC, 9, Life.SALTGLOW).land(82, 2, 0).cut(0, 0.03, 8).craters(0.8, 1.4, 0.8, 1)
            .colours(0xF4F4F0, 0xECECE8, 0xE8ECEC);
        PlanetBiome fens = b(p, id, 4, "Mudfrost Fens", 0x507870, 9, Life.MUDFROST).land(80, 2, 0).cut(0, 0.03, 4).wet(2)
            .colours(0x5A8880, 0x508078, 0x408880);
        PlanetBiome spire = b(p, id, 5, "Saltspire Mount", 0xD8C890, 4, Life.SALTSPIRE).land(90, 4, 0).shape(70, 0, 0, 0).craters(0.1, 1, 1, 1)
            .colours(0xE0D098, 0xD8C890, 0xE8ECEC);
        PlanetBiome geode = b(p, id, 6, "Geode Hollow", 0x5080E0, 4, Life.GEODE_HOLLOW).land(82, 3, 0).cut(0, 0.03, 16).craters(0.4, 1.5, 1.2, 1.6)
            .colours(0x6090F0, 0x5888E8, 0x4080FF);
        p.all = new PlanetBiome[] { plains, high, lobes, faculae, fens, spire, geode };
        p.fallback = plains;
        reg(plains, Type.COLD, Type.DRY, Type.PLAINS);
        reg(high, Type.COLD, Type.DRY, Type.HILLS);
        reg(lobes, Type.COLD, Type.WASTELAND);
        reg(faculae, Type.COLD, Type.MAGICAL, Type.SANDY);
        reg(fens, Type.COLD, Type.WET, Type.SWAMP);
        reg(spire, Type.COLD, Type.MOUNTAIN, Type.MAGICAL);
        reg(geode, Type.COLD, Type.MAGICAL, Type.SPOOKY);
        p.made = true;
    }

    /** Europa keeps GalaxySpace's ice crust over its ocean: its biomes shape only the top of the crust (in {@link ValierEuropaChunkProvider}). */
    private static void europa(int[] id) {
        Planet p = Planet.EUROPA;
        if (!free(p, id, 9)) return;
        PlanetBiome lineae = b(p, id, 0, "Lineae Plains", 0xE8E4E0, 14, Life.LINEAE).colours(0xD89088, 0xD09890, 0xB8D8F0);
        PlanetBiome chaos = b(p, id, 1, "Chaos Terrain", 0xC8C8CC, 14, Life.CHAOS).colours(0xD0D0D4, 0xC8C8CC, 0xB8D8F0);
        PlanetBiome geysers = b(p, id, 2, "Geyser Fields", 0xF0F8FF, 14, Life.GEYSER_FIELDS).colours(0xF0F8FF, 0xE8F4FF, 0x90E8F0);
        PlanetBiome dunes = b(p, id, 3, "Rime Dunes", 0xE0ECF8, 14, Life.RIME_DUNES).colours(0xE0ECF8, 0xD8E8F8, 0xB8D8F0);
        PlanetBiome forest = b(p, id, 4, "Rimeglass Forest", 0x90C8F0, 8, Life.RIMEGLASS).colours(0xA0D0F0, 0x90C8F0, 0x90E8F0);
        PlanetBiome pools = b(p, id, 5, "Brine Pools", 0x408888, 8, Life.BRINE_POOLS).colours(0x50A0A0, 0x48A098, 0x307878);
        PlanetBiome ridges = b(p, id, 6, "Double Ridges", 0xA8B8C8, 8, Life.DOUBLE_RIDGES).colours(0xB0C0D0, 0xA8B8C8, 0xB8D8F0);
        PlanetBiome windows = b(p, id, 7, "Abyssal Windows", 0x203880, 4, Life.ABYSSAL_WINDOWS).colours(0x3050A0, 0x284898, 0x102048);
        PlanetBiome spires = b(p, id, 8, "Drowned Spires", 0xA0B8D8, 4, Life.DROWNED_SPIRES).colours(0xB8C8E0, 0xA8C0D8, 0x307878);
        p.all = new PlanetBiome[] { lineae, chaos, geysers, dunes, forest, pools, ridges, windows, spires };
        p.fallback = lineae;
        for (PlanetBiome b : p.all) reg(b, Type.COLD, Type.SNOWY);
        reg(forest, Type.FOREST, Type.MAGICAL);
        reg(pools, Type.WET, Type.OCEAN);
        reg(windows, Type.MAGICAL, Type.OCEAN);
        reg(spires, Type.MAGICAL, Type.SPOOKY);
        p.made = true;
    }

    private static void ganymede(int[] id) {
        Planet p = Planet.GANYMEDE;
        if (!free(p, id, 8)) return;
        PlanetBiome grooves = b(p, id, 0, "Groove Terrain", 0xB8C0A8, 14, Life.GROOVE_TERRAIN).land(74, 3, 0).shape(0, 0, 6, 0)
            .colours(0xB8C4A8, 0xB0BCA0, 0x8898A8);
        PlanetBiome regio = b(p, id, 1, "Dark Regio", 0x505848, 14, Life.DARK_REGIO).land(72, 4, 0).craters(0.9, 1, 1, 1)
            .colours(0x606850, 0x586048, 0x607080);
        PlanetBiome rays = b(p, id, 2, "Ray Craters", 0xD8DCE0, 14, Life.RAY_CRATERS).land(73, 3, 0).craters(1.3, 1.3, 1.1, 1.3)
            .colours(0xD8DCE0, 0xD0D4D8, 0x8898A8);
        PlanetBiome aurora = b(p, id, 3, "Aurora Steppe", 0x60C890, 8, Life.AURORA_STEPPE).land(76, 6, 0).craters(0.2, 1, 1, 1)
            .colours(0x70D0A0, 0x9070D0, 0x60E0A0);
        PlanetBiome thicket = b(p, id, 4, "Lodestone Thicket", 0x506890, 8, Life.LODESTONE_THICKET).land(74, 4, 0)
            .colours(0x6880A0, 0x6078A0, 0x607080);
        PlanetBiome palimpsest = b(p, id, 5, "Palimpsest Flats", 0xE0E0D8, 8, Life.PALIMPSEST).land(70, 1, 0).craters(0.9, 1.8, 0.25, 0.5)
            .colours(0xE0E0D8, 0xD8D8D0, 0x8898A8);
        PlanetBiome floating = b(p, id, 6, "Floating Lodestones", 0x6080A8, 4, Life.FLOATING_LODESTONES).land(72, 3, 0).cut(0, 0.03, 26)
            .colours(0x7090B0, 0x6888A8, 0xC0C8D8);
        PlanetBiome hall = b(p, id, 7, "Hall of Currents", 0x8050D0, 4, Life.HALL_OF_CURRENTS).land(70, 2, 0).cut(0, 0.03, 20).craters(0.4, 1.4, 1, 1.4)
            .colours(0x9060E0, 0x8858D8, 0xA070FF);
        p.all = new PlanetBiome[] { grooves, regio, rays, aurora, thicket, palimpsest, floating, hall };
        p.fallback = grooves;
        reg(grooves, Type.COLD, Type.PLAINS);
        reg(regio, Type.COLD, Type.WASTELAND);
        reg(rays, Type.COLD, Type.DRY);
        reg(aurora, Type.COLD, Type.PLAINS, Type.MAGICAL);
        reg(thicket, Type.COLD, Type.FOREST);
        reg(palimpsest, Type.COLD, Type.DRY);
        reg(floating, Type.COLD, Type.MAGICAL, Type.MOUNTAIN);
        reg(hall, Type.COLD, Type.MAGICAL, Type.SPOOKY);
        p.made = true;
    }

    private static void callisto(int[] id) {
        Planet p = Planet.CALLISTO;
        if (!free(p, id, 7)) return;
        PlanetBiome field = b(p, id, 0, "Ancient Craterfield", 0x7A6A54, 16, Life.CRATERFIELD).land(74, 4, 0).craters(2.2, 1, 0.7, 0.8)
            .colours(0x8A7860, 0x847258, 0x707468);
        PlanetBiome slump = b(p, id, 1, "Dust-Slump Plains", 0x5A4A3C, 16, Life.DUST_SLUMP).land(72, 2, 0).craters(0.4, 1, 1, 1)
            .colours(0x6A5848, 0x625040, 0x707468);
        PlanetBiome ring = b(p, id, 2, "Ring Basin", 0x84745C, 16, Life.RING_BASIN).land(70, 2, 0).cut(0, 0.03, 10).craters(0.5, 2.5, 0.6, 1.8)
            .colours(0x8A7860, 0x847258, 0x787C78);
        PlanetBiome pinnacles = b(p, id, 3, "Frost Pinnacles", 0xD8E4F0, 9, Life.FROST_PINNACLES).land(74, 3, 0).colours(0xD8E4F0, 0xD0DCE8, 0xA8B0B8);
        PlanetBiome moss = b(p, id, 4, "Old Moss Hollows", 0x708098, 9, Life.OLD_MOSS).land(70, 2, 0).cut(0, 0.03, 8).wet(1)
            .colours(0x8898A8, 0x8090A0, 0x708878);
        PlanetBiome stillwood = b(p, id, 5, "Stillwood", 0x909090, 4, Life.STILLWOOD).land(73, 3, 0).colours(0x989898, 0x909090, 0xC0C8D0);
        PlanetBiome cairns = b(p, id, 6, "Elder Cairns", 0xD8C080, 4, Life.ELDER_CAIRNS).land(72, 2, 0).colours(0xE0C888, 0xD8C080, 0xC0C8D0);
        p.all = new PlanetBiome[] { field, slump, ring, pinnacles, moss, stillwood, cairns };
        p.fallback = field;
        reg(field, Type.COLD, Type.DRY, Type.WASTELAND);
        reg(slump, Type.COLD, Type.PLAINS);
        reg(ring, Type.COLD, Type.DRY);
        reg(pinnacles, Type.COLD, Type.SNOWY);
        reg(moss, Type.COLD, Type.WET, Type.LUSH);
        reg(stillwood, Type.COLD, Type.FOREST, Type.SPOOKY, Type.MAGICAL);
        reg(cairns, Type.COLD, Type.MAGICAL, Type.SPOOKY);
        p.made = true;
    }

    /** Ross 128 b keeps vanilla's terrain: its six biomes are vanilla-shaped and swapped into a share of the land ({@link PlanetRoss}). */
    private static void ross(int[] id) {
        Planet p = Planet.ROSS128B;
        if (!free(p, id, 6)) return;
        net.minecraft.block.Block dirt = net.minecraft.init.Blocks.dirt, grass = net.minecraft.init.Blocks.grass;
        PlanetBiome meadows = b(p, id, 0, "Redlight Meadows", 0x902850, 16, Life.REDLIGHT).vanilla(0.125F, 0.05F, PlanetBlocks.redGrass, dirt)
            .colours(0x903060, 0x802858, 0x702030);
        PlanetBiome woods = b(p, id, 1, "Copperleaf Woods", 0xC07030, 16, Life.COPPERLEAF).vanilla(0.1F, 0.2F, grass, dirt)
            .colours(0xC08040, 0xC87030, 0xB07028);
        PlanetBiome steppe = b(p, id, 2, "Ember Steppe", 0xC09040, 9, Life.EMBER_STEPPE).vanilla(0.125F, 0.05F, grass, dirt)
            .colours(0xC89040, 0xB07030, 0xB07028);
        PlanetBiome dimroot = b(p, id, 3, "Dimroot Forest", 0x281828, 9, Life.DIMROOT).vanilla(0.2F, 0.3F, PlanetBlocks.redGrass, dirt)
            .colours(0x382838, 0x301828, 0x301840);
        PlanetBiome flare = b(p, id, 4, "Flarescar Barrens", 0x705030, 4, Life.FLARESCAR)
            .vanilla(0.15F, 0.1F, net.minecraft.init.Blocks.hardened_clay, net.minecraft.init.Blocks.hardened_clay).colours(0x806040, 0x705030, 0x806030);
        PlanetBiome well = b(p, id, 5, "Starwell Glade", 0xB0A0E0, 4, Life.STARWELL).vanilla(0.1F, 0.05F, grass, dirt)
            .colours(0xB8A8E0, 0xA898D8, 0x9060FF);
        p.all = new PlanetBiome[] { meadows, woods, steppe, dimroot, flare, well };
        p.fallback = meadows;
        reg(meadows, Type.PLAINS, Type.MAGICAL);
        reg(woods, Type.FOREST);
        reg(steppe, Type.PLAINS, Type.DRY, Type.SAVANNA);
        reg(dimroot, Type.FOREST, Type.DENSE, Type.SPOOKY);
        reg(flare, Type.WASTELAND, Type.DRY, Type.HOT);
        reg(well, Type.MAGICAL, Type.PLAINS);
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
            m.palette(PlanetBlocks.ochreBrick, 0, PlanetBlocks.emberLog, PlanetBlocks.emberPlanks, PlanetBlocks.rustGlass).people = EntityVerdani::new;
            m.wetBlock = net.minecraft.init.Blocks.packed_ice;
            m.islands = Life.SKYROCK;
            m.islandTop = PlanetBlocks.rustGrass;
            Planet.PHOBOS.palette(PlanetBlocks.haloStone, 0, PlanetBlocks.marsglowLog, PlanetBlocks.marsglowPlanks, null).people = EntityKobold::new;
            Planet.DEIMOS.palette(PlanetBlocks.duskPlanks, 0, PlanetBlocks.duskLog, PlanetBlocks.fernThatch, null).people = EntityGoblin::new;
            BandOne.link(villages, gs);
            if (gs) {
                BandTwo.link(villages); // 2.11.0
                BandThree.link(villages); // 2.12.0
            }
            if (Loader.isModLoaded("GalacticraftAmunRa")) BandFour.link(villages); // 2.13.0
            if (gs) {
                PlanetBosses.link(); // band II's roaming bosses, after its worlds' spawn lists are copied
            }
            micdoodle8.mods.galacticraft.core.world.gen.MapGenVillageMoon.villageSpawnBiomes = villages;
        }
    }
}
