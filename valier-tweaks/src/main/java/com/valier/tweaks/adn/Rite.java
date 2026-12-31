package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

/**
 * A recipe an Arcane Envoy knows: what one craft takes and what surely comes of it. It never makes anything itself but for
 * a crafting table's recipes, and those are looked up in the game again each time.
 */
public final class Rite {

    static final int MOST = 32;
    /** Different kinds, each once. */
    final AdnKey[] in, out;
    final long[] need, make;
    /** GregTech's circuit setting, 0 for none. */
    final int circuit;
    /** The nine slots of a crafting table's recipe, or null: a machine's. */
    final AdnKey[] grid;
    /** A table's tools: they wear and stay. A machine's moulds and lenses: the player puts them in. */
    final AdnKey[] tools;
    private final int hash;
    /** A recipe of the arcane worktable, and Thaumcraft's own object for it once found. */
    private boolean arcane;
    Object recipe;
    /** For each kind it takes, the ore dictionary's name whose things may all stand in for it, or null; null: for none. */
    String[] ores;
    /** Others of those names are taken when the ones above run out. */
    boolean any;
    /** The recipe an Envoy knows that this one is, with other ingredients; or null. */
    private Rite root;
    private Map<List<AdnKey>, Rite> others;

    private Rite(Map<AdnKey, Long> in, Map<AdnKey, Long> out, int circuit, AdnKey[] grid, List<AdnKey> tools) {
        this.in = in.keySet()
            .toArray(new AdnKey[0]);
        this.out = out.keySet()
            .toArray(new AdnKey[0]);
        need = longs(in);
        make = longs(out);
        this.circuit = circuit;
        this.grid = grid;
        this.tools = tools.toArray(new AdnKey[0]);
        hash = ((Arrays.hashCode(this.in) * 31 + Arrays.hashCode(this.out)) * 31 + Arrays.hashCode(need) * 7 + Arrays.hashCode(make)) * 31 + circuit
            + (grid == null ? 0 : Arrays.hashCode(grid));
    }

    private static long[] longs(Map<AdnKey, Long> m) {
        long[] a = new long[m.size()];
        int i = 0;
        for (long n : m.values()) a[i++] = n;
        return a;
    }

    /** A machine's; null when it makes nothing or takes nothing. */
    static Rite machine(Map<AdnKey, Long> in, Map<AdnKey, Long> out, int circuit, List<AdnKey> keep) {
        in.values()
            .removeIf(n -> n <= 0);
        out.values()
            .removeIf(n -> n <= 0);
        if (in.isEmpty() || out.isEmpty() || in.size() > MOST || out.size() > MOST) return null;
        return new Rite(in, out, Math.max(0, Math.min(24, circuit)), null, keep);
    }

    // ---- one thing for another -------------------------------------------------------------------------------------------------

    /** As its Envoy knows it. */
    Rite root() {
        return root == null ? this : root;
    }

    Rite ores(Map<AdnKey, String> names) {
        if (names.isEmpty()) return this;
        String[] o = new String[in.length];
        boolean has = false;
        for (int i = 0; i < in.length; i++) has |= (o[i] = names.get(in[i])) != null;
        ores = has ? o : null;
        return this;
    }

    /** The same, taking others of its ores too or no longer. */
    Rite any(boolean yes) {
        Rite r = read(write());
        r.any = yes && r.ores != null;
        return r;
    }

    /** The ore dictionary's name that stands for just those things, k one of them; null when none does. */
    static String ore(AdnKey k, List<AdnKey> alts) {
        if (k == null || k.kind != AdnKey.ITEM || alts.size() < 2) return null;
        String best = null;
        int least = Integer.MAX_VALUE;
        for (int id : OreDictionary.getOreIDs(k.stack(1))) {
            String name = OreDictionary.getOreName(id);
            List<ItemStack> all = OreDictionary.getOres(name);
            if (all.size() >= least || all.size() > alts.size() && alts.size() < AdnMessage.Write.EACH) continue;
            boolean has = true;
            for (AdnKey a : alts) has &= a.kind == AdnKey.ITEM && is(all, a);
            if (!has) continue;
            best = name;
            least = all.size();
        }
        return best;
    }

    private static boolean is(List<ItemStack> all, AdnKey a) {
        for (ItemStack s : all) if (s != null && s.getItem() == a.item && (s.getItemDamage() == a.damage || s.getItemDamage() == Short.MAX_VALUE)) return true;
        return false;
    }

