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
        List<Part> all = new ArrayList<>(java.util.Arrays.asList(p::rays, p::parlour, p::buck, p::seal, p::tide, p::stock, p::sieve, p::rime, p::lab, p::mill, p::ember, p::brimstone, p::carver, p::inlay, p::zephyr, p::eraser, p::aegis, p::sounder));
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

    /** Every ordinary recipe of BartWorks' HV Bio Lab. */
    private void lab() {
        int all = 0;
        double faster = 1e9, use = 0;
        String s = "";
        for (GTRecipe r : bartworks.API.recipe.BartWorksRecipeMaps.bioLabRecipes.getAllRecipes()) {
            if (r.mFakeRecipe || !r.mEnabled || r.mHidden || r.mSpecialItems != null || r.mSpecialValue != 0 || r.mInputs.length != 2 || r.mFluidInputs.length != 1 || r.mOutputs.length < 1) continue;
            all++;
            for (int level = 0; level < 4; level += 3) {
                TileSoloMachine b = solo(SoloKind.BIO_LAB, SoloSelfTest.tierFor(r));
                int most = Math.min(8, 64 / r.mInputs[1].stackSize);
                for (int i = 0; i < 2; i++) {
                    b.slots[i] = r.mInputs[i].copy();
                    b.slots[i].stackSize = most * r.mInputs[i].stackSize;
                }
                b.fluidIn[0] = r.mFluidInputs[0].copy();
                b.fluidIn[0].amount = Math.min(b.fluidCap(), 8 * r.mFluidInputs[0].amount);
                int from = b.slots[0].stackSize, ticks = finish(b, level, 40_000), made = from - (b.slots[0] == null ? 0 : b.slots[0].stackSize) - (b.job == null ? 0 : b.job.parallel);
                if (ticks < 0 || made < 1 || b.fluidIn[0] != null && b.fluidIn[0].amount % r.mFluidInputs[0].amount != 0) {
                    s += r.mOutputs[0].getDisplayName() + " x" + (level + 1) + " " + ticks + " ticks, status " + b.status + " value " + r.mSpecialValue + " EU " + r.mEUt + " of " + r.mInputs[0] + " " + r.mInputs[1] + " " + r.mFluidInputs[0].amount + r.mFluidInputs[0].getLocalizedName() + " to " + r.mOutputs.length + " " + r.mOutputs[0] + ", room " + r.getMetadata(gregtech.api.util.GTRecipeConstants.CLEANROOM) + "; ";
                    continue;
                }
                double fast = r.mDuration * (double) made / ticks, cost = eu / ((double) r.mEUt * r.mDuration * made);
                if (level == 0) {
                    faster = Math.min(faster, fast);
                    use = Math.max(use, cost);
                }
                if (fast < (level == 0 ? 2 : 7) || cost > .5) s += r.mOutputs[0].getDisplayName() + " x" + (level + 1) + String.format(" %.1f times as fast for %.0f%%; ", fast, cost * 100);
            }
        }
        TileSoloMachine b = solo(SoloKind.BIO_LAB, 3);
        long from = System.nanoTime();
        for (int i = 0; i < 100_000; i++) b.work();
        SelfTest.log(String.format("RIVAL Dewglass Lab: %d recipes, at least %.1f times as fast as BartWorks' Bio Lab, at most %.0f%% of its EU; %.2f us a tick idle", all, faster, use * 100, (System.nanoTime() - from) / 1e8));
        check(all > 0 && s.isEmpty(), "Dewglass Lab: all " + all + " ordinary recipes, at least twice as fast for half the EU, much faster on magic (" + (s.length() > 500 ? s.substring(0, 500) : s) + ")");
    }

    private static void set(Object o, String field, Object v) throws Exception {
        java.lang.reflect.Field f = ic2.core.block.kineticgenerator.tileentity.TileEntityWindKineticGenerator.class.getDeclaredField(field);
        f.setAccessible(true);
        f.set(o, v);
    }

    /** The windmill with IC2's own rotor block, in a wind of our making. */
    private void mill() throws Exception {
        TileGrandMachine m = grand(GrandKind.WINDMILL, t.bx + 16, t.bz + 10, 3, 1);
        int x = m.xCoord, y = m.yCoord + 7, z = m.zCoord;
        m.slots[TileSoloMachine.CORE] = null;
        ItemStack ore = new ItemStack(net.minecraft.init.Blocks.cobblestone, 64);
        m.slots[0] = ore.copy();
        for (int i = 0; i < 200; i++) m.updateEntity();
        check(m.length == 5 && m.job == null && m.slots[0].stackSize == 64 && m.status == TileSoloMachine.ROTOR, "Gale Mill: stands without a rotor, and waits for one (" + m.length + ", " + m.status + ")");
        t.world.setBlock(x, y, z, bartworks.common.loaders.ItemRegistry.ROTORBLOCK, 0, 3);
        bartworks.common.tileentities.classic.TileEntityRotorBlock hub = (bartworks.common.tileentities.classic.TileEntityRotorBlock) t.world.getTileEntity(x, y, z);
        hub.setFacing((short) 3);
        ItemStack sail = new ItemStack(bartworks.common.loaders.ItemRegistry.COMBINED_ROTOR);
        String s = "";
        double[] fast = new double[4], wear = new double[4], paid = new double[4];
        GTRecipe r = gregtech.api.recipe.RecipeMaps.maceratorRecipes.findRecipeQuery().items(ore.copy()).voltage(32).find();
        int[] winds = { 5, 15, 25, 35 }, lanes = { 2, 4, 8, 16 };
        int done = 0;
        for (int w = 0; w < 4; w++) for (int level = 0; level < (w == 1 ? 4 : 1); level++) {
            SoloSelfTest.fresh(m);
            m.slots[0] = ore.copy();
            hub.rotorSlot.put(sail.copy());
            hub.setActive(true);
            set(hub, "windStrength", (double) winds[w]);
            set(hub, "obstructedCrossSection", 0);
            set(hub, "crossSection", 25);
            set(hub, "rotationSpeed", 1f);
            m.overclock = level;
            int ticks = 0, grind = hub.getGrindPower();
            while (m.finished == 0 && ticks < 20_000) {
                m.charge = 1000;
                m.updateEntity();
                paid[level] += 1000 - m.charge;
                ticks++;
            }
            bartworks.common.items.ItemStonageRotors kind = (bartworks.common.items.ItemStonageRotors) sail.getItem();
            int worn = hub.rotorSlot.isEmpty() ? -1 : kind.getDamageOfStack(hub.rotorSlot.get()), used = 64 - (m.slots[0] == null ? 0 : m.slots[0].stackSize) - (m.job == null ? 0 : m.job.parallel);
            double theirs = 8.0 * r.mDuration * used / lanes[w];
            boolean strong = winds[w] > kind.getMaxWindStrength(sail);
            if (strong) {
                if (m.finished > 0) s += "runs in a wind too strong for its rotor; ";
                continue;
            }
            if (m.finished == 0 || used < 1) {
                s += "wind " + winds[w] + " x" + (level + 1) + ": status " + m.status + " " + m.kind() + ", power " + grind + "; ";
                continue;
            }
            done++;
            if (w == 1) {
                fast[level] = theirs / ticks;
                wear[level] = worn / (theirs * grind);
            }
            if (theirs / ticks < 1.9 || worn < 1 || worn > theirs * grind * .55) s += "wind " + winds[w] + " x" + (level + 1) + String.format(": %d ticks for %d, GregTech's %.0f, wear %d of %.0f; ", ticks, used, theirs, worn, theirs * grind);
        }
        SelfTest.log(String.format("RIVAL Gale Mill: %.1f times GregTech's Windmill, x4 %.1f times; wear for the same work %.0f%%, at x4 %.0f%%; no EU; magic at x4 %.0f", fast[0], fast[3], wear[0] * 100, wear[3] * 100, paid[3]));
        check(done >= 5 && s.isEmpty() && m.euCap() == 0 && paid[0] == 0 && paid[3] > 0 && fast[3] > 7, "Gale Mill: twice GregTech's Windmill in every wind for half the wear, eight times at x4 (" + done + " runs; " + s + ")");

        // the rotor is taken out while it works, a restart, and it goes on
        SoloSelfTest.fresh(m);
        m.slots[0] = ore.copy();
        hub.rotorSlot.put(sail.copy());
        set(hub, "windStrength", 15.0);
        for (int i = 0; i < 200 && m.job == null; i++) m.updateEntity();
        for (int i = 0; i < 5; i++) m.updateEntity();
        double at = m.job == null ? -1 : m.job.done;
        hub.rotorSlot.clear();
        for (int i = 0; i < 20; i++) m.updateEntity();
        boolean waits = m.job != null && m.job.done <= at + 1e-6 && m.status == TileSoloMachine.ROTOR;
        NBTTagCompound tag = new NBTTagCompound();
        m.writeToNBT(tag);
        m.readFromNBT(tag);
        m.check();
        hub.rotorSlot.put(sail.copy());
        for (int i = 0; i < 20_000 && m.finished == 0; i++) m.updateEntity();
        int left = m.slots[0] == null ? 0 : m.slots[0].stackSize;
        check(at > 0 && waits && m.finished > 0 && count(m, null) == 4, "Gale Mill: without its rotor it waits, over a restart too, and then makes the batch once (" + at + ", " + waits + ", " + left + " left, made " + count(m, null) + ")");
        long[] ns = new long[2];
        for (int k = 0; k < 2; k++) {
            SoloSelfTest.fresh(m);
            hub.rotorSlot.put(sail.copy());
            long from = 0;
            int n = 0;
            for (int i = 0; i < 20_000; i++) {
                if (k == 1) {
                    if (i % 200 == 0) hub.rotorSlot.put(sail.copy());
                    if (m.slots[0] == null) m.slots[0] = ore.copy();
                    for (int o = 0; o < TileRecipeMachine.OUT; o++) m.slots[TileRecipeMachine.IN + o] = null;
                }
                from = System.nanoTime();
                m.updateEntity();
                ns[k] += System.nanoTime() - from;
                n++;
            }
            ns[k] /= n;
        }
        SelfTest.log(String.format("TPS Gale Mill: %.2f us a tick empty, %.2f us grinding", ns[0] / 1000.0, ns[1] / 1000.0));
        t.world.setBlockToAir(x, y, z);
    }

    // ---- the kitchen ---------------------------------------------------------------------------------------------------------

    private void rays() {
        TileSoloMachine b = solo(SoloKind.RAY_OVEN, 1);
        int ran = 0, wrong = 0, left = 0;
        String s = "";
        // GregTech's microwave has no list: it asks the furnace's recipes each time
        for (Object in0 : net.minecraft.item.crafting.FurnaceRecipes.smelting().getSmeltingList().keySet()) {
            ItemStack one = ((ItemStack) in0).copy();
            one.stackSize = 1;
            if (one.getItemDamage() == 32767) one.setItemDamage(0);
            GTRecipe r = SteamRecipes.find(RecipeMaps.microwaveRecipes, new ItemStack[] { one }, new net.minecraftforge.fluids.FluidStack[0], 32, null);
            if (r == null || r.mInputs.length != 1 || r.mInputs[0] == null || r.mOutputs.length == 0 || r.mOutputs[0] == null || ran + left > 400) continue;
            solo(SoloKind.RAY_OVEN, 1);
            b = (TileSoloMachine) t.world.getTileEntity(t.bx + 12, t.y, t.bz + 12);
            b.slots[0] = one.copy();
            b.slots[0].stackSize = Math.min(8, one.getMaxStackSize());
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
        TileSoloMachine[] out = { sink(1, 0, 1, 5), sink(-1, 0, 1, 4) };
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
        TileSoloMachine[] low = { sink(0, 1, 1, 3), sink(1, 0, 1, 5), sink(-1, 0, 1, 4) };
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

    // ---- items and heat ------------------------------------------------------------------------------------------------------

    private static int at(TileSoloMachine b, int slot) {
        return b.slots[slot] == null ? 0 : b.slots[slot].stackSize;
    }

    /** The router faces north, a furnace right behind it, both in one chunk. */
    private void stock() {
        int x = t.bx + 12, z = t.bz + 12;
        while ((z & 15) > 12) z--;
        TileSoloMachine b = t.machine(SoloKind.ITEM_ROUTER, x, z), f = t.machine(SoloKind.FURNACE, x, z + 1);
        SoloSelfTest.fresh(b);
        SoloSelfTest.fresh(f);
        b.owner = f.owner = SoloSelfTest.OWNER;
        b.facing = f.facing = 2;
        b.check();
        f.check();
        net.minecraft.item.Item[] of = { Items.potato, Items.porkchop, Items.beef, Items.chicken };
        RoutingWork.Plan plan = b.routing = new RoutingWork.Plan();
        for (int i = 0; i < 4; i++) plan.keys[i] = new ItemStack(of[i], 4);
        boolean shut = b.wants(new ItemStack(Items.apple)) == 0 && b.wants(new ItemStack(of[0])) == 1 && !b.valid(1, new ItemStack(of[0])) && b.valid(1, new ItemStack(of[1]));
        b.slots[0] = new ItemStack(of[0], 4);
        b.changed = true;
        b.work();
        boolean first = at(f, 0) == 4 && b.slots[0] == null;
        b.slots[0] = new ItemStack(of[0], 4);
        b.changed = true;
        for (int i = 0; i < 30; i++) b.work();
        boolean waits = at(f, 0) == 4 && at(b, 0) == 4;
        f.slots[0].stackSize = 2;
        for (int i = 0; i < 130; i++) b.work();
        boolean tops = at(f, 0) == 4 && at(b, 0) == 2;
        java.util.Arrays.fill(f.slots, 0, 9, null);
        for (int i = 0; i < 4; i++) b.slots[i] = new ItemStack(of[i], 4);
        b.overclock = 3;
        b.charge = 100;
        b.changed = true;
        b.work();
        double paid = 100 - b.charge;
        int moved = at(f, 0) + at(f, 1) + at(f, 2) + at(f, 3);
        NBTTagCompound n = new NBTTagCompound();
        b.writeToNBT(n);
        TileSoloMachine c = new TileSoloMachine();
        c.readFromNBT(n);
        boolean kept = c.routing != null && c.routing.keys[3] != null && c.routing.keys[3].stackSize == 4 && c.routing.cursor == b.routing.cursor;
        java.util.Arrays.fill(f.slots, 0, 9, null);
        for (int i = 0; i < 4; i++) b.slots[i] = new ItemStack(of[i], 4);
        f.owner = new java.util.UUID(7, 7);
        b.changed = true;
        for (int i = 0; i < 25; i++) b.work();
        boolean foreign = at(f, 0) == 0 && at(b, 0) == 4;
        java.util.Arrays.fill(b.slots, 0, 9, null);
        long from = System.nanoTime();
        for (int i = 0; i < 100_000; i++) b.work();
        double idle = (System.nanoTime() - from) / 1e8;
        SelfTest.log(String.format("TPS Stock Regulator: %.2f us a tick idle", idle));
        check(shut && first && waits && tops, "Stock Regulator: only its samples go in; it fills the furnace to 4 potatoes, waits, and brings back just the 2 taken (" + shut + first + waits + tops + ")");
        check(moved == 16 && Math.abs(paid - b.drain(3)) < 1e-6 && kept, "Stock Regulator at x4: four kinds in one tick for " + paid + " magic; its settings survive a save (" + moved + ", " + kept + ")");
        check(foreign, "Stock Regulator: another player's machine gets nothing");
    }

    private void sieve() {
        TileSoloMachine b = solo(SoloKind.RECIPE_FILTER, 0);
        b.owner = SoloSelfTest.OWNER;
        ItemStack yes = new ItemStack(net.minecraft.init.Blocks.cobblestone, 8), no = new ItemStack(Items.saddle);
        boolean unset = b.wants(yes) == 0;
        b.routing = new RoutingWork.Plan();
        b.routing.keys[0] = ItemList.Machine_LV_Macerator.get(1);
        boolean allow = b.wants(yes) != 0 && b.wants(no) == 0;
        b.slots[0] = yes.copy();
        b.changed = true;
        b.work();
        boolean out = at(b, 0) == 0 && count(b, yes) == 8;
        b.mode = 1;
        boolean deny = b.wants(yes) == 0 && b.wants(no) != 0;
        ItemStack named = yes.copy();
        named.setStackDisplayName("x");
        b.mode = 0;
        boolean plain = b.wants(named) == 0;
        b.mode = 2;
        boolean tagged = b.wants(named) != 0;
        b.routing.map = null;
        b.routing.keys[0] = new ItemStack(Items.stick);
        b.mode = 1;
        boolean closed = b.wants(yes) == 0 && b.wants(no) == 0;
        check(unset && allow && out && deny && plain && tagged && closed, "Recipe Sieve: a macerator's inputs pass, others don't, Deny turns it round, named items only with + NBT, and without a machine nothing passes ("
            + unset + allow + out + deny + plain + tagged + closed + ")");
    }

    private TileGrandMachine grand(GrandKind k, int x, int z, int facing, int tier) {
        MachineShots.grand(t.world, x, t.y, z, k, facing, true);
        TileGrandMachine m = (TileGrandMachine) t.world.getTileEntity(x, t.y, z);
        SoloSelfTest.fresh(m);
        m.owner = SoloSelfTest.OWNER;
        m.own = new NBTTagCompound();
        SoloSelfTest.tier(m, tier);
        m.check();
        return m;
    }

    /** A job in the PCB factory with the tower at its front: how much faster, what the tower pays. */
    private void rime() {
        int x = t.bx + 16, z = t.bz + 10;
        TileGrandMachine pcb = grand(GrandKind.PCB, x, z + 8, 2, 8), tower = grand(GrandKind.COOLING, x, z, 3, 8);
        double[] speed = new double[5], used = new double[5], fee = new double[5];
        net.minecraftforge.fluids.FluidStack water = gregtech.api.util.GTModHandler.getDistilledWater(1000), cold = Materials.SuperCoolant.getFluid(1000);
        for (int i = 0; i < 5; i++) { // none, water, super coolant, that at x4, another's tower
            SoloSelfTest.fresh(tower);
            tower.own = new NBTTagCompound();
            SoloSelfTest.tier(tower, 8);
            tower.fluidIn[0] = i == 0 ? null : i == 1 ? water.copy() : cold.copy();
            tower.owner = i == 4 ? new java.util.UUID(7, 7) : SoloSelfTest.OWNER;
            tower.overclock = i == 3 ? 3 : 0;
            tower.charge = 10_000;
            pcb.cooling = null;
            pcb.job = new TileRecipeMachine.Job();
            for (int k = 0; k < 40; k++) {
                tower.own.removeTag("PcbCoolingPulse"); // a tick of its own
                speed[i] += CoolingWork.cool(pcb, 1, 1) / 40;
            }
            used[i] = tower.fluidIn[0] == null ? 0 : 1000 - tower.fluidIn[0].amount;
            fee[i] = 10_000 - tower.charge;
        }
        pcb.job = null;
        String s = pcb.length + " " + tower.length + " speed " + java.util.Arrays.toString(speed) + " mB " + java.util.Arrays.toString(used) + " magic " + java.util.Arrays.toString(fee);
        check(Math.abs(speed[0] - 1) < 1e-6 && Math.abs(speed[1] - 1.15) < 1e-6 && Math.abs(speed[2] - 1.25) < 1e-6 && Math.abs(speed[3] - 2) < 1e-6 && Math.abs(speed[4] - 1) < 1e-6 && used[1] == 20 && used[2] == 20 && used[4] == 0
            && fee[1] == 0 && Math.abs(fee[3] - 40 * tower.drain(3)) < 1e-6,
            "Rime Condenser: water makes the PCB factory 15% faster, super coolant 25%, at x4 twice as fast, 10 mB a second; another's tower does nothing (" + s + ")");
        tower.owner = SoloSelfTest.OWNER;
        SoloSelfTest.fresh(tower);
        long from = System.nanoTime();
        for (int i = 0; i < 100_000; i++) tower.work();
        SelfTest.log(String.format("TPS Rime Condenser: %.2f us a tick idle", (System.nanoTime() - from) / 1e8));
    }

    private void ember() {
        TileGrandMachine m = grand(GrandKind.EXTREME, t.bx + 16, t.bz + 16, 3, 8);
        int ran = 0;
        String s = "";
        net.minecraftforge.fluids.FluidStack water = gregtech.api.util.GTModHandler.getDistilledWater(1);
        long nanos = 0;
        for (GTRecipe r0 : goodgenerator.api.recipe.GoodGeneratorRecipeMaps.extremeHeatExchangerFuels.getAllRecipes()) {
            goodgenerator.api.recipe.ExtremeHeatExchangerRecipe r = (goodgenerator.api.recipe.ExtremeHeatExchangerRecipe) r0;
            int hot = r.getMaxHotFluidConsume();
            SoloSelfTest.fresh(m);
            m.own = new NBTTagCompound();
            SoloSelfTest.tier(m, 8);
            if (hot > m.fluidCap()) continue;
            m.fluidIn[0] = r.mFluidInputs[0].copy();
            m.fluidIn[0].amount = hot;
            m.fluidIn[1] = water.copy();
            m.fluidIn[1].amount = m.fluidCap();
            m.changed = true;
            long from = System.nanoTime();
            ExtremeWork w = (ExtremeWork) GrandWork.of(m.kind());
            w.tick(m);
            nanos += System.nanoTime() - from;
            long steam = 0, back = 0, wet = m.fluidCap() - (m.fluidIn[1] == null ? 0 : m.fluidIn[1].amount), fed = hot - (m.fluidIn[0] == null ? 0 : m.fluidIn[0].amount);
            for (net.minecraftforge.fluids.FluidStack f : m.fluidOut) if (f != null) {
                if (f.isFluidEqual(r.mFluidOutputs[2])) back += f.amount;
                else steam += f.amount;
            }
            if (fed <= 0 || back != fed || steam <= 0) {
                s += r.mFluidInputs[0].getLocalizedName() + " " + fed + " in, " + back + " back, " + steam + " steam, status " + m.status + "; ";
                continue;
            }
            ran++;
            if (ran <= 5) SelfTest.log("RIVAL Emberfall Exchanger, " + r.mFluidInputs[0].getLocalizedName() + ": " + fed + " mB and " + wet + " water give " + steam + " " + (m.fluidOut[1] == null ? "" : m.fluidOut[1].getLocalizedName()) + " every 10 ticks; GregTech's gives 10/11 of it in 20");
        }
        check(ran > 100 && s.isEmpty(), "Emberfall Exchanger: all " + ran + " hot fluids give back as much cold and their steam in half GregTech's time (" + cut(s) + ")");
        SelfTest.log(String.format("TPS Emberfall Exchanger: %.2f us a conversion", nanos / 1000.0 / Math.max(1, ran)));
        // hot coolant, the quest's own numbers; then x4, a full outlet, no water
        long[] made = new long[2];
        double fee = 0;
        for (int level = 0; level < 4; level += 3) {
            SoloSelfTest.fresh(m);
            m.own = new NBTTagCompound();
            SoloSelfTest.tier(m, 8);
            m.overclock = level;
            m.charge = 100_000;
            m.fluidIn[0] = net.minecraftforge.fluids.FluidRegistry.getFluidStack("ic2hotcoolant", 128_000 * 4);
            m.fluidIn[1] = water.copy();
            m.fluidIn[1].amount = 160_000 * 4;
            int doses = 0;
            for (int i = 0; i < 10; i++) {
                m.changed = true;
                long until = m.own.getLong("HeatSettles") - t.world.getTotalWorldTime();
                m.own.setLong("HeatSettles", t.world.getTotalWorldTime() + Math.max(0, until - 1)); // a tick later
                int had = m.fluidIn[0] == null ? 0 : m.fluidIn[0].amount;
                GrandWork.of(m.kind()).tick(m);
                if (had != (m.fluidIn[0] == null ? 0 : m.fluidIn[0].amount)) doses++;
            }
            for (net.minecraftforge.fluids.FluidStack f : m.fluidOut) if (f != null && !"ic2coolant".equals(f.getFluid().getName())) made[level / 3] += f.amount;
            if (level == 0) check(doses == 1 && made[0] == 28_160_000L, "Emberfall lesson: 128,000 hot coolant and 160,000 distilled water give 28,160,000 steam, once in ten ticks (" + made[0] + ", " + doses + ")");
            else fee = 100_000 - m.charge;
            if (level == 3) check(doses == 4 || doses == 2 && m.status == TileRecipeMachine.FULL, "Emberfall at x4: up to four conversions in ten ticks, waiting for room for the steam (" + doses + ", " + made[1] + " steam, " + fee + " magic, status " + m.status + ")");
        }
        SoloSelfTest.fresh(m);
        SoloSelfTest.tier(m, 8);
        m.own = new NBTTagCompound();
        m.charge = 0;
        m.fluidIn[0] = net.minecraftforge.fluids.FluidRegistry.getFluidStack("ic2hotcoolant", 128_000);
        m.changed = true;
        GrandWork.of(m.kind()).tick(m);
        boolean dry = m.fluidIn[0].amount == 128_000 && m.status != TileRecipeMachine.RUNNING;
        m.fluidIn[1] = water.copy();
        m.fluidIn[1].amount = 160_000;
        for (int i = 0; i < m.fluidOut.length; i++) m.fluidOut[i] = new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.LAVA, m.fluidCap());
        m.changed = true;
        GrandWork.of(m.kind()).tick(m);
        check(dry && m.fluidIn[0].amount == 128_000 && m.fluidIn[1].amount == 160_000 && m.status == TileRecipeMachine.FULL, "Emberfall Exchanger: without water or room it takes nothing (" + dry + ", status " + m.status + ")");
    }

    private void carver() throws Exception {
        ItemStack stone = new ItemStack(net.minecraft.init.Blocks.stonebrick, 8);
        List<ItemStack> looks = new ArrayList<>();
        for (Object o : FinishWork.group(stone)) if (o instanceof ItemStack && !((ItemStack) o).isItemEqual(stone)) looks.add((ItemStack) o);
        TileSoloMachine b = solo(SoloKind.AUTO_CHISEL, 1);
        ItemStack want = looks.isEmpty() ? null : looks.get(looks.size() - 1).copy();
        if (want != null) want.stackSize = 1;
        b.filter[0] = want;
        b.slots[0] = stone.copy();
        int n = finish(b, 0, 2000), made = want == null ? 0 : count(b, want);
        double paid = eu;
        boolean one = n > 0 && n <= 66 && made == 8 && at(b, 0) == 0 && Math.abs(paid - 2048) < 40 && b.filter[0] != null && b.filter[0].stackSize == 1;
        b = solo(SoloKind.AUTO_CHISEL, 1);
        b.filter[0] = want;
        b.slots[0] = stone.copy();
        int four = finish(b, 3, 2000), again = want == null ? 0 : count(b, want);
        double cheap = eu;
        // a look from another group, two samples, no sample
        b = solo(SoloKind.AUTO_CHISEL, 1);
        b.slots[0] = stone.copy();
        b.filter[0] = new ItemStack(net.minecraft.init.Blocks.planks);
        boolean foreign = finish(b, 0, 300) < 0 && at(b, 0) == 8;
        b.filter[0] = want;
        b.filter[1] = looks.isEmpty() ? null : looks.get(0).copy();
        b.changed = true;
        boolean two = finish(b, 0, 300) < 0 && at(b, 0) == 8;
        b.filter[0] = b.filter[1] = null;
        b.changed = true;
        boolean any = finish(b, 0, 300) > 0 && count(b, null) == 8;
        SelfTest.log(String.format("RIVAL Glyph Carver at LV: 8 blocks in %d ticks for %.0f EU, %d for %.0f at x4; GregTech's in 160 for 2560 (%d looks)", n, paid, four, cheap, looks.size()));
        check(one && again == 8 && four > 0 && four <= n / 3 && cheap <= paid * 1.01 && foreign && two && any, "Glyph Carver: 8 stone bricks into the look in its ghost slot, over twice GregTech's speed for 20% less EU, faster still on magic for no more; a look from another block or two of them: nothing used; none: the first there is ("
            + one + again + four + foreign + two + any + ")");
    }

    private void inlay() {
        ItemStack drawer = null;
        for (Object o : net.minecraft.item.Item.itemRegistry) {
            ItemStack s = new ItemStack((net.minecraft.item.Item) o);
            if (drawer == null && FinishWork.slot(0, s)) drawer = s;
        }
        if (drawer == null) {
            check(false, "Inlay Bench: there is a custom drawer");
            return;
        }
        ItemStack side = new ItemStack(net.minecraft.init.Blocks.stone, 8), trim = new ItemStack(net.minecraft.init.Blocks.planks, 8), front = new ItemStack(net.minecraft.init.Blocks.stonebrick, 8);
        drawer.stackSize = 8;
        String s = "";
        double[] paid = new double[2];
        int[] n = new int[2];
        for (int i = 0; i < 2; i++) {
            TileSoloMachine b = solo(SoloKind.DRAWER_FRAMER, 1);
            b.slots[0] = drawer.copy();
            b.slots[1] = side.copy();
            b.slots[2] = trim.copy();
            b.slots[3] = front.copy();
            n[i] = finish(b, i * 3, 2000);
            paid[i] = eu;
            int made = 0;
            for (int k = TileRecipeMachine.IN; k < TileRecipeMachine.IN + TileRecipeMachine.OUT; k++) {
                ItemStack o = b.slots[k];
                if (o == null || o.getItem() != drawer.getItem() || !o.hasTagCompound()) continue;
                ItemStack a = ItemStack.loadItemStackFromNBT(o.getTagCompound().getCompoundTag("MatS")), c = ItemStack.loadItemStackFromNBT(o.getTagCompound().getCompoundTag("MatT")), d = ItemStack.loadItemStackFromNBT(o.getTagCompound().getCompoundTag("MatF"));
                if (a != null && c != null && d != null && a.isItemEqual(side) && c.isItemEqual(trim) && d.isItemEqual(front)) made += o.stackSize;
            }
            if (made != 8 || at(b, 0) + at(b, 1) + at(b, 2) + at(b, 3) != 0) s += made + " made at x" + (1 + i * 3) + "; ";
        }
        TileSoloMachine b = solo(SoloKind.DRAWER_FRAMER, 1);
        boolean slots = b.valid(0, drawer) && !b.valid(0, side) && b.valid(1, side) && !b.valid(1, drawer) && !b.valid(4, side) && !b.valid(2, new ItemStack(net.minecraft.init.Blocks.glass));
        b.slots[0] = drawer.copy();
        b.slots[0].stackSize = 1;
        boolean waits = finish(b, 0, 300) < 0 && at(b, 0) == 1;
        b.slots[1] = new ItemStack(net.minecraft.init.Blocks.stone);
        b.changed = true;
        boolean plain = finish(b, 0, 300) > 0 && count(b, null) == 1;
        ItemStack framed = b.slots[TileRecipeMachine.IN];
        boolean refused = framed != null && !b.valid(0, framed);
        SelfTest.log(String.format("RIVAL Inlay Bench at LV: 8 drawers in %d ticks for %.0f EU, %d for %.0f at x4; GregTech's in 160 for 4800", n[0], paid[0], n[1], paid[1]));
        check(s.isEmpty() && n[0] > 0 && n[0] <= 66 && Math.abs(paid[0] - 3840) < 70 && n[1] > 0 && n[1] <= n[0] / 3 && paid[1] <= paid[0] * 1.01 && slots && waits && plain && refused,
            "Inlay Bench: 8 drawers with side, trim and front, over twice GregTech's speed for 20% less EU, faster still on magic for no more; a side alone is enough, each slot takes only its own part, framed ones stay out (" + s + slots + waits + plain + refused + ")");
    }

    private void zephyr() {
        boolean smog = gregtech.GTMod.proxy.mPollution;
        gregtech.GTMod.proxy.mPollution = true; // the pack has it off
        try {
            air();
        } finally {
            gregtech.GTMod.proxy.mPollution = smog;
        }
    }

    private void air() {
        TileGrandMachine m = grand(GrandKind.AIR_FILTER, t.bx + 16, t.bz + 16, 3, 1);
        ItemStack rotor = gregtech.common.items.MetaGeneratedTool01.INSTANCE.getToolWithStats(174, 1, gregtech.api.enums.Materials.Steel, gregtech.api.enums.Materials.Steel, null);
        ItemStack clean = gregtech.api.util.GTModHandler.getModItem("dreamcraft", "AdsorptionFilter", 1);
        int cx = m.xCoord >> 4, cz = m.zCoord >> 4;
        float eff = new gregtech.api.util.TurbineStatCalculator((gregtech.api.items.MetaGeneratedTool) rotor.getItem(), rotor).getBaseEfficiency();
        int theirs = (int) (8 * (int) gregtech.api.util.GTUtility.powInt(gregtech.common.tileentities.machines.multi.MTEAirFilterBase.SCALING_FACTOR, 1) * eff
            * gregtech.common.tileentities.machines.multi.MTEAirFilterBase.GLOBAL_MULTIPLIER);
        // plain, filter, x4 and filter, too little pollution, no mufflers, a better controller without its core
        int[] cut = new int[6], state = new int[6];
        double[] eu = new double[6];
        for (int i = 0; i < 6; i++) {
            SoloSelfTest.fresh(m);
            SoloSelfTest.tier(m, 1);
            m.own = new NBTTagCompound();
            m.live = null;
            m.slots[0] = rotor.copy();
            if (i != 4) m.slots[1] = ItemList.Hatch_Muffler_LV.get(8);
            if (i == 1 || i == 2) m.slots[2] = clean == null ? null : clean.copy();
            if (i == 5) m.slots[3] = AirWork.donor(2);
            m.eu = 1000;
            m.overclock = i == 2 ? 3 : 0;
            m.charge = i == 2 ? 10_000 : 0;
            int all = i == 3 ? 9000 : 1_000_000;
            for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) gregtech.common.pollution.Pollution.addPollution(t.world, cx + a, cz + c, -gregtech.common.pollution.Pollution.getPollution(t.world, cx + a, cz + c));
            gregtech.common.pollution.Pollution.addPollution(t.world, cx, cz, all);
            GrandWork.of(m.kind()).tick(m);
            cut[i] = all - gregtech.common.pollution.Pollution.getPollution(t.world, cx, cz);
            eu[i] = 1000 - m.eu;
            state[i] = m.status;
        }
        String all = java.util.Arrays.toString(cut) + " cleaned, " + java.util.Arrays.toString(eu) + " EU, " + java.util.Arrays.toString(state);
        SelfTest.log("RIVAL Zephyr Sanctum at LV, a steel rotor and 8 mufflers: " + cut[0] + " a second, " + cut[1] + " with a filter, " + cut[2] + " at x4, for 600 EU; GregTech's " + theirs + " and " + 2 * theirs + " (" + all + ")");
        check(clean != null && cut[0] >= theirs * 4.9 && Math.abs(cut[1] - 2 * cut[0]) < 5 && Math.abs(cut[2] - 4 * cut[1]) < 9 && eu[0] == 600 && eu[1] == 600 && eu[2] == 600, "Zephyr Sanctum: 5 times GregTech's air for the same EU, twice that with a filter, four times that at x4 for no more EU");
        check(cut[3] == 0 && eu[3] == 0 && cut[4] == 0 && state[4] == TileSoloMachine.LACKS && cut[5] == 0 && state[5] == TileSoloMachine.BETTER_CORE, "Zephyr Sanctum: rests below 10,000, says what it lacks, and a better controller needs its core (" + all + ")");
        // a filter's whole life, then a blocked shaft
        SoloSelfTest.fresh(m);
        SoloSelfTest.tier(m, 1);
        m.own = new NBTTagCompound();
        m.slots[0] = rotor.copy();
        m.slots[1] = ItemList.Hatch_Muffler_LV.get(8);
        m.slots[2] = clean == null ? null : clean.copy();
        int passes = 0;
        long nanos = 0;
        while (passes < 400 && count(m, null) == 0) {
            gregtech.common.pollution.Pollution.addPollution(t.world, cx, cz, 100_000);
            m.live = null;
            m.own.removeTag("AirReady");
            m.eu = 1000;
            long from = System.nanoTime();
            GrandWork.of(m.kind()).tick(m);
            nanos += System.nanoTime() - from;
            passes++;
        }
        check(passes == 300 && m.slots[2] == null && count(m, null) == 1 && m.slots[0] != null, "Zephyr Sanctum: a filter lasts 300 seconds and comes back once, used (" + passes + ")");
        SelfTest.log(String.format("TPS Zephyr Sanctum: %.2f us a second at work", nanos / 1000.0 / Math.max(1, passes)));
        gregtech.common.pollution.Pollution.addPollution(t.world, cx, cz, -gregtech.common.pollution.Pollution.getPollution(t.world, cx, cz));
    }

    private void sounder() {
        int x = t.bx + 16, z = t.bz + 16, y = 60;
        MachineShots.solo(t.world, x, y, z, SoloKind.SEISMIC, 2);
        TileSurvey b = (TileSurvey) t.world.getTileEntity(x, y, z);
        b.owner = java.util.UUID.nameUUIDFromBytes("sounder".getBytes());
        net.minecraft.entity.player.EntityPlayer p = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(t.world);
        // a vein of ours where it has to look: every third chunk, every second column
        int cx = (x >> 4) - 1;
        while (Math.abs(cx % 3) != 1) cx++;
        int cz = (z >> 4) - 1;
        while (Math.abs(cz % 3) != 1) cz++;
        int ox = (cx << 4) + 4 + (x & 1), oz = (cz << 4) + 4 + (z & 1);
        t.world.getChunkFromChunkCoords(cx, cz);
        net.minecraft.block.Block was = t.world.getBlock(ox, 3, oz);
        int meta = t.world.getBlockMetadata(ox, 3, oz);
        ItemStack kind = null;
        for (ItemStack i : net.minecraftforge.oredict.OreDictionary.getOres("oreUranium")) if (kind == null && net.minecraft.block.Block.getBlockFromItem(i.getItem()) != net.minecraft.init.Blocks.air) {
            gregtech.common.ores.OreInfo<?> o = gregtech.common.ores.OreManager.getOreInfo(net.minecraft.block.Block.getBlockFromItem(i.getItem()), i.getItemDamage());
            if (o != null && o.isNatural) kind = i;
            if (o != null) o.close();
        }
        boolean set = kind != null && t.world.setBlock(ox, 3, oz, net.minecraft.block.Block.getBlockFromItem(kind.getItem()), kind.getItemDamage(), 2);
        SurveyWork s = new SurveyWork(b);
        int steps = 0;
        long nanos = 0, worst = 0;
        while (!s.ready() && steps < 1000) {
            if (steps == 300) s = SurveyWork.read(b, s.write()); // a restart on the way
            long from = System.nanoTime();
            s.advance(t.world, p, 1);
            from = System.nanoTime() - from;
            nanos += from;
            worst = Math.max(worst, from);
            steps++;
        }
        ItemStack stick = ItemList.Tool_DataStick.get(1), out = s.report(t.world, p, stick);
        String ores = out == null ? "" : out.getTagCompound().getString("prospection_ores");
        NBTTagCompound n = new NBTTagCompound();
        SelfTest.log(String.format("TPS Echo Sounder: a survey in %d steps, two a tick, eight at x4; %.2f us a step, the slowest %.0f us; GregTech's takes 800 ticks (%s)", steps, nanos / 1000.0 / steps, worst / 1000.0, ores.length() > 200 ? ores.substring(0, 200) : ores));
        check(set && steps == SurveyWork.TICKS && ores.contains("Uranium") && !stick.hasTagCompound(), "Echo Sounder: finds a vein, also over a restart, and writes GregTech's own report on a blank stick (" + set + ", " + steps + ", " + ores.contains("Uranium") + ")");
        t.world.setBlock(ox, 3, oz, was, meta, 2);
        b.writeToNBT(n);
        check(!n.hasKey("EVSurvey") && out != null && !SurveyWork.blank(out), "Echo Sounder: a used stick is no blank one");
        t.world.setBlockToAir(x, y, z);
    }

    private void eraser() {
        ItemStack sword = new ItemStack(Items.diamond_sword);
        sword.addEnchantment(net.minecraft.enchantment.Enchantment.sharpness, 3);
        ItemStack named = sword.copy();
        named.setStackDisplayName("Mine");
        ItemStack boots = new ItemStack(Items.leather_boots);
        ((net.minecraft.item.ItemArmor) Items.leather_boots).func_82813_b(boots, 0x123456);
        boots.setStackDisplayName("Mine");
        ItemStack undyed = TileEngraving.clean(boots, 5);
        boolean name = ItemStack.areItemStacksEqual(TileEngraving.clean(named, 0), sword), dye = undyed != null && "Mine".equals(undyed.getDisplayName()) && !((net.minecraft.item.ItemArmor) Items.leather_boots).hasColor(undyed);
        boolean nothing = TileEngraving.clean(sword, 0) == null && TileEngraving.clean(sword, 5) == null && TileEngraving.clean(new ItemStack(Items.stick), 0) == null;
        check(name && dye && nothing && named.hasDisplayName(), "Name Eraser: takes off just the name, or just the dye; the rest stays, and there may be nothing to do (" + name + dye + nothing + ")");
    }

    private void aegis() {
        ItemStack bare = ItemList.Mechanical_Chestplate.get(1), frame = null, core = null;
        gregtech.api.items.armor.MechArmorAugmentRegistries.Frames[] frames = gregtech.api.items.armor.MechArmorAugmentRegistries.Frames.values();
        gregtech.api.items.armor.MechArmorAugmentRegistries.Cores[] cores = gregtech.api.items.armor.MechArmorAugmentRegistries.Cores.values();
        String s = "";
        int fitted = 0;
        for (gregtech.api.items.armor.MechArmorAugmentRegistries.Frames f : frames) {
            frame = f.getItem(1);
            ItemStack[] one = MechInlay.plan(bare.copy(), frame.copy(), 0);
            if (one == null) {
                s += f + " doesn't fit; ";
                continue;
            }
            core = cores[cores.length - 1].getItem(1);
            ItemStack[] two = MechInlay.plan(one[0].copy(), core.copy(), 0);
            if (two == null || MechInlay.plan(two[0].copy(), null, 1) != null) {
                s += f + ": no core, or the frame came out under it; ";
                continue;
            }
            for (gregtech.api.items.armor.MechArmorAugmentRegistries.Augments a : gregtech.api.items.armor.MechArmorAugmentRegistries.Augments.values()) {
                ItemStack part = a.getItem(1);
                ItemStack[] three = part == null ? null : MechInlay.plan(two[0].copy(), part.copy(), 0);
                if (three == null) continue;
                fitted++;
                ItemStack[] back = null;
                for (int slot = 3; slot <= 22 && back == null; slot++) back = MechInlay.plan(three[0].copy(), null, slot);
                if (back == null || back[1] == null || !back[1].isItemEqual(part) || gregtech.api.items.armor.ArmorState.load(back[0].copy()).augments.size() != 0) s += a + " doesn't come out of " + f + "; ";
            }
            ItemStack[] four = MechInlay.plan(two[0].copy(), null, 2), five = four == null ? null : MechInlay.plan(four[0].copy(), null, 1);
            if (five == null || !four[1].isItemEqual(core) || !five[1].isItemEqual(frame)) s += f + " or its core doesn't come out; ";
        }
        check(s.isEmpty() && fitted > 10 && MechInlay.plan(bare.copy(), core.copy(), 0) == null && MechInlay.plan(new ItemStack(Items.iron_chestplate), frame.copy(), 0) == null,
            "Aegis Bench: " + frames.length + " frames, their cores and " + fitted + " augments go in and come out again; no core without a frame, and only mechanical armour (" + cut(s) + ")");
    }

    private void brimstone() {
        TileGrandMachine m = grand(GrandKind.THERMAL_BOILER, t.bx + 16, t.bz + 16, 3, 4);
        net.minecraftforge.fluids.FluidStack lava = new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.LAVA, 10_000), water = new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, 100_000);
        String s = "";
        long nanos = 0;
        int[] made = new int[4], fed = new int[4], wet = new int[4], metal = new int[4], worn = new int[4];
        // plain; with a filter; at x4; full
        for (int i = 0; i < 4; i++) {
            SoloSelfTest.fresh(m);
            m.own = new NBTTagCompound();
            SoloSelfTest.tier(m, 4);
            m.overclock = i == 2 ? 3 : 0;
            m.charge = i == 2 ? 10_000 : 0;
            if (i > 0) m.slots[0] = ItemList.Component_LavaFilter.get(1);
            if (i == 3) for (int k = 0; k < m.fluidOut.length; k++) m.fluidOut[k] = new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, m.fluidCap());
            for (int n = 0; n < 200; n++) {
                m.fluidIn[0] = lava.copy();
                m.fluidIn[1] = water.copy();
                if (i == 2) m.charge = 10_000;
                if (i < 3) java.util.Arrays.fill(m.fluidOut, null);
                m.own.removeTag("BoilerDue");
                m.changed = true;
                long from = System.nanoTime();
                GrandWork.of(m.kind()).tick(m);
                nanos += System.nanoTime() - from;
                fed[i] += 10_000 - m.fluidIn[0].amount;
                wet[i] += 100_000 - m.fluidIn[1].amount;
                if (i < 3) for (net.minecraftforge.fluids.FluidStack f : m.fluidOut) if (f != null && "steam".equals(f.getFluid().getName())) made[i] += f.amount;
                for (int k = TileRecipeMachine.IN; k < TileRecipeMachine.IN + TileRecipeMachine.OUT; k++) if (m.slots[k] != null) {
                    if (m.slots[k].getItem() != net.minecraft.item.Item.getItemFromBlock(net.minecraft.init.Blocks.obsidian)) metal[i] += m.slots[k].stackSize;
                    m.slots[k] = null;
                }
            }
            worn[i] = i == 0 || m.slots[0] == null ? 0 : m.slots[0].getItemDamage();
        }
        String all = java.util.Arrays.toString(fed) + " lava, " + java.util.Arrays.toString(wet) + " water, " + java.util.Arrays.toString(made) + " steam, " + java.util.Arrays.toString(metal) + " metals, " + java.util.Arrays.toString(worn) + " worn";
        SelfTest.log("Brimstone Boiler, 200 loads at EV: " + all + String.format("; %.2f us a load", nanos / 8e5));
        check(fed[0] == 800_000 && made[0] == 14_080_000 && wet[0] == 80_000 && made[2] == 4 * made[0] && wet[2] == 4 * wet[0] && fed[2] == fed[0], "Brimstone Boiler: 4 loads a second at EV, 17,600 steam from each 1,000 lava, four times that at x4 from the same lava (" + all + ")");
        check(metal[0] == 0 && metal[1] > 0 && worn[1] > 0 && worn[1] < 20 && fed[3] == 0, "Brimstone Boiler: metals only with a lava filter, which wears slowly; with full tanks it takes nothing");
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
