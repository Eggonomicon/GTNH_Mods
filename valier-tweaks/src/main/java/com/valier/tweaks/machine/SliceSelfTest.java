package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizon.cropsnh.api.ICropCard;
import com.gtnewhorizon.cropsnh.api.ICropMutation;
import com.gtnewhorizon.cropsnh.farming.SeedStats;
import com.gtnewhorizon.cropsnh.farming.registries.CropRegistry;
import com.gtnewhorizon.cropsnh.farming.registries.MutationRegistry;
import com.gtnewhorizon.cropsnh.init.CropsNHFluids;
import com.gtnewhorizon.cropsnh.utility.CropsNHUtils;
import com.valier.tweaks.SelfTest;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;

/** Part of {@code selftest soloworks}, 2.24.0: the kitchen, seed genetics and grid machines on the pack's own recipes, crops and cables. */
final class SliceSelfTest {

    private final SoloWorkSelfTest t;

    private SliceSelfTest(SoloWorkSelfTest t) {
        this.t = t;
    }

    private interface Part {

        void go() throws Exception;
    }

    static void run(SoloWorkSelfTest t) {
        SliceSelfTest p = new SliceSelfTest(t);
        List<Part> all = new ArrayList<>(java.util.Arrays.asList(p::rays, p::parlour, p::buck, p::seal, p::tide));
        if (FarmWork.available()) all.addAll(java.util.Arrays.asList(p::press, p::basin, p::stylusAndLoom));
        for (Part q : all) {
            try {
                q.go();
            } catch (Throwable e) {
                com.valier.tweaks.ValierTweaks.LOG.error("[ValierTweaks SelfTest] slices", e);
                check(false, "the newest machines ran without an exception (" + e + ")");
            }
            t.clear();
        }
    }

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    private TileSoloMachine solo(SoloKind k, int tier) {
        TileSoloMachine b = t.machine(k, t.bx + 12, t.bz + 12);
        SoloSelfTest.fresh(b);
        if (tier > 0) SoloSelfTest.tier(b, tier);
        b.ledger = null;
        b.parlour = null;
        b.gridState = null;
        b.gridBand = 0;
        b.check();
        return b;
    }

    private double eu, magic;

    /** Runs until its job is done and tells the ticks; EU and magic paid go to the fields. */
    private int finish(TileSoloMachine b, int level, int most) {
        eu = magic = 0;
        b.overclock = level;
        for (int i = 0; i < most; i++) {
            b.eu = b.euCap();
            b.charge = level > 0 ? 10_000 : 0;
            b.updateEntity();
            eu += b.euCap() - b.eu;
            magic += level > 0 ? 10_000 - b.charge : 0;
            if (b.finished > 0) return i + 1;
        }
        return -1;
    }

    private static int count(TileSoloMachine b, ItemStack like) {
        int n = 0;
        for (int i = 0; i < TileRecipeMachine.OUT; i++) {
            ItemStack s = b.slots[TileRecipeMachine.IN + i];
            if (s != null && (like == null || s.isItemEqual(like) && ItemStack.areItemStackTagsEqual(s, like))) n += s.stackSize;
        }
        return n;
    }

    // ---- the kitchen ---------------------------------------------------------------------------------------------------------

