package com.valier.tweaks.machine;

import net.minecraft.nbt.NBTTagCompound;

/** One debit per whole mB. Retain sub-EU remainders and the unused portion of dense fuels across saves. */
final class PowerLedger {
    long milli;
    int steam, wear, pollution, signal, sampleIn, exhaust, lastState, lastLevel;
    long sent, rotorLimit;

    // Transient reservation for a single fuel transaction, never persisted.
    int take, water;
    private long balance;
    private int nextSteam;

    long reserve(long target, int available, long yield, boolean wet, int waterRoom) {
        take = water = 0;
        balance = milli;
        nextSteam = steam;
        if (target <= 0 || target > Long.MAX_VALUE / 1000) return 0;
        long need = target * 1000 - milli;
        if (need > 0 && available > 0 && yield > 0) {
            long units = Math.min(available, 1 + (need - 1) / yield);
            if (wet) units = Math.min(units, TileArcaneBoiler.STEAM_PER_WATER - 1L - steam + Math.max(0, waterRoom) * (long) TileArcaneBoiler.STEAM_PER_WATER);
            take = (int) units;
            if (wet) {
                water = (int) ((steam + units) / TileArcaneBoiler.STEAM_PER_WATER);
                nextSteam = (int) ((steam + units) % TileArcaneBoiler.STEAM_PER_WATER);
            }
            balance += units * yield;
        }
        long give = Math.min(target, balance / 1000);
        balance -= give * 1000;
        return give;
    }

    void commit() {
        milli = balance;
        steam = nextSteam;
    }

    void read(NBTTagCompound t) {
        milli = Math.max(0L, Math.min(4L * 2147483647000L, t.getLong("FuelMilli")));
        steam = Math.floorMod(t.getInteger("Condensing"), TileArcaneBoiler.STEAM_PER_WATER);
        wear = Math.floorMod(t.getInteger("RotorWork"), 20);
        exhaust = Math.floorMod(t.getInteger("Exhaust"), 20);
        sampleIn = 0;
    }

    NBTTagCompound write() {
        NBTTagCompound t = new NBTTagCompound();
        t.setLong("FuelMilli", milli);
        t.setInteger("Condensing", steam);
        t.setInteger("RotorWork", wear);
        t.setInteger("Exhaust", exhaust);
        return t;
    }
}
