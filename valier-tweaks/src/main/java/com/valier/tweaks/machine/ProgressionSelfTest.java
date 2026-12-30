package com.valier.tweaks.machine;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.pipe.TeamScope;
import com.valier.tweaks.storage.BlockTankBarrel;
import com.valier.tweaks.storage.ChannelRig;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import gregtech.api.enums.Materials;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;

/**
 * 2.23.0, {@code selftest progression}: the Arcane Water Pump, every mode of the Arcane Skywell, and the two optional
 * sections of the Basin and the Fractionator. {@code progressionsave} leaves some at work in the world, and
 * {@code progressionload} finds them after a restart.
 */
public final class ProgressionSelfTest {

    private static final UUID OWNER = UUID.nameUUIDFromBytes("vtweaks-progression".getBytes());
    private static final String CH = "selftest-sky-";
    private static final GrandKind[] GROWS = { GrandKind.BASIN, GrandKind.FRACTIONATOR };
    private static final int X = (SelfTest.CX + 130) << 4, Z = (SelfTest.CZ + 80) << 4, Y = 150;
    private final WorldServer w = DimensionManager.getWorld(0);
    private final String step;
    private int ticks;

    private ProgressionSelfTest(String step) {
        this.step = step;
    }

    public static void start(String step) {
        ProgressionSelfTest t = new ProgressionSelfTest(step);
        t.keep();
        FMLCommonHandler.instance()
            .bus()
            .register(t);
    }