    private void rays() {
        TileSoloMachine b = solo(SoloKind.RAY_OVEN, 1);
        int ran = 0, wrong = 0, left = 0;
        String s = "";
        for (GTRecipe r : RecipeMaps.microwaveRecipes.getAllRecipes()) {
            if (r.mInputs.length != 1 || r.mInputs[0] == null) continue;
            solo(SoloKind.RAY_OVEN, 1);
            b = (TileSoloMachine) t.world.getTileEntity(t.bx + 12, t.y, t.bz + 12);
            b.slots[0] = r.mInputs[0].copy();
            b.slots[0].stackSize = Math.min(8, b.slots[0].getMaxStackSize());
            int in = b.slots[0].stackSize;
            b.changed = true;
            int ticks = finish(b, 0, 130);
            if (!KitchenWork.order(r)) {
                left++;
                if (ticks >= 0) wrong++;
                continue;
            }
            if (ticks < 0) {
                s += r.mInputs[0].getDisplayName() + "; ";
                continue;
            }
            ran++;
            int made = count(b, r.mOutputs[0]), n = made / r.mOutputs[0].stackSize;
            if (n < 1 || made % r.mOutputs[0].stackSize != 0 || in - (b.slots[0] == null ? 0 : b.slots[0].stackSize) < n || ticks > 13 * Math.max(1, n) + 2 || Math.abs(eu / n - 112) > 8) s += r.mInputs[0].getDisplayName() + " " + made + " in " + ticks + " for " + eu + "; ";
        }
        check(ran > 0 && wrong == 0 && s.isEmpty(), "Ray Oven: " + ran + " microwave recipes, 13 ticks and 112 EU a piece against 32 and 128; the " + left + " unsafe ones it leaves (" + cut(s) + ")");
        solo(SoloKind.RAY_OVEN, 1);
        b.slots[0] = new ItemStack(Items.book, 1);
        b.changed = true;
        int ticks = finish(b, 0, 130);
        check(ticks > 0 && count(b, null) == 1, "Ray Oven lesson: a book becomes the microwave's manual (" + ticks + " ticks)");
        double[] took = new double[4], cost = new double[4];
        for (int level = 0; level < 4; level++) {
            b = solo(SoloKind.RAY_OVEN, 1);
            b.slots[0] = new ItemStack(Items.potato, 8);
            b.changed = true;
            took[level] = finish(b, level, 200);
            cost[level] = eu;
        }
        SelfTest.log("Ray Oven, 8 potatoes: ticks " + java.util.Arrays.toString(took) + ", EU " + java.util.Arrays.toString(cost));
        check(took[0] < 0 || took[3] <= took[0] / 4 + 2 && cost[3] <= cost[0] / 3.5, "Ray Oven on magic: four times as fast for a quarter of the EU");
    }

    private static String cut(String s) {
        return s.length() > 700 ? s.substring(0, 700) : s;
    }

