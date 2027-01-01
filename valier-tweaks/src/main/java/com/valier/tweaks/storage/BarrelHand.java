package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

/**
 * 2.32.3: a barrel, or all the barrels of a controller, for a crafting station beside it ({@link StationHand}): a slot for each
 * kind with what all its barrels hold of it. A player's hands are at work, so the keep amount is theirs to take, as by a click on
 * the barrel; but nothing is voided from here. It costs nothing while no station is open.
 */
abstract class BarrelHand extends StationHand {

    /** One slot's kind, and the stores that hold it; free while key is null. */
    private static final class Place {

        TileBarrelController.Key key;
        ItemStack one;
        int id;
        final List<BarrelStore> in = new ArrayList<>(1);
    }

    private static final int FREE = 18;
    private final List<Place> places = new ArrayList<>();
    private int ids;
    private long sorted = Long.MIN_VALUE / 2, used = Long.MIN_VALUE / 2;
    private int sortedFor = -1, sortedAt = -1;

    BarrelHand(TileEntity tile) {
        super(tile);
    }

    /** The stores now. */
    abstract List<BarrelStore> stores();

    /** Another number when they are others. */
    abstract int stamp();

    /** Whether an empty barrel may take a kind no barrel has. */
    abstract boolean fills();

    private long now() {
        return tile.getWorldObj() == null ? 0 : tile.getWorldObj()
            .getTotalWorldTime();
    }

    @Override
    void open(long now) {
        used = now;
    }

    /** Which stores hold each place's kind: again when the barrels are others, and once a second. */
    private void sort(boolean again) {
        List<BarrelStore> all = stores();
        long now = now();
        if (!again && sortedFor == stamp() && now >= sorted && now - sorted < 20) return;
        sortedFor = stamp();
        sorted = now;
        sortedAt = version();
        Map<TileBarrelController.Key, List<BarrelStore>> by = new LinkedHashMap<>();
        for (BarrelStore st : all) if (st.item != null) by.computeIfAbsent(new TileBarrelController.Key(st.item), x -> new ArrayList<>(1))
            .add(st);
        for (Place p : places) {
            if (p.key == null) continue;
            List<BarrelStore> l = by.remove(p.key);
            p.in.clear();
            if (l != null) p.in.addAll(l);
            else free(p); // no barrel has it any more
        }
        if (by.isEmpty()) return;
        for (Place p : places) { // a kind that came meanwhile, where there is a free slot for it
            if (p.key != null) continue;
            java.util.Iterator<Map.Entry<TileBarrelController.Key, List<BarrelStore>>> it = by.entrySet()
                .iterator();
            while (it.hasNext() && p.key == null) {
                Map.Entry<TileBarrelController.Key, List<BarrelStore>> e = it.next();
                it.remove();
                if (places.size() == 1 || any(e.getValue())) name(p, e.getKey(), e.getValue());
            }
            if (by.isEmpty()) return;
        }
    }

    private static boolean any(List<BarrelStore> l) {
        for (BarrelStore st : l) if (st.available(false) > 0) return true;
        return false;
    }

    private void name(Place p, TileBarrelController.Key key, List<BarrelStore> in) {
        p.key = key.kept();
        p.one = in.get(0).item.copy();
        p.one.stackSize = 1;
        p.id = ++ids;
        p.in.clear();
        p.in.addAll(in);
    }

    private static void free(Place p) {
        p.key = null;
        p.one = null;
        p.id = 0;
        p.in.clear();
    }

    private Place find(ItemStack s) {
        TileBarrelController.Key key = new TileBarrelController.Key(s);
        for (Place p : places) if (key.equals(p.key)) return p;
        return null;
    }

    @Override
    public int[] slots() {
        long now = now();
        if (now < used || now - used > 5) places.clear(); // nobody has it open: in the order of the barrels
        List<BarrelStore> all = stores();
        int empty = 0;
        Map<TileBarrelController.Key, List<BarrelStore>> by = new LinkedHashMap<>();
        for (BarrelStore st : all) {
            if (st.item != null) by.computeIfAbsent(new TileBarrelController.Key(st.item), x -> new ArrayList<>(1))
                .add(st);
            else if (opens(st)) empty++;
        }
        sort(true);
        for (Place p : places) if (p.key != null) by.remove(p.key);
        boolean single = tile instanceof TileBarrel;
        for (Map.Entry<TileBarrelController.Key, List<BarrelStore>> e : by.entrySet()) if (single || any(e.getValue())) {
            Place p = new Place();
            name(p, e.getKey(), e.getValue());
            places.add(p);
        }
        int free = single ? places.isEmpty() ? 1 : 0 : fills() ? Math.min(FREE, empty) : 0, have = 0, n = 0;
        for (Place p : places) if (p.key == null) have++;
        for (; have < free; have++) places.add(new Place());
        int[] out = new int[places.size()];
        for (int k = 0; k < places.size(); k++) if (places.get(k).key != null && (single || count(k) > 0) || places.get(k).key == null && (single || free-- > 0)) out[n++] = FIRST + k;
        used = now;
        return java.util.Arrays.copyOf(out, n);
    }

