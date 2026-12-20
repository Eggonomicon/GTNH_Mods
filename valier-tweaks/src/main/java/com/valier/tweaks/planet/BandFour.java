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
 * 2.13.0: Amun-Ra's worlds: Neper, Maahes, Anubis, Horus and Seth (band III, rocket tier 9). Their biomes (44, from docs/planets), what
 * links them to Amun-Ra's blocks, and what grows in each. Everything under the top four blocks stays each world's own rock (stone, basalt,
 * obsidian, hardened clay), so GregTech's and Amun-Ra's ores form as before; Amun-Ra's own world generators (Anubis' villages, Horus'
 * pyramids and volcanoes, Seth's crystal formations and volcanoes) still run.
 */
final class BandFour {

    private BandFour() {}

    // ---- biomes ---------------------------------------------------------------------------------------------------

    static void make(Planet p, int[] id) {
        if (!PlanetBiomes.free(p, id, count(p))) return;
        if (p == Planet.NEPER) neper(p, id);
        else if (p == Planet.MAAHES) maahes(p, id);
        else if (p == Planet.ANUBIS) anubis(p, id);
        else if (p == Planet.HORUS) horus(p, id);
        else if (p == Planet.SETH) seth(p, id);
    }

    static int count(Planet p) {
        for (int i = 0; i < Planet.AMUNRA.length; i++) if (Planet.AMUNRA[i] == p) return com.valier.tweaks.TweaksConfig.AMUNRA_COUNTS[i];
        return 0;
    }

    static boolean amunra(Planet p) {
        return p != null && java.util.Arrays.asList(Planet.AMUNRA).contains(p);
    }

    private static void done(Planet p, PlanetBiome fallback, PlanetBiome... all) {
        p.all = all;
        p.fallback = fallback;
        p.made = true;
    }

    private static void neper(Planet p, int[] id) {
        PlanetBiome meadows = b(p, id, 0, "Golden Meadows", 0xC8C060, 14, Life.NEP_MEADOWS).land(54, 3, 0).colours(0xC8C060, 0xB8B858, 0x3070E0);
        PlanetBiome orchards = b(p, id, 1, "Ancient Orchards", 0x90B080, 14, Life.NEP_ORCHARDS).land(55, 3, 0).colours(0x98B888, 0xA8C0A0, 0x3070E0);
        PlanetBiome rivers = b(p, id, 2, "River Vales", 0x50A040, 14, Life.NEP_RIVERS).land(50, 3, 0).cut(9, 0.25, 0).wet(1).colours(0x58B048, 0x50A040, 0x2088F0);
        PlanetBiome concrete = b(p, id, 3, "Old Concrete Plains", 0xA0B890, 14, Life.NEP_CONCRETE).land(54, 2, 0).colours(0xA8C098, 0xA0B890, 0x6080A0);
        PlanetBiome moonlit = b(p, id, 4, "Moonlit Woods", 0x304880, 8, Life.NEP_MOONLIT).land(56, 3, 0).colours(0x405890, 0x304880, 0x203880);
        PlanetBiome terraces = b(p, id, 5, "Terraced Hills", 0x60A050, 8, Life.NEP_TERRACES).land(62, 6, 10).shape(0, 0, 0, 1).colours(0x68B058, 0x60A050, 0x3070E0);
        PlanetBiome lotus = b(p, id, 6, "Lotus Lakes", 0xE0A0C0, 8, Life.NEP_LOTUS).land(52, 2, 0).cut(0, 0.03, 7).wet(1).colours(0xE8A8C8, 0xE0A0C0, 0x40B090);
        PlanetBiome hanging = b(p, id, 7, "The Hanging Gardens", 0x30C060, 4, Life.NEP_HANGING).land(50, 2, 0).cut(0, 0.03, 6).wet(1).colours(0x38D068, 0x30C060, 0x30D0A0);
        PlanetBiome starseed = b(p, id, 8, "Starseed Grove", 0xE8F0F8, 4, Life.NEP_STARSEED).land(56, 2, 0).colours(0xF0F8FF, 0xE8F0F8, 0xC0D0E0);
        PlanetBiome city = b(p, id, 9, "The Sleeping City", 0x70A060, 4, Life.NEP_CITY).land(55, 2, 0).colours(0x78A868, 0x70A060, 0x80A0C0);
        done(p, meadows, meadows, orchards, rivers, concrete, moonlit, terraces, lotus, hanging, starseed, city);
    }

