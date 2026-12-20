package com.valier.tweaks.mixin;

import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.IChunkProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.planet.Planet;
import com.valier.tweaks.planet.PlanetBiomeMap;
import com.valier.tweaks.planet.ValierPlutoChunkProvider;

/** 2.12.0: with plutoBiomes on (and the biomes made), Pluto makes its chunks with Valier's biome terrain and biome map. */
@Mixin(value = galaxyspace.SolarSystem.planets.pluto.dimension.WorldProviderPluto.class, remap = false)
public abstract class MixinWorldProviderPluto {

    @Inject(method = "getChunkProviderClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$terrain(CallbackInfoReturnable<Class<? extends IChunkProvider>> cir) {
        if (Planet.PLUTO.active()) cir.setReturnValue(ValierPlutoChunkProvider.class);
    }

    @Inject(method = "getWorldChunkManagerClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$biomes(CallbackInfoReturnable<Class<? extends WorldChunkManager>> cir) {
        if (Planet.PLUTO.active()) cir.setReturnValue(PlanetBiomeMap.Pluto.class);
    }
}
