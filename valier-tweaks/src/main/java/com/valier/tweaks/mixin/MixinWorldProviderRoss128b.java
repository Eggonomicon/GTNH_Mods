package com.valier.tweaks.mixin;

import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.IChunkProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.planet.Planet;
import com.valier.tweaks.planet.PlanetRoss;

/**
 * 2.10.0: with ross128bBiomes on (and the biomes made), Ross 128 b's new chunks get its six new biomes in a share of
 * the vanilla map, and its generator adds the Hearthkin's villages ({@link PlanetRoss}). Its terrain, ruins, remaps and
 * everything else stay BartWorks'. Not Ross 128 ba: that is its own provider, never touched here.
 */
@Mixin(value = bwcrossmod.galacticraft.planets.ross128b.WorldProviderRoss128b.class, remap = false)
public abstract class MixinWorldProviderRoss128b {

    @Inject(method = "getChunkProviderClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$terrain(CallbackInfoReturnable<Class<? extends IChunkProvider>> cir) {
        if (Planet.ROSS128B.active()) cir.setReturnValue(PlanetRoss.Provider.class);
    }

    @Inject(method = "getWorldChunkManagerClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$biomes(CallbackInfoReturnable<Class<? extends WorldChunkManager>> cir) {
        if (Planet.ROSS128B.active()) cir.setReturnValue(PlanetRoss.Manager.class);
    }
}
