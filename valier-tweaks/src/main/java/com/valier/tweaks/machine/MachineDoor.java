package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fluids.FluidStack;

/** 2.25.0: one of our machines as an Arcane Envoy sees it: its slots and tanks for ingredients and products, its circuit setting. */
public final class MachineDoor {

    private final TileRecipeMachine m;

    private MachineDoor(TileRecipeMachine m) {
        this.m = m;
    }

    /** Whether it is a block of one of our machines, finished or not. */
    public static boolean ours(TileEntity te) {
        return te instanceof TileMachineIO;
    }

    /** Null while its structure isn't finished. */
    public static MachineDoor of(TileEntity te) {
        TileMachine m = te instanceof TileMachineIO ? ((TileMachineIO) te).machine() : null;
        return m instanceof TileRecipeMachine ? new MachineDoor((TileRecipeMachine) m) : null;
    }

    public String title() {
        return m.title();
    }

    public Object self() {
        return m;
    }

    public int slots() {
        return m.slots.length;
    }

    /** Where ingredients go. */
    public boolean in(int i) {
        return i < TileRecipeMachine.IN || ComponentSlots.extra(i);
    }

    public boolean out(int i) {
        return m.slots[i] != null && m.gives(i, m.slots[i]);
    }

    public boolean valid(int i, ItemStack s) {
        return in(i) && m.valid(i, s);
    }

    /** More slots that item may begin: a machine that mixes keeps some for the others. */
    public int fresh(ItemStack s) {
        return Math.max(0, m.most(s) - m.holds(s));
    }

    public ItemStack get(int i) {
        return m.slots[i];
    }

    public void set(int i, ItemStack s) {
        m.put(i, s);
    }

    public int circuit() {
        return m.circuit;
    }

    public void circuit(int n) {
        m.setCircuit(n);
    }

    public int pour(FluidStack f, boolean real) {
        return m.pour(f, real);
    }

    /** What waits in its tanks for ingredients. */
    public FluidStack[] fluids() {
        return m.fluidIn;
    }

    public FluidStack[] products() {
        return m.fluidOut;
    }

    public void drain(FluidStack f, int n) {
        m.drain(f, n, true);
    }

    public boolean working() {
        return m.job != null;
    }
}
