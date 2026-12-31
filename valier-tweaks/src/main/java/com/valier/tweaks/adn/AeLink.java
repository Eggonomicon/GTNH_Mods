package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Future;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.storage.OuterStore;

import appeng.api.AEApi;
import appeng.api.config.AccessRestriction;
import appeng.api.config.Actionable;
import appeng.api.networking.GridFlags;
import appeng.api.networking.GridNotification;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridBlock;
import appeng.api.networking.IGridHost;
import appeng.api.networking.IGridNode;
import appeng.api.networking.crafting.ICraftingGrid;
import appeng.api.networking.crafting.ICraftingJob;
import appeng.api.networking.crafting.ICraftingLink;
import appeng.api.networking.crafting.ICraftingPatternDetails;
import appeng.api.networking.crafting.ICraftingPostPatternChangeListener;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.crafting.ICraftingProviderHelper;
import appeng.api.networking.crafting.ICraftingRequester;
import appeng.api.networking.events.MENetworkBootingStatusChange;
import appeng.api.networking.events.MENetworkCellArrayUpdate;
import appeng.api.networking.events.MENetworkCraftingPatternChange;
import appeng.api.networking.events.MENetworkEventSubscribe;
import appeng.api.networking.events.MENetworkPowerStatusChange;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.networking.security.MachineSource;
import appeng.api.networking.storage.IBaseMonitor;
import appeng.api.networking.storage.IStorageGrid;
import appeng.api.storage.ICellContainer;
import appeng.api.storage.IMEInventory;
import appeng.api.storage.IMEInventoryHandler;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.IMEMonitorHandlerReceiver;
import appeng.api.storage.StorageChannel;
import appeng.api.storage.data.AEStackTypeRegistry;
import appeng.api.storage.data.IAEStack;
import appeng.api.storage.data.IAEStackType;
import appeng.api.storage.data.IItemList;
import appeng.api.util.AECableType;
import appeng.api.util.AEColor;
import appeng.api.util.DimensionalCoord;
import appeng.me.cache.CraftingGridCache;
import appeng.me.storage.NetworkInventoryHandler;
import appeng.util.IterationCounter;
import appeng.util.Platform;

/**
 * An Astral Bridge's place in an ME network (only loaded with AE2). It needs no channel.
 * <p>
 * To the ME network it is a storage with all that the Arcane Dimensional Network holds itself, told of changes and never
 * asked every tick, and an interface with the recipes of all its Envoys. To the Arcane Dimensional Network it is a
 * {@link AdnNet.Joined}: what the ME network holds is read once, then only the kinds AE2 says have changed are looked at
 * again, never for more than about a thousandth of the server's time. What one side has from the other it never passes back.
 */
