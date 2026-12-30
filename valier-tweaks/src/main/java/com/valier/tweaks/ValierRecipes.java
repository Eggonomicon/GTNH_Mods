package com.valier.tweaks;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.Loader;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;

/**
 * Every Valier crafting recipe also has a GregTech assembler recipe, which costs less: about half the metal and other
 * bulk, no tools, while GT parts (circuits, conveyors, pumps, emitters) stay one each, since they are what gates a tier.
 * The assembler recipes are only made with GregTech loaded. {@link #made} lists their outputs, for the self-test.
 */
public final class ValierRecipes {

    /** Recipe EU/t by tier, as GregTech's own recipes use. */
    public static final long STEAM = 16, LV = 30, MV = 120, HV = 480, EV = 1920, IV = 7680, LUV = 30720, ZPM = 122880,
        UV = 491520, UHV = 1_966_080, UEV = 7_864_320, UIV = 31_457_280, UMV = 125_829_120, UXV = 503_316_480;

    /** What the assembler recipes made so far make. */
    public static final List<ItemStack> made = new ArrayList<>();
    /** What could not be made, for want of an input; the self-test wants none. */
    public static final List<String> failed = new ArrayList<>();

    private ValierRecipes() {}

    /** An ore dictionary input: any item with that name, n of them. */
    public static Object[] ore(String name, int n) {
        return new Object[] { name, n };
    }

    /** "circuitBasic" and so on: GregTech's ore name for a circuit of tier 1 (LV) to 13 (UXV). */
    public static String circuit(int tier) {
        return Gt.circuit(tier);
    }

    /** An assembler recipe (inputs: item stacks or {@link #ore} arrays), when GregTech is loaded. */
    public static void assembler(ItemStack out, int seconds, long eut, Object... inputs) {
        if (out == null || !Loader.isModLoaded("gregtech")) return;
        try {
            Gt.assembler(out, seconds, eut, inputs);
            made.add(out.copy());
        } catch (Throwable e) {
            failed.add(out.getDisplayName());
            ValierTweaks.LOG.warn("Couldn't add the assembler recipe for " + out.getDisplayName(), e);
        }
    }

    /**
     * 2.4.5: the programmed circuit of a part made from only a few common inputs (a hull and one component and a
     * circuit; plates, a circuit and a pump), which are also part of bigger GregTech recipes. Without one, an assembler
     * holding a bigger recipe's inputs matched ours too: the EV Flask Upgrade inside Super Tank IV, the IV Grid Point
     * inside the Electrode Detector Hatch, the UV Grid Plug inside the Microwave Energy Transmitter (found by Valier
     * Magic's recipes.conflicts scan). Grid Plugs 21, Points 22, Cells 23, Satchel and Flask Upgrades 19; 0: none.
     */
    public static int circuitFor(ItemStack out) {
        if (out == null || out.getItem() == null) return 0;
        net.minecraft.item.Item i = out.getItem();
        if (i == net.minecraft.item.Item.getItemFromBlock(ModBlocks.gridPlug)) return 21;
        if (i == net.minecraft.item.Item.getItemFromBlock(ModBlocks.gridPoint)) return 22;
        if (i == net.minecraft.item.Item.getItemFromBlock(ModBlocks.gridCell)) return 23;
        if (i == ModBlocks.satchelUpgrade) return 19;
        if (i == net.minecraft.item.Item.getItemFromBlock(ModBlocks.machinePart)) return 18; // 2.18.0
        return 0;
    }

    /** GregTech's classes (only touched with GregTech loaded). */
    private static final class Gt {

        private static final Materials[] TIERS = { Materials.ULV, Materials.LV, Materials.MV, Materials.HV, Materials.EV,
            Materials.IV, Materials.LuV, Materials.ZPM, Materials.UV, Materials.UHV, Materials.UEV, Materials.UIV, Materials.UMV, Materials.UXV };

        static String circuit(int tier) {
            return OrePrefixes.circuit.get(TIERS[Math.max(0, Math.min(TIERS.length - 1, tier))])
                .toString();
        }

        static void assembler(ItemStack out, int seconds, long eut, Object... inputs) {
            int c = circuitFor(out);
            gregtech.api.util.GTRecipeBuilder b = GTValues.RA.stdBuilder()
                .itemInputs(inputs)
                .itemOutputs(out.copy());
            if (c > 0) b = b.circuit(c);
            b.duration(seconds * 20)
                .eut(eut)
                .addTo(RecipeMaps.assemblerRecipes);
        }
    }
}
