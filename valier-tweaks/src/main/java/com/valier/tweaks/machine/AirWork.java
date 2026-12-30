package com.valier.tweaks.machine;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import gregtech.GTMod;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.enums.Mods;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.api.metatileentity.implementations.MTEHatchMuffler;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTUtility;
import gregtech.api.util.TurbineStatCalculator;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.pollution.Pollution;
import gregtech.common.tileentities.machines.multi.MTEAirFilter1;
import gregtech.common.tileentities.machines.multi.MTEAirFilter2;
import gregtech.common.tileentities.machines.multi.MTEAirFilter3;
import gregtech.common.tileentities.machines.multi.MTEAirFilterBase;

/** Loaded-only, round-robin air tower. One paid twenty-tick pass cleans one polluted chunk.
 * The installed GT controller selects the radius. A voltage core alone cannot unlock it. */
final class AirWork extends GrandWork {
    private static final int SECOND = 20;
    private static final int CYCLE = MTEAirFilterBase.PROGRESS_TIME / SECOND;
    private static final int LIFE = CYCLE * MTEAirFilterBase.USES_PER_FILTER;

    private static int id(int tier) {
        if (tier == 1) return MetaTileEntityIDs.AIR_FILTER_CONTROLLER_T1.ID;
        if (tier == 2) return MetaTileEntityIDs.AIR_FILTER_CONTROLLER_T2.ID;
        if (tier == 3) return MetaTileEntityIDs.AIR_FILTER_CONTROLLER_T3.ID;
        return -1;
    }

    private static MTEAirFilterBase nativeUnit(int tier) {
        if (!MachineProfile.gregTech()) return null;
        try {
            int n = id(tier);
            if (n < 0 || n >= GregTechAPI.METATILEENTITIES.length) return null;
            IMetaTileEntity raw = GregTechAPI.METATILEENTITIES[n];
            Class<?> expected = tier == 1 ? MTEAirFilter1.class : tier == 2 ? MTEAirFilter2.class : MTEAirFilter3.class;
            if (raw == null || raw.getClass() != expected) return null;
            MTEAirFilterBase g = (MTEAirFilterBase) raw;
            return g.getEUt() == (tier == 1 ? 30 : tier == 2 ? 480 : 7680) ? g : null;
        } catch (LinkageError | RuntimeException missing) {
            return null;
        }
    }

    static ItemStack donor(int tier) {
        MTEAirFilterBase g = nativeUnit(tier);
        if (g == null) return null;
        try {
            ItemStack s = g.getStackForm(1L);
            return s != null && s.stackSize == 1 && s.getItemDamage() == id(tier)
                && ItemMachines.getMetaTileEntity(s) == g ? s : null;
        } catch (LinkageError | RuntimeException missing) {
            return null;
        }
    }

    private static ItemStack filter(boolean dirty) {
        if (!MachineProfile.gregTech()) return null;
        try {
            if (!Mods.NewHorizonsCoreMod.isModLoaded()) return null;
            return GTModHandler.getModItem(Mods.NewHorizonsCoreMod.ID,
                dirty ? "AdsorptionFilterDirty" : "AdsorptionFilter", 1L, 0);
        } catch (LinkageError | RuntimeException missing) {
            return null;
        }
    }

    static boolean available() {
        return donor(1) != null && filter(false) != null && filter(true) != null;
    }

    private static boolean valid(ItemStack s) {
        return s != null && s.getItem() != null && s.stackSize > 0 && s.stackSize <= Math.min(64, s.getMaxStackSize());
    }

    private static int upgrade(ItemStack s) {
        if (s.stackSize != 1 || s.hasTagCompound()) return 0;
        int tier = s.getItemDamage() == id(2) ? 2 : s.getItemDamage() == id(3) ? 3 : 0;
        if (tier == 0) return 0;
        MTEAirFilterBase g = nativeUnit(tier);
        return g != null && ItemMachines.getMetaTileEntity(s) == g ? tier : 0;
    }

