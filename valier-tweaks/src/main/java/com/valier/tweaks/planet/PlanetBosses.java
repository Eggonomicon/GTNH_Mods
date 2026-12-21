package com.valier.tweaks.planet;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.world.ChunkEvent;

import com.valier.tweaks.TweaksConfig;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.EntityRegistry;

/**
 * 2.10.0: band I's rare bosses and dungeon guardians: registering them, their drops, and the two ways rare bosses come.
 * <ul>
 * <li><b>Lairs:</b> one candidate chunk per 48 x 48 chunks in the boss's biome (the first of 64 seeded spots there),
 * then a 70% chance; the lair and its boss (persistent) are placed with the terrain. When the boss dies the lair keeps
 * the day, and on the first load of its chunk after bossRearmDays the boss is back (a saved lookup, no ticking).</li>
 * <li><b>Roaming:</b> each in its biomes' monster list at weight 1; a spawn is let through only if none of it is loaded in
 * that world and its 32 x 32 chunk region has had none for bossRoamCooldownDays (and at night, or in water, as it
 * needs). The loaded ones are kept by join events and a check of their chunk, never an entity scan.</li>
 * </ul>
 */
public final class PlanetBosses {

    private PlanetBosses() {}

    public static void register(Object mod) {
        BossSpec[] all = BossSpec.values();
        for (int i = 0; i < all.length; i++) {
            @SuppressWarnings("unchecked")
            Class<? extends net.minecraft.entity.Entity> c = (Class<? extends net.minecraft.entity.Entity>) EntityValierBoss.CLASSES[i];
            EntityRegistry.registerModEntity(c, all[i].reg(), i < 14 ? 7 + i : 40 + i - 14, mod, 96, 3, true); // 2.11.0: band II's from 40
        }
        EntityRegistry.registerModEntity(EntityBossMinion.class, "BossMinion", 21, mod, 64, 3, true);
        EntityRegistry.registerModEntity(EntityBossBolt.class, "BossBolt", 22, mod, 64, 10, true);
        Events ev = new Events();
        MinecraftForge.EVENT_BUS.register(ev);
        FMLCommonHandler.instance().bus().register(ev);
        MinecraftForge.EVENT_BUS.register(new BossItems.Events());
    }

    /** After the biomes are made: the roaming bosses join their biomes' monster lists (weight 1). */
    public static void link() {
        for (BossSpec s : BossSpec.values()) {
            if (s.kind != BossSpec.Kind.ROAM || s.planet() == null) continue;
            @SuppressWarnings("unchecked")
            Class<? extends net.minecraft.entity.EntityLiving> c = (Class<? extends net.minecraft.entity.EntityLiving>) EntityValierBoss.CLASSES[s.ordinal()];
            for (PlanetBiome b : s.planet().all) if (s.roamsIn(b.life)) {
                @SuppressWarnings("unchecked")
                List<BiomeGenBase.SpawnListEntry> l = b.getSpawnableList(EnumCreatureType.monster);
                boolean in = false; // 2.11.0: linked again after band II's lists are copied
                for (BiomeGenBase.SpawnListEntry e : l) in |= e.entityClass == c;
                if (!in) l.add(new BiomeGenBase.SpawnListEntry(c, 1, 1, 1));
            }
        }
    }

    private static final Map<List<?>, Map<BiomeGenBase, List<BiomeGenBase.SpawnListEntry>>> MERGED = new IdentityHashMap<>();

    /**
     * For generators that list their monsters themselves (GalaxySpace's, BartWorks' none at all): theirs plus the
     * roaming bosses of the biome, cached.
     */
    @SuppressWarnings("unchecked")
    public static List<BiomeGenBase.SpawnListEntry> creatures(List<BiomeGenBase.SpawnListEntry> theirs, BiomeGenBase b, EnumCreatureType type) {
        if (type != EnumCreatureType.monster || !(b instanceof PlanetBiome)) return theirs;
        List<BiomeGenBase.SpawnListEntry> bosses = new ArrayList<>();
        for (Object o : b.getSpawnableList(EnumCreatureType.monster)) {
            BiomeGenBase.SpawnListEntry e = (BiomeGenBase.SpawnListEntry) o;
            if (EntityValierBoss.class.isAssignableFrom(e.entityClass)) bosses.add(e);
        }
        if (bosses.isEmpty()) return theirs;
        List<?> key = theirs == null ? java.util.Collections.EMPTY_LIST : theirs;
        synchronized (MERGED) {
            Map<BiomeGenBase, List<BiomeGenBase.SpawnListEntry>> m = MERGED.computeIfAbsent(key, k -> new IdentityHashMap<>());
            return m.computeIfAbsent(b, k -> {
                List<BiomeGenBase.SpawnListEntry> all = theirs == null ? new ArrayList<>() : new ArrayList<>(theirs);
                all.addAll(bosses);
                return all;
            });
        }
    }

