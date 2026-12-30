package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import gregtech.api.util.GTModHandler;

/** Closed condenser. Transfer only whole 160 mB lots that can land in an output tank. */
final class Rainspire extends SoloWork {
    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack item) {
        return false;
    }

    @Override
    boolean takes(Fluid f) {
        return f != null && f == TileArcaneBoiler.steam();
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    String note(TileSoloMachine m) {
        return m.tier() < 3 ? "HV core required" : "160 steam to 1 distilled water";
    }

    @Override
    void tick(TileSoloMachine m) {
        m.used = m.level = 0;
        m.onMagic = false;
        if (m.tier() < 3) {
            m.status = TileSoloMachine.BETTER_CORE;
            return;
        }
        m.status = TileRecipeMachine.IDLE;
        final int ratio = TileArcaneBoiler.STEAM_PER_WATER;
        for (int i = 0; i < m.fluidIn.length; i++) {
            FluidStack in = m.fluidIn[i];
            if (in == null || !takes(in.getFluid()) || in.amount < ratio) continue;
            FluidStack out = GTModHandler.getDistilledWater(1);
            int room = out == null ? 0 : m.add(m.fluidOut, out, m.fluidCap(), false);
            if (room <= 0) {
                m.status = TileRecipeMachine.FULL;
                return;
            }
            int base = 8000 * m.tier() / ratio;
            int boost = PowerRules.boost(m.overclock, m.charge, m.drain(m.overclock));
            int count = Math.min(room, Math.min(in.amount / ratio, base * (1 + boost)));
            int filled = m.add(m.fluidOut, out, count, true);
            if (filled <= 0) {
                m.status = TileRecipeMachine.FULL;
                return;
            }
            in.amount -= ratio * filled;
            if (in.amount == 0) m.fluidIn[i] = null;
            if (filled > base) {
                m.level = boost;
                m.charge -= m.drain(boost);
            }
            m.changed = true;
            m.status = TileRecipeMachine.RUNNING;
            m.saveSoon();
            return;
        }
    }
}
