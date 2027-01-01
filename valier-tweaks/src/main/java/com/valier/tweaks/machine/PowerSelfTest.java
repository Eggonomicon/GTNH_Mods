package com.valier.tweaks.machine;

import java.util.Arrays;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.SelfTest;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.api.metatileentity.MetaPipeEntity;
import gregtech.api.metatileentity.implementations.MTEBasicGenerator;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.TurbineStatCalculator;
import gregtech.common.items.MetaGeneratedTool01;
import gregtech.common.pollution.Pollution;
import gtPlusPlus.core.item.general.ItemAirFilter;
import ic2.api.item.ElectricItem;

/** Part of {@code selftest soloworks}, 2.24.0: the power machines on real fuels, rotors, cables, cells and pollution, beside GregTech's. */
final class PowerSelfTest {

    private final SoloWorkSelfTest t;
    private final World w;
    private final int x, y, z;

    private PowerSelfTest(SoloWorkSelfTest t) {
        this.t = t;
        w = t.world;
        x = t.bx + 12;
        y = t.y;
        z = t.bz + 12;
    }

    private interface Part {

        void go() throws Exception;
    }

    static void run(SoloWorkSelfTest t) {
        PowerSelfTest p = new PowerSelfTest(t);
        for (Part q : new Part[] { p::generators, p::fuelled, p::isotopes, p::turbines, p::trains, p::engines, p::crucible, p::rotors, p::kept, p::water, p::cables, p::transformer, p::transformerHalf, p::cells, p::stores, p::anySide, p::tagged, p::turned, p::air, p::cost }) {
            try {
                q.go();
            } catch (Throwable e) {
                com.valier.tweaks.ValierTweaks.LOG.error("[ValierTweaks SelfTest] power", e);
                check(false, "the power machines ran without an exception (" + e + ")");
            }
            t.clear();
        }
    }

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    private TileSoloMachine solo(SoloKind k, int tier) {
        TileSoloMachine b = t.machine(k, x, z);
        return ready(b, tier);
    }

    private TileSoloMachine large(GrandKind k, int tier) {
        MachineShots.grand(w, x, y, z, k, 2, true);
        return ready((TileSoloMachine) w.getTileEntity(x, y, z), tier);
    }

    private static TileSoloMachine ready(TileSoloMachine b, int tier) {
        SoloSelfTest.fresh(b);
        SoloSelfTest.tier(b, tier);
        b.ledger = null;
        b.check();
        // Reused synthetic test tile, independent one-tick trials.
        if (b.kind() == SoloKind.TRANSFORMER) {
            b.dryFlow = null;
            b.ampTick = Long.MIN_VALUE;
        }
        b.eu = 0;
        return b;
    }

    private static ItemStack rotor(Materials m) {
        return MetaGeneratedTool01.INSTANCE.getToolWithStats(174, 1, m, m, null);
    }

    /** {EU a tick, EU for each mB} over some ticks with fuel, water and room to spare. */
    private static double[] run(TileSoloMachine b, Fluid fuel, int ticks, int level) {
        double eu = 0, fluid = 0;
        for (int i = 0; i < ticks; i++) {
            b.fluidIn[0] = new FluidStack(fuel, b.fluidCap());
            Arrays.fill(b.fluidOut, null);
            b.overclock = level;
            b.charge = level > 0 ? 1000 : 0;
            b.eu = 0;
            b.work();
            eu += b.eu;
            fluid += b.fluidCap() - b.fluidIn[0].amount;
        }
        return new double[] { eu / ticks, eu / Math.max(1, fluid) };
    }

    private void generators() {
        String s = "";
        ItemList[][] theirs = { { ItemList.Generator_Steam_Turbine_LV, ItemList.Generator_Steam_Turbine_MV, ItemList.Generator_Steam_Turbine_HV },
            { ItemList.Generator_Diesel_LV, ItemList.Generator_Diesel_MV, ItemList.Generator_Diesel_HV },
            { ItemList.Generator_Gas_Turbine_LV, ItemList.Generator_Gas_Turbine_MV, ItemList.Generator_Gas_Turbine_HV } };
        SoloKind[] kinds = { SoloKind.STEAM_TURBINE, SoloKind.COMBUSTION, SoloKind.GAS_TURBINE, SoloKind.SEMIFLUID };
        for (int k = 0; k < kinds.length; k++) for (int tier = 1; tier <= 3; tier++) {
            TileSoloMachine b = solo(kinds[k], tier);
            Fluid f = ((PowerWork) SoloWork.of(kinds[k])).sample();
            double[] a = run(b, f, 2000, 0);
            b.ledger = null;
            double[] four = run(b, f, 2000, 3);
            boolean ok = Math.abs(four[0] / a[0] - 4) < .1 && Math.abs(four[1] / a[1] - 4) < .1 && a[0] >= b.volts() * 3.9;
            String g = "";
            if (k < 3) {
                MTEBasicGenerator m = (MTEBasicGenerator) gregtech.api.GregTechAPI.METATILEENTITIES[theirs[k][tier - 1].get(1)
                    .getItemDamage()];
                double out = m.maxEUOutput() * (double) m.maxAmperesOut();
                double value = ((PowerWork) SoloWork.of(kinds[k])).value(f);
                double each = k == 0 ? 3.0 / m.consumedFluidPerOperation(new FluidStack(f, 1)) : value * m.getEfficiency() / 100;
                ok &= a[0] >= out * 2.5 && a[1] >= each;
                g = String.format("; GregTech's %.0f at %.2f: %.1f times the power, %.0f%% more of each mB", out, each, a[0] / out, 100 * (a[1] / each - 1));
            }
            SelfTest.log(String.format("RIVAL %s at %s on %s: %.0f EU a tick at %.2f EU a mB, %.0f at x4%s", kinds[k].title, ItemVoltageCore.NAME[tier], f.getName(), a[0], a[1], four[0], g));
            if (!ok) s += kinds[k].title + " at " + ItemVoltageCore.NAME[tier] + "; ";
        }
        check(s.isEmpty(), "each generator makes at least 2.5 times what GregTech's makes and gets more from its fuel; x4 is four times the power from the same fuel (" + s + ")");
    }

