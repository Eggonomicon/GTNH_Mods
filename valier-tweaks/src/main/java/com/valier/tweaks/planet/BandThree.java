package com.valier.tweaks.planet;

import static com.valier.tweaks.planet.PlanetBiomes.b;
import static com.valier.tweaks.planet.PlanetFeatures.*;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import com.valier.tweaks.planet.PlanetBiome.Life;

/**
 * 2.12.0: band III's GalaxySpace worlds: Makemake, Pluto, Haumea, Alpha Centauri Bb, Barnarda E, Barnarda F, Vega B and T Ceti E.
 * Their biomes (60, from docs/planets), what links them to GalaxySpace's blocks, and what grows in each. Everything under the top four
 * blocks stays each world's own rock, so GregTech's ores form as before. Pluto's four GalaxySpace biomes are kept as its common ones
 * (rose, tan, grey and white frost), as Io's were.
 */
final class BandThree {

    private BandThree() {}

    // ---- biomes ---------------------------------------------------------------------------------------------------

    static void make(Planet p, int[] id) {
        if (!PlanetBiomes.free(p, id, count(p))) return;
        if (p == Planet.MAKEMAKE) makemake(p, id);
        else if (p == Planet.PLUTO) pluto(p, id);
        else if (p == Planet.HAUMEA) haumea(p, id);
        else if (p == Planet.ACENTAURI) acentauri(p, id);
        else if (p == Planet.BARNARDA_E) barnardaE(p, id);
        else if (p == Planet.BARNARDA_F) barnardaF(p, id);
        else if (p == Planet.VEGA_B) vegaB(p, id);
        else if (p == Planet.TCETI_E) tcetiE(p, id);
    }

    static int count(Planet p) {
        for (int i = 0; i < Planet.BAND3.length; i++) if (Planet.BAND3[i] == p) return com.valier.tweaks.TweaksConfig.BAND3_COUNTS[i];
        return 0;
    }

    static boolean band3(Planet p) {
        return p != null && java.util.Arrays.asList(Planet.BAND3).contains(p);
    }

    private static void done(Planet p, PlanetBiome fallback, PlanetBiome... all) {
        p.all = all;
        p.fallback = fallback;
        p.made = true;
    }

    private static void makemake(Planet p, int[] id) {
        PlanetBiome frost = b(p, id, 0, "Methane Frost Plains", 0x804030, 14, Life.MAK_FROST).land(72, 2, 0).craters(0.8, 1, 1, 1)
            .colours(0x904838, 0x884030, 0x603038);
        PlanetBiome dunes = b(p, id, 1, "Red Ice Dunes", 0xA03828, 14, Life.MAK_DUNES).land(72, 2, 0).shape(0, 10, 0, 0).colours(0xA84030, 0xA03828, 0x603038);
        PlanetBiome ember = b(p, id, 2, "Ember Ice Fields", 0xC03010, 8, Life.MAK_EMBER_ICE).land(70, 2, 0).colours(0xC83818, 0xC03010, 0xE04020);
        PlanetBiome feather = b(p, id, 3, "Featherfrost Steppe", 0xE0D0D0, 8, Life.MAK_FEATHERFROST).land(73, 3, 0).colours(0xE8D8D8, 0xF0E8E8, 0xC08890);
        PlanetBiome ruby = b(p, id, 4, "Ruby Glacier", 0xB01030, 4, Life.MAK_RUBY).land(78, 4, 10).shape(20, 0, 0, 0).colours(0xC01838, 0xB01030, 0xF02050);
        PlanetBiome eggs = b(p, id, 5, "Sky-Egg Hollow", 0xE0C070, 4, Life.MAK_SKY_EGG).land(70, 2, 0).craters(0.3, 3, 0.6, 3).colours(0xE8C878, 0xE0C070, 0xF0D060);
        done(p, frost, frost, dunes, ember, feather, ruby, eggs);
    }

    private static void pluto(Planet p, int[] id) {
        PlanetBiome rose = b(p, id, 0, "Rose Frost Plains", 0xC09090, 14, Life.PLU_ROSE).land(72, 3, 0).craters(0.8, 1, 1, 1).colours(0xD0A0A0, 0xC89898, 0xB0B0B8);
        PlanetBiome tan = b(p, id, 1, "Tan Frost Plains", 0xB09870, 14, Life.PLU_TAN).land(72, 3, 0).craters(0.8, 1, 1, 1).colours(0xC0A880, 0xB8A078, 0xB0B0B8);
        PlanetBiome grey = b(p, id, 2, "Grey Frost Highlands", 0x909098, 14, Life.PLU_GREY).land(78, 5, 8).colours(0xA0A0A8, 0x9898A0, 0xB0B0B8);
        PlanetBiome white = b(p, id, 3, "White Frost Fields", 0xE8E8F0, 14, Life.PLU_WHITE).land(72, 2, 0).colours(0xF0F0F8, 0xE8E8F0, 0xB0B0B8);
        PlanetBiome heart = b(p, id, 4, "Heart Plains", 0xF0E8D0, 8, Life.PLU_HEART).land(70, 1, 0).colours(0xF8F0D8, 0xF0E8D0, 0xF0F8FF);
        PlanetBiome blades = b(p, id, 5, "Bladed Terrain", 0xC0D8F0, 8, Life.PLU_BLADES).land(76, 4, 0).colours(0xC8E0F8, 0xC0D8F0, 0xF0F8FF);
        PlanetBiome dark = b(p, id, 6, "Dark Belt", 0x603028, 8, Life.PLU_DARK_BELT).land(72, 2, 0).colours(0x703830, 0x683028, 0x706868);
        PlanetBiome glass = b(p, id, 7, "Heartglass", 0x80C0F0, 4, Life.PLU_HEARTGLASS).land(70, 1, 0).colours(0x90C8F8, 0x88C0F0, 0x80C0FF);
        PlanetBiome barrows = b(p, id, 8, "Howling Barrows", 0xA8A8B0, 4, Life.PLU_BARROWS).land(72, 2, 0).colours(0xB0B0B8, 0xA8A8B0, 0xB0B0B8);
        done(p, rose, rose, tan, grey, white, heart, blades, dark, glass, barrows);
    }

