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
 * 2.18.0: every way into an Arcane Boiler (items, fluids, essentia from tubes, ember from a receptor), the same through
 * its controller and each of its blocks. Takes and gives nothing while the machine isn't finished.
 */
@Optional.InterfaceList({ @Optional.Interface(iface = "thaumcraft.api.aspects.IEssentiaTransport", modid = "Thaumcraft"),
    @Optional.Interface(iface = "com.valier.magic.energy.ember.IEmberStorage", modid = "valiermagic") })
public abstract class TileMachineIO extends TileEntity implements ISidedInventory, IFluidHandler,
    thaumcraft.api.aspects.IEssentiaTransport, com.valier.magic.energy.ember.IEmberStorage {

    private static final int[] NONE = {};
    private static final FluidTankInfo[] NO_TANKS = {};

    /** The finished machine this belongs to, or null. */
    abstract TileArcaneBoiler machine();

    // ---- items ------------------------------------------------------------------------------------------------------

    @Override
    public int getSizeInventory() {
        return TileArcaneBoiler.SLOTS;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        TileArcaneBoiler m = machine();
        return m == null || i < 0 || i >= TileArcaneBoiler.SLOTS ? null : m.slots[i];
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        TileArcaneBoiler m = machine();
        return m == null ? null : m.take(i, n);
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        TileArcaneBoiler m = machine();
        if (m != null) m.put(i, s);
    }

    @Override
    public String getInventoryName() {
        return "Arcane Boiler";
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
        TileArcaneBoiler m = machine();
        return m != null && m.valid(i, s);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return machine() == null ? NONE : TileArcaneBoiler.ALL;
    }

    @Override
    public boolean canInsertItem(int i, ItemStack s, int side) {
        return isItemValidForSlot(i, s);
    }

    /** Only what is left of a fuel (an empty bucket) comes out. */
    @Override
    public boolean canExtractItem(int i, ItemStack s, int side) {
        TileArcaneBoiler m = machine();
        return m != null && s != null && !m.valid(i, s);
    }

    // ---- fluids -----------------------------------------------------------------------------------------------------

    @Override
    public int fill(ForgeDirection from, FluidStack f, boolean doFill) {
        TileArcaneBoiler m = machine();
        return m == null ? 0 : m.pour(f, doFill);
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack f, boolean doDrain) {
        TileArcaneBoiler m = machine();
        return m == null || f == null || f.getFluid() != TileArcaneBoiler.steam() ? null : m.drainSteam(f.amount, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int max, boolean doDrain) {
        TileArcaneBoiler m = machine();
        return m == null ? null : m.drainSteam(max, doDrain);
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid f) {
        TileArcaneBoiler m = machine();
        return m != null && f != null && (TileArcaneBoiler.isWater(f) || TileArcaneBoiler.liquidFuel(f) > 0);
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid f) {
        return machine() != null && (f == null || f == TileArcaneBoiler.steam());
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        TileArcaneBoiler m = machine();
        return m == null ? NO_TANKS : m.tanks();
    }

    // ---- essentia (tubes; the boiler draws it, see TileArcaneBoiler.Tc) ------------------------------------------------

    @Override
    public boolean isConnectable(ForgeDirection face) {
        return machine() != null;
    }

    @Override
    public boolean canInputFrom(ForgeDirection face) {
        return machine() != null;
    }

    @Override
    public boolean canOutputTo(ForgeDirection face) {
        return false;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public void setSuction(thaumcraft.api.aspects.Aspect aspect, int amount) {}

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public thaumcraft.api.aspects.Aspect getSuctionType(ForgeDirection face) {
        TileArcaneBoiler m = machine();
        return m == null || m.lastAspect.isEmpty() ? null : thaumcraft.api.aspects.Aspect.getAspect(m.lastAspect);
    }

    @Override
    public int getSuctionAmount(ForgeDirection face) {
        TileArcaneBoiler m = machine();
        return m != null && m.wantsCharge(50) ? 64 : 0;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int takeEssentia(thaumcraft.api.aspects.Aspect aspect, int amount, ForgeDirection face) {
        return 0;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int addEssentia(thaumcraft.api.aspects.Aspect aspect, int amount, ForgeDirection face) {
        TileArcaneBoiler m = machine();
        return m == null || aspect == null ? 0 : m.addEssentia(aspect.getTag(), amount);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public thaumcraft.api.aspects.Aspect getEssentiaType(ForgeDirection face) {
        return null;
    }

    @Override
    public int getEssentiaAmount(ForgeDirection face) {
        return 0;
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
        TileArcaneBoiler m = machine();
        return m == null ? 0 : m.charge;
    }

    @Override
    public double getEmberCapacity() {
        TileArcaneBoiler m = machine();
        return m == null ? 0 : TileArcaneBoiler.CHARGE_CAP;
    }

    @Override
    public double addEmber(double amount, boolean simulate) {
        TileArcaneBoiler m = machine();
        if (m == null || amount <= 0) return 0;
        double n = Math.min(amount, TileArcaneBoiler.CHARGE_CAP - m.charge);
        if (!simulate && n > 0) m.addCharge(n, MagicFuels.EMBER_SAVING);
        return Math.max(0, n);
    }

    @Override
    public double removeEmber(double amount, boolean simulate) {
        return 0;
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return machine() != null;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }
}
