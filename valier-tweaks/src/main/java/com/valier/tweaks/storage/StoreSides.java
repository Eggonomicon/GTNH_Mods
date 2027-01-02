package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.tweaks.machine.Sides;
import com.valier.tweaks.pipe.ItemMover;

/**
 * 2.33.0: what a barrel, a chest or a controller does by itself on each side, as a GregTech conveyor or pump on it would:
 * fetch from the block there, or hand over to it. Only those with a side set are ever looked at: every half second, and
 * every two seconds while nothing moves. Nothing else about the block changes: pipes and hoppers work on every side.
 */
public final class StoreSides {

    /** A block that has them. */
    public interface Host {

        StoreSides sides();
    }

    /** In the menus, machines' too: a = which side (items 0 to 5, fluids 6 to 11), b = its mode ({@link Sides}). */
    public static final int SET = 90;
    public static final int ITEMS = 1, FLUIDS = 2;
    private static final int EVERY = 10, KINDS = 16, MOST = 4096;
    /** Those with a side set, by the tick of ten they are due in. */
    private static final List<Set<StoreSides>> DUE = new ArrayList<>();
    static {
        for (int i = 0; i < EVERY; i++) DUE.add(new LinkedHashSet<>());
    }
    private static int next;

    private final TileEntity te;
    private final int kind;
    private byte[] modes;
    private int due = -1, rest, wait;

    StoreSides(TileEntity te, int kind) {
        this.te = te;
        this.kind = kind;
    }

    /** {@link #ITEMS} or {@link #FLUIDS}. */
    public int kind() {
        return kind;
    }

    public int mode(int i) {
        return modes == null || i < 0 || i >= Sides.ALL ? Sides.BOTH : modes[i];
    }

    /** For its menu: as ints, for a menu sends when its state's text changes, and a byte array's says only how long it is. */
    int[] shown() {
        int[] l = new int[modes == null ? 0 : Sides.ALL];
        for (int i = 0; i < l.length; i++) l[i] = modes[i];
        return l;
    }

    /** One side set (server): to fetch, to hand over, or neither. */
    void set(int i, int mode) {
        if (i < 0 || i >= Sides.ALL || i / 6 != kind - 1) return;
        if (mode != Sides.PULL && mode != Sides.PUSH) mode = Sides.BOTH;
        byte[] l = modes == null ? new byte[Sides.ALL] : modes;
        l[i] = (byte) mode;
        boolean any = false;
        for (byte b : l) any |= b != Sides.BOTH;
        modes = any ? l : null;
        rest = wait = 0;
        if (te.getWorldObj() != null) te.getWorldObj()
            .markTileEntityChunkModified(te.xCoord, te.yCoord, te.zCoord, te);
        loaded();
    }

    void write(NBTTagCompound t) {
        if (modes != null) t.setByteArray("Sides", modes);
    }

    void read(NBTTagCompound t) {
        byte[] l = t.getByteArray("Sides");
        modes = null;
        if (l.length != Sides.ALL) return;
        byte[] to = new byte[Sides.ALL];
        boolean any = false;
        for (int i = 0; i < 6; i++) {
            int k = i + 6 * (kind - 1);
            if (l[k] == Sides.PULL || l[k] == Sides.PUSH) to[k] = l[k];
            any |= to[k] != 0;
        }
        if (any) modes = to;
    }

    /** It is in the world now, or its sides changed: listed when there is something to do. */
    void loaded() {
        if (te.getWorldObj() == null || te.getWorldObj().isRemote) return;
        if (modes == null || te.isInvalid()) {
            gone();
            return;
        }
        if (due >= 0) return;
        due = next++ % EVERY;
        DUE.get(due)
            .add(this);
    }

    void gone() {
        if (due >= 0) DUE.get(due)
            .remove(this);
        due = -1;
    }

    static void forget() {
        for (Set<StoreSides> s : DUE) {
            for (StoreSides d : s) d.due = -1;
            s.clear();
        }
    }

    /** How many have a side set (the self-test reads it). */
    static int listed() {
        int n = 0;
        for (Set<StoreSides> s : DUE) n += s.size();
        return n;
    }

    static void tick(int tick) {
        Set<StoreSides> now = DUE.get(Math.floorMod(tick, EVERY));
        if (now.isEmpty()) return;
        for (StoreSides s : now.toArray(new StoreSides[0])) {
            if (s.wait > 0) s.wait--;
            else s.wait = s.rest = s.move() ? 0 : Math.min(3, s.rest + 1);
        }
    }

    // ---- moving ---------------------------------------------------------------------------------------------------------

    private int facing() {
        return facing(te);
    }

    public static int facing(TileEntity te) {
        if (te instanceof TileBarrel) return ((TileBarrel) te).facing;
        if (te instanceof TileTankBarrel) return ((TileTankBarrel) te).facing;
        if (te instanceof TileArcaneChest) return ((TileArcaneChest) te).facing();
        if (te instanceof TileBarrelController) return ((TileBarrelController) te).facing;
        return te instanceof TileTankController ? ((TileTankController) te).facing : 3;
    }

