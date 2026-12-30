package com.valier.tweaks.machine;

/** Kept free of crop API types so menus, renderers and standalone profiles link cleanly. */
final class FarmKinds {
    private FarmKinds() {}

    static int minimum(MachineKind k) {
        if (k == SoloKind.CROP_MANAGER) return 1;
        if (k == GrandKind.FARM) return 2;
        return k == GrandKind.GREENHOUSE || k == GrandKind.ARBOR ? 4 : 0;
    }

    static int required(MachineKind k, TileRecipeMachine.Job job) {
        return Math.max(minimum(k), job.extra == null ? 0 : job.extra.getInteger("BedTier"));
    }
}
