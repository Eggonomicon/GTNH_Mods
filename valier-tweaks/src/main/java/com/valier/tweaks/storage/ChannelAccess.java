package com.valier.tweaks.storage;

import java.util.function.Predicate;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/**
 * 2.18.0: Valier machines put into and take from a barrel channel by its name, without a barrel of their own (their
 * tags). By the barrels' rules: the lock, the amount to keep and void overflow all count. Server only.
 */
public final class ChannelAccess {

    private ChannelAccess() {}

    private static BarrelStore items(String scope, String name) {
        BarrelChannels d = BarrelChannels.get();
        BarrelChannels.Channel c = d == null ? null : d.find(scope, name);
        return c == null ? null : c.store;
    }

    private static TankStore tank(int kind, String scope, String name) {
        TankChannels d = TankChannels.get();
        TankChannels.Channel c = d == null ? null : d.find(kind, scope, name);
        return c == null ? null : c.store;
    }

    public static boolean hasItems(String scope, String name) {
        return items(scope, name) != null;
    }

    public static boolean hasFluid(String scope, String name) {
        return tank(BlockTankBarrel.FLUID, scope, name) != null;
    }

    public static boolean hasEssentia(String scope, String name) {
        return tank(BlockTankBarrel.ESSENTIA, scope, name) != null;
    }

    /** One of the item the channel holds, or null. */
    public static ItemStack peekItem(String scope, String name) {
        BarrelStore s = items(scope, name);
        return s == null || s.item == null || s.available(true) <= 0 ? null : s.item.copy();
    }

    public static long count(String scope, String name) {
        BarrelStore s = items(scope, name);
        return s == null || s.item == null ? 0 : s.available(true);
    }

    public static ItemStack takeItem(String scope, String name, int n) {
        BarrelStore s = items(scope, name);
        return s == null ? null : s.extract(n, true, false);
    }

    /** Puts s in; returns how many it took. */
    /** 2.30.0: several names in the order to fill them for this: the barrels that hold it before the empty ones, so that two products never take each other's place. */
    public static String[] forItem(String scope, String[] names, ItemStack s) {
        if (names.length < 2) return names;
        return sort(names, n -> {
            BarrelStore b = items(scope, n);
            ItemStack has = b == null || b.item == null || b.available(true) <= 0 && !b.locked ? null : b.item;
            return b == null ? 1 : has == null ? 2 : has.getItem() == s.getItem() && has.getItemDamage() == s.getItemDamage() && ItemStack.areItemStackTagsEqual(has, s) ? 0 : 1;
        });
    }

    public static String[] forFluid(String scope, String[] names, FluidStack f) {
        if (names.length < 2) return names;
        return sort(names, n -> {
            TankStore t = tank(BlockTankBarrel.FLUID, scope, n);
            return t == null ? 1 : t.what == null ? 2 : TankStore.same(t.what, f) ? 0 : 1;
        });
    }

    /** As they are, unless one of them has it: then those that are empty (2) come last. */
    private static String[] sort(String[] names, java.util.function.ToIntFunction<String> is) {
        int[] k = new int[names.length];
        boolean held = false, empty = false;
        for (int i = 0; i < k.length; i++) {
            k[i] = is.applyAsInt(names[i]);
            held |= k[i] == 0;
            empty |= k[i] == 2;
        }
        if (!held || !empty) return names;
        String[] out = new String[k.length];
        int n = 0;
        for (int i = 0; i < k.length; i++) if (k[i] != 2) out[n++] = names[i];
        for (int i = 0; i < k.length; i++) if (k[i] == 2) out[n++] = names[i];
        return out;
    }

    public static int putItem(String scope, String name, ItemStack s) {
        BarrelStore b = items(scope, name);
        return b == null || s == null ? 0 : (int) b.insert(s, s.stackSize, false);
    }

    /** Takes up to max mB if {@code ok} likes the fluid; null when nothing came. */
    public static FluidStack takeFluid(String scope, String name, Predicate<FluidStack> ok, int max) {
        TankStore t = tank(BlockTankBarrel.FLUID, scope, name);
        if (t == null || t.isEmpty() || max <= 0 || !ok.test((FluidStack) t.what)) return null;
        FluidStack out = ((FluidStack) t.what).copy();
        out.amount = (int) Math.min(max, t.amount);
        t.amount -= out.amount;
        t.changed();
        return out;
    }

    /** What fluid the channel holds, or null; not to be changed. */
    public static FluidStack peekFluid(String scope, String name) {
        TankStore t = tank(BlockTankBarrel.FLUID, scope, name);
        return t == null || t.isEmpty() ? null : (FluidStack) t.what;
    }

    /** 2.30.0: the contents behind a name, to tell whether two names are one barrel. */
    public static Object store(String scope, String name, boolean fluid) {
        return fluid ? tank(BlockTankBarrel.FLUID, scope, name) : items(scope, name);
    }

    /** 2.26.0: how much of its fluid a barrel holds. */
    public static long fluidHeld(String scope, String name) {
        TankStore t = tank(BlockTankBarrel.FLUID, scope, name);
        return t == null ? 0 : t.amount;
    }

    /** Puts a fluid in; returns how many mB it took (with void overflow, all of it). */
    public static int putFluid(String scope, String name, FluidStack f) {
        TankStore t = tank(BlockTankBarrel.FLUID, scope, name);
        if (t == null || f == null || f.amount <= 0 || t.what != null && !TankStore.same(t.what, f)) return 0;
        int fits = (int) Math.min(f.amount, t.room());
        if (fits > 0) {
            if (t.what == null) {
                FluidStack w = f.copy();
                w.amount = 1000;
                t.what = w;
            }
            t.amount += fits;
            t.changed();
        }
        return t.voidOverflow ? f.amount : fits;
    }

    /** The tag of the aspect a channel holds, or null. */
    public static String peekEssentia(String scope, String name) {
        TankStore t = tank(BlockTankBarrel.ESSENTIA, scope, name);
        return t == null || t.isEmpty() ? null : Tc.tag(t.what);
    }

    public static int takeEssentia(String scope, String name, int max) {
        TankStore t = tank(BlockTankBarrel.ESSENTIA, scope, name);
        if (t == null || t.isEmpty() || max <= 0) return 0;
        int n = (int) Math.min(max, t.amount);
        t.amount -= n;
        t.changed();
        return n;
    }

    public static long essentia(String scope, String name) {
        TankStore t = tank(BlockTankBarrel.ESSENTIA, scope, name);
        return t == null || t.isEmpty() ? 0 : t.amount;
    }

    /** Puts essentia into the barrel that holds it already, or ({@code empty}) one with nothing in it; returns how much went. */
    public static int putEssentia(String scope, String name, String aspect, int n, boolean empty) {
        TankStore t = tank(BlockTankBarrel.ESSENTIA, scope, name);
        Object a = t == null || n <= 0 ? null : Tc.of(aspect);
        if (a == null || (t.what == null ? !empty : !TankStore.same(t.what, a))) return 0;
        int fits = (int) Math.min(n, t.room());
        if (fits > 0) {
            t.what = a;
            t.amount += fits;
            t.changed();
        }
        return t.voidOverflow ? n : fits;
    }

    private static final class Tc {

        static Object of(String tag) {
            return thaumcraft.api.aspects.Aspect.getAspect(tag);
        }


        static String tag(Object aspect) {
            return ((thaumcraft.api.aspects.Aspect) aspect).getTag();
        }
    }
}
