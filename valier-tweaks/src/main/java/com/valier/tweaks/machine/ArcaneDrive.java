package com.valier.tweaks.machine;

/** Shared drive for machines whose paid speed and tier floor must also survive a reload. */
final class ArcaneDrive {
    private ArcaneDrive() {}

    static int minimum(MachineKind k) {
        if (k == GrandKind.PCB || k == GrandKind.CIRCUIT_LINE) return 1;
        if (k == GrandKind.COPIER) return 4;
        if (k == SoloKind.AMPLIFAB || k == SoloKind.MASSFAB) return 1;
        return FarmKinds.minimum(k);
    }

    static int required(MachineKind k, TileRecipeMachine.Job j) {
        return Math.max(minimum(k), FarmKinds.required(k, j));
    }
}
