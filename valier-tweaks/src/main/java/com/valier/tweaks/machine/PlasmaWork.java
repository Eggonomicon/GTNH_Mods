package com.valier.tweaks.machine;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.interfaces.IHeatingCoil;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.common.misc.WirelessNetworkManager;

/**
 * 2.25.0, the Astral Worldheart: GregTech's Transcendent Plasma Mixer and its Dimensionally Transcendent Plasma Forge in one.
 * It has the forge's best catalyst discount from the first recipe on, which takes that one eight hours. A batch is paid whole
 * from the team's wireless EU network if that holds enough, as the mixer's is, and from its cables while it runs otherwise.
 */
final class PlasmaWork extends GrandWork {

    static final int MIN_TIER = 11, TANKS = 20, NEED = 16;
    /** Its slots for coils and the alignment matrix. */
    static final int COIL = ComponentSlots.FIRST, MATRIX = ComponentSlots.FIRST + 1;
    static final int MIX = 0, FORGE = 1, CONVERGE = 2;
    private static final int[] LANES = { 1024, 64, 16 };
    static final double TIME = .4, POWER = .8;
    private static final String DTR = "Dtr", NET = "Net", KELVIN = "Kelvin";

    /** A forge recipe with its catalyst at half, and which of its fluids are the catalyst and the residue. */
    static final class Row {

        GTRecipe r;
        int heat, cat = -1, dtr = -1, fuel = -1;
        long full;
    }

    private static List<Row> rows;
    private static Fluid[] fuels;
    private static final long[] WORTH = { 14_514_983L, 66_768_460L, 269_326_451L, 1_073_007_393L, 4_276_767_521L };
    private static final double[] RESIDUE = { .125, .25, .5, 1, 2 };

    static ItemStack donor() {
        return MachineProfile.gregTech() && ItemList.Machine_Multi_PlasmaForge.hasBeenSet() ? ItemList.Machine_Multi_PlasmaForge.get(1) : null;
    }

    static boolean available() {
        return donor() != null && ItemList.Machine_Multi_TranscendentPlasmaMixer.hasBeenSet();
    }

    private static Fluid[] fuels() {
        if (fuels == null) fuels = new Fluid[] { Materials.ExcitedDTCC.mFluid, Materials.ExcitedDTPC.mFluid, Materials.ExcitedDTRC.mFluid, Materials.ExcitedDTEC.mFluid,
            Materials.ExcitedDTSC.mFluid };
        return fuels;
    }

    /** The forge's recipes, those of the hottest coils first. */
    static List<Row> rows() {
        if (rows != null) return rows;
        List<Row> l = new ArrayList<>();
        for (GTRecipe a : RecipeMaps.plasmaForgeRecipes.getAllRecipes()) {
            if (!a.mEnabled || a.mFakeRecipe) continue;
            Row o = new Row();
            o.r = a.copy();
            o.heat = a.mSpecialValue;
            for (int i = 0; i < o.r.mFluidInputs.length && o.cat < 0; i++) for (int k = 0; k < 5; k++)
                if (o.r.mFluidInputs[i] != null && o.r.mFluidInputs[i].getFluid() == fuels()[k]) {
                    o.cat = i;
                    o.fuel = k;
                    o.full = o.r.mFluidInputs[i].amount;
                    o.r.mFluidInputs[i] = new FluidStack(fuels()[k], (int) Math.max(1, Math.round(o.full * .5)));
                }
            for (int i = 0; i < o.r.mFluidOutputs.length; i++) if (o.r.mFluidOutputs[i] != null && o.r.mFluidOutputs[i].getFluid() == Materials.DTR.mFluid) o.dtr = i;
            l.add(o);
        }
        l.sort((a, b) -> a.heat != b.heat ? b.heat - a.heat : Integer.compare(b.r.mEUt, a.r.mEUt));
        if (MachineProfile.loaded()) rows = l;
        return l;
    }

    static int heat(ItemStack s) {
        if (s == null || s.stackSize <= 0) return 0;
        Block b = Block.getBlockFromItem(s.getItem());
        if (!(b instanceof IHeatingCoil)) return 0;
        HeatingCoilLevel l = ((IHeatingCoil) b).getCoilHeat(s.getItemDamage());
        return l == null ? 0 : (int) l.getHeat();
    }

    private static boolean matrix(ItemStack s) {
        return s != null && ItemList.Transdimensional_Alignment_Matrix.hasBeenSet() && TileMachine.same(s, ItemList.Transdimensional_Alignment_Matrix.get(1));
    }

