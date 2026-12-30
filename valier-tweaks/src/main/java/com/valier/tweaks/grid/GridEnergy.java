package com.valier.tweaks.grid;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.TweaksConfig;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModAPIManager;

/**
 * How the Grid talks to other mods' energy: GregTech EU (machines at their own voltage, cables at the point's), IC2 EU
 * and CoFH RF. Each mod's classes are only touched when it is there ({@link Gt}, {@link Ic2}, {@link Rf}).
 */
public final class GridEnergy {

    static final boolean GT = Loader.isModLoaded("gregtech");
    static final boolean IC2 = Loader.isModLoaded("IC2");
    static final boolean RF = ModAPIManager.INSTANCE.hasAPI("CoFHAPI|energy");
    static final boolean BAUBLES = Loader.isModLoaded("Baubles") || Loader.isModLoaded("Baubles|Expanded");

    private GridEnergy() {}

    /** RF per EU, both ways (GregTech's own: 3.6). */
    static double rfPerEu() {
        return Math.max(0.01, TweaksConfig.gridRfPerEu);
    }

    /**
     * Whether a plug or point reaches out to this neighbour (drawn as an arm): anything that carries EU or RF. A
     * GregTech cable only when it is connected on the side facing it: Valier runs GT6-style cables ({@code gt6Cable}),
     * which connect only where a player connects them, and an unconnected one carries nothing to or from it.
     */
    public static long pushRated(TileEntity te, ForgeDirection towards, long budget, long volts, long amps) {
        if (volts <= 0 || amps <= 0 || budget < volts || !GT || te == null || te.isInvalid() || !Gt.is(te)) return 0;
        return Gt.rated(te, towards.getOpposite(), budget, volts, amps);
    }

    public static boolean connects(TileEntity te, ForgeDirection towards) {
        if (te == null || te.isInvalid() || te instanceof TileGrid) return false;
        if (GT && Gt.is(te)) return Gt.joined(te, towards.getOpposite());
        if (IC2 && Ic2.isTile(te)) return true;
        return RF && Rf.connects(te, towards.getOpposite());
    }

