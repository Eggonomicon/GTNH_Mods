package com.valier.tweaks.storage;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierRecipes;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.ItemList;

/**
 * Barrel recipes, by hand and (cheaper) in GregTech's assembler:
 *
 * <pre>
 * Basic barrel:        4 wood slabs, 4 planks and a chest      (assembler: 2 slabs, 2 planks, the chest)
 * Barrel Upgrade:      4 of the tier's plates, 3 pistons, a chest and a rod of the tier's metal, no circuits and no
 *                      tools (2.4.1, the user's ask: like GTNH's Storage Drawers upgrades, a little dearer, no circuits:
 *                      theirs are 4 plates, a rod, a plate in the middle and 3 Upgrade Templates, each a drawer, a
 *                      piston and 4 steel screws)
 *                      (assembler: 2 plates, 2 pistons, the chest, the rod)
 * Barrel Controller:   5 stone, 2 comparators, a Basic barrel and a diamond, laid out as Storage Drawers' controller
 *                      (assembler: 2 stone, 1 comparator, the barrel, the diamond)
 * Fluid Barrel (2.14): 4 wood slabs, 4 planks and a bucket   (assembler: 2 slabs, 2 planks, the bucket)
 * Essentia Barrel:     4 wood slabs, 4 greatwood planks and a warded jar  (assembler: 2 slabs, 2 greatwood planks, the jar)
 *                      Both take the item barrels' Barrel Upgrades.
 * </pre>
 *
 * Plates: steel, aluminium, stainless steel, titanium, tungstensteel, chrome, iridium, osmium, neutronium, infinity, transcendent
 * metal, spacetime, magmatter. Without GregTech (a test client): iron
 * ingots, redstone and a chest for every upgrade.
 */
public final class StorageRecipes {

    private StorageRecipes() {}

