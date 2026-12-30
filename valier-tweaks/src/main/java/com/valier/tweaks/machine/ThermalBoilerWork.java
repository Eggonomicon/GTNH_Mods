package com.valier.tweaks.machine;

import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTRecipe;

/** Filtered steam recovery. Never roll products until all possible products have a destination. */
final class ThermalBoilerWork extends SoloWork {
    private static final int EV = 4, PERIOD = 20;
    private static final String NEXT = "BoilerDue", BOOST = "BoilerBoost";

    static boolean filter(ItemStack s) {
        return s != null && s.stackSize == 1 && s.getItem() != null && s.getItem() == ItemList.Component_LavaFilter.getItem()
            && s.getMaxDamage() > 0 && s.getItemDamage() >= 0 && s.getItemDamage() <= s.getMaxDamage();
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return filter(s);
    }

    private static boolean clean(FluidStack f) {
        return f != null && f.getFluid() != null && f.amount > 0 && f.tag == null;
    }

    private static boolean water(Fluid f) {
        if (f == null) return false;
        FluidStack a = Materials.Water.getFluid(1), b = GTModHandler.getDistilledWater(1);
        return clean(a) && a.getFluid() == f || clean(b) && b.getFluid() == f;
    }

    private static boolean steam(FluidStack stack) {
        String n = stack.getFluid().getName();
        return "steam".equals(n) || "ic2superheatedsteam".equals(n);
    }

    private static boolean legal(GTRecipe r) {
        if (r == null || r.mHidden || !r.mEnabled || r.mFakeRecipe || r.mSpecialItems != null
            || r.mEUt != 0 || r.mDuration != 20 || r.mInputs.length != 0 || r.mFluidInputs.length != 2
            || r.mFluidOutputs.length < 1 || r.mFluidOutputs.length > 2 || r.mOutputs.length > TileRecipeMachine.OUT) return false;
        for (int i = 0; i < 2; ++i)
            if (!clean(r.mFluidInputs[i]) || r.getFluidInputChance(i) != 10000) return false;
        if (water(r.mFluidInputs[0].getFluid()) || !water(r.mFluidInputs[1].getFluid())) return false;
        int steam = 0;
        for (int i = 0; i < r.mFluidOutputs.length; ++i) {
            FluidStack f = r.mFluidOutputs[i];
            if (!clean(f) || r.getFluidOutputChance(i) != 10000) return false;
            if (steam(f)) {
                if (++steam > 1 || (f.amount + 159L) / 160L != r.mFluidInputs[1].amount) return false;
            } else if (f.amount != r.mFluidInputs[0].amount) return false;
        }
        for (int i = 0; i < r.mOutputs.length; ++i) {
            ItemStack s = r.mOutputs[i];
            if (s == null || s.getItem() == null || s.stackSize <= 0 || s.stackSize > s.getMaxStackSize()
                || r.getOutputChance(i) < 0 || r.getOutputChance(i) > 10000) return false;
        }
        return steam == 1;
    }

