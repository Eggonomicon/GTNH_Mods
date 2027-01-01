package com.valier.tweaks.machine;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import bartworks.API.recipe.BartWorksRecipeMaps;
import com.valier.tweaks.grid.GridEnergy;
import com.valier.tweaks.pipe.TeamScope;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.tileentity.IBasicEnergyContainer;
import gregtech.api.interfaces.tileentity.IEnergyConnected;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTECable;
import gregtech.api.metatileentity.implementations.MTEHatchDynamo;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.tileentities.machines.multi.MTELargeNeutralizationEngine;
import tectech.thing.metaTileEntity.hatch.MTEHatchDynamoMulti;

/** An acid generator with physical casing, wear, residue and output limits. No conversion recipe or synthetic fluid. */
final class NeutralWork extends SoloWork {
    private static final String TICK = "AcidAt86", LOAD = "Toxic86", WALK = "Factor86", GOAL = "Goal86";
    private static final String DUST = "Alkali86", PASSES = "Dose86", CREDIT = "Remainder86";
    private static final int[] CAP = { 0, 375000, 1000000, 2500000 };
    private static final int[] DECAY = { 0, 200, 400, 700 };
    private static final int[] RATE = { 50, 200, 800, 3200 };
    private static final int[] DOSES = { 0, 20, 50, 200, 240 };
    private static final int[] TENTHS = { 10, 15, 19, 25, 50 };
    private static final long LIMIT = 513L * 524288L;

