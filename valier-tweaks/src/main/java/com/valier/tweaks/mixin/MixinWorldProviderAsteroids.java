package com.valier.tweaks.mixin;

import net.minecraft.world.chunk.IChunkProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.TweaksConfig;
import com.valier.tweaks.planet.ValierAsteroidsChunkProvider;

/**
 * 2.10.0: with asteroidKinds on, the Asteroids' rocks get kinds and Kobold drift-camps ({@link ValierAsteroidsChunkProvider});
 * Galacticraft still makes every rock. Its biome map is unchanged. The Kuiper Belt and the Mehen Belt have their own
 * providers (overriding this method), so this never reaches them.
 */
@Mixin(value = micdoodle8.mods.galacticraft.planets.asteroids.dimension.WorldProviderAsteroids.class, remap = false)
public abstract class MixinWorldProviderAsteroids {

    @Inject(method = "getChunkProviderClass", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$kinds(CallbackInfoReturnable<Class<? extends IChunkProvider>> cir) {
        if (TweaksConfig.asteroidKinds && ((Object) this).getClass() == micdoodle8.mods.galacticraft.planets.asteroids.dimension.WorldProviderAsteroids.class)
            cir.setReturnValue(ValierAsteroidsChunkProvider.class);
    }
}