    private void parlour() {
        TileSoloMachine b = solo(SoloKind.FROST_PARLOUR, 2);
        ItemStack coin = ItemList.Credit_Greg_Gold.get(2);
        int sold = 0, first = -1, fixed = 0;
        String s = "";
        for (int order = 0; order < 12; order++) {
            for (int i = 0; i < TileRecipeMachine.OUT; i++) b.slots[TileRecipeMachine.IN + i] = null;
            b.slots[0] = coin.copy();
            b.slots[1] = null;
            b.finished = 0;
            b.changed = true;
            for (int i = 0; i < 210 && b.finished == 0; i++) {
                b.updateEntity();
                if (i == 3 && b.job == null && b.parlour != null && b.parlour.getInteger("Service") >= 0) {
                    ItemStack[] kit = { ItemList.Duct_Tape.get(1), gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.screw, Materials.Iron, 1),
                        gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.screw, Materials.Steel, 1), gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.gearGtSmall, Materials.Iron, 1),
                        gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.wireFine, Materials.Copper, 1), ItemList.Electric_Motor_LV.get(1) };
                    b.slots[1] = kit[b.parlour.getInteger("Service")];
                    b.changed = true;
                    fixed++;
                }
            }
            if (first < 0 && b.parlour != null) first = b.parlour.getInteger("Portions") + (int) b.finished;
            if (b.finished == 0) break;
            sold++;
            if (count(b, null) != 1 || b.slots[0] != null) s += "order " + order + " gave " + count(b, null) + "; ";
        }
        boolean kept = b.slots[0] != null && b.slots[0].stackSize == 2;
        NBTTagCompound n = new NBTTagCompound();
        b.writeToNBT(n);
        TileSoloMachine c = new TileSoloMachine();
        c.readFromNBT(n);
        check(sold == first && sold >= 1 && sold <= 8 && kept && s.isEmpty() && c.parlour != null && c.parlour.equals(b.parlour) && fixed <= 1,
            "Frost Parlour: two credits an order, " + sold + " orders this day of the " + first + " it had, " + fixed + " part asked for; sold out it keeps the coins, and its day survives a save (" + s + ")");
    }

    // ---- power ---------------------------------------------------------------------------------------------------------------

    private TileSoloMachine sink(int dx, int dz, int tier, int facing) {
        TileSoloMachine b = t.machine(SoloKind.ACCUMULATOR, t.bx + 12 + dx, t.bz + 12 + dz);
        SoloSelfTest.fresh(b);
        SoloSelfTest.tier(b, tier);
        b.facing = facing;
        b.eu = 0;
        return b;
    }

    /** It is fed EU volts and amps each tick for so long: {EU in, EU out, magic}. */
    private double[] feed(TileSoloMachine b, TileSoloMachine[] sinks, ForgeDirection side, long volts, long amps, int level, int ticks) {
        double in = 0, out = 0, fee = 0;
        b.eu = 0;
        b.overclock = level;
        for (TileSoloMachine q : sinks) q.eu = 0;
        for (int i = 0; i < ticks; i++) {
            t.world.setWorldTime(t.world.getWorldTime());
            b.charge = level > 0 ? 1000 : 0;
            b.ampTick = Long.MIN_VALUE;
            if (b.gridState != null) b.gridState.tick = Long.MIN_VALUE; // a tick of its own
            in += volts * b.injectEnergyUnits(side, volts, amps);
            b.work();
            fee += level > 0 ? 1000 - b.charge : 0;
            for (TileSoloMachine q : sinks) {
                q.ampTick = Long.MIN_VALUE;
                out += q.eu;
                q.eu = 0;
            }
        }
        return new double[] { in, out, fee, b.eu };
    }

    private void buck() {
        String s = "";
        TileSoloMachine b = solo(SoloKind.BUCK, 5); // faces north, fed from the south
        TileSoloMachine[] out = { sink(1, 0, 1, 4), sink(-1, 0, 1, 5) };
        for (int mode = 0; mode < 5; mode++) {
            b.mode = mode;
            b.circuit = 2; // LV
            b.gridState = null;
            double[] v = feed(b, out, ForgeDirection.SOUTH, 8192, 2, 0, 40);
            double due = 32 * (1 << mode) * 40;
            if (v[1] != due || v[0] != v[1] + v[3]) s += "mode " + mode + " " + v[0] + " in, " + v[1] + " out of " + due + "; ";
        }
        b.eu = 0;
        b.circuit = 0;
        boolean off = b.injectEnergyUnits(ForgeDirection.SOUTH, 8192, 1) == 0;
        b.circuit = 2;
        b.ampTick = Long.MIN_VALUE;
        boolean front = b.injectEnergyUnits(ForgeDirection.NORTH, 8192, 1) == 0, over = b.injectEnergyUnits(ForgeDirection.SOUTH, 32768, 1) == 0;
        SoloSelfTest.tier(b, 4);
        b.ampTick = Long.MIN_VALUE;
        boolean low = b.injectEnergyUnits(ForgeDirection.SOUTH, 2048, 1) == 0;
        check(s.isEmpty() && off && front && over && low, "Prism Buck: IV in at the back, 1 to 16 amps of LV out at its sides, none lost; circuit 0, its front, too much voltage and a core below IV take none (" + s + off + front + over + low + ")");
    }

    private void seal() {
        TileSoloMachine b = solo(SoloKind.DIODE, 1);
        TileSoloMachine[] out = { sink(0, -1, 1, 2) };
        b.mode = 1;
        b.circuit = 4;
        double[] x1 = feed(b, out, ForgeDirection.UP, 32, 64, 0, 40);
        b.gridState = null;
        double[] one = feed(b, out, ForgeDirection.UP, 32, 1, 0, 40);
        b.gridState = null;
        double[] paid = feed(b, out, ForgeDirection.UP, 32, 1, 3, 40);
        b.eu = 0;
        b.ampTick = Long.MIN_VALUE;
        boolean front = b.injectEnergyUnits(ForgeDirection.NORTH, 32, 1) == 0;
        b.circuit = 0;
        boolean shut = b.injectEnergyUnits(ForgeDirection.UP, 32, 1) == 0;
        check(x1[1] == 32 * 4 * 40 && one[1] == 32 * 40 && front && shut, "Current Seal: circuit 4 lets 4 amps through, never back in by its front, circuit 0 none (" + x1[1] + ", " + one[1] + ", " + front + shut + ")");
        check(paid[1] == 4 * one[1] && paid[0] == one[0] && paid[2] > 0, "Current Seal at x4: 1 amp becomes 4 on magic for no more EU (" + paid[1] + " from " + paid[0] + " and " + paid[2] + " magic)");
    }

    private void tide() {
        TileSoloMachine b = solo(SoloKind.WET_TRANSFORMER, 2); // MV at its front, LV elsewhere
        TileSoloMachine[] low = { sink(0, 1, 1, 3), sink(1, 0, 1, 4), sink(-1, 0, 1, 5) };
        double[] down = feed(b, low, ForgeDirection.NORTH, 128, 16, 0, 40);
        t.world.setBlockToAir(b.xCoord, b.yCoord, b.zCoord + 1);
        t.world.setBlockToAir(b.xCoord + 1, b.yCoord, b.zCoord);
        t.world.setBlockToAir(b.xCoord - 1, b.yCoord, b.zCoord);
        TileSoloMachine[] high = { sink(0, -1, 2, 2) };
        b.mode = 1;
        b.eu = 0;
        b.gridBand = 0;
        b.gridState = null;
        double[] up = feed(b, high, ForgeDirection.UP, 32, 64, 0, 40);
        boolean ok = down[0] == down[1] + down[3] && up[0] == up[1] + up[3] && down[1] >= .7 * 128 * 16 * 40 && up[1] >= .95 * 128 * 16 * 40;
        b.eu = 256;
        b.gridBand = 128;
        b.mode = 0;
        b.gridState = null;
        b.ampTick = Long.MIN_VALUE;
        double held = b.eu;
        b.work();
        check(ok && b.eu == held, "Tide Transformer: 16 amps of MV and 64 of LV into each other, none lost, and what it holds at one voltage never leaves at another (" + down[1] + " of " + down[0] + ", " + up[1] + " of " + up[0] + ")");
    }

    // ---- seeds ---------------------------------------------------------------------------------------------------------------

    private static SeedStats stats(int a, int b, int c) {
        return new SeedStats((byte) a, (byte) b, (byte) c, true);
    }

    private void press() {
        int ran = 0, asked = 0;
        String s = "";
        for (ICropCard c : CropRegistry.instance.getAllInRegistrationOrder()) {
            if (c.getCrossingThreshold() < 0) continue;
            ItemStack seed = c.getSeedItem(stats(1, 2, 3)), cat = null;
            if (seed == null) continue;
            for (ItemStack q : c.getDuplicationCatalysts()) if (q != null) {
                cat = q.copy();
                break;
            }
            asked++;
            TileSoloMachine b = solo(SoloKind.SEED_GENERATOR, 1);
            b.slots[0] = seed.copy();
            if (cat != null) b.slots[1] = cat;
            int need = com.gtnewhorizon.cropsnh.tileentity.singleblock.MTESeedGenerator.getFluidAmount((byte) 1, (byte) 2, (byte) 3, 1f);
            b.fluidIn[0] = new FluidStack(CropsNHFluids.enrichedFertilizer, need);
            b.changed = true;
            int ticks = finish(b, 0, 200);
            if (ticks > 0 && b.finished == 1 && b.slots[0] != null && b.slots[0].stackSize == 1 && b.fluidIn[0] == null && count(b, seed) == 1 && eu <= 4800 * .8) ran++;
            else s += c.getId() + " " + ticks + " " + count(b, null) + " " + Math.round(eu) + " why " + b.why + "; ";
        }
        check(asked > 50 && ran == asked, "Seed Press: " + ran + " of " + asked + " crops copied from a seed that stays, each for its fertilizer and under 80% of CropsNH's EU (" + cut(s) + ")");
    }

    private void basin() {
        int asked = 0, ran = 0, locked = 0, spent = 0;
        String s = "";
        for (ICropMutation m : MutationRegistry.instance.getDeterministicMutations()) {
            List<ICropCard> parents = new ArrayList<>(m.getParents());
            TileSoloMachine b = solo(SoloKind.CROP_BREEDER, 7);
            int i = 0;
            for (ICropCard p : parents) {
                b.slots[i] = p.getSeedItem(stats(4, 4, 4));
                i++;
            }
            for (List<ItemStack> group : m.getBreedingMachineCatalystsForNEI(true)) if (!group.isEmpty() && i < TileRecipeMachine.IN) b.slots[i++] = group.get(0).copy();
            b.fluidIn[0] = new FluidStack(CropsNHFluids.enrichedFertilizer, b.fluidCap());
            b.changed = true;
            b.updateEntity();
            if (b.job == null) {
                locked++;
                if (locked <= 6) s += m.getOutput().getId() + " why " + b.why + "; ";
                continue;
            }
            asked++;
            boolean paid = true;
            for (int k = 0; k < parents.size(); k++) paid &= b.slots[k] == null;
            if (paid) spent++;
            finish(b, 0, 4000);
            if (count(b, m.getOutput().getSeedItem(stats(4, 4, 4))) == 1) ran++;
        }
        SelfTest.log("Crossing Basin left alone: " + s);
        check(asked > 20 && ran == asked && spent == asked, "Crossing Basin at ZPM: " + ran + " of " + asked + " crossings succeed and use one of each parent; " + locked + " need what a machine can't give");
        // the odds at LV
        for (ICropMutation m : MutationRegistry.instance.getDeterministicMutations()) {
            if (m.getParentCount() != 2 || m.getBreedingMachineRecipeEUt() > 32 || !m.getBreedingMachineCatalystsForNEI(true).isEmpty()) continue;
            int tries = 0, good = 0;
            TileSoloMachine b = solo(SoloKind.CROP_BREEDER, 1);
            for (int n = 0; n < 1000; n++) {
                int i = 0;
                for (ICropCard p : m.getParents()) b.slots[i++] = p.getSeedItem(stats(1, 1, 1));
                for (int k = 0; k < TileRecipeMachine.OUT; k++) b.slots[TileRecipeMachine.IN + k] = null;
                b.fluidIn[0] = new FluidStack(CropsNHFluids.enrichedFertilizer, b.fluidCap());
                b.finished = 0;
                b.changed = true;
                b.updateEntity();
                if (b.job == null) break;
                b.job.done = b.job.total; // only the roll matters here
                b.eu = b.euCap();
                b.updateEntity();
                if (b.finished == 0) break;
                tries++;
                good += count(b, null);
            }
            check(tries == 1000 && good > 340 && good < 460, "Crossing Basin at LV: " + good + " of " + tries + " crossings to " + m.getOutput().getId() + " succeed, as CropsNH's 40%");
            return;
        }
        SelfTest.log("no crossing for LV without a catalyst");
    }

    private void stylusAndLoom() {
        ICropCard crop = null;
        for (ICropCard c : CropRegistry.instance.getAllInRegistrationOrder()) if (c.getTier() == 1 && c.getCrossingThreshold() >= 0) {
            crop = c;
            break;
        }
        ItemStack seed = crop.getSeedItem(stats(5, 2, 3));
        ItemStack[] orbs = new ItemStack[4];
        String s = "";
        for (int circuit = 1; circuit <= 4; circuit++) {
            TileSoloMachine b = solo(SoloKind.GENE_EXTRACTOR, 4);
            b.slots[0] = seed.copy();
            b.slots[1] = ItemList.Tool_DataOrb.get(1);
            b.circuit = circuit;
            b.changed = true;
            int ticks = finish(b, 0, 6000);
            orbs[circuit - 1] = b.slots[TileRecipeMachine.IN];
            if (ticks < 0 || orbs[circuit - 1] == null || b.slots[0] != null || b.slots[1] != null) s += "circuit " + circuit + " " + ticks + " why " + b.why + "; ";
            else s += "";
            SelfTest.log(String.format("Gene Stylus circuit %d: %d ticks, %,.0f EU", circuit, ticks, eu));
        }
        check(s.isEmpty(), "Gene Stylus: four seeds and four blank orbs give the four scans (" + s + ")");
        TileSoloMachine b = solo(SoloKind.CROP_SYNTH, 4);
        for (int i = 0; i < 4; i++) b.slots[3 - i] = orbs[i] == null ? null : orbs[i].copy(); // in any order
        b.fluidIn[0] = new FluidStack(Materials.UUMatter.mFluid, 1750);
        b.changed = true;
        for (int i = 0; i < 20; i++) {
            b.eu = b.euCap();
            b.updateEntity();
        }
        boolean began = b.job != null && b.fluidIn[0] == null;
        double at = b.job == null ? 0 : b.job.done;
        ItemStack out = b.slots[2];
        b.slots[2] = null;
        b.updateEntity();
        b.updateEntity();
        boolean waits = b.job != null && b.job.done == at;
        b.slots[2] = out;
        int ticks = finish(b, 0, 6000);
        int orbsLeft = 0;
        for (int i = 0; i < 4; i++) if (b.slots[i] != null) orbsLeft++;
        SelfTest.log(String.format("Seed Loom: %d more ticks, %,.0f EU", ticks, eu));
        check(began && waits && ticks > 0 && count(b, seed) == 1 && orbsLeft == 4,
            "Seed Loom: 1,750 mB of UU-Matter and the four scans give the same seed again, the orbs stay, and it waits while one is out (" + began + waits + " " + count(b, seed) + " " + orbsLeft + " why " + b.why + ")");
        check(CropsNHUtils.getSeedData(seed, false, true) != null, "the seed is a real one");
    }
}
