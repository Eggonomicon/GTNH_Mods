package com.valier.tweaks.machine;

/** Large machine 64, for {@link StructurePreview} only: never placed in a world. */
public final class GrandPreview64 extends TileGrandMachine {

    @Override
    public GrandKind kind() {
        return GrandKind.ALL[64];
    }
}