    private static void haumea(Planet p, int[] id) {
        PlanetBiome crystal = b(p, id, 0, "Crystal Ice Plains", 0xF0F8FF, 14, Life.HAU_CRYSTAL).land(72, 2, 0).craters(0.6, 1, 1, 1).colours(0xF8FCFF, 0xF0F8FF, 0x80C0F0);
        PlanetBiome spin = b(p, id, 1, "Spin Ridges", 0xB8D0E8, 14, Life.HAU_SPIN).land(74, 2, 0).shape(0, 0, 8, 0).colours(0xC0D8F0, 0xB8D0E8, 0x80C0F0);
        PlanetBiome spot = b(p, id, 2, "Red Spot Basin", 0x802028, 8, Life.HAU_RED_SPOT).land(68, 2, 0).craters(0.4, 2, 1.2, 1).colours(0x902830, 0x882028, 0xC08088);
        PlanetBiome ring = b(p, id, 3, "Ringlight Terraces", 0xC8C8D8, 8, Life.HAU_RINGLIGHT).land(74, 3, 0).shape(0, 0, 0, 1).colours(0xD0D0E0, 0xC8C8D8, 0xC0C0D0);
        PlanetBiome shatter = b(p, id, 4, "Shatter Fields", 0xF8F8FF, 4, Life.HAU_SHATTER).land(72, 2, 0).colours(0xFFFFFF, 0xF8F8FF, 0xF0F8FF);
        PlanetBiome prism = b(p, id, 5, "Prism Vault", 0xE0D0F8, 4, Life.HAU_PRISM).land(70, 2, 0).craters(0.3, 3, 0.6, 3).colours(0xE8D8FF, 0xE0D0F8, 0xF0F0FF);
        done(p, crystal, crystal, spin, spot, ring, shatter, prism);
    }

    private static void acentauri(Planet p, int[] id) {
        PlanetBiome wastes = b(p, id, 0, "Twin-Sun Wastes", 0xE0A060, 14, Life.ACE_WASTES).land(72, 3, 0).craters(0.6, 1, 1, 1).colours(0xE8A868, 0xE0A060, 0xE0A040);
        PlanetBiome flats = b(p, id, 1, "Pressure Flats", 0xB08840, 14, Life.ACE_FLATS).land(70, 1, 0).colours(0xB89048, 0xB08840, 0xE0A040);
        PlanetBiome slag = b(p, id, 2, "Slag Ridges", 0x604830, 14, Life.ACE_SLAG).land(76, 4, 0).shape(0, 6, 0, 0).colours(0x705838, 0x685030, 0xE0A040);
        PlanetBiome thorn = b(p, id, 3, "Firethorn Barrens", 0xE06020, 8, Life.ACE_FIRETHORN).land(72, 2, 0).colours(0xE86828, 0xE06020, 0xE0A040);
        PlanetBiome molten = b(p, id, 4, "Molten Terraces", 0xC03018, 8, Life.ACE_MOLTEN).land(74, 3, 0).shape(0, 0, 0, 1).cut(0, 0.03, 5).wet(1)
            .colours(0xC83820, 0xC03018, 0xF0A030);
        PlanetBiome brass = b(p, id, 5, "Brass Forest", 0xC0A040, 8, Life.ACE_BRASS).land(72, 3, 0).colours(0xC8A848, 0xD0B050, 0xE0A040);
        PlanetBiome bone = b(p, id, 6, "Dragonbone Fields", 0xF0E8D8, 4, Life.ACE_DRAGONBONE).land(71, 2, 0).colours(0xF8F0E0, 0xF0E8D8, 0xF0C080);
        PlanetBiome sunwell = b(p, id, 7, "The Sunwell", 0xF0C040, 4, Life.ACE_SUNWELL).land(72, 2, 0).colours(0xF8C848, 0xF0C040, 0xF0C040);
        done(p, wastes, wastes, flats, slag, thorn, molten, brass, bone, sunwell);
    }

    private static void barnardaE(Planet p, int[] id) {
        PlanetBiome pressed = b(p, id, 0, "Pressed Plains", 0x507870, 14, Life.BRE_PRESSED).land(64, 1, 0).colours(0x608880, 0x588078, 0x506068);
        PlanetBiome folds = b(p, id, 1, "Fold Mountains", 0x708888, 14, Life.BRE_FOLDS).land(72, 6, 16).shape(0, 0, 6, 0).colours(0x809898, 0x789090, 0x506068);
        PlanetBiome fog = b(p, id, 2, "Heavy Fog Valleys", 0xA0C0B8, 14, Life.BRE_FOG).land(60, 3, 0).colours(0xA8C8C0, 0xA0C0B8, 0x808888);
        PlanetBiome fern = b(p, id, 3, "Iron Fern Flats", 0x707878, 8, Life.BRE_IRON_FERN).land(64, 1, 0).colours(0x788080, 0x707878, 0x506068);
        PlanetBiome gold = b(p, id, 4, "Gold-Vein Canyons", 0xA09050, 8, Life.BRE_GOLD_VEIN).land(70, 3, 0).cut(28, 0.08, 0).colours(0xA89858, 0xA09050, 0x506068);
        PlanetBiome gardens = b(p, id, 5, "Pressure Gardens", 0x40C0B0, 4, Life.BRE_GARDENS).land(64, 1, 0).colours(0x48C8B8, 0x40C0B0, 0x40D0C0);
        PlanetBiome anvil = b(p, id, 6, "The Anvil", 0x906840, 4, Life.BRE_ANVIL).land(84, 2, 0).shape(30, 0, 0, 1).colours(0x987048, 0x906840, 0x506068);
        done(p, pressed, pressed, folds, fog, fern, gold, gardens, anvil);
    }

