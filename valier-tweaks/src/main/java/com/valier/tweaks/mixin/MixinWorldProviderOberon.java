package com.valier.tweaks.mixin;

import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.IChunkProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.planet.Planet;
import com.valier.tweaks.planet.PlanetBiomeMap;
import com.valier.tweaks.planet.ValierOberonChunkProvider;

/** 2.11.0: with oberonBiomes on (and the biomes made), Oberon makes its chunks with Valier's biome terrain and biome map, as Ganymede. */
@Mixin(value = galaxyspace.SolarSystem.moons.oberon.dimension.WorldProviderOberon.class, remap = false)
public abstract class MixinWorldProviderOberon {

    @Inject(method = "getChunkProviderClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$terrain(CallbackInfoReturnable<Class<? extends IChunkProvider>> cir) {
        if (Planet.OBERON.active()) cir.setReturnValue(ValierOberonChunkProvider.class);
    }

    @Inject(method = "getWorldChunkManagerClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$biomes(CallbackInfoReturnable<Class<? extends WorldChunkManager>> cir) {
        if (Planet.OBERON.active()) cir.setReturnValue(PlanetBiomeMap.Oberon.class);
    }
}
