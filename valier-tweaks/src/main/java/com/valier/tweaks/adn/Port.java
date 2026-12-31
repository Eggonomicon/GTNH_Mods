package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.tweaks.machine.MachineDoor;

import cpw.mods.fml.common.Loader;

/**
 * A machine as an Envoy sees it for a moment: slots and tanks that take ingredients, slots and tanks with products, the
 * circuit setting. GregTech's single machines, its multiblocks as a whole (through their controller) or by a bus and a hatch,
 * ours, and anything else with an inventory or a tank.
 */
abstract class Port {

    private static final boolean GT = Loader.isModLoaded("gregtech");

    /** A slot, wherever it is. */
    abstract static class Cell {

        abstract ItemStack get();

        abstract void set(ItemStack s);

        boolean takes(ItemStack s) {
            return true;
        }

        int limit(ItemStack s) {
            return Math.min(64, s.getMaxStackSize());
        }
    }

    static final class InvCell extends Cell {

        final IInventory inv;
        final int slot;
        final int side;

        InvCell(IInventory inv, int slot, int side) {
            this.inv = inv;
            this.slot = slot;
            this.side = side;
        }

        @Override
        ItemStack get() {
            return inv.getStackInSlot(slot);
        }

        @Override
        void set(ItemStack s) {
            inv.setInventorySlotContents(slot, s);
            inv.markDirty();
        }

        @Override
        boolean takes(ItemStack s) {
            return side < 0 || inv.isItemValidForSlot(slot, s) && (!(inv instanceof ISidedInventory) || ((ISidedInventory) inv).canInsertItem(slot, s, side));
        }

        @Override
        int limit(ItemStack s) {
            return Math.min(inv.getInventoryStackLimit(), s.getMaxStackSize());
        }
    }

    String name = "machine";
    /** The block it is, for remembering what it was given last. */
    Object self;
    /** Its input buses, each apart: a craft's items all go into one of them. */
    final List<List<Cell>> in = new ArrayList<>(1);
    /** Its buses' circuits, by the same number; null: it has none. */
    final List<Cell> circuits = new ArrayList<>(1);
    final List<Cell> out = new ArrayList<>();

    /** Fluids it could take, one kind after another, as if poured (nothing is). */
    abstract int pour(FluidStack f, boolean real);

    /** No fluid waits in it to be used. */
    abstract boolean dry();

    /** What its tanks for products hold; drained by {@link #drain}. */
    abstract Collection<FluidStack> products();

    abstract void drain(FluidStack f, int n);

    abstract boolean working();

    int circuit() {
        return 0;
    }

    /** Sets it on the bus of that number. */
    void circuit(int bus, int n) {}

    /** Whether it has a circuit setting. */
    boolean settable() {
        return false;
    }

    /** The machine there, or null. */
    static Port at(World w, int x, int y, int z, ForgeDirection side) {
        if (w == null || y < 0 || y > 255 || !w.blockExists(x, y, z)) return null;
        TileEntity te = w.getTileEntity(x, y, z);
        if (te == null || te.isInvalid() || te instanceof TileAdn) return null;
        if (MachineDoor.ours(te)) {
            MachineDoor d = MachineDoor.of(te);
            return d == null ? null : new Ours(d);
        }
        if (GT) {
            Port p = GregPort.of(te);
            if (p != null) return p;
            if (GregPort.wire(te)) return null;
        }
        String name = te.getClass()
            .getName();
        if (name.startsWith("com.valier.") || name.startsWith("appeng.") || name.startsWith("com.glodblock.")) return null; // pipes, barrels, ME blocks
        return te instanceof IInventory || te instanceof IFluidHandler || com.valier.tweaks.pipe.EssentiaMover.isJar(te, side) ? new Plain(te, side) : null;
    }

    // ---- what fits ---------------------------------------------------------------------------------------------------------

    /** No ingredient waits in it (but for moulds and the like that stay). */
    boolean clear(Set<AdnKey> stay) {
        for (List<Cell> bus : in) for (Cell c : bus) {
            ItemStack s = c.get();
            if (s != null && s.stackSize > 0 && !stay.contains(AdnKey.of(s))) return false;
        }
        return dry();
    }

