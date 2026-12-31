package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fluids.FluidStack;

/**
 * 2.25.0: what one barrel, or all the barrels of one channel, hold, for an Arcane Dimensional Network they are part of. It
 * goes by the barrel's own rules (its lock, the amount to keep, void overflow), always straight on the barrel's store, so
 * whoever else uses the barrel sees the same. The network hears of changes at most every 10 ticks and asks nothing.
 */
public final class OuterStore implements BarrelStore.Watcher {

    public static final int ITEM = 0, FLUID = 1, ESSENTIA = 2;

    /** Counts channels made and removed: a network looks at its channels again when it moved. */
    static int channels;
    /** Counts controllers loaded. */
    static long loads;

    public final int kind;
    /** Stores that ME networks must not list just now: a network that has them itself is counting. */
    private static Set<Object> hidden;

    /** Hides these (null: none); returns what was hidden before, to be put back. */
    public static Set<Object> hide(Set<Object> stores) {
        Set<Object> was = hidden;
        hidden = stores;
        return was;
    }

    static boolean hides(Object store) {
        return hidden != null && hidden.contains(store);
    }

    static boolean hiding() {
        return hidden != null && !hidden.isEmpty();
    }

    private final BarrelStore item;
    private final TankStore tank;
    private Runnable listener;

    private OuterStore(Object store) {
        item = store instanceof BarrelStore ? (BarrelStore) store : null;
        tank = item == null ? (TankStore) store : null;
        kind = item != null ? ITEM : tank.kind == BlockTankBarrel.FLUID ? FLUID : ESSENTIA;
    }

    /** The store itself: the same one for every barrel of a channel. */
    public Object store() {
        return item != null ? item : tank;
    }

    /** What it holds or is locked to ({@link ItemStack}, {@link FluidStack}, Thaumcraft's Aspect), the same object until that changes; null when empty. */
    public Object raw() {
        return item != null ? item.item : tank.what;
    }

    /** As {@link #raw}, an aspect as its tag. */
    public Object what() {
        Object o = raw();
        return kind == ESSENTIA && o != null ? tank.tag() : o;
    }

    /** How much may be taken. */
    public long amount() {
        return item != null ? item.available(true) : tank.isEmpty() ? 0 : tank.amount;
    }

    /** Puts up to n more of what it holds in; returns how much went (with void overflow, all of it). */
    public long put(long n, boolean simulate) {
        if (raw() == null || n <= 0) return 0;
        if (item != null) return item.insert(item.item, n, simulate);
        long fits = Math.min(n, tank.room());
        if (!simulate && fits > 0) {
            tank.amount += fits;
            tank.changed();
        }
        return tank.voidOverflow ? n : fits;
    }

    /** It destroys what doesn't fit. */
    public boolean voids() {
        return item != null ? item.voidOverflow : tank.voidOverflow;
    }

    /** How much more there really is room for. */
    public long space() {
        if (raw() == null) return 0;
        return item == null ? tank.room() : item.creative ? 0 : Math.max(0, item.capacity() - item.count);
    }

    /** Takes up to n out; returns how much. */
    public long take(long n, boolean simulate) {
        long k = Math.min(n, amount());
        if (k <= 0 || simulate) return Math.max(0, k);
        if (item != null) return item.take(k);
        tank.amount -= k;
        tank.changed();
        return k;
    }

    public void listen(Runnable r) {
        listener = r;
        if (item != null) item.watchers.add(this);
        else tank.watchers.add(this);
    }

    public void leave() {
        listener = null;
        if (item != null) item.watchers.remove(this);
        else tank.watchers.remove(this);
    }

    @Override
    public void storeChanged() {
        if (listener != null) listener.run();
    }

    // ---- which there are -----------------------------------------------------------------------------------------------------

    public static int channelsVersion() {
        return channels;
    }

    /** How the network remembers a channel. */
    public static String id(int kind, String name) {
        return kind + "|" + name.toLowerCase(Locale.ROOT);
    }

    /** A team's channels: {id, name, what it holds, barrels}. */
    public static List<Object[]> list(String scope) {
        List<Object[]> out = new ArrayList<>();
        BarrelChannels b = BarrelChannels.get();
        TankChannels t = TankChannels.get();
        if (b != null) for (BarrelChannels.Channel c : b.of(scope)) out.add(new Object[] { id(ITEM, c.name), c.name,
            c.store.item == null ? "nothing" : c.store.item.getDisplayName(), c.barrels() });
        if (t != null) for (int kind : new int[] { BlockTankBarrel.FLUID, BlockTankBarrel.ESSENTIA }) for (TankChannels.Channel c : t.of(kind, scope))
            out.add(new Object[] { id(kind == BlockTankBarrel.FLUID ? FLUID : ESSENTIA, c.name), c.name, c.store.name(), c.barrels() });
        return out;
    }

    /** Adds the stores of a team's channels: all of them, or those named by their id. */
    public static void channels(String scope, boolean all, Set<String> ids, Set<Object> to) {
        BarrelChannels b = BarrelChannels.get();
        TankChannels t = TankChannels.get();
        if (b != null) for (BarrelChannels.Channel c : b.channels.values()) if (c.scope.equals(scope) && (all || ids.contains(id(ITEM, c.name)))) to.add(c.store);
        if (t != null) for (TankChannels.Channel c : t.channels.values())
            if (c.scope.equals(scope) && (all || ids.contains(id(c.kind == BlockTankBarrel.FLUID ? FLUID : ESSENTIA, c.name)))) to.add(c.store);
    }

    public static boolean isController(TileEntity te) {
        return te instanceof TileBarrelController || te instanceof TileTankController;
    }

    /** Moves when barrels anywhere come, go or change channel. */
    public static long topology() {
        return TileBarrelController.topology + TileTankController.topology + loads;
    }

    /** Adds the stores of the barrels a controller reaches. */
    public static void controller(TileEntity te, Set<Object> to) {
        if (te instanceof TileBarrelController) {
            ((TileBarrelController) te).network();
            to.addAll(((TileBarrelController) te).stores);
        } else if (te instanceof TileTankController) {
            ((TileTankController) te).network();
            for (TileTankBarrel b : ((TileTankController) te).stores) if (!b.isInvalid()) to.add(b.store());
        }
    }

    /** Links a barrel to a channel, as its menu does; null when done, else why not. */
    public static String link(TileEntity barrel, String scope, String name) {
        return barrel instanceof TileBarrel ? BarrelChannels.get()
            .join((TileBarrel) barrel, scope, name)
            : TankChannels.get()
                .join((TileTankBarrel) barrel, scope, name);
    }

    /** The store a barrel uses now. */
    public static OuterStore at(TileEntity barrel) {
        return of(barrel instanceof TileBarrel ? ((TileBarrel) barrel).store() : ((TileTankBarrel) barrel).store());
    }

    /** Its lock, for tests: with something in it, as its menu sets it. */
    public void rules(boolean locked, boolean voids, long keep) {
        if (item != null) {
            item.keep = keep;
            item.voidOverflow = voids;
            item.setLocked(locked);
        } else {
            tank.voidOverflow = voids;
            tank.setLocked(locked);
        }
    }

    /** An empty set of stores (each counts once, whatever it holds). */
    public static Set<Object> set() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    public static OuterStore of(Object store) {
        return new OuterStore(store);
    }
}
