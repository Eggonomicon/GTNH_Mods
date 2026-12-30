package com.valier.tweaks.machine;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.tweaks.pipe.TeamScope;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * 2.24.0: the block behind a Fold Anchor, reached through any Fold Mirror of the same name and team. Pipes, hoppers and storage buses at a
 * mirror use that block's own slots and tanks; nothing is ever held on the way. The anchor pays, once a second and only for mirrors
 * somebody used in it. Neither loads land: where the block isn't loaded, its mirrors are empty.
 */
public final class TileFold extends TileSoloMachine {

    /** A third of what GregTech's takes. */
    static final double SHARE = .32;
    static final int SECOND = 20;
    /** Ticks' worth of magic a mirror's second takes: it does no hard work. */
    static final int STRAIN = 4;
    private static final int[] NONE = {};
    private static final FluidTankInfo[] NO_TANKS = {};
    private static final Map<String, WeakReference<TileFold>> ANCHORS = new HashMap<>();

    String note = "Name it under Tags";
    private TileFold anchor;
    private int wait;
    /** A mirror: its anchor can pay; somebody used it since the last bill. An anchor: a mirror paid since the last look. */
    private boolean open, asked;
    /** The name an anchor is known by, and the one a mirror opened to: another name counts at once. */
    private String listed;
    /** The block behind an anchor stands on land its owner may use. */
    private boolean mine;
    private double bill;
    /** Goods pass through one mirror at a time: a ring of folds ends here. */
    private static boolean busy;

    public static void register() {
        GameRegistry.registerTileEntity(TileFold.class, "valiertweaks.fold");
    }

    private boolean mirror() {
        return kind() == SoloKind.TESSERACT_TERMINAL;
    }

    private String key() {
        String name = tags[TAG_IN] == null ? "" : tags[TAG_IN].trim().toLowerCase(java.util.Locale.ROOT);
        return name.isEmpty() || owner == null ? null : TeamScope.of(owner) + "|" + name;
    }

    private boolean here() {
        return !isInvalid() && !unloaded && worldObj != null && worldObj.blockExists(xCoord, yCoord, zCoord) && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this;
    }

    /** Another name counts at once, not a second later. */
    @Override
    void setTag(int i, String s) {
        super.setTag(i, s);
        open = false;
        listed = null;
        wait = 0;
        ANCHORS.values().removeIf(r -> r.get() == null || r.get() == this);
    }

    /** The block an anchor stands with its back to. */
    private TileEntity behind() {
        if (!mine) return null;
        ForgeDirection f = ForgeDirection.getOrientation(facing ^ 1);
        int x = xCoord + f.offsetX, y = yCoord + f.offsetY, z = zCoord + f.offsetZ;
        if (!worldObj.blockExists(x, y, z)) return null;
        TileEntity te = worldObj.getTileEntity(x, y, z);
        return te == null || te instanceof TileFold || te.isInvalid() || !(te instanceof IInventory || te instanceof IFluidHandler) ? null : te;
    }