    /**
     * Connects the GregTech cables beside a plug or point that aren't connected on the side facing it, as wire cutters
     * would (GT6-style cables don't connect to a block placed next to them). Only cables the player may change (claims).
     * Returns how many it connected.
     */
    static int connectCables(TileGrid t, EntityPlayer p) {
        if (!GT || t.getWorldObj() == null || t.getWorldObj().isRemote) return 0;
        int n = 0;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            int x = t.xCoord + d.offsetX, y = t.yCoord + d.offsetY, z = t.zCoord + d.offsetZ;
            if (!t.getWorldObj().blockExists(x, y, z)) continue;
            TileEntity te = t.getWorldObj().getTileEntity(x, y, z);
            if (te == null || te.isInvalid() || p != null && !com.valier.tweaks.LootSpawners.mayChange(p, t.getWorldObj(), x, y, z)) continue;
            if (Gt.connectCable(te, d.getOpposite())) n++;
        }
        if (n > 0) t.nearDirty = true;
        return n;
    }

    /** The sides (a bit each, by ForgeDirection) where a GregTech cable touches it without being connected to it. */
    static int looseCables(TileGrid t) {
        if (!GT) return 0;
        t.refreshNear();
        int m = 0;
        for (int s = 0; s < 6; s++)
            if (t.nearKind[s] == 1 && !Gt.joined(t.near[s], ForgeDirection.getOrientation(s).getOpposite())) m |= 1 << s;
        return m;
    }

    /** What a neighbour is to a point: 0 nothing, 1 a GregTech machine or cable, 2 an IC2 sink, 3 an RF receiver. */
    static int kind(TileEntity te, ForgeDirection towards) {
        if (te == null || te.isInvalid() || te instanceof TileGrid) return 0;
        if (GT && Gt.is(te)) return 1;
        if (IC2 && Ic2.isSink(te)) return 2;
        if (RF && Rf.isReceiver(te, towards.getOpposite())) return 3;
        return 0;
    }

    /**
     * Sends up to budget EU into a neighbour, at most maxVolts a packet and amps packets (GregTech; IC2 the same way).
     * fixedVolts &gt; 0: the voltage to use where a neighbour doesn't say what it takes (a GregTech cable). Returns EU
     * used.
     */
    static long push(TileEntity te, int kind, ForgeDirection towards, long budget, long maxVolts, long amps, long fixedVolts) {
        if (budget <= 0) return 0;
        ForgeDirection side = towards.getOpposite(); // the neighbour's side we touch
        switch (kind) {
            case 1:
                return Gt.push(te, side, budget, maxVolts, amps, fixedVolts);
            case 2:
                return Ic2.push(te, side, budget, maxVolts, amps);
            default:
                return 0;
        }
    }

    /** What a neighbour would take (EU) this tick, at most cap; a GregTech cable says nothing, so: cap. */
    static long demand(TileEntity te, int kind, ForgeDirection towards, long cap, long maxVolts, long amps) {
        switch (kind) {
            case 1:
                return Gt.demand(te, towards.getOpposite(), cap, maxVolts, amps);
            case 2:
                return Math.min(cap, (long) Ic2.demand(te));
            case 3:
                return Math.min(cap, (long) Math.ceil(Rf.demand(te, towards.getOpposite()) / rfPerEu()));
            default:
                return 0;
        }
    }

    /** RF into a receiver, up to rf; returns RF taken. */
    static int pushRf(TileEntity te, ForgeDirection towards, int rf) {
        return Rf.push(te, towards.getOpposite(), rf);
    }

    /** Charges a player's items (inventory, armour, baubles) by up to eu (EU; RF items at the RF rate). Returns EU used. */
    static long charge(EntityPlayer p, long eu) {
        long used = 0;
        used += chargeAll(p.inventory.armorInventory, eu - used);
        used += chargeAll(p.inventory.mainInventory, eu - used);
        if (BAUBLES && used < eu) {
            try {
                IInventory b = Baubles.of(p);
                if (b != null) for (int i = 0; i < b.getSizeInventory() && used < eu; i++) used += chargeOne(b.getStackInSlot(i), eu - used);
            } catch (Throwable ignored) {}
        }
        return used;
    }

    private static long chargeAll(ItemStack[] stacks, long eu) {
        long used = 0;
        for (ItemStack s : stacks) {
            if (used >= eu) break;
            used += chargeOne(s, eu - used);
        }
        return used;
    }

    static long chargeOne(ItemStack s, long eu) {
        if (s == null || eu <= 0) return 0;
        if (IC2) {
            long n = Ic2.charge(s, eu);
            if (n >= 0) return n;
        }
        if (RF) {
            int rf = Rf.chargeItem(s, (int) Math.min(Integer.MAX_VALUE, eu * rfPerEu()));
            if (rf >= 0) return (long) Math.ceil(rf / rfPerEu());
        }
        return 0;
    }

    /** 2.21.0, for the Arcane Charger: charges an item by up to eu; returns EU used. */
    public static long chargeItem(ItemStack s, long eu) {
        return chargeOne(s, eu);
    }

    /** Whether EU or RF is kept in an item. */
    public static boolean chargeable(ItemStack s) {
        return IC2 && Ic2.holds(s) || RF && Rf.holds(s);
    }

    /** IC2's energy net: a plug joins it as a sink (so IC2 generators and cables feed it). */
    static void ic2Load(TileEntity te, boolean load) {
        if (IC2) Ic2.post(te, load);
    }

    // ---- GregTech ------------------------------------------------------------------------------------------------------

    static final class Gt {

        static boolean is(TileEntity te) {
            return te instanceof gregtech.api.interfaces.tileentity.IEnergyConnected;
        }

        /** A GregTech cable (its tile says nothing about what it takes: 0 V, no input side), else null. */
        static gregtech.api.metatileentity.implementations.MTECable cable(TileEntity te) {
            if (!(te instanceof gregtech.api.interfaces.tileentity.IGregTechTileEntity)) return null;
            Object m = ((gregtech.api.interfaces.tileentity.IGregTechTileEntity) te).getMetaTileEntity();
            return m instanceof gregtech.api.metatileentity.implementations.MTECable ? (gregtech.api.metatileentity.implementations.MTECable) m
                : null;
        }

        /** Whether a GregTech neighbour is joined to us on its side: a cable only when connected there; machines always. */
        static long rated(TileEntity te, ForgeDirection side, long budget, long v, long amps) {
            if (!joined(te, side)) return 0;
            gregtech.api.metatileentity.implementations.MTECable wire = cable(te);
            if (wire != null) {
                if (wire.mVoltage < v) return 0;
            } else if (te instanceof gregtech.api.interfaces.tileentity.IBasicEnergyContainer) {
                if (((gregtech.api.interfaces.tileentity.IBasicEnergyContainer) te).getInputVoltage() < v) return 0;
            } else if (te instanceof com.valier.tweaks.machine.TileMachineIO) {
                com.valier.tweaks.machine.TileSoloMachine m = valier(te, side);
                if (m == null || m.volts() < v) return 0;
            }
            long offer = Math.min(budget / v, amps) * v;
            return Math.min(offer, push(te, side, offer, v, amps, v));
        }

        static boolean joined(TileEntity te, ForgeDirection side) {
            gregtech.api.metatileentity.implementations.MTECable c = cable(te);
            return c == null || c.isConnectedAtSide(side);
        }

        /** Connects a GregTech cable on its side toward us, if it isn't already. True when it connected. */
        static boolean connectCable(TileEntity te, ForgeDirection side) {
            gregtech.api.metatileentity.implementations.MTECable c = cable(te);
            if (c == null || c.isConnectedAtSide(side)) return false;
            return c.connect(side) > 0 && c.isConnectedAtSide(side);
        }

        /** The Valier machine a block is or belongs to, when that block takes EU. */
        private static com.valier.tweaks.machine.TileSoloMachine valier(TileEntity te, ForgeDirection side) {
            return ((gregtech.api.interfaces.tileentity.IEnergyConnected) te).inputEnergyFrom(side) ? com.valier.tweaks.machine.TileSoloMachine.of(te) : null;
        }

        static long demand(TileEntity te, ForgeDirection side, long cap, long maxVolts, long amps) {
            gregtech.api.metatileentity.implementations.MTECable c = cable(te);
            if (c != null) return c.isConnectedAtSide(side) ? cap : 0; // a cable says only by taking; unconnected, it takes nothing
            if (te instanceof gregtech.api.interfaces.tileentity.IBasicEnergyContainer) {
                gregtech.api.interfaces.tileentity.IBasicEnergyContainer m = (gregtech.api.interfaces.tileentity.IBasicEnergyContainer) te;
                if (!m.inputEnergyFrom(side)) return 0;
                long v = Math.min(m.getInputVoltage(), maxVolts);
                if (v <= 0) return 0;
                long room = Math.max(0, m.getEUCapacity() - m.getStoredEU());
                long a = Math.min(amps, Math.max(0, m.getInputAmperage()));
                return Math.min(cap, Math.min(room + v, a * v));
            }
            if (te instanceof com.valier.tweaks.machine.TileMachineIO) { // 2.22.0: any block of a multiblock
                com.valier.tweaks.machine.TileSoloMachine m = valier(te, side);
                return m == null ? 0 : (long) Math.min(cap, m.room());
            }
            return cap; // a cable: it says only by taking
        }

        static long push(TileEntity te, ForgeDirection side, long budget, long maxVolts, long amps, long fixedVolts) {
            gregtech.api.interfaces.tileentity.IEnergyConnected c = (gregtech.api.interfaces.tileentity.IEnergyConnected) te;
            gregtech.api.metatileentity.implementations.MTECable cable = cable(te);
            long v;
            if (cable != null) { // the voltage set at the point, never over the cable's own (it doesn't burn), in its amps
                v = Math.min(fixedVolts > 0 ? Math.min(fixedVolts, maxVolts) : maxVolts, cable.mVoltage);
                amps = Math.min(amps, Math.max(1, cable.mAmperage));
            } else if (!c.inputEnergyFrom(side)) return 0;
            else if (te instanceof gregtech.api.interfaces.tileentity.IBasicEnergyContainer) {
                gregtech.api.interfaces.tileentity.IBasicEnergyContainer m = (gregtech.api.interfaces.tileentity.IBasicEnergyContainer) te;
                v = Math.min(m.getInputVoltage(), maxVolts); // never over what it takes: nothing explodes
                amps = Math.min(amps, Math.max(0, m.getInputAmperage()));
            } else if (te instanceof com.valier.tweaks.machine.TileMachineIO) v = Math.min(valier(te, side).volts(), maxVolts);
            else v = fixedVolts > 0 ? Math.min(fixedVolts, maxVolts) : maxVolts;
            if (v <= 0) return 0;
            long a = Math.min(amps, budget / v);
            if (a <= 0) return 0;
            long took = c.injectEnergyUnits(side, v, a);
            return Math.max(0, took) * v;
        }
    }

    // ---- IC2 -----------------------------------------------------------------------------------------------------------

    static final class Ic2 {

        static boolean isTile(TileEntity te) {
            return te instanceof ic2.api.energy.tile.IEnergyTile;
        }

        static boolean isSink(TileEntity te) {
            return te instanceof ic2.api.energy.tile.IEnergySink;
        }

        static double demand(TileEntity te) {
            return Math.max(0, ((ic2.api.energy.tile.IEnergySink) te).getDemandedEnergy());
        }

        static long push(TileEntity te, ForgeDirection side, long budget, long maxVolts, long amps) {
            ic2.api.energy.tile.IEnergySink s = (ic2.api.energy.tile.IEnergySink) te;
            if (!s.acceptsEnergyFrom(null, side)) return 0;
            int tier = s.getSinkTier();
            long v = Math.min(maxVolts, tier <= 0 ? 8 : tier > GridTier.COUNT ? maxVolts : GridTier.VOLTS[tier - 1]);
            long used = 0;
            for (long k = 0; k < Math.min(amps, 16) && used + v <= budget; k++) {
                double want = s.getDemandedEnergy();
                if (want <= 0) break;
                double packet = Math.min(v, want);
                double left = s.injectEnergy(side, packet, v);
                long took = (long) Math.ceil(packet - Math.max(0, left));
                if (took <= 0) break;
                used += took;
            }
            return used;
        }

        static boolean holds(ItemStack s) {
            return s.getItem() instanceof ic2.api.item.IElectricItem && ((ic2.api.item.IElectricItem) s.getItem()).getMaxCharge(s) > 0;
        }

        static long charge(ItemStack s, long eu) {
            if (!(s.getItem() instanceof ic2.api.item.IElectricItem)) return -1;
            return (long) Math.ceil(ic2.api.item.ElectricItem.manager.charge(s, eu, Integer.MAX_VALUE, true, false));
        }

        static void post(TileEntity te, boolean load) {
            if (!(te instanceof ic2.api.energy.tile.IEnergyTile)) return;
            MinecraftForge.EVENT_BUS.post(load ? new ic2.api.energy.event.EnergyTileLoadEvent((ic2.api.energy.tile.IEnergyTile) te)
                : new ic2.api.energy.event.EnergyTileUnloadEvent((ic2.api.energy.tile.IEnergyTile) te));
        }
    }

    // ---- RF ------------------------------------------------------------------------------------------------------------

    static final class Rf {

        static boolean connects(TileEntity te, ForgeDirection side) {
            return te instanceof cofh.api.energy.IEnergyConnection && ((cofh.api.energy.IEnergyConnection) te).canConnectEnergy(side);
        }

        static boolean isReceiver(TileEntity te, ForgeDirection side) {
            return te instanceof cofh.api.energy.IEnergyReceiver && ((cofh.api.energy.IEnergyReceiver) te).canConnectEnergy(side);
        }

        static int demand(TileEntity te, ForgeDirection side) {
            return Math.max(0, ((cofh.api.energy.IEnergyReceiver) te).receiveEnergy(side, Integer.MAX_VALUE, true));
        }

        static int push(TileEntity te, ForgeDirection side, int rf) {
            if (rf <= 0) return 0;
            return Math.max(0, ((cofh.api.energy.IEnergyReceiver) te).receiveEnergy(side, rf, false));
        }

        static boolean holds(ItemStack s) {
            return s.getItem() instanceof cofh.api.energy.IEnergyContainerItem && ((cofh.api.energy.IEnergyContainerItem) s.getItem()).getMaxEnergyStored(s) > 0;
        }

        static int chargeItem(ItemStack s, int rf) {
            if (!(s.getItem() instanceof cofh.api.energy.IEnergyContainerItem)) return -1;
            return Math.max(0, ((cofh.api.energy.IEnergyContainerItem) s.getItem()).receiveEnergy(s, rf, false));
        }
    }

    static final class Baubles {

        static IInventory of(EntityPlayer p) {
            return baubles.api.BaublesApi.getBaubles(p);
        }
    }
}
