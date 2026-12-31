package com.valier.tweaks.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import cpw.mods.fml.common.Optional;

/**
 * 2.18.0: every way into a Valier multiblock (items, fluids, essentia from tubes, ember from a receptor), the same through
 * its controller and each of its blocks. Takes and gives nothing while the machine isn't finished.
 */
@Optional.InterfaceList({ @Optional.Interface(iface = "thaumcraft.api.aspects.IEssentiaTransport", modid = "Thaumcraft"),
    @Optional.Interface(iface = "com.valier.magic.energy.ember.IEmberStorage", modid = "valiermagic") })
public abstract class TileMachineIO extends TileEntity implements ISidedInventory, IFluidHandler,
    thaumcraft.api.aspects.IEssentiaTransport, com.valier.magic.energy.ember.IEmberStorage {

    private static final int[] NONE = {};
    private static final FluidTankInfo[] NO_TANKS = {};

    /** The finished machine this belongs to, or null. */
    abstract TileMachine machine();

    /** What may go through a block of a machine (2.22.0: a hatch lets only its own through). */
    static final int ITEM_IN = 0, ITEM_OUT = 1, FLUID_IN = 2, FLUID_OUT = 3, ESSENTIA = 4, POWER = 5;

    boolean lets(int what) {
        return true;
    }

    private TileMachine machine(int what) {
        return lets(what) ? machine() : null;
    }

    // ---- items ------------------------------------------------------------------------------------------------------

    @Override
    public int getSizeInventory() {
        TileMachine m = this instanceof TileMachine ? (TileMachine) this : machine();
        return m == null ? 0 : m.slots.length;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        TileMachine m = machine();
        return m == null || i < 0 || i >= m.slots.length ? null : m.slots[i];
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        TileMachine m = machine();
        return m == null ? null : m.take(i, n);
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        TileMachine m = machine();
        if (m != null) m.put(i, s);
    }

    @Override
    public String getInventoryName() {
        TileMachine m = this instanceof TileMachine ? (TileMachine) this : machine();
        return m == null ? "Valier machine" : m.title();
    }

    @Override
    public boolean hasCustomInventoryName() {
        return true;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer p) {
        return false; // its menu has its own rule
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int i, ItemStack s) {
        TileMachine m = machine(ITEM_IN);
        return m != null && m.valid(i, s);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        TileMachine m = machine();
        if (m == null || Sides.mode(m, side, false) == Sides.CLOSED) return NONE;
        if (m.all == null) {
            m.all = new int[m.slots.length];
            for (int i = 0; i < m.all.length; i++) m.all[i] = i;
        }
        return m.all;
    }

    @Override
    public boolean canInsertItem(int i, ItemStack s, int side) {
        TileMachine m = machine();
        return m != null && Sides.in(m, side, false) && isItemValidForSlot(i, s);
    }

    @Override
    public boolean canExtractItem(int i, ItemStack s, int side) {
        TileMachine m = machine(ITEM_OUT);
        return m != null && s != null && Sides.out(m, side, false) && m.gives(i, s);
    }

    // ---- fluids -----------------------------------------------------------------------------------------------------

    @Override
    public int fill(ForgeDirection from, FluidStack f, boolean doFill) {
        TileMachine m = machine(FLUID_IN);
        return m == null || !Sides.in(m, from.ordinal(), true) ? 0 : m.pour(f, doFill);
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack f, boolean doDrain) {
        TileMachine m = machine(FLUID_OUT);
        return m == null || f == null || f.getFluid() == null || f.amount <= 0 || !Sides.out(m, from.ordinal(), true) ? null : m.drain(f, f.amount, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int max, boolean doDrain) {
        TileMachine m = machine(FLUID_OUT);
        return m == null || max <= 0 || !Sides.out(m, from.ordinal(), true) ? null : m.drain((FluidStack) null, max, doDrain);
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid f) {
        TileMachine m = machine(FLUID_IN);
        return m != null && f != null && Sides.in(m, from.ordinal(), true) && m.pours(f);
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid f) {
        TileMachine m = machine(FLUID_OUT);
        return m != null && Sides.out(m, from.ordinal(), true) && m.drains(f);
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        TileMachine m = lets(FLUID_IN) || lets(FLUID_OUT) ? machine() : null;
        return m == null || Sides.mode(m, from.ordinal(), true) == Sides.CLOSED ? NO_TANKS : m.tanks();
    }

    // ---- essentia (tubes; the machine draws it, see TileMachine.Tc) ------------------------------------------------

    @Override
    public boolean isConnectable(ForgeDirection face) {
        return machine(ESSENTIA) != null;
    }

    @Override
    public boolean canInputFrom(ForgeDirection face) {
        TileMachine m = machine(ESSENTIA);
        return m != null && m.burnsEssentia();
    }

    @Override
    public boolean canOutputTo(ForgeDirection face) {
        TileMachine m = machine(ESSENTIA);
        return m != null && !m.burnsEssentia();
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public void setSuction(thaumcraft.api.aspects.Aspect aspect, int amount) {}

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public thaumcraft.api.aspects.Aspect getSuctionType(ForgeDirection face) {
        TileMachine m = machine(ESSENTIA);
        return m == null || m.lastAspect.isEmpty() || m.thirst() > 0 ? null : thaumcraft.api.aspects.Aspect.getAspect(m.lastAspect);
    }

    @Override
    public int getSuctionAmount(ForgeDirection face) {
        TileMachine m = machine(ESSENTIA);
        return m != null && m.burnsEssentia() && (m.wantsCharge(50) || m.thirst() > 0) ? 64 : 0;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int takeEssentia(thaumcraft.api.aspects.Aspect aspect, int amount, ForgeDirection face) {
        TileMachine m = machine(ESSENTIA);
        return m == null || aspect == null ? 0 : m.takeEssentia(aspect.getTag(), amount);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int addEssentia(thaumcraft.api.aspects.Aspect aspect, int amount, ForgeDirection face) {
        TileMachine m = machine(ESSENTIA);
        return m == null || aspect == null || !m.burnsEssentia() ? 0 : m.addEssentia(aspect.getTag(), amount);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public thaumcraft.api.aspects.Aspect getEssentiaType(ForgeDirection face) {
        TileMachine m = machine(ESSENTIA);
        String a = m == null ? null : m.givesEssentia();
        return a == null ? null : thaumcraft.api.aspects.Aspect.getAspect(a);
    }

    @Override
    public int getEssentiaAmount(ForgeDirection face) {
        TileMachine m = machine(ESSENTIA);
        return m instanceof TileSoloMachine ? ((TileSoloMachine) m).essentiaFirst() : 0;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    @Override
    public boolean renderExtendedTube() {
        return false;
    }

    // ---- ember (a receptor on any block of it) -------------------------------------------------------------------------

    @Override
    public double getEmber() {
        TileMachine m = machine();
        return m == null ? 0 : m.charge;
    }

    @Override
    public double getEmberCapacity() {
        TileMachine m = machine();
        return m == null ? 0 : m.chargeCap();
    }

    @Override
    public double addEmber(double amount, boolean simulate) {
        TileMachine m = machine(POWER);
        if (m == null || amount <= 0) return 0;
        double n = Math.min(amount, m.chargeCap() - m.charge);
        if (!simulate && n > 0) m.addCharge(n, MagicFuels.EMBER_SAVING);
        return Math.max(0, n);
    }

    @Override
    public double removeEmber(double amount, boolean simulate) {
        return 0;
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return machine(POWER) != null;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }
}
