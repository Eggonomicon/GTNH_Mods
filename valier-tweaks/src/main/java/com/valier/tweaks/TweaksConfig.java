package com.valier.tweaks;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

/** Settings from config/valiertweaks.cfg. */
public final class TweaksConfig {

    public static boolean finishLumberAxeTrees = true;
    public static int maxExtraLogs = 1024;
    public static int logsPerTick = 128;
    public static boolean peacefulDimensions = true;
    public static boolean pdimNoAnimals = true;
    public static boolean pdimReset = true;
    public static int pdimResetConfirmSeconds = 30;
    public static boolean pdimRealisticTerrain = true;
    public static boolean chunkStream = true;
    public static boolean spectatorMode = true;
    public static boolean spectatorVanish = true;
    public static boolean spectatorNightVision = true;
    public static boolean noBoilerAsh = true;
    public static boolean noRailcraftBoilerExplosions = true;
    public static boolean lootSpawners = true;
    public static String lootSpawnerItem = "minecraft:diamond_block";
    public static int lootSpawnerItemCount = 1;
    public static double lootSpawnerSpeed = 1.0;
    public static double lootSpawnerFocus = 1.0;
    public static boolean lootSpawnerNeedsPlayer = false;
    public static String[] lootSpawnerBlockedMobs = { "WitherBoss", "EnderDragon" };
    public static String lootSpawnerFilterItem = "minecraft:emerald_block";
    public static int lootSpawnerFilterItemCount = 1;
    public static String lootSpawnerXpItem = "minecraft:gold_block";
    public static int lootSpawnerXpItemCount = 1;
    public static int lootSpawnerXpPerBottle = 7;
    public static String lootSpawnerLootingItem = "minecraft:lapis_block";
    public static int[] lootSpawnerLootingBlocks = { 1, 3, 6 };
    public static String lootSpawnerSpeedItem = "ExtraUtilities:cursedearthside:0";
    public static int[] lootSpawnerSpeedBlocks = { 1, 3, 6 };
    public static boolean lootSpawnerSpeedBelow = true;
    public static boolean lootSpawnerInfernalMobs = true;
    public static boolean lootSpawnerSpecialMobs = true;
    public static boolean lootSpawnerWrench = true;
    public static boolean lootSpawnerSpawnEggs = false;
    public static int[] pipeItems = com.valier.tweaks.pipe.PipeTier.ITEMS.clone();
    public static int[] pipeFluids = com.valier.tweaks.pipe.PipeTier.FLUIDS.clone();
    public static int[] pipeEssentia = com.valier.tweaks.pipe.PipeTier.ESSENTIA.clone(); // 2.8.0: Essentia Tubes
    public static int[] pipeTicks = com.valier.tweaks.pipe.PipeTier.TICKS.clone();
    public static int pipeMaxSleepTicks = 100;
    public static int pipeBudgetMicros = 2000;
    public static int pipeNetworkMax = 4096;
    public static boolean pipeWirelessCrossDimension = true;
    /** 2.16.1, players' computers: conduits' glow strips pulse (an animated texture: no cost per conduit); off: steady. */
    public static boolean conduitGlowPulse = true;
    public static int pipeHeldStacks = 4;
    public static int[] barrelStacks = com.valier.tweaks.storage.BarrelTier.STACKS.clone();
    public static int barrelControllerMax = 2048;
    public static int barrelControllerRange = 64;
    public static boolean questsAutoInstall = true;
    public static boolean questsPackLessons = false;
    public static int[] satchelSlots = com.valier.tweaks.storage.SatchelTier.SLOTS.clone();
    public static int[] satchelPerSlot = com.valier.tweaks.storage.SatchelTier.PER_SLOT.clone();
    public static int[] flaskTanks = com.valier.tweaks.storage.SatchelTier.TANKS.clone();
    public static int[] flaskPerTank = com.valier.tweaks.storage.SatchelTier.PER_TANK.clone();
    public static int gridAmps = 4;
    public static long[] gridCellEu = com.valier.tweaks.grid.GridTier.CELL_EU.clone();
    public static boolean gridRfToEu = false;
    public static double gridRfPerEu = 3.6;
    public static boolean gridControllerCrossDimension = true;
    public static int gridLossPercent = 0;
    public static boolean xpCrafter = true;
    public static String xpCrafterTank = "gregtech:gt.blockmachines:817";
    public static String[] xpCrafterFluids = { "xpjuice" };
    public static String xpCrafterFullItem = "minecraft:emerald_block";
    public static String[] xpCrafterSolidXp = { "TConstruct:oreBerries:5=250" };
    public static int xpCrafterTinyTimes = 9;
    public static int xpCrafterCostPercent = 100;
    public static String[] xpCrafterCosts = {};
    public static int xpCrafterSmallTimes = 4;
    public static boolean chainArmourFullDust = true;
    public static boolean opLock = false;
    public static boolean opQuiet = false;
    public static boolean worldEditRanks = true;
    public static boolean endlessWands = true;
    public static boolean moonBiomes = false;
    public static boolean moonTradesOn = true; // 2.8.0: alien villagers trade
    public static String[] moonTrades = com.valier.tweaks.moon.AlienTradeDefaults.LINES;
    public static int[] moonBiomeIds = { 145, 146, 147, 148, 150, 152, 153, 154, 159, 139 };
    public static int moonBiomeSize = 7;
    // 2.9.0: Mars, Phobos and Deimos
    public static boolean marsBiomes = false, phobosBiomes = false, deimosBiomes = false, planetTradesOn = true;
    /** 2.13.0: every planet and moon trade costs this percent of its line's price; elites; Enhanced Loot Bags' tier bags. */
    public static int tradePricePercent = 50, eliteVillagerChance = 15;
    public static boolean lootBagTrades = true, lootBagFortuneOnly = true;
    public static String[] lootBagPrices = { "1|12|ingot|4|compressed", "2|12|steel|3|steelblock", "3|12|steel|3|steelblock" };
    public static int[] marsBiomeIds = { 2900, 2901, 2902, 2903, 2904, 2905, 2906, 2907, 2908, 2909, 2910, 2911, 2912, 2913 };
    public static int[] phobosBiomeIds = { 2920, 2921, 2922, 2923, 2924, 2925 };
    public static int[] deimosBiomeIds = { 2930, 2931, 2932, 2933, 2934, 2935 };
    public static int planetBiomeSize = 7;
    public static String[] planetTrades = com.valier.tweaks.planet.PlanetTradeDefaults.LINES;
    public static String[] planetLoot = com.valier.tweaks.planet.PlanetTradeDefaults.LOOT;
    // 2.10.0: band I (Ceres, Europa, Ganymede, Callisto, Ross 128 b), in that order
    public static final String[] BAND1_KEYS = { "ceres", "europa", "ganymede", "callisto", "ross128b" };
    public static boolean[] band1Biomes = new boolean[5];
    public static int[][] band1BiomeIds = { { 2940, 2941, 2942, 2943, 2944, 2945, 2946 }, { 2950, 2951, 2952, 2953, 2954, 2955, 2956, 2957, 2958 },
        { 2960, 2961, 2962, 2963, 2964, 2965, 2966, 2967 }, { 2970, 2971, 2972, 2973, 2974, 2975, 2976 }, { 2980, 2981, 2982, 2983, 2984, 2985 } };
    // 2.11.0: band II, in Planet.BAND2's order
    public static final String[] BAND2_KEYS = { "io", "mercury", "venus", "enceladus", "titan", "oberon", "miranda", "ross128ba", "proteus", "triton" };
    public static final int[] BAND2_COUNTS = { 9, 8, 10, 8, 10, 7, 7, 7, 7, 8 };
    public static boolean[] band2Biomes = new boolean[10];
    public static int[][] band2BiomeIds = new int[10][];
    static {
        for (int i = 0; i < 10; i++) {
            band2BiomeIds[i] = new int[BAND2_COUNTS[i]];
            for (int k = 0; k < BAND2_COUNTS[i]; k++) band2BiomeIds[i][k] = 3000 + i * 10 + k;
        }
    }
    // 2.12.0: band III, in Planet.BAND3's order
    public static final String[] BAND3_KEYS = { "makemake", "pluto", "haumea", "acentauri", "barnardae", "barnardaf", "vegab", "tcetie" };
    public static final int[] BAND3_COUNTS = { 6, 9, 6, 8, 7, 7, 8, 9 };
    public static boolean[] band3Biomes = new boolean[8];
    public static int[][] band3BiomeIds = new int[8][];
    static {
        for (int i = 0; i < 8; i++) {
            band3BiomeIds[i] = new int[BAND3_COUNTS[i]];
            for (int k = 0; k < BAND3_COUNTS[i]; k++) band3BiomeIds[i][k] = 3100 + i * 10 + k;
        }
    }
    // 2.13.0: Amun-Ra's worlds, in Planet.AMUNRA's order
    public static final String[] AMUNRA_KEYS = { "neper", "maahes", "anubis", "horus", "seth" };
    public static final int[] AMUNRA_COUNTS = { 10, 9, 8, 8, 9 };
    public static boolean[] amunraBiomes = new boolean[5];
    public static int[][] amunraBiomeIds = new int[5][];
    static {
        for (int i = 0; i < 5; i++) {
            amunraBiomeIds[i] = new int[AMUNRA_COUNTS[i]];
            for (int k = 0; k < AMUNRA_COUNTS[i]; k++) amunraBiomeIds[i][k] = 3200 + i * 10 + k;
        }
    }
    public static String[] amunraTrades = com.valier.tweaks.planet.BandFourDefaults.LINES;
    public static String[] amunraLoot = com.valier.tweaks.planet.BandFourDefaults.LOOT;
    public static String[] amunraBossLoot = com.valier.tweaks.planet.BandFourDefaults.BOSS_LOOT;
    public static String[] band2Trades = com.valier.tweaks.planet.BandTwoDefaults.LINES;
    public static String[] band2Loot = com.valier.tweaks.planet.BandTwoDefaults.LOOT;
    public static String[] band2BossLoot = com.valier.tweaks.planet.BandTwoDefaults.BOSS_LOOT;
    public static String[] band3Trades = com.valier.tweaks.planet.BandThreeDefaults.LINES; // 2.12.0
    public static String[] band3Loot = com.valier.tweaks.planet.BandThreeDefaults.LOOT;
    public static String[] band3BossLoot = com.valier.tweaks.planet.BandThreeDefaults.BOSS_LOOT;
    public static boolean asteroidKinds = false;
    public static String[] band1Trades = com.valier.tweaks.planet.BandOneDefaults.LINES;
    public static String[] band1Loot = com.valier.tweaks.planet.BandOneDefaults.LOOT;
    public static String[] band1BossLoot = com.valier.tweaks.planet.BandOneDefaults.BOSS_LOOT;
    public static double bossHealthScale = 1.0, bossDamageScale = 1.0;
    public static int bossRearmDays = 5, bossRoamCooldownDays = 3;
    public static boolean spaceInfusions = true;
    public static int spaceInfusionIdBase = 9100;
    public static String[] spaceBands = {};

