package com.valier.tweaks.machine;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;

import cpw.mods.fml.common.Loader;
import gregtech.api.enums.ItemList;
import micdoodle8.mods.galacticraft.core.client.gui.screen.GuiCelestialSelection.MapMode;
import micdoodle8.mods.galacticraft.core.entities.player.GCPlayerStats;
import micdoodle8.mods.galacticraft.core.util.WorldUtil;

/**
 * 2.26.0, the Ascendant Pillar: instead of the Space Elevator, for people. Whoever steps into its light is carried up and picks
 * a world on Galacticraft's map, as far as the elevator's motors would let them. It keeps no power flowing: a trip is paid as it
 * is made. While nobody stands in it, it looks for someone twice a second and does nothing else.
 */
final class PillarWork extends GrandWork {

    /** From UV as the elevator's first motors; its third, at UEV, reach the farthest worlds. */
    static final int MIN_TIER = 8, FAR_TIER = 10, RISE = 60;
    static final double HIGH = 60;
    /** EU of a trip, in ticks of one ampere. */
    static final int FARE = 40;

    /** Opens the map; a test puts its own here. */
    static java.util.function.BiPredicate<EntityPlayerMP, Integer> map = PillarWork::go;

    /** Who is in it, and for how long; below zero: the map was opened, and they are let down. */
    private static final class Riders {

        final Map<UUID, Integer> in = new HashMap<>();
        int trips;
    }

    static boolean available() {
        return MachineProfile.gregTech() && Loader.isModLoaded("gtnhintergalactic") && Loader.isModLoaded("GalacticraftCore") && ItemList.SpaceElevatorMotorT1.hasBeenSet() && donor() != null;
    }

    static ItemStack donor() {
        return ItemList.SpaceElevatorController.hasBeenSet() ? ItemList.SpaceElevatorController.get(1) : null;
    }

    /** Galacticraft's rank of the farthest world. */
    static int reach(int tier) {
        return tier >= FAR_TIER ? 9 : tier >= MIN_TIER ? 8 : 0;
    }

    static double fare(TileGrandMachine m) {
        return m.volts() * (double) FARE / (1 + (m.charge >= m.drain(m.overclock) * 20 ? m.overclock : 0));
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return false;
    }

    @Override
    boolean takes(Fluid f) {
        return false;
    }

    @Override
    String[] pages() {
        return new String[0];
    }

    @Override
    String note(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (m.tier() < MIN_TIER) return "UV core or higher";
        if (m.status == TileRecipeMachine.NO_POWER) return String.format("Needs %,.0f EU for a trip", fare(m));
        return m.tier() < FAR_TIER ? "Step into the light. UEV core: every world" : "Step into the light";
    }

    @Override
    void tick(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        World w = m.getWorldObj();
        if (w == null || w.isRemote) return;
        Riders r = m.live instanceof Riders ? (Riders) m.live : null;
        if (r == null) m.live = r = new Riders();
        if (r.in.isEmpty() && m.clock % 10 != 0) return;
        m.used = 0;
        m.level = 0;
        m.onMagic = false;
        if (m.tier() < MIN_TIER || !m.allowed()) {
            m.status = m.tier() < MIN_TIER ? TileSoloMachine.BETTER_CORE : TileRecipeMachine.STOPPED;
            r.in.clear();
            return;
        }
        double fare = fare(m);
        m.status = m.eu >= fare ? TileRecipeMachine.RUNNING : TileRecipeMachine.NO_POWER;
        if (m.overclock > 0 && m.charge >= m.drain(m.overclock) * 20) m.level = m.overclock;
        ForgeDirection d = ForgeDirection.getOrientation(m.facing);
        double cx = m.xCoord + .5 - 3 * d.offsetX, cz = m.zCoord + .5 - 3 * d.offsetZ;
        Map<UUID, Integer> still = r.in.isEmpty() ? null : new HashMap<>(r.in);
        for (Object e : w.playerEntities) {
            EntityPlayer p = (EntityPlayer) e;
            if (Math.abs(p.posX - cx) > 1.4 || Math.abs(p.posZ - cz) > 1.4 || p.posY < m.yCoord + .4 || p.posY > m.yCoord + HIGH + 30 || !(p instanceof EntityPlayerMP) || p.isDead
                || p.ridingEntity != null) continue;
            UUID id = p.getUniqueID();
            Integer t = r.in.get(id);
            if (still != null) still.remove(id);
            if (t == null) {
                if (m.status != TileRecipeMachine.RUNNING || p.isSneaking() || p.posY > m.yCoord + 4) continue;
                t = 0;
            }
            p.fallDistance = 0;
            if (t < 0 || p.isSneaking()) { // down again, softly, until they step out of it
                r.in.put(id, -1);
                if (p.posY > m.yCoord + 1.5 && !p.capabilities.isFlying) lift(p, p.isSneaking() ? -.8 : -.35);
                continue;
            }
            t += 1 + m.level;
            if (t == 1 + m.level) {
                m.star = w.getTotalWorldTime();
                w.playSoundEffect(cx, m.yCoord + 1, cz, "portal.trigger", .6F, 1.4F);
                m.sync();
            }
            if (t < RISE) {
                r.in.put(id, t);
                lift(p, Math.min(HIGH / RISE, .1 + t * .06) * (1 + m.level));
                continue;
            }
            r.in.put(id, -1);
            if (m.eu < fare) continue;
            if (!map.test((EntityPlayerMP) p, reach(m.tier()))) continue;
            m.eu -= fare;
            if (m.level > 0) m.charge = Math.max(0, m.charge - m.drain(m.level) * 20);
            r.trips++;
            m.finished++;
            m.saveSoon();
        }
        if (still != null) for (UUID gone : still.keySet()) r.in.remove(gone);
    }

    private static void lift(EntityPlayer p, double speed) {
        p.motionX *= .3;
        p.motionZ *= .3;
        p.motionY = speed;
        p.velocityChanged = true;
    }

    /** As the elevator's own button. */
    private static boolean go(EntityPlayerMP p, int reach) {
        try {
            GCPlayerStats s = GCPlayerStats.get(p);
            s.coordsTeleportedFromX = p.posX;
            s.coordsTeleportedFromZ = p.posZ;
            WorldUtil.toCelestialSelection(p, s, reach, MapMode.TELEPORTATION);
            return true;
        } catch (Exception e) {
            com.valier.tweaks.ValierTweaks.LOG.error("The Ascendant Pillar can't open the map", e);
            return false;
        }
    }

    /** Trips made since it was loaded, for tests. */
    static int trips(TileGrandMachine m) {
        return m.live instanceof Riders ? ((Riders) m.live).trips : 0;
    }
}
