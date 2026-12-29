package com.valier.tweaks.machine;

/** Steam machine 2, for {@link StructurePreview} only: never placed in a world. */
public final class SteamPreview2 extends TileSteamMachine {

    @Override
    public SteamKind kind() {
        return SteamKind.of(2);
    }
}
