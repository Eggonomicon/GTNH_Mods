package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * 2.25.0, the Nightward: no monsters or bats spawn near it, as with GregTech's Monster Repellator, half as far again for a
 * quarter of the EU, and it can be told to reach less, so that a mob farm nearby goes on. It tells its world once a second;
 * a ward that hasn't for two seconds (off, broken, its chunk gone) is forgotten, so there is nothing to clean up.
 */
final class WardWork extends SoloWork {

    static final int EVERY = 20;
    private static final double[] SHARE = { 1, .5, .25, .125 }, FAR = { 1, 1.25, 1.5, 2 };

    static final class Ward {

        final int x, y, z;
        double r2;
        long until;

        Ward(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static final WeakHashMap<World, List<Ward>> WARDS = new WeakHashMap<>();
    private static boolean listens;

    WardWork() {
        if (listens) return;
        listens = true;
        MinecraftForge.EVENT_BUS.register(new Spawns());
    }

    public static final class Spawns {

        @SubscribeEvent
        public void onSpawn(LivingSpawnEvent.CheckSpawn e) {
            if (WARDS.isEmpty() || e.getResult() != Event.Result.DEFAULT || e.world.isRemote) return;
            if (!e.entityLiving.isCreatureType(EnumCreatureType.monster, false) && !(e.entityLiving instanceof EntityBat)) return;
            if (warded(e.world, e.entity.posX, e.entity.posY, e.entity.posZ)) e.setResult(Event.Result.DENY);
        }
    }

    static boolean warded(World w, double x, double y, double z) {
        List<Ward> l = WARDS.get(w);
        if (l == null) return false;
        long now = w.getTotalWorldTime();
        for (int i = l.size() - 1; i >= 0; i--) {
            Ward q = l.get(i);
            if (q.until < now) {
                l.remove(i);
                continue;
            }
            double dx = x - q.x - .5, dy = y - q.y - .5, dz = z - q.z - .5;
            if (dx * dx + dy * dy + dz * dz <= q.r2) return true;
        }
        return false;
    }

    private static void tell(TileSoloMachine m, double r) {
        World w = m.getWorldObj();
        List<Ward> l = WARDS.computeIfAbsent(w, k -> new ArrayList<>());
        Ward q = null;
        for (int i = 0; i < l.size() && q == null; i++) if (l.get(i).x == m.xCoord && l.get(i).y == m.yCoord && l.get(i).z == m.zCoord) q = l.get(i);
        if (q == null) l.add(q = new Ward(m.xCoord, m.yCoord, m.zCoord));
        q.r2 = r * r;
        q.until = w.getTotalWorldTime() + 2 * EVERY;
    }

    private static double share(TileSoloMachine m) {
        return SHARE[Math.max(0, Math.min(SHARE.length - 1, m.mode))];
    }

    /** Blocks each way. Without power: a quarter. */
    static double reach(int tier, double share, int level, boolean powered) {
        return (32 + 64 * tier) * share * FAR[level] / (powered ? 1 : 4);
    }

    /** EU a tick: GregTech's takes four times that. */
    static double need(int tier, double share) {
        return Math.pow(4, tier - 1) * share * share;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return false;
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    String note(TileSoloMachine m) {
        return String.format("No monsters spawn within %,.0f blocks", reach(m.tier(), share(m), m.level, m.status != TileRecipeMachine.NO_POWER));
    }

    @Override
    void tick(TileSoloMachine m) {
        if (m.clock % EVERY != 0) {
            m.keep();
            return;
        }
        double share = share(m), eu = need(m.tier(), share) * EVERY, fee = m.aidFee(EVERY, eu);
        m.charge -= fee;
        boolean paid = m.pay(eu, 0);
        if (!paid) m.charge += fee;
        m.level = paid && fee > 0 ? m.overclock : 0;
        m.used = paid ? eu / EVERY : 0;
        m.status = paid ? TileRecipeMachine.RUNNING : TileRecipeMachine.NO_POWER;
        tell(m, reach(m.tier(), share, m.level, paid));
        m.saveSoon();
    }
}
