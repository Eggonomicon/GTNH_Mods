package com.valier.tweaks;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import com.valier.tweaks.pipe.PipeGui;

import cpw.mods.fml.common.network.IGuiHandler;

/** Opens Valier's menus: pipe faces (ids 10 to 16, {@link PipeGui}), loot spawners ({@value #LOOT}), barrels ({@value #BARREL}). */
public final class ValierGui implements IGuiHandler {

    public static final int LOOT = 20, BARREL = 21, SATCHEL = 22, GRID = 23, BARREL_CONTROLLER = 24, TANK_BARREL = 25,
        TANK_CONTROLLER = 26, BOILER = 27, MAGIC_SOURCE = 28, STEAM_MACHINE = 29, SOLO_MACHINE = 30, ADN = 31;
    /** 2.25.0: what lies in slot x of the inventory is looked into: a Far Glass or a folio. */
    public static final int HAND = 32;
    /** 2.26.0: how the Far Glass in slot x of the inventory is set. */
    public static final int FAR = 33;
    /** 2.28.0: an Arcane Compressed Chest. */
    public static final int CHEST = 34;

    private final PipeGui pipes = new PipeGui();

    /** A Satchel or Flask menu: x is the inventory slot holding it (the hand's). */
    private static boolean satchel(EntityPlayer player, int slot) {
        return slot >= 0 && slot < 9 && com.valier.tweaks.storage.SatchelInventory.of(player.inventory.getStackInSlot(slot)) != null;
    }

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == LOOT) return LootMenu.server(player, world, x, y, z);
        if (id == BARREL) return com.valier.tweaks.storage.BarrelMenu.server(player, world, x, y, z);
        if (id == BARREL_CONTROLLER) return com.valier.tweaks.storage.BarrelControllerMenu.server(player, world, x, y, z);
        if (id == TANK_BARREL) return com.valier.tweaks.storage.TankBarrelMenu.server(player, world, x, y, z);
        if (id == TANK_CONTROLLER) return com.valier.tweaks.storage.TankControllerMenu.server(player, world, x, y, z);
        if (id == BOILER) return com.valier.tweaks.machine.BoilerMenu.server(player, world, x, y, z);
        if (id == STEAM_MACHINE) return com.valier.tweaks.machine.SteamMenu.server(player, world, x, y, z);
        if (id == SOLO_MACHINE) return com.valier.tweaks.machine.SoloMenu.server(player, world, x, y, z);
        if (id == MAGIC_SOURCE) return com.valier.tweaks.machine.SourceMenu.server(player, world, x, y, z);
        if (id == CHEST) return com.valier.tweaks.storage.ChestMenu.server(player, world, x, y, z);
        if (id == GRID) return com.valier.tweaks.grid.GridMenu.server(player, world, x, y, z);
        if (id == ADN) return com.valier.tweaks.adn.AdnMenu.server(player, world, x, y, z);
        if (id == HAND) return com.valier.tweaks.adn.GlassMenu.open(player, x);
        if (id == FAR) return com.valier.tweaks.adn.FarMenu.open(player, x);
        if (id == SATCHEL) return satchel(player, x) ? new com.valier.tweaks.storage.SatchelMenu(player, x) : null;
        return pipes.getServerGuiElement(id, player, world, x, y, z);
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == LOOT) return ValierTweaks.proxy.lootGui(LootMenu.client(player, world, x, y, z));
        if (id == BARREL) return ValierTweaks.proxy.barrelGui(com.valier.tweaks.storage.BarrelMenu.client(player, world, x, y, z));
        if (id == BARREL_CONTROLLER) return ValierTweaks.proxy
            .barrelControllerGui(com.valier.tweaks.storage.BarrelControllerMenu.client(player, world, x, y, z));
        if (id == TANK_BARREL) return ValierTweaks.proxy.tankBarrelGui(com.valier.tweaks.storage.TankBarrelMenu.client(player, world, x, y, z));
        if (id == TANK_CONTROLLER)
            return ValierTweaks.proxy.tankControllerGui(com.valier.tweaks.storage.TankControllerMenu.client(player, world, x, y, z));
        if (id == BOILER) return ValierTweaks.proxy.boilerGui(com.valier.tweaks.machine.BoilerMenu.client(player, world, x, y, z));
        if (id == STEAM_MACHINE) return ValierTweaks.proxy.steamGui(com.valier.tweaks.machine.SteamMenu.client(player, world, x, y, z));
        if (id == SOLO_MACHINE) return ValierTweaks.proxy.soloGui(com.valier.tweaks.machine.SoloMenu.client(player, world, x, y, z));
        if (id == MAGIC_SOURCE) return ValierTweaks.proxy.sourceGui(com.valier.tweaks.machine.SourceMenu.client(player, world, x, y, z));
        if (id == CHEST) return ValierTweaks.proxy.chestGui(com.valier.tweaks.storage.ChestMenu.client(player, world, x, y, z));
        if (id == GRID) return ValierTweaks.proxy.gridGui(com.valier.tweaks.grid.GridMenu.client(player, world, x, y, z));
        if (id == ADN) return ValierTweaks.proxy.adnGui(com.valier.tweaks.adn.AdnMenu.client(player, world, x, y, z));
        if (id == HAND) return ValierTweaks.proxy.adnGui(com.valier.tweaks.adn.GlassMenu.hand(player, x));
        if (id == FAR) return ValierTweaks.proxy.adnGui(new com.valier.tweaks.adn.FarMenu(player, x));
        if (id == SATCHEL) return satchel(player, x) ? ValierTweaks.proxy.satchelGui(new com.valier.tweaks.storage.SatchelMenu(player, x)) : null;
        return pipes.getClientGuiElement(id, player, world, x, y, z);
    }
}
