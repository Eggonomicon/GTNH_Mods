package com.valier.tweaks.mixin;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.ModBlocks;

import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;

/**
 * 2.8.0: Thaumcraft's getBonusTags keeps an item's 6 largest aspects; the Aspect Prism keeps all of its own (1 of every
 * aspect) for the furnace, the Thaumometer and tooltips.
 */
@Mixin(value = ThaumcraftCraftingManager.class, remap = false)
public abstract class MixinThaumcraftCraftingManager {

    @Inject(method = "getBonusTags", at = @At("HEAD"), cancellable = true)
    private static void valiertweaks$prism(ItemStack stack, AspectList tags, CallbackInfoReturnable<AspectList> cir) {
        if (stack != null && stack.getItem() == ModBlocks.aspectPrism && tags != null) cir.setReturnValue(tags.copy());
    }
}
