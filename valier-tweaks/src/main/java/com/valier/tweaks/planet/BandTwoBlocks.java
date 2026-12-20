package com.valier.tweaks.planet;

import com.valier.tweaks.planet.BlockPlanetDeco.Shape;

/**
 * 2.11.0: band II's blocks (Io, Mercury, Venus, Enceladus, Titan, Oberon, Miranda, Ross 128 ba, Proteus, Triton), registered with
 * {@link PlanetBlocks}' (on both sides, whatever the settings say). Textures: tools/gen_planet_textures.py.
 */
public final class BandTwoBlocks {

    public static BlockPlanetDeco gloamBrick, frostBrick,
        sulphurCrust, ioAsh, saltFrost, sulphurCrystal, blackGlass, brimcapStem, brimcapCap, glowpipeGlass,
        scorchedTurf, slagGlass, sunvinePlanks, sunvineLeaves, sunvineSapling, shadowFern, mirrorFlower, basaltCrust,
        sulphurDust, acidGlass, scorchwoodPlanks, scorchwoodLeaves, scorchwoodSapling, fulguriteGlass, cinderbloom, cloudBlock,
        basaltBrick, frostGrass, plumeIce, frostFlower, ringfrostPlanks, ringfrostLeaves, ringfrostSapling, deepbloom,
        hazeSand, tarMarsh, tarreed, floatingMat, gasBladder, tarwoodPlanks, tarwoodLeaves, tarwoodSapling,
        amberSpire, russetTurf, gloamFrost, duskcapStem, duskcapCap, crownCrystal, mirandaTurf, seamstone,
        shardgrass, veilIce, emberMoss, violetTurf, redGlass, violetTuft, cinderthornPlanks, cinderthornLeaves,
        cinderthornSapling, sootTurf, gloomgrass, gelBlock, sapLamp, nitrogenFrost, pinkIce, retrogradePlanks,
        retrogradeLeaves, retrogradeSapling, glassheartCrystal, starStone;
    public static BlockPlanetLog sunvineLog, scorchwoodLog, ringfrostLog, tarwoodLog, cinderthornLog, nightroot, retrogradeLog;

    private BandTwoBlocks() {}

