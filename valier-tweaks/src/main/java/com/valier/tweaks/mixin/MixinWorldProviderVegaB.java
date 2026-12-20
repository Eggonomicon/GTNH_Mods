package com.valier.tweaks.mixin;

import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.IChunkProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.planet.Planet;
import com.valier.tweaks.planet.PlanetBiomeMap;
import com.valier.tweaks.planet.ValierVegaBChunkProvider;

/** 2.12.0: with vegabBiomes on (and the biomes made), VegaB makes its chunks with Valier's biome terrain and biome map. */
@Mixin(value = galaxyspace.VegaSystem.planets.vegaB.dimension.WorldProviderVegaB.class, remap = false)
public abstract class MixinWorldProviderVegaB {

    @Inject(method = "getChunkProviderClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$terrain(CallbackInfoReturnable<Class<? extends IChunkProvider>> cir) {
        if (Planet.VEGA_B.active()) cir.setReturnValue(ValierVegaBChunkProvider.class);
    }

    @Inject(method = "getWorldChunkManagerClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$biomes(CallbackInfoReturnable<Class<? extends WorldChunkManager>> cir) {
        if (Planet.VEGA_B.active()) cir.setReturnValue(PlanetBiomeMap.VegaB.class);
    }
}
