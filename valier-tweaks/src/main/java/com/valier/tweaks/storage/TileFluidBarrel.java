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
@cpw.mods.fml.common.Optional.Interface(iface = "appeng.api.implementations.tiles.ITileStorageMonitorable", modid = "appliedenergistics2")
public class TileFluidBarrel extends TileTankBarrel
    implements IFluidHandler, LongTank, appeng.api.implementations.tiles.ITileStorageMonitorable {

    // ---- AE2 (2.18.0): its whole amount, a long ---------------------------------------------------------------------

    @Override
    @cpw.mods.fml.common.Optional.Method(modid = "appliedenergistics2")
    public appeng.api.storage.IStorageMonitorable getMonitorable(ForgeDirection side, appeng.api.networking.security.BaseActionSource src) {
        return worldObj == null || worldObj.isRemote ? null : new FluidAe(this);
    }

    @Override
    public long aePut(FluidStack f, long n, boolean simulate) {
        return insert(f, n, simulate);
    }

    @Override
    public long aeTake(FluidStack f, long n, boolean simulate) {
        TankStore st = store();
        if (st.isEmpty() || n <= 0 || !((FluidStack) st.what).isFluidEqual(f)) return 0;
        long out = Math.min(n, st.amount);
        if (!simulate) {
            st.amount -= out;
            st.changed();
        }
        return out;
    }

    @Override
    public void aeEach(java.util.function.ObjLongConsumer<FluidStack> to) {
        if (fluid() != null && amount() > 0 && !OuterStore.hides(store())) to.accept(fluid(), amount());
    }

    @Override
    public int kind() {
        return BlockTankBarrel.FLUID;
    }

    /** The fluid it holds or is locked to (its amount is unused: {@link #amount} is the count); null when empty. */
    public FluidStack fluid() {
        return (FluidStack) store().what;
    }

    /** Whether this fluid may go in (its own fluid; any fluid when empty and not locked). */
    public boolean takes(FluidStack f) {
        return takes(store(), f);
    }

    private static boolean takes(TankStore st, FluidStack f) {
        return f != null && f.getFluid() != null && (st.what == null ? !st.locked : ((FluidStack) st.what).isFluidEqual(f));
    }

    // ---- filling and draining (longs: the barrel's own use; the Forge calls below are ints) ----------------------

    /** Puts up to n of a fluid in; returns what it took (void overflow: all of it, keeping what fits). */
    long insert(FluidStack f, long n, boolean simulate) {
        TankStore st = store();
        if (n <= 0 || !takes(st, f)) return 0;
        long put = Math.min(n, st.room());
        if (!simulate && put > 0) {
            if (st.what == null) {
                FluidStack one = f.copy();
                one.amount = 1000;
                st.what = one;
            }
            st.amount += put;
            st.changed();
        }
        return st.voidOverflow ? n : put;
    }

    /** Takes up to n out; returns what came out (null: nothing). */
    FluidStack extract(long n, boolean simulate) {
        TankStore st = store();
        if (st.isEmpty() || n <= 0) return null;
        int out = (int) Math.min(Math.min(n, st.amount), Integer.MAX_VALUE);
        FluidStack s = ((FluidStack) st.what).copy();
        s.amount = out;
        if (!simulate) {
            st.amount -= out;
            st.changed();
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
        FluidStack fluid = resource == null ? null : fluid();
        if (fluid == null || !fluid.isFluidEqual(resource)) return null;
        return drain(from, resource.amount, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        if (worldObj != null && worldObj.isRemote) return null;
        return extract(maxDrain, !doDrain);
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid f) {
        TankStore st = store();
        return f != null && (st.what == null ? !st.locked : ((FluidStack) st.what).getFluid() == f) && (st.room() > 0 || st.voidOverflow);
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid f) {
        TankStore st = store();
        return !st.isEmpty() && (f == null || ((FluidStack) st.what).getFluid() == f);
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        TankStore st = store();
        FluidStack s = null;
        if (!st.isEmpty()) {
            s = ((FluidStack) st.what).copy();
            s.amount = (int) Math.min(st.amount, Integer.MAX_VALUE);
        }
        return new FluidTankInfo[] { new FluidTankInfo(s, (int) Math.min(st.capacity(), Integer.MAX_VALUE)) };
    }
}
