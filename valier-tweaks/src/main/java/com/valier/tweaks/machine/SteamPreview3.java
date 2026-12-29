package com.valier.tweaks.machine;

/** Steam machine 3, for {@link StructurePreview} only: never placed in a world. */
public final class SteamPreview3 extends TileSteamMachine {

    @Override
    public SteamKind kind() {
        return SteamKind.of(3);
    }
}
