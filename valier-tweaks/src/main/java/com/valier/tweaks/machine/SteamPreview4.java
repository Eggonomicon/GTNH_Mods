package com.valier.tweaks.machine;

/** Steam machine 4, for {@link StructurePreview} only: never placed in a world. */
public final class SteamPreview4 extends TileSteamMachine {

    @Override
    public SteamKind kind() {
        return SteamKind.of(4);
    }
}