    /** What waits in it all belongs to that recipe. */
    boolean only(Rite r, Set<AdnKey> stay) {
        if (settable() && circuit() != r.circuit) return false;
        for (List<Cell> bus : in) for (Cell c : bus) {
            ItemStack s = c.get();
            if (s != null && s.stackSize > 0 && !stay.contains(AdnKey.of(s)) && !r.takes(AdnKey.of(s))) return false;
        }
        return true;
    }

    /** Puts up to k crafts' ingredients in, all of each craft or nothing; returns how many. */
    long put(Rite r, long k) {
        boolean items = false;
        for (int i = 0; i < r.in.length; i++) {
            if (r.in[i].kind == AdnKey.ITEM) items = true;
            else if (r.in[i].kind == AdnKey.ESSENTIA) k = Math.min(k, essentia(r.in[i].aspect(), (int) (Math.min(Integer.MAX_VALUE / r.need[i], k) * r.need[i]), false) / r.need[i]);
            else {
                long want = Math.min(Integer.MAX_VALUE / r.need[i], k) * r.need[i];
                k = Math.min(k, pour(r.in[i].fluid((int) want), false) / r.need[i]);
            }
        }
        if (k <= 0) return 0;
        making(r);
        int bus = 0;
        if (items) {
            long best = 0;
            for (int b = 0; b < in.size() && best < k; b++) {
                long f = fits(in.get(b), r, k);
                if (f > best) {
                    best = f;
                    bus = b;
                }
            }
            k = best;
        }
        if (k <= 0) return 0;
        if (settable()) circuit(bus, r.circuit);
        for (int i = 0; i < r.in.length; i++) {
            long n = r.need[i] * k;
            if (r.in[i].kind == AdnKey.ESSENTIA) {
                int got = essentia(r.in[i].aspect(), (int) n, true);
                if (got < n) left(r.in[i], n - got);
                continue;
            }
            if (r.in[i].kind == AdnKey.FLUID) {
                int got = pour(r.in[i].fluid((int) n), true);
                if (got < n) left(r.in[i], n - got);
                continue;
            }
            n = fill(in.get(bus), r.in[i], n, true);
            if (n > 0) left(r.in[i], n);
        }
        return k;
    }

    /** What didn't go in after all (two fluids for one tank, say): the Envoy tries again. */
    List<Object[]> over = new ArrayList<>(0);

    private void left(AdnKey k, long n) {
        over.add(new Object[] { k, n });
    }

    /** How much of that essentia it takes. */
    int essentia(String tag, int n, boolean real) {
        return 0;
    }

    /** That is to be made next: a machine that is told its product is told now. */
    void making(Rite r) {}

    /** Empty slots that item may still fill. */
    int fresh(ItemStack s) {
        return Integer.MAX_VALUE;
    }

    private long fits(List<Cell> bus, Rite r, long most) {
        long lo = 0, hi = Math.min(most, 64L * Math.max(1, bus.size()));
        while (lo < hi) {
            long mid = (lo + hi + 1) / 2;
            if (all(bus, r, mid)) lo = mid;
            else hi = mid - 1;
        }
        return lo;
    }

    private boolean all(List<Cell> bus, Rite r, long k) {
        long taken = 0; // slots given to an earlier ingredient (buses have fewer than 64; more are looked at one by one)
        boolean[] used = bus.size() > 64 ? new boolean[bus.size()] : null;
        for (int i = 0; i < r.in.length; i++) {
            if (r.in[i].kind != AdnKey.ITEM) continue;
            long n = r.need[i] * k;
            ItemStack one = r.in[i].stack(1);
            int fresh = fresh(one);
            for (int pass = 0; pass < 2 && n > 0; pass++) for (int c = 0; c < bus.size() && n > 0; c++) {
                if (used != null ? used[c] : (taken >> c & 1) != 0) continue;
                Cell cell = bus.get(c);
                ItemStack s = cell.get();
                if (pass == 0 ? s == null || !same(s, one) : s != null || !cell.takes(one)) continue;
                int room = cell.limit(one) - (s == null ? 0 : s.stackSize);
                if (room <= 0 || pass == 1 && --fresh < 0) continue;
                n -= room;
                if (used != null) used[c] = true;
                else taken |= 1L << c;
            }
            if (n > 0) return false;
        }
        return true;
    }