    private static final class Parts {
        static ItemStack get(ItemList p) { return p.hasBeenSet() ? p.get(1L) : null; }
        static ItemStack donor() {
            ItemStack s = get(ItemList.Machine_Multi_Large_Neutralization_Engine);
            return clean(s) && s.stackSize == 1 && s.getItemDamage() == 31088
                && ItemMachines.getMetaTileEntity(s) instanceof MTELargeNeutralizationEngine ? s : null;
        }
        static ItemStack frame() {
            return GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Polytetrafluoroethylene, 1L);
        }
        static boolean clean(ItemStack s) {
            return s != null && s.getItem() != null && !s.hasTagCompound() && s.stackSize > 0
                && s.stackSize <= Math.min(64, s.getMaxStackSize());
        }
        static boolean same(ItemStack s, ItemStack prototype) {
            return clean(prototype) && s.getItem() == prototype.getItem() && s.getItemDamage() == prototype.getItemDamage();
        }
        static boolean accepts(TileEntity target, ForgeDirection face, long v) {
            if (com.valier.tweaks.grid.PowerTag.plug(target, v)) return true; // 2.30.0
            if (!(target instanceof IEnergyConnected) || !GridEnergy.connects(target,face)) return false;
            if (target instanceof IGregTechTileEntity) {
                Object meta = ((IGregTechTileEntity)target).getMetaTileEntity();
                if (meta instanceof MTECable) return ((MTECable)meta).mVoltage >= v && ((MTECable)meta).mAmperage > 0;
            }
            if (!((IEnergyConnected)target).inputEnergyFrom(face.getOpposite())) return false;
            if (target instanceof IBasicEnergyContainer) return ((IBasicEnergyContainer)target).getInputVoltage() >= v
                && ((IBasicEnergyContainer)target).getInputAmperage() > 0;
            return true;
        }
        static int part(int i, ItemStack s) {
            if (!clean(s)) return -1;
            switch (i) {
                case 0:
                    if (same(s,get(ItemList.Casing_Strengthened_Inanimate))) return 1;
                    if (same(s,get(ItemList.Casing_Precise_Stationary))) return 2;
                    if (same(s,get(ItemList.Casing_Ultimately_Static))) return 3;
                    return -1;
                case 1: return same(s,frame()) ? 1 : -1;
                case 2: return same(s,get(ItemList.Casing_Pipe_Polytetrafluoroethylene)) ? 1 : -1;
                case 3:
                    if (!(s.getItem() instanceof ItemMachines) || s.stackSize > 8) return -1;
                    Object dyn = ItemMachines.getMetaTileEntity(s);
                    if (dyn == null) return -1;
                    int amps;
                    if (dyn.getClass() == MTEHatchDynamo.class) amps = 1;
                    else if (dyn.getClass() == MTEHatchDynamoMulti.class) {
                        MTEHatchDynamoMulti d = (MTEHatchDynamoMulti)dyn;
                        amps = d.maxAmperes;
                        if ((amps != 4 && amps != 16 && amps != 64) || d.getAmperes() != amps) return -1;
                    } else return -1;
                    int tier = ((MTEHatchDynamo)dyn).mTier;
                    return tier >= 4 && tier <= 8 ? tier * 256 + amps : -1;
                case 4:
                    if (s.stackSize > 16) return -1;
                    for (int a = 0; a < ItemList.ROBOT_ARMS.length; ++a)
                        if (same(s,get(ItemList.ROBOT_ARMS[a]))) return a;
                    return -1;
                case 5: return same(s,Materials.SodiumHydroxide.getDust(1)) ? 1 : -1;
                case 6: return same(s,Materials.PotassiumHydroxide.getDust(1)) ? 2 : -1;
                case 7: return same(s,Materials.CaesiumHydroxide.getDust(1)) ? 3 : -1;
                case 8: return same(s,Materials.FranciumHydroxide.getDust(1)) ? 4 : -1;
                default: return -1;
            }
        }
    }
    static ItemStack donor() {
        if (!MachineProfile.gregTech()) return null;
        try { return Parts.donor(); } catch (RuntimeException | LinkageError e) { return null; }
    }
    static ItemStack intake() {
        if (!MachineProfile.gregTech()) return null;
        try { return Parts.get(ItemList.Hatch_Input_EV); } catch (RuntimeException | LinkageError e) { return null; }
    }
    static ItemStack upkeep() {
        if (!MachineProfile.gregTech()) return null;
        try { return Parts.get(ItemList.Hatch_Maintenance); } catch (RuntimeException | LinkageError e) { return null; }
    }
    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            return donor() != null && Parts.clean(intake()) && Parts.clean(upkeep())
                && Parts.clean(Parts.frame()) && Parts.clean(Parts.get(ItemList.Casing_Pipe_Polytetrafluoroethylene))
                && Parts.clean(Parts.get(ItemList.Casing_Strengthened_Inanimate))
                && BartWorksRecipeMaps.acidGenFuels != null && BartWorksRecipeMaps.acidGenFuels.getBackend() != null;
        } catch (RuntimeException | LinkageError e) { return false; }
    }
    static boolean slot(int i, ItemStack s) {
        if (!MachineProfile.gregTech()) return false;
        try { return Parts.part(i,s) >= 0; } catch (RuntimeException | LinkageError e) { return false; }
    }

    static int value(Fluid f) {
        if (!MachineProfile.gregTech() || f == null || f == FluidRegistry.WATER || FluidRegistry.getFluid(f.getName()) != f)
            return 0;
        try {
            GTRecipe r = BartWorksRecipeMaps.acidGenFuels.getBackend().findFuel(f);
            return r != null && r.mEnabled && !r.mFakeRecipe && r.mSpecialValue > 0 ? r.mSpecialValue : 0;
        } catch (RuntimeException | LinkageError e) { return 0; }
    }
    @Override boolean takes(Fluid f) { return value(f) > 0; }
    @Override boolean takes(ItemStack[] filter, int mode, ItemStack s) { return false; }
    @Override boolean ticks() { return true; }
    @Override String[] pages() {
        return MachineProfile.gregTech() && available()
            ? new String[] { BartWorksRecipeMaps.acidGenFuels.unlocalizedName } : new String[0];
    }

    private static final class Vessel {
        final Item[] item = new Item[9];
        final int[] count = new int[9], meta = new int[9];
        int checked, grade, missing, arms, casing, amps, additive;
        boolean known, busy, limit, empty;
        long retry;

        boolean same(TileGrandMachine m) {
            if (!known || grade != m.tier() || m.clock < checked || m.clock - checked >= 20) return false;
            for (int i = 0; i < 9; ++i) {
                ItemStack s = m.slots[i];
                if (s == null ? item[i] != null : s.getItem() == null || item[i] != s.getItem()
                    || s.hasTagCompound() || s.stackSize != count[i] || meta[i] != s.getItemDamage()) return false;
            }
            return true;
        }
        boolean ready(TileGrandMachine m) {
            if (same(m)) return missing == -1;
            checked = m.clock;
            grade = m.tier();
            known = true;
            arms = -1;
            missing = -2;
            casing = amps = additive = 0;
            for (int i = 0; i < 9; i++) {
                ItemStack s = m.slots[i];
                item[i] = s == null ? null : s.getItem();
                count[i] = s == null ? 0 : s.stackSize;
                meta[i] = s == null ? 0 : s.getItemDamage();
                if (s != null && s.hasTagCompound()) known = false;
            }
            if (!available()) return false;
            try {
                for (int i = 0; i < 9; ++i) {
                    if (i >= 4 && m.slots[i] == null) continue;
                    missing = i;
                    int code = Parts.part(i,m.slots[i]);
                    if (code < 0) return false;
                    if (i == 0) { if (count[i] < 43) return false; casing = code; }
                    if (i == 1 && count[i] < 34 || i == 2 && count[i] < 15) return false;
                    if (i == 3) { if ((code >> 8) != grade) return false; amps = count[i] * (code & 255); }
                    if (i == 4) arms = code;
                    if (i >= 5) additive = code;
                }
            } catch (RuntimeException | LinkageError e) { return false; }
            missing = -1;
            return true;
        }
    }
    static void formed(TileGrandMachine m) {
        if (!(m.live instanceof Vessel)) m.live = new Vessel();
    }
    private static boolean controls(TileGrandMachine m) {
        ItemStack core = m.slots[TileSoloMachine.CORE];
        return m.live instanceof Vessel && m.length == 3 && m.checkIn == 0 && m.job == null
            && m.mode >= 0 && m.mode < RATE.length && m.facing >= 2 && m.facing <= 5
            && ItemVoltageCore.is(core) && !core.hasTagCompound() && core.stackSize == 1 && m.tier() >= 4 && m.tier() <= 8
            && m.eu >= 0 && m.eu <= LIMIT && m.eu == (long)m.eu;
    }
    static long capacity(TileGrandMachine m) {
        if (!controls(m)) return 0;
        Vessel b = (Vessel)m.live;
        return b.ready(m) ? (1L+b.amps)*m.volts()-1 : 0;
    }

    private static boolean loaded(TileGrandMachine m, World w) {
        if (w == null || w.isRemote || m.isInvalid() || m.unloaded || !MachineProfile.gregTech()
            || !MachineProfile.canRun(m) || !controls(m) || m.owner == null || m.redstone < 0 || m.redstone > 2
            || m.yCoord < 0 || m.yCoord > 251) return false;
        int x = m.xCoord, y = m.yCoord, z = m.zCoord;
        return w.blockExists(x-3,y,z-3) && w.blockExists(x-3,y,z+3)
            && w.blockExists(x+3,y,z-3) && w.blockExists(x+3,y,z+3)
            && w.getTileEntity(x,y,z) == m;
    }
    private static boolean valid(NBTTagCompound n) {
        int load = n.getInteger(LOAD), rem = n.getInteger(CREDIT);
        int dose = n.getInteger(DUST), ticks = n.getInteger(PASSES);
        int walk = n.getInteger(WALK), goal = n.getInteger(GOAL);
        return load >= 0 && load <= CAP[3] && rem >= 0 && rem < 100
            && dose >= 0 && dose <= 4 && ticks >= 0 && ticks <= DOSES[dose] && (ticks == 0) == (dose == 0)
            && (walk == 0 || walk >= 500 && walk <= 1500) && (goal == 0 || goal >= 700 && goal <= 1300);
    }
    private static void spend(TileGrandMachine m, int i) {
        if (--m.slots[i].stackSize == 0) m.slots[i] = null;
    }

    /** Native decay uses the zero-based index of ROBOT_ARMS, with a wear roll once per loaded minute. */
    private static void cool(TileGrandMachine m, Vessel b, World w, long t, boolean enabled) {
        int load = m.own.getInteger(LOAD);
        if (load <= 0) return;
        float arm = 1;
        if (b.arms >= 0) {
            arm = (float)((float)Math.pow(b.arms <= 4 ? 1.2F : 1.4F,b.arms) * Math.sqrt(b.count[4]));
            if (t % 1200L == 0 && w.rand.nextInt(45*(2 + b.arms)) < b.count[4]) spend(m,4);
        }
        int n = (int)(DECAY[b.casing]*arm*(float)Math.pow(load,.08F)*(enabled ? 1F : .1F));
        m.own.setInteger(LOAD,Math.max(0,load - n));
        m.saveSoon();
    }
    private static void advance(NBTTagCompound n, World w, int factor) {
        int goal = n.getInteger(GOAL);
        if (goal == 0 || Math.abs(goal-factor) <= 10) {
            goal = 700 + w.rand.nextInt(601);
            if (Math.abs(goal-factor) <= 50) goal = factor < 1000 ? 1300 : 700;
            n.setInteger(GOAL,goal);
        }
        n.setInteger(WALK,Math.max(500, Math.min(1500, factor + (goal < factor ? -1 : 1)*(w.rand.nextInt(23)-7))));
    }
    private static int level(TileGrandMachine m) {
        int l = m.overclock;
        if (l < 1 || l > 3 || !Double.isFinite(m.charge) || m.charge <= 0) return 0;
        while (l > 0 && !(m.drain(l) > 0 && m.charge >= m.drain(l))) --l;
        return l;
    }
    private static int tank(TileGrandMachine m) {
        for (int i = 0; i < m.fluidIn.length; ++i) {
            FluidStack f = m.fluidIn[i];
            if (f != null && f.amount > 0 && f.amount <= m.fluidCap() && f.tag == null && value(f.getFluid()) > 0) return i;
        }
        return -1;
    }

    /** Burn only what the fitted dynamo rating can turn into usable EU. Retain hundredths instead of rounding up. */
    private static boolean burn(TileGrandMachine m, Vessel b, World w, boolean flowed) {
        int i = tank(m);
        if (i < 0) return false;
        NBTTagCompound n = m.own;
        FluidStack f = m.fluidIn[i];
        int value = value(f.getFluid()), rate = RATE[m.mode];
        int dose = n.getInteger(DUST), left = n.getInteger(PASSES);
        boolean fresh = left == 0 && b.additive > 0;
        if (fresh) { dose = b.additive; left = DOSES[dose]; }
        int passes = 2;
        // Magic draws more from the same acid. It never burns more of it, nor leaves more residue.
        int paid = flowed && f.amount >= rate * passes ? level(m) : 0;
        if (left > 0) passes = Math.min(passes,left);
        int remainder = n.getInteger(CREDIT);
        long unit = value * 11L * TENTHS[dose] * (1 + paid);
        long rating = m.volts() * b.amps;
        int amount = (int)Math.min(Math.min(rate * passes, f.amount),(100L * rating + 99 - remainder) / unit);
        if (amount <= 0) return false;
        passes = (amount + rate - 1) / rate;
        double fee = paid == 0 ? 0 : m.drain(paid);
        long hundredths = amount * unit + remainder;
        long made = hundredths / 100;
        int factor = n.getInteger(WALK);
        if (factor == 0) factor = 1000;
        int load = n.getInteger(LOAD);
        // A single bounded adjustment per commit. Do not reroll a blocked pulse.
        double residue = Math.pow(value,.8F)*.05F*amount*factor/1000d;
        if (residue > CAP[b.casing]-load) { b.limit = true; return false; }
        if (made < 1 || made > rating || m.eu >= m.volts() || fee > 0 && !(m.charge >= fee)
            || !b.same(m) || m.live != b || f != m.fluidIn[i] || f.amount < amount || f.tag != null
            || fresh && m.slots[dose+4] == null) return false;

        f.amount -= amount;
        if (f.amount == 0) m.fluidIn[i] = null;
        if (fresh) spend(m,dose+4);
        left = Math.max(0,left - passes);
        n.setInteger(PASSES,left);
        n.setInteger(DUST,left > 0 ? dose : 0);
        n.setInteger(CREDIT,(int)(hundredths % 100));
        n.setInteger(LOAD,load + (int)Math.ceil(residue));
        advance(n,w,factor);
        m.charge -= fee;
        m.eu += made;
        m.level = paid;
        m.onMagic = paid > 0;
        b.limit = false;
        m.saveSoon();
        return true;
    }

    /** -1 denotes no live route. Existing EU is the only source for the offer. */
    private static long send(TileGrandMachine m, Vessel b, World w) {
        ForgeDirection d = ForgeDirection.getOrientation(m.facing);
        int x = m.xCoord + d.offsetX, y = m.yCoord, z = m.zCoord + d.offsetZ;
        if (!w.blockExists(x,y,z) || !TeamScope.mayMine(m.owner,w,x,z)) return -1;
        TileEntity target = com.valier.tweaks.grid.PowerTag.front(m,w,x,y,z);
        if (target == null || target == m || target.isInvalid() || target.getWorldObj() != w
            || target.xCoord != x || target.yCoord != y || target.zCoord != z
            || target instanceof TileMachinePart && ((TileMachinePart)target).owner == m) return -1;
        long v = m.volts(), packets = Math.min((long)m.eu / v, b.amps);
        if (packets == 0) return Parts.accepts(target,d,v) ? 0 : -1;
        long budget = v * packets;
        long sent;
        m.eu -= budget;
        b.busy = true;
        try {
            sent = GridEnergy.pushRated(target,d,budget,v,packets);
        } finally {
            b.busy = false;
        }
        sent = Math.max(0,Math.min(budget,sent));
        m.eu += budget - sent;
        if (sent > 0) m.saveSoon();
        return sent;
    }

    @Override void tick(TileSoloMachine tile) {
        TileGrandMachine m = (TileGrandMachine)tile;
        if (m.live instanceof Vessel && ((Vessel)m.live).busy) return;
        if (!m.changed && m.status == TileRecipeMachine.IDLE && m.live instanceof Vessel && ((Vessel)m.live).empty) return;
        if (!m.changed && m.status != TileRecipeMachine.RUNNING && m.own.getInteger(LOAD) == 0
            && (m.clock % 20 != 0 && (m.status != TileRecipeMachine.IDLE || m.eu == 0))) return;
        World w = m.getWorldObj();
        if (w == null || w.isRemote) return;
        long t = w.getTotalWorldTime();
        if (m.own.hasKey(TICK,4) && m.own.getLong(TICK) == t) return;
        m.changed = false;
        m.level = 0;
        m.onMagic = false;
        m.used = 0;
        m.status = TileRecipeMachine.STOPPED;
        if (m.tier() < 4 || m.tier() > 8) { m.status = TileSoloMachine.BETTER_CORE; return; }
        if (!loaded(m,w) || !valid(m.own)) return;
        Vessel b = (Vessel)m.live;
        if (!b.ready(m)) { m.status = TileSoloMachine.LACKS; return; }
        boolean enabled = m.allowed();
        m.own.setLong(TICK,t);
        cool(m,b,w,t,enabled);
        if (!enabled) return;
        m.status = TileRecipeMachine.IDLE;
        b.empty = false;
        if (m.eu < m.volts() && tank(m) < 0) {
            b.empty = m.own.getInteger(LOAD) == 0;
            return;
        }
        if (b.retry > t && b.retry - t <= 5) return;
        if (!b.same(m) && !b.ready(m)) return;
        long sent = send(m,b,w);
        if (sent < 0 || sent == 0 && m.eu >= m.volts()) { b.retry = t + 5; return; }
        if (sent > 0) m.status = TileRecipeMachine.RUNNING;
        if (m.live != b || !b.same(m) || m.eu >= m.volts() || !loaded(m,w) || !m.allowed()) return;
        if (burn(m,b,w,sent > 0)) m.status = TileRecipeMachine.RUNNING;
    }

    @Override String note(TileSoloMachine tile) {
        TileGrandMachine m = (TileGrandMachine)tile;
        if (!controls(m)) return "EV to UV core, matching dynamo";
        Vessel b = (Vessel)m.live;
        if (!b.ready(m)) {
            switch (b.missing) {
                case 0: return "1: 43 casings of one grade";
                case 1: return "2: 34 PTFE frames";
                case 2: return "3: 15 PTFE pipe casings";
                case 3: return "4: 1-8 matching dynamos";
                case 4: return "5: stack up to 16 robot arms";
                default: return b.missing >= 5 ? "6-9: Na, K, Cs, Fr hydroxide" : "Native parts missing";
            }
        }
        if (b.limit) return "Residue limit. Slow feed or fit arms";
        return "Residue " + m.own.getInteger(LOAD) + "/" + CAP[b.casing]
            + " | Dose " + m.own.getInteger(PASSES) + " | " + b.amps + " A";
    }
}
