package com.valier.tweaks.pipe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * One of a face's filter lists (Allow, Deny, Void; see {@link FaceConfig}) or a loot spawner's (Allow, Void), each a
 * whole filter of its own: entries (ghost items; for fluids, anything holding a fluid: buckets, cells, NEI's fluid
 * drops), what an entry matches ({@link FaceConfig.Kind}: the items, anything from their mods, or anything the block
 * already holds), and how ({@link FaceConfig.Damage}, NBT, ore dictionary). A number on an entry is an amount to keep
 * in the block (Allow and Void lists).
 * <p>
 * 2.5.0: pages. A menu shows {@link #PAGE} entries at a time; a list holds {@link #MAX}, three pages ({@link Pages}).
 * Entry i is on page i / 18, so the 18 entries of a 2.4 list are page 1. Its arrays grow a page at a time, so an empty
 * list costs nothing.
 * <p>
 * Matching never walks the list: an {@link Index} of the entries by item and damage (and NBT, ore names, mod, fluid) is
 * built when the list or its settings change, and a look-up asks it. The entries are only reached through
 * {@link #get}/{@link #set} and the like, so every change is seen.
 */
public final class FilterList {

    /** Entries a menu page shows (the 18 ghost slots), and how many a list holds (3 pages). */
    public static final int PAGE = 18, MAX = 54;
    private static final ItemStack[] NO_STACKS = new ItemStack[0];
    private static final int[] NO_INTS = new int[0];

    private ItemStack[] filter = NO_STACKS;
    /** How many of each entry to keep in the block (0: no amount). */
    private int[] count = NO_INTS;
    private int filled;
    /** Bumped on every change of the entries; the index is rebuilt when it no longer matches. */
    private int version;
    private volatile Index index;
    public FaceConfig.Kind kind = FaceConfig.Kind.ITEMS;
    public FaceConfig.Damage damage = FaceConfig.Damage.EXACT;
    public boolean matchNbt;
    public boolean oreDict;
    /**
     * A menu's copy on a player's computer, sent one page at a time: how many entries the server's list has (-1
     * anywhere else). The tabs' numbers and "is this list doing anything" read it there.
     */
    public int serverEntries = -1;

    // ---- the entries -------------------------------------------------------------------------------------------------

    /** Entry i (null: empty, or past the end). */
    public ItemStack get(int i) {
        return i >= 0 && i < filter.length ? filter[i] : null;
    }

    /** Entry i's amount (0: none). */
    public int count(int i) {
        return i >= 0 && i < count.length ? count[i] : 0;
    }

    /** Sets entry i (null clears it; its amount stays). Past {@link #MAX}: nothing. */
    public void set(int i, ItemStack s) {
        if (i < 0 || i >= MAX) return;
        if (s == null && i >= filter.length) return;
        grow(i);
        if (filter[i] == null && s != null) filled++;
        else if (filter[i] != null && s == null) filled--;
        filter[i] = s;
        version++;
    }

    public void setCount(int i, int n) {
        if (i < 0 || i >= MAX) return;
        if (n == 0 && i >= count.length) return;
        grow(i);
        count[i] = n;
        version++;
    }

    /** Clears entry i and its amount. */
    public void remove(int i) {
        set(i, null);
        setCount(i, 0);
    }

    private void grow(int i) {
        if (i < filter.length) return;
        int n = Math.min(MAX, (i / PAGE + 1) * PAGE);
        filter = Arrays.copyOf(filter, n);
        count = Arrays.copyOf(count, n);
    }

    /** Room it has now (a whole number of pages; grows as entries are set). */
    public int slots() {
        return filter.length;
    }

    /** The last entry (or amount) set, or -1. */
    public int lastUsed() {
        for (int i = filter.length - 1; i >= 0; i--) if (filter[i] != null || count[i] != 0) return i;
        return -1;
    }

    /** Pages a menu shows for it: always all three, so there is room to add. */
    public int pages() {
        return Pages.COUNT;
    }

    /** The first empty entry from {@code from} on (going round all pages), or -1. */
    public int firstFree(int from) {
        for (int k = 0; k < MAX; k++) {
            int i = (Math.max(0, from) + k) % MAX;
            if (get(i) == null) return i;
        }
        return -1;
    }

    /** Whether it names this exact item already (as a shift-click would add it). */
    public boolean listed(ItemStack s) {
        if (s == null) return false;
        ItemStack one = ContainerPipeFace.one(s);
        for (ItemStack f : filter) if (f != null && ItemStack.areItemStacksEqual(ContainerPipeFace.one(f), one)) return true;
        return false;
    }

    public boolean hasEntries() {
        return entries() > 0;
    }

    public int entries() {
        return serverEntries >= 0 ? serverEntries : filled;
    }

    /** Whether it names anything at all: entries, the block's own items, or (items) a wear setting on its own. */
    public boolean active() {
        return hasEntries() || kind == FaceConfig.Kind.EXISTING || damage.fuzzy();
    }

    public void clear() {
        filter = NO_STACKS;
        count = NO_INTS;
        filled = 0;
        version++;
    }

    /** The entries set, in order (a copy of the index's: read it, don't change it). */
    public int[] order() {
        return index().order;
    }

    // ---- items ------------------------------------------------------------------------------------------------------

    /**
     * Whether the list names this item (Deny and Void lists): an entry it matches, or anything the block holds
     * ({@link FaceConfig.Kind#EXISTING}), and always within the wear setting. An empty list with a wear setting (only
     * damaged, …) names every tool that fits it. {@code own} is the face's block (may be null: then nothing is there).
     */
    public boolean matches(ItemStack s, IInventory own) {
        if (s == null || !damage.fits(s)) return false;
        if (kind == FaceConfig.Kind.EXISTING) return own != null && holds(own, s);
        if (filled == 0) return damage.fuzzy();
        return indexOf(s) >= 0;
    }

    /** Whether the list lets this item through (the Allow list): as {@link #matches}, but an empty list lets all in. */
    public boolean allows(ItemStack s, IInventory own) {
        if (s == null) return false;
        if (kind != FaceConfig.Kind.EXISTING && filled == 0) return damage.fits(s);
        return matches(s, own);
    }

    /** The perf self-test only (filterperf): match the 2.4 way, every entry in turn, to measure against. */
    public static boolean linearForTest;

    /** The first entry this item matches (by this list's rules), or -1: one look-up, however long the list. */
    public int indexOf(ItemStack s) {
        if (s == null || s.getItem() == null || filled == 0) return -1;
        if (linearForTest) return indexOfLinear(s);
        return index().find(this, s);
    }

    /** The same answer as {@link #indexOf}, the 2.4 way: every entry in turn (the self-tests compare the two). */
    public int indexOfLinear(ItemStack s) {
        for (int i = 0; i < filter.length; i++) if (filter[i] != null && same(filter[i], s)) return i;
        return -1;
    }

    /** Whether s matches entry f: the same item (by the damage, NBT and ore dictionary settings), or the same mod. */
    public boolean same(ItemStack f, ItemStack s) {
        if (f == null || s == null) return false;
        if (kind == FaceConfig.Kind.MODS) return modOf(f) != null && modOf(f).equals(modOf(s));
        return sameItem(f, s);
    }

    private boolean sameItem(ItemStack f, ItemStack s) {
        if (f.getItem() == s.getItem() && (damage != FaceConfig.Damage.EXACT || f.getItemDamage() == s.getItemDamage()
            || f.getItemDamage() == OreDictionary.WILDCARD_VALUE) && (!matchNbt || ItemStack.areItemStackTagsEqual(f, s))) return true;
        if (!oreDict) return false;
        int[] a = OreDictionary.getOreIDs(f), b = OreDictionary.getOreIDs(s);
        for (int x : a) for (int y : b) if (x == y) return true;
        return false;
    }

    /** Each item's mod, looked up once (items never change mod). */
    private static final ConcurrentHashMap<Item, String> MODS = new ConcurrentHashMap<>();

    static String modOf(ItemStack s) {
        if (s == null || s.getItem() == null) return null;
        String m = MODS.get(s.getItem());
        if (m == null) {
            m = findMod(s.getItem());
            MODS.put(s.getItem(), m == null ? "" : m);
        }
        return m == null || m.isEmpty() ? null : m;
    }

    private static String findMod(Item item) {
        GameRegistry.UniqueIdentifier id = GameRegistry.findUniqueIdentifierFor(item);
        if (id != null) return id.modId;
        Object name = Item.itemRegistry.getNameForObject(item);
        String n = name == null ? null : name.toString();
        return n == null ? null : n.contains(":") ? n.substring(0, n.indexOf(':')) : "minecraft";
    }

    /** Whether the inventory holds an item like s (by this list's item rules, as if s were listed). */
    boolean holds(IInventory inv, ItemStack s) {
        if (inv instanceof com.valier.tweaks.storage.ManyStorage && damage == FaceConfig.Damage.EXACT && !oreDict) {
            return !((com.valier.tweaks.storage.ManyStorage) inv).manyPeek(s, !matchNbt)
                .isEmpty();
        }
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack in = inv.getStackInSlot(i);
            if (in != null && sameItem(in, s)) return true;
        }
        return false;
    }

    /** How many of this item to keep in the block (0: no amount), from the entry it matches (item lists only). */
    public int stockOf(ItemStack s) {
        if (kind != FaceConfig.Kind.ITEMS) return 0;
        int i = indexOf(s);
        return i < 0 ? 0 : count(i);
    }

    /** A Request face: how many of entry i to keep stocked (its amount, else a stack). */
    public int requestOf(int i) {
        ItemStack f = get(i);
        return count(i) > 0 ? count(i) : (f == null ? 64 : f.getMaxStackSize());
    }

    // ---- fluids -----------------------------------------------------------------------------------------------------

    /** Whether the list names this fluid: an entry holding it, or (EXISTING) the tank already holds it. */
    public boolean matches(FluidStack fluid, List<FluidStack> own) {
        if (fluid == null) return false;
        if (kind == FaceConfig.Kind.EXISTING) {
            if (own != null) for (FluidStack f : own) if (f.getFluid() == fluid.getFluid()) return true;
            return false;
        }
        return filled > 0 && fluids().first.containsKey(fluid.getFluid());
    }

    /** Whether the list lets this fluid through: as {@link #matches}, but a list naming no fluid lets all in. */
    public boolean allows(FluidStack fluid, List<FluidStack> own) {
        if (fluid == null) return false;
        if (kind != FaceConfig.Kind.EXISTING && !namesFluids()) return true;
        return matches(fluid, own);
    }

    public boolean namesFluids() {
        return filled > 0 && !fluids().first.isEmpty();
    }

    /** Whether an entry holds this fluid. */
    public boolean namesFluid(Fluid f) {
        return f != null && filled > 0 && fluids().first.containsKey(f);
    }

    /** mB of this fluid to keep in the tank (0: no amount): the first entry holding it. */
    public int stockOf(FluidStack fluid) {
        if (fluid == null || filled == 0) return 0;
        Integer i = fluids().first.get(fluid.getFluid());
        return i == null ? 0 : count(i);
    }

    /** A Request face: mB of this fluid to keep in the tank (the most its entries ask; 1,000 when not set), 0: not named. */
    public int requestOf(Fluid f) {
        if (f == null || filled == 0) return 0;
        Integer k = fluids().keep.get(f);
        return k == null ? 0 : k;
    }

    /** The fluid entry i holds, looked up once (read it, don't change it), or null. */
    public FluidStack fluidAt(int i) {
        if (filled == 0) return null;
        FluidStack[] at = fluids().at;
        return i >= 0 && i < at.length ? at[i] : null;
    }

    /** The fluids its entries hold, each once, in order. */
    public List<Fluid> fluidList() {
        return filled == 0 ? java.util.Collections.<Fluid>emptyList() : fluids().list;
    }

    // ---- aspects (2.8.0, Essentia Tubes) -----------------------------------------------------------------------------

    /** Whether the list names this aspect: an entry holding it, or (EXISTING) the block already holds it. */
    public boolean matchesAspect(String aspect, java.util.Collection<String> own) {
        if (aspect == null) return false;
        if (kind == FaceConfig.Kind.EXISTING) return own != null && own.contains(aspect);
        return filled > 0 && aspects().first.containsKey(aspect);
    }

    /** As {@link #matchesAspect}, but a list naming no aspect lets all through. */
    public boolean allowsAspect(String aspect, java.util.Collection<String> own) {
        if (aspect == null) return false;
        if (kind != FaceConfig.Kind.EXISTING && !namesAspects()) return true;
        return matchesAspect(aspect, own);
    }

    public boolean namesAspects() {
        return filled > 0 && !aspects().first.isEmpty();
    }

    /** Essentia of this aspect to keep in the block (0: no amount): the first entry naming it. */
    public int stockOfAspect(String aspect) {
        if (aspect == null || filled == 0) return 0;
        Integer i = aspects().first.get(aspect);
        return i == null ? 0 : count(i);
    }

    /** A Request face: essentia of this aspect to keep (the most its entries ask; 64 when not set), 0: not named. */
    public int requestOfAspect(String aspect) {
        if (aspect == null || filled == 0) return 0;
        Integer k = aspects().keep.get(aspect);
        return k == null ? 0 : k;
    }

    /** The aspect tag entry i names, or null. */
    public String aspectAt(int i) {
        if (filled == 0) return null;
        String[] at = aspects().at;
        return i >= 0 && i < at.length ? at[i] : null;
    }

    /** The aspects its entries name, each once, in order. */
    public List<String> aspectList() {
        return filled == 0 ? java.util.Collections.<String>emptyList() : aspects().list;
    }

    private AspectIndex aspects() {
        Index x = index();
        AspectIndex a = x.aspects;
        if (a == null) x.aspects = a = new AspectIndex(this);
        return a;
    }

    /** What the entries name as aspects (phials, crystals, jars...), looked up once per change. */
    static final class AspectIndex {

        final String[] at;
        final java.util.HashMap<String, Integer> first = new java.util.HashMap<>(), keep = new java.util.HashMap<>();
        final List<String> list = new ArrayList<>();

        AspectIndex(FilterList l) {
            at = new String[l.filter.length];
            for (int i = 0; i < l.filter.length; i++) {
                String a = com.valier.tweaks.storage.Essence.tag(l.filter[i]);
                if (a == null) continue;
                at[i] = a;
                if (!first.containsKey(a)) {
                    first.put(a, i);
                    list.add(a);
                }
                int k = l.count(i) > 0 ? l.count(i) : 64;
                Integer was = keep.get(a);
                keep.put(a, was == null ? k : Math.max(was, k));
            }
        }
    }

    // ---- the index --------------------------------------------------------------------------------------------------

    private Index index() {
        Index x = index;
        if (x == null || !x.fits(this)) index = x = new Index(this);
        return x;
    }

    private FluidIndex fluids() {
        Index x = index();
        FluidIndex f = x.fluids;
        if (f == null) x.fluids = f = new FluidIndex(this);
        return f;
    }

    /**
     * The entries by what they name, built when the list (or how it matches) changed. Items: an open-addressed table
     * keyed on the item, its damage (-1: any, for "ignore damage" and wildcard entries) and, when NBT counts, the NBT's
     * hash; each key leads to its entries in order, so only those (normally one) get an NBT check. Ore names: the first
     * entry carrying each. Mods: the first entry of each.
     */
    static final class Index {

        final int version;
        final FaceConfig.Kind kind;
        final FaceConfig.Damage damage;
        final boolean nbt, ore;
        final int[] order;
        // the table: parallel arrays, mask + 1 long
        Item[] items;
        int[] metas, hashes, heads;
        int mask;
        /** Per entry: the next entry with the same key, -1 at the end. */
        int[] next;
        boolean wildcards;
        /** Ore id to the first entry carrying it (ore dictionary on). */
        IntMap ores;
        /** Mod to its first entry (mod lists). */
        java.util.HashMap<String, Integer> mods;
        volatile FluidIndex fluids;
        volatile AspectIndex aspects; // 2.8.0

        Index(FilterList l) {
            version = l.version;
            kind = l.kind;
            damage = l.damage;
            nbt = l.matchNbt;
            ore = l.oreDict;
            int n = 0;
            for (ItemStack s : l.filter) if (s != null) n++;
            order = new int[n];
            n = 0;
            for (int i = 0; i < l.filter.length; i++) if (l.filter[i] != null) order[n++] = i;
            if (kind == FaceConfig.Kind.MODS) {
                mods = new java.util.HashMap<>();
                for (int i : order) {
                    String m = modOf(l.filter[i]);
                    if (m != null && !mods.containsKey(m)) mods.put(m, i);
                }
                return;
            }
            int size = 8;
            while (size < order.length * 2) size <<= 1;
            mask = size - 1;
            items = new Item[size];
            metas = new int[size];
            hashes = new int[size];
            heads = new int[size];
            next = new int[l.filter.length];
            Arrays.fill(next, -1);
            int[] tails = new int[size];
            for (int i : order) {
                ItemStack f = l.filter[i];
                if (f.getItem() == null) continue;
                int meta = damage != FaceConfig.Damage.EXACT || f.getItemDamage() == OreDictionary.WILDCARD_VALUE ? -1 : f.getItemDamage();
                if (meta == -1 && damage == FaceConfig.Damage.EXACT) wildcards = true;
                int h = nbt ? tagHash(f) : 0;
                int slot = slot(f.getItem(), meta, h);
                if (items[slot] == null) {
                    items[slot] = f.getItem();
                    metas[slot] = meta;
                    hashes[slot] = h;
                    heads[slot] = i;
                } else next[tails[slot]] = i;
                tails[slot] = i;
            }
            if (ore) {
                ores = new IntMap(order.length * 2);
                for (int i : order) for (int id : OreDictionary.getOreIDs(l.filter[i])) if (ores.get(id) < 0) ores.put(id, i);
            }
        }

        boolean fits(FilterList l) {
            return version == l.version && kind == l.kind && damage == l.damage && nbt == l.matchNbt && ore == l.oreDict;
        }

        private static int mix(Item item, int meta, int h) {
            int x = System.identityHashCode(item) * 0x9E3779B1 + meta * 31 + h;
            return x ^ (x >>> 16);
        }

        /** Where the key is, or the empty slot it would go in. */
        private int slot(Item item, int meta, int h) {
            int i = mix(item, meta, h) & mask;
            while (items[i] != null && !(items[i] == item && metas[i] == meta && hashes[i] == h)) i = (i + 1) & mask;
            return i;
        }

        /** The first entry for this key that s matches (NBT checked when it counts), or MAX. */
        private int scan(FilterList l, ItemStack s, int meta, int h) {
            int slot = slot(s.getItem(), meta, h);
            if (items[slot] == null) return MAX;
            for (int e = heads[slot]; e >= 0; e = next[e]) if (!nbt || ItemStack.areItemStackTagsEqual(l.filter[e], s)) return e;
            return MAX;
        }

        int find(FilterList l, ItemStack s) {
            if (kind == FaceConfig.Kind.MODS) {
                String m = modOf(s);
                Integer i = m == null ? null : mods.get(m);
                return i == null ? -1 : i;
            }
            int h = nbt ? tagHash(s) : 0;
            int best;
            if (damage == FaceConfig.Damage.EXACT) {
                best = scan(l, s, s.getItemDamage(), h);
                if (wildcards) best = Math.min(best, scan(l, s, -1, h));
            } else best = scan(l, s, -1, h);
            if (ore) for (int id : OreDictionary.getOreIDs(s)) {
                int i = ores.get(id);
                if (i >= 0 && i < best) best = i;
            }
            return best >= MAX ? -1 : best;
        }

        private static int tagHash(ItemStack s) {
            return s.stackTagCompound == null ? 0 : s.stackTagCompound.hashCode();
        }
    }

    /** What the entries hold as fluids, looked up once per change (Fluids.of asks registries and GregTech). */
    static final class FluidIndex {

        final FluidStack[] at;
        final IdentityHashMap<Fluid, Integer> first = new IdentityHashMap<>(), keep = new IdentityHashMap<>();
        final List<Fluid> list = new ArrayList<>();

        FluidIndex(FilterList l) {
            at = new FluidStack[l.filter.length];
            for (int i = 0; i < l.filter.length; i++) {
                FluidStack f = Fluids.of(l.filter[i]);
                if (f == null || f.getFluid() == null) continue;
                at[i] = f;
                Fluid fl = f.getFluid();
                if (!first.containsKey(fl)) {
                    first.put(fl, i);
                    list.add(fl);
                }
                int k = l.count(i) > 0 ? l.count(i) : 1000;
                Integer was = keep.get(fl);
                keep.put(fl, was == null ? k : Math.max(was, k));
            }
        }
    }

    /** A small int to int table (open addressing; values are entries, so never negative; -1: none). */
    static final class IntMap {

        int[] keys, values;
        boolean[] used;
        int mask, size;

        IntMap(int expect) {
            int n = 8;
            while (n < expect * 2) n <<= 1;
            keys = new int[n];
            values = new int[n];
            used = new boolean[n];
            mask = n - 1;
        }

        int get(int k) {
            int i = (k * 0x9E3779B1 >>> 7) & mask;
            while (used[i]) {
                if (keys[i] == k) return values[i];
                i = (i + 1) & mask;
            }
            return -1;
        }

        void put(int k, int v) {
            if ((size + 1) * 2 > keys.length) grow();
            int i = (k * 0x9E3779B1 >>> 7) & mask;
            while (used[i] && keys[i] != k) i = (i + 1) & mask;
            if (!used[i]) size++;
            used[i] = true;
            keys[i] = k;
            values[i] = v;
        }

        private void grow() {
            int[] k = keys, v = values;
            boolean[] u = used;
            keys = new int[k.length * 2];
            values = new int[k.length * 2];
            used = new boolean[k.length * 2];
            mask = keys.length - 1;
            size = 0;
            for (int i = 0; i < k.length; i++) if (u[i]) put(k[i], v[i]);
        }
    }

    // ---- saving -----------------------------------------------------------------------------------------------------

    /**
     * Its settings and every entry into t (keys shared with the 2.0 format, so an old face reads as its Allow or Deny
     * list). Entry i is saved with "Slot" i: a 2.4 reader keeps the first 18 (page 1) and skips the rest.
     */
    public void write(NBTTagCompound t) {
        write(t, 0, MAX, false);
    }

    /**
     * Its settings, and only the entries from {@code from} to {@code to - 1} (a menu's page); {@code total}: also how
     * many entries it has in all ("N", for the menu's tabs).
     */
    public void write(NBTTagCompound t, int from, int to, boolean total) {
        NBTTagList list = new NBTTagList();
        for (int i = Math.max(0, from); i < Math.min(to, filter.length); i++) {
            if (filter[i] == null && count[i] == 0) continue;
            NBTTagCompound s = filter[i] == null ? new NBTTagCompound() : filter[i].writeToNBT(new NBTTagCompound());
            s.setByte("Slot", (byte) i);
            if (count[i] > 0) s.setInteger("Keep", count[i]); // not "Count": the item's own stack size is saved under that
            list.appendTag(s);
        }
        if (list.tagCount() > 0) t.setTag("Filter", list);
        if (kind != FaceConfig.Kind.ITEMS) t.setByte("Kind", (byte) kind.ordinal());
        if (damage != FaceConfig.Damage.EXACT) t.setByte("Damage", (byte) damage.ordinal());
        if (matchNbt) t.setBoolean("MatchNbt", true);
        if (oreDict) t.setBoolean("OreDict", true);
        if (total) t.setInteger("N", entries());
    }

    /**
     * Reads what {@link #write} wrote, or a 2.0 to 2.4 list (its 18 entries are page 1). An entry whose slot is out of
     * range or taken goes into the first free one, so none is lost.
     */
    public void read(NBTTagCompound t) {
        clear();
        NBTTagList list = t.getTagList("Filter", 10);
        List<NBTTagCompound> homeless = null;
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound s = list.getCompoundTagAt(i);
            int slot = s.getByte("Slot") & 255;
            if (slot >= MAX || get(slot) != null || count(slot) != 0) {
                if (homeless == null) homeless = new ArrayList<>();
                homeless.add(s);
                continue;
            }
            load(slot, s);
        }
        if (homeless != null) for (NBTTagCompound s : homeless) {
            int free = -1;
            for (int i = 0; i < MAX && free < 0; i++) if (get(i) == null && count(i) == 0) free = i;
            if (free < 0) {
                com.valier.tweaks.ValierTweaks.LOG.warn("A filter list had more than {} entries; one couldn't be read: {}", MAX, s);
                continue;
            }
            load(free, s);
        }
        FaceConfig.Kind[] kinds = FaceConfig.Kind.values();
        kind = kinds[Math.max(0, Math.min(kinds.length - 1, t.getByte("Kind")))];
        FaceConfig.Damage[] damages = FaceConfig.Damage.values();
        damage = damages[Math.max(0, Math.min(damages.length - 1, t.getByte("Damage")))];
        matchNbt = t.getBoolean("MatchNbt");
        oreDict = t.getBoolean("OreDict");
        serverEntries = t.hasKey("N", 99) ? Math.max(0, t.getInteger("N")) : -1;
    }

    private void load(int slot, NBTTagCompound s) {
        ItemStack f = s.hasKey("id") ? ItemStack.loadItemStackFromNBT(s) : null;
        if (f != null) f.stackSize = 1;
        set(slot, f);
        setCount(slot, Math.max(0, s.getInteger("Keep")));
    }

    public void copyFrom(FilterList o) {
        filter = new ItemStack[o.filter.length];
        for (int i = 0; i < filter.length; i++) filter[i] = o.filter[i] == null ? null : o.filter[i].copy();
        count = o.count.clone();
        filled = o.filled;
        version++;
        kind = o.kind;
        damage = o.damage;
        matchNbt = o.matchNbt;
        oreDict = o.oreDict;
        serverEntries = o.serverEntries;
    }
}
