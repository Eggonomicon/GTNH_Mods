package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import cpw.mods.fml.common.Loader;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.InfusionEnchantmentRecipe;

/**
 * 2.30.0: what the Arcane Lectern and the Arcane Librarium both know: which enchantment goes on what, and what each of the
 * pack's ways to enchant asks for it. Ours takes {@link #SHARE} of that.
 */
final class Enchanting {

    static final double SHARE = .5;
    /** Millibuckets of liquid experience for one point. */
    static final int LIQUID = 20;
    /** Every level past an enchantment's own highest costs so many times more. */
    static final int STEEP = 3;

    private Enchanting() {}

    static Fluid experience() {
        return FluidRegistry.getFluid("xpjuice");
    }

    private static Map<String, Enchantment> names;

    /** Every enchantment there is, by name: numbers may be moved in a config. */
    static Map<String, Enchantment> all() {
        if (names != null) return names;
        Map<String, Enchantment> l = new LinkedHashMap<>();
        for (Enchantment e : Enchantment.enchantmentsList) if (e != null && e.getName() != null) l.putIfAbsent(e.getName(), e);
        return MachineProfile.loaded() ? names = l : l;
    }

    static Enchantment of(int id) {
        return id < 0 || id >= Enchantment.enchantmentsList.length ? null : Enchantment.enchantmentsList[id];
    }

    /** What is on it, or in it when it is a book. */
    static Map<Enchantment, Integer> on(ItemStack s) {
        if (s == null || s.getItem() == null || !s.hasTagCompound()) return Collections.emptyMap();
        Map<Enchantment, Integer> l = new LinkedHashMap<>();
        for (Object o : EnchantmentHelper.getEnchantments(s).entrySet()) {
            Map.Entry<?, ?> e = (Map.Entry<?, ?>) o;
            Enchantment q = of(((Number) e.getKey()).intValue());
            if (q != null && ((Number) e.getValue()).intValue() > 0) l.merge(q, ((Number) e.getValue()).intValue(), Math::max);
        }
        return l;
    }

    static boolean book(ItemStack s) {
        return s != null && s.getItem() == Items.enchanted_book;
    }

    static boolean blank(ItemStack s) {
        return s != null && s.getItem() == Items.book && !s.isItemEnchanted();
    }

    /** One with these on it instead of what was there. An anvil's extra price goes too. */
    static ItemStack with(ItemStack s, Map<Enchantment, Integer> l) {
        ItemStack q = s.copy();
        q.stackSize = 1;
        if (book(q)) {
            q = new ItemStack(Items.enchanted_book);
            for (Map.Entry<Enchantment, Integer> e : l.entrySet()) Items.enchanted_book.addEnchantment(q, new EnchantmentData(e.getKey(), e.getValue()));
            return q;
        }
        Map<Integer, Integer> ids = new LinkedHashMap<>();
        for (Map.Entry<Enchantment, Integer> e : l.entrySet()) ids.put(e.getKey().effectId, e.getValue());
        if (q.hasTagCompound()) q.getTagCompound().removeTag("RepairCost");
        EnchantmentHelper.setEnchantments(ids, q);
        if (q.hasTagCompound() && ids.isEmpty()) q.getTagCompound().removeTag("ench");
        if (q.hasTagCompound() && q.getTagCompound().hasNoTags()) q.setTagCompound(null);
        return q;
    }

    static ItemStack book(Enchantment e, int level) {
        return Items.enchanted_book.getEnchantedItemStack(new EnchantmentData(e, level));
    }

    private static final ItemStack ANY = new ItemStack(Items.enchanted_book);

    /** Whether it goes on this thing at all: an anvil's own rule. */
    static boolean suits(Enchantment e, ItemStack s) {
        return !book(s) && !blank(s) && s.getMaxStackSize() == 1 && s.getItem().isBookEnchantable(s, ANY) && e.canApply(s);
    }

