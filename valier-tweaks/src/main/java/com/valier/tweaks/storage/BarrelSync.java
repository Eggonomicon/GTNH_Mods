package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import net.minecraftforge.event.world.WorldEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Tells loaded barrels that their store changed, at most every 10 ticks: their label on players' screens (only players
 * watching their chunk get anything) and comparators next to them. A store that changes a thousand times in those 10
 * ticks costs one update per barrel showing it. Also links barrels that just loaded to their store (a tick later, never
 * in the middle of a chunk load). Server thread only.
 */
public final class BarrelSync {

    private static final Set<BarrelStore> DIRTY = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final List<TileBarrel> LOADED = new ArrayList<>();
    /** Barrels placed while Forge could still undo it, with what their item held (see ItemBlockBarrel). */
    private static final List<Object[]> PLACED = new ArrayList<>();
    /** 2.14.0: fluid and essentia barrels' stores that changed: their barrels' faces and comparators wait for the next 10th tick. */
    private static final Set<TankStore> TANK_DIRTY = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final List<TileTankBarrel> TANK_LOADED = new ArrayList<>();
    /** 2.14.0: essentia barrels with a Thaumcraft tube or alembic beside them: they draw from it every 5 ticks. */
    private static final Set<TileTankBarrel> PULLERS = Collections.newSetFromMap(new IdentityHashMap<>());
    /** 2.15.0: tank controllers just loaded (they look round a tick later) and essentia controllers drawing like jars. */
    private static final List<TileTankController> CTRL_LOADED = new ArrayList<>();
    private static final Set<TileTankController> CTRL_PULLERS = Collections.newSetFromMap(new IdentityHashMap<>());
    private static int tick;
    /** How long the last tick's work took (the barrel perf test reads it). */
    static long lastTickNanos;

    static void mark(BarrelStore s) {
        DIRTY.add(s);
    }

    static void loaded(TileBarrel t) {
        LOADED.add(t);
    }

    static void tankChanged(TankStore s) {
        TANK_DIRTY.add(s);
    }

    static void tankLoaded(TileTankBarrel t) {
        TANK_LOADED.add(t);
    }

    static void tankGone(TileTankBarrel t) {
        PULLERS.remove(t);
    }

    static void essentiaPulls(TileTankBarrel t, boolean on) {
        if (on && !t.isInvalid()) PULLERS.add(t);
        else PULLERS.remove(t);
    }

    /** How many essentia barrels draw from blocks beside them now (the self-test reads it). */
    static void controllerLoaded(TileTankController c) {
        CTRL_LOADED.add(c);
    }

    static void controllerGone(TileTankController c) {
        CTRL_PULLERS.remove(c);
    }

    static void controllerPulls(TileTankController c, boolean on) {
        if (on && !c.isInvalid()) CTRL_PULLERS.add(c);
        else CTRL_PULLERS.remove(c);
    }

    static int controllerPullers() {
        return CTRL_PULLERS.size();
    }

    static int pullers() {
        return PULLERS.size();
    }

    static void placed(net.minecraft.tileentity.TileEntity t, net.minecraft.nbt.NBTTagCompound item, net.minecraft.entity.player.EntityPlayer by) {
        PLACED.add(new Object[] { t, item, by });
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        long t0 = System.nanoTime();
        try {
            work();
        } finally {
            lastTickNanos = System.nanoTime() - t0;
            com.valier.tweaks.ValierCost.add(com.valier.tweaks.ValierCost.Part.BARRELS, t0);
        }
    }

