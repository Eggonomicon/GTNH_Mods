package com.valier.tweaks.mixin;

import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.IChunkProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.planet.Planet;
import com.valier.tweaks.planet.PlanetBiomeMap;
import com.valier.tweaks.planet.ValierTCetiEChunkProvider;

/** 2.12.0: with tcetieBiomes on (and the biomes made), TCetiE makes its chunks with Valier's biome terrain and biome map. */
@Mixin(value = galaxyspace.TCetiSystem.planets.tcetiE.dimension.WorldProviderTCetiE.class, remap = false)
public abstract class MixinWorldProviderTCetiE {

    @Inject(method = "getChunkProviderClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$terrain(CallbackInfoReturnable<Class<? extends IChunkProvider>> cir) {
        if (Planet.TCETI_E.active()) cir.setReturnValue(ValierTCetiEChunkProvider.class);
    }

    @Inject(method = "getWorldChunkManagerClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$biomes(CallbackInfoReturnable<Class<? extends WorldChunkManager>> cir) {
        if (Planet.TCETI_E.active()) cir.setReturnValue(PlanetBiomeMap.TCetiE.class);
    }
}
