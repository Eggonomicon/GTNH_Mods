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

    public static ItemStack takeItem(String scope, String name, int n) {
        BarrelStore s = items(scope, name);
        return s == null ? null : s.extract(n, true, false);
    }

    /** Puts s in; returns how many it took. */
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

    private static final class Tc {

        static String tag(Object aspect) {
            return ((thaumcraft.api.aspects.Aspect) aspect).getTag();
        }
    }
}
