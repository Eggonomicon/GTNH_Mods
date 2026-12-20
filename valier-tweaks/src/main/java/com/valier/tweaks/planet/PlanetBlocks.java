package com.valier.tweaks.planet;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.tweaks.planet.BlockPlanetDeco.Shape;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * 2.9.0: Mars', Phobos' and Deimos' blocks (2.10.0: and band I's), registered on both sides whatever the settings say (Forge refuses a player
 * whose blocks don't match the server's). All surface and structure blocks, all original art (tools/gen_planet_textures.py).
 */
public final class PlanetBlocks {

    // Mars
    public static BlockPlanetDeco rustGrass, redMoss, volcanicCrust, marsFrost, rustbrush, tealLichen, fungalShelf, tendrilVine,
        emberLeaves, emberPlanks, emberSapling, sporecapStem, sporecap, bloodglass, levitationCrystal, fossilStone, ancientBrick,
        glyphStone, ancientPillar, ochreBrick, rustGlass;
    // Phobos
    public static BlockPlanetDeco phobosGrass, phobosTuft, marsglowLeaves, marsglowPlanks, marsglowSapling, violetFungus, mistFlower,
        haloStone;
    // Deimos
    public static BlockPlanetDeco deimosGrass, silverFern, duskLeaves, duskPlanks, duskSapling, crystalReed, glyphMonolith, fernThatch;
    // 2.10.0: band I. Ceres
    public static BlockPlanetDeco dustGrass, saltCrust, glowSalt, brineReed, iceMud, saltCrystal, saltBrick;
    // Europa
    public static BlockPlanetDeco frostMoss, rimebarkPlanks, rimeglassLeaves, rimebarkSapling, rimeLily, lumenFrond, glowBell, glyphIce;
    // Ganymede
    public static BlockPlanetDeco ganymedeTurf, auroraGrass, lodewoodPlanks, lodewoodLeaves, lodewoodSapling, lodestone, auroraGlass;
    // Callisto
    public static BlockPlanetDeco callistoTurf, oldMoss, frostPinnacle, stillwoodPlanks, runeCairn;
    // Ross 128 b
    public static BlockPlanetDeco redGrass, dimrootPlanks, dimrootLeaves, dimrootSapling, copperLeaves, copperSapling, redlightFlower,
        thornbush, flareGlass, starwellStone, redTile;
    public static BlockPlanetLog emberLog, marsglowLog, duskLog, rimebarkLog, lodewoodLog, stillwoodLog, dimrootLog;
    public static Block[] all = new Block[0];

    private static final java.util.List<Block> list = new java.util.ArrayList<>();
    private static CreativeTabs tab;

    private PlanetBlocks() {}

    static BlockPlanetDeco b(String name, Shape shape, int tint, int colour, float light) {
        BlockPlanetDeco b = new BlockPlanetDeco(name, shape, tint, colour, light);
        b.setCreativeTab(tab);
        GameRegistry.registerBlock(b, name);
        list.add(b);
        return b;
    }

    static BlockPlanetDeco b(String name, Shape shape) {
        return b(name, shape, 0, 0xFFFFFF, 0);
    }

    static BlockPlanetLog log(String name) {
        BlockPlanetLog b = new BlockPlanetLog(name);
        b.setCreativeTab(tab);
        GameRegistry.registerBlock(b, name);
        list.add(b);
        OreDictionary.registerOre("logWood", new ItemStack(b, 1, OreDictionary.WILDCARD_VALUE));
        return b;
    }

    static void wood(BlockPlanetDeco planks, BlockPlanetDeco leaves, BlockPlanetDeco sapling, BlockPlanetLog log,
        PlanetFeatures.Tree tree) {
        leaves.sapling = sapling;
        sapling.tree = tree;
        OreDictionary.registerOre("plankWood", planks);
        OreDictionary.registerOre("treeLeaves", leaves);
        OreDictionary.registerOre("treeSapling", sapling);
        GameRegistry.addShapelessRecipe(new ItemStack(planks, 2), log);
    }

