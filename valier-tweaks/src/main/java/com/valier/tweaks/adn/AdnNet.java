package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

import com.valier.tweaks.storage.ManyStorage;
import com.valier.tweaks.storage.OuterStore;

/**
 * One Arcane Dimensional Network: a team's folios under one name, whatever dimension their Vaults stand in.
 * <p>
 * Server cost: none while nothing moves. There are no cables, no channels and no block that ticks. Everything held is in
 * one lookup by item, so putting in or taking out touches that item's entry only, however much else is stored. Changes
 * are noted only while someone looks (an open Scrying Glass, an ME network with a storage bus on the Loom) and told to
 * them together, a few times a second.
 */
public final class AdnNet implements ManyStorage {

    /** The most of one kind a network counts to. */
    static final long MOST = 1L << 62;

    /** A block of the network, in any dimension. */
    static final class Place {

        final int dim, x, y, z;

        Place(int dim, int x, int y, int z) {
            this.dim = dim;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public int hashCode() {
            return ((dim * 31 + x) * 31 + z) * 31 + y;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Place)) return false;
            Place p = (Place) o;
            return dim == p.dim && x == p.x && y == p.y && z == p.z;
        }

        @Override
        public String toString() {
            return x + " " + y + " " + z + (dim == 0 ? "" : " in dimension " + dim);
        }
    }

    /** Everything the network holds of one kind. */
    static final class Entry {

        final AdnKey key;
        /** One of it, for looking at only: never handed out. An item's stack; null for a fluid or an aspect. */
        final ItemStack proto;
        /** A bucket of the fluid, also only to look at. */
        final FluidStack fluid;
        final int id;
        final ArrayList<Folio.Cell> cells = new ArrayList<>(1);
        /** Barrels holding it that are part of the network, or null. */
        ArrayList<Link> links;
        long total;
        /** How much of the total lies in ME networks joined by an Astral Bridge. */
        long away;
        /** An Envoy knows how to make it, or an ME network joined to this one does. */
        boolean made;
        /** So many are kept in stock, or null. */
        Level level;
        private int at;
        private boolean marked, there;
        /** Astral Sentinels that watch how many there are, or null. */
        ArrayList<Watch> watch;
        /** What ME networks were last told is held here itself, and AE2's own stack for it. */
        long told;
        Object ae;

        Entry(AdnKey key, int id) {
            this.key = key;
            this.id = id;
            proto = key.kind == AdnKey.ITEM ? key.stack(1) : null;
            fluid = key.kind == AdnKey.FLUID ? key.fluid(1000) : null;
        }

        /** What a player's computer is told it is. */
        Object proto() {
            return proto != null ? proto : fluid != null ? fluid : key.what;
        }

        private boolean gone() {
            return cells.isEmpty() && links == null && !made && level == null && watch == null && away == 0;
        }

        /** What the network holds itself. */
        long own() {
            return total - away;
        }

        private void recount() {
            long n = 0;
            for (Folio.Cell c : cells) n = Math.min(MOST, n + c.count);
            if (links != null) for (Link l : links) n = Math.min(MOST, n + l.seen);
            total = Math.min(MOST, n + away);
        }
    }

    /** A barrel (or a channel of them) in the network: what it held when last looked at. */
    final class Link implements Runnable {

        final OuterStore store;
        Entry entry;
        private Object raw;
        long seen;

        Link(OuterStore store) {
            this.store = store;
        }

        /** It changed, whoever did it. */
        @Override
        public void run() {
            Object now = store.raw();
            if (now != raw) {
                Entry was = entry;
                raw = now;
                if (was != null) {
                    was.links.remove(this);
                    if (was.links.isEmpty()) was.links = null;
                    entry = null;
                    was.recount();
                    mark(was);
                    if (was.gone()) remove(was);
                }
                seen = 0;
                if (now == null) return;
                AdnKey k = AdnKey.any(store.what());
                entry = index.get(k);
                if (entry == null) entry = add(k.kept());
                if (entry.links == null) entry.links = new ArrayList<>(1);
                entry.links.add(this);
            } else if (now == null) return;
            long n = Math.min(MOST, store.amount());
            if (n == seen) return;
            seen = n;
            entry.recount();
            mark(entry);
        }

        void unlink() {
            store.leave();
            Entry was = entry;
            entry = null;
            raw = null;
            if (was == null) return;
            was.links.remove(this);
            if (was.links.isEmpty()) was.links = null;
            was.recount();
            mark(was);
            if (was.gone()) remove(was);
        }
    }

    /** Told each time the amount of one kind has changed. */
    interface Watch {

        void moved();
    }

    void watch(AdnKey k, Watch w, boolean on) {
        Entry e = index.get(k);
        if (on) {
            if (e == null) e = add(k.kept());
            if (e.watch == null) e.watch = new ArrayList<>(1);
            if (!e.watch.contains(w)) e.watch.add(w);
        } else if (e != null && e.watch != null && e.watch.remove(w) && e.watch.isEmpty()) {
            e.watch = null;
            if (e.gone()) remove(e);
        }
    }

    /** Someone who looks at the network: told of changes, never asked every tick. */
    interface Viewer {

        void changed(List<Entry> now);

        /** The network went or came back: everything is new. */
        void reset();
    }

    /**
     * Another kind of storage network that an Astral Bridge joins to this one. What it holds counts as held here and is taken
     * last; it gets what no folio has room for; and what it knows how to make can be ordered from it.
     */
    interface Joined extends Works {

        Place at();

        /** Takes up to n out of it; returns how much it really gave. */
        long take(AdnKey k, long n);

        long put(AdnKey k, long n, boolean simulate);

        /** A job's products go to where they were ordered; returns how much went. */
        long bring(AdnKey k, long n);

        /** Goes on with something ordered from it: {@link Job.Order#WAITS}, DONE, LACKS or STOPPED. */
        int order(Job j, Job.Order o);

        void drop(Job.Order o);

        NBTTagCompound save(Job.Order o);

        /** Recipes came or went here; or the network or another bridge changed, so it looks at everything again. */
        void recipes();

        void again();

    }

    /** Something that wants to be called in a certain tick ({@link AdnNets#wake}). */
    interface Works {

        /** Does what it put off; returns the tick it wants to be called next. */
        long work(long tick);
    }

    final String scope, name;
    Place loom;
    /** The folios in each Vault, by its place (saved: they serve while their chunk sleeps). */
    final Map<Place, List<UUID>> vaults = new LinkedHashMap<>();

    final List<Folio> folios = new ArrayList<>();
    private final HashMap<AdnKey, Entry> index = new HashMap<>();
    private final HashMap<AdnKey, List<Entry>> byAnyNbt = new HashMap<>();
    final ArrayList<Entry> entries = new ArrayList<>(), fluids = new ArrayList<>(), aspects = new ArrayList<>();
    /** The three lists by {@link AdnKey#kind}. */
    @SuppressWarnings("unchecked")
    final ArrayList<Entry>[] lists = new ArrayList[] { entries, fluids, aspects };
    /** Folios before this one are known to be full (for a new kind of item, fluid or aspect). */
    private final int[] roomFrom = new int[AdnKey.KINDS];
    /** Barrels in the network: the team's channels chosen at the Loom (all of them, or by id; saved), and those of controllers beside it. */
    boolean everyChannel;
    final Set<String> channels = new java.util.TreeSet<>();
    final Map<Object, Link> links = new java.util.IdentityHashMap<>();
    private int nextId = 1;

    /** Recipes of the Envoys in loaded chunks: by what they make, and who knows them. */
    final Map<AdnKey, List<Rite>> makers = new HashMap<>();
    private final Map<Rite, List<TileEnvoy>> known = new HashMap<>();
    /** What is being made now (saved), and which of them wait for what. */
    final List<Job> jobs = new ArrayList<>();
    final Map<AdnKey, List<Job>> due = new HashMap<>();
    int lastJob;
    /** Astral Sentinels in loaded chunks, and names of signals that are on now, with who gives them. */
    final List<TileSentinel> sentinels = new ArrayList<>(0);
    final Map<String, Set<Place>> signals = new HashMap<>();

    void signal(String name, Place from, boolean on) {
        Set<Place> s = signals.get(name);
        boolean was = s != null;
        if (on) signals.computeIfAbsent(name, q -> new java.util.HashSet<>(1))
            .add(from);
        else if (s != null && s.remove(from) && s.isEmpty()) signals.remove(name);
        if (was != signals.containsKey(name)) for (TileSentinel t : sentinels) t.moved();
    }

    /** Jobs began or ended. */
    void busy() {
        for (int i = 0; i < sentinels.size(); i++) sentinels.get(i)
            .moved();
    }
    /** Kinds of which so many are kept (saved); the number moves with every one set or taken away. */
    final Map<AdnKey, Level> levels = new LinkedHashMap<>();
    int levelsVersion;
    private long recipes;
    /** Networks joined to this one, and what they can make. */
    final List<Joined> joined = new ArrayList<>(1);
    final Map<AdnKey, Joined> farMakers = new HashMap<>();
    /** It is asking a joined network at this moment: that one must not count or give what comes from here. */
    boolean out;
    /** A joined network is asking: only what is held here itself. */
    private boolean alone;

    final Set<Viewer> viewers = new LinkedHashSet<>();
    private final ArrayList<Entry> changed = new ArrayList<>();

    private List<ItemStack> peek = Collections.emptyList();
    /** Move with every change to items, fluids or essentia. */
    final long[] versions = new long[AdnKey.KINDS];
    private long peekVersion = -1, tanksVersion = -1;
    private FluidTankInfo[] tanks;
    private int peekFrom;

    AdnNet(String scope, String name) {
        this.scope = scope;
        this.name = name;
    }

    /** It works while it has its Astral Loom. */
    public boolean on() {
        return loom != null;
    }

    /** Kinds it holds some of. */
    public int kinds() {
        return present;
    }

    private int present;

    /** And those it could make. */
    int listed() {
        return entries.size() + fluids.size() + aspects.size();
    }

    /** {items held, items there is room for in all}, in its folios. */
    long[] amounts() {
        return amounts(AdnKey.ITEM);
    }

    long[] amounts(int kind) {
        long used = 0, most = 0;
        for (Folio f : folios) {
            used = Math.min(MOST, used + f.used[kind]);
            most = Math.min(MOST, most + FolioTier.most(kind, f.tier));
        }
        return new long[] { used, most };
    }

    int kindsMost() {
        long n = 0;
        for (Folio f : folios) n += FolioTier.kinds(f.tier);
        return (int) Math.min(Integer.MAX_VALUE, n);
    }

    // ---- folios coming and going ---------------------------------------------------------------------------------------

    void mount(Folio f) {
        if (f.net != null || f.broken) return;
        f.net = this;
        int to = folios.size();
        while (to > 0 && folios.get(to - 1).priority < f.priority) to--;
        folios.add(to, f);
        rank();
        java.util.Arrays.fill(roomFrom, 0);
        for (Folio.Cell c : f.cells.values()) {
            Entry e = index.get(c.key);
            if (e == null) e = add(c.key);
            hold(e, c);
            e.recount();
            mark(e);
        }
    }

    /** Not all folios have the same priority. */
    private boolean ranked;

    private void rank() {
        ranked = !folios.isEmpty() && folios.get(0).priority != folios.get(folios.size() - 1).priority;
    }

    /** A kind's places in folios stand by priority, the highest first. */
    private static void hold(Entry e, Folio.Cell c) {
        int to = e.cells.size();
        while (to > 0 && e.cells.get(to - 1).folio.priority < c.folio.priority) to--;
        e.cells.add(to, c);
    }

    /** Vaults' priorities, but for 0 (saved). */
    final Map<Place, Integer> priorities = new HashMap<>();

    void priority(Place vault, int n) {
        if (n == 0 ? priorities.remove(vault) == null : Integer.valueOf(n)
            .equals(priorities.put(vault, n))) return;
        for (UUID id : vaults.getOrDefault(vault, Collections.emptyList())) {
            Folio f = Folios.ALL.get(id);
            if (f == null) continue;
            boolean here = f.net == this;
            if (here) unmount(f);
            f.priority = n;
            if (here) mount(f);
        }
        AdnNets.changed();
    }

    /** From now on that folio takes only what is in it, or anything again. */
    void seal(Folio f, boolean on) {
        if (f.sealed == on || f.net != this) return;
        f.sealed = on;
        f.changed();
        java.util.Arrays.fill(roomFrom, 0);
        if (!on) for (Folio.Cell c : f.cells.values()
            .toArray(new Folio.Cell[0])) if (c.count == 0) drop(index.get(c.key), c);
    }

    /** A place that has run empty is given up. */
    private void drop(Entry e, Folio.Cell c) {
        c.folio.cells.remove(c.key);
        if (e == null) return;
        e.cells.remove(c);
        if (e.gone()) remove(e);
    }

    void unmount(Folio f) {
        if (f.net != this) return;
        f.net = null;
        folios.remove(f);
        rank();
        java.util.Arrays.fill(roomFrom, 0);
        for (Folio.Cell c : f.cells.values()) {
            Entry e = index.get(c.key);
            if (e == null || !e.cells.remove(c)) continue;
            e.recount();
            mark(e);
            if (e.gone()) remove(e);
        }
    }

    /** The barrels in it are these now. */
    void barrels(Set<Object> stores) {
        for (Object o : links.keySet().toArray()) if (!stores.contains(o)) links.remove(o)
            .unlink();
        for (Object o : stores) if (!links.containsKey(o)) {
            Link l = new Link(OuterStore.of(o));
            links.put(o, l);
            l.store.listen(l);
            l.run();
        }
    }

    // ---- recipes -----------------------------------------------------------------------------------------------------------

    void learn(TileEnvoy e, Rite r) {
        List<TileEnvoy> at = known.computeIfAbsent(r, q -> new ArrayList<>(1));
        if (at.contains(e)) return;
        at.add(e);
        if (at.size() > 1) return;
        recipes++;
        for (AdnKey k : r.out) {
            makers.computeIfAbsent(k, q -> new ArrayList<>(1))
                .add(r);
            remade(k);
        }
        for (Joined j : joined) j.recipes();
    }

    /** Whether k can be made may have changed. */
    private void remade(AdnKey k) {
        boolean now = makers.containsKey(k) || farMakers.containsKey(k);
        Entry x = index.get(k);
        if (x == null) {
            if (!now) return;
            x = add(k);
        }
        if (x.made == now) return;
        x.made = now;
        mark(x);
        if (x.gone()) remove(x);
    }

    void forget(TileEnvoy e, Rite r) {
        List<TileEnvoy> at = known.get(r);
        if (at == null || !at.remove(e) || !at.isEmpty()) return;
        known.remove(r);
        recipes++;
        for (AdnKey k : r.out) {
            List<Rite> l = makers.get(k);
            if (l == null || !l.remove(r) || !l.isEmpty()) continue;
            makers.remove(k);
            remade(k);
        }
        for (Joined j : joined) j.recipes();
    }

    /** Every recipe its Envoys know. */
    java.util.Collection<Rite> rites() {
        return known.keySet();
    }

    // ---- joined networks ---------------------------------------------------------------------------------------------------

    /** The amount of k in joined networks went up or down by so much. */
    void away(AdnKey k, long by) {
        if (by == 0) return;
        Entry e = index.get(k);
        if (e == null) {
            if (by < 0) return;
            e = add(k.kept());
        }
        e.away = Math.max(0, e.away + by);
        e.recount();
        mark(e);
        if (e.gone()) remove(e);
    }

    /** j can make k from now on, or no longer. */
    void farMade(Joined j, AdnKey k, boolean can) {
        if (can ? farMakers.putIfAbsent(k, j) != null : !farMakers.remove(k, j)) return;
        recipes++;
        remade(k);
    }

    /** Astral Bridges that count an ME network in (saved), and since when each has none, or -1 while it is joined. */
    final Map<Place, Long> bridges = new LinkedHashMap<>();

    /** That bridge counts an ME network in, or not (false), or is gone for good (null). */
    void bridge(Place at, Boolean uses) {
        if (uses != null && uses ? bridges.putIfAbsent(at, AdnNets.now()) == null : bridges.remove(at) != null) AdnNets.changed();
    }

    void arrived(Place at) {
        if (bridges.containsKey(at)) bridges.put(at, -1L);
    }

    void lost(Place at) {
        if (bridges.containsKey(at)) bridges.put(at, AdnNets.now());
    }

    /** An ME network was here within the last minute, or before the restart: what it holds is not gone. */
    boolean awaits() {
        for (long since : bridges.values()) if (since >= 0 && AdnNets.now() - since < 1200) return true;
        return false;
    }

    Joined joined(Place at) {
        for (Joined j : joined) if (j.at()
            .equals(at)) return j;
        return null;
    }

    /** As {@link #insert} and {@link #take}, without the joined networks. */
    long insertOwn(AdnKey k, long n, boolean simulate) {
        boolean was = alone;
        alone = true;
        try {
            return insert(k, n, simulate);
        } finally {
            alone = was;
        }
    }

    /** Into its own folios and barrels, past every job. */
    long storeOwn(AdnKey k, long n) {
        boolean was = alone;
        alone = true;
        try {
            return store(k, n, false);
        } finally {
            alone = was;
        }
    }

    long takeOwn(AdnKey k, long n, boolean simulate) {
        boolean was = alone;
        alone = true;
        try {
            return take(k, n, simulate);
        } finally {
            alone = was;
        }
    }

    long own(AdnKey k) {
        Entry e = loom == null ? null : now(k);
        return e == null ? 0 : e.own();
    }

    // ---- kept in stock -----------------------------------------------------------------------------------------------------

    /** So many of k are kept from now on; 0: no longer. False when there are too many such kinds. */
    boolean keep(AdnKey k, long n) {
        Level l = levels.get(k);
        if (n <= 0) {
            if (l == null) return true;
            levels.remove(k);
            levelsVersion++;
            l.gone();
            if (l.job != null) l.job.cancel();
            Entry e = index.get(k);
            e.level = null;
            mark(e);
            if (e.gone()) remove(e);
        } else {
            if (l == null) {
                if (levels.size() >= Level.MOST) return false;
                l = new Level(this, k.kept(), n);
                hang(l);
            }
            l.keep = n;
            l.paused = false;
            levelsVersion++;
            l.check();
        }
        AdnNets.changed();
        return true;
    }

    void hang(Level l) {
        levels.put(l.key, l);
        Entry e = index.get(l.key);
        if (e == null) e = add(l.key);
        e.level = l;
    }

    /** For how many more of k there is room, not counting what a barrel would destroy. */
    long space(AdnKey k, long n) {
        Entry e = now(k);
        long left = n;
        if (e != null && e.links != null) for (Link l : e.links) {
            left -= Math.min(left, l.store.space());
            if (l.store.voids()) return n - left; // nothing gets past it
        }
        return insert(k, n, true);
    }

    /** Another number whenever anything in it changed, or what can be made. */
    long version() {
        long n = recipes;
        for (long v : versions) n += v;
        return n;
    }

    List<TileEnvoy> envoys(Rite r) {
        List<TileEnvoy> l = known.get(r);
        return l == null ? Collections.emptyList() : l;
    }

    /** A tool like k, however worn: exactly k first. */
    private Entry anyOf(AdnKey k) {
        Entry e = now(k);
        if (e != null && e.total > 0) return e;
        boolean worn = k.item.isDamageable();
        for (int d = worn ? 0 : k.damage; d <= (worn ? Math.min(4096, k.item.getMaxDamage()) : k.damage); d++) {
            List<Entry> l = byAnyNbt.get(new AdnKey(k.item, d, null));
            if (l != null) for (Entry x : l) if (x.total > 0) return x;
        }
        return null;
    }

    boolean hasAny(AdnKey k) {
        return loom != null && anyOf(k) != null;
    }

    ItemStack takeAny(AdnKey k) {
        Entry e = loom == null ? null : anyOf(k);
        if (e == null) return null;
        AdnKey of = e.key;
        return take(e, 1, false) == 1 ? of.stack(1) : null;
    }

    private Entry add(AdnKey k) {
        Entry e = new Entry(k, nextId++);
        ArrayList<Entry> list = lists[k.kind];
        e.at = list.size();
        list.add(e);
        index.put(k, e);
        if (k.kind == AdnKey.ITEM) byAnyNbt.computeIfAbsent(k.anyNbt(), q -> new ArrayList<>(1))
            .add(e);
        return e;
    }

    private void remove(Entry e) {
        if (index.get(e.key) != e) return;
        if (e.there) present--;
        index.remove(e.key);
        ArrayList<Entry> list = lists[e.key.kind];
        Entry last = list.remove(list.size() - 1);
        if (last != e) {
            list.set(e.at, last);
            last.at = e.at;
        }
        if (e.key.kind != AdnKey.ITEM) return;
        AdnKey any = e.key.anyNbt();
        List<Entry> l = byAnyNbt.get(any);
        if (l != null && l.remove(e) && l.isEmpty()) byAnyNbt.remove(any);
    }

    /** Moves what a folio holds into the others, as far as they have room; returns how many items moved. */
    long empty(Folio from) {
        if (from.net != this) return 0;
        long moved = 0;
        for (Folio.Cell c : from.cells.values()
            .toArray(new Folio.Cell[0])) {
            Entry e = index.get(c.key);
            if (e == null) continue;
            long left = c.count;
            for (Folio.Cell o : e.cells.toArray(new Folio.Cell[0])) if (o != c && left > 0) left -= fill(o, left);
            for (int i = 0; i < folios.size() && left > 0; i++) {
                Folio f = folios.get(i);
                if (f == from || !f.roomForKind(e.key.kind) || f.cells.containsKey(e.key)) continue;
                Folio.Cell o = new Folio.Cell(f, e.key, 0);
                f.cells.put(e.key, o);
                hold(e, o);
                left -= fill(o, left);
            }
            moved += c.count - left;
            from.used[c.key.kind] -= c.count - left;
            c.count = left;
            if (left == 0 && !from.sealed) {
                from.cells.remove(c.key);
                e.cells.remove(c);
            }
        }
        if (moved > 0) from.changed();
        java.util.Arrays.fill(roomFrom, 0);
        return moved;
    }

    private static long fill(Folio.Cell c, long n) {
        long k = Math.min(n, c.folio.room(c.key.kind));
        if (k <= 0) return 0;
        c.count += k;
        c.folio.used[c.key.kind] += k;
        c.folio.changed();
        return k;
    }

    // ---- in and out ------------------------------------------------------------------------------------------------------

    /** Puts up to n of s in (s itself is not changed); returns how many it took. */
    public long insert(ItemStack s, long n, boolean simulate) {
        return s == null || s.getItem() == null ? 0 : insert(AdnKey.of(s), n, simulate);
    }

    public long insert(FluidStack f, long n, boolean simulate) {
        return f == null || f.getFluid() == null ? 0 : insert(AdnKey.of(f), n, simulate);
    }

    /** What is held of k, its barrels looked at just now. */
    private Entry now(AdnKey k) {
        if (!links.isEmpty() && AdnNets.barrelsMoved()) AdnNets.barrels();
        Entry e = index.get(k);
        if (e == null || e.links == null) return e;
        if (e.links.size() == 1) e.links.get(0)
            .run();
        else for (Link l : e.links.toArray(new Link[0])) l.run();
        return e.links != null ? e : index.get(k);
    }

    /** What a craft waits for goes to it; the rest is stored. */
    long insert(AdnKey k, long n, boolean simulate) {
        if (loom == null || n <= 0) return 0;
        List<Job> wait = due.isEmpty() ? null : due.get(k);
        if (wait == null) return store(k, n, simulate);
        long kept = 0;
        for (Job j : wait.toArray(new Job[0])) if (kept < n) kept += j.hear(k, n - kept, simulate);
        if (kept == n) return n;
        long in = store(k, n - kept, simulate);
        if (!simulate && in > 0) {
            long left = in;
            wait = due.get(k);
            if (wait != null) for (Job j : wait.toArray(new Job[0])) if (left > 0) left -= j.arrived(j.what.equals(k) ? left : 0);
        }
        return kept + in;
    }

    /** Barrels holding it come first, then the folios that hold it, then one with room for a new kind. */
    long store(AdnKey k, long n, boolean simulate) {
        Entry e = now(k);
        long want = e == null ? Math.min(n, MOST) : Math.min(n, MOST - e.total), left = want, outer = 0;
        if (e != null && e.links != null) {
            for (int i = 0; i < e.links.size() && left > 0; i++) {
                Link l = e.links.get(i);
                left -= l.store.put(left, simulate);
                if (!simulate) l.seen = Math.min(MOST, l.store.amount());
            }
            outer = want - left;
        }
        if (ranked && left > 0) { // the highest first: where it lies already, else a new place among those of one priority
            for (int i = 0, end; i < folios.size() && left > 0; i = end) {
                int p = folios.get(i).priority;
                end = i;
                while (end < folios.size() && folios.get(end).priority == p) end++;
                for (int pass = 0; pass < 2; pass++) for (int j = i; j < end && left > 0; j++) {
                    Folio f = folios.get(j);
                    Folio.Cell c = f.cells.get(k);
                    if (pass == 0 ? c == null : c != null || !f.roomForKind(k.kind)) continue;
                    if (simulate) left -= Math.min(left, f.room(k.kind));
                    else {
                        if (c == null) {
                            if (e == null) e = add(k.kept());
                            f.cells.put(e.key, c = new Folio.Cell(f, e.key, 0));
                            hold(e, c);
                        }
                        left -= fill(c, left);
                    }
                }
            }
        } else if (e != null) for (int i = 0; i < e.cells.size() && left > 0; i++) {
            Folio.Cell c = e.cells.get(i);
            left -= simulate ? Math.min(left, c.folio.room(k.kind)) : fill(c, left);
        }
        if (left > 0 && !ranked) {
            int from = roomFrom[k.kind];
            while (from < folios.size() && !folios.get(from)
                .roomForKind(k.kind)) from++;
            roomFrom[k.kind] = from;
            for (int i = from; i < folios.size() && left > 0; i++) {
                Folio f = folios.get(i);
                if (!f.roomForKind(k.kind) || e != null && f.cells.containsKey(k)) continue;
                if (simulate) {
                    left -= Math.min(left, f.room(k.kind));
                    continue;
                }
                if (e == null) e = add(k.kept());
                Folio.Cell c = new Folio.Cell(f, e.key, 0);
                f.cells.put(e.key, c);
                hold(e, c);
                left -= fill(c, left);
            }
        }
        if (!simulate && left < want) {
            if (outer > 0) e.recount(); // a barrel may have destroyed some
            else e.total += want - left;
            mark(e);
        }
        if (left > 0 && !alone && !out) for (Joined j : joined.toArray(new Joined[0])) if (left > 0) left -= j.put(k, left, simulate);
        return want - left;
    }

    /** Takes up to n of exactly s out; returns how many. */
    public long take(ItemStack s, long n, boolean simulate) {
        return s == null || s.getItem() == null ? 0 : take(AdnKey.of(s), n, simulate);
    }

    public long take(FluidStack f, long n, boolean simulate) {
        return f == null || f.getFluid() == null ? 0 : take(AdnKey.of(f), n, simulate);
    }

    long take(AdnKey key, long n, boolean simulate) {
        return loom == null || n <= 0 ? 0 : takeNow(now(key), n, simulate);
    }

    long take(Entry e, long n, boolean simulate) {
        return loom == null || e == null || n <= 0 ? 0 : takeNow(e.links == null ? e : now(e.key), n, simulate);
    }

    /** The folios give first, so that they have room again; then the barrels, but for what they keep; joined networks last. */
    private long takeNow(Entry e, long n, boolean simulate) {
        if (e == null) return 0;
        long k = Math.min(n, alone ? e.own() : e.total), left = k;
        if (simulate || k <= 0) return Math.max(0, k);
        boolean most = e.total >= MOST;
        int kind = e.key.kind;
        for (int i = e.cells.size() - 1; i >= 0 && left > 0; i--) {
            Folio.Cell c = e.cells.get(i);
            long q = Math.min(left, c.count);
            c.count -= q;
            c.folio.used[kind] -= q;
            c.folio.changed();
            left -= q;
            if (c.count == 0 && !c.folio.sealed) {
                c.folio.cells.remove(e.key);
                e.cells.remove(i);
            }
        }
        if (left > 0 && e.links != null) {
            for (Link l : e.links.toArray(new Link[0])) if (left > 0) {
                left -= l.store.take(left, false);
                l.run(); // emptied and not locked, it is no longer this kind's
            }
            most = true;
        }
        if (left > 0 && e.away > 0 && !alone && !out) {
            for (Joined j : joined.toArray(new Joined[0])) if (left > 0) left -= j.take(e.key, left);
            most = true;
        }
        k -= left;
        if (most) e.recount();
        else e.total -= k;
        roomFrom[kind] = 0;
        mark(e);
        if (e.gone()) remove(e);
        return k;
    }

    /** How many of exactly s it holds. */
    public long amount(ItemStack s) {
        return s == null || s.getItem() == null ? 0 : amount(AdnKey.of(s));
    }

    public long amount(FluidStack f) {
        return f == null || f.getFluid() == null ? 0 : amount(AdnKey.of(f));
    }

    long amount(AdnKey k) {
        Entry e = loom == null ? null : now(k);
        return e == null ? 0 : e.total;
    }

    Entry entry(ItemStack s) {
        return loom == null || s == null || s.getItem() == null ? null : now(AdnKey.of(s));
    }

    /** The entry of k, there or not, on or off. */
    Entry entry(AdnKey k) {
        return index.get(k);
    }

    /** Every kind of that item and damage, whatever its NBT. */
    List<Entry> anyNbt(ItemStack s) {
        List<Entry> l = loom == null || s == null || s.getItem() == null ? null : byAnyNbt.get(new AdnKey(s.getItem(), s.getItemDamage(), null));
        return l == null ? Collections.emptyList() : l;
    }

    // ---- telling those who look -------------------------------------------------------------------------------------------

    private void mark(Entry e) {
        versions[e.key.kind]++;
        if (e.there != e.total > 0) present += (e.there = e.total > 0) ? 1 : -1;
        if (e.watch != null) for (int i = 0; i < e.watch.size(); i++) e.watch.get(i)
            .moved();
        if (e.level != null && e.total < e.level.keep) e.level.low();
        if (e.marked || viewers.isEmpty()) return;
        e.marked = true;
        changed.add(e);
        AdnNets.ACTIVE.add(this);
    }

    /** Tells the viewers what changed since the last time. */
    void flush() {
        if (changed.isEmpty()) return;
        if (loom == null) { // nobody sees a network without its Loom; when it is back, everything is told anew
            for (Entry e : changed) e.marked = false;
            changed.clear();
            return;
        }
        List<Entry> now = new ArrayList<>(changed);
        changed.clear();
        for (Entry e : now) e.marked = false;
        for (Viewer v : viewers.toArray(new Viewer[0])) v.changed(now);
        for (Entry e : now) e.told = e.own();
    }

    void reset() {
        for (Entry e : changed) e.marked = false;
        changed.clear();
        for (int i = 0; i < versions.length; i++) versions[i]++;
        for (Viewer v : viewers.toArray(new Viewer[0])) v.reset();
        for (Joined j : joined) j.again();
        for (Level l : levels.values()) l.check();
    }

    // ---- for Valier pipes -------------------------------------------------------------------------------------------------

    private static ItemStack big(Entry e) {
        ItemStack s = e.key.stack(1);
        s.stackSize = (int) Math.min(Integer.MAX_VALUE, e.total);
        return s;
    }

    @Override
    public List<ItemStack> manyPeek() {
        if (loom == null) return Collections.emptyList();
        if (peekVersion == versions[0]) return peek;
        List<ItemStack> out = new ArrayList<>(entries.size());
        for (Entry e : entries) if (e.total > 0) out.add(big(e));
        peek = Collections.unmodifiableList(out);
        peekVersion = versions[0];
        return peek;
    }

    /** Looks at 1,024 kinds a call at most, so a filter that matches nothing stays cheap on a large network. */
    @Override
    public List<ItemStack> manyPeekSome(int max, Predicate<ItemStack> test) {
        List<ItemStack> out = new ArrayList<>(4);
        int n = loom == null ? 0 : entries.size();
        if (n == 0 || max <= 0) return out;
        int start = Math.floorMod(peekFrom, n), look = Math.min(n, 1024);
        for (int i = 0; i < look; i++) {
            Entry e = entries.get((start + i) % n);
            if (e.total <= 0 || test != null && !test.test(e.proto)) continue;
            out.add(big(e));
            if (out.size() >= max) {
                peekFrom = start + i + 1;
                return out;
            }
        }
        peekFrom = look < n ? start + look : start + 1;
        return out;
    }

    @Override
    public List<ItemStack> manyPeek(ItemStack like, boolean anyNbt) {
        List<ItemStack> out = new ArrayList<>(1);
        if (anyNbt) for (Entry e : anyNbt(like)) out.add(big(e));
        else {
            Entry e = entry(like);
            if (e != null) out.add(big(e));
        }
        return out;
    }

    @Override
    public ItemStack manyExtract(ItemStack s, int n) {
        long k = take(s, n, false);
        if (k <= 0) return null;
        ItemStack out = s.copy();
        out.stackSize = (int) k;
        return out;
    }

    @Override
    public int manyRoom(ItemStack s, int max) {
        return (int) insert(s, max, true);
    }

    @Override
    public int manyInsert(ItemStack s, int max) {
        return (int) insert(s, Math.min(max, s.stackSize), false);
    }

    // ---- for tanks and fluid pipes ----------------------------------------------------------------------------------------

    /** One tank for every fluid and an empty one at the end, made again only when a fluid changed. */
    FluidTankInfo[] tanks() {
        if (loom == null) return new FluidTankInfo[0];
        if (tanks != null && tanksVersion == versions[AdnKey.FLUID]) return tanks;
        FluidTankInfo[] out = new FluidTankInfo[fluids.size() + 1];
        for (int i = 0; i < fluids.size(); i++) {
            Entry e = fluids.get(i);
            out[i] = new FluidTankInfo(e.total <= 0 ? null : e.key.fluid((int) Math.min(Integer.MAX_VALUE, e.total)), Integer.MAX_VALUE);
        }
        out[fluids.size()] = new FluidTankInfo(null, Integer.MAX_VALUE);
        tanksVersion = versions[AdnKey.FLUID];
        return tanks = out;
    }
}
