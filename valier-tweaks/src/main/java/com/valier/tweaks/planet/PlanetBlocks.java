package com.valier.tweaks.planet;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.tweaks.planet.BlockPlanetDeco.Shape;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * 2.9.0: Mars', Phobos' and Deimos' blocks, registered on both sides whatever the settings say (Forge refuses a player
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
    public static BlockPlanetLog emberLog, marsglowLog, duskLog;
    public static Block[] all = new Block[0];

    private static final java.util.List<Block> list = new java.util.ArrayList<>();
    private static CreativeTabs tab;

    private PlanetBlocks() {}

    private static BlockPlanetDeco b(String name, Shape shape, int tint, int colour, float light) {
        BlockPlanetDeco b = new BlockPlanetDeco(name, shape, tint, colour, light);
        b.setCreativeTab(tab);
        GameRegistry.registerBlock(b, name);
        list.add(b);
        return b;
    }

    private static BlockPlanetDeco b(String name, Shape shape) {
        return b(name, shape, 0, 0xFFFFFF, 0);
    }

    private static BlockPlanetLog log(String name) {
        BlockPlanetLog b = new BlockPlanetLog(name);
        b.setCreativeTab(tab);
        GameRegistry.registerBlock(b, name);
        list.add(b);
        OreDictionary.registerOre("logWood", new ItemStack(b, 1, OreDictionary.WILDCARD_VALUE));
        return b;
    }

    private static void wood(BlockPlanetDeco planks, BlockPlanetDeco leaves, BlockPlanetDeco sapling, BlockPlanetLog log,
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
        wood(emberPlanks, emberLeaves, emberSapling, emberLog, PlanetFeatures.Tree.EMBERWOOD);
        wood(marsglowPlanks, marsglowLeaves, marsglowSapling, marsglowLog, PlanetFeatures.Tree.MARSGLOW);
        wood(duskPlanks, duskLeaves, duskSapling, duskLog, PlanetFeatures.Tree.DUSKWILLOW);
        all = list.toArray(new Block[0]);
    }
}
