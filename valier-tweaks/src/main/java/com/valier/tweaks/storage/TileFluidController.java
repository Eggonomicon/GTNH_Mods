package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

/**
 * 2.15.0: a Valier Fluid Controller: to every other mod one Forge tank on every side in front of all the Valier Fluid
 * Barrels it reaches ({@link TileTankController}). GregTech pipes, covers and machines, AE2's fluid storage buses and
 * interfaces, EnderIO conduits, buckets and cells fill and drain the whole network through it.
 * <ul>
 * <li><b>In:</b> a fluid goes to the barrels holding it (or locked to it), one after another; a fluid no barrel holds
 * goes into an empty, unlocked barrel only with "fill empty barrels" on. Barrels' own void overflow applies.</li>
 * <li><b>Out:</b> a fluid asked for comes from every barrel holding it; "anything" comes from the first barrel that
 * holds something.</li>
 * <li><b>What it says it holds:</b> one tank per fluid (the barrels holding it summed), and one empty tank for the
 * empty barrels' room. Numbers past 2,147,483,647 mB say that much (Forge's are ints).</li>
 * <li><b>Cost:</b> it never ticks. Filling is one hash lookup and the barrels' own insert; a fluid the lookup doesn't
 * know gets one pass over the network at most once a second, as do empty barrels.</li>
 * </ul>
 */