    private void keep() {
        SelfTest.keepLoaded(w, (X >> 4) - 1, (Z >> 4) - 1, (X >> 4) + 8, (Z >> 4) + 8);
    }

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        keep();
        if (++ticks < 40) return;
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        if ("progressionsave".equals(step)) part("save", this::save);
        else if ("progressionload".equals(step)) part("load", this::load);
        else if (step.startsWith("progressionlate")) part("late", () -> LateSaveTest.run(w, X, Y, Z, step));
        else if ("progressionearly".equals(step)) part("early", () -> EarlySelfTest.run(w, X, Y, Z));
        else if ("progressionkilns".equals(step)) part("kilns", () -> KilnSelfTest.run(w, X, Y, Z));
        else if ("progressionheat".equals(step)) part("heat", () -> ThermalSelfTest.run(w, X, Y, Z));
        else {
            clear();
            part("pump", () -> PumpSelfTest.run(w, X, Y, Z));
            part("early", () -> EarlySelfTest.run(w, X, Y, Z));
            part("kilns", () -> KilnSelfTest.run(w, X, Y, Z));
            part("heat", () -> ThermalSelfTest.run(w, X, Y, Z));
            for (Try t : new Try[] { this::costs, this::modes, this::gates, this::changes, this::pressure, this::outlets, this::boosts, this::fuels, this::kept }) {
                part("skywell", t);
                clear();
                ChannelRig.clear(CH);
            }
            for (Try t : new Try[] { this::sections, this::during, this::acid, this::edges, this::projector, this::time }) {
                part("sections", t);
                clear();
            }
        }
        SelfTest.summary();
    }

    private interface Try {

        void go() throws Exception;
    }

    private void part(String name, Try t) {
        try {
            t.go();
        } catch (Throwable e) {
            com.valier.tweaks.ValierTweaks.LOG.error("[ValierTweaks SelfTest] progression " + name, e);
            check(false, name + " ran without an exception (" + e + ")");
        }
    }

    private void clear() {
        for (int a = -2; a < 50; a++) for (int c = -2; c < 50; c++) for (int h = Y - 3; h < Y + 13; h++) if (!w.isAirBlock(X + a, h, Z + c)) w.setBlock(X + a, h, Z + c, Blocks.air, 0, 2);
    }

    private static String cut(String s) {
        return s.length() > 700 ? s.substring(0, 700) : s;
    }

    // ---- the Skywell --------------------------------------------------------------------------------------------------------

    /** Feed, first and second product of a mode, as Codex's handoff lists them. */
    private static FluidStack feed(int mode) {
        return mode == 2 || mode == 4 ? Materials.Air.getGas(10_000) : new FluidStack(FluidRegistry.WATER, mode == 0 ? 100 : 1000);
    }

    private static FluidStack first(int mode) {
        return mode == 0 ? gregtech.api.util.GTModHandler.getDistilledWater(100) : mode >= 3 ? Materials.LiquidOxygen.getFluid(1000) : Materials.Oxygen.getGas(1000);
    }

    private static FluidStack second(int mode) {
        return mode == 0 ? null : mode == 2 || mode == 4 ? Materials.Nitrogen.getGas(3900) : Materials.Hydrogen.getGas(2000);
    }

    private TileSoloMachine well(int dx, int tier, int mode) {
        MachineShots.solo(w, X + dx, Y, Z + 4, SoloKind.SKYWELL, 2);
        TileSoloMachine b = (TileSoloMachine) w.getTileEntity(X + dx, Y, Z + 4);
        b.owner = OWNER;
        SoloSelfTest.fresh(b);
        SoloSelfTest.tier(b, tier);
        b.mode = mode;
        return b;
    }

    private static void pour(TileSoloMachine b, int mode, int batches) {
        FluidStack f = feed(mode);
        f.amount *= batches;
        b.pour(f, true);
    }

    private static int held(FluidStack[] tanks, Fluid f) {
        int n = 0;
        for (FluidStack q : tanks) if (q != null && q.getFluid() == f) n += q.amount;
        return n;
    }

    private static int all(FluidStack[] tanks) {
        int n = 0;
        for (FluidStack q : tanks) if (q != null) n += q.amount;
        return n;
    }

    /** Just n batches of a mode's products are in its tanks, and nothing else. */
    private static boolean just(TileSoloMachine b, int mode, int n) {
        FluidStack a = first(mode), c = second(mode);
        return held(b.fluidOut, a.getFluid()) == n * a.amount && (c == null || held(b.fluidOut, c.getFluid()) == n * c.amount) && all(b.fluidOut) == n * (a.amount + (c == null ? 0 : c.amount));
    }

    /** {ticks, EU} until its job is done. */
    private static double[] finish(TileSoloMachine b, boolean powered) {
        double eu = 0;
        int n = 0;
        do {
            b.eu = powered ? b.euCap() : 0;
            double had = b.eu;
            b.updateEntity();
            eu += had - b.eu;
            n++;
        } while (b.job != null && n < 200_000);
        return new double[] { n, eu };
    }

    /** The least EU GregTech asks for so much of one fluid from another; the recipe's voltage. */
    private static double[] gregTech(RecipeMap<?> map, Fluid from, Fluid to, int n) {
        double[] best = null;
        for (GTRecipe r : map.getAllRecipes()) {
            if (!r.mEnabled || r.mFakeRecipe || r.mFluidInputs.length != 1 || r.mFluidInputs[0] == null || r.mFluidInputs[0].getFluid() != from) continue;
            for (FluidStack f : r.mFluidOutputs) if (f != null && f.getFluid() == to) {
                double eu = (double) r.mEUt * r.mDuration * n / f.amount;
                if (best == null || eu < best[0]) best = new double[] { eu, r.mEUt };
            }
        }
        return best;
    }

    /** Its EU beside the pack's own recipes: distillery, electrolyzer, centrifuge and vacuum freezer. */
    private void costs() {
        Fluid water = FluidRegistry.WATER, air = Materials.Air.getGas(1)
            .getFluid(), clean = gregtech.api.util.GTModHandler.getDistilledWater(1)
                .getFluid(), o = Materials.Oxygen.getGas(1)
                    .getFluid(), lox = Materials.LiquidOxygen.getFluid(1)
                        .getFluid();
        double[] still = gregTech(RecipeMaps.distilleryRecipes, water, clean, 1000), split = gregTech(RecipeMaps.electrolyzerRecipes, water, o, 1000), split2 = gregTech(RecipeMaps.electrolyzerRecipes, clean, o, 1000),
            spin = gregTech(RecipeMaps.centrifugeRecipes, air, o, 1000), cold = gregTech(RecipeMaps.vacuumFreezerRecipes, o, lox, 1000);
        SelfTest.log("the pack's EU for 1,000 mB: distilled water " + show(still) + ", oxygen from water " + show(split) + " or distilled water " + show(split2) + ", from air " + show(spin) + ", liquid oxygen " + show(cold));
        if (spin == null) { // the pack keeps it in another map, or beside an item
            for (RecipeMap<?> map : RecipeMap.ALL_RECIPE_MAPS.values()) for (GTRecipe r : map.getAllRecipes()) {
                if (!r.mEnabled || r.mFakeRecipe || r.mInputs.length > 1) continue;
                FluidStack in = null, out = null;
                for (FluidStack f : r.mFluidInputs) if (f != null && f.getFluid() == air) in = f;
                for (FluidStack f : r.mFluidOutputs) if (f != null && f.getFluid() == o) out = f;
                if (in == null || out == null) continue;
                double eu = (double) r.mEUt * r.mDuration * 1000 / out.amount;
                SelfTest.log("air to oxygen in " + map.unlocalizedName + ": " + in.amount + " to " + out.amount + ", " + r.mEUt + " EU/t, " + r.mDuration + " ticks");
                if (spin == null || eu < spin[0]) spin = new double[] { eu, r.mEUt };
            }
        }
        String s = "";
        boolean ok = true;
        for (int m = 0; m < 5; m++) {
            TileSoloMachine b = well(4, m >= 3 ? 3 : 1, m);
            pour(b, m, 1);
            b.eu = b.euCap();
            b.updateEntity();
            if (b.job == null) {
                ok = false;
                s += "mode " + m + " doesn't start (" + b.why + "); ";
                continue;
            }
            double base = b.job.eut * Math.ceil(b.job.total / .8 - 1e-6), power = b.job.power * b.job.total; // power includes its own 0.8
            double[] sp = split2 == null ? split : split2;
            double want = m == 0 ? still == null ? 0 : still[0] / 10 : (m == 1 || m == 3 ? (still == null || sp == null ? 0 : (sp == split2 ? still[0] : 0) + sp[0]) : spin == null ? 0 : spin[0]) + (m >= 3 ? cold == null ? 0 : cold[0] : 0);
            s += String.format("mode %d: %,.0f EU a batch, the pack's machines %,.0f; ", m, power, want);
            ok &= want > 0 && power > want * .55 && power < want * .75;
        }
        check(ok, "Skywell: a batch costs about 0.64 of what the pack's own machines ask for the same steps (" + s + ")");
    }

    private static String show(double[] a) {
        return a == null ? "none" : String.format("%,.0f at %.0f EU/t", a[0], a[1]);
    }

    private void modes() {
        for (int m = 0; m < 5; m++) {
            String s = "";
            boolean ok = true;
            for (int t : new int[] { 1, 2, 3, 5 }) {
                if (m >= 3 && t < 3) continue;
                TileSoloMachine b = well(4, t, m);
                pour(b, m, 1);
                int fed = all(b.fluidIn);
                double[] r = finish(b, true);
                ok &= fed == feed(m).amount && b.finished == 1 && all(b.fluidIn) == 0 && just(b, m, 1) && b.job == null;
                s += String.format("%s %.0f ticks %,.0f EU; ", ItemVoltageCore.NAME[t], r[0], r[1]);
                // one mB short of a batch
                SoloSelfTest.fresh(b);
                SoloSelfTest.tier(b, t);
                b.mode = m;
                FluidStack f = feed(m);
                f.amount--;
                b.pour(f, true);
                SoloSelfTest.run(b, 210);
                ok &= b.job == null && b.finished == 0 && all(b.fluidIn) == f.amount && all(b.fluidOut) == 0;
                // its most at once, and what is left stays
                SoloSelfTest.fresh(b);
                SoloSelfTest.tier(b, t);
                b.mode = m;
                int many = Math.min(b.parallel(), 60_000 / feed(m).amount);
                pour(b, m, many);
                b.updateEntity();
                int at = b.job == null ? (int) b.finished : b.job.parallel; // the smallest batch may be done within its first tick
                finish(b, true);
                for (int i = 0; i < 5 && b.job != null; i++) finish(b, true);
                ok &= at >= 1 && at <= many && b.finished == many && just(b, m, many) && all(b.fluidIn) == 0;
                s += at + " at once; ";
            }
            check(ok, "Skywell " + SoloKind.SKYWELL.modes()[m] + ": " + feed(m).amount + " " + feed(m).getLocalizedName() + " gives just " + first(m).amount + " " + first(m).getLocalizedName()
                + (second(m) == null ? "" : " and " + second(m).amount + " " + second(m).getLocalizedName()) + ", nothing for one mB less (" + s + ")");
        }
        TileSoloMachine b = well(4, 3, 2);
        pour(b, 2, 3);
        pour(b, 1, 4); // water beside the air
        for (int i = 0; i < 6; i++) finish(b, true);
        Fluid h = Materials.Hydrogen.getGas(1)
            .getFluid(), n = Materials.Nitrogen.getGas(1)
                .getFluid();
        boolean air = b.finished == 3 && held(b.fluidOut, h) == 0 && held(b.fluidOut, n) == 11_700 && held(b.fluidIn, FluidRegistry.WATER) == 4000;
        check(air, "air never makes hydrogen, and the water beside it stays (" + held(b.fluidOut, h) + " hydrogen, " + held(b.fluidOut, n) + " nitrogen)");
        check(!b.pours(FluidRegistry.LAVA) && !b.pours(Materials.Oxygen.getGas(1)
            .getFluid()) && !b.valid(0, new ItemStack(net.minecraft.init.Items.bucket)) && !b.valid(0, Materials.Empty.getCells(1)), "it takes water and air by pipe, no other fluid and no cells");
    }

    private void gates() {
        String s = "";
        for (int m = 3; m < 5; m++) for (int t = 1; t <= 2; t++) for (int o = 0; o < 4; o++) for (int powered = 0; powered < 2; powered++) {
            TileSoloMachine b = well(4, t, m);
            pour(b, m, 1);
            b.charge = 19_000;
            b.overclock = o;
            for (int i = 0; i < 250; i++) {
                b.eu = powered * b.euCap();
                b.updateEntity();
            }
            if (b.job != null || b.finished > 0 || all(b.fluidIn) != feed(m).amount || b.charge != 19_000 || b.status != TileSoloMachine.BETTER_CORE) s += "mode " + m + " at " + t + " x" + (o + 1) + " (" + b.status + "); ";
        }
        check(s.isEmpty(), "liquid oxygen needs an HV core, whatever magic or EU there is; no feed or charge is used without (" + s + ")");
        TileSoloMachine b = well(4, 3, 3);
        pour(b, 3, 1);
        b.charge = 19_000;
        b.eu = 0;
        b.updateEntity();
        double need = b.job == null ? -1 : b.job.power * Math.ceil(b.job.total) / TileSoloMachine.EU_PER_CHARGE;
        double had = 19_000;
        finish(b, false);
        check(b.finished == 1 && just(b, 3, 1) && Math.abs(had - b.charge - need) < need * .02, String.format("with one, it runs on charge alone at 32 EU a charge (%.0f charge, %.0f expected)", had - b.charge, need));
    }

    /** Another mode, a save or a restart while it works. */
    private void changes() {
        String s = "";
        for (int m = 0; m < 5; m++) for (int to = 0; to < 5; to++) {
            TileSoloMachine b = well(4, 3, m);
            pour(b, m, 1);
            SoloSelfTest.run(b, 4);
            if (b.job == null) {
                s += "mode " + m + " wasn't at work; ";
                continue;
            }
            b.setMode(to);
            NBTTagCompound t = new NBTTagCompound();
            b.writeToNBT(t);
            b.readFromNBT(t);
            finish(b, true);
            if (b.finished != 1 || !just(b, m, 1) || all(b.fluidIn) != 0 || b.mode != to) s += m + " to " + to + ": " + b.finished + ", " + all(b.fluidOut) + "; ";
        }
        check(s.isEmpty(), "set to another mode in the middle of a job, saved and loaded: the job still gives its own products, once (" + s + ")");
        TileSoloMachine b = well(4, 3, 1);
        pour(b, 1, 6);
        SoloSelfTest.run(b, 4);
        int first = b.job == null ? 0 : b.job.parallel;
        b.setMode(3);
        for (int i = 0; i < 8; i++) finish(b, true);
        int o = held(b.fluidOut, Materials.Oxygen.getGas(1)
            .getFluid()), lox = held(b.fluidOut, Materials.LiquidOxygen.getFluid(1)
                .getFluid()), h = held(b.fluidOut, Materials.Hydrogen.getGas(1)
                    .getFluid());
        // oxygen and hydrogen hold both tanks: liquid oxygen has to wait for them, and nothing goes
        boolean waits = o == first * 1000 && h == first * 2000 && lox == 0 && b.status == TileRecipeMachine.FULL && held(b.fluidIn, FluidRegistry.WATER) == (6 - first) * 1000;
        java.util.Arrays.fill(b.fluidOut, null);
        b.changed = true;
        for (int i = 0; i < 8; i++) finish(b, true);
        check(waits && just(b, 3, 6 - first), "the next batches wait for the old products to be drained, then make the new ones (" + first + " then " + (6 - first) + "; " + o + " " + h + " " + lox + ")");
    }

    /** Every outlet filled in turn; drained a little at a time: as much comes out as went in. */
    private void pressure() {
        String s = "";
        for (int m = 0; m < 5; m++) for (int side = 0; side < (m == 0 ? 1 : 2); side++) {
            TileSoloMachine b = well(4, 3, m);
            FluidStack full = side == 0 ? first(m) : second(m);
            int one = full.amount;
            full.amount = b.fluidCap() - one + 1;
            b.fluidOut[0] = full.copy();
            pour(b, m, 2);
            int fed = all(b.fluidIn);
            SoloSelfTest.run(b, 220);
            if (b.job != null || all(b.fluidIn) != fed || all(b.fluidOut) != full.amount || b.status != TileRecipeMachine.FULL) s += "mode " + m + " outlet " + side + " doesn't wait; ";
            b.drain(full, 1, true); // room for one
            b.updateEntity();
            if (b.job == null || b.job.parallel != 1) s += "mode " + m + " outlet " + side + " doesn't go on with room for one; ";
        }
        check(s.isEmpty(), "with either outlet full it waits and uses nothing; with room for one batch it makes one (" + s + ")");
        s = "";
        for (int m = 0; m < 5; m++) {
            TileSoloMachine b = well(4, 3, m);
            FluidStack a = first(m), c = second(m);
            long outA = 0, outC = 0, fed = 0;
            for (int i = 0; i < 30_000; i++) {
                if (i < 20_000 && i % 50 == 0) {
                    FluidStack f = feed(m);
                    fed += b.pour(f, true);
                }
                b.eu = b.euCap();
                b.updateEntity();
                if (i % 7 == 0 || i > 28_000) { // the first outlet well, the second hardly
                    FluidStack g = b.drain(a, i > 28_000 ? 64_000 : 997, true);
                    if (g != null) outA += g.amount;
                }
                if (c != null && (i % 100 == 0 || i > 28_000)) {
                    FluidStack g = b.drain(c, i > 28_000 ? 64_000 : 313, true);
                    if (g != null) outC += g.amount;
                }
            }
            while (b.job != null) finish(b, true);
            outA += held(b.fluidOut, a.getFluid());
            if (c != null) outC += held(b.fluidOut, c.getFluid());
            long did = b.finished, used = fed - all(b.fluidIn);
            if (used != did * feed(m).amount || outA != did * a.amount || c != null && outC != did * c.amount || did < 5) s += "mode " + m + ": " + did + " batches, " + used + " in, " + outA + " and " + outC + " out; ";
        }
        check(s.isEmpty(), "25 minutes of uneven draining in each mode: in and out agree to the mB, no batch twice (" + s + ")");
    }

    private void outlets() {
        // two barrels that already hold a little each: one of the tags fits each product
        String sc = String.valueOf(TeamScope.of(OWNER)), s = "";
        for (int m = 1; m < 5; m++) {
            FluidStack a = first(m), c = second(m);
            a.amount = c.amount = 1;
            FluidStack in = feed(m);
            in.amount = 30_000;
            ChannelRig.fluid(w, X + 10, Y, Z + 10, OWNER, CH + "one" + m, c);
            ChannelRig.fluid(w, X + 11, Y, Z + 10, OWNER, CH + "two" + m, a);
            ChannelRig.fluid(w, X + 12, Y, Z + 10, OWNER, CH + "in" + m, in);
            TileSoloMachine b = well(4, 3, m);
            b.setTag(TileRecipeMachine.TAG_FLUID_IN, CH + "in" + m);
            b.setTag(TileRecipeMachine.TAG_FLUID_OUT, CH + "one" + m + ", " + CH + "two" + m);
            int want = 30_000 / feed(m).amount;
            for (int i = 0; i < 60_000 && b.finished < want; i++) SoloSelfTest.run(b, 1);
            SoloSelfTest.run(b, 20);
            long gotC = ChannelRig.tank(BlockTankBarrel.FLUID, sc, CH + "one" + m), gotA = ChannelRig.tank(BlockTankBarrel.FLUID, sc, CH + "two" + m);
            if (b.finished != want || gotA != 1 + (long) want * first(m).amount || gotC != 1 + (long) want * second(m).amount || all(b.fluidOut) != 0) s += "mode " + m + ": " + b.finished + " of " + want + ", " + gotA + " and " + gotC + "; ";
            clear();
            ChannelRig.clear(CH);
        }
        check(s.isEmpty(), "feed by tag, and each product to the one of two tagged barrels that holds it (" + s + ")");
        s = "";
        for (int m = 1; m < 5; m++) { // filtered pipes: each asks for its own fluid
            TileSoloMachine b = well(4, 3, m);
            pour(b, m, 1);
            finish(b, true);
            net.minecraftforge.fluids.IFluidHandler h = (net.minecraftforge.fluids.IFluidHandler) w.getTileEntity(b.xCoord, b.yCoord, b.zCoord);
            FluidStack one = h.drain(ForgeDirection.EAST, second(m), true), two = h.drain(ForgeDirection.WEST, first(m), true), none = h.drain(ForgeDirection.WEST, new FluidStack(FluidRegistry.LAVA, 1000), true);
            if (one == null || one.amount != second(m).amount || two == null || two.amount != first(m).amount || none != null || all(b.fluidOut) != 0) s += "mode " + m + "; ";
        }
        check(s.isEmpty(), "and by two filtered pipes, the second product first (" + s + ")");
        // the wrong barrel only: nothing goes there
        ChannelRig.fluid(w, X + 10, Y, Z + 10, OWNER, CH + "wrong", new FluidStack(FluidRegistry.LAVA, 5));
        TileSoloMachine b = well(4, 3, 1);
        b.setTag(TileRecipeMachine.TAG_FLUID_OUT, CH + "wrong");
        pour(b, 1, 1);
        finish(b, true);
        SoloSelfTest.run(b, 20);
        check(just(b, 1, 1) && ChannelRig.tank(BlockTankBarrel.FLUID, sc, CH + "wrong") == 5, "a barrel of something else takes neither, and neither is lost");
    }

    private void boosts() {
        StringBuilder said = new StringBuilder();
        String s = "";
        for (int m : new int[] { 1, 4 }) {
            double plain = 0, eu = 0;
            for (int o = 0; o < 4; o++) for (int magic = 0; magic < 2; magic++) {
                TileSoloMachine b = well(4, 3, m);
                b.overclock = o;
                b.charge = magic * 15_000;
                pour(b, m, 1);
                double[] r = finish(b, true);
                if (o == 0 && magic == 0) {
                    plain = r[0];
                    eu = r[1];
                }
                int mult = o == 0 ? 1 : magic > 0 ? TileRecipeMachine.MULT[o] : 1;
                double cost = eu / mult, charge = 15_000 * magic - b.charge, want = o == 0 || magic == 0 ? 0 : b.drain(o) * r[0];
                said.append(String.format("mode %d x%d%s: %.0f ticks, %,.0f EU, %.1f charge; ", m, mult, magic > 0 ? " magic" : "", r[0], r[1], charge));
                if (!just(b, m, 1) || Math.abs(r[0] - plain / mult) > 2 || Math.abs(r[1] - cost) > cost * .04 + 2000 || Math.abs(charge - want) > want * .05 + 5) s += "mode " + m + " x" + (o + 1) + (magic > 0 ? " magic" : "") + "; ";
            }
        }
        SelfTest.log("Skywell at HV: " + said);
        check(s.isEmpty(), "x2, x3 and x4 with magic at the same EU a tick, x1 without; the products stay the same (" + s + ")");
        TileSoloMachine b = well(4, 3, 4);
        b.overclock = 3;
        b.charge = b.drain(3) * 5 + .5;
        pour(b, 4, 1);
        SoloSelfTest.run(b, 5);
        int at = b.level;
        SoloSelfTest.run(b, 3);
        int then = b.level;
        double left = b.charge;
        b.eu = 0;
        b.updateEntity();
        boolean waits = b.status == TileRecipeMachine.NO_POWER && b.job != null;
        finish(b, true);
        check(at == 3 && then == 0 && left < b.drain(3) && waits && just(b, 4, 1), "out of charge x4 falls to x1; out of EU too it waits, and still gives everything once (" + at + then + waits + ")");
    }

    /** Every magical fuel there is, one at a time, through its slot; and essentia. */
    private void fuels() {
        String s = "", names = "";
        int n = 0;
        for (ItemStack f : MagicFuels.LIST) {
            MagicFuels.Fuel fuel = MagicFuels.of(f);
            TileSoloMachine b = well(4, 3, 1);
            int slot = TileSoloMachine.IN + TileSoloMachine.OUT;
            if (!b.valid(slot, f)) s += f.getDisplayName() + " isn't let in; ";
            b.slots[slot] = f.copy();
            b.overclock = 1;
            pour(b, 1, 1);
            SoloSelfTest.run(b, 10); // it eats every ten ticks
            boolean ate = b.slots[slot] == null && Math.abs(b.saving - fuel.saving) < 1e-6 && b.charge > fuel.charge - 20 && b.charge <= fuel.charge;
            finish(b, true);
            if (!ate || !just(b, 1, 1)) s += f.getDisplayName() + " (" + b.charge + " of " + fuel.charge + "); ";
            names += f.getDisplayName() + " " + fuel.charge + ", ";
            n++;
        }
        for (String a : new String[] { "praecantatio", "ignis", "potentia" }) {
            TileSoloMachine b = well(4, 3, 1);
            MagicFuels.Fuel fuel = MagicFuels.ofAspect(a);
            int took = b.addEssentia(a, 10);
            if (took != 10 || Math.abs(b.charge - 10 * fuel.charge) > 1e-6 || Math.abs(b.saving - fuel.saving) > 1e-6) s += "essentia of " + a + "; ";
        }
        check(n >= 2 && s.isEmpty(), n + " magical fuels and three essentia feed it, each for its own charge and saving: " + names + "(" + cut(s) + ")");
    }

    private void kept() {
        TileSoloMachine b = well(4, 4, 3);
        b.overclock = 2;
        b.charge = 1234;
        pour(b, 3, 2);
        SoloSelfTest.run(b, 6);
        NBTTagCompound t = new NBTTagCompound(), u = new NBTTagCompound();
        b.writeToNBT(t);
        TileSoloMachine c = new TileSoloMachine();
        c.readFromNBT(t);
        c.writeToNBT(u);
        check(b.job != null && t.equals(u), "saved and loaded at work, it is the same");
        b = well(4, 3, 0);
        double[] us = new double[2];
        for (int busy = 0; busy < 2; busy++) {
            double[] x = new double[7];
            for (int r = -2; r < 7; r++) {
                long t0 = System.nanoTime();
                for (int i = 0; i < 10_000; i++) {
                    b.eu = b.euCap();
                    if (busy > 0) {
                        if (b.fluidIn[0] == null) pour(b, 0, 4);
                        b.fluidOut[0] = null;
                    } else b.fluidIn[0] = null;
                    b.updateEntity();
                }
                if (r >= 0) x[r] = (System.nanoTime() - t0) / 1.0e7;
            }
            java.util.Arrays.sort(x);
            us[busy] = x[3];
        }
        SelfTest.log(String.format("COST Arcane Skywell: %.2f microseconds a tick idle, %.2f at work", us[0], us[1]));
        check(us[0] < 20 && us[1] < 20, "both under 20 microseconds a tick");
    }

    // ---- the optional sections ----------------------------------------------------------------------------------------------

    private TileGrandMachine grand(int x, int z, GrandKind k, int facing, int sections, boolean hatches) {
        MachineShots.grand(w, x, Y, z, k, facing, true);
        TileGrandMachine b = (TileGrandMachine) w.getTileEntity(x, Y, z);
        b.owner = OWNER;
        for (int l = 1; l <= sections; l++) section(b, l, true);
        b.check();
        if (hatches) {
            List<int[]> at = new ArrayList<>();
            b.each((a, h, c) -> {
                if (w.getBlock(a, h, c) == ModBlocks.grandPart && (w.getBlockMetadata(a, h, c) & 7) == GrandShape.SERVICE) at.add(new int[] { a, h, c });
            });
            int[] kinds = { BlockGrandPart.ENERGY, BlockGrandPart.FLUID_OUT };
            for (int i = 0; i < 2 && i < at.size(); i++) w.setBlock(at.get(i)[0], at.get(i)[1], at.get(i)[2], ModBlocks.grandHatch, kinds[i], 3);
            b.check();
        }
        SoloSelfTest.tier(b, 3);
        return b;
    }

    /** The blocks of the nth optional section: {x, y, z, kind}. */
    private static List<int[]> blocks(TileGrandMachine b, int n) {
        GrandShape s = b.kind().shape;
        List<int[]> l = new ArrayList<>();
        int len = s.min() + n;
        for (int h = s.bottom(); h <= s.top(); h++) for (int d = 0; d < len; d++) for (int a = s.low(); a <= s.high(); a++) {
            int k = s.part(a, h, d, len);
            if (k < 0 || s.part(a, h, d, len - 1) >= 0) continue;
            int[] o = Shape.offset(b.facing, a, h, d);
            l.add(new int[] { b.xCoord + o[0], b.yCoord + o[1], b.zCoord + o[2], k });
        }
        return l;
    }

    private void section(TileGrandMachine b, int n, boolean put) {
        for (int[] p : blocks(b, n)) if (put) w.setBlock(p[0], p[1], p[2], ModBlocks.grandPart, p[3], 3);
        else w.setBlockToAir(p[0], p[1], p[2]);
    }

    private static boolean made(TileGrandMachine b, GTRecipe r, int n) {
        boolean ok = b.finished == n;
        for (FluidStack f : b.fluidIn) ok &= f == null;
        for (FluidStack f : r.mFluidOutputs) ok &= GrandSaveTest.held(b, f) == n * GrandSaveTest.total(r, f);
        return ok;
    }

    private void sections() {
        for (GrandKind k : GROWS) {
            GTRecipe r = GrandSaveTest.sure(k);
            String s = "", said = "";
            int right = 0;
            for (int f = 2; f <= 5; f++) for (int h = 0; h < 2; h++) for (int n = 0; n <= 2; n++) {
                TileGrandMachine b = grand(X + 20, Z + 20, k, f, n, h > 0);
                int cap = k.each * 4 + k.each * n; // HV: 32, 40, 48 and 80, 100, 120
                GrandSaveTest.feed(b, r, 2 * cap);
                b.eu = b.euCap();
                b.updateEntity();
                int power = (int) (b.amps() * (double) b.volts() / (r.mEUt * b.power())), at = b.job == null ? 0 : b.job.parallel;
                boolean ok = b.length == k.shape.min() + n && b.parallel() == cap && b.amps() == (h + 1) * 16 && at > 0 && at % Math.min(cap, Math.max(1, power)) == 0; // short jobs go together, whole loads of them
                if (f == 2) said += (h > 0 ? "hatches " : "plain ") + n + ": " + at + (power < cap ? " (its amps allow no more)" : "") + "; ";
                int[] owned = { 0, 0 };
                b.each((x, y, z) -> {
                    owned[0]++;
                    if (w.getTileEntity(x, y, z) instanceof TileMachineIO && ((TileMachineIO) w.getTileEntity(x, y, z)).machine() == b) owned[1]++;
                });
                ok &= owned[0] == owned[1];
                for (int i = 0; i < 100 && (b.job != null || i == 0); i++) finish(b, true);
                ok &= made(b, r, 2 * cap);
                if (ok) right++;
                else s += "facing " + f + " hatches " + h + " sections " + n + ": length " + b.length + " cap " + b.parallel() + " at " + at + " made " + b.finished + "; ";
                clear();
            }
            check(right == 24 && s.isEmpty(), k.title + " with none, one and two sections, 4 facings, with and without hatches: " + k.each * 4 + ", " + k.each * 5 + ", " + k.each * 6
                + " at once at HV on " + r.mEUt + " EU/t recipes, every output counted (" + said + ") (" + cut(s) + ")");
            // the second without the first, and each with one block missing
            TileGrandMachine b = grand(X + 20, Z + 20, k, 2, 0, false);
            section(b, 2, true);
            b.check();
            boolean ok = b.length == k.shape.min();
            section(b, 1, true);
            b.check();
            ok &= b.length == k.shape.max();
            for (int n = 1; n <= 2; n++) for (int[] p : blocks(b, n)) {
                w.setBlock(p[0], p[1], p[2], ModBlocks.grandPart, (p[3] + 1) % 3, 3); // a wrong block
                b.check();
                ok &= b.length == k.shape.min() + n - 1;
                w.setBlock(p[0], p[1], p[2], ModBlocks.grandHatch, 0, 3); // no hatch there
                b.check();
                ok &= b.length == k.shape.min() + n - 1;
                w.setBlock(p[0], p[1], p[2], ModBlocks.grandPart, p[3], 3);
                b.check();
                ok &= b.length == k.shape.max();
            }
            check(ok, k.title + ": a section with any block missing or wrong gives nothing, nor does the second without the first; the rest works on");
            clear();
        }
    }

    /** A section taken away, and the core broken, in the middle of a job. */
    private void during() {
        for (GrandKind k : GROWS) {
            GTRecipe r = GrandSaveTest.sure(k);
            TileGrandMachine b = grand(X + 20, Z + 20, k, 3, 2, true);
            GrandSaveTest.feed(b, r, k.each * 6);
            SoloSelfTest.run(b, 1);
            int loads = b.job == null ? 1 : (int) Math.max(1, Math.ceil(TileSoloMachine.BATCH / b.job.total)), most = k.each * 6 * loads; // how many go together
            GrandSaveTest.feed(b, r, most + k.each * 5 * loads);
            SoloSelfTest.run(b, 5);
            boolean ran = b.job != null && b.job.parallel == most;
            section(b, 2, false);
            SoloSelfTest.run(b, 5);
            boolean on = b.length == k.shape.min() + 1 && b.job != null && b.job.parallel == most;
            int[] core = { 0, 0, 0, 0 };
            b.each((x, y, z) -> {
                if (core[1] == 0 && w.getBlock(x, y, z) == ModBlocks.grandPart && (w.getBlockMetadata(x, y, z) & 7) == GrandShape.CASING) {
                    core[0] = x;
                    core[1] = y;
                    core[2] = z;
                }
            });
            double done = b.job == null ? -1 : b.job.done;
            w.setBlockToAir(core[0], core[1], core[2]);
            SoloSelfTest.run(b, 100);
            boolean still = b.length == 0 && b.job != null && b.job.done <= done + 5;
            w.setBlock(core[0], core[1], core[2], ModBlocks.grandPart, GrandShape.CASING, 3);
            SoloSelfTest.run(b, 5);
            boolean again = b.length == k.shape.min() + 1;
            while (b.job != null && b.finished < most) SoloSelfTest.run(b, 1);
            int next = b.job == null ? 0 : b.job.parallel;
            for (int i = 0; i < 50 && b.job != null; i++) finish(b, true);
            check(ran && on && still && again && next == k.each * 5 * loads && made(b, r, k.each * 11 * loads), k.title + ": a section taken off mid-job lets the job end and makes the next one smaller; broken it stands still, mended it goes on; every output once ("
                + ran + on + still + again + " " + next + ", " + b.finished + ")");
            clear();
        }
    }

    /** The Basin's own work, pH: as before, whatever its size. */
    private void acid() {
        String s = "";
        double[] base = null;
        for (int n = 0; n <= 2; n++) {
            TileGrandMachine b = grand(X + 20, Z + 20, GrandKind.BASIN, 2, n, false);
            SoloSelfTest.tier(b, 9);
            b.mode = 1;
            GrandWater.Grade g = GrandWater.grade(3);
            b.fluidIn[0] = new FluidStack(g.from.getFluid(), 5_000);
            for (int i = 0; i < g.fluids.size(); i++) b.fluidIn[i + 1] = g.fluids.get(i).copy();
            for (int i = 0; i < g.items.size(); i++) b.slots[i] = g.items.get(i).copy();
            b.changed = true;
            double[] t = finish(b, true);
            int out = held(b.fluidOut, g.to.getFluid());
            if (n == 0) base = t;
            s += String.format("%d sections: %d mB in %.0f ticks for %,.0f EU; ", n, out, t[0], t[1]);
            if (out != 4_500 || t[0] != base[0] || Math.abs(t[1] - base[1]) > 1) s += "WRONG; ";
            clear();
        }
        check(!s.contains("WRONG"), "the Basin's pH mode is the same at every size (" + s + ")");
    }

    /** A rear bank in the next chunk, which goes away and comes back. */
    private void edges() {
        GrandKind k = GrandKind.BASIN;
        GTRecipe r = GrandSaveTest.sure(k);
        String s = "";
        int tried = 0;
        for (int f = 2; f <= 5; f++) {
            ForgeDirection face = ForgeDirection.getOrientation(f);
            // the controller placed so its fifth row is the last of a chunk
            int x = X + 24, z = Z + 24;
            if (face.offsetZ < 0) z = Z + 16 + 11;
            if (face.offsetZ > 0) z = Z + 16 + 4;
            if (face.offsetX < 0) x = X + 16 + 11;
            if (face.offsetX > 0) x = X + 16 + 4;
            TileGrandMachine b = grand(x, z, k, f, 2, true);
            int whole = b.length, cx = x - 5 * face.offsetX >> 4, cz = z - 5 * face.offsetZ >> 4;
            GrandSaveTest.feed(b, r, k.each * 12);
            SoloSelfTest.run(b, 3);
            boolean across = cx != x >> 4 || cz != z >> 4;
            if (!across || !PumpSelfTest.unload(w, cx, cz)) {
                SelfTest.log("SKIPPED a bank facing " + f + ": this server kept its chunk (" + across + ")");
                clear();
                continue;
            }
            tried++;
            b.checkIn = 1; // told to look at its blocks while they aren't there
            SoloSelfTest.run(b, 60);
            boolean kept = whole == 7 && b.length == 7 && !w.theChunkProviderServer.chunkExists(cx, cz);
            w.theChunkProviderServer.loadChunk(cx, cz);
            SoloSelfTest.run(b, 60);
            int[] owned = { 0, 0 };
            b.each((a, h, c) -> {
                owned[0]++;
                if (w.getTileEntity(a, h, c) instanceof TileMachineIO && ((TileMachineIO) w.getTileEntity(a, h, c)).machine() == b) owned[1]++;
            });
            for (int i = 0; i < 50 && (i == 0 || b.job != null); i++) finish(b, true);
            if (!kept || b.length != 7 || owned[0] != owned[1] || !made(b, r, k.each * 12)) s += "facing " + f + ": kept " + kept + " length " + b.length + " blocks " + owned[1] + " of " + owned[0] + " made " + b.finished + "; ";
            clear();
        }
        if (tried > 0) check(s.isEmpty(), "the Basin with its rear banks in a chunk that is unloaded and loaded again, " + tried + " facings: it keeps its size, doesn't load it, finds its blocks again and finishes every job once (" + s + ")");
    }

    private void projector() {
        if (!Loader.isModLoaded("structurelib")) return;
        Hologram.check(this);
    }

    private static final class Hologram {

        static void check(ProgressionSelfTest t) {
            String s = "";
            for (GrandKind k : GROWS) for (int f = 2; f <= 5; f++) for (int grow = 0; grow < 2; grow++) {
                TileGrandMachine b = null;
                for (int n = 1; n <= 3; n++) {
                    if (b == null || grow == 0) {
                        t.clear();
                        MachineShots.grand(t.w, X + 20, Y, Z + 20, k, f, false);
                        for (int a = -7; a <= 7; a++) for (int c = -7; c <= 7; c++) if (t.w.getBlock(X + 20 + a, Y - 1, Z + 20 + c) == ModBlocks.grandPart) t.w.setBlockToAir(X + 20 + a, Y - 1, Z + 20 + c);
                        b = (TileGrandMachine) t.w.getTileEntity(X + 20, Y, Z + 20);
                    }
                    com.gtnewhorizon.structurelib.alignment.constructable.IMultiblockInfoContainer.<TileMachine>get(b.getClass())
                        .toConstructable(b, com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing.DEFAULT)
                        .construct(new ItemStack(net.minecraft.init.Items.stick, n), false);
                    b.check();
                    if (b.length != k.shape.min() + n - 1) s += k + " facing " + f + ", " + n + " projectors" + (grow > 0 ? " on the smaller one" : "") + ": " + b.length + "; ";
                }
            }
            t.clear();
            ProgressionSelfTest.check(s.isEmpty(), "one, two and three projectors build both machines with none, one and two sections, at once and one after another, any way round (" + s + ")");
        }
    }

    private void time() {
        for (GrandKind k : GROWS) for (int n = 0; n <= 2; n++) {
            TileGrandMachine b = grand(X + 20, Z + 20, k, 2, n, true);
            double[] t = GrandSaveTest.time(b, GrandSaveTest.sure(k));
            SelfTest.log(String.format("COST %s, %d sections: %.2f microseconds a tick idle, %.2f at work", k.title, n, t[0], t[1]));
            check(t[0] < 50 && t[1] < 200, k.title + " with " + n + " sections was timed");
            clear();
        }
    }

    // ---- a real restart -----------------------------------------------------------------------------------------------------

    private static File file() {
        return new File("logs/progressionsave.txt");
    }

    private void save() throws Exception {
        PumpSelfTest.leave(w, X + 64, Y, Z);
        clear();
        List<String> lines = new ArrayList<>();
        int busy = 0;
        for (int m = 0; m < 5; m++) {
            TileSoloMachine b = well(2 + 2 * m, 3, m);
            pour(b, m, 1);
            SoloSelfTest.run(b, 4);
            b.setMode((m + 1) % 5);
            b.redstone = 1;
            b.updateEntity();
            if (b.job != null) busy++;
            lines.add("well " + m + " " + b.xCoord + " " + b.zCoord + " " + text(b));
        }
        for (GrandKind k : GROWS) for (int n = 1; n <= 2; n++) {
            TileGrandMachine b = grand(X + 11 + (n - 1) * 16, Z + 16 + 11 + (k == GROWS[0] ? 0 : 12), k, 2, n, n == 2);
            GrandSaveTest.feed(b, GrandSaveTest.sure(k), 30);
            SoloSelfTest.run(b, 5);
            b.redstone = 1;
            b.updateEntity();
            if (b.job != null) busy++;
            lines.add("grand " + n + " " + b.xCoord + " " + b.zCoord + " " + text(b));
        }
        Files.write(file().toPath(), lines, StandardCharsets.UTF_8);
        check(busy == 9, "five Skywells and four extended machines left at work in the world (" + busy + ")");
    }

    private static String text(TileMachine b) {
        NBTTagCompound t = new NBTTagCompound();
        b.writeToNBT(t);
        return t.toString();
    }

    private void load() throws Exception {
        PumpSelfTest.found(w, X + 64, Y, Z);
        int same = 0, done = 0;
        String s = "";
        for (String l : Files.readAllLines(file().toPath(), StandardCharsets.UTF_8)) {
            String[] p = l.split(" ", 5);
            int n = Integer.parseInt(p[1]);
            TileSoloMachine b = (TileSoloMachine) w.getTileEntity(Integer.parseInt(p[2]), Y, Integer.parseInt(p[3]));
            if (b != null && text(b).equals(p[4])) same++;
            else s += l.substring(0, Math.min(60, l.length())) + " changed; ";
            if (b == null) continue;
            b.redstone = 0;
            finish(b, true);
            boolean ok;
            if ("well".equals(p[0])) ok = b.finished == 1 && just(b, n, 1) && b.mode == (n + 1) % 5;
            else {
                TileGrandMachine g = (TileGrandMachine) b;
                g.check();
                ok = made(g, GrandSaveTest.sure(g.kind()), 30) && g.length == g.kind().shape.min() + n && g.parallel() == g.kind().each * (4 + n);
            }
            if (ok) done++;
            else s += p[0] + " " + n + " finished " + b.finished + "; ";
        }
        check(same == 9, "after a restart all nine hold just what they held (" + same + ")");
        check(done == 9, "and finish: their own products once, and both sections still count (" + done + ") (" + s + ")");
        clear();
    }
}
