package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.storage.BarrelClicks;
import com.valier.tweaks.storage.ChannelAccess;

/**
 * 2.25.0: one that makes what it is told from more kinds of parts, or more of them, than its slots hold. What it was told to
 * make decides which parts it lets in; those wait in drawers of their own. Barrels fill the drawers at once.
 */
abstract class DrawerWork extends GrandWork {

    static final int LANES = 64, LONG = 400, STOCK = 4096;
    static final String PARTS = "Parts";

    static class Row {

        ItemStack[] out;
        /** By {@link #part}: the item and how many. */
        final Map<String, ItemStack> in = new LinkedHashMap<>();
        final List<FluidStack> fluid = new ArrayList<>();
        /** Those of its parts that are only lent: one set is enough for any number, and stays in the drawers. */
        final java.util.Set<String> lent = new java.util.HashSet<>();
        int tier;

        /** EU for one, but for what depends on the machine. */
        double eu() {
            return 0;
        }
    }

    /** The ways to make this. */
    abstract List<? extends Row> of(ItemStack out);

    abstract List<? extends Row> all();

    static String name(ItemStack s) {
        return Item.itemRegistry.getNameForObject(s.getItem()) + "@" + s.getItemDamage();
    }

    /** The few parts that only their tag tells apart, such as a flower or a GregTech arrowhead: by name, then by tag. */
    private static final Map<String, Map<NBTTagCompound, String>> TAGS = new java.util.concurrent.ConcurrentHashMap<>();

    /** What a drawer calls it, or null for one with a tag no recipe asks for. */
    static String label(ItemStack s) {
        if (!s.hasTagCompound()) return name(s);
        Map<NBTTagCompound, String> kinds = TAGS.get(name(s));
        return kinds == null ? null : kinds.get(s.getTagCompound());
    }

    /** The same for a recipe's part: from now on its tag is known. */
    static String learn(ItemStack s) {
        return !s.hasTagCompound() ? name(s) : TAGS.computeIfAbsent(name(s), k -> new java.util.concurrent.ConcurrentHashMap<>()).computeIfAbsent(s.getTagCompound(), t -> name(s) + "#" + t);
    }

    static ItemStack stack(String name, int n) {
        int tag = name.indexOf('#'), end = tag < 0 ? name.length() : tag, at = name.lastIndexOf('@', end - 1);
        Item i = at < 1 ? null : (Item) Item.itemRegistry.getObject(name.substring(0, at));
        if (i == null) return null;
        ItemStack s = new ItemStack(i, n, Integer.parseInt(name.substring(at + 1, end)));
        if (tag < 0) return s;
        Map<NBTTagCompound, String> kinds = TAGS.get(name(s));
        if (kinds != null) for (Map.Entry<NBTTagCompound, String> e : kinds.entrySet()) if (e.getValue().equals(name)) {
            s.setTagCompound((NBTTagCompound) e.getKey().copy());
            return s;
        }
        try {
            s.setTagCompound((NBTTagCompound) net.minecraft.nbt.JsonToNBT.func_150315_a(name.substring(tag + 1)));
        } catch (net.minecraft.nbt.NBTException | ClassCastException odd) {}
        return s;
    }

    /** What an item counts as in a recipe. */
    String part(String name) {
        return name;
    }

    static DrawerWork at(TileGrandMachine m) {
        SoloWork w = MachineProfile.gregTech() && ComponentSlots.drawers(m.kind()) ? GrandWork.of(m.kind()) : null;
        return w instanceof DrawerWork ? (DrawerWork) w : null;
    }

    /** How many of a part it keeps for what it was told to make; 0: it is none of its parts. */
    int keeps(ItemStack[] make, String part) {
        long n = 0;
        for (ItemStack w : make) if (w != null) for (Row r : of(w)) {
            ItemStack i = r.in.get(part);
            if (i != null) n = Math.max(n, r.lent.contains(part) ? i.stackSize : Math.max(2L * i.stackSize, Math.min(STOCK, (long) i.stackSize * LANES)));
        }
        return (int) Math.min(1 << 30, n);
    }

