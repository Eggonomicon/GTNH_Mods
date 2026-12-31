package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.Fluid;

import cpw.mods.fml.common.Loader;

/**
 * 2.30.0, the Arcane Librarium: a book read into it is known for good, so it can put that enchantment on anything, or write
 * it down again, as often as it has ink for. Its ink is whatever it is given: mana, life essence, essentia or liquid
 * experience, each for half of what that mod's own enchanter takes. Better cores go past an enchantment's highest level.
 */
final class LibraryWork extends GrandWork {

    static final int MIN_TIER = 3, BIND = 0, EXALT = 1, INSCRIBE = 2, UNBIND = 3, FATE = 4, LEAST = 20, HOLD = 1024, MOST = 9;
    static final String[] MODES = { "Bind", "Exalt", "Write", "Unbind", "Enchant" };
    static final String BOOKS = "Library", CREDIT = "Credit", WORTH = "Worth", TURN = "Turn";
    private static final int[] COLOURS = { 0x18A8FF, 0xFF1830, 0x9A3CFF, 0x5CE020 };

    static boolean available() {
        return MachineProfile.gregTech() && donor() != null && inks() != null;
    }

    private static ItemStack find(String mod, String name) {
        net.minecraft.item.Item i = (net.minecraft.item.Item) net.minecraft.item.Item.itemRegistry.getObject(mod + ":" + name);
        return i == null ? null : new ItemStack(i);
    }

    /** Thaumic Tinkerer's enchanter. */
    static ItemStack donor() {
        return find("ThaumicTinkerer", "enchanter");
    }

    static ItemStack inks() {
        return find("EnderIO", "blockEnchanter");
    }

    // ---- what it knows ------------------------------------------------------------------------------------------------------------

    static int known(TileGrandMachine m) {
        return m.own.getCompoundTag(BOOKS).func_150296_c().size();
    }

    static int knows(TileGrandMachine m, Enchantment e) {
        return m.own.getCompoundTag(BOOKS).getInteger(e.getName());
    }

    /** Whether there is anything new in it. */
    static boolean teaches(TileGrandMachine m, ItemStack s) {
        for (Map.Entry<Enchantment, Integer> e : Enchanting.on(s).entrySet()) if (knows(m, e.getKey()) < Math.min(e.getValue(), e.getKey().getMaxLevel())) return true;
        return false;
    }

    private static void learn(TileGrandMachine m, ItemStack s) {
        NBTTagCompound t = m.own.getCompoundTag(BOOKS);
        for (Map.Entry<Enchantment, Integer> e : Enchanting.on(s).entrySet()) {
            int l = Math.min(e.getValue(), e.getKey().getMaxLevel());
            if (t.getInteger(e.getKey().getName()) < l) t.setInteger(e.getKey().getName(), l);
        }
        m.own.setTag(BOOKS, t);
        m.changed = true;
    }

    /** All it knows in one book, for when it is broken; null: it knows nothing. */
    static ItemStack tome(TileGrandMachine m) {
        NBTTagCompound t = m.own.getCompoundTag(BOOKS);
        ItemStack s = new ItemStack(Items.enchanted_book);
        boolean any = false;
        for (Object o : t.func_150296_c()) {
            Enchantment e = Enchanting.all().get(o);
            if (e == null) continue;
            Items.enchanted_book.addEnchantment(s, new EnchantmentData(e, t.getInteger((String) o)));
            any = true;
        }
        m.own.removeTag(BOOKS);
        return any ? s.setStackDisplayName("Tome of the Librarium") : null;
    }

    /** Levels past the highest that this core reaches. */
    static int over(int tier) {
        return tier >= 8 ? 3 : tier >= 6 ? 2 : tier >= 4 ? 1 : 0;
    }

    /** What it was told to write and can. */
    private static Map<Enchantment, Integer> wanted(TileGrandMachine m, boolean exalt) {
        Map<Enchantment, Integer> l = new LinkedHashMap<>();
        for (ItemStack w : m.filter) if (Enchanting.book(w)) for (Map.Entry<Enchantment, Integer> e : Enchanting.on(w).entrySet()) {
            int has = knows(m, e.getKey()), most = e.getKey().getMaxLevel();
            if (has <= 0) continue;
            l.merge(e.getKey(), exalt && most > 1 && has >= most ? most + over(m.tier()) : Math.min(has, e.getValue()), Math::max);
        }
        return l;
    }

