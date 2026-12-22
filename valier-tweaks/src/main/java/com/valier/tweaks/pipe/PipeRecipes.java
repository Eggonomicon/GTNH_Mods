package com.valier.tweaks.pipe;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierRecipes;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.ItemList;

/**
 * Pipe recipes (registered on both sides, so NEI shows them):
 *
 * <pre>
 * Basic (8):    bronze plates around a hopper (items) or bucket (fluid), glass panes left and right; Essentia Tubes
 *               (2.8.0): thaumium plates around a Thaumcraft essentia tube; their next tiers take the pumps
 * Advanced (8): 8 Basic around an LV conveyor (items) or LV pump (fluid)
 * Elite (8):    8 Advanced around an MV conveyor or MV pump
 * Superior (8): 8 Elite around an HV conveyor or HV pump
 * Ultimate (8): 8 Superior around an EV conveyor or EV pump
 * Wireless (1): an Elite pipe, an ender pearl, an MV emitter and an MV sensor
 * Creative:     none (creative tab and NEI only)
 * Pipe Configurator: a Basic item pipe, a Basic fluid pipe, redstone and paper (shapeless)
 * Conduit (2.16.0, 1, shapeless): one item pipe, one fluid pipe and one Essentia Tube of a tier make a conduit of that
 *               tier, Basic to Ultimate; the same at Wireless makes the Universal Pipe (MV). Also a Universal Pipe from
 *               an Elite conduit, an ender pearl, an MV emitter and an MV sensor, as Wireless pipes are made.
 *               Without Thaumcraft: no tube.
 * </pre>
 *
 * With GregTech, each also has a cheaper assembler recipe ({@link ValierRecipes}): Basic from 3 bronze plates, a glass
 * pane and the hopper or bucket; each next tier from 6 of the one below and the part; Wireless 2 at a time from 2
 * Elite, one ender pearl, the emitter and the sensor; the Pipe Configurator 2 at a time.
 *
 * Without GregTech (a test client): iron instead of bronze plates, a hopper or bucket for every part.
 */
public final class PipeRecipes {

    private PipeRecipes() {}

