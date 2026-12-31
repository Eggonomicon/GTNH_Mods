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
 * Arcane Envoy:   an HV hull, an HV robot arm, an HV emitter, 2 HV circuits, a crafting table, 3 brass plates
 * Astral Bridge:  an HV hull, an ME Interface, an HV emitter and sensor, 2 HV circuits, 3 brass plates (with AE2)
 * Astral Sentinel: an HV hull, an HV sensor and emitter, a comparator, 2 HV circuits, 3 brass plates
 * Astral Gate:    an HV hull, an HV robot arm, an HV piston, a hopper, 2 HV circuits, 3 brass plates
 * Astral Larder:  an HV hull, 2 HV conveyors, a chest, 2 HV circuits, 3 brass plates (2.26.0)
 * Far Glass:      a Scrying Glass, an EV emitter and sensor, 2 EV circuits, 3 titanium plates, an ender eye
 * Astral Thread:  an ender eye, 4 string, an HV circuit, 2 brass plates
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
            glass = new ItemStack(ModBlocks.adn, 1, BlockAdn.GLASS), envoy = new ItemStack(ModBlocks.adn, 1, BlockAdn.ENVOY), thread = new ItemStack(ModBlocks.thread);
        ItemStack sentinel = new ItemStack(ModBlocks.adn, 1, BlockAdn.SENTINEL), gate = new ItemStack(ModBlocks.adn, 1, BlockAdn.GATE), far = new ItemStack(ModBlocks.farGlass),
            larder = new ItemStack(ModBlocks.adn, 1, BlockAdn.LARDER);
        ItemStack bridge = TileBridge.AE ? new ItemStack(ModBlocks.adn, 1, BlockAdn.BRIDGE) : null;
        if (!Loader.isModLoaded("gregtech")) {
            if (bridge != null) craft(bridge, "GEG", "EIE", "GEG", 'G', "ingotGold", 'E', Items.ender_eye, 'I', Ae.face());
            craft(loom, "GEG", "EDE", "GEG", 'G', "ingotGold", 'E', Items.ender_eye, 'D', Blocks.diamond_block);
            craft(vault, "GCG", "CDC", "GCG", 'G', "ingotGold", 'C', Blocks.chest, 'D', "gemDiamond");
            craft(glass, "GLG", "LDL", "GCG", 'G', "ingotGold", 'L', "blockGlass", 'D', "gemDiamond", 'C', Blocks.crafting_table);
            craft(envoy, "GPG", "TDT", "GPG", 'G', "ingotGold", 'P', Blocks.piston, 'T', Blocks.crafting_table, 'D', "gemDiamond");
            craft(sentinel, "GRG", "REC", "GRG", 'G', "ingotGold", 'R', "dustRedstone", 'E', Items.ender_eye, 'C', Items.comparator);
            craft(gate, "GPG", "HEH", "GPG", 'G', "ingotGold", 'P', Blocks.piston, 'H', Blocks.hopper, 'E', Items.ender_eye);
            craft(larder, "GCG", "CEC", "GHG", 'G', "ingotGold", 'C', Blocks.chest, 'E', Items.ender_eye, 'H', Blocks.hopper);
            craft(far, "DED", "EGE", "DED", 'D', "gemDiamond", 'E', Items.ender_eye, 'G', glass);
            craft(thread, "SES", "SGS", 'S', Items.string, 'E', Items.ender_eye, 'G', "ingotGold");
            for (int t = 0; t < FolioTier.COUNT; t++) craft(new ItemStack(ModBlocks.folio, 1, t), "GRG", "RBR", "GRG", 'G', "ingotGold", 'R', "dustRedstone",
                'B', t == 0 ? new ItemStack(Items.book) : new ItemStack(ModBlocks.folio, 1, t - 1));
            return;
        }
        Gt.register(loom, vault, glass, envoy, thread);
        Gt.more(sentinel, gate, far, glass);
        Gt.larder(larder);
        if (bridge != null) Gt.bridge(bridge, Ae.face());
    }

    private static final class Ae {

        static ItemStack face() {
            return appeng.api.AEApi.instance()
                .definitions()
                .blocks()
                .iface()
                .maybeStack(1)
                .get();
        }
    }

    /** With GregTech's parts. */
    private static final class Gt {

        static ItemStack part(String prefix, int tier) {
            return gregtech.api.enums.ItemList.valueOf(prefix + new String[] { "ULV", "LV", "MV", "HV", "EV", "IV", "LuV", "ZPM", "UV", "UHV", "UEV", "UIV", "UMV" }[tier])
                .get(1);
        }

        static void more(ItemStack sentinel, ItemStack gate, ItemStack far, ItemStack glass) {
            ItemStack hull = part("Hull_", 3), emitter = part("Emitter_", 3), sensor = part("Sensor_", 3), arm = part("Robot_Arm_", 3), piston = part("Electric_Piston_", 3);
            String c = ValierRecipes.circuit(3), ev = ValierRecipes.circuit(4);
            craft(sentinel, "ERS", "CHC", "BBB", 'E', emitter, 'R', Items.comparator, 'S', sensor, 'C', c, 'H', hull, 'B', "plateBrass");
            craft(gate, "AOP", "CHC", "BBB", 'A', arm, 'O', Blocks.hopper, 'P', piston, 'C', c, 'H', hull, 'B', "plateBrass");
            craft(far, "EYS", "CGC", "TTT", 'E', part("Emitter_", 4), 'Y', Items.ender_eye, 'S', part("Sensor_", 4), 'C', ev, 'G', glass, 'T', "plateTitanium");
            ValierRecipes.assembler(sentinel, 15, ValierRecipes.HV, hull, emitter, new ItemStack(Items.comparator), ValierRecipes.ore(c, 1), ValierRecipes.ore("plateBrass", 2));
            ValierRecipes.assembler(gate, 15, ValierRecipes.HV, hull, arm, new ItemStack(Blocks.hopper), ValierRecipes.ore(c, 1), ValierRecipes.ore("plateBrass", 2));
            ValierRecipes.assembler(far, 20, ValierRecipes.EV, glass, part("Emitter_", 4), part("Sensor_", 4), ValierRecipes.ore(ev, 1), ValierRecipes.ore("plateTitanium", 2));
        }

        static void larder(ItemStack larder) {
            ItemStack hull = part("Hull_", 3), belt = part("Conveyor_Module_", 3);
            String c = ValierRecipes.circuit(3);
            craft(larder, "VKV", "CHC", "BBB", 'V', belt, 'K', Blocks.chest, 'C', c, 'H', hull, 'B', "plateBrass");
            ValierRecipes.assembler(larder, 15, ValierRecipes.HV, hull, belt, new ItemStack(Blocks.chest), ValierRecipes.ore(c, 1), ValierRecipes.ore("plateBrass", 2));
        }

        static void bridge(ItemStack bridge, ItemStack face) {
            ItemStack hull = part("Hull_", 3), emitter = part("Emitter_", 3), sensor = part("Sensor_", 3);
            String c = ValierRecipes.circuit(3);
            craft(bridge, "EIS", "CHC", "BBB", 'E', emitter, 'I', face, 'S', sensor, 'C', c, 'H', hull, 'B', "plateBrass");
            ValierRecipes.assembler(bridge, 15, ValierRecipes.HV, hull, face, emitter, ValierRecipes.ore(c, 1), ValierRecipes.ore("plateBrass", 2));
        }

        static void register(ItemStack loom, ItemStack vault, ItemStack glass, ItemStack envoy, ItemStack thread) {
            ItemStack hull = part("Hull_", 3), emitter = part("Emitter_", 3), sensor = part("Sensor_", 3), field = part("Field_Generator_", 3);
            String c = ValierRecipes.circuit(3);
            craft(loom, "EFE", "CHC", "BBB", 'E', emitter, 'F', field, 'C', c, 'H', hull, 'B', "plateBrass");
            craft(vault, "KSK", "CHC", "BBB", 'K', Blocks.chest, 'S', sensor, 'C', c, 'H', hull, 'B', "plateBrass");
            craft(glass, "GSG", "CHC", "BBB", 'G', "blockGlass", 'S', sensor, 'C', c, 'H', hull, 'B', "plateBrass");
            craft(envoy, "ETA", "CHC", "BBB", 'E', emitter, 'T', Blocks.crafting_table, 'A', part("Robot_Arm_", 3), 'C', c, 'H', hull, 'B', "plateBrass");
            craft(thread, "SES", "SCS", "B B", 'S', Items.string, 'E', Items.ender_eye, 'C', c, 'B', "plateBrass");
            ValierRecipes.assembler(envoy, 15, ValierRecipes.HV, hull, part("Robot_Arm_", 3), new ItemStack(Blocks.crafting_table), ValierRecipes.ore(c, 1), ValierRecipes.ore("plateBrass", 2));
            ValierRecipes.assembler(thread, 10, ValierRecipes.HV, new ItemStack(Items.ender_eye), new ItemStack(Items.string, 4), ValierRecipes.ore(c, 1));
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
