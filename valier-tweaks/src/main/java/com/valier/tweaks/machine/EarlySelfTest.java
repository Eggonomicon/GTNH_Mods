package com.valier.tweaks.machine;

import java.util.Arrays;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidBlock;
import net.minecraftforge.fluids.IFluidContainerItem;

import com.valier.tweaks.SelfTest;
import com.valier.tweaks.pipe.TeamScope;
import com.valier.tweaks.storage.BlockTankBarrel;
import com.valier.tweaks.storage.ChannelRig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;

/** Part of {@code selftest progression}: the Siphon, the Rock Breaker, the Sifter and the Ore Washer in a real world, beyond {@link SoloWorkSelfTest}. */
final class EarlySelfTest {

    private static final UUID OWNER = UUID.nameUUIDFromBytes("vtweaks-progression".getBytes());
    private static final String CH = "selftest-early-";
    private static final SoloKind[] NEW = { SoloKind.SIPHON, SoloKind.ROCK_BREAKER, SoloKind.SIFTER, SoloKind.ORE_WASHER };
    private final WorldServer w;
    private final int x, y, z;

    private EarlySelfTest(WorldServer w, int x, int y, int z) {
        this.w = w;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    static void run(WorldServer w, int x, int y, int z) {
        EarlySelfTest t = new EarlySelfTest(w, x + 8, y, z + 8);
        for (Runnable r : new Runnable[] { t::reach, t::refused, t::strokes, t::fluids, t::rocks, t::flask, t::boosts, t::cost }) {
            t.clear();
            try {
                r.run();
            } catch (Throwable e) {
                com.valier.tweaks.ValierTweaks.LOG.error("[ValierTweaks SelfTest] early", e);
                check(false, "early machines ran without an exception (" + e + ")");
            }
        }
        t.clear();
        ChannelRig.clear(CH);
    }

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    private void clear() {
        for (int a = -4; a <= 4; a++) for (int c = -4; c <= 4; c++) for (int h = y - 24; h <= y + 3; h++) if (!w.isAirBlock(x + a, h, z + c)) w.setBlock(x + a, h, z + c, Blocks.air, 0, 2);
    }

    private TileSoloMachine at(SoloKind k, int tier) {
        MachineShots.solo(w, x, y, z, k, 2);
        TileSoloMachine b = (TileSoloMachine) w.getTileEntity(x, y, z);
        b.owner = OWNER;
        SoloSelfTest.fresh(b);
        SoloSelfTest.tier(b, tier);
        return b;
    }

    private static ItemStack pipes(int n) {
        return GTModHandler.getIC2Item("miningPipe", n);
    }

    private void put(int down, Block b, int meta) {
        w.setBlock(x, y - down, z, b, meta, 2);
    }

    private boolean is(int down, Block b) {
        return w.getBlock(x, y - down, z) == b;
    }

    private static int water(TileSoloMachine b) {
        int n = 0;
        for (FluidStack f : b.fluidOut) if (f != null && f.getFluid() == FluidRegistry.WATER) n += f.amount;
        return n;
    }

    // ---- the Siphon -----------------------------------------------------------------------------------------------------------

    private void reach() {
        TileSoloMachine b = at(SoloKind.SIPHON, 1);
        String s = "";
        for (int d = 1; d <= 18; d++) for (int n : new int[] { 0, d - 2, d - 1, 64 }) {
            if (n < 0) continue;
            SoloSelfTest.fresh(b);
            for (int i = 1; i <= 18; i++) put(i, Blocks.air, 0);
            put(d, Blocks.water, 0);
            if (n > 0) b.slots[0] = pipes(n);
            SoloSelfTest.run(b, 3);
            boolean want = d <= Math.min(16, n + 1);
            if (b.job != null != want || n > 0 && (b.slots[0] == null || b.slots[0].stackSize != n)) s += d + " deep with " + n + " pipes; ";
        }
        check(s.isEmpty(), "Siphon: one block, one more for each mining pipe, 16 at most; the pipes stay (" + s + ")");
        SoloSelfTest.fresh(b);
        for (int i = 1; i <= 18; i++) put(i, Blocks.air, 0);
        b.slots[0] = pipes(10);
        put(6, Blocks.water, 0);
        put(3, Blocks.flowing_water, 3);
        SoloSelfTest.run(b, 1);
        boolean flows = b.job != null;
        b.job = null;
        put(3, Blocks.stone, 0);
        b.changed = true;
        SoloSelfTest.run(b, 110);
        boolean floor = b.job == null;
        put(3, Blocks.chest, 0);
        b.changed = true;
        SoloSelfTest.run(b, 110);
        check(flows && floor && b.job == null && is(6, Blocks.water) && is(3, Blocks.chest), "it reaches through flowing water; a floor or a chest stops it, and it digs neither (" + flows + floor + ")");
    }

    /** Says no to any break of one block, as a claim does. */
    public static final class Claim {

        int x, y, z, asked;

        @SubscribeEvent
        public void onBreak(BlockEvent.BreakEvent e) {
            if (e.x == x && e.y == y && e.z == z) {
                asked++;
                e.setCanceled(true);
            }
        }
    }

    private void refused() {
        TileSoloMachine b = at(SoloKind.SIPHON, 1);
        put(1, Blocks.water, 0);
        Claim c = new Claim();
        c.x = x;
        c.y = y - 1;
        c.z = z;
        MinecraftForge.EVENT_BUS.register(c);
        try {
            SoloSelfTest.run(b, 220);
            boolean never = b.job == null && b.finished == 0 && water(b) == 0 && c.asked > 0 && is(1, Blocks.water);
            int asked = c.asked;
            MinecraftForge.EVENT_BUS.unregister(c);
            b.changed = true;
            SoloSelfTest.run(b, 5);
            boolean on = b.job != null;
            MinecraftForge.EVENT_BUS.register(c);
            SoloSelfTest.run(b, 100);
            check(never && on && b.finished == 0 && water(b) == 0 && is(1, Blocks.water), "Siphon: where protection says no it doesn't start, and a claim made in the middle of a stroke ends it with nothing drawn (" + never + on + ", asked " + asked + " times in 11 seconds)");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(c);
        }
    }

    private void strokes() {
        TileSoloMachine b = at(SoloKind.SIPHON, 1);
        // a restart in the middle
        put(1, Blocks.water, 0);
        SoloSelfTest.run(b, 10);
        NBTTagCompound t = new NBTTagCompound();
        b.writeToNBT(t);
        boolean working = b.job != null;
        SoloSelfTest.fresh(b);
        b.readFromNBT(t);
        SoloSelfTest.run(b, 200);
        check(working && b.finished == 1 && water(b) == 1000 && is(1, Blocks.air), "Siphon: a stroke saved and loaded half way gives its one bucket (" + b.finished + ", " + water(b) + ")");
        // the pipes go
        SoloSelfTest.fresh(b);
        b.slots[0] = pipes(5);
        put(5, Blocks.water, 0);
        SoloSelfTest.run(b, 10);
        working = b.job != null;
        b.slots[0] = null;
        SoloSelfTest.run(b, 200);
        boolean kept = b.finished == 0 && water(b) == 0 && is(5, Blocks.water);
        // another fluid in its place
        SoloSelfTest.fresh(b);
        put(5, Blocks.air, 0);
        put(1, Blocks.water, 0);
        SoloSelfTest.run(b, 10);
        put(1, Blocks.lava, 0);
        SoloSelfTest.run(b, 12);
        long first = b.finished;
        boolean none = b.fluidOut[0] == null;
        SoloSelfTest.run(b, 100);
        check(working && kept && first == 0 && none && b.finished == 1 && b.fluidOut[0] != null && b.fluidOut[0].getFluid() == FluidRegistry.LAVA && b.fluidOut[0].amount == 1000,
            "with its pipes taken, or lava where the water was, the stroke gives nothing and the block stays; the next one draws the lava");
        // out by tag, and by magic alone
        SoloSelfTest.fresh(b);
        put(1, Blocks.air, 0);
        ChannelRig.fluid(w, x + 3, y, z + 3, OWNER, CH + "out", new FluidStack(FluidRegistry.WATER, 7));
        b.setTag(TileRecipeMachine.TAG_FLUID_OUT, CH + "out");
        b.charge = 5000;
        for (int n = 0; n < 4; n++) {
            put(1, Blocks.water, 0);
            b.changed = true;
            for (int i = 0; i < 120 && b.finished <= n; i++) {
                b.eu = 0;
                b.updateEntity();
            }
        }
        for (int i = 0; i < 20; i++) b.updateEntity();
        long got = ChannelRig.tank(BlockTankBarrel.FLUID, String.valueOf(TeamScope.of(OWNER)), CH + "out");
        check(b.finished == 4 && got == 4007 && water(b) == 0 && b.charge < 5000, "four strokes on magic alone go to a tagged barrel (" + b.finished + ", " + got + " mB)");
    }

    /** Every fluid of the pack that has a block of its own. */
    private void fluids() {
        TileSoloMachine b = at(SoloKind.SIPHON, 1);
        String s = "";
        int n = 0, right = 0;
        for (Fluid f : FluidRegistry.getRegisteredFluids()
            .values()) {
            Block block = f.getBlock();
            if (!(block instanceof IFluidBlock)) continue;
            SoloSelfTest.fresh(b);
            put(1, Blocks.air, 0);
            put(2, Blocks.stone, 0);
            put(1, block, block instanceof net.minecraftforge.fluids.BlockFluidFinite ? 7 : 0);
            if (!is(1, block)) continue;
            FluidStack in = SourceSiphon.peek(w, x, y - 1, z);
            boolean can = ((IFluidBlock) block).canDrain(w, x, y - 1, z) && in != null && in.amount > 0 && in.amount <= 1000 && w.getTileEntity(x, y - 1, z) == null;
            b.changed = true;
            for (int i = 0; i < 90 && b.finished == 0; i++) SoloSelfTest.run(b, 1);
            n++;
            boolean ok = can ? b.finished == 1 && b.fluidOut[0] != null && b.fluidOut[0].isFluidEqual(in) && b.fluidOut[0].amount == in.amount && !is(1, block) : b.finished == 0 && b.fluidOut[0] == null;
            if (ok) right++;
            else s += f.getName() + " (" + block.getClass()
                .getSimpleName() + ", " + (in == null ? 0 : in.amount) + ": " + b.finished + ", there " + is(1, block) + ", status " + b.status + ", job " + (b.job != null) + ", may "
                + w.canMineBlock(net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(w), x, y - 1, z) + com.valier.tweaks.LootSpawners.mayChange(net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(w), w, x, y - 1, z)
                + ", held " + (b.fluidOut[0] == null ? "none" : b.fluidOut[0].amount + " " + b.fluidOut[0].getFluid()
                    .getName()) + "); ";
        }
        check(n > 20 && right == n, "Siphon: " + right + " of the pack's " + n + " fluids with a block of their own are drawn whole, or left alone where the block says so (" + (s.length() > 1500 ? s.substring(0, 1500) : s) + ")");
    }

    // ---- the Rock Breaker ---------------------------------------------------------------------------------------------------

    private static int out(TileSoloMachine b, ItemStack s) {
        int n = 0;
        for (int i = TileSoloMachine.IN; i < TileSoloMachine.IN + TileSoloMachine.OUT; i++) if (b.slots[i] != null) n += TileMachine.same(b.slots[i], s) ? b.slots[i].stackSize : -1000;
        return n;
    }

    private void rocks() {
        TileSoloMachine b = at(SoloKind.ROCK_BREAKER, 2);
        w.setBlock(x - 1, y, z, Blocks.water, 0, 2);
        w.setBlock(x, y + 1, z, Blocks.lava, 0, 2);
        SoloSelfTest.run(b, 200);
        boolean stone = b.finished > 0 && out(b, new ItemStack(Blocks.stone)) == b.finished;
        w.setBlock(x, y + 1, z, Blocks.air, 0, 2);
        w.setBlock(x + 1, y, z, Blocks.lava, 0, 2);
        ItemStack red = GTOreDictUnificator.get(OrePrefixes.dust, Materials.Redstone, 5), glow = GTOreDictUnificator.get(OrePrefixes.dust, Materials.Glowstone, 5);
        String s = "";
        for (int c = 0; c <= 6; c++) for (int i = 0; i < 3; i++) {
            SoloSelfTest.fresh(b);
            b.circuit = c;
            if (i > 0) b.slots[0] = (i == 1 ? red : glow).copy();
            SoloSelfTest.run(b, 700);
            ItemStack want = c == 0 ? new ItemStack(Blocks.cobblestone) : c == 1 && i == 1 ? new ItemStack(Blocks.obsidian) : c == 6 && i == 2 ? new ItemStack(Blocks.netherrack) : null;
            int left = b.slots[0] == null ? 0 : b.slots[0].stackSize;
            boolean ok = want == null ? b.finished == 0 && left == (i == 0 ? 0 : 5) : out(b, want) == b.finished && (c == 0 ? b.finished > 20 && left == (i == 0 ? 0 : 5) : b.finished == 5 && left == 0);
            if (!ok) s += "circuit " + c + " with " + (i == 0 ? "nothing" : i == 1 ? "redstone" : "glowstone") + ": " + b.finished + ", " + left + " left; ";
        }
        check(stone && s.isEmpty(), "Rock Breaker: stone under lava, cobblestone beside it, one redstone each for obsidian at circuit 1, one glowstone each for netherrack at 6, nothing else (" + stone + " " + s + ")");
        // the pack's two catalysts
        ItemStack ice = GTModHandler.getModItem("etfuturum", "blue_ice", 1, 0), magma = GTModHandler.getModItem("etfuturum", "magma", 1, 0), deep = GTModHandler.getModItem("etfuturum", "cobbled_deepslate", 1, 0),
            basalt = GTOreDictUnificator.get(OrePrefixes.stone, Materials.Basalt, 1);
        if (ice == null || magma == null || deep == null || basalt == null) check(false, "Et Futurum's blue ice, magma and deepslate are in the pack (" + ice + ", " + magma + ", " + deep + ", " + basalt + ")");
        else {
            w.setBlock(x - 1, y, z, Blocks.air, 0, 2);
            s = "";
            for (int i = 0; i < 2; i++) for (int soul = 0; soul < 2; soul++) {
                put(1, soul > 0 ? Blocks.soul_sand : Blocks.stone, 0);
                SoloSelfTest.fresh(b);
                b.circuit = 1;
                b.slots[0] = (i == 0 ? ice : magma).copy();
                SoloSelfTest.run(b, 200);
                boolean ok = b.slots[0] != null && b.slots[0].stackSize == 1 && (soul == 0 ? b.finished == 0 : b.finished > 5 && out(b, i == 0 ? basalt : deep) == b.finished);
                if (!ok) s += (i == 0 ? "blue ice" : "magma") + (soul > 0 ? " over soul sand: " : ": ") + b.finished + "; ";
            }
            check(s.isEmpty(), "with lava beside and soul sand below, blue ice makes basalt and magma cobbled deepslate, and stay (" + s + ")");
        }
        w.setBlock(x - 1, y, z, Blocks.water, 0, 2);
        SoloSelfTest.fresh(b);
        for (int i = 0; i < TileSoloMachine.OUT; i++) b.slots[TileSoloMachine.IN + i] = new ItemStack(Items.stick, 64);
        SoloSelfTest.run(b, 110);
        boolean waits = b.job == null && b.why == TileRecipeMachine.FULL;
        boolean closed = !b.valid(0, new ItemStack(Blocks.sand)) && !b.valid(0, new ItemStack(Items.iron_ingot)) && b.valid(0, red);
        boolean there = w.getBlock(x - 1, y, z) == Blocks.water && w.getBlock(x + 1, y, z) == Blocks.lava;
        w.setBlock(x + 1, y, z, Blocks.air, 0, 2);
        SoloSelfTest.fresh(b);
        SoloSelfTest.run(b, 110);
        check(waits && closed && there && b.finished == 0, "full it waits, other items stay out, the water and lava stay, and without the lava it stands still (" + waits + closed + there + b.finished + ")");
    }

    // ---- the Canner ---------------------------------------------------------------------------------------------------------

    /** A fluid with a tag of its own, into a flask and out again. */
    private void flask() {
        ItemStack flask = ItemList.VOLUMETRIC_FLASK.hasBeenSet() ? ItemList.VOLUMETRIC_FLASK.get(1) : null;
        if (flask == null || !(flask.getItem() instanceof IFluidContainerItem)) {
            SelfTest.log("SKIPPED a tagged fluid through the Canner: no volumetric flask");
            return;
        }
        FluidStack f = new FluidStack(FluidRegistry.WATER, 1000);
        f.tag = new NBTTagCompound();
        f.tag.setString("ValierTest", "kept");
        TileSoloMachine b = at(SoloKind.CANNER, 1);
        b.slots[0] = flask.copy();
        b.pour(f.copy(), true);
        for (int i = 0; i < 600 && b.finished == 0; i++) SoloSelfTest.run(b, 1);
        ItemStack full = b.slots[TileSoloMachine.IN];
        FluidStack in = full == null ? null : ((IFluidContainerItem) full.getItem()).getFluid(full);
        int left = b.fluidIn[0] == null ? 0 : b.fluidIn[0].amount;
        SelfTest.log("Canner, a flask of tagged water: " + b.finished + " done, " + (in == null ? "none" : in.amount + " mB, tag " + in.tag) + ", " + left + " mB left");
        if (in == null) {
            check(b.finished == 0 && left == 1000 && b.slots[0] != null, "Canner: a flask it can't fill stays with its water");
            return;
        }
        boolean one = in.amount + left == 1000;
        SoloSelfTest.fresh(b);
        b.slots[0] = full.copy();
        for (int i = 0; i < 600 && b.finished == 0; i++) SoloSelfTest.run(b, 1);
        FluidStack out = b.fluidOut[0];
        check(one && out != null && out.amount == in.amount && out.isFluidEqual(in), "Canner: a flask of tagged water filled and emptied gives the same fluid, tag and amount back (" + (out == null ? "none" : out.amount + ", " + out.tag) + ")");
    }

    // ---- all four -----------------------------------------------------------------------------------------------------------

    /** Work for one of them that lasts. */
    private void feed(TileSoloMachine b, SoloKind k) {
        Arrays.fill(b.fluidOut, null);
        for (int i = TileSoloMachine.IN; i < TileSoloMachine.IN + TileSoloMachine.OUT; i++) b.slots[i] = null;
        if (k == SoloKind.SIPHON) {
            if (is(1, Blocks.air)) put(1, Blocks.water, 0);
        } else if (k == SoloKind.SIFTER) b.slots[0] = GTOreDictUnificator.get(OrePrefixes.crushedPurified, Materials.Diamond, 64);
        else if (k == SoloKind.ORE_WASHER) {
            b.slots[0] = GTOreDictUnificator.get(OrePrefixes.crushed, Materials.Iron, 64);
            b.circuit = 1;
            b.fluidIn[0] = new FluidStack(FluidRegistry.WATER, 16_000);
        }
        b.changed = true;
    }

    private void boosts() {
        String s = "", said = "";
        for (SoloKind k : NEW) {
            clear();
            TileSoloMachine b = at(k, 3);
            if (k == SoloKind.ROCK_BREAKER) {
                w.setBlock(x - 1, y, z, Blocks.water, 0, 2);
                w.setBlock(x + 1, y, z, Blocks.lava, 0, 2);
            }
            double plain = 0, eu = 0;
            for (int o = 0; o < 4; o++) {
                SoloSelfTest.fresh(b);
                SoloSelfTest.tier(b, 3);
                b.overclock = o;
                b.charge = o == 0 ? 0 : 15_000;
                feed(b, k);
                double used = 0;
                int n = 0;
                while (n < 5000 && b.finished == 0) {
                    b.eu = b.euCap();
                    b.updateEntity();
                    used += b.euCap() - b.eu;
                    n++;
                }
                if (o == 0) {
                    plain = n;
                    eu = used;
                }
                double paid = o == 0 ? 0 : 15_000 - b.charge, want = b.drain(o) * n;
                said += k.title + String.format(" x%d: %d ticks, %,.0f EU, %.1f charge; ", o == 0 ? 1 : TileRecipeMachine.MULT[o], n, used, paid);
                if (b.finished == 0 || o > 0 && (Math.abs(n - plain / TileRecipeMachine.MULT[o]) > 2 || used > eu * 1.05 || Math.abs(paid - want) > want * .1 + 5)) s += k + " x" + (o + 1) + "; ";
            }
        }
        SelfTest.log("at HV, one job: " + said);
        check(s.isEmpty(), "Siphon, Rock Breaker, Sifter and Ore Washer: x2, x3 and x4 with magic at the same EU a tick (" + s + ")");
    }

    private void cost() {
        for (SoloKind k : NEW) {
            clear();
            TileSoloMachine b = at(k, 1);
            double[] us = new double[2];
            for (int busy = 0; busy < 2; busy++) {
                if (busy > 0 && k == SoloKind.ROCK_BREAKER) {
                    w.setBlock(x - 1, y, z, Blocks.water, 0, 2);
                    w.setBlock(x + 1, y, z, Blocks.lava, 0, 2);
                }
                double[] t = new double[7];
                for (int r = -2; r < 7; r++) {
                    long t0 = System.nanoTime();
                    for (int i = 0; i < 10_000; i++) {
                        b.eu = b.euCap();
                        if (busy > 0 && b.job == null) feed(b, k);
                        b.updateEntity();
                    }
                    if (r >= 0) t[r] = (System.nanoTime() - t0) / 1.0e7;
                }
                Arrays.sort(t);
                us[busy] = t[3];
            }
            SelfTest.log(String.format("COST %s: %.2f microseconds a tick idle, %.2f at work", k.title, us[0], us[1]));
            check(us[0] < 20 && us[1] < 20 && b.finished > 0, k.title + ": under 20 microseconds a tick, " + b.finished + " done");
        }
    }
}
