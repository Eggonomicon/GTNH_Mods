package com.valier.tweaks.space;

import net.minecraft.entity.player.EntityPlayer;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import micdoodle8.mods.galacticraft.api.event.oxygen.GCCoreOxygenSuffocationEvent;

/** 2.7.0: Self: Void Lungs of the planet's band: Galacticraft's suffocation is called off (its HUD then shows air as fine). */
public final class SpaceEvents {

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void suffocate(GCCoreOxygenSuffocationEvent.Pre e) {
        if (e.entityLiving instanceof EntityPlayer && SpaceInfusions.breathes((EntityPlayer) e.entityLiving)) e.setCanceled(true);
    }
}
