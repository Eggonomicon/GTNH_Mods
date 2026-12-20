package com.valier.tweaks.mixin;

import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.IChunkProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.planet.Planet;
import com.valier.tweaks.planet.PlanetBiomeMap;
import com.valier.tweaks.planet.ValierRoss128baChunkProvider;

/** 2.11.0: with ross128baBiomes on (and the biomes made), Ross128ba makes its chunks with Valier's biome terrain and biome map, as Ganymede. */
@Mixin(value = bwcrossmod.galacticraft.planets.ross128ba.WorldProviderRoss128ba.class, remap = false)
public abstract class MixinWorldProviderRoss128ba {

    @Inject(method = "getChunkProviderClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$terrain(CallbackInfoReturnable<Class<? extends IChunkProvider>> cir) {
        if (Planet.ROSS128BA.active()) cir.setReturnValue(ValierRoss128baChunkProvider.class);
    }

    @Inject(method = "getWorldChunkManagerClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$biomes(CallbackInfoReturnable<Class<? extends WorldChunkManager>> cir) {
        if (Planet.ROSS128BA.active()) cir.setReturnValue(PlanetBiomeMap.Ross128ba.class);
    }
}