    // ---- what it takes ------------------------------------------------------------------------------------------------------------

    @Override
    boolean makes(ItemStack s) {
        return Enchanting.book(s) && !Enchanting.on(s).isEmpty();
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        if (s == null || s.getItem() == null) return false;
        if (Enchanting.book(s)) return true;
        switch (Math.floorMod(mode, MODES.length)) {
            case INSCRIBE:
                return Enchanting.blank(s);
            case UNBIND:
                return Enchanting.blank(s) || !Enchanting.on(s).isEmpty();
            case FATE:
                return Enchanting.chance(s);
            default:
                for (ItemStack w : make) for (Enchantment e : Enchanting.on(w).keySet()) if (Enchanting.suits(e, s)) return true;
                return false;
        }
    }

    /** Of books it only takes those it can learn from. */
    static boolean slot(TileGrandMachine m, ItemStack s) {
        return !Enchanting.book(s) || teaches(m, s) || Math.floorMod(m.mode, MODES.length) == UNBIND && Enchanting.on(s).size() > 1;
    }

    @Override
    boolean takes(Fluid f) {
        return f != null && (f == Enchanting.experience() || MoonshadeWork.Blood.here() && f == MoonshadeWork.Blood.fluid());
    }

    /** How much more essentia it stores for what it was told to write. */
    int thirst(TileGrandMachine m, String aspect) {
        if (Math.floorMod(m.mode, MODES.length) > INSCRIBE) return 0;
        for (Map.Entry<Enchantment, Integer> e : wanted(m, m.mode == EXALT).entrySet()) {
            Map<String, Integer> l = Enchanting.essentia(e.getKey(), e.getValue());
            if (l == null) continue;
            if (aspect != null) {
                if (l.containsKey(aspect)) return Math.max(0, Math.max(HOLD, 2 * l.get(aspect)) - m.essentia.getOrDefault(aspect, 0));
            } else for (Map.Entry<String, Integer> q : l.entrySet()) if (m.essentia.getOrDefault(q.getKey(), 0) < Math.max(HOLD, 2 * q.getValue())) return 1;
        }
        return 0;
    }

    // ---- ink ----------------------------------------------------------------------------------------------------------------------

    /** What all of these take of each ink, less so much of it that is free. */
    private static final class Price {

        long mana, life, experience, worth;
        Map<String, Integer> essentia = new HashMap<>();
    }

    private static Price price(Map<Enchantment, Integer> l) {
        Price p = new Price();
        for (Map.Entry<Enchantment, Integer> e : l.entrySet()) {
            p.mana += Enchanting.mana(e.getKey(), e.getValue());
            p.life += Enchanting.life(e.getKey(), e.getValue());
            p.experience += Enchanting.experience(e.getKey(), e.getValue());
            Map<String, Integer> a = Enchanting.essentia(e.getKey(), e.getValue());
            if (a == null) p.essentia = null;
            else if (p.essentia != null) for (Map.Entry<String, Integer> q : a.entrySet()) p.essentia.merge(q.getKey(), q.getValue(), Integer::sum);
        }
        p.worth = p.experience;
        return p;
    }

    private static long mana(TileGrandMachine m) {
        return AlchemyLists.Flora.here() ? AlchemyLists.Flora.mana(m) : 0;
    }

    private static long life(TileGrandMachine m) {
        return MoonshadeWork.Blood.here() ? MoonshadeWork.Blood.tank(m) : 0;
    }

    /** 0 mana, 1 life essence, 2 essentia, 3 experience, 4 what magic saved; -1: it hasn't enough of any. */
    private static int ink(TileGrandMachine m, Price p) {
        if (m.own.getDouble(CREDIT) >= p.worth) return 4;
        if (mana(m) >= p.mana && p.mana > 0) return 0;
        if (life(m) >= p.life) return 1;
        if (p.essentia != null && !p.essentia.isEmpty()) {
            boolean all = true;
            for (Map.Entry<String, Integer> e : p.essentia.entrySet()) all &= MoonshadeWork.has(m, e.getKey()) >= e.getValue();
            if (all) return 2;
        }
        return Enchanting.poured(m, Enchanting.experience()) >= p.experience ? 3 : -1;
    }

