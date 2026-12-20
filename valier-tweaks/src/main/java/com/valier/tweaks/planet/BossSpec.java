package com.valier.tweaks.planet;

/**
 * 2.10.0: band I's bosses (2.11.0: and band II's), as data: nine rare bosses (lair or roaming) and five dungeon guardians. Health and damage
 * are band I's (150 to 250 health, 6 to 10 melee; guardians about 1.5x), scaled by bossHealthScale and
 * bossDamageScale. Every attack is vanilla-style: melee with one effect, a bolt, a slam, a pull, a charge, a blink, a
 * howl or a small capped call of minions. See docs/planets (the per-body docs) for the looks and the drops.
 */
public enum BossSpec {

    // key, planet, kind, shape, health, damage, speed, width, height, model scale, abilities, bolt, on-hit, minion, lair, roams in, flags, unique, trophy, guardian key
    BRINE_ANCIENT("brine_ancient", "ceres", Kind.LAIR, Shape.GOLEM, 240, 9, 0.20, 1.6F, 3.1F, 1.55F, A.SLAM | A.FLASH | A.SHARDS, Bolt.SALT, Hit.NONE,
        Minion.NONE, "SALTGLOW", null, 0, BossItems.SALT_WARD, BossItems.BRINE_HEART, -1),
    PALE_LEVIATHAN("pale_leviathan", "europa", Kind.ROAM, Shape.SERPENT, 250, 10, 0.32, 2.2F, 1.5F, 1.9F, A.CHARGE | A.PULL, Bolt.NONE, Hit.SLOW,
        Minion.NONE, null, "BRINE_POOLS,ABYSSAL_WINDOWS", F.SWIM, BossItems.LANTERN, BossItems.BALEEN, -1),
    RIME_STAG("rime_stag", "europa", Kind.LAIR, Shape.QUAD, 200, 8, 0.33, 1.4F, 2.4F, 1.5F, A.CHARGE | A.FROST | A.MINIONS, Bolt.NONE, Hit.NONE,
        Minion.WISP, "RIMEGLASS", null, 0, BossItems.RIME_BOW, BossItems.RIME_ANTLER, -1),
    AURORA_WYRM("aurora_wyrm", "ganymede", Kind.ROAM, Shape.SERPENT, 180, 7, 0.42, 1.6F, 1.1F, 1.5F, A.DIVE | A.SHARDS, Bolt.SHOCK, Hit.NONE,
        Minion.NONE, null, "AURORA_STEPPE", F.FLY | F.NIGHT, BossItems.AURORA_CLOAK, BossItems.AURORA_SCALE, -1),
    IRONSHELL_MATRIARCH("ironshell_matriarch", "ganymede", Kind.LAIR, Shape.BEETLE, 250, 8, 0.23, 2.0F, 1.4F, 1.7F, A.CHARGE | A.PULL | A.MINIONS,
        Bolt.NONE, Hit.KNOCK, Minion.BEETLE, "LODESTONE_THICKET", null, 0, BossItems.PENDANT, BossItems.CARAPACE, -1),
    CAIRN_WIGHT("cairn_wight", "callisto", Kind.LAIR, Shape.BIPED, 200, 8, 0.30, 0.7F, 2.6F, 1.3F, A.BLINK | A.SHARDS, Bolt.RUNE, Hit.WITHER,
        Minion.NONE, "ELDER_CAIRNS", null, F.DORMANT, BossItems.WIGHT_HOOD, BossItems.RUNE_CLOTH, -1),
    DIMROOT_ELDER("dimroot_elder", "ross128b", Kind.LAIR, Shape.TREE, 240, 9, 0.20, 1.5F, 3.4F, 1.6F, A.SNARE | A.SLAM | A.MINIONS, Bolt.NONE,
        Hit.NONE, Minion.SPRITE, "DIMROOT", null, 0, BossItems.HEARTWOOD_CHARM, BossItems.ELDER_HEARTWOOD, -1),
    FLARE_HOUND("flare_hound", "ross128b", Kind.ROAM, Shape.QUAD, 180, 8, 0.38, 1.3F, 1.6F, 1.35F, A.HOWL, Bolt.NONE, Hit.FIRE, Minion.PUP, null,
        "EMBER_STEPPE,FLARESCAR", F.NIGHT | F.FIREPROOF | F.PACK, BossItems.FLARE_BOOTS, BossItems.FLARE_PELT, -1),
    DRIFT_WYRM("drift_wyrm", "asteroids", Kind.ROAM, Shape.SERPENT, 200, 8, 0.42, 1.6F, 1.1F, 1.6F, A.DIVE | A.SHARDS, Bolt.GRAVEL, Hit.NONE,
        Minion.NONE, null, "*", F.FLY, BossItems.DRIFT_BELT, BossItems.DRIFT_SCALE, -1),
    // the dungeon guardians: each drops its dungeon's key, which opens only its own treasure
    RIMEWARDEN("rimewarden", "europa", Kind.GUARD, Shape.SERPENT, 320, 10, 0.32, 1.4F, 1.2F, 1.6F, A.CHARGE, Bolt.NONE, Hit.SLOW, Minion.NONE, null,
        null, F.SWIM, -1, -1, 0),
    LODESTONE_COLOSSUS("lodestone_colossus", "ganymede", Kind.GUARD, Shape.GOLEM, 360, 11, 0.22, 1.6F, 3.2F, 1.6F, A.PULL | A.SLAM, Bolt.NONE,
        Hit.NONE, Minion.NONE, null, null, 0, -1, -1, 1),
    UNMOVING_KING("unmoving_king", "callisto", Kind.GUARD, Shape.GOLEM, 350, 12, 0.20, 1.6F, 3.4F, 1.7F, A.SLAM | A.MINIONS, Bolt.NONE, Hit.NONE,
        Minion.STONE, null, null, F.STILL, -1, -1, 2),
    FLARE_WARDEN("flare_warden", "ross128b", Kind.GUARD, Shape.BIPED, 320, 10, 0.27, 0.8F, 2.6F, 1.3F, A.SHARDS | A.FIRE_FLOOR, Bolt.FIRE, Hit.NONE,
        Minion.NONE, null, null, F.FIREPROOF, -1, -1, 3),
    ROCK_EATER("rock_eater", "asteroids", Kind.GUARD, Shape.SERPENT, 330, 10, 0.30, 1.4F, 1.3F, 1.7F, A.SHARDS | A.CHARGE, Bolt.GRAVEL, Hit.NONE,
        Minion.NONE, null, null, 0, -1, -1, 4),
    // 2.11.0: band II's nineteen rare bosses (300 to 500 health, 10 to 16 melee)
    BRIMSTONE_BEHEMOTH("brimstone_behemoth", "io", Kind.LAIR, Shape.QUAD, 480, 15, 0.22, 2.0F, 2.0F, 1.9F, A.SLAM | A.SHARDS, Bolt.FIRE, Hit.FIRE,
        Minion.NONE, "IO_LAVA_BASINS", null, F.FIREPROOF, BossItems.BRIMSTONE_MAUL, BossItems.BRIMSTONE_HEART, -1),
    PLUME_WRAITH("plume_wraith", "io", Kind.ROAM, Shape.BIPED, 340, 11, 0.40, 0.8F, 2.4F, 1.4F, A.FLASH | A.SHARDS | A.DIVE, Bolt.ASH, Hit.NONE,
        Minion.NONE, null, "IO_PLUMES", F.FLY | F.FIREPROOF, BossItems.ASH_VEIL, BossItems.WRAITH_ASH, -1),
    SCARP_BASILISK("scarp_basilisk", "mercury", Kind.LAIR, Shape.QUAD, 420, 13, 0.30, 1.6F, 1.2F, 1.7F, A.GAZE | A.SLAM, Bolt.NONE, Hit.NONE,
        Minion.NONE, "MER_SCARPS", null, F.FIREPROOF, BossItems.BASILISK_DAGGER, BossItems.BASILISK_EYE, -1),
    MIRROR_WRAITH("mirror_wraith", "mercury", Kind.ROAM, Shape.BIPED, 320, 11, 0.36, 0.7F, 2.4F, 1.3F, A.FLASH | A.MINIONS | A.SHARDS, Bolt.FIRE,
        Hit.NONE, Minion.DECOY, null, "MER_SOLAR_FORGE,MER_IRON_GLASS", F.DAY | F.FIREPROOF, BossItems.MIRROR_AMULET, BossItems.MIRROR_SHARD, -1),
    DOME_TORTOISE("dome_tortoise", "venus", Kind.LAIR, Shape.BEETLE, 500, 12, 0.18, 2.2F, 1.8F, 2.0F, A.SHARDS | A.SLAM, Bolt.FIRE, Hit.NONE,
        Minion.NONE, "VEN_DOMES", null, F.FIREPROOF | F.SHELL, BossItems.DOME_PLATE, BossItems.DOME_SCUTE, -1),
    ACID_WYRM("acid_wyrm", "venus", Kind.ROAM, Shape.SERPENT, 380, 13, 0.34, 1.6F, 1.2F, 1.7F, A.CHARGE | A.SHARDS, Bolt.ACID, Hit.POISON,
        Minion.NONE, null, "VEN_ACID", F.FIREPROOF, BossItems.ACID_FANG, BossItems.ACID_TOOTH, -1),
    CINDERBLOOM_QUEEN("cinderbloom_queen", "venus", Kind.LAIR, Shape.TREE, 420, 12, 0.0, 1.6F, 3.0F, 1.7F, A.SHARDS | A.MINIONS | A.SLAM, Bolt.FIRE,
        Hit.NONE, Minion.SPROUT, "VEN_CINDERBLOOM", null, F.FIREPROOF | F.ROOTED, BossItems.T + BossItems.QUEENS_SEED, -1, -1),
    PLUME_SERPENT("plume_serpent", "enceladus", Kind.ROAM, Shape.SERPENT, 380, 12, 0.42, 1.6F, 1.1F, 1.8F, A.DIVE | A.FROST | A.PULL, Bolt.NONE,
        Hit.SLOW, Minion.NONE, null, "ENC_STRIPES", F.FLY, BossItems.PLUME_SPEAR, BossItems.PLUME_COIL, -1),
    DEEP_MOTHER("deep_mother", "enceladus", Kind.LAIR, Shape.TREE, 460, 12, 0.0, 1.8F, 2.6F, 1.8F, A.PULL | A.FLASH | A.MINIONS, Bolt.NONE, Hit.NONE,
        Minion.WISP, "ENC_BREATHING_DEEP", null, F.ROOTED, BossItems.DEEP_PEARL, BossItems.GLOW_TENDRIL, -1),
    METHANE_KRAKEN("methane_kraken", "titan", Kind.ROAM, Shape.SERPENT, 440, 13, 0.32, 2.0F, 1.4F, 2.0F, A.PULL | A.FLASH, Bolt.NONE, Hit.SLOW,
        Minion.NONE, null, "TIT_SEAS,TIT_STILL_SEA", F.SWIM, BossItems.KRAKENS_GRIP, BossItems.KRAKEN_BEAK, -1),
    AMBER_SLEEPER("amber_sleeper", "titan", Kind.LAIR, Shape.BEETLE, 420, 14, 0.30, 1.8F, 1.6F, 1.8F, A.CHARGE | A.SHARDS | A.MINIONS, Bolt.RESIN,
        Hit.NONE, Minion.MITE, "TIT_AMBER", null, F.DORMANT, BossItems.T + BossItems.SLEEPERS_AMBER, -1, -1),
    CRYOVOLCANO_DRAKE("cryovolcano_drake", "titan", Kind.LAIR, Shape.QUAD, 460, 14, 0.28, 1.8F, 2.0F, 1.9F, A.SHARDS | A.SLAM | A.FROST, Bolt.FROST,
        Hit.NONE, Minion.NONE, "TIT_CRYOVOLCANO", null, 0, BossItems.FROSTHEART_CHARM, BossItems.DRAKE_FROSTHEART, -1),
    DUSKCAP_SHAMBLER("duskcap_shambler", "oberon", Kind.LAIR, Shape.TREE, 440, 13, 0.22, 1.5F, 3.0F, 1.6F, A.SPORES | A.SLAM | A.MINIONS, Bolt.NONE,
        Hit.NONE, Minion.SPORELING, "OBE_DUSKCAP", null, 0, BossItems.SHAMBLERS_CENSER, BossItems.SHAMBLER_CAP, -1),
    CROWN_WARDEN("crown_warden", "oberon", Kind.LAIR, Shape.GOLEM, 500, 15, 0.20, 1.4F, 3.0F, 1.6F, A.SLAM | A.SHARDS, Bolt.CRYSTAL, Hit.NONE,
        Minion.NONE, "OBE_HOLLOW_CROWN", null, F.DORMANT | F.REFLECT, BossItems.CROWN_HELM, BossItems.CROWN_SHARD, -1),
    CLIFF_HUNTER("cliff_hunter", "miranda", Kind.LAIR, Shape.QUAD, 400, 14, 0.36, 1.4F, 1.4F, 1.6F, A.CHARGE | A.HOWL, Bolt.NONE, Hit.KNOCK,
        Minion.NONE, "MIR_RUPES", null, 0, BossItems.CLIFF_GAUNTLETS, BossItems.CLIFF_CLAW, -1),
    RED_EYED_STALKER("red_eyed_stalker", "ross128ba", Kind.ROAM, Shape.QUAD, 360, 13, 0.40, 1.2F, 1.8F, 1.5F, A.CHARGE | A.VANISH, Bolt.NONE,
        Hit.WITHER, Minion.NONE, null, "RBA_REGOLITH", F.NIGHT, BossItems.STALKERS_EYE, BossItems.STALKER_EYE, -1),
    NIGHTROOT_HEART("nightroot_heart", "proteus", Kind.LAIR, Shape.TREE, 500, 13, 0.0, 1.8F, 3.0F, 1.8F, A.ROOTS | A.SHARDS | A.MINIONS, Bolt.SAP,
        Hit.NONE, Minion.CRAWLER, "PRO_NIGHTROOT", null, F.ROOTED, BossItems.T + BossItems.NIGHTROOT_CORE, -1, -1),
    GEYSER_TITAN("geyser_titan", "triton", Kind.LAIR, Shape.GOLEM, 500, 15, 0.22, 1.6F, 3.2F, 1.7F, A.ROOTS | A.FROST | A.SHARDS, Bolt.FROST,
        Hit.NONE, Minion.NONE, "TRI_GEYSERS", null, 0, BossItems.GEYSER_BOOTS, BossItems.TITANS_FROST, -1),
    STARFALLEN("starfallen", "triton", Kind.ROAM, Shape.BIPED, 360, 12, 0.32, 0.8F, 2.8F, 1.4F, A.SHARDS | A.BLINK | A.FLASH, Bolt.STAR, Hit.NONE,
        Minion.NONE, null, "TRI_STARFALL", F.NIGHT, BossItems.T + BossItems.FALLEN_STAR, -1, -1),
    // band II's seven dungeon guardians (dungeons 5 to 11)
    SUNWARDEN("sunwarden", "mercury", Kind.GUARD, Shape.GOLEM, 620, 17, 0.22, 1.4F, 3.0F, 1.6F, A.SHARDS | A.CHARGE, Bolt.FIRE, Hit.NONE, Minion.NONE,
        null, null, F.FIREPROOF, -1, -1, 5),
    STORMCALLER("stormcaller", "venus", Kind.GUARD, Shape.SERPENT, 600, 16, 0.14, 1.6F, 1.4F, 1.9F, A.LIGHTNING | A.SHARDS, Bolt.ACID, Hit.NONE,
        Minion.NONE, null, null, F.FIREPROOF, -1, -1, 6),
    HAZE_COLOSSUS("haze_colossus", "titan", Kind.GUARD, Shape.GOLEM, 650, 17, 0.20, 1.8F, 3.4F, 1.8F, A.FLASH | A.SLAM | A.MINIONS, Bolt.NONE,
        Hit.NONE, Minion.CLOUD, null, null, 0, -1, -1, 7),
    GLOAM_LICH("gloam_lich", "oberon", Kind.GUARD, Shape.BIPED, 600, 16, 0.28, 0.8F, 2.8F, 1.4F, A.SHARDS | A.MINIONS, Bolt.DARK, Hit.NONE,
        Minion.SKELETON, null, null, 0, -1, -1, 8),
    SEAMSTRESS("seamstress", "miranda", Kind.GUARD, Shape.BIPED, 600, 16, 0.30, 0.8F, 3.0F, 1.5F, A.SNARE | A.SHARDS, Bolt.NEEDLE, Hit.NONE,
        Minion.NONE, null, null, 0, -1, -1, 9),
    CINDER_SMITH("cinder_smith", "ross128ba", Kind.GUARD, Shape.GOLEM, 640, 18, 0.22, 1.6F, 3.0F, 1.6F, A.SLAM | A.FIRE_FLOOR, Bolt.NONE, Hit.FIRE,
        Minion.NONE, null, null, F.FIREPROOF, -1, -1, 10),
    RETROGRADE("retrograde", "triton", Kind.GUARD, Shape.GOLEM, 620, 16, 0.30, 1.2F, 2.4F, 1.5F, A.SHARDS | A.BLINK, Bolt.FROST, Hit.NONE,
        Minion.NONE, null, null, F.FLY, -1, -1, 11),
    // 2.12.0: band III's eleven rare bosses (600 to 1000 health, 16 to 22 melee)
    BARROW_KING("barrow_king", "pluto", Kind.LAIR, Shape.BIPED, 900, 22, 0.26, 1.0F, 3.2F, 1.8F, A.SHARDS | A.FROST | A.MINIONS, Bolt.RUNE, Hit.SLOW, Minion.PUP, "PLU_BARROWS", null, F.DORMANT, BossItems.BARROW_CROWN, BossItems.BARROW_RUNE, -1),
    HEART_WARDEN("heart_warden", "pluto", Kind.LAIR, Shape.GOLEM, 1000, 20, 0.18, 1.6F, 3.2F, 1.8F, A.SHARDS | A.FROST | A.SLAM, Bolt.FROST, Hit.SLOW, Minion.NONE, "PLU_HEARTGLASS", null, F.SHELL, BossItems.HEARTGLASS_LENS, BossItems.HEARTGLASS_CORE, -1),
    HATCHLING("hatchling", "makemake", Kind.LAIR, Shape.QUAD, 700, 18, 0.38, 1.6F, 1.8F, 1.7F, A.CHARGE | A.SHARDS | A.HOWL, Bolt.GRAVEL, Hit.NONE, Minion.NONE, "MAK_SKY_EGG", null, F.DORMANT, BossItems.SHELL_CHARM, BossItems.EGG_SHELL, -1),
    PRISM_WYRM("prism_wyrm", "haumea", Kind.ROAM, Shape.SERPENT, 750, 18, 0.42, 1.6F, 1.1F, 1.8F, A.DIVE | A.FLASH | A.SHARDS, Bolt.CRYSTAL, Hit.NONE, Minion.NONE, null, "HAU_SHATTER,HAU_PRISM", F.FLY, BossItems.T + BossItems.PRISM_SCALE, -1, -1),
    TWIN_SUN_PHOENIX("twin_sun_phoenix", "acentauri", Kind.ROAM, Shape.SERPENT, 650, 18, 0.44, 1.4F, 1.0F, 1.7F, A.DIVE | A.SHARDS, Bolt.FIRE, Hit.FIRE, Minion.NONE, null, "ACE_WASTES", F.FLY | F.DAY | F.FIREPROOF, BossItems.PHOENIX_FEATHER, BossItems.SUNFIRE_ASH, -1),
    FIRETHORN_BEHEMOTH("firethorn_behemoth", "acentauri", Kind.LAIR, Shape.QUAD, 1000, 22, 0.24, 2.2F, 2.2F, 2.1F, A.CHARGE | A.SLAM, Bolt.NONE, Hit.KNOCK, Minion.NONE, "ACE_FIRETHORN", null, F.FIREPROOF | F.REFLECT, BossItems.THORNHIDE_PLATE, BossItems.FIRETHORN_HIDE, -1),
    GLARE_STALKER("glare_stalker", "vegab", Kind.ROAM, Shape.QUAD, 650, 20, 0.42, 1.4F, 1.2F, 1.6F, A.CHARGE | A.FLASH | A.SHARDS | A.VANISH, Bolt.CRYSTAL, Hit.NONE, Minion.NONE, null, "VEG_GLASS_DUNES,VEG_GLARE", F.DAY, BossItems.GLARE_CLOAK, BossItems.GLARE_LENS, -1),
    ABYSS_LEVIATHAN("abyss_leviathan", "tcetie", Kind.ROAM, Shape.SERPENT, 950, 22, 0.34, 2.4F, 1.6F, 2.2F, A.CHARGE | A.FLASH | A.PULL, Bolt.NONE, Hit.NONE, Minion.NONE, null, "TCE_ABYSS,TCE_OPEN_SEA", F.SWIM, BossItems.ABYSS_LANTERN, BossItems.LANTERN_SCALE, -1),
    STORM_GULL("storm_gull", "tcetie", Kind.ROAM, Shape.SERPENT, 600, 16, 0.44, 1.4F, 1.0F, 1.7F, A.DIVE | A.LIGHTNING, Bolt.SHOCK, Hit.KNOCK, Minion.NONE, null, "TCE_STORM_COAST", F.FLY, BossItems.STORM_BOOTS, BossItems.STORM_FEATHER, -1),
    FOG_LEVIATHAN("fog_leviathan", "barnardae", Kind.ROAM, Shape.SERPENT, 850, 20, 0.32, 2.4F, 1.0F, 2.2F, A.DIVE | A.SLAM | A.FLASH, Bolt.NONE, Hit.NONE, Minion.NONE, null, "BRE_FOG", F.FLY, BossItems.FOG_CAPE, BossItems.FOG_HIDE, -1),
    STONE_SHEPHERD("stone_shepherd", "barnardaf", Kind.LAIR, Shape.BIPED, 800, 18, 0.28, 0.8F, 3.4F, 1.6F, A.BLINK | A.SHARDS | A.MINIONS, Bolt.GRAVEL, Hit.NONE, Minion.STONE, "BRF_ENDER", null, 0, BossItems.SHEPHERDS_CROOK, BossItems.SHEPHERD_STONE, -1),
    // band III's seven dungeon guardians (dungeons 12 to 18)
    NESTMOTHER("nestmother", "makemake", Kind.GUARD, Shape.QUAD, 1100, 22, 0.30, 1.8F, 2.6F, 1.9F, A.CHARGE | A.HOWL | A.FROST, Bolt.FROST, Hit.KNOCK, Minion.NONE, null, null, 0, -1, -1, 12),
    SPINNING_SENTINEL("spinning_sentinel", "haumea", Kind.GUARD, Shape.GOLEM, 1000, 20, 0.30, 1.4F, 1.6F, 1.6F, A.SHARDS | A.BLINK, Bolt.CRYSTAL, Hit.NONE, Minion.NONE, null, null, F.FLY, -1, -1, 13),
    OLD_WYRM("old_wyrm", "acentauri", Kind.GUARD, Shape.QUAD, 1250, 25, 0.24, 2.2F, 2.2F, 2.1F, A.SHARDS | A.SLAM | A.HOWL, Bolt.FIRE, Hit.FIRE, Minion.NONE, null, null, F.FIREPROOF, -1, -1, 14),
    PRESSED_GIANT("pressed_giant", "barnardae", Kind.GUARD, Shape.GOLEM, 1250, 26, 0.18, 1.8F, 3.4F, 1.9F, A.SLAM | A.GAZE, Bolt.NONE, Hit.SLOW, Minion.NONE, null, null, 0, -1, -1, 15),
    GREEN_EYED_WARDEN("green_eyed_warden", "barnardaf", Kind.GUARD, Shape.BIPED, 1100, 22, 0.30, 0.8F, 3.0F, 1.5F, A.GAZE | A.BLINK | A.MINIONS, Bolt.DARK, Hit.NONE, Minion.SKELETON, null, null, 0, -1, -1, 16),
    SHATTERED_CHOIR("shattered_choir", "vegab", Kind.GUARD, Shape.BIPED, 1000, 20, 0.34, 0.8F, 2.6F, 1.4F, A.SHARDS | A.MINIONS | A.FLASH, Bolt.CRYSTAL, Hit.NONE, Minion.DECOY, null, null, 0, -1, -1, 17),
    TIDELORD("tidelord", "tcetie", Kind.GUARD, Shape.BEETLE, 1200, 24, 0.24, 2.0F, 1.8F, 2.0F, A.SLAM | A.PULL | A.MINIONS, Bolt.NONE, Hit.KNOCK, Minion.CRAWLER, null, null, F.SWIM, -1, -1, 18),
    // 2.13.0: Amun-Ra's eleven rare bosses (band III: 600 to 1000 health, 16 to 22 melee) and four dungeon guardians (dungeons 19 to 22)
    ORCHARD_STAG("orchard_stag", "neper", Kind.LAIR, Shape.QUAD, 800, 18, 0.36, 1.6F, 2.6F, 1.8F, A.CHARGE | A.FLASH, Bolt.NONE, Hit.NONE, Minion.NONE, "NEP_ORCHARDS", null, 0, BossItems.ANTLER_CROWN, BossItems.GOLD_ANTLER, -1),
    GARDEN_SERPENT("garden_serpent", "neper", Kind.ROAM, Shape.SERPENT, 700, 18, 0.42, 1.6F, 1.1F, 1.8F, A.DIVE | A.PULL, Bolt.NONE, Hit.POISON, Minion.NONE, null, "NEP_HANGING", F.FLY, BossItems.SERPENT_BOOTS, BossItems.SERPENT_SCALE, -1),
    STARSEED_SENTINEL("starseed_sentinel", "neper", Kind.LAIR, Shape.TREE, 850, 18, 0.24, 1.4F, 3.4F, 1.7F, A.SHARDS | A.SNARE | A.FLASH, Bolt.STAR, Hit.NONE, Minion.NONE, "NEP_STARSEED", null, F.DORMANT, BossItems.T + BossItems.HEARTSEED, -1, -1),
    PORCODON_BULL("porcodon_bull", "maahes", Kind.ROAM, Shape.QUAD, 900, 20, 0.34, 2.0F, 2.0F, 2.0F, A.CHARGE | A.SLAM, Bolt.NONE, Hit.KNOCK, Minion.NONE, null, "MAA_PODS", 0, BossItems.TUSK_SPEAR, BossItems.BASALT_TUSK, -1),
    BREATHING_TREE("breathing_tree", "maahes", Kind.LAIR, Shape.TREE, 1000, 18, 0.20, 1.6F, 3.6F, 1.8F, A.SLAM | A.SNARE | A.SPORES, Bolt.NONE, Hit.KNOCK, Minion.NONE, "MAA_BREATHING", null, 0, BossItems.BARK_VEST, BossItems.LIVING_BARK, -1),
    DUST_DEVIL("dust_devil", "anubis", Kind.ROAM, Shape.GOLEM, 750, 18, 0.40, 1.2F, 3.2F, 1.6F, A.PULL | A.FLASH | A.SHARDS, Bolt.GRAVEL, Hit.NONE, Minion.NONE, null, "ANU_SCARS", 0, BossItems.STORM_EYE_AMULET, BossItems.STORM_EYE, -1),
    OBSIDIAN_SPHINX("obsidian_sphinx", "horus", Kind.LAIR, Shape.QUAD, 950, 20, 0.30, 2.0F, 2.4F, 2.0F, A.GAZE | A.SLAM, Bolt.CRYSTAL, Hit.NONE, Minion.NONE, "HOR_EYE", null, F.DORMANT | F.FIREPROOF, BossItems.RIDDLE_STONE, BossItems.SPHINX_EYE, -1),
    LAVA_DELTA_WYRM("lava_delta_wyrm", "horus", Kind.ROAM, Shape.SERPENT, 850, 20, 0.40, 1.8F, 1.2F, 2.0F, A.CHARGE | A.SHARDS, Bolt.FIRE, Hit.FIRE, Minion.NONE, null, "HOR_DELTA", F.FLY | F.FIREPROOF, BossItems.GLASS_PLATE, BossItems.GLASS_SCALE, -1),
    LANTERN_MOTHER("lantern_mother", "seth", Kind.LAIR, Shape.GOLEM, 900, 16, 0.22, 1.8F, 2.4F, 1.8F, A.FLASH | A.MINIONS, Bolt.NONE, Hit.POISON, Minion.WISP, "SET_LANTERN", null, F.SWIM, BossItems.LANTERN_HEART, BossItems.LANTERN_STRING, -1),
    ICE_BREAKER("ice_breaker", "seth", Kind.ROAM, Shape.SERPENT, 1000, 22, 0.34, 2.4F, 1.6F, 2.2F, A.CHARGE | A.SLAM | A.FROST, Bolt.NONE, Hit.KNOCK, Minion.NONE, null, "SET_CRACKS", F.SWIM, BossItems.ICE_HORN, -1, -1),
    EYELESS_DEEP("eyeless_deep", "seth", Kind.LAIR, Shape.SERPENT, 950, 22, 0.32, 2.2F, 1.4F, 2.2F, A.PULL | A.FLASH | A.GAZE, Bolt.NONE, Hit.SLOW, Minion.NONE, "SET_DARK", null, F.SWIM, BossItems.PALE_PEARL, -1, -1),
    LAST_ARCHIVIST("last_archivist", "neper", Kind.GUARD, Shape.GOLEM, 1200, 22, 0.24, 1.4F, 3.2F, 1.7F, A.SHARDS | A.GAZE | A.MINIONS, Bolt.RUNE, Hit.SLOW, Minion.WISP, null, null, 0, -1, -1, 19),
    HIVE_QUEEN("hive_queen", "maahes", Kind.GUARD, Shape.BEETLE, 1300, 22, 0.26, 2.2F, 1.8F, 2.1F, A.CHARGE | A.SHARDS | A.MINIONS, Bolt.ACID, Hit.POISON, Minion.MITE, null, null, 0, -1, -1, 20),
    GATEKEEPER("gatekeeper", "anubis", Kind.GUARD, Shape.BIPED, 1250, 24, 0.30, 0.8F, 3.0F, 1.6F, A.FROST | A.BLINK | A.SHARDS, Bolt.FROST, Hit.SLOW, Minion.NONE, null, null, 0, -1, -1, 21),
    PALE_ABBOT("pale_abbot", "seth", Kind.GUARD, Shape.BIPED, 1300, 24, 0.28, 0.9F, 3.2F, 1.7F, A.FLASH | A.SHARDS | A.MINIONS, Bolt.NEEDLE, Hit.NONE, Minion.CRAWLER, null, null, 0, -1, -1, 22);