    private static int muffler(ItemStack s) {
        if (s.hasTagCompound()) return 0;
        IMetaTileEntity raw = ItemMachines.getMetaTileEntity(s);
        return raw instanceof MTEHatchMuffler ? Math.max(0, ((MTEHatchMuffler) raw).mTier) : 0;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        if (!MachineProfile.gregTech() || !valid(s)) return false;
        if (PowerWork.rotor(s)) {
            MTEAirFilterBase g = nativeUnit(1);
            return g != null && g.isCorrectMachinePart(s);
        }
        if (muffler(s) > 0 || upgrade(s) != 0) return true;
        ItemStack clean = filter(false);
        return clean != null && TileMachine.same(s, clean);
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    String note(TileSoloMachine machine) {
        if (!(machine instanceof TileGrandMachine)) return "";
        TileGrandMachine m = (TileGrandMachine) machine;
        if (m.status == TileSoloMachine.LACKS) return "Put in 1 to 8 muffler hatches";
        if (m.status == TileSoloMachine.ROTOR) return "Needs a GT turbine rotor";
        if (m.status == TileRecipeMachine.FULL) return "The used filter needs room";
        if (m.status == TileRecipeMachine.UNFINISHED) return "The shaft inside must stay open";
        int left = m.own.getInteger("AirLeft");
        return left > 0 ? "Filter: " + left + " s left" : "No filter: half the air";
    }

    private static boolean loaded(World w, int cx, int cz) {
        return w.getChunkProvider().chunkExists(cx, cz) && w.blockExists(cx << 4, 1, cz << 4);
    }

    // A controller can retain length while part of its structure is unloaded. Check the
    // four corners before reading blocks, then verify the actual parts and both air cells.
    private static boolean formed(TileGrandMachine m, World w) {
        if (m.length != 3 || m.facing < 2 || m.facing > 5 || m.yCoord < 0 || m.yCoord > 252) return false;
        ForgeDirection f = ForgeDirection.getOrientation(m.facing);
        int x0 = m.xCoord - f.offsetX, z0 = m.zCoord - f.offsetZ;
        if (!w.checkChunksExist(x0 - 1, m.yCoord, z0 - 1, x0 + 1, m.yCoord + 3, z0 + 1)) return false;
        Shape shape = m.shape();
        for (int d = 0; d < 3; d++) for (int a = -1; a <= 1; a++) {
            int x = m.xCoord - f.offsetX * d - f.offsetZ * a;
            int z = m.zCoord - f.offsetZ * d + f.offsetX * a;
            for (int h = 1; h <= 4; h++) {
                if (a == 0 && h == 1 && d == 0) continue;
                int y = m.yCoord + h - 1;
                if (a == 0 && d == 1 && (h == 2 || h == 3)) {
                    if (w.getBlock(x, y, z) != Blocks.air) return false;
                } else {
                    int kind = shape.part(a, h, d, 3);
                    if (kind < 0 || !shape.fits(w, x, y, z, kind)) return false;
                }
            }
        }
        return true;
    }

    private static int room(TileGrandMachine m, ItemStack dirty) {
        int empty = -1;
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) {
            ItemStack s = m.slots[i];
            if (s == null) {
                if (empty < 0) empty = i;
            } else if (s.stackSize > 0 && s.stackSize < Math.min(64, dirty.getMaxStackSize())
                && TileMachine.same(s, dirty)) return i;
        }
        return empty;
    }

    private static final class Display {
        long next;
        int status, level;
        double rate;
        boolean magic;

        void show(TileGrandMachine m) {
            m.status = status;
            m.level = level;
            m.used = rate;
            m.onMagic = magic;
        }
    }