    private static void maahes(Planet p, int[] id) {
        PlanetBiome jungle = b(p, id, 0, "Methane Jungle", 0x308878, 14, Life.MAA_JUNGLE).land(61, 3, 0).colours(0x389080, 0x308878, 0x306860);
        PlanetBiome pods = b(p, id, 1, "Pod Fields", 0x60A050, 14, Life.MAA_PODS).land(60, 2, 0).colours(0x68A858, 0x60A050, 0x406840);
        PlanetBiome basalt = b(p, id, 2, "Basalt Lowlands", 0x304848, 14, Life.MAA_BASALT).land(57, 2, 0).colours(0x385050, 0x304848, 0x203838);
        PlanetBiome bugs = b(p, id, 3, "Bug Hollows", 0xA0C040, 8, Life.MAA_BUGS).land(57, 2, 0).craters(0.6, 2, 1.2, 1).colours(0xA8C848, 0xA0C040, 0x708030);
        PlanetBiome giant = b(p, id, 4, "Giant Pod Forest", 0x8050A0, 8, Life.MAA_GIANT_POD).land(61, 3, 0).colours(0x8858A8, 0x8050A0, 0x604080);
        PlanetBiome mire = b(p, id, 5, "Mire Pools", 0x507840, 8, Life.MAA_MIRE).land(55, 1, 0).cut(0, 0.03, 6).wet(1).colours(0x588048, 0x507840, 0x406030);
        PlanetBiome breathing = b(p, id, 6, "The Breathing Grove", 0x40C0B0, 4, Life.MAA_BREATHING).land(61, 2, 0).colours(0x48C8B8, 0x40C0B0, 0x30A090);
        PlanetBiome glowpod = b(p, id, 7, "Glowpod Caverns", 0x9050D0, 4, Life.MAA_GLOWPOD).land(63, 2, 0).cut(24, 0.12, 0).colours(0x9858D8, 0x9050D0, 0x8040C0);
        PlanetBiome hive = b(p, id, 8, "The Hive", 0xD09030, 4, Life.MAA_HIVE).land(61, 2, 0).shape(18, 0, 0, 0).colours(0xD89838, 0xD09030, 0xB07020);
        done(p, jungle, jungle, pods, basalt, bugs, giant, mire, breathing, glowpod, hive);
    }

    private static void anubis(Planet p, int[] id) {
        PlanetBiome dust = b(p, id, 0, "Dust Plains", 0x707070, 14, Life.ANU_DUST).land(72, 2, 0).craters(0.6, 1, 1, 1).colours(0x787878, 0x707070, 0x101820);
        PlanetBiome regolith = b(p, id, 1, "Regolith Highlands", 0x484848, 14, Life.ANU_REGOLITH).land(78, 4, 6).colours(0x505050, 0x484848, 0x101820);
        PlanetBiome flows = b(p, id, 2, "Frozen Basalt Flows", 0x202838, 14, Life.ANU_FLOWS).land(72, 3, 0).shape(0, 0, 6, 0).colours(0x283040, 0x202838, 0x101820);
        PlanetBiome rime = b(p, id, 3, "Rime Crags", 0xE0E8F0, 8, Life.ANU_RIME).land(82, 6, 14).colours(0xE8F0F8, 0xE0E8F0, 0xB0C0D0);
        PlanetBiome scars = b(p, id, 4, "Dust Storm Scars", 0x606060, 8, Life.ANU_SCARS).land(72, 2, 0).shape(0, 0, 10, 0).colours(0x686868, 0x606060, 0x101820);
        PlanetBiome cold = b(p, id, 5, "Cold Light Fields", 0x80B0F0, 8, Life.ANU_COLD_LIGHT).land(72, 2, 0).colours(0x88B8F8, 0x80B0F0, 0x6090E0);
        PlanetBiome mirror = b(p, id, 6, "The Black Mirror", 0x101018, 4, Life.ANU_MIRROR).land(70, 0, 0).colours(0x181820, 0x101018, 0x000008);
        PlanetBiome gate = b(p, id, 7, "The Frozen Gate", 0x5080D0, 4, Life.ANU_GATE).land(72, 2, 0).colours(0x5888D8, 0x5080D0, 0x4070C0);
        done(p, dust, dust, regolith, flows, rime, scars, cold, mirror, gate);
    }

    private static void horus(Planet p, int[] id) {
        PlanetBiome dunes = b(p, id, 0, "Obsidian Dunes", 0x281838, 14, Life.HOR_DUNES).land(62, 2, 0).shape(0, 10, 0, 0).colours(0x302040, 0x281838, 0xE06020);
        PlanetBiome glass = b(p, id, 1, "Glass Plains", 0x101010, 14, Life.HOR_GLASS).land(61, 1, 0).colours(0x181818, 0x101010, 0xE06020);
        PlanetBiome volcanic = b(p, id, 2, "Volcanic Fields", 0x803020, 14, Life.HOR_VOLCANIC).land(64, 4, 6).colours(0x883828, 0x803020, 0xE06020);
        PlanetBiome delta = b(p, id, 3, "Lava Delta", 0xE07020, 8, Life.HOR_DELTA).land(58, 1, 0).cut(6, 0.08, 0).wet(1).colours(0xE87828, 0xE07020, 0xF08020);
        PlanetBiome columns = b(p, id, 4, "Basalt Columns", 0x584860, 8, Life.HOR_COLUMNS).land(64, 3, 0).colours(0x605068, 0x584860, 0xE06020);
        PlanetBiome ember = b(p, id, 5, "Ember Glass Gardens", 0xC03020, 8, Life.HOR_EMBER).land(62, 2, 0).colours(0xC83828, 0xC03020, 0xF04020);
        PlanetBiome eye = b(p, id, 6, "The Eye of Horus Plateau", 0xE0B040, 4, Life.HOR_EYE).land(80, 2, 0).colours(0xE8B848, 0xE0B040, 0xF0C040);
        PlanetBiome library = b(p, id, 7, "The Burning Library", 0xC08030, 4, Life.HOR_LIBRARY).land(62, 2, 0).colours(0xC88838, 0xC08030, 0xE06020);
        done(p, dunes, dunes, glass, volcanic, delta, columns, ember, eye, library);
    }

