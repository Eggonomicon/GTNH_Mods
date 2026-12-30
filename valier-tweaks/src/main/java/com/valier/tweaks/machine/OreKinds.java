package com.valier.tweaks.machine;

final class OreKinds {
    private OreKinds() {}

    static boolean contains(MachineKind k) {
        return k == GrandKind.LAPIDARY || k == GrandKind.MILL || k == GrandKind.FROTH || k == SoloKind.PROSPECTOR;
    }
}
