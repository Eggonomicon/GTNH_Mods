package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.interfaces.IConfigurationCircuitSupport;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.metatileentity.implementations.MTEHatchMultiInput;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.metatileentity.implementations.MTEHatchOutputBus;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.util.GTUtility;

/** A GregTech machine: a single one, a whole multiblock through its controller, or a multiblock's input bus or hatch by itself. */
final class GregPort extends Port {

    private MTEBasicMachine single;
    private MTEMultiBlockBase multi;
    private final List<MTEHatchInput> tanks = new ArrayList<>(1);
    private IGregTechTileEntity base;

    static Port of(TileEntity te) {
        if (!(te instanceof IGregTechTileEntity)) return null;
        IMetaTileEntity m = ((IGregTechTileEntity) te).getMetaTileEntity();
        GregPort p = new GregPort();
        p.base = (IGregTechTileEntity) te;
        p.self = te;
        if (m == null) return null;
        p.name = m.getLocalName();
        if (m instanceof MTEBasicMachine) p.single((MTEBasicMachine) m);
        else if (m instanceof MTEMultiBlockBase) {
            p.multi = (MTEMultiBlockBase) m;
            if (!p.multi.mMachine) return null;
            for (MTEHatchInputBus b : p.multi.mInputBusses) if (b != null && b.isValid() && !me(b)) p.bus(b);
            for (MTEHatchInput h : p.multi.mInputHatches) if (h != null && h.isValid() && !me(h)) p.tanks.add(h);
        } else if (m instanceof MTEHatchInputBus && !me(m)) p.bus((MTEHatchInputBus) m);
        else if (m instanceof MTEHatchInput && !me(m)) p.tanks.add((MTEHatchInput) m);
        else return null;
        return p;
    }

    /** ME hatches feed themselves. */
    private static boolean me(IMetaTileEntity m) {
        return m.getClass()
            .getSimpleName()
            .endsWith("ME") || m instanceof gregtech.common.tileentities.machines.IDualInputHatch;
    }

    /** Cables, pipes, and everything of GregTech's that is no machine to hand things to. */
    static boolean wire(TileEntity te) {
        return te instanceof IGregTechTileEntity && !(((IGregTechTileEntity) te).getMetaTileEntity() instanceof gregtech.api.metatileentity.implementations.MTEBasicTank);
    }

    /** A bus and a hatch at one Envoy work as one machine. */
    static boolean join(Port a, Port b) {
        if (!(a instanceof GregPort) || !(b instanceof GregPort)) return false;
        GregPort p = (GregPort) a, q = (GregPort) b;
        if (p.single != null || p.multi != null || q.single != null || q.multi != null) return false;
        p.in.addAll(q.in);
        p.circuits.addAll(q.circuits);
        p.tanks.addAll(q.tanks);
        return true;
    }

    private static final class Slot extends Cell {

        final IGregTechTileEntity te;
        final IMetaTileEntity m;
        final int slot;

        Slot(IGregTechTileEntity te, int slot) {
            this.te = te;
            this.slot = slot;
            m = te.getMetaTileEntity();
        }

        @Override
        ItemStack get() {
            return m.getStackInSlot(slot);
        }

        @Override
        void set(ItemStack s) {
            te.setInventorySlotContents(slot, s); // it looks for a recipe then
        }

        @Override
        int limit(ItemStack s) {
            return Math.min(((IInventory) te).getInventoryStackLimit(), s.getMaxStackSize());
        }
    }

    private void single(MTEBasicMachine m) {
        single = m;
        List<Cell> l = new ArrayList<>(m.mInputSlotCount);
        for (int i = 0; i < m.mInputSlotCount; i++) l.add(new Slot(base, m.getInputSlot() + i));
        in.add(l);
        circuits.add(m.allowSelectCircuit() ? new Slot(base, m.getCircuitSlot()) : null);
        for (int i = 0; i < m.mOutputItems.length; i++) out.add(new Slot(base, m.getOutputSlot() + i));
    }