    @Override
    void tick(TileSoloMachine t) {
        if (!(t instanceof TileGrandMachine)) return;
        TileGrandMachine m = (TileGrandMachine) t;
        World w = m.getWorldObj();
        if (w == null || w.isRemote || m.isInvalid() || m.kind() != GrandKind.AIR_FILTER) return;
        long now = w.getTotalWorldTime();
        Display display;
        if (m.live instanceof Display) display = (Display) m.live;
        else {
            m.live = display = new Display();
            display.status = TileRecipeMachine.IDLE;
            display.next = Math.min(now + SECOND, m.own.getLong("AirReady"));
        }
        if (now < display.next) {
            display.show(m);
            return;
        }
        display.next = now + SECOND;
        m.level = 0;
        m.used = 0;
        m.onMagic = false;
        m.status = TileRecipeMachine.IDLE;
        if (m.job != null || !MachineProfile.gregTech() || !MachineProfile.canRun(m) || !m.allowed()) {
            m.status = TileRecipeMachine.STOPPED;
        } else if (!GTMod.proxy.mPollution) {
            m.status = TileSoloMachine.POLLUTION_OFF;
        } else {
            run(m, w, now);
            if (m.status == TileRecipeMachine.IDLE) display.next = now + MTEAirFilterBase.PROGRESS_TIME;
        }
        display.status = m.status;
        display.level = m.level;
        display.rate = m.used;
        display.magic = m.onMagic;
    }