    private static void pay(TileGrandMachine m, Price p, int ink) {
        if (ink == 4) m.own.setDouble(CREDIT, m.own.getDouble(CREDIT) - p.worth);
        else if (ink == 0) AlchemyLists.Flora.pay(m, p.mana);
        else if (ink == 1) Enchanting.drain(m, MoonshadeWork.Blood.fluid(), p.life);
        else if (ink == 2) for (Map.Entry<String, Integer> e : p.essentia.entrySet()) MoonshadeWork.take(m, e.getKey(), e.getValue());
        else Enchanting.drain(m, Enchanting.experience(), p.experience);
    }

    // ---- its work -----------------------------------------------------------------------------------------------------------------

    private static final class Batch {

        final List<ItemStack> out = new ArrayList<>();
        final double[] eu = { 0 };
        double worth;
        int colour;
    }

    private static boolean room(TileGrandMachine m, Batch b, ItemStack... more) {
        List<ItemStack> all = new ArrayList<>(b.out);
        Collections.addAll(all, more);
        if (all.size() <= MOST && m.fits(all.toArray(new ItemStack[0]), null, 1)) return true;
        m.why = TileRecipeMachine.FULL;
        return false;
    }

    /** Pays for these and puts the piece with what is made. */
    private static boolean write(TileGrandMachine m, Batch b, Map<Enchantment, Integer> more, ItemStack made) {
        Price p = price(more);
        int ink = ink(m, p);
        if (ink < 0) {
            m.why = TileSoloMachine.LACKS;
            return false;
        }
        if (!room(m, b, made)) return false;
        pay(m, p, ink);
        b.out.add(made);
        b.eu[0] += Enchanting.eu(more);
        if (ink < 4) {
            b.worth += p.worth;
            b.colour = COLOURS[ink];
        }
        return true;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        m.why = 0;
        if (m.tier() < MIN_TIER) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        boolean some = false, read = false;
        for (int i = 0; i < TileRecipeMachine.IN; i++) if (Enchanting.book(m.slots[i]) && teaches(m, m.slots[i])) {
            learn(m, m.slots[i]);
            if (--m.slots[i].stackSize <= 0) m.slots[i] = null;
            read = true;
        }
        if (read || m.many != known(m)) shine(m, read ? 0xFFA828 : 0);
        for (int i = 0; i < TileRecipeMachine.IN; i++) some |= m.slots[i] != null;
        int mode = Math.floorMod(m.mode, MODES.length);
        if (mode <= INSCRIBE && !told(m.filter)) {
            m.why = some ? TileSoloMachine.PICK : 0;
            return null;
        }
        if (!some) return null;
        Batch b = new Batch();
        int[] state = { 0 };
        switch (mode) {
            case BIND:
            case EXALT:
                bind(m, b, wanted(m, mode == EXALT));
                break;
            case INSCRIBE:
                inscribe(m, b);
                break;
            case UNBIND:
                while (state[0] == 0) {
                    List<ItemStack> was = new ArrayList<>(b.out);
                    // each enchantment that comes off is one it can learn, from the book it now is in
                    if (!LecternWork.unbind(m, b.out, b.eu)) state[0] = 1;
                    for (ItemStack s : b.out.subList(Math.min(was.size(), b.out.size()), b.out.size())) if (Enchanting.book(s)) learn(m, s);
                }
                break;
            default:
                fate(m, b);
        }
        if (b.out.isEmpty()) {
            if (m.why == 0) m.why = TileSoloMachine.LACKS;
            tidy(m);
            return null;
        }
        TileRecipeMachine.Job j = Enchanting.job(m, b.out, Math.max(1, b.eu[0] * m.power()), LEAST);
        j.extra.setDouble(WORTH, b.worth);
        shine(m, b.colour);
        return j;
    }

    private static void bind(TileGrandMachine m, Batch b, Map<Enchantment, Integer> want) {
        if (want.isEmpty()) return;
        for (int i = 0; i < TileRecipeMachine.IN; i++) for (ItemStack s = m.slots[i]; s != null && s.stackSize > 0 && !Enchanting.book(s) && !Enchanting.blank(s);) {
            Map<Enchantment, Integer> now = Enchanting.join(s, want);
            if (now == null) { // it has them all, or can't have them: on it goes
                ItemStack same = s.copy();
                same.stackSize = 1;
                if (!room(m, b, same)) return;
                b.out.add(same);
            } else if (!write(m, b, Enchanting.added(s, now), Enchanting.with(s, now))) {
                if (m.why == TileRecipeMachine.FULL) return;
                break;
            }
            s.stackSize--;
        }
    }