    private TweaksConfig() {}

    /** Levels' block counts: 1 to 10 rising numbers above 0, else 1, 3, 6 (with a warning). */
    private static int[] tiers(int[] tiers, String key) {
        boolean rising = tiers.length > 0 && tiers.length <= 10;
        for (int i = 0; rising && i < tiers.length; i++) rising = tiers[i] > (i == 0 ? 0 : tiers[i - 1]);
        if (!rising) ValierTweaks.LOG.warn(key + " must be 1 to 10 rising numbers above 0; using 1, 3, 6");
        return rising ? tiers : new int[] { 1, 3, 6 };
    }

    static void load(File file) {
        Configuration c = new Configuration(file);
        String cat = "lumberaxe";
        finishLumberAxeTrees = c.getBoolean(
            "finishLumberAxeTrees",
            cat,
            true,
            "When a Tinkers' Construct lumber axe stops felling a tree partway (it broke, or the player switched items), "
                + "fell the rest of the tree too, so no floating logs are left. The extra logs drop as if broken by hand "
                + "and don't wear the axe.");
        maxExtraLogs = c.getInt(
            "maxExtraLogs",
            cat,
            1024,
            0,
            100000,
            "At most this many extra logs are broken to finish one tree (a lumber axe also fells logs that touch the "
                + "tree, such as a log wall built against it).");
        logsPerTick = c.getInt("logsPerTick", cat, 128, 1, 4096, "Extra logs broken per tick, as Tinkers itself does.");
        peacefulDimensions = c.getBoolean(
            "peacefulDimensions",
            "pdim",
            true,
            "Let players make their own Personal Space dimension peaceful with /pdim peaceful on|off: no hostile mobs "
                + "spawn there, and ones already there are removed (no drops). Anyone who could break blocks where they "
                + "stand may switch it, so a claim keeps visitors from changing it; ops always may.");
        pdimNoAnimals = c.getBoolean(
            "pdimNoAnimals",
            "pdim",
            true,
            "No wild animals, squid or other water creatures, or bats in Personal Space dimensions: none spawn by "
                + "themselves and new land has none. Breeding, spawn eggs, spawners and animals brought in work as ever.");
        pdimReset = c.getBoolean(
            "pdimReset",
            "pdim",
            true,
            "Let players reset their own Personal Space dimension with /pdim reset next to its portal, then /pdim reset "
                + "confirm: it is wiped and generates again from scratch, with one more change of its layers and biome. "
                + "Only while nobody is in it. Anyone who could break the portal block may (so a claim keeps others out); "
                + "ops and the console may name any personal dimension. The old files are moved to pdim-reset-backups.");
        pdimResetConfirmSeconds = c.getInt(
            "pdimResetConfirmSeconds",
            "pdim",
            30,
            5,
            300,
            "How long /pdim reset waits for /pdim reset confirm, in seconds.");
        chunkStream = c.getBoolean(
            "chunkStream",
            "chunks",
            true,
            "Dedicated servers with Hodgepodge: when a player crosses into the next chunk, the new land at the edge of their view is loaded in the background instead of holding up the server's tick. Server side only.");
        pdimRealisticTerrain = c.getBoolean(
            "pdimRealisticTerrain",
            "pdim",
            true,
            "Let /pdim terrain realistic give a Personal Space dimension Realistic World Gen 2's own terrain for its biome "
                + "(such as Jungle Canyon) everywhere, instead of flat layers. Only before the dimension first generates "
                + "(right after /pdim reset). Server side only; needs RWG2. Off: such dimensions generate flat again.");
        spectatorMode = c.getBoolean(
            "spectatorMode",
            "spectator",
            true,
            "/spectate: fly everywhere, through blocks (the player needs Valier Tweaks 2.3.9 or newer for that part), "
                + "untouchable, with no breaking, placing, using, attacking or picking up. For ops, the console and "
                + "players with the ServerUtilities permission valiertweaks.spectate.");
        spectatorVanish = c.getBoolean(
            "spectatorVanish",
            "spectator",
            true,
            "Spectators are hidden with ServerUtilities' vanish while spectating.");
        spectatorNightVision = c.getBoolean(
            "spectatorNightVision",
            "spectator",
            true,
            "Spectators get night vision while spectating, to see inside rock and caves.");
        noBoilerAsh = c.getBoolean(
            "noBoilerAsh",
            "boilers",
            true,
            "GregTech's small coal and high pressure coal boilers, and GT++'s advanced solid fuel boilers, make no ash or "
                + "dark ash from the fuel they burn. The fuel burns and makes steam as before. Ash already in a boiler "
                + "stays there until taken out.");
        noRailcraftBoilerExplosions = c.getBoolean(
            "noRailcraftBoilerExplosions",
            "boilers",
            true,
            "Railcraft boilers don't explode. Railcraft blows a boiler up when water reaches it while it is superheated "
                + "(300 or more) with an empty water tank, and that explosion breaks blocks even with mobGriefing off and "
                + "GregTech's machine explosions off. On: it hisses and smokes instead, takes the water, cools to 299 as "
                + "Railcraft has it and keeps working. Other explosions are untouched. Off: Railcraft's explosion.");
        cat = "lootspawner";
        c.setCategoryComment(cat, "Loot spawners: sneak-right-click a mob spawner with the item below and it stops spawning "
            + "mobs. Each spawner cycle it makes the loot of the mobs it would have spawned (as if a player killed them, no "
            + "Looting, no XP) and puts it into the chests, inventories and pipes touching it. Clients need nothing.");
        lootSpawners = c.getBoolean("lootSpawners", cat, true,
            "Loot spawners work. Off: no new ones can be made, and existing ones become ordinary spawners of the same "
                + "mob again within 2 seconds of their chunk loading, dropping what they kept.");
        lootSpawnerItem = c.getString("lootSpawnerItem", cat, "minecraft:diamond_block",
            "What it takes to make one, used up (not in creative): an item name, optionally with :meta. Empty: free, "
                + "with an empty hand. A name that isn't an item: none can be made.");
        lootSpawnerItemCount = c.getInt("lootSpawnerItemCount", cat, 1, 1, 64, "How many of that item it takes.");
        lootSpawnerSpeed = c.getFloat("lootSpawnerSpeed", cat, 1.0F, 0.05F, 20.0F,
            "1 = as fast as the spawner itself would spawn mobs (a vanilla spawner: up to 4 mobs every 10 to 40 "
                + "seconds). 2 = twice as often.");
        lootSpawnerFocus = c.getFloat("lootSpawnerFocus", cat, 1.0F, 0F, 4.0F,
            "A loot spawner with a Keep list destroys everything else its mobs drop. The fewer items the list names, the faster its "
                + "batches come: at 1, twice as fast for one item, 1.5 times for two, 1.33 times for three. 0: no faster.");
        lootSpawnerNeedsPlayer = c.getBoolean("lootSpawnerNeedsPlayer", cat, false,
            "Only make loot while a player is within 16 blocks, like a vanilla spawner. Off: whenever its chunk is "
                + "loaded.");
        lootSpawnerBlockedMobs = c.getStringList("lootSpawnerBlockedMobs", cat, new String[] { "WitherBoss", "EnderDragon" },
            "Mobs (entity names, as in a spawner's EntityId) whose spawners can't become loot spawners and make "
                + "nothing if one already is.");
        lootSpawnerFilterItem = c.getString("lootSpawnerFilterItem", cat, "minecraft:emerald_block",
            "Sneak-right-click a loot spawner with this and it throws damaged items away (the worn tools, weapons and "
                + "armour mobs drop), so only undamaged loot comes out. The item is kept in the spawner (not in creative): "
                + "doing it again switches that off and gives it back, and it drops if the spawner is broken. An item "
                + "name, optionally with :meta. Empty, or a name that isn't an item: it can't be switched on or off "
                + "(spawners already set keep throwing damaged items away).");
        lootSpawnerFilterItemCount = c.getInt("lootSpawnerFilterItemCount", cat, 1, 1, 64, "How many of that item it takes.");
        lootSpawnerXpItem = c.getString("lootSpawnerXpItem", cat, "minecraft:gold_block",
            "Sneak-right-click a loot spawner with this and the XP its mobs would have dropped (as a player kill) comes "
                + "out as bottles o' enchanting, one per lootSpawnerXpPerBottle XP, with the loot. The item is kept in the "
                + "spawner (not in creative): doing it again switches that off and gives it back, and it drops if the "
                + "spawner is broken. An item name, optionally with :meta. Empty, or a name that isn't an item: it can't "
                + "be switched on or off (spawners already set keep making bottles).");
        lootSpawnerXpItemCount = c.getInt("lootSpawnerXpItemCount", cat, 1, 1, 64, "How many of that item it takes.");
        lootSpawnerXpPerBottle = c.getInt("lootSpawnerXpPerBottle", cat, 7, 1, 1000,
            "XP per bottle o' enchanting. 7 is what a thrown bottle gives back on average (3 to 11). What is left over "
                + "waits for the next batch.");
        lootSpawnerLootingItem = c.getString("lootSpawnerLootingItem", cat, "minecraft:lapis_block",
            "Sneak-right-click a loot spawner with this to put one in: its mobs' loot is then rolled with Looting, as if "
                + "killed with a Looting sword. How many it holds sets the level (lootSpawnerLootingBlocks). They stay in "
                + "it and drop when it is broken (a wrench keeps them in the item). An item name, optionally with :meta. "
                + "Empty, or a name that isn't an item: none can be put in (spawners that have some keep their Looting).");
        lootSpawnerLootingBlocks = tiers(c.get(cat, "lootSpawnerLootingBlocks", new int[] { 1, 3, 6 },
            "How many of that item a loot spawner needs in it for each Looting level, in order: by default 1 for Looting "
                + "I, 3 for Looting II, 6 for Looting III. More numbers allow higher levels (each larger than the last).")
            .getIntList(), "lootSpawnerLootingBlocks");
        lootSpawnerSpeedItem = c.getString("lootSpawnerSpeedItem", cat, "ExtraUtilities:cursedearthside:0",
            "Sneak-right-click a loot spawner with this to put one in: its batches come faster. How many it holds sets "
                + "the Speed level (lootSpawnerSpeedBlocks), and each level adds its normal speed once more: Speed I is "
                + "twice as fast, II three times, III four times. They stay in it and drop when it is broken (a wrench "
                + "keeps them in the item). By default Extra Utilities' cursed earth. An item name, optionally with :meta. "
                + "Empty, or a name that isn't an item: none can be put in (spawners that have some keep their Speed).");
        lootSpawnerSpeedBlocks = tiers(c.get(cat, "lootSpawnerSpeedBlocks", new int[] { 1, 3, 6 },
            "How many of that item a loot spawner needs in it for each Speed level, in order: by default 1 for Speed I, "
                + "3 for Speed II, 6 for Speed III. More numbers allow higher levels (each larger than the last). However "
                + "fast, a loot spawner makes at most one batch a second.")
            .getIntList(), "lootSpawnerSpeedBlocks");
        lootSpawnerSpeedBelow = c.getBoolean("lootSpawnerSpeedBelow", cat, true,
            "That item placed as a block right under a loot spawner counts as one put in, the way Extra Utilities' cursed "
                + "earth under a spawner speeds it up.");
        lootSpawnerInfernalMobs = c.getBoolean("lootSpawnerInfernalMobs", cat, true,
            "With Infernal Mobs installed, a loot spawner's mobs can be elites as real spawned mobs are (Infernal Mobs' own "
                + "rarity settings), and the elites' extra loot (enchanted armour, tools, books and so on) and XP come out "
                + "too.");
        lootSpawnerSpecialMobs = c.getBoolean("lootSpawnerSpecialMobs", cat, true,
            "With Special Mobs installed, a loot spawner's mobs are swapped for its variants as real spawned mobs are "
                + "(Special Mobs' own weights: on a GTNH server every blaze, and some zombies, creepers, skeletons and "
                + "others), and the variants' own loot comes out.");
        lootSpawnerWrench = c.getBoolean("lootSpawnerWrench", cat, true,
            "Sneak-right-click a loot spawner with a wrench (GregTech, EnderIO Yeta, AE2 quartz, BuildCraft and the like) "
                + "and it comes off as a Valier Loot Spawner item: same mob, settings and emerald block; the loot it was "
                + "keeping drops. Placing the item makes it a loot spawner again. Claims are respected. Without it, a "
                + "loot spawner can't be moved except with a dolly (players can't break one).");
        c.getCategory(cat).remove("lootSpawnerHoverName"); // 2.0.0: players see the mob and the block's own name
        lootSpawnerSpawnEggs = c.getBoolean("lootSpawnerSpawnEggs", cat, false,
            "Sneak-right-click a loot spawner with a spawn egg and it makes that mob's loot from now on, the mobs dressed "
                + "as a vanilla spawner dresses them. The egg is used up (not in creative). Claims apply, blocked mobs are "
                + "refused, and what it was keeping and its emerald block stay. Plain spawners are left alone.");
        cat = "xpcrafter";
        c.setCategoryComment(cat, "XP crafters: three of the tank below, two LV pumps, an LV conveyor, an LV robot arm, a "
            + "crafting table and an LV circuit craft a Valier XP Crafter. Placed, it fills with liquid XP like the tank it "
            + "is, makes one of the things GTNH's XP bucket crafting recipes make (a tiny pile of gallium dust from 8 "
            + "buckets' worth, and so on) whenever it has the XP for one, into its store, and hands its store to the "
            + "chests, inventories and pipes touching it. Right-click it (not holding a GregTech tool or cover) for its menu (a chest window: "
            + "its liquid XP, what it can make, its store); sneak-right-click it with what it should make to choose, with "
            + "an empty hand for its status. Clients need nothing.");
        xpCrafter = c.getBoolean("xpCrafter", cat, true,
            "XP crafters can be made and work. Off: none can be made, and existing ones stop (they keep what they know).");
        xpCrafterTank = c.getString("xpCrafterTank", cat, "gregtech:gt.blockmachines:817",
            "The GregTech tank that becomes an XP crafter: an item name with :meta. By default GT++'s Ultra Low Voltage "
                + "Fluid Tank (32,000 mB). Any GregTech tank works.");
        c.getCategory(cat)
            .remove("xpCrafterItem"); // 1.10.0 and before: the tank and this crafted one
        xpCrafterFluids = c.getStringList("xpCrafterFluids", cat, new String[] { "xpjuice" },
            "Fluid names that count as liquid XP (EnderIO's and OpenBlocks' are both xpjuice). Crafting recipes made only "
                + "of containers of these (the XP buckets) are what XP crafters can make; a recipe's cost is the liquid XP "
                + "in its containers.");
        xpCrafterSolidXp = c.getStringList("xpCrafterSolidXp", cat, new String[] { "TConstruct:oreBerries:5=250" },
            "Items an XP crafter takes as liquid XP, as item=mB (mod:item:meta=mB). It takes them, as it needs them, "
                + "from the chests and inventories touching it, and players can put them in through its menu. By "
                + "default Tinkers' Concentrated Essence Berry (what CropsNH's essence berry crop drops), 250 mB: eating "
                + "one gives 6 to 19 XP, 12.5 on average, and EnderIO and OpenBlocks count 20 mB of liquid XP a point.");
        xpCrafterFullItem = c.getString("xpCrafterFullItem", cat, "minecraft:emerald_block",
            "Sneak-right-click an XP crafter with this (or click full dust in its menu holding it) and it makes the whole "
                + "dust instead of a tiny or small pile (a "
                + "gallium dust instead of a tiny pile), for xpCrafterTinyTimes or xpCrafterSmallTimes the liquid XP. The "
                + "item is kept in it (not in creative): doing it again, or a sneaking hit with an empty hand, switches that "
                + "off and gives it back; breaking the crafter keeps it in the item. Empty, or a name that isn't an item: it "
                + "can't be switched on or off.");
        xpCrafterTinyTimes = c.getInt("xpCrafterTinyTimes", cat, 9, 1, 64,
            "How many times the liquid XP the whole dust takes instead of a tiny pile. 9: GregTech makes a dust from 9 "
                + "tiny piles.");
        xpCrafterSmallTimes = c.getInt("xpCrafterSmallTimes", cat, 4, 1, 64,
            "How many times the liquid XP the whole dust takes instead of a small pile. 4: GregTech makes a dust from 4 "
                + "small piles.");
        xpCrafterCostPercent = c.getInt("xpCrafterCostPercent", cat, 100, 1, 1000,
            "Every XP recipe's liquid XP, in percent of what GTNH's XP bucket recipe takes. 100: the same (a tiny pile of "
                + "gallium dust takes 8,000 mB); 25: a quarter (2,000 mB). Items set in xpCrafterCosts take what is set "
                + "there instead. The whole dust (full dust on) takes xpCrafterTinyTimes or xpCrafterSmallTimes times "
                + "this.");
        xpCrafterCosts = c.getStringList("xpCrafterCosts", cat, new String[0],
            "The liquid XP one craft of an item takes, as item=mB, instead of GTNH's cost and xpCrafterCostPercent. The "
                + "item is what a liquid XP recipe makes: an ore dictionary name, e.g. dustTinyGallium=2000, or an item name "
                + "(mod:item or mod:item:meta). The whole dust (full dust on) still takes xpCrafterTinyTimes or "
                + "xpCrafterSmallTimes times it. An entry that sets nothing is named in the server log.");
        chainArmourFullDust = c.getBoolean("chainArmourFullDust", "macerator", true,
            "Chain armour macerates into whole steel dust: a chain helmet gives 1 steel dust instead of 5 small piles, "
                + "chain leggings 2 instead of 7 small piles (boots 1 and chestplates 2, as before), so a full set still "
                + "gives 6. All GregTech macerators. Clients' NEI still shows the small piles.");
        cat = "pipes";
        c.setCategoryComment(cat, "Valier item and fluid pipes. Fifteen tiers each; the lists give each tier's value in this "
            + "order: Basic, Advanced, Elite, Wireless, Superior, Ultimate, Creative (the block metadata). Players need the "
            + "same values for their menus to show them right; the server's are what count.");
        String order = " One line per tier: Basic, Advanced, Elite, Wireless, Superior, Ultimate, Creative, then Astral, "
            + "Celestial, Cosmic and Eternal, and those four again as Wireless. A face moves at its own pipe's tier, also when it links through a Wireless pipe.";
        pipeItems = pipeTiers(c.get(cat, "pipeItems", com.valier.tweaks.pipe.PipeTier.ITEMS, "Items one Extract or Request face "
            + "moves per transfer, at most (a face's own amount can be lower)." + order), com.valier.tweaks.pipe.PipeTier.ITEMS, com.valier.tweaks.pipe.PipeTier.OLD_WIRELESS);
        pipeFluids = pipeTiers(c.get(cat, "pipeFluids", com.valier.tweaks.pipe.PipeTier.FLUIDS, "Fluid (mB) one Extract or "
            + "Request face moves per transfer, at most." + order), com.valier.tweaks.pipe.PipeTier.FLUIDS, com.valier.tweaks.pipe.PipeTier.OLD_WIRELESS_FLUID);
        pipeEssentia = pipeTiers(c.get(cat, "pipeEssentia", com.valier.tweaks.pipe.PipeTier.ESSENTIA, "2.8.0: essentia one Essentia "
            + "Tube Extract or Request face moves per transfer, at most." + order), com.valier.tweaks.pipe.PipeTier.ESSENTIA, com.valier.tweaks.pipe.PipeTier.OLD_WIRELESS);
        pipeTicks = tiers(c.get(cat, "pipeTicks", com.valier.tweaks.pipe.PipeTier.TICKS, "Ticks between an Extract or "
            + "Request face's transfers (20 = once a second)." + order), com.valier.tweaks.pipe.PipeTier.TICKS);
        pipeMaxSleepTicks = c.getInt("pipeMaxSleepTicks", cat, 100, 20, 1200, "A face that finds nothing to do waits twice as "
            + "long each time, up to this many ticks (a change in the block it touches wakes it sooner).");
        pipeBudgetMicros = c.getInt("pipeBudgetMicros", cat, 2000, 100, 50000, "At most this many microseconds a tick on "
            + "pipes; faces still due wait for the next tick.");
        pipeNetworkMax = c.getInt("pipeNetworkMax", cat, 4096, 1, 1000000, "A network of more pipes than this does nothing "
            + "(a safety limit against huge accidental networks).");
        pipeWirelessCrossDimension = c.getBoolean("pipeWirelessCrossDimension", cat, true, "Wireless pipes link across "
            + "dimensions (both ends' chunks must be loaded either way).");
        conduitGlowPulse = c.getBoolean("conduitGlowPulse", cat, true, "Players' computers: the glow strips on Valier "
            + "Conduits pulse slowly (one shared animated texture, nothing per conduit). False: they glow steadily. Takes "
            + "effect for chunks drawn after it changes (rejoin).");
        pipeHeldStacks = c.getInt("pipeHeldStacks", cat, 4, 1, 64, "Stacks a face may hold back (what a block took less of than "
            + "it said and that couldn't go back); past that the oldest drops.");
        cat = "barrels";
        c.setCategoryComment(cat, "Valier Barrels: one item each, lots of it. Fourteen tiers (Basic, LV to UXV); "
            + "linked barrels share one store, holding the sum of their tiers.");
        barrelStacks = tiers(c.get(cat, "barrelStacks", com.valier.tweaks.storage.BarrelTier.STACKS, "Stacks of its item each "
            + "tier holds, Basic to LuV (64 stacks of iron ingots: 4,096). From ZPM on each holds 8 times the one before."), com.valier.tweaks.storage.BarrelTier.STACKS);
        barrelControllerMax = c.getInt("barrelControllerMax", cat, 2048, 1, 65536, "Barrels one Valier Barrel Controller "
            + "reaches at most (barrels touching it, or touching one that does).");
        barrelControllerRange = c.getInt("barrelControllerRange", cat, 64, 1, 512, "How far (blocks, along each axis) a "
            + "Barrel Controller reaches barrels from itself.");
        cat = "quests";
        c.setCategoryComment(cat, "The Valier Logistics quest line (BetterQuesting): Valier pipes, barrels and the Valier Grid.");
        questsAutoInstall = c.getBoolean("questsAutoInstall", cat, true, "Add the Valier Logistics quest line to "
            + "BetterQuesting's quest database by itself at server start and after /bq_admin default load (a pack update), "
            + "when it is missing or out of date. It only adds or updates its own quests, keeps everyone's progress, and "
            + "backs up the quest database first (world/betterquesting/backup/valiertweaks-*).");
        questsPackLessons = c.getBoolean("questsPackLessons", cat, false, "Also put a few steps of ours under the text of "
            + "three of GTNH's own quests, on the Vending Machine, its uplink and the Drone Centre. Their own text and everyone's progress stay. "
            + "Switched off again, the steps already there stay until the pack's quests are loaded afresh.");
        cat = "satchels";
        c.setCategoryComment(cat, "Valier Satchels (items) and Flasks (fluids). Seven tiers each: LV, MV, HV, EV, IV, LuV, "
            + "Creative (Creative is endless whatever these say). Slots and tanks: 1 to 54.");
        satchelSlots = tiers(c.get(cat, "satchelSlots", com.valier.tweaks.storage.SatchelTier.SLOTS, "Slots of each Satchel "
            + "tier."), com.valier.tweaks.storage.SatchelTier.SLOTS);
        satchelPerSlot = tiers(c.get(cat, "satchelPerSlot", com.valier.tweaks.storage.SatchelTier.PER_SLOT, "Items one Satchel "
            + "slot holds, per tier."), com.valier.tweaks.storage.SatchelTier.PER_SLOT);
        flaskTanks = tiers(c.get(cat, "flaskTanks", com.valier.tweaks.storage.SatchelTier.TANKS, "Tanks of each Flask tier."),
            com.valier.tweaks.storage.SatchelTier.TANKS);
        flaskPerTank = tiers(c.get(cat, "flaskPerTank", com.valier.tweaks.storage.SatchelTier.PER_TANK, "mB one Flask tank "
            + "holds, per tier."), com.valier.tweaks.storage.SatchelTier.PER_TANK);
        cat = "grid";
        c.setCategoryComment(cat, "The Valier Grid: wireless EU and RF. Plugs take power in, points send it out, cells store "
            + "it, controllers charge players' items. Thirteen tiers, LV to UXV, at GregTech's voltages.");
        gridAmps = c.getInt("gridAmps", cat, 4, 1, 64, "A quarter of the amps a plug takes and a point sends a "
            + "tick at LV to EV, at its tier's voltage; IV to UV: 4 times those of EV, UHV to UXV: 16 times (4: 16, 64 and 256 A).");
        double[] cells = c.get(cat, "gridCellEu", toDoubles(com.valier.tweaks.grid.GridTier.CELL_EU), "EU each Grid Cell tier holds.")
            .getDoubleList();
        gridCellEu = new long[com.valier.tweaks.grid.GridTier.CELL_EU.length];
        for (int i = 0; i < gridCellEu.length; i++) gridCellEu[i] = i < cells.length ? (long) Math.max(1, cells[i])
            : com.valier.tweaks.grid.GridTier.CELL_EU[i];
        gridRfToEu = c.getBoolean("gridRfToEu", cat, false, "RF that comes in may go out as EU (GregTech machines). Off, as "
            + "GregTech itself has it in this pack: RF only goes out as RF.");
        gridRfPerEu = c.getFloat("gridRfPerEu", cat, 3.6F, 0.1F, 100F, "RF per EU, both ways (GregTech's own rate is 3.6).");
        gridControllerCrossDimension = c.getBoolean("gridControllerCrossDimension", cat, true, "Controllers charge players in "
            + "any dimension (else only in their own).");
        gridLossPercent = c.getInt("gridLossPercent", cat, 0, 0, 90, "EU (and RF) lost on the way, as a percentage of what arrives: "
            + "at 10, 100 EU delivered costs the network 110. 0: nothing is lost.");
        cat = "permissions";
        c.setCategoryComment(cat, "Who may op, and WorldEdit by ServerUtilities rank.");
        opLock = c.getBoolean("opLock", cat, false, "Only the server console can op anyone: /op from a player (whatever their "
            + "op level or rank), a command block or RCON is refused and logged. /deop and every other command work as before.");
        opQuiet = c.getBoolean("opQuiet", cat, false, "The console's /op and /deop tell nobody in game (vanilla shows every op "
            + "online, the newly opped player too, a grey \"[Server: Opped X]\" line). Only the console sees it.");
        worldEditRanks = c.getBoolean("worldEditRanks", cat, true, "WorldEdit also asks the player's ServerUtilities rank, so a "
            + "rank with worldedit: true (or single worldedit.* nodes) gets WorldEdit without op. Ops keep it either way.");
        cat = "moon";
        c.setCategoryComment(cat, "Moon biomes (2.6.0): Galacticraft's Moon gets real biome terrain.");
        moonBiomes = c.getBoolean("moonBiomes", cat, false, "New Moon chunks are made with ten living, alien biomes (Silverwood "
            + "Forest, Glowcap Jungle, Starbloom Meadows, Crystal Grove, Mare Lakes, Moss Craters, Rille Gardens, Frost Hollows, "
            + "Highland Peaks, Barren Regolith) instead of one flat biome; still no air. Chunks already made stay as they are. Ores, dungeons, villages, meteors and mobs are Galacticraft's and "
            + "GregTech's as before. Server only (players still need Valier Tweaks 2.6 for the new blocks).");
        moonBiomeIds = c.get(cat, "moonBiomeIds", moonBiomeIds, "The ten biomes' IDs, in the order above. Each must be free; "
            + "if one isn't, the log says so and lists free ones, and the biomes are off. Players' configs should match the "
            + "server's (only F3's biome name uses them).").getIntList();
        moonBiomeSize = c.getInt("moonBiomeSize", cat, 7, 4, 10, "Biome size: each first cell is 4 x 2^size blocks across "
            + "(7: 512); neighbouring cells of the same biome join.");
        moonTradesOn = c.getBoolean("moonTradesOn", cat, true, "2.8.0: Galacticraft's alien villagers trade: right-click one for "
            + "the vanilla trade menu. Each is an Outfitter (space gear), Prospector (Moon resources) or Gardener (living-Moon "
            + "flora), paid in raw meteoric iron or meteoric iron ingots. Server side.");
        moonTrades = c.getStringList("moonTrades", cat, com.valier.tweaks.moon.AlienTradeDefaults.LINES, "What they sell: "
            + "\"kind|item|count|price|currency\". kind: outfitter, prospector or gardener; item: modid:name, modid:name:meta or "
            + "ore:oreDictName (its first item); price 1 to 128; currency raw (raw meteoric iron, the default) or ingot. Lines "
            + "naming nothing in the pack are left out (the log lists them). No schematics or anything above the Moon's tier.");
        cat = "planets";
        c.setCategoryComment(cat, "Mars, Phobos and Deimos biomes (2.9.0), as the Moon's: living biome terrain, villages of their own peoples, trades and loot.");
        marsBiomes = c.getBoolean("marsBiomes", cat, false, "New Mars chunks are made with fourteen biomes (six common, four uncommon "
            + "and four rare: Bloodglass Wastes, Sporeheart Jungle, Skyrock Spires, Ruins of the First Ones), and Verdani villages. Chunks "
            + "already made stay as they are. Its dungeon and boss, caverns, Slimeling eggs, Desh, GregTech ores, meteors and mobs are kept.");
        phobosBiomes = c.getBoolean("phobosBiomes", cat, false, "New Phobos chunks get six biomes (rare: Shattered Halo, Dreaming Hollow) and kobold warrens.");
        deimosBiomes = c.getBoolean("deimosBiomes", cat, false, "New Deimos chunks get six biomes (rare: Mirror Pools, Whispering Monoliths) and goblin huts.");
        marsBiomeIds = c.get(cat, "marsBiomeIds", marsBiomeIds, "Mars' fourteen biome IDs. Each must be free (the log lists free ones if not). IDs over 255 need EndlessIDs (in GTNH); they keep the overworld's biome mutations (ID + 128) away from them.").getIntList();
        phobosBiomeIds = c.get(cat, "phobosBiomeIds", phobosBiomeIds, "Phobos' six biome IDs.").getIntList();
        deimosBiomeIds = c.get(cat, "deimosBiomeIds", deimosBiomeIds, "Deimos' six biome IDs.").getIntList();
        planetBiomeSize = c.getInt("planetBiomeSize", cat, 7, 4, 10, "Biome size on all three: each first cell is 4 x 2^size blocks across (7: 512).");
        planetTradesOn = c.getBoolean("planetTradesOn", cat, true, "Mars', Phobos' and Deimos' peoples trade (needs moonTradesOn too).");
        tradePricePercent = c.getInt("tradePricePercent", cat, 50, 1, 1000, "2.13.0: every planet and moon trade (the Moon's too) costs this percent of "
            + "its line's price, rounded up, at least 1.");
        eliteVillagerChance = c.getInt("eliteVillagerChance", cat, 15, 0, 100, "2.13.0: percent of planet and moon villagers that are elites. Elites "
            + "also sell the top end of their world's range: trades in the dear currency (compressed meteoric iron, meteoric steel blocks"
            + "), lines ending in |elite, and the top end's loot bag. The others sell the rest.");
        lootBagTrades = c.getBoolean("lootBagTrades", cat, true, "2.13.0: villagers on every planet and moon sell Enhanced Loot Bags' tier bags for "
            + "their world's GregTech range (rocket tier 1 HV-EV, 2 EV-IV, 3-4 IV-LuV, 5-6 LuV-ZPM, 7 ZPM-UV, 8-9 UV-UHV): the low end's bag from "
            + "everyone, the top end's from elites only.");
        lootBagFortuneOnly = c.getBoolean("lootBagFortuneOnly", cat, true, "2.13.0: a loot bag upgrades to its enchanted version with only the "
            + "bag and a Fortune III book (crafting table or LV assembler), not the GTNH core mod's extra parts.");
        lootBagPrices = c.getStringList("lootBagPrices", cat, lootBagPrices, "2.13.0: loot bag prices by band: \"band|low end price|currency|top end "
            + "price|currency\" (currencies as the trade lines).");
        planetTrades = c.getStringList("planetTrades", cat, com.valier.tweaks.planet.PlanetTradeDefaults.LINES, "What they sell: "
            + "\"planet:kind|item|count|price|currency\". planet: mars, phobos, deimos or moons (both moons); kind: outfitter, prospector, "
            + "gardener or mystic (moons only); currency raw, ingot or compressed (compressed meteoric iron). Nothing above the planet's tier.");
        planetLoot = c.getStringList("planetLoot", cat, com.valier.tweaks.planet.PlanetTradeDefaults.LOOT, "Chest loot: "
            + "\"table|item|min|max|weight\". table: ruins (Mars' ruins, low tier), cache:phobos (Shattered Halo) or cache:deimos "
            + "(Whispering Monoliths). An item may end in {nbt}.");
        cat = "band1"; // 2.10.0
        c.setCategoryComment(cat, "Band I's worlds (2.10.0): Ceres, Europa, Ganymede, Callisto and Ross 128 b get living biomes, villages of "
            + "their own peoples, trades and caches; the Asteroids get asteroid kinds. Each world's own dungeon, boss, ores, GregTech veins, "
            + "meteors and mobs are kept. Chunks already made stay as they are.");
        String[] what = { "seven biomes (rare: Saltspire Mount, Geode Hollow) and Saltdelver hill-halls; its dungeon and Blaze Boss are kept",
            "nine biomes on its own ice crust (rare: Abyssal Windows, Drowned Spires) and Merrow ice-halls; the crust, ocean and geysers are kept",
            "eight biomes (rare: Floating Lodestones, Hall of Currents) and Lodekin ring-towns",
            "seven biomes (rare: Stillwood, Elder Cairns) and Lodekin elders' outposts",
            "six biomes in about a quarter of new land (rare: Flarescar Barrens, Starwell Glade) and Hearthkin farm villages; vanilla's biomes, "
                + "BartWorks' ruins and terrain are kept" };
        int[] count = { 7, 9, 8, 7, 6 };
        for (int i = 0; i < 5; i++) {
            String k = BAND1_KEYS[i];
            band1Biomes[i] = c.getBoolean(k + "Biomes", cat, false, "New chunks get " + what[i] + ".");
            band1BiomeIds[i] = c.get(cat, k + "BiomeIds", band1BiomeIds[i], count[i] + " biome IDs, each free (the log lists free ones if not).").getIntList();
        }
        asteroidKinds = c.getBoolean("asteroidKinds", cat, false, "New asteroids get kinds: frost-shells, moss caps, crystal studs, drift-trees "
            + "and shard halos. Only the rocks' outer blocks change; the asteroid stone inside, its ores and GregTech's asteroids are kept.");
        band1Trades = c.getStringList("band1Trades", cat, com.valier.tweaks.planet.BandOneDefaults.LINES, "What band I's peoples sell, as "
            + "planetTrades: world ceres, europa, ganymede, callisto, ross128b, asteroids or band1 (all of them), or several with commas. Paid in "
            + "meteoric iron. Mystic only on Callisto. Nothing above band I's tier.");
        band1Loot = c.getStringList("band1Loot", cat, com.valier.tweaks.planet.BandOneDefaults.LOOT, "Cache loot, as planetLoot: table "
            + "cache:ceres, cache:europa, cache:ganymede, cache:callisto or cache:ross128b.");
        band1BossLoot = c.getStringList("band1BossLoot", cat, com.valier.tweaks.planet.BandOneDefaults.BOSS_LOOT, "Dungeon, guardian and rare "
            + "boss loot, as planetLoot: tables dungeon:<world> (chest rooms), treasure:<world> (the locked treasure), guardian:<world> and boss:<world>.");
        bossHealthScale = c.get(cat, "bossHealthScale", 1.0, "Band I bosses' health, times their own (rare bosses 180 to 250, guardians 320 to 360).").getDouble();
        bossDamageScale = c.get(cat, "bossDamageScale", 1.0, "Band I bosses' melee damage, times their own (7 to 12).").getDouble();
        bossRearmDays = c.getInt("bossRearmDays", cat, 5, 1, 365, "In-game days after a lair's boss dies before it is back (on the next load of its chunk).");
        bossRoamCooldownDays = c.getInt("bossRoamCooldownDays", cat, 3, 1, 365, "In-game days a 32x32 chunk region waits between roaming bosses.");
        cat = "band2"; // 2.11.0
        c.setCategoryComment(cat, "Band II's worlds (2.11.0): Io, Mercury, Venus, Enceladus, Titan, Oberon, Miranda, Ross 128 ba, Proteus and "
            + "Triton get living biomes, villages of their own peoples, trades, caches, dungeons and rare bosses. Each world's own dungeon and boss "
            + "(Io, Enceladus, Proteus), ores, GregTech veins, meteors, hazards and mobs are kept. Chunks already made stay as they are.");
        String[] what2 = { "nine biomes (rare: Ember Choir, Glassfire Sea) and Slagborn forge-villages; its dungeon and Ghast Boss are kept",
            "eight biomes (rare: Shadowfrost Craters, Solar Forge), Duskling villages and the Sunken Observatory",
            "ten biomes (rare: Thunderglass Spires, Cinderbloom Gorge, Veiled Caldera), Emberkin villages and the Storm Temple; its storms are kept",
            "eight biomes (rare: Ringshadow Vale, The Breathing Deep) and Lanternfolk outposts; its dungeon, Crystal Boss and crystals are kept",
            "ten biomes over its methane seas (rare: Lantern Mire, Amber Labyrinth, The Still Sea), Lanternfolk villages and the Drowned Lantern Temple",
            "seven biomes (rare: Hollow Crown, Gloamwater Basin), Gloamfolk towns and the Starless Crypt",
            "seven biomes (rare: Stitched Lands, Veil Falls), Gloamfolk cliff halls and the Seam Vault",
            "seven biomes on its own terrain (rare: Red Glass Basin, Hanging Embers), Hearthkin miners and the Ember Forge",
            "seven biomes (rare: Gel Cathedral, Nightroot Expanse) and Nixie outposts; its dungeon and Slime Boss are kept",
            "eight biomes (rare: Glassheart Caldera, Starfall Fields), Nixie villages and the Backward Spire" };
        for (int i = 0; i < 10; i++) {
            String k = BAND2_KEYS[i];
            band2Biomes[i] = c.getBoolean(k + "Biomes", cat, false, "New chunks get " + what2[i] + ".");
            band2BiomeIds[i] = c.get(cat, k + "BiomeIds", band2BiomeIds[i], BAND2_COUNTS[i] + " biome IDs, each free (the log lists free ones if not).")
                .getIntList();
        }
        band2Trades = c.getStringList("band2Trades", cat, com.valier.tweaks.planet.BandTwoDefaults.LINES, "What band II's peoples sell, as "
            + "planetTrades: world io, mercury, venus, enceladus, titan, oberon, miranda, ross128ba, proteus, triton or band2 (all of them), or several "
            + "with commas; currency steel (meteoric steel ingots) or steelblock (meteoric steel blocks). Nothing above band II's tier.");
        band2Loot = c.getStringList("band2Loot", cat, com.valier.tweaks.planet.BandTwoDefaults.LOOT, "Cache loot, as planetLoot: table cache:<world>.");
        band2BossLoot = c.getStringList("band2BossLoot", cat, com.valier.tweaks.planet.BandTwoDefaults.BOSS_LOOT, "Dungeon, guardian and rare "
            + "boss loot, as band1BossLoot: tables dungeon:<world>, treasure:<world>, guardian:<world> and boss:<world>.");
        cat = "band3"; // 2.12.0
        c.setCategoryComment(cat, "Band III's GalaxySpace worlds (2.12.0): Makemake, Pluto, Haumea, Alpha Centauri Bb, Barnarda E, Barnarda F, Vega B and "
            + "T Ceti E get living biomes. Each world's own dungeon and boss (Pluto), ores, GregTech veins, meteors, hazards and mobs are kept. "
            + "Chunks already made stay as they are.");
        String[] what3 = { "six biomes of red ice (rare: Ruby Glacier, Sky-Egg Hollow)",
            "nine biomes (rare: Heartglass, Howling Barrows); its dungeon and Wolf Boss are kept",
            "six biomes of crystal ice (rare: Shatter Fields, Prism Vault)",
            "eight biomes under two suns (rare: Dragonbone Fields, The Sunwell)",
            "seven biomes under heavy air (rare: Pressure Gardens, The Anvil)",
            "seven biomes (rare: The Eye, Starbridge)",
            "eight biomes under the blue star (rare: Lightfall Canyon, The Spectrum)",
            "nine biomes of its ocean (rare: Bioluminescent Bay, The Drowned Arch, Abyss)" };
        for (int i = 0; i < 8; i++) {
            String k = BAND3_KEYS[i];
            band3Biomes[i] = c.getBoolean(k + "Biomes", cat, false, "New chunks get " + what3[i] + ".");
            band3BiomeIds[i] = c.get(cat, k + "BiomeIds", band3BiomeIds[i], BAND3_COUNTS[i] + " biome IDs, each free (the log lists free ones if not).")
                .getIntList();
        }
        band3Trades = c.getStringList("band3Trades", cat, com.valier.tweaks.planet.BandThreeDefaults.LINES, "What band III's peoples sell, as "
            + "planetTrades: world makemake, pluto, haumea, acentauri, barnardae, barnardaf, vegab, tcetie or band3 (all of them), or several "
            + "with commas; currency steel (meteoric steel ingots) or steelblock (meteoric steel blocks). Nothing above band III's tier.");
        band3Loot = c.getStringList("band3Loot", cat, com.valier.tweaks.planet.BandThreeDefaults.LOOT, "Cache loot, as planetLoot: table cache:<world>.");
        band3BossLoot = c.getStringList("band3BossLoot", cat, com.valier.tweaks.planet.BandThreeDefaults.BOSS_LOOT, "Dungeon, guardian and rare "
            + "boss loot, as band1BossLoot: tables dungeon:<world>, treasure:<world>, guardian:<world> and boss:<world>.");
        cat = "amunra"; // 2.13.0
        c.setCategoryComment(cat, "Amun-Ra's worlds (2.13.0): Neper, Maahes, Anubis, Horus and Seth get living biomes. Amun-Ra's own villages "
            + "(Anubis), pyramids and Mummy Boss (Horus), volcanoes, crystal formations, ores, GregTech veins, hazards and mobs are kept. "
            + "Chunks already made stay as they are.");
        String[] what4 = { "ten biomes of the garden world (rare: The Hanging Gardens, Starseed Grove, The Sleeping City)",
            "nine biomes of methane jungle (rare: The Breathing Grove, Glowpod Caverns, The Hive)",
            "eight biomes of frozen dust; Amun-Ra's villages are kept (rare: The Black Mirror, The Frozen Gate)",
            "eight biomes of obsidian; its pyramids are kept (rare: The Eye of Horus Plateau, The Burning Library)",
            "nine biomes of its sea under the ice (rare: The Lantern Trench, The Sunken Crown, The Silent Dark)" };
        for (int i = 0; i < 5; i++) {
            String k = AMUNRA_KEYS[i];
            amunraBiomes[i] = c.getBoolean(k + "Biomes", cat, false, "New chunks get " + what4[i] + ".");
            amunraBiomeIds[i] = c.get(cat, k + "BiomeIds", amunraBiomeIds[i], AMUNRA_COUNTS[i] + " biome IDs, each free (the log lists free ones if not).")
                .getIntList();
        }
        amunraTrades = c.getStringList("amunraTrades", cat, com.valier.tweaks.planet.BandFourDefaults.LINES, "What Amun-Ra's peoples sell, as "
            + "planetTrades: world neper, maahes, anubis, horus, seth or amunra (all of them), or several with commas; currency crystal "
            + "(mysterious crystal) or crystalblock (mysterious crystal blocks). Nothing above band III's tier.");
        amunraLoot = c.getStringList("amunraLoot", cat, com.valier.tweaks.planet.BandFourDefaults.LOOT, "Cache loot, as planetLoot: table cache:<world>.");
        amunraBossLoot = c.getStringList("amunraBossLoot", cat, com.valier.tweaks.planet.BandFourDefaults.BOSS_LOOT, "Dungeon, guardian and rare "
            + "boss loot, as band1BossLoot: tables dungeon:<world>, treasure:<world>, guardian:<world> and boss:<world>.");
        cat = "space";
        c.setCategoryComment(cat, "Space infusions (2.7.0): Thaumic Horizons self-infusions that protect on planets, alongside suits.");
        spaceInfusions = c.getBoolean("spaceInfusions", cat, true, "Self: Void Lungs (breathe without air), Self: Thermal Hide (heat "
            + "and cold) and Self: Star Skin (pressure, radiation), tiers I to III, made in Thaumic Horizons' Vat. Each tier protects on "
            + "planets of its band and below. Lost on death like Thaumic Horizons' own self-infusions. Needs Thaumic Horizons and "
            + "Galacticraft; players need Valier Tweaks 2.7 for the research.");
        spaceInfusionIdBase = c.getInt("spaceInfusionIdBase", cat, 9100, 100, 1000000, "Thaumic Horizons self-infusion IDs used: "
            + "base+1 to base+9. Change only if another mod uses these; players who have them keep the old numbers.");
        spaceBands = c.getStringList("spaceBands", cat, new String[0], "Planet bands by hand, \"dimension=band\" (1 to 3), e.g. "
            + "\"29=2\". Unlisted planets: rocket tier 1-3 is band I, 4-6 band II, 7 and up band III; a dimension without a rocket "
            + "tier (space stations) is band I.");
        cat = "thaumcraft";
        c.setCategoryComment(cat, "Endless wands (2.3.5).");
        endlessWands = c.getBoolean("endlessWands", cat, true, "Wands made with the server console's /valier wand <player> "
            + "keep their vis full while their owner carries them (or has them in an open menu, such as an Arcane Worktable). "
            + "In anyone else's hands they are plain wands. Off: every endless wand is a plain wand and /valier wand refuses.");
        if (c.hasChanged()) c.save();
    }

    /** A per-tier list; one saved before a tier existed (2.0 had four) gets that tier's default added. */
    private static double[] toDoubles(long[] v) {
        double[] d = new double[v.length];
        for (int i = 0; i < v.length; i++) d[i] = v[i];
        return d;
    }

    /** 2.25.0: a config from before the tiers above Ultimate, whose Wireless still has its first amount, gets the new one. */
    private static int[] pipeTiers(net.minecraftforge.common.config.Property p, int[] defaults, int oldWireless) {
        int[] v = p.getIntList();
        int w = com.valier.tweaks.pipe.PipeTier.WIRELESS;
        if (v.length > w && v.length <= com.valier.tweaks.pipe.PipeTier.ASTRAL && v[w] == oldWireless) {
            v = v.clone();
            v[w] = defaults[w];
            p.set(v);
        }
        return tiers(p, defaults);
    }

    private static int[] tiers(net.minecraftforge.common.config.Property p, int[] defaults) {
        int[] v = p.getIntList();
        if (v.length >= defaults.length) return v;
        int[] out = java.util.Arrays.copyOf(v, defaults.length);
        for (int i = v.length; i < defaults.length; i++) out[i] = defaults[i];
        p.set(out);
        return out;
    }
}