    private static void barnardaF(Planet p, int[] id) {
        PlanetBiome pale = b(p, id, 0, "Pale Cratered Plains", 0x908098, 14, Life.BRF_PALE).land(72, 2, 0).craters(1.2, 1.2, 1, 1.2).colours(0x9888A0, 0x908098, 0x606070);
        PlanetBiome lichen = b(p, id, 1, "Glow-Lichen Steppe", 0x80B060, 14, Life.BRF_LICHEN).land(72, 2, 0).colours(0x88B868, 0x80B060, 0x708068);
        PlanetBiome shattered = b(p, id, 2, "Shattered Highlands", 0x706878, 14, Life.BRF_SHATTERED).land(82, 6, 14).colours(0x787080, 0x706878, 0x606070);
        PlanetBiome radiant = b(p, id, 3, "Radiant Hollows", 0x60E080, 8, Life.BRF_RADIANT).land(70, 2, 0).craters(1.2, 0.6, 1.4, 0.4).colours(0x68E888, 0x60E080, 0x60F090);
        PlanetBiome ender = b(p, id, 4, "Ender Fields", 0x302038, 8, Life.BRF_ENDER).land(72, 2, 0).colours(0x382840, 0x302038, 0x402850);
        PlanetBiome eye = b(p, id, 5, "The Eye", 0x40D060, 4, Life.BRF_EYE).land(72, 2, 0).craters(0.3, 3, 0.8, 3).colours(0x48D868, 0x40D060, 0x101018);
        PlanetBiome bridge = b(p, id, 6, "Starbridge", 0xE8E8F8, 4, Life.BRF_STARBRIDGE).land(80, 3, 0).cut(34, 0.12, 0).colours(0xF0F0FF, 0xE8E8F8, 0xF0F0FF);
        done(p, pale, pale, lichen, shattered, radiant, ender, eye, bridge);
    }

    private static void vegaB(Planet p, int[] id) {
        PlanetBiome glare = b(p, id, 0, "Glare Plains", 0xC0D8F0, 14, Life.VEG_GLARE).land(72, 2, 0).craters(0.6, 1, 1, 1).colours(0xC8E0F8, 0xC0D8F0, 0x80C0F0);
        PlanetBiome dunes = b(p, id, 1, "Glass Dunes", 0xE8F0F8, 14, Life.VEG_GLASS_DUNES).land(72, 2, 0).shape(0, 10, 0, 0).colours(0xF0F8FF, 0xE8F0F8, 0x80C0F0);
        PlanetBiome shimmer = b(p, id, 2, "Shimmer Hills", 0x90B8F0, 14, Life.VEG_SHIMMER).land(74, 6, 6).colours(0x98C0F8, 0x90B8F0, 0xA0C8F0);
        PlanetBiome forest = b(p, id, 3, "Prism Forest", 0xD0E0F0, 8, Life.VEG_PRISM_FOREST).land(72, 3, 0).colours(0xD8E8F8, 0xE0E8FF, 0xF0F8FF);
        PlanetBiome fire = b(p, id, 4, "Blue Fire Fields", 0x4080F0, 8, Life.VEG_BLUE_FIRE).land(72, 2, 0).colours(0x4888F8, 0x4080F0, 0x4080FF);
        PlanetBiome mirror = b(p, id, 5, "Mirror Lakes", 0xA0B8D0, 8, Life.VEG_MIRROR).land(70, 2, 0).cut(0, 0.03, 6).wet(1).colours(0xA8C0D8, 0xA0B8D0, 0xD0E0F0);
        PlanetBiome lightfall = b(p, id, 6, "Lightfall Canyon", 0xF8F8FF, 4, Life.VEG_LIGHTFALL).land(80, 3, 0).cut(34, 0.12, 0).colours(0xFFFFFF, 0xF8F8FF, 0xF0F8FF);
        PlanetBiome spectrum = b(p, id, 7, "The Spectrum", 0xE0A0F0, 4, Life.VEG_SPECTRUM).land(74, 3, 0).shape(0, 0, 0, 1).colours(0xE8A8F8, 0xE0A0F0, 0xF0F0FF);
        done(p, glare, glare, dunes, shimmer, forest, fire, mirror, lightfall, spectrum);
    }

