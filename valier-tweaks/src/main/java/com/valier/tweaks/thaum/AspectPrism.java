package com.valier.tweaks.thaum;

import net.minecraft.item.ItemStack;

import com.valier.tweaks.ModBlocks;

/**
 * The Aspect Prism's Thaumcraft tag: 1 of every aspect in {@code Aspect.aspects}, built once every mod has loaded
 * (FMLLoadCompleteEvent), so addon aspects (GregTech, Forbidden Magic, Magic Bees, ...) are in it. Both sides: the
 * client's Thaumometer and tooltips read the same tag.
 */
public final class AspectPrism {

    /** Aspects in the tag (0 until it is built, or without Thaumcraft). */
    public static int count;

    private AspectPrism() {}

    public static void registerTags() {
        Tc.register();
    }

    /** Names Thaumcraft's classes; only loaded when Thaumcraft is there. */
    static final class Tc {

        static void register() {
            thaumcraft.api.aspects.AspectList list = new thaumcraft.api.aspects.AspectList();
            for (thaumcraft.api.aspects.Aspect a : thaumcraft.api.aspects.Aspect.aspects.values()) list.add(a, 1);
            thaumcraft.api.ThaumcraftApi.registerObjectTag(new ItemStack(ModBlocks.aspectPrism, 1, 0), list);
            count = list.size();
            Object stored = thaumcraft.api.ThaumcraftApi.objectTags.get(java.util.Arrays.asList(ModBlocks.aspectPrism, 0));
            org.apache.logging.log4j.LogManager.getLogger("ValierTweaks").info("Aspect Prism: tag of " + count + " aspects registered; stored "
                + (stored == null ? "none" : ((thaumcraft.api.aspects.AspectList) stored).size()) + "; Aspect.aspects " + thaumcraft.api.aspects.Aspect.aspects.size());
        }
    }
}
