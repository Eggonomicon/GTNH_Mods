package com.valier.tweaks.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeFaceMessage;
import com.valier.tweaks.pipe.ValierMenu;

/** 2.18.0: a Valier machine's menu: its slots, the player's, and its state sent twice a second while it is open. */
public abstract class MachineMenu extends Container implements ValierMenu {

    public static final int OVERCLOCK = 40, REDSTONE = 41, FILTER = 42, TAG = 43, BUILD = 44, ASPECT = 45;

    final World world;
    public final int x, y, z;
    final TileEntity te;
    final IInventory inv;
    private final int own;
    private String lastSent;
    private int ticks;
    /** The state, on the player's side. */
    public NBTTagCompound s = new NBTTagCompound();

    MachineMenu(EntityPlayer player, TileEntity te, World world, int x, int y, int z, int[][] at, int invX, int invY) {
        this.te = te;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        inv = te != null ? (IInventory) te : new InventoryBasic("", false, at.length);
        own = at.length;
        for (int i = 0; i < own; i++) {
            int n = i;
            addSlotToContainer(new Slot(inv, i, at[i][0], at[i][1]) {

                @Override
                public boolean isItemValid(ItemStack st) {
                    return te != null ? inv.isItemValidForSlot(n, st) : mayGo(n, st);
                }
            });
        }
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++)
            addSlotToContainer(new Slot(player.inventory, 9 + r * 9 + c, invX + c * 18, invY + r * 18));
        for (int c = 0; c < 9; c++) addSlotToContainer(new Slot(player.inventory, c, invX + c * 18, invY + 58));
    }

    /** The player's side's guess of what a slot takes (the server decides). */
    abstract boolean mayGo(int slot, ItemStack st);

    abstract NBTTagCompound state();

    abstract boolean act(EntityPlayer p, int action, int a, int b, ItemStack stack, String text);

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        if (p.getDistanceSq(x + 0.5, y + 0.5, z + 0.5) > 144) return false;
        return te == null || !te.isInvalid() && world.getTileEntity(x, y, z) == te;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer p, int i) {
        Slot sl = (Slot) inventorySlots.get(i);
        if (sl == null || !sl.getHasStack()) return null;
        ItemStack st = sl.getStack(), was = st.copy();
        if (i < own) {
            if (!mergeItemStack(st, own, own + 36, true)) return null;
        } else {
            boolean moved = false;
            for (int n = 0; n < own && st.stackSize > 0; n++)
                if (((Slot) inventorySlots.get(n)).isItemValid(st)) moved |= mergeItemStack(st, n, n + 1, false);
            if (!moved) return null;
        }
        if (st.stackSize <= 0) sl.putStack(null);
        else sl.onSlotChanged();
        if (st.stackSize == was.stackSize) return null;
        sl.onPickupFromSlot(p, st);
        return was;
    }

    @Override
    public void apply(EntityPlayer p, int action, int a, int b, ItemStack stack, String text) {
        if (te == null || world.isRemote || !LootSpawners.mayChange(p, world, x, y, z)) return;
        if (!act(p, action, a, b, stack, text)) return;
        te.markDirty();
        lastSent = null;
        ticks = 0;
        detectAndSendChanges();
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (te == null || world.isRemote || ticks++ % 10 != 0) return;
        NBTTagCompound t = state();
        String now = t.toString();
        if (now.equals(lastSent)) return;
        lastSent = now;
        for (Object o : crafters) if (o instanceof EntityPlayerMP) ValierTweaks.NET.sendTo(new PipeFaceMessage(windowId, t), (EntityPlayerMP) o);
    }

    @Override
    public void addCraftingToCrafters(ICrafting c) {
        super.addCraftingToCrafters(c);
        lastSent = null;
        ticks = 0;
        detectAndSendChanges();
    }

    @Override
    public void receive(NBTTagCompound t) {
        s = t;
    }
}
