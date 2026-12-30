package com.valier.tweaks.storage;

import com.valier.tweaks.TweaksConfig;

/**
 * Barrel tiers (block metadata 0 to 6 and, since 2.25.0, 8 to 14): Basic (wood) and LV to UXV, each holding 8 times the one before. Capacity is in
 * stacks of the item held (a Basic barrel holds 64 stacks: 4,096 iron ingots, 1,024 ender pearls), from the config.
 * Metadata 7 is the Creative barrel (2.3.1): creative only, no recipe or upgrade, it gives its item forever
 * ({@link BarrelStore#creative}).
 */
public final class BarrelTier {

    public static final int BASIC = 0, LV = 1, MV = 2, HV = 3, EV = 4, IV = 5, LUV = 6, ZPM = 8, UXV = 14;
    /** The Creative barrel's metadata, and how many there are with it. */
    public static final int CREATIVE = 7, METAS = 15;
    /** The tiers that are crafted and upgraded, in order. */
    public static final int[] ALL = { 0, 1, 2, 3, 4, 5, 6, 8, 9, 10, 11, 12, 13, 14 };
    public static final String[] NAMES = { "Basic", "LV", "MV", "HV", "EV", "IV", "LuV", "Creative", "ZPM", "UV", "UHV", "UEV", "UIV", "UMV",
        "UXV" };
    public static final int[] STACKS = { 64, 512, 4096, 32768, 262144, 2097152, 16777216 };
    /** The plates an upgrade to each tier takes (ore dictionary). */
    public static final String[] PLATES = { "plankWood", "plateSteel", "plateAluminium", "plateStainlessSteel", "plateTitanium",
        "plateTungstenSteel", "plateChrome", null, "plateIridium", "plateOsmium", "plateNeutronium", "plateInfinity", "plateTranscendentMetal",
        "plateSpaceTime", "plateMagmatter" };

    private BarrelTier() {}

    public static int clamp(int tier) {
        return Math.max(0, Math.min(METAS - 1, tier));
    }

    /** Basic to UXV: one that is crafted, not the Creative barrel. */
    public static boolean crafted(int tier) {
        return tier >= BASIC && tier <= UXV && tier != CREATIVE;
    }

    /** The tier its upgrade makes, or -1. */
    public static int next(int tier) {
        return tier == LUV ? ZPM : tier < BASIC || tier == CREATIVE || tier >= UXV ? -1 : tier + 1;
    }

    /** The tier an upgrade to this one goes on. */
    public static int before(int tier) {
        return tier == ZPM ? LUV : tier - 1;
    }

    /** Stacks a barrel of this tier holds. */
    public static long stacks(int tier) {
        int t = clamp(tier);
        if (t == CREATIVE) return BarrelStore.ENDLESS / 64;
        if (t > CREATIVE) return stacks(LUV) << 3 * (t - CREATIVE); // 8 times each
        int[] v = TweaksConfig.barrelStacks;
        return v == null || t >= v.length ? STACKS[t] : Math.max(1, v[t]);
    }
}
