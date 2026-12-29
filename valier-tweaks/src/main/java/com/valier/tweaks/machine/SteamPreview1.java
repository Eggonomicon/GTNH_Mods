package com.valier.tweaks.machine;

/** Steam machine 1, for {@link StructurePreview} only: never placed in a world. */
public final class SteamPreview1 extends TileSteamMachine {

    @Override
    public SteamKind kind() {
        return SteamKind.of(1);
    }
}