    private static void seth(Planet p, int[] id) {
        PlanetBiome shelf = b(p, id, 0, "Ice Shelf", 0xF0F8FF, 14, Life.SET_SHELF).land(34, 3, 0).wet(2).colours(0xF0F8FF, 0xE8F0F8, 0x102050);
        PlanetBiome coral = b(p, id, 1, "Coral Floor", 0x40B0A0, 14, Life.SET_CORAL).land(30, 3, 0).wet(2).colours(0x48B8A8, 0x40B0A0, 0x20A090);
        PlanetBiome clay = b(p, id, 2, "Clay Deeps", 0xA08050, 14, Life.SET_CLAY).land(20, 3, 0).wet(2).colours(0xA88858, 0xA08050, 0x105050);
        PlanetBiome cracks = b(p, id, 3, "Crack Fields", 0x80B0E0, 8, Life.SET_CRACKS).land(32, 3, 0).wet(2).colours(0x88B8E8, 0x80B0E0, 0x1040A0);
        PlanetBiome crystal = b(p, id, 4, "Crystal Reefs", 0x9060D0, 8, Life.SET_CRYSTAL).land(28, 3, 0).wet(2).colours(0x9868D8, 0x9060D0, 0x6040C0);
        PlanetBiome vents = b(p, id, 5, "Vent Gardens", 0xC05030, 8, Life.SET_VENTS).land(26, 3, 0).wet(2).colours(0xC85838, 0xC05030, 0xC08030);
        PlanetBiome lantern = b(p, id, 6, "The Lantern Trench", 0xE0B040, 4, Life.SET_LANTERN).land(24, 2, 0).cut(12, 0.1, 0).wet(2).colours(0xE8B848, 0xE0B040, 0xE0B040);
        PlanetBiome crown = b(p, id, 7, "The Sunken Crown", 0xE080A0, 4, Life.SET_CROWN).land(32, 2, 0).wet(2).colours(0xE888A8, 0xE080A0, 0xE070A0);
        PlanetBiome dark = b(p, id, 8, "The Silent Dark", 0x202020, 4, Life.SET_DARK).land(12, 2, 0).wet(2).colours(0x282828, 0x202020, 0x000000);
        done(p, shelf, shelf, coral, clay, cracks, crystal, vents, lantern, crown, dark);
    }

    // ---- what links them to Amun-Ra ----------------------------------------------------------------------------------

    private static void ground(Planet p, Block rock, int rockMeta, Block dirt, int dirtMeta, Block turf, int turfMeta) {
        p.rock = rock;
        p.rockMeta = rockMeta;
        p.dirt = dirt;
        p.dirtMeta = dirtMeta;
        p.turf = turf;
        p.turfMeta = turfMeta;
    }

    private static void ground(Planet p, micdoodle8.mods.galacticraft.api.prefab.core.BlockMetaPair rock,
        micdoodle8.mods.galacticraft.api.prefab.core.BlockMetaPair dirt, micdoodle8.mods.galacticraft.api.prefab.core.BlockMetaPair turf) {
        ground(p, rock.getBlock(), rock.getMetadata(), dirt.getBlock(), dirt.getMetadata(), turf.getBlock(), turf.getMetadata());
    }

    private static void tops(Planet p, Block top, int meta, String... biomes) {
        for (String n : biomes) {
            PlanetBiome b = p.biome(n);
            if (b != null) b.top(top, meta);
        }
    }

    private static void tops(Planet p, Block top, String... biomes) {
        tops(p, top, 0, biomes);
    }

