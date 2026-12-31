package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.tweaks.ValierTweaks;

/**
 * 2.27.0: a single block that runs other mods' recipe lists out of its nine slots, one list for each of its modes. Every
 * recipe costs {@link #CHEAP} of the EU theirs does, on all of the core's power, and as many are done at once as that allows.
 */
abstract class BookWork extends SoloWork {

    static final int LANES = 64, LONG = 400;
    static final double CHEAP = .5;

    static final class Row {

        /** What it takes: any of these, so many of it. */
        final List<ItemStack[]> any = new ArrayList<>();
        final List<Integer> many = new ArrayList<>();
        final List<ItemStack> out = new ArrayList<>();
        final List<Integer> chance = new ArrayList<>();
        FluidStack in, to;
        double eu;
        /** What it makes keeps the tag of what went in, so it is made one at a time. */
        boolean keeps;

        Row need(int n, ItemStack... of) {
            any.add(of);
            many.add(n);
            return this;
        }

        Row give(ItemStack s, int chance) {
            if (s != null && s.getItem() != null && s.stackSize > 0 && chance > 0) {
                out.add(s.copy());
                this.chance.add(Math.min(10_000, chance));
            }
            return this;
        }
    }

    private static final class Book {

        final List<Row> rows = new ArrayList<>();
        final Map<Item, List<Row>> byIn = new IdentityHashMap<>();
        final Map<Item, List<Row>> byOut = new IdentityHashMap<>();
        final Set<Fluid> wet = new HashSet<>();
    }

    private final Book[] books;

    BookWork(int modes) {
        books = new Book[modes];
    }

    /** All the recipes of a mode. */
    abstract Collection<Row> read(int mode);

    /** This mode has to be told what to make. */
    boolean picks(int mode) {
        return false;
    }

    /** Makes the fluid a recipe wants out of what lies in its slots; whether it did. */
    boolean melt(TileSoloMachine m, FluidStack want, long has) {
        return false;
    }

    /** Things it takes in a mode beside its recipes' own. */
    boolean melts(int mode, ItemStack s) {
        return false;
    }

    /** A recipe as it is for the very things that lie there. */
    Row fit(TileSoloMachine m, Row r) {
        return r;
    }

    private Book book(int mode) {
        mode = Math.floorMod(mode, books.length);
        if (books[mode] != null) return books[mode];
        Book b = new Book();
        try {
            for (Row r : read(mode)) if (add(b, r)) b.rows.add(r);
        } catch (RuntimeException | LinkageError e) {
            ValierTweaks.LOG.error("The {} can't read all of its recipes", getClass().getSimpleName(), e);
        }
        if (MachineProfile.loaded()) books[mode] = b;
        return b;
    }

    private static boolean add(Book b, Row r) {
        if (r.any.isEmpty() && r.in == null || r.out.isEmpty() && r.to == null) return false;
        for (ItemStack[] any : r.any) {
            boolean one = false;
            for (ItemStack s : any) one |= s != null && s.getItem() != null;
            if (!one) return false;
        }
        for (ItemStack[] any : r.any) {
            Set<Item> seen = Collections.newSetFromMap(new IdentityHashMap<>());
            for (ItemStack s : any) if (s != null && s.getItem() != null && seen.add(s.getItem())) put(b.byIn, s.getItem(), r);
        }
        for (ItemStack s : r.out) put(b.byOut, s.getItem(), r);
        if (r.in != null) b.wet.add(r.in.getFluid());
        return true;
    }

    private static void put(Map<Item, List<Row>> m, Item i, Row r) {
        List<Row> l = m.computeIfAbsent(i, k -> new ArrayList<>());
        if (l.isEmpty() || l.get(l.size() - 1) != r) l.add(r);
    }

    final List<Row> rows(int mode) {
        return book(mode).rows;
    }

    /** What an entry of a crafting recipe stands for; null: nothing at all, empty: something that isn't there. */
    static ItemStack[] any(Object o) {
        if (o == null) return null;
        if (o instanceof String) o = OreDictionary.getOres((String) o);
        List<ItemStack> l = new ArrayList<>();
        for (Object s : o instanceof Collection ? (Collection<?>) o : o instanceof Object[] ? Arrays.asList((Object[]) o) : Collections.singletonList(o)) {
            if (s instanceof Item) s = new ItemStack((Item) s);
            if (s instanceof net.minecraft.block.Block) s = new ItemStack((net.minecraft.block.Block) s);
            if (s instanceof ItemStack && ((ItemStack) s).getItem() != null) l.add((ItemStack) s);
        }
        return l.toArray(new ItemStack[0]);
    }

    /** One more of these in a row, counted with those that are the same. */
    static boolean grid(Row r, Object... in) {
        for (Object o : in) {
            ItemStack[] of = any(o);
            if (of == null) continue;
            if (of.length == 0) return false;
            int at = -1;
            for (int i = 0; i < r.any.size() && at < 0; i++) if (alike(r.any.get(i), of)) at = i;
            if (at < 0) r.need(1, of);
            else r.many.set(at, r.many.get(at) + 1);
        }
        return true;
    }