    /** Returns what didn't fit. */
    private static long fill(List<Cell> bus, AdnKey k, long n, boolean real) {
        ItemStack one = k.stack(1);
        for (int pass = 0; pass < 2 && n > 0; pass++) for (Cell c : bus) {
            if (n <= 0) break;
            ItemStack s = c.get();
            if (pass == 0 ? s == null || !same(s, one) : s != null || !c.takes(one)) continue;
            int had = s == null ? 0 : s.stackSize, q = (int) Math.min(n, c.limit(one) - had);
            if (q <= 0) continue;
            c.set(k.stack(had + q));
            n -= q;
        }
        return n;
    }

    static boolean same(ItemStack a, ItemStack b) {
        return a.getItem() == b.getItem() && a.getItemDamage() == b.getItemDamage() && ItemStack.areItemStackTagsEqual(a, b);
    }

    /** Which of its products may be taken; null: all. */
    Set<AdnKey> wanted(Set<AdnKey> made) {
        return null;
    }

    /** Takes its products into the network; returns whether anything came. */
    boolean fetch(AdnNet n, Set<AdnKey> made) {
        boolean any = false;
        Set<AdnKey> only = wanted(made);
        for (Cell c : out) {
            ItemStack s = c.get();
            if (s == null || s.stackSize <= 0 || only != null && !only.contains(AdnKey.of(s))) continue;
            int q = (int) n.insert(s, s.stackSize, false);
            if (q <= 0) continue;
            any = true;
            ItemStack left = q >= s.stackSize ? null : s.copy();
            if (left != null) left.stackSize -= q;
            c.set(left);
        }
        for (FluidStack f : products()) {
            if (f == null || f.amount <= 0 || only != null && !only.contains(AdnKey.of(f))) continue;
            FluidStack what = f.copy();
            int q = (int) n.insert(what, what.amount, false);
            if (q <= 0) continue;
            any = true;
            drain(what, q);
        }
        return any;
    }

    /** A thing that was left over once more; returns what still doesn't fit. */
    long more(AdnKey k, long n) {
        if (k.kind == AdnKey.ESSENTIA) return n - essentia(k.aspect(), (int) Math.min(Integer.MAX_VALUE, n), true);
        if (k.kind == AdnKey.FLUID) return n - pour(k.fluid((int) Math.min(Integer.MAX_VALUE, n)), true);
        for (List<Cell> bus : in) if (n > 0) n = fill(bus, k, n, true);
        return n;
    }

    // ---- ours --------------------------------------------------------------------------------------------------------------

    private static final class Ours extends Port {

        final MachineDoor d;

        Ours(MachineDoor d) {
            this.d = d;
            name = d.title();
            self = d.self();
            List<Cell> bus = new ArrayList<>();
            for (int i = 0; i < d.slots(); i++) {
                int k = i;
                Cell c = new Cell() {

                    @Override
                    ItemStack get() {
                        return d.get(k);
                    }

                    @Override
                    void set(ItemStack s) {
                        d.set(k, s);
                    }

                    @Override
                    boolean takes(ItemStack s) {
                        return d.valid(k, s);
                    }
                };
                if (d.in(i)) bus.add(c);
                else if (d.out(i)) out.add(c);
            }
            in.add(bus);
        }

        @Override
        int fresh(ItemStack s) {
            return d.fresh(s);
        }

        @Override
        int essentia(String tag, int n, boolean real) {
            return d.essentia(tag, n, real);
        }

        @Override
        void making(Rite r) {
            if (r.out[0].kind == AdnKey.ITEM) d.making(r.out[0].stack(1));
        }

        @Override
        int pour(FluidStack f, boolean real) {
            return d.pour(f, real);
        }