    /** Called by its work each tick; looks round once a second. */
    void fold() {
        if (--wait > 0) return;
        wait = SECOND;
        double eu20 = 0;
        ForgeDirection back = ForgeDirection.getOrientation(facing ^ 1);
        mine = mirror() || owner != null && TeamScope.mayMine(owner, worldObj, xCoord + back.offsetX, zCoord + back.offsetZ);
        if (!mirror()) {
            String k = key();
            WeakReference<TileFold> r = k == null ? null : ANCHORS.get(k);
            TileFold other = r == null ? null : r.get();
            listed = null;
            if (k == null) note = "Name it under Tags";
            else if (other != null && other != this && other.here() && k.equals(other.key())) note = "Another anchor has this name";
            else {
                if (other != this) ANCHORS.put(k, new WeakReference<>(this));
                listed = k;
                note = !mine ? "That land isn't yours" : behind() == null ? "Nothing to reach behind it" : bill > 0 ? "In use" : "Ready";
            }
            eu20 = bill;
            bill = 0;
        } else {
            String k = key();
            WeakReference<TileFold> r = k == null ? null : ANCHORS.get(k);
            anchor = r == null ? null : r.get();
            if (anchor != null && (!anchor.here() || !k.equals(anchor.key()))) anchor = null;
            boolean was = asked;
            asked = false;
            open = false;
            if (k == null) note = "Name it under Tags";
            else if (anchor == null) note = "No loaded anchor has this name";
            else {
                boolean cross = anchor.worldObj.provider.dimensionId != worldObj.provider.dimensionId;
                if (cross && !TesseractWork.crosses(anchor.worldObj.provider.dimensionId, worldObj.provider.dimensionId)) note = "Not from that dimension";
                else if (!anchor.allowed() || !allowed()) note = "Switched off";
                else if (!anchor.charge(cross, was)) note = "The anchor needs power";
                else {
                    open = true;
                    listed = k;
                    note = anchor.behind() == null ? "Nothing behind the anchor" : was ? "In use" : "Ready";
                    if (was) eu20 = 1;
                }
            }
        }
        status = eu20 > 0 ? RUNNING : IDLE;
        if (eu20 <= 0) {
            level = 0;
            onMagic = false;
        }
        used = mirror() ? 0 : eu20 / SECOND;
    }

    /** A mirror's second: true when there is power for it. It is paid only when the mirror was used. */
    private boolean charge(boolean cross, boolean real) {
        int lvl = PowerRules.boost(overclock, charge, drain(overclock) * STRAIN);
        double cost = TesseractWork.theirs(cross) * SHARE * SECOND / (lvl + 1);
        if (eu < cost) return false;
        if (real) {
            eu -= cost;
            bill += cost;
            if (lvl > 0) charge -= drain(lvl) * STRAIN;
            level = lvl;
            onMagic = lvl > 0;
            saveSoon();
        }
        return true;
    }

    /** The far block, or null. Looked up anew each time, since land may unload between two calls. */
    private TileEntity far() {
        if (!mirror() || !open || busy || anchor == null || worldObj == null || worldObj.isRemote || !anchor.here() || !listed.equals(anchor.listed)) return null;
        TileEntity te = anchor.behind();
        if (te != null) asked = true;
        return te;
    }

    private IInventory items() {
        TileEntity te = far();
        return te instanceof IInventory ? (IInventory) te : null;
    }

    private IFluidHandler fluids() {
        TileEntity te = far();
        return te instanceof IFluidHandler ? (IFluidHandler) te : null;
    }

    private interface Ask<T, R> {

        R of(T t);
    }

    private static <T, R> R through(T t, R none, Ask<T, R> a) {
        if (t == null) return none;
        busy = true;
        try {
            return a.of(t);
        } finally {
            busy = false;
        }
    }

    // ---- the far block's slots ----------------------------------------------------------------------------------------------

    @Override
    public int getSizeInventory() {
        return through(items(), 0, IInventory::getSizeInventory);
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        return through(items(), null, t -> i < 0 || i >= t.getSizeInventory() ? null : t.getStackInSlot(i));
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        return through(items(), null, t -> i < 0 || i >= t.getSizeInventory() ? null : t.decrStackSize(i, n));
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        through(items(), null, t -> {
            if (i >= 0 && i < t.getSizeInventory()) t.setInventorySlotContents(i, s);
            return null;
        });
    }

    @Override
    public int getInventoryStackLimit() {
        return through(items(), 64, IInventory::getInventoryStackLimit);
    }

    @Override
    public void markDirty() {
        super.markDirty();
        if (worldObj != null && !worldObj.isRemote && mirror()) through(items(), null, t -> {
            t.markDirty();
            return null;
        });
    }