    /** What is on it after these are put on: those that don't suit it, or not beside the others, are left out. Null: nothing new. */
    static Map<Enchantment, Integer> join(ItemStack s, Map<Enchantment, Integer> more) {
        Map<Enchantment, Integer> has = new LinkedHashMap<>(on(s));
        boolean any = false;
        for (Map.Entry<Enchantment, Integer> e : more.entrySet()) {
            Enchantment a = e.getKey();
            if (has.getOrDefault(a, 0) >= e.getValue() || !suits(a, s)) continue;
            boolean fits = true;
            for (Enchantment b : has.keySet()) fits &= a == b || a.canApplyTogether(b) && b.canApplyTogether(a);
            if (!fits) continue;
            has.put(a, e.getValue());
            any = true;
        }
        return any ? has : null;
    }

    /** What {@code now} has that wasn't on it before. */
    static Map<Enchantment, Integer> added(ItemStack was, Map<Enchantment, Integer> now) {
        Map<Enchantment, Integer> had = on(was), l = new LinkedHashMap<>();
        for (Map.Entry<Enchantment, Integer> e : now.entrySet()) if (had.getOrDefault(e.getKey(), 0) < e.getValue()) l.put(e.getKey(), e.getValue());
        return l;
    }

    // ---- what it costs --------------------------------------------------------------------------------------------------------

    private static double steep(Enchantment e, int level) {
        return Math.pow(STEEP, Math.max(0, level - e.getMaxLevel()));
    }

    private static int in(Enchantment e, int level) {
        return Math.min(level, Math.max(1, e.getMaxLevel()));
    }

    /** Liquid experience in all, by EnderIO's rule: four levels and more for each, the rarer the dearer. */
    static long experience(Enchantment e, int level) {
        int w = e.getWeight(), k = w >= 10 ? 1 : w >= 5 ? 2 : w >= 2 ? 4 : 8, l = in(e, level);
        return (long) Math.ceil(points(Math.min(60, 4 + k * l * l)) * (double) LIQUID * SHARE * steep(e, level));
    }

    /** Experience from nothing to this level. */
    static int points(int level) {
        return level <= 0 ? 0 : level < 17 ? level * 17 : level < 32 ? (int) (1.5 * level * level - 29.5 * level + 360) : (int) (3.5 * level * level - 151.5 * level + 2220);
    }

    /** What a Mana Enchanter takes for one enchantment. */
    static double manaThere(Enchantment e, int level) {
        return 5000 * (15 - Math.min(15, e.getWeight())) * 1.05 * (3 + level * level) * .25 * .95;
    }

    static long mana(Enchantment e, int level) {
        return (long) Math.ceil(manaThere(e, in(e, level)) * SHARE * steep(e, level));
    }

    /** What Blood Arsenal's ritual takes for one enchantment. */
    static double lifeThere(Enchantment e, int level) {
        return 500 * 15.0 / Math.max(1, e.getWeight()) * 1.05 * (.75 + 2.25 * level / Math.max(1, e.getMaxLevel())) * .95;
    }

    static long life(Enchantment e, int level) {
        return (long) Math.ceil(lifeThere(e, in(e, level)) * SHARE * steep(e, level));
    }

    private static final Map<Enchantment, Map<Integer, Map<String, Integer>>> ASPECTS = new HashMap<>();

    /** Essentia by Thaumic Tinkerer's enchanter, or else by Thaumcraft's infusion; null: neither knows it. */
    static Map<String, Integer> essentia(Enchantment e, int level) {
        if (!MachineProfile.gregTech() || !Loader.isModLoaded("Thaumcraft")) return null;
        Map<Integer, Map<String, Integer>> by = ASPECTS.computeIfAbsent(e, k -> new HashMap<>());
        if (by.containsKey(level)) return by.get(level);
        Map<String, Integer> l = null;
        if (Loader.isModLoaded("ThaumicTinkerer")) l = Tinkerer.of(e, in(e, level));
        if (l == null) l = infused(e, in(e, level));
        if (l != null) for (Map.Entry<String, Integer> q : l.entrySet()) q.setValue((int) Math.max(1, Math.ceil(q.getValue() * SHARE * steep(e, level))));
        if (MachineProfile.loaded()) by.put(level, l);
        return l;
    }

