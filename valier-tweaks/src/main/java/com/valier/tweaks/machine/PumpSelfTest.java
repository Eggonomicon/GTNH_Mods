package com.valier.tweaks.machine;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.storage.ChannelRig;
import com.valier.tweaks.pipe.TeamScope;

/** 2.23.0: the Arcane Water Pump, with and without GregTech ({@code selftest progression}, {@code standalone}). */
final class PumpSelfTest {

    private static final UUID OWNER = UUID.nameUUIDFromBytes("vtweaks-pump".getBytes());
    private static final String CH = "selftest-pump-";
    private static final int PUMP = SteamKind.WATER_PUMP.ordinal();
    private final WorldServer w;
    private final int x, y, z;

    /** x, z: the first block of a chunk, with four free chunks from there. */
    private PumpSelfTest(WorldServer w, int x, int y, int z) {
        this.w = w;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    static void run(WorldServer w, int x, int y, int z) {
        PumpSelfTest t = new PumpSelfTest(w, x, y, z);
        t.clear();
        ChannelRig.clear(CH);
        t.placements();
        t.stops();
        t.speeds();
        t.saved();
        t.ways();
        t.loop();
        t.edge();
        t.cost();
        t.clear();
        ChannelRig.clear(CH);
    }

    /** One left at work for a restart; what it held, and what it does after. */
    static void leave(WorldServer w, int x, int y, int z) {
        PumpSelfTest t = new PumpSelfTest(w, x, y, z);
        t.clear();
        TileSteamMachine b = t.wet(5);
        b.overclock = 1;
        b.setTag(TileRecipeMachine.TAG_FLUID_OUT, CH + "later");
        step(b, 30);
        b.redstone = 1;
        step(b, 20);
        check(b.steam == 100_000 - 3 * 400 && water(b) == 3 * 2000, "one is left for the restart (" + b.steam + ", " + water(b) + ")");
    }

    static void found(WorldServer w, int x, int y, int z) {
        PumpSelfTest t = new PumpSelfTest(w, x, y, z);
        net.minecraft.tileentity.TileEntity te = w.getTileEntity(x + 16, y + 1, z + 16);
        boolean there = te instanceof TileSteamMachine && ((TileSteamMachine) te).kind() == SteamKind.WATER_PUMP;
        if (there) {
            TileSteamMachine b = (TileSteamMachine) te;
            boolean same = b.length == 5 && b.steam == 98_800 && water(b) == 6000 && b.overclock == 1 && b.redstone == 1 && b.tags[TileRecipeMachine.TAG_FLUID_OUT].equals(CH + "later");
            step(b, 10 - b.clock % 10);
            step(b, 30);
            same &= b.steam == 98_800;
            b.redstone = 0;
            step(b, 30);
            check(same && b.steam == 98_800 - 1200 && water(b) == 12_000, "after the restart it is as it was left, and pumps on (" + same + " " + b.steam + ", " + water(b) + ")");
        } else check(false, "it is there after the restart (" + te + ")");
        t.clear();
    }

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, "pump: " + what);
    }

    private void clear() {
        for (int a = -2; a < 34; a++) for (int c = -2; c < 34; c++) for (int h = y - 3; h < y + 7; h++) if (!w.isAirBlock(x + a, h, z + c)) w.setBlock(x + a, h, z + c, Blocks.air, 0, 2);
    }

    private static void step(TileMachine b, int n) {
        for (int i = 0; i < n; i++) b.updateEntity();
    }

    private void parts(TileMachine b, int l) {
        Shape s = b.shape();
        for (int h = s.bottom(); h <= s.top(); h++) for (int d = 0; d < l; d++) for (int a = s.low(); a <= s.high(); a++) {
            int k = s.part(a, h, d, l);
            if (k < 0) continue;
            int[] o = Shape.offset(b.facing, a, h, d);
            w.setBlock(b.xCoord + o[0], b.yCoord + o[1], b.zCoord + o[2], ModBlocks.machinePart, k, 3);
        }
    }

    private TileSteamMachine pump(int px, int pz, int facing, int l) {
        w.setBlock(px, y + 1, pz, ModBlocks.steamMachine, PUMP, 3);
        TileSteamMachine b = (TileSteamMachine) w.getTileEntity(px, y + 1, pz);
        b.facing = facing;
        b.owner = OWNER;
        parts(b, l);
        step(b, 20 - b.clock % 10);
        return b;
    }

    /** The pool: under the last two rows, the middle column and the one to a side; n of its four blocks. */
    private int[][] pool(TileSteamMachine b, int side) {
        int[][] p = new int[4][];
        for (int i = 0; i < 4; i++) {
            int[] o = Shape.offset(b.facing, i % 2 * side, -1, b.length - 1 - i / 2);
            p[i] = new int[] { b.xCoord + o[0], b.yCoord + o[1], b.zCoord + o[2] };
        }
        return p;
    }

    private void fill(int[][] pool, Block with) {
        for (int[] p : pool) w.setBlock(p[0], p[1], p[2], with, 0, 2);
    }

    private static int water(TileSteamMachine b) {
        int n = 0;
        for (FluidStack f : b.fluidOut) if (f != null && f.getFluid() == FluidRegistry.WATER) n += f.amount;
        return n;
    }

    private static void empty(TileSteamMachine b, int steam) {
        java.util.Arrays.fill(b.fluidOut, null);
        b.steam = steam;
        b.charge = b.saving = 0;
        b.overclock = b.redstone = 0;
    }

    private void placements() {
        String bad = "";
        int n = 0;
        for (int f = 2; f <= 5; f++) for (int l = 3; l <= 7; l++) for (int side = -1; side <= 1; side += 2) {
            TileSteamMachine b = pump(x + 16, z + 16, f, l);
            empty(b, 10_000);
            String at = "facing " + f + " length " + l + " side " + side;
            if (b.length != l) {
                bad += at + " isn't whole; ";
                clear();
                continue;
            }
            step(b, 10);
            if (b.steam != 10_000 || water(b) != 0 || b.status != SteamWaterPump.DRY) bad += at + " runs dry; ";
            int[][] pool = pool(b, side);
            fill(pool, Blocks.water);
            step(b, 10);
            int steam = 40 * (l - 1), out = 250 * (l - 1);
            if (b.steam != 10_000 - steam || water(b) != out || b.status != TileRecipeMachine.RUNNING) bad += at + ": " + (10_000 - b.steam) + " steam for " + water(b) + "; ";
            step(b, 90);
            if (b.steam != 10_000 - 10 * steam || water(b) != 10 * out) bad += at + ": after ten pulses " + (10_000 - b.steam) + " steam for " + water(b) + "; ";
            for (int[] p : pool) if (w.getBlock(p[0], p[1], p[2]) != Blocks.water || w.getBlockMetadata(p[0], p[1], p[2]) != 0) bad += at + " takes its spring; ";
            for (int[] p : pool) { // any one of the four
                int had = b.steam, held = water(b);
                w.setBlock(p[0], p[1], p[2], Blocks.stone, 0, 2);
                step(b, 20);
                if (b.steam != had || water(b) != held || b.status != SteamWaterPump.DRY) bad += at + " runs with three sources; ";
                w.setBlock(p[0], p[1], p[2], Blocks.water, 1, 2); // flowing, not a source
                step(b, 10);
                if (b.steam != had) bad += at + " takes flowing water for a source; ";
                w.setBlock(p[0], p[1], p[2], Blocks.water, 0, 2);
            }
            step(b, 10);
            if (b.status != TileRecipeMachine.RUNNING) bad += at + " doesn't start again; ";
            n++;
            clear();
        }
        check(n == 40 && bad.isEmpty(), n + " placements (4 facings, 3 to 7 long, both pools): 3 long takes 80 mB of steam for 500 mB of water every 10 ticks, 40 and 250 more a block; none of the four sources may be missing; the spring stays ("
            + cut(bad) + ")");
    }

    private static String cut(String s) {
        return s.length() > 500 ? s.substring(0, 500) : s;
    }

    private TileSteamMachine wet(int l) {
        TileSteamMachine b = pump(x + 16, z + 16, 2, l);
        fill(pool(b, 1), Blocks.water);
        empty(b, 100_000);
        return b;
    }

    private void stops() {
        TileSteamMachine b = wet(3);
        int cap = b.fluidCap();
        b.fluidOut[0] = new FluidStack(FluidRegistry.WATER, cap - 499);
        step(b, 50);
        check(b.steam == 100_000 && water(b) == cap - 499 && b.status == TileRecipeMachine.FULL, "no room for a whole pulse: it waits and takes no steam (" + b.steam + ")");
        b.fluidOut[0].amount = cap - 500;
        step(b, 10);
        check(b.steam == 99_920 && water(b) == cap, "exactly enough room: one pulse (" + (100_000 - b.steam) + ")");
        empty(b, 79);
        step(b, 50);
        check(b.steam == 79 && water(b) == 0 && b.status == TileSteamMachine.NO_STEAM, "79 mB of steam: nothing");
        b.steam = 80;
        step(b, 10);
        check(b.steam == 0 && water(b) == 500, "80 mB: one pulse");
        empty(b, 10_000);
        b.redstone = 1; // only with a signal
        step(b, 50);
        boolean off = b.steam == 10_000 && b.status == TileRecipeMachine.STOPPED;
        w.setBlock(b.xCoord, b.yCoord + 1, b.zCoord - 1, Blocks.air, 0, 2);
        w.setBlock(b.xCoord, b.yCoord, b.zCoord - 1, Blocks.redstone_block, 0, 3);
        step(b, 10);
        boolean on = b.steam == 9_920;
        b.redstone = 2; // only without
        step(b, 50);
        boolean off2 = b.steam == 9_920;
        w.setBlock(b.xCoord, b.yCoord, b.zCoord - 1, Blocks.air, 0, 3);
        step(b, 10);
        check(off && on && off2 && b.steam == 9_840, "redstone starts and stops it, both ways, and costs nothing while stopped (" + off + on + off2 + b.steam + ")");
        FluidStack hot = new FluidStack(FluidRegistry.LAVA, 1000), cold = new FluidStack(FluidRegistry.WATER, 1000);
        check(!b.pours(hot.getFluid()) && !b.pours(cold.getFluid()) && !b.valid(0, new ItemStack(Items.iron_ingot)) && !b.valid(0, new ItemStack(Blocks.sand)) && b.job == null,
            "it takes steam and nothing else, and runs no recipe");
        clear();
    }

    private void speeds() {
        TileSteamMachine b = wet(5);
        String s = "";
        for (int o = 0; o <= 3; o++) for (int magic = 0; magic < 2; magic++) {
            empty(b, 100_000);
            b.overclock = o;
            double cost = b.drain(o) * SteamWaterPump.PERIOD;
            b.charge = magic * cost * 3;
            step(b, 10);
            int mult = o == 0 ? 1 : magic > 0 ? TileRecipeMachine.MULT[o] : 2;
            int steam = (int) Math.ceil(160 * (o == 0 ? 1 : magic > 0 ? mult : TileSteamMachine.STOKED_STEAM));
            if (water(b) != 1000 * mult || 100_000 - b.steam != steam || Math.abs(b.charge - magic * cost * (o == 0 ? 3 : 2)) > 1e-6)
                s += "x" + (o + 1) + (magic > 0 ? " with" : " without") + " magic: " + water(b) + " mB for " + (100_000 - b.steam) + ", charge " + b.charge + "; ";
        }
        check(s.isEmpty(), "x1 to x4: with magic so many times the water for as many times the steam; without, x2 at 2.5 times (" + s + ")");
        empty(b, 100_000);
        b.overclock = 3;
        b.charge = b.drain(3) * SteamWaterPump.PERIOD * 1.5;
        double left = b.charge / 3;
        step(b, 20);
        check(water(b) == 4000 + 2000 && Math.abs(b.charge - left) < 1e-6 && !b.pumpMagic, "x4 falls back to x2 when the charge is gone, and leaves what doesn't pay a pulse (" + water(b) + ", " + b.charge + ")");
        clear();
    }

    private void saved() {
        TileSteamMachine b = wet(5);
        b.overclock = 2;
        b.charge = 777;
        b.redstone = 2;
        b.setTag(TileRecipeMachine.TAG_FLUID_OUT, "wells");
        step(b, 30);
        NBTTagCompound t = new NBTTagCompound(), u = new NBTTagCompound();
        b.writeToNBT(t);
        TileSteamMachine c = new TileSteamMachine();
        c.readFromNBT(t);
        c.writeToNBT(u);
        check(t.equals(u) && c.steam == b.steam && water(c) == water(b) && c.length == 5, "saved and loaded, it holds the same");
        int[] o = Shape.offset(b.facing, 0, 0, 2);
        int had = b.steam;
        w.setBlockToAir(b.xCoord + o[0], b.yCoord + o[1], b.zCoord + o[2]);
        step(b, 30);
        boolean stopped = b.length == 0 && b.steam == had;
        parts(b, 5);
        step(b, 30);
        check(stopped && b.length == 5 && b.steam < had, "broken it stops, and keeps its steam; mended it runs on (" + stopped + b.length + ")");
        clear();
    }

    /** By pipe: any of its blocks takes steam in and gives water; and nothing else. */
    private void ways() {
        TileSteamMachine b = wet(3);
        b.steam = 0;
        int[] o = Shape.offset(b.facing, 1, 0, 1);
        TileMachineIO p = (TileMachineIO) w.getTileEntity(b.xCoord + o[0], b.yCoord + o[1], b.zCoord + o[2]);
        FluidStack steam = new FluidStack(TileArcaneBoiler.steam(), 800);
        int in = p.fill(ForgeDirection.DOWN, steam, true);
        step(b, 10);
        FluidStack out = p.drain(ForgeDirection.DOWN, new FluidStack(FluidRegistry.WATER, 400), true), wrong = p.drain(ForgeDirection.DOWN, steam, true);
        check(in == 800 && b.steam == 720 && out != null && out.amount == 400 && water(b) == 100 && wrong == null, "steam in and water out through a floor casing; steam doesn't come back out");
        clear();
        ChannelRig.fluid(w, x + 30, y, z + 30, OWNER, CH + "steam", new FluidStack(TileArcaneBoiler.steam(), 32_000));
        ChannelRig.fluid(w, x + 31, y, z + 30, OWNER, CH + "water", null);
        b = wet(3);
        b.steam = 0;
        b.setTag(TileSteamMachine.TAG_STEAM, CH + "steam");
        b.setTag(TileRecipeMachine.TAG_FLUID_OUT, CH + "water");
        step(b, 105);
        String sc = String.valueOf(TeamScope.of(OWNER));
        long got = ChannelRig.tank(com.valier.tweaks.storage.BlockTankBarrel.FLUID, sc, CH + "water"), left = ChannelRig.tank(com.valier.tweaks.storage.BlockTankBarrel.FLUID, sc, CH + "steam");
        check(got >= 4500 && (32_000 - left - b.steam) * 500 / 80 == got + water(b), "steam by tag from a barrel, water by tag to one, nothing lost (" + got + " mB for " + (32_000 - left - b.steam) + ")");
        clear();
        ChannelRig.clear(CH);
    }

    /** A boiler on the pump's own water, and the pump on the boiler's steam, by tags. */
    private void loop() {
        ChannelRig.fluid(w, x + 30, y, z + 30, OWNER, CH + "steam", null);
        ChannelRig.fluid(w, x + 31, y, z + 30, OWNER, CH + "water", null);
        w.setBlock(x + 5, y + 1, z + 5, ModBlocks.arcaneBoiler, 0, 3);
        TileArcaneBoiler a = (TileArcaneBoiler) w.getTileEntity(x + 5, y + 1, z + 5);
        a.facing = 2;
        a.owner = OWNER;
        parts(a, 3);
        step(a, 12);
        a.water = 1000; // primed by hand
        a.slots[0] = new ItemStack(Items.coal, 64);
        a.setTag(TileArcaneBoiler.TAG_STEAM, CH + "steam");
        a.setTag(TileArcaneBoiler.TAG_WATER, CH + "water");
        TileSteamMachine b = wet(3);
        b.steam = 0;
        b.setTag(TileSteamMachine.TAG_STEAM, CH + "steam");
        b.setTag(TileRecipeMachine.TAG_FLUID_OUT, CH + "water");
        int low = 1000;
        for (int i = 0; i < 6000; i++) {
            a.updateEntity();
            b.updateEntity();
            low = Math.min(low, a.water);
        }
        String sc = String.valueOf(TeamScope.of(OWNER));
        long water = ChannelRig.tank(com.valier.tweaks.storage.BlockTankBarrel.FLUID, sc, CH + "water") + a.water + water(b);
        check(a.length == 3 && a.steam + ChannelRig.tank(com.valier.tweaks.storage.BlockTankBarrel.FLUID, sc, CH + "steam") > 0 && low > 0 && water > 20_000,
            "a boiler primed with one bucket feeds the pump and lives on its water for five minutes: " + water + " mB in hand, the boiler never below " + low);
        clear();
        ChannelRig.clear(CH);
    }

    /** Its back in a chunk that goes away. */
    private void edge() {
        TileSteamMachine b = pump(x + 8, z + 13, 2, 5); // rows 3 and 4 in the next chunk
        int[][] pool = pool(b, 1);
        fill(pool, Blocks.water);
        empty(b, 10_000);
        step(b, 10);
        boolean ran = b.steam == 9840;
        int cx = x + 8 >> 4, cz = pool[0][2] >> 4;
        if (cz == b.zCoord >> 4 || !unload(w, cx, cz)) {
            SelfTest.log("SKIPPED pump: this server kept the chunk, so an unloaded spring was not tried");
            clear();
            return;
        }
        step(b, 200);
        boolean still = !w.theChunkProviderServer.chunkExists(cx, cz), kept = b.steam == 9840 && b.length == 5;
        try {
            Thread.sleep(500); // plain Minecraft reads the old copy while the chunk is just being written
        } catch (InterruptedException e) {
            Thread.currentThread()
                .interrupt();
        }
        w.theChunkProviderServer.loadChunk(cx, cz);
        step(b, 60);
        String found = "";
        for (int[] p : pool) found += w.getBlock(p[0], p[1], p[2])
            .getUnlocalizedName() + " " + w.getBlockMetadata(p[0], p[1], p[2]) + ", ";
        check(ran && still && kept && b.length == 5 && b.steam < 9840, "its spring in a chunk that isn't loaded: it waits, takes no steam and doesn't load it; then it runs on (" + ran + still + kept + b.length + " " + b.steam + "; status " + b.status + ", " + found + ")");
        clear();
    }

    static boolean unload(WorldServer w, int cx, int cz) {
        w.theChunkProviderServer.unloadChunksIfNotNearSpawn(cx, cz);
        for (int i = 0; i < 20 && w.theChunkProviderServer.chunkExists(cx, cz); i++) w.theChunkProviderServer.unloadQueuedChunks();
        return !w.theChunkProviderServer.chunkExists(cx, cz);
    }

    private void cost() {
        TileSteamMachine b = wet(7);
        double[] us = new double[2];
        for (int busy = 0; busy < 2; busy++) {
            double[] t = new double[7];
            for (int r = -2; r < 7; r++) {
                long t0 = System.nanoTime();
                for (int i = 0; i < 10_000; i++) {
                    empty(b, busy * 10_000);
                    b.updateEntity();
                }
                if (r >= 0) t[r] = (System.nanoTime() - t0) / 1.0e7;
            }
            java.util.Arrays.sort(t);
            us[busy] = t[3];
        }
        SelfTest.log(String.format("COST Arcane Water Pump, 7 long: %.2f microseconds a tick idle, %.2f pumping", us[0], us[1]));
        check(us[0] < 20 && us[1] < 20, "both under 20 microseconds a tick");
        clear();
    }
}