    /** One round over its sides; whether anything moved. */
    boolean move() {
        World w = te.getWorldObj();
        if (w == null || te.isInvalid() || modes == null) {
            gone();
            return false;
        }
        boolean any = false;
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < 6 && modes != null; i++) { // in first: then it can go on at once
            if (modes[i + 6 * (kind - 1)] != (pass == 0 ? Sides.PULL : Sides.PUSH)) continue;
            ForgeDirection d = Sides.way(facing(), i);
            int x = te.xCoord + d.offsetX, y = te.yCoord + d.offsetY, z = te.zCoord + d.offsetZ;
            if (!w.blockExists(x, y, z)) continue;
            TileEntity o = w.getTileEntity(x, y, z);
            if (o == null || o.isInvalid() || one(o)) continue;
            if (kind == FLUIDS) {
                if (!(o instanceof IFluidHandler)) continue;
                any |= pass == 0 ? pour((IFluidHandler) o, d.getOpposite(), (IFluidHandler) te, d) : pour((IFluidHandler) te, d, (IFluidHandler) o, d.getOpposite());
            } else {
                IInventory inv = ItemMover.inventory(w, x, y, z);
                if (inv != null) any |= pass == 0 ? fetch(inv, d.getOpposite()
                    .ordinal()) : hand(inv, d.getOpposite()
                        .ordinal());
            }
        }
        return any;
    }

    /** Both hold the same things: a controller and a barrel beside it, or barrels of one channel. Nothing may go round there. */
    private boolean one(TileEntity o) {
        if (te instanceof TileBarrelController) return o instanceof TileBarrel || o instanceof TileBarrelController;
        if (te instanceof TileTankController) return o instanceof TileTankBarrel || o instanceof TileTankController;
        if (te instanceof TileBarrel) return o instanceof TileBarrelController || o instanceof TileBarrel && ((TileBarrel) o).store() == ((TileBarrel) te).store();
        if (te instanceof TileTankBarrel) return o instanceof TileTankController || o instanceof TileTankBarrel && ((TileTankBarrel) o).store() == ((TileTankBarrel) te).store();
        return false;
    }

    /** From it into that block. */
    private boolean hand(IInventory to, int side) {
        List<ItemStack> l;
        if (te instanceof BigStorage) {
            ItemStack s = ((BigStorage) te).bigPeek();
            if (s == null) return false;
            l = java.util.Collections.singletonList(s);
        } else l = ((ManyStorage) te).manyPeekSome(KINDS, s -> true);
        boolean any = false;
        int left = MOST;
        for (ItemStack s : l) {
            if (left <= 0) break;
            if (s == null || s.stackSize <= 0) continue;
            int n = ItemMover.space(to, side, s, Math.min(left, s.stackSize));
            if (n <= 0) continue;
            ItemStack out = te instanceof BigStorage ? ((BigStorage) te).bigExtract(n) : ((ManyStorage) te).manyExtract(s, n);
            if (out == null || out.stackSize <= 0) continue;
            int had = out.stackSize;
            ItemStack back = ItemMover.insert(to, side, out);
            int went = had - (back == null ? 0 : back.stackSize);
            left -= went;
            any |= went > 0;
            if (back != null) lose(ItemMover.insert((IInventory) te, side, back));
        }
        return any;
    }

    /** From that block into it. */
    private boolean fetch(IInventory from, int side) {
        boolean any = false;
        int left = MOST;
        if (from instanceof ManyStorage) {
            for (ItemStack s : ((ManyStorage) from).manyPeekSome(KINDS, s -> true)) {
                int n = s == null || s.stackSize <= 0 || left <= 0 ? 0 : ItemMover.space((IInventory) te, side, s, Math.min(left, s.stackSize));
                ItemStack out = n <= 0 ? null : ((ManyStorage) from).manyExtract(s, n);
                if (out == null) continue;
                left -= out.stackSize;
                any = true;
                keep(from, 0, side, ItemMover.insert((IInventory) te, side, out));
            }
            return any;
        }
        for (int i : ItemMover.slots(from, side)) {
            if (left <= 0) break;
            ItemStack s = ItemMover.peek(from, i);
            if (s == null || s.stackSize <= 0 || from instanceof ISidedInventory && !((ISidedInventory) from).canExtractItem(i, s, side)) continue;
            int n = ItemMover.space((IInventory) te, side, s, Math.min(left, s.stackSize));
            if (n <= 0) continue;
            ItemStack out = ItemMover.take(from, i, n);
            if (out == null || out.stackSize <= 0) continue;
            left -= out.stackSize;
            any = true;
            from.markDirty();
            keep(from, i, side, ItemMover.insert((IInventory) te, side, out));
        }
        return any;
    }

    private void keep(IInventory from, int slot, int side, ItemStack rest) {
        if (rest != null && rest.stackSize > 0) lose(ItemMover.putBack(from, slot, side, rest));
    }

    /** What neither takes any more, though there was room a moment ago, lies on top of it: never gone. */
    private void lose(ItemStack s) {
        if (s != null && s.stackSize > 0) com.valier.tweaks.LootSpawners.dropAt(te.getWorldObj(), te.xCoord, te.yCoord + 1, te.zCoord, s);
    }

    private static boolean pour(IFluidHandler from, ForgeDirection out, IFluidHandler to, ForgeDirection in) {
        FluidTankInfo[] l = from.getTankInfo(out);
        if (l == null) return false;
        boolean any = false;
        for (FluidTankInfo t : l) {
            if (t == null || t.fluid == null || t.fluid.amount <= 0 || !from.canDrain(out, t.fluid.getFluid()) || !to.canFill(in, t.fluid.getFluid())) continue;
            FluidStack may = from.drain(out, t.fluid.copy(), false);
            int room = may == null || may.amount <= 0 ? 0 : to.fill(in, may.copy(), false);
            if (room <= 0) continue;
            may.amount = Math.min(room, may.amount);
            FluidStack got = from.drain(out, may, true);
            if (got == null || got.amount <= 0) continue;
            int went = to.fill(in, got.copy(), true);
            if (went < got.amount) { // it took less than it said
                got.amount -= Math.max(0, went);
                from.fill(out, got, true);
            }
            any |= went > 0;
        }
        return any;
    }
}
