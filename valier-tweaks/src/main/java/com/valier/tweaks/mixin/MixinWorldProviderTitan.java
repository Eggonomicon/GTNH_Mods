package com.valier.tweaks.mixin;

import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.IChunkProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.planet.Planet;
import com.valier.tweaks.planet.PlanetBiomeMap;
import com.valier.tweaks.planet.ValierTitanChunkProvider;

/** 2.11.0: with titanBiomes on (and the biomes made), Titan makes its chunks with Valier's biome terrain and biome map, as Ganymede. */
@Mixin(value = galaxyspace.SolarSystem.moons.titan.dimension.WorldProviderTitan.class, remap = false)
public abstract class MixinWorldProviderTitan {

    @Inject(method = "getChunkProviderClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$terrain(CallbackInfoReturnable<Class<? extends IChunkProvider>> cir) {
        if (Planet.TITAN.active()) cir.setReturnValue(ValierTitanChunkProvider.class);
    }

    @Inject(method = "getWorldChunkManagerClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$biomes(CallbackInfoReturnable<Class<? extends WorldChunkManager>> cir) {
        if (Planet.TITAN.active()) cir.setReturnValue(PlanetBiomeMap.Titan.class);
    }
}
