package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import cpw.mods.fml.common.Loader;

/** The farms: sticks in the world, or a seed bed inside. CropsNH's classes are only touched when it is there. */
final class FarmWork extends SoloWork {
    private final int width;
    private final boolean growth;

    FarmWork(int width, boolean growth) {
        this.width = width;
        this.growth = growth;
    }

    static boolean available() {
        return Loader.isModLoaded("cropsnh");
    }

    static ItemStack donor(int slot) {
        if (!available()) return null;
        try {
            return CropBed.donor(slot);
        } catch (LinkageError unavailable) {
            return null;
        }
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        if (mode == MixedGarden.MODE) return growth && available() && MachineProfile.gregTech() && GardenWork.accepts(s);
        if (mode == 2) return growth && GardenWork.accepts(s);
        return mode == 1 && available() && CropBed.accepts(s);
    }

    @Override
    boolean takes(Fluid f) {
        return available() && f != null && (f == FluidRegistry.WATER || CropBed.accepts(f));
    }

    @Override
    String note(TileSoloMachine m) {
        if (!available()) return "CropsNH unavailable";
        if (m.tier() < FarmKinds.minimum(m.kind())) return "Upgrade voltage core";
        if (m.mode == MixedGarden.MODE && growth)
            return m.tier() < 5 ? "Mixed garden needs IV" : "2+ plain crops | max 64 each | 9 products | water";
        if (m.mode == 2 && growth) return "Garden | keep one seed type and supply plain water";
        if (m.mode == 1) return "Analyzed seed, bed + support";
        return "Tending " + CropPlot.sticks(m) + " sticks" + (width == 0 ? ", " + CropPlot.reach(m.tier()) + " blocks each way" : " inside");
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        if (!available()) return null;
        if (m.tier() < FarmKinds.minimum(m.kind())) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        if (m.mode == MixedGarden.MODE) return growth && m instanceof TileGrandMachine
            ? MixedGarden.start((TileGrandMachine) m) : null;
        if (m.mode == 2) return growth && m instanceof TileGrandMachine && m.kind() == GrandKind.GREENHOUSE
            ? GardenWork.start((TileGrandMachine) m) : null;
        if (m.mode != 0 && m.mode != 1) return null;
        return m.mode == 1 && m instanceof TileGrandMachine ? CropBed.start((TileGrandMachine) m) : CropPlot.start(m, width, growth);
    }
}
