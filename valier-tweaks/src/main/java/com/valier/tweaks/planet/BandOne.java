package com.valier.tweaks.planet;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.biome.BiomeGenBase;

/**
 * 2.10.0: links band I's worlds to their mods' blocks once those are loaded: each world's rock, dirt and turf (the GT
 * ore rock stays the body's own), its biomes' top blocks and mob lists, its people and village palette, and which of
 * its biomes villages may stand in. Only called when Galacticraft is loaded; the GalaxySpace worlds only with it.
 */
final class BandOne {

    private BandOne() {}

    private static void ground(Planet p, Block b, int rock, int dirt, int turf) {
        p.rock = p.dirt = p.turf = b;
        p.rockMeta = rock;
        p.dirtMeta = dirt;
        p.turfMeta = turf;
    }

    private static void tops(Planet p, Block top, String... biomes) {
        for (String n : biomes) {
            PlanetBiome b = p.biome(n);
            if (b != null) b.top(top, 0);
        }
    }

    private static void villages(Planet p, List<BiomeGenBase> to, String... biomes) {
        if (!p.made) return;
        for (String n : biomes) if (p.biome(n) != null) to.add(p.biome(n));
    }

    static void link(List<BiomeGenBase> villages, boolean gs) {
        Planet ross = Planet.ROSS128B;
        ross.rock = Blocks.stone;
        ross.dirt = Blocks.dirt;
        ross.turf = Blocks.grass;
        ross.palette(PlanetBlocks.dimrootPlanks, 0, PlanetBlocks.dimrootLog, PlanetBlocks.redTile, null).people = EntityHearthkin::new;
        villages(ross, villages, "Redlight Meadows", "Copperleaf Woods");
        if (!gs) return;
        BiomeGenBase space = galaxyspace.core.world.GSBiomeGenBase.SPACE;
        Planet c = Planet.CERES, e = Planet.EUROPA, g = Planet.GANYMEDE, k = Planet.CALLISTO;
        ground(c, galaxyspace.core.register.GSBlocks.CeresBlocks, 1, 1, 0);
        ground(e, galaxyspace.core.register.GSBlocks.EuropaBlocks, 1, 1, 0);
        ground(g, galaxyspace.core.register.GSBlocks.GanymedeBlocks, 1, 1, 0);
        ground(k, galaxyspace.core.register.GSBlocks.CallistoBlocks, 1, 1, 0);
        for (Planet p : new Planet[] { c, e, g, k }) if (p.made) for (PlanetBiome b : p.all) b.copySpawns(space);
        // Ceres
        c.wetBlock = Blocks.ice;
        tops(c, PlanetBlocks.dustGrass, "Regolith Plains", "Landslide Lobes");
        tops(c, PlanetBlocks.saltCrust, "Saltglow Faculae", "Saltspire Mount");
        tops(c, PlanetBlocks.iceMud, "Mudfrost Fens");
        c.palette(PlanetBlocks.saltBrick, 0, null, null, null).people = EntitySaltdelver::new;
        villages(c, villages, "Regolith Plains", "Cratered Highlands");
        // Europa: its crust stays GalaxySpace's; frost-moss lines and the rest are drawn on it
        e.palette(Blocks.packed_ice, 0, PlanetBlocks.rimebarkLog, PlanetBlocks.rimebarkPlanks, PlanetBlocks.rimeglassLeaves).people = EntityMerrow::new;
        villages(e, villages, "Lineae Plains", "Rime Dunes", "Geyser Fields");
        // Ganymede
        tops(g, PlanetBlocks.ganymedeTurf, "Groove Terrain", "Ray Craters", "Aurora Steppe", "Lodestone Thicket", "Palimpsest Flats", "Floating Lodestones");
        g.islands = PlanetBiome.Life.FLOATING_LODESTONES;
        g.islandTop = PlanetBlocks.ganymedeTurf;
        g.islandBody = PlanetBlocks.lodestone;
        g.palette(PlanetBlocks.lodestone, 0, PlanetBlocks.lodewoodLog, PlanetBlocks.lodewoodPlanks, PlanetBlocks.auroraGlass).people = EntityLodekin::new;
        villages(g, villages, "Groove Terrain", "Aurora Steppe");
        // Callisto
        tops(k, PlanetBlocks.callistoTurf, "Ancient Craterfield", "Ring Basin", "Frost Pinnacles", "Stillwood");
        tops(k, PlanetBlocks.oldMoss, "Old Moss Hollows", "Elder Cairns");
        k.palette(PlanetBlocks.runeCairn, 0, PlanetBlocks.stillwoodLog, PlanetBlocks.stillwoodPlanks, null).people = EntityLodekin::new;
        villages(k, villages, "Old Moss Hollows", "Ancient Craterfield");
        PlanetBosses.link(); // the roaming bosses join their biomes' monster lists
    }
}
