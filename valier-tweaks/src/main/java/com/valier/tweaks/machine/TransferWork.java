package com.valier.tweaks.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.pipe.TeamScope;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.util.GTUtility;
import gregtech.common.config.MachineStats;
import gregtech.common.tileentities.machines.basic.MTEMicrowaveEnergyTransmitter;

/**
 * GregTech's Microwave Energy Transmitters, HV to UV in one block: power to one block at a set place, in packets of that block's own
 * voltage. Four packets a tick where GregTech's sends one, for half of what gets lost on the way. Magic sends more at once and loses
 * less. The place, the land and the anchor are looked at once a second, and no chunk is loaded for it.
 */
final class TransferWork extends SoloWork {

    static final int AMPS = 20, PACKETS = 4;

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
        return m.beam == null || m.beam.address.isEmpty() ? "Set a receiver in Tags" : m.beam.note;
    }

    static double cap(TileSoloMachine m) {
        return Math.min(1L << 50, m.volts() * 512L);
    }

    /** Where it sends to. */
    static final class Link {

        String address = "";
        private int x, y, z, d, wait;
        private TileEntity to;
        private long pct;
        private boolean busy;
        String note = "Looking for the receiver";

        /** "x, y, z" or "x, y, z, dimension"; false when it is neither, and nothing changes. */
        boolean set(String input, int here) {
            String value = input == null ? "" : input.trim();
            if (value.length() > 64) return false;
            int[] a = { 0, 0, 0, here };
            if (!value.isEmpty()) {
                String[] f = value.split("[,\\s]+");
                if (f.length != 3 && f.length != 4) return false;
                try {
                    for (int i = 0; i < f.length; i++) a[i] = Integer.parseInt(f[i]);
                } catch (NumberFormatException none) {
                    return false;
                }
                if (Math.abs((long) a[0]) >= 30_000_000 || Math.abs((long) a[2]) >= 30_000_000 || a[1] < 0 || a[1] > 255) return false;
            }
            x = a[0];
            y = a[1];
            z = a[2];
            d = a[3];
            address = value.isEmpty() ? "" : x + ", " + y + ", " + z + ", " + d;
            to = null;
            wait = 0;
            note = "Looking for the receiver";
            return true;
        }

        void write(NBTTagCompound t) {
            t.setString("BeamTo", address);
        }

        static Link read(NBTTagCompound t) {
            if (!t.hasKey("BeamTo", 8)) return null;
            Link l = new Link();
            l.set(t.getString("BeamTo"), 0);
            return l;
        }
    }

    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            return Native.ready();
        } catch (RuntimeException | LinkageError absent) {
            return false;
        }
    }

    static ItemStack donor() {
        return available() ? ItemList.MicroTransmitter_HV.get(1L) : null;
    }

    static boolean mayUse(TileSoloMachine m, EntityPlayer p) {
        return m != null && p != null && m.getWorldObj() != null && LootSpawners.mayChange(p, m.getWorldObj(), m.xCoord, m.yCoord, m.zCoord);
    }

    static boolean edit(TileSoloMachine m, String address) {
        Link l = m.beam == null ? new Link() : m.beam;
        if (!l.set(address, m.getWorldObj().provider.dimensionId)) return false;
        m.beam = l;
        m.tags[0] = l.address;
        m.saveSoon();
        return true;
    }

    static long accept(TileSoloMachine m, long v, long amps, long taken) {
        if (m.beam != null && m.beam.busy) return 0;
        return PowerRules.accept(v, amps, m.volts(), taken, AMPS, cap(m) - m.eu);
    }

    /** What a packet costs: itself, and what is lost on the way. GregTech's formula, with half the loss, and a share of that on magic. */
    static double cost(long packet, long own, long pct, int level) {
        return packet + Math.min(own, packet) * pct / 200.0 / (level + 1);
    }

    /** Per cent GregTech's loses over a distance. */
    static long loss(double dx, double dy, double dz, boolean cross, int maximum, int range) {
        long far = (long) Math.sqrt(dx * dx + dy * dy + dz * dz) * (cross ? 100 : 1);
        return 10 + (range <= 0 ? 0 : far * Math.max(0, maximum - 10) / range);
    }

    @Override
    void tick(TileSoloMachine m) {
        Link l = m.beam;
        if (l != null && l.busy) return;
        m.used = 0;
        m.level = 0;
        m.onMagic = false;
        m.status = TileRecipeMachine.IDLE;
        if (l == null || l.address.isEmpty()) return;
        if (--l.wait <= 0) {
            l.wait = 20;
            l.to = null;
            l.to = Native.find(m, l);
        }
        if (l.to == null) return;
        l.busy = true;
        try {
            Native.send(m, l);
        } finally {
            l.busy = false;
        }
    }

    private static final class Native {

        static boolean ready() {
            return GregTechAPI.METATILEENTITIES != null && GregTechAPI.METATILEENTITIES.length > 1161
                && GregTechAPI.METATILEENTITIES[1161] instanceof MTEMicrowaveEnergyTransmitter && ItemList.MicroTransmitter_HV.hasBeenSet();
        }

        static TileEntity find(TileSoloMachine m, Link l) {
            World here = m.getWorldObj();
            boolean cross = l.d != here.provider.dimensionId;
            if (cross && !(MachineStats.teleporter.interDimensionalTPAllowed && GTUtility.isRealDimension(here.provider.dimensionId) && GTUtility.isRealDimension(l.d)
                && here.getBlock(m.xCoord, m.yCoord - 1, m.zCoord) == GregTechAPI.sBlockMetal5 && here.getBlockMetadata(m.xCoord, m.yCoord - 1, m.zCoord) == 8)) {
                l.note = "Another dimension needs a block of osmiridium under it";
                return null;
            }
            World w = cross ? DimensionManager.getWorld(l.d) : here;
            if (w == null || !w.blockExists(l.x, l.y, l.z)) {
                l.note = "The receiver's land isn't loaded";
                return null;
            }
            if (!TeamScope.mayMine(m.owner, w, l.x, l.z)) {
                l.note = "The receiver is on another team's land";
                return null;
            }
            TileEntity te = w.getTileEntity(l.x, l.y, l.z);
            boolean good = te instanceof BaseMetaTileEntity && ((BaseMetaTileEntity) te).isEnetInput() && !(((BaseMetaTileEntity) te).getMetaTileEntity() instanceof MTEMicrowaveEnergyTransmitter)
                || te instanceof TileSoloMachine && ((TileSoloMachine) te).kind() != SoloKind.BEAM;
            if (!good) {
                l.note = "Nothing there takes EU";
                return null;
            }
            l.pct = loss(m.xCoord - l.x, m.yCoord - l.y, m.zCoord - l.z, cross, MachineStats.microwaveEnergyTransmitter.maxLoss, MachineStats.microwaveEnergyTransmitter.maxLossDistance);
            return te;
        }

        static void send(TileSoloMachine m, Link l) {
            TileEntity te = l.to;
            if (te.isInvalid() || !te.getWorldObj().blockExists(l.x, l.y, l.z)) {
                l.wait = 0;
                return;
            }
            BaseMetaTileEntity gt = te instanceof BaseMetaTileEntity ? (BaseMetaTileEntity) te : null;
            TileSoloMachine ours = gt == null ? (TileSoloMachine) te : null;
            long v = gt == null ? ours.volts() : gt.getMaxSafeInput();
            double before = gt == null ? ours.eu : gt.getStoredEU(), room = (gt == null ? ours.euCap() : gt.getEUCapacity()) - before;
            if (v <= 0 || room < v) {
                m.status = TileRecipeMachine.FULL;
                l.note = "The receiver is full";
                return;
            }
            int level = PowerRules.boost(m.overclock, m.charge, m.drain(m.overclock));
            double each = cost(v, m.volts(), l.pct, level);
            long n = (long) Math.min(Math.min(room / v, m.eu / each), PACKETS * (level + 1L));
            double plain = cost(v, m.volts(), l.pct, 0); // up to two packets go at this price
            if (m.eu < plain * (PACKETS / 2)) n = Math.min(n, (long) (m.eu / plain));
            if (n < 1) {
                m.status = TileRecipeMachine.NO_POWER;
                l.note = "Needs " + (long) Math.ceil(each) + " EU a packet";
                return;
            }
            if (gt == null) ours.injectEnergyUnits(ForgeDirection.UP, v, n);
            else gt.injectEnergyUnits(ForgeDirection.UNKNOWN, v, n);
            // what arrived is what it pays for, whatever the receiver says
            double got = (gt == null ? ours.eu : gt.getStoredEU()) - before;
            if (got <= 0) {
                l.note = "The receiver takes nothing now";
                return;
            }
            boolean magic = level > 0 && got > v * PACKETS / 2.0; // a trickle isn't worth magic: it goes at the plain price
            m.used = got / v * (magic ? each : plain);
            m.eu = Math.max(0, m.eu - m.used);
            if (magic) {
                m.charge -= m.drain(level);
                m.onMagic = true;
            }
            m.level = m.onMagic ? level : 0;
            m.status = TileRecipeMachine.RUNNING;
            l.note = "Sending " + (long) got + " EU/t";
            m.saveSoon();
        }
    }
}
