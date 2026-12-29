package com.valier.tweaks.machine;

/** Steam machine 7, for {@link StructurePreview} only: never placed in a world. */
public final class SteamPreview7 extends TileSteamMachine {

    @Override
    public SteamKind kind() {
        return SteamKind.of(7);
    }
}