    static void link(List<BiomeGenBase> villages) {
        BiomeGenBase space = micdoodle8.mods.galacticraft.core.world.gen.BiomeGenBaseOrbit.space; // read only: its spawns are copied
        Planet ne = Planet.NEPER, ma = Planet.MAAHES, an = Planet.ANUBIS, ho = Planet.HORUS, se = Planet.SETH;
        // each world's own rock (GregTech's stone type for it), dirt and turf, as Amun-Ra lays them
        ground(ne, Blocks.stone, 0, Blocks.dirt, 0, Blocks.grass, 0);
        ground(ma, de.katzenpapst.amunra.block.ARBlocks.blockBasalt, de.katzenpapst.amunra.block.ARBlocks.blockMethaneDirt,
            de.katzenpapst.amunra.block.ARBlocks.blockMethaneGrass);
        ground(an, de.katzenpapst.amunra.block.ARBlocks.blockBasalt, de.katzenpapst.amunra.block.ARBlocks.blockBasaltRegolith,
            de.katzenpapst.amunra.block.ARBlocks.blockDust);
        ground(ho, Blocks.obsidian, 0, de.katzenpapst.amunra.block.ARBlocks.blockObsidiGravel.getBlock(),
            de.katzenpapst.amunra.block.ARBlocks.blockObsidiGravel.getMetadata(), de.katzenpapst.amunra.block.ARBlocks.blockObsidiSand.getBlock(),
            de.katzenpapst.amunra.block.ARBlocks.blockObsidiSand.getMetadata());
        ground(se, Blocks.hardened_clay, 0, Blocks.clay, 0, Blocks.clay, 0);
        for (Planet p : Planet.AMUNRA) if (p.made) for (PlanetBiome b : p.all) b.copySpawns(space);
        ne.wetBlock = Blocks.water;
        ma.wetBlock = Blocks.water;
        ho.wetBlock = Blocks.lava;
        se.wetBlock = Blocks.water;
        ne.islands = Life.NEP_HANGING;
        ne.islandTop = BandFourBlocks.goldGrass;
        // the surface of each biome
        tops(ne, BandFourBlocks.goldGrass, "Golden Meadows", "Starseed Grove", "The Hanging Gardens");
        tops(ne, Blocks.grass, "Ancient Orchards", "River Vales", "Old Concrete Plains", "Moonlit Woods", "Terraced Hills", "Lotus Lakes", "The Sleeping City");
        micdoodle8.mods.galacticraft.api.prefab.core.BlockMetaPair mg = de.katzenpapst.amunra.block.ARBlocks.blockMethaneGrass,
            bs = de.katzenpapst.amunra.block.ARBlocks.blockBasalt, dust = de.katzenpapst.amunra.block.ARBlocks.blockDust,
            reg = de.katzenpapst.amunra.block.ARBlocks.blockBasaltRegolith, uw = de.katzenpapst.amunra.block.ARBlocks.blockUnderwaterGrass,
            os = de.katzenpapst.amunra.block.ARBlocks.blockObsidiSand;
        tops(ma, mg.getBlock(), mg.getMetadata(), "Methane Jungle", "Pod Fields", "Giant Pod Forest", "The Breathing Grove", "Glowpod Caverns", "Mire Pools");
        tops(ma, bs.getBlock(), bs.getMetadata(), "Basalt Lowlands");
        tops(ma, BandFourBlocks.hiveResin, "The Hive");
        tops(ma, mg.getBlock(), mg.getMetadata(), "Bug Hollows");
        tops(an, dust.getBlock(), dust.getMetadata(), "Dust Plains", "Dust Storm Scars", "Cold Light Fields", "The Frozen Gate");
        tops(an, reg.getBlock(), reg.getMetadata(), "Regolith Highlands");
        tops(an, bs.getBlock(), bs.getMetadata(), "Frozen Basalt Flows");
        tops(an, BandFourBlocks.rimeBasalt, "Rime Crags");
        tops(an, BandFourBlocks.blackIce, "The Black Mirror");
        tops(ho, os.getBlock(), os.getMetadata(), "Obsidian Dunes", "Volcanic Fields", "Lava Delta", "The Burning Library");
        tops(ho, Blocks.obsidian, "Glass Plains", "The Eye of Horus Plateau", "Basalt Columns", "Ember Glass Gardens");
        tops(se, uw.getBlock(), uw.getMetadata(), "Coral Floor", "Crystal Reefs", "The Sunken Crown");
        tops(se, Blocks.clay, "Ice Shelf", "Clay Deeps", "Crack Fields", "The Lantern Trench");
        tops(se, Blocks.hardened_clay, "Vent Gardens");
        tops(se, BandFourBlocks.floorSponge, "The Silent Dark");
        BandFourPeoples.link(villages);
    }

    /** The bottom of Seth's ice crust: Amun-Ra's Seth is packed ice from about y 60 up, and GregTech's Seth veins lie in it. */
    static final int CRUST = 60;

