package com.valier.tweaks.machine;

/** Only referenced from GT + AE2 guarded entry points. */
public final class MolecularBridge {
    public static final int MIN_TIER = 2;

    private MolecularBridge() {}

    public static void register() {
        TileMolecular.register();
    }

    public static TileGrandMachine create() {
        return new TileMolecular();
    }

    public static SoloWork work() {
        return new MolecularWork();
    }

    public static int parallel(int tier) {
        return tier < MIN_TIER ? 0 : 4 << Math.max(0, Math.min(8, tier) - 4);
    }
}