    /** 2.12.0: the first of band III's. */
    public static final int BAND3_FROM = 40;

    public enum Kind { LAIR, ROAM, GUARD }

    public enum Shape { GOLEM, BIPED, QUAD, BEETLE, SERPENT, TREE }

    /** What a bolt does on a hit, besides its damage. */
    public enum Bolt { NONE, SALT, SHOCK, RUNE, GRAVEL, FIRE, ASH, ACID, FROST, CRYSTAL, RESIN, SAP, STAR, DARK, NEEDLE }

    /** What a melee hit does, besides its damage. */
    public enum Hit { NONE, SLOW, WITHER, FIRE, KNOCK, POISON }

    /** Small helpers some bosses call, at most four alive at once. */
    public enum Minion { NONE, WISP, BEETLE, SPRITE, PUP, STONE, DECOY, SPROUT, MITE, SPORELING, CRAWLER, CLOUD, SKELETON }

    /** Abilities, as bits. */
    public static final class A {

        public static final int SLAM = 1, FLASH = 2, SHARDS = 4, CHARGE = 8, FROST = 16, MINIONS = 32, BLINK = 64, PULL = 128, SNARE = 256,
            HOWL = 512, DIVE = 1024, FIRE_FLOOR = 2048,
            // 2.11.0: a gaze (slowness and weakness), lightning at the target's spot, spores (nausea), a short invisibility, roots or a vent under the target
            GAZE = 4096, LIGHTNING = 8192, SPORES = 16384, VANISH = 32768, ROOTS = 65536, LAST = ROOTS;
    }

