package com.valier.tweaks.machine;

/** Temperatures are kelvin. A higher tier adds heat to a real winding, never to an empty socket. */
final class ThermalLimit {
    private ThermalLimit() {}

    static int capacity(int heat, int tier) {
        return heat < 1801 ? 0 : heat + 100 * (tier - 2);
    }

    static int gate(int tier, int requiredTier, long volts, int eut, int amount, int need, int heat, int kelvin) {
        if (tier < requiredTier || eut > volts) return TileSoloMachine.BETTER_CORE;
        if (need > 0 && (amount < need || heat < 1801)) return TileSoloMachine.COILS;
        if (kelvin > capacity(heat, tier)) return TileSoloMachine.COLD;
        return 0;
    }
}