    /** What else the i-th kind may be. */
    List<AdnKey> others(int i) {
        List<AdnKey> l = new ArrayList<>();
        if (ores == null || i >= ores.length || ores[i] == null) return l;
        for (ItemStack s : OreDictionary.getOres(ores[i])) {
            if (s == null || s.getItem() == null) continue;
            if (s.getItemDamage() != Short.MAX_VALUE) l.add(AdnKey.of(s));
            else for (int d = 0; d < 16; d++) l.add(new AdnKey(s.getItem(), d, null));
        }
        return l;
    }

    /** This recipe of other things (one for each kind of {@link #in}); null when the game makes something else of them. */
    Rite of(AdnKey[] now, World w, UUID owner) {
        List<AdnKey> key = Arrays.asList(now);
        if (others != null && others.containsKey(key)) return others.get(key);
        if (others == null || others.size() >= 64) others = new HashMap<>();
        Rite r;
        if (grid != null) {
            ItemStack[] s = new ItemStack[9];
            for (int i = 0; i < 9; i++) if (grid[i] != null) {
                AdnKey k = grid[i];
                for (int j = 0; j < in.length; j++) if (in[j].equals(grid[i])) k = now[j];
                s[i] = k.stack(1);
            }
            r = arcane ? arcane(s, w, owner) : table(s, w);
            if (r != null && !(r.out[0].equals(out[0]) && r.make[0] == make[0])) r = null;
        } else {
            Map<AdnKey, Long> ins = new LinkedHashMap<>(), outs = new LinkedHashMap<>();
            for (int i = 0; i < in.length; i++) ins.merge(now[i], need[i], Long::sum);
            for (int i = 0; i < out.length; i++) outs.put(out[i], make[i]);
            r = new Rite(ins, outs, circuit, null, Arrays.asList(tools));
        }
        if (r != null) r.root = root();
        others.put(key, r);
        return r;
    }

    boolean arcane() {
        return arcane;
    }

    /** What its table makes of that now. */
    ItemStack now(ItemStack[] slots, World w, UUID owner) {
        if (!arcane) return result(slots, w);
        Object[] a = com.valier.tweaks.pipe.EssentiaMover.TC ? Arcana.result(slots, w, owner, this) : null;
        return a == null ? null : (ItemStack) a[0];
    }

    /** What lies in an arcane worktable; null when its owner can make nothing of it. */
    @SuppressWarnings("unchecked")
    static Rite arcane(ItemStack[] slots, World w, UUID owner) {
        Object[] a = com.valier.tweaks.pipe.EssentiaMover.TC ? Arcana.result(slots, w, owner, null) : null;
        Rite r = a == null ? null : table(slots, (ItemStack) a[0], (Map<AdnKey, Long>) a[1]);
        if (r != null) r.arcane = true;
        return r;
    }

    /** What lies in a crafting table; null when the game makes nothing of it. */
    static Rite table(ItemStack[] slots, World w) {
        ItemStack[] one = new ItemStack[9];
        for (int i = 0; i < 9; i++) if (slots[i] != null && slots[i].getItem() != null) one[i] = AdnKey.of(slots[i])
            .stack(1);
        return table(slots, result(one, w), java.util.Collections.emptyMap());
    }

    private static Rite table(ItemStack[] slots, ItemStack made, Map<AdnKey, Long> also) {
        AdnKey[] grid = new AdnKey[9];
        Map<AdnKey, Long> in = new LinkedHashMap<>(), out = new LinkedHashMap<>();
        List<AdnKey> tools = new ArrayList<>();
        for (int i = 0; i < 9; i++) if (slots[i] != null && slots[i].getItem() != null) grid[i] = AdnKey.of(slots[i])
            .kept();
        if (made == null || made.stackSize <= 0) return null;
        out.put(AdnKey.of(made)
            .kept(), (long) made.stackSize);
        for (AdnKey k : grid) if (k != null) {
            ItemStack left = left(k.stack(1));
            if (left != null && left.getItem() == k.item) tools.add(k);
            else {
                in.merge(k, 1L, Long::sum);
                if (left != null) out.merge(AdnKey.of(left), (long) left.stackSize, Long::sum);
            }
        }
        in.putAll(also);
        return in.isEmpty() ? null : new Rite(in, out, 0, grid, tools);
    }

    /** What stays of an item in a crafting table, or null. */
    static ItemStack left(ItemStack s) {
        if (!s.getItem()
            .hasContainerItem(s)) return null;
        ItemStack c = s.getItem()
            .getContainerItem(s);
        return c == null || c.getItem() == null || c.isItemStackDamageable() && c.getItemDamage() > c.getMaxDamage() || c.stackSize <= 0 ? null : c;
    }

