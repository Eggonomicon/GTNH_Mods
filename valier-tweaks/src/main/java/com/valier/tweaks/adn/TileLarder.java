package com.valier.tweaks.adn;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

/**
 * 2.26.0, the Astral Larder: nine shelves that are kept full from the network, for hoppers, pipes and machines of other mods
 * to take from as from a chest or a tank. What is put into it goes to the network, as at the Loom.
 * <p>
 * What lies on a shelf is really there, so nobody can take it twice. A shelf is filled again after something was taken from
 * it; when the network has no more, the network tells it when there is. A Larder with full shelves costs nothing.
 */
public class TileLarder extends TileDoor implements AdnNet.Watch, AdnNet.Works {

    public static final int SHELVES = 9, FLUID = 64_000;
    /** Ticks from something being taken to the shelf being filled again: never in the same moment, as a hopper puts back what it saw there. */
    private static final int REST = 2, AGAIN = 100;

    final AdnKey[] want = new AdnKey[SHELVES];
    final int[] keep = new int[SHELVES];
    final ItemStack[] held = new ItemStack[SHELVES];
    final FluidStack[] tank = new FluidStack[SHELVES];
    private AdnNet in;
    /** What the network has too little of: it tells when some comes. */
    private Set<AdnKey> lack = new HashSet<>(2);
    private long lookedAt = -100;
    /** How much lay there when the shelves were last filled. */
    private final int[] left = new int[SHELVES];

    @Override
    public int kind() {
        return BlockAdn.LARDER;
    }

    @Override
    AdnNet net() {
        AdnNet n = network();
        return n != null && n.on() ? n : null;
    }

    @Override
    public String getInventoryName() {
        return "Astral Larder";
    }

    // ---- filling the shelves -----------------------------------------------------------------------------------------------

    /** It belongs to that network from now on, or to none. */
    void enter(AdnNet net) {
        if (in == net) return;
        if (in != null) for (AdnKey k : lack) in.watch(k, this, false);
        lack = new HashSet<>(2);
        in = net;
        if (net == null) AdnNets.asleep(this);
        else moved();
    }

    @Override
    public void moved() {
        if (in != null) AdnNets.wake(this, Math.max(AdnNets.now() + 1, lookedAt + REST));
    }

    @Override
    public void shown() {
        super.shown();
        moved();
    }

    /** What a shelf holds, whether or not that is what it is for. */
    private int there(int i) {
        return held[i] != null ? held[i].stackSize : tank[i] != null ? tank[i].amount : 0;
    }

    private AdnKey what(int i) {
        return held[i] != null ? AdnKey.of(held[i]) : tank[i] != null ? AdnKey.of(tank[i]) : null;
    }

    private void set(int i, AdnKey k, int n) {
        held[i] = n <= 0 || k.kind != AdnKey.ITEM ? null : k.stack(n);
        tank[i] = n <= 0 || k.kind != AdnKey.FLUID ? null : k.fluid(n);
    }

    @Override
    public long work(long tick) {
        AdnNet n = in;
        if (n == null || isInvalid() || worldObj == null) return Long.MAX_VALUE;
        lookedAt = tick;
        if (!n.on()) return Long.MAX_VALUE; // it is called when the Loom is there
        boolean changed = false, full = false;
        Set<AdnKey> now = new HashSet<>(2);
        for (int i = 0; i < SHELVES; i++) {
            int have = there(i);
            AdnKey is = have > 0 ? what(i) : null;
            int over = is == null ? 0 : is.equals(want[i]) ? have - keep[i] : have;
            if (over > 0) { // another thing is wanted there now, or less of it
                int back = (int) n.insert(is, over, false);
                if (back > 0) {
                    set(i, is, have -= back);
                    changed = true;
                }
                if (back < over) full = true;
                if (have > 0) continue;
            }
            if (want[i] == null || have >= keep[i]) continue;
            int got = (int) n.take(want[i], keep[i] - have, false);
            if (got > 0) {
                set(i, want[i], have + got);
                changed = true;
            }
            if (have + got < keep[i]) now.add(want[i]);
        }
        for (AdnKey k : lack) if (!now.contains(k)) n.watch(k, this, false);
        for (AdnKey k : now) if (!lack.contains(k)) n.watch(k, this, true);
        lack = now;
        for (int i = 0; i < SHELVES; i++) left[i] = there(i);
        if (changed) saveSoon();
        return full ? tick + AGAIN : Long.MAX_VALUE;
    }

