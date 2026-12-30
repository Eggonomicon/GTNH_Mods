package com.valier.tweaks.machine;

import java.lang.reflect.Field;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.common.Loader;
import gregtech.api.enums.ItemList;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gtnhintergalactic.tile.multi.elevator.ElevatorUtil;
import gtnhintergalactic.tile.multi.elevator.TileEntitySpaceElevator;
import gtnhintergalactic.tile.multi.elevatormodules.TileEntityModuleBase;

/**
 * Auxiliary power for an existing elevator. The native controller alone forms
 * modules, chooses which can connect and runs the projects. No virtual modules,
 * forced connections, structure scans, chunk tickets or fabricated recipes.
 */
final class ElevatorWork extends SoloWork {
    static final int MIN_TIER = 5, DISTANCE = 24;
    private static final int BURST = 4, IDLE_DELAY = 20;
    private static final String CURSOR = "LiftCursor";

    /** Also used when registering the controller recipe. */
    static boolean available() {
        if (!Loader.isModLoaded("gregtech") || !Loader.isModLoaded("tectech")
            || !Loader.isModLoaded("structurelib") || !Loader.isModLoaded("gtnhintergalactic")) return false;
        try {
            return Native.present();
        } catch (LinkageError unavailable) {
            return false;
        }
    }

    @Override
    boolean takes(ItemStack[] filter, int mode, ItemStack item) {
        return false;
    }

    @Override
    boolean ticks() {
        return true;
    }

    private static final class Monitor {
        long last = Long.MIN_VALUE;
        int retry;
        String message = "IV+ | Face your active elevator 24 blocks ahead, same height";
    }

    @Override
    String note(TileSoloMachine machine) {
        Object live = ((TileGrandMachine) machine).live;
        return live instanceof Monitor ? ((Monitor) live).message : "IV+ | 24 blocks, controllers face each other";
    }

    private static void sleep(TileGrandMachine m, Monitor view, int status, String reason) {
        m.status = status;
        view.retry = IDLE_DELAY - 1;
        view.message = reason;
    }

    @Override
    void tick(TileSoloMachine machine) {
        TileGrandMachine m = (TileGrandMachine) machine;
        if (!(m.live instanceof Monitor)) m.live = new Monitor();
        Monitor view = (Monitor) m.live;
        if (view.last == m.clock) return;
        view.last = m.clock;
        m.level = 0;
        m.used = 0;
        if (view.retry > 0) {
            view.retry--;
            return;
        }
        if (m.tier() < MIN_TIER) {
            sleep(m, view, TileSoloMachine.BETTER_CORE, "Install an IV or higher voltage core");
            return;
        }
        if (m.length <= 0 || m.owner == null || m.getWorldObj() == null || m.getWorldObj().isRemote || m.isInvalid()
            || !m.allowed() || m.facing < 2 || m.facing > 5 || !available()) {
            sleep(m, view, TileRecipeMachine.STOPPED, "Owner, formed shell and native elevator required");
            return;
        }
        if (!(m.eu >= 0) || !(m.charge >= 0) || Double.isInfinite(m.eu) || Double.isInfinite(m.charge)
            || (m.eu < 1 && m.charge < 1 / TileSoloMachine.EU_PER_CHARGE)) {
            sleep(m, view, TileRecipeMachine.NO_POWER, "Supply EU or magical charge");
            return;
        }
        Native.transfer(m, view);
    }

    /** No optional type is part of the outer worker's signature. */
    private static final class Native {
        // The 2.9.2 public connected flag alone doesn't say *which* lift.
        // Resolve the parent once, read it only, and decline incompatible builds.
        private static final Field PARENT = parent();

        private static Field parent() {
            try {
                Field f = TileEntityModuleBase.class.getDeclaredField("parent");
                if (f.getType() != TileEntitySpaceElevator.class) return null;
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException | RuntimeException unavailable) {
                return null;
            }
        }

        static boolean present() {
            return PARENT != null && ItemList.SpaceElevatorController.hasBeenSet()
                && ItemList.SpaceElevatorMotorT1.hasBeenSet();
        }

        private static boolean linked(TileEntityModuleBase module, TileEntitySpaceElevator lift) {
            try {
                return module.isConnected() && PARENT.get(module) == lift;
            } catch (IllegalAccessException unavailable) {
                return false;
            }
        }

