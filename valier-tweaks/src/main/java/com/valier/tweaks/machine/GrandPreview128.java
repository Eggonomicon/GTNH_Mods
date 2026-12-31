package com.valier.tweaks.machine;

/** Large machine 128, for {@link StructurePreview} only: never placed in a world. */
public final class GrandPreview128 extends TileGrandMachine {

    @Override
    public GrandKind kind() {
        return GrandKind.ALL[128];
    }
}