    /** Flags. */
    public static final class F {

        public static final int FLY = 1, SWIM = 2, NIGHT = 4, FIREPROOF = 8, DORMANT = 16, STILL = 32, PACK = 64,
            // 2.11.0: out only by day; hides in its shell (much less damage) for a while after a hard hit; turns back a fifth of melee; never moves
            DAY = 128, SHELL = 256, REFLECT = 512, ROOTED = 1024;
    }

    public final String key, planetKey, lairLife, roamLives;
    public final Kind kind;
    public final Shape shape;
    public final int health, damage, abilities, flags, unique, trophy, guardianOf;
    public final double speed;
    public final float width, height, scale;
    public final Bolt bolt;
    public final Hit hit;
    public final Minion minion;

    BossSpec(String key, String planetKey, Kind kind, Shape shape, int health, int damage, double speed, float width, float height, float scale,
        int abilities, Bolt bolt, Hit hit, Minion minion, String lairLife, String roamLives, int flags, int unique, int trophy, int guardianOf) {
        this.key = key;
        this.planetKey = planetKey;
        this.kind = kind;
        this.shape = shape;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.width = width;
        this.height = height;
        this.scale = scale;
        this.abilities = abilities;
        this.bolt = bolt;
        this.hit = hit;
        this.minion = minion;
        this.lairLife = lairLife;
        this.roamLives = roamLives;
        this.flags = flags;
        this.unique = unique;
        this.trophy = trophy;
        this.guardianOf = guardianOf;
    }