    /** Placements that stood: what their items held goes in now (an undone one is gone, and its item kept it all). */
    static void flushPlaced() {
        if (PLACED.isEmpty()) return;
        Object[][] now = PLACED.toArray(new Object[0][]);
        PLACED.clear();
        for (Object[] p : now) {
            net.minecraft.tileentity.TileEntity t = (net.minecraft.tileentity.TileEntity) p[0];
            net.minecraft.world.World w = t.getWorldObj();
            if (t.isInvalid() || w == null || w.getTileEntity(t.xCoord, t.yCoord, t.zCoord) != t) continue;
            net.minecraft.nbt.NBTTagCompound item = (net.minecraft.nbt.NBTTagCompound) p[1];
            net.minecraft.entity.player.EntityPlayer by = (net.minecraft.entity.player.EntityPlayer) p[2];
            if (t instanceof TileTankBarrel) ItemBlockTankBarrel.rejoin((TileTankBarrel) t, item, by); // 2.17.0
            else ItemBlockBarrel.fill((TileBarrel) t, item, by);
        }
    }

    private void work() {
        flushPlaced();
        if (!LOADED.isEmpty()) {
            TileBarrel[] now = LOADED.toArray(new TileBarrel[0]);
            LOADED.clear();
            for (TileBarrel t : now) {
                if (t.isInvalid() || t.getWorldObj() == null) continue;
                t.store();
                // Again now its chunk is all there: a controller that looked while it loaded didn't see it yet.
                TileBarrelController.changed(t);
            }
        }
        TileBarrelController.refreshWatched();
        tanks();
        StoreSides.tick(tick); // 2.33.0
        if (tick % 10 != 0 || DIRTY.isEmpty()) return;
        BarrelStore[] now = DIRTY.toArray(new BarrelStore[0]);
        DIRTY.clear();
        for (BarrelStore s : now) {
            s.dirty = false;
            for (TileBarrel t : s.viewers.toArray(new TileBarrel[0])) t.storeShown();
            for (BarrelStore.Watcher w : s.watchers.toArray(new BarrelStore.Watcher[0])) w.storeChanged();
        }
    }

    /** 2.14.0: fluid and essentia barrels: those just loaded look round, pullers draw, changed ones are shown. */
    private static void tanks() {
        ++tick;
        if (!TANK_LOADED.isEmpty()) {
            TileTankBarrel[] now = TANK_LOADED.toArray(new TileTankBarrel[0]);
            TANK_LOADED.clear();
            for (TileTankBarrel t : now) if (!t.isInvalid() && t.getWorldObj() != null) t.loaded();
        }
        if (!CTRL_LOADED.isEmpty()) {
            TileTankController[] now = CTRL_LOADED.toArray(new TileTankController[0]);
            CTRL_LOADED.clear();
            for (TileTankController c : now) if (!c.isInvalid() && c.getWorldObj() != null) c.lookAround();
        }
        if (tick % 5 == 0 && !CTRL_PULLERS.isEmpty()) {
            for (TileTankController c : CTRL_PULLERS.toArray(new TileTankController[0])) {
                if (c.isInvalid()) CTRL_PULLERS.remove(c);
                else c.pullTick();
            }
        }
        if (tick % 5 == 0 && !PULLERS.isEmpty()) {
            for (TileTankBarrel t : PULLERS.toArray(new TileTankBarrel[0])) {
                if (t.isInvalid()) PULLERS.remove(t);
                else t.pullTick();
            }
        }
        if (tick % 10 == 0 && !TANK_DIRTY.isEmpty()) {
            TankStore[] now = TANK_DIRTY.toArray(new TankStore[0]);
            TANK_DIRTY.clear();
            for (TankStore s : now) {
                s.dirty = false;
                for (TileTankBarrel t : s.viewers.toArray(new TileTankBarrel[0])) t.sync();
                for (BarrelStore.Watcher w : s.watchers.toArray(new BarrelStore.Watcher[0])) w.storeChanged(); // 2.25.0
            }
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.world.isRemote || event.world.provider.dimensionId != 0) return;
        BarrelChannels.forget();
        TankChannels.forget();
        TileBarrelController.aeWatched.clear();
        DIRTY.clear();
        LOADED.clear();
        PLACED.clear();
        TANK_DIRTY.clear();
        TANK_LOADED.clear();
        PULLERS.clear();
        CTRL_LOADED.clear();
        CTRL_PULLERS.clear();
        StoreSides.forget();
    }
}
