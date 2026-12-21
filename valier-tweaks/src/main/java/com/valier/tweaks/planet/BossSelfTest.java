package com.valier.tweaks.planet;

import static com.valier.tweaks.SelfTest.check;
import static com.valier.tweaks.SelfTest.log;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.TweaksConfig;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * 2.10.0, {@code valiertweaks selftest bosses} (band I's switches and asteroidKinds on): each of the fourteen bosses
 * fights a target for 1,000 ticks (mean tick time at most 3x a vanilla zombie's and about Galacticraft's Moon boss's),
 * drops its unique item, trophy or key, and dies; lairs record the death and re-arm; roaming bosses keep one loaded per
 * world and a region cooldown; each new dungeon generates with its guardian's spawner, chests, spawners and treasure,
 * which only its key opens; each lair is placed with its boss; and every unique item's effect works.
 */
public final class BossSelfTest {

    private final List<Runnable> steps = new ArrayList<>();
    private final List<int[]> loads = new ArrayList<>();
    private int wait;

    public void start() {
        log("bosses: band I " + (Planet.EUROPA.active() && Planet.GANYMEDE.active() && Planet.CALLISTO.active() && Planet.CERES.active()
            && Planet.ROSS128B.active() ? "on" : "NOT all on") + ", asteroidKinds " + TweaksConfig.asteroidKinds);
        log("bosses: band II " + (java.util.Arrays.stream(Planet.BAND2).allMatch(Planet::active) ? "on" : "NOT all on"));
        for (BossSpec s : BossSpec.values()) if (picked(s) && DimensionManager.isDimensionRegistered(s.dim())) steps.add(() -> fight(s));
        for (int i = 0; i < VaultDungeon.WORLDS.length; i++) {
            final int d = i;
            if (i != 4 && picked(d) && DimensionManager.isDimensionRegistered(DUNGEON_DIMS[i])) steps.add(() -> dungeon(d));
        }
        if (TweaksConfig.asteroidKinds && picked(4)) steps.add(this::hollow);
        for (BossSpec s : BossSpec.values()) if (picked(s) && s.kind == BossSpec.Kind.LAIR && DimensionManager.isDimensionRegistered(s.dim())) steps.add(() -> lair(s));
        for (BossSpec s : BossSpec.values()) if (picked(s) && s.kind == BossSpec.Kind.ROAM && DimensionManager.isDimensionRegistered(s.dim())) steps.add(() -> roam(s));
        if (picked(0)) steps.add(this::items);
        if (picked(5)) steps.add(this::itemsTwo);
        steps.add(this::finish);
        FMLCommonHandler.instance().bus().register(this);
    }

    /** 2.11.0: -Dvaliertweaks.planetsOnly=band2 tests band II's bosses only (a dungeon index: band I below 5). */
    static boolean picked(BossSpec s) {
        String only = System.getProperty("valiertweaks.planetsOnly", "");
        if (only.equals("amunra")) return ",neper,maahes,anubis,horus,seth,".contains("," + s.planetKey + ","); // 2.13.0
        if (only.equals("band2") || only.equals("band3")) return s.band() == only.charAt(4) - '0' && !",neper,maahes,anubis,horus,seth,".contains("," + s.planetKey + ","); // 2.12.0: band3
        return only.isEmpty() || ("," + only + ",").contains("," + s.planetKey + ",");
    }

    static boolean picked(int dungeon) {
        String only = System.getProperty("valiertweaks.planetsOnly", "");
        if (only.equals("band2")) return dungeon >= 5 && dungeon < 12;
        if (only.equals("band3")) return dungeon >= 12 && dungeon < 19; // 2.12.0
        if (only.equals("amunra")) return dungeon >= 19; // 2.13.0
        return only.isEmpty() || ("," + only + ",").contains("," + VaultDungeon.WORLDS[dungeon] + ",");
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        try {
            if (wait > 0) {
                wait--;
                return;
            }
            if (!loads.isEmpty()) {
                for (int n = 0; n < 12 && !loads.isEmpty(); n++) {
                    int[] c = loads.remove(loads.size() - 1);
                    world(c[0]).theChunkProviderServer.loadChunk(c[1], c[2]);
                }
                return;
            }
            if (!steps.isEmpty()) steps.remove(0).run();
        } catch (Throwable t) {
            check(false, "bosses test threw " + t);
            t.printStackTrace();
            steps.clear();
            finish();
        }
    }

    private static WorldServer world(int dim) {
        if (DimensionManager.getWorld(dim) == null) DimensionManager.initDimension(dim);
        return DimensionManager.getWorld(dim);
    }

    private void load(int dim, int cx0, int cz0, int cx1, int cz1) {
        for (int x = cx0 - 1; x <= cx1 + 1; x++) for (int z = cz0 - 1; z <= cz1 + 1; z++) loads.add(new int[] { dim, x, z });
    }

    private static FakePlayer player(WorldServer w) {
        FakePlayer fp = new FakePlayer(w, new GameProfile(UUID.fromString("00000000-0000-4000-8000-0000000000b5"), "VTBossTester")) {

            @Override
            public void addChatMessage(net.minecraft.util.IChatComponent m) {}
        };
        // a handler whose packets go nowhere (a boss's hit sends the player its potion effects)
        new net.minecraft.network.NetHandlerPlayServer(net.minecraft.server.MinecraftServer.getServer(), new net.minecraft.network.NetworkManager(false), fp);
        return fp;
    }

    /** A spot to fight on: the ground, or (in the Asteroids' void) a stone platform. */
    private static int[] spot(WorldServer w, int x, int z) {
        w.theChunkProviderServer.loadChunk(x >> 4, z >> 4);
        int y = w.getHeightValue(x, z);
        if (y < 5 || y > 240) {
            y = 120;
            for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) w.setBlock(x + dx, y - 1, z + dz, Blocks.stone);
        }
        return new int[] { x, y, z };
    }

    // ---- fighting, dropping, dying, re-arming ------------------------------------------------------------------------

    private void fight(BossSpec s) {
        WorldServer w = world(s.dim());
        int[] p = spot(w, 30000 + s.ordinal() * 64, 30000);
        FakePlayer fp = player(w);
        fp.setPosition(p[0] + 4.5, p[1], p[2] + 0.5);
        EntityValierBoss b = EntityValierBoss.make(s, w);
        b.setLocationAndAngles(p[0] + 0.5, p[1] + (b.flies() ? 4 : 0), p[2] + 0.5, 0, 0);
        w.spawnEntityInWorld(b);
        b.wake();
        // each timed apart, on its own ground with its own target (side by side, the Moon boss's arrows hit the boss)
        int[] pz = spot(w, p[0], p[2] + 48), pm = spot(w, p[0], p[2] + 96);
        FakePlayer fz = player(w), fm = player(w);
        fz.setPosition(pz[0] + 4.5, pz[1], pz[2] + 0.5);
        fm.setPosition(pm[0] + 4.5, pm[1], pm[2] + 0.5);
        EntityZombie z = new EntityZombie(w);
        z.setLocationAndAngles(pz[0] + 0.5, pz[1], pz[2] + 0.5, 0, 0);
        w.spawnEntityInWorld(z);
        EntityLiving moon = new micdoodle8.mods.galacticraft.core.entities.EntitySkeletonBoss(w);
        moon.setLocationAndAngles(pm[0] + 0.5, pm[1], pm[2] + 0.5, 0, 0);
        w.spawnEntityInWorld(moon);
        Hurts hurts = new Hurts(b);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(hurts);
        long[] t = new long[3];
        EntityLiving[] es = { b, z, moon };
        FakePlayer[] tg = { fp, fz, fm };
        for (int round = 0; round < 5; round++) for (int k = 0; k < 3; k++) {
            es[k].setAttackTarget(tg[k]);
            long t0 = System.nanoTime();
            for (int i = 0; i < 200; i++) es[k].onUpdate();
            t[k] += System.nanoTime() - t0;
        }
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(hurts);
        if (!hurts.by.isEmpty()) log("bosses: " + s.reg() + " was hurt in the timed fight by " + hurts.by);
        check(!hurts.by.containsKey("outOfWorld"), s.reg() + ": doesn't fall out of the world (" + hurts.by + ")");
        double boss = t[0] / 1000.0, zom = t[1] / 1000.0, gc = t[2] / 1000.0;
        log(String.format("bosses: %s (%s, %.0f health): mean tick %.1f us; zombie %.1f us, Moon boss %.1f us; %d minions, health left %.0f", s.reg(),
            s.kind, b.getMaxHealth(), boss / 1000, zom / 1000, gc / 1000, b.minions.size(), b.getHealth()));
        check(boss <= gc * 2, String.format("%s: its tick costs at most twice Galacticraft's Moon boss's (%.1f us, Moon boss %.1f us, zombie %.1f us)",
            s.reg(), boss / 1000, gc / 1000, zom / 1000));
        check(!b.isDead && b.getHealth() > 0, s.reg() + ": lives through the timed fight (" + b.getHealth()
            + (b.getHealth() > 0 ? "" : ", " + b.func_110142_aN().func_151521_b().getUnformattedText() + " at " + (int) b.posX + "," + (int) b.posY + "," + (int) b.posZ) + ")");
        b.setHealth(b.getMaxHealth());
        boolean two = s.band() == 2, three = s.band() == 3, guard = s.kind == BossSpec.Kind.GUARD;
        int lo = three ? guard ? 900 : 600 : two ? guard ? 450 : 300 : guard ? 300 : 150, hi = three ? guard ? 1500 : 1000 : two ? guard ? 750 : 500 : guard ? 400 : 250;
        check(b.getMaxHealth() >= lo * TweaksConfig.bossHealthScale && b.getMaxHealth() <= hi * TweaksConfig.bossHealthScale, s.reg() + ": band "
            + (three ? "III" : two ? "II" : "I") + " health (" + b.getMaxHealth() + ")");
        if (two) check(s.damage >= 10 && s.damage <= (guard ? 20 : 16), s.reg() + ": band II damage (" + s.damage + ")");
        if (three) check(s.damage >= 16 && s.damage <= (guard ? 28 : 24), s.reg() + ": band III damage (" + s.damage + ")"); // 2.12.0
        // drops
        List<ItemStack> d = PlanetBosses.drops(s, new Random(s.ordinal()));
        StringBuilder sb = new StringBuilder();
        boolean unique = s.unique < 0, trophy = s.trophy < 0, key = s.guardianOf < 0;
        ItemStack u = BossItems.unique(s.unique);
        for (ItemStack st : d) {
            sb.append(st.stackSize).append(' ').append(st.getDisplayName()).append(", ");
            if (u != null && st.isItemEqual(u)) unique = true;
            if (st.getItem() == BossItems.trophy && st.getItemDamage() == s.trophy) trophy = true;
            if (st.getItem() == BossItems.key && st.getItemDamage() == s.guardianOf) key = true;
        }
        log("bosses: " + s.reg() + " drops " + sb);
        check(unique && trophy && key && d.size() >= 3, s.reg() + ": drops its unique item, trophy or key, and loot (" + sb + ")");
        // 2.13.1: NEI's Mob Drops averages are the real rolls' (2000 kills, each item within 15% or 0.05 a kill)
        java.util.Map<String, double[]> avg = new java.util.HashMap<>();
        for (PlanetBosses.Expected e : PlanetBosses.expectedDrops(s))
            avg.computeIfAbsent(e.stack.getUnlocalizedName() + "@" + e.stack.getItemDamage(), k -> new double[2])[0] += e.perKill;
        Random rr = new Random(s.ordinal() * 31L + 7);
        int kills = 2000;
        for (int i = 0; i < kills; i++) for (ItemStack st : PlanetBosses.drops(s, rr)) {
            double[] a = avg.get(st.getUnlocalizedName() + "@" + st.getItemDamage());
            if (a == null) avg.put(st.getUnlocalizedName() + "@" + st.getItemDamage() + " (not in NEI)", new double[] { 0, 1e9 });
            else a[1] += st.stackSize;
        }
        StringBuilder bad = new StringBuilder();
        for (java.util.Map.Entry<String, double[]> e : avg.entrySet()) {
            double want = e.getValue()[0], got = e.getValue()[1] / kills;
            if (Math.abs(got - want) > Math.max(0.05, want * 0.15)) bad.append(e.getKey()).append(String.format(" NEI %.2f, rolled %.2f; ", want, got));
        }
        check(bad.length() == 0, s.reg() + ": NEI's Mob Drops averages match the real rolls" + (bad.length() == 0 ? "" : " (" + bad + ")"));
        // a lair boss's death is kept, and it comes back
        if (s.kind == BossSpec.Kind.LAIR) {
            int cx = (p[0] - 16) >> 4, cz = (p[2] - 16) >> 4;
            long ck = PlanetBosses.chunkKey(cx, cz);
            PlanetBosses.data(w).lairs.put(ck, new long[] { p[0], p[1], p[2], s.ordinal(), 0 });
            b.lair = new int[] { p[0], p[1], p[2] };
        }
        b.attackEntityFrom(DamageSource.causePlayerDamage(fp), 100000F);
        check(b.isDead || b.getHealth() <= 0, s.reg() + ": dies");
        for (Entity m : b.minions) m.setDead();
        z.setDead();
        moon.setDead();
        if (s.kind == BossSpec.Kind.LAIR) {
            int cx = (p[0] - 16) >> 4, cz = (p[2] - 16) >> 4;
            long ck = PlanetBosses.chunkKey(cx, cz);
            long[] l = PlanetBosses.data(w).lairs.get(ck);
            check(l != null && l[4] > 0, s.reg() + ": its lair keeps the day it died");
            boolean early = PlanetBosses.rearm(w, ck, w.getTotalWorldTime() + 100);
            boolean late = PlanetBosses.rearm(w, ck, w.getTotalWorldTime() + TweaksConfig.bossRearmDays * 24000L + 1);
            check(!early && late, s.reg() + ": the lair re-arms after " + TweaksConfig.bossRearmDays + " days, not before");
            wait = 3;
            steps.add(0, () -> {
                int n = 0;
                for (Object o : w.loadedEntityList) if (o != b && o.getClass() == b.getClass() && !((Entity) o).isDead && ((EntityValierBoss) o).getHealth() > 0
                    && ((Entity) o).getDistanceSq(p[0], p[1], p[2]) < 64) {
                    n++;
                    ((Entity) o).setDead();
                }
                check(n == 1, s.reg() + ": is back at its lair (" + n + ")");
                PlanetBosses.data(w).lairs.remove(ck);
            });
        }
    }

    // ---- dungeons --------------------------------------------------------------------------------------------------

    /** By VaultDungeon.WORLDS (the Asteroids' 30 is the Hollow Vault's). */
    static final int[] DUNGEON_DIMS = { 35, 43, 45, 64, 30, 37, 39, 44, 46, 86, 63, 48, 25, 83, 31, 81, 82, 84, 85 , 90, 91, 92, 94 };

    private int[] at;

    private void dungeon(int i) {
        WorldServer w = world(DUNGEON_DIMS[i]);
        IChunkProvider g = w.theChunkProviderServer.currentChunkProvider;
        VaultDungeon dg;
        try {
            java.lang.reflect.Field f = g.getClass().getDeclaredField("vault");
            f.setAccessible(true);
            dg = (VaultDungeon) f.get(g);
        } catch (Exception e) {
            check(false, VaultDungeon.WORLDS[i] + ": its generator makes the new dungeon (" + g.getClass().getSimpleName() + ")");
            return;
        }
        dg.worldObj = w;
        net.minecraft.util.ChunkCoordinates c = null;
        for (int k = 0; c == null && k < 400; k++) c = dg.getDungeonNear(w.getSeed(), 600 + (k % 20) * 16, -600 + (k / 20) * 16);
        if (c == null) {
            check(false, VaultDungeon.WORLDS[i] + ": a dungeon spot is found");
            return;
        }
        at = new int[] { c.posX >> 4, c.posZ >> 4 };
        load(w.provider.dimensionId, at[0] - 10, at[1] - 10, at[0] + 10, at[1] + 10);
        steps.add(0, () -> dungeonCheck(i, w));
    }

    private void dungeonCheck(int i, WorldServer w) {
        String name = VaultDungeon.WORLDS[i];
        int guardians = 0, treasures = 0, chests = 0, filled = 0, spawners = 0, bricks = 0, lootChests = 0;
        int[] tre = null;
        VaultBlocks.TileGuardianSpawner gs = null;
        for (int a = -10; a <= 10; a++) for (int b = -10; b <= 10; b++) {
            Chunk ch = w.getChunkFromChunkCoords(at[0] + a, at[1] + b);
            for (Object o : ch.chunkTileEntityMap.values()) {
                TileEntity te = (TileEntity) o;
                if (te instanceof VaultBlocks.TileGuardianSpawner) {
                    guardians++;
                    gs = (VaultBlocks.TileGuardianSpawner) te;
                } else if (te instanceof TileEntityChest) {
                    chests++;
                    if (LootChests.stacks(w, te.xCoord, te.yCoord, te.zCoord) > 0) filled++;
                    if (LootChests.isLoot(w, te.xCoord, te.yCoord, te.zCoord)) lootChests++;
                } else if (te instanceof net.minecraft.tileentity.TileEntityMobSpawner) spawners++;
            }
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 8; y < 60; y++) {
                Block bl = ch.getBlock(x, y, z);
                if (VaultBlocks.isBrick(bl)) bricks++;
                else if (VaultBlocks.isTreasure(bl)) {
                    treasures++;
                    tre = new int[] { ch.xPosition * 16 + x, y, ch.zPosition * 16 + z };
                }
            }
        }
        log("bosses: " + name + " dungeon round chunk " + at[0] + "," + at[1] + ": guardian spawners " + guardians + ", treasures " + treasures + ", chests "
            + chests + " (" + filled + " filled), spawners " + spawners + ", bricks " + bricks);
        check(guardians == 1 && treasures == 1 && filled >= 1 && spawners + chests >= 2 && bricks > 500, name + ": its dungeon is made: the guardian's spawner, "
            + "the treasure, filled chests and spawner rooms (as GC rolls its rooms) (" + guardians + ", " + treasures + ", " + filled + ", " + spawners + ")");
        if (LootChests.on()) check(lootChests == filled && filled > 0, name + ": its filled chests are per-player Valier Loot chests (" + lootChests + " of " + filled + ")");
        if (gs != null) {
            gs.updateEntity();
            check(gs.bossClass == EntityValierBoss.CLASSES[BossSpec.guardian(i).ordinal()], name + ": its spawner calls " + BossSpec.guardian(i).reg());
        }
        if (tre != null) {
            FakePlayer fp = player(w);
            fp.inventory.mainInventory[0] = new ItemStack(BossItems.key, 1, (i + 1) % VaultDungeon.WORLDS.length);
            fp.inventory.currentItem = 0;
            Block tb = VaultBlocks.treasure(i);
            tb.onBlockActivated(w, tre[0], tre[1], tre[2], fp, 1, 0, 0, 0);
            boolean locked = w.getBlock(tre[0], tre[1], tre[2]) == tb;
            fp.inventory.mainInventory[0] = new ItemStack(BossItems.key, 1, i);
            tb.onBlockActivated(w, tre[0], tre[1], tre[2], fp, 1, 0, 0, 0);
            int stacks = LootChests.stacks(w, tre[0], tre[1], tre[2]);
            if (LootChests.on()) check(LootChests.isLoot(w, tre[0], tre[1], tre[2]), name + ": the opened treasure is a per-player Valier Loot chest");
            check(locked && stacks > 0 && fp.inventory.mainInventory[0] == null || locked && stacks > 0 && fp.inventory.mainInventory[0].stackSize == 0,
                name + ": the treasure opens only with its own key, which it uses up (" + stacks + " stacks)");
        }
    }

    private void hollow() {
        WorldServer w = world(30);
        int[] c = null;
        for (int cx = 0; c == null && cx < 96; cx++) for (int cz = 0; c == null && cz < 96; cz++) if (VaultDungeon.hollowVaultAt(w.getSeed(), cx, cz))
            c = new int[] { cx, cz };
        if (c == null) {
            check(false, "Asteroids: a Hollow Vault spot is found");
            return;
        }
        final int[] v = c;
        load(30, v[0] - 1, v[1] - 1, v[0] + 2, v[1] + 2);
        steps.add(0, () -> {
            int guardians = 0, treasures = 0, spawners = 0;
            for (int a = -1; a <= 2; a++) for (int b = -1; b <= 2; b++) {
                Chunk ch = w.getChunkFromChunkCoords(v[0] + a, v[1] + b);
                for (Object o : ch.chunkTileEntityMap.values()) {
                    if (o instanceof VaultBlocks.TileGuardianSpawner) guardians++;
                    if (o instanceof net.minecraft.tileentity.TileEntityMobSpawner) spawners++;
                }
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 90; y < 150; y++) if (ch.getBlock(x, y, z) == VaultBlocks.treasure) treasures++;
            }
            log("bosses: Asteroids Hollow Vault at chunk " + v[0] + "," + v[1] + ": guardian spawners " + guardians + ", spawners " + spawners + ", treasures " + treasures);
            check(guardians == 1 && spawners >= 1 && treasures == 1, "Asteroids: the Hollow Vault is made, with the Rock-Eater's spawner and its treasure");
        });
    }

    // ---- lairs and roaming --------------------------------------------------------------------------------------------

    private void lair(BossSpec s) {
        WorldServer w = world(s.dim());
        int[] c = null;
        for (int r = 0; c == null && r < 5; r++) for (int gx = -r; c == null && gx <= r; gx++) for (int gz = -r; c == null && gz <= r; gz++)
            if (Math.max(Math.abs(gx), Math.abs(gz)) == r) c = PlanetBosses.lairChunk(w, s, gx + 20, gz + 20);
        if (c == null) {
            check(false, s.reg() + ": a lair spot is found in its biome");
            return;
        }
        final int[] l = c;
        load(s.dim(), l[0] - 1, l[1] - 1, l[0] + 2, l[1] + 2);
        steps.add(0, () -> {
            int x = (l[0] << 4) + 16, z = (l[1] << 4) + 16, n = 0;
            // the lair chunks' own lists: a lair made in this very tick (its chunk populated by the load) is counted too
            for (int a = -1; a <= 2; a++) for (int c2 = -1; c2 <= 2; c2++) for (java.util.List<?> el : w.getChunkFromChunkCoords(l[0] + a, l[1] + c2).entityLists)
                for (Object o : el) if (o instanceof EntityValierBoss && ((EntityValierBoss) o).spec == s && !((Entity) o).isDead
                    && ((Entity) o).getDistanceSq(x, ((Entity) o).posY, z) < 24 * 24 && ((EntityValierBoss) o).lair != null) n++;
            long[] rec = PlanetBosses.data(w).lairs.get(PlanetBosses.chunkKey(l[0], l[1]));
            BiomeGenBase b = w.getBiomeGenForCoords(x, z);
            log("bosses: " + s.reg() + " lair at " + x + "," + z + " (" + b.biomeName + "): " + n + " boss, recorded " + (rec != null));
            check(n == 1 && rec != null, s.reg() + ": its lair is placed with its boss, and kept (" + b.biomeName + ")");
        });
    }

    private void roam(BossSpec s) {
        WorldServer w = world(s.dim());
        int[] p = spot(w, -30000 - s.ordinal() * 64, 30000);
        long time = w.getWorldTime();
        if (s.is(BossSpec.F.NIGHT)) // a night by the world's own day (Ross 128 b's isn't 24,000 ticks)
            for (int k = 1; k <= 400 && w.isDaytime(); k++) {
                w.setWorldTime(time + k * 600L);
                w.calculateInitialSkylight();
            }
        if (s.is(BossSpec.F.DAY)) // 2.11.0: a day by the world's own clock
            for (int k = 1; k <= 400 && !w.isDaytime(); k++) {
                w.setWorldTime(time + k * 600L);
                w.calculateInitialSkylight();
            }
        for (Object o : w.loadedEntityList) if (o instanceof EntityValierBoss && ((EntityValierBoss) o).spec == s) ((Entity) o).setDead(); // spawned naturally meanwhile
        PlanetBosses.data(w).roam.clear();
        PlanetBosses.forget(w, s); // the fight step's boss may linger in its list until its chunk unloads
        boolean listed = false;
        if (s.planet() != null) {
            for (PlanetBiome b : s.planet().all) if (s.roamsIn(b.life)) for (Object o : PlanetBosses.creatures(null, b, EnumCreatureType.monster))
                listed |= ((BiomeGenBase.SpawnListEntry) o).entityClass == EntityValierBoss.CLASSES[s.ordinal()];
        } else for (Object o : PlanetBosses.asteroidCreatures(null, EnumCreatureType.monster))
            listed |= ((BiomeGenBase.SpawnListEntry) o).entityClass == EntityValierBoss.CLASSES[s.ordinal()];
        check(listed, s.reg() + ": is in its biomes' monster lists");
        EntityValierBoss a = EntityValierBoss.make(s, w), b = EntityValierBoss.make(s, w);
        a.setLocationAndAngles(p[0] + 0.5, p[1] + 1, p[2] + 0.5, 0, 0);
        b.setLocationAndAngles(p[0] + 0.5, p[1] + 1, p[2] + 0.5, 0, 0);
        if (s.is(BossSpec.F.SWIM)) {
            check(!PlanetBosses.mayRoam(a), s.reg() + ": spawns only in water");
            for (int dy = 0; dy < 3; dy++) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) w.setBlock(p[0] + dx, p[1] + dy, p[2] + dz, Blocks.water);
            a.setPosition(p[0] + 0.5, p[1] + 1, p[2] + 0.5);
            a.handleWaterMovement(); // finds its water
            b.setPosition(p[0] + 0.5, p[1] + 1, p[2] + 0.5);
            b.handleWaterMovement();
        }
        boolean first = PlanetBosses.mayRoam(a);
        log("bosses: " + s.reg() + " roam gate: " + PlanetBosses.why(a) + "; block " + w.getBlock(p[0], p[1] + 1, p[2]).getUnlocalizedName() + " at "
            + p[0] + "," + (p[1] + 1) + "," + p[2] + ", box " + a.boundingBox);
        w.spawnEntityInWorld(a);
        boolean second = PlanetBosses.mayRoam(b);
        a.setDead();
        boolean third = PlanetBosses.mayRoam(b);
        check(first && !second && !third, s.reg() + ": one at a time per world, then its region rests (" + first + ", " + second + ", " + third + ")");
        if (s.is(BossSpec.F.NIGHT) || s.is(BossSpec.F.DAY)) {
            w.setWorldTime(time);
            w.calculateInitialSkylight();
        }
        PlanetBosses.data(w).roam.clear();
    }

    // ---- the unique items --------------------------------------------------------------------------------------------

    private void items() {
        WorldServer w = world(0);
        int[] p = spot(w, 31000, 31000);
        FakePlayer fp = player(w);
        fp.setPosition(p[0] + 0.5, p[1], p[2] + 0.5);
        BossItems.Events ev = new BossItems.Events();
        Map<String, Boolean> ok = new TreeMap<>();
        // the Wight's Hood
        ItemStack hood = new ItemStack(BossItems.wightHood);
        fp.inventory.armorInventory[3] = hood;
        fp.addPotionEffect(new PotionEffect(Potion.wither.id, 200, 0));
        BossItems.wightHood.onArmorTick(w, fp, hood);
        ok.put("Wight's Hood: wither cannot stay", !fp.isPotionActive(Potion.wither));
        // the Aurora Scale Cloak
        fp.inventory.armorInventory[2] = new ItemStack(BossItems.auroraCloak);
        LivingFallEvent fall = new LivingFallEvent(fp, 13);
        ev.fall(fall);
        ok.put("Aurora Scale Cloak: halves fall damage (13 -> " + fall.distance + ")", Math.abs(fall.distance - 8) < 0.01);
        // the Flare Pelt Boots
        fp.inventory.armorInventory[0] = new ItemStack(BossItems.flareBoots);
        LivingAttackEvent fire = new LivingAttackEvent(fp, DamageSource.inFire, 1);
        ev.attack(fire);
        LivingAttackEvent lava = new LivingAttackEvent(fp, DamageSource.lava, 4);
        ev.attack(lava);
        ok.put("Flare Pelt Boots: fire blocks do not burn, lava still does", fire.isCanceled() && !lava.isCanceled());
        // the charms (worn as baubles)
        net.minecraft.inventory.IInventory inv = BossItems.BAUBLES ? baubles.api.BaublesApi.getBaubles(fp) : null;
        if (inv == null) {
            check(false, "the charms can be worn (Baubles)");
        } else {
            EntityZombie z = new EntityZombie(w);
            z.setLocationAndAngles(p[0] + 2.5, p[1], p[2] + 0.5, 0, 0);
            w.spawnEntityInWorld(z);
            inv.setInventorySlotContents(0, new ItemStack(BossItems.charm, 1, BossItems.SALT_WARD));
            boolean blinded = false;
            for (int i = 0; i < 200 && !blinded; i++) {
                ev.hurt(new LivingHurtEvent(fp, DamageSource.causeMobDamage(z), 1));
                blinded = z.isPotionActive(Potion.blindness);
            }
            ok.put("Salt Ward: blinds what hits you, sometimes", blinded);
            inv.setInventorySlotContents(0, new ItemStack(BossItems.charm, 1, BossItems.PENDANT));
            List<ItemStack> drops = new ArrayList<>();
            drops.add(new ItemStack(Blocks.cobblestone, 3));
            BlockEvent.HarvestDropsEvent h = new BlockEvent.HarvestDropsEvent(p[0], p[1], p[2], w, Blocks.stone, 0, 0, 1F, new ArrayList<>(drops), fp, false);
            ev.harvest(h);
            ok.put("Lodestone Pendant: drops go to the inventory", h.drops.isEmpty() && fp.inventory.hasItem(net.minecraft.item.Item.getItemFromBlock(Blocks.cobblestone)));
            inv.setInventorySlotContents(0, new ItemStack(BossItems.charm, 1, BossItems.HEARTWOOD_CHARM));
            int sx = p[0] + 3, sz = p[2] + 3;
            w.setBlock(sx, p[1] - 1, sz, Blocks.dirt);
            w.setBlock(sx, p[1], sz, Blocks.sapling, 0, 2);
            ev.place(new BlockEvent.PlaceEvent(net.minecraftforge.common.util.BlockSnapshot.getBlockSnapshot(w, sx, p[1], sz), Blocks.dirt, fp));
            ok.put("Heartwood Charm: a planted sapling grows one stage", w.getBlock(sx, p[1], sz) != Blocks.sapling || (w.getBlockMetadata(sx, p[1], sz) & 8) != 0);
            inv.setInventorySlotContents(0, new ItemStack(BossItems.charm, 1, BossItems.LANTERN));
            for (int dy = 0; dy < 3; dy++) w.setBlock(p[0], p[1] + dy, p[2], Blocks.water);
            fp.setPosition(p[0] + 0.5, p[1], p[2] + 0.5);
            fp.ticksExisted = 40;
            ItemStack lantern = inv.getStackInSlot(0);
            ((BossItems.ItemCharm) BossItems.charm).onWornTick(lantern, fp);
            ok.put("Leviathan's Lantern: night vision under water", fp.isPotionActive(Potion.nightVision));
            for (int dy = 0; dy < 3; dy++) w.setBlock(p[0], p[1] + dy, p[2], Blocks.air);
            inv.setInventorySlotContents(0, new ItemStack(BossItems.charm, 1, BossItems.DRIFT_BELT));
            fp.fallDistance = 12;
            fp.onGround = false;
            fp.ticksExisted = 20;
            fp.motionY = -1;
            ((BossItems.ItemCharm) BossItems.charm).onWornTick(inv.getStackInSlot(0), fp);
            LivingFallEvent fall2 = new LivingFallEvent(fp, 13);
            fp.inventory.armorInventory[2] = null;
            ev.fall(fall2);
            ok.put("Drift-Scale Belt: a slow fall past 10 blocks, half fall damage", Math.abs(fp.motionY + 0.3) < 0.01 && Math.abs(fall2.distance - 8) < 0.01);
            inv.setInventorySlotContents(0, null);
            // the Rime Antler Bow
            fp.inventory.mainInventory[0] = new ItemStack(BossItems.rimeBow);
            fp.inventory.currentItem = 0;
            EntityArrow arrow = new EntityArrow(w, fp, 1F);
            w.spawnEntityInWorld(arrow);
            ev.hurt(new LivingHurtEvent(z, DamageSource.causeArrowDamage(arrow, fp), 2));
            ok.put("Rime Antler Bow: its arrows slow", arrow.getEntityData().getBoolean("vtRime") && z.isPotionActive(Potion.moveSlowdown));
            arrow.setDead();
            z.setDead();
        }
        boolean lamp = false;
        for (Object r : net.minecraft.item.crafting.CraftingManager.getInstance().getRecipeList()) {
            ItemStack out = ((net.minecraft.item.crafting.IRecipe) r).getRecipeOutput();
            lamp |= out != null && out.getItem() == net.minecraft.item.Item.getItemFromBlock(BossItems.saltdelverLamp);
        }
        ok.put("Brine Heart: makes the Saltdelver Lamp", lamp);
        for (Map.Entry<String, Boolean> e : ok.entrySet()) check(e.getValue(), e.getKey());
        fp.inventory.clearInventory(null, -1);
    }

    /** 2.11.0: band II's unique items, each effect on its own event. */
    private void itemsTwo() {
        WorldServer w = world(0);
        int[] p = spot(w, 31200, 31000);
        FakePlayer fp = player(w);
        fp.setPosition(p[0] + 0.5, p[1], p[2] + 0.5);
        BossItems.Events ev = new BossItems.Events();
        Map<String, Boolean> ok = new TreeMap<>();
        EntityZombie z = new EntityZombie(w);
        z.setLocationAndAngles(p[0] + 2.5, p[1], p[2] + 0.5, 0, 0);
        w.spawnEntityInWorld(z);
        // the swords
        z.extinguish();
        BossItems.brimstoneMaul.hitEntity(new ItemStack(BossItems.brimstoneMaul), z, fp);
        ok.put("Brimstone Maul: sets what it hits alight", z.isBurning());
        z.extinguish();
        BossItems.basiliskDagger.hitEntity(new ItemStack(BossItems.basiliskDagger), z, fp);
        ok.put("Basilisk Fang Dagger: slows what it hits", z.isPotionActive(Potion.moveSlowdown));
        z.clearActivePotions();
        BossItems.plumeSpear.hitEntity(new ItemStack(BossItems.plumeSpear), z, fp);
        ok.put("Plume Fang Spear: slows what it hits", z.isPotionActive(Potion.moveSlowdown));
        z.clearActivePotions();
        z.setCurrentItemOrArmor(3, new ItemStack(net.minecraft.init.Items.iron_chestplate)); // 6 armour
        fp.inventory.mainInventory[0] = new ItemStack(BossItems.acidFang);
        fp.inventory.currentItem = 0;
        LivingHurtEvent acid = new LivingHurtEvent(z, DamageSource.causePlayerDamage(fp), 10);
        ev.hurt(acid);
        ok.put("Acid Fang: ignores 2 points of armour (10 -> " + acid.ammount + ")", acid.ammount > 10.5 && acid.ammount < 11.5);
        fp.inventory.mainInventory[0] = null;
        ok.put("band II's swords and armour are diamond-tier", ((net.minecraft.item.ItemSword) BossItems.acidFang).func_150931_i() == net.minecraft.item.Item.ToolMaterial.EMERALD.getDamageVsEntity()
            && ((net.minecraft.item.ItemArmor) BossItems.domePlate).getArmorMaterial() == net.minecraft.item.ItemArmor.ArmorMaterial.DIAMOND);
        // the armour
        fp.inventory.armorInventory[2] = new ItemStack(BossItems.domePlate);
        fp.setSneaking(true);
        LivingHurtEvent dome = new LivingHurtEvent(fp, DamageSource.causeMobDamage(z), 10);
        ev.hurt(dome);
        fp.setSneaking(false);
        LivingHurtEvent dome2 = new LivingHurtEvent(fp, DamageSource.causeMobDamage(z), 10);
        ev.hurt(dome2);
        ok.put("Dome Scute Plate: 30% less while sneaking (" + dome.ammount + ", " + dome2.ammount + ")", Math.abs(dome.ammount - 7) < 0.01 && dome2.ammount == 10);
        fp.inventory.armorInventory[2] = null;
        fp.inventory.armorInventory[3] = new ItemStack(BossItems.crownHelm);
        float before = z.getHealth();
        z.hurtResistantTime = 0;
        ev.hurt(new LivingHurtEvent(fp, DamageSource.causeMobDamage(z), 10));
        ok.put("Crown Shard Helm: turns back 10% of melee", z.getHealth() < before);
        fp.inventory.armorInventory[3] = null;
        fp.inventory.armorInventory[0] = new ItemStack(BossItems.geyserBoots);
        fp.setSneaking(true);
        fp.motionY = 0.42;
        ev.jump(new net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent(fp));
        double high = fp.motionY;
        fp.motionY = 0.42;
        ev.jump(new net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent(fp));
        ok.put("Geyser Boots: a sneak-jump is a high jump, then a 10 s rest (" + high + ", " + fp.motionY + ")", high > 0.9 && fp.motionY < 0.5);
        fp.setSneaking(false);
        fp.inventory.armorInventory[0] = null;
        // the Nightroot Bow
        fp.inventory.mainInventory[0] = new ItemStack(BossItems.nightrootBow);
        EntityArrow arrow = new EntityArrow(w, fp, 1F);
        double dmg0 = arrow.getDamage();
        w.spawnEntityInWorld(arrow);
        ev.hurt(new LivingHurtEvent(z, DamageSource.causeArrowDamage(arrow, fp), 2));
        PotionEffect root = z.getActivePotionEffect(Potion.moveSlowdown);
        ok.put("Nightroot Bow: a little more damage, and its arrows root (1 s)", arrow.getDamage() > dmg0 && root != null && root.getAmplifier() >= 4);
        arrow.setDead();
        fp.inventory.mainInventory[0] = null;
        z.clearActivePotions();
        // the charms
        net.minecraft.inventory.IInventory inv = BossItems.BAUBLES ? baubles.api.BaublesApi.getBaubles(fp) : null;
        if (inv == null) check(false, "band II's charms can be worn (Baubles)");
        else {
            BossItems.ItemCharm c = (BossItems.ItemCharm) BossItems.charm;
            inv.setInventorySlotContents(0, new ItemStack(BossItems.charm, 1, BossItems.ASH_VEIL));
            int cancelled = 0;
            for (int i = 0; i < 200; i++) {
                LivingAttackEvent f = new LivingAttackEvent(fp, DamageSource.inFire, 1);
                ev.attack(f);
                if (f.isCanceled()) cancelled++;
            }
            ok.put("Ash Veil: cancels about a quarter of fire's hits (" + cancelled + "/200)", cancelled > 25 && cancelled < 80);
            inv.setInventorySlotContents(0, new ItemStack(BossItems.charm, 1, BossItems.MIRROR_AMULET));
            EntityArrow in = new EntityArrow(w, z, 1F);
            in.motionX = 1;
            int back = 0;
            for (int i = 0; i < 200; i++) {
                LivingAttackEvent a = new LivingAttackEvent(fp, DamageSource.causeArrowDamage(in, z), 2);
                ev.attack(a);
                if (a.isCanceled()) back++;
            }
            ok.put("Mirror Amulet: turns back some projectiles (" + back + "/200)", back > 10 && back < 60);
            inv.setInventorySlotContents(0, new ItemStack(BossItems.charm, 1, BossItems.CLIFF_GAUNTLETS));
            LivingFallEvent f7 = new LivingFallEvent(fp, 7), f12 = new LivingFallEvent(fp, 12);
            ev.fall(f7);
            ev.fall(f12);
            ok.put("Cliff Claw Gauntlets: no fall damage under 8 blocks", f7.distance == 0 && f12.distance == 12);
            inv.setInventorySlotContents(0, new ItemStack(BossItems.charm, 1, BossItems.SHAMBLERS_CENSER));
            fp.addPotionEffect(new PotionEffect(Potion.confusion.id, 200, 0));
            fp.ticksExisted = 40;
            c.onWornTick(inv.getStackInSlot(0), fp);
            ok.put("Shambler's Censer: nausea cannot stay", !fp.isPotionActive(Potion.confusion));
            inv.setInventorySlotContents(0, new ItemStack(BossItems.charm, 1, BossItems.FROSTHEART_CHARM));
            fp.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 200, 1));
            c.onWornTick(inv.getStackInSlot(0), fp);
            PotionEffect sl = fp.getActivePotionEffect(Potion.moveSlowdown);
            ok.put("Frostheart Shield-Charm: halves slowness", sl != null && sl.getDuration() <= 100);
            fp.clearActivePotions();
            inv.setInventorySlotContents(0, new ItemStack(BossItems.charm, 1, BossItems.DEEP_PEARL));
            for (int dy = 0; dy < 3; dy++) w.setBlock(p[0], p[1] + dy, p[2], Blocks.water);
            fp.setPosition(p[0] + 0.5, p[1], p[2] + 0.5);
            fp.setAir(20);
            c.onWornTick(inv.getStackInSlot(0), fp);
            ok.put("Deep Pearl: breath under water", fp.getAir() == 300);
            inv.setInventorySlotContents(0, new ItemStack(BossItems.charm, 1, BossItems.KRAKENS_GRIP));
            fp.handleWaterMovement();
            fp.motionX = 0.1;
            c.onWornTick(inv.getStackInSlot(0), fp);
            ok.put("Kraken's Grip: faster in water (" + fp.motionX + ")", fp.motionX > 0.105);
            for (int dy = 0; dy < 3; dy++) w.setBlock(p[0], p[1] + dy, p[2], Blocks.air);
            inv.setInventorySlotContents(0, new ItemStack(BossItems.charm, 1, BossItems.STALKERS_EYE));
            long time = w.getWorldTime();
            w.setWorldTime(18000);
            w.calculateInitialSkylight();
            fp.setSneaking(true);
            z.setPosition(p[0] + 12.5, p[1], p[2] + 0.5);
            z.setAttackTarget(fp);
            boolean lost = z.getAttackTarget() == null;
            fp.setSneaking(false);
            z.setAttackTarget(fp);
            ok.put("Stalker's Eye: sneaking at night, far mobs lose you", lost && z.getAttackTarget() == fp);
            w.setWorldTime(time);
            w.calculateInitialSkylight();
            inv.setInventorySlotContents(0, null);
        }
        z.setDead();
        // the craft materials' recipes
        java.util.Set<Object> made = new java.util.HashSet<>();
        for (Object r : net.minecraft.item.crafting.CraftingManager.getInstance().getRecipeList()) {
            ItemStack out = ((net.minecraft.item.crafting.IRecipe) r).getRecipeOutput();
            if (out != null) made.add(out.getItem());
        }
        ok.put("band II's craft materials make their lamps, statue, bow and compass", made.contains(net.minecraft.item.Item.getItemFromBlock(BossItems.cinderbloomLantern))
            && made.contains(net.minecraft.item.Item.getItemFromBlock(BossItems.amberLamp)) && made.contains(net.minecraft.item.Item.getItemFromBlock(BossItems.sleeperStatue))
            && made.contains(net.minecraft.item.Item.getItemFromBlock(BossItems.nightrootLantern)) && made.contains(net.minecraft.item.Item.getItemFromBlock(BossItems.starLantern))
            && made.contains(BossItems.nightrootBow) && made.contains(BossItems.starCompass));
        // the Star Compass, on Triton
        if (DimensionManager.isDimensionRegistered(Planet.TRITON.dim) && Planet.TRITON.active()) {
            WorldServer tw = world(Planet.TRITON.dim);
            int[] v = BossItems.nearestVillage(tw, 4400, 3200, 48);
            ok.put("Star Compass: finds a Nixie village on Triton (" + (v == null ? "none" : v[0] + "," + v[1]) + ")", v != null);
        }
        for (Map.Entry<String, Boolean> e : ok.entrySet()) check(e.getValue(), e.getKey());
        fp.inventory.clearInventory(null, -1);
    }

    private void finish() {
        FMLCommonHandler.instance().bus().unregister(this);
        SelfTest.summary();
    }

    /** What hurts one entity, by damage type (public: Forge calls it from another class loader). */
    public static final class Hurts {

        final Entity who;
        final Map<String, Float> by = new TreeMap<>();

        Hurts(Entity who) {
            this.who = who;
        }

        @SubscribeEvent
        public void hurt(LivingHurtEvent e) {
            if (e.entityLiving != who) return;
            String k = e.source.getDamageType() + (e.source.getEntity() == null ? "" : " (" + e.source.getEntity().getClass().getSimpleName() + ")");
            by.merge(k, e.ammount, Float::sum);
        }
    }
}
