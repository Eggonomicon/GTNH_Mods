package com.valier.tweaks.storage;

/** 2.33.0: a menu of a block that fetches and hands over by itself ({@link StoreSides}), as its screen's side tabs need it. */
public interface SideMenu {

    /** What each side does (items 0 to 5, fluids 6 to 11); empty: nothing anywhere. */
    int[] sides();

    /** {@link StoreSides#ITEMS}, {@link StoreSides#FLUIDS}, or 0: it has none. */
    int sideKinds();

    int[] at();
}