    public static void register() {
        boolean gt = Loader.isModLoaded("gregtech");
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ModBlocks.barrel, 1, BarrelTier.BASIC), "SPS", "PCP", "SPS", 'S',
            "slabWood", 'P', "plankWood", 'C', new ItemStack(Blocks.chest)));
        if (gt) ValierRecipes.assembler(new ItemStack(ModBlocks.barrel, 1, BarrelTier.BASIC), 10, ValierRecipes.STEAM,
            ValierRecipes.ore("slabWood", 2), ValierRecipes.ore("plankWood", 2), new ItemStack(Blocks.chest));
        ItemStack ctrl = new ItemStack(ModBlocks.barrelController);
        GameRegistry.addRecipe(new ShapedOreRecipe(ctrl, "SSS", "CBC", "SDS", 'S', new ItemStack(Blocks.stone), 'C',
            new ItemStack(net.minecraft.init.Items.comparator), 'B', new ItemStack(ModBlocks.barrel, 1, BarrelTier.BASIC), 'D',
            "gemDiamond"));
        if (gt) ValierRecipes.assembler(ctrl, 10, ValierRecipes.LV, new ItemStack(Blocks.stone, 2),
            new ItemStack(net.minecraft.init.Items.comparator), new ItemStack(ModBlocks.barrel, 1, BarrelTier.BASIC),
            ValierRecipes.ore("gemDiamond", 1));
        long[] eut = { 0, ValierRecipes.LV, ValierRecipes.MV, ValierRecipes.HV, ValierRecipes.EV, ValierRecipes.IV, ValierRecipes.LUV, 0,
            ValierRecipes.ZPM, ValierRecipes.UV, ValierRecipes.UHV, ValierRecipes.UEV, ValierRecipes.UIV, ValierRecipes.UMV, ValierRecipes.UXV };
        for (int t : BarrelTier.ALL) {
            if (t == 0) continue;
            ItemStack out = new ItemStack(ModBlocks.barrelUpgrade, 1, t);
            if (!gt) {
                GameRegistry.addRecipe(new ShapedOreRecipe(out, "IRI", "RCR", "IRI", 'I', "ingotIron", 'R', "dustRedstone", 'C',
                    new ItemStack(Blocks.chest)));
                continue;
            }
            String plate = BarrelTier.PLATES[t], rod = rod(t);
            GameRegistry.addRecipe(new ShapedOreRecipe(out, "PKP", "KCK", "PRP", 'P', plate, 'K', new ItemStack(Blocks.piston), 'C',
                new ItemStack(Blocks.chest), 'R', rod));
            ValierRecipes.assembler(out, 10, eut[t], ValierRecipes.ore(plate, 2), new ItemStack(Blocks.piston, 2),
                new ItemStack(Blocks.chest), ValierRecipes.ore(rod, 1));
        }
        satchels(gt);
        tanks(gt);
        chest(gt);
    }

    /**
     * 2.28.0: the Arcane Compressed Chest, for what a Compressed Chest costs with thaumium for its dense obsidian: 2 nichrome
     * rods, an HV piston, 2 thaumium plates, an obsidian and a dark steel chest (by hand with a wrench and a screwdriver).
     */
    static void chest(boolean gt) {
        ItemStack out = new ItemStack(ModBlocks.arcaneChest);
        net.minecraft.block.Block iron = GameRegistry.findBlock("IronChest", "BlockIronChest");
        if (!gt || iron == null) {
            GameRegistry.addRecipe(new ShapedOreRecipe(out, "IGI", "GCG", "IGI", 'I', "ingotIron", 'G', "ingotGold", 'C', new ItemStack(Blocks.chest)));
            return;
        }
        ItemStack obsidian = new ItemStack(iron, 1, 6), dark = new ItemStack(iron, 1, 9), piston = Gt.piston();
        GameRegistry.addRecipe(new ShapedOreRecipe(out, "RMR", "TOT", "wCd", 'R', "stickNichrome", 'M', piston, 'T', "plateThaumium", 'O', obsidian, 'C', dark, 'w',
            "craftingToolWrench", 'd', "craftingToolScrewdriver"));
        ValierRecipes.assembler(out, 15, ValierRecipes.HV, obsidian, dark, piston, ValierRecipes.ore("plateThaumium", 1), ValierRecipes.ore("stickNichrome", 1));
    }

    /** 2.14.0: the Basic fluid and essentia barrels (the Barrel Upgrades make the rest). */
    static void tanks(boolean gt) {
        ItemStack fluid = new ItemStack(ModBlocks.fluidBarrel, 1, BarrelTier.BASIC);
        GameRegistry.addRecipe(new ShapedOreRecipe(fluid, "SPS", "PBP", "SPS", 'S', "slabWood", 'P', "plankWood", 'B',
            new ItemStack(net.minecraft.init.Items.bucket)));
        if (gt) ValierRecipes.assembler(fluid, 10, ValierRecipes.STEAM, ValierRecipes.ore("slabWood", 2), ValierRecipes.ore("plankWood", 2),
            new ItemStack(net.minecraft.init.Items.bucket));
        if (ModBlocks.essentiaBarrel != null) Tc.essentia(gt);
        controllers(gt);
    }

    /** 2.15.0: the fluid and essentia controllers, as the Barrel Controller with their own barrel in the middle. */
    static void controllers(boolean gt) {
        for (int k = 0; k < 2; k++) {
            net.minecraft.block.Block ctrl = k == 0 ? ModBlocks.fluidController : ModBlocks.essentiaController;
            net.minecraft.block.Block barrel = k == 0 ? ModBlocks.fluidBarrel : ModBlocks.essentiaBarrel;
            if (ctrl == null || barrel == null) continue;
            ItemStack out = new ItemStack(ctrl), b = new ItemStack(barrel, 1, BarrelTier.BASIC);
            GameRegistry.addRecipe(new ShapedOreRecipe(out, "SSS", "CBC", "SDS", 'S', new ItemStack(Blocks.stone), 'C',
                new ItemStack(net.minecraft.init.Items.comparator), 'B', b, 'D', "gemDiamond"));
            if (gt) ValierRecipes.assembler(out, 10, ValierRecipes.LV, new ItemStack(Blocks.stone, 2),
                new ItemStack(net.minecraft.init.Items.comparator), b, ValierRecipes.ore("gemDiamond", 1));
        }
    }

    /** Thaumcraft's parts (only touched with Thaumcraft loaded). */
    private static final class Tc {

        static void essentia(boolean gt) {
            ItemStack out = new ItemStack(ModBlocks.essentiaBarrel, 1, BarrelTier.BASIC);
            ItemStack planks = new ItemStack(thaumcraft.common.config.ConfigBlocks.blockWoodenDevice, 1, 6); // greatwood
            ItemStack jar = new ItemStack(thaumcraft.common.config.ConfigBlocks.blockJar, 1, 0); // warded jar
            GameRegistry.addRecipe(new ShapedOreRecipe(out, "SPS", "PJP", "SPS", 'S', "slabWood", 'P', planks, 'J', jar));
            if (gt) {
                ItemStack two = planks.copy();
                two.stackSize = 2;
                ValierRecipes.assembler(out, 10, ValierRecipes.STEAM, ValierRecipes.ore("slabWood", 2), two, jar);
            }
        }
    }

    /** The rod of a barrel tier's metal: "stickSteel" for "plateSteel". */
    public static String rod(int tier) {
        return "stick" + BarrelTier.PLATES[tier].substring("plate".length());
    }

    /**
     * <pre>
     * Satchel (LV):   4 steel plates, 2 LV circuits, an LV conveyor, a chest, hammer
     * Flask (LV):     4 steel plates, 2 LV circuits, an LV pump, a large steel fluid cell, hammer
     *                 (assembler: 2 plates, 1 circuit, the conveyor or pump, the chest or cell)
     * Upgrades:       4 of the tier's plates, 2 of its circuits, its conveyor (Satchel) or pump (Flask), hammer, wrench
     *                 (assembler: 2 plates, 1 circuit, the conveyor or pump); applied in a crafting grid
     * Satchel Dock:   an LV hull, 2 LV circuits and a chest (assembler: the hull, 1 circuit, the chest)
     * </pre>
     */
    static void satchels(boolean gt) {
        long[] eut = { ValierRecipes.LV, ValierRecipes.MV, ValierRecipes.HV, ValierRecipes.EV, ValierRecipes.IV, ValierRecipes.LUV };
        for (int f = 0; f < 2; f++) {
            boolean fluid = f == 1;
            ItemStack bag = new ItemStack(fluid ? ModBlocks.flask : ModBlocks.satchel, 1, SatchelTier.LV);
            if (!gt) {
                GameRegistry.addRecipe(new ShapedOreRecipe(bag, "III", "ICI", "III", 'I', "ingotIron", 'C',
                    fluid ? new ItemStack(net.minecraft.init.Items.bucket) : new ItemStack(Blocks.chest)));
                continue;
            }
            Object part = fluid ? Gt.pump(1) : Gt.conveyor(1), core = fluid ? Gt.cell() : new ItemStack(Blocks.chest);
            String circuit = ValierRecipes.circuit(1);
            GameRegistry.addRecipe(new ShapedOreRecipe(bag, "PCP", "XMh", "PCP", 'P', "plateSteel", 'C', circuit, 'X', part, 'M', core,
                'h', "craftingToolHardHammer"));
            ValierRecipes.assembler(bag, 10, ValierRecipes.LV, ValierRecipes.ore("plateSteel", 2), ValierRecipes.ore(circuit, 1), part, core);
            for (int t = SatchelTier.MV; t <= SatchelTier.LUV; t++) {
                ItemStack up = new ItemStack(ModBlocks.satchelUpgrade, 1, t + (fluid ? ItemSatchelUpgrade.FLUID : 0));
                Object x = fluid ? Gt.pump(t + 1) : Gt.conveyor(t + 1);
                String plate = SatchelTier.PLATES[t], c = ValierRecipes.circuit(t + 1);
                GameRegistry.addRecipe(new ShapedOreRecipe(up, "PCP", "hXw", "PCP", 'P', plate, 'C', c, 'X', x, 'h', "craftingToolHardHammer",
                    'w', "craftingToolWrench"));
                ValierRecipes.assembler(up, 10, eut[t], ValierRecipes.ore(plate, 2), ValierRecipes.ore(c, 1), x);
            }
        }
        ItemStack dock = new ItemStack(ModBlocks.satchelDock);
        if (!gt) {
            GameRegistry.addRecipe(new ShapedOreRecipe(dock, "III", "ICI", "III", 'I', "ingotIron", 'C', "dustRedstone"));
            return;
        }
        String c = ValierRecipes.circuit(1);
        GameRegistry.addRecipe(new ShapedOreRecipe(dock, "CHC", " M ", 'C', c, 'H', Gt.hull(), 'M', new ItemStack(Blocks.chest)));
        ValierRecipes.assembler(dock, 10, ValierRecipes.LV, Gt.hull(), ValierRecipes.ore(c, 1), new ItemStack(Blocks.chest));
    }

    /** GregTech's parts (only touched with GregTech loaded). */
    private static final class Gt {

        static ItemStack piston() {
            return ItemList.Electric_Piston_HV.get(1);
        }

        static ItemStack hull() {
            return ItemList.Hull_LV.get(1);
        }

        static ItemStack cell() {
            return ItemList.Large_Fluid_Cell_Steel.get(1);
        }

        /** The pump of a voltage tier (1: LV to 6: LuV). */
        static ItemStack pump(int tier) {
            switch (tier) {
                case 1:
                    return ItemList.Electric_Pump_LV.get(1);
                case 2:
                    return ItemList.Electric_Pump_MV.get(1);
                case 3:
                    return ItemList.Electric_Pump_HV.get(1);
                case 4:
                    return ItemList.Electric_Pump_EV.get(1);
                case 5:
                    return ItemList.Electric_Pump_IV.get(1);
                default:
                    return ItemList.Electric_Pump_LuV.get(1);
            }
        }

        /** The conveyor of a voltage tier (1: LV to 6: LuV). */
        static ItemStack conveyor(int tier) {
            switch (tier) {
                case 1:
                    return ItemList.Conveyor_Module_LV.get(1);
                case 2:
                    return ItemList.Conveyor_Module_MV.get(1);
                case 3:
                    return ItemList.Conveyor_Module_HV.get(1);
                case 4:
                    return ItemList.Conveyor_Module_EV.get(1);
                case 5:
                    return ItemList.Conveyor_Module_IV.get(1);
                default:
                    return ItemList.Conveyor_Module_LuV.get(1);
            }
        }
    }
}
