package com.valier.tweaks.planet;

import com.valier.tweaks.planet.BlockPlanetDeco.Shape;

/**
 * 2.13.0: the blocks of Amun-Ra's worlds (Neper, Maahes, Anubis, Horus, Seth), registered with {@link PlanetBlocks}' (on both sides,
 * whatever the settings say). They stand beside Amun-Ra's own (basalt, methane grass and trees, glowing coral), which the worlds keep.
 * Textures: tools/gen_planet_textures.py.
 */
public final class BandFourBlocks {

    public static BlockPlanetDeco goldGrass, silverbarkPlanks, silverbarkLeaves, silverbarkSapling, moonlitLeaves, lotusPad, starseed,
        whiteTowerStone, vineConcrete,
        giantPod, glowpod, mireReed, hiveResin,
        rimeBasalt, coldLight, blackIce, frostRune,
        emberGlass, goldGlyph, stoneTablet,
        tubePlant, lanternJelly, coralSpire, floorSponge;
    public static BlockPlanetLog silverbarkLog;

    private BandFourBlocks() {}

    static void register() {
        // Neper
        goldGrass = PlanetBlocks.b("gold_grass", Shape.TURF, 1, 0xC8C060, 0F).soil("neper_soil");
        silverbarkLog = PlanetBlocks.log("silverbark_log");
        silverbarkPlanks = PlanetBlocks.b("silverbark_planks", Shape.PLANKS);
        silverbarkLeaves = PlanetBlocks.b("silverbark_leaves", Shape.LEAVES, 0, 0xFFFFFF, 0F);
        silverbarkSapling = PlanetBlocks.b("silverbark_sapling", Shape.SAPLING);
        moonlitLeaves = PlanetBlocks.b("moonlit_leaves", Shape.LEAVES, 0, 0xFFFFFF, 0.5F);
        lotusPad = PlanetBlocks.b("lotus_pad", Shape.SOIL);
        starseed = PlanetBlocks.b("starseed", Shape.GLASS, 0, 0xFFFFFF, 1.0F);
        whiteTowerStone = PlanetBlocks.b("white_tower_stone", Shape.STONE);
        vineConcrete = PlanetBlocks.b("vine_concrete", Shape.STONE);
        // Maahes
        giantPod = PlanetBlocks.b("giant_pod", Shape.STONE, 0, 0xFFFFFF, 0.2F);
        glowpod = PlanetBlocks.b("glowpod", Shape.GLASS, 0, 0xFFFFFF, 0.9F);
        mireReed = PlanetBlocks.b("mire_reed", Shape.PLANT);
        hiveResin = PlanetBlocks.b("hive_resin", Shape.GLASS, 0, 0xFFFFFF, 0.3F);
        // Anubis
        rimeBasalt = PlanetBlocks.b("rime_basalt", Shape.SOIL);
        coldLight = PlanetBlocks.b("cold_light", Shape.GLASS, 0, 0xFFFFFF, 0.8F);
        blackIce = PlanetBlocks.b("black_ice", Shape.SOIL).slippery();
        frostRune = PlanetBlocks.b("frost_rune_stone", Shape.STONE, 0, 0xFFFFFF, 0.5F);
        // Horus
        emberGlass = PlanetBlocks.b("ember_glass", Shape.GLASS, 0, 0xFFFFFF, 0.8F);
        goldGlyph = PlanetBlocks.b("gold_glyph_obsidian", Shape.STONE, 0, 0xFFFFFF, 0.6F);
        stoneTablet = PlanetBlocks.b("stone_tablet", Shape.STONE);
        // Seth
        tubePlant = PlanetBlocks.b("tube_plant", Shape.PLANT, 0, 0xFFFFFF, 0.3F);
        lanternJelly = PlanetBlocks.b("lantern_jelly", Shape.GLASS, 0, 0xFFFFFF, 1.0F);
        coralSpire = PlanetBlocks.b("coral_spire", Shape.STONE, 0, 0xFFFFFF, 0.4F);
        floorSponge = PlanetBlocks.b("floor_sponge", Shape.SOIL);
        PlanetBlocks.wood(silverbarkPlanks, silverbarkLeaves, silverbarkSapling, silverbarkLog, PlanetFeatures.Tree.SILVERBARK);
        moonlitLeaves.sapling = silverbarkSapling;
    }
}