    static void register() {
        // Io
        sulphurCrust = PlanetBlocks.b("sulphur_crust", Shape.SOIL);
        ioAsh = PlanetBlocks.b("io_ash", Shape.SOIL);
        saltFrost = PlanetBlocks.b("salt_frost", Shape.SOIL).slippery();
        sulphurCrystal = PlanetBlocks.b("sulphur_crystal", Shape.GLASS, 0, 0xFFFFFF, 0.8F);
        blackGlass = PlanetBlocks.b("black_glass", Shape.GLASS);
        brimcapStem = PlanetBlocks.b("brimcap_stem", Shape.STEM);
        brimcapCap = PlanetBlocks.b("brimcap_cap", Shape.CAP, 0, 0xFFFFFF, 1.0F);
        glowpipeGlass = PlanetBlocks.b("glowpipe_glass", Shape.GLASS, 0, 0xFFFFFF, 1.0F);
        // Mercury
        scorchedTurf = PlanetBlocks.b("scorched_turf", Shape.TURF, 1, 0xB09870, 0F).soil("mercury_soil");
        slagGlass = PlanetBlocks.b("slag_glass", Shape.GLASS);
        sunvineLog = PlanetBlocks.log("sunvine_log");
        sunvinePlanks = PlanetBlocks.b("sunvine_planks", Shape.PLANKS);
        sunvineLeaves = PlanetBlocks.b("sunvine_leaves", Shape.LEAVES, 2, 0xC8A850, 0.3F);
        sunvineSapling = PlanetBlocks.b("sunvine_sapling", Shape.SAPLING, 2, 0xC8A850, 0F);
        shadowFern = PlanetBlocks.b("shadow_fern", Shape.PLANT, 0, 0xFFFFFF, 0.3F);
        mirrorFlower = PlanetBlocks.b("mirror_flower", Shape.PLANT, 0, 0xFFFFFF, 0.6F);
        // Venus
        basaltCrust = PlanetBlocks.b("basalt_crust", Shape.SOIL);
        sulphurDust = PlanetBlocks.b("sulphur_dust", Shape.SOIL);
        acidGlass = PlanetBlocks.b("acid_glass", Shape.GLASS, 0, 0xFFFFFF, 0.4F);
        scorchwoodLog = PlanetBlocks.log("scorchwood_log");
        scorchwoodPlanks = PlanetBlocks.b("scorchwood_planks", Shape.PLANKS);
        scorchwoodLeaves = PlanetBlocks.b("scorchwood_leaves", Shape.LEAVES, 2, 0xC09040, 0F);
        scorchwoodSapling = PlanetBlocks.b("scorchwood_sapling", Shape.SAPLING, 2, 0xC09040, 0F);
        fulguriteGlass = PlanetBlocks.b("fulgurite_glass", Shape.GLASS, 0, 0xFFFFFF, 0.5F);
        cinderbloom = PlanetBlocks.b("cinderbloom", Shape.PLANT, 0, 0xFFFFFF, 0.7F);
        cloudBlock = PlanetBlocks.b("cloud_block", Shape.GLASS);
        basaltBrick = PlanetBlocks.b("basalt_brick", Shape.STONE);
        // Enceladus
        frostGrass = PlanetBlocks.b("frost_grass", Shape.TURF, 1, 0xF0F8FF, 0F).soil("enceladus_soil");
        plumeIce = PlanetBlocks.b("plume_ice", Shape.GLASS, 0, 0xFFFFFF, 0.3F).slippery();
        frostFlower = PlanetBlocks.b("frost_flower", Shape.PLANT, 0, 0xFFFFFF, 0.5F);
        ringfrostLog = PlanetBlocks.log("ringfrost_log");
        ringfrostPlanks = PlanetBlocks.b("ringfrost_planks", Shape.PLANKS);
        ringfrostLeaves = PlanetBlocks.b("ringfrost_leaves", Shape.LEAVES, 0, 0xFFFFFF, 0.4F);
        ringfrostSapling = PlanetBlocks.b("ringfrost_sapling", Shape.SAPLING);
        deepbloom = PlanetBlocks.b("deepbloom", Shape.PLANT, 0, 0xFFFFFF, 0.8F);
        // Titan
        hazeSand = PlanetBlocks.b("haze_sand", Shape.SOIL);
        tarMarsh = PlanetBlocks.b("tar_marsh", Shape.TURF, 1, 0x909048, 0F).soil("titan_soil");
        tarreed = PlanetBlocks.b("tarreed", Shape.PLANT, 2, 0x908040, 0F);
        floatingMat = PlanetBlocks.b("floating_mat", Shape.SOIL);
        gasBladder = PlanetBlocks.b("gas_bladder", Shape.CAP, 0, 0xFFFFFF, 1.0F);
        tarwoodLog = PlanetBlocks.log("tarwood_log");
        tarwoodPlanks = PlanetBlocks.b("tarwood_planks", Shape.PLANKS);
        tarwoodLeaves = PlanetBlocks.b("tarwood_leaves", Shape.LEAVES, 2, 0xD09030, 0F);
        tarwoodSapling = PlanetBlocks.b("tarwood_sapling", Shape.SAPLING, 2, 0xD09030, 0F);
        amberSpire = PlanetBlocks.b("amber_spire", Shape.GLASS, 0, 0xFFFFFF, 0.6F);
        // Oberon
        russetTurf = PlanetBlocks.b("russet_turf", Shape.TURF, 1, 0x906050, 0F).soil("oberon_soil");
        gloamFrost = PlanetBlocks.b("gloam_frost", Shape.SOIL).slippery();
        duskcapStem = PlanetBlocks.b("duskcap_stem", Shape.STEM);
        duskcapCap = PlanetBlocks.b("duskcap_cap", Shape.CAP, 0, 0xFFFFFF, 1.0F);
        crownCrystal = PlanetBlocks.b("crown_crystal", Shape.GLASS, 0, 0xFFFFFF, 0.9F);
        // Miranda
        mirandaTurf = PlanetBlocks.b("miranda_turf", Shape.TURF, 1, 0x908898, 0F).soil("miranda_soil");
        seamstone = PlanetBlocks.b("seamstone", Shape.STONE, 0, 0xFFFFFF, 0.5F);
        shardgrass = PlanetBlocks.b("shardgrass", Shape.PLANT, 0, 0xFFFFFF, 0.3F);
        veilIce = PlanetBlocks.b("veil_ice", Shape.GLASS, 0, 0xFFFFFF, 0.4F).slippery();
        // Ross128ba
        emberMoss = PlanetBlocks.b("ember_moss", Shape.TURF, 1, 0xD05028, 0.2F).soil("ross128ba_soil");
        violetTurf = PlanetBlocks.b("violet_turf", Shape.TURF, 1, 0xB0A0D0, 0F).soil("ross128ba_soil");
        redGlass = PlanetBlocks.b("red_glass", Shape.GLASS, 0, 0xFFFFFF, 0.5F);
        violetTuft = PlanetBlocks.b("violet_tuft", Shape.PLANT, 2, 0xA898C8, 0F);
        cinderthornLog = PlanetBlocks.log("cinderthorn_log");
        cinderthornPlanks = PlanetBlocks.b("cinderthorn_planks", Shape.PLANKS);
        cinderthornLeaves = PlanetBlocks.b("cinderthorn_leaves", Shape.LEAVES, 2, 0x502020, 0.2F);
        cinderthornSapling = PlanetBlocks.b("cinderthorn_sapling", Shape.SAPLING, 2, 0x502020, 0F);
        // Proteus
        sootTurf = PlanetBlocks.b("soot_turf", Shape.TURF, 1, 0x283028, 0F).soil("proteus_soil");
        gloomgrass = PlanetBlocks.b("gloomgrass", Shape.PLANT, 2, 0x305830, 0F);
        gelBlock = PlanetBlocks.b("gel_block", Shape.GLASS, 0, 0xFFFFFF, 0.6F);
        nightroot = PlanetBlocks.log("nightroot");
        sapLamp = PlanetBlocks.b("sap_lamp", Shape.CAP, 0, 0xFFFFFF, 1.0F);
        // Triton
        nitrogenFrost = PlanetBlocks.b("nitrogen_frost", Shape.SOIL).slippery();
        pinkIce = PlanetBlocks.b("pink_ice", Shape.SOIL).slippery();
        retrogradeLog = PlanetBlocks.log("retrograde_log");
        retrogradePlanks = PlanetBlocks.b("retrograde_planks", Shape.PLANKS);
        retrogradeLeaves = PlanetBlocks.b("retrograde_leaves", Shape.LEAVES, 0, 0xFFFFFF, 0.3F);
        retrogradeSapling = PlanetBlocks.b("retrograde_sapling", Shape.SAPLING);
        glassheartCrystal = PlanetBlocks.b("glassheart_crystal", Shape.GLASS, 0, 0xFFFFFF, 0.8F);
        starStone = PlanetBlocks.b("star_stone", Shape.STONE, 0, 0xFFFFFF, 0.9F);
        // village walls: the Gloamfolk's dark stone, the Nixies' pink ice brick
        gloamBrick = PlanetBlocks.b("gloam_brick", Shape.STONE);
        frostBrick = PlanetBlocks.b("frost_brick", Shape.STONE).slippery();
        tarreed.stacks = true;
        PlanetBlocks.wood(sunvinePlanks, sunvineLeaves, sunvineSapling, sunvineLog, PlanetFeatures.Tree.SUNVINE);
        PlanetBlocks.wood(scorchwoodPlanks, scorchwoodLeaves, scorchwoodSapling, scorchwoodLog, PlanetFeatures.Tree.SCORCHWOOD);
        PlanetBlocks.wood(ringfrostPlanks, ringfrostLeaves, ringfrostSapling, ringfrostLog, PlanetFeatures.Tree.RINGFROST);
        PlanetBlocks.wood(tarwoodPlanks, tarwoodLeaves, tarwoodSapling, tarwoodLog, PlanetFeatures.Tree.TARWOOD);
        PlanetBlocks.wood(cinderthornPlanks, cinderthornLeaves, cinderthornSapling, cinderthornLog, PlanetFeatures.Tree.CINDERTHORN);
        PlanetBlocks.wood(retrogradePlanks, retrogradeLeaves, retrogradeSapling, retrogradeLog, PlanetFeatures.Tree.RETROGRADE);
    }
}
