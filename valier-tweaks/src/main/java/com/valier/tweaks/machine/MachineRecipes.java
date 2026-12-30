package com.valier.tweaks.machine;

import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierRecipes;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * 2.18.0: Valier machines' recipes, on par with what they replace. In this pack a high pressure boiler tank is 6 steel
 * item casings and 2 steel screws (assembler: 6 casings, 60 EU/t, 20 s), and a firebox 4 iron plates, a cauldron, 2
 * bricks, a bronze firebox casing and a furnace; the largest boiler takes 36 and 9. A 5 long Arcane Boiler takes about as
 * much metal, in 24 shells and 20 casings:
 *
 * <pre>
 * Arcane Brick Casing:   4 bricks, 4 bronze plates, an iron plate      (assembler: 2 bricks, 3 bronze plates)
 * Boiler Shell:          4 steel plates, 2 brass plates, 2 steel screws, hammer  (assembler: 4 steel, 2 brass plates; 60 EU/t, 20 s)
 * Arcane Chimney:        6 bricks, 2 brass plates                      (assembler: 4 bricks, 2 brass plates)
 * Ember Glass Tank:      4 glass, 4 brass plates                       (assembler: 3 glass, 3 brass plates)
 * Runic Brass Core:      4 brass plates, 4 small bronze pipes          (assembler: 2 plates, 2 pipes) (2.19.0)
 * Steam machines:        2 bronze and 2 brass plates, 2 casings, a core, a block of lapis, and what it works with: a
 *                        piston, a diamond, a cauldron, a bronze gear, an anvil, nether bricks, a furnace or a tin rotor
 * Controller:            4 steel plates, 2 casings, a cauldron, a furnace, a block of lapis
 * Ember Well:            2 casings, 2 steel plates, 2 pistons, a diamond, a hopper, an Ember Shard
 * Aetheric Condenser:    2 casings, 2 brass plates, 2 Ember Glass Tanks, a diamond, a hopper, any Thaumcraft shard
 * </pre>
 */
public final class MachineRecipes {

    private MachineRecipes() {}

    private static ItemStack part(int kind, int n) {
        return new ItemStack(ModBlocks.machinePart, n, kind);
    }

    private static void craft(ItemStack out, Object... recipe) {
        GameRegistry.addRecipe(new ShapedOreRecipe(out, recipe));
    }

    public static void register() {
        boolean gt = MachineProfile.gregTech();
        String steel = gt ? "plateSteel" : "ingotIron", brass = gt ? "plateBrass" : "ingotGold", bronze = gt ? "plateBronze" : "ingotIron",
            iron = gt ? "plateIron" : "ingotIron";
        ItemStack brick = new ItemStack(Blocks.brick_block), casing = part(BlockMachinePart.CASING, 1), hopper = new ItemStack(Blocks.hopper);
        craft(part(BlockMachinePart.CASING, 1), "BPB", "PIP", "BPB", 'B', brick, 'P', bronze, 'I', iron);
        if (gt) craft(part(BlockMachinePart.SHELL, 1), "SPS", "ThT", "SPS", 'S', steel, 'P', brass, 'T', "screwSteel", 'h', "craftingToolHardHammer");
        else craft(part(BlockMachinePart.SHELL, 1), "SPS", "S S", "SPS", 'S', steel, 'P', brass);
        craft(part(BlockMachinePart.CHIMNEY, 1), "BPB", "B B", "BPB", 'B', brick, 'P', brass);
        craft(part(BlockMachinePart.TANK, 1), "PGP", "G G", "PGP", 'G', "blockGlass", 'P', brass);
        ItemStack boiler = new ItemStack(ModBlocks.arcaneBoiler);
        craft(boiler, "SCS", "BFB", "SLS", 'S', steel, 'C', new ItemStack(net.minecraft.init.Items.cauldron), 'B', casing, 'F',
            new ItemStack(Blocks.furnace), 'L', "blockLapis");
        if (gt) craft(part(BlockMachinePart.CORE, 1), "PTP", "T T", "PTP", 'P', brass, 'T', "pipeSmallBronze");
        else craft(part(BlockMachinePart.CORE, 1), "PTP", "T T", "PTP", 'P', brass, 'T', "ingotIron");
        Object[] tool = { new ItemStack(Blocks.piston), "gemDiamond", new ItemStack(net.minecraft.init.Items.cauldron), gt ? "gearGtBronze" : "ingotGold",
            new ItemStack(Blocks.anvil), new ItemStack(Blocks.nether_brick), new ItemStack(Blocks.furnace), gt ? "rotorTin" : "stickWood", new ItemStack(net.minecraft.init.Items.bucket) };
        for (SteamKind k : SteamKind.ALL) if (MachineProfile.supported(k)) craft(new ItemStack(ModBlocks.steamMachine, 1, k.ordinal()), "SXS", "CKC", "BLB", 'S', bronze, 'X',
            tool[k.ordinal()], 'C', casing, 'K', part(BlockMachinePart.CORE, 1), 'B', brass, 'L', "blockLapis");
        ItemStack ember = MagicFuels.emberShard();
        if (ember != null) craft(new ItemStack(ModBlocks.magicSource, 1, 0), "SDS", "PEP", "CHC", 'S', steel, 'D', "gemDiamond", 'P',
            new ItemStack(Blocks.piston), 'E', ember, 'C', casing, 'H', hopper);
        if (Loader.isModLoaded("Thaumcraft")) {
            Item shard = MagicFuels.aspectShard(0)
                .getItem();
            craft(new ItemStack(ModBlocks.magicSource, 1, 1), "SDS", "TAT", "CHC", 'S', brass, 'D', "gemDiamond", 'T', part(BlockMachinePart.TANK, 1), 'A',
                new ItemStack(shard, 1, OreDictionary.WILDCARD_VALUE), 'C', casing, 'H', hopper);
        }
        if (!gt) return;
        SoloCrafting.register(); // 2.20.0
        GrandCrafting.register(); // 2.22.0
        if (Loader.isModLoaded("NotEnoughItems")) SteamRecipes.nei();
        ValierRecipes.assembler(part(BlockMachinePart.CASING, 1), 10, ValierRecipes.STEAM, new ItemStack(Blocks.brick_block, 2), ValierRecipes.ore(bronze, 3));
        ValierRecipes.assembler(part(BlockMachinePart.SHELL, 1), 20, 60, ValierRecipes.ore(steel, 4), ValierRecipes.ore(brass, 2));
        ValierRecipes.assembler(part(BlockMachinePart.CORE, 1), 10, ValierRecipes.STEAM, ValierRecipes.ore(brass, 2), ValierRecipes.ore("pipeSmallBronze", 2));
        ValierRecipes.assembler(part(BlockMachinePart.CHIMNEY, 1), 10, ValierRecipes.STEAM, new ItemStack(Blocks.brick_block, 4), ValierRecipes.ore(brass, 2));
        ValierRecipes.assembler(part(BlockMachinePart.TANK, 1), 10, ValierRecipes.STEAM, new ItemStack(Blocks.glass, 3), ValierRecipes.ore(brass, 3));
    }
}
