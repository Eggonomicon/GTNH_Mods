package com.valier.tweaks.adn;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/**
 * The Folio Vault: eight folios, open in its network while they stand in it. Hoppers and pipes don't reach the folios
 * themselves; what is in them goes through the Astral Loom.
 */
public class TileVault extends TileAdn {

    public static final int SIZE = 8;

    final ItemStack[] slots = new ItemStack[SIZE];
    /** Folios that are open elsewhere already, or whose file can't be read. */
    final boolean[] shut = new boolean[SIZE];
    /** For players' computers: the folios' tiers, 0 none. */
    public final byte[] looks = new byte[SIZE];
    public final IInventory inventory = new Sockets();

    @Override
    public int kind() {
        return BlockAdn.VAULT;
    }

    private void set(int i, ItemStack s) {
        ItemStack was = slots[i];
        if (was == s) return;
        if (was != null) ItemFolio.sum(was);
        slots[i] = s;
        AdnNets.vault(this);
        saveSoon();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    /** Its folios as they go with the block. */
    ItemStack[] takeAll() {
        ItemStack[] out = slots.clone();
        for (ItemStack s : out) if (s != null) ItemFolio.sum(s);
        java.util.Arrays.fill(slots, null);
        return out;
    }

    /** The folio open in a socket, or null. */
    Folio folio(int i) {
        java.util.UUID id = shut[i] ? null : ItemFolio.id(slots[i], false);
        return id == null ? null : Folios.ALL.get(id);
    }

    private final class Sockets implements IInventory {

        @Override
        public int getSizeInventory() {
            return SIZE;
        }

        @Override
        public ItemStack getStackInSlot(int i) {
            return slots[i];
        }

        @Override
        public ItemStack decrStackSize(int i, int n) {
            ItemStack s = slots[i];
            if (s != null && n > 0) set(i, null);
            return n > 0 ? s : null;
        }

        @Override
        public ItemStack getStackInSlotOnClosing(int i) {
            return null;
        }

        @Override
        public void setInventorySlotContents(int i, ItemStack s) {
            if (server()) set(i, s);
            else slots[i] = s;
        }

        @Override
        public String getInventoryName() {
            return "Folio Vault";
        }

        @Override
        public boolean hasCustomInventoryName() {
            return true;
        }

        @Override
        public int getInventoryStackLimit() {
            return 1;
        }

        @Override
        public void markDirty() {
            saveSoon();
        }

        @Override
        public boolean isUseableByPlayer(EntityPlayer p) {
            return true;
        }

        @Override
        public void openInventory() {}

        @Override
        public void closeInventory() {}

        @Override
        public boolean isItemValidForSlot(int i, ItemStack s) {
            return s != null && s.getItem() instanceof ItemFolio;
        }
    }

    @Override
    void describe(NBTTagCompound t) {
        byte[] b = new byte[SIZE];
        for (int i = 0; i < SIZE; i++) b[i] = (byte) (slots[i] == null ? 0 : 1 + FolioTier.clamp(slots[i].getItemDamage()));
        t.setByteArray("Folios", b);
    }

    @Override
    void described(NBTTagCompound t) {
        byte[] b = t.getByteArray("Folios");
        System.arraycopy(b, 0, looks, 0, Math.min(b.length, SIZE));
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < SIZE; i++) if (slots[i] != null) {
            NBTTagCompound s = slots[i].writeToNBT(new NBTTagCompound());
            s.setByte("Socket", (byte) i);
            l.appendTag(s);
        }
        t.setTag("Folios", l);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        java.util.Arrays.fill(slots, null);
        NBTTagList l = t.getTagList("Folios", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound s = l.getCompoundTagAt(i);
            int at = s.getByte("Socket");
            if (at >= 0 && at < SIZE) slots[at] = ItemStack.loadItemStackFromNBT(s);
        }
    }
}
