package com.valier.tweaks.machine;

import net.minecraft.nbt.NBTTagCompound;

/**
 * Once-per-world-tick packet limits for a physical storage controller. Only TileSoloMachine.eu stores energy.
 * These counters authorize transfers and survive save/reload to prevent a second allowance in the same tick.
 */
final class BankPackets {
    private BankPackets() {}
    static final int IN = 16, OUT = 16;
    private static final String T = "BankTick82", I = "BankIn82", O = "BankOut82", PAID = "BankPaid82";
    private static final String BOOST = "BankBoost82", ADDED = "BankAdded82", SENT = "BankSent82";
    private static final String DONE = "BankRan82";

    static boolean current(NBTTagCompound t, long tick) {
        return t.hasKey(T, 4) && t.getLong(T) == tick;
    }
    static int input(NBTTagCompound t, long tick) { return current(t, tick) ? t.getInteger(I) : 0; }
    static int output(NBTTagCompound t, long tick) { return current(t, tick) ? t.getInteger(O) : 0; }
    static int boost(NBTTagCompound t, long tick) { return current(t, tick) ? t.getInteger(BOOST) : 0; }
    static double spent(NBTTagCompound t, long tick) { return current(t, tick) ? t.getDouble(PAID) : 0; }
    static boolean ran(NBTTagCompound t, long tick) {
        return t.hasKey(DONE, 4) && t.getLong(DONE) == tick;
    }
    static void finish(NBTTagCompound t, long tick) { t.setLong(DONE, tick); }
    static long openingEnergy(NBTTagCompound t, long tick, long balance) {
        return Math.max(0L, balance - (current(t, tick) ? t.getLong(ADDED) : 0));
    }
    static long openingRoom(NBTTagCompound t, long tick, long balance, long capacity) {
        return Math.max(0L, capacity - balance - (current(t, tick) ? t.getLong(SENT) : 0));
    }

    static boolean valid(NBTTagCompound t, long tick) {
        if (!current(t, tick)) return true;
        int input = t.getInteger(I), output = t.getInteger(O), boost = t.getInteger(BOOST);
        double cost = t.getDouble(PAID);
        long a = t.getLong(ADDED), b = t.getLong(SENT);
        return input >= 0 && output >= 0 && boost >= 0 && boost <= 3
            && input <= IN * (1 + boost) && output <= OUT * (1 + boost)
            && a >= input && a <= 524288L * input && b >= output && b <= 524288L * output
            && cost >= 0 && cost <= 128 && (boost != 0 ? cost > 0 : cost == 0);
    }

    static int required(int total, int base) {
        return total <= base ? 0 : (total - 1) / base;
    }

    static double price(TileGrandMachine m, long tick, int level) {
        return level <= 0 ? 0 : Math.max(0d, m.drain(level) - spent(m.own, tick));
    }
    static int affordable(TileGrandMachine m, long tick) {
        int level = m.overclock;
        if (level < 1 || level > 3 || !Double.isFinite(m.charge) || m.charge < 0) return 0;
        while (level > 0) {
            double full = m.drain(level);
            if (full > 0 && full <= 128 && m.charge >= price(m, tick, level)) return level;
            level--;
        }
        return 0;
    }
    static void commit(NBTTagCompound t, long tick, int in, int out, long added, long sent, int level, double paid) {
        if (!current(t, tick)) {
            t.setLong(T, tick);
            t.setInteger(I, 0);
            t.setInteger(O, 0);
            t.setInteger(BOOST, 0);
            t.setDouble(PAID, 0);
            t.setLong(ADDED, 0);
            t.setLong(SENT, 0);
        }
        t.setInteger(I, t.getInteger(I) + in);
        t.setInteger(O, t.getInteger(O) + out);
        t.setInteger(BOOST, Math.max(t.getInteger(BOOST), level));
        t.setDouble(PAID, t.getDouble(PAID) + paid);
        t.setLong(ADDED, t.getLong(ADDED) + added);
        t.setLong(SENT, t.getLong(SENT) + sent);
    }
}
