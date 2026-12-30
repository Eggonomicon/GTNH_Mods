package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.ItemList;
import gregtech.api.registries.LHECoolantRegistry;
import gregtech.common.blocks.ItemMachines;
import gtPlusPlus.core.material.MaterialsAlloy;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.processing.advanced.MTEAdvHeatExchanger;

/** Automatic XL cycle. A pending cycle contains paid time only. The tile owns all fluids throughout. */
final class CascadeWork extends SoloWork {
    private static final int[] STOCK = { 64, 26, 45, 16 };
    static final int CAP = 32_768_000, TICKS = 10;
    private static final String HEAT = "CascadeHeat75", CREDIT = "CascadeCredit75", TIME = "CascadeTime75";
    private static final String KEY = "CascadeFluid75", SET = "CascadeCircuit75", SIZE = "CascadeLoad75";
    private static final ItemStack[] parts = new ItemStack[STOCK.length];
    private static boolean plain(ItemStack s) {
        return s != null && s.getItem() != null && !s.hasTagCompound() && s.stackSize > 0
            && s.stackSize <= Math.min(64, s.getMaxStackSize());
    }

    static ItemStack donor() {
        if (!MachineProfile.gregTech()) return null;
        try {
            GregtechItemList d = GregtechItemList.XL_HeatExchanger;
            ItemStack s = d.hasBeenSet() ? d.get(1L) : null;
            return plain(s) && s.stackSize == 1 && s.getItemDamage() == 31079
                && ItemMachines.getMetaTileEntity(s) instanceof MTEAdvHeatExchanger ? s : null;
        } catch (RuntimeException | LinkageError absent) {
            return null;
        }
    }

    private static ItemStack need(int i) {
        if (!MachineProfile.gregTech() || i < 0 || i >= STOCK.length) return null;
        if (parts[i] != null) return parts[i];
        try {
            ItemStack s;
            int n = STOCK[i];
            if (i < 2) {
                GregtechItemList xl = GregtechItemList.Casing_XL_HeatExchanger;
                s = xl.hasBeenSet() ? xl.get(n) : null;
            } else if (i == 2) {
                ItemList pipe = ItemList.Casing_Pipe_TungstenSteel;
                s = pipe.hasBeenSet() ? pipe.get(n) : null;
            } else s = MaterialsAlloy.TALONITE.getFrameBox(n);
            if (!plain(s) || s.stackSize != n) return null;
            return parts[i] = s.copy();
        } catch (RuntimeException | LinkageError absent) {
            return null;
        }
    }

    static ItemStack stock(int i) {
        ItemStack s = need(i);
        return s == null ? null : s.copy();
    }

    static boolean slot(int i, ItemStack s) {
        ItemStack expected = need(i);
        return expected != null && plain(s) && s.getItem() == expected.getItem()
            && s.getItemDamage() == expected.getItemDamage();
    }

    static boolean available() {
        if (donor() == null) return false;
        try {
            if (!ItemList.Hatch_Input_LuV.hasBeenSet() || !ItemList.Hatch_Output_LuV.hasBeenSet()
                || !ItemList.Hatch_Maintenance.hasBeenSet()) return false;
            for (int i = 0; i < STOCK.length; ++i) if (need(i) == null) return false;
            return true;
        } catch (RuntimeException | LinkageError absent) {
            return false;
        }
    }

    private static boolean stocked(TileGrandMachine m) {
        for (int i = 0; i < STOCK.length; i++)
            if (!slot(i, m.slots[i]) || m.slots[i].stackSize < STOCK[i]) return false;
        return true;
    }

    private static Fluid water() { return FluidRegistry.getFluid("ic2distilledwater"); }
    private static Fluid steam(boolean superheated) {
        return FluidRegistry.getFluid(superheated ? "ic2superheatedsteam" : "steam");
    }

    private static LHECoolantRegistry.LHECoolantInfo coolant(Fluid hot) {
        if (hot == null || hot == water() || hot == steam(false) || hot == steam(true)) return null;
        LHECoolantRegistry.LHECoolantInfo row = LHECoolantRegistry.getCoolant(hot);
        if (row == null || row.getHotFluid() != hot || !(row.steamMultiplier > 0)
            || !(row.superheatedThreshold > 0)) return null;
        Fluid cold = row.getColdFluid();
        return cold == null || hot == cold || cold == water() || cold == steam(false) || cold == steam(true)
            ? null : row;
    }

    static boolean intake(TileGrandMachine m, FluidStack f) {
        if (f == null || f.tag != null || f.amount <= 0 || f.getFluid() == null) return false;
        if (f.getFluid() == water()) return true;
        if (coolant(f.getFluid()) == null) return false;
        for (FluidStack old : m.fluidIn)
            if (old != null && old.getFluid() != water() && old.getFluid() != f.getFluid()) return false;
        return true;
    }