    @Override
    boolean makes(ItemStack s) {
        return s != null && s.getItem() != null && !of(s).isEmpty();
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        String k = s == null || s.getItem() == null ? null : label(s);
        return k != null && keeps(make, part(k)) > 0;
    }

    @Override
    boolean takes(Fluid f) {
        for (Row r : all()) for (FluidStack q : r.fluid) if (q.getFluid() == f) return true;
        return false;
    }

    // ---- the drawers ----------------------------------------------------------------------------------------------------

    static NBTTagCompound parts(TileGrandMachine m) {
        return m.own.getCompoundTag(PARTS); // without any: an empty one that is not kept
    }

    /** All of a tag's counts, by what they count as. */
    Map<String, Long> stock(TileGrandMachine m) {
        NBTTagCompound t = parts(m);
        Map<String, Long> all = new HashMap<>();
        for (Object o : t.func_150296_c()) all.merge(part((String) o), (long) t.getInteger((String) o), Long::sum);
        return all;
    }

    /** How many more of this it takes. */
    int room(TileGrandMachine m, ItemStack s) {
        String k = label(s);
        return k == null ? 0 : room(m, k);
    }

    final int room(TileGrandMachine m, String name) {
        String k = part(name);
        int keep = keeps(m.filter, k);
        if (keep <= 0) return 0;
        NBTTagCompound t = parts(m);
        for (Object o : t.func_150296_c()) if (o.equals(name) || part((String) o).equals(k)) keep -= t.getInteger((String) o);
        return Math.max(0, keep);
    }

    static boolean lets(TileGrandMachine m, ItemStack s) {
        DrawerWork w = s == null || s.getItem() == null || label(s) == null ? null : at(m);
        return w != null && w.room(m, s) > 0;
    }

    void put(TileGrandMachine m, String name, int n) {
        add(m, PARTS, name, n);
    }

    static void add(TileGrandMachine m, String tag, String name, int n) {
        if (n <= 0) return;
        NBTTagCompound t = m.own.getCompoundTag(tag);
        t.setInteger(name, t.getInteger(name) + n);
        m.own.setTag(tag, t);
        m.changed = true;
    }

    static boolean slot(TileGrandMachine m, int i) {
        return slot(m.kind(), i);
    }

    static boolean slot(MachineKind k, int i) {
        return i >= 0 && i < TileRecipeMachine.IN || ComponentSlots.wide(k) && (i == ComponentSlots.FIRST || i == ComponentSlots.FIRST + 1);
    }

    /** From a barrel straight to the drawers, as many as they take. */
    static boolean draw(TileGrandMachine m, String scope, String barrel) {
        DrawerWork w = at(m);
        if (w == null) return false;
        ItemStack p = ChannelAccess.peekItem(scope, barrel);
        if (!lets(m, p)) return true;
        ItemStack got = ChannelAccess.takeItem(scope, barrel, w.room(m, p));
        if (got != null && got.stackSize > 0) w.put(m, label(got), got.stackSize);
        return true;
    }

    /** Puts what lies in its slots into the drawers, and gives back what it has no use for any more. */
    static void sweep(TileGrandMachine m) {
        DrawerWork w = at(m);
        if (w == null) return;
        for (int i = 0; i < m.slots.length; i++) {
            ItemStack s = m.slots[i];
            if (!slot(m, i) || s == null || label(s) == null) continue;
            int n = Math.min(s.stackSize, w.room(m, s));
            if (n <= 0) continue;
            w.put(m, label(s), n);
            if ((s.stackSize -= n) <= 0) m.slots[i] = null;
        }
        w.swept(m);
        if (m.job == null) w.back(m);
    }

    void swept(TileGrandMachine m) {}

    void back(TileGrandMachine m) {
        for (Object o : parts(m).func_150296_c().toArray()) if (keeps(m.filter, part((String) o)) <= 0) {
            back(m, PARTS, (String) o);
            return; // one kind at a time
        }
    }