    /** Every pellet and reactor fuel into a buffer in front. */
    private void isotopes() {
        String s = "";
        for (SoloKind k : new SoloKind[] { SoloKind.RTG, SoloKind.NAQUADAH_REACTOR, SoloKind.NAQUADAH_REACTOR_I, SoloKind.NAQUADAH_REACTOR_II, SoloKind.NAQUADAH_REACTOR_III, SoloKind.NAQUADAH_REACTOR_V }) {
            int fuels = 0;
            gregtech.api.recipe.RecipeMap<?> map = k == SoloKind.RTG ? gregtech.api.recipe.RecipeMaps.rtgFuels : IsotopeWork.gradeMap(k);
            for (gregtech.api.util.GTRecipe r : map.getAllRecipes()) {
                if (r.mInputs == null || r.mInputs.length == 0 || r.mInputs[0] == null) continue;
                ItemStack fuel = r.mInputs[0].copy();
                String name = k.title + " on " + fuel.getDisplayName();
                double volts = k == SoloKind.RTG ? r.mEUt : ItemVoltageCore.volts(IsotopeWork.tier(k));
                double theirs = k == SoloKind.RTG ? Math.min(Integer.MAX_VALUE, r.mSpecialValue * 1728000.0 * r.mEUt) : r.mSpecialValue * 10.0 * IsotopeWork.gradeEfficiency(k);
                double[] rate = new double[2], used = new double[2];
                long nanos = 0;
                boolean kept = true, back = true;
                for (int i = 0; i < 2; i++) {
                    TileSoloMachine b = solo(k, 0), sink = ready(t.machine(SoloKind.ACCUMULATOR, x, z - 1), IsotopeWork.tier(k));
                    sink.mode = 1;
                    b.slots[0] = fuel.copy();
                    int had = b.slots[0].stackSize = Math.min(2, fuel.getMaxStackSize());
                    b.overclock = i * 3;
                    sink.eu = sink.euCap();
                    b.updateEntity();
                    kept &= b.slots[0] != null && b.slots[0].stackSize == had && b.ledger().milli == 0; // nobody takes it: nothing burnt
                    for (int n = 0; n < 40; n++) b.updateEntity();
                    long sent = 0;
                    b.changed = true;
                    for (int n = 0; n < 200; n++) {
                        sink.eu = 0;
                        sink.ampTick = -1;
                        b.charge = i > 0 ? 10_000 : 0;
                        long from = System.nanoTime();
                        b.work();
                        nanos += System.nanoTime() - from;
                        sent += b.ledger().sent;
                    }
                    rate[i] = sent / 200.0;
                    used[i] = (had - (b.slots[0] == null ? 0 : b.slots[0].stackSize)) * theirs * 1.1 - b.ledger().milli / 1000.0;
                    if (r.mOutputs.length > 0 && r.mOutputs[0] != null) back &= b.slots[TileRecipeMachine.IN] != null && b.slots[TileRecipeMachine.IN].isItemEqual(r.mOutputs[0]);
                }
                fuels++;
                SelfTest.log(String.format("RIVAL %s: %.0f EU a tick at %.0f V, %.0f at x4; GregTech's %.0f; %.0f EU an item, theirs %.0f; %.2f us a tick", name, rate[0], volts, rate[1], volts, theirs * 1.1, theirs, nanos / 4e5));
                if (Math.abs(rate[0] - 4 * volts) > volts * .1 || Math.abs(rate[1] - 16 * volts) > volts * .4 || Math.abs(used[0] - rate[0] * 200) > volts * 2 || Math.abs(used[1] - rate[0] * 200) > volts * 6 || !kept || !back)
                    s += name + " " + rate[0] + " " + rate[1] + " used " + used[0] + " " + used[1] + " " + kept + back + "; ";
            }
            if (fuels < 2) s += k.title + " has " + fuels + " fuels; ";
        }
        check(s.isEmpty(), "Afterglow Cell and Resonance Reactor: every fuel at its own voltage, four times GregTech's power and 10% more from each item, four times that again on magic from the same fuel; nothing burns with no taker, and what a fuel leaves comes out (" + s + ")");
        TileSoloMachine b = solo(SoloKind.NAQUADAH_REACTOR, 0), sink = ready(t.machine(SoloKind.ACCUMULATOR, x, z - 1), 7);
        for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.extremeNaquadahReactorFuels.getAllRecipes()) if (r.mOutputs.length > 0 && r.mOutputs[0] != null) b.slots[0] = r.mInputs[0].copy();
        for (int i = 0; i < TileRecipeMachine.OUT; i++) b.slots[TileRecipeMachine.IN + i] = new ItemStack(net.minecraft.init.Items.stick, 64);
        for (int i = 0; i < 60; i++) {
            sink.eu = 0;
            b.updateEntity();
        }
        check(b.slots[0] != null && b.ledger().milli == 0 && b.status == TileRecipeMachine.FULL, "Resonance Reactor: with no room for the spent bolt it burns none");
    }

    /** The four that begin at MV or EV, beside GregTech's of the same voltage. */
    private void fuelled() {
        gregtech.api.enums.MetaTileEntityIDs[][] theirs = { { gregtech.api.enums.MetaTileEntityIDs.AcidGeneratorMV, gregtech.api.enums.MetaTileEntityIDs.AcidGeneratorHV, gregtech.api.enums.MetaTileEntityIDs.AcidGeneratorEV },
            { gregtech.api.enums.MetaTileEntityIDs.Rocket_Engine_EV, gregtech.api.enums.MetaTileEntityIDs.Rocket_Engine_IV, gregtech.api.enums.MetaTileEntityIDs.Rocket_Engine_LuV },
            { gregtech.api.enums.MetaTileEntityIDs.PLASMA_GENERATOR_EV, gregtech.api.enums.MetaTileEntityIDs.PLASMA_GENERATOR_IV, gregtech.api.enums.MetaTileEntityIDs.PLASMA_GENERATOR_LuV },
            { gregtech.api.enums.MetaTileEntityIDs.Geothermal_Engine_EV, gregtech.api.enums.MetaTileEntityIDs.Geothermal_Engine_IV, gregtech.api.enums.MetaTileEntityIDs.Geothermal_Engine_LuV } };
        SoloKind[] kinds = { SoloKind.ACID_GENERATOR, SoloKind.ROCKET_ENGINE, SoloKind.PLASMA_GENERATOR, SoloKind.GEOTHERMAL };
        String s = "";
        for (int k = 0; k < kinds.length; k++) {
            int floor = PowerRules.floor(kinds[k]);
            PowerWork w = (PowerWork) SoloWork.of(kinds[k]);
            Fluid f = w.sample();
            TileSoloMachine low = solo(kinds[k], floor - 1);
            double[] none = f == null ? null : run(low, f, 40, 0);
            if (f == null || none[0] != 0 || low.status != TileSoloMachine.BETTER_CORE) s += kinds[k].title + " below its core: " + (none == null ? "no fuel" : none[0] + " EU") + "; ";
            if (f == null) continue;
            for (int tier = floor; tier < floor + 3; tier++) {
                TileSoloMachine b = solo(kinds[k], tier);
                double[] a = run(b, f, 1000, 0);
                b.ledger = null;
                double[] four = run(b, f, 1000, 3);
                MTEBasicGenerator m = (MTEBasicGenerator) gregtech.api.GregTechAPI.METATILEENTITIES[theirs[k][tier - floor].ID];
                double out = m.maxEUOutput() * (double) m.maxAmperesOut(), each = w.value(f) * m.getEfficiency() / 100.0;
                boolean ok = a[0] >= out * 2.5 && a[0] >= b.volts() * 3.9 && a[1] >= each * .98 && Math.abs(four[0] / a[0] - 4) < .1 && four[1] >= a[1] * 3.7;
                SelfTest.log(String.format("RIVAL %s at %s on %s (%d fuels): %.0f EU a tick at %.1f EU a mB, %.0f at %.1f at x4; GregTech's %.0f at %.1f: %.1f times the power, %.0f%% more of each mB", kinds[k].title, ItemVoltageCore.NAME[tier], f.getName(), w.fuelCount(), a[0], a[1], four[0], four[1], out, each, a[0] / out, 100 * (a[1] / each - 1)));
                if (!ok) s += kinds[k].title + " at " + ItemVoltageCore.NAME[tier] + "; ";
            }
        }
        check(s.isEmpty(), "acid, rocket fuel, plasma and lava: each at least 2.5 times GregTech's power and more from its fuel, four times both at x4, nothing below its core (" + s + ")");
        PowerWork w = (PowerWork) SoloWork.of(SoloKind.GEOTHERMAL);
        TileSoloMachine b = solo(SoloKind.GEOTHERMAL, 4);
        ItemStack d = w.dustSample();
        double eu = 0;
        if (d != null) {
            b.slots[0] = d.copy();
            b.slots[0].stackSize = 2;
            for (int i = 0; i < 4000; i++) {
                b.eu = 0;
                b.work();
                eu += b.eu;
            }
        }
        check(d != null && b.slots[0] == null && Math.abs(eu - 2 * w.dust(d)) < b.volts() * 4, "Caldera: two " + (d == null ? "?" : d.getDisplayName()) + " give all their EU and no more (" + eu + " of " + 2 * w.dust(d) + ")");
    }

    private void turbines() {
        String s = "";
        for (GrandKind k : new GrandKind[] { GrandKind.TEMPEST, GrandKind.STARFIRE }) for (Materials m : new Materials[] { Materials.Steel, Materials.TungstenSteel, Materials.Osmiridium }) {
            TileSoloMachine b = large(k, 5);
            ItemStack r = rotor(m);
            b.slots[0] = r;
            boolean steam = k == GrandKind.TEMPEST;
            Fluid f = ((PowerWork) GrandWork.of(k)).sample();
            TurbineStatCalculator c = new TurbineStatCalculator((MetaGeneratedTool) r.getItem(), r);
            double out = steam ? c.getOptimalSteamEUt() : c.getOptimalGasEUt();
            double each = steam ? .5 * c.getSteamEfficiency() : ((PowerWork) GrandWork.of(k)).value(f) * c.getGasEfficiency();
            double[] a = run(b, f, 100, 0);
            SelfTest.log(String.format("RIVAL %s, large %s rotor, %s: %,.0f EU a tick at %.3f EU a mB; GregTech's large turbine %,.0f at %.3f: %.2f times the power", k.title, m.mDefaultLocalName, f.getName(), a[0], a[1], out, each, a[0] / out));
            if (a[0] < Math.min(out * 1.9, 16 * b.volts() * .95) || a[1] < each * 1.05) s += k.title + " with " + m.mDefaultLocalName + "; ";
            t.clear();
        }
        check(s.isEmpty(), "both large turbines make twice what GregTech's make on the same rotor, and more of each mB (" + s + ")");
    }

    /** The Gale, the Sunspire and the Astral beside GregTech's on the same rotor: EU, fuel and what comes back. */
    private void trains() {
        String s = "";
        for (GrandKind k : new GrandKind[] { GrandKind.HP_TURBINE, GrandKind.SC_TURBINE, GrandKind.PLASMA_TURBINE }) for (Materials m : new Materials[] { Materials.Steel, Materials.Osmiridium }) for (int loose = 0; loose < 2; loose++) {
            boolean plasma = k == GrandKind.PLASMA_TURBINE;
            Fluid f = net.minecraftforge.fluids.FluidRegistry.getFluid(plasma ? "plasma.helium" : k == GrandKind.HP_TURBINE ? "ic2superheatedsteam" : "supercriticalsteam");
            Fluid back = plasma ? net.minecraftforge.fluids.FluidRegistry.getFluid("helium") : k == GrandKind.HP_TURBINE ? TileArcaneBoiler.steam() : net.minecraftforge.fluids.FluidRegistry.getFluid("ic2superheatedsteam");
            int tier = TurbineWork.tier(k);
            String name = k.title + ", " + m.mDefaultLocalName + (loose == 1 ? ", loose" : "");
            double[] rate = new double[2], each = new double[2];
            double out = 0, per = 0, wear = 0;
            long nanos = 0;
            for (int i = 0; i < 2; i++) {
                TileSoloMachine b = large(k, tier), sink = ready(t.machine(SoloKind.ACCUMULATOR, x, z - 1), tier);
                sink.mode = 1;
                ItemStack r = rotor(m);
                b.slots[0] = r;
                b.mode = loose;
                b.overclock = i * 3;
                TurbineStatCalculator c = new TurbineStatCalculator((MetaGeneratedTool) r.getItem(), r);
                double value = plasma ? gregtech.api.recipe.RecipeMaps.plasmaFuels.getBackend().findFuel(new FluidStack(f, 1)).mSpecialValue : 1;
                double eff = plasma ? loose == 1 ? c.getLoosePlasmaEfficiency() : c.getPlasmaEfficiency() : loose == 1 ? c.getLooseSteamEfficiency() : c.getSteamEfficiency();
                out = eff * (plasma ? loose == 1 ? c.getOptimalLoosePlasmaFlow() : c.getOptimalPlasmaFlow() : loose == 1 ? c.getOptimalLooseSteamFlow() : c.getOptimalSteamFlow());
                per = value * eff;
                int fed = b.fluidCap(), used = 0, returned = 0;
                b.fluidIn[0] = new FluidStack(f, fed);
                long now = w.getTotalWorldTime(), sent = 0, all = 0;
                int n = 0;
                for (; n < 1700; n++) {
                    sink.eu = 0;
                    sink.ampTick = b.ampTick = -1;
                    b.changed = true;
                    b.charge = i > 0 ? 10_000 : 0;
                    ((TileGrandMachine) b).own.setLong("TurbineLast", now - 1);
                    if (n % 100 == 0) {
                        used += fed - b.fluidIn[0].amount;
                        b.fluidIn[0].amount = fed;
                        for (int q = 0; q < b.fluidOut.length; q++) {
                            if (b.fluidOut[q] != null && b.fluidOut[q].getFluid() == back) returned += b.fluidOut[q].amount;
                            b.fluidOut[q] = null;
                        }
                    }
                    long from = System.nanoTime();
                    GrandWork.of(k).tick(b);
                    nanos += n < 700 ? 0 : System.nanoTime() - from;
                    all += b.ledger().sent;
                    if (n >= 1200) sent += b.ledger().sent;
                }
                rate[i] = sent / 500.0;
                used += fed - b.fluidIn[0].amount;
                for (FluidStack o : b.fluidOut) if (o != null && o.getFluid() == back) returned += o.amount;
                each[i] = (all / (1.0 + 3 * i) + b.ledger().milli / 1000.0) / Math.max(1, used);
                if (used == 0 || returned != used || n < 1700) s += name + " gave back " + returned + " of " + used + " (" + n + " ticks, " + b.status + "); ";
                if (i == 0) wear = b.slots[0] == null ? -1 : MetaGeneratedTool.getToolDamage(b.slots[0]);
            }
            SelfTest.log(String.format("RIVAL %s on %s: %,.0f EU a tick, %,.0f at x4, GregTech's %,.0f; %,.2f EU a mB, theirs %,.2f; wear %.0f in 1,700 ticks; %.2f us a tick", name, f.getName(), rate[0], rate[1], out, each[0], per, wear, nanos / 2e3 / 1000));
            if (rate[0] < Math.min(out * 1.9, 15 * b16(tier)) || Math.abs(rate[1] / rate[0] - 4) > .1 || each[0] < per * 1.05 || each[1] < per * 1.05) s += name + " " + (long) rate[0] + " " + (long) rate[1] + " for " + (long) out + ", " + each[0] + " " + each[1] + " for " + per + "; ";
            w.setBlockToAir(x, y, z - 1);
            t.clear();
        }
        check(s.isEmpty(), "Gale, Sunspire and Astral: twice the power of GregTech's on the same rotor, a tenth more from each mB, four times that at x4 from the same fuel, and every mB comes back (" + s + ")");
        TileSoloMachine b = large(GrandKind.HP_TURBINE, 5), sink = ready(t.machine(SoloKind.ACCUMULATOR, x, z - 1), 5);
        sink.mode = 1;
        b.slots[0] = rotor(Materials.Steel);
        Fluid hot = net.minecraftforge.fluids.FluidRegistry.getFluid("ic2superheatedsteam");
        b.fluidIn[0] = new FluidStack(hot, 100_000);
        w.setBlock(x + 1, y + 1, z - 1, net.minecraft.init.Blocks.stone);
        b.changed = true;
        b.ampTick = -1;
        GrandWork.of(b.kind()).tick(b);
        boolean blocked = b.status == TileRecipeMachine.UNFINISHED && b.fluidIn[0].amount == 100_000;
        w.setBlockToAir(x + 1, y + 1, z - 1);
        for (int i = 0; i < b.fluidOut.length; i++) b.fluidOut[i] = new FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, b.fluidCap());
        b.changed = true;
        b.ampTick = -1;
        ((TileGrandMachine) b).live = null;
        GrandWork.of(b.kind()).tick(b);
        boolean full = b.status == TileRecipeMachine.FULL && b.fluidIn[0].amount == 100_000;
        boolean front = b.outputsEnergyTo(ForgeDirection.NORTH) && !b.outputsEnergyTo(ForgeDirection.SOUTH) && !b.inputEnergyFrom(ForgeDirection.SOUTH);
        boolean wrong = GrandWork.of(b.kind()).takes(TileArcaneBoiler.steam()) || GrandWork.of(GrandKind.SC_TURBINE).takes(hot);
        check(blocked && full && front && !wrong, "Gale: a block before its rotor or a full steam tank stops it before it takes any; EU at the front only, and no steam of another grade (" + blocked + full + front + wrong + ")");
        w.setBlockToAir(x, y, z - 1);
    }

    private static double b16(int tier) {
        return 8L << 2 * tier;
    }

    /** The three engine halls beside GregTech's: EU, fuel, oxygen and lubricant, hot. */
    private void crucible() {
        String s = "";
        GrandKind k = GrandKind.LARGE_REACTOR;
        for (int run = 0; run < 4; run++) {
            // Mk I plain, Mk I at x4, Mk II with cryotheum, Mk I with naquadah as its exciter
            TileSoloMachine b = large(k, 8), sink = ready(t.machine(SoloKind.ACCUMULATOR, x, z - 1), 10);
            sink.mode = 1;
            int load = run == 3 ? 4 : 1, level = run == 1 ? 3 : 0;
            FluidStack fuel = (run == 2 ? goodgenerator.items.GGMaterial.naquadahBasedFuelMkII : goodgenerator.items.GGMaterial.naquadahBasedFuelMkI).getFluidOrGas(load);
            FluidStack spent = (run == 2 ? goodgenerator.items.GGMaterial.naquadahBasedFuelMkIIDepleted : goodgenerator.items.GGMaterial.naquadahBasedFuelMkIDepleted).getFluidOrGas(load);
            b.fluidIn[0] = fuel;
            b.fluidIn[1] = gregtech.api.enums.Materials.LiquidAir.getFluid(100_000);
            if (run == 2) b.fluidIn[2] = new FluidStack(gtPlusPlus.xmod.thermalfoundation.fluid.TFFluids.fluidCryotheum, 10_000);
            if (run == 3) b.fluidIn[2] = gregtech.api.enums.Materials.Naquadah.getMolten(1000);
            b.overclock = level;
            b.charge = 100_000;
            long sent = 0, nanos = 0;
            int ticks = 0;
            while (b.fluidOut[0] == null && ticks < 600) {
                sink.eu = 0;
                sink.ampTick = -1;
                b.ampTick = -1;
                b.changed = true;
                long from = System.nanoTime();
                GrandWork.of(k).tick(b);
                nanos += System.nanoTime() - from;
                sent += b.ledger().sent;
                ticks++;
                if (ticks == 10) { // a restart on the way
                    net.minecraft.nbt.NBTTagCompound n = new net.minecraft.nbt.NBTTagCompound();
                    b.writeToNBT(n);
                    b.readFromNBT(n);
                }
            }
            long theirs = run == 2 ? 2_300_000L * 70 * 275 / 100 : 975_000L * 60 * load, due = theirs / 10 * 11 * (level + 1);
            int air = 100_000 - b.fluidIn[1].amount, extra = run < 2 ? 0 : (run == 2 ? 10_000 : 1000) - b.fluidIn[2].amount;
            boolean ok = Math.abs(sent - due) <= 60 && b.fluidIn[0] == null && b.fluidOut[0] != null && b.fluidOut[0].isFluidStackIdentical(spent) && air == (run == 2 ? 9600 : 7200) && extra == (run == 2 ? 4000 : run == 3 ? 60 : 0);
            SelfTest.log(String.format("RIVAL Celestial Crucible on %d mB %s at x%d: %,d EU in %d ticks, GregTech's %,d in %d; %d mB air, %d mB more; %,.0f magic; %.2f us a tick", load, fuel.getFluid().getName(), level + 1, sent, ticks, theirs, run == 2 ? 70 : 60, air, extra, 100_000 - b.charge, nanos / 1000.0 / ticks));
            if (!ok) s += "run " + run + ": " + sent + " of " + due + ", " + air + " air, " + extra + " more, " + b.fluidOut[0] + ", stands at " + b.status + "; ";
            hall();
        }
        check(s.isEmpty(), "Celestial Crucible: a tenth more EU than GregTech's from each mB, four times that at x4, coolant and exciter as in GregTech's, over a restart (" + s + ")");
        TileSoloMachine b = large(k, 8);
        b.fluidIn[0] = goodgenerator.items.GGMaterial.naquadahBasedFuelMkI.getFluidOrGas(1);
        b.fluidIn[1] = gregtech.api.enums.Materials.LiquidAir.getFluid(100_000);
        for (int i = 0; i < 100; i++) {
            b.ampTick = -1;
            b.changed = true;
            GrandWork.of(k).tick(b);
        }
        check(b.fluidIn[0] != null && b.fluidIn[1].amount == 100_000 && b.fluidOut[0] == null, "Celestial Crucible: burns nothing while nobody takes the EU");
        hall();
    }

    private void engines() {
        String s = "";
        for (GrandKind k : new GrandKind[] { GrandKind.LARGE_ENGINE, GrandKind.EXTREME_ENGINE, GrandKind.SEMI_BURNER }) for (int oxy = 0; oxy < 2; oxy++) for (int more = 0; more < 2; more++) {
            boolean semi = k == GrandKind.SEMI_BURNER, extreme = k == GrandKind.EXTREME_ENGINE;
            FluidStack fuel = null;
            int value = 0;
            for (gregtech.api.util.GTRecipe r : (semi ? gregtech.api.recipe.RecipeMaps.semiFluidFuels : gregtech.api.recipe.RecipeMaps.dieselFuels).getAllRecipes()) {
                FluidStack f = r.mFluidInputs != null && r.mFluidInputs.length > 0 ? r.mFluidInputs[0] : r.mInputs != null && r.mInputs.length > 0 ? gregtech.api.util.GTUtility.getFluidForFilledItem(r.mInputs[0], true) : null;
                if (f != null && r.mEnabled && r.mSpecialValue > value && GrandWork.of(k).takes(f.getFluid())) {
                    fuel = f;
                    value = r.mSpecialValue;
                }
            }
            String name = k.title + (more == 1 ? " with three more" : "") + (oxy == 1 ? ", oxygen" : "");
            if (fuel == null) {
                s += name + " has no fuel; ";
                continue;
            }
            int banks = 1 + 3 * more, nominal = extreme ? 10_900 : 2048;
            double[] rate = new double[2], each = new double[2];
            int[] air = new int[2], oil = new int[2];
            long nanos = 0;
            for (int i = 0; i < 2; i++) {
                TileSoloMachine b = large(k, 7), sink = ready(t.machine(SoloKind.ACCUMULATOR, x, z - 1), 7);
                sink.mode = 1;
                for (int n = 0; n < 3 * more; n++) b.slots[n] = EngineWork.donor(k);
                b.overclock = 3 * i;
                b.fluidIn[0] = new FluidStack(fuel.getFluid(), b.fluidCap());
                b.fluidIn[1] = gregtech.api.enums.Materials.Lubricant.getFluid(100_000);
                if (oxy == 1) b.fluidIn[2] = extreme ? gregtech.api.enums.Materials.LiquidOxygen.getFluid(1_000_000) : gregtech.api.enums.Materials.Oxygen.getGas(1_000_000);
                ((TileGrandMachine) b).own.setInteger("EngineHeat", 30_000);
                ((TileGrandMachine) b).own.setInteger("EngineBanks", banks);
                long sent = 0;
                double had = b.eu;
                for (int n = 0; n < 720; n++) {
                    sink.eu = 0;
                    sink.ampTick = -1;
                    b.changed = true;
                    b.charge = i > 0 ? 10_000 : 0;
                    long from = System.nanoTime();
                    GrandWork.of(k).tick(b);
                    nanos += System.nanoTime() - from;
                    sent += b.ledger().sent;
                }
                double made = sent + b.eu - had;
                rate[i] = made / 720;
                each[i] = made / Math.max(1, b.fluidCap() - b.fluidIn[0].amount - b.ledger().milli / 1000.0 / value);
                air[i] = oxy == 0 ? 0 : 1_000_000 - b.fluidIn[2].amount;
                oil[i] = 100_000 - b.fluidIn[1].amount;
                if (b.status != TileRecipeMachine.RUNNING) s += name + " stands at " + b.status + "; ";
            }
            double out = nominal * banks * (oxy == 1 ? 3 : 1), per = value * (oxy == 1 ? 1.5 : 1);
            SelfTest.log(String.format("RIVAL %s on %s: %,.0f EU a tick, %,.0f at x4, GregTech's %,.0f; %,.0f EU a mB, theirs %,.0f; oxygen %d mB, lubricant %d mB in 720 ticks; %.2f us a tick", name, fuel.getFluid().getName(), rate[0], rate[1], out, each[0], per, air[0], oil[0], nanos / 1440e3));
            if (Math.abs(rate[0] / out - 2) > .05 || Math.abs(rate[1] / rate[0] - 4) > .1 || Math.abs(each[0] / per - 1.1) > .02 || Math.abs(each[1] / per - 4.4) > .08 || air[0] != air[1] || oil[0] != oil[1])
                s += name + " " + (long) rate[0] + " " + (long) rate[1] + " for " + (long) out + ", " + each[0] + " " + each[1] + " for " + per + ", " + air[0] + "/" + air[1] + ", " + oil[0] + "/" + oil[1] + "; ";
            hall();
        }
        check(s.isEmpty(), "the three engines: twice the power of GregTech's, a tenth more from each mB, and four times that at x4 on the same fuel, oxygen and lubricant (" + s + ")");
        TileSoloMachine b = large(GrandKind.LARGE_ENGINE, 4);
        for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.dieselFuels.getAllRecipes()) {
            FluidStack f = r.mFluidInputs != null && r.mFluidInputs.length > 0 ? r.mFluidInputs[0] : r.mInputs != null && r.mInputs.length > 0 ? gregtech.api.util.GTUtility.getFluidForFilledItem(r.mInputs[0], true) : null;
            if (f != null && r.mSpecialValue >= 1000 && GrandWork.of(b.kind()).takes(f.getFluid())) b.fluidIn[0] = new FluidStack(f.getFluid(), 100_000);
        }
        b.changed = true;
        GrandWork.of(b.kind()).tick(b);
        boolean dry = b.status == TileSoloMachine.LACKS && b.fluidIn[0].amount == 100_000;
        b.fluidIn[1] = gregtech.api.enums.Materials.Lubricant.getFluid(1000);
        w.setBlock(x, y + 3, z + 6, net.minecraft.init.Blocks.stone);
        b.changed = true;
        GrandWork.of(b.kind()).tick(b);
        boolean smoke = b.status == TileSoloMachine.LACKS && b.fluidIn[0].amount == 100_000;
        w.setBlockToAir(x, y + 3, z + 6);
        b.eu = b.euCap() - 200_000;
        for (int i = 0; i < 5000; i++) {
            b.changed = true;
            GrandWork.of(b.kind()).tick(b);
        }
        int left = b.fluidIn[0] == null ? 0 : b.fluidIn[0].amount;
        for (int i = 0; i < 100; i++) {
            b.changed = true;
            GrandWork.of(b.kind()).tick(b);
        }
        check(dry && smoke && b.eu > b.euCap() * .9 && b.eu <= b.euCap() && b.fluidIn[0].amount == left, "Cinderheart: without lubricant or with its chimney blocked it burns nothing, and neither when nobody takes the EU (" + dry + smoke + ", " + (long) b.eu + " of " + (long) b.euCap() + ")");
        hall();
    }

    /** They are larger than the tests' own ground. */
    private void hall() {
        for (int a = -3; a <= 3; a++) for (int h = 0; h < 12; h++) for (int c = -1; c < 11; c++) w.setBlockToAir(x + a, y + h, z + c);
        t.clear();
    }

    private void rotors() {
        TileSoloMachine b = large(GrandKind.TEMPEST, 3);
        Fluid f = TileArcaneBoiler.steam();
        run(b, f, 1, 0);
        boolean none = b.status == TileSoloMachine.ROTOR && b.fluidIn[0].amount == b.fluidCap();
        ItemStack worn = rotor(Materials.Steel), spare = rotor(Materials.Steel);
        MetaGeneratedTool.setToolDamage(worn, MetaGeneratedTool.getToolMaxDamage(worn) - 1);
        b.slots[0] = worn;
        b.slots[1] = spare;
        double first = run(b, f, 19, 0)[0];
        boolean held = b.slots[0] != null && b.slots[1] != null;
        double after = run(b, f, 40, 0)[0];
        long wear = b.slots[1] == null ? -1 : MetaGeneratedTool.getToolDamage(b.slots[1]);
        check(none && first > 0 && held && after > 0 && b.slots[0] == null && wear > 0, "no rotor: no steam used; the worn one breaks after its last use and the spare takes over at once (" + none + ", " + first + ", " + held + ", " + after + ", " + wear + ")");
        b.slots[1] = new ItemStack(net.minecraft.init.Items.iron_ingot);
        boolean refuse = !b.isItemValidForSlot(0, new ItemStack(net.minecraft.init.Items.iron_ingot)) && b.isItemValidForSlot(0, spare);
        run(b, f, 1, 0);
        check(refuse && b.status == TileSoloMachine.ROTOR, "hoppers and pipes bring rotors and nothing else");
        // front only, and no way in for EU by the controller or a block of the shell
        boolean in = false, front = b.outputsEnergyTo(ForgeDirection.NORTH);
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            in |= b.inputEnergyFrom(d) || b.injectEnergyUnits(d, 32, 1) > 0;
            if (d != ForgeDirection.NORTH) front &= !b.outputsEnergyTo(d);
            for (int a = -2; a <= 2; a++) for (int c = 0; c < 5; c++) {
                net.minecraft.tileentity.TileEntity te = w.getTileEntity(x + a, y, z + c);
                if (te instanceof TileMachinePart) in |= ((TileMachinePart) te).injectEnergyUnits(d, 32, 1) > 0;
            }
        }
        check(front && !in, "EU leaves a turbine by its controller's front alone and enters nowhere");
        w.setBlockToAir(x + 1, y + 1, z);
        b.length = 0;
        b.check();
        b.slots[0] = rotor(Materials.Steel);
        double broken = b.length > 0 ? 1 : 0;
        check(broken == 0, "a missing block stops it forming");
    }

    private void kept() {
        TileSoloMachine b = large(GrandKind.STARFIRE, 3);
        b.slots[0] = rotor(Materials.Steel);
        Fluid f = ((PowerWork) GrandWork.of(GrandKind.STARFIRE)).sample();
        run(b, f, 33, 0);
        b.eu = 777;
        NBTTagCompound n = new NBTTagCompound();
        b.writeToNBT(n);
        TileGrandMachine c = new TileGrandMachine();
        c.readFromNBT(n);
        check(c.eu == 777 && c.ledger().milli == b.ledger().milli && c.ledger().wear == b.ledger().wear && ItemStack.areItemStacksEqual(b.slots[0], c.slots[0]), "a turbine's EU, fuel fractions and rotor come back from the save");
        // redstone
        b.redstone = 1;
        run(b, f, 1, 0);
        boolean on = b.status == TileRecipeMachine.STOPPED;
        b.redstone = 2;
        run(b, f, 1, 0);
        check(on || b.status == TileRecipeMachine.STOPPED, "redstone stops it");
    }

    /** 1,600 mB of steam: 10 of distilled water and 800 EU, and nothing burns while the water can't leave. */
    private void water() {
        TileSoloMachine b = solo(SoloKind.STEAM_TURBINE, 2);
        b.fluidIn[0] = new FluidStack(TileArcaneBoiler.steam(), 1600);
        for (int i = 0; i < 20; i++) b.work();
        boolean ok = b.fluidIn[0] == null && b.eu == 800 && b.fluidOut[0] != null && b.fluidOut[0].amount == 10;
        b.fluidIn[0] = new FluidStack(TileArcaneBoiler.steam(), 1600);
        b.fluidOut[0].amount = b.fluidCap();
        for (int i = 0; i < 20; i++) b.work();
        check(ok && b.fluidIn[0].amount == 1600 && b.eu == 800 && b.status == TileRecipeMachine.FULL, "1,600 steam gives 800 EU and 10 distilled water; with no room for water no steam goes (" + (int) b.eu + " EU)");
    }

    private IGregTechTileEntity cable(OrePrefixes p, Materials m) {
        IGregTechTileEntity c = t.place(GTOreDictUnificator.get(p, m, 1), x, z - 1);
        MetaPipeEntity e = (MetaPipeEntity) c.getMetaTileEntity();
        e.connect(ForgeDirection.SOUTH);
        e.connect(ForgeDirection.NORTH);
        return c;
    }

    private void cables() {
        String s = "";
        OrePrefixes[] sizes = { OrePrefixes.cableGt01, OrePrefixes.cableGt02, OrePrefixes.cableGt04 };
        long[] got = new long[3];
        for (int i = 0; i < 3; i++) {
            TileSoloMachine b = solo(SoloKind.COMBUSTION, 1), sink = ready(t.machine(SoloKind.ACCUMULATOR, x, z - 2), 1);
            sink.facing = 2;
            IGregTechTileEntity c = cable(sizes[i], Materials.Tin);
            long amps = ((gregtech.api.metatileentity.implementations.MTECable) c.getMetaTileEntity()).mAmperage;
            for (int q = 0; q < 3; q++) ((net.minecraft.tileentity.TileEntity) c).updateEntity();
            b.eu = 32 * 4;
            b.fluidIn[0] = null;
            b.work();
            got[i] = b.ledger().sent;
            if (got[i] != 32 * Math.min(4, amps) || sink.eu <= 0 || sink.eu > got[i] || w.getTileEntity(x, y, z - 1) != c) s += amps + " A: sent " + got[i] + ", arrived " + sink.eu + "; ";
            t.clear();
        }
        check(s.isEmpty(), "through GregTech's cables it sends what the cable's amps allow, up to 4, and none burns (" + Arrays.toString(got) + " EU; " + s + ")");
        TileSoloMachine b = solo(SoloKind.COMBUSTION, 3);
        IGregTechTileEntity c = cable(OrePrefixes.cableGt04, Materials.Tin);
        b.eu = 4096;
        b.work();
        check(b.ledger().sent == 0 && b.eu == 4096 && w.getTileEntity(x, y, z - 1) == c, "512 volts never go into a tin cable");
    }

    private void transformer() {
        TileSoloMachine b = solo(SoloKind.TRANSFORMER, 3), sink = ready(t.machine(SoloKind.ACCUMULATOR, x, z - 1), 2);
        long over = b.injectEnergyUnits(ForgeDirection.UP, 2048, 1), front = b.injectEnergyUnits(ForgeDirection.NORTH, 512, 1);
        long in = b.injectEnergyUnits(ForgeDirection.UP, 512, 9), again = b.injectEnergyUnits(ForgeDirection.DOWN, 512, 1);
        b.work();
        boolean down = over == 0 && front == 0 && in == 4 && again == 0 && sink.eu == 2048 && b.eu == 0;
        w.setBlockToAir(x, y, z - 1);
        b = solo(SoloKind.TRANSFORMER, 3);
        b.mode = 1;
        b.ampTick = -1; // the same tick, but a tick of its own
        sink = ready(t.machine(SoloKind.ACCUMULATOR, x, z - 1), 3);
        over = b.injectEnergyUnits(ForgeDirection.UP, 512, 1);
        in = b.injectEnergyUnits(ForgeDirection.UP, 128, 40);
        b.work();
        check(down && over == 0 && in == 16 && sink.eu == 2048 && b.eu == 0, "the Transformer: 4 amps of HV become 16 of MV, 16 of MV become 4 of HV, none lost, nothing over its voltage or by its front (" + down + ", " + in + ", " + sink.eu + ")");
    }

    private void transformerHalf() {
        TileSoloMachine b = solo(SoloKind.TRANSFORMER, 3);
        b.mode = 5;
        TileSoloMachine sink = ready(t.machine(SoloKind.ACCUMULATOR, x + 1, z), 2);
        sink.ampTick = Long.MIN_VALUE;
        long back = b.injectEnergyUnits(ForgeDirection.UP, 512, 3);
        long front = b.injectEnergyUnits(ForgeDirection.NORTH, 512, 8);
        NBTTagCompound n = new NBTTagCompound();
        b.writeToNBT(n);
        b.readFromNBT(n);
        long again = b.injectEnergyUnits(ForgeDirection.NORTH, 512, 1);
        b.mode = 1;
        b.work();
        check(b.eu == 1024 && sink.eu == 0, "Transformer switched to front out sends nothing to its side");
        b.mode = 5;
        if (b.dryFlow != null) b.dryFlow.sentTick = Long.MIN_VALUE; // a tick later
        b.work();
        check(back == 0 && front == 2 && again == 0 && b.eu == 0 && sink.eu == 1024,
            "Half front in keeps the 2:8 limit through reload and outputs to a side");
    }

    /** 2.30.0: with nobody to take it, they fill a store of millions, say so, and hand it on once the steam is gone. */
    private void stores() {
        String s = "";
        Object[][] all = { { SoloKind.STEAM_TURBINE, 8192, 1 }, { SoloKind.COMBUSTION, 8192, 3 }, { SoloKind.GAS_TURBINE, 8192, 3 }, { SoloKind.SEMIFLUID, 8192, 3 }, { SoloKind.ACCUMULATOR, 32768, 3 }, { SoloKind.PLASMA_GENERATOR, 8192, 5 } };
        for (Object[] a : all) {
            TileSoloMachine b = solo((SoloKind) a[0], (Integer) a[2]);
            if (b.euCap() != (double) b.volts() * (Integer) a[1]) s += a[0] + " holds " + b.euCap() + "; ";
        }
        for (int level = 0; level < 4; level += 3) {
            TileSoloMachine b = solo(SoloKind.STEAM_TURBINE, 3);
            Fluid steam = TileArcaneBoiler.steam();
            long ticks = 0, mb = 0;
            b.status = TileRecipeMachine.IDLE; // the same tile as before
            for (; ticks < 5000 && b.status != TileRecipeMachine.FULL; ticks++) {
                b.fluidIn[0] = new FluidStack(steam, b.fluidCap());
                Arrays.fill(b.fluidOut, null);
                b.overclock = level;
                b.charge = level > 0 ? 1000 : 0;
                b.work();
                mb += b.fluidCap() - (b.fluidIn[0] == null ? 0 : b.fluidIn[0].amount);
            }
            double due = mb * .5 * (1 + level);
            if (b.euCap() - b.eu > 8 || b.eu > b.euCap() || Math.abs(due - b.eu) > b.volts() * 16 || !PowerRules.brimming(b.kind(), b.status, b.eu, b.euCap()))
                s += "x" + (level + 1) + ": " + (long) b.eu + " of " + (long) b.euCap() + " from " + mb + " mB in " + ticks + " ticks, status " + b.status + "; ";
            // Nothing burns now
            b.fluidIn[0] = new FluidStack(steam, 64_000);
            double magic = b.charge;
            for (int i = 0; i < 100; i++) b.work();
            if (b.fluidIn[0].amount != 64_000 || b.charge != magic) s += "x" + (level + 1) + " burns on when full; ";
            // Saved, and as it was
            NBTTagCompound n = new NBTTagCompound();
            b.writeToNBT(n);
            TileSoloMachine c = new TileSoloMachine();
            c.readFromNBT(n);
            if (c.eu != b.eu) s += "saved " + c.eu + "; ";
        }
        check(s.isEmpty(), "generators and the Battery Buffer hold thousands of ticks of power, burn nothing once full, and say Power full (" + s + ")");
    }

    /** 2.30.0: a small generator's power leaves on the side where something takes it. */
    private void anySide() {
        String s = "";
        TileSoloMachine b = solo(SoloKind.STEAM_TURBINE, 3);
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            int px = x + d.offsetX, py = b.yCoord + d.offsetY, pz = z + d.offsetZ;
            net.minecraft.block.Block was = w.getBlock(px, py, pz);
            w.setBlock(px, py, pz, com.valier.tweaks.ModBlocks.gridPlug, 2, 3);
            net.minecraft.tileentity.TileEntity plug = w.getTileEntity(px, py, pz);
            com.valier.tweaks.grid.PowerTag.plugged(plug, "selftest", "any side");
            b.eu = 100_000;
            for (int i = 0; i < 25; i++) {
                b.clock++;
                b.work();
            }
            long in = com.valier.tweaks.grid.PowerTag.plugged(plug, "selftest", "any side");
            if (in <= 0 || in + (long) b.eu != 100_000 || !b.outputsEnergyTo(d)) s += d + ": " + in + " and " + (long) b.eu + "; ";
            w.setBlock(px, py, pz, was, 0, 3);
        }
        // A low plug takes nothing of high voltage, and nothing is lost
        w.setBlock(x + 1, b.yCoord, z, com.valier.tweaks.ModBlocks.gridPlug, 0, 3);
        net.minecraft.tileentity.TileEntity low = w.getTileEntity(x + 1, b.yCoord, z);
        com.valier.tweaks.grid.PowerTag.plugged(low, "selftest", "any side");
        b.eu = 100_000;
        for (int i = 0; i < 25; i++) {
            b.clock++;
            b.work();
        }
        if (b.eu != 100_000) s += "an LV plug took from HV; ";
        w.setBlockToAir(x + 1, b.yCoord, z);
        check(s.isEmpty(), "a small generator feeds a Grid plug on any of its six sides, every EU counted (" + s + ")");
    }

    private void tick(TileSoloMachine... all) {
        for (TileSoloMachine b : all) {
            b.clock++;
            b.ampTick = Long.MIN_VALUE;
            b.work();
        }
        com.valier.tweaks.grid.PowerTag.run(all[0].scope(), "st hall");
    }

    /** 2.30.0: power from tag to tag with no Grid block anywhere. */
    private void tagged() {
        java.util.UUID mine = new java.util.UUID(9, 230), other = new java.util.UUID(9, 231);
        TileSoloMachine gives = solo(SoloKind.STEAM_TURBINE, 3), takes = ready(t.machine(SoloKind.BENDER, x + 4, z), 2), theirs = ready(t.machine(SoloKind.BENDER, x + 8, z), 2);
        gives.owner = takes.owner = mine;
        theirs.owner = other;
        gives.eu = 1_000_000;
        for (TileSoloMachine b : new TileSoloMachine[] { gives, takes, theirs }) b.setTag(TileSoloMachine.TAG_POWER, "st hall");
        tick(gives);
        double first = takes.eu;
        long most = takes.wantedAmps() * takes.volts();
        for (int i = 0; i < 400; i++) tick(gives, takes);
        double paid = 1_000_000 - gives.eu, lost = paid - takes.eu - gives.link().kept();
        double loss = com.valier.tweaks.TweaksConfig.gridLossPercent / 100.0 * takes.eu;
        check(first > 0 && first <= most && takes.eu > takes.euCap() - takes.volts() && Math.abs(lost - loss) <= 401 && theirs.eu == 0, "power tags: a turbine fills a machine of its team with the same name and no Grid block, its amps at most, no other team's ("
            + (long) first + " of " + most + " at first, " + (long) takes.eu + " in the end, " + (long) paid + " paid, " + (long) lost + " lost, theirs " + (long) theirs.eu + ")");

        // Nobody takes: it stops at two ticks' worth, and that is kept
        takes.setTag(TileSoloMachine.TAG_POWER, "");
        double before = gives.eu + gives.link().kept();
        takes.eu = 0;
        for (int i = 0; i < 200; i++) tick(gives);
        long on = gives.link().kept();
        double held = gives.eu;
        for (int i = 0; i < 50; i++) tick(gives);
        boolean still = gives.eu == held && takes.eu == 0 && on > 0 && gives.eu + on == before;
        gives.setTag(TileSoloMachine.TAG_POWER, "");
        still &= gives.eu == before && gives.link().kept() == 0;
        gives.setTag(TileSoloMachine.TAG_POWER, "st hall");
        for (int i = 0; i < 10; i++) tick(gives);
        gives.unplug();
        NBTTagCompound n = new NBTTagCompound();
        gives.writeToNBT(n);
        TileSoloMachine again = new TileSoloMachine();
        again.readFromNBT(n);
        check(still && again.eu + again.link().kept() == before && again.tags[TileSoloMachine.TAG_POWER].equals("st hall"), "power tags: with nobody there it stops, and what is on its way is saved with it (" + on + ")");

        // The bank gives on Supply and takes else
        TileSoloMachine bank = ready(t.machine(SoloKind.ACCUMULATOR, x + 4, z), 3);
        bank.owner = mine;
        bank.setTag(TileSoloMachine.TAG_POWER, "st hall");
        gives.plug();
        for (int i = 0; i < 100; i++) tick(gives, bank);
        boolean filled = bank.eu > 0;
        gives.unplug();
        bank.mode = 2;
        bank.plug();
        bank.eu = 500_000;
        takes = ready(t.machine(SoloKind.BENDER, x, z), 2);
        takes.owner = mine;
        takes.setTag(TileSoloMachine.TAG_POWER, "st hall");
        for (int i = 0; i < 100; i++) tick(bank, takes);
        check(filled && takes.eu > 0 && bank.eu < 500_000, "power tags: a Battery Buffer is filled by its tag, and gives by it on Supply (" + filled + ", " + (long) takes.eu + ")");

        // What a tag costs: twenty full machines on one name
        com.valier.tweaks.grid.PowerTag[] l = new com.valier.tweaks.grid.PowerTag[20];
        for (int i = 0; i < l.length; i++) (l[i] = new com.valier.tweaks.grid.PowerTag(takes)).look();
        takes.eu = takes.euCap();
        long best = Long.MAX_VALUE;
        for (int r = 0; r < 60; r++) {
            long t0 = System.nanoTime();
            for (int i = 0; i < 200; i++) com.valier.tweaks.grid.PowerTag.run(takes.scope(), "st hall");
            best = Math.min(best, System.nanoTime() - t0);
        }
        for (com.valier.tweaks.grid.PowerTag p : l) p.drop();
        double each = best / 200.0 / 21 / 1000;
        check(each < .5, String.format("power tags: a full machine's costs %.3f us a tick", each));
        bank.unplug();
        takes.unplug();
        theirs.unplug();

        // Every kind that takes by a tag can, and none that could is left out
        String bad = "";
        for (SoloKind k : SoloKind.ALL) {
            int does = PowerRules.tagged(k, 0);
            TileSoloMachine b = ready(t.machine(k, x, z), 3);
            boolean in = false;
            for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) in |= b.inputEnergyFrom(d);
            boolean can = in && b.euCap() > 0;
            if (does == 1 && !can || does == 0 && can && !GridWork.managed(k) && !java.util.EnumSet.of(SoloKind.LOCKER, SoloKind.BEAM, SoloKind.TRANSFORMER, SoloKind.TESSERACT_GENERATOR).contains(k)) bad += k + " " + does + "; ";
        }
        for (GrandKind k : GrandKind.ALL) {
            int does = PowerRules.tagged(k, 0);
            w.setBlock(x, y, z, com.valier.tweaks.ModBlocks.grandMachines[k.ordinal() / GrandKind.PAGE], k.ordinal() % GrandKind.PAGE, 3);
            TileSoloMachine b = (TileSoloMachine) w.getTileEntity(x, y, z);
            if (does == 1 && k != GrandKind.LAPOTRONIC && !b.inputEnergyFrom(ForgeDirection.UP)) bad += k + " takes none; ";
        }
        check(bad.isEmpty(), "power tags: every machine that runs on EU has one that works (" + bad + ")");
    }

    /** 2.30.0: a wrench or the menu turns them; what is built stays. */
    private void turned() {
        TileSoloMachine b = solo(SoloKind.BENDER, 1);
        String s = "";
        b.facing = 2;
        for (int f : new int[] { 5, 3, 4, 2 }) if (!b.turn(-1) || b.facing != f) s += "round to " + b.facing + "; ";
        if (!b.turn(4) || b.facing != 4 || b.turn(4)) s += "to the west; ";
        if (!b.getBlockType().rotateBlock(w, x, b.yCoord, z, ForgeDirection.SOUTH) || b.facing != 3) s += "by rotateBlock; ";
        if (!"Front".equals(plain(MachineWaila.looked(3, 3))) || !"Back, front faces south".equals(plain(MachineWaila.looked(3, 2))) || !"Left side, front faces north".equals(plain(MachineWaila.looked(2, 5)))
            || MachineWaila.looked(0, 2) != null) s += plain(MachineWaila.looked(3, 3)) + ", " + plain(MachineWaila.looked(3, 2)) + ", " + plain(MachineWaila.looked(2, 5)) + "; ";
        TileSoloMachine hall = large(GrandKind.ALL[0], 3);
        hall.length = Math.max(1, hall.length);
        if (hall.turn(-1)) s += "a finished hall turned; ";
        hall.length = 0;
        if (!hall.turn(-1)) s += "an unfinished one did not; ";
        check(s.isEmpty(), "machines turn by wrench and by menu, and say which side one looks at (" + s + ")");
    }

    private static String plain(String s) {
        return s == null ? null : s.replaceAll("\u00a7.", "");
    }

    private void cells() {
        TileSoloMachine b = solo(SoloKind.ACCUMULATOR, 1);
        ItemStack cell = ItemList.Battery_RE_LV_Lithium.get(1);
        for (int i = 0; i < 9; i++) b.slots[i] = cell.copy();
        b.mode = 1;
        b.eu = 20_000;
        for (int i = 0; i < 400; i++) b.work();
        double held = 0;
        for (int i = 0; i < 9; i++) held += ElectricItem.manager.getCharge(b.slots[i]);
        boolean ok = held > 0 && Math.abs(held + b.eu - 20_000) < 1;
        b.mode = 2;
        double before = held + b.eu;
        long in = b.injectEnergyUnits(ForgeDirection.UP, 32, 1);
        for (int i = 0; i < 400; i++) b.work();
        double back = 0;
        for (int i = 0; i < 9; i++) back += ElectricItem.manager.getCharge(b.slots[i]);
        check(ok && in == 0 && back < held && Math.abs(back + b.eu - before) < 1, "the Battery Buffer fills nine cells and empties them again without losing or making EU (" + (int) held + " in cells, then " + (int) back + ")");
        ready(b, 1);
        long amps = b.injectEnergyUnits(ForgeDirection.UP, 32, 64);
        b.eu = b.euCap() - 40;
        w.getClass();
        b.ampTick = Long.MIN_VALUE;
        long last = b.injectEnergyUnits(ForgeDirection.UP, 32, 64);
        check(amps == 16 && last == 1 && b.eu <= b.euCap(), "it takes 16 amps a tick and never more than it holds (" + amps + ", " + last + ")");
    }

    private void air() {
        boolean smog = gregtech.GTMod.proxy.mPollution;
        gregtech.GTMod.proxy.mPollution = true; // the pack has it off
        try {
            smog();
        } finally {
            gregtech.GTMod.proxy.mPollution = smog;
        }
    }

    private void smog() {
        int cx = x >> 4, cz = z >> 4;
        String s = "";
        for (int tier = 1; tier <= 3; tier++) for (int level = 0; level <= 3; level += 3) {
            TileSoloMachine b = solo(SoloKind.SCRUBBER, tier);
            b.slots[0] = new ItemStack(filter(), 1, 1);
            Pollution.addPollution(w, cx, cz, 1_000_000 - Pollution.getPollution((net.minecraft.world.World) w, cx, cz));
            b.overclock = level;
            double eu = 0;
            for (int i = 0; i < 20 * 5; i++) {
                b.eu = b.euCap();
                b.charge = level > 0 ? 1000 : 0;
                b.work();
                eu += b.euCap() - b.eu;
            }
            int gone = 1_000_000 - Pollution.getPollution(w, cx, cz);
            long worn = b.slots[0] == null ? -1 : ItemAirFilter.getFilterDamage(b.slots[0]);
            int due = 5 * 4500 * tier * tier * (1 + level);
            SelfTest.log(String.format("Scrubber at %s, x%d: %,d pollution a second for %.0f EU a tick, %d filter uses in 5 s", ItemVoltageCore.NAME[tier], level + 1, gone / 5, eu / 100, worn));
            if (gone != due || worn != 5 * (1 + level) || level == 0 && eu / 100 > b.volts()) s += ItemVoltageCore.NAME[tier] + " x" + (level + 1) + ": " + gone + " of " + due + ", " + worn + "; ";
            t.clear();
        }
        // GT++'s at LV with a steel rotor and six free sides, from its own numbers
        ItemStack r = rotor(Materials.Steel);
        double eff = (50 + 10 * ((MetaGeneratedTool) r.getItem()).getToolCombatDamage(r)) * 100;
        double flow = ((MetaGeneratedTool) r.getItem()).getToolStats(r)
            .getSpeedMultiplier() * Materials.Steel.mToolSpeed * 50;
        double theirs = (long) (600 * eff) / 100000 * 6 / 100.0 * flow / 2;
        SelfTest.log(String.format("RIVAL the Scrubber at LV: 4,500 a second; GT++'s reconditioner with a large steel rotor %.0f", theirs));
        check(s.isEmpty() && theirs * 2 < 4500, "the Scrubber takes out what its page says, for less than an amp and one filter use a second, and more than GT++'s (" + s + ")");
        TileSoloMachine b = solo(SoloKind.SCRUBBER, 1);
        Pollution.addPollution(w, cx, cz, 100_000 - Pollution.getPollution(w, cx, cz));
        b.eu = b.euCap();
        b.work();
        boolean none = b.status == TileSoloMachine.FILTER;
        b.slots[0] = new ItemStack(filter(), 1, 0);
        net.minecraft.nbt.NBTTagCompound tag = new net.minecraft.nbt.NBTTagCompound();
        tag.setTag("AirFilter", new net.minecraft.nbt.NBTTagCompound());
        b.slots[0].setTagCompound(tag); // without it a new filter keeps no damage
        ItemAirFilter.setFilterDamage(b.slots[0], 49);
        for (int i = 0; i < 21; i++) b.work();
        String left = String.valueOf(b.slots[0]);
        int gone = Pollution.getPollution(w, cx, cz);
        boolean last = b.slots[0] == null && Pollution.getPollution(w, cx, cz) == 95_500;
        Pollution.addPollution(w, cx, cz, 300 - Pollution.getPollution(w, cx, cz));
        b.slots[0] = new ItemStack(filter(), 1, 0);
        for (int i = 0; i < 100; i++) b.work();
        SelfTest.log("Scrubber's last filter use left " + left + ", " + gone + " of 95,500");
        check(none && last && ItemAirFilter.getFilterDamage(b.slots[0]) == 0, "no filter, no washing; a filter's last use counts; air this clean wears none (" + none + ", " + last + ")");
        t.clear();
        b = solo(SoloKind.POLLUTION_DETECTOR, 1);
        int[] want = { 15, 15, 5, 1 };
        String got = "";
        boolean ok = true;
        Pollution.addPollution(w, cx, cz, 420_000 - Pollution.getPollution(w, cx, cz));
        for (int m = 0; m < 4; m++) {
            b.mode = m;
            for (int i = 0; i < 25; i++) b.work();
            got += b.comparator() + " ";
            ok &= b.comparator() == want[m];
        }
        Pollution.addPollution(w, cx, cz, -Pollution.getPollution(w, cx, cz));
        for (int i = 0; i < 25; i++) b.work();
        check(ok && b.comparator() == 0, "the Pollution Detector reads 420,000 as 15, 15, 5 and 1 on its four ranges, and clean air as 0 (" + got + ")");
    }

    private static net.minecraft.item.Item filter() {
        return cpw.mods.fml.common.registry.GameRegistry.findItem("miscutils", "itemAirFilter");
    }

    private void cost() {
        MachineKind[] kinds = { SoloKind.STEAM_TURBINE, SoloKind.COMBUSTION, SoloKind.GAS_TURBINE, SoloKind.SEMIFLUID, SoloKind.PLASMA_GENERATOR, SoloKind.TRANSFORMER, SoloKind.ACCUMULATOR, SoloKind.POLLUTION_DETECTOR, SoloKind.SCRUBBER, GrandKind.TEMPEST, GrandKind.STARFIRE };
        for (MachineKind k : kinds) {
            boolean big = k instanceof GrandKind;
            TileSoloMachine b = big ? large((GrandKind) k, 3) : solo((SoloKind) k, 3);
            TileSoloMachine sink = ready(t.machine(SoloKind.ACCUMULATOR, x, z - 1), 3);
            Fluid f = PowerRules.source(k) ? ((PowerWork) (big ? GrandWork.of((GrandKind) k) : SoloWork.of((SoloKind) k))).sample() : null;
            double[] us = new double[2];
            for (int busy = 0; busy < 2; busy++) {
                double[] v = new double[5];
                for (int n = -2; n < 5; n++) {
                    SoloSelfTest.fresh(b);
                    SoloSelfTest.tier(b, 3);
                    b.eu = 0;
                    if (big) b.slots[0] = rotor(Materials.TungstenSteel);
                    long t0 = System.nanoTime();
                    for (int i = 0; i < 10_000; i++) {
                        if (busy > 0) {
                            sink.eu = 0;
                            if (f != null) {
                                if (b.fluidIn[0] == null || b.fluidIn[0].amount < b.fluidCap() / 2) b.fluidIn[0] = new FluidStack(f, b.fluidCap());
                                b.fluidOut[0] = null;
                            } else if (k == SoloKind.TRANSFORMER) {
                                // The microbench iterates inside one world tick. Supply a fresh synthetic packet budget.
                                b.eu = 0;
                                b.ampTick = Long.MIN_VALUE;
                                if (b.dryFlow != null) b.dryFlow.sentTick = Long.MIN_VALUE;
                                sink.ampTick = Long.MIN_VALUE;
                                b.injectEnergyUnits(ForgeDirection.UP, b.volts(), 4);
                            } else if (PowerRules.link(k)) b.eu = b.euCap() / 2;
                            if (big && b.slots[0] == null) b.slots[0] = rotor(Materials.TungstenSteel);
                        }
                        b.updateEntity();
                    }
                    if (n >= 0) v[n] = (System.nanoTime() - t0) / 1.0e7;
                }
                Arrays.sort(v);
                us[busy] = v[2];
            }
            SelfTest.log(String.format("COST %s: %.2f microseconds a tick idle, %.2f at work", big ? ((GrandKind) k).title : ((SoloKind) k).title, us[0], us[1]));
            check(us[0] < 20 && us[1] < 20, (big ? ((GrandKind) k).title : ((SoloKind) k).title) + ": under 20 microseconds a tick");
            t.clear();
        }
    }
}
