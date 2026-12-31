package com.valier.tweaks;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * This mod's blocks (since 2.0.0). Registered on both sides whatever the settings say: Forge refuses a player whose
 * blocks don't match the server's.
 */
public final class ModBlocks {

    public static ValierTab tab;
    /** 2.28.0: how barrels, and the Loot Spawner and XP Crafter, are drawn: set on players' computers only (0: a plain cube). */
    public static int barrelRender, arcaneRender;
    public static BlockLootSpawner lootSpawner;
    public static BlockXpCrafter xpCrafter;
    public static com.valier.tweaks.pipe.BlockPipe itemPipe, fluidPipe, essentiaPipe; // essentia: 2.8.0
    public static com.valier.tweaks.pipe.BlockConduit conduit; // 2.16.0
    public static com.valier.tweaks.pipe.ItemPipeConfigurator pipeConfigurator;
    public static com.valier.tweaks.storage.BlockBarrel barrel;
    public static com.valier.tweaks.storage.ItemBarrelUpgrade barrelUpgrade;
    public static com.valier.tweaks.storage.BlockBarrelController barrelController;
    /** 2.25.0: the Arcane Dimensional Network. */
    public static com.valier.tweaks.adn.BlockAdn adn;
    public static com.valier.tweaks.adn.ItemFolio folio;
    public static com.valier.tweaks.adn.ItemThread thread;
    public static com.valier.tweaks.adn.ItemFarGlass farGlass;
    /** 2.14.0; the essentia barrel only with Thaumcraft (else null). */
    public static com.valier.tweaks.storage.BlockTankBarrel fluidBarrel, essentiaBarrel;
    /** 2.15.0; the essentia controller only with Thaumcraft (else null). */
    public static com.valier.tweaks.storage.BlockTankController fluidController, essentiaController;
    /** 2.18.0: the Arcane Boiler, the blocks Valier machines are built of, and the Ember Well and Aetheric Condenser. */
    public static com.valier.tweaks.machine.BlockArcaneBoiler arcaneBoiler;
    public static com.valier.tweaks.machine.BlockSteamMachine steamMachine;
    /** 2.20.0: the single block machines, sixteen to a block; and what raises their voltage. */
    public static com.valier.tweaks.machine.BlockSoloMachine[] soloMachines;
    /** 2.22.0: the large machines' controllers; what they are built of; their hatches. */
    public static com.valier.tweaks.machine.BlockGrandMachine[] grandMachines;
    public static com.valier.tweaks.machine.BlockGrandPart grandPart, grandHatch;
    public static net.minecraft.item.Item voltageCore;
    public static com.valier.tweaks.machine.BlockMachinePart machinePart;
    public static com.valier.tweaks.machine.BlockMagicSource magicSource;
    public static com.valier.tweaks.storage.ItemSatchel satchel, flask;
    public static com.valier.tweaks.storage.ItemSatchelUpgrade satchelUpgrade;
    public static com.valier.tweaks.storage.BlockSatchelDock satchelDock;
    public static com.valier.tweaks.storage.BlockArcaneChest arcaneChest; // 2.28.0
    public static com.valier.tweaks.grid.BlockGrid gridPlug, gridPoint, gridCell, gridController;
    // 2.6.0: the Moon biomes' blocks
    public static com.valier.tweaks.moon.BlockMoonDeco mareSoil, lunarMoss, impactGlass, starglass, alienGrass, silverPlanks,
        silverLeaves, glowcapStem, glowcapCap, starbloom, alienFern, frostFern, moonReeds, glowVine, silverSapling;
    public static com.valier.tweaks.moon.BlockSilverwoodLog silverLog;
    public static com.valier.tweaks.moon.BlockFloatingPad floatingPad;
    public static com.valier.tweaks.thaum.ItemAspectPrism aspectPrism; // 2.8.0

    private ModBlocks() {}

    private static com.valier.tweaks.grid.BlockGrid grid(int kind, String name) {
        com.valier.tweaks.grid.BlockGrid b = new com.valier.tweaks.grid.BlockGrid(kind);
        b.setCreativeTab(tab);
        GameRegistry.registerBlock(b, com.valier.tweaks.grid.ItemBlockGrid.class, name);
        return b;
    }

    private static com.valier.tweaks.moon.BlockMoonDeco moon(int kind) {
        com.valier.tweaks.moon.BlockMoonDeco b = new com.valier.tweaks.moon.BlockMoonDeco(kind);
        b.setCreativeTab(tab);
        GameRegistry.registerBlock(b, com.valier.tweaks.moon.BlockMoonDeco.NAMES[kind]);
        return b;
    }

