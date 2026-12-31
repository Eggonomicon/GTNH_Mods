package com.valier.tweaks.machine;

import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

/** An inexhaustible 2 by 2 spring under the last two floor rows. No block or chunk is ever changed by the intake. */
final class SteamWaterPump {

    static final int DRY = 6;
    static final int PERIOD = 10;
    /** Water a tick for each block of its length after the first (25 before 2.25.0), and what its tank holds. */
    static final int RATE = 250, CAP = 32_768_000;
    private static final FluidStack WATER = new FluidStack(FluidRegistry.WATER, 1);

    private SteamWaterPump() {}

    private static boolean source(World w, int x, int y, int z) {
        if (!w.blockExists(x, y, z) || w.getBlockMetadata(x, y, z) != 0) return false;
        net.minecraft.block.Block b = w.getBlock(x, y, z);
        return b == Blocks.water || b == Blocks.flowing_water; // a source is "flowing" for a moment when a block beside it changes
    }

    static boolean spring(TileSteamMachine b) {
        if (b.length < 3 || b.yCoord < 2 || b.getWorldObj() == null) return false;
        ForgeDirection f = ForgeDirection.getOrientation(b.facing);
        int dx = f.offsetX, dz = f.offsetZ;
        if (dx == 0 && dz == 0) return false;
        int x = b.xCoord - dx * (b.length - 1), z = b.zCoord - dz * (b.length - 1), y = b.yCoord - 2;
        World w = b.getWorldObj();
        if (!source(w, x, y, z) || !source(w, x + dx, y, z + dz)) return false;
        for (int sign = -1; sign <= 1; sign += 2) {
            int a = x + sign * dz, c = z - sign * dx;
            if (source(w, a, y, c) && source(w, a + dx, y, c + dz)) return true;
        }
        return false;
    }

    private static void pause(TileSteamMachine b, int status) {
        b.pumpMagic = false;
        b.status = status;
        b.used = 0;
        b.level = 0;
    }

    static void work(TileSteamMachine b) {
        if (b.clock % 5 == 0) b.giveOut();
        if (!b.allowed()) {
            pause(b, TileRecipeMachine.STOPPED);
            return;
        }
        if (b.clock % PERIOD != 0) return;

        // One pulse commits both resources and the water on the same server tick.
        int level = b.overclock;
        double cost = level == 0 ? 0 : b.drain(level) * PERIOD;
        boolean magic = level > 0 && b.charge >= cost;
        if (!magic) level = 0;
        int sections = b.length - 1;
        int water = RATE * PERIOD * sections * TileRecipeMachine.MULT[level];
        double factor = magic ? 1 - b.saving : 1;
        int steam = (int) Math.ceil(4 * PERIOD * sections * factor);
        if (b.add(b.fluidOut, WATER, water, false) != water) {
            pause(b, TileRecipeMachine.FULL);
            return;
        }
        if (b.steam < steam) {
            pause(b, TileSteamMachine.NO_STEAM);
            return;
        }
        if (!spring(b)) {
            pause(b, DRY);
            return;
        }

        b.add(b.fluidOut, WATER, water, true);
        b.steam -= steam;
        if (magic) b.charge -= cost;
        b.pumpMagic = magic;
        b.status = TileRecipeMachine.RUNNING;
        b.level = level;
        b.used = (double) steam / PERIOD;
        b.finished++;
        b.markDirty();
    }
}
