package com.valier.tweaks.machine;

/** Steam machine 5, for {@link StructurePreview} only: never placed in a world. */
public final class SteamPreview5 extends TileSteamMachine {

    @Override
    public SteamKind kind() {
        return SteamKind.of(5);
    }
}
