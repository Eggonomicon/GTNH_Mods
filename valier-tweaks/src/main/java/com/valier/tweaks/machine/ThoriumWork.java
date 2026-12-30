package com.valier.tweaks.machine;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import bartworks.common.loaders.ItemRegistry;
import bartworks.common.tileentities.multis.MTEThoriumHighTempReactor;
import bartworks.common.tileentities.multis.MTEThoriumHighTempReactor.THTRMaterials;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.util.GTModHandler;
import gregtech.common.blocks.ItemMachines;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.storage.BarrelClicks;
import com.valier.tweaks.storage.BarrelTier;

/** #12733 only. The paid pellet debit and progress travel together as a single, physical packed barrel. */
final class ThoriumWork extends SoloWork {
    private static final String SEAL = "ValierHeat73";
    private static final int MIN = 100000, MAX = 675000, HE = 730000;
    static final int NATIVE = 648000, TIME = 324000; // twice as quick, so half the EU and a little less for a cycle
    private static final String[] STORED = {"He", "Cold", "Hot", "HeOut", "ColdOut"};

    private static boolean plain(ItemStack s) {
        return s != null && s.getItem() != null && !s.hasTagCompound() && s.stackSize > 0 && s.stackSize <= Math.min(64, s.getMaxStackSize());
    }

    private static ItemStack pick(ItemList part, int n) {
        if (!MachineProfile.gregTech()) return null;
        try {
            ItemStack s = part.hasBeenSet() ? part.get(n) : null;
            return plain(s) && s.stackSize == n ? s : null;
        } catch (RuntimeException | LinkageError absent) { return null; }
    }

    static ItemStack donor() {
        if (!MachineProfile.gregTech()) return null;
        try {
            ItemStack s = ItemRegistry.THTR;
            if (!plain(s) || s.stackSize != 1 || s.getItemDamage() != 12733
                || !(ItemMachines.getMetaTileEntity(s) instanceof MTEThoriumHighTempReactor)) return null;
            return s.copy();
        } catch (RuntimeException | LinkageError absent) { return null; }
    }

    static ItemStack energy() { return pick(ItemList.Hatch_Energy_IV, 1); }
    static ItemStack maintenance() { return pick(ItemList.Hatch_Maintenance, 1); }
    static ItemStack input() { return pick(ItemList.Hatch_Input_IV, 1); }
    static ItemStack output() { return pick(ItemList.Hatch_Output_IV, 1); }
    static ItemStack inputBus() { return pick(ItemList.Hatch_Input_Bus_IV, 1); }
    static ItemStack outputBus() { return pick(ItemList.Hatch_Output_Bus_IV, 1); }
    static ItemStack stock(int i) { return i < 0 || i >= 8 ? null : pick(ItemList.Casing_RadiationProof, i == 7 ? 52 : 64); }

