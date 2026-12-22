package com.valier.tweaks.storage;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/**
 * 2.5.1: items that hold Thaumcraft aspects (Ethereal and Crystallized Essence, phials, ...) all share one name, so a
 * barrel's label, menu and WAILA lines add the aspect: "Ethereal Essence (Ignis)". Only these items; nothing without
 * Thaumcraft.
 */
public final class Essence {

    private static final boolean TC = cpw.mods.fml.common.Loader.isModLoaded("Thaumcraft");

    private Essence() {}

    /** The item's aspects ("Ignis", or "Ignis, Aer"), or null when it holds none. */
    public static String aspects(ItemStack s) {
        if (!TC || s == null || s.getItem() == null) return null;
        try {
            return Tc.aspects(s);
        } catch (Throwable e) {
            return null;
        }
    }

    /** 2.8.0: the tag of the first aspect it holds ("ignis"), or null: what an Essentia Tube list entry names. */
    public static String tag(ItemStack s) {
        if (!TC || s == null || s.getItem() == null) return null;
        try {
            thaumcraft.api.aspects.Aspect[] a = Tc.of(s);
            return a == null ? null : a[0].getTag();
        } catch (Throwable e) {
            return null;
        }
    }

    /** Its name, with its aspects after it in brackets when it holds any. */
    public static String name(ItemStack s) {
        String a = aspects(s);
        return a == null ? s.getDisplayName() : s.getDisplayName() + " (" + a + ")";
    }

    /** {image, colour (Integer), blend (Integer)} of its first aspect, or null (client: the label's small icon). */
    public static Object[] icon(ItemStack s) {
        if (!TC || s == null || s.getItem() == null) return null;
        try {
            return Tc.icon(s);
        } catch (Throwable e) {
            return null;
        }
    }

    /** 2.14.0: an aspect's name from its tag ("ignis": "Ignis"); the tag itself without Thaumcraft. */
    public static String aspectName(String tag) {
        if (tag == null || tag.isEmpty()) return "";
        if (TC) try {
            thaumcraft.api.aspects.Aspect a = thaumcraft.api.aspects.Aspect.getAspect(tag);
            if (a != null) return a.getName();
        } catch (Throwable e) {}
        return Character.toUpperCase(tag.charAt(0)) + tag.substring(1);
    }

    /** 2.14.0: {image, colour, blend} of an aspect by its tag, or null (client: essentia barrels' faces and menus). */
    public static Object[] aspectIcon(String tag) {
        if (!TC || tag == null || tag.isEmpty()) return null;
        try {
            thaumcraft.api.aspects.Aspect a = thaumcraft.api.aspects.Aspect.getAspect(tag);
            return a == null || a.getImage() == null ? null : new Object[] { a.getImage(), a.getColor(), a.getBlend() };
        } catch (Throwable e) {
            return null;
        }
    }

    /** Only loaded with Thaumcraft. */
    private static final class Tc {

        static thaumcraft.api.aspects.Aspect[] of(ItemStack s) {
            if (!(s.getItem() instanceof thaumcraft.api.aspects.IEssentiaContainerItem)) return null;
            thaumcraft.api.aspects.AspectList l = ((thaumcraft.api.aspects.IEssentiaContainerItem) s.getItem()).getAspects(s);
            if (l == null || l.size() == 0) return null;
            thaumcraft.api.aspects.Aspect[] a = l.getAspects();
            return a == null || a.length == 0 || a[0] == null ? null : a;
        }

        static String aspects(ItemStack s) {
            thaumcraft.api.aspects.Aspect[] a = of(s);
            if (a == null) return null;
            StringBuilder b = new StringBuilder();
            for (thaumcraft.api.aspects.Aspect x : a) {
                if (x == null) continue;
                if (b.length() > 0) b.append(", ");
                b.append(x.getName());
            }
            return b.length() == 0 ? null : b.toString();
        }

        static Object[] icon(ItemStack s) {
            thaumcraft.api.aspects.Aspect[] a = of(s);
            if (a == null) return null;
            ResourceLocation img = a[0].getImage();
            return img == null ? null : new Object[] { img, a[0].getColor(), a[0].getBlend() };
        }
    }
}