    /** Seth's crust: its sea is packed ice from {@link #CRUST} up under snow (with glints of ice); in Crack Fields lanes stay open. */
    static void sethIce(PlanetTerrain t, int cx, int cz, Block[] ids, byte[] meta) {
        int top = Planet.SETH.waterTop;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int c = x * 16 + z, i = c * 256;
            if (ids[i + top] != Blocks.water) continue;
            if (t.biomeAt(c).life == Life.SET_CRACKS && Math.floorMod((cx << 4) + x + ((cz << 4) + z) / 3, 11) < 3) continue;
            for (int y = CRUST; y < top; y++) if (ids[i + y] == Blocks.water) {
                ids[i + y] = Blocks.packed_ice;
                meta[i + y] = 0;
            }
            // snow blocks on top: vanilla snow layers can't stand on ice, and one breaking breaks the next across the whole sheet
            // (a stack overflow that stopped GregTech's ore generation)
            ids[i + top] = Math.floorMod((cx << 4) + x + 3 * ((cz << 4) + z), 7) == 0 ? Blocks.ice : Blocks.snow;
            meta[i + top] = 0;
        }
    }

    // ---- what grows ------------------------------------------------------------------------------------------------

    /** Amun-Ra's part of {@link PlanetFeatures#populate}: false if the biome isn't one of its worlds'. */
    static boolean features(World w, PlanetTerrain terrain, Planet p, PlanetBiome b, int cx, int cz, Random r) {
        if (!amunra(b.planet)) return false;
        int x0 = (cx << 4) + 8, z0 = (cz << 4) + 8;
        switch (b.life) {
            // ---- Neper ----
            case NEP_MEADOWS:
                plants(w, r, x0, z0, 14, Blocks.red_flower);
                grass(w, r, x0, z0, 10, Blocks.tallgrass, 1);
                return true;
            case NEP_ORCHARDS:
                trees(w, r, x0, z0, 4 + r.nextInt(3), Tree.SILVERBARK);
                grass(w, r, x0, z0, 8, Blocks.tallgrass, 1);
                return true;
            case NEP_RIVERS:
                grass(w, r, x0, z0, 14, Blocks.tallgrass, 1);
                reeds(w, r, x0, z0, 6, Blocks.reeds);
                return true;
            case NEP_CONCRETE:
                slabs(w, r, x0, z0, oldConcrete(), 8);
                grass(w, r, x0, z0, 8, Blocks.tallgrass, 1);
                return true;
            case NEP_MOONLIT:
                trees(w, r, x0, z0, 5 + r.nextInt(3), Tree.MOONLIT);
                return true;
            case NEP_TERRACES:
                grass(w, r, x0, z0, 10, Blocks.tallgrass, 1);
                if (r.nextInt(3) == 0) trees(w, r, x0, z0, 1, Tree.SILVERBARK);
                return true;
            case NEP_LOTUS:
                BandTwo.mats(w, r, x0, z0, BandFourBlocks.lotusPad);
                return true;
            case NEP_HANGING:
                plants(w, r, x0, z0, 12, Blocks.red_flower);
                if (r.nextInt(2) == 0) trees(w, r, x0, z0, 1, Tree.SILVERBARK);
                return true;
            case NEP_STARSEED:
                trees(w, r, x0, z0, 2 + r.nextInt(2), Tree.SILVERBARK);
                BandThree.floaters(w, r, x0, z0, 8, BandFourBlocks.starseed);
                return true;
            case NEP_CITY:
                for (int n = 1 + r.nextInt(2), i = 0; i < n; i++) tower(w, r, x0 + 3 + r.nextInt(10), z0 + 3 + r.nextInt(10));
                slabs(w, r, x0, z0, BandFourBlocks.vineConcrete, 6);
                if (cacheChunk(terrain, w, p, cx, cz, Life.NEP_CITY)) ringCache(w, r, cx, cz, p, BandFourBlocks.whiteTowerStone, 3);
                return true;
            // ---- Maahes ----
            case MAA_JUNGLE:
                methaneTrees(w, r, x0, z0, 6 + r.nextInt(3));
                grass(w, r, x0, z0, 14, methaneGrass(), methaneGrassMeta());
                return true;
            case MAA_PODS:
                grass(w, r, x0, z0, 10, methaneGrass(), methaneGrassMeta());
                for (int n = 2 + r.nextInt(3), i = 0; i < n; i++) pillar(w, x0 + r.nextInt(16), z0 + r.nextInt(16), 1 + r.nextInt(2), BandFourBlocks.giantPod);
                return true;
            case MAA_BASALT:
                if (r.nextInt(3) == 0) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                grass(w, r, x0, z0, 4, methaneGrass(), methaneGrassMeta());
                return true;
            case MAA_BUGS:
                for (int n = 2 + r.nextInt(2), i = 0; i < n; i++) cairn(w, r, x0 + 3 + r.nextInt(10), z0 + 3 + r.nextInt(10), 2, BandFourBlocks.hiveResin);
                return true;
            case MAA_GIANT_POD:
                for (int n = 3 + r.nextInt(3), i = 0; i < n; i++) pillar(w, x0 + r.nextInt(16), z0 + r.nextInt(16), 5 + r.nextInt(6), BandFourBlocks.giantPod);
                return true;
            case MAA_MIRE:
                BandTwo.marshReeds(w, r, x0, z0, 10, BandFourBlocks.mireReed);
                methaneTrees(w, r, x0, z0, 2);
                return true;
            case MAA_BREATHING:
                methaneTrees(w, r, x0, z0, 4);
                speckle(w, r, x0, z0, 4, BandFourBlocks.glowpod);
                return true;
            case MAA_GLOWPOD:
                PlanetFeatures.wallPlants(w, r, x0, z0, 30, BandFourBlocks.glowpod, 1);
                speckle(w, r, x0, z0, 6, BandFourBlocks.glowpod);
                if (cacheChunk(terrain, w, p, cx, cz, Life.MAA_GLOWPOD)) ringCache(w, r, cx, cz, p, BandFourBlocks.glowpod, 2);
                return true;
            case MAA_HIVE:
                for (int n = 1 + r.nextInt(2), i = 0; i < n; i++) cairn(w, r, x0 + 3 + r.nextInt(10), z0 + 3 + r.nextInt(10), 3, BandFourBlocks.hiveResin);
                return true;
            // ---- Anubis ----
            case ANU_DUST:
            case ANU_REGOLITH:
            case ANU_FLOWS:
            case ANU_SCARS:
                if (r.nextInt(3) == 0) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                return true;
            case ANU_RIME:
                for (int n = 1 + r.nextInt(3), i = 0; i < n; i++) spike(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 4 + r.nextInt(6), 1, Blocks.packed_ice);
                return true;
            case ANU_COLD_LIGHT:
                speckle(w, r, x0, z0, 10, BandFourBlocks.coldLight);
                return true;
            case ANU_MIRROR:
                return true;
            case ANU_GATE:
                if (r.nextInt(3) == 0) BandTwo.arch(w, r, x0 + 4 + r.nextInt(8), z0 + 4 + r.nextInt(8), BandFourBlocks.frostRune, BandFourBlocks.coldLight);
                if (cacheChunk(terrain, w, p, cx, cz, Life.ANU_GATE)) ringCache(w, r, cx, cz, p, BandFourBlocks.frostRune, 3);
                return true;
            // ---- Horus ----
            case HOR_DUNES:
            case HOR_GLASS:
            case HOR_VOLCANIC:
                if (r.nextInt(3) == 0) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                return true;
            case HOR_DELTA:
                BandTwo.rim(w, r, x0, z0, Blocks.lava, Blocks.obsidian);
                return true;
            case HOR_COLUMNS:
                for (int n = 4 + r.nextInt(4), i = 0; i < n; i++) pillar(w, x0 + r.nextInt(16), z0 + r.nextInt(16), 4 + r.nextInt(10), basalt());
                return true;
            case HOR_EMBER:
                for (int n = 2 + r.nextInt(3), i = 0; i < n; i++) shard(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 3 + r.nextInt(5), BandFourBlocks.emberGlass);
                return true;
            case HOR_EYE:
                eye(w, x0, z0);
                return true;
            case HOR_LIBRARY:
                for (int n = 2 + r.nextInt(3), i = 0; i < n; i++) pillar(w, x0 + r.nextInt(16), z0 + r.nextInt(16), 2 + r.nextInt(3), BandFourBlocks.stoneTablet);
                if (cacheChunk(terrain, w, p, cx, cz, Life.HOR_LIBRARY)) ringCache(w, r, cx, cz, p, BandFourBlocks.stoneTablet, 3);
                return true;
            // ---- Seth (under the ice) ----
            case SET_SHELF:
            case SET_CLAY:
            case SET_CRACKS:
                seaPlants(w, r, x0, z0, 4, BandFourBlocks.tubePlant);
                return true;
            case SET_CORAL:
                corals(w, r, x0, z0, 10, glowingCoral());
                seaPlants(w, r, x0, z0, 6, BandFourBlocks.tubePlant);
                return true;
            case SET_CRYSTAL:
                for (int n = 1 + r.nextInt(3), i = 0; i < n; i++) seaSpire(w, r, x0 + r.nextInt(16), z0 + r.nextInt(16), 4 + r.nextInt(6), Blocks.glowstone);
                corals(w, r, x0, z0, 4, glowingCoral());
                return true;
            case SET_VENTS:
                seaPlants(w, r, x0, z0, 14, BandFourBlocks.tubePlant);
                return true;
            case SET_LANTERN:
                for (int i = 0; i < 6; i++) jelly(w, r, x0 + r.nextInt(16), z0 + r.nextInt(16));
                return true;
            case SET_CROWN:
                for (int n = 2 + r.nextInt(3), i = 0; i < n; i++) seaSpire(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 30 + r.nextInt(40), BandFourBlocks.coralSpire);
                return true;
            case SET_DARK:
                return true;
            default:
                return true;
        }
    }

    private static Block oldConcrete() {
        return de.katzenpapst.amunra.block.ARBlocks.blockOldConcrete.getBlock();
    }

    private static Block glowingCoral() {
        return de.katzenpapst.amunra.block.ARBlocks.blockGlowingCoral.getBlock();
    }

    private static Block basalt() {
        return de.katzenpapst.amunra.block.ARBlocks.blockBasalt.getBlock();
    }

    private static Block methaneGrass() {
        return de.katzenpapst.amunra.block.ARBlocks.blockMethaneTGrass.getBlock();
    }

    private static int methaneGrassMeta() {
        return de.katzenpapst.amunra.block.ARBlocks.blockMethaneTGrass.getMetadata();
    }

    /** n tries at a plant (with its meta) on open ground. */
    static void grass(World w, Random r, int x0, int z0, int n, Block plant, int meta) {
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = w.getHeightValue(x, z);
            if (y > 2 && y < 250 && w.isAirBlock(x, y, z) && PlanetFeatures.ground(w, x, y - 1, z)) w.setBlock(x, y, z, plant, meta, 2);
        }
    }

    /** n tries at a plant on the sea floor, in water. */
    static void seaPlants(World w, Random r, int x0, int z0, int n, Block plant) {
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = floor(w, x, z);
            if (y > 4 && w.getBlock(x, y + 1, z) == Blocks.water) set(w, x, y + 1, z, plant, 0);
        }
    }

    // ---- shapes ---------------------------------------------------------------------------------------------------

    private static void set(World w, int x, int y, int z, Block b, int m) {
        if (y > 2 && y < 250) w.setBlock(x, y, z, b, m, 2);
    }

    /** Broken slabs of a block laid flush into the ground. */
    static void slabs(World w, Random r, int x0, int z0, Block b, int n) {
        int m = b == oldConcrete() ? de.katzenpapst.amunra.block.ARBlocks.blockOldConcrete.getMetadata() : 0;
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(14), z = z0 + r.nextInt(14);
            for (int ax = 0; ax < 2 + r.nextInt(2); ax++) for (int az = 0; az < 2; az++) set(w, x + ax, w.getHeightValue(x + ax, z + az) - 1, z + az, b, m);
        }
    }

    /** A column of a block standing on the ground. */
    static void pillar(World w, int x, int z, int tall, Block b) {
        int y = w.getHeightValue(x, z);
        if (b == basalt()) for (int k = 0; k < tall; k++) set(w, x, y + k, z, b, de.katzenpapst.amunra.block.ARBlocks.blockBasalt.getMetadata());
        else for (int k = 0; k < tall; k++) set(w, x, y + k, z, b, 0);
    }

    /** A ruined white tower: a hollow square shaft, broken off at a random height, vines on it. */
    static void tower(World w, Random r, int x, int z) {
        int y = w.getHeightValue(x, z), tall = 8 + r.nextInt(14);
        for (int k = 0; k < tall; k++) for (int ax = -2; ax <= 2; ax++) for (int az = -2; az <= 2; az++) {
            boolean wall = Math.abs(ax) == 2 || Math.abs(az) == 2;
            if (!wall || k > tall - 3 && r.nextInt(3) == 0) continue;
            set(w, x + ax, y + k, z + az, r.nextInt(6) == 0 ? BandFourBlocks.vineConcrete : BandFourBlocks.whiteTowerStone, 0);
        }
    }

    /** Amun-Ra's methane trees, grown by its own generator. */
    static void methaneTrees(World w, Random r, int x0, int z0, int n) {
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = w.getHeightValue(x, z);
            if (y < 4 || y > 230) continue;
            int h = 5 + r.nextInt(4);
            Block log = de.katzenpapst.amunra.block.ARBlocks.blockMethaneLog.getBlock(), leaf = de.katzenpapst.amunra.block.ARBlocks.blockMethaneLeaf.getBlock();
            int lm = de.katzenpapst.amunra.block.ARBlocks.blockMethaneLog.getMetadata(), fm = de.katzenpapst.amunra.block.ARBlocks.blockMethaneLeaf.getMetadata();
            if (!w.isAirBlock(x, y, z)) continue;
            for (int k = 0; k < h; k++) set(w, x, y + k, z, log, lm);
            for (int ax = -2; ax <= 2; ax++) for (int az = -2; az <= 2; az++) for (int ay = h - 2; ay <= h; ay++) {
                if (ax * ax + az * az > (ay == h ? 2 : 5) || !w.isAirBlock(x + ax, y + ay, z + az)) continue;
                set(w, x + ax, y + ay, z + az, leaf, fm);
            }
        }
    }

    /** The great eye glyph laid in the plateau: a ring and pupil of gold glyph obsidian. */
    static void eye(World w, int x0, int z0) {
        int cx = Math.floorDiv(x0, 64) * 64 + 32, cz = Math.floorDiv(z0, 64) * 64 + 32;
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            double dx = (x - cx) / 1.6, dz = z - cz, d = Math.sqrt(dx * dx + dz * dz);
            if (d < 5 || d > 17 && d < 20) set(w, x, w.getHeightValue(x, z) - 1, z, BandFourBlocks.goldGlyph, 0);
        }
    }

    /** Glowing coral on the sea floor. */
    static void corals(World w, Random r, int x0, int z0, int n, Block coral) {
        int m = de.katzenpapst.amunra.block.ARBlocks.blockGlowingCoral.getMetadata();
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = floor(w, x, z);
            if (y > 4 && w.getBlock(x, y + 1, z).getMaterial() == net.minecraft.block.material.Material.water) set(w, x, y + 1, z, coral, m);
        }
    }

    /** A spire from the sea floor upward, stopping under the ice. */
    static void seaSpire(World w, Random r, int x, int z, int tall, Block b) {
        int y = floor(w, x, z);
        if (y < 4) return;
        for (int k = 1; k <= tall && y + k < Planet.SETH.waterTop - 2; k++) {
            set(w, x, y + k, z, b, 0);
            if (k < tall / 3) {
                set(w, x + 1, y + k, z, b, 0);
                set(w, x, y + k, z + 1, b, 0);
            }
        }
    }

    /** A lantern-jelly hanging still in the water. */
    static void jelly(World w, Random r, int x, int z) {
        int y = floor(w, x, z) + 3 + r.nextInt(20);
        if (y < Planet.SETH.waterTop - 3 && w.getBlock(x, y, z) == Blocks.water) set(w, x, y, z, BandFourBlocks.lanternJelly, 0);
    }

    /** The top of the solid ground under a sea (and under Seth's ice). */
    static int floor(World w, int x, int z) {
        for (int y = Math.min(w.getHeightValue(x, z), 250); y > 4; y--) {
            net.minecraft.block.material.Material m = w.getBlock(x, y, z).getMaterial();
            if (m.isSolid() && m != net.minecraft.block.material.Material.ice && m != net.minecraft.block.material.Material.packedIce) return y;
        }
        return 0;
    }

    // ---- the self-test's part ----------------------------------------------------------------------------------------

    /** The rare biome of each Amun-Ra world whose patches the self-test checks for a cache (Seth: none, its rare biomes are under the ice). */
    static Life cacheLife(Planet p) {
        if (p == Planet.NEPER) return Life.NEP_CITY;
        if (p == Planet.MAAHES) return Life.MAA_GLOWPOD;
        if (p == Planet.ANUBIS) return Life.ANU_GATE;
        if (p == Planet.HORUS) return Life.HOR_LIBRARY;
        return null;
    }

    /** Tops Amun-Ra's worlds lay as ground (the self-test reads the ground under them). */
    static boolean groundBlock(Block b) {
        return b == BandFourBlocks.blackIce || b == BandFourBlocks.hiveResin || b == BandFourBlocks.lotusPad;
    }

    static net.minecraft.world.chunk.IChunkProvider ownGenerator(Planet p, World w, long sd) {
        if (p == Planet.NEPER) return new de.katzenpapst.amunra.world.neper.NeperChunkProvider(w, sd, true);
        if (p == Planet.MAAHES) return new de.katzenpapst.amunra.world.maahes.MaahesChunkProvider(w, sd, true);
        if (p == Planet.ANUBIS) return new de.katzenpapst.amunra.world.anubis.AnubisChunkProvider(w, sd, true);
        if (p == Planet.HORUS) return new de.katzenpapst.amunra.world.horus.HorusChunkProvider(w, sd, true);
        return new de.katzenpapst.amunra.world.seth.SethChunkProvider(w, sd, true);
    }

    static net.minecraft.world.chunk.IChunkProvider ourGenerator(Planet p, World w, long sd) {
        if (p == Planet.NEPER) return new ValierNeperChunkProvider(w, sd, true);
        if (p == Planet.MAAHES) return new ValierMaahesChunkProvider(w, sd, true);
        if (p == Planet.ANUBIS) return new ValierAnubisChunkProvider(w, sd, true);
        if (p == Planet.HORUS) return new ValierHorusChunkProvider(w, sd, true);
        return new ValierSethChunkProvider(w, sd, true);
    }

    private static int count(java.util.Map<Block, Integer> n, Block b) {
        return n.getOrDefault(b, 0);
    }

    /** An Amun-Ra biome's ground and features, from the blocks counted round it (true for other bands' biomes). */
    static boolean looksRight(PlanetBiome b, java.util.Map<Block, Integer> n, int top, int lo, int hi, int high) {
        if (!amunra(b.planet)) return true;
        switch (b.life) {
            case NEP_MEADOWS: return count(n, BandFourBlocks.goldGrass) > 100;
            case NEP_ORCHARDS: return count(n, BandFourBlocks.silverbarkLog) > 5;
            case NEP_RIVERS: case NEP_LOTUS: return count(n, Blocks.water) > 20;
            case NEP_CONCRETE: return count(n, oldConcrete()) > 5;
            case NEP_MOONLIT: return count(n, BandFourBlocks.moonlitLeaves) > 10;
            case NEP_TERRACES: return hi - lo >= 8;
            case NEP_STARSEED: return count(n, BandFourBlocks.starseed) > 5;
            case NEP_CITY: return count(n, BandFourBlocks.whiteTowerStone) > 20;
            case MAA_JUNGLE: return count(n, de.katzenpapst.amunra.block.ARBlocks.blockMethaneLog.getBlock()) > 5;
            case MAA_PODS: case MAA_GIANT_POD: return count(n, BandFourBlocks.giantPod) > 5;
            case MAA_BUGS: case MAA_HIVE: return count(n, BandFourBlocks.hiveResin) > 10;
            case MAA_MIRE: return count(n, Blocks.water) > 20;
            case MAA_BREATHING: case MAA_GLOWPOD: return count(n, BandFourBlocks.glowpod) > 5;
            case ANU_RIME: return count(n, BandFourBlocks.rimeBasalt) > 100;
            case ANU_COLD_LIGHT: return count(n, BandFourBlocks.coldLight) > 10;
            case ANU_MIRROR: return count(n, BandFourBlocks.blackIce) > 100;
            case ANU_GATE: return count(n, BandFourBlocks.frostRune) > 3;
            case HOR_GLASS: case HOR_EYE: return count(n, Blocks.obsidian) > 100;
            case HOR_DELTA: return count(n, Blocks.lava) > 20;
            case HOR_COLUMNS: return count(n, basalt()) > 20;
            case HOR_EMBER: return count(n, BandFourBlocks.emberGlass) > 5;
            case HOR_LIBRARY: return count(n, BandFourBlocks.stoneTablet) > 5;
            case SET_SHELF: case SET_CLAY: case SET_CRACKS: case SET_VENTS: case SET_LANTERN: case SET_DARK: return count(n, Blocks.water) > 100;
            case SET_CORAL: case SET_CRYSTAL: case SET_CROWN:
                return count(n, de.katzenpapst.amunra.block.ARBlocks.blockUnderwaterGrass.getBlock()) > 20;
            default:
                return top > 100;
        }
    }
}