    public boolean has(int ability) {
        return (abilities & ability) != 0;
    }

    public boolean is(int flag) {
        return (flags & flag) != 0;
    }

    /** The entity name it is registered by: "BrineAncient". */
    public String reg() {
        StringBuilder sb = new StringBuilder();
        for (String p : key.split("_")) sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        return sb.toString();
    }

    /** Its world, or null for the Asteroids (which has no {@link Planet}). */
    public Planet planet() {
        for (Planet p : Planet.ALL) if (p.key.equals(planetKey)) return p;
        return null;
    }

    public int dim() {
        Planet p = planet();
        return p != null ? p.dim : 30;
    }

    /** Whether its world has band I's new life (its biomes switch, or asteroidKinds for the Asteroids). */
    public boolean live() {
        Planet p = planet();
        return p != null ? p.active() : com.valier.tweaks.TweaksConfig.asteroidKinds;
    }

    public PlanetBiome.Life lair() {
        return lairLife == null ? null : PlanetBiome.Life.valueOf(lairLife);
    }

    public boolean roamsIn(PlanetBiome.Life life) {
        if (roamLives == null || life == null) return false;
        for (String s : roamLives.split(",")) if (s.equals(life.name())) return true;
        return false;
    }

    /** 2.11.0: band I (the first 14) or band II (2.12.0: band III from {@link #BAND3_FROM}). */
    public int band() {
        return ordinal() < 14 ? 1 : ordinal() < BAND3_FROM ? 2 : 3;
    }

    /** The guardian of a dungeon (0 Europa, 1 Ganymede, 2 Callisto, 3 Ross 128 b, 4 the Asteroids; 2.11.0: 5 to 11 band II's; 2.12.0: 12 to 18 band III's; 2.13.0: 19 to 22 Amun-Ra's, as VaultDungeon.WORLDS). */
    public static BossSpec guardian(int dungeon) {
        for (BossSpec s : values()) if (s.guardianOf == dungeon) return s;
        return RIMEWARDEN;
    }
}
