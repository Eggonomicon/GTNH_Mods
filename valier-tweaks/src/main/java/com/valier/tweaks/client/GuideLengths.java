package com.valier.tweaks.client;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Collections;

import com.gtnewhorizon.structurelib.alignment.constructable.IConstructable;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.machine.Shape;
import com.valier.tweaks.machine.SteamKind;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * 2.20.0: tells the in-game guide (hold G) how long our multiblocks can be, so its picture gets a length slider. The guide
 * finds that out by itself, but the versions in the pack don't fit each other (GuideNH 1.3.60 calls a method that
 * BlockRenderer6343 1.4.25 has with another argument), so it gives up on every mod's machines but GregTech's. By name, as
 * both are optional: without them, or in other versions, there is just no slider.
 */
public final class GuideLengths {

    private int wait;

    static void register() {
        if (Loader.isModLoaded("guidenh") && Loader.isModLoaded("blockrenderer6343") && Loader.isModLoaded("structurelib")) FMLCommonHandler.instance()
            .bus()
            .register(new GuideLengths());
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++wait % 20 != 0) return;
        boolean done = wait > 20 * 600;
        try {
            done |= tell();
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            ValierTweaks.LOG.info("The guide shows our multiblocks without a length slider: {}", e.toString());
            done = true;
        }
        if (done) FMLCommonHandler.instance()
            .bus()
            .unregister(this);
    }

    /** False while the guide is still looking through the structures. */
    private static boolean tell() throws ReflectiveOperationException {
        Class<?> cache = Class.forName("com.hfstudio.guidenh.guide.scene.preview.StructureLibDefinitionCache"), data = Class.forName("blockrenderer6343.client.utils.ConstructableData");
        Object all = cache.getMethod("getInstance")
            .invoke(null);
        Method find = cache.getMethod("findConstructable", String.class), add = data.getMethod("addConstructableData", IConstructable.class, data);
        int n = Shape.MAX - Shape.MIN + 1;
        for (int i = -1; i < SteamKind.ALL.length; i++) {
            Object c = find.invoke(all, i < 0 ? "valiertweaks:arcane_boiler" : "valiertweaks:steam_machine:" + i);
            if (c == null) return false;
            Object d = data.getConstructor()
                .newInstance();
            data.getMethod("setMaxTier", int.class, Collection.class)
                .invoke(d, n, Collections.emptySet());
            add.invoke(null, c, d);
        }
        return true;
    }
}