    private static void tcetiE(Planet p, int[] id) {
        PlanetBiome sea = b(p, id, 0, "Open Sea", 0x206090, 14, Life.TCE_OPEN_SEA).land(40, 3, 0).wet(2).colours(0x40A080, 0x409878, 0x1840A0);
        PlanetBiome islands = b(p, id, 1, "Island Chains", 0x40B050, 14, Life.TCE_ISLANDS).land(104, 5, 6).wet(2).colours(0x50C060, 0x48B858, 0x20B0B0);
        PlanetBiome kelp = b(p, id, 2, "Kelp Deeps", 0x305830, 14, Life.TCE_KELP).land(56, 3, 0).wet(2).colours(0x408838, 0x408038, 0x105858);
        PlanetBiome reef = b(p, id, 3, "Reef Shallows", 0xE080A0, 8, Life.TCE_REEF).land(94, 2, 0).wet(2).colours(0xE888A8, 0xE080A0, 0x30D0D0);
        PlanetBiome coast = b(p, id, 4, "Storm Coast", 0x708878, 8, Life.TCE_STORM_COAST).land(108, 6, 12).wet(2).colours(0x789080, 0x708878, 0x607888);
        PlanetBiome mats = b(p, id, 5, "Floating Kelp Mats", 0x809040, 8, Life.TCE_KELP_MATS).land(60, 3, 0).wet(2).colours(0x889848, 0x809040, 0x208080);
        PlanetBiome bay = b(p, id, 6, "Bioluminescent Bay", 0x3080F0, 4, Life.TCE_BAY).land(92, 2, 0).wet(2).colours(0x3888F8, 0x3080F0, 0x2070FF);
        PlanetBiome arch = b(p, id, 7, "The Drowned Arch", 0x608060, 4, Life.TCE_ARCH).land(72, 3, 0).wet(2).colours(0x688868, 0x608060, 0x1840A0);
        PlanetBiome abyss = b(p, id, 8, "Abyss", 0x302050, 4, Life.TCE_ABYSS).land(24, 3, 0).wet(2).colours(0x382858, 0x302050, 0x080830);
        done(p, sea, sea, islands, kelp, reef, coast, mats, bay, arch, abyss);
    }

    // ---- links (with GalaxySpace loaded) --------------------------------------------------------------------------

    private static void rocks(Planet p, Block b, int rock, int dirt) {
        p.rock = p.dirt = p.turf = b;
        p.rockMeta = rock;
        p.dirtMeta = dirt;
        p.turfMeta = dirt;
    }

    private static void tops(Planet p, Block top, String... biomes) {
        for (String n : biomes) {
            PlanetBiome b = p.biome(n);
            if (b != null) b.top(top, 0);
        }
    }

    static void link(List<BiomeGenBase> villages) {
        BiomeGenBase space = galaxyspace.core.world.GSBiomeGenBase.SPACE;
        Planet mk = Planet.MAKEMAKE, pl = Planet.PLUTO, ha = Planet.HAUMEA, ac = Planet.ACENTAURI, be = Planet.BARNARDA_E, bf = Planet.BARNARDA_F,
            vb = Planet.VEGA_B, tc = Planet.TCETI_E;
        // each world's GregTech stone type (the block and meta its veins replace)
        rocks(mk, galaxyspace.core.register.GSBlocks.MakemakeBlocks, 1, 1);
        rocks(pl, galaxyspace.core.register.GSBlocks.PlutoBlocks, 5, 4);
        rocks(ha, galaxyspace.core.register.GSBlocks.HaumeaBlocks, 0, 0);
        rocks(ac, galaxyspace.ACentauriSystem.ACBlocks.ACentauriBbSubGrunt, 0, 0);
        rocks(be, galaxyspace.BarnardsSystem.BRBlocks.BarnardaESubGrunt, 0, 0);
        rocks(bf, galaxyspace.BarnardsSystem.BRBlocks.BarnardaFSubGrunt, 0, 0);
        rocks(vb, galaxyspace.VegaSystem.VegaBlocks.VegaBSubGrunt, 0, 0);
        rocks(tc, galaxyspace.TCetiSystem.TCetiBlocks.TCetiEBlocks, 2, 1);
        for (Planet p : Planet.BAND3) if (p.made) for (PlanetBiome b : p.all) b.copySpawns(space);
        ac.wetBlock = Blocks.lava;
        vb.wetBlock = Blocks.water;
        tc.wetBlock = Blocks.water;
        // the surface of each biome
        tops(mk, BandThreeBlocks.redFrost, "Methane Frost Plains", "Red Ice Dunes", "Featherfrost Steppe", "Sky-Egg Hollow", "Ember Ice Fields");
        tops(mk, BandThreeBlocks.rubyIce, "Ruby Glacier");
        tops(pl, BandThreeBlocks.plutoFrost, "Rose Frost Plains", "Tan Frost Plains", "Grey Frost Highlands", "White Frost Fields", "Howling Barrows");
        tops(pl, BandThreeBlocks.nitrogenGlacier, "Heart Plains", "Heartglass");
        tops(pl, Blocks.packed_ice, "Bladed Terrain");
        tops(pl, BandThreeBlocks.darkFrost, "Dark Belt");
        tops(ha, BandThreeBlocks.crystalIce, "Crystal Ice Plains", "Ringlight Terraces", "Shatter Fields", "Prism Vault");
        tops(ha, BandThreeBlocks.spinIce, "Spin Ridges");
        tops(ha, BandThreeBlocks.redSpotFrost, "Red Spot Basin");
        tops(ac, BandThreeBlocks.brightGrunt, "Twin-Sun Wastes", "Pressure Flats", "Firethorn Barrens", "Brass Forest", "The Sunwell", "Molten Terraces");
        tops(ac, BandTwoBlocks.slagGlass, "Slag Ridges");
        tops(ac, Blocks.sand, "Dragonbone Fields");
        tops(be, BandThreeBlocks.pressedTurf, "Pressed Plains", "Fold Mountains", "Heavy Fog Valleys", "Iron Fern Flats", "Pressure Gardens",
            "Gold-Vein Canyons", "The Anvil");
        tops(bf, BandTwoBlocks.violetTurf, "Pale Cratered Plains", "Glow-Lichen Steppe", "Shattered Highlands", "Radiant Hollows", "Ender Fields", "The Eye",
            "Starbridge");
        tops(vb, BandThreeBlocks.glareTurf, "Glare Plains", "Shimmer Hills", "Prism Forest", "Blue Fire Fields", "Mirror Lakes", "Lightfall Canyon",
            "The Spectrum");
        tops(vb, BandThreeBlocks.glassCrust, "Glass Dunes");
        tops(tc, Blocks.sand, "Open Sea", "Kelp Deeps", "Floating Kelp Mats", "Abyss", "The Drowned Arch");
        tops(tc, BandThreeBlocks.seaGrass, "Island Chains", "Storm Coast");
        tops(tc, BandThreeBlocks.coralStone, "Reef Shallows");
        tops(tc, BandThreeBlocks.glowSand, "Bioluminescent Bay");
        BandThreePeoples.link(villages);
    }

