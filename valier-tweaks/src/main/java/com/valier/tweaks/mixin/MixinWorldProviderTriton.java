package com.valier.tweaks.mixin;

import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.IChunkProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.planet.Planet;
import com.valier.tweaks.planet.PlanetBiomeMap;
import com.valier.tweaks.planet.ValierTritonChunkProvider;

/** 2.11.0: with tritonBiomes on (and the biomes made), Triton makes its chunks with Valier's biome terrain and biome map, as Ganymede. */
@Mixin(value = galaxyspace.SolarSystem.moons.triton.dimension.WorldProviderTriton.class, remap = false)
public abstract class MixinWorldProviderTriton {

    @Inject(method = "getChunkProviderClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$terrain(CallbackInfoReturnable<Class<? extends IChunkProvider>> cir) {
        if (Planet.TRITON.active()) cir.setReturnValue(ValierTritonChunkProvider.class);
    }

    @Inject(method = "getWorldChunkManagerClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$biomes(CallbackInfoReturnable<Class<? extends WorldChunkManager>> cir) {
        if (Planet.TRITON.active()) cir.setReturnValue(PlanetBiomeMap.Triton.class);
    }
}
