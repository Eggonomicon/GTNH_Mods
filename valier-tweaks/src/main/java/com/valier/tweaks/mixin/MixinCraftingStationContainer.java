package com.valier.tweaks.mixin;

import java.util.Map;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.storage.TileArcaneChest;

import tconstruct.tools.inventory.CraftingStationContainer;

/**
 * 2.32.2: clicks in a crafting station beside an Arcane Compressed Chest. A shift-click on a kind takes one stack of it, not
 * all 16,384; tools of a kind the chest has go onto it; a drag doesn't start the same kind in two places, and fills every slot it
 * went over, in the same order on the server and on the screen (Tinkers' own, for big stacks, leaves one out).
 */
@Mixin(value = CraftingStationContainer.class, remap = false)
public abstract class MixinCraftingStationContainer extends Container {

    @Shadow
    protected abstract boolean moveToCraftingGrid(ItemStack stack);

    @Shadow
    protected abstract boolean moveToPlayerInventory(ItemStack stack);

    @Shadow
    @Final
    private Set extendedDragSlots;

    @Shadow
    private int extendedDragMode;

    @Shadow
    private boolean extendedDragActive;

    @Shadow
    private boolean canAddExtendedDragSlot(Slot slot, ItemStack carried) {
        throw new AssertionError();
    }

    @Shadow
    private static int getDraggedStackSize(int carried, int mode, int slots, int there, int limit) {
        throw new AssertionError();
    }

    @Shadow
    private static int getStorageLimit(Slot slot, ItemStack stack) {
        throw new AssertionError();
    }

    @Shadow
    private void resetExtendedDrag() {
        throw new AssertionError();
    }