    @Override
    boolean takes(Fluid f) {
        if (f == null) return false;
        if (water(f)) return true;
        for (GTRecipe r : RecipeMaps.thermalBoilerRecipes.getAllRecipes())
            if (legal(r) && r.mFluidInputs[0].getFluid() == f) return true;
        return false;
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    String[] pages() {
        return new String[] { RecipeMaps.thermalBoilerRecipes.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine m) {
        if (m.tier() < EV) return "EV core required";
        return equipped(m) < 0 ? "Unfiltered: obsidian only" : "Lava filter fitted";
    }

    private static int equipped(TileSoloMachine m) {
        for (int i = 0; i < TileRecipeMachine.IN; ++i) if (filter(m.slots[i])) return i;
        return -1;
    }

    private static int find(TileGrandMachine m, FluidStack want, int amount) {
        for (int i = 0; i < m.fluidIn.length; ++i) {
            FluidStack f = m.fluidIn[i];
            if (clean(f) && f.amount >= amount && (want == null ? water(f.getFluid()) : want.isFluidEqual(f))) return i;
        }
        return -1;
    }

    private static int outlet(TileGrandMachine m, FluidStack f, int amount, int reserved) {
        int empty = -1;
        for (int i = 0; i < m.fluidOut.length; ++i) {
            if (i == reserved) continue;
            FluidStack t = m.fluidOut[i];
            if (t == null) {
                if (empty < 0) empty = i;
            } else if (t.isFluidEqual(f)) return t.amount >= 0 && t.amount <= m.fluidCap() - amount ? i : -1;
        }
        return empty;
    }

    /** Reserve distinct slots. Native recipes contain at most seven different products. */
    private static int slot(TileGrandMachine m, int reserved, ItemStack item, int most) {
        int empty = -1;
        for (int n = 0; n < TileRecipeMachine.OUT; n++) {
            if ((reserved & (1 << n)) != 0) continue;
            int i = TileRecipeMachine.IN + n;
            ItemStack prev = m.slots[i];
            if (prev == null) {
                if (empty < 0) empty = i;
            } else if (TileMachine.same(prev, item) && prev.stackSize > 0
                && prev.stackSize <= Math.min(64, item.getMaxStackSize()) - most) return i;
        }
        return empty;
    }

    private static void take(TileGrandMachine m, int i, int amount) {
        FluidStack f = m.fluidIn[i];
        f.amount -= amount;
        if (f.amount == 0) m.fluidIn[i] = null;
    }

    /** Four loads at once with an EV core, four more with each better one; GregTech's does one. */
    static int most(int tier) {
        return 4 * Math.max(1, tier - 3);
    }

    private static boolean batch(TileGrandMachine m, GTRecipe r, int hot, int level) {
        int n = Math.min(most(m.tier()), m.fluidIn[hot].amount / r.mFluidInputs[0].amount);
        for (; n > 1; n /= 2) if (batch(m, r, hot, level, n)) return true;
        return batch(m, r, hot, level, 1);
    }

    private static boolean batch(TileGrandMachine m, GTRecipe r, int hot, int level, int n) {
        FluidStack[] product = r.mFluidOutputs;
        int first = -1, second = -1, a = 0, b = 0, required = 0;
        for (int i = 0; i < product.length; ++i) {
            FluidStack f = product[i];
            long amount = (long) f.amount * n * (steam(f) ? level + 1 : 1);
            if (steam(f)) {
                required = (int) ((amount + 159) / 160);
                amount = amount * 11 / 10; // it wastes less heat
            }
            if (amount <= 0 || amount > m.fluidCap()) return false;
            int index = outlet(m, f, (int) amount, first);
            if (index < 0) {
                m.status = TileRecipeMachine.FULL;
                return false;
            }
            if (i == 0) {
                first = index;
                a = (int) amount;
            } else {
                second = index;
                b = (int) amount;
            }
        }
        int water = find(m, null, required);
        if (water < 0 || water == hot) return false;
        int tool = equipped(m), reserved = 0;
        int[] destinations = new int[r.mOutputs.length];
        for (int i = 0; i < r.mOutputs.length; ++i) {
            ItemStack item = r.mOutputs[i];
            if (tool < 0 && item.getItem() != Item.getItemFromBlock(Blocks.obsidian)) continue;
            int dst = slot(m, reserved, item, item.stackSize * n);
            if (dst < 0) {
                m.status = TileRecipeMachine.FULL;
                return false;
            }
            destinations[i] = dst;
            reserved |= 1 << (dst - TileRecipeMachine.IN);
        }
        take(m, hot, r.mFluidInputs[0].amount * n);
        take(m, water, required);
        for (int i = 0; i < product.length; ++i) {
            int dst = i == 0 ? first : second, amount = i == 0 ? a : b;
            if (m.fluidOut[dst] == null) m.fluidOut[dst] = new FluidStack(product[i].getFluid(), amount);
            else m.fluidOut[dst].amount += amount;
        }
        for (int i = 0; i < destinations.length; ++i) {
            int dst = destinations[i];
            int got = 0;
            if (dst != 0) for (int q = 0; q < n; q++) if (m.getWorldObj().rand.nextInt(10000) < r.getOutputChance(i)) got += r.mOutputs[i].stackSize;
            if (got == 0) continue;
            if (m.slots[dst] == null) {
                m.slots[dst] = r.mOutputs[i].copy();
                m.slots[dst].stackSize = got;
            } else m.slots[dst].stackSize += got;
        }
        if (tool >= 0 && destinations.length > 0 && m.getWorldObj().rand.nextInt(30) == 0
            && m.slots[tool].attemptDamageItem(1, m.getWorldObj().rand)) m.slots[tool] = null;
        return true;
    }

    @Override
    void tick(TileSoloMachine base) {
        TileGrandMachine m = (TileGrandMachine) base;
        if (m.isInvalid() || m.getWorldObj() == null || m.getWorldObj().isRemote) return;
        m.level = 0;
        m.used = 0;
        m.onMagic = false;
        if (m.tier() < EV || m.length <= 0 || !m.allowed()) {
            m.status = m.tier() < EV ? TileSoloMachine.BETTER_CORE : TileRecipeMachine.STOPPED;
            return;
        }
        long now = m.getWorldObj().getTotalWorldTime(), left = m.own.getLong(NEXT) - now;
        if (left > 0 && left <= PERIOD) {
            m.level = Math.min(3, Math.max(0, m.own.getInteger(BOOST)));
            m.status = TileRecipeMachine.RUNNING;
            return;
        }
        if (!m.changed && m.clock % 20 != 0 && (m.status == TileRecipeMachine.IDLE || m.status == TileRecipeMachine.FULL)) return;
        m.changed = false;
        m.status = TileRecipeMachine.IDLE;
        int fluids = 0;
        for (FluidStack f : m.fluidIn) if (clean(f)) ++fluids;
        if (fluids < 2) return;
        int level = m.overclock;
        if (level < 1 || level > 3 || !Double.isFinite(m.charge) || m.charge < m.drain(level) * PERIOD) level = 0;
        for (GTRecipe r : RecipeMaps.thermalBoilerRecipes.getAllRecipes()) {
            if (!legal(r)) continue;
            int hot = find(m, r.mFluidInputs[0], r.mFluidInputs[0].amount);
            if (hot < 0 || !batch(m, r, hot, level)) continue;
            m.own.setLong(NEXT, now + PERIOD);
            m.own.setInteger(BOOST, level);
            if (level > 0) m.charge -= m.drain(level) * PERIOD;
            m.status = TileRecipeMachine.RUNNING;
            m.level = level;
            m.changed = true;
            m.saveSoon();
            return;
        }
    }
}
