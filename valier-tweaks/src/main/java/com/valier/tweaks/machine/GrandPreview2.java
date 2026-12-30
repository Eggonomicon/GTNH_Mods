package com.valier.tweaks.machine;

/** Large machine 2, for {@link StructurePreview} only: never placed in a world. */
public final class GrandPreview2 extends TileGrandMachine {

    @Override
    public GrandKind kind() {
        return GrandKind.ALL[2];
    }
}
