package com.valier.tweaks.mixin;

import java.util.Map;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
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

import com.valier.tweaks.storage.StationHand;

import tconstruct.tools.inventory.CraftingStationContainer;
import tconstruct.tools.logic.CraftingStationLogic;

/**
 * Clicks in a crafting station beside an Arcane Compressed Chest (2.32.2), barrel or barrel controller (2.32.3). A shift-click on a kind takes one stack of it, not
 * all 16,384; tools of a kind the chest has go onto it; a drag doesn't start the same kind in two places, and fills every slot it
 * went over, in the same order on the server and on the screen (Tinkers' own, for big stacks, leaves one out).
 */
@Mixin(value = CraftingStationContainer.class, remap = false)
public abstract class MixinCraftingStationContainer extends Container {

    @Shadow
    public CraftingStationLogic logic;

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
        if (func_94532_c(button) != 2 || !extendedDragActive || inventorySlots.size() <= 46 || StationHand.of((Slot) inventorySlots.get(46)) == null) return;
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
        if (StationHand.of(slot) == null) return;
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

    /** What version the screen was told of, and when the last click was. */
    @Unique
    private int valiertweaks$shown = -1;

    @Unique
    private long valiertweaks$click = -100;

    /** A click up to then is followed by everything. */
    @Unique
    private long valiertweaks$until = -1;

    @Unique
    private boolean valiertweaks$due;

    /** The storage beside it, on the server, or null. */
    @Unique
    private StationHand valiertweaks$hand() {
        StationHand h = inventorySlots.size() <= 46 ? null : StationHand.of((Slot) inventorySlots.get(46));
        return h != null && h.server() ? h : null;
    }

    /** Notes whether others changed the chest since the last look. */
    @Unique
    private long valiertweaks$look(StationHand c) {
        long now = logic.getWorldObj()
            .getTotalWorldTime();
        if (valiertweaks$version >= 0 && c.version() != valiertweaks$version) valiertweaks$until = now + 40;
        valiertweaks$version = c.version();
        return now;
    }

    @Inject(method = { "func_75144_a", "slotClick" }, at = @At("HEAD"))
    private void valiertweaks$before(int slot, int button, int mode, EntityPlayer player, CallbackInfoReturnable<ItemStack> cir) {
        StationHand c = valiertweaks$hand();
        if (c != null && valiertweaks$look(c) <= valiertweaks$until) valiertweaks$due = true;
    }

    @Inject(method = { "func_75144_a", "slotClick" }, at = @At("RETURN"))
    private void valiertweaks$after(int slot, int button, int mode, EntityPlayer player, CallbackInfoReturnable<ItemStack> cir) {
        StationHand c = valiertweaks$hand();
        if (c == null) return;
        valiertweaks$version = c.version();
        valiertweaks$click = logic.getWorldObj()
            .getTotalWorldTime();
        if (c.surprised()) valiertweaks$due = true; // a full barrel, a locked one: the screen can't know
    }

    @Inject(method = { "func_75142_b", "detectAndSendChanges" }, at = @At("HEAD"), cancellable = true)
    private void valiertweaks$tellAll(CallbackInfo ci) {
        StationHand c = valiertweaks$hand();
        if (c == null) return;
        long now = valiertweaks$look(c);
        if (!valiertweaks$due) {
            // Nothing in the storage changed and nobody clicks: only the grid and the player's own slots are looked at, not
            // hundreds of others (1,000 kinds: 230 us a tick)
            if (c.version() == valiertweaks$shown && c.settled() && now - valiertweaks$click > 2 && now >= valiertweaks$click) {
                ci.cancel();
                for (int i = 0; i < 46; i++) {
                    ItemStack is = ((Slot) inventorySlots.get(i)).getStack(), was = (ItemStack) inventoryItemStacks.get(i);
                    if (ItemStack.areItemStacksEqual(was, is)) continue;
                    was = is == null ? null : is.copy();
                    inventoryItemStacks.set(i, was);
                    for (Object o : crafters) ((ICrafting) o).sendSlotContents(this, i, was);
                }
            } else valiertweaks$shown = c.version();
            return;
        }
        for (Object o : crafters) if (o instanceof EntityPlayerMP && ((EntityPlayerMP) o).isChangingQuantityOnly) return; // in a click: once for all of this tick's
        valiertweaks$due = false;
        valiertweaks$until = Math.max(valiertweaks$until, now + 10); // for clicks made before this arrives
        extendedStackStates.clear();
        for (Object o : crafters) if (o instanceof EntityPlayerMP && ((EntityPlayerMP) o).playerNetServerHandler != null) ((EntityPlayerMP) o).sendContainerToPlayer(this);
    }

    /** Into the storage: tools go onto their kind; barrels take what goes into any of them, seen in a slot or not. */
    @Inject(method = { "func_75135_a", "mergeItemStack" }, at = @At("HEAD"), cancellable = true)
    private void valiertweaks$in(ItemStack stack, int from, int to, boolean last, CallbackInfoReturnable<Boolean> cir) {
        StationHand h = from != 46 || stack == null || stack.stackSize <= 0 || inventorySlots.size() <= 46 ? null : StationHand.of((Slot) inventorySlots.get(46));
        if (h == null) return;
        int in = h.putAll(stack, true);
        if (in >= 0) {
            stack.stackSize -= in;
            cir.setReturnValue(in > 0);
        } else if (!stack.isStackable()) for (int i = 46; i < inventorySlots.size(); i++) { // stacks find their kind by themselves
            Slot slot = (Slot) inventorySlots.get(i);
            ItemStack there = slot.getStack();
            if (there == null || there.getItem() != stack.getItem() || !slot.isItemValid(stack)) continue;
            int n = Math.min(stack.stackSize, h.most(slot.getSlotIndex(), stack) - there.stackSize);
            there.stackSize += n;
            stack.stackSize -= n;
            slot.onSlotChanged();
            cir.setReturnValue(n > 0);
            return;
        }
    }

    /** What is crafted with a shift-click goes where its kind is. */
    @Inject(method = "mergeItemStackRefill", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$refill(ItemStack stack, int from, int to, boolean last, CallbackInfoReturnable<Boolean> cir) {
        StationHand h = from != 46 || stack == null || stack.stackSize <= 0 || inventorySlots.size() <= 46 ? null : StationHand.of((Slot) inventorySlots.get(46));
        int in = h == null ? -1 : h.putAll(stack, false);
        if (in < 0) return;
        stack.stackSize -= in;
        cir.setReturnValue(in > 0);
    }

    @Override
    public boolean canDragIntoSlot(Slot slot) {
        return super.canDragIntoSlot(slot) && (StationHand.of(slot) == null || slot.getHasStack());
    }
}