    @Override
    public boolean isItemValidForSlot(int i, ItemStack s) {
        return through(items(), false, t -> i >= 0 && i < t.getSizeInventory() && t.isItemValidForSlot(i, s));
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return through(items(), NONE, t -> {
            if (t instanceof ISidedInventory) return ((ISidedInventory) t).getAccessibleSlotsFromSide(side);
            int[] a = new int[t.getSizeInventory()];
            for (int i = 0; i < a.length; i++) a[i] = i;
            return a;
        });
    }

    @Override
    public boolean canInsertItem(int i, ItemStack s, int side) {
        return through(items(), false, t -> t instanceof ISidedInventory ? ((ISidedInventory) t).canInsertItem(i, s, side) : i < t.getSizeInventory() && t.isItemValidForSlot(i, s));
    }

    @Override
    public boolean canExtractItem(int i, ItemStack s, int side) {
        return through(items(), false, t -> !(t instanceof ISidedInventory) || ((ISidedInventory) t).canExtractItem(i, s, side));
    }

    // ---- its tanks ----------------------------------------------------------------------------------------------------------

    @Override
    public int fill(ForgeDirection from, FluidStack f, boolean real) {
        return through(fluids(), 0, t -> t.fill(from, f, real));
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack f, boolean real) {
        return through(fluids(), null, t -> t.drain(from, f, real));
    }

    @Override
    public FluidStack drain(ForgeDirection from, int max, boolean real) {
        return through(fluids(), null, t -> t.drain(from, max, real));
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid f) {
        return through(fluids(), false, t -> t.canFill(from, f));
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid f) {
        return through(fluids(), false, t -> t.canDrain(from, f));
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return through(fluids(), NO_TANKS, t -> t.getTankInfo(from));
    }

    // ---- the machine itself -------------------------------------------------------------------------------------------------

    @Override
    public int tier() {
        return Math.max(3, super.tier());
    }

    @Override
    double euCap() {
        return mirror() ? 0 : Math.max(65_536, volts() * 128);
    }

    @Override
    boolean valid(int slot, ItemStack s) {
        return !mirror() && slot >= IN + OUT && super.valid(slot, s);
    }

    @Override
    boolean pulls() {
        return false;
    }

    @Override
    void giveOut() {}

    @Override
    void pullTags() {
        if (!mirror()) pullMagic(TAG_MAGIC, null);
    }

    @Override
    public boolean inputEnergyFrom(ForgeDirection side) {
        return !mirror() && super.inputEnergyFrom(side);
    }

    @Override
    public long injectEnergyUnits(ForgeDirection side, long volts, long amps) {
        return mirror() ? 0 : super.injectEnergyUnits(side, volts, amps);
    }

    @Override
    public double room() {
        return mirror() ? 0 : super.room();
    }

    /** What is in the block itself, for its menu. */
    IInventory inside() {
        return new IInventory() {

            @Override
            public int getSizeInventory() {
                return slots.length;
            }

            @Override
            public ItemStack getStackInSlot(int i) {
                return i < 0 || i >= slots.length ? null : slots[i];
            }

            @Override
            public ItemStack decrStackSize(int i, int n) {
                return take(i, n);
            }

            @Override
            public ItemStack getStackInSlotOnClosing(int i) {
                return null;
            }

            @Override
            public void setInventorySlotContents(int i, ItemStack s) {
                put(i, s);
            }

            @Override
            public String getInventoryName() {
                return title();
            }

            @Override
            public boolean hasCustomInventoryName() {
                return true;
            }

            @Override
            public int getInventoryStackLimit() {
                return 64;
            }

            @Override
            public void markDirty() {
                saveSoon();
            }

            @Override
            public boolean isUseableByPlayer(EntityPlayer p) {
                return false;
            }

            @Override
            public void openInventory() {}

            @Override
            public void closeInventory() {}

            @Override
            public boolean isItemValidForSlot(int i, ItemStack s) {
                return valid(i, s);
            }
        };
    }
}