    static void register() {
        tab = new ValierTab();
        lootSpawner = new BlockLootSpawner();
        lootSpawner.setCreativeTab(tab);
        GameRegistry.registerBlock(lootSpawner, ItemBlockLootSpawner.class, "loot_spawner");
        // The server's tile; clients get a plain spawner tile that draws the mob (BlockLootSpawner#createNewTileEntity).
        GameRegistry.registerTileEntity(LootSpawnerTile.class, ValierTweaks.MODID + ".LootSpawner");
        GameRegistry.registerTileEntity(LootSpawnerClientTile.class, ValierTweaks.MODID + ".LootSpawnerClient");
        xpCrafter = new BlockXpCrafter();
        xpCrafter.setCreativeTab(tab);
        GameRegistry.registerBlock(xpCrafter, ItemBlockXpCrafter.class, "xp_crafter");
        GameRegistry.registerTileEntity(TileXpCrafter.class, ValierTweaks.MODID + ".XpCrafter");
        itemPipe = new com.valier.tweaks.pipe.BlockPipe(com.valier.tweaks.pipe.PipeKind.ITEM);
        fluidPipe = new com.valier.tweaks.pipe.BlockPipe(com.valier.tweaks.pipe.PipeKind.FLUID);
        itemPipe.setCreativeTab(tab);
        fluidPipe.setCreativeTab(tab);
        GameRegistry.registerBlock(itemPipe, com.valier.tweaks.pipe.ItemBlockPipe.class, "item_pipe");
        GameRegistry.registerBlock(fluidPipe, com.valier.tweaks.pipe.ItemBlockPipe.class, "fluid_pipe");
        essentiaPipe = new com.valier.tweaks.pipe.BlockPipe(com.valier.tweaks.pipe.PipeKind.ESSENTIA); // 2.8.0: Essentia Tubes
        essentiaPipe.setCreativeTab(tab);
        GameRegistry.registerBlock(essentiaPipe, com.valier.tweaks.pipe.ItemBlockPipe.class, "essentia_pipe");
        GameRegistry.registerTileEntity(com.valier.tweaks.pipe.TilePipe.class, ValierTweaks.MODID + ".Pipe");
        conduit = new com.valier.tweaks.pipe.BlockConduit(); // 2.16.0: Valier Conduits and the Universal Pipe
        conduit.setCreativeTab(tab);
        GameRegistry.registerBlock(conduit, com.valier.tweaks.pipe.ItemBlockConduit.class, "conduit");
        GameRegistry.registerTileEntity(com.valier.tweaks.pipe.TileConduit.class, ValierTweaks.MODID + ".Conduit");
        pipeConfigurator = new com.valier.tweaks.pipe.ItemPipeConfigurator();
        pipeConfigurator.setCreativeTab(tab);
        GameRegistry.registerItem(pipeConfigurator, "pipe_configurator");
        barrel = new com.valier.tweaks.storage.BlockBarrel(); // 2.3.0
        barrel.setCreativeTab(tab);
        GameRegistry.registerBlock(barrel, com.valier.tweaks.storage.ItemBlockBarrel.class, "barrel");
        GameRegistry.registerTileEntity(com.valier.tweaks.storage.TileBarrel.class, ValierTweaks.MODID + ".Barrel");
        barrelController = new com.valier.tweaks.storage.BlockBarrelController(); // 2.4.0
        barrelController.setCreativeTab(tab);
        GameRegistry.registerBlock(barrelController, com.valier.tweaks.storage.ItemBlockBarrelController.class, "barrel_controller");
        GameRegistry.registerTileEntity(com.valier.tweaks.storage.TileBarrelController.class, ValierTweaks.MODID + ".BarrelController");
        fluidBarrel = new com.valier.tweaks.storage.BlockTankBarrel(com.valier.tweaks.storage.BlockTankBarrel.FLUID); // 2.14.0
        fluidBarrel.setCreativeTab(tab);
        GameRegistry.registerBlock(fluidBarrel, com.valier.tweaks.storage.ItemBlockTankBarrel.class, "fluid_barrel");
        GameRegistry.registerTileEntity(com.valier.tweaks.storage.TileFluidBarrel.class, ValierTweaks.MODID + ".FluidBarrel");
        if (cpw.mods.fml.common.Loader.isModLoaded("Thaumcraft")) {
            essentiaBarrel = new com.valier.tweaks.storage.BlockTankBarrel(com.valier.tweaks.storage.BlockTankBarrel.ESSENTIA);
            essentiaBarrel.setCreativeTab(tab);
            GameRegistry.registerBlock(essentiaBarrel, com.valier.tweaks.storage.ItemBlockTankBarrel.class, "essentia_barrel");
            GameRegistry.registerTileEntity(com.valier.tweaks.storage.TileEssentiaBarrel.class, ValierTweaks.MODID + ".EssentiaBarrel");
        }
        fluidController = new com.valier.tweaks.storage.BlockTankController(com.valier.tweaks.storage.BlockTankBarrel.FLUID); // 2.15.0
        fluidController.setCreativeTab(tab);
        GameRegistry.registerBlock(fluidController, com.valier.tweaks.storage.ItemBlockBarrelController.class, "fluid_controller");
        GameRegistry.registerTileEntity(com.valier.tweaks.storage.TileFluidController.class, ValierTweaks.MODID + ".FluidController");
        if (essentiaBarrel != null) {
            essentiaController = new com.valier.tweaks.storage.BlockTankController(com.valier.tweaks.storage.BlockTankBarrel.ESSENTIA);
            essentiaController.setCreativeTab(tab);
            GameRegistry.registerBlock(essentiaController, com.valier.tweaks.storage.ItemBlockBarrelController.class, "essentia_controller");
            GameRegistry.registerTileEntity(com.valier.tweaks.storage.TileEssentiaController.class,
                ValierTweaks.MODID + ".EssentiaController");
        }
        adn = new com.valier.tweaks.adn.BlockAdn(); // 2.25.0
        adn.setCreativeTab(tab);
        GameRegistry.registerBlock(adn, com.valier.tweaks.adn.BlockAdn.Items.class, "adn");
        GameRegistry.registerTileEntity(com.valier.tweaks.adn.TileLoom.class, ValierTweaks.MODID + ".AstralLoom");
        GameRegistry.registerTileEntity(com.valier.tweaks.adn.TileVault.class, ValierTweaks.MODID + ".FolioVault");
        GameRegistry.registerTileEntity(com.valier.tweaks.adn.TileGlass.class, ValierTweaks.MODID + ".ScryingGlass");
        GameRegistry.registerTileEntity(com.valier.tweaks.adn.TileEnvoy.class, ValierTweaks.MODID + ".ArcaneEnvoy");
        GameRegistry.registerTileEntity(com.valier.tweaks.adn.TileBridge.class, ValierTweaks.MODID + ".AstralBridge");
        thread = new com.valier.tweaks.adn.ItemThread();
        thread.setCreativeTab(tab);
        GameRegistry.registerItem(thread, "astral_thread");
        farGlass = new com.valier.tweaks.adn.ItemFarGlass();
        farGlass.setCreativeTab(tab);
        GameRegistry.registerItem(farGlass, "far_glass");
        GameRegistry.registerTileEntity(com.valier.tweaks.adn.TileSentinel.class, ValierTweaks.MODID + ".AstralSentinel");
        GameRegistry.registerTileEntity(com.valier.tweaks.adn.TileGate.class, ValierTweaks.MODID + ".AstralGate");
        GameRegistry.registerTileEntity(com.valier.tweaks.adn.TileLarder.class, ValierTweaks.MODID + ".AstralLarder"); // 2.26.0
        folio = new com.valier.tweaks.adn.ItemFolio();
        folio.setCreativeTab(tab);
        GameRegistry.registerItem(folio, "folio");
        arcaneBoiler = new com.valier.tweaks.machine.BlockArcaneBoiler(); // 2.18.0
        arcaneBoiler.setCreativeTab(tab);
        GameRegistry.registerBlock(arcaneBoiler, com.valier.tweaks.machine.ItemBlockMagic.class, "arcane_boiler");
        GameRegistry.registerTileEntity(com.valier.tweaks.machine.TileArcaneBoiler.class, ValierTweaks.MODID + ".ArcaneBoiler");
        steamMachine = new com.valier.tweaks.machine.BlockSteamMachine(); // 2.19.0
        steamMachine.setCreativeTab(tab);
        GameRegistry.registerBlock(steamMachine, com.valier.tweaks.machine.ItemBlockSteamMachine.class, "steam_machine");
        GameRegistry.registerTileEntity(com.valier.tweaks.machine.TileSteamMachine.class, ValierTweaks.MODID + ".SteamMachine");
        soloMachines = new com.valier.tweaks.machine.BlockSoloMachine[com.valier.tweaks.machine.SoloKind.PAGES]; // 2.20.0
        for (int i = 0; i < soloMachines.length; i++) {
            soloMachines[i] = new com.valier.tweaks.machine.BlockSoloMachine(i);
            soloMachines[i].setCreativeTab(tab);
            GameRegistry.registerBlock(soloMachines[i], com.valier.tweaks.machine.ItemBlockSoloMachine.class, com.valier.tweaks.machine.BlockSoloMachine.name(i));
        }
        com.valier.tweaks.machine.TileSurvey.register();
        com.valier.tweaks.machine.TileSignal.register();
        com.valier.tweaks.machine.TileFold.register();
        com.valier.tweaks.machine.TileEngraving.register();
        GameRegistry.registerTileEntity(com.valier.tweaks.machine.TileSoloMachine.class, ValierTweaks.MODID + ".SoloMachine");
        grandMachines = new com.valier.tweaks.machine.BlockGrandMachine[com.valier.tweaks.machine.GrandKind.PAGES]; // 2.22.0
        for (int i = 0; i < grandMachines.length; i++) {
            grandMachines[i] = new com.valier.tweaks.machine.BlockGrandMachine(i);
            grandMachines[i].setCreativeTab(tab);
            GameRegistry.registerBlock(grandMachines[i], com.valier.tweaks.machine.ItemBlockGrand.class, com.valier.tweaks.machine.BlockGrandMachine.name(i));
        }
        GameRegistry.registerTileEntity(com.valier.tweaks.machine.TileGrandMachine.class, ValierTweaks.MODID + ".GrandMachine");
        if (com.valier.tweaks.machine.MachineProfile.patterns()) com.valier.tweaks.machine.MolecularBridge.register();
        grandPart = new com.valier.tweaks.machine.BlockGrandPart(false);
        grandPart.setCreativeTab(tab);
        GameRegistry.registerBlock(grandPart, com.valier.tweaks.machine.ItemBlockGrand.class, "grand_part");
        grandHatch = new com.valier.tweaks.machine.BlockGrandPart(true);
        grandHatch.setCreativeTab(tab);
        GameRegistry.registerBlock(grandHatch, com.valier.tweaks.machine.ItemBlockGrand.class, "grand_hatch");
        GameRegistry.registerTileEntity(com.valier.tweaks.machine.TileMachineHatch.class, ValierTweaks.MODID + ".MachineHatch");
        if (com.valier.tweaks.machine.MachineProfile.gregTech())
            com.valier.tweaks.machine.ItemContainment.register(tab);
        voltageCore = new com.valier.tweaks.machine.ItemVoltageCore();
        voltageCore.setCreativeTab(tab);
        GameRegistry.registerItem(voltageCore, "voltage_core");
        machinePart = new com.valier.tweaks.machine.BlockMachinePart();
        machinePart.setCreativeTab(tab);
        GameRegistry.registerBlock(machinePart, com.valier.tweaks.machine.ItemBlockMachinePart.class, "machine_part");
        GameRegistry.registerTileEntity(com.valier.tweaks.machine.TileMachinePart.class, ValierTweaks.MODID + ".MachinePart");
        magicSource = new com.valier.tweaks.machine.BlockMagicSource();
        magicSource.setCreativeTab(tab);
        GameRegistry.registerBlock(magicSource, com.valier.tweaks.machine.ItemBlockMagic.class, "magic_source");
        GameRegistry.registerTileEntity(com.valier.tweaks.machine.TileMagicSource.class, ValierTweaks.MODID + ".MagicSource");
        barrelUpgrade = new com.valier.tweaks.storage.ItemBarrelUpgrade();
        barrelUpgrade.setCreativeTab(tab);
        GameRegistry.registerItem(barrelUpgrade, "barrel_upgrade");
        satchel = new com.valier.tweaks.storage.ItemSatchel(false);
        satchel.setCreativeTab(tab);
        GameRegistry.registerItem(satchel, "satchel");
        flask = new com.valier.tweaks.storage.ItemSatchel(true);
        flask.setCreativeTab(tab);
        GameRegistry.registerItem(flask, "flask");
        satchelUpgrade = new com.valier.tweaks.storage.ItemSatchelUpgrade();
        satchelUpgrade.setCreativeTab(tab);
        GameRegistry.registerItem(satchelUpgrade, "satchel_upgrade");
        satchelDock = new com.valier.tweaks.storage.BlockSatchelDock();
        satchelDock.setCreativeTab(tab);
        GameRegistry.registerBlock(satchelDock, "satchel_dock");
        GameRegistry.registerTileEntity(com.valier.tweaks.storage.TileSatchelDock.class, ValierTweaks.MODID + ".SatchelDock");
        arcaneChest = new com.valier.tweaks.storage.BlockArcaneChest();
        arcaneChest.setCreativeTab(tab);
        GameRegistry.registerBlock(arcaneChest, com.valier.tweaks.storage.ItemBlockArcaneChest.class, "arcane_chest");
        GameRegistry.registerTileEntity(com.valier.tweaks.storage.TileArcaneChest.class, ValierTweaks.MODID + ".ArcaneChest");
        gridPlug = grid(com.valier.tweaks.grid.TileGrid.PLUG, "grid_plug");
        gridPoint = grid(com.valier.tweaks.grid.TileGrid.POINT, "grid_point");
        gridCell = grid(com.valier.tweaks.grid.TileGrid.CELL, "grid_cell");
        gridController = grid(com.valier.tweaks.grid.TileGrid.CONTROLLER, "grid_controller");
        GameRegistry.registerTileEntity(com.valier.tweaks.grid.TileGridPlug.class, ValierTweaks.MODID + ".GridPlug");
        GameRegistry.registerTileEntity(com.valier.tweaks.grid.TileGridPoint.class, ValierTweaks.MODID + ".GridPoint");
        GameRegistry.registerTileEntity(com.valier.tweaks.grid.TileGridCell.class, ValierTweaks.MODID + ".GridCell");
        GameRegistry.registerTileEntity(com.valier.tweaks.grid.TileGridController.class, ValierTweaks.MODID + ".GridController");
        mareSoil = moon(com.valier.tweaks.moon.BlockMoonDeco.MARE); // 2.6.0: the Moon biomes' blocks
        lunarMoss = moon(com.valier.tweaks.moon.BlockMoonDeco.MOSS);
        impactGlass = moon(com.valier.tweaks.moon.BlockMoonDeco.IMPACT_GLASS);
        starglass = moon(com.valier.tweaks.moon.BlockMoonDeco.STARGLASS);
        alienGrass = moon(com.valier.tweaks.moon.BlockMoonDeco.GRASS);
        silverLog = new com.valier.tweaks.moon.BlockSilverwoodLog();
        silverLog.setCreativeTab(tab);
        GameRegistry.registerBlock(silverLog, "silverwood_log");
        silverPlanks = moon(com.valier.tweaks.moon.BlockMoonDeco.PLANKS);
        silverLeaves = moon(com.valier.tweaks.moon.BlockMoonDeco.LEAVES);
        silverSapling = moon(com.valier.tweaks.moon.BlockMoonDeco.SAPLING);
        glowcapStem = moon(com.valier.tweaks.moon.BlockMoonDeco.STEM);
        glowcapCap = moon(com.valier.tweaks.moon.BlockMoonDeco.CAP);
        glowVine = moon(com.valier.tweaks.moon.BlockMoonDeco.GLOWVINE);
        starbloom = moon(com.valier.tweaks.moon.BlockMoonDeco.STARBLOOM);
        alienFern = moon(com.valier.tweaks.moon.BlockMoonDeco.FERN);
        frostFern = moon(com.valier.tweaks.moon.BlockMoonDeco.FROST_FERN);
        moonReeds = moon(com.valier.tweaks.moon.BlockMoonDeco.REEDS);
        floatingPad = new com.valier.tweaks.moon.BlockFloatingPad();
        floatingPad.setCreativeTab(tab);
        GameRegistry.registerBlock(floatingPad, net.minecraft.item.ItemLilyPad.class, "floating_pad");
        aspectPrism = new com.valier.tweaks.thaum.ItemAspectPrism(); // 2.8.0: admin only, no recipe
        aspectPrism.setCreativeTab(tab);
        GameRegistry.registerItem(aspectPrism, "aspect_prism");
        net.minecraftforge.oredict.OreDictionary.registerOre("logWood", new net.minecraft.item.ItemStack(silverLog, 1, net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE));
        net.minecraftforge.oredict.OreDictionary.registerOre("plankWood", silverPlanks);
        net.minecraftforge.oredict.OreDictionary.registerOre("treeLeaves", silverLeaves);
        net.minecraftforge.oredict.OreDictionary.registerOre("treeSapling", silverSapling);
        com.valier.tweaks.planet.PlanetBlocks.register(tab); // 2.9.0: Mars, Phobos and Deimos
        if (cpw.mods.fml.common.Loader.isModLoaded("GalacticraftMars")) com.valier.tweaks.planet.BossItems.register(tab); // 2.10.0: band I boss items and dungeon blocks
    }
}
