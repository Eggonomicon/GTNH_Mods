package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.pipe.TilePipe;

import cpw.mods.fml.common.Optional;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.aspects.IEssentiaTransport;

/**
 * 2.15.0: a Valier Essentia Controller (only with Thaumcraft): one jar's face in front of all the Valier Essentia
 * Barrels it reaches ({@link TileTankController}).
 * <ul>
 * <li>An essentia transport: TC tubes, alembics, the Thaumatorium and Valier Essentia Tubes fill the network through it
 * (each aspect to the barrels holding it, or locked to it; an aspect no barrel holds into an empty barrel only with "fill
 * empty barrels" on) and draw out of it. Like a jar it draws from the TC blocks beside it every 5 ticks, only while one
 * is there. Its suction is an unlabelled jar's (32), 0 when nothing more fits.</li>
 * <li>An aspect container for Thaumic Energistics: one essentia storage bus on it sees and uses the whole network.</li>
 * </ul>
 * It is not an aspect source: the infusion matrix already draws from each barrel round the altar.
 */
@Optional.Interface(iface = "thaumicenergistics.api.storage.IAspectStorage", modid = "thaumicenergistics")
public class TileEssentiaController extends TileTankController
    implements IAspectContainer, IEssentiaTransport, thaumicenergistics.api.storage.IAspectStorage {

    private final Map<Aspect, List<TileEssentiaBarrel>> byAspect = new IdentityHashMap<>();
    private final List<TileEssentiaBarrel> empty = new ArrayList<>();
    private final Map<Aspect, Long> missed = new IdentityHashMap<>();
    private long emptiesListed = Long.MIN_VALUE / 2;
    /** Whether a Thaumcraft transport block (not a Valier tube or barrel) is beside it. */
    boolean pulls;
    /** The network's essentia summed, the tick it was summed (a change through here drops it). */
    private AspectList all;
    private long allTick = Long.MIN_VALUE;
    private boolean room;
    private long roomTick = Long.MIN_VALUE;

    @Override
    public int kind() {
        return BlockTankBarrel.ESSENTIA;
    }

    @Override
    void index() {
        byAspect.clear();
        empty.clear();
        missed.clear();
        for (TileTankBarrel t : stores) {
            TileEssentiaBarrel b = (TileEssentiaBarrel) t;
            if (b.aspect() != null) list(b);
            else if (!b.locked()) empty.add(b);
        }
        emptiesListed = worldObj == null ? 0 : worldObj.getTotalWorldTime();
        all = null;
    }

    private boolean list(TileEssentiaBarrel b) {
        List<TileEssentiaBarrel> l = byAspect.computeIfAbsent(b.aspect(), x -> new ArrayList<>(1));
        return !l.contains(b) && l.add(b);
    }

    private boolean lookOver(Aspect a) {
        long now = worldObj.getTotalWorldTime();
        Long at = missed.get(a);
        if (at != null && now - at < 20) return false;
        missed.put(a, now);
        boolean found = false;
        for (TileTankBarrel t : stores) {
            TileEssentiaBarrel b = (TileEssentiaBarrel) t;
            if (!b.isInvalid() && b.aspect() == a) found |= list(b);
        }
        return found;
    }

    private boolean relistEmpties() {
        long now = worldObj.getTotalWorldTime();
        if (now - emptiesListed < 20) return false;
        emptiesListed = now;
        empty.clear();
        for (TileTankBarrel t : stores) if (!t.isInvalid() && !t.holdsKind() && !t.locked()) empty.add((TileEssentiaBarrel) t);
        return true;
    }

    private boolean serverReady() {
        return worldObj != null && !worldObj.isRemote;
    }

    // ---- in and out ------------------------------------------------------------------------------------------------

    /** Puts up to n of a into the network; returns what it took. */
    int insert(Aspect a, int n, boolean simulate) {
        if (a == null || n <= 0 || !serverReady()) return 0;
        network();
        if (!byAspect.containsKey(a)) lookOver(a);
        int left = n - into(byAspect.get(a), a, n, simulate);
        if (left > 0 && lookOver(a)) left -= into(byAspect.get(a), a, left, simulate);
        if (left > 0 && fillEmpty) {
            int t = intoEmpty(a, left, simulate);
            if (t < left && relistEmpties()) t += intoEmpty(a, left - t, simulate);
            left -= t;
        }
        if (!simulate && left < n) {
            all = null;
            roomTick = Long.MIN_VALUE;
        }
        return n - left;
    }

    private int into(List<TileEssentiaBarrel> list, Aspect a, int n, boolean simulate) {
        if (list == null) return 0;
        int took = 0;
        for (Iterator<TileEssentiaBarrel> it = list.iterator(); it.hasNext() && took < n;) {
            TileEssentiaBarrel b = it.next();
            if (b.isInvalid() || b.aspect() != a) {
                it.remove();
                continue;
            }
            took += b.insert(a, n - took, simulate);
        }
        if (list.isEmpty()) byAspect.remove(a);
        return took;
    }

    private int intoEmpty(Aspect a, int n, boolean simulate) {
        int took = 0;
        for (Iterator<TileEssentiaBarrel> it = empty.iterator(); it.hasNext() && took < n;) {
            TileEssentiaBarrel b = it.next();
            if (b.isInvalid() || b.aspect() != null || b.locked()) {
                it.remove();
                continue;
            }
            int t = b.insert(a, n - took, simulate);
            if (t > 0 && !simulate) {
                it.remove();
                list(b);
            }
            took += t;
        }
        return took;
    }

    /** Takes up to n of a out; returns how much came out. */
    int extract(Aspect a, int n, boolean simulate) {
        if (a == null || n <= 0 || !serverReady()) return 0;
        network();
        if (!byAspect.containsKey(a)) lookOver(a);
        int took = from(byAspect.get(a), a, n, simulate);
        if (took < n && lookOver(a)) took += from(byAspect.get(a), a, n - took, simulate);
        if (!simulate && took > 0) {
            all = null;
            roomTick = Long.MIN_VALUE;
        }
        return took;
    }

    private int from(List<TileEssentiaBarrel> list, Aspect a, int n, boolean simulate) {
        if (list == null) return 0;
        int took = 0;
        for (Iterator<TileEssentiaBarrel> it = list.iterator(); it.hasNext() && took < n;) {
            TileEssentiaBarrel b = it.next();
            if (b.isInvalid() || b.aspect() != a) {
                it.remove();
                continue;
            }
            took += b.extract(a, n - took, simulate);
        }
        if (list.isEmpty()) byAspect.remove(a);
        return took;
    }

    /** The network's essentia, summed at most once a tick. */
    AspectList all() {
        if (!serverReady()) return new AspectList();
        network();
        long now = worldObj.getTotalWorldTime();
        if (all != null && allTick == now) return all;
        AspectList l = new AspectList();
        for (TileTankBarrel t : stores) {
            TileEssentiaBarrel b = (TileEssentiaBarrel) t;
            if (!b.isInvalid() && b.aspect() != null && b.amount() > 0) l.add(b.aspect(), b.held());
        }
        all = l;
        allTick = now;
        return l;
    }

    /** Whether anything more fits (its suction is 0 when not); looked at most once a tick (tubes ask every tick). */
    boolean hasRoom() {
        if (!serverReady()) return false;
        network();
        long now = worldObj.getTotalWorldTime();
        if (roomTick == now) return room;
        roomTick = now;
        room = false;
        for (TileTankBarrel t : stores) {
            if (t.isInvalid()) continue;
            if (t.holdsKind() ? t.room() > 0 || t.voids() : fillEmpty && !t.locked()) {
                room = true;
                break;
            }
        }
        return room;
    }

    // ---- IAspectContainer ------------------------------------------------------------------------------------------

    @Override
    public AspectList getAspects() {
        return all().copy();
    }

    @Override
    public void setAspects(AspectList aspects) {}

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return insert(tag, 1, true) > 0;
    }

    /** What doesn't fit comes back. */
    @Override
    public int addToContainer(Aspect tag, int n) {
        return n - insert(tag, n, false);
    }

    @Override
    public boolean takeFromContainer(Aspect tag, int n) {
        if (extract(tag, n, true) < n) return false;
        extract(tag, n, false);
        return true;
    }

    @Override
    public boolean takeFromContainer(AspectList ot) {
        return false;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int n) {
        return all().getAmount(tag) >= n;
    }

    @Override
    public boolean doesContainerContain(AspectList ot) {
        AspectList l = all();
        for (Aspect a : ot.getAspects()) if (a != null && l.getAmount(a) < ot.getAmount(a)) return false;
        return true;
    }

    @Override
    public int containerContains(Aspect tag) {
        return all().getAmount(tag);
    }

    // ---- IEssentiaTransport ----------------------------------------------------------------------------------------

    @Override
    public boolean isConnectable(ForgeDirection face) {
        return true;
    }

    @Override
    public boolean canInputFrom(ForgeDirection face) {
        return true;
    }

    @Override
    public boolean canOutputTo(ForgeDirection face) {
        return true;
    }

    @Override
    public void setSuction(Aspect a, int n) {}

    @Override
    public Aspect getSuctionType(ForgeDirection face) {
        return null;
    }

    @Override
    public int getSuctionAmount(ForgeDirection face) {
        return hasRoom() ? 32 : 0;
    }

    @Override
    public int takeEssentia(Aspect a, int n, ForgeDirection face) {
        return extract(a, n, false);
    }

    @Override
    public int addEssentia(Aspect a, int n, ForgeDirection face) {
        return insert(a, n, false);
    }

    /** The aspect it holds most of. */
    @Override
    public Aspect getEssentiaType(ForgeDirection face) {
        AspectList l = all();
        Aspect best = null;
        int most = 0;
        for (Aspect a : l.getAspects()) {
            if (a == null) continue;
            int n = l.getAmount(a);
            if (n > most) {
                most = n;
                best = a;
            }
        }
        return best;
    }

    @Override
    public int getEssentiaAmount(ForgeDirection face) {
        Aspect a = getEssentiaType(face);
        return a == null ? 0 : all().getAmount(a);
    }

    @Override
    public int getMinimumSuction() {
        return 32;
    }

    @Override
    public boolean renderExtendedTube() {
        return false;
    }

    // ---- Thaumic Energistics -------------------------------------------------------------------------------------

    @Override
    @Optional.Method(modid = "thaumicenergistics")
    public int getContainerCapacity() {
        network();
        long c = 0;
        for (TileTankBarrel t : stores) if (!t.isInvalid()) c += t.capacity();
        return (int) Math.min(c, Integer.MAX_VALUE);
    }

    @Override
    @Optional.Method(modid = "thaumicenergistics")
    public boolean doesShareCapacity() {
        return false;
    }

    // ---- drawing from the TC blocks beside it ------------------------------------------------------------------------

    private static boolean pullsFrom(TileEntity te) {
        return te instanceof IEssentiaTransport && !TilePipe.isPipe(te) && !(te instanceof TileEssentiaBarrel)
            && !(te instanceof TileTankController);
    }

    @Override
    void lookAround() {
        if (!serverReady() || isInvalid()) return;
        boolean any = false;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            int x = xCoord + d.offsetX, y = yCoord + d.offsetY, z = zCoord + d.offsetZ;
            if (y < 0 || y >= worldObj.getHeight() || !worldObj.blockExists(x, y, z)) continue;
            if (pullsFrom(worldObj.getTileEntity(x, y, z))) {
                any = true;
                break;
            }
        }
        if (any != pulls) {
            pulls = any;
            BarrelSync.controllerPulls(this, any);
        }
    }

    @Override
    void pullTick() {
        if (!serverReady() || isInvalid()) return;
        int suction = getSuctionAmount(ForgeDirection.UNKNOWN);
        if (suction <= 0) return;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            int x = xCoord + d.offsetX, y = yCoord + d.offsetY, z = zCoord + d.offsetZ;
            if (y < 0 || y >= worldObj.getHeight() || !worldObj.blockExists(x, y, z)) continue;
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (!pullsFrom(te)) continue;
            IEssentiaTransport ic = (IEssentiaTransport) te;
            ForgeDirection o = d.getOpposite();
            if (!ic.isConnectable(o) || !ic.canOutputTo(o) || ic.getEssentiaAmount(o) <= 0) continue;
            if (ic.getSuctionAmount(o) >= suction || suction < ic.getMinimumSuction()) continue;
            Aspect a = ic.getEssentiaType(o);
            int want = insert(a, 8, true);
            if (want <= 0) continue;
            int got = ic.takeEssentia(a, want, o);
            if (got > 0) insert(a, got, false);
        }
    }

    // ---- the menu ------------------------------------------------------------------------------------------------------

    @Override
    List<Object[]> sums() {
        Map<Aspect, Object[]> by = new LinkedHashMap<>();
        for (TileTankBarrel t : stores) {
            TileEssentiaBarrel b = (TileEssentiaBarrel) t;
            if (b.isInvalid() || b.aspect() == null) continue;
            Object[] e = by.get(b.aspect());
            if (e == null) {
                NBTTagCompound tag = new NBTTagCompound();
                tag.setString("Aspect", b.aspect().getTag());
                by.put(b.aspect(), e = new Object[] { tag, 0L });
            }
            e[1] = (Long) e[1] + b.amount();
        }
        return new ArrayList<>(by.values());
    }
}
