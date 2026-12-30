package com.valier.tweaks;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.World;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.event.world.WorldEvent;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * 2.25.0: no wild animals in Personal Space dimensions: farm animals, squid and other water creatures, bats. The game's
 * spawner is told to skip its peaceful kinds there, so it doesn't look for places either, and new land comes without
 * its herds. Bred animals, spawn eggs, spawners and animals brought in stay as they are; so do hostile mobs.
 */
public final class PdimAnimals {

    private static final Field PEACEFUL = ReflectionHelper.findField(World.class, "spawnPeacefulMobs", "field_72992_H");
    private final List<World> personal = new ArrayList<>();
    private boolean was = true;

    /** Whether the world's own spawner looks for animals. */
    static boolean spawns(World world) {
        try {
            return PEACEFUL.getBoolean(world);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    static void set(World world, boolean on) {
        try {
            if (PEACEFUL.getBoolean(world) != on) PEACEFUL.setBoolean(world, on);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    @SubscribeEvent
    public void onLoad(WorldEvent.Load e) {
        if (!e.world.isRemote && PeacefulDims.isPersonal(e.world) && !personal.contains(e.world)) personal.add(e.world);
    }

    @SubscribeEvent
    public void onUnload(WorldEvent.Unload e) {
        personal.remove(e.world);
    }

    /** Every tick, before the worlds': the game switches it back on in all worlds whenever one loads or the difficulty is set. */
    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.START) return;
        boolean no = TweaksConfig.pdimNoAnimals;
        if (!no && !was) return;
        was = no;
        for (int i = 0; i < personal.size(); i++) set(personal.get(i), !no);
    }

    /** New land's herds. */
    @SubscribeEvent
    public void onPopulate(PopulateChunkEvent.Populate e) {
        if (e.type == PopulateChunkEvent.Populate.EventType.ANIMALS && TweaksConfig.pdimNoAnimals && PeacefulDims.isPersonal(e.world)) e.setResult(Event.Result.DENY);
    }
}
