package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

/**
 * 2.17.0: what a fluid or essentia barrel holds, as {@link BarrelStore} is for items: one fluid or one aspect and how
 * much, up to a capacity, with its settings (locked: it keeps its fluid or aspect when empty; void overflow: full, it
 * still takes it and destroys it). An unlinked barrel has its own; linked barrels share their channel's
 * ({@link TankChannels}). The barrels showing it are told of changes at most every 10 ticks ({@link BarrelSync}).
 */
public final class TankStore {

    /** {@link BlockTankBarrel#FLUID} or {@link BlockTankBarrel#ESSENTIA}. */
    final int kind;
    /**
     * The fluid ({@link FluidStack}, its amount unused) or the aspect (Thaumcraft's Aspect: an Object here, so this class
     * loads without Thaumcraft) it holds or is locked to; null when it holds nothing.
     */
    Object what;
    long amount;
    /** Capacity in a tier's "stacks" (the owner sets it: a barrel's tier, or the sum of a channel's barrels). */
    long stacks = BarrelTier.STACKS[0];
    boolean locked, voidOverflow;
    /** Loaded barrels showing it (server). */
    final List<TileTankBarrel> viewers = new ArrayList<>(1);
    /** Told with the barrels (2.25.0: an Arcane Dimensional Network's view, {@link OuterStore}). */
    final List<BarrelStore.Watcher> watchers = new ArrayList<>(0);
    /** Told when it changes (a channel marks its saved data dirty; a barrel its chunk). */
    Runnable onChange;
    /** Changed since the barrels showing it were last told. */
    boolean dirty;

    TankStore(int kind) {
        this.kind = kind;
    }

    /** What one "stack" holds: 1,000 mB of fluid (a bucket), 8 essentia (a phial). */
    static long perStack(int kind) {
        return kind == BlockTankBarrel.FLUID ? 1000 : 8;
    }

    long capacity() {
        long per = perStack(kind);
        return stacks >= Long.MAX_VALUE / per ? Long.MAX_VALUE : stacks * per;
    }

    /** How much more fits. */
    long room() {
        return Math.max(0, capacity() - amount);
    }

    boolean isEmpty() {
        return what == null || amount <= 0;
    }

    /** Whether two fluids (with their tags) or aspects are the same. */
    static boolean same(Object a, Object b) {
        if (a instanceof FluidStack) return b instanceof FluidStack && ((FluidStack) a).isFluidEqual((FluidStack) b);
        return a == b;
    }

    static Object copy(Object what) {
        return what instanceof FluidStack ? ((FluidStack) what).copy() : what;
    }

    /** The fluid's or aspect's name (server: messages, logs, the menu's channel list). */
    String name() {
        if (what == null) return "nothing";
        return kind == BlockTankBarrel.FLUID ? ((FluidStack) what).getLocalizedName() : Tc.name(what);
    }

    /** The tag of the aspect it holds. */
    String tag() {
        return what == null ? null : Tc.tag(what);
    }

    /** A comparator's level: 0 when empty, 1 to 15 by how full. */
    int comparator() {
        long cap = capacity();
        if (amount <= 0 || cap <= 0) return 0;
        return 1 + (int) Math.min(14, (double) amount / cap * 14);
    }

    /** After every change (server): saved, and the barrels showing it told (at most every 10 ticks). */
    void changed() {
        if (amount <= 0) {
            amount = 0;
            if (!locked) what = null;
        }
        if (onChange != null) onChange.run();
        show();
    }

    /** The barrels showing it are told at the next 10th tick. */
    void show() {
        if (dirty) return;
        dirty = true;
        BarrelSync.tankChanged(this);
    }

    void setLocked(boolean on) {
        if (on && what == null) return; // a lock keeps what it holds
        locked = on;
        changed();
    }

    /** Settings (not contents) from another store. */
    void copySettings(TankStore o) {
        locked = o.locked;
        voidOverflow = o.voidOverflow;
    }

    void clear() {
        what = null;
        amount = 0;
        locked = false;
    }

    // ---- saving ----------------------------------------------------------------------------------------------------

    void writeWhat(NBTTagCompound t) {
        if (what == null) return;
        if (kind == BlockTankBarrel.FLUID) t.setTag("Fluid", ((FluidStack) what).writeToNBT(new NBTTagCompound()));
        else t.setString("Aspect", Tc.tag(what));
    }

    void readWhat(NBTTagCompound t) {
        if (kind == BlockTankBarrel.FLUID) {
            FluidStack f = t.hasKey("Fluid", 10) ? FluidStack.loadFluidStackFromNBT(t.getCompoundTag("Fluid")) : null;
            if (f != null) f.amount = 1000;
            what = f;
        } else what = t.hasKey("Aspect") ? Tc.aspect(t.getString("Aspect")) : null;
    }

    NBTTagCompound write(NBTTagCompound t) {
        writeWhat(t);
        if (amount > 0) t.setLong("Amount", amount);
        if (locked) t.setBoolean("Locked", true);
        if (voidOverflow) t.setBoolean("Void", true);
        return t;
    }

    void read(NBTTagCompound t) {
        readWhat(t);
        amount = what != null ? Math.max(0, t.getLong("Amount")) : 0;
        locked = t.getBoolean("Locked") && what != null;
        voidOverflow = t.getBoolean("Void");
    }

    /** Only loaded with Thaumcraft (essentia barrels exist only then). */
    private static final class Tc {

        static Object aspect(String tag) {
            return thaumcraft.api.aspects.Aspect.getAspect(tag);
        }

        static String tag(Object aspect) {
            return ((thaumcraft.api.aspects.Aspect) aspect).getTag();
        }

        static String name(Object aspect) {
            return ((thaumcraft.api.aspects.Aspect) aspect).getName();
        }
    }
}
