package com.valier.tweaks.mixin;

import net.minecraft.inventory.IInventory;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.storage.TileArcaneChest;

import tconstruct.tools.logic.CraftingStationLogic;

/** 2.32.2: a crafting station beside an Arcane Compressed Chest gets the slots the chest keeps for it. */
@Mixin(value = CraftingStationLogic.class, remap = false)
public abstract class MixinCraftingStationLogic {

    @Inject(method = "getInventorySlots", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$chest(IInventory inv, CallbackInfoReturnable<int[]> cir) {
        if (inv instanceof TileArcaneChest) cir.setReturnValue(((TileArcaneChest) inv).stationSlots());
    }
}
