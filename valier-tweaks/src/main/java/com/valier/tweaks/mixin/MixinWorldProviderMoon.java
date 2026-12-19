package com.valier.tweaks.mixin;

import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.IChunkProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.moon.MoonBiomes;
import com.valier.tweaks.moon.ValierMoonChunkManager;
import com.valier.tweaks.moon.ValierMoonChunkProvider;

import micdoodle8.mods.galacticraft.core.dimension.WorldProviderMoon;

/**
 * 2.6.0: with {@code moonBiomes} on (and the biomes made), Galacticraft's Moon makes its chunks with Valier's biome
 * terrain and biome map. Everything else about the Moon (gravity, air, sky, meteors, rockets) is its world provider's,
 * unchanged. The targets are Galacticraft's own methods, so their names are not remapped.
 */
@Mixin(value = WorldProviderMoon.class, remap = false)
public abstract class MixinWorldProviderMoon {

    @Inject(method = "getChunkProviderClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$moonTerrain(CallbackInfoReturnable<Class<? extends IChunkProvider>> cir) {
        if (MoonBiomes.active()) cir.setReturnValue(ValierMoonChunkProvider.class);
    }

    @Inject(method = "getWorldChunkManagerClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$moonBiomes(CallbackInfoReturnable<Class<? extends WorldChunkManager>> cir) {
        if (MoonBiomes.active()) cir.setReturnValue(ValierMoonChunkManager.class);
    }
}
