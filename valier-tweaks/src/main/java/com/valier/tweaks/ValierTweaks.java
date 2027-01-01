package com.valier.tweaks;

import java.io.File;
import java.util.Map;

import net.minecraftforge.common.MinecraftForge;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerAboutToStartEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.network.NetworkCheckHandler;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;

/**
 * Small server-side gameplay fixes for Valier: a Tinkers' Construct lumber axe fells the whole tree even when it breaks
 * partway ({@link TreeFinisher}), players can make their Personal Space dimension peaceful ({@link PeacefulDims},
 * {@code /pdim}), GregTech's solid fuel boilers make no ash ({@code mixin} package, loaded by
 * {@link LateMixinLoader}), Railcraft boilers don't explode ({@link RailcraftBoilers}), a spawner can become a loot spawner that makes its mobs' loot without the mobs
 * ({@link LootSpawners}), a GregTech tank can become an XP crafter that makes what the XP bucket recipes make from
 * liquid XP ({@link XpCrafters}), and chain armour macerates into whole steel dust ({@link ChainArmour}).
 * <p>
 * Since 2.0.0 it is needed on players' computers too (it has blocks; it took in the old Valier Client mod). The join
 * check ({@link #checkRemote}) asks a joining player for the same major.minor version; a player with it can still join
 * servers without it.
 */
@Mod(
    modid = ValierTweaks.MODID,
    version = Tags.VERSION,
    name = "Valier Tweaks",
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "after:GalacticraftCore;after:ThaumicHorizons;after:GalaxySpace")
public class ValierTweaks {

    public static final String MODID = "valiertweaks";

    @Mod.Instance(MODID)
    public static ValierTweaks instance;
    /** This mod's packets (pipe menus). */
    public static final cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper NET = cpw.mods.fml.common.network.NetworkRegistry.INSTANCE
        .newSimpleChannel(MODID);
    public static final Logger LOG = LogManager.getLogger("ValierTweaks");

    @SidedProxy(clientSide = "com.valier.tweaks.client.ClientProxy", serverSide = "com.valier.tweaks.CommonProxy")
    public static CommonProxy proxy;

    /**
     * FML's join check, both ways. A server asks a joining player for Valier Tweaks with the same major.minor version
     * (2.0.x fixes that only change the server don't need a new download); a player accepts a server without it, so the
     * jar doesn't stop anyone joining other servers.
     */
    @NetworkCheckHandler
    public boolean checkRemote(Map<String, String> mods, Side remote) {
        if (remote == Side.SERVER) serverVersion = mods.get(MODID); // on a player's computer: the server's version
        return compatible(mods.get(MODID), remote, Tags.VERSION);
    }

    /** On a player's computer: the joined server's Valier Tweaks version (null without it). */
    public static volatile String serverVersion;

    /** Whether the joined server knows spectator mode's messages (2.3.9 or newer). */
    public static boolean serverHasSpectator() {
        return atLeast(serverVersion, 2, 3, 9);
    }

