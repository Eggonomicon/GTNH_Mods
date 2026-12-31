package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;

import cpw.mods.fml.common.Loader;
import crazypants.enderio.machine.enchanter.EnchanterRecipe;
import crazypants.enderio.machine.enchanter.EnchanterRecipeManager;
import crazypants.enderio.machine.enchanter.TileEnchanter;

/**
 * 2.30.0, the Arcane Lectern: enchanting for one block. It writes EnderIO's books, enchants like a table with every
 * bookshelf, binds books to gear like an anvil that never says "too expensive", and takes enchantments off again. Half the
 * experience, and that is liquid. Each core does one thing more at once.
 */
final class LecternWork extends SoloWork {

    static final int INSCRIBE = 0, FATE = 1, BIND = 2, UNBIND = 3, LEAST = 20;
    static final String[] MODES = { "Write", "Enchant", "Bind", "Unbind" };

    static final class Inks {

        static boolean here() {
            return Loader.isModLoaded("EnderIO");
        }

        static EnchanterRecipe of(ItemStack s) {
            if (s == null) return null;
            EnchanterRecipe r = EnchanterRecipeManager.getInstance().getEnchantmentRecipeForInput(s);
            return r != null && r.isValid() ? r : null;
        }
    }

    private static boolean paper(ItemStack s) {
        return s != null && (s.getItem() == Items.writable_book || Enchanting.blank(s)) && !s.hasTagCompound();
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        if (s == null || s.getItem() == null) return false;
        switch (Math.floorMod(mode, 4)) {
            case INSCRIBE:
                return paper(s) || Inks.here() && Inks.of(s) != null;
            case FATE:
                return Enchanting.chance(s);
            case BIND:
                if (Enchanting.book(s)) return true;
                for (Enchantment e : Enchanting.all().values()) if (Enchanting.suits(e, s)) return true;
                return false;
            default:
                return Enchanting.blank(s) || !Enchanting.on(s).isEmpty() && (!Enchanting.book(s) || Enchanting.on(s).size() > 1);
        }
    }

    @Override
    boolean takes(Fluid f) {
        return f != null && f == Enchanting.experience();
    }

    @Override
    String note(TileSoloMachine m) {
        boolean lacks = m.why == TileSoloMachine.LACKS;
        switch (Math.floorMod(m.mode, 4)) {
            case INSCRIBE:
                return lacks ? "A book, what EnderIO's Enchanter asks for, and liquid experience" : "Half the Enchanter's experience";
            case FATE:
                return lacks ? String.format("Level 30 takes %,d mB of liquid experience", Enchanting.fate()) : "Always at level 30, no bookshelves";
            case BIND:
                return lacks ? "Enchanted books, gear that takes them, and liquid experience" : "Two alike in a book make the next level";
            default:
                return lacks ? "A plain book for each enchantment that comes off" : "The piece and every enchantment are kept";
        }
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        boolean some = false;
        for (int i = 0; i < TileRecipeMachine.IN; i++) some |= m.slots[i] != null;
        m.why = 0;
        if (!some) return null;
        List<ItemStack> out = new ArrayList<>();
        double[] eu = { 0 };
        int many = 1 + m.tier();
        boolean went = true;
        for (int i = 0; i < many && went; i++) {
            switch (Math.floorMod(m.mode, 4)) {
                case INSCRIBE:
                    went = Inks.here() && inscribe(m, out, eu);
                    break;
                case FATE:
                    went = fate(m, out, eu);
                    break;
                case BIND:
                    went = bind(m, out, eu);
                    break;
                default:
                    went = unbind(m, out, eu);
            }
        }
        if (out.isEmpty()) {
            if (m.why == 0) m.why = TileSoloMachine.LACKS;
            tidy(m);
            return null;
        }
        return Enchanting.job(m, out, eu[0], LEAST);
    }

    /** Whether there is room for these too, and experience for them; then that is taken. */
    private static boolean pay(TileSoloMachine m, List<ItemStack> out, long mb, ItemStack... more) {
        Fluid f = Enchanting.experience();
        if (Enchanting.poured(m, f) < mb) return false;
        List<ItemStack> all = new ArrayList<>(out);
        all.addAll(Arrays.asList(more));
        if (!m.fits(all.toArray(new ItemStack[0]), null, 1)) {
            m.why = TileRecipeMachine.FULL;
            return false;
        }
        Enchanting.drain(m, f, mb);
        out.addAll(Arrays.asList(more));
        return true;
    }

    private static int find(TileSoloMachine m, java.util.function.Predicate<ItemStack> p) {
        for (int i = 0; i < TileRecipeMachine.IN; i++) if (m.slots[i] != null && m.slots[i].stackSize > 0 && p.test(m.slots[i])) return i;
        return -1;
    }

