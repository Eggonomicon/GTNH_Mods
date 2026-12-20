package com.valier.tweaks.mixin;

import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.IChunkProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.planet.Planet;
import com.valier.tweaks.planet.PlanetBiomeMap;
import com.valier.tweaks.planet.ValierHorusChunkProvider;

/**
 * 2.13.0: with horusBiomes on, Horus gets its biomes and terrain ({@link ValierHorusChunkProvider}, which keeps Amun-Ra's own generators,
 * ores and mobs). Amun-Ra's shared chunk manager (whose biome is Galacticraft's orbit biome, also space stations') is not touched; this
 * world just uses ours.
 */
@Mixin(value = de.katzenpapst.amunra.world.horus.HorusWorldProvider.class, remap = false)
public abstract class MixinWorldProviderHorus {

    @Inject(method = "getChunkProviderClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$terrain(CallbackInfoReturnable<Class<? extends IChunkProvider>> cir) {
        if (Planet.HORUS.active()) cir.setReturnValue(ValierHorusChunkProvider.class);
    }

    @Inject(method = "getWorldChunkManagerClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$biomes(CallbackInfoReturnable<Class<? extends WorldChunkManager>> cir) {
        if (Planet.HORUS.active()) cir.setReturnValue(PlanetBiomeMap.Horus.class);
    }
}