    @Inject(method = "handleExtendedDrag", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$dragEnds(int slotId, int button, EntityPlayer player, CallbackInfoReturnable<ItemStack> cir) {
        if (func_94532_c(button) != 2 || !extendedDragActive || inventorySlots.size() <= 46 || !TileArcaneChest.isStation((Slot) inventorySlots.get(46))) return;
        cir.setReturnValue(null);
        ItemStack carried = player.inventory.getItemStack();
        int over = extendedDragSlots.size();
        if (carried != null && carried.stackSize >= over) {
            ItemStack left = carried.copy();
            for (Object o : inventorySlots) {
                Slot slot = (Slot) o;
                if (!extendedDragSlots.contains(slot) || !canAddExtendedDragSlot(slot, carried)) continue;
                int there = slot.getHasStack() ? slot.getStack().stackSize : 0, n = getDraggedStackSize(carried.stackSize, extendedDragMode, over, there, getStorageLimit(slot, carried));
                if (n <= there) continue;
                ItemStack put = carried.copy();
                put.stackSize = n;
                left.stackSize -= n - there;
                slot.putStack(put);
                slot.onSlotChanged();
            }
            player.inventory.setItemStack(left.stackSize > 0 ? left : null);
        }
        resetExtendedDrag();
    }

    @Inject(method = { "func_82846_b", "transferStackInSlot" }, at = @At("HEAD"), cancellable = true)
    private void valiertweaks$oneStack(EntityPlayer player, int index, CallbackInfoReturnable<ItemStack> cir) {
        Slot slot = index < 46 || index >= inventorySlots.size() ? null : (Slot) inventorySlots.get(index);
        if (!TileArcaneChest.isStation(slot)) return;
        cir.setReturnValue(null);
        ItemStack all = slot.getStack();
        if (all == null) return;
        ItemStack part = all.copy();
        int n = part.stackSize = Math.min(all.stackSize, Math.max(1, all.getMaxStackSize()));
        moveToCraftingGrid(part);
        moveToPlayerInventory(part);
        if (part.stackSize >= n) return;
        part.stackSize = n - part.stackSize;
        slot.decrStackSize(part.stackSize);
        slot.onSlotChanged();
        // The server compares this with what the screen says went. As another item, or the click would be done again and again
        // while there is more of it
        cir.setReturnValue(new ItemStack(part.getItem() == Items.stick ? Items.paper : Items.stick, part.stackSize));
    }

    // A click is played on the screen and on the server, and only a different result is told. When a pipe changed the chest at
    // about the same moment, more may differ: then the screen is told everything after the click. After, so whatever it was
    // still doing, the last it hears is true.

    @Shadow
    @Final
    private Map extendedStackStates;

    @Unique
    private int valiertweaks$version = -1;

    /** A click up to then is followed by everything. */
    @Unique
    private long valiertweaks$until = -1;

    @Unique
    private boolean valiertweaks$due;

    /** The chest beside it, on the server, or null. */
    @Unique
    private TileArcaneChest valiertweaks$chest() {
        if (inventorySlots.size() <= 46 || !TileArcaneChest.isStation((Slot) inventorySlots.get(46))) return null;
        TileArcaneChest c = (TileArcaneChest) ((Slot) inventorySlots.get(46)).inventory;
        return c.getWorldObj() == null || c.getWorldObj().isRemote ? null : c;
    }

    /** Notes whether others changed the chest since the last look. */
    @Unique
    private long valiertweaks$look(TileArcaneChest c) {
        long now = c.getWorldObj()
            .getTotalWorldTime();
        if (valiertweaks$version >= 0 && c.version() != valiertweaks$version) valiertweaks$until = now + 40;
        valiertweaks$version = c.version();
        return now;
    }

    @Inject(method = { "func_75144_a", "slotClick" }, at = @At("HEAD"))
    private void valiertweaks$before(int slot, int button, int mode, EntityPlayer player, CallbackInfoReturnable<ItemStack> cir) {
        TileArcaneChest c = valiertweaks$chest();
        if (c != null && valiertweaks$look(c) <= valiertweaks$until) valiertweaks$due = true;
    }

    @Inject(method = { "func_75144_a", "slotClick" }, at = @At("RETURN"))
    private void valiertweaks$after(int slot, int button, int mode, EntityPlayer player, CallbackInfoReturnable<ItemStack> cir) {
        TileArcaneChest c = valiertweaks$chest();
        if (c != null) valiertweaks$version = c.version();
    }

    @Inject(method = { "func_75142_b", "detectAndSendChanges" }, at = @At("HEAD"))
    private void valiertweaks$tellAll(CallbackInfo ci) {
        TileArcaneChest c = valiertweaks$chest();
        if (c == null) return;
        long now = valiertweaks$look(c);
        if (!valiertweaks$due) return;
        for (Object o : crafters) if (o instanceof EntityPlayerMP && ((EntityPlayerMP) o).isChangingQuantityOnly) return; // in a click: once for all of this tick's
        valiertweaks$due = false;
        valiertweaks$until = Math.max(valiertweaks$until, now + 10); // for clicks made before this arrives
        extendedStackStates.clear();
        for (Object o : crafters) if (o instanceof EntityPlayerMP && ((EntityPlayerMP) o).playerNetServerHandler != null) ((EntityPlayerMP) o).sendContainerToPlayer(this);
    }

    @Inject(method = "moveToChest", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$ontoItsKind(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack == null || stack.stackSize <= 0 || stack.isStackable()) return; // stacks find their kind by themselves
        for (int i = 46; i < inventorySlots.size(); i++) {
            Slot slot = (Slot) inventorySlots.get(i);
            if (!TileArcaneChest.isStation(slot)) return;
            ItemStack in = slot.getStack();
            if (in == null || in.getItem() != stack.getItem() || !slot.isItemValid(stack)) continue;
            int n = Math.min(stack.stackSize, TileArcaneChest.EACH - in.stackSize);
            in.stackSize += n;
            stack.stackSize -= n;
            slot.onSlotChanged();
            cir.setReturnValue(n <= 0);
            return;
        }
    }

    @Override
    public boolean canDragIntoSlot(Slot slot) {
        return super.canDragIntoSlot(slot) && (!TileArcaneChest.isStation(slot) || slot.getHasStack());
    }
}