    // ---- what grows ------------------------------------------------------------------------------------------------

    /** Band III's part of {@link PlanetFeatures#populate}: false if the biome isn't band III's. */
    static boolean features(World w, PlanetTerrain terrain, Planet p, PlanetBiome b, int cx, int cz, Random r) {
        if (!band3(b.planet)) return false;
        int x0 = (cx << 4) + 8, z0 = (cz << 4) + 8;
        switch (b.life) {
            // ---- Makemake ----
            case MAK_FROST:
            case MAK_DUNES:
                if (r.nextInt(3) == 0) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                return true;
            case MAK_EMBER_ICE:
                speckle(w, r, x0, z0, 10, BandThreeBlocks.emberIce);
                return true;
            case MAK_FEATHERFROST:
                plants(w, r, x0, z0, 14, BandThreeBlocks.featherfrost);
                return true;
            case MAK_RUBY:
                for (int n = 1 + r.nextInt(3), i = 0; i < n; i++) spike(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 6 + r.nextInt(10), 2,
                    BandThreeBlocks.rubyIce);
                return true;
            case MAK_SKY_EGG:
                if (r.nextInt(2) == 0) egg(w, r, x0 + 4 + r.nextInt(8), z0 + 4 + r.nextInt(8), BandThreeBlocks.eggStone);
                if (cacheChunk(terrain, w, p, cx, cz, Life.MAK_SKY_EGG)) ringCache(w, r, cx, cz, p, BandThreeBlocks.eggStone, 3);
                return true;
            // ---- Pluto ----
            case PLU_ROSE:
            case PLU_TAN:
            case PLU_GREY:
            case PLU_WHITE:
                if (r.nextInt(3) == 0) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                return true;
            case PLU_HEART:
                cells(w, x0, z0, BandThreeBlocks.cellRidge);
                return true;
            case PLU_BLADES:
                for (int n = 3 + r.nextInt(3), i = 0; i < n; i++) spike(w, r, x0 + 1 + r.nextInt(14), z0 + 1 + r.nextInt(14), 14 + r.nextInt(30), 1,
                    BandThreeBlocks.iceBlade);
                return true;
            case PLU_DARK_BELT:
                speckle(w, r, x0, z0, 4, PlanetBlocks.marsFrost);
                return true;
            case PLU_HEARTGLASS:
                cells(w, x0, z0, BandThreeBlocks.heartglass);
                if (cacheChunk(terrain, w, p, cx, cz, Life.PLU_HEARTGLASS)) ringCache(w, r, cx, cz, p, BandThreeBlocks.heartglass, 2);
                return true;
            case PLU_BARROWS:
                if (r.nextInt(2) == 0) cairn(w, r, x0 + 3 + r.nextInt(10), z0 + 3 + r.nextInt(10), 2 + r.nextInt(2), BandThreeBlocks.barrowStone);
                if (cacheChunk(terrain, w, p, cx, cz, Life.PLU_BARROWS)) ringCache(w, r, cx, cz, p, BandThreeBlocks.barrowStone, 3);
                return true;
            // ---- Haumea ----
            case HAU_CRYSTAL:
                speckle(w, r, x0, z0, 3, BandThreeBlocks.shardBlock);
                return true;
            case HAU_SPIN:
            case HAU_RED_SPOT:
                if (r.nextInt(3) == 0) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                return true;
            case HAU_RINGLIGHT:
                speckle(w, r, x0, z0, 3, BandThreeBlocks.prismCrystal);
                return true;
            case HAU_SHATTER:
                floaters(w, r, x0, z0, 6, BandThreeBlocks.shardBlock);
                return true;
            case HAU_PRISM:
                for (int n = 2 + r.nextInt(3), i = 0; i < n; i++) shard(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 4 + r.nextInt(8),
                    BandThreeBlocks.prismCrystal);
                if (cacheChunk(terrain, w, p, cx, cz, Life.HAU_PRISM)) ringCache(w, r, cx, cz, p, BandThreeBlocks.prismCrystal, 3);
                return true;
            // ---- Alpha Centauri Bb ----
            case ACE_WASTES:
            case ACE_FLATS:
                if (r.nextInt(3) == 0) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                return true;
            case ACE_SLAG:
                speckle(w, r, x0, z0, 3, BandTwoBlocks.blackGlass);
                return true;
            case ACE_FIRETHORN:
                plants(w, r, x0, z0, 14, BandThreeBlocks.firethorn);
                return true;
            case ACE_MOLTEN:
                BandTwo.pools(w, r, x0, z0, Blocks.lava);
                BandTwo.rim(w, r, x0, z0, Blocks.lava, BandTwoBlocks.slagGlass);
                return true;
            case ACE_BRASS:
                trees(w, r, x0, z0, 4 + r.nextInt(3), Tree.BRASS);
                return true;
            case ACE_DRAGONBONE:
                if (r.nextInt(2) == 0) BandTwo.arch(w, r, x0 + 4 + r.nextInt(8), z0 + 4 + r.nextInt(8), BandThreeBlocks.boneArch, BandThreeBlocks.boneArch);
                if (cacheChunk(terrain, w, p, cx, cz, Life.ACE_DRAGONBONE)) ringCache(w, r, cx, cz, p, BandThreeBlocks.boneArch, 3);
                return true;
            case ACE_SUNWELL:
                for (int n = 1 + r.nextInt(2), i = 0; i < n; i++) shard(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 5 + r.nextInt(8),
                    BandThreeBlocks.sunwellGlass);
                return true;
            // ---- Barnarda E ----
            case BRE_PRESSED:
            case BRE_FOLDS:
                if (r.nextInt(3) == 0) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                return true;
            case BRE_FOG:
                BandTwo.cloud(w, r, x0, z0, BandTwoBlocks.cloudBlock);
                BandTwo.cloud(w, r, x0, z0, BandTwoBlocks.cloudBlock);
                return true;
            case BRE_IRON_FERN:
                plants(w, r, x0, z0, 16, BandThreeBlocks.ironFern);
                return true;
            case BRE_GOLD_VEIN:
                speckle(w, r, x0, z0, 8, BandThreeBlocks.goldFleck);
                return true;
            case BRE_GARDENS:
                plants(w, r, x0, z0, 12, BandThreeBlocks.spiralPlant);
                if (cacheChunk(terrain, w, p, cx, cz, Life.BRE_GARDENS)) ringCache(w, r, cx, cz, p, BandThreeBlocks.goldFleck, 2);
                return true;
            case BRE_ANVIL:
                speckle(w, r, x0, z0, 4, BandThreeBlocks.goldFleck);
                return true;
            // ---- Barnarda F ----
            case BRF_PALE:
            case BRF_SHATTERED:
                if (r.nextInt(3) == 0) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                return true;
            case BRF_LICHEN:
                plants(w, r, x0, z0, 14, BandThreeBlocks.glowLichen);
                return true;
            case BRF_RADIANT:
                speckle(w, r, x0, z0, 8, BandThreeBlocks.radiantCrystal);
                return true;
            case BRF_ENDER:
                for (int n = 1 + r.nextInt(3), i = 0; i < n; i++) spike(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 4 + r.nextInt(4), 0,
                    BandThreeBlocks.standingStone);
                return true;
            case BRF_EYE:
                speckle(w, r, x0, z0, 6, BandThreeBlocks.radiantCrystal);
                disc(w, x0 + 8, z0 + 8, 3, BandTwoBlocks.blackGlass);
                if (cacheChunk(terrain, w, p, cx, cz, Life.BRF_EYE)) ringCache(w, r, cx, cz, p, BandThreeBlocks.radiantCrystal, 2);
                return true;
            case BRF_STARBRIDGE:
                floaters(w, r, x0, z0, 4, BandThreeBlocks.starbridgeStone);
                return true;
            // ---- Vega B ----
            case VEG_GLARE:
            case VEG_GLASS_DUNES:
            case VEG_SHIMMER:
                if (r.nextInt(3) == 0) speckle(w, r, x0, z0, 2, BandThreeBlocks.lightfallGlass);
                return true;
            case VEG_PRISM_FOREST:
                trees(w, r, x0, z0, 4 + r.nextInt(3), Tree.PRISMWOOD);
                return true;
            case VEG_BLUE_FIRE:
                plants(w, r, x0, z0, 14, BandThreeBlocks.blueFlame);
                return true;
            case VEG_MIRROR:
                BandTwo.pools(w, r, x0, z0, Blocks.water);
                return true;
            case VEG_LIGHTFALL:
                for (int n = 1 + r.nextInt(3), i = 0; i < n; i++) shard(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 6 + r.nextInt(14),
                    BandThreeBlocks.lightfallGlass);
                return true;
            case VEG_SPECTRUM:
                speckle(w, r, x0, z0, 10, BandThreeBlocks.prismCrystal);
                if (cacheChunk(terrain, w, p, cx, cz, Life.VEG_SPECTRUM)) ringCache(w, r, cx, cz, p, BandThreeBlocks.prismCrystal, 3);
                return true;
            // ---- T Ceti E ----
            case TCE_KELP:
                kelp(w, r, x0, z0, 10, 4 + r.nextInt(10));
                return true;
            case TCE_REEF:
                BandTwo.underwater(w, r, x0, z0, 6, BandThreeBlocks.glowKelp);
                return true;
            case TCE_STORM_COAST:
                if (r.nextInt(2) == 0) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                return true;
            case TCE_KELP_MATS:
                BandTwo.mats(w, r, x0, z0, BandThreeBlocks.kelpMat);
                return true;
            case TCE_BAY:
                BandTwo.underwater(w, r, x0, z0, 8, BandThreeBlocks.glowKelp);
                return true;
            case TCE_ARCH:
                if (r.nextInt(3) == 0) seaArch(w, r, x0 + 8, z0 + 8, BandThreeBlocks.glyphStone);
                return true;
            case TCE_ABYSS:
                BandTwo.underwater(w, r, x0, z0, 4, BandThreeBlocks.ventStone);
                return true;
            case TCE_OPEN_SEA:
            case TCE_ISLANDS:
                return true;
            default:
                return true;
        }
    }

