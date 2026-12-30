package com.valier.tweaks.pipe;

import com.valier.tweaks.TweaksConfig;

/**
 * The pipe tiers (block metadata 0 to 14; the ones added later come last, so older pipes keep theirs). How much
 * one transfer may move and how often an active face works come from the config ({@code pipes} section); the face's own
 * amount can be set lower in its menu.
 */
public final class PipeTier {

    public static final int BASIC = 0, ADVANCED = 1, ELITE = 2, WIRELESS = 3, SUPERIOR = 4, ULTIMATE = 5, CREATIVE = 6,
        ASTRAL = 7, CELESTIAL = 8, COSMIC = 9, ETERNAL = 10, WIRELESS_ASTRAL = 11, WIRELESS_CELESTIAL = 12, WIRELESS_COSMIC = 13,
        WIRELESS_ETERNAL = 14, COUNT = 15;
    public static final String[] NAMES = { "Basic", "Advanced", "Elite", "Wireless", "Superior", "Ultimate", "Creative", "Astral",
        "Celestial", "Cosmic", "Eternal", "Astral Wireless", "Celestial Wireless", "Cosmic Wireless", "Eternal Wireless" };
    /** The creative tab's and NEI's order: by speed, then Wireless and Creative. */
    public static final int[] ORDER = { BASIC, ADVANCED, ELITE, SUPERIOR, ULTIMATE, ASTRAL, CELESTIAL, COSMIC, ETERNAL, WIRELESS,
        WIRELESS_ASTRAL, WIRELESS_CELESTIAL, WIRELESS_COSMIC, WIRELESS_ETERNAL, CREATIVE };
    /**
     * Defaults, by metadata. Superior and Ultimate get their speed from bigger batches at Elite's interval, not from
     * running more often, so a face costs the server about the same. 2.25.0: so do Astral to Eternal (LuV to UMV parts),
     * and Wireless moves four times what it did.
     */
    public static final int[] ITEMS = { 8, 32, 64, 256, 160, 320, 4096, 1280, 5120, 20480, 81920, 1280, 5120, 20480, 81920 };
    public static final int[] FLUIDS = { 1000, 4000, 16000, 64000, 40000, 160000, 1000000, 1_280_000, 10_240_000, 81_920_000, 655_360_000, 1_280_000,
        10_240_000, 81_920_000, 655_360_000 };
    /** 2.8.0: essentia one Essentia Tube transfer moves. */
    public static final int[] ESSENTIA = { 8, 32, 64, 256, 160, 320, 4096, 1280, 5120, 20480, 81920, 1280, 5120, 20480, 81920 };
    /** What Wireless moved before 2.25.0: a config that still says so gets the new amount. */
    public static final int OLD_WIRELESS = 64, OLD_WIRELESS_FLUID = 16000;
    public static final int[] TICKS = { 20, 10, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5 };

    private PipeTier() {}

    public static int clamp(int tier) {
        return Math.max(0, Math.min(COUNT - 1, tier));
    }

    /** Tiers whose tagged faces link to faces of the same tag anywhere (same team). */
    public static boolean wireless(int tier) {
        return tier == WIRELESS || tier == CREATIVE || tier >= WIRELESS_ASTRAL;
    }

    /** Items one transfer may move. */
    public static int maxItems(int tier) {
        return pick(TweaksConfig.pipeItems, tier, ITEMS);
    }

    /** Fluid (mB) one transfer may move. */
    public static int maxFluid(int tier) {
        return pick(TweaksConfig.pipeFluids, tier, FLUIDS);
    }

    /** Ticks between an active face's transfers. */
    public static int interval(int tier) {
        return Math.max(1, pick(TweaksConfig.pipeTicks, tier, TICKS));
    }

    /** Essentia one Essentia Tube transfer may move. */
    public static int maxEssentia(int tier) {
        return pick(TweaksConfig.pipeEssentia, tier, ESSENTIA);
    }

    public static int max(PipeKind kind, int tier) {
        return kind == PipeKind.ITEM ? maxItems(tier) : kind == PipeKind.ESSENTIA ? maxEssentia(tier) : maxFluid(tier);
    }

    private static int pick(int[] values, int tier, int[] defaults) {
        int t = clamp(tier);
        if (values == null || t >= values.length) return defaults[t];
        return Math.max(1, values[t]);
    }
}
