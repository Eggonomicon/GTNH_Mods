package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;

/** The interface and crafting CPU own all recipe selection and extraction. */
final class MolecularWork extends SoloWork {
    @Override
    boolean ticks() {
        return true;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return false;
    }

    @Override
    void tick(TileSoloMachine machine) {
        if (machine instanceof TileMolecular) ((TileMolecular) machine).step();
        else {
            machine.status = TileRecipeMachine.STOPPED;
            machine.level = 0;
            machine.used = 0;
        }
    }

    @Override
    String note(TileSoloMachine machine) {
        if (!(machine instanceof TileMolecular)) return "Replace controller to bind the ME port";
        return ((TileMolecular) machine).summary();
    }
}
