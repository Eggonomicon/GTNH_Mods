package com.valier.tweaks.adn;

/** The folios (an item's damage): what each holds. */
public final class FolioTier {

    public static final String[] KEYS = { "linen", "silverleaf", "runed", "astral", "celestial", "cosmic", "infinite", "transcendent", "eternal" };
    /** The GregTech tier its recipe is for: HV to UMV. */
    public static final int[] GT = { 3, 4, 5, 6, 7, 8, 9, 10, 12 };
    private static final int[] KINDS = { 512, 1024, 2048, 4096, 8192, 16384, 32768, 65536, 262144 };
    private static final int[] BITS = { 20, 24, 28, 32, 36, 40, 44, 50, 58 };
    public static final int COUNT = KEYS.length;

    private FolioTier() {}

    public static int clamp(int t) {
        return Math.max(0, Math.min(COUNT - 1, t));
    }

    /** What it holds at most of items, fluid (as many buckets as items) or essentia (as many phials of 8). */
    public static long most(int kind, int t) {
        long n = items(t);
        return kind == AdnKey.ITEM ? n : Math.min(1L << 62, n * (kind == AdnKey.FLUID ? Math.min(1000, (1L << 62) / n) : 8));
    }

    /** Different kinds it holds at most, items, fluids and aspects together. */
    public static int kinds(int t) {
        return KINDS[clamp(t)];
    }

    /** Items it holds at most, all kinds together. */
    public static long items(int t) {
        return 1L << BITS[clamp(t)];
    }
}
