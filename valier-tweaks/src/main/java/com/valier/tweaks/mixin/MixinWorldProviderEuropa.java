package com.valier.tweaks.mixin;

import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.IChunkProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.planet.Planet;
import com.valier.tweaks.planet.PlanetBiomeMap;
import com.valier.tweaks.planet.ValierEuropaChunkProvider;

/**
 * 2.10.0: with europaBiomes on (and the biomes made), Europa gets Valier's biomes on GalaxySpace's own ice crust ({@link ValierEuropaChunkProvider}), as
 * the Moon does ({@link MixinWorldProviderMoon}). Everything else about Europa is its world provider's, unchanged.
 */
@Mixin(value = galaxyspace.SolarSystem.moons.europa.dimension.WorldProviderEuropa.class, remap = false)
public abstract class MixinWorldProviderEuropa {

    @Inject(method = "getChunkProviderClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$terrain(CallbackInfoReturnable<Class<? extends IChunkProvider>> cir) {
        if (Planet.EUROPA.active()) cir.setReturnValue(ValierEuropaChunkProvider.class);
    }

    @Inject(method = "getWorldChunkManagerClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$biomes(CallbackInfoReturnable<Class<? extends WorldChunkManager>> cir) {
        if (Planet.EUROPA.active()) cir.setReturnValue(PlanetBiomeMap.Europa.class);
    }
}
