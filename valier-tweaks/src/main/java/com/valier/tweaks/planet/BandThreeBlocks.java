package com.valier.tweaks.planet;

import com.valier.tweaks.planet.BlockPlanetDeco.Shape;

/**
 * 2.12.0: band III's blocks (Makemake, Pluto, Haumea, Alpha Centauri Bb, Barnarda E, Barnarda F, Vega B, T Ceti E), registered with
 * {@link PlanetBlocks}' (on both sides, whatever the settings say). Shared with band II where they fit: slag glass, black glass, cloud
 * block, violet turf. Textures: tools/gen_planet_textures.py.
 */
public final class BandThreeBlocks {

    public static BlockPlanetDeco redFrost, emberIce, featherfrost, rubyIce, eggStone,
        plutoFrost, nitrogenGlacier, cellRidge, iceBlade, darkFrost, heartglass, barrowStone,
        crystalIce, spinIce, redSpotFrost, prismCrystal, shardBlock,
        brightGrunt, firethorn, brassPlanks, brassLeaves, brassSapling, boneArch, sunwellGlass,
        pressedTurf, ironFern, goldFleck, spiralPlant,
        glowLichen, radiantCrystal, standingStone, starbridgeStone,
        glareTurf, glassCrust, prismwoodPlanks, prismwoodLeaves, prismwoodSapling, blueFlame, lightfallGlass,
        seaGrass, glowKelp, coralStone, kelpMat, glowSand, glyphStone, ventStone;
    public static BlockPlanetLog brassLog, prismwoodLog;

    private BandThreeBlocks() {}

