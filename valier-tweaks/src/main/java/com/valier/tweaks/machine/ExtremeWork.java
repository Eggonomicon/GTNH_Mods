package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import goodgenerator.api.recipe.ExtremeHeatExchangerRecipe;
import goodgenerator.api.recipe.GoodGeneratorRecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTRecipe;

/** Full, cooled and condensed in one transaction. Steam numbers come from GT's native heat duty. */
final class ExtremeWork extends SoloWork {
    private static final int UV = 8, CYCLE = 10; // GregTech's takes 20 for the same
    private static final String UNTIL = "HeatSettles", PAID = "HeatBoost", PART = "HeatPart";

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return false;
    }

    @Override
    boolean takes(Fluid f) {
        if (f == null) return false;
        FluidStack water = GTModHandler.getDistilledWater(1);
        return clean(water) && (f == water.getFluid() || fuel(f, water) != null);
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    String note(TileSoloMachine m) {
        return m.tier() < UV ? "UV core required" : "Hot feed + distilled water";
    }

    private static boolean clean(FluidStack f) {
        return f != null && f.tag == null && f.getFluid() != null;
    }

    private static ExtremeHeatExchangerRecipe fuel(Fluid hot, FluidStack water) {
        GTRecipe r = GoodGeneratorRecipeMaps.extremeHeatExchangerFuels.getBackend().findFuel(hot);
        if (!(r instanceof ExtremeHeatExchangerRecipe) || !r.mEnabled || r.mFakeRecipe || r.mHidden
            || r.mSpecialItems != null || r.mSpecialValue < 1 || r.mInputs.length != 0 || r.mOutputs.length != 0
            || r.mFluidInputs.length != 2 || r.mFluidOutputs.length != 3) return null;
        for (int i = 0; i < 2; ++i) if (!clean(r.mFluidInputs[i]) || r.mFluidInputs[i].amount <= 0
            || r.getFluidInputChance(i) != 10000) return null;
        for (int i = 0; i < 3; ++i) if (!clean(r.mFluidOutputs[i]) || r.getFluidOutputChance(i) != 10000) return null;
        if (hot == water.getFluid() || r.mFluidInputs[0].getFluid() != hot || !r.mFluidInputs[1].isFluidEqual(water)
            || r.mFluidInputs[0].amount != r.mFluidOutputs[2].amount) return null;
        return (ExtremeHeatExchangerRecipe) r;
    }

    private static int unit(String steam) {
        if ("steam".equals(steam)) return 4;
        if ("ic2superheatedsteam".equals(steam)) return 8;
        return "supercriticalsteam".equals(steam) ? 800 : 0;
    }

    /** Cold return and steam must fit simultaneously, including when only one slot is still free. */
    private static int destination(TileGrandMachine m, FluidStack f, int amount, int busy) {
        int free = -1;
        for (int i = 0; i < m.fluidOut.length; ++i) {
            if (i == busy) continue;
            FluidStack prev = m.fluidOut[i];
            if (prev == null) {
                if (free < 0) free = i;
            } else if (prev.isFluidEqual(f)) {
                return prev.amount >= 0 && prev.amount <= m.fluidCap() - amount ? i : -1;
            }
        }
        return free;
    }

    private static void insert(TileGrandMachine m, int index, FluidStack f, int amount) {
        if (m.fluidOut[index] == null) m.fluidOut[index] = new FluidStack(f.getFluid(), amount);
        else m.fluidOut[index].amount += amount;
    }

    private static void use(TileGrandMachine m, int index, int amount) {
        FluidStack f = m.fluidIn[index];
        f.amount -= amount;
        if (f.amount == 0) m.fluidIn[index] = null;
    }

    private static boolean process(TileGrandMachine m, int feed, int water, ExtremeHeatExchangerRecipe r) {
        int max = r.getMaxHotFluidConsume();
        int n = Math.min(max, m.fluidIn[feed].amount);
        int steps = Math.max(0, m.circuit - 1);
        int threshold = Math.max(1, r.mSpecialValue - 150 * steps);
        double efficiency = 1 - .015 * steps;
        boolean plasma = r.mFluidInputs[0].getUnlocalizedName().contains("plasma");
        long rating = (long) unit(r.getNormalSteam().getName()) * r.mFluidInputs[1].amount;
        if (rating <= 0 || rating > Integer.MAX_VALUE || r.getEUt() != rating) return false;
        // Very dense feeds can exceed a full onboard tank. Only split for physical capacity.
        // A dry or jammed machine never weakens the chosen recipe to fit its temporary vacancy.
        for (; n > 0; n /= 2) {
            FluidStack steam = r.mFluidOutputs[n >= threshold ? 1 : 0], cold = r.mFluidOutputs[2];
            String name = steam.getFluid().getName();
            if (steam.amount <= 0 || unit(name) == 0 && !"densesupercriticalsteam".equals(name)
                || steam.getFluid() == cold.getFluid()) return false;
            int eut = (int) (rating * efficiency * ((double) n / max));
            // Native rounding happens each tick, including the saturation of a double to Java int.
            int duty = "steam".equals(name) ? (int) (eut / .5) : eut;
            long waterPerTick = duty / 160;
            long steamPerTick = waterPerTick * 160 / (plasma ? 1000 : 1);
            long needed = 20 * waterPerTick, made = 20 * steamPerTick;
            if (made <= 0 || needed <= 0 || made > steam.amount * 1.001 + 20) return false; // the recipes were worked out in floats
            made = made * (110 + 10 * paid(m)) / 100; // it wastes less heat than GregTech's, and on magic still less
            if (needed > m.fluidCap() || made > m.fluidCap() || n > m.fluidCap()) continue;
            if (needed > m.fluidIn[water].amount) return false;
            int a = destination(m, cold, n, -1), b = destination(m, steam, (int) made, a);
            if (a < 0 || b < 0) {
                m.status = TileRecipeMachine.FULL;
                return false;
            }
            use(m, feed, n);
            use(m, water, (int) needed);
            insert(m, a, cold, n);
            insert(m, b, steam, (int) made);
            return true;
        }
        return false;
    }

    /** The overclock it can pay for now. */
    private static int paid(TileGrandMachine m) {
        int level = m.overclock;
        return level < 1 || level > 3 || !Double.isFinite(m.charge) || m.charge < m.drain(level) * CYCLE / (1 + level) ? 0 : level;
    }

    private static void settle(TileGrandMachine m, long now, int level) {
        // 10/3 and 10/4 ticks: what is left of one goes to the next
        double each = CYCLE / (1.0 + level) + Math.max(0, Math.min(1, m.own.getDouble(PART)));
        int span = (int) (each + 1e-9);
        m.own.setDouble(PART, level == 0 ? 0 : Math.max(0, each - span));
        if (level > 0) m.charge = Math.max(0, m.charge - m.drain(level) * CYCLE / (1 + level));
        m.own.setLong(UNTIL, now + span);
        m.own.setInteger(PAID, level);
        m.level = level;
        m.changed = true;
        m.status = TileRecipeMachine.RUNNING;
        m.saveSoon();
    }

    @Override
    void tick(TileSoloMachine base) {
        TileGrandMachine m = (TileGrandMachine) base;
        if (m.getWorldObj() == null || m.getWorldObj().isRemote || m.isInvalid()) return;
        m.used = m.level = 0;
        m.onMagic = false;
        if (m.tier() < UV) {
            m.status = TileSoloMachine.BETTER_CORE;
            return;
        }
        if (m.length <= 0 || !m.allowed() || m.circuit < 0 || m.circuit > 24) {
            m.status = TileRecipeMachine.STOPPED;
            return;
        }
        long now = m.getWorldObj().getTotalWorldTime();
        long left = m.own.getLong(UNTIL) - now;
        if (left > 0 && left <= CYCLE) {
            m.level = Math.min(3, Math.max(0, m.own.getInteger(PAID)));
            m.status = TileRecipeMachine.RUNNING;
            return;
        }
        if (!m.changed && m.clock % 20 != 0
            && (m.status == TileRecipeMachine.IDLE || m.status == TileRecipeMachine.FULL)) return;
        m.changed = false;
        m.status = TileRecipeMachine.IDLE;
        int water = -1;
        FluidStack distilled = null;
        for (int i = 0; i < m.fluidIn.length; i++) {
            FluidStack f = m.fluidIn[i];
            if (!clean(f) || f.amount < 20) continue;
            if (distilled == null) distilled = GTModHandler.getDistilledWater(1);
            if (!clean(distilled)) return;
            if (distilled.isFluidEqual(f)) {
                water = i;
                break;
            }
        }
        if (water < 0) return;
        for (int i = 0; i < m.fluidIn.length; i++) {
            FluidStack hot = m.fluidIn[i];
            if (i == water || !clean(hot) || hot.amount <= 0) continue;
            ExtremeHeatExchangerRecipe r = fuel(hot.getFluid(), distilled);
            int level = paid(m);
            if (r != null && process(m, i, water, r)) {
                settle(m, now, level);
                return;
            }
        }
    }
}