    /** What goes in its second tray. */
    static boolean slot(int i, ItemStack s) {
        return i == COIL ? heat(s) >= 1801 : i == MATRIX && matrix(s);
    }

    /** The kelvin its coils give it. */
    static int kelvin(TileSoloMachine m) {
        ItemStack s = m.slots.length > COIL ? m.slots[COIL] : null;
        return s == null || s.stackSize < NEED ? 0 : ThermalLimit.capacity(heat(s), m.tier());
    }

    static int lanes(int mode) {
        return LANES[Math.max(0, Math.min(2, mode))];
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return mode != MIX && RecipeMaps.plasmaForgeRecipes.containsInput(s);
    }

    @Override
    boolean takes(Fluid f) {
        return RecipeMaps.transcendentPlasmaMixerRecipes.containsInput(f) || RecipeMaps.plasmaForgeRecipes.containsInput(f);
    }

    @Override
    String[] pages() {
        return new String[] { RecipeMaps.transcendentPlasmaMixerRecipes.unlocalizedName, RecipeMaps.plasmaForgeRecipes.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine m) {
        if (m.tier() < MIN_TIER) return "Core: UIV or higher";
        if (m.job != null && m.job.extra != null && m.job.extra.hasKey(NET)) return String.format("Paid %,.0f million EU from the network", m.job.extra.getDouble(NET) / 1e6);
        if (m.mode == MIX) return "Set the circuit of the plasma to mix";
        int k = kelvin(m);
        if (k == 0) return "Put 16 heating coils in the middle tray";
        if (m.mode == CONVERGE && !matrix(m.slots[MATRIX])) return "Needs an alignment matrix in the middle tray";
        return String.format("%,d K, catalyst at half", k);
    }

    /** What the team has in its wireless EU network. */
    private static double network(TileSoloMachine m) {
        return m.owner == null ? 0 : WirelessNetworkManager.getUserEU(m.owner).doubleValue();
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        if (m.tier() < MIN_TIER) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        ItemStack[] in = SteamRecipes.items(m);
        FluidStack[] fl = SteamRecipes.fluids(m);
        if (fl.length == 0) return null;
        if (m.mode == MIX) {
            for (GTRecipe r : RecipeMaps.transcendentPlasmaMixerRecipes.getAllRecipes()) {
                if (!r.mEnabled || r.mFakeRecipe || !(r.maxParallelCalculatedByInputs(1, fl, in) >= 1)) continue;
                double each = r.getMetadataOrDefault(GTRecipeConstants.EU_MULTIPLIER, 10) * (double) r.mEUt * r.mDuration * m.power();
                return go(m, r, each, Math.max(1, r.mDuration * m.time()), in, fl);
            }
            return null;
        }
        int kelvin = kelvin(m);
        if (kelvin == 0) {
            m.why = TileSoloMachine.COILS;
            return null;
        }
        if (m.mode == CONVERGE && !matrix(m.slots[MATRIX])) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        int why = 0;
        for (Row o : rows()) {
            GTRecipe r = o.r;
            if (!(r.maxParallelCalculatedByInputs(1, fl, in) >= 1)) continue;
            if (r.mEUt > m.reach() || o.heat > kelvin) {
                why = r.mEUt > m.reach() ? TileSoloMachine.BETTER_CORE : TileSoloMachine.COLD;
                continue;
            }
            int spare = kelvin - o.heat;
            double each = (double) r.mEUt * r.mDuration * m.power() * Math.pow(.95, spare / 900), ticks = r.mDuration * m.time() / Math.pow(4, spare / 1800);
            int dtr = o.dtr;
            int most = steps(m, r.mEUt), done = 0;
            if (m.mode == CONVERGE) for (int n = most; n > 0; n--) {
                GTRecipe c = converged(o, n, fl);
                if (c == null || !(c.maxParallelCalculatedByInputs(1, fl, in) >= 1)) continue;
                r = c;
                ticks /= Math.pow(4, n);
                done = n;
                break;
            }
            ticks /= 1L << most - done; // power to spare makes the others faster, for no more EU
            TileRecipeMachine.Job j = go(m, r, each, Math.max(1, ticks), in, fl);
            if (j == null) return null;
            if (dtr >= 0) j.extra.setInteger(DTR, dtr);
            j.extra.setInteger(KELVIN, o.heat);
            return j;
        }
        m.why = why;
        return null;
    }

    /** How many times over the forge would overclock a recipe on this power. */
    static int steps(TileSoloMachine m, int eut) {
        double may = m.amps() * (double) m.volts();
        int n = 0;
        while (n < 8 && eut * Math.pow(4, n + 1) <= may) n++;
        return n;
    }

    /** The recipe with what catalyst GregTech's asks for making n overclocks perfect ones, and the residue of it; null: too much. */
    static GTRecipe converged(Row o, int n, FluidStack[] fl) {
        double energy = ((1L << n) - 1) * (double) o.r.mEUt * o.r.mDuration;
        for (int k = 0; k < 5; k++) {
            if (o.cat >= 0 && k != o.fuel) continue;
            long extra = (long) (energy / WORTH[k]), need = Math.round((o.full + extra) * .5);
            double left = extra * RESIDUE[k];
            if (need < 1 || need > Integer.MAX_VALUE || left > 1e9) continue;
            boolean there = false;
            for (FluidStack f : fl) there |= f.getFluid() == fuels()[k] && f.amount >= need;
            if (!there) continue;
            GTRecipe c = o.r.copy();
            if (o.cat >= 0) c.mFluidInputs[o.cat] = new FluidStack(fuels()[k], (int) need);
            else {
                c.mFluidInputs = java.util.Arrays.copyOf(c.mFluidInputs, c.mFluidInputs.length + 1);
                c.mFluidInputs[c.mFluidInputs.length - 1] = new FluidStack(fuels()[k], (int) need);
            }
            if (o.dtr >= 0) c.mFluidOutputs[o.dtr] = new FluidStack(Materials.DTR.mFluid, c.mFluidOutputs[o.dtr].amount + (int) left);
            return c;
        }
        return null;
    }

    /** @param each EU of one recipe, all told */
    private static TileRecipeMachine.Job go(TileSoloMachine m, GTRecipe r, double each, double ticks, ItemStack[] in, FluidStack[] fl) {
        if ((m.why = SoloRecipes.refuses(m, r)) != 0) return null;
        int lanes = lanes(m.mode);
        double net = network(m);
        boolean wireless = net >= each;
        double may = m.amps() * (double) m.volts();
        int once;
        if (wireless) once = (int) Math.min(lanes, net / each);
        else if (each / ticks > may) {
            once = 1;
            ticks = each / may;
        } else once = (int) Math.min(lanes, may * ticks / each);
        // Short ones go together, one after another
        int most = (int) Math.min(100_000, once * Math.ceil(Math.max(1, TileSoloMachine.BATCH / ticks)));
        if (wireless) most = (int) Math.min(most, net / each);
        int p = (int) Math.min(most, r.maxParallelCalculatedByInputs(most, fl, in));
        while (p > 0 && !m.fits(r.mOutputs, r.mFluidOutputs, p)) p = p * 3 / 4;
        if (p < 1) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        double bill = each * p;
        if (wireless && !WirelessNetworkManager.addEUToGlobalEnergyMap(m.owner, new BigDecimal(bill).toBigInteger().negate())) {
            m.why = TileRecipeMachine.NO_POWER;
            return null;
        }
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.out = new ItemStack[r.mOutputs.length];
        j.chance = new int[j.out.length];
        for (int i = 0; i < j.out.length; i++) {
            j.out[i] = r.mOutputs[i] == null ? null : r.mOutputs[i].copy();
            j.chance[i] = r.getOutputChance(i);
        }
        j.fluid = new FluidStack[r.mFluidOutputs.length];
        for (int i = 0; i < j.fluid.length; i++) j.fluid[i] = r.mFluidOutputs[i] == null ? null : r.mFluidOutputs[i].copy();
        j.fluidChance = sure(j.fluid.length);
        j.parallel = p;
        j.total = ticks * Math.ceil(p / (double) once);
        j.power = wireless ? 0 : bill / j.total;
        j.eut = r.mEUt;
        j.extra = new NBTTagCompound();
        if (wireless) j.extra.setDouble(NET, bill);
        r.consumeInput(p, fl, in);
        tidy(m);
        m.last = r;
        return j;
    }

    /** On magic more residue is left of the catalyst: up to half as much again. */
    @Override
    void done(TileSoloMachine m, TileRecipeMachine.Job j) {
        if (j.extra == null || !j.extra.hasKey(DTR) || j.done <= 0) return;
        int i = j.extra.getInteger(DTR);
        if (i < j.fluid.length && j.fluid[i] != null) j.fluid[i].amount = (int) (j.fluid[i].amount * (1 + (j.bonus / j.done - 1) / 4));
    }

    /** For tests. */
    static BigInteger stored(java.util.UUID who) {
        return WirelessNetworkManager.getUserEU(who);
    }
}
