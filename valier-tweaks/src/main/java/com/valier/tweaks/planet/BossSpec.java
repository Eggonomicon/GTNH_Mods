package com.valier.tweaks.planet;

/**
 * 2.10.0: band I's bosses, as data: nine rare bosses (lair or roaming) and five dungeon guardians. Health and damage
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
        Minion.NONE, null, null, 0, -1, -1, 4);

    public enum Kind { LAIR, ROAM, GUARD }

    public enum Shape { GOLEM, BIPED, QUAD, BEETLE, SERPENT, TREE }

    /** What a bolt does on a hit, besides its damage. */
    public enum Bolt { NONE, SALT, SHOCK, RUNE, GRAVEL, FIRE }

    /** What a melee hit does, besides its damage. */
    public enum Hit { NONE, SLOW, WITHER, FIRE, KNOCK }

    /** Small helpers some bosses call, at most four alive at once. */
    public enum Minion { NONE, WISP, BEETLE, SPRITE, PUP, STONE }

    /** Abilities, as bits. */
    public static final class A {

        public static final int SLAM = 1, FLASH = 2, SHARDS = 4, CHARGE = 8, FROST = 16, MINIONS = 32, BLINK = 64, PULL = 128, SNARE = 256,
            HOWL = 512, DIVE = 1024, FIRE_FLOOR = 2048;
    }

    /** Flags. */
    public static final class F {

        public static final int FLY = 1, SWIM = 2, NIGHT = 4, FIREPROOF = 8, DORMANT = 16, STILL = 32, PACK = 64;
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

    /** The guardian of a dungeon (0 Europa, 1 Ganymede, 2 Callisto, 3 Ross 128 b, 4 the Asteroids). */
    public static BossSpec guardian(int dungeon) {
        for (BossSpec s : values()) if (s.guardianOf == dungeon) return s;
        return RIMEWARDEN;
    }
}
