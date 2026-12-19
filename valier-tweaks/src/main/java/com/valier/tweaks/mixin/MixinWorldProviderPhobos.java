package com.valier.tweaks.mixin;

import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.IChunkProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.planet.Planet;
import com.valier.tweaks.planet.PlanetBiomeMap;
import com.valier.tweaks.planet.ValierPhobosChunkProvider;

/**
 * 2.9.0: with phobosBiomes on (and the biomes made), Phobos makes its chunks with Valier's biome terrain and biome map, as
 * the Moon does ({@link MixinWorldProviderMoon}). Everything else about Phobos is its world provider's, unchanged.
 */
@Mixin(value = galaxyspace.SolarSystem.moons.phobos.dimension.WorldProviderPhobos.class, remap = false)
public abstract class MixinWorldProviderPhobos {

    @Inject(method = "getChunkProviderClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$terrain(CallbackInfoReturnable<Class<? extends IChunkProvider>> cir) {
        if (Planet.PHOBOS.active()) cir.setReturnValue(ValierPhobosChunkProvider.class);
    }

    @Inject(method = "getWorldChunkManagerClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$biomes(CallbackInfoReturnable<Class<? extends WorldChunkManager>> cir) {
        if (Planet.PHOBOS.active()) cir.setReturnValue(PlanetBiomeMap.Phobos.class);
    }
}