@cpw.mods.fml.common.Optional.Interface(iface = "appeng.api.implementations.tiles.ITileStorageMonitorable", modid = "appliedenergistics2")
public class TileFluidController extends TileTankController
    implements IFluidHandler, LongTank, appeng.api.implementations.tiles.ITileStorageMonitorable {

    private final Map<Fluid, List<TileFluidBarrel>> byFluid = new HashMap<>();
    private final List<TileFluidBarrel> empty = new ArrayList<>();
    private final Map<Fluid, Long> missed = new HashMap<>();
    private long emptiesListed = Long.MIN_VALUE / 2;
    /** {@link #getTankInfo}'s answer, the tick and network it was made for (any fill or drain through here drops it). */
    private FluidTankInfo[] info;
    private long infoTick = Long.MIN_VALUE;
    private int infoBuilt = -1;

    @Override
    public int kind() {
        return BlockTankBarrel.FLUID;
    }

    @Override
    void index() {
        byFluid.clear();
        empty.clear();
        missed.clear();
        for (TileTankBarrel t : stores) {
            TileFluidBarrel b = (TileFluidBarrel) t;
            if (b.fluid() != null) list(b);
            else if (!b.locked()) empty.add(b);
        }
        emptiesListed = worldObj == null ? 0 : worldObj.getTotalWorldTime();
        info = null;
    }

    /** Puts a barrel holding a fluid into the lookup; true when it wasn't there. */
    private boolean list(TileFluidBarrel b) {
        List<TileFluidBarrel> l = byFluid.computeIfAbsent(b.fluid().getFluid(), x -> new ArrayList<>(1));
        return !l.contains(b) && l.add(b);
    }

    /** Looks over the network for barrels holding f the lookup doesn't know (filled by hand since); once a second. */
    private boolean lookOver(Fluid f) {
        long now = worldObj.getTotalWorldTime();
        Long at = missed.get(f);
        if (at != null && now - at < 20) return false;
        if (missed.size() > 1024) missed.clear();
        missed.put(f, now);
        boolean found = false;
        for (TileTankBarrel t : stores) {
            TileFluidBarrel b = (TileFluidBarrel) t;
            if (!b.isInvalid() && b.fluid() != null && b.fluid().getFluid() == f) found |= list(b);
        }
        return found;
    }

    private boolean relistEmpties() {
        long now = worldObj.getTotalWorldTime();
        if (now - emptiesListed < 20) return false;
        emptiesListed = now;
        empty.clear();
        for (TileTankBarrel t : stores) if (!t.isInvalid() && !t.holdsKind() && !t.locked()) empty.add((TileFluidBarrel) t);
        return true;
    }

    private boolean serverReady() {
        return worldObj != null && !worldObj.isRemote;
    }

    // ---- in and out (longs; the Forge calls below are ints) --------------------------------------------------------

    /** Puts up to n of f into the network; returns what it took. */
    long insert(FluidStack f, long n, boolean simulate) {
        if (f == null || f.getFluid() == null || n <= 0 || !serverReady()) return 0;
        network();
        Fluid k = f.getFluid();
        if (!byFluid.containsKey(k)) lookOver(k);
        long left = n - into(byFluid.get(k), k, f, n, simulate);
        if (left > 0 && lookOver(k)) left -= into(byFluid.get(k), k, f, left, simulate);
        if (left > 0 && fillEmpty) {
            long t = intoEmpty(f, left, simulate);
            if (t < left && relistEmpties()) t += intoEmpty(f, left - t, simulate);
            left -= t;
        }
        if (!simulate && left < n) info = null;
        return n - left;
    }

    private long into(List<TileFluidBarrel> list, Fluid k, FluidStack f, long n, boolean simulate) {
        if (list == null) return 0;
        long took = 0;
        for (Iterator<TileFluidBarrel> it = list.iterator(); it.hasNext() && took < n;) {
            TileFluidBarrel b = it.next();
            if (b.isInvalid() || b.fluid() == null || b.fluid().getFluid() != k) {
                it.remove(); // emptied, or it holds something else now
                continue;
            }
            took += b.insert(f, n - took, simulate);
        }
        if (list.isEmpty()) byFluid.remove(k);
        return took;
    }

    private long intoEmpty(FluidStack f, long n, boolean simulate) {
        long took = 0;
        for (Iterator<TileFluidBarrel> it = empty.iterator(); it.hasNext() && took < n;) {
            TileFluidBarrel b = it.next();
            if (b.isInvalid() || b.fluid() != null || b.locked()) {
                it.remove();
                continue;
            }
            long t = b.insert(f, n - took, simulate);
            if (t > 0 && !simulate) {
                it.remove();
                list(b);
            }
            took += t;
        }
        return took;
    }

    /** Takes up to n of f out of the network; returns what came out (null: nothing). */
    FluidStack extract(FluidStack f, long n, boolean simulate) {
        if (f == null || f.getFluid() == null || n <= 0 || !serverReady()) return null;
        network();
        Fluid k = f.getFluid();
        if (!byFluid.containsKey(k)) lookOver(k);
        n = Math.min(n, Integer.MAX_VALUE); // what the stack returned can say
        long took = from(byFluid.get(k), k, f, n, simulate);
        if (took < n && lookOver(k)) took += from(byFluid.get(k), k, f, n - took, simulate);
        if (took <= 0) return null;
        if (!simulate) info = null;
        FluidStack out = f.copy();
        out.amount = (int) Math.min(took, Integer.MAX_VALUE);
        return out;
    }

    private long from(List<TileFluidBarrel> list, Fluid k, FluidStack f, long n, boolean simulate) {
        if (list == null) return 0;
        long took = 0;
        for (Iterator<TileFluidBarrel> it = list.iterator(); it.hasNext() && took < n;) {
            TileFluidBarrel b = it.next();
            if (b.isInvalid() || b.fluid() == null || b.fluid().getFluid() != k) {
                it.remove();
                continue;
            }
            if (!b.fluid().isFluidEqual(f) || b.amount() <= 0) continue;
            FluidStack got = b.extract(n - took, simulate);
            if (got != null) took += got.amount;
        }
        if (list.isEmpty()) byFluid.remove(k);
        return took;
    }

    /** The fluid "anything" drains: the first barrel's that holds some. */
    FluidStack first() {
        network();
        for (TileTankBarrel t : stores) {
            TileFluidBarrel b = (TileFluidBarrel) t;
            if (!b.isInvalid() && b.fluid() != null && b.amount() > 0) return b.fluid();
        }
        return null;
    }

    /** How much of f the network holds. */
    long holds(FluidStack f) {
        if (f == null || f.getFluid() == null || !serverReady()) return 0;
        network();
        if (!byFluid.containsKey(f.getFluid())) lookOver(f.getFluid());
        List<TileFluidBarrel> l = byFluid.get(f.getFluid());
        long n = 0;
        if (l != null) for (TileFluidBarrel b : l) if (!b.isInvalid() && b.fluid() != null && b.fluid().isFluidEqual(f)) n += b.amount();
        return n;
    }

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
        if (simulate) return Math.min(n, holds(f));
        long got = 0;
        while (got < n) { // a FluidStack counts in ints
            FluidStack s = extract(f, Math.min(n - got, Integer.MAX_VALUE), false);
            if (s == null || s.amount <= 0) break;
            got += s.amount;
        }
        return got;
    }

    @Override
    public void aeEach(java.util.function.ObjLongConsumer<FluidStack> to) {
        if (!serverReady()) return;
        network();
        for (TileTankBarrel t : stores) {
            TileFluidBarrel b = (TileFluidBarrel) t;
            if (!b.isInvalid()) b.aeEach(to);
        }
    }

    // ---- IFluidHandler ---------------------------------------------------------------------------------------------

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        if (resource == null || resource.amount <= 0) return 0;
        return (int) insert(resource, resource.amount, !doFill);
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        if (resource == null || resource.amount <= 0) return null;
        return extract(resource, resource.amount, !doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        if (maxDrain <= 0 || !serverReady()) return null;
        FluidStack f = first();
        return f == null ? null : extract(f, maxDrain, !doDrain);
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid f) {
        if (f == null || !serverReady()) return false;
        network();
        if (!byFluid.containsKey(f)) lookOver(f);
        if (byFluid.containsKey(f)) return true;
        if (!fillEmpty) return false;
        if (empty.isEmpty()) relistEmpties();
        return !empty.isEmpty();
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid f) {
        if (!serverReady()) return false;
        if (f == null) return first() != null;
        network();
        if (!byFluid.containsKey(f)) lookOver(f);
        return byFluid.containsKey(f);
    }

    /** One tank per fluid (its barrels summed) and one for the empty barrels' room; made at most once a tick. */
    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        if (!serverReady()) return new FluidTankInfo[0];
        network();
        long now = worldObj.getTotalWorldTime();
        if (info != null && infoTick == now && infoBuilt == rebuilds) return info;
        Map<Fluid, long[]> sum = new LinkedHashMap<>();
        Map<Fluid, FluidStack> which = new HashMap<>();
        long emptyRoom = 0;
        for (TileTankBarrel t : stores) {
            TileFluidBarrel b = (TileFluidBarrel) t;
            if (b.isInvalid()) continue;
            if (b.fluid() == null) {
                emptyRoom = sat(emptyRoom, b.capacity());
                continue;
            }
            long[] s = sum.computeIfAbsent(b.fluid().getFluid(), x -> new long[2]);
            which.putIfAbsent(b.fluid().getFluid(), b.fluid());
            s[0] += b.amount();
            s[1] = sat(s[1], b.capacity());
        }
        List<FluidTankInfo> out = new ArrayList<>(sum.size() + 1);
        for (Map.Entry<Fluid, long[]> e : sum.entrySet()) {
            FluidStack s = null;
            if (e.getValue()[0] > 0) {
                s = which.get(e.getKey())
                    .copy();
                s.amount = (int) Math.min(e.getValue()[0], Integer.MAX_VALUE);
            }
            out.add(new FluidTankInfo(s, (int) Math.min(e.getValue()[1], Integer.MAX_VALUE)));
        }
        if (emptyRoom > 0) out.add(new FluidTankInfo(null, (int) Math.min(emptyRoom, Integer.MAX_VALUE)));
        info = out.toArray(new FluidTankInfo[0]);
        infoTick = now;
        infoBuilt = rebuilds;
        return info;
    }

    private static long sat(long a, long b) {
        long s = a + b;
        return s < 0 ? Long.MAX_VALUE : s;
    }

    // ---- the menu ------------------------------------------------------------------------------------------------------

    @Override
    List<Object[]> sums() {
        Map<Fluid, Object[]> by = new LinkedHashMap<>();
        for (TileTankBarrel t : stores) {
            TileFluidBarrel b = (TileFluidBarrel) t;
            if (b.isInvalid() || b.fluid() == null) continue;
            Object[] e = by.get(b.fluid().getFluid());
            if (e == null) by.put(b.fluid().getFluid(), e = new Object[] { b.fluid().writeToNBT(new NBTTagCompound()), 0L });
            e[1] = (Long) e[1] + b.amount();
        }
        return new ArrayList<>(by.values());
    }
}
