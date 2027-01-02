package com.valier.tweaks.client;

import com.valier.tweaks.CommonProxy;
import com.valier.tweaks.pipe.BlockPipe;
import com.valier.tweaks.pipe.ContainerPipeFace;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.event.FMLInitializationEvent;

/** Players' computers (and single player): what only a client draws. */
public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(cpw.mods.fml.common.event.FMLPreInitializationEvent event) {
        super.preInit(event);
        com.valier.tweaks.client.art.ArtModel.load(); // 2.22.0: before the textures are stitched
        StandaloneLook.register();
    }

    @Override
    public void postInit(cpw.mods.fml.common.event.FMLPostInitializationEvent event) {
        super.postInit(event);
        StandaloneLook.apply();
        if (cpw.mods.fml.common.Loader.isModLoaded("NotEnoughItems")) StandaloneLook.Nei.hide();
    }

    @Override
    public void init(FMLInitializationEvent event) {
        BlockPipe.renderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new RenderPipe(BlockPipe.renderId));
        com.valier.tweaks.machine.BlockSoloMachine.renderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new RenderSoloMachine.InChunk());
        RenderGrandMachine grand = new RenderGrandMachine(); // 2.22.0
        com.valier.tweaks.machine.BlockGrandPart.renderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(grand);
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(com.valier.tweaks.machine.TileGrandMachine.class, grand);
        com.valier.tweaks.adn.BlockAdn.renderId = RenderingRegistry.getNextAvailableRenderId(); // 2.25.0
        RenderAdn networks = new RenderAdn();
        RenderingRegistry.registerBlockHandler(networks);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new FarGlassKey());
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(com.valier.tweaks.adn.TileAdn.class, networks);
        com.valier.tweaks.grid.BlockGrid.renderId = RenderingRegistry.getNextAvailableRenderId();
        RenderGrid grid = new RenderGrid(com.valier.tweaks.grid.BlockGrid.renderId);
        RenderingRegistry.registerBlockHandler(grid);
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(com.valier.tweaks.grid.TileGridController.class, grid);
        com.valier.tweaks.ModBlocks.arcaneRender = RenderingRegistry.getNextAvailableRenderId(); // 2.28.0: the Loot Spawner and the XP Crafter
        RenderingRegistry.registerBlockHandler(new RenderArcaneBlock());
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(com.valier.tweaks.LootSpawnerClientTile.class, new RenderArcaneBlock.Spawner());
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(com.valier.tweaks.TileXpCrafter.class, new RenderArcaneBlock.Crafter());
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(com.valier.tweaks.storage.TileSatchelDock.class, new RenderArcaneBlock.Dock());
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(com.valier.tweaks.storage.TileArcaneChest.class, new RenderArcaneBlock.Chest());
        com.valier.tweaks.ModBlocks.barrelRender = RenderingRegistry.getNextAvailableRenderId(); // the seals of the Arcane barrel look
        RenderingRegistry.registerBlockHandler(new RenderBarrelBlock());
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(com.valier.tweaks.storage.TileBarrel.class,
            new RenderBarrel()); // barrel labels
        RenderSkinnedItem skinned = new RenderSkinnedItem(); // 2.4.4: barrel and controller items in their skin
        net.minecraftforge.client.MinecraftForgeClient
            .registerItemRenderer(net.minecraft.item.Item.getItemFromBlock(com.valier.tweaks.ModBlocks.barrel), skinned);
        net.minecraftforge.client.MinecraftForgeClient
            .registerItemRenderer(net.minecraft.item.Item.getItemFromBlock(com.valier.tweaks.ModBlocks.barrelController), skinned);
        // 2.14.0: fluid and essentia barrels: their faces and their items in their skin
        RenderTankBarrel tanks = new RenderTankBarrel();
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(com.valier.tweaks.storage.TileFluidBarrel.class, tanks);
        net.minecraftforge.client.MinecraftForgeClient
            .registerItemRenderer(net.minecraft.item.Item.getItemFromBlock(com.valier.tweaks.ModBlocks.fluidBarrel), skinned);
        net.minecraftforge.client.MinecraftForgeClient // 2.15.0
            .registerItemRenderer(net.minecraft.item.Item.getItemFromBlock(com.valier.tweaks.ModBlocks.fluidController), skinned);
        if (com.valier.tweaks.ModBlocks.essentiaController != null) net.minecraftforge.client.MinecraftForgeClient
            .registerItemRenderer(net.minecraft.item.Item.getItemFromBlock(com.valier.tweaks.ModBlocks.essentiaController), skinned);
        if (com.valier.tweaks.ModBlocks.essentiaBarrel != null) {
            cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(com.valier.tweaks.storage.TileEssentiaBarrel.class, tanks);
            net.minecraftforge.client.MinecraftForgeClient
                .registerItemRenderer(net.minecraft.item.Item.getItemFromBlock(com.valier.tweaks.ModBlocks.essentiaBarrel), skinned);
        }
        cpw.mods.fml.client.registry.ClientRegistry // 2.18.0: the finished boiler, and the fuel makers' crystals
            .bindTileEntitySpecialRenderer(com.valier.tweaks.machine.TileArcaneBoiler.class, new RenderArcaneBoiler());
        cpw.mods.fml.client.registry.ClientRegistry // 2.19.0
            .bindTileEntitySpecialRenderer(com.valier.tweaks.machine.TileSteamMachine.class, new RenderSteamMachine());
        cpw.mods.fml.client.registry.ClientRegistry // 2.20.0: the single blocks' moving parts
            .bindTileEntitySpecialRenderer(com.valier.tweaks.machine.TileSoloMachine.class, new RenderSoloMachine());
        cpw.mods.fml.client.registry.ClientRegistry
            .bindTileEntitySpecialRenderer(com.valier.tweaks.machine.TileMagicSource.class, new RenderMagicSource());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new SatchelHud()); // sneak + wheel, the held satchel's slot
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new SkinHud()); // 2.4.4: sneak + wheel, a held barrel's look
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new ClientSpectator.Events()); // spectator: hello, no overlay
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new ClientSpectator.Ticks()); // spectator: through blocks
        if (cpw.mods.fml.common.Loader.isModLoaded("GalacticraftMars")) RenderPeople.register(); // 2.9.0: the planets' peoples
        if (cpw.mods.fml.common.Loader.isModLoaded("GalacticraftMars")) RenderBoss.register(); // 2.10.0: band I's bosses
        if (DevClient.ENABLED) DevClient.register();
        else if (DevClient.JOIN) DevClient.registerJoin();
        else if (DevSkins.ENABLED) DevSkins.register(); // 2.4.4: -PvalierDevClient=skins
        else if (DevEssence.ENABLED) DevEssence.register(); // 2.5.1: -PvalierDevClient=essence (Thaumcraft)
        else if (DevBiomes.ENABLED) DevBiomes.register(); // 2.8.0: -PvalierDevClient=biomes (biome colours)
        else if (DevBosses.ENABLED) DevBosses.register(); // 2.10.0: -PvalierDevClient=bosses (Galacticraft)
        else if (DevTanks.ENABLED) DevTanks.register(); // 2.14.0: -PvalierDevClient=tanks (fluid barrels)
        else if (DevControllers.ENABLED) DevControllers.register(); // 2.15.0: -PvalierDevClient=tankcontroller
        else if (DevConduits.ENABLED) DevConduits.register(); // 2.16.0: -PvalierDevClient=conduits
        else if (DevArcane.ENABLED) DevArcane.register(); // 2.28.0
        else if (DevMenus.ENABLED) DevMenus.register(); // 2.29.0: -PvalierDevClient=menus
        else if (DevGuide.ENABLED) DevGuide.register(); // 2.20.0: -PvalierDevClient=guide
        else if (DevSquare.ENABLED) DevSquare.register(); // 2.32.4: -PvalierDevClient=square (NEI)
        else if (DevTabs.ENABLED) DevTabs.register(); // 2.33.0: -PvalierDevClient=sidetabs (NEI)
        else if (DevStation.ENABLED) DevStation.register(); // 2.32.2: -PvalierDevClient=station (Tinkers', NEI)
        else if (DevAlone.ENABLED) DevAlone.register(); // 2.22.0: -PvalierDevClient=alone (no GregTech, on a server)
        else if (DevProgress.ENABLED) DevProgress.register(); // 2.23.0: -PvalierDevClient=progress
        else if (DevWiki.ENABLED) DevWiki.register(); // 2.26.0: -PvalierDevClient=wiki
        else if (DevBoiler.ENABLED) DevBoiler.register(); // 2.18.0: -PvalierDevClient=boiler
        GuideLengths.register(); // 2.20.0: the length slider in the guide (hold G)
        if (cpw.mods.fml.common.Loader.isModLoaded("NotEnoughItems")) NeiPipes.register(); // drag items into pipe filters
    }

    @Override
    public Object pipeGui(ContainerPipeFace container) {
        return new GuiPipeFace(container);
    }

    @Override
    public Object lootGui(com.valier.tweaks.LootMenu container) {
        return new GuiLootSpawner(container);
    }

    @Override
    public Object satchelGui(com.valier.tweaks.storage.SatchelMenu container) {
        return new GuiSatchel(container);
    }

    @Override
    public Object gridGui(com.valier.tweaks.grid.GridMenu container) {
        return new GuiGrid(container);
    }

    @Override
    public Object chestGui(com.valier.tweaks.storage.ChestMenu container) {
        return new GuiArcaneChest(container);
    }

    @Override
    public Object barrelGui(com.valier.tweaks.storage.BarrelMenu container) {
        return new GuiBarrel(container);
    }

    @Override
    public Object tankBarrelGui(com.valier.tweaks.storage.TankBarrelMenu container) {
        return new GuiTankBarrel(container);
    }

    @Override
    public Object tankControllerGui(com.valier.tweaks.storage.TankControllerMenu container) {
        return new GuiTankController(container);
    }

    @Override
    public Object boilerGui(com.valier.tweaks.machine.BoilerMenu container) {
        return new GuiArcaneBoiler(container);
    }

    @Override
    public Object soloGui(com.valier.tweaks.machine.SoloMenu container) {
        return new GuiSoloMachine(container);
    }

    @Override
    public Object steamGui(com.valier.tweaks.machine.SteamMenu container) {
        return new GuiSteamMachine(container);
    }

    @Override
    public Object sourceGui(com.valier.tweaks.machine.SourceMenu container) {
        return new GuiMagicSource(container);
    }

    @Override
    public void starCalled(com.valier.tweaks.machine.TileGrandMachine hall) {
        HallFx.heard(hall);
    }

    @Override
    public void machineTick(com.valier.tweaks.machine.TileMachine machine) {
        if (machine instanceof com.valier.tweaks.machine.TileArcaneBoiler) RenderArcaneBoiler.tick((com.valier.tweaks.machine.TileArcaneBoiler) machine);
        else if (machine instanceof com.valier.tweaks.machine.TileSteamMachine) RenderSteamMachine.tick((com.valier.tweaks.machine.TileSteamMachine) machine);
        else if (machine instanceof com.valier.tweaks.machine.TileSoloMachine) RenderSoloMachine.tick((com.valier.tweaks.machine.TileSoloMachine) machine);
    }

    @Override
    public void sourceTick(com.valier.tweaks.machine.TileMagicSource source) {
        RenderMagicSource.tick(source);
    }

    @Override
    public Object adnGui(net.minecraft.inventory.Container c) {
        if (c instanceof com.valier.tweaks.adn.FarMenu) return new GuiFar((com.valier.tweaks.adn.FarMenu) c);
        if (c instanceof com.valier.tweaks.adn.EnvoyMenu) return new GuiEnvoy((com.valier.tweaks.adn.EnvoyMenu) c);
        return c instanceof com.valier.tweaks.adn.GlassMenu ? new GuiGlass((com.valier.tweaks.adn.GlassMenu) c) : new GuiAdn((com.valier.tweaks.adn.AdnMenu) c);
    }

    @Override
    public Object barrelControllerGui(com.valier.tweaks.storage.BarrelControllerMenu container) {
        return new GuiBarrelController(container);
    }
}