    /** Gives this back: to the barrels for what it makes, or by its slots. */
    static void back(TileGrandMachine m, String tag, String k) {
        NBTTagCompound t = m.own.getCompoundTag(tag);
        int n = t.getInteger(k);
        ItemStack s = stack(k, 1);
        if (s != null && n > 0) {
            s.stackSize = n;
            n -= m.away(s);
            for (int i = TileRecipeMachine.IN; n > 0 && i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) if (m.slots[i] == null) {
                m.slots[i] = stack(k, Math.min(n, Math.min(64, s.getMaxStackSize())));
                n -= m.slots[i].stackSize;
            }
        }
        if (n > 0 && s != null) t.setInteger(k, n);
        else t.removeTag(k);
        if (t.hasNoTags()) m.own.removeTag(tag);
        m.changed = true;
    }

    /** They drop, and what would be more than 64 stacks of a kind drops in a barrel. */
    static void broken(TileGrandMachine m, String... tags) {
        for (String tag : tags) {
            NBTTagCompound t = m.own.getCompoundTag(tag);
            for (Object o : t.func_150296_c()) {
                int n = t.getInteger((String) o);
                ItemStack one = stack((String) o, 1);
                if (one == null || n <= 0) continue;
                int max = Math.min(64, one.getMaxStackSize());
                if (n > 64 * max) drop(m, BarrelClicks.filled(one, n));
                else for (; n > 0; n -= max) drop(m, stack((String) o, Math.min(max, n)));
            }
            m.own.removeTag(tag);
        }
    }

    static void drop(TileGrandMachine m, ItemStack s) {
        m.getWorldObj().spawnEntityInWorld(new EntityItem(m.getWorldObj(), m.xCoord + .5, m.yCoord + .5, m.zCoord + .5, s));
    }

    // ---- its work -------------------------------------------------------------------------------------------------------

    private static long pours(TileSoloMachine m, FluidStack f) {
        long n = 0;
        for (FluidStack q : m.fluidIn) if (q != null && q.isFluidEqual(f)) n += q.amount;
        return n;
    }

    /** How many its parts and fluids are enough for. */
    private static int enough(TileGrandMachine m, Row r, Map<String, Long> t) {
        long n = LANES;
        for (Map.Entry<String, ItemStack> e : r.in.entrySet()) {
            long sets = t.getOrDefault(e.getKey(), 0L) / e.getValue().stackSize;
            if (sets < 1 || !r.lent.contains(e.getKey())) n = Math.min(n, sets);
        }
        for (FluidStack f : r.fluid) if (n > 0) n = Math.min(n, pours(m, f) / f.amount);
        return (int) n;
    }

    /** What else it lacks for this, or null. */
    String lacks(TileGrandMachine m, Row r) {
        return null;
    }

    /** How many of those it has what else it needs for. */
    int most(TileGrandMachine m, Row r, int have) {
        return have;
    }

    /** Ticks for one at no overclock, all of its power at hand. */
    double ticks(TileGrandMachine m, Row r) {
        return r.eu() * m.power() / (m.amps() * (double) m.volts());
    }

    /** EU for one as the machine is now. */
    double eu(TileGrandMachine m, Row r) {
        return r.eu() * m.power();
    }

    void begun(TileGrandMachine m, Row r, TileRecipeMachine.Job j) {}

    String busy(TileGrandMachine m) {
        return null;
    }

    @Override
    String note(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (!told(m.filter)) return "Put the " + thing() + " under Make";
        if (m.job != null) return busy(m);
        String lack = null;
        int few = Integer.MAX_VALUE;
        Map<String, Long> t = null;
        for (ItemStack w : m.filter) for (Row r : of(w)) {
            if (r.tier > m.tier()) {
                if (lack == null) lack = "Core: " + gregtech.api.enums.GTValues.VN[r.tier] + " or higher";
                continue;
            }
            if (t == null) t = stock(m);
            int kinds = 0;
            String s = null;
            for (Map.Entry<String, ItemStack> e : r.in.entrySet()) {
                long left = e.getValue().stackSize - t.getOrDefault(e.getKey(), 0L);
                if (left > 0 && kinds++ == 0) s = "Lacks " + left + " " + e.getValue().getDisplayName();
            }
            for (FluidStack f : r.fluid) {
                long left = f.amount - pours(m, f);
                if (left > 0 && kinds++ == 0) s = "Lacks " + left + " mB " + f.getLocalizedName();
            }
            String other = lacks(m, r);
            if (other != null && kinds++ == 0) s = other;
            if (kinds > 0 && kinds < few) {
                few = kinds;
                lack = kinds > 1 ? s + ", and " + (kinds - 1) + " more" : s;
            }
        }
        return lack;
    }

