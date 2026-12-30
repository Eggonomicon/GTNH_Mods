package com.valier.tweaks.machine;

/** Large machine 1, for {@link StructurePreview} only: never placed in a world. */
public final class GrandPreview1 extends TileGrandMachine {

    @Override
    public GrandKind kind() {
        return GrandKind.ALL[1];
    }
}
