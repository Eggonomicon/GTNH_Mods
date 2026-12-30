package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;

import gregtech.api.GregTechAPI;
import gregtech.api.util.GTUtility;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.common.tileentities.automation.MTETesseractGenerator;
import gtPlusPlus.xmod.gregtech.common.tileentities.automation.MTETesseractTerminal;

/** GregTech's Tesseract Generator and Terminal as a Fold Anchor and Fold Mirrors: see {@link TileFold}. */
final class TesseractWork extends SoloWork {

    static boolean handles(MachineKind k) {
        return k == SoloKind.TESSERACT_GENERATOR || k == SoloKind.TESSERACT_TERMINAL;
    }

    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            return GregTechAPI.METATILEENTITIES.length > 834 && GregTechAPI.METATILEENTITIES[833] instanceof MTETesseractGenerator
                && GregTechAPI.METATILEENTITIES[834] instanceof MTETesseractTerminal && GregtechItemList.GT4_Tesseract_Generator.hasBeenSet() && GregtechItemList.GT4_Tesseract_Terminal.hasBeenSet();
        } catch (RuntimeException | LinkageError none) {
            return false;
        }
    }

    static ItemStack donor(SoloKind k) {
        return !available() ? null : (k == SoloKind.TESSERACT_GENERATOR ? GregtechItemList.GT4_Tesseract_Generator : GregtechItemList.GT4_Tesseract_Terminal).get(1);
    }

    /** What GregTech's takes a tick for each terminal. */
    static int theirs(boolean cross) {
        return cross ? MTETesseractGenerator.TESSERACT_ENERGY_COST_DIMENSIONAL : MTETesseractGenerator.TESSERACT_ENERGY_COST;
    }

    /** May goods go from one dimension to another? */
    static boolean crosses(int from, int to) {
        return MTETesseractTerminal.sInterDimensionalTesseractAllowed && GTUtility.isRealDimension(from) && GTUtility.isRealDimension(to);
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return false;
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    String note(TileSoloMachine m) {
        return ((TileFold) m).note;
    }

    @Override
    void tick(TileSoloMachine m) {
        ((TileFold) m).fold();
    }
}