    private static void run(TileGrandMachine m, World w, long now) {
        int tier = 1, core = m.tier(), rotor = -1, cleanSlot = -1, holes = 8, vents = 0;
        int left = m.own.getInteger("AirLeft"), wear = m.own.getInteger("AirWear");
        if (left < 0 || left >= LIFE || wear < 0 || wear >= 2004 || core < 1 || core > 14
            || !Double.isFinite(m.eu) || !Double.isFinite(m.charge) || m.eu < 0 || m.charge < 0) {
            m.status = core < 1 ? TileSoloMachine.BETTER_CORE : TileRecipeMachine.STOPPED;
            return;
        }
        ItemStack clean = left > 0 ? null : filter(false);
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack s = m.slots[i];
            if (!valid(s)) continue;
            if (rotor < 0 && PowerWork.rotor(s)) {
                rotor = i;
                continue;
            }
            int muff = muffler(s);
            if (muff > 0) {
                int count = Math.min(holes, s.stackSize);
                holes -= count;
                vents += count * (int) GTUtility.powInt(MTEAirFilterBase.SCALING_FACTOR, Math.min(muff, core));
            } else if (cleanSlot < 0 && clean != null && TileMachine.same(s, clean)) cleanSlot = i;
            else tier = Math.max(tier, upgrade(s));
        }
        if (core < 2 * tier - 1) {
            m.status = TileSoloMachine.BETTER_CORE;
            return;
        }
        MTEAirFilterBase g = nativeUnit(tier);
        if (g == null || g.damageFactorLow < 1 || !Float.isFinite(g.damageFactorHigh)) {
            m.status = TileRecipeMachine.STOPPED;
            return;
        }
        if (rotor < 0 || !g.isCorrectMachinePart(m.slots[rotor])) {
            m.status = TileSoloMachine.ROTOR;
            return;
        }
        if (vents <= 0) {
            m.status = TileSoloMachine.LACKS;
            return;
        }
        int width = 2 * tier + 1, cells = width * width;
        int start = Math.floorMod(m.own.getInteger("AirCursor"), cells);
        int cx = m.xCoord >> 4, cz = m.zCoord >> 4, target = -1, x = 0, z = 0, dirty = 0;
        long total = 0;
        for (int i = 0; i < cells && total < MTEAirFilterBase.POLLUTION_THRESHOLD; i++) {
            int pos = (start + i) % cells;
            int a = cx + pos % width - tier, b = cz + tier - pos / width;
            if (!loaded(w, a, b)) continue;
            int amount = Pollution.getPollution(w, a, b);
            if (amount <= 0) continue;
            total += amount;
            if (target < 0) {
                x = a;
                z = b;
                dirty = amount;
                target = pos;
            }
        }
        if (target < 0 || total < MTEAirFilterBase.POLLUTION_THRESHOLD) return;
        if (!formed(m, w)) {
            m.status = TileRecipeMachine.UNFINISHED;
            return;
        }
        boolean install = left == 0 && cleanSlot >= 0;
        if (install) left = LIFE;
        ItemStack out = null;
        int destination = -1;
        if (install || left == 1) {
            out = filter(true);
            if (!valid(out) || out.stackSize != 1 || (install && TileMachine.same(clean, out))) {
                m.status = TileSoloMachine.FILTER;
                return;
            }
            if (left == 1 && (destination = room(m, out)) < 0) {
                m.status = TileRecipeMachine.FULL;
                return;
            }
        }
        ItemStack blade = m.slots[rotor];
        MetaGeneratedTool tool = (MetaGeneratedTool) blade.getItem();
        float eff = new TurbineStatCalculator(tool, blade).getBaseEfficiency();
        if (!(eff > 0) || !Float.isFinite(eff) || tool.getToolCombatDamage(blade) == -1) {
            m.status = TileSoloMachine.ROTOR;
            return;
        }
        // Native cycle 30 clears the installed flag at the start. It is unboosted,
        // returning the spent element at the end. A fresh element starts on the next pass.
        if (left > CYCLE) vents = (int) (vents * MTEAirFilterBase.BOOST_PER_FILTER);
        int nativeRate = (int) (vents * eff * g.getBonusByTier() * MTEAirFilterBase.GLOBAL_MULTIPLIER);
        long normal = (long) nativeRate * 5 / 2; // for the same EU
        if (normal <= 0) return;
        long eut = g.getEUt(), bill = SECOND * eut;
        double magicBase = m.eu >= bill ? 0 : bill / TileSoloMachine.EU_PER_CHARGE;
        if (m.charge < magicBase) {
            m.status = TileRecipeMachine.NO_POWER;
            return;
        }
        int wanted = m.overclock >= 1 && m.overclock <= 3 ? m.overclock : 0;
        wanted = Math.min(wanted, (int) ((dirty - 1L) / normal));
        int level = PowerRules.boost(wanted, m.charge - magicBase, SECOND * m.drain(wanted));
        int cut = (int) Math.min(dirty, normal * (1 + level));
        // Smooth the native 50% rotor roll every 1002 active ticks. Persist the fractional
        // damage across stops, restarts and rotor swaps. A spent rotor may leave a broken item.
        long unit = (long) Math.min(eut / g.damageFactorLow, Math.pow(eut, g.damageFactorHigh));
        long accrued = wear + unit * SECOND;
        ItemStack next = null;
        if (accrued >= 2004) {
            next = blade.copy();
            if (!tool.doDamage(next, accrued / 2004)) {
                m.status = TileSoloMachine.ROTOR;
                return;
            }
        }
        if (!loaded(w, x, z) || Pollution.getPollution(w, x, z) != dirty || !GTMod.proxy.mPollution) return;
        if (!m.pay(bill, SECOND * m.drain(level))) {
            m.status = TileRecipeMachine.NO_POWER;
            return;
        }
        if (next != null) m.slots[rotor] = next.stackSize == 0 ? null : next;
        if (install && --m.slots[cleanSlot].stackSize == 0) m.slots[cleanSlot] = null;
        if (destination >= 0) {
            if (m.slots[destination] == null) m.slots[destination] = out.copy();
            else m.slots[destination].stackSize++;
        }
        Pollution.addPollution(w, x, z, -cut);
        m.own.setInteger("AirLeft", Math.max(0, left - 1));
        m.own.setInteger("AirWear", (int) (accrued % 2004));
        m.own.setInteger("AirCursor", (target + 1) % cells);
        m.own.setLong("AirReady", now + SECOND);
        m.used = eut;
        m.level = level;
        m.status = TileRecipeMachine.RUNNING;
        m.saveSoon();
    }
}