    private static void inscribe(TileGrandMachine m, Batch b) {
        List<Map.Entry<Enchantment, Integer>> want = new ArrayList<>(wanted(m, false).entrySet());
        if (want.isEmpty()) return;
        int turn = m.own.getInteger(TURN), missed = 0;
        for (int i = 0; i < TileRecipeMachine.IN; i++) while (Enchanting.blank(m.slots[i]) && m.slots[i].stackSize > 0) {
            Map.Entry<Enchantment, Integer> e = want.get(Math.floorMod(turn++, want.size()));
            m.own.setInteger(TURN, Math.floorMod(turn, want.size()));
            if (write(m, b, Collections.singletonMap(e.getKey(), e.getValue()), Enchanting.book(e.getKey(), e.getValue()))) {
                m.slots[i].stackSize--;
                missed = 0;
            } else if (m.why == TileRecipeMachine.FULL || ++missed >= want.size()) return;
        }
    }

    private static void fate(TileGrandMachine m, Batch b) {
        Fluid f = Enchanting.experience();
        for (int i = 0; i < TileRecipeMachine.IN; i++) while (Enchanting.chance(m.slots[i]) && m.slots[i].stackSize > 0) {
            if (Enchanting.poured(m, f) < Enchanting.fate()) return;
            ItemStack q = Enchanting.chance(m.slots[i], m.getWorldObj().rand);
            if (!room(m, b, q)) return;
            Enchanting.drain(m, f, Enchanting.fate());
            b.out.add(q);
            b.eu[0] += 10_000;
            b.worth += Enchanting.fate();
            b.colour = COLOURS[3];
            m.slots[i].stackSize--;
        }
    }

    /** Its light: how much it knows, the ink it last wrote with, and a flash at most every two seconds. */
    private static void shine(TileGrandMachine m, int colour) {
        long now = m.getWorldObj().getTotalWorldTime();
        int n = known(m);
        boolean flash = colour != 0 && now - m.star >= 40;
        if (!flash && m.many == n) return;
        m.many = n;
        if (flash) {
            m.star = now;
            m.tint = colour;
        }
        m.sync();
    }

    /** On magic part of the ink is saved, a quarter of it at x4, and pays for what comes later. */
    @Override
    void done(TileSoloMachine o, TileRecipeMachine.Job j) {
        TileGrandMachine m = (TileGrandMachine) o;
        double b = j.done <= 0 ? 1 : j.bonus / j.done, w = j.extra == null ? 0 : j.extra.getDouble(WORTH);
        if (b > 1 && w > 0) m.own.setDouble(CREDIT, m.own.getDouble(CREDIT) + w * .25 * Math.min(1, (b - 1) / 3));
    }

    // ---- what it says -------------------------------------------------------------------------------------------------------------

    static String title(Enchantment e) {
        return StatCollector.translateToLocal(e.getName());
    }

    @Override
    String note(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        int mode = Math.floorMod(m.mode, MODES.length);
        String all = "Knows " + known(m) + " of " + Enchanting.all().size() + " enchantments";
        if (mode == UNBIND) return m.why == TileSoloMachine.LACKS ? "A plain book for each enchantment that comes off" : all;
        if (mode == FATE) return m.why == TileSoloMachine.LACKS ? String.format("Lacks experience: %,d mB each", Enchanting.fate()) : all;
        if (!told(m.filter)) return "Put enchanted books under Make";
        for (ItemStack w : m.filter) for (Enchantment e : Enchanting.on(w).keySet()) if (knows(m, e) <= 0) return "Has not read " + title(e) + " yet";
        if (mode == EXALT && over(m.tier()) == 0) return "Core: EV or higher to go past the highest level";
        if (m.why != TileSoloMachine.LACKS) return all;
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack s = m.slots[i];
            Map<Enchantment, Integer> want = wanted(m, mode == EXALT);
            if (s == null) continue;
            if (mode != INSCRIBE) {
                Map<Enchantment, Integer> now = Enchanting.join(s, want);
                if (now == null) continue;
                want = Enchanting.added(s, now);
            }
            Price p = price(want);
            return String.format("Lacks ink: %,d mB experience, %,d life essence or %,d mana", p.experience, p.life, p.mana);
        }
        return all;
    }

    @Override
    String[] pages() {
        return Loader.isModLoaded("EnderIO") ? new String[] { "EIOEnchanter" } : new String[0];
    }
}