    static ItemStack result(ItemStack[] slots, World w) {
        InventoryCrafting c = new InventoryCrafting(new Container() {

            @Override
            public boolean canInteractWith(EntityPlayer p) {
                return true;
            }
        }, 3, 3);
        for (int i = 0; i < 9; i++) c.setInventorySlotContents(i, slots[i]);
        ItemStack s = CraftingManager.getInstance()
            .findMatchingRecipe(c, w);
        return s == null || s.getItem() == null ? null : s.copy();
    }

    /** What it is for: what it makes first. */
    AdnKey makes() {
        return out[0];
    }

    boolean takes(AdnKey k) {
        for (AdnKey i : in) if (i.equals(k)) return true;
        for (AdnKey i : tools) if (i.equals(k)) return true;
        return false;
    }

    long back(AdnKey k) {
        for (int i = 0; i < out.length; i++) if (out[i].equals(k)) return make[i];
        return 0;
    }

    @Override
    public int hashCode() {
        return hash;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Rite) || o.hashCode() != hash) return false;
        Rite r = (Rite) o;
        return circuit == r.circuit && arcane == r.arcane && Arrays.equals(in, r.in) && Arrays.equals(out, r.out) && Arrays.equals(need, r.need) && Arrays.equals(make, r.make)
            && Arrays.equals(grid, r.grid);
    }

    private static NBTTagList write(AdnKey[] k, long[] n) {
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < k.length; i++) l.appendTag(k[i] == null ? new NBTTagCompound() : k[i].write(n == null ? 1 : n[i]));
        return l;
    }

    private static boolean read(NBTTagList l, Map<AdnKey, Long> to) {
        for (int i = 0; i < l.tagCount(); i++) {
            AdnKey k = AdnKey.read(l.getCompoundTagAt(i));
            if (k == null) return false;
            to.merge(k, l.getCompoundTagAt(i)
                .getLong("N"), Long::sum);
        }
        return true;
    }

    NBTTagCompound write() {
        NBTTagCompound t = new NBTTagCompound();
        t.setTag("In", write(in, need));
        t.setTag("Out", write(out, make));
        if (circuit > 0) t.setByte("Circuit", (byte) circuit);
        if (grid != null) t.setTag("Grid", write(grid, null));
        if (tools.length > 0) t.setTag("Tools", write(tools, null));
        if (arcane) t.setBoolean("Arcane", true);
        if (any) t.setBoolean("Any", true);
        if (ores != null) {
            NBTTagList l = new NBTTagList();
            for (String o : ores) l.appendTag(new net.minecraft.nbt.NBTTagString(o == null ? "" : o));
            t.setTag("Ores", l);
        }
        if (root != null) t.setTag("Root", root.write());
        return t;
    }

    /** Null when something in it is gone from the game. */
    static Rite read(NBTTagCompound t) {
        Map<AdnKey, Long> in = new LinkedHashMap<>(), out = new LinkedHashMap<>();
        if (!read(t.getTagList("In", 10), in) || !read(t.getTagList("Out", 10), out) || in.isEmpty() || out.isEmpty()) return null;
        AdnKey[] grid = null;
        if (t.hasKey("Grid")) {
            NBTTagList l = t.getTagList("Grid", 10);
            grid = new AdnKey[9];
            for (int i = 0; i < 9 && i < l.tagCount(); i++) if (!l.getCompoundTagAt(i)
                .hasNoTags()) grid[i] = AdnKey.read(l.getCompoundTagAt(i));
        }
        List<AdnKey> tools = new ArrayList<>();
        NBTTagList l = t.getTagList("Tools", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            AdnKey k = AdnKey.read(l.getCompoundTagAt(i));
            if (k != null) tools.add(k);
        }
        Rite r = new Rite(in, out, t.getByte("Circuit"), grid, tools);
        r.arcane = t.getBoolean("Arcane");
        if (t.hasKey("Ores")) {
            l = t.getTagList("Ores", 8);
            r.ores = new String[r.in.length];
            for (int i = 0; i < r.in.length && i < l.tagCount(); i++) r.ores[i] = l.getStringTagAt(i)
                .isEmpty() ? null : l.getStringTagAt(i);
            r.any = t.getBoolean("Any");
        }
        if (t.hasKey("Root")) r.root = read(t.getCompoundTag("Root"));
        return r;
    }
}
