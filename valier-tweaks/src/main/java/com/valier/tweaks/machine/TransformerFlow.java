package com.valier.tweaks.machine;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.grid.GridEnergy;

/** The original dry transformer only. Its high side is the core and its low side a quarter of that.
 * Modes 0/1 retain the existing faces. 2/3 are half. 4/5 put the high input at the front. */
final class TransformerFlow {
    private TransformerFlow() {}
    private static final String SAVE = "DryTransformer64";
    private static final int MODES = 6;

    static final class State {
        long sentTick = Long.MIN_VALUE;
        int cursor;
        boolean busy;
    }

    private static boolean program(int mode) {
        return mode >= 0 && mode < MODES;
    }

    private static boolean high(int mode, boolean input) {
        return input == (mode != 1 && mode != 3);
    }

    static boolean port(int mode, int facing, int side, boolean input) {
        if (!program(mode) || facing < 2 || facing > 5 || side < 0 || side > 5) return false;
        return (side == facing) == (input == (mode >= 4));
    }

    static int packets(int mode, boolean input) {
        if (!program(mode)) return 0;
        int high = mode == 2 || mode == 3 || mode == 5 ? 2 : 4;
        return high(mode, input) ? high : high * 4;
    }

    static long voltage(int mode, long rated, boolean input) {
        return !program(mode) || rated < 4 ? 0 : high(mode, input) ? rated : rated / 4;
    }

    private static int route(int tier, int mode, int face) {
        return tier < 1 || tier > ItemVoltageCore.MAX || !program(mode) || face < 2 || face > 5
            ? -1 : tier << 8 | mode << 4 | face;
    }

    private static int route(TileSoloMachine m) {
        return route(m.tier(), m.mode, m.facing);
    }


    static String note(TileSoloMachine m) {
        return voltage(m.mode, m.volts(), true) + "V " + packets(m.mode, true) + "A > "
            + voltage(m.mode, m.volts(), false) + "V " + packets(m.mode, false) + "A";
    }

    static void write(TileSoloMachine m, NBTTagCompound t, long tick, long accepted) {
        State s = m.dryFlow;
        NBTTagCompound n = new NBTTagCompound();
        if (tick != Long.MIN_VALUE) {
            n.setLong("IntakeAt", tick);
            n.setLong("Accepted", accepted);
        }
        if (s != null && s.sentTick != Long.MIN_VALUE) {
            n.setLong("OutputAt", s.sentTick);
            n.setInteger("Next", s.cursor);
        }
        if (!n.hasNoTags()) t.setTag(SAVE, n);
    }

    /** No extra object is allocated for a machine without a transformer stamp. */
    static NBTTagCompound read(TileSoloMachine m, NBTTagCompound t) {
        m.dryFlow = null;
        if (!t.hasKey(SAVE)) return null;
        NBTTagCompound n = t.getCompoundTag(SAVE);
        if (n.hasKey("OutputAt", 4)) {
            State s = m.dryFlow = new State();
            s.sentTick = n.getLong("OutputAt");
            s.cursor = Math.floorMod(n.getInteger("Next"), 6);
        }
        return n;
    }

    private static int boost(TileSoloMachine m) {
        int level = m.overclock;
        if (level < 1 || level > 3 || !Double.isFinite(m.charge)) return 0;
        double fee = m.drain(level);
        return fee > 0 ? PowerRules.boost(level, m.charge, fee) : 0;
    }

    /** Called after the standard GT connection, side and redstone guards. The host books the accepted EU. */
    static long accept(TileSoloMachine m, long v, long amps, long used) {
        if (m.isInvalid() || m.unloaded || used < 0 || m.dryFlow != null && m.dryFlow.busy || route(m) <= 0) return 0;
        long limit = voltage(m.mode, m.volts(), true);
        long budget = packets(m.mode, true) * (1L + boost(m));
        return PowerRules.accept(v, amps, limit, used, budget, m.euCap() - m.eu);
    }

    static void tick(TileSoloMachine m) {
        State s = m.dryFlow;
        if (s != null && s.busy) return;
        World w = m.getWorldObj();
        boolean enabled = w != null && !w.isRemote && !m.isInvalid() && !m.unloaded && m.length > 0
            && MachineProfile.gregTech() && m.allowed();
        if (enabled && s != null && s.sentTick == w.getTotalWorldTime()) return;
        m.used = 0;
        m.level = 0;
        m.onMagic = false;
        m.status = enabled ? TileRecipeMachine.IDLE : TileRecipeMachine.STOPPED;
        if (m.ledger != null) m.ledger.sent = 0;
        if (!enabled || m.eu == 0) return;
        int r = route(m);
        if (r <= 0) {
            m.status = TileRecipeMachine.STOPPED;
            return;
        }
        long v = voltage(m.mode, m.volts(), false);
        if (v <= 0 || m.eu < v) return;
        if (s == null) m.dryFlow = s = new State();
        s.sentTick = w.getTotalWorldTime();
        s.busy = true;
        try {
            send(m, s, w, r, v);
        } finally {
            s.busy = false;
        }
    }

    private static void send(TileSoloMachine m, State s, World w, int r, long v) {
        int amount = packets(m.mode, false), level = boost(m);
        int remaining = (int) Math.min((long) m.eu / v, amount * (1L + level));
        double fee = level > 0 ? m.drain(level) : 0;
        int start = m.mode < 4 ? m.facing : s.cursor;
        int ports = m.mode < 4 ? 1 : 6;
        long sent = 0;
        for (int i = 0; i < ports && remaining > 0; i++) {
            int side = (start + i) % 6;
            if (!port(m.mode, m.facing, side, false)) continue;
            ForgeDirection d = ForgeDirection.getOrientation(side);
            int x = m.xCoord + d.offsetX, y = m.yCoord + d.offsetY, z = m.zCoord + d.offsetZ;
            if (y < 0 || y >= 256 || !w.blockExists(x, y, z)) continue;
            TileEntity te = w.getTileEntity(x, y, z);
            if (te == null || te == m || te.isInvalid() || te.getWorldObj() != w || te.xCoord != x
                || te.yCoord != y || te.zCoord != z || TileSoloMachine.of(te) == m) continue;
            long offer = v * remaining;
            long paid = GridEnergy.pushRated(te, d, offer, v, remaining);
            if (paid <= 0) continue;
            paid = Math.min(offer, paid); // the GT boundary returns whole accepted packets
            sent += paid;
            m.eu -= paid;
            remaining -= (int) ((paid + v - 1) / v);
            s.cursor = (side + 1) % 6;
            if (m.isInvalid() || m.unloaded || !m.allowed() || route(m) != r) break;
        }
        if (sent == 0) {
            if (m.eu >= m.euCap()) m.status = TileRecipeMachine.FULL;
            return;
        }
        m.ledger().sent = sent;
        if (sent > amount * v) {
            m.charge = Math.max(0, m.charge - fee);
            m.level = level;
        }
        m.status = TileRecipeMachine.RUNNING;
        m.saveSoon();
    }
}