    private static ItemStack pellets(int meta, int n) {
        return new ItemStack(THTRMaterials.aTHTR_Materials, n, meta);
    }

    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            FluidStack he = Materials.Helium.getGas(1), cold = GTModHandler.getIC2Coolant(1);
            Fluid hot = FluidRegistry.getFluid("ic2hotcoolant");
            return donor() != null && energy() != null && maintenance() != null && input() != null && output() != null
                && inputBus() != null && outputBus() != null && stock(0) != null && stock(7) != null
                && ModBlocks.barrel != null && Item.getItemFromBlock(ModBlocks.barrel) != null
                && plain(pellets(4, 1)) && plain(pellets(5, 52)) && plain(pellets(6, 63))
                && he != null && he.getFluid() != null && cold != null && cold.getFluid() != null && hot != null
                && he.getFluid() != cold.getFluid() && he.getFluid() != hot && cold.getFluid() != hot;
        } catch (RuntimeException | LinkageError absent) { return false; }
    }

    private final ItemStack shell = stock(0);
    private final Fluid helium = Materials.Helium.getGas(1).getFluid(), cold = GTModHandler.getIC2Coolant(1).getFluid(),
        hot = FluidRegistry.getFluid("ic2hotcoolant");

    /** Match the native integer rounding at perfect maintenance. Partial loads cost MORE input EU. */
    static final class Run {
        final int original, burn, cooling, nativeEU;
        final double rate;
        Run(int n) {
            original = n;
            double f = (n - MIN) / ((MAX - MIN) / 10.0);
            double efficiency = Math.min(f * f + 1, 100) / 100;
            burn = (int)Math.floor(n * .005 * efficiency);
            cooling = (int)(4800 * efficiency);
            nativeEU = 3840 * 10000 / Math.max(1000, (int)(efficiency * 10000));
            rate = nativeEU * .95;
        }
        long heat(int steps) { return ((long)steps * NATIVE / TIME) * cooling; }
        int packets() { return (int)Math.ceil(rate / 8192.0); }
    }

    /** Validate the complete high-count container. Never unpack, touch a channel or trust a generic count field. */
    private static NBTTagCompound store(ItemStack b) {
        return b.getTagCompound().getCompoundTag(BarrelClicks.ITEM_TAG).getCompoundTag("Store");
    }

    private static boolean exact(NBTTagCompound t, int count) { return t.func_150296_c().size() == count; }

    private static Run inspect(ItemStack b) {
        if (b == null || b.stackSize != 1 || b.getItem() != Item.getItemFromBlock(ModBlocks.barrel)
            || b.getItemDamage() < BarrelTier.MV || !BarrelTier.crafted(b.getItemDamage())
            || !b.hasTagCompound() || b.getMaxStackSize() != 1) return null;
        NBTTagCompound root = b.getTagCompound();
        if (!root.hasKey(BarrelClicks.ITEM_TAG, 10) || root.hasKey("BlockEntityTag") || root.hasKey("Store")
            || root.hasKey("Channel") || root.hasKey("Scope")) return null;
        NBTTagCompound tag = root.getCompoundTag(BarrelClicks.ITEM_TAG);
        if (!exact(tag, 1) || !tag.hasKey("Store", 10)) return null;
        NBTTagCompound contents = tag.getCompoundTag("Store");
        if (!contents.hasKey("Item", 10) || !contents.hasKey("Amount", 4)
            || !exact(contents, contents.hasKey("Locked", 1) ? 3 : 2)) return null;
        ItemStack one = pellets(4, 1);
        if (!contents.getCompoundTag("Item").equals(one.writeToNBT(new NBTTagCompound()))) return null;
        long left = contents.getLong("Amount");
        long cap = BarrelTier.stacks(b.getItemDamage()) * (long)one.getMaxStackSize();
        if (left <= 0 || left > cap || left > MAX) return null;
        if (!root.hasKey(SEAL)) return left < MIN ? null : new Run((int)left);
        if (!root.hasKey(SEAL, 10)) return null;
        NBTTagCompound t = root.getCompoundTag(SEAL);
        if (!t.hasKey("Initial", 3) || !t.hasKey("Steps", 3) || !exact(t, t.hasKey("Cargo", 10) ? 3 : 2)) return null;
        int n = t.getInteger("Initial"), steps = t.getInteger("Steps");
        if (n < MIN || n > MAX || n > cap || steps <= 0 || steps >= TIME) return null;
        Run plan = new Run(n);
        if (n - plan.burn != left) return null;
        if (t.hasKey("Cargo")) {
            NBTTagCompound cargo = t.getCompoundTag("Cargo");
            if (!t.hasKey("Cargo", 10) || !exact(cargo, STORED.length)) return null;
            for (String k : STORED) if (!cargo.hasKey(k, 3) || cargo.getInteger(k) < 0 || cargo.getInteger(k) > TileGrandMachine.FLUID_CAP) return null;
        }
        return plan;
    }

    static boolean slot(int i, ItemStack s) {
        if (!MachineProfile.gregTech()) return false;
        SoloWork worker = GrandWork.of(GrandKind.THORIUM);
        if (!(worker instanceof ThoriumWork)) return false;
        return i == 8 ? inspect(s) != null : i >= 0 && i < 8 && plain(s) && s.isItemEqual(((ThoriumWork)worker).shell);
    }

    static boolean supply(TileGrandMachine m, long voltage) {
        return voltage > 0 && voltage <= 8192 && m.length == 11 && m.tier() >= 5 && m.tier() <= ItemVoltageCore.MAX
            && m.slots[TileSoloMachine.CORE] != null && m.slots[TileSoloMachine.CORE].stackSize == 1
            && m.mode == 0 && m.allowed() && !m.unloaded && !m.isInvalid() && MachineProfile.canRun(m);
    }

    @Override boolean takes(ItemStack[] filter, int mode, ItemStack s) { return false; }
    @Override boolean takes(Fluid f) { return f != null && (f == helium || f == cold); }
    @Override boolean ticks() { return true; }

    private static final class Active {
        final TileRecipeMachine.Job job;
        final Run plan;
        final ItemStack packed;
        int until;
        Active(TileRecipeMachine.Job j, Run p, ItemStack b) { job = j; plan = p; packed = b; }
    }

    /** The barrel exists in the saved ticket OR slot nine. An active cache is never independently returned. */
    private static Active restored(TileGrandMachine m) {
        TileRecipeMachine.Job j = m.job;
        if (j == null || j.extra == null || !j.extra.hasKey(SEAL, 10) || !exact(j.extra, 1)
            || j.out.length != 0 || j.fluid.length != 0 || j.count() != 1 || j.parallel != 1
            || j.done < 1 || j.done >= TIME || j.done != (int)j.done || j.total != TIME) return null;
        Active a = m.live instanceof Active ? (Active)m.live : null;
        if (a == null || a.job != j) {
            NBTTagCompound data = j.extra.getCompoundTag(SEAL);
            ItemStack b = ItemStack.loadItemStackFromNBT(data);
            Run p = inspect(b);
            if (p == null || !b.getTagCompound().hasKey(SEAL, 10) || b.getTagCompound().getCompoundTag(SEAL).hasKey("Cargo")
                || !data.equals(b.writeToNBT(new NBTTagCompound()))) return null;
            m.live = a = new Active(j, p, b);
        }
        if (j.power != a.plan.rate || j.eut != a.plan.nativeEU || j.done != a.packed.getTagCompound().getCompoundTag(SEAL).getInteger("Steps")) return null;
        return a;
    }

    private static Active park(ItemStack source, Run p) {
        ItemStack b = source.copy();
        NBTTagCompound root = b.getTagCompound();
        if (!root.hasKey(SEAL)) {
            store(b).setLong("Amount", p.original - p.burn);
            NBTTagCompound ticket = new NBTTagCompound();
            ticket.setInteger("Initial", p.original);
            ticket.setInteger("Steps", 0);
            root.setTag(SEAL, ticket);
        }
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.out = new ItemStack[0];
        j.fluid = new FluidStack[0];
        j.chance = j.fluidChance = new int[0];
        j.parallel = 1;
        j.total = TIME;
        j.power = p.rate;
        j.eut = p.nativeEU;
        j.extra = new NBTTagCompound();
        j.extra.setTag(SEAL, b.writeToNBT(new NBTTagCompound()));
        j.done = root.getCompoundTag(SEAL).getInteger("Steps");
        return new Active(j, p, b);
    }

    private static void stamp(Active a, int steps) {
        a.job.done = steps;
        a.packed.getTagCompound().getCompoundTag(SEAL).setInteger("Steps", steps);
        // ItemStack.writeToNBT normally shares this tag. Keep both views in sync even on a defensive copy.
        a.job.extra.getCompoundTag(SEAL).getCompoundTag("tag").getCompoundTag(SEAL).setInteger("Steps", steps);
    }

    private static int tank(FluidStack[] tanks, Fluid f) {
        for (int i = 0; i < tanks.length; i++) {
            FluidStack s = tanks[i];
            if (s != null && s.tag == null && s.getFluid() == f && s.amount > 0 && s.amount <= TileGrandMachine.FLUID_CAP) return i;
        }
        return -1;
    }

    private static int amount(FluidStack[] tanks, Fluid f) {
        int i = tank(tanks, f);
        return i < 0 ? 0 : tanks[i].amount;
    }

    private boolean fluids(TileGrandMachine m) {
        for (int k = 0; k < 2; ++k) {
            FluidStack[] tanks = k == 0 ? m.fluidIn : m.fluidOut;
            for (int i = 0; i < tanks.length; i++) {
                FluidStack s = tanks[i];
                if (s == null) continue;
                if (tank(tanks, s.getFluid()) != i || !(takes(s.getFluid()) || k == 1 && s.getFluid() == hot)) return false;
            }
        }
        return true;
    }

    private Fluid type(int i) { return i == 2 ? hot : i == 0 || i == 3 ? helium : cold; }

    private static FluidStack[] simulation(FluidStack[] tanks) {
        FluidStack[] copy = new FluidStack[tanks.length];
        for (int i = 0; i < copy.length; ++i) if (tanks[i] != null) copy[i] = tanks[i].copy();
        return copy;
    }

    /** Break recovery may bring both inlet and outlet buffers. Move all five amounts once, never overwrite. */
    private boolean unpack(TileGrandMachine m, ItemStack b) {
        NBTTagCompound ticket = b.getTagCompound().getCompoundTag(SEAL);
        if (!ticket.hasKey("Cargo")) return true;
        NBTTagCompound cargo = ticket.getCompoundTag("Cargo");
        FluidStack[] trialIn = simulation(m.fluidIn), trialOut = simulation(m.fluidOut);
        boolean changed = m.changed;
        try {
            for (int i = 0; i < STORED.length; ++i) {
                int n = cargo.getInteger(STORED[i]);
                if (n > 0 && m.add(i < 2 ? trialIn : trialOut, new FluidStack(type(i), n), n, true) != n) return false;
            }
        } finally {
            m.changed = changed;
        }
        for (int i = 0; i < STORED.length; ++i) {
            int n = cargo.getInteger(STORED[i]);
            if (n > 0) m.add(i < 2 ? m.fluidIn : m.fluidOut, new FluidStack(type(i), n), n, true);
        }
        ticket.removeTag("Cargo");
        m.saveSoon();
        return true;
    }

    /** Only the paid ticket can reconstruct a packed barrel, once. No items are spawned by the worker. */
    static void broken(TileGrandMachine m) {
        if (!MachineProfile.gregTech() || m.job == null || m.job.extra == null || !m.job.extra.hasKey(SEAL, 10)) return;
        SoloWork worker = GrandWork.of(GrandKind.THORIUM);
        if (!(worker instanceof ThoriumWork)) return;
        Active a = restored(m);
        if (a == null) return;
        int spare = -1;
        for (int i = 8; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; ++i) if (m.slots[i] == null) { spare = i; break; }
        if (spare < 0) return;
        ThoriumWork w = (ThoriumWork)worker;
        ItemStack b = a.packed.copy();
        if (w.fluids(m)) {
            NBTTagCompound cargo = new NBTTagCompound();
            for (int i = 0; i < STORED.length; ++i) cargo.setInteger(STORED[i], amount(i < 2 ? m.fluidIn : m.fluidOut, w.type(i)));
            b.getTagCompound().getCompoundTag(SEAL).setTag("Cargo", cargo);
            java.util.Arrays.fill(m.fluidIn, null);
            java.util.Arrays.fill(m.fluidOut, null);
        }
        m.job = null;
        m.live = null;
        m.slots[spare] = b;
    }

    private static boolean loaded(TileGrandMachine m) {
        World w = m.getWorldObj();
        if (w == null || w.isRemote || w.provider == null || m.yCoord < 0 || m.yCoord + 11 >= w.getActualHeight()
            || m.facing < 2 || m.facing > 5 || m.length != 11 || m.checkIn != 0 || m.unloaded || m.isInvalid()) return false;
        ForgeDirection front = ForgeDirection.getOrientation(m.facing);
        int x = m.xCoord - front.offsetX * 5, z = m.zCoord - front.offsetZ * 5;
        return w.checkChunksExist(x - 5, m.yCoord, z - 5, x + 5, m.yCoord + 11, z + 5);
    }

    /** The open volume is 77 cells per layer for ten levels. Check all at admission/restoration/finish.
     * Rotate one complete layer a second otherwise. No unseen chunk is requested. */
    private static boolean clear(TileGrandMachine m, int layer) {
        World w = m.getWorldObj();
        ForgeDirection f = ForgeDirection.getOrientation(m.facing);
        int x = m.xCoord - 5 * f.offsetX, z = m.zCoord - 5 * f.offsetZ;
        for (int h = layer == 0 ? 1 : layer; h <= (layer == 0 ? 10 : layer); h++) {
            for (int d = -4; d <= 4; ++d) {
                int radius = Math.abs(d) == 4 ? 3 : 4;
                for (int a = -radius; a <= radius; ++a)
                    if (!w.isAirBlock(x + a, m.yCoord + h, z + d)) return false;
            }
        }
        return true;
    }

    private boolean shell(TileGrandMachine m) {
        for (int i = 0; i < 8; ++i) {
            ItemStack s = m.slots[i];
            if (!plain(s) || s.stackSize < (i == 7 ? 52 : 64) || !s.isItemEqual(shell)) return false;
            for (int k = 0; k < i; ++k) if (m.slots[k] == s) return false;
        }
        return true;
    }

    private static int empty(TileGrandMachine m, int start) {
        for (int i = start; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) if (m.slots[i] == null) return i;
        return -1;
    }

    private static boolean room(TileGrandMachine m, Run p) {
        int at = empty(m, TileRecipeMachine.IN);
        return !m.holding && at >= 0 && (p.burn / 64 == 0 || p.burn % 64 == 0 || empty(m, at + 1) >= 0);
    }

    /** Drain is a pause and return. No time, charge, EU or spent product changes here. */
    private void drain(TileGrandMachine m, Active a) {
        m.status = TileRecipeMachine.FULL;
        if (a != null && m.slots[8] != null) return;
        FluidStack[] test = simulation(m.fluidOut);
        boolean changed = m.changed;
        try {
            for (FluidStack s : m.fluidIn) if (s != null && m.add(test, s, s.amount, true) < s.amount) return;
        } finally {
            m.changed = changed;
        }
        for (int i = 0; i < m.fluidIn.length; i++) {
            FluidStack s = m.fluidIn[i];
            if (s == null) continue;
            m.add(m.fluidOut, s, s.amount, true);
            m.fluidIn[i] = null;
        }
        if (a != null) {
            m.slots[8] = a.packed.copy();
            m.job = null;
            m.live = null;
        }
        m.saveSoon();
        m.status = TileRecipeMachine.IDLE;
        m.changed = false;
    }

    private static void finish(TileGrandMachine m, Active a) {
        ItemStack returned = a.packed.copy();
        returned.getTagCompound().removeTag(SEAL);
        int balls = a.plan.burn / 64, loose = a.plan.burn % 64;
        int at = empty(m, TileRecipeMachine.IN);
        if (balls > 0) {
            m.slots[at] = pellets(5, balls);
            at = empty(m, at + 1);
        }
        if (loose > 0) m.slots[at] = pellets(6, loose);
        m.slots[8] = returned;
        m.finished++;
        m.job = null;
        m.live = null;
        m.changed = true;
        m.saveSoon();
    }

    @Override String note(TileSoloMachine tile) {
        if (!(tile instanceof TileGrandMachine)) return null;
        TileGrandMachine m = (TileGrandMachine)tile;
        if (m.mode == 1) return m.status == TileRecipeMachine.FULL ? "Clear fluid outputs to drain" : "Drain returns fuel and liquids";
        if (m.tier() < 5) return "IV core required";
        if (!shell(m)) return "Install 500 radiation-proof casings";
        if (m.status == TileRecipeMachine.FULL) return "Drain hot coolant. Leave two item outputs empty";
        if (m.status == TileSoloMachine.LACKS) return "Check the open, loaded chamber";
        Active a = m.live instanceof Active ? (Active)m.live : null;
        Run p = a == null ? inspect(m.slots[8]) : a.plan;
        if (p == null) return "Slot 9 needs a packed MV+ pellet barrel";
        if (p.packets() > m.amps()) return p.packets() + " A IV needed. Add energy hatches";
        if (amount(m.fluidIn, helium) < HE) return "Keep 730000 mB helium inside";
        if (amount(m.fluidIn, cold) == 0) return "Supply IC2 coolant";
        return (int)Math.ceil(p.rate) + " EU/t, " + p.burn + " pellets per cycle";
    }

    @Override void tick(TileSoloMachine t) {
        if (!(t instanceof TileGrandMachine)) return;
        TileGrandMachine m = (TileGrandMachine)t;
        if (m.getWorldObj() != null && m.own.hasKey("Paid73", 4) && m.own.getLong("Paid73") == m.getWorldObj().getTotalWorldTime()) return;
        int previous = m.level;
        m.level = 0;
        m.used = 0;
        m.onMagic = false;
        if (m.job == null && !m.changed && m.clock % 20 != 0) {
            if (m.status == TileRecipeMachine.RUNNING) m.status = TileRecipeMachine.IDLE;
            return;
        }
        m.changed = false;
        m.status = TileRecipeMachine.STOPPED;
        if (!MachineProfile.gregTech() || m.kind() != GrandKind.THORIUM || !MachineProfile.canRun(m) || !m.allowed()
            || m.getWorldObj() == null || m.getWorldObj().isRemote || m.mode < 0 || m.mode > 1
            || m.overclock < 0 || m.overclock > 3 || m.isInvalid() || m.unloaded) return;
        long now = m.getWorldObj().getTotalWorldTime();
        if (!fluids(m)) return;
        boolean fresh = m.job == null, reloaded = !(m.live instanceof Active);
        Active a = fresh ? null : restored(m);
        if (!fresh && (a == null || m.slots[8] != null)) return;
        ItemStack b = m.slots[8];
        if (fresh && b != null && b.hasTagCompound() && b.getTagCompound().hasKey(SEAL)) {
            if (inspect(b) == null || !loaded(m)) return;
            if (!unpack(m, b)) {
                m.status = TileRecipeMachine.FULL;
                return;
            }
        }
        if (m.mode == 1) {
            if (fresh && amount(m.fluidIn, helium) == 0 && amount(m.fluidIn, cold) == 0) { m.status = TileRecipeMachine.IDLE; return; }
            if (loaded(m)) drain(m, a);
            return;
        }
        m.status = TileRecipeMachine.IDLE;
        if (b == null && fresh || amount(m.fluidIn, helium) < HE) return;
        int ci = tank(m.fluidIn, cold);
        if (ci < 0) return;
        if (!supply(m, 8192)) {
            m.status = TileSoloMachine.BETTER_CORE;
            return;
        }
        m.status = TileSoloMachine.LACKS;
        if (!shell(m) || !loaded(m)) return;
        Run p = fresh ? inspect(b) : a.plan;
        if (p == null) return;
        if (p.packets() > m.amps()) {
            m.status = TileSoloMachine.BETTER_CORE;
            return;
        }
        m.status = TileRecipeMachine.FULL;
        if (!room(m, p)) return;
        if (fresh) a = park(b, p);
        int before = (int)a.job.done;
        int level = m.overclock;
        if (level > 0 && m.charge < m.drain(level)) level = 0;
        int after = Math.min(TIME, before + TileRecipeMachine.MULT[level]);
        int n = (int)(p.heat(after) - p.heat(before));
        if (n <= 0 || n > 48000) return;
        if (m.fluidIn[ci].amount < n) {
            m.status = TileRecipeMachine.IDLE;
            return;
        }
        FluidStack out = new FluidStack(hot, n);
        if (m.add(m.fluidOut, out, n, false) != n) return;
        if (fresh || reloaded || after == TIME || a.until < 0) {
            if (!clear(m, 0)) {
                a.until = -1;
                m.status = TileSoloMachine.LACKS;
                return;
            }
            a.until = 0;
        } else if (now % 20 == 0) { // one layer a second
            if (!clear(m, a.until + 1)) {
                a.until = -1;
                m.status = TileSoloMachine.LACKS;
                return;
            }
            a.until = (a.until + 1) % 10;
        }
        if (!Double.isFinite(m.charge) || !Double.isFinite(m.eu) || m.charge < 0 || m.eu < 0
            || !m.pay(p.rate, level == 0 ? 0 : m.drain(level))) {
            m.status = TileRecipeMachine.NO_POWER;
            return;
        }
        m.own.setLong("Paid73", now);
        if (fresh) {
            m.slots[8] = null;
            m.job = a.job;
            m.live = a;
        }
        m.level = level;
        m.status = TileRecipeMachine.RUNNING;
        m.fluidIn[ci].amount -= n;
        if (m.fluidIn[ci].amount == 0) m.fluidIn[ci] = null;
        m.add(m.fluidOut, out, n, true);
        stamp(a, after);
        if (after == TIME) finish(m, a);
        else if (fresh || level != previous || level > 0 && m.charge < m.drain(level)) m.saveSoon();
    }
}
