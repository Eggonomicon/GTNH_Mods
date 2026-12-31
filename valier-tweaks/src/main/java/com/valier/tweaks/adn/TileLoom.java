package com.valier.tweaks.adn;

import net.minecraftforge.common.util.ForgeDirection;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.valier.tweaks.storage.ManyStorage;

/**
 * The Astral Loom: a network works while it has one, and this is where everything else reaches it. Valier pipes see each
 * kind with its whole amount, hoppers and other mods' pipes put things in, and an ME Storage Bus on it shows an ME network
 * all of it.
 */
@cpw.mods.fml.common.Optional.Interface(iface = "appeng.api.implementations.tiles.ITileStorageMonitorable", modid = "appliedenergistics2")
public class TileLoom extends TileAdn implements ManyStorage, ISidedInventory, appeng.api.implementations.tiles.ITileStorageMonitorable {

    private static final int[] SLOTS = { 0 };
    /** What a hopper or another mod's pipe put in that didn't fit; nothing more goes in that way until it does. */
    private ItemStack waiting;
    /** AE2's view of it, made when a storage bus first asks, and what tells that view to look at its network again. */
    Object ae;
    Runnable follow;

    @Override
    public int kind() {
        return BlockAdn.LOOM;
    }

    /** Its network, when this is the Loom that holds it together. */
    AdnNet net() {
        AdnNet n = network();
        return n != null && n.on() && n.loom.x == xCoord && n.loom.y == yCoord && n.loom.z == zCoord && n.loom.dim == worldObj.provider.dimensionId ? n : null;
    }

    // ---- Valier pipes ------------------------------------------------------------------------------------------------------

    @Override
    public List<ItemStack> manyPeek() {
        AdnNet n = net();
        return n == null ? Collections.emptyList() : n.manyPeek();
    }

    @Override
    public List<ItemStack> manyPeekSome(int max, Predicate<ItemStack> test) {
        AdnNet n = net();
        return n == null ? Collections.emptyList() : n.manyPeekSome(max, test);
    }

    @Override
    public List<ItemStack> manyPeek(ItemStack like, boolean anyNbt) {
        AdnNet n = net();
        return n == null ? Collections.emptyList() : n.manyPeek(like, anyNbt);
    }

    @Override
    public ItemStack manyExtract(ItemStack s, int k) {
        AdnNet n = net();
        return n == null ? null : n.manyExtract(s, k);
    }

    @Override
    public int manyRoom(ItemStack s, int max) {
        AdnNet n = net();
        return n == null ? 0 : n.manyRoom(s, max);
    }

    @Override
    public int manyInsert(ItemStack s, int max) {
        AdnNet n = net();
        return n == null ? 0 : n.manyInsert(s, max);
    }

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
        return "Astral Loom";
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

    // ---- AE2 ---------------------------------------------------------------------------------------------------------------

    @Override
    @cpw.mods.fml.common.Optional.Method(modid = "appliedenergistics2")
    public appeng.api.storage.IStorageMonitorable getMonitorable(ForgeDirection side,
        appeng.api.networking.security.BaseActionSource src) {
        return AdnAe.of(this);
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
}
