package com.valier.tweaks;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/**
 * What only one side does (FML picks this on a dedicated server, {@code client.ClientProxy} on players' computers).
 * Everything both sides need stays in {@link ValierTweaks}.
 */
public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {}

    public void init(FMLInitializationEvent event) {}

    public void postInit(FMLPostInitializationEvent event) {}

    /** A pipe face's menu screen (players' computers only). */
    public Object pipeGui(com.valier.tweaks.pipe.ContainerPipeFace container) {
        return null;
    }

    /** A loot spawner's menu screen (players' computers only). */
    public Object lootGui(LootMenu container) {
        return null;
    }

    /** A Satchel's or Flask's menu screen (players' computers only). */
    public Object satchelGui(com.valier.tweaks.storage.SatchelMenu container) {
        return null;
    }

    /** A Grid block's menu screen (players' computers only). */
    public Object gridGui(com.valier.tweaks.grid.GridMenu container) {
        return null;
    }

    /** A barrel's menu screen (players' computers only). */
    public Object chestGui(com.valier.tweaks.storage.ChestMenu container) {
        return null;
    }

    public Object barrelGui(com.valier.tweaks.storage.BarrelMenu container) {
        return null;
    }

    /** 2.14.0: a fluid or essentia barrel's menu screen (players' computers only). */
    public Object tankBarrelGui(com.valier.tweaks.storage.TankBarrelMenu container) {
        return null;
    }

    public Object tankControllerGui(com.valier.tweaks.storage.TankControllerMenu container) {
        return null;
    }

    /** 2.18.0: the Arcane Boiler's, and the Ember Well's and Aetheric Condenser's menu screens. */
    public Object boilerGui(com.valier.tweaks.machine.BoilerMenu container) {
        return null;
    }

    /** 2.19.0: the steam machines'. */
    public Object soloGui(com.valier.tweaks.machine.SoloMenu container) {
        return null;
    }

    public Object steamGui(com.valier.tweaks.machine.SteamMenu container) {
        return null;
    }

    public Object sourceGui(com.valier.tweaks.machine.SourceMenu container) {
        return null;
    }

    /** 2.18.0: a tick of a boiler or a fuel maker on a player's computer: smoke and sparks. */
    public void machineTick(com.valier.tweaks.machine.TileMachine machine) {}

    /** 2.26.0: a star was called down to it, or someone went up in it. */
    public void starCalled(com.valier.tweaks.machine.TileGrandMachine hall) {}

    public void sourceTick(com.valier.tweaks.machine.TileMagicSource source) {}

    /** 2.25.0: the menus of an Arcane Dimensional Network. */
    public Object adnGui(net.minecraft.inventory.Container container) {
        return null;
    }

    /** A Barrel Controller's menu screen (players' computers only). */
    public Object barrelControllerGui(com.valier.tweaks.storage.BarrelControllerMenu container) {
        return null;
    }
}