    static void register() {
        // Makemake
        redFrost = PlanetBlocks.b("red_frost", Shape.TURF, 1, 0x904030, 0F).soil("makemake_soil");
        emberIce = PlanetBlocks.b("ember_ice", Shape.GLASS, 0, 0xFFFFFF, 0.8F).slippery();
        featherfrost = PlanetBlocks.b("featherfrost", Shape.PLANT, 0, 0xFFFFFF, 0.2F);
        rubyIce = PlanetBlocks.b("ruby_ice", Shape.GLASS, 0, 0xFFFFFF, 0.6F).slippery();
        eggStone = PlanetBlocks.b("egg_stone", Shape.STONE, 0, 0xFFFFFF, 0.5F);
        // Pluto
        plutoFrost = PlanetBlocks.b("pluto_frost", Shape.TURF, 1, 0xD0B8B0, 0F).soil("pluto_soil");
        nitrogenGlacier = PlanetBlocks.b("nitrogen_glacier", Shape.SOIL).slippery();
        cellRidge = PlanetBlocks.b("cell_ridge_ice", Shape.SOIL).slippery();
        iceBlade = PlanetBlocks.b("ice_blade", Shape.GLASS, 0, 0xFFFFFF, 0.2F).slippery();
        darkFrost = PlanetBlocks.b("dark_frost", Shape.SOIL);
        heartglass = PlanetBlocks.b("heartglass", Shape.GLASS, 0, 0xFFFFFF, 0.9F);
        barrowStone = PlanetBlocks.b("barrow_stone", Shape.STONE, 0, 0xFFFFFF, 0.3F);
        // Haumea
        crystalIce = PlanetBlocks.b("crystal_ice", Shape.SOIL).slippery();
        spinIce = PlanetBlocks.b("spin_ice", Shape.SOIL).slippery();
        redSpotFrost = PlanetBlocks.b("red_spot_frost", Shape.SOIL);
        prismCrystal = PlanetBlocks.b("prism_crystal", Shape.GLASS, 0, 0xFFFFFF, 0.9F);
        shardBlock = PlanetBlocks.b("shard_block", Shape.GLASS, 0, 0xFFFFFF, 0.5F);
        // Alpha Centauri Bb
        brightGrunt = PlanetBlocks.b("bright_grunt", Shape.TURF, 1, 0xD09050, 0F).soil("acentauri_soil");
        firethorn = PlanetBlocks.b("firethorn", Shape.PLANT, 0, 0xFFFFFF, 0.5F);
        brassLog = PlanetBlocks.log("brass_log");
        brassPlanks = PlanetBlocks.b("brass_planks", Shape.PLANKS);
        brassLeaves = PlanetBlocks.b("brass_leaves", Shape.LEAVES, 0, 0xFFFFFF, 0.2F);
        brassSapling = PlanetBlocks.b("brass_sapling", Shape.SAPLING);
        boneArch = PlanetBlocks.b("bone_arch", Shape.STONE);
        sunwellGlass = PlanetBlocks.b("sunwell_glass", Shape.GLASS, 0, 0xFFFFFF, 1.0F);
        // Barnarda E
        pressedTurf = PlanetBlocks.b("pressed_turf", Shape.TURF, 1, 0x608880, 0F).soil("barnardae_soil");
        ironFern = PlanetBlocks.b("iron_fern", Shape.PLANT, 0, 0xFFFFFF, 0F);
        goldFleck = PlanetBlocks.b("gold_fleck_stone", Shape.STONE, 0, 0xFFFFFF, 0.2F);
        spiralPlant = PlanetBlocks.b("spiral_plant", Shape.PLANT, 0, 0xFFFFFF, 0.6F);
        // Barnarda F
        glowLichen = PlanetBlocks.b("glow_lichen", Shape.PLANT, 0, 0xFFFFFF, 0.4F);
        radiantCrystal = PlanetBlocks.b("radiant_crystal", Shape.GLASS, 0, 0xFFFFFF, 0.8F);
        standingStone = PlanetBlocks.b("standing_stone", Shape.STONE);
        starbridgeStone = PlanetBlocks.b("starbridge_stone", Shape.STONE, 0, 0xFFFFFF, 0.7F);
        // Vega B
        glareTurf = PlanetBlocks.b("glare_turf", Shape.TURF, 1, 0xC0D8F0, 0F).soil("vegab_soil");
        glassCrust = PlanetBlocks.b("glass_crust", Shape.SOIL);
        prismwoodLog = PlanetBlocks.log("prismwood_log");
        prismwoodPlanks = PlanetBlocks.b("prismwood_planks", Shape.PLANKS);
        prismwoodLeaves = PlanetBlocks.b("prismwood_leaves", Shape.LEAVES, 0, 0xFFFFFF, 0.5F);
        prismwoodSapling = PlanetBlocks.b("prismwood_sapling", Shape.SAPLING);
        blueFlame = PlanetBlocks.b("blue_flame_flower", Shape.PLANT, 0, 0xFFFFFF, 0.8F);
        lightfallGlass = PlanetBlocks.b("lightfall_glass", Shape.GLASS, 0, 0xFFFFFF, 1.0F);
        // T Ceti E
        seaGrass = PlanetBlocks.b("sea_grass", Shape.TURF, 1, 0x50B060, 0F).soil("tcetie_soil");
        glowKelp = PlanetBlocks.b("glow_kelp", Shape.PLANT, 0, 0xFFFFFF, 0.6F);
        coralStone = PlanetBlocks.b("coral_stone", Shape.STONE, 0, 0xFFFFFF, 0.3F);
        kelpMat = PlanetBlocks.b("kelp_mat", Shape.SOIL);
        glowSand = PlanetBlocks.b("glow_sand", Shape.SOIL, 0, 0xFFFFFF, 0.6F);
        glyphStone = PlanetBlocks.b("wave_glyph_stone", Shape.STONE, 0, 0xFFFFFF, 0.2F);
        ventStone = PlanetBlocks.b("vent_stone", Shape.STONE, 0, 0xFFFFFF, 1.0F);
        PlanetBlocks.wood(brassPlanks, brassLeaves, brassSapling, brassLog, PlanetFeatures.Tree.BRASS);
        PlanetBlocks.wood(prismwoodPlanks, prismwoodLeaves, prismwoodSapling, prismwoodLog, PlanetFeatures.Tree.PRISMWOOD);
    }
}