    public static void register(CreativeTabs creativeTab) {
        tab = creativeTab;
        // Mars
        rustGrass = b("rust_grass", Shape.TURF, 1, 0xD8783C, 0).soil("mars_soil");
        redMoss = b("red_moss", Shape.TURF, 1, 0xC84038, 0).soil("mars_soil");
        volcanicCrust = b("volcanic_crust", Shape.STONE);
        marsFrost = b("mars_frost", Shape.SOIL).slippery();
        rustbrush = b("rustbrush", Shape.PLANT, 2, 0xC86030, 0);
        tealLichen = b("teal_lichen", Shape.PLANT, 2, 0x40C0B0, 0.4F);
        fungalShelf = b("fungal_shelf", Shape.WALL_PLANT, 0, 0xFFFFFF, 0.5F);
        tendrilVine = b("tendril_vine", Shape.VINE, 2, 0xB050C0, 0.3F);
        emberLog = log("emberwood_log");
        emberPlanks = b("emberwood_planks", Shape.PLANKS);
        emberLeaves = b("emberwood_leaves", Shape.LEAVES, 2, 0xE08840, 0);
        emberSapling = b("emberwood_sapling", Shape.SAPLING, 2, 0xE08840, 0);
        sporecapStem = b("sporecap_stem", Shape.STEM);
        sporecap = b("sporecap", Shape.CAP, 0, 0xFFFFFF, 1F);
        bloodglass = b("bloodglass", Shape.GLASS, 0, 0xFFFFFF, 0.8F);
        levitationCrystal = b("levitation_crystal", Shape.GLASS, 0, 0xFFFFFF, 1F);
        fossilStone = b("fossil_stone", Shape.STONE);
        ancientBrick = b("ancient_brick", Shape.STONE);
        glyphStone = b("glyph_stone", Shape.STONE, 0, 0xFFFFFF, 0.6F);
        ancientPillar = b("ancient_pillar", Shape.PILLAR);
        ochreBrick = b("ochre_brick", Shape.STONE);
        rustGlass = b("rust_glass", Shape.GLASS);
        // Phobos
        phobosGrass = b("phobos_grass", Shape.TURF, 1, 0xB85838, 0).soil("phobos_soil");
        phobosTuft = b("phobos_tuft", Shape.PLANT, 2, 0xC07048, 0);
        marsglowLog = log("marsglow_log");
        marsglowPlanks = b("marsglow_planks", Shape.PLANKS);
        marsglowLeaves = b("marsglow_leaves", Shape.LEAVES, 2, 0xE05040, 0.4F);
        marsglowSapling = b("marsglow_sapling", Shape.SAPLING, 2, 0xE05040, 0);
        violetFungus = b("violet_fungus", Shape.PLANT, 0, 0xFFFFFF, 0.6F);
        mistFlower = b("mist_flower", Shape.PLANT, 0, 0xFFFFFF, 0.7F);
        haloStone = b("halo_stone", Shape.STONE);
        // Deimos
        deimosGrass = b("deimos_grass", Shape.TURF, 1, 0xC8CCD4, 0).soil("deimos_soil");
        silverFern = b("silver_fern", Shape.PLANT, 2, 0xD0D8E0, 0);
        duskLog = log("duskwillow_log");
        duskPlanks = b("duskwillow_planks", Shape.PLANKS);
        duskLeaves = b("duskwillow_leaves", Shape.LEAVES, 2, 0x8898B0, 0);
        duskSapling = b("duskwillow_sapling", Shape.SAPLING, 2, 0x8898B0, 0);
        crystalReed = b("crystal_reed", Shape.PLANT, 0, 0xFFFFFF, 0.4F);
        crystalReed.stacks = true;
        glyphMonolith = b("glyph_monolith", Shape.STONE, 0, 0xFFFFFF, 0.7F);
        fernThatch = b("fern_thatch", Shape.PLANKS);
        // 2.10.0: Ceres
        dustGrass = b("dust_grass", Shape.TURF, 1, 0xA8A8A0, 0).soil("ceres_soil");
        saltCrust = b("salt_crust", Shape.SOIL);
        glowSalt = b("glow_salt", Shape.STONE, 0, 0xFFFFFF, 0.7F);
        brineReed = b("brine_reed", Shape.PLANT, 2, 0x60A0A0, 0);
        brineReed.stacks = true;
        iceMud = b("ice_mud", Shape.SOIL).slippery();
        saltCrystal = b("salt_crystal", Shape.GLASS, 0, 0xFFFFFF, 0.9F);
        saltBrick = b("salt_brick", Shape.STONE);
        // Europa
        frostMoss = b("frost_moss", Shape.TURF, 1, 0xD89088, 0).soil("europa_soil");
        rimebarkLog = log("rimebark_log");
        rimebarkPlanks = b("rimebark_planks", Shape.PLANKS);
        rimeglassLeaves = b("rimeglass_leaves", Shape.LEAVES, 0, 0xFFFFFF, 0.5F);
        rimebarkSapling = b("rimebark_sapling", Shape.SAPLING, 0, 0xFFFFFF, 0);
        rimeLily = b("rime_lily", Shape.PLANT, 0, 0xFFFFFF, 0.4F);
        lumenFrond = b("lumen_frond", Shape.PLANT, 0, 0xFFFFFF, 0.8F);
        lumenFrond.stacks = true;
        glowBell = b("glow_bell", Shape.VINE, 0, 0xFFFFFF, 1F);
        glyphIce = b("glyph_ice", Shape.STONE, 0, 0xFFFFFF, 0.6F).slippery();
        // Ganymede
        ganymedeTurf = b("ganymede_turf", Shape.TURF, 1, 0xA8B098, 0).soil("ganymede_soil");
        auroraGrass = b("aurora_grass", Shape.PLANT, 0, 0xFFFFFF, 0.6F);
        lodewoodLog = log("lodewood_log");
        lodewoodPlanks = b("lodewood_planks", Shape.PLANKS);
        lodewoodLeaves = b("lodewood_leaves", Shape.LEAVES, 2, 0x6880A0, 0);
        lodewoodSapling = b("lodewood_sapling", Shape.SAPLING, 2, 0x6880A0, 0);
        lodestone = b("lodestone", Shape.STONE);
        auroraGlass = b("aurora_glass", Shape.GLASS, 0, 0xFFFFFF, 0.8F);
        // Callisto
        callistoTurf = b("callisto_turf", Shape.TURF, 1, 0x8A7860, 0).soil("callisto_soil");
        oldMoss = b("old_moss", Shape.TURF, 1, 0x8898A8, 0).soil("callisto_soil");
        frostPinnacle = b("frost_pinnacle", Shape.GLASS, 0, 0xFFFFFF, 0.2F);
        stillwoodLog = log("stillwood_log");
        stillwoodPlanks = b("stillwood_planks", Shape.PLANKS);
        runeCairn = b("rune_cairn", Shape.STONE, 0, 0xFFFFFF, 0.5F);
        // Ross 128 b
        redGrass = b("red_grass", Shape.TURF, 1, 0x903060, 0).soil("ross_soil");
        dimrootLog = log("dimroot_log");
        dimrootPlanks = b("dimroot_planks", Shape.PLANKS);
        dimrootLeaves = b("dimroot_leaves", Shape.LEAVES, 2, 0x301828, 0);
        dimrootSapling = b("dimroot_sapling", Shape.SAPLING, 2, 0x301828, 0);
        copperLeaves = b("copperleaf_leaves", Shape.LEAVES, 2, 0xC87030, 0);
        copperSapling = b("copperleaf_sapling", Shape.SAPLING, 2, 0xC87030, 0);
        redlightFlower = b("redlight_flower", Shape.PLANT, 0, 0xFFFFFF, 0.5F);
        thornbush = b("thornbush", Shape.PLANT, 2, 0xB07030, 0);
        flareGlass = b("flare_glass", Shape.GLASS);
        starwellStone = b("starwell_stone", Shape.STONE, 0, 0xFFFFFF, 0.8F);
        redTile = b("red_tile", Shape.STONE);
        wood(rimebarkPlanks, rimeglassLeaves, rimebarkSapling, rimebarkLog, PlanetFeatures.Tree.RIMEBARK);
        wood(lodewoodPlanks, lodewoodLeaves, lodewoodSapling, lodewoodLog, PlanetFeatures.Tree.LODEWOOD);
        wood(dimrootPlanks, dimrootLeaves, dimrootSapling, dimrootLog, PlanetFeatures.Tree.DIMROOT);
        copperLeaves.sapling = copperSapling;
        copperSapling.tree = PlanetFeatures.Tree.COPPERLEAF;
        OreDictionary.registerOre("treeLeaves", copperLeaves);
        OreDictionary.registerOre("treeSapling", copperSapling);
        OreDictionary.registerOre("plankWood", stillwoodPlanks);
        GameRegistry.addShapelessRecipe(new ItemStack(stillwoodPlanks, 2), stillwoodLog);
        wood(emberPlanks, emberLeaves, emberSapling, emberLog, PlanetFeatures.Tree.EMBERWOOD);
        wood(marsglowPlanks, marsglowLeaves, marsglowSapling, marsglowLog, PlanetFeatures.Tree.MARSGLOW);
        wood(duskPlanks, duskLeaves, duskSapling, duskLog, PlanetFeatures.Tree.DUSKWILLOW);
        BandTwoBlocks.register(); // 2.11.0: band II
        BandThreeBlocks.register(); // 2.12.0: band III
        BandFourBlocks.register(); // 2.13.0: Amun-Ra
        all = list.toArray(new Block[0]);
    }
}
