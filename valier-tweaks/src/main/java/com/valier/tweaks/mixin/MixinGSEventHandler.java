package com.valier.tweaks.mixin;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingEvent;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.valier.tweaks.space.SpaceInfusions;

import galaxyspace.core.handler.GSEventHandler;
import galaxyspace.core.handler.GSSpaceSuitHandler;

/**
 * 2.7.0: GalaxySpace's planet hazards. Self: Star Skin (II and up, and the planet's band) counts as a full space suit
 * against atmospheric pressure; Star Skin III stops solar radiation (which GalaxySpace otherwise stops with tier-2
 * thermal padding); Self: Thermal Hide II and up counts as tier-2 thermal padding everywhere else it is asked.
 */
@Mixin(value = GSEventHandler.class, remap = false)
public abstract class MixinGSEventHandler {

    @Redirect(method = "onEntityUpdate", at = @At(value = "INVOKE",
        target = "Lgalaxyspace/core/handler/GSSpaceSuitHandler;getSpaceSuitCount(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)I"))
    private int valiertweaks$starSkinPressure(ItemStack a, ItemStack b, ItemStack c, ItemStack d, LivingEvent.LivingUpdateEvent e) {
        if (e.entityLiving instanceof EntityPlayer && SpaceInfusions.pressure((EntityPlayer) e.entityLiving)) return 4;
        return GSSpaceSuitHandler.getSpaceSuitCount(a, b, c, d);
    }

    @Redirect(method = "onEntityUpdate", at = @At(value = "INVOKE",
        target = "Lgalaxyspace/core/handler/GSEventHandler;getTier2ThermalArmor(Lnet/minecraft/entity/player/EntityPlayerMP;)Z"))
    private boolean valiertweaks$thermalHideTier2(EntityPlayerMP p) {
        return GSEventHandler.getTier2ThermalArmor(p) || SpaceInfusions.thermalTier2(p);
    }

    @Redirect(method = "doRadiatoinForEntity", at = @At(value = "INVOKE",
        target = "Lgalaxyspace/core/handler/GSEventHandler;getTier2ThermalArmor(Lnet/minecraft/entity/player/EntityPlayerMP;)Z"))
    private boolean valiertweaks$starSkinRadiation(EntityPlayerMP p, World w, EntityLivingBase en) {
        return GSEventHandler.getTier2ThermalArmor(p) || SpaceInfusions.radiation(p);
    }
}