    /** Whether a version like "2.3.9", "v2.3.9-pre1" or "2.4" is at least major.minor.patch. */
    static boolean atLeast(String version, int major, int minor, int patch) {
        if (version == null) return false;
        String v = version.trim();
        if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1);
        String[] p = v.split("[.\\-+ ]");
        int[] n = new int[3];
        for (int i = 0; i < 3; i++) n[i] = i < p.length && p[i].matches("\\d+") ? Integer.parseInt(p[i]) : 0;
        if (n[0] != major) return n[0] > major;
        if (n[1] != minor) return n[1] > minor;
        return n[2] >= patch;
    }

    /** Whether the other side's version ({@code theirs}, null if it hasn't the mod) can play with {@code ours}. */
    static boolean compatible(String theirs, Side remote, String ours) {
        if (theirs == null) return remote == Side.SERVER;
        String a = majorMinor(theirs), b = majorMinor(ours);
        return a != null && a.equals(b);
    }

    /** "2.0" for "2.0.3", "v2.0.3-dev" or "2.0"; null if it doesn't start with two numbers. */
    static String majorMinor(String version) {
        String v = version.trim();
        if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1);
        String[] parts = v.split("[.\\-+ ]");
        if (parts.length < 2 || !parts[0].matches("\\d+") || !parts[1].matches("\\d+")) return null;
        return Integer.parseInt(parts[0]) + "." + Integer.parseInt(parts[1]);
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        TweaksConfig.load(new File(event.getModConfigurationDirectory(), MODID + ".cfg"));
        TreeFinisher finisher = new TreeFinisher();
        MinecraftForge.EVENT_BUS.register(finisher); // block breaks
        FMLCommonHandler.instance()
            .bus()
            .register(finisher); // server ticks
        if (Loader.isModLoaded("hodgepodge")) MinecraftForge.EVENT_BUS.register(new ChunkStream()); // chunks from disk
        PeacefulDims peaceful = new PeacefulDims();
        MinecraftForge.EVENT_BUS.register(peaceful); // spawns
        FMLCommonHandler.instance()
            .bus()
            .register(peaceful); // the sweep, on server ticks
        if (Loader.isModLoaded("personalspace")) {
            PdimAnimals animals = new PdimAnimals();
            MinecraftForge.EVENT_BUS.register(animals); // worlds
            MinecraftForge.TERRAIN_GEN_BUS.register(animals); // new land
            FMLCommonHandler.instance()
                .bus()
                .register(animals); // server ticks
            PdimReset reset = new PdimReset();
            MinecraftForge.EVENT_BUS.register(reset); // a reset dimension loading again, chunk loads (its portals)
            FMLCommonHandler.instance()
                .bus()
                .register(reset); // finishing resets, building return portals, on server ticks
        }
        ModBlocks.register(); // both sides, whatever the settings: blocks must match the server's
        NET.registerMessage(com.valier.tweaks.pipe.PipeFaceMessage.Handler.class, com.valier.tweaks.pipe.PipeFaceMessage.class, 0,
            Side.CLIENT);
        NET.registerMessage(com.valier.tweaks.pipe.PipeActionMessage.Handler.class, com.valier.tweaks.pipe.PipeActionMessage.class, 1,
            Side.SERVER);
        com.valier.tweaks.pipe.PipeNetworks pipes = new com.valier.tweaks.pipe.PipeNetworks.Events();
        MinecraftForge.EVENT_BUS.register(pipes); // chunk loads, world unloads
        MinecraftForge.EVENT_BUS.register(new com.valier.tweaks.pipe.PipeClicks.Events()); // sneak + wrench on pipes
        MinecraftForge.EVENT_BUS.register(new com.valier.tweaks.storage.BarrelClicks.Events()); // sneak + wrench on barrels
        MinecraftForge.EVENT_BUS.register(new com.valier.tweaks.storage.SatchelEvents()); // satchels picking things up
        com.valier.tweaks.storage.SatchelRestock restock = new com.valier.tweaks.storage.SatchelRestock();
        MinecraftForge.EVENT_BUS.register(restock); // a stack in the hand used up
        FMLCommonHandler.instance()
            .bus()
            .register(restock); // hotbar restock and refill, on player ticks
        MinecraftForge.EVENT_BUS.register(new com.valier.tweaks.grid.GridEvents()); // sneak + wrench on grid blocks
        MinecraftForge.EVENT_BUS.register(new com.valier.tweaks.machine.MachineClicks()); // wrench on machines
        if (cpw.mods.fml.common.Loader.isModLoaded("GalacticraftCore"))
            MinecraftForge.EVENT_BUS.register(new com.valier.tweaks.moon.AlienTrades.Events()); // 2.8.0: alien villagers trade
        if (cpw.mods.fml.common.Loader.isModLoaded("GalacticraftMars")) com.valier.tweaks.planet.PlanetPeoples.register(this); // 2.9.0
        if (cpw.mods.fml.common.Loader.isModLoaded("GalacticraftMars")) com.valier.tweaks.planet.PlanetBosses.register(this); // 2.10.0: band I bosses
        com.valier.tweaks.grid.GridNets grid = new com.valier.tweaks.grid.GridNets();
        MinecraftForge.EVENT_BUS.register(grid); // the overworld unloading
        FMLCommonHandler.instance()
            .bus()
            .register(grid); // the Valier Grid, on server ticks
        FMLCommonHandler.instance()
            .bus()
            .register(new ValierCost()); // /valier cost: Valier's share of each server tick
        NET.registerMessage(com.valier.tweaks.storage.SatchelEvents.Scroll.Handler.class, com.valier.tweaks.storage.SatchelEvents.Scroll.class, 2,
            Side.SERVER);
        NET.registerMessage(SpectatorMessage.HelloHandler.class, SpectatorMessage.Hello.class, 3, Side.SERVER); // spectator mode
        NET.registerMessage(SpectatorMessage.StateHandler.class, SpectatorMessage.State.class, 4, Side.CLIENT);
        NET.registerMessage(com.valier.tweaks.storage.BarrelSkin.Scroll.Handler.class, com.valier.tweaks.storage.BarrelSkin.Scroll.class, 5,
            Side.SERVER); // 2.4.4: sneak + wheel, a held barrel's look
        Spectators spectators = new Spectators();
        MinecraftForge.EVENT_BUS.register(spectators); // hands off: clicks, breaking, picking up, mobs
        FMLCommonHandler.instance()
            .bus()
            .register(spectators); // every tick, joining, leaving
        NET.registerMessage(com.valier.tweaks.adn.AdnMessage.Handler.class, com.valier.tweaks.adn.AdnMessage.class, 6, Side.CLIENT); // 2.25.0
        NET.registerMessage(com.valier.tweaks.adn.AdnMessage.Recipe.Handler.class, com.valier.tweaks.adn.AdnMessage.Recipe.class, 7, Side.SERVER);
        NET.registerMessage(com.valier.tweaks.adn.AdnMessage.Write.Handler.class, com.valier.tweaks.adn.AdnMessage.Write.class, 8, Side.SERVER);
        NET.registerMessage(com.valier.tweaks.adn.AdnMessage.Open.Handler.class, com.valier.tweaks.adn.AdnMessage.Open.class, 9, Side.SERVER);
        com.valier.tweaks.adn.AdnNets networks = new com.valier.tweaks.adn.AdnNets();
        MinecraftForge.EVENT_BUS.register(networks); // the world saving
        MinecraftForge.EVENT_BUS.register(new com.valier.tweaks.adn.FarHand()); // 2.26.0: the stack in the hand is filled up
        FMLCommonHandler.instance()
            .bus()
            .register(networks); // changes to those who look, on server ticks
        com.valier.tweaks.storage.BarrelSync barrels = new com.valier.tweaks.storage.BarrelSync();
        MinecraftForge.EVENT_BUS.register(barrels); // the overworld unloading
        FMLCommonHandler.instance()
            .bus()
            .register(barrels); // barrel labels and comparators, on server ticks
        FMLCommonHandler.instance()
            .bus()
            .register(pipes); // the pipe timer, on world ticks
        LootSpawners loot = new LootSpawners();
        MinecraftForge.EVENT_BUS.register(loot); // clicks, chunk loads
        FMLCommonHandler.instance()
            .bus()
            .register(loot); // the scan, on server ticks
        MinecraftForge.EVENT_BUS.register(new MobLoot.Guard()); // what a loot roll tries to add to the world
        MinecraftForge.EVENT_BUS.register(new OpLock()); // /op only from the console, when opLock is on
        FMLCommonHandler.instance()
            .bus()
            .register(new EndlessWand()); // endless wands: topping up (server ticks), handing over (logins)
        proxy.preInit(event);
        if (Loader.isModLoaded("betterquesting")) com.valier.tweaks.quests.QuestAutoInstall.register(); // 2.4.1: the quest line
        if (Loader.isModLoaded("Railcraft")) {
            RailcraftBoilers boilers = RailcraftBoilers.make();
            if (boilers != null) MinecraftForge.EVENT_BUS.register(boilers); // explosions
        }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        if (Loader.isModLoaded("gregtech")) XpCrafters.register(); // GregTech tanks; its recipe and crafting
        com.valier.tweaks.pipe.PipeRecipes.register();
        com.valier.tweaks.storage.StorageRecipes.register();
        com.valier.tweaks.grid.GridRecipes.register();
        com.valier.tweaks.adn.AdnRecipes.register(); // 2.25.0
        com.valier.tweaks.machine.MachineRecipes.register(); // 2.18.0
        if (Loader.isModLoaded("structurelib")) com.valier.tweaks.machine.StructurePreview.register(); // 2.20.0: the hologram projector, the guide, NEI
        // 2.6.0: a Silverwood log makes two planks by hand, as GTNH's own logs do (saws give more)
        cpw.mods.fml.common.registry.GameRegistry.addShapelessRecipe(new net.minecraft.item.ItemStack(ModBlocks.silverPlanks, 2),
            new net.minecraft.item.ItemStack(ModBlocks.silverLog)); // only damage 0: for any damage, GregTech adds 131,068 saw recipes
        net.minecraftforge.oredict.RecipeSorter.register(MODID + ":satchel_upgrade", com.valier.tweaks.storage.ItemSatchelUpgrade.Recipe.class,
            net.minecraftforge.oredict.RecipeSorter.Category.SHAPELESS, "after:minecraft:shapeless");
        cpw.mods.fml.common.registry.GameRegistry.addRecipe(new com.valier.tweaks.storage.ItemSatchelUpgrade.Recipe());
        if (Loader.isModLoaded("Waila")) { // what pipes are doing, for WAILA (server data; players' lines)
            cpw.mods.fml.common.event.FMLInterModComms.sendMessage("Waila", "register",
                "com.valier.tweaks.pipe.PipeWaila.callbackRegister");
            cpw.mods.fml.common.event.FMLInterModComms.sendMessage("Waila", "register",
                "com.valier.tweaks.client.PipeHud.callbackRegister");
            cpw.mods.fml.common.event.FMLInterModComms.sendMessage("Waila", "register",
                "com.valier.tweaks.grid.GridWaila.callbackRegister");
            cpw.mods.fml.common.event.FMLInterModComms.sendMessage("Waila", "register",
                "com.valier.tweaks.client.GridHud.callbackRegister");
            cpw.mods.fml.common.event.FMLInterModComms.sendMessage("Waila", "register",
                "com.valier.tweaks.storage.BarrelWaila.callbackRegister");
            cpw.mods.fml.common.event.FMLInterModComms.sendMessage("Waila", "register",
                "com.valier.tweaks.machine.MachineWaila.callbackRegister");
        }
        // Holo Glasses show a barrel's whole count (the server reads it for them).
        if (Loader.isModLoaded("holoinventory")) com.valier.tweaks.storage.BarrelHolo.register();
        cpw.mods.fml.common.network.NetworkRegistry.INSTANCE.registerGuiHandler(this, new ValierGui()); // pipe faces, loot spawners
        proxy.init(event);
    }

    /** After WAILA's and NEI's own postInit. */
    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        com.valier.tweaks.machine.MagicFuels.register(); // 2.18.0
        com.valier.tweaks.moon.MoonBiomes.make(); // 2.6.0: after Galacticraft made its own Moon biome
        com.valier.tweaks.planet.PlanetBiomes.make(); // 2.9.0: Mars, Phobos and Deimos (after the Moon's, which set the village list)
        if (Loader.isModLoaded("ThaumicHorizons") && Loader.isModLoaded("GalacticraftCore")) { // 2.7.0: after Thaumic Horizons' recipes
            com.valier.tweaks.space.SpaceInfusions.postInit();
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new com.valier.tweaks.space.SpaceEvents());
        }
        // 2.14.0: Thaumic Energistics' essentia storage buses and interfaces use essentia barrels
        if (Loader.isModLoaded("thaumicenergistics") && ModBlocks.essentiaBarrel != null) com.valier.tweaks.storage.TankBarrelCompat.thaumicEnergistics();
        proxy.postInit(event);
    }

    /** 2.8.0: every mod's aspects exist by now (the Aspect Prism holds 1 of each). */
    @Mod.EventHandler
    public void loadComplete(cpw.mods.fml.common.event.FMLLoadCompleteEvent event) {
        com.valier.tweaks.machine.MachineProfile.loadComplete(); // 2.24.0: BartWorks' machines are made after init
        if (Loader.isModLoaded("Thaumcraft")) com.valier.tweaks.thaum.AspectPrism.registerTags();
        if (Loader.isModLoaded("enhancedlootbags")) LootBagRecipes.register(); // 2.13.0: bag + Fortune III only
    }

    /** Every mod's recipes are in by now. */
    @Mod.EventHandler
    public void serverAboutToStart(FMLServerAboutToStartEvent event) {
        if (!Loader.isModLoaded("gregtech")) return;
        ChainArmour.apply();
        XpCrafters.forget();
    }

    /** The liquid XP recipes are looked up now rather than at an XP crafter's first second. */
    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        if (Loader.isModLoaded("gregtech")) XpCrafters.recipes();
        com.valier.tweaks.adn.AdnNets.started();
    }

    @Mod.EventHandler
    public void serverStopped(cpw.mods.fml.common.event.FMLServerStoppedEvent event) {
        com.valier.tweaks.machine.VisTag.clear(); // 2.32.0
        com.valier.tweaks.adn.AdnNets.stopped(); // the folios' last changes
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        com.valier.tweaks.moon.MoonBiomes.checkIds();
        com.valier.tweaks.planet.PlanetBiomes.checkIds();
        if (Loader.isModLoaded("GalacticraftCore")) com.valier.tweaks.moon.MoonMerge.serverStarting(); // 2.6.0: oxygen chunks recorded by tools/moon_prune.py
        event.registerServerCommand(new PdimCommand());
        event.registerServerCommand(new Spectators.Command());
        if (Loader.isModLoaded("serverutilities")) Spectators.Su.register(); // valiertweaks.spectate
        event.registerServerCommand(new TweaksCommand()); // pipes (and, on a test server, selftest)
        // WorldEdit made its own permission check at server-about-to-start; ranks go in front of it now, before it
        // registers its commands (server started).
        if (TweaksConfig.worldEditRanks && Loader.isModLoaded("worldedit") && Loader.isModLoaded("serverutilities")) {
            try {
                WorldEditRanks.install();
            } catch (Throwable t) { // another WorldEdit build: leave its own check alone
                LOG.warn("WorldEdit by rank couldn't be set up; WorldEdit stays ops-only", t);
            }
        }
    }
}
