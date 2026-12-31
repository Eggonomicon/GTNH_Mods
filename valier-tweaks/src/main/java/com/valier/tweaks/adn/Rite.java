package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;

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

    /** What lies in a crafting table; null when the game makes nothing of it. */
    static Rite table(ItemStack[] slots, World w) {
        AdnKey[] grid = new AdnKey[9];
        Map<AdnKey, Long> in = new LinkedHashMap<>(), out = new LinkedHashMap<>();
        List<AdnKey> tools = new ArrayList<>();
        for (int i = 0; i < 9; i++) if (slots[i] != null && slots[i].getItem() != null) grid[i] = AdnKey.of(slots[i])
            .kept();
        ItemStack made = result(grid, w);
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

    static ItemStack result(AdnKey[] grid, World w) {
        ItemStack[] s = new ItemStack[9];
        for (int i = 0; i < 9; i++) if (grid[i] != null) s[i] = grid[i].stack(1);
        return result(s, w);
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
        return circuit == r.circuit && Arrays.equals(in, r.in) && Arrays.equals(out, r.out) && Arrays.equals(need, r.need) && Arrays.equals(make, r.make)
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
        return new Rite(in, out, t.getByte("Circuit"), grid, tools);
    }
}
