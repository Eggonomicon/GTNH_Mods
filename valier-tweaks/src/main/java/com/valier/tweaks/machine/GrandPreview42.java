package com.valier.tweaks.machine;

/** Large machine 42, for {@link StructurePreview} only: never placed in a world. */
public final class GrandPreview42 extends TileGrandMachine {

    @Override
    public GrandKind kind() {
        return GrandKind.ALL[42];
    }
}
