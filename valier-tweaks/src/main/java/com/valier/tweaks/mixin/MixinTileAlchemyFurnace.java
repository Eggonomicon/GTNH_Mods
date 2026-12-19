package com.valier.tweaks.mixin;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.ModBlocks;

import thaumcraft.common.tiles.TileAlchemyFurnace;

/**
 * 2.8.0: an Alchemical Furnace holds 50 vis, fewer than the pack's aspects, so an Aspect Prism (1 of each) would never
 * smelt. An empty furnace (no vis in it) takes one anyway; the essentia goes on to its alembics as usual.
 */
@Mixin(value = TileAlchemyFurnace.class, remap = false)
public abstract class MixinTileAlchemyFurnace {

    @Shadow
    private ItemStack[] furnaceItemStacks;

    @Shadow
    public int vis;

    @Inject(method = "canSmelt", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$prism(CallbackInfoReturnable<Boolean> cir) {
        ItemStack in = furnaceItemStacks[0];
        if (in != null && in.getItem() == ModBlocks.aspectPrism && vis == 0) cir.setReturnValue(true);
    }
}