    @Override boolean takes(ItemStack[] make, int mode, ItemStack s) { return false; }
    @Override boolean takes(Fluid f) { return f != null && (f == water() || coolant(f) != null); }
    @Override boolean ticks() { return true; }

    private static final class Cycle {
        FluidStack hot, distilled;
        Fluid cold, vapour;
        int n, water, steam, credit, heat, ticks, set;
        boolean superheated;

        boolean fits(TileGrandMachine m) {
            FluidStack[] results = { new FluidStack(cold, n), new FluidStack(vapour, Math.max(1, steam)) };
            return m.fits(null, results, 1);
        }
    }

    static int threshold(LHECoolantRegistry.LHECoolantInfo row, int setting) {
        return (int) ((128000 - 4800 * Math.max(0, setting - 1)) * row.superheatedThreshold);
    }

    private static int heat(TileGrandMachine m) {
        int h = m.own.getInteger(HEAT);
        return h < 0 || h > 10000 || h % 40 != 0 ? 0 : h;
    }

    private static void clear(NBTTagCompound t) {
        t.removeTag(TIME);
        t.removeTag(KEY);
        t.removeTag(SET);
        t.removeTag(SIZE);
    }

    // Native idle efficiency falls by 1000 / tick. Paid time never becomes a second material buffer.
    static void cool(TileGrandMachine m) {
        int h = heat(m);
        if (h > 0) {
            m.own.setInteger(HEAT, Math.max(0, h - 1000));
            m.saveSoon();
        }
    }

    private static Cycle plan(TileGrandMachine m) {
        if (m.tier() < 6) { m.status = TileSoloMachine.BETTER_CORE; return null; }
        int setting = m.circuit;
        if (setting < 0 || setting > 24 || m.mode != 0 || m.holding) return null;
        Fluid distilled = water();
        if (distilled == null) return null;
        FluidStack hot = null, tank = null;
        for (FluidStack f : m.fluidIn) if (f != null) {
            if (f.tag != null || f.getFluid() == null || f.amount <= 0 || f.amount > CAP) return null;
            if (f.getFluid() == distilled) {
                if (tank != null) return null;
                tank = f;
            } else {
                if (hot != null) return null;
                hot = f;
            }
        }
        if (hot == null) { m.status = TileRecipeMachine.IDLE; return null; }
        if (tank == null) { m.status = TileSoloMachine.NO_WATER; return null; }
        LHECoolantRegistry.LHECoolantInfo row = coolant(hot.getFluid());
        if (row == null) return null;
        int cutoff = threshold(row, setting);
        if (cutoff <= 0 || cutoff > CAP / 2) return null;
        Cycle p = new Cycle();
        p.hot = hot;
        p.distilled = tank;
        p.n = Math.min(hot.amount, 2 * cutoff);
        p.heat = heat(m);
        p.set = setting;
        // Time is independent of the feed. Recompute both fluid costs and products at the current dial.
        NBTTagCompound t = m.own;
        int done = t.getInteger(TIME);
        if (t.hasKey(KEY) && done > 0 && done < 19) done = (done * TICKS + 18) / 19;
        p.ticks = done > 0 && done < TICKS ? done : 0;
        p.superheated = p.n >= cutoff;
        p.cold = row.getColdFluid();
        p.vapour = steam(p.superheated);
        if (p.vapour == null) return null;
        // The donor rounds down once at the scaled rate, then per tick and again for superheat.
        float multiplier = (float) (20f * row.steamMultiplier);
        float eta = 1f - .015f * Math.max(0, setting - 1);
        long rate = (long) (p.n * multiplier * eta);
        if (rate <= 0 || rate > Integer.MAX_VALUE / 2) return null;
        long each = rate * 2 * p.heat / 10000;
        long amount = 20 * (p.superheated ? each / 2 : each) * 11 / 10; // a tenth more than GregTech's, from as much more water
        if (amount > CAP) { m.status = TileRecipeMachine.FULL; return null; }
        p.steam = (int) amount;
        int credit = t.getInteger(CREDIT);
        if (credit < 0 || credit >= 160) credit = 0;
        p.water = (p.steam + 159 - credit) / 160;
        p.credit = credit + p.water * 160 - p.steam;
        if (p.water > tank.amount) { m.status = TileSoloMachine.NO_WATER; return null; }
        if (!p.fits(m)) { m.status = TileRecipeMachine.FULL; return null; }
        return p;
    }
    private static final class Watch {
        int last, core, checked;
        boolean seen, inspected, ready;
        boolean hardware(TileGrandMachine m, boolean finalTick) {
            if (!inspected || finalTick && m.clock != checked || m.clock - checked >= 20 || m.clock < checked || !ready && m.changed) {
                inspected = true;
                checked = m.clock;
                ready = stocked(m);
            }
            return ready;
        }
    }