    private static boolean alike(ItemStack[] a, ItemStack[] b) {
        if (a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (!TileMachine.same(a[i], b[i])) return false;
        return true;
    }

    static boolean is(ItemStack want, ItemStack s) {
        return want != null && want.getItem() == s.getItem() && (want.getItemDamage() == OreDictionary.WILDCARD_VALUE || want.getItemDamage() == s.getItemDamage())
            && (!want.hasTagCompound() || ItemStack.areItemStackTagsEqual(want, s));
    }

    static boolean is(ItemStack[] any, ItemStack s) {
        for (ItemStack w : any) if (is(w, s)) return true;
        return false;
    }

    private static boolean uses(Row r, ItemStack s) {
        for (ItemStack[] any : r.any) if (is(any, s)) return true;
        return false;
    }

    private static boolean gives(Row r, ItemStack want) {
        for (ItemStack s : r.out) if (s.getItem() == want.getItem() && s.getItemDamage() == want.getItemDamage() && (r.keeps || !s.hasTagCompound() || ItemStack.areItemStackTagsEqual(s, want))) return true;
        return false;
    }

    /** What makes the things it was told to; null: it wasn't told any this mode knows. */
    private List<Row> told(Book b, ItemStack[] make) {
        List<Row> l = null;
        for (ItemStack w : make) if (w != null && w.getItem() != null) for (Row r : b.byOut.getOrDefault(w.getItem(), Collections.emptyList())) if (gives(r, w)) {
            if (l == null) l = new ArrayList<>();
            l.add(r);
        }
        return l;
    }

    @Override
    boolean makes(ItemStack s) {
        if (s == null || s.getItem() == null) return false;
        for (int i = 0; i < books.length; i++) for (Row r : book(i).byOut.getOrDefault(s.getItem(), Collections.emptyList())) if (gives(r, s)) return true;
        return false;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        if (s == null || s.getItem() == null) return false;
        Book b = book(mode);
        List<Row> told = told(b, make);
        if (told == null && picks(mode)) return false;
        if (melts(mode, s)) return true;
        for (Row r : told != null ? told : b.byIn.getOrDefault(s.getItem(), Collections.emptyList())) if (uses(r, s)) return true;
        return false;
    }

    @Override
    boolean takes(Fluid f) {
        for (int i = 0; i < books.length; i++) if (book(i).wet.contains(f)) return true;
        return false;
    }

    static long pours(TileSoloMachine m, FluidStack f) {
        long n = 0;
        for (FluidStack q : m.fluidIn) if (q != null && q.isFluidEqual(f)) n += q.amount;
        return n;
    }

    /** What is used of each slot for one after another of these, at most so many; its length is how many, or 0 with none. */
    private static int lanes(Row r, ItemStack[] in, int[] used, int max) {
        int did = 0;
        for (; did < max; did++) {
            int[] now = used.clone();
            for (int k = 0; k < r.any.size(); k++) {
                int left = r.many.get(k);
                for (int i = 0; i < TileRecipeMachine.IN && left > 0; i++) if (in[i] != null && in[i].stackSize > now[i] && is(r.any.get(k), in[i])) {
                    int go = Math.min(left, in[i].stackSize - now[i]);
                    now[i] += go;
                    left -= go;
                }
                if (left > 0) return did;
            }
            System.arraycopy(now, 0, used, 0, now.length);
        }
        return did;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        Book b = book(m.mode);
        List<Row> told = told(b, m.filter);
        if (told == null && picks(m.mode)) {
            m.why = TileSoloMachine.PICK;
            return null;
        }
        Collection<Row> may = told;
        if (told == null) {
            may = new LinkedHashSet<>();
            for (int i = 0; i < TileRecipeMachine.IN; i++) if (m.slots[i] != null) may.addAll(b.byIn.getOrDefault(m.slots[i].getItem(), Collections.emptyList()));
            for (Row r : b.wet.isEmpty() ? Collections.<Row>emptyList() : b.rows) if (r.any.isEmpty() && pours(m, r.in) >= r.in.amount) may.add(r);
        }
        Row best = null;
        boolean some = false, full = false;
        for (Row q : may) { // the one that wants most kinds: what lies there is there for it
            int[] used = new int[TileRecipeMachine.IN];
            if (best != null && q.any.size() <= best.any.size()) continue;
            Row r = fit(m, q);
            if (lanes(r, m.slots, used, 1) < 1) continue;
            some = true;
            if (r.in != null) {
                long has = pours(m, r.in);
                if (has < r.in.amount && !(melt(m, r.in, has) && pours(m, r.in) >= r.in.amount && lanes(r, m.slots, new int[TileRecipeMachine.IN], 1) == 1)) continue;
            }
            best = r;
        }
        if (best == null) {
            for (ItemStack s : m.slots) some |= s != null && told != null && s != m.slots[TileSoloMachine.CORE];
            m.why = some ? TileSoloMachine.LACKS : 0;
            return null;
        }
        TileRecipeMachine.Job j = job(m, best);
        if (j == null) m.why = TileRecipeMachine.FULL;
        else m.why = 0;
        return j;
    }

    private TileRecipeMachine.Job job(TileSoloMachine m, Row r) {
        double one = r.eu / (m.amps() * (double) m.volts()); // ticks at no overclock
        int p = (int) Math.max(1, Math.min(r.keeps ? 1 : LANES, LONG / Math.max(1e-6, one)));
        if (r.in != null) p = (int) Math.min(p, pours(m, r.in) / r.in.amount);
        int[] used = new int[TileRecipeMachine.IN];
        p = lanes(r, m.slots, used, p);
        List<ItemStack> out = new ArrayList<>();
        List<Integer> chance = new ArrayList<>(r.chance);
        NBTTagCompound tag = null;
        for (int i = 0; i < used.length && r.keeps; i++) if (used[i] > 0 && m.slots[i].hasTagCompound()) tag = m.slots[i].getTagCompound();
        for (ItemStack s : r.out) {
            ItemStack q = s.copy();
            if (tag != null) q.setTagCompound((NBTTagCompound) tag.copy());
            out.add(q);
        }
        if (!out.isEmpty() && !r.keeps) { // on magic, now and then once more
            out.add(out.get(0).copy());
            chance.add(0);
        }
        FluidStack[] to = r.to == null ? new FluidStack[0] : new FluidStack[] { r.to.copy(), r.to.copy() };
        ItemStack[] outs = out.toArray(new ItemStack[0]);
        while (p > 0 && !m.fits(outs, to, p)) p = p * 3 / 4;
        if (p < 1) return null;
        Arrays.fill(used, 0);
        lanes(r, m.slots, used, p);
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        for (int i = 0; i < used.length; i++) if (used[i] > 0) {
            ItemStack s = m.slots[i], left = s.getItem().hasContainerItem(s) ? s.getItem().getContainerItem(s) : null;
            if (left != null && left.getItem() != null && left.stackSize > 0) { // buckets and such come out
                left = left.copy();
                left.stackSize = Math.max(1, left.stackSize * used[i] / p);
                outs = Arrays.copyOf(outs, outs.length + 1);
                outs[outs.length - 1] = outs.length > 1 ? outs[outs.length - 2] : null; // the last is the one on magic
                chance.add(Math.max(0, chance.size() - 1), 10_000);
                if (outs.length > 1) outs[outs.length - 2] = left;
                else outs[0] = left;
            }
            s.stackSize -= used[i];
        }
        if (r.in != null) {
            long left = (long) r.in.amount * p;
            for (int i = 0; i < m.fluidIn.length && left > 0; i++) if (m.fluidIn[i] != null && m.fluidIn[i].isFluidEqual(r.in)) {
                int go = (int) Math.min(left, m.fluidIn[i].amount);
                m.fluidIn[i].amount -= go;
                left -= go;
            }
        }
        j.out = outs;
        j.chance = new int[outs.length];
        for (int i = 0; i < outs.length; i++) j.chance[i] = chance.get(i);
        j.fluid = to;
        j.fluidChance = to.length == 0 ? new int[0] : new int[] { 10_000, 0 };
        j.parallel = p;
        j.total = Math.max(2, Math.ceil(one * p));
        j.power = r.eu * p / j.total;
        j.eut = (int) Math.max(1, Math.min(Integer.MAX_VALUE, Math.ceil(j.power / p)));
        tidy(m);
        m.changed = true;
        return j;
    }

    /** At x4 one in ten is made twice, and a tenth more of a fluid, from the same parts. */
    @Override
    void done(TileSoloMachine m, TileRecipeMachine.Job j) {
        double b = j.done <= 0 ? 1 : j.bonus / j.done;
        int more = b <= 1 ? 0 : (int) Math.round(500 * (b - 1) / b); // given with b again
        int n = j.chance.length;
        if (n > 1 && j.out[n - 1] != null && j.out[0] != null && TileMachine.same(j.out[n - 1], j.out[0])) j.chance[n - 1] = more;
        if (j.fluidChance.length == 2) j.fluidChance[1] = more;
    }

    static FluidStack fluid(FluidStack f, double many) {
        if (f == null || f.getFluid() == null) return null;
        FluidStack q = f.copy();
        q.amount = (int) Math.max(1, Math.round(f.amount * many));
        return q;
    }

    @Override
    String note(TileSoloMachine m) {
        return picks(m.mode) && told(book(m.mode), m.filter) == null ? "Put what it shall make under Make" : "Up to 64 at once";
    }
}
