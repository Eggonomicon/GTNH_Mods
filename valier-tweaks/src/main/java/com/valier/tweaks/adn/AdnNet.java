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

import com.valier.tweaks.storage.ManyStorage;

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
        /** One of it, for looking at only: never handed out. */
        final ItemStack proto;
        final int id;
        final ArrayList<Folio.Cell> cells = new ArrayList<>(1);
        long total;
        private int at;
        private boolean marked;
        /** What AE2 was last told, and its own stack for it. */
        long told;
        Object ae;

        Entry(AdnKey key, int id) {
            this.key = key;
            this.id = id;
            proto = key.stack(1);
        }

        private void recount() {
            long n = 0;
            for (Folio.Cell c : cells) n = Math.min(MOST, n + c.count);
            total = n;
        }
    }

    /** Someone who looks at the network: told of changes, never asked every tick. */
    interface Viewer {

        void changed(List<Entry> now);

        /** The network went or came back: everything is new. */
        void reset();
    }

    final String scope, name;
    Place loom;
    /** The folios in each Vault, by its place (saved: they serve while their chunk sleeps). */
    final Map<Place, List<UUID>> vaults = new LinkedHashMap<>();

    final List<Folio> folios = new ArrayList<>();
    private final HashMap<AdnKey, Entry> index = new HashMap<>();
    private final HashMap<AdnKey, List<Entry>> byAnyNbt = new HashMap<>();
    final ArrayList<Entry> entries = new ArrayList<>();
    /** Folios before this one are known to be full (for a new kind). */
    private int roomFrom;
    private int nextId = 1;

    final Set<Viewer> viewers = new LinkedHashSet<>();
    private final ArrayList<Entry> changed = new ArrayList<>();

    private List<ItemStack> peek = Collections.emptyList();
    private long version, peekVersion = -1;
    private int peekFrom;

    AdnNet(String scope, String name) {
        this.scope = scope;
        this.name = name;
    }

    /** It works while it has its Astral Loom. */
    public boolean on() {
        return loom != null;
    }

    public int kinds() {
        return entries.size();
    }

    /** {items held, items it has room for in all}. */
    long[] amounts() {
        long used = 0, most = 0;
        for (Folio f : folios) {
            used = Math.min(MOST, used + f.used);
            most = Math.min(MOST, most + FolioTier.items(f.tier));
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
        folios.add(f);
        roomFrom = 0;
        for (Folio.Cell c : f.cells.values()) {
            Entry e = index.get(c.key);
            if (e == null) e = add(c.key);
            e.cells.add(c);
            e.recount();
            mark(e);
        }
    }

    void unmount(Folio f) {
        if (f.net != this) return;
        f.net = null;
        folios.remove(f);
        roomFrom = 0;
        for (Folio.Cell c : f.cells.values()) {
            Entry e = index.get(c.key);
            if (e == null || !e.cells.remove(c)) continue;
            e.recount();
            mark(e);
            if (e.cells.isEmpty()) remove(e);
        }
    }

    private Entry add(AdnKey k) {
        Entry e = new Entry(k, nextId++);
        e.at = entries.size();
        entries.add(e);
        index.put(k, e);
        byAnyNbt.computeIfAbsent(k.anyNbt(), q -> new ArrayList<>(1))
            .add(e);
        return e;
    }

    private void remove(Entry e) {
        index.remove(e.key);
        Entry last = entries.remove(entries.size() - 1);
        if (last != e) {
            entries.set(e.at, last);
            last.at = e.at;
        }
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
                if (f == from || !f.roomForKind() || f.cells.containsKey(e.key)) continue;
                Folio.Cell o = new Folio.Cell(f, e.key, 0);
                f.cells.put(e.key, o);
                e.cells.add(o);
                left -= fill(o, left);
            }
            moved += c.count - left;
            from.used -= c.count - left;
            c.count = left;
            if (left == 0) {
                from.cells.remove(c.key);
                e.cells.remove(c);
            }
        }
        if (moved > 0) from.changed();
        roomFrom = 0;
        return moved;
    }

    private static long fill(Folio.Cell c, long n) {
        long k = Math.min(n, c.folio.room());
        if (k <= 0) return 0;
        c.count += k;
        c.folio.used += k;
        c.folio.changed();
        return k;
    }

    // ---- in and out ------------------------------------------------------------------------------------------------------

    /** Puts up to n of s in (s itself is not changed); returns how many it took. */
    public long insert(ItemStack s, long n, boolean simulate) {
        if (loom == null || s == null || s.getItem() == null || n <= 0) return 0;
        AdnKey k = AdnKey.of(s);
        Entry e = index.get(k);
        long want = e == null ? Math.min(n, MOST) : Math.min(n, MOST - e.total), left = want;
        if (e != null) for (int i = 0; i < e.cells.size() && left > 0; i++) {
            Folio.Cell c = e.cells.get(i);
            left -= simulate ? Math.min(left, c.folio.room()) : fill(c, left);
        }
        if (left > 0) {
            while (roomFrom < folios.size() && !folios.get(roomFrom)
                .roomForKind()) roomFrom++;
            for (int i = roomFrom; i < folios.size() && left > 0; i++) {
                Folio f = folios.get(i);
                if (!f.roomForKind() || e != null && f.cells.containsKey(k)) continue;
                if (simulate) {
                    left -= Math.min(left, f.room());
                    continue;
                }
                if (e == null) e = add(k.kept());
                Folio.Cell c = new Folio.Cell(f, e.key, 0);
                f.cells.put(e.key, c);
                e.cells.add(c);
                left -= fill(c, left);
            }
        }
        if (!simulate && left < want) {
            e.total += want - left;
            mark(e);
        }
        return want - left;
    }

    /** Takes up to n of exactly s out; returns how many. */
    public long take(ItemStack s, long n, boolean simulate) {
        if (loom == null || s == null || s.getItem() == null || n <= 0) return 0;
        return take(index.get(AdnKey.of(s)), n, simulate);
    }

    long take(Entry e, long n, boolean simulate) {
        if (loom == null || e == null || n <= 0) return 0;
        long k = Math.min(n, e.total), left = k;
        if (simulate || k <= 0) return Math.max(0, k);
        boolean most = e.total >= MOST;
        for (int i = e.cells.size() - 1; i >= 0 && left > 0; i--) {
            Folio.Cell c = e.cells.get(i);
            long q = Math.min(left, c.count);
            c.count -= q;
            c.folio.used -= q;
            c.folio.changed();
            left -= q;
            if (c.count == 0) {
                c.folio.cells.remove(e.key);
                e.cells.remove(i);
            }
        }
        if (most) e.recount();
        else e.total -= k;
        roomFrom = 0;
        mark(e);
        if (e.cells.isEmpty()) remove(e);
        return k;
    }

    /** How many of exactly s it holds. */
    public long amount(ItemStack s) {
        Entry e = entry(s);
        return e == null ? 0 : e.total;
    }

    Entry entry(ItemStack s) {
        return loom == null || s == null || s.getItem() == null ? null : index.get(AdnKey.of(s));
    }

    /** Every kind of that item and damage, whatever its NBT. */
    List<Entry> anyNbt(ItemStack s) {
        List<Entry> l = loom == null || s == null || s.getItem() == null ? null : byAnyNbt.get(new AdnKey(s.getItem(), s.getItemDamage(), null));
        return l == null ? Collections.emptyList() : l;
    }

    // ---- telling those who look -------------------------------------------------------------------------------------------

    private void mark(Entry e) {
        version++;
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
        for (Entry e : now) e.told = e.total;
    }

    void reset() {
        for (Entry e : changed) e.marked = false;
        changed.clear();
        version++;
        for (Viewer v : viewers.toArray(new Viewer[0])) v.reset();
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
        if (peekVersion == version) return peek;
        List<ItemStack> out = new ArrayList<>(entries.size());
        for (Entry e : entries) out.add(big(e));
        peek = Collections.unmodifiableList(out);
        peekVersion = version;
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
            if (test != null && !test.test(e.proto)) continue;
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
}
