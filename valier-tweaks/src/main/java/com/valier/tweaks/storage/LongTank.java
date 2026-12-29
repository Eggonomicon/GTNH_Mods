package com.valier.tweaks.storage;

import java.util.function.ObjLongConsumer;

import net.minecraftforge.fluids.FluidStack;

/** 2.18.0: a fluid store whose amounts are longs, as AE2 counts ({@link FluidAe}). */
interface LongTank {

    /** Puts up to n of f in; returns what it took. */
    long aePut(FluidStack f, long n, boolean simulate);

    /** Takes up to n of f out; returns what came out. */
    long aeTake(FluidStack f, long n, boolean simulate);

    /** Every fluid it holds and how much, one or more entries a fluid. */
    void aeEach(ObjLongConsumer<FluidStack> to);
}