    /** That shelf is for k (null: for nothing); essentia needs no shelf. */
    void pick(int i, AdnKey k) {
        if (i < 0 || i >= SHELVES || k != null && k.kind == AdnKey.ESSENTIA) return;
        want[i] = k == null ? null : k.kept();
        keep[i] = k == null ? 0 : k.kind == AdnKey.FLUID ? 16_000 : most(k);
        saveSoon();
        moved();
    }

    void keep(int i, long n) {
        if (i < 0 || i >= SHELVES || want[i] == null) return;
        keep[i] = (int) Math.max(1, Math.min(most(want[i]), n));
        saveSoon();
        moved();
    }

    static int most(AdnKey k) {
        return k.kind == AdnKey.FLUID ? FLUID : Math.max(1, Math.min(64, k.stack(1)
            .getMaxStackSize()));
    }

    /** For its menu. */
    NBTTagCompound state() {
        NBTTagCompound t = new NBTTagCompound();
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < SHELVES; i++) {
            NBTTagCompound s = new NBTTagCompound();
            if (want[i] != null) {
                s.setTag("Key", want[i].write(want[i].equals(what(i)) ? there(i) : 0));
                s.setInteger("Keep", keep[i]);
                s.setInteger("Most", most(want[i]));
                s.setLong("Net", in == null ? 0 : in.amount(want[i]));
            }
            l.appendTag(s);
        }
        t.setTag("Shelves", l);
        return t;
    }

    // ---- for other mods: slot 0 takes things in (TileDoor), the shelves give ---------------------------------------------------

    private static final int[] ALL = { 0, 1, 2, 3, 4, 5, 6, 7, 8, 9 };

    @Override
    public int getSizeInventory() {
        return 1 + SHELVES;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return ALL;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        if (i == 0) return super.getStackInSlot(0);
        if (i < 0 || i > SHELVES) return null;
        ItemStack s = held[i - 1];
        if (s != null && s.stackSize <= 0) s = held[i - 1] = null;
        if (tank[i - 1] == null && (s == null ? 0 : s.stackSize) != left[i - 1]) moved(); // someone took from the stack itself
        return s;
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        if (i == 0) return super.decrStackSize(0, n);
        ItemStack s = i < 0 || i > SHELVES ? null : held[i - 1];
        if (s == null || n <= 0) return null;
        ItemStack out = s.splitStack(Math.min(n, s.stackSize));
        if (s.stackSize <= 0) held[i - 1] = null;
        saveSoon();
        moved();
        return out;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        if (i == 0) {
            super.setInventorySlotContents(0, s);
            return;
        }
        if (i < 0 || i > SHELVES) return;
        held[i - 1] = s == null || s.stackSize <= 0 ? null : s;
        saveSoon();
        moved();
    }

    @Override
    public void markDirty() {
        super.markDirty();
        saveSoon();
        moved();
    }

    @Override
    public boolean isItemValidForSlot(int i, ItemStack s) {
        return i == 0 && super.isItemValidForSlot(0, s);
    }

    @Override
    public boolean canExtractItem(int i, ItemStack s, int side) {
        return i > 0 && i <= SHELVES && held[i - 1] != null;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack want, boolean really) {
        if (want == null || want.amount <= 0) return null;
        int left = want.amount;
        for (int i = 0; i < SHELVES && left > 0; i++) if (tank[i] != null && tank[i].isFluidEqual(want)) left -= drain(i, left, really);
        if (left == want.amount) return null;
        FluidStack out = want.copy();
        out.amount -= left;
        return out;
    }

    /** Whoever doesn't say which: the first shelf with a fluid. */
    @Override
    public FluidStack drain(ForgeDirection from, int most, boolean really) {
        for (int i = 0; i < SHELVES; i++) if (tank[i] != null && most > 0) {
            FluidStack out = tank[i].copy();
            out.amount = drain(i, most, really);
            return out;
        }
        return null;
    }

    private int drain(int i, int most, boolean really) {
        int k = Math.min(most, tank[i].amount);
        if (!really) return k;
        tank[i].amount -= k;
        if (tank[i].amount <= 0) tank[i] = null;
        saveSoon();
        moved();
        return k;
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid f) {
        for (FluidStack s : tank) if (s != null && (f == null || s.getFluid() == f)) return true;
        return false;
    }

    /** One tank for each shelf with a fluid, and an empty one for what goes to the network. */
    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        int n = 0;
        for (int i = 0; i < SHELVES; i++) if (tank[i] != null || want[i] != null && want[i].kind == AdnKey.FLUID) n++;
        FluidTankInfo[] out = new FluidTankInfo[n + 1];
        n = 0;
        for (int i = 0; i < SHELVES; i++) if (tank[i] != null || want[i] != null && want[i].kind == AdnKey.FLUID)
            out[n++] = new FluidTankInfo(tank[i] == null ? null : tank[i].copy(), Math.max(keep[i], tank[i] == null ? 0 : tank[i].amount));
        out[n] = new FluidTankInfo(null, Integer.MAX_VALUE);
        return out;
    }

    // ---- coming and going ------------------------------------------------------------------------------------------------------

    /** Its block is broken: what lies on the shelves goes back to the network. Items it has no room for are returned, fluids stay in the block's item. */
    java.util.List<ItemStack> clear() {
        AdnNet n = net();
        java.util.List<ItemStack> out = new java.util.ArrayList<>();
        for (int i = 0; i < SHELVES; i++) {
            AdnKey k = what(i);
            if (k == null) continue;
            int have = there(i);
            if (n != null) have -= (int) n.insert(k, have, false);
            set(i, k, have);
            if (held[i] != null) out.add(held[i]);
            held[i] = null;
        }
        return out;
    }

    NBTTagList shelves() {
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < SHELVES; i++) {
            if (want[i] == null && held[i] == null && tank[i] == null) continue;
            NBTTagCompound s = new NBTTagCompound();
            s.setByte("At", (byte) i);
            if (want[i] != null) s.setTag("Want", want[i].write(keep[i]));
            if (held[i] != null) s.setTag("Item", held[i].writeToNBT(new NBTTagCompound()));
            if (tank[i] != null) s.setTag("Tank", tank[i].writeToNBT(new NBTTagCompound()));
            l.appendTag(s);
        }
        return l;
    }

    void shelves(NBTTagList l) {
        java.util.Arrays.fill(want, null);
        java.util.Arrays.fill(held, null);
        java.util.Arrays.fill(tank, null);
        for (int k = 0; k < l.tagCount(); k++) {
            NBTTagCompound s = l.getCompoundTagAt(k);
            int i = s.getByte("At");
            if (i < 0 || i >= SHELVES) continue;
            want[i] = s.hasKey("Want") ? AdnKey.read(s.getCompoundTag("Want")) : null;
            keep[i] = want[i] == null ? 0 : (int) Math.max(1, Math.min(most(want[i]), s.getCompoundTag("Want")
                .getLong("N")));
            if (s.hasKey("Item")) held[i] = ItemStack.loadItemStackFromNBT(s.getCompoundTag("Item"));
            if (s.hasKey("Tank")) tank[i] = FluidStack.loadFluidStackFromNBT(s.getCompoundTag("Tank"));
        }
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (!server()) return;
        enter(null);
        AdnNets.HERE.remove(this);
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        t.setTag("Shelves", shelves());
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        shelves(t.getTagList("Shelves", 10));
    }
}