        private static TileEntity loaded(World w, int x, int y, int z) {
            if (y < 0 || y >= w.getHeight() || !w.getChunkProvider().chunkExists(x >> 4, z >> 4)) return null;
            TileEntity tile = w.getTileEntity(x, y, z);
            return tile == null || tile.isInvalid() || tile.getWorldObj() != w
                || tile.xCoord != x || tile.yCoord != y || tile.zCoord != z ? null : tile;
        }

        /** Native M cells form two sets of sockets around a point three blocks
         * behind the controller. Mirroring the structure gives the same set. */
        private static boolean socket(BaseMetaTileEntity lift, BaseMetaTileEntity module, int tier) {
            ForgeDirection f = lift.getFrontFacing();
            long x = Math.abs((long) module.xCoord - lift.xCoord + 3L * f.offsetX);
            long z = Math.abs((long) module.zCoord - lift.zCoord + 3L * f.offsetZ);
            long y = (long) module.yCoord - lift.yCoord;
            if (y < -3 || y > 1) return false;
            long across = Math.min(x, z), radius = Math.max(x, z);
            return (across == 0 || across == 2)
                && (radius == 9 || y != 0 && radius == 8 || tier > 2 && (radius == 22 || y != 0 && radius == 21));
        }

        private static BaseMetaTileEntity target(TileGrandMachine m, BaseMetaTileEntity base,
            TileEntitySpaceElevator lift, TileEntityModuleBase module, int tier) {
            if (module == null || !module.mMachine || !(module.getBaseMetaTileEntity() instanceof BaseMetaTileEntity)) return null;
            BaseMetaTileEntity tile = (BaseMetaTileEntity) module.getBaseMetaTileEntity();
            if (tile.getWorldObj() != m.getWorldObj() || !socket(base, tile, tier)
                || loaded(m.getWorldObj(), tile.xCoord, tile.yCoord, tile.zCoord) != tile
                || tile.getMetaTileEntity() != module || !module.isValid()
                || !m.owner.equals(tile.getOwnerUuid()) || !tile.isAllowedToWork()
                || module.getNeededMotorTier() < 1 || module.getNeededMotorTier() > tier
                || !linked(module, lift)) return null;
            // An empty but formed and enabled module needs a first charge to work.
            return tile;
        }