@SuppressWarnings({ "rawtypes", "unchecked" })
public final class AeLink implements AdnNet.Joined, AdnNet.Viewer, IGridBlock, IGridHost, ICellContainer, ICraftingProvider, ICraftingRequester,
    ICraftingPostPatternChangeListener {

    private static final int SOON = 4, PATTERNS = 20;

    private final TileBridge tile;
    private final AdnNet net;
    private final AdnNet.Place at;
    private final BaseActionSource source = new MachineSource(this);
    /** Items, fluids, essentia (null without Thaumic Energistics). */
    private final Side[] sides = new Side[AdnKey.KINDS];
    private IGridNode node;
    /** The ME network it is joined to now, or null; whether that one is told of ours; and why not. */
    private IGrid grid;
    private boolean given, up, bus, gone;
    private AeLink twin;
    private boolean look = true, makes, taught;
    private long taughtAt;
    /** What the ME network can make without us. */
    private Set<AdnKey> can = new HashSet<>();
    private final Map<Rite, ICraftingPatternDetails> patterns = new HashMap<>();
    private final Map<ICraftingPatternDetails, Rite> rites = new HashMap<>();
    /** Not before this tick: reading takes a thousandth of the time at most. */
    private long rest;
    /** For the tests: how long reading took in all. */
    static long spent;

    AeLink(TileBridge tile, AdnNet net) {
        this.tile = tile;
        this.net = net;
        at = AdnNets.place(tile);
        IAEStackType[] types = { AEStackTypeRegistry.getType(IAEStack.ST_ITEM), AEStackTypeRegistry.getType(IAEStack.ST_FLUID), AeEssentia.type() };
        for (int k = 0; k < sides.length; k++) if (types[k] != null) sides[k] = new Side(k, types[k]);
        net.joined.add(this);
        net.bridge(at, tile.does(TileBridge.USE));
        node = AEApi.instance()
            .createGridNode(this);
        node.loadFromNBT("node", tile.node);
        if (tile.owner != null) {
            int id = AEApi.instance()
                .registries()
                .players()
                .getID(new GameProfile(tile.owner, "Valier")); // AE2 goes by the UUID only
            if (id >= 0) node.setPlayerID(id);
        }
        node.updateState();
        again();
    }

    /** Its bridge is gone: for good, or till its chunk loads again. */
    void leave(boolean forGood) {
        gone = true;
        for (Job j : net.jobs.toArray(new Job[0])) {
            boolean asks = false;
            for (Job.Order o : j.orders) if (o.at.equals(at)) {
                if (forGood) asks = true;
                else {
                    o.saved = save(o);
                    if (o.ae instanceof Future) ((Future) o.ae).cancel(true);
                    o.ae = null;
                }
            }
            if (asks) j.cancel();
            else if (forGood && at.equals(j.home)) j.homeless();
        }
        part();
        net.joined.remove(this);
        AdnNets.asleep(this);
        net.bridge(at, forGood ? null : tile.does(TileBridge.USE));
        for (AdnNet.Joined j : net.joined) j.again();
        IGridNode n = node;
        node = null;
        if (n != null) n.destroy();
    }

    NBTTagCompound node() {
        NBTTagCompound t = new NBTTagCompound();
        if (node != null) node.saveToNBT("node", t);
        return t;
    }

    /** Its menu's switches or its priority changed. */
    void switched(boolean priority) {
        net.bridge(at, tile.does(TileBridge.USE));
        for (Side s : sides) if (s != null) {
            if (!tile.does(TileBridge.USE)) s.forget();
            else if (grid != null) s.all = true;
        }
        makes = true;
        if (priority && node != null) node.getGrid()
            .postEvent(new MENetworkCellArrayUpdate());
        recipes();
        again();
    }

    @Override
    public AdnNet.Place at() {
        return at;
    }

    // ---- which ME network --------------------------------------------------------------------------------------------------

    @Override
    public void again() {
        look = true;
        AdnNets.wake(this, AdnNets.now() + 1);
    }

    @Override
    public void recipes() {
        if (!taught) return; // it is told soon anyway, or there is no ME network
        taught = false;
        taughtAt = AdnNets.now() + PATTERNS;
        AdnNets.wake(this, taughtAt);
    }

    @MENetworkEventSubscribe
    public void power(MENetworkPowerStatusChange e) {
        again();
    }

    @MENetworkEventSubscribe
    public void booting(MENetworkBootingStatusChange e) {
        again();
    }

    @Override
    public void gridChanged() {
        again();
    }

    private void look() {
        look = false;
        if (node == null) return;
        IGrid g = node.getGrid();
        boolean now = g != null && node.isActive();
        if (now != up && g != null) g.postEvent(new MENetworkCellArrayUpdate()); // AE2 counts a storage while its node runs
        up = now;
        if (!now || !net.on()) g = null;
        twin = null;
        if (g != null) for (AdnNet.Joined j : net.joined) {
            if (j == this) break;
            if (((AeLink) j).grid == g) twin = (AeLink) j;
        }
        if (twin != null) g = null;
        if (g != grid) {
            part();
            if (g != null) join(g);
        }
        if (grid == null) return;
        bus = AdnAe.heardBy(loom(), grid);
        boolean give = tile.does(TileBridge.GIVE) && !bus;
        if (give != given) tell(give);
        for (AdnKey k : can) net.farMade(this, k, true); // another bridge that made it may have gone
    }

    private TileLoom loom() {
        TileAdn t = AdnNets.at(net.loom);
        return t instanceof TileLoom ? (TileLoom) t : null;
    }

    private void join(IGrid g) {
        grid = g;
        IStorageGrid st = g.getCache(IStorageGrid.class);
        for (Side s : sides) if (s != null) {
            s.monitor = st.getMEMonitor(s.type);
            if (s.monitor == null) continue;
            s.monitor.addListener(s, g);
            s.all = true;
        }
        ((CraftingGridCache) g.getCache(ICraftingGrid.class)).addPostPatternChangeListeners(this);
        makes = true;
        taught = false;
        taughtAt = AdnNets.now() + SOON;
        net.arrived(at);
    }

    private void part() {
        if (grid == null) return;
        IGrid was = grid;
        boolean here = node != null && node.getGrid() == was;
        if (given && here) tell(false);
        net.viewers.remove(this);
        given = false;
        grid = null;
        for (Side s : sides) if (s != null && s.monitor != null) {
            s.monitor.removeListener(s);
            s.monitor = null;
            s.forget();
        }
        ((CraftingGridCache) was.getCache(ICraftingGrid.class)).removePostPatternChangeListeners(this);
        for (AdnKey k : can) net.farMade(this, k, false);
        can = new HashSet<>();
        taught = true;
        if (here) was.postEvent(new MENetworkCraftingPatternChange(this, node));
        net.lost(at);
        for (AdnNet.Joined j : net.joined) if (j != this) j.again();
    }

    @Override
    public long work(long tick) {
        if (look) look();
        if (grid == null) return Long.MAX_VALUE;
        if (!taught && tick >= taughtAt) {
            taught = true;
            grid.postEvent(new MENetworkCraftingPatternChange(this, node));
        }
        if (tick >= rest) {
            long t0 = System.nanoTime(), until = t0 + 500_000;
            boolean read = makes;
            if (makes) makes();
            if (tile.does(TileBridge.USE)) for (Side s : sides) if (s != null && s.monitor != null && System.nanoTime() < until) read |= s.read(until);
            if (read) {
                long ns = System.nanoTime() - t0;
                spent += ns;
                rest = tick + Math.max(SOON, ns / 50_000);
            }
        }
        long next = taught ? Long.MAX_VALUE : taughtAt;
        if (makes) next = Math.min(next, Math.max(tick + 1, rest));
        for (Side s : sides) if (s != null && s.waits()) next = Math.min(next, Math.max(tick + 1, rest));
        return look ? tick + 1 : next;
    }

    /** What the menu says of it. */
    NBTTagCompound describe() {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("State", node == null || node.getGrid() == null || node.getConnections()
            .isEmpty() ? "No ME cable touches it."
                : !up ? "That ME network has no power." : !net.on() ? "This network has no Astral Loom."
                    : twin != null ? "The bridge at " + twin.at + " joins these two." : grid == null ? "Joining.." : "");
        if (grid == null) return t;
        t.setBoolean("Bus", bus);
        for (Side s : sides) if (s != null) t.setInteger("Kinds" + s.kind, s.seen.size());
        t.setInteger("Can", can.size());
        t.setInteger("Offers", tile.does(TileBridge.OFFER) ? rites.size() : 0);
        return t;
    }

    // ---- what is held here, told to the ME network -------------------------------------------------------------------------

    private void tell(boolean now) {
        IStorageGrid st = grid.getCache(IStorageGrid.class);
        if (now) {
            net.flush();
            for (List<AdnNet.Entry> l : net.lists) for (AdnNet.Entry e : l) e.told = e.own();
            net.viewers.add(this);
        } else net.viewers.remove(this);
        given = now;
        for (Side s : sides) if (s != null) {
            List<IAEStack> ch = new ArrayList<>();
            for (AdnNet.Entry e : net.lists[s.kind]) if (e.told > 0) s.add(ch, e, now ? e.told : -e.told);
            if (!ch.isEmpty()) st.postAlterationOfStoredItems(s.type, (Iterable) ch, source);
        }
    }

    @Override
    public void changed(List<AdnNet.Entry> now) {
        if (grid == null || !given) return;
        IStorageGrid st = grid.getCache(IStorageGrid.class);
        for (Side s : sides) if (s != null) {
            List<IAEStack> ch = null;
            for (AdnNet.Entry e : now) if (e.key.kind == s.kind && e.own() != e.told) s.add(ch == null ? ch = new ArrayList<>() : ch, e, e.own() - e.told);
            if (ch != null) st.postAlterationOfStoredItems(s.type, (Iterable) ch, source);
        }
    }

    @Override
    public void reset() {}

    @Override
    public List<IMEInventoryHandler> getCellArray(IAEStackType<?> type) {
        for (Side s : sides) if (s != null && s.type == type) return Collections.singletonList(s);
        return Collections.emptyList();
    }

    @Override
    public List<IMEInventoryHandler> getCellArray(StorageChannel c) {
        return getCellArray(AEStackTypeRegistry.getType(c == StorageChannel.ITEMS ? IAEStack.ST_ITEM : IAEStack.ST_FLUID));
    }

    @Override
    public int getPriority() {
        return tile.priority;
    }

    @Override
    public void saveChanges(IMEInventory inv) {}

    // ---- what the ME network holds, counted here ---------------------------------------------------------------------------

    private static final class Held {

        final AdnKey key;
        long n;
        int round;

        Held(AdnKey key) {
            this.key = key;
        }
    }

    /** Items, fluids or essentia: the ME network's storage that is this network, and the ear at the ME network's own. */
    private final class Side implements IMEInventoryHandler<IAEStack>, IMEMonitorHandlerReceiver<IAEStack> {

        final int kind;
        final IAEStackType type;
        IMEMonitor monitor;
        final Map<IAEStack, Held> seen = new HashMap<>();
        private Set<IAEStack> dirty = new HashSet<>();
        boolean all;
        private int round;

        Side(int kind, IAEStackType type) {
            this.kind = kind;
            this.type = type;
        }

        boolean waits() {
            return monitor != null && tile.does(TileBridge.USE) && (all || !dirty.isEmpty());
        }

        private void add(List<IAEStack> to, AdnNet.Entry e, long n) {
            IAEStack a = AdnAe.stack(e, n);
            if (a != null) to.add(a);
        }

        IAEStack stack(AdnKey k, long n) {
            AdnNet.Entry e = net.entry(k);
            return AdnAe.stack(e != null ? e : new AdnNet.Entry(k, 0), n);
        }

        // Hearing of changes: only which kinds, the amounts are looked up

        @Override
        public boolean isValid(Object token) {
            return monitor != null && token == grid;
        }

        @Override
        public void postChange(IBaseMonitor<IAEStack> m, Iterable<IAEStack> change, BaseActionSource src) {
            if (all || !tile.does(TileBridge.USE) || src instanceof MachineSource && ((MachineSource) src).via == AeLink.this) return;
            boolean none = dirty.isEmpty();
            for (IAEStack s : change) if (s != null) dirty.add(s);
            if (none && !dirty.isEmpty()) AdnNets.wake(AeLink.this, Math.max(rest, AdnNets.now() + 1));
        }

        @Override
        public void onListUpdate() {
            all = true; // storages came or went, maybe also a storage bus on our own Loom
            again();
        }

        void forget() {
            for (Held h : seen.values()) net.away(h.key, -h.n);
            seen.clear();
            dirty.clear();
        }

        /** So many of s are there now. */
        private Held held(IAEStack s, long n) {
            Held h = seen.get(s);
            if (h == null) {
                AdnKey k = n <= 0 ? null : AdnAe.key(s);
                if (k == null) return null;
                IAEStack own = s.copy();
                seen.put(own, h = new Held(k.kept()));
            }
            if (n != h.n) {
                long by = n - h.n;
                h.n = n;
                net.away(h.key, by);
            }
            if (n <= 0) seen.remove(s);
            return h;
        }

        private void moved(IAEStack s, long by) {
            Held h = seen.get(s);
            held(s, Math.max(0, (h == null ? 0 : h.n) + by));
        }

        /** Looks up what changed, or reads it all; with our own networks silent. */
        boolean read(long until) {
            if (!all && dirty.isEmpty()) return false;
            IMEInventoryHandler h = grid == null ? null : handler();
            if (h == null) return false;
            // Another ME network behind a bus, or many changes at once: the whole list costs less than each by itself
            boolean whole = all || dirty.size() > 256 || beyond(h);
            net.out = true;
            Set<Object> was = OuterStore.hide(net.links.keySet());
            try {
                if (whole) {
                    all = false;
                    dirty.clear();
                    round++;
                    IItemList<IAEStack> now = h.getAvailableItems(type.createList(), IterationCounter.fetchNewId());
                    for (IAEStack s : now) {
                        if (s.getStackSize() <= 0) continue;
                        Held x = held(s, s.getStackSize());
                        if (x != null) x.round = round;
                    }
                    for (IAEStack s : seen.keySet()
                        .toArray(new IAEStack[0])) if (seen.get(s).round != round) held(s, 0);
                } else {
                    java.util.Iterator<IAEStack> it = dirty.iterator();
                    while (it.hasNext() && System.nanoTime() < until) {
                        IAEStack s = it.next(), now = h.getAvailableItem(s, IterationCounter.fetchNewId());
                        it.remove();
                        held(s, now == null ? 0 : now.getStackSize());
                    }
                }
            } finally {
                net.out = false;
                OuterStore.hide(was);
            }
            return true;
        }

        private IMEInventoryHandler handler() {
            return ((appeng.me.cache.NetworkMonitor) monitor).getHandler();
        }

        private boolean beyond(IMEInventoryHandler h) {
            if (h instanceof NetworkInventoryHandler) for (Object o : ((NetworkInventoryHandler) h).getHandlers()) if (((IMEInventoryHandler) o).getExternalNetworkInventory() != null) return true;
            return false;
        }

        long take(AdnKey k, long n) {
            IAEStack want = monitor == null ? null : stack(k, n);
            if (want == null) return 0;
            net.out = true;
            IAEStack got;
            try {
                got = monitor.extractItems(want, Actionable.MODULATE, source);
            } finally {
                net.out = false;
            }
            long q = got == null ? 0 : got.getStackSize();
            moved(want, -q);
            if (q < n) unsure(want);
            return q;
        }

        long put(AdnKey k, long n, boolean simulate, boolean counted) {
            IAEStack s = monitor == null ? null : stack(k, n);
            if (s == null) return 0;
            net.out = true;
            IAEStack left;
            try {
                left = monitor.injectItems(s.copy(), simulate ? Actionable.SIMULATE : Actionable.MODULATE, source);
            } finally {
                net.out = false;
            }
            long q = n - (left == null ? 0 : left.getStackSize());
            if (simulate || q <= 0) return Math.max(0, q);
            if (counted) moved(s, q);
            unsure(s); // a crafting CPU may have had it, or a cell that destroys
            return q;
        }

        private void unsure(IAEStack s) {
            if (all || !tile.does(TileBridge.USE)) return;
            dirty.add(s);
            AdnNets.wake(AeLink.this, Math.max(rest, AdnNets.now() + 1));
        }

        // The ME network's storage that is this network

        private boolean answers() {
            return given && !net.out && net.on();
        }

        @Override
        public IAEStack injectItems(IAEStack in, Actionable mode, BaseActionSource src) {
            AdnKey k = in == null || !answers() ? null : AdnAe.key(in);
            long q = k == null ? 0 : net.insertOwn(k, in.getStackSize(), mode == Actionable.SIMULATE);
            if (q <= 0) return in;
            if (q >= in.getStackSize()) return null;
            IAEStack left = in.copy();
            left.setStackSize(in.getStackSize() - q);
            return left;
        }

        @Override
        public IAEStack extractItems(IAEStack want, Actionable mode, BaseActionSource src) {
            AdnKey k = want == null || !answers() ? null : AdnAe.key(want);
            long q = k == null ? 0 : net.takeOwn(k, want.getStackSize(), mode == Actionable.SIMULATE);
            if (q <= 0) return null;
            IAEStack out = want.copy();
            out.setStackSize(q);
            return out;
        }

        @Override
        public IItemList getAvailableItems(IItemList out) {
            if (answers()) for (AdnNet.Entry e : net.lists[kind]) {
                IAEStack a = e.own() <= 0 ? null : AdnAe.stack(e, e.own());
                if (a != null) out.add(a);
            }
            return out;
        }

        @Override
        public IAEStack getAvailableItem(IAEStack want, int iteration) {
            AdnKey k = want == null || !answers() ? null : AdnAe.key(want);
            long n = k == null ? 0 : net.own(k);
            if (n <= 0) return null;
            IAEStack a = want.copy();
            a.setStackSize(n);
            return a;
        }

        @Override
        public boolean isPrioritized(IAEStack s) {
            return getAvailableItem(s, 0) != null;
        }

        @Override
        public boolean canAccept(IAEStack s) {
            AdnKey k = s == null || !answers() ? null : AdnAe.key(s);
            return k != null && net.insertOwn(k, 1, true) > 0;
        }

        @Override
        public StorageChannel getChannel() {
            return kind == AdnKey.ITEM ? StorageChannel.ITEMS : kind == AdnKey.FLUID ? StorageChannel.FLUIDS : null;
        }

        @Override
        public IAEStackType getStackType() {
            return type;
        }

        @Override
        public AccessRestriction getAccess() {
            return AccessRestriction.READ_WRITE;
        }

        @Override
        public int getPriority() {
            return tile.priority;
        }

        @Override
        public int getSlot() {
            return 0;
        }

        @Override
        public boolean validForPass(int pass) {
            return true;
        }
    }

    @Override
    public long take(AdnKey k, long n) {
        Side s = sides[k.kind];
        return s == null || !tile.does(TileBridge.USE) ? 0 : s.take(k, n);
    }

    @Override
    public long put(AdnKey k, long n, boolean simulate) {
        Side s = sides[k.kind];
        return s == null || !tile.does(TileBridge.USE) ? 0 : s.put(k, n, simulate, true);
    }

    /** A crafting CPU that waits for it has it first; what the ME network has no room for may stay here, if it sees this network. */
    @Override
    public long bring(AdnKey k, long n) {
        Side s = sides[k.kind];
        long q = s == null ? 0 : s.put(k, n, false, tile.does(TileBridge.USE));
        return q < n && given ? q + net.storeOwn(k, n - q) : q;
    }

    // ---- our Envoys' recipes, ordered by the ME network --------------------------------------------------------------------

    private boolean offers() {
        return grid != null && tile.does(TileBridge.OFFER) && net.on();
    }

    @Override
    public void provideCrafting(ICraftingProviderHelper h) {
        rites.clear();
        if (!offers()) return;
        Collection<Rite> now = net.rites();
        patterns.keySet()
            .retainAll(now);
        for (Rite r : now) {
            ICraftingPatternDetails d = patterns.get(r);
            if (d == null) {
                d = pattern(r);
                if (d == null) continue;
                patterns.put(r, d);
            }
            if (rites.putIfAbsent(d, r) == null) h.addCraftingOption(this, d);
        }
    }

    /** A recipe as AE2 knows it: an encoded processing pattern. Null for one that gives back what it takes. */
    private ICraftingPatternDetails pattern(Rite r) {
        for (AdnKey i : r.in) if (r.back(i) > 0) return null;
        NBTTagCompound t = new NBTTagCompound();
        NBTTagList in = list(r.in, r.need), out = list(r.out, r.make);
        if (in == null || out == null) return null;
        t.setTag("in", in);
        t.setTag("out", out);
        t.setBoolean("crafting", false);
        t.setBoolean("substitute", false);
        t.setBoolean("beSubstitute", false);
        ItemStack p = AEApi.instance()
            .definitions()
            .items()
            .encodedUltimatePattern()
            .maybeStack(1)
            .orNull();
        if (p == null) return null;
        p.setTagCompound(t);
        try {
            return ((appeng.api.implementations.ICraftingPatternItem) p.getItem()).getPatternForItem(p, tile.getWorldObj());
        } catch (RuntimeException e) {
            ValierTweaks.LOG.warn("Astral Bridge at {}: AE2 can't read the recipe for {}", at, r.makes()
                .title(), e);
            return null;
        }
    }

    private NBTTagList list(AdnKey[] k, long[] n) {
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < k.length; i++) {
            IAEStack s = sides[k[i].kind] == null ? null : sides[k[i].kind].stack(k[i], n[i]);
            if (s == null) return null;
            l.appendTag(Platform.writeStackNBT(s, new NBTTagCompound(), true));
        }
        return l;
    }

    /** AE2 hands over the ingredients of one craft: an Envoy's job from here on, and its products go back to AE2. */
    @Override
    public boolean pushPattern(ICraftingPatternDetails d, InventoryCrafting table) {
        Rite r = offers() ? rites.get(d) : null;
        if (r == null) return false;
        int at = net.envoys(r)
            .size();
        if (at == 0) return false;
        for (Job j : net.jobs) if (this.at.equals(j.home) && !j.tasks.isEmpty() && j.tasks.get(0).rite.equals(r) && j.tasks.get(0).left >= 1024L * at) return false;
        Job.order(net, this.at, r);
        return true;
    }

    @Override
    public boolean isBusy() {
        return !offers();
    }

    @Override
    public ItemStack getCrafterIcon() {
        return getMachineRepresentation();
    }

    // ---- the ME network's recipes, ordered from here -----------------------------------------------------------------------

    @Override
    public void onPostPatternChange() {
        makes = true;
        AdnNets.wake(this, Math.max(rest, AdnNets.now() + 1));
    }

    private void makes() {
        makes = false;
        Set<AdnKey> now = new HashSet<>();
        if (tile.does(TileBridge.ORDER)) {
            CraftingGridCache c = grid.getCache(ICraftingGrid.class);
            for (Map.Entry<IAEStack<?>, ImmutableList<ICraftingPatternDetails>> e : ((Map<IAEStack<?>, ImmutableList<ICraftingPatternDetails>>) (Map) c.getCraftingMultiPatterns()).entrySet()) {
                boolean theirs = false;
                for (ICraftingPatternDetails d : e.getValue()) if (!theirs) for (Object m : c.getMediums(d)) theirs |= m != this;
                AdnKey k = theirs ? AdnAe.key(e.getKey()) : null;
                if (k != null) now.add(k.kept());
            }
        }
        Set<AdnKey> was = can;
        can = now;
        for (AdnKey k : was) if (!now.contains(k)) net.farMade(this, k, false);
        for (AdnKey k : now) net.farMade(this, k, true);
    }

    @Override
    public int order(Job j, Job.Order o) {
        if (o.ae instanceof ICraftingLink) {
            ICraftingLink l = (ICraftingLink) o.ae;
            o.why = "";
            if (l.isDone()) return Job.Order.DONE;
            if (!l.isCanceled()) return Job.Order.WAITS;
            o.why = "it was stopped in the ME network";
            return Job.Order.STOPPED;
        }
        if (grid == null || !tile.does(TileBridge.ORDER)) {
            o.why = grid == null ? "its Astral Bridge has no running ME network" : "ordering is switched off at its Astral Bridge";
            o.next = AdnNets.now() + 40;
            return Job.Order.WAITS;
        }
        ICraftingGrid c = grid.getCache(ICraftingGrid.class);
        if (o.ae == null) {
            IAEStack s = sides[o.key.kind].stack(o.key, o.n);
            o.ae = c.beginCraftingJob(tile.getWorldObj(), grid, source, s, null);
            return Job.Order.WAITS;
        }
        Future<ICraftingJob> f = (Future<ICraftingJob>) o.ae;
        if (!f.isDone()) return Job.Order.WAITS;
        o.ae = null;
        ICraftingJob p;
        try {
            p = f.get();
        } catch (Exception e) {
            p = null;
        }
        String no = p == null ? "AE2 could not work it out" : p.isSimulation() ? lacks(p) : j.level() != null ? keeps(j, p) : null;
        if (no != null) {
            o.why = no;
            o.next = AdnNets.now() + 200;
            return Job.Order.LACKS;
        }
        ICraftingLink l = c.submitJob(p, this, null, false, source);
        if (l == null) {
            o.why = "no crafting CPU of the ME network is free and large enough";
            o.next = AdnNets.now() + 100;
        } else {
            o.ae = l;
            o.why = "";
            AdnNets.changed();
        }
        return Job.Order.WAITS;
    }

    private static IItemList<IAEStack<?>> plan(ICraftingJob p) {
        IItemList<IAEStack<?>> l = AEApi.instance()
            .storage()
            .createAEStackList();
        p.populatePlan(l);
        return l;
    }

    /** What the ME network has too little of. */
    private String lacks(ICraftingJob p) {
        for (IAEStack s : plan(p)) for (Side d : sides) if (d != null && d.type == s.getStackType() && s.getStackSize() > 0) {
            IAEStack have = d.handler()
                .getAvailableItem(s, IterationCounter.fetchNewId());
            long n = s.getStackSize() - (have == null ? 0 : have.getStackSize());
            if (n > 0) return "the ME network lacks " + String.format("%,d", n) + (d.kind == AdnKey.FLUID ? " mB " : " x ") + s.getDisplayName();
        }
        return "the ME network can't make so many now";
    }

    /** For what is kept in stock: null, or which kept amount it would use up. */
    private static String keeps(Job j, ICraftingJob p) {
        AdnNet n = j.level().net;
        if (n.levels.size() < 2 && !n.levels.containsKey(j.what)) return null;
        for (IAEStack s : plan(p)) {
            AdnKey k = s.getStackSize() <= 0 ? null : AdnAe.key(s);
            Level l = k == null ? null : n.levels.get(k);
            if (l != null && (k.equals(j.what) || n.amount(k) - s.getStackSize() < l.keep)) return "the ME network would use up " + k.title() + " that is kept in stock";
        }
        return null;
    }

    @Override
    public void drop(Job.Order o) {
        if (o.ae instanceof ICraftingLink) ((ICraftingLink) o.ae).cancel();
        else if (o.ae instanceof Future) ((Future) o.ae).cancel(true);
        o.ae = null;
    }

    @Override
    public NBTTagCompound save(Job.Order o) {
        if (!(o.ae instanceof ICraftingLink)) return o.saved;
        NBTTagCompound t = new NBTTagCompound();
        ((ICraftingLink) o.ae).writeToNBT(t);
        return t;
    }

    /** Called by AE2 when this joins an ME network: what still runs there for us. */
    @Override
    public ImmutableSet<ICraftingLink> getRequestedJobs() {
        Set<ICraftingLink> l = Collections.newSetFromMap(new IdentityHashMap<>());
        if (gone) return ImmutableSet.of(); // AE2 asks again while the node is taken away: what is saved stays saved
        for (Job j : net.jobs) for (Job.Order o : j.orders) if (o.at.equals(at)) {
            if (o.ae == null && o.saved != null) {
                o.ae = AEApi.instance()
                    .storage()
                    .loadCraftingLink(o.saved, this);
            }
            if (o.ae instanceof ICraftingLink) l.add((ICraftingLink) o.ae);
        }
        return ImmutableSet.copyOf(l);
    }

    @Override
    public IAEStack<?> injectCraftedItems(ICraftingLink link, IAEStack<?> s, Actionable mode) {
        AdnKey k = s == null ? null : AdnAe.key(s);
        long q = 0;
        if (k != null) for (Job j : net.jobs.toArray(new Job[0])) for (Job.Order o : j.orders) if (o.ae == link) q = j.brought(k, s.getStackSize(), mode == Actionable.SIMULATE);
        if (q <= 0) return s;
        if (q >= s.getStackSize()) return null;
        IAEStack left = s.copy();
        left.setStackSize(s.getStackSize() - q);
        return left;
    }

    @Override
    public void jobStateChange(ICraftingLink link) {
        for (Job j : net.jobs) for (Job.Order o : j.orders) if (o.ae == link) j.next = 0;
    }

    // ---- a block of an ME network ------------------------------------------------------------------------------------------

    @Override
    public IGridNode getActionableNode() {
        return node;
    }

    @Override
    public IGridNode getGridNode(ForgeDirection d) {
        return node;
    }

    @Override
    public AECableType getCableConnectionType(ForgeDirection d) {
        return AECableType.SMART;
    }

    @Override
    public void securityBreak() {
        tile.securityBreak();
    }

    @Override
    public double getIdlePowerUsage() {
        return 4;
    }

    @Override
    public EnumSet<GridFlags> getFlags() {
        return EnumSet.noneOf(GridFlags.class);
    }

    @Override
    public boolean isWorldAccessible() {
        return true;
    }

    @Override
    public DimensionalCoord getLocation() {
        return new DimensionalCoord(tile);
    }

    @Override
    public AEColor getGridColor() {
        return AEColor.Transparent;
    }

    @Override
    public void onGridNotification(GridNotification n) {}

    @Override
    public void setNetworkStatus(IGrid g, int channels) {}

    @Override
    public EnumSet<ForgeDirection> getConnectableSides() {
        return EnumSet.allOf(ForgeDirection.class);
    }

    @Override
    public IGridHost getMachine() {
        return this;
    }

    @Override
    public ItemStack getMachineRepresentation() {
        return new ItemStack(ModBlocks.adn, 1, BlockAdn.BRIDGE);
    }
}