    /** The Asteroids' Drift Wyrm, added to Galacticraft's list there. */
    public static List<BiomeGenBase.SpawnListEntry> asteroidCreatures(List<BiomeGenBase.SpawnListEntry> theirs, EnumCreatureType type) {
        if (type != EnumCreatureType.monster) return theirs;
        synchronized (MERGED) {
            List<?> key = theirs == null ? java.util.Collections.EMPTY_LIST : theirs;
            return MERGED.computeIfAbsent(key, k -> new IdentityHashMap<>()).computeIfAbsent(BiomeGenBase.sky, k -> {
                List<BiomeGenBase.SpawnListEntry> all = theirs == null ? new ArrayList<>() : new ArrayList<>(theirs);
                all.add(new BiomeGenBase.SpawnListEntry(EntityValierBoss.DriftWyrm.class, 1, 1, 1));
                return all;
            });
        }
    }

    // ---- drops ------------------------------------------------------------------------------------------------------

    /** A boss's drops: its unique item, its trophy (1 or 2), a guardian's key, and band I loot (boss:<world>). */
    public static List<ItemStack> drops(BossSpec s, Random r) {
        List<ItemStack> out = new ArrayList<>();
        ItemStack u = BossItems.unique(s.unique);
        if (u != null) out.add(u);
        if (s.trophy >= 0) out.add(new ItemStack(BossItems.trophy, 1 + r.nextInt(2), s.trophy));
        if (s.guardianOf >= 0) out.add(new ItemStack(BossItems.key, 1, s.guardianOf));
        out.addAll(PlanetLoot.roll((s.kind == BossSpec.Kind.GUARD ? "guardian:" : "boss:") + s.planetKey, r, 3));
        return out;
    }

    /** One drop and how many of it a kill gives on average (for NEI's Mob Drops map). */
    public static final class Expected {

        public final ItemStack stack;
        public final double perKill;

        Expected(ItemStack stack, double perKill) {
            this.stack = stack;
            this.perKill = perKill;
        }
    }

    /** What {@link #drops} gives, as averages: the same items, worked out once instead of rolled. */
    public static List<Expected> expectedDrops(BossSpec s) {
        List<Expected> out = new ArrayList<>();
        ItemStack u = BossItems.unique(s.unique);
        if (u != null) out.add(new Expected(u, u.stackSize));
        if (s.trophy >= 0) out.add(new Expected(new ItemStack(BossItems.trophy, 1, s.trophy), 1.5)); // 1 + nextInt(2)
        if (s.guardianOf >= 0) out.add(new Expected(new ItemStack(BossItems.key, 1, s.guardianOf), 1));
        List<PlanetLoot.Entry> list = PlanetLoot.table((s.kind == BossSpec.Kind.GUARD ? "guardian:" : "boss:") + s.planetKey, null);
        int total = 0;
        for (PlanetLoot.Entry e : list) total += e.weight;
        if (total > 0) for (PlanetLoot.Entry e : list) // three rolls, each this entry at weight / total, min..max of it
            out.add(new Expected(e.stack, 3.0 * e.weight / total * (e.min + e.max) / 2.0));
        return out;
    }

    // ---- lairs ------------------------------------------------------------------------------------------------------

