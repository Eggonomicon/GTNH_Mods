package com.valier.tweaks.planet;

import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.registry.EntityRegistry;

/** 2.9.0: registers Mars', Phobos' and Deimos' peoples (both sides) and the event that settles them in their villages. */
public final class PlanetPeoples {

    private PlanetPeoples() {}

    public static void register(Object mod) {
        EntityRegistry.registerModEntity(EntityVerdani.class, "Verdani", 0, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityKobold.class, "Kobold", 1, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityGoblin.class, "Goblin", 2, mod, 80, 3, true);
        MinecraftForge.EVENT_BUS.register(new PlanetVillages.Events());
    }
}
