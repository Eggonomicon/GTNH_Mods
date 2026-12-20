package com.valier.tweaks.planet;

import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.registry.EntityRegistry;

/** 2.9.0: registers Mars', Phobos' and Deimos' peoples (2.10.0: and band I's) (both sides) and the event that settles them in their villages. */
public final class PlanetPeoples {

    private PlanetPeoples() {}

    public static void register(Object mod) {
        EntityRegistry.registerModEntity(EntityVerdani.class, "Verdani", 0, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityKobold.class, "Kobold", 1, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityGoblin.class, "Goblin", 2, mod, 80, 3, true);
        // 2.10.0: band I
        EntityRegistry.registerModEntity(EntitySaltdelver.class, "Saltdelver", 3, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityMerrow.class, "Merrow", 4, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityLodekin.class, "Lodekin", 5, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityHearthkin.class, "Hearthkin", 6, mod, 80, 3, true);
        // 2.11.0: band II (7 to 22 are the bosses', their minion and bolt)
        EntityRegistry.registerModEntity(EntitySlagborn.class, "Slagborn", 23, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityDuskling.class, "Duskling", 24, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityEmberkin.class, "Emberkin", 25, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityLanternfolk.class, "Lanternfolk", 26, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityGloamfolk.class, "Gloamfolk", 27, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityNixie.class, "Nixie", 28, mod, 80, 3, true);
        // 2.12.0: band III
        EntityRegistry.registerModEntity(EntityRimetroll.class, "Rimetroll", 29, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityDrakeling.class, "Drakeling", 30, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityMosskin.class, "Mosskin", 31, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityPrismfolk.class, "Prismfolk", 32, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntitySelkie.class, "Selkie", 33, mod, 80, 3, true);
        // 2.13.0: Amun-Ra
        EntityRegistry.registerModEntity(EntityThalwen.class, "Thalwen", 34, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityMireling.class, "Mireling", 35, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityGlasswright.class, "Glasswright", 36, mod, 80, 3, true);
        EntityRegistry.registerModEntity(EntityCoralkin.class, "Coralkin", 37, mod, 80, 3, true);
        MinecraftForge.EVENT_BUS.register(new PlanetVillages.Events());
    }
}