    private static boolean opens(BarrelStore st) {
        return st.item == null && !st.locked && !st.creative;
    }

    @Override
    int size() {
        sort(false);
        return places.size();
    }

    @Override
    int id(int k) {
        return places.get(k).id;
    }

    @Override
    ItemStack one(int k) {
        return places.get(k).one;
    }

    private long all(Place p) {
        long n = 0;
        for (BarrelStore st : p.in) if (st.matches(p.one)) n += st.available(false);
        return n;
    }

    @Override
    int count(int k) {
        return (int) Math.min(MOST, all(places.get(k)));
    }

    /** What the player's computer makes of a click is wrong where more lies behind the slot than it shows. */
    private void beyond(Place p) {
        if (all(p) > MOST) surprise();
        else for (BarrelStore st : p.in) if (st.creative) surprise();
    }

    @Override
    int take(int k, int n) {
        Place p = places.get(k);
        beyond(p);
        int took = 0;
        for (BarrelStore st : p.in) {
            if (took >= n) break;
            if (!st.matches(p.one)) continue;
            ItemStack out = st.extract(n - took, false, false);
            if (out != null) took += out.stackSize;
        }
        if (took < n) surprise();
        if (p.in.isEmpty() || all(p) <= 0) sort(true);
        return took;
    }

    private static int room(BarrelStore st, ItemStack s) {
        if (st.creative) return 0;
        long cap = Math.min(st.stacks, Long.MAX_VALUE / 64) * Math.max(1, Math.min(64, (st.item == null ? s : st.item).getMaxStackSize()));
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, cap - st.count));
    }

    /** As much as it holds: never into the void. */
    private static int into(BarrelStore st, ItemStack s, int n) {
        int fits = Math.min(n, room(st, s));
        return fits <= 0 ? 0 : (int) st.insert(s, fits, false);
    }

    @Override
    int add(int k, ItemStack s, int n) {
        Place p = places.get(k);
        beyond(p);
        int in = 0;
        for (BarrelStore st : p.in) if (in < n && st.matches(p.one)) in += into(st, p.one, n - in);
        return in;
    }

    @Override
    boolean starts(ItemStack s) {
        sort(true);
        if (!fills() || find(s) != null) return false;
        for (BarrelStore st : stores()) if (opens(st)) return true;
        return false;
    }

    @Override
    int start(int k, ItemStack s, int n) {
        sort(true);
        Place p = find(s);
        if (p != null) return add(places.indexOf(p), s, n);
        if (!fills()) return 0;
        for (BarrelStore st : stores()) if (opens(st)) {
            int in = into(st, s, n);
            if (in <= 0) continue;
            p = places.get(k);
            if (p.key == null) name(p, new TileBarrelController.Key(st.item), java.util.Collections.singletonList(st));
            sort(true);
            return in;
        }
        return 0;
    }

    @Override
    int limit(int k, ItemStack s) {
        Place p = places.get(k);
        long room = 0;
        if (p.key != null) for (BarrelStore st : p.in) room += st.matches(p.one) ? room(st, s) : 0;
        else for (BarrelStore st : stores()) if (opens(st)) {
            room = room(st, s);
            break;
        }
        if (room < 128) surprise(); // the screen takes it that there is room
        return (int) Math.min(Integer.MAX_VALUE, (p.key == null ? 0 : count(k)) + room);
    }

    @Override
    int guess() {
        return Integer.MAX_VALUE;
    }

    @Override
    public int version() {
        int v = stamp() * 31;
        for (BarrelStore st : stores()) v += st.version;
        return v;
    }

    @Override
    public boolean settled() {
        return sortedAt == version();
    }

    /** A shift-click: onto its kind, into a barrel that takes it by its ore name, then (if it may) into an empty one. */
    @Override
    public int putAll(ItemStack s, boolean startNew) {
        if (remote() || s == null || s.getItem() == null) return -1;
        if (gone()) return 0;
        followAll();
        sort(false);
        Place p = find(s);
        boolean seen = p != null && all(p) > 0;
        int n = s.stackSize, in = 0;
        List<BarrelStore> all = stores();
        for (BarrelStore st : all) if (in < n && st.matches(s)) in += into(st, s, n - in);
        if (!seen || in < n) surprise();
        if (in < n) for (BarrelStore st : all) if (in < n && st.ore && st.item != null && !st.matches(s) && st.takes(s)) in += into(st, s, n - in);
        if (in < n && startNew && fills()) for (BarrelStore st : all) if (in < n && opens(st)) in += into(st, s, n - in);
        if (!seen && in > 0) sort(true);
        return in;
    }

    @Override
    public void arrange(List<ItemStack> order) {
        followAll();
        sort(true);
        Map<TileBarrelController.Key, Place> by = new HashMap<>();
        for (Place p : places) if (p.key != null) by.put(p.key, p);
        LinkedHashSet<Place> all = new LinkedHashSet<>();
        for (ItemStack s : order) {
            Place p = by.get(new TileBarrelController.Key(s));
            if (p != null) all.add(p);
        }
        for (Place p : places) if (p.key != null) all.add(p);
        all.addAll(places);
        places.clear();
        places.addAll(all);
        forget();
    }
}