    // ---- shapes ---------------------------------------------------------------------------------------------------

    /** A stone egg, half buried, longer than wide. */
    static void egg(World w, Random r, int x, int z, Block b) {
        int y = w.getHeightValue(x, z) - 2, rad = 2 + r.nextInt(2), tall = rad * 2 + 2;
        if (y < 4 || y + tall >= 250) return;
        for (int ay = -rad; ay <= tall; ay++) for (int ax = -rad; ax <= rad; ax++) for (int az = -rad; az <= rad; az++) {
            double h = ay < 0 ? (double) ay / rad : (double) ay / tall;
            if (ax * ax + az * az <= rad * rad * (1 - h * h) + 0.5) w.setBlock(x + ax, y + ay, z + az, b, 0, 2);
        }
    }

    /** Polygon cells: low ridges of a block on a 7-block grid, one higher than the ground (Pluto's heart). */
    static void cells(World w, int x0, int z0, Block ridge) {
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            boolean seam = Math.floorMod(x + (z / 7) * 3, 7) == 0 || Math.floorMod(z + (x / 7) * 2, 7) == 0;
            if (!seam) continue;
            int y = w.getHeightValue(x, z);
            if (y > 2 && y < 250 && w.isAirBlock(x, y, z)) w.setBlock(x, y, z, ridge, 0, 2);
        }
    }

    /** Blocks hanging in the air over the ground, 4 to 12 above it (Haumea's flung shards, Starbridge's floating stones). */
    static void floaters(World w, Random r, int x0, int z0, int n, Block b) {
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = w.getHeightValue(x, z) + 4 + r.nextInt(9);
            if (y < 250 && w.isAirBlock(x, y, z)) w.setBlock(x, y, z, b, 0, 2);
        }
    }

    /** A flat disc of a block laid into the ground (the Eye's black pupil). */
    static void disc(World w, int x, int z, int rad, Block b) {
        for (int ax = -rad; ax <= rad; ax++) for (int az = -rad; az <= rad; az++) {
            if (ax * ax + az * az > rad * rad) continue;
            int y = w.getHeightValue(x + ax, z + az) - 1;
            if (y > 2 && y < 250) w.setBlock(x + ax, y, z + az, b, 0, 2);
        }
    }

    /** Glowing kelp: columns from the sea floor up through the water, short of its top. */
    static void kelp(World w, Random r, int x0, int z0, int n, int tall) {
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = w.getHeightValue(x, z) - 1;
            while (y > 4 && w.getBlock(x, y, z).getMaterial().isLiquid()) y--;
            if (y <= 4 || w.getBlock(x, y + 1, z).getMaterial() != net.minecraft.block.material.Material.water) continue;
            for (int k = 1; k <= tall && w.getBlock(x, y + k + 1, z).getMaterial() == net.minecraft.block.material.Material.water; k++)
                w.setBlock(x, y + k, z, BandThreeBlocks.glowKelp, 0, 2);
        }
    }

    /** A great stone arch rising from the sea floor and over the water. */
    static void seaArch(World w, Random r, int x, int z, Block b) {
        int y = w.getHeightValue(x, z) - 1;
        while (y > 4 && w.getBlock(x, y, z).getMaterial().isLiquid()) y--;
        int span = 5 + r.nextInt(4), top = Math.min(240, Planet.TCETI_E.waterTop + 8 + r.nextInt(8));
        if (y < 4 || top <= y) return;
        boolean ax = r.nextBoolean();
        for (int i = -span; i <= span; i++) {
            double t = (double) i / span;
            int yy = y + (int) Math.round((top - y) * (1 - t * t));
            int bx = ax ? x + i : x, bz = ax ? z : z + i;
            for (int k = y; k <= yy; k++) if (Math.abs(i) >= span - 1 || k >= yy - 1) {
                w.setBlock(bx, k, bz, b, 0, 2);
                w.setBlock(bx + (ax ? 0 : 1), k, bz + (ax ? 1 : 0), b, 0, 2);
            }
        }
    }

    // ---- the self-test's part ----------------------------------------------------------------------------------------

    /** The rare biome of each band III world whose patches the self-test checks for a cache (T Ceti E: none, its rare biomes are under water). */
    static Life cacheLife(Planet p) {
        if (p == Planet.MAKEMAKE) return Life.MAK_SKY_EGG;
        if (p == Planet.PLUTO) return Life.PLU_BARROWS;
        if (p == Planet.HAUMEA) return Life.HAU_PRISM;
        if (p == Planet.ACENTAURI) return Life.ACE_DRAGONBONE;
        if (p == Planet.BARNARDA_E) return Life.BRE_GARDENS;
        if (p == Planet.BARNARDA_F) return Life.BRF_EYE;
        if (p == Planet.VEGA_B) return Life.VEG_SPECTRUM;
        return null;
    }

    /** Glass-like tops band III lays as ground (the self-test reads the ground under them). */
    static boolean groundBlock(Block b) {
        return b == BandThreeBlocks.rubyIce || b == BandThreeBlocks.heartglass || b == BandThreeBlocks.coralStone || b == BandThreeBlocks.kelpMat;
    }

    static net.minecraft.world.chunk.IChunkProvider ownGenerator(Planet p, World w, long sd) {
        if (p == Planet.MAKEMAKE) return new galaxyspace.SolarSystem.planets.makemake.dimension.ChunkProviderMakemake(w, sd, true);
        if (p == Planet.PLUTO) return new galaxyspace.SolarSystem.planets.pluto.dimension.ChunkProviderPluto(w, sd, true);
        if (p == Planet.HAUMEA) return new galaxyspace.SolarSystem.planets.haumea.dimension.ChunkProviderHaumea(w, sd, true);
        if (p == Planet.ACENTAURI) return new galaxyspace.ACentauriSystem.planets.aCentauriBb.dimension.ChunkProviderACentauri(w, sd, true);
        if (p == Planet.BARNARDA_E) return new galaxyspace.BarnardsSystem.planets.barnardaE.dimension.ChunkProviderBarnardaE(w, sd, true);
        if (p == Planet.BARNARDA_F) return new galaxyspace.BarnardsSystem.planets.barnardaF.dimension.ChunkProviderBarnardaF(w, sd, true);
        if (p == Planet.VEGA_B) return new galaxyspace.VegaSystem.planets.vegaB.dimension.ChunkProviderVegaB(w, sd, true);
        return new galaxyspace.TCetiSystem.planets.tcetiE.dimension.ChunkProviderTCetiE(w, sd, true);
    }

    static net.minecraft.world.chunk.IChunkProvider ourGenerator(Planet p, World w, long sd) {
        if (p == Planet.MAKEMAKE) return new ValierMakemakeChunkProvider(w, sd, true);
        if (p == Planet.PLUTO) return new ValierPlutoChunkProvider(w, sd, true);
        if (p == Planet.HAUMEA) return new ValierHaumeaChunkProvider(w, sd, true);
        if (p == Planet.ACENTAURI) return new ValierACentauriChunkProvider(w, sd, true);
        if (p == Planet.BARNARDA_E) return new ValierBarnardaEChunkProvider(w, sd, true);
        if (p == Planet.BARNARDA_F) return new ValierBarnardaFChunkProvider(w, sd, true);
        if (p == Planet.VEGA_B) return new ValierVegaBChunkProvider(w, sd, true);
        return new ValierTCetiEChunkProvider(w, sd, true);
    }

    private static int count(java.util.Map<Block, Integer> n, Block b) {
        return n.getOrDefault(b, 0);
    }

    /** A band III biome's ground and features, from the blocks counted round it (true for other bands' biomes). */
    static boolean looksRight(PlanetBiome b, java.util.Map<Block, Integer> n, int top, int lo, int hi, int high) {
        if (!band3(b.planet)) return true;
        switch (b.life) {
            case MAK_EMBER_ICE: return count(n, BandThreeBlocks.emberIce) > 10;
            case MAK_FEATHERFROST: return count(n, BandThreeBlocks.featherfrost) > 10;
            case MAK_RUBY: return count(n, BandThreeBlocks.rubyIce) > 100;
            case MAK_SKY_EGG: return count(n, BandThreeBlocks.eggStone) > 10;
            case PLU_HEART: return count(n, BandThreeBlocks.nitrogenGlacier) > 100 && count(n, BandThreeBlocks.cellRidge) > 20;
            case PLU_BLADES: return count(n, BandThreeBlocks.iceBlade) > 20;
            case PLU_DARK_BELT: return count(n, BandThreeBlocks.darkFrost) > 100;
            case PLU_HEARTGLASS: return count(n, BandThreeBlocks.heartglass) > 20;
            case PLU_BARROWS: return count(n, BandThreeBlocks.barrowStone) > 5;
            case HAU_CRYSTAL: return count(n, BandThreeBlocks.crystalIce) > 100;
            case HAU_SPIN: return count(n, BandThreeBlocks.spinIce) > 100;
            case HAU_RED_SPOT: return count(n, BandThreeBlocks.redSpotFrost) > 100;
            case HAU_SHATTER: return high > 0 || count(n, BandThreeBlocks.shardBlock) > 5;
            case HAU_PRISM: return count(n, BandThreeBlocks.prismCrystal) > 10;
            case ACE_SLAG: return count(n, BandTwoBlocks.slagGlass) > 100;
            case ACE_FIRETHORN: return count(n, BandThreeBlocks.firethorn) > 10;
            case ACE_MOLTEN: return count(n, Blocks.lava) > 10 && count(n, BandTwoBlocks.slagGlass) > 0;
            case ACE_BRASS: return count(n, BandThreeBlocks.brassLog) > 5;
            case ACE_DRAGONBONE: return count(n, BandThreeBlocks.boneArch) > 5;
            case ACE_SUNWELL: return count(n, BandThreeBlocks.sunwellGlass) > 5;
            case BRE_FOLDS: return hi - lo >= 10;
            case BRE_FOG: return count(n, BandTwoBlocks.cloudBlock) > 5;
            case BRE_IRON_FERN: return count(n, BandThreeBlocks.ironFern) > 10;
            case BRE_GOLD_VEIN: return hi - lo >= 15 && count(n, BandThreeBlocks.goldFleck) > 0;
            case BRE_GARDENS: return count(n, BandThreeBlocks.spiralPlant) > 10;
            case BRF_LICHEN: return count(n, BandThreeBlocks.glowLichen) > 10;
            case BRF_RADIANT: return count(n, BandThreeBlocks.radiantCrystal) > 10;
            case BRF_ENDER: return count(n, BandThreeBlocks.standingStone) > 3;
            case BRF_EYE: return count(n, BandTwoBlocks.blackGlass) > 5;
            case BRF_STARBRIDGE: return hi - lo >= 15;
            case VEG_GLASS_DUNES: return count(n, BandThreeBlocks.glassCrust) > 100;
            case VEG_PRISM_FOREST: return count(n, BandThreeBlocks.prismwoodLog) > 5;
            case VEG_BLUE_FIRE: return count(n, BandThreeBlocks.blueFlame) > 10;
            case VEG_LIGHTFALL: return count(n, BandThreeBlocks.lightfallGlass) > 5;
            case VEG_SPECTRUM: return count(n, BandThreeBlocks.prismCrystal) > 10;
            case TCE_OPEN_SEA: case TCE_KELP: case TCE_KELP_MATS: case TCE_ABYSS: case TCE_ARCH: return count(n, Blocks.water) > 100;
            case TCE_ISLANDS: case TCE_STORM_COAST: return count(n, BandThreeBlocks.seaGrass) > 20;
            case TCE_REEF: return count(n, BandThreeBlocks.coralStone) > 50;
            case TCE_BAY: return count(n, BandThreeBlocks.glowSand) > 50;
            default:
                return top > 100;
        }
    }
}
