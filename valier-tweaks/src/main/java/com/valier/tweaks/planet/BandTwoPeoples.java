package com.valier.tweaks.planet;

import java.util.List;

import net.minecraft.world.biome.BiomeGenBase;

/**
 * 2.11.0: band II's peoples, their village palettes and the biomes their villages stand in: the Slagborn (Io), Dusklings
 * (Mercury), Emberkin (Venus), Lanternfolk (Enceladus' outposts and Titan), Gloamfolk (Oberon, Miranda's cliff halls),
 * Hearthkin miners (Ross 128 ba) and Nixies (Proteus' outposts and Triton).
 */
final class BandTwoPeoples {

    private BandTwoPeoples() {}

    private static void villages(Planet p, List<BiomeGenBase> to, String... biomes) {
        if (!p.made || p.people == null) return;
        for (String n : biomes) {
            PlanetBiome b = p.biome(n);
            if (b != null && !to.contains(b)) to.add(b);
        }
    }

    static void link(List<BiomeGenBase> villages) {
        Planet.IO.palette(BandTwoBlocks.basaltBrick, 0, BandTwoBlocks.brimcapStem, null, BandTwoBlocks.blackGlass).people = EntitySlagborn::new;
        villages(Planet.IO, villages, "Ash Fields", "Sulphur Plains");
        Planet.MERCURY.palette(BandTwoBlocks.sunvinePlanks, 0, BandTwoBlocks.sunvineLog, BandTwoBlocks.sunvinePlanks, BandTwoBlocks.slagGlass).people = EntityDuskling::new;
        villages(Planet.MERCURY, villages, "Twilight Belt", "Lobate Scarps", "Scorched Plains");
        Planet.VENUS.palette(BandTwoBlocks.basaltBrick, 0, BandTwoBlocks.scorchwoodLog, BandTwoBlocks.scorchwoodPlanks, BandTwoBlocks.fulguriteGlass).people =
            EntityEmberkin::new;
        villages(Planet.VENUS, villages, "Basalt Lava Plains", "Scorchwood Thicket", "Pancake Domes");
        Planet.ENCELADUS.palette(BandTwoBlocks.ringfrostPlanks, 0, BandTwoBlocks.ringfrostLog, BandTwoBlocks.ringfrostPlanks, BandTwoBlocks.plumeIce).people =
            EntityLanternfolk::new;
        villages(Planet.ENCELADUS, villages, "Plume Gardens", "Snowglare Plains");
        Planet.TITAN.palette(BandTwoBlocks.tarwoodPlanks, 0, BandTwoBlocks.tarwoodLog, BandTwoBlocks.tarwoodPlanks, BandTwoBlocks.amberSpire).people =
            EntityLanternfolk::new;
        villages(Planet.TITAN, villages, "Haze Plains", "Shore Marsh", "Tarwood Forest");
        Planet.OBERON.palette(BandTwoBlocks.gloamBrick, 0, BandTwoBlocks.duskcapStem, null, BandTwoBlocks.crownCrystal).people = EntityGloamfolk::new;
        villages(Planet.OBERON, villages, "Russet Plains", "Duskcap Groves");
        Planet.MIRANDA.palette(BandTwoBlocks.seamstone, 0, null, BandTwoBlocks.gloamBrick, BandTwoBlocks.veilIce).people = EntityGloamfolk::new;
        villages(Planet.MIRANDA, villages, "Patchwork Coronae", "Cratered Uplands");
        Planet.ROSS128BA.palette(BandTwoBlocks.cinderthornPlanks, 0, BandTwoBlocks.cinderthornLog, BandTwoBlocks.cinderthornPlanks, BandTwoBlocks.redGlass)
            .people = EntityHearthkin::new;
        villages(Planet.ROSS128BA, villages, "Rust Regolith", "Ember Craters");
        Planet.PROTEUS.palette(BandTwoBlocks.frostBrick, 0, BandTwoBlocks.nightroot, null, BandTwoBlocks.gelBlock).people = EntityNixie::new;
        villages(Planet.PROTEUS, villages, "Soot Plains", "Gloomgrass Steppes");
        Planet.TRITON.palette(BandTwoBlocks.frostBrick, 0, BandTwoBlocks.retrogradeLog, BandTwoBlocks.retrogradePlanks, BandTwoBlocks.glassheartCrystal).people =
            EntityNixie::new;
        villages(Planet.TRITON, villages, "Nitrogen Frost Plains", "Retrograde Grove");
    }
}
