package com.valier.tweaks.mixin;

import net.minecraft.entity.player.EntityPlayerMP;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.valier.tweaks.space.SpaceInfusions;

import micdoodle8.mods.galacticraft.core.entities.player.GCPlayerHandler;
import micdoodle8.mods.galacticraft.core.entities.player.GCPlayerStats;

/** 2.7.0: Self: Thermal Hide of the planet's band counts as Galacticraft's thermal padding: the thermal level goes back to normal. */
@Mixin(value = GCPlayerHandler.class, remap = false)
public abstract class MixinGCPlayerHandlerThermal {

    @Shadow
    public abstract void normaliseThermalLevel(EntityPlayerMP player, GCPlayerStats playerStats, int increment);

    @Inject(method = "checkThermalStatus", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$thermalHide(EntityPlayerMP player, GCPlayerStats stats, CallbackInfo ci) {
        if (!SpaceInfusions.thermal(player)) return;
        stats.thermalLevelNormalising = true;
        normaliseThermalLevel(player, stats, 3);
        ci.cancel();
    }
}
