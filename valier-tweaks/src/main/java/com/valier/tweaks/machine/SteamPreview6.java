package com.valier.tweaks.machine;

/** Steam machine 6, for {@link StructurePreview} only: never placed in a world. */
public final class SteamPreview6 extends TileSteamMachine {

    @Override
    public SteamKind kind() {
        return SteamKind.of(6);
    }
}