    String thing() {
        return "circuit";
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (!told(m.filter)) {
            m.why = TileSoloMachine.PICK;
            return null;
        }
        int why = 0;
        Map<String, Long> stock = null;
        for (ItemStack w : m.filter) for (Row r : of(w)) {
            if (r.tier > m.tier()) {
                if (why == 0) why = TileSoloMachine.BETTER_CORE;
                continue;
            }
            if (stock == null) stock = stock(m);
            int have = most(m, r, enough(m, r, stock));
            if (have < 1 || lacks(m, r) != null) {
                if (!stock.isEmpty()) why = TileSoloMachine.LACKS;
                continue;
            }
            double each = eu(m, r), one = ticks(m, r);
            int p = (int) Math.max(1, Math.min(have, LONG / one));
            ItemStack[] out = new ItemStack[r.out.length + 1];
            for (int i = 0; i < r.out.length; i++) out[i] = r.out[i].copy();
            out[r.out.length] = r.out[0].copy(); // on magic, now and then once more
            while (p > 0 && !m.fits(out, null, p)) p = p * 3 / 4;
            if (p < 1) {
                m.why = TileRecipeMachine.FULL;
                return null;
            }
            TileRecipeMachine.Job j = new TileRecipeMachine.Job();
            j.out = out;
            j.chance = sure(out.length);
            j.chance[r.out.length] = 0;
            j.fluid = new FluidStack[0];
            j.fluidChance = new int[0];
            j.parallel = p;
            j.total = Math.max(2, Math.ceil(one * p));
            j.power = each * p / j.total;
            j.eut = (int) Math.max(1, Math.min(Integer.MAX_VALUE, Math.ceil(j.power / p)));
            for (Map.Entry<String, ItemStack> e : r.in.entrySet()) if (!r.lent.contains(e.getKey())) use(m, e.getKey(), e.getValue().stackSize * p);
            for (FluidStack f : r.fluid) {
                long left = (long) f.amount * p;
                for (int i = 0; i < m.fluidIn.length && left > 0; i++) if (m.fluidIn[i] != null && m.fluidIn[i].isFluidEqual(f)) {
                    int go = (int) Math.min(left, m.fluidIn[i].amount);
                    m.fluidIn[i].amount -= go;
                    left -= go;
                }
            }
            begun(m, r, j);
            tidy(m);
            m.why = 0;
            m.changed = true;
            return j;
        }
        m.why = why;
        return null;
    }

    final void use(TileGrandMachine m, String key, int n) {
        NBTTagCompound t = parts(m);
        for (Object o : t.func_150296_c().toArray()) {
            String k = (String) o;
            if (n <= 0 || !part(k).equals(key)) continue;
            int go = Math.min(n, t.getInteger(k));
            n -= go;
            if (t.getInteger(k) > go) t.setInteger(k, t.getInteger(k) - go);
            else t.removeTag(k);
        }
        if (t.hasNoTags()) m.own.removeTag(PARTS);
    }

    /** At x4 one in ten is made twice, from the parts for one. */
    @Override
    void done(TileSoloMachine m, TileRecipeMachine.Job j) {
        double b = j.done <= 0 ? 1 : j.bonus / j.done;
        j.chance[j.chance.length - 1] = b <= 1 ? 0 : (int) Math.round(500 * (b - 1) / b); // done with b again when it is given
    }
}
