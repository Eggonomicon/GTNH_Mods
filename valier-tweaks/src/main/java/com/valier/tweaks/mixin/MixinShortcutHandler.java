package com.valier.tweaks.mixin;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.cleanroommc.bogosorter.ShortcutHandler;
import com.cleanroommc.bogosorter.mixins.early.minecraft.SlotAccessor;
import com.valier.tweaks.storage.TileArcaneChest;

/** 2.32.2: "drop all" over an Arcane Compressed Chest's slot in a crafting station drops one stack, not thousands as one item. */
@Mixin(value = ShortcutHandler.class, remap = false)
public abstract class MixinShortcutHandler {

    @Inject(method = "dropItems(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/inventory/Container;Lcom/cleanroommc/bogosorter/mixins/early/minecraft/SlotAccessor;Z)V",
        at = @At("HEAD"), cancellable = true)
    private static void valiertweaks$oneStack(EntityPlayer player, Container container, SlotAccessor slot, boolean same, CallbackInfo ci) {
        Slot s = (Slot) (Object) slot;
        if (!TileArcaneChest.isStation(s)) return;
        ci.cancel();
        ItemStack all = s.getStack();
        if (all != null) player.dropPlayerItemWithRandomChoice(s.decrStackSize(Math.max(1, all.getMaxStackSize())), true);
    }
}