        private static void transfer(TileGrandMachine m, Monitor view) {
            ForgeDirection front = ForgeDirection.getOrientation(m.facing);
            TileEntity tile = loaded(m.getWorldObj(), m.xCoord + DISTANCE * front.offsetX,
                m.yCoord, m.zCoord + DISTANCE * front.offsetZ);
            if (!(tile instanceof BaseMetaTileEntity) || loaded(m.getWorldObj(), m.xCoord, m.yCoord, m.zCoord) != m) {
                sleep(m, view, TileRecipeMachine.STOPPED, "Need a loaded elevator exactly 24 blocks ahead");
                return;
            }
            BaseMetaTileEntity base = (BaseMetaTileEntity) tile;
            if (base.getFrontFacing() != front.getOpposite() || !m.owner.equals(base.getOwnerUuid())
                || !base.isAllowedToWork() || !base.isActive() || !(base.getMetaTileEntity() instanceof TileEntitySpaceElevator)) {
                sleep(m, view, TileRecipeMachine.STOPPED, "Face your own running elevator, same height");
                return;
            }
            TileEntitySpaceElevator lift = (TileEntitySpaceElevator) base.getMetaTileEntity();
            int tier = lift.getMotorTier();
            List<TileEntityModuleBase> list = lift.mProjectModuleHatches;
            if (!lift.mMachine || !lift.isValid() || lift.getBaseMetaTileEntity() != base || tier < 1 || tier > 5
                || list == null || list.size() > ElevatorUtil.getModuleSlotsUnlocked(tier) || list.size() > 24) {
                sleep(m, view, TileRecipeMachine.STOPPED, "Check native formation, motor and module count");
                return;
            }
            if (list.isEmpty()) {
                sleep(m, view, TileRecipeMachine.IDLE, "Attach modules to the native elevator");
                return;
            }

            // Choose one sufficient funding source, exactly as TileSoloMachine.pay
            // does. All rates fit exactly in a double and charge is in 1/32 units.
            long voltage = m.volts();
            int amps = m.amps();
            if (voltage <= 0 || voltage > Integer.MAX_VALUE || amps < 1) {
                sleep(m, view, TileSoloMachine.BETTER_CORE, "Check the core and energy hatches");
                return;
            }
            long normal = voltage * Math.min(amps, 2 * tier);
            // Grid draw stays inside the normal ceiling. Any boost is
            // genuine charge conversion at the same 32 EU rate as pay().
            int requested = m.overclock > 0 && m.overclock <= 3 ? m.overclock : 0;
            if (requested > 0 && m.charge < m.drain(requested)) requested = 0;
            double unit = TileSoloMachine.EU_PER_CHARGE;
            long baseCost = Math.min(normal, (long) Math.max(m.eu, m.charge * unit));
            long budget = baseCost;
            int level = 0;
            if (baseCost == normal) {
                double free = m.charge - (m.eu >= baseCost ? 0 : baseCost / unit);
                for (int i = 1; i <= requested; i++) {
                    double fee = m.drain(i);
                    if (!(fee > 0 && free >= fee)) continue;
                    long limit = voltage * Math.min(amps, 2 * tier * TileRecipeMachine.MULT[i]);
                    long extra = Math.min(limit - normal, (long) ((free - fee) * unit));
                    if (extra > budget - normal) {
                        budget = normal + extra;
                        level = i;
                    }
                }
            }
            if (budget <= 0) {
                sleep(m, view, TileRecipeMachine.NO_POWER, "Need EU or more magical charge");
                return;
            }

            int n = list.size();
            int first = Math.floorMod(m.own.getInteger(CURSOR), n), next = first;
            int touched = 0;
            long sent = 0;
            double reservedCharge = (level == 0 ? 0 : m.drain(level)) + (budget - baseCost) / unit;
            boolean reserved = false;
            for (int i = 0; i < n && touched < BURST && sent < budget; i++) {
                int index = (first + i) % n;
                TileEntityModuleBase module = list.get(index);
                if (module == null || list.indexOf(module) != index) continue;
                BaseMetaTileEntity receiver = target(m, base, lift, module, tier);
                if (receiver == null) continue;
                long before = receiver.getStoredEU(), cap = receiver.getEUCapacity();
                if (before < 0 || before >= cap) continue;
                long offer = Math.min(cap - before, budget - sent);
                // Never use module.increaseStoredEU(): it calls connect().
                // This is the same GT tile API and capacity cap, without any
                // connection state mutation. Measure the actual accepted delta.
                if (!reserved) {
                    // Reserve a single whole tick before the first GT mutation.
                    // Refusal cannot leak even the first packet.
                    if (!m.pay((double) baseCost, reservedCharge)) {
                        sleep(m, view, TileRecipeMachine.NO_POWER, "Insufficient energy for transfer");
                        return;
                    }
                    reserved = true;
                }
                touched++;
                next = (index + 1) % n;
                receiver.increaseStoredEnergyUnits(offer, false);
                long accepted = receiver.getStoredEU() - before;
                if (accepted <= 0) continue;
                sent += accepted;
                receiver.markDirty();
            }
            if (touched != 0) m.own.setInteger(CURSOR, next);
            int usedBoost = 0;
            while (usedBoost < level && sent > normal * TileRecipeMachine.MULT[usedBoost]) usedBoost++;
            if (reserved) {
                // Pay only the measured delta and least boost that covers it.
                // Restore the normal EU-first choice after partial acceptance.
                long baseUsed = Math.min(baseCost, sent);
                if (m.onMagic && m.eu >= baseUsed) {
                    m.charge += baseCost / unit;
                    m.eu -= baseUsed;
                    m.onMagic = false;
                } else if (m.onMagic) m.charge += (baseCost - baseUsed) / unit;
                else m.eu += baseCost - baseUsed;
                m.charge += reservedCharge - (usedBoost == 0 ? 0 : m.drain(usedBoost)) - (sent - baseUsed) / unit;
                m.used = baseUsed;
            }
            if (sent == 0) {
                sleep(m, view, TileRecipeMachine.IDLE, "Waiting for an enabled connected module with free capacity");
                return;
            }
            m.status = TileRecipeMachine.RUNNING;
            m.level = usedBoost;
            m.finished++;
            m.saveSoon();
            view.message = "Motor " + tier + " | " + sent + " EU into native modules";
        }
    }
}