    private static boolean enabled(TileGrandMachine m) {
        if (m.redstone == 0) return true;
        World w = m.getWorldObj();
        int x = m.xCoord, y = m.yCoord, z = m.zCoord;
        return m.redstone >= 1 && m.redstone <= 2 && w.blockExists(x-2,y,z-2) && w.blockExists(x-2,y,z+2)
            && w.blockExists(x+2,y,z-2) && w.blockExists(x+2,y,z+2) && m.allowed();
    }

    private static boolean contains(TileGrandMachine m, FluidStack f) {
        for (FluidStack in : m.fluidIn) if (in == f) return f.tag == null;
        return false;
    }

    @Override void tick(TileSoloMachine tile) {
        TileGrandMachine m = (TileGrandMachine) tile;
        Watch w = m.live instanceof Watch ? (Watch) m.live : new Watch();
        if (w.seen && w.last == m.clock) return;
        m.live = w;
        w.seen = true;
        w.last = m.clock;
        int previous = m.status;
        m.status = TileRecipeMachine.STOPPED;
        m.level = 0;
        m.onMagic = false;
        m.used = 0;
        World world = m.getWorldObj();
        if (world == null || world.isRemote || m.isInvalid() || m.unloaded || m.length != 5 || m.job != null
            || !MachineProfile.gregTech() || !enabled(m)) {
            if (world != null && !world.isRemote && !m.isInvalid() && !m.unloaded) cool(m);
            return;
        }
        if (m.clock % 5 == 0) m.giveOut();
        if (!m.changed && previous != TileRecipeMachine.RUNNING && previous != TileRecipeMachine.STOPPED
            && w.core == m.tier() && (previous == TileRecipeMachine.IDLE || m.clock % 20 != 0)) {
            m.status = previous;
            cool(m);
            return;
        }
        w.core = m.tier();
        if (!w.hardware(m, false)) {
            m.changed = false;
            m.status = TileSoloMachine.LACKS;
            cool(m);
            return;
        }
        m.changed = false;
        Cycle p = plan(m);
        if (p == null) {
            cool(m);
            return;
        }
        int level = m.overclock;
        if (level < 0 || level >= TileRecipeMachine.MULT.length) return;
        while (level > 0 && TileRecipeMachine.MULT[level] > TICKS - p.ticks) --level;
        double price = m.drain(level);
        if (level != 0 && (!(price > 0) || !Double.isFinite(price)
            || !Double.isFinite(m.charge) || m.charge < price)) level = 0;
        int done = p.ticks + TileRecipeMachine.MULT[level];
        boolean committing = done == TICKS;
        if (committing && !w.hardware(m, true)) {
            m.status = TileSoloMachine.LACKS;
            cool(m);
            return;
        }
        if (level != 0) {
            double before = m.charge;
            if (!m.pay(0d, price) || m.charge != before - price
                || committing && (!contains(m, p.hot) || !contains(m, p.distilled)
                    || m.circuit != p.set || p.hot.amount < p.n || p.distilled.amount < p.water || !p.fits(m))) {
                m.charge = before;
                m.onMagic = false;
                m.used = 0;
                return;
            }
        }
        m.status = TileRecipeMachine.RUNNING;
        m.level = level;
        m.onMagic = level != 0;
        NBTTagCompound t = m.own;
        if (!committing) {
            if (t.hasKey(KEY)) clear(t);
            t.setInteger(TIME, done);
        } else {
            // This server thread owns the tanks. No inventory or external fluid callback during commit.
            m.add(m.fluidOut, new FluidStack(p.cold, p.n), p.n, true);
            if (p.steam > 0) m.add(m.fluidOut, new FluidStack(p.vapour, p.steam), p.steam, true);
            p.distilled.amount -= p.water;
            p.hot.amount -= p.n;
            tidy(m);
            t.setInteger(CREDIT, p.credit);
            t.setInteger(HEAT, Math.min(10000, p.heat + 80));
            clear(t);
            m.finished += p.n;
        }
        m.saveSoon();
    }

    @Override String note(TileSoloMachine tile) {
        if (!(tile instanceof TileGrandMachine)) return null;
        TileGrandMachine m = (TileGrandMachine) tile;
        if (m.tier() < 6) return "Fit a LuV or stronger core";
        if (m.status == TileSoloMachine.LACKS) return "Stock 64 + 26 XL casing, 45 pipe, 16 Talonite";
        return "Heat " + heat(m) / 100 + "%  /  Pulse " + m.own.getInteger(TIME) + " of " + TICKS;
    }
}
