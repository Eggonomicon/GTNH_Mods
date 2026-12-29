package com.valier.tweaks.machine;

/** 2.22.0: what the menus, tests and recipes ask of a kind of machine on EU: a single block ({@link SoloKind}) or a multiblock ({@link GrandKind}). */
public interface MachineKind {

    String id();

    String title();

    int colour();

    /** Slots one item may fill, so the rest of a recipe has room; 0: all of them. */
    int most();

    /** Fluids are part of its recipes. */
    boolean wet();

    /** It is told what to make: its filter holds that instead. */
    boolean makes();

    /** Sets of recipes it can be switched between; none: it has one. */
    String[] modes();
}
