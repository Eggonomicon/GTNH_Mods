package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.grid.GridEnergy;

/** Three single-block grid controls. All transfers go through the normal GT-rated neighbour boundary. */
final class GridWork extends SoloWork {
    static final class State {
        long tick = Long.MIN_VALUE;
        int start, cooldown;
        boolean busy;
    }

    static boolean managed(MachineKind k) {
        return k == SoloKind.BUCK || k == SoloKind.DIODE || k == SoloKind.WET_TRANSFORMER;
    }

    static boolean port(MachineKind k, int mode, int face, int side, boolean input) {
        if (face < 2 || face > 5 || side < 0 || side > 5 || mode < 0) return false;
        if (k == SoloKind.BUCK) return mode < 7 && (input ? side == (face ^ 1) : side != face && side != (face ^ 1));
        if (k == SoloKind.DIODE) return mode < 2 && (side == face) != input;
        return k == SoloKind.WET_TRANSFORMER && mode < 4 && (side == face) == (input == ((mode & 1) == 0));
    }

    /** Modes on the buck are a cap across all four outlets. The diode circuit is its fuse. */
    static int packets(TileSoloMachine m, boolean input) {
        MachineKind k = m.kind();
        int mode = m.mode, circuit = m.circuit;
        if (mode < 0) return 0;
        if (k == SoloKind.BUCK) {
            if (mode > 6 || m.tier() < 5 || circuit < 1 || circuit > 13 || circuit > 1 + m.tier()) return 0;
            return input ? 2 : 1 << mode;
        }
        if (k == SoloKind.DIODE) return mode <= 1 && circuit > 0 && circuit <= 16 ? circuit : 0;
        if (k != SoloKind.WET_TRANSFORMER || mode > 3) return 0;
        int high = mode < 2 ? 16 : 8;
        return input == ((mode & 1) == 0) ? high : 4 * high;
    }

    static long voltage(TileSoloMachine m, boolean input) {
        if (packets(m, input) == 0) return 0;
        MachineKind k = m.kind();
        if (k == SoloKind.BUCK) return input ? m.volts() : ItemVoltageCore.volts(m.circuit - 1);
        if (k == SoloKind.DIODE) return m.mode == 0 ? 8L : m.volts();
        return input == ((m.mode & 1) == 0) ? m.volts() : m.volts() / 4;
    }

    /** Do not turn a mode switch or a new core into an uncosted step-up transformer. */
    static long accept(TileSoloMachine m, long v, long amps, long used) {
        if (m.isInvalid() || m.gridState != null && m.gridState.busy || !Double.isFinite(m.eu) || m.eu < 0) return 0;
        long out = voltage(m, false), limit = voltage(m, true);
        if (out <= 0 || m.eu > 0 && m.gridBand != out) return 0;
        if (m.kind() == SoloKind.DIODE && v != limit || m.kind() == SoloKind.BUCK && v < out
            || m.kind() == SoloKind.WET_TRANSFORMER && v <= limit / 4) return 0;
        long accepted = PowerRules.accept(v, amps, limit, used, packets(m, true), m.euCap() - m.eu);
        if (accepted > 0) m.gridBand = out;
        return accepted;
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
        long out = voltage(m, false);
        if (m.kind() == SoloKind.BUCK && m.tier() < 5) return "IV core or higher";
        if (out <= 0) return m.kind() == SoloKind.BUCK ? "Set circuit 1 to core + 1" : "Set circuit 1 to 16";
        if (m.eu > 0 && m.gridBand != out) return "Drain at " + m.gridBand + " V first";
        return voltage(m, true) + "V " + packets(m, true) + "A > " + out + "V " + packets(m, false) + "A";
    }

    private static void clear(TileSoloMachine m) {
        m.used = 0;
        m.level = 0;
        m.onMagic = false;
        m.status = TileRecipeMachine.IDLE;
        if (m.ledger != null) m.ledger.sent = 0;
    }

    @Override
    void tick(TileSoloMachine m) {
        State s = m.gridState;
        if (s != null && s.busy) return;
        World world = m.getWorldObj();
        if (world == null || world.isRemote || m.isInvalid()) return;
        if (s != null && s.tick == world.getTotalWorldTime()) return;
        if (!(m.eu > 0) || !Double.isFinite(m.eu)) {
            clear(m);
            return;
        }
        long now = world.getTotalWorldTime();
        clear(m);
        if (s != null && s.cooldown > 0) {
            --s.cooldown;
            s.tick = now;
            return;
        }
        long v = voltage(m, false);
        if (v <= 0 || v != m.gridBand || m.eu < v) return;
        if (s == null) m.gridState = s = new State();
        s.tick = now;
        s.busy = true;
        try {
            send(m, s, world, v);
        } finally {
            s.busy = false;
        }
    }

    private static void send(TileSoloMachine m, State s, World w, long v) {
        int cap = packets(m, false);
        int base = (int) Math.min(cap, (long) m.eu / v);
        // Extra packets substitute paid charge for missing supply, never raise an amp rating.
        int level = m.overclock;
        double fee = level >= 1 && level <= 3 ? m.drain(level) : 0;
        int offer = base;
        if (base < cap && fee > 0 && Double.isFinite(m.charge) && m.charge >= fee)
            offer += (int) Math.min(Math.min(cap - base, base * level), (m.charge - fee) * TileSoloMachine.EU_PER_CHARGE / v);
        int remaining = offer;
        boolean charged = false;
        int start = s.start;
        for (int i = 0; i < 6 && remaining > 0; ++i) {
            int side = (start + i) % 6;
            if (!port(m.kind(), m.mode, m.facing, side, false)) continue;
            ForgeDirection d = ForgeDirection.getOrientation(side);
            int x = m.xCoord + d.offsetX, y = m.yCoord + d.offsetY, z = m.zCoord + d.offsetZ;
            if (y < 0 || y >= 256 || !w.blockExists(x, y, z)) continue;
            TileEntity te = w.getTileEntity(x, y, z);
            if (te == null || te == m || te.isInvalid() || te.getWorldObj() != w
                || te.xCoord != x || te.yCoord != y || te.zCoord != z || TileSoloMachine.of(te) == m) continue;
            long delivered = GridEnergy.pushRated(te, d, v * remaining, v, remaining);
            if (delivered <= 0) continue;
            // GridEnergy returns whole packets clamped to the offer. Settle this face before the next callback.
            int count = (int) Math.min(remaining, delivered / v);
            int ordinary = Math.min(Math.max(0, base - (offer - remaining)), count);
            long paid = v * ordinary;
            m.eu -= paid;
            m.used += paid;
            if (ordinary < count) {
                double drain = (charged ? 0 : fee) + v * (count - ordinary) / TileSoloMachine.EU_PER_CHARGE;
                m.charge = Math.max(0, m.charge - drain);
                m.level = level;
                charged = true;
            }
            remaining -= count;
            s.start = (side + 1) % 6;
            m.ledger().sent = (offer - remaining) * v;
            m.status = TileRecipeMachine.RUNNING;
            if (m.eu == 0) m.gridBand = 0;
            if (offer - remaining == count) m.saveSoon();
        }
        if (remaining == offer) s.cooldown = 19;
    }
}
