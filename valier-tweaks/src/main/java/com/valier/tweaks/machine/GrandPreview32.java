package com.valier.tweaks.machine;

/** Large machine 32, for {@link StructurePreview} only: never placed in a world. */
public final class GrandPreview32 extends TileGrandMachine {

    @Override
    public GrandKind kind() {
        return GrandKind.ALL[32];
    }
}
