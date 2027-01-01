package com.valier.tweaks.machine;

import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.grid.GridEnergy;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import kekztech.common.Blocks;
import kekztech.common.TileEntities;

/** Aether Oxide Cell. One prepaid physical batch, then ten slices of work.
 * A paid overclock amplifies accepted EU only. Neither gases nor steam multiply. */
final class OxideWork extends SoloWork {
    private static final int HOT = 10000, STEPS = 10;
    private static final String HEAT = "OxHeat", GRADE = "OxGrade", STEP = "OxStep",
        FEED = "OxGas", VALUE = "OxValue", DEBIT = "OxDebit", AT = "OxTick";

    static ItemStack donor() {
        return MachineProfile.gregTech() && TileEntities.sofc1 != null ? TileEntities.sofc1.getStackForm(1) : null;
    }

    private static boolean hardware(ItemStack s) {
        return s != null && s.getItem() != null && s.stackSize == 1 && !s.hasTagCompound();
    }

    private static boolean plain(Fluid f) {
        return f != null && f.getName() != null && FluidRegistry.getFluid(f.getName()) == f;
    }

    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            return TileEntities.sofc1 != null && hardware(donor()) && Blocks.yszUnit != null
                && hardware(new ItemStack(Blocks.yszUnit, 1)) && ItemList.Hatch_Maintenance.hasBeenSet()
                && hardware(ItemList.Hatch_Maintenance.get(1L)) && Materials.Oxygen.getGas(1L) != null
                && Materials.Steam.getGas(1L) != null && plain(Materials.Oxygen.getGas(1L).getFluid())
                && plain(Materials.Steam.getGas(1L).getFluid())
                && Materials.Steam.getGas(1L).getFluid() != Materials.Oxygen.getGas(1L).getFluid();
        } catch (RuntimeException | LinkageError absent) {
            return false;
        }
    }

    private static boolean advanced() {
        try {
            return TileEntities.sofc2 != null && hardware(TileEntities.sofc2.getStackForm(1))
                && !TileEntities.sofc2.getStackForm(1).isItemEqual(donor())
                && Blocks.gdcUnit != null && Blocks.gdcUnit != Blocks.yszUnit
                && hardware(new ItemStack(Blocks.gdcUnit, 1)) && plain(FluidRegistry.getFluid("ic2superheatedsteam"));
        } catch (RuntimeException | LinkageError absent) {
            return false;
        }
    }

    static boolean slot(int i, ItemStack s) {
        if (!MachineProfile.gregTech() || !hardware(s) || i < 0 || i > 4) return false;
        SoloWork w = GrandWork.of(GrandKind.OXIDE);
        return w instanceof OxideWork && ((OxideWork)w).part(i, s);
    }

    private final ItemStack service, ysz, gdc, upgrade;
    private final Fluid oxygen;
    private final FluidStack steam, superheated;
    private final Map<Fluid, GTRecipe> fuels = new IdentityHashMap<>();
    private volatile boolean indexed;

    OxideWork() {
        service = ItemList.Hatch_Maintenance.get(1L);
        ysz = new ItemStack(Blocks.yszUnit, 1);
        oxygen = Materials.Oxygen.getGas(1L).getFluid();
        steam = Materials.Steam.getGas(20000L);
        if (advanced()) {
            gdc = new ItemStack(Blocks.gdcUnit, 1);
            upgrade = TileEntities.sofc2.getStackForm(1);
            superheated = FluidRegistry.getFluidStack("ic2superheatedsteam", 96000);
            if (superheated.getFluid() == oxygen || superheated.getFluid() == steam.getFluid())
                throw new IllegalStateException("Aliased SOFC fluids");
        } else {
            gdc = upgrade = null;
            superheated = null;
        }
    }

    private boolean part(int i, ItemStack s) {
        if (i == 0) return service.isItemEqual(s);
        if (i == 4) return upgrade != null && upgrade.isItemEqual(s);
        return ysz.isItemEqual(s) || gdc != null && gdc.isItemEqual(s);
    }

    private int grade(TileGrandMachine m) {
        boolean high = m.slots[4] != null;
        if (!hardware(m.slots[0]) || !service.isItemEqual(m.slots[0])) return 0;
        if (high && (upgrade == null || !hardware(m.slots[4]) || !upgrade.isItemEqual(m.slots[4]))) return 0;
        for (int i = 1; i <= 3; i++) {
            if (!hardware(m.slots[i]) || !(high ? gdc : ysz).isItemEqual(m.slots[i])) return 0;
            for (int j = 1; j < i; j++) if (m.slots[i] == m.slots[j]) return 0;
        }
        for (int i = 5; i < TileRecipeMachine.IN; i++) if (m.slots[i] != null) return 0;
        return high ? 2 : 1;
    }

    @Override boolean ticks() { return true; }
    @Override boolean takes(ItemStack[] make, int mode, ItemStack s) { return false; }
    @Override boolean takes(Fluid f) {
        if (f == oxygen) return true;
        int v = value(f);
        return cost(1, v) > 0 || (upgrade != null && cost(2, v) > 0);
    }
    @Override String[] pages() { return new String[] { RecipeMaps.gasTurbineFuels.unlocalizedName }; }

    private boolean fuelFluid(Fluid f) {
        return plain(f) && f != oxygen && f != steam.getFluid() && f != FluidRegistry.WATER
            && (superheated == null || f != superheated.getFluid());
    }

    /** Both .277 controllers inspect representative filled items, not every fuel alias.
     * Registration can be late. Never cache an empty pre-load map. */
    private synchronized void index() {
        if (indexed || !MachineProfile.loaded()) return;
        for (GTRecipe r : RecipeMaps.gasTurbineFuels.getAllRecipes()) {
            if (r == null || !r.mEnabled || r.mFakeRecipe || r.mSpecialValue <= 0) continue;
            ItemStack icon = r.getRepresentativeInput(0);
            if (icon == null || icon.getItem() == null) continue;
            FluidStack gas = GTUtility.getFluidForFilledItem(icon, true);
            if (gas != null && gas.amount > 0 && gas.tag == null && fuelFluid(gas.getFluid()))
                fuels.putIfAbsent(gas.getFluid(), r);
        }
        indexed = true;
    }

    private int value(Fluid f) {
        if (!fuelFluid(f)) return 0;
        if (!indexed) index();
        if (!indexed) return 0;
        GTRecipe r = fuels.get(f);
        return r != null && r.mEnabled && !r.mFakeRecipe && r.mSpecialValue > 0 ? r.mSpecialValue : 0;
    }

    /** Same integer or floating-point division as .277. A zero-cost result is never executable. */
    static int cost(int grade, int value) {
        if (value <= 0) return 0;
        if (grade == 1) return 40960 / value;
        return grade == 2 ? (int)(491520.0f / (value * Math.max(1.0f, value / 1000.0f))) : 0;
    }

    private static void spend(FluidStack[] tank, int at, int n) {
        if ((tank[at].amount -= n) == 0) tank[at] = null;
    }

    /** Check both reagents before the first write. The host normally holds one tank per fluid. */
    private boolean buy(TileGrandMachine m, int grade, int heat) {
        int gas = -1, air = -1, price = 0, unit = 0, need = grade == 1 ? 100 : 2000;
        FluidStack[] in = m.fluidIn;
        for (int i = 0; i < in.length; i++) {
            FluidStack f = in[i];
            if (f == null) continue;
            if (f.amount < 1 || f.amount > m.fluidCap() || f.tag != null || !plain(f.getFluid())) return false;
            for (int j = 0; j < i; j++) if (in[j] == f) return false;
            if (f.getFluid() == oxygen) {
                if (f.amount >= need) air = i;
            } else if (gas < 0) {
                int v = value(f.getFluid()), n = cost(grade, v);
                if (n > 0 && f.amount >= n) {
                    gas = i;
                    price = n;
                    unit = v;
                }
            }
        }
        if (gas < 0 || air < 0) return false;
        NBTTagCompound a = m.own;
        a.setString(FEED, in[gas].getFluid().getName());
        a.setInteger(DEBIT, price);
        a.setInteger(VALUE, unit);
        a.setInteger(GRADE, grade);
        a.setInteger(HEAT, heat);
        spend(in, gas, price);
        spend(in, air, need);
        return true;
    }

    private boolean ticket(NBTTagCompound a, int g) {
        int v = a.getInteger(VALUE);
        return v > 0 && v == value(FluidRegistry.getFluid(a.getString(FEED)))
            && a.getInteger(DEBIT) > 0 && a.getInteger(DEBIT) == cost(g, v);
    }

    private static final class Session {
        boolean busy, sleep;
        int retry;
    }

    private static void clear(TileSoloMachine m, int status) {
        if (m.ledger != null) m.ledger.sent = 0;
        m.used = 0;
        m.level = 0;
        m.onMagic = false;
        m.status = status;
    }

    @Override void stopped(TileSoloMachine m) {
        clear(m, TileRecipeMachine.STOPPED);
    }

    @Override String note(TileSoloMachine tile) {
        if (!(tile instanceof TileGrandMachine)) return null;
        TileGrandMachine m = (TileGrandMachine)tile;
        int g = grade(m);
        if (g == 0) return "Hatch, then 3 YSZ or 3 GDC + Mk II";
        if (m.tier() < g + 3) return g == 1 ? "Needs an EV core" : "Needs an IV core";
        if (m.status == TileRecipeMachine.FULL) return m.eu >= m.volts() ? "Check front EU sink" : "Drain steam";
        if (m.status == TileSoloMachine.LACKS) return "Check gas, O2 and saved fuel";
        return (g == 1 ? "I " : "II ") + (m.own.getInteger(HEAT) / 100) + "% heat, tick "
            + m.own.getInteger(STEP) + "/10";
    }

    @Override void tick(TileSoloMachine tile) {
        if (!(tile instanceof TileGrandMachine)) return;
        TileGrandMachine m = (TileGrandMachine)tile;
        World w = m.getWorldObj();
        if (w == null || w.isRemote || m.isInvalid() || m.unloaded) return;
        Session s = m.live instanceof Session ? (Session)m.live : null;
        if (s != null && s.busy) return;
        if (m.kind() != GrandKind.OXIDE || !MachineProfile.gregTech() || !MachineProfile.loaded() || m.length != 5
            || m.facing < 2 || m.facing > 5 || m.mode != 0 || m.job != null || !m.allowed()) {
            stopped(m);
            return;
        }
        if (s == null) m.live = s = new Session();
        if (!m.changed && m.status != TileRecipeMachine.STOPPED) {
            if (s.sleep) return;
            if (s.retry > 0 && --s.retry > 0) return;
        }
        long now = w.getTotalWorldTime();
        NBTTagCompound a = m.own;
        if (a.hasKey(AT, 4) && a.getLong(AT) == now) return;
        s.busy = true;
        try {
            clear(m, TileRecipeMachine.IDLE);
            s.sleep = false;
            s.retry = 0;
            m.changed = false;
            int g = grade(m);
            if (g == 0 || m.tier() < g + 3) {
                m.status = g == 0 ? TileSoloMachine.LACKS : TileSoloMachine.BETTER_CORE;
                s.sleep = true;
                return;
            }
            long voltage = m.volts();
            if (!Double.isFinite(m.eu) || m.eu < 0 || m.eu > m.euCap() || m.eu != Math.rint(m.eu)
                || voltage <= 0 || !Double.isFinite(m.charge) || m.charge < 0) {
                m.status = TileRecipeMachine.STOPPED;
                return;
            }
            if (m.eu >= voltage) {
                // A blocked output must clear first, at base rate, without burning or billing.
                a.setLong(AT, now);
                send(m, w, voltage, false);
                m.status = TileRecipeMachine.FULL;
                if (m.eu >= voltage && (m.ledger == null || m.ledger.sent == 0)) s.retry = 20;
                m.saveSoon();
                return;
            }
            int paid = a.getInteger(GRADE), step = a.getInteger(STEP), heat = a.getInteger(HEAT);
            if (step < 0 || step >= STEPS || step != 0 && (paid != g || !ticket(a, g))) step = 0; // other cells: the begun batch is lost, no more than ten ticks of gas
            if (paid != g || heat < 0 || heat > HOT || heat % (g == 2 ? 200 : 40) != 0) heat = 0;
            FluidStack product = g == 1 ? steam : superheated;
            if (heat == HOT && m.add(m.fluidOut, product, product.amount, false) != product.amount) {
                m.status = TileRecipeMachine.FULL;
                s.sleep = true;
                return;
            }
            // Ten slices total 110% of native per-batch energy at full efficiency.
            long total = (g == 1 ? 45056L : 540672L) * heat / HOT;
            long made = total * (step + 1) / STEPS - total * step / STEPS;
            if (made > m.euCap() - m.eu) {
                m.status = TileRecipeMachine.FULL;
                return;
            }
            if (step == 0 && !buy(m, g, heat)) {
                if (a.getInteger(HEAT) != 0) {
                    a.setInteger(HEAT, 0);
                    m.saveSoon();
                }
                m.status = TileSoloMachine.LACKS;
                s.sleep = true;
                return;
            }
            if (step + 1 == STEPS) {
                if (heat == HOT) m.add(m.fluidOut, product, product.amount, true);
                a.setInteger(HEAT, Math.min(HOT, heat + (g == 1 ? 40 : 200)));
                a.removeTag(FEED);
                a.removeTag(DEBIT);
                a.removeTag(VALUE);
            }
            a.setInteger(STEP, (step + 1) % STEPS);
            a.setLong(AT, now);
            m.eu += made;
            m.status = TileRecipeMachine.RUNNING;
            if (m.eu >= voltage) {
                send(m, w, voltage, true);
                if (m.eu >= voltage) {
                    m.status = TileRecipeMachine.FULL;
                    if (m.ledger == null || m.ledger.sent == 0) s.retry = 20;
                }
            }
            m.saveSoon();
        } finally {
            s.busy = false;
        }
    }

    /** The only paid increment is output the receiver accepted above this slice's ordinary packets. */
    private void send(TileGrandMachine m, World w, long v, boolean fresh) {
        ForgeDirection d = ForgeDirection.getOrientation(m.facing);
        int x = m.xCoord + d.offsetX, y = m.yCoord, z = m.zCoord + d.offsetZ;
        if (y < 0 || y > 255 || !w.blockExists(x, y, z)) return;
        TileEntity te = com.valier.tweaks.grid.PowerTag.front(m, w, x, y, z);
        if (te == null || te == m || te.isInvalid() || te.getWorldObj() != w || te.xCoord != x
            || te.yCoord != y || te.zCoord != z || TileSoloMachine.of(te) == m) return;
        long ordinary = Math.min(16L, (long)m.eu / v);
        int level = fresh ? m.overclock : 0;
        double fee = level >= 1 && level <= 3 ? m.drain(level) : 0;
        if (!Double.isFinite(fee) || fee <= 0 || fee > m.charge) level = 0;
        long amps = ordinary * (1 + level);
        long sent = Math.min(v * amps, GridEnergy.pushRated(te, d, v * amps, v, amps));
        if (sent <= 0) return;
        m.ledger().sent = sent;
        m.eu -= Math.min(ordinary * v, sent);
        if (sent > ordinary * v) {
            m.charge = Math.max(0.0, m.charge - fee);
            m.level = level;
        }
    }
}
