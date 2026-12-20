package com.valier.tweaks.mixin;

import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.IChunkProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.planet.Planet;
import com.valier.tweaks.planet.PlanetBiomeMap;
import com.valier.tweaks.planet.ValierACentauriChunkProvider;

/** 2.12.0: with acentauriBiomes on (and the biomes made), ACentauri makes its chunks with Valier's biome terrain and biome map. */
@Mixin(value = galaxyspace.ACentauriSystem.planets.aCentauriBb.dimension.WorldProviderACentauri.class, remap = false)
public abstract class MixinWorldProviderACentauri {

    @Inject(method = "getChunkProviderClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$terrain(CallbackInfoReturnable<Class<? extends IChunkProvider>> cir) {
        if (Planet.ACENTAURI.active()) cir.setReturnValue(ValierACentauriChunkProvider.class);
    }

    @Inject(method = "getWorldChunkManagerClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$biomes(CallbackInfoReturnable<Class<? extends WorldChunkManager>> cir) {
        if (Planet.ACENTAURI.active()) cir.setReturnValue(PlanetBiomeMap.ACentauri.class);
    }
}