    private static final Map<Long, long[]> CELLS = new java.util.LinkedHashMap<Long, long[]>(256, 0.75F, true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, long[]> e) {
            return size() > 2048;
        }
    };

    /** The lair chunk of a boss in its 48 x 48 chunk cell (gx, gz), or null: the first of 64 seeded spots in its biome, then a 70% chance. */
    public static int[] lairChunk(World w, BossSpec s, int gx, int gz) {
        long key = (long) gx << 36 ^ (long) gz << 8 ^ s.ordinal() ^ (long) w.provider.dimensionId << 58;
        synchronized (CELLS) {
            long[] c = CELLS.get(key);
            if (c != null) return c.length == 0 ? null : new int[] { (int) c[0], (int) c[1] };
        }
        Random r = new Random(w.getSeed() ^ gx * 0x4C414952L ^ gz * 0x42415353L ^ s.ordinal() * 0x9E3779B97F4A7C15L);
        int[] found = null;
        PlanetBiome.Life life = s.lair();
        if (r.nextInt(100) < 70) for (int i = 0; i < 64 && found == null; i++) {
            int cx = gx * 48 + 2 + r.nextInt(44), cz = gz * 48 + 2 + r.nextInt(44);
            BiomeGenBase b = w.getWorldChunkManager().getBiomeGenAt((cx << 4) + 16, (cz << 4) + 16);
            if (b instanceof PlanetBiome && ((PlanetBiome) b).life == life) found = new int[] { cx, cz };
        }
        synchronized (CELLS) {
            CELLS.put(key, found == null ? new long[0] : new long[] { found[0], found[1] });
        }
        return found;
    }

    /** From a band I world's population: places the lairs whose chunk this is. */
    public static void populate(World w, Planet p, int cx, int cz, Random r) {
        if (!p.active()) return;
        for (BossSpec s : BossSpec.values()) {
            if (s.kind != BossSpec.Kind.LAIR || s.planet() != p) continue;
            int[] c = lairChunk(w, s, Math.floorDiv(cx, 48), Math.floorDiv(cz, 48));
            if (c == null || c[0] != cx || c[1] != cz) continue;
            int x = (cx << 4) + 16, z = (cz << 4) + 16, y = w.getHeightValue(x, z);
            while (y > 2 && !w.getBlock(x, y - 1, z).isOpaqueCube()) y--;
            if (y < 5 || y > 240) continue;
            buildLair(w, s, x, y, z, r);
            spawn(w, s, x, y, z);
            data(w).lairs.put(chunkKey(cx, cz), new long[] { x, y, z, s.ordinal(), 0 });
            data(w).markDirty();
        }
    }

    static EntityValierBoss spawn(World w, BossSpec s, int x, int y, int z) {
        EntityValierBoss b = EntityValierBoss.make(s, w);
        b.setLocationAndAngles(x + 0.5, y + 0.2, z + 0.5, w.rand.nextFloat() * 360F, 0);
        b.lair = new int[] { x, y, z };
        b.func_110163_bv();
        if (!w.spawnEntityInWorld(b)) com.valier.tweaks.ValierTweaks.LOG.warn("Planet bosses: " + s.reg() + " at " + x + "," + y + "," + z
            + " was not let into DIM" + w.provider.dimensionId + " (chunk loaded: " + w.getChunkProvider().chunkExists(x >> 4, z >> 4) + ")");
        return b;
    }

    /** The small lairs, each of its biome's own blocks. */
    static void buildLair(World w, BossSpec s, int x, int y, int z, Random r) {
        switch (s) {
            case BRINE_ANCIENT: // a salt-crystal hollow, open to the sky
                for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) for (int dy = -4; dy <= 3; dy++) {
                    double d = Math.sqrt(dx * dx + dz * dz + dy * dy * 2.2);
                    if (d < 5) w.setBlock(x + dx, y + dy, z + dz, dy < -2 ? PlanetBlocks.saltCrust : Blocks.air, 0, 2);
                    else if (d < 6.2 && dy <= 0) w.setBlock(x + dx, y + dy, z + dz, r.nextInt(5) == 0 ? PlanetBlocks.glowSalt : PlanetBlocks.saltCrust, 0, 2);
                }
                for (int i = 0; i < 10; i++) {
                    int dx = r.nextInt(9) - 4, dz = r.nextInt(9) - 4;
                    if (dx * dx + dz * dz > 6) w.setBlock(x + dx, y - 2, z + dz, PlanetBlocks.saltCrystal, 0, 2);
                }
                break;
            case RIME_STAG: // a frozen ring of rimeglass
                for (int a = 0; a < 16; a++) {
                    int px = x + (int) Math.round(Math.cos(a * Math.PI / 8) * 7), pz = z + (int) Math.round(Math.sin(a * Math.PI / 8) * 7);
                    int h = 2 + r.nextInt(3);
                    for (int k = 0; k < h; k++) w.setBlock(px, y + k, pz, Blocks.packed_ice, 0, 2);
                    w.setBlock(px, y + h, pz, PlanetBlocks.rimeglassLeaves, 0, 2);
                }
                for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) if (dx * dx + dz * dz <= 25) {
                    w.setBlock(x + dx, y - 1, z + dz, Blocks.packed_ice, 0, 2);
                    for (int k = 0; k < 4; k++) w.setBlock(x + dx, y + k, z + dz, Blocks.air, 0, 2);
                }
                break;
            case IRONSHELL_MATRIARCH: // a nest of lodestone
                for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > 6.3) continue;
                    w.setBlock(x + dx, y - 1, z + dz, d < 4.5 ? Blocks.gravel : PlanetBlocks.lodestone, 0, 2);
                    for (int k = 0; k < 4; k++) w.setBlock(x + dx, y + k, z + dz, d > 5.2 && k < 2 ? PlanetBlocks.lodestone : Blocks.air, 0, 2);
                }
                break;
            case CAIRN_WIGHT: // a ring of rune stones round a slab; it wakes when someone stands inside
                for (int a = 0; a < 10; a++) {
                    int px = x + (int) Math.round(Math.cos(a * Math.PI / 5) * 5), pz = z + (int) Math.round(Math.sin(a * Math.PI / 5) * 5);
                    for (int k = 0; k < 2 + a % 2; k++) w.setBlock(px, y + k, pz, PlanetBlocks.runeCairn, 0, 2);
                }
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) w.setBlock(x + dx, y - 1, z + dz, PlanetBlocks.runeCairn, 0, 2);
                break;
            case DIMROOT_ELDER: // a hollow of black roots
                for (int a = 0; a < 8; a++) {
                    double ang = a * Math.PI / 4;
                    for (int t = 0; t <= 10; t++) {
                        double f = t / 10.0;
                        int px = x + (int) Math.round(Math.cos(ang) * 6 * (1 - f * 0.6)), pz = z + (int) Math.round(Math.sin(ang) * 6 * (1 - f * 0.6));
                        int py = y + (int) Math.round(Math.sin(f * Math.PI * 0.9) * 6);
                        w.setBlock(px, py, pz, PlanetBlocks.dimrootLog, 0, 2);
                    }
                }
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) w.setBlock(x + dx, y + 6, z + dz, PlanetBlocks.dimrootLeaves, 0, 2);
                break;
            // 2.11.0: band II's lairs
            case BRIMSTONE_BEHEMOTH: // a sulphur-crusted den
                hollow(w, x, y, z, 6, BandTwoBlocks.sulphurCrust, BandTwoBlocks.sulphurCrystal, r);
                break;
            case SCARP_BASILISK: // a cave mouth of scorched rock
                hollow(w, x, y, z, 6, BandTwoBlocks.basaltCrust, BandTwoBlocks.slagGlass, r);
                break;
            case DOME_TORTOISE: // a half-sunk basalt dome, open at the front
                for (int dx = -7; dx <= 7; dx++) for (int dz = -7; dz <= 7; dz++) for (int dy = -1; dy <= 6; dy++) {
                    double d = Math.sqrt(dx * dx + dz * dz + dy * dy * 1.4);
                    if (dy == -1 && d < 7) w.setBlock(x + dx, y + dy, z + dz, BandTwoBlocks.basaltCrust, 0, 2);
                    else if (d < 6) w.setBlock(x + dx, y + dy, z + dz, Blocks.air, 0, 2);
                    else if (d < 7 && !(dx > 3 && Math.abs(dz) < 3 && dy < 4)) w.setBlock(x + dx, y + dy, z + dz, BandTwoBlocks.basaltBrick, 0, 2);
                }
                break;
            case CINDERBLOOM_QUEEN: // a bed of cinderblooms round her
                ring(w, x, y, z, 6, BandTwoBlocks.basaltCrust, BandTwoBlocks.cinderbloom, r);
                break;
            case DEEP_MOTHER: // a glowing bed on the deep floor
                ring(w, x, y, z, 6, BandTwoBlocks.plumeIce, BandTwoBlocks.deepbloom, r);
                break;
            case AMBER_SLEEPER: // amber spires round the place it sleeps
                ring(w, x, y, z, 6, BandTwoBlocks.hazeSand, null, r);
                pillars(w, x, y, z, 7, 8, BandTwoBlocks.amberSpire, r);
                break;
            case CRYOVOLCANO_DRAKE: // an ice-mud crater
                hollow(w, x, y, z, 6, BandTwoBlocks.plumeIce, Blocks.packed_ice, r);
                break;
            case DUSKCAP_SHAMBLER: // a ring of duskcaps
                ring(w, x, y, z, 6, BandTwoBlocks.russetTurf, null, r);
                pillars(w, x, y, z, 7, 6, BandTwoBlocks.duskcapStem, r);
                break;
            case CROWN_WARDEN: // a crown of purple crystal; it wakes when someone comes in
                ring(w, x, y, z, 5, BandTwoBlocks.gloamFrost, null, r);
                pillars(w, x, y, z, 6, 10, BandTwoBlocks.crownCrystal, r);
                break;
            case CLIFF_HUNTER: // a ledge-nest
                ring(w, x, y, z, 5, BandTwoBlocks.seamstone, BandTwoBlocks.shardgrass, r);
                break;
            case NIGHTROOT_HEART: // an arch of black roots
                for (int a = 0; a < 6; a++) {
                    double ang = a * Math.PI / 3;
                    for (int t = 0; t <= 10; t++) {
                        double f = t / 10.0;
                        int px = x + (int) Math.round(Math.cos(ang) * 7 * (1 - f * 0.7)), pz = z + (int) Math.round(Math.sin(ang) * 7 * (1 - f * 0.7));
                        w.setBlock(px, y + (int) Math.round(Math.sin(f * Math.PI * 0.9) * 7), pz, BandTwoBlocks.nightroot, 0, 2);
                    }
                }
                ring(w, x, y, z, 5, BandTwoBlocks.sootTurf, BandTwoBlocks.sapLamp, r);
                break;
            case GEYSER_TITAN: // the biggest vent: a frost bowl round a pit
                hollow(w, x, y, z, 6, BandTwoBlocks.nitrogenFrost, BandTwoBlocks.pinkIce, r);
                break;
            default:
        }
    }

    /** 2.11.0: a hollow open to the sky, floored and walled with a block, flecked with another. */
    static void hollow(World w, int x, int y, int z, int rad, Block wall, Block fleck, Random r) {
        for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) for (int dy = -3; dy <= 4; dy++) {
            double d = Math.sqrt(dx * dx + dz * dz + dy * dy * 2.0);
            if (d < rad - 1) w.setBlock(x + dx, y + dy, z + dz, dy < -1 ? wall : Blocks.air, 0, 2);
            else if (d < rad + 0.2 && dy <= 0) w.setBlock(x + dx, y + dy, z + dz, fleck != null && r.nextInt(5) == 0 ? fleck : wall, 0, 2);
        }
    }

    /** 2.11.0: a cleared round floor of a block, with plants (or nothing) round its edge. */
    static void ring(World w, int x, int y, int z, int rad, Block floor, Block plant, Random r) {
        for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
            int dd = dx * dx + dz * dz;
            if (dd > rad * rad) continue;
            w.setBlock(x + dx, y - 1, z + dz, floor, 0, 2);
            for (int k = 0; k < 4; k++) w.setBlock(x + dx, y + k, z + dz, Blocks.air, 0, 2);
            if (plant != null && dd > (rad - 2) * (rad - 2) && r.nextInt(2) == 0) w.setBlock(x + dx, y, z + dz, plant, 0, 2);
        }
    }

    /** 2.11.0: pillars of a block in a ring. */
    static void pillars(World w, int x, int y, int z, int rad, int n, Block b, Random r) {
        for (int a = 0; a < n; a++) {
            int px = x + (int) Math.round(Math.cos(a * 2 * Math.PI / n) * rad), pz = z + (int) Math.round(Math.sin(a * 2 * Math.PI / n) * rad);
            int h = 3 + r.nextInt(3);
            for (int k = 0; k < h; k++) w.setBlock(px, y + k, pz, b, 0, 2);
        }
    }

    static void lairKilled(World w, int[] at) {
        Data d = data(w);
        long[] l = d.lairs.get(chunkKey(at[0] - 16 >> 4, at[2] - 16 >> 4));
        if (l == null) return;
        l[4] = w.getTotalWorldTime();
        d.markDirty();
    }

    /** Whether a lair's boss is back: its chunk loaded at least bossRearmDays after it died. */
    static boolean rearm(World w, long chunk, long now) {
        Data d = data(w);
        long[] l = d.lairs.get(chunk);
        if (l == null || l[4] <= 0 || now - l[4] < TweaksConfig.bossRearmDays * 24000L) return false;
        l[4] = 0;
        d.markDirty();
        PENDING.add(new Object[] { w, l });
        return true;
    }

    static final List<Object[]> PENDING = new ArrayList<>();

    static long chunkKey(int cx, int cz) {
        return (long) cx << 32 | cz & 0xFFFFFFFFL;
    }

    // ---- roaming ----------------------------------------------------------------------------------------------------

    private static final Map<World, List<EntityValierBoss>> LOADED = new WeakHashMap<>();

    /** Whether a roaming boss may spawn here now (none of it loaded, its region free, night or water as it needs). */
    public static boolean mayRoam(EntityValierBoss b) {
        World w = b.worldObj;
        if (!b.spec.live()) return false;
        if (b.spec.is(BossSpec.F.NIGHT) && w.isDaytime()) return false;
        if (b.spec.is(BossSpec.F.DAY) && !w.isDaytime()) return false; // 2.11.0: the Mirror Wraith, at midday
        if (b.spec.is(BossSpec.F.SWIM) && w.getBlock(net.minecraft.util.MathHelper.floor_double(b.posX), net.minecraft.util.MathHelper.floor_double(b.posY),
            net.minecraft.util.MathHelper.floor_double(b.posZ)).getMaterial() != net.minecraft.block.material.Material.water
            && !(b.worldObj.getBlock(net.minecraft.util.MathHelper.floor_double(b.posX), net.minecraft.util.MathHelper.floor_double(b.posY),
                net.minecraft.util.MathHelper.floor_double(b.posZ)) instanceof net.minecraftforge.fluids.BlockFluidBase)) return false; // (2.11.0: or Titan's methane) // not yet ticked at a spawn check
        List<EntityValierBoss> l = LOADED.get(w);
        if (l != null) for (Iterator<EntityValierBoss> it = l.iterator(); it.hasNext();) {
            EntityValierBoss o = it.next();
            if (o.isDead || !w.blockExists((int) o.posX, (int) o.posY, (int) o.posZ)) it.remove();
            else if (o.spec == b.spec) return false;
        }
        Long last = data(w).roam.get(regionKey(b));
        return last == null || w.getTotalWorldTime() - last >= TweaksConfig.bossRoamCooldownDays * 24000L;
    }

    /** For the self-test: forgets the loaded bosses of a kind. */
    static void forget(World w, BossSpec s) {
        List<EntityValierBoss> l = LOADED.get(w);
        if (l != null) l.removeIf(o -> o.spec == s);
    }

    /** For the self-test: what mayRoam looks at. */
    static String why(EntityValierBoss b) {
        World w = b.worldObj;
        int same = 0;
        List<EntityValierBoss> l = LOADED.get(w);
        if (l != null) for (EntityValierBoss o : l) if (o.spec == b.spec) same++;
        Long last = data(w).roam.get(regionKey(b));
        return "live " + b.spec.live() + ", day " + w.isDaytime() + " (time " + w.getWorldTime() + ", skylight " + w.skylightSubtracted + "), water "
            + (w.getBlock((int) Math.floor(b.posX), (int) Math.floor(b.posY), (int) Math.floor(b.posZ)).getMaterial() == net.minecraft.block.material.Material.water) + ", loaded same " + same + ", region last " + last + " (now " + w.getTotalWorldTime() + ")";
    }

    static long regionKey(EntityValierBoss b) {
        return chunkKey(Math.floorDiv((int) Math.floor(b.posX) >> 4, 32), Math.floorDiv((int) Math.floor(b.posZ) >> 4, 32)) ^ (long) b.spec.ordinal() << 58;
    }

    // ---- the saved lookups ------------------------------------------------------------------------------------------

    static Data data(World w) {
        Data d = (Data) w.perWorldStorage.loadData(Data.class, Data.NAME);
        if (d == null) w.perWorldStorage.setData(Data.NAME, d = new Data(Data.NAME));
        return d;
    }

    public static class Data extends WorldSavedData {

        static final String NAME = "valier_bosses";
        /** chunk → x, y, z, boss, the world time it died (0 if alive). */
        final Map<Long, long[]> lairs = new HashMap<>();
        /** region → the world time of its last roaming boss. */
        final Map<Long, Long> roam = new HashMap<>();

        public Data(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            NBTTagList l = n.getTagList("Lairs", 10);
            for (int i = 0; i < l.tagCount(); i++) {
                NBTTagCompound t = l.getCompoundTagAt(i);
                lairs.put(t.getLong("C"), new long[] { t.getInteger("X"), t.getInteger("Y"), t.getInteger("Z"), t.getInteger("B"), t.getLong("K") });
            }
            NBTTagList r = n.getTagList("Roam", 10);
            for (int i = 0; i < r.tagCount(); i++) roam.put(r.getCompoundTagAt(i).getLong("R"), r.getCompoundTagAt(i).getLong("T"));
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            NBTTagList l = new NBTTagList();
            for (Map.Entry<Long, long[]> e : lairs.entrySet()) {
                NBTTagCompound t = new NBTTagCompound();
                long[] v = e.getValue();
                t.setLong("C", e.getKey());
                t.setInteger("X", (int) v[0]);
                t.setInteger("Y", (int) v[1]);
                t.setInteger("Z", (int) v[2]);
                t.setInteger("B", (int) v[3]);
                t.setLong("K", v[4]);
                l.appendTag(t);
            }
            n.setTag("Lairs", l);
            NBTTagList r = new NBTTagList();
            for (Map.Entry<Long, Long> e : roam.entrySet()) {
                NBTTagCompound t = new NBTTagCompound();
                t.setLong("R", e.getKey());
                t.setLong("T", e.getValue());
                r.appendTag(t);
            }
            n.setTag("Roam", r);
        }
    }

    // ---- the events -------------------------------------------------------------------------------------------------

    static boolean bandOneWorld(World w) {
        if (w.isRemote) return false;
        int d = w.provider.dimensionId;
        if (d == 30 || d == 35 || d == 42 || d == 43 || d == 45 || d == 64) return true;
        for (Planet p : Planet.BAND2) if (p.dim == d) return true; // 2.11.0
        return false;
    }

    public static final class Events {

        @SubscribeEvent
        public void checkSpawn(LivingSpawnEvent.CheckSpawn e) {
            if (e.entityLiving instanceof EntityValierBoss && ((EntityValierBoss) e.entityLiving).spec.kind == BossSpec.Kind.ROAM
                && ((EntityValierBoss) e.entityLiving).lair == null && !mayRoam((EntityValierBoss) e.entityLiving)) e.setResult(Event.Result.DENY);
        }

        @SubscribeEvent
        public void join(EntityJoinWorldEvent e) {
            if (!(e.entity instanceof EntityValierBoss) || e.world.isRemote) return;
            EntityValierBoss b = (EntityValierBoss) e.entity;
            LOADED.computeIfAbsent(e.world, k -> new ArrayList<>()).add(b);
            if (b.spec.kind == BossSpec.Kind.ROAM && !b.getEntityData().getBoolean("VtRoamSeen")) {
                b.getEntityData().setBoolean("VtRoamSeen", true);
                data(e.world).roam.put(regionKey(b), e.world.getTotalWorldTime());
                data(e.world).markDirty();
            }
        }

        @SubscribeEvent
        public void chunk(ChunkEvent.Load e) {
            if (!bandOneWorld(e.world)) return;
            rearm(e.world, chunkKey(e.getChunk().xPosition, e.getChunk().zPosition), e.world.getTotalWorldTime());
        }

        @SubscribeEvent
        public void tick(TickEvent.WorldTickEvent e) {
            if (e.phase != TickEvent.Phase.END || PENDING.isEmpty()) return;
            for (Iterator<Object[]> it = PENDING.iterator(); it.hasNext();) {
                Object[] p = it.next();
                if (p[0] != e.world) continue;
                long[] l = (long[]) p[1];
                spawn(e.world, BossSpec.values()[(int) l[3]], (int) l[0], (int) l[1], (int) l[2]);
                it.remove();
            }
        }
    }
}