    public static void register() {
        boolean gt = Loader.isModLoaded("gregtech");
        for (PipeKind kind : PipeKind.values()) {
            BlockPipe block = kind == PipeKind.ITEM ? ModBlocks.itemPipe : kind == PipeKind.FLUID ? ModBlocks.fluidPipe : ModBlocks.essentiaPipe;
            ItemStack tcTube = kind == PipeKind.ESSENTIA ? GameRegistry.findItemStack("Thaumcraft", "blockTube", 1) : null;
            if (kind == PipeKind.ESSENTIA && tcTube == null) continue; // 2.8.0: Essentia Tubes need Thaumcraft's tube
            Object core = kind == PipeKind.ITEM ? new ItemStack(Blocks.hopper) : kind == PipeKind.FLUID ? new ItemStack(Items.bucket) : tcTube;
            String plate = kind == PipeKind.ESSENTIA ? "plateThaumium" : "plateBronze";
            Object lv = gt ? (kind == PipeKind.ITEM ? Gt.conveyorLV() : Gt.pumpLV()) : core;
            Object mv = gt ? (kind == PipeKind.ITEM ? Gt.conveyorMV() : Gt.pumpMV()) : core;
            Object hv = gt ? (kind == PipeKind.ITEM ? Gt.conveyorHV() : Gt.pumpHV()) : core;
            Object ev = gt ? (kind == PipeKind.ITEM ? Gt.conveyorEV() : Gt.pumpEV()) : core;
            GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(block, 8, PipeTier.BASIC), "PPP", "GCG", "PPP", 'P',
                gt ? plate : "ingotIron", 'G', "paneGlass", 'C', core));
            GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(block, 8, PipeTier.ADVANCED), "BBB", "BCB", "BBB", 'B',
                new ItemStack(block, 1, PipeTier.BASIC), 'C', lv));
            GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(block, 8, PipeTier.ELITE), "BBB", "BCB", "BBB", 'B',
                new ItemStack(block, 1, PipeTier.ADVANCED), 'C', mv));
            GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(block, 8, PipeTier.SUPERIOR), "BBB", "BCB", "BBB", 'B',
                new ItemStack(block, 1, PipeTier.ELITE), 'C', hv));
            GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(block, 8, PipeTier.ULTIMATE), "BBB", "BCB", "BBB", 'B',
                new ItemStack(block, 1, PipeTier.SUPERIOR), 'C', ev));
            GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(block, 1, PipeTier.WIRELESS),
                new ItemStack(block, 1, PipeTier.ELITE), new ItemStack(Items.ender_pearl), gt ? Gt.emitterMV() : Items.ender_eye,
                gt ? Gt.sensorMV() : Items.ender_eye));
            if (!gt) continue;
            ValierRecipes.assembler(new ItemStack(block, 8, PipeTier.BASIC), 5, kind == PipeKind.ESSENTIA ? ValierRecipes.LV : ValierRecipes.STEAM, ValierRecipes.ore(plate, 3),
                ValierRecipes.ore("paneGlass", 1), core);
            ValierRecipes.assembler(new ItemStack(block, 8, PipeTier.ADVANCED), 10, ValierRecipes.LV,
                new ItemStack(block, 6, PipeTier.BASIC), lv);
            ValierRecipes.assembler(new ItemStack(block, 8, PipeTier.ELITE), 10, ValierRecipes.MV,
                new ItemStack(block, 6, PipeTier.ADVANCED), mv);
            ValierRecipes.assembler(new ItemStack(block, 8, PipeTier.SUPERIOR), 10, ValierRecipes.HV,
                new ItemStack(block, 6, PipeTier.ELITE), hv);
            ValierRecipes.assembler(new ItemStack(block, 8, PipeTier.ULTIMATE), 10, ValierRecipes.EV,
                new ItemStack(block, 6, PipeTier.SUPERIOR), ev);
            ValierRecipes.assembler(new ItemStack(block, 2, PipeTier.WIRELESS), 10, ValierRecipes.MV,
                new ItemStack(block, 2, PipeTier.ELITE), new ItemStack(Items.ender_pearl), Gt.emitterMV(), Gt.sensorMV());
        }
        conduits(gt);
        GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(ModBlocks.pipeConfigurator), new ItemStack(ModBlocks.itemPipe, 1,
            PipeTier.BASIC), new ItemStack(ModBlocks.fluidPipe, 1, PipeTier.BASIC), "dustRedstone", new ItemStack(Items.paper)));
        if (gt) ValierRecipes.assembler(new ItemStack(ModBlocks.pipeConfigurator, 2), 5, ValierRecipes.STEAM,
            new ItemStack(ModBlocks.itemPipe, 1, PipeTier.BASIC), new ItemStack(ModBlocks.fluidPipe, 1, PipeTier.BASIC),
            ValierRecipes.ore("dustRedstone", 1), new ItemStack(Items.paper));
    }

    /** 2.16.0: Valier Conduits and the Universal Pipe: one pipe of each kind, of the same tier. */
    static void conduits(boolean gt) {
        boolean tubes = GameRegistry.findItemStack("Thaumcraft", "blockTube", 1) != null;
        for (int t : BlockConduit.TIERS) {
            ItemStack out = new ItemStack(ModBlocks.conduit, 1, t);
            ItemStack item = new ItemStack(ModBlocks.itemPipe, 1, t), fluid = new ItemStack(ModBlocks.fluidPipe, 1, t);
            if (tubes) GameRegistry.addRecipe(new ShapelessOreRecipe(out, item, fluid, new ItemStack(ModBlocks.essentiaPipe, 1, t)));
            else GameRegistry.addRecipe(new ShapelessOreRecipe(out, item, fluid));
        }
        GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(ModBlocks.conduit, 1, PipeTier.WIRELESS),
            new ItemStack(ModBlocks.conduit, 1, PipeTier.ELITE), new ItemStack(Items.ender_pearl), gt ? Gt.emitterMV() : Items.ender_eye,
            gt ? Gt.sensorMV() : Items.ender_eye));
    }

    /** GregTech's parts (only touched with GregTech loaded). */
    private static final class Gt {

        static ItemStack conveyorLV() {
            return ItemList.Conveyor_Module_LV.get(1);
        }

        static ItemStack conveyorMV() {
            return ItemList.Conveyor_Module_MV.get(1);
        }

        static ItemStack conveyorHV() {
            return ItemList.Conveyor_Module_HV.get(1);
        }

        static ItemStack conveyorEV() {
            return ItemList.Conveyor_Module_EV.get(1);
        }

        static ItemStack pumpHV() {
            return ItemList.Electric_Pump_HV.get(1);
        }

        static ItemStack pumpEV() {
            return ItemList.Electric_Pump_EV.get(1);
        }

        static ItemStack pumpLV() {
            return ItemList.Electric_Pump_LV.get(1);
        }

        static ItemStack pumpMV() {
            return ItemList.Electric_Pump_MV.get(1);
        }

        static ItemStack emitterMV() {
            return ItemList.Emitter_MV.get(1);
        }

        static ItemStack sensorMV() {
            return ItemList.Sensor_MV.get(1);
        }
    }
}