        @Override
        boolean dry() {
            for (FluidStack f : d.fluids()) if (f != null && f.amount > 0) return false;
            return true;
        }

        @Override
        Collection<FluidStack> products() {
            return java.util.Arrays.asList(d.products());
        }

        @Override
        void drain(FluidStack f, int n) {
            d.drain(f, n);
        }

        @Override
        boolean working() {
            return d.working();
        }

        @Override
        boolean settable() {
            return true;
        }

        @Override
        int circuit() {
            return d.circuit();
        }

        @Override
        void circuit(int bus, int n) {
            if (d.circuit() != n) d.circuit(n);
        }
    }

    // ---- anything else -------------------------------------------------------------------------------------------------------

    private static final class Plain extends Port {

        final IFluidHandler tank;
        final ForgeDirection side;

        Plain(TileEntity te, ForgeDirection side) {
            this.side = side;
            self = te;
            tank = te instanceof IFluidHandler ? (IFluidHandler) te : null;
            if (te.getBlockType() != null) name = te.getBlockType()
                .getLocalizedName();
            if (!(te instanceof IInventory)) return;
            IInventory inv = te instanceof net.minecraft.tileentity.TileEntityChest ? net.minecraft.tileentity.TileEntityHopper
                .func_145893_b(te.getWorldObj(), te.xCoord, te.yCoord, te.zCoord) : (IInventory) te;
            if (inv == null) return;
            int s = side.ordinal();
            int[] slots = inv instanceof ISidedInventory ? ((ISidedInventory) inv).getAccessibleSlotsFromSide(s) : null;
            List<Cell> bus = new ArrayList<>();
            for (int i = 0; i < (slots == null ? inv.getSizeInventory() : slots.length); i++) {
                InvCell c = new InvCell(inv, slots == null ? i : slots[i], s);
                bus.add(c);
                if (slots == null && c.get() != null) out.add(c);
            }
            in.add(bus);
            // Products come out on whichever side has them: an Envoy on a furnace gets its ingots
            if (slots != null) for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack now = inv.getStackInSlot(i);
                if (now != null && gives((ISidedInventory) inv, i, now)) out.add(new InvCell(inv, i, s));
            }
        }

        private static boolean gives(ISidedInventory inv, int slot, ItemStack s) {
            for (int side = 0; side < 6; side++) {
                int[] at = inv.getAccessibleSlotsFromSide(side);
                if (at != null) for (int k : at) if (k == slot && inv.canExtractItem(slot, s, side)) return true;
            }
            return false;
        }

        @Override
        boolean clear(Set<AdnKey> stay) {
            for (Cell c : in.isEmpty() ? new ArrayList<Cell>() : in.get(0)) {
                ItemStack s = c.get();
                // A furnace's product or fuel in a slot that takes no such ingredient isn't one
                if (s != null && c.takes(s) && !stay.contains(AdnKey.of(s))) return false;
            }
            return true;
        }

        @Override
        int essentia(String tag, int n, boolean real) {
            return com.valier.tweaks.pipe.EssentiaMover.put((TileEntity) self, side, tag, n, real);
        }

        @Override
        int pour(FluidStack f, boolean real) {
            return tank == null ? 0 : tank.fill(side, f, real);
        }

        @Override
        boolean dry() {
            return true;
        }

        @Override
        Set<AdnKey> wanted(Set<AdnKey> made) {
            return made;
        }

        @Override
        Collection<FluidStack> products() {
            List<FluidStack> l = new ArrayList<>(1);
            if (tank != null && tank.getTankInfo(side) != null) for (net.minecraftforge.fluids.FluidTankInfo i : tank.getTankInfo(side)) if (i != null && i.fluid != null) {
                FluidStack f = tank.drain(side, i.fluid.copy(), false);
                if (f != null && f.amount > 0) l.add(f);
            }
            return l;
        }

        @Override
        void drain(FluidStack f, int n) {
            f = f.copy();
            f.amount = n;
            tank.drain(side, f, true);
        }

        @Override
        boolean working() {
            return false;
        }
    }
}