    private static boolean inscribe(TileSoloMachine m, List<ItemStack> out, double[] eu) {
        int b = find(m, LecternWork::paper);
        if (b < 0) return false;
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack s = m.slots[i];
            EnchanterRecipe r = i == b || s == null || s.stackSize <= 0 ? null : Inks.of(s);
            if (r == null) continue;
            for (int l = r.getLevelForStackSize(s.stackSize); l > 0; l--) {
                long mb = (long) (Enchanting.points(TileEnchanter.getEnchantmentCost(r, l)) * Enchanting.LIQUID * Enchanting.SHARE);
                if (!pay(m, out, mb, Enchanting.book(r.getEnchantment(), l))) {
                    if (m.why != 0) return false;
                    continue; // less experience: a lower level
                }
                s.stackSize -= r.getItemsPerLevel() * l;
                m.slots[b].stackSize--;
                eu[0] += 2000 * l;
                return true;
            }
        }
        return false;
    }

    private static boolean fate(TileSoloMachine m, List<ItemStack> out, double[] eu) {
        int i = find(m, Enchanting::chance);
        if (i < 0 || !pay(m, out, Enchanting.fate(), Enchanting.chance(m.slots[i], m.getWorldObj().rand))) return false;
        m.slots[i].stackSize--;
        eu[0] += 10_000;
        return true;
    }

    private static boolean bind(TileSoloMachine m, List<ItemStack> out, double[] eu) {
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack s = m.slots[i];
            if (s == null || s.stackSize <= 0 || Enchanting.book(s)) continue;
            Map<Enchantment, Integer> now = null;
            List<Integer> used = new ArrayList<>();
            ItemStack q = s;
            for (int k = 0; k < TileRecipeMachine.IN; k++) if (Enchanting.book(m.slots[k]) && m.slots[k].stackSize > 0) { // all the books that suit it
                Map<Enchantment, Integer> then = Enchanting.join(q, Enchanting.on(m.slots[k]));
                if (then == null) continue;
                now = then;
                q = Enchanting.with(s, now);
                used.add(k);
            }
            if (now == null) continue;
            Map<Enchantment, Integer> more = Enchanting.added(s, now);
            if (!pay(m, out, price(more), q)) {
                if (m.why != 0) return false;
                continue;
            }
            for (int k : used) m.slots[k].stackSize--;
            s.stackSize--;
            eu[0] += Enchanting.eu(more);
            return true;
        }
        for (int i = 0; i < TileRecipeMachine.IN; i++) if (Enchanting.book(m.slots[i]) && m.slots[i].stackSize > 0) for (int k = i; k < TileRecipeMachine.IN; k++) { // two alike
            if (!Enchanting.book(m.slots[k]) || m.slots[k].stackSize < (k == i ? 2 : 1)) continue;
            Map<Enchantment, Integer> a = Enchanting.on(m.slots[i]);
            if (a.size() != 1 || !a.equals(Enchanting.on(m.slots[k]))) continue;
            Map.Entry<Enchantment, Integer> e = a.entrySet().iterator().next();
            if (e.getValue() >= e.getKey().getMaxLevel()) continue;
            if (!pay(m, out, Enchanting.experience(e.getKey(), e.getValue() + 1) / 2, Enchanting.book(e.getKey(), e.getValue() + 1))) {
                if (m.why != 0) return false;
                continue;
            }
            m.slots[i].stackSize--;
            m.slots[k].stackSize--;
            eu[0] += 2000 * (e.getValue() + 1);
            return true;
        }
        return false;
    }

    /** The books are used up, so it is only half of what writing them on would be. */
    private static long price(Map<Enchantment, Integer> l) {
        long n = 0;
        for (Map.Entry<Enchantment, Integer> e : l.entrySet()) n += Enchanting.experience(e.getKey(), e.getValue()) / 2;
        return n;
    }

    /** Takes them all off, each into a book of its own; whether it did. The Librarium does it too. */
    static boolean unbind(TileSoloMachine m, List<ItemStack> out, double[] eu) {
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack s = m.slots[i];
            Map<Enchantment, Integer> l = s == null || s.stackSize <= 0 ? null : Enchanting.on(s);
            if (l == null || l.isEmpty() || Enchanting.book(s) && l.size() < 2) continue;
            List<ItemStack> give = Enchanting.books(l);
            int need = give.size() - (Enchanting.book(s) ? 1 : 0), have = 0; // a book's own pages are one of them
            for (int k = 0; k < TileRecipeMachine.IN; k++) if (Enchanting.blank(m.slots[k])) have += m.slots[k].stackSize;
            if (have < need) continue;
            if (!Enchanting.book(s)) give.add(0, Enchanting.with(s, new LinkedHashMap<>()));
            if (!pay(m, out, 0, give.toArray(new ItemStack[0]))) return false;
            for (int k = 0; k < TileRecipeMachine.IN && need > 0; k++) if (Enchanting.blank(m.slots[k])) {
                int go = Math.min(need, m.slots[k].stackSize);
                m.slots[k].stackSize -= go;
                need -= go;
            }
            s.stackSize--;
            eu[0] += 1000 * l.size();
            return true;
        }
        return false;
    }

    @Override
    String[] pages() {
        return Inks.here() ? new String[] { "EIOEnchanter" } : new String[0];
    }
}