    private void bus(MTEHatchInputBus b) {
        IGregTechTileEntity te = b.getBaseMetaTileEntity();
        if (te == null) return;
        int circuit = ((IConfigurationCircuitSupport) b).allowSelectCircuit() ? b.getCircuitSlot() : -1;
        List<Cell> l = new ArrayList<>();
        for (int i = 0; i < te.getSizeInventory(); i++) if (i != circuit && b.isValidSlot(i)) l.add(new Slot(te, i));
        in.add(l);
        circuits.add(circuit < 0 ? null : new Slot(te, circuit));
    }

    @Override
    boolean settable() {
        for (Cell c : circuits) if (c != null) return true;
        return false;
    }

    @Override
    int circuit() {
        for (Cell c : circuits) if (c != null && c.get() != null) return c.get()
            .getItemDamage();
        return 0;
    }

    @Override
    void circuit(int bus, int n) {
        for (int i = 0; i < circuits.size(); i++) {
            Cell c = circuits.get(i);
            if (c == null) continue;
            int want = i == bus || in.isEmpty() ? n : 0, now = c.get() == null ? 0 : c.get()
                .getItemDamage();
            if (now != want) c.set(want == 0 ? null : GTUtility.getIntegratedCircuit(want));
        }
    }

    @Override
    int pour(FluidStack f, boolean real) {
        if (single != null) return single.getCapacity() <= 0 ? 0 : single.fill(f, real);
        FluidStack left = f.copy();
        // A hatch that holds it already comes first
        for (int pass = 0; pass < 2 && left.amount > 0; pass++) for (MTEHatchInput h : tanks) if (left.amount > 0 && holds(h, f) == (pass == 0)) left.amount -= h.fill(left, real);
        return f.amount - left.amount;
    }

    private static boolean holds(MTEHatchInput h, FluidStack f) {
        return h instanceof MTEHatchMultiInput ? ((MTEHatchMultiInput) h).hasFluid(f) : h.getFluid() != null && h.getFluid()
            .isFluidEqual(f);
    }

    @Override
    boolean dry() {
        if (single != null) return single.getFillableStack() == null || single.getFillableStack().amount <= 0;
        for (MTEHatchInput h : tanks) if (h instanceof MTEHatchMultiInput) {
            for (FluidStack f : ((MTEHatchMultiInput) h).getStoredFluid()) if (f != null && f.amount > 0) return false;
        } else if (h.getFluidAmount() > 0) return false;
        return true;
    }

    /** What a multiblock has made is looked for only when asked for. */
    @Override
    boolean fetch(AdnNet n, java.util.Set<AdnKey> made) {
        if (multi != null && out.isEmpty()) for (MTEHatchOutputBus b : multi.mOutputBusses) if (b != null && b.isValid() && !me(b)) {
            IGregTechTileEntity te = b.getBaseMetaTileEntity();
            for (int i = 0; te != null && i < te.getSizeInventory(); i++) if (te.getStackInSlot(i) != null) out.add(new Slot(te, i));
        }
        return super.fetch(n, made);
    }

    @Override
    Collection<FluidStack> products() {
        if (single != null) return single.isDrainableStackSeparate() ? Collections.singletonList(single.getDrainableStack()) : Collections.emptyList();
        if (multi == null) return Collections.emptyList();
        List<FluidStack> l = new ArrayList<>(1);
        for (MTEHatchOutput h : multi.mOutputHatches) if (h != null && h.isValid() && !me(h) && h.getFluid() != null) l.add(h.getFluid());
        return l;
    }

    @Override
    void drain(FluidStack f, int n) {
        if (single != null) {
            FluidStack d = single.getDrainableStack();
            if (d == null) return;
            d.amount -= n;
            if (d.amount <= 0) single.setDrainableStack(null);
            base.markDirty();
            return;
        }
        for (MTEHatchOutput h : multi.mOutputHatches) if (n > 0 && h != null && h.isValid() && h.getFluid() != null && h.getFluid()
            .isFluidEqual(f)) {
                FluidStack got = h.drain(n, true);
                if (got != null) n -= got.amount;
            }
    }

    @Override
    boolean working() {
        return base.isActive();
    }

    @Override
    long put(Rite r, long k) {
        long n = super.put(r, k);
        if (n > 0 && multi != null) multi.scheduleRecipeCheck(gregtech.common.tileentities.machines.RecipeCheckReason.IMMEDIATE);
        return n;
    }
}
