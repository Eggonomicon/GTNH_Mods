package com.valier.tweaks.adn;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierRecipes;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * The network's recipes, by hand and (cheaper) in the assembler, from the age an ME network comes in:
 *
 * <pre>
 * Astral Loom:    an HV hull, an HV field generator, 2 HV emitters, 2 HV circuits, 3 brass plates
 * Folio Vault:    an HV hull, an HV sensor, 2 HV circuits, 2 chests, 3 brass plates
 * Scrying Glass:  an HV hull, an HV sensor, 2 glass, 2 HV circuits, 3 brass plates
 * Folio:          a book, its tier's emitter and sensor, 2 of its circuits, 4 of its plates
 *                 (assembler: the book, the sensor, 1 circuit, 2 plates)
 * </pre>
 */
public final class AdnRecipes {

    private static final String[] PLATES = { "plateStainlessSteel", "plateTitanium", "plateTungstenSteel", "plateChrome", "plateIridium",
        "plateOsmium", "plateNeutronium", "plateInfinity", "plateSpaceTime" };

    private AdnRecipes() {}

    private static void craft(ItemStack out, Object... how) {
        GameRegistry.addRecipe(new ShapedOreRecipe(out, how));
    }

    public static void register() {
        ItemStack loom = new ItemStack(ModBlocks.adn, 1, BlockAdn.LOOM), vault = new ItemStack(ModBlocks.adn, 1, BlockAdn.VAULT),
            glass = new ItemStack(ModBlocks.adn, 1, BlockAdn.GLASS);
        if (!Loader.isModLoaded("gregtech")) {
            craft(loom, "GEG", "EDE", "GEG", 'G', "ingotGold", 'E', Items.ender_eye, 'D', Blocks.diamond_block);
            craft(vault, "GCG", "CDC", "GCG", 'G', "ingotGold", 'C', Blocks.chest, 'D', "gemDiamond");
            craft(glass, "GLG", "LDL", "GCG", 'G', "ingotGold", 'L', "blockGlass", 'D', "gemDiamond", 'C', Blocks.crafting_table);
            for (int t = 0; t < FolioTier.COUNT; t++) craft(new ItemStack(ModBlocks.folio, 1, t), "GRG", "RBR", "GRG", 'G', "ingotGold", 'R', "dustRedstone",
                'B', t == 0 ? new ItemStack(Items.book) : new ItemStack(ModBlocks.folio, 1, t - 1));
            return;
        }
        Gt.register(loom, vault, glass);
    }

    /** With GregTech's parts. */
    private static final class Gt {

        static ItemStack part(String prefix, int tier) {
            return gregtech.api.enums.ItemList.valueOf(prefix + new String[] { "ULV", "LV", "MV", "HV", "EV", "IV", "LuV", "ZPM", "UV", "UHV", "UEV", "UIV", "UMV" }[tier])
                .get(1);
        }

        static void register(ItemStack loom, ItemStack vault, ItemStack glass) {
            ItemStack hull = part("Hull_", 3), emitter = part("Emitter_", 3), sensor = part("Sensor_", 3), field = part("Field_Generator_", 3);
            String c = ValierRecipes.circuit(3);
            craft(loom, "EFE", "CHC", "BBB", 'E', emitter, 'F', field, 'C', c, 'H', hull, 'B', "plateBrass");
            craft(vault, "KSK", "CHC", "BBB", 'K', Blocks.chest, 'S', sensor, 'C', c, 'H', hull, 'B', "plateBrass");
            craft(glass, "GSG", "CHC", "BBB", 'G', "blockGlass", 'S', sensor, 'C', c, 'H', hull, 'B', "plateBrass");
            ValierRecipes.assembler(loom, 20, ValierRecipes.HV, hull, field, emitter, ValierRecipes.ore(c, 1), ValierRecipes.ore("plateBrass", 2));
            ValierRecipes.assembler(vault, 15, ValierRecipes.HV, hull, sensor, new ItemStack(Blocks.chest), ValierRecipes.ore(c, 1), ValierRecipes.ore("plateBrass", 2));
            ValierRecipes.assembler(glass, 15, ValierRecipes.HV, hull, sensor, new ItemStack(Blocks.glass), ValierRecipes.ore(c, 1), ValierRecipes.ore("plateBrass", 2));
            long[] eut = { ValierRecipes.HV, ValierRecipes.EV, ValierRecipes.IV, ValierRecipes.LUV, ValierRecipes.ZPM, ValierRecipes.UV, ValierRecipes.UHV,
                ValierRecipes.UEV, ValierRecipes.UMV };
            for (int t = 0; t < FolioTier.COUNT; t++) {
                int gt = FolioTier.GT[t];
                ItemStack out = new ItemStack(ModBlocks.folio, 1, t), book = new ItemStack(Items.book);
                String circuit = ValierRecipes.circuit(gt), plate = PLATES[t];
                craft(out, "PEP", "CBC", "PSP", 'P', plate, 'E', part("Emitter_", gt), 'C', circuit, 'B', book, 'S', part("Sensor_", gt));
                ValierRecipes.assembler(out, 10, eut[t], book, part("Sensor_", gt), ValierRecipes.ore(circuit, 1), ValierRecipes.ore(plate, 2));
            }
        }
    }
}
