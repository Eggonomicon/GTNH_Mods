package com.valier.tweaks.storage;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

/**
 * 2.14.0: a Valier Fluid Barrel: one fluid (GregTech's gases are fluids too), lots of it: a tier's stacks are buckets
 * (a Basic one holds 64,000 mB, an LuV one 16,777,216,000). To every other mod it is one Forge tank on every side, so
 * GregTech pipes, covers and machines, AE2's storage buses and interfaces, EnderIO conduits and anything else with
 * fluids fill and drain it. A tank's numbers are ints: past 2,147,483,647 mB it says that much (it holds the rest).
 */
public class TileFluidBarrel extends TileTankBarrel implements IFluidHandler {

    /** The fluid it holds or is locked to (its amount is unused: {@link #amount} is the count); null when empty. */
    FluidStack fluid;

    @Override
    public int kind() {
        return BlockTankBarrel.FLUID;
    }

    @Override
    long perStack() {
        return 1000;
    }

    @Override
    public boolean holdsKind() {
        return fluid != null;
    }

    @Override
    void forgetKind() {
        fluid = null;
    }

    public FluidStack fluid() {
        return fluid;
    }

    @Override
    void writeKind(NBTTagCompound t) {
        if (fluid != null) t.setTag("Fluid", fluid.writeToNBT(new NBTTagCompound()));
    }

    @Override
    void readKind(NBTTagCompound t) {
        fluid = t.hasKey("Fluid", 10) ? FluidStack.loadFluidStackFromNBT(t.getCompoundTag("Fluid")) : null;
        if (fluid != null) fluid.amount = 1000;
    }

    @Override
    public String kindName() {
        return fluid == null ? "nothing" : fluid.getLocalizedName();
    }

    /** Whether this fluid may go in (its own fluid; any fluid when empty and not locked). */
    public boolean takes(FluidStack f) {
        return f != null && f.getFluid() != null && (fluid == null ? !locked : fluid.isFluidEqual(f));
    }

    // ---- filling and draining (longs: the barrel's own use; the Forge calls below are ints) ----------------------

    /** Puts up to n of a fluid in; returns what it took (void overflow: all of it, keeping what fits). */
    long insert(FluidStack f, long n, boolean simulate) {
        if (n <= 0 || !takes(f)) return 0;
        long put = Math.min(n, room());
        if (!simulate && put > 0) {
            if (fluid == null) {
                fluid = f.copy();
                fluid.amount = 1000;
            }
            amount += put;
            changed();
        }
        return voidOverflow ? n : put;
    }

    /** Takes up to n out; returns what came out (null: nothing). */
    FluidStack extract(long n, boolean simulate) {
        if (fluid == null || amount <= 0 || n <= 0) return null;
        int out = (int) Math.min(Math.min(n, amount), Integer.MAX_VALUE);
        FluidStack s = fluid.copy();
        s.amount = out;
        if (!simulate) {
            amount -= out;
            changed();
        }
        return s;
    }

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        if (worldObj != null && worldObj.isRemote || resource == null || resource.amount <= 0) return 0;
        return (int) insert(resource, resource.amount, !doFill);
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        if (resource == null || fluid == null || !fluid.isFluidEqual(resource)) return null;
        return drain(from, resource.amount, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        if (worldObj != null && worldObj.isRemote) return null;
        return extract(maxDrain, !doDrain);
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid f) {
        return f != null && (fluid == null ? !locked : fluid.getFluid() == f) && (room() > 0 || voidOverflow);
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid f) {
        return fluid != null && amount > 0 && (f == null || fluid.getFluid() == f);
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        FluidStack s = null;
        if (fluid != null && amount > 0) {
            s = fluid.copy();
            s.amount = (int) Math.min(amount, Integer.MAX_VALUE);
        }
        return new FluidTankInfo[] { new FluidTankInfo(s, (int) Math.min(capacity(), Integer.MAX_VALUE)) };
    }
}
