package com.valier.tweaks.adn;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidHandler;

import cpw.mods.fml.common.Optional;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectSource;

/** A block of a network that machines, hoppers and pipes put things into: an Astral Loom, an Arcane Envoy or an Astral Larder. */
@Optional.Interface(iface = "thaumcraft.api.aspects.IAspectSource", modid = "Thaumcraft")
public abstract class TileDoor extends TileAdn implements ISidedInventory, IFluidHandler, IAspectSource {

    private static final int[] SLOTS = { 0 };
    /** What a hopper or another mod's pipe put in that didn't fit; nothing more goes in that way until it does. */
    private ItemStack waiting;

    /** The network things go into here, or null. */
    abstract AdnNet net();

    // ---- hoppers and other pipes: one slot, inward ---------------------------------------------------------------------------

    private void settle() {
        AdnNet n = waiting == null ? null : net();
        if (n == null) return;
        waiting.stackSize -= (int) n.insert(waiting, waiting.stackSize, false);
        if (waiting.stackSize <= 0) waiting = null;
        saveSoon();
    }

    @Override
    public int getSizeInventory() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        settle();
        return waiting;
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        if (waiting == null) return null;
        ItemStack out = waiting.splitStack(Math.min(n, waiting.stackSize));
        if (waiting.stackSize <= 0) waiting = null;
        saveSoon();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        waiting = s == null || s.stackSize <= 0 ? null : s;
        settle();
    }

    @Override
    public void markDirty() {
        settle();
    }

    @Override
    public boolean isItemValidForSlot(int i, ItemStack s) {
        settle();
        AdnNet n = net();
        return waiting == null && n != null && s != null && n.insert(s, s.stackSize, true) >= s.stackSize;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return SLOTS;
    }

    @Override
    public boolean canInsertItem(int i, ItemStack s, int side) {
        return isItemValidForSlot(i, s);
    }

    @Override
    public boolean canExtractItem(int i, ItemStack s, int side) {
        return false;
    }

    @Override
    public String getInventoryName() {
        return kind() == BlockAdn.LOOM ? "Astral Loom" : "Arcane Envoy";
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
        return false;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    /** What waits goes with the block, not lost. */
    ItemStack takeWaiting() {
        settle();
        ItemStack s = waiting;
        waiting = null;
        return s;
    }

    @Override
    public int fill(ForgeDirection from, FluidStack f, boolean really) {
        AdnNet n = f == null || f.amount <= 0 ? null : net();
        return n == null ? 0 : (int) n.insert(f, f.amount, !really);
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid f) {
        AdnNet n = f == null ? null : net();
        return n != null && n.insert(new AdnKey(f, 0, null), 1, true) > 0;
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        if (waiting != null) t.setTag("Waiting", waiting.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        waiting = t.hasKey("Waiting") ? ItemStack.loadItemStackFromNBT(t.getCompoundTag("Waiting")) : null;
    }

    // ---- essentia: tubes, conduits, storage buses; and an infusion altar draws from it as from the jars round it -------------------------------------

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public AspectList getAspects() {
        AspectList l = new AspectList();
        AdnNet n = net();
        if (n != null) for (AdnNet.Entry e : n.aspects) if (e.total > 0) l.add(Aspect.getAspect(e.key.aspect()), (int) Math.min(Integer.MAX_VALUE, e.total));
        return l;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public void setAspects(AspectList l) {}

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean doesContainerAccept(Aspect a) {
        AdnNet n = a == null ? null : net();
        return n != null && n.insert(AdnKey.aspect(a.getTag()), 1, true) > 0;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int addToContainer(Aspect a, int k) {
        AdnNet n = a == null || k <= 0 ? null : net();
        return n == null ? k : k - (int) n.insert(AdnKey.aspect(a.getTag()), k, false);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean takeFromContainer(Aspect a, int k) {
        AdnNet n = a == null || k <= 0 ? null : net();
        if (n == null || n.amount(AdnKey.aspect(a.getTag())) < k) return false;
        return n.take(AdnKey.aspect(a.getTag()), k, false) == k;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean takeFromContainer(AspectList l) {
        if (!doesContainerContain(l)) return false;
        for (Aspect a : l.getAspects()) if (a != null) takeFromContainer(a, l.getAmount(a));
        return true;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean doesContainerContainAmount(Aspect a, int k) {
        return containerContains(a) >= k;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean doesContainerContain(AspectList l) {
        if (l == null) return false;
        for (Aspect a : l.getAspects()) if (a != null && containerContains(a) < l.getAmount(a)) return false;
        return true;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int containerContains(Aspect a) {
        AdnNet n = a == null ? null : net();
        return n == null ? 0 : (int) Math.min(Integer.MAX_VALUE, n.amount(AdnKey.aspect(a.getTag())));
    }
}