    private static Map<String, Integer> plain(AspectList a, double many) {
        Map<String, Integer> l = new LinkedHashMap<>();
        for (Aspect q : a.getAspects()) if (q != null && a.getAmount(q) > 0) l.put(q.getTag(), (int) Math.ceil(a.getAmount(q) * many));
        return l.isEmpty() ? null : l;
    }

    /** The matrix goes one level at a time, and takes once more of it for each that is there. */
    private static Map<String, Integer> infused(Enchantment e, int level) {
        for (Object o : ThaumcraftApi.getCraftingRecipes()) if (o instanceof InfusionEnchantmentRecipe && ((InfusionEnchantmentRecipe) o).enchantment == e && ((InfusionEnchantmentRecipe) o).aspects != null)
            return plain(((InfusionEnchantmentRecipe) o).aspects, level * (level + 1) / 2.0);
        return null;
    }

    private static final class Tinkerer {

        static Map<String, Integer> of(Enchantment e, int level) {
            Map<Integer, thaumic.tinkerer.common.enchantment.core.EnchantmentData> l = thaumic.tinkerer.common.enchantment.core.EnchantmentManager.enchantmentData.get(e.effectId);
            thaumic.tinkerer.common.enchantment.core.EnchantmentData d = l == null ? null : l.get(level);
            return d == null || d.aspects == null ? null : plain(d.aspects, 1);
        }
    }

    // ---- the table and the tank ----------------------------------------------------------------------------------------------------

    static final int FATE = 30;

    static long fate() {
        return (long) (points(FATE) * LIQUID * SHARE);
    }

    static boolean chance(ItemStack s) {
        return blank(s) || s != null && s.isItemEnchantable() && s.getItem().getItemEnchantability(s) > 0;
    }

    static ItemStack chance(ItemStack s, Random r) {
        ItemStack q = s.copy();
        q.stackSize = 1;
        return EnchantmentHelper.addRandomEnchantment(r, q, FATE);
    }

    static long poured(TileSoloMachine m, Fluid f) {
        long n = 0;
        for (FluidStack q : m.fluidIn) if (q != null && f != null && q.getFluid() == f) n += q.amount;
        return n;
    }

    static void drain(TileSoloMachine m, Fluid f, long n) {
        for (int i = 0; i < m.fluidIn.length && n > 0; i++) if (m.fluidIn[i] != null && m.fluidIn[i].getFluid() == f) {
            int go = (int) Math.min(n, m.fluidIn[i].amount);
            m.fluidIn[i].amount -= go;
            n -= go;
            if (m.fluidIn[i].amount <= 0) m.fluidIn[i] = null;
        }
        m.changed = true;
    }

    /** Each enchantment in a book of its own. An eighth book holds all the rest: there are nine places for what comes out. */
    static List<ItemStack> books(Map<Enchantment, Integer> l) {
        List<ItemStack> out = new ArrayList<>();
        for (Map.Entry<Enchantment, Integer> e : l.entrySet()) {
            if (out.size() < 8) out.add(book(e.getKey(), e.getValue()));
            else Items.enchanted_book.addEnchantment(out.get(7), new EnchantmentData(e.getKey(), e.getValue()));
        }
        return out;
    }

    static TileRecipeMachine.Job job(TileSoloMachine m, List<ItemStack> out, double eu, int least) {
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.out = out.toArray(new ItemStack[0]);
        j.chance = new int[j.out.length];
        java.util.Arrays.fill(j.chance, 10_000);
        j.fluid = new FluidStack[0];
        j.fluidChance = new int[0];
        j.parallel = 1;
        j.total = Math.max(least, Math.ceil(eu / (m.amps() * (double) m.volts())));
        j.power = eu / j.total;
        j.eut = (int) Math.max(1, Math.min(Integer.MAX_VALUE, Math.ceil(j.power)));
        j.extra = new NBTTagCompound();
        SoloWork.tidy(m);
        m.why = 0;
        m.changed = true;
        return j;
    }

    /** EU for putting this on something. */
    static double eu(Map<Enchantment, Integer> l) {
        double n = 0;
        for (Map.Entry<Enchantment, Integer> e : l.entrySet()) n += 2000 * in(e.getKey(), e.getValue()) * steep(e.getKey(), e.getValue());
        return n;
    }
}
