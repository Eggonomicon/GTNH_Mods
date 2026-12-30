package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.Materials;
import gregtech.api.util.GTModHandler;

/** PCB service tower. Only a paid controller tick requests service, never a passive scan. */
final class CoolingWork extends SoloWork {
    static final int UV = 8, RANGE = 8;
    private static final String CREDIT = "PcbCoolantTicks", LAST = "PcbCoolingPulse";

    static final class Link {
        long retry = Long.MIN_VALUE;
    }

    private static boolean clean(FluidStack f) {
        return f != null && f.tag == null && f.getFluid() != null;
    }

    @Override
    boolean takes(Fluid f) {
        if (f == null) return false;
        FluidStack water = GTModHandler.getDistilledWater(1);
        if (clean(water) && f == water.getFluid()) return true;
        FluidStack coolant = Materials.SuperCoolant.getFluid(1);
        return clean(coolant) && f == coolant.getFluid();
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return false;
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    String note(TileSoloMachine m) {
        return m.tier() < UV ? "UV core required" : "Face your PCB at 8 blocks";
    }

    /** Positive credit is distilled water, negative is super coolant. No mixing on a live dose. */
    private static int credit(TileGrandMachine tower) {
        int n = tower.own.getInteger(CREDIT);
        return n >= -19 && n <= 19 ? n : 0;
    }

    private static int dose(TileGrandMachine tower, FluidStack want) {
        if (!clean(want)) return -1;
        for (int i = 0; i < tower.fluidIn.length; i++) {
            FluidStack f = tower.fluidIn[i];
            if (clean(f) && f.amount >= 10 && want.isFluidEqual(f)) return i;
        }
        return -1;
    }

    // The two bottom-centre front faces look at each other. Both shells extend away from the gap.
    private static TileGrandMachine partner(TileGrandMachine pcb, World w) {
        ForgeDirection facing = ForgeDirection.getOrientation(pcb.facing);
        int x = pcb.xCoord + RANGE * facing.offsetX, y = pcb.yCoord, z = pcb.zCoord + RANGE * facing.offsetZ;
        if (!w.blockExists(x, y, z)) return null;
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileGrandMachine) || te.isInvalid() || te.getWorldObj() != w
            || te.xCoord != x || te.yCoord != y || te.zCoord != z) return null;
        TileGrandMachine t = (TileGrandMachine) te;
        if (t.kind() != GrandKind.COOLING || t.length <= 0 || t.facing != (pcb.facing ^ 1)
            || !pcb.owner.equals(t.owner) || t.tier() < UV || !t.allowed()) return null;
        int cx = x + 2 * facing.offsetX, cz = z + 2 * facing.offsetZ;
        return w.checkChunksExist(cx - 2, y, cz - 2, cx + 2, y + 6, cz + 2) ? t : null;
    }

    /** Called after PCB validation and payment, before adding carry. Return only one speed modifier. */
    static double cool(TileGrandMachine pcb, double existing, double base) {
        if (pcb.kind() != GrandKind.PCB || pcb.job == null || pcb.length <= 0 || pcb.isInvalid()
            || pcb.facing < 2 || pcb.facing > 5 || pcb.owner == null || !pcb.allowed()
            || !(base > 0 && base <= 4) || existing >= base * 2) return existing;
        World w = pcb.getWorldObj();
        if (w == null || w.isRemote) return existing;
        long now = w.getTotalWorldTime();
        Link link = pcb.cooling;
        if (link != null && link.retry > now && link.retry - now <= 20) return existing;
        TileGrandMachine t = partner(pcb, w);
        if (t == null) {
            if (link == null) pcb.cooling = link = new Link();
            link.retry = now + 20;
            return existing;
        }
        if (t.own.hasKey(LAST) && t.own.getLong(LAST) == now) return existing;
        int ticks = credit(t), slot = -1;
        if (ticks == 0) {
            slot = dose(t, Materials.SuperCoolant.getFluid(10));
            if (slot >= 0) ticks = -20;
            else {
                slot = dose(t, GTModHandler.getDistilledWater(10));
                if (slot < 0) {
                    if (link == null) pcb.cooling = link = new Link();
                    link.retry = now + 20;
                    return existing;
                }
                ticks = 20;
            }
        }
        int lvl = t.overclock;
        if (lvl < 1 || lvl > 3 || !Double.isFinite(t.charge) || t.charge < t.drain(lvl)) lvl = 0;
        double target = base * (1 + (ticks < 0 ? .25 : .15) * (lvl + 1));
        if (target <= existing) return existing;
        if (slot >= 0) {
            FluidStack f = t.fluidIn[slot];
            f.amount -= 10;
            if (f.amount == 0) t.fluidIn[slot] = null;
            t.changed = true;
        }
        t.own.setInteger(CREDIT, ticks > 0 ? ticks - 1 : ticks + 1);
        t.own.setLong(LAST, now);
        if (lvl > 0) t.charge -= t.drain(lvl);
        t.own.setInteger("CoolingBoost", lvl);
        t.level = lvl;
        t.status = TileRecipeMachine.RUNNING;
        t.saveSoon();
        return target;
    }

    @Override
    void tick(TileSoloMachine base) {
        TileGrandMachine t = (TileGrandMachine) base;
        t.used = t.level = 0;
        t.onMagic = false;
        t.status = t.tier() < UV ? TileSoloMachine.BETTER_CORE : TileRecipeMachine.IDLE;
        if (t.status != TileRecipeMachine.IDLE || !t.own.hasKey(LAST)) return;
        long age = t.getWorldObj().getTotalWorldTime() - t.own.getLong(LAST);
        if (age == 0 || age == 1) {
            t.status = TileRecipeMachine.RUNNING;
            t.level = Math.max(0, Math.min(3, t.own.getInteger("CoolingBoost")));
        }
    }
}
