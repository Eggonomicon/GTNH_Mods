package com.valier.tweaks.storage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

import com.valier.tweaks.TweaksConfig;

/**
 * 2.15.0: what the Valier Fluid Controller ({@link TileFluidController}) and Essentia Controller
 * ({@link TileEssentiaController}) share: the Barrel Controller's ({@link TileBarrelController}) rules for tank barrels.
 * One block in front of every barrel of its kind touching it, or touching one that does (chained, up to
 * {@code barrelControllerMax} barrels within {@code barrelControllerRange} blocks; only loaded ones, it never loads
 * chunks). It never ticks for that: the network is found once and again only after a tank barrel within its reach
 * appeared, went or changed channel ({@link #changed}); a barrel that took another fluid or aspect since is noticed when it is next used.
 */
public abstract class TileTankController extends TileEntity implements StoreSides.Host {

    /** Bumped when a tank barrel appears or goes (loaded, unloaded, placed, broken); where is kept in a ring. */
    static long topology;
    private static final int RING = 256;
    private static final long[] ringSeq = new long[RING];
    private static final int[] ringDim = new int[RING], ringX = new int[RING], ringY = new int[RING], ringZ = new int[RING];
    private static final int[][] DIRS = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 }, { 0, 0, -1 } };
    /** Kinds the menu lists (the most first). */
    public static final int SHOWN = 8;

    /** A fluid or aspect no barrel holds goes into an empty, unlocked barrel (saved; off by default). */
    public boolean fillEmpty;
    /** The side its front faces (2 to 5). */
    public int facing = 3;
    /** Its look ({@link BarrelSkin}). */
    public int skin;

    private long builtFor = -1;
    /** The network's barrels (server). */
    final List<TileTankBarrel> barrels = new ArrayList<>();
    /** One barrel per store (2.17.0): barrels linked on one channel share its store, which counts and is used once. */
    final List<TileTankBarrel> stores = new ArrayList<>();
    /** True when the network hit {@code barrelControllerMax}. */
    boolean capped;
    /** Times the network was found (the self-test reads it). */
    int rebuilds;

    /** 2.33.0: what it pumps by itself; null for essentia. */
    private final StoreSides sides = kind() == BlockTankBarrel.FLUID ? new StoreSides(this, StoreSides.FLUIDS) : null;

    @Override
    public StoreSides sides() {
        return sides;
    }

    @Override
    public boolean canUpdate() {
        return false;
    }

    /** {@link BlockTankBarrel#FLUID} or {@link BlockTankBarrel#ESSENTIA}: the barrels it links. */
    public abstract int kind();

    /** The lookups, from {@link #stores}. */
    abstract void index();

    // ---- the network ------------------------------------------------------------------------------------------------

    /** A tank barrel appeared or went here (server; the client's are ignored). */
    static void changed(TileEntity te) {
        if (te.getWorldObj() == null || te.getWorldObj().isRemote) return;
        long seq = ++topology;
        int i = (int) (seq % RING);
        ringSeq[i] = seq;
        ringDim[i] = te.getWorldObj().provider.dimensionId;
        ringX[i] = te.xCoord;
        ringY[i] = te.yCoord;
        ringZ[i] = te.zCoord;
    }

    private boolean touched() {
        if (builtFor < 0 || topology - builtFor > RING) return true;
        int dim = worldObj.provider.dimensionId, r = Math.max(1, TweaksConfig.barrelControllerRange) + 1;
        for (long s = builtFor + 1; s <= topology; s++) {
            int i = (int) (s % RING);
            if (ringSeq[i] != s) return true;
            if (ringDim[i] == dim && Math.abs(ringX[i] - xCoord) <= r && Math.abs(ringY[i] - yCoord) <= r
                && Math.abs(ringZ[i] - zCoord) <= r) return true;
        }
        return false;
    }

    /** Brings the network up to date (server). */
    void network() {
        if (worldObj == null || worldObj.isRemote || builtFor == topology) return;
        if (!worldObj.blockExists(xCoord, yCoord, zCoord)) return;
        boolean again = touched();
        builtFor = topology;
        if (!again) return;
        rebuilds++;
        flood();
        stores.clear();
        Set<TankStore> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (TileTankBarrel b : barrels) if (seen.add(b.store())) stores.add(b);
        index();
    }

    private void flood() {
        barrels.clear();
        capped = false;
        int max = Math.max(1, TweaksConfig.barrelControllerMax), range = Math.max(1, TweaksConfig.barrelControllerRange);
        int kind = kind();
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        seen.add(key(xCoord, yCoord, zCoord));
        for (int[] d : DIRS) queue.add(new int[] { xCoord + d[0], yCoord + d[1], zCoord + d[2] });
        while (!queue.isEmpty()) {
            int[] p = queue.poll();
            if (!seen.add(key(p[0], p[1], p[2]))) continue;
            if (Math.abs(p[0] - xCoord) > range || Math.abs(p[1] - yCoord) > range || Math.abs(p[2] - zCoord) > range) continue;
            if (p[1] < 0 || p[1] > 255 || !worldObj.blockExists(p[0], p[1], p[2])) continue;
            TileEntity te = worldObj.getTileEntity(p[0], p[1], p[2]);
            if (!(te instanceof TileTankBarrel) || te.isInvalid() || ((TileTankBarrel) te).kind() != kind) continue;
            if (barrels.size() >= max) {
                capped = true;
                break;
            }
            barrels.add((TileTankBarrel) te);
            for (int[] d : DIRS) queue.add(new int[] { p[0] + d[0], p[1] + d[1], p[2] + d[2] });
        }
    }

    private static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    /** Finds the network again on next use. */
    void lookAgain() {
        builtFor = -1;
    }

    // ---- what the menu shows ------------------------------------------------------------------------------------------

    /** Writes the menu's numbers: Barrels, Kinds, Empties, Amount, Capacity, and Top (the kinds held most of). */
    void menuState(NBTTagCompound t) {
        network();
        long amount = 0, capacity = 0;
        int empties = 0;
        List<Object[]> sums = sums();
        for (TileTankBarrel b : stores) {
            if (b.isInvalid()) continue;
            amount += b.amount();
            capacity = capacity + b.capacity() < 0 ? Long.MAX_VALUE : capacity + b.capacity();
            if (!b.holdsKind()) empties++;
        }
        t.setInteger("Barrels", barrels.size());
        t.setInteger("Kinds", sums.size());
        t.setInteger("Empties", empties);
        t.setLong("Amount", amount);
        t.setLong("Capacity", capacity);
        sums.sort((p, q) -> Long.compare((Long) q[1], (Long) p[1]));
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < Math.min(SHOWN, sums.size()); i++) {
            NBTTagCompound e = (NBTTagCompound) sums.get(i)[0];
            e.setLong("Total", (Long) sums.get(i)[1]);
            list.appendTag(e);
        }
        t.setTag("Top", list);
    }

    /** {what (as the menu writes it), how much} per fluid or aspect held. */
    abstract List<Object[]> sums();

    // ---- saving ----------------------------------------------------------------------------------------------------

    @Override
    public void validate() {
        super.validate();
        if (sides != null) sides.loaded();
        builtFor = -1;
        OuterStore.loads++; // 2.25.0
        if (worldObj != null && !worldObj.isRemote) BarrelSync.controllerLoaded(this);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (sides != null) sides.gone();
        BarrelSync.controllerGone(this);
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (sides != null) sides.gone();
        BarrelSync.controllerGone(this);
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        if (sides != null) sides.write(nbt);
        if (fillEmpty) nbt.setBoolean("FillEmpty", true);
        nbt.setByte("Facing", (byte) facing);
        BarrelSkin.write(nbt, skin);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        if (sides != null) sides.read(nbt);
        fillEmpty = nbt.getBoolean("FillEmpty");
        facing = TileBarrel.facingOf(nbt.getByte("Facing"));
        skin = BarrelSkin.read(nbt);
        builtFor = -1;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound t = new NBTTagCompound();
        t.setByte("Facing", (byte) facing);
        BarrelSkin.write(t, skin);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, t);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        int old = facing, oldSkin = skin;
        NBTTagCompound t = pkt.func_148857_g();
        facing = TileBarrel.facingOf(t.getByte("Facing"));
        skin = BarrelSkin.read(t);
        if ((old != facing || oldSkin != skin) && worldObj != null)
            worldObj.markBlockRangeForRenderUpdate(xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);
    }

    void setSkin(int s) {
        s = BarrelSkin.clamp(s);
        if (s == skin) return;
        skin = s;
        markDirty();
        if (worldObj != null && !worldObj.isRemote) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    /** The controller as an item, in its skin. */
    ItemStack toItem() {
        return BarrelSkin.set(new ItemStack(getBlockType()), skin);
    }

    /** Every 5 ticks while listed as pulling (essentia: a jar's rule). */
    void pullTick() {}

    /** A tick after it loaded, and when a block beside it changed (server). */
    void lookAround() {}
}
