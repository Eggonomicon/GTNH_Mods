package com.valier.tweaks.machine;

import java.lang.reflect.Proxy;
import java.util.Collection;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.SelfTest;
import com.valier.tweaks.storage.ChannelRig;

import bartworks.API.recipe.BartWorksRecipeMaps;
import bartworks.API.enums.CircuitImprint;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.ICleanroom;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.metadata.PCBFactoryTierKey;
import gregtech.api.recipe.metadata.PCBFactoryUpgradeKey;
import gregtech.api.util.AssemblyLineUtils;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipe.RecipeAssemblyLine;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GlassTier;
import gregtech.common.WirelessComputationPacket;
import tectech.recipe.TecTechRecipeMaps.TTResearchStationALRecipe;
import tectech.recipe.TecTechRecipeMaps;

/** Part of {@code selftest soloworks}, 2.24.0: boards, circuits, assembly lines and research, beside GregTech's own. */
final class LineSelfTest {

    private final SoloWorkSelfTest t;
    private TileGrandMachine m;
    private double eu;
    private int ticks;
    private long nanos, steps;

    /** What it cost the server so far, starting jobs included. */
    private void cost() {
        SelfTest.log(String.format("TPS %s: %.2f us a tick over %d ticks at work", m.kind().title, nanos / 1000.0 / Math.max(1, steps), steps));
        nanos = steps = 0;
    }

    private LineSelfTest(SoloWorkSelfTest t) {
        this.t = t;
    }

    private static final ICleanroom CLEAN = (ICleanroom) Proxy.newProxyInstance(
        LineSelfTest.class.getClassLoader(),
        new Class<?>[] { ICleanroom.class },
        (p, q, a) -> q.getReturnType() == int.class ? (Object) 10_000 : q.getReturnType() == boolean.class ? (Object) true : null);

    static void go(SoloWorkSelfTest t) {
        LineSelfTest l = new LineSelfTest(t);
        l.boards();
        l.cost();
        t.clear();
        l.circuits();
        l.cost();
        t.clear();
        l.assembly();
        l.cost();
        t.clear();
        l.research();
        l.cost();
        t.clear();
        l.precise();
        l.cost();
    }

    /** The sockets GregTech's own blocks go in: its floor, its glass and its units. */
    private void sockets(int deck, int unit) {
        Object[] g = glass(4);
        for (int h = 0; h < 5; h++) for (int d = 0; d < 5; d++) for (int a = -4; a <= 4; a++) {
            if (h == 0 ? d == 0 || d == 4 || Math.abs(a) > 3 : h < 4 ? d % 2 == 0 || Math.abs(a) > 3 : d == 2 && Math.abs(a) < 2) continue;
            int[] o = Shape.offset(m.facing, a, h + 1, d);
            Block b = h == 0 ? GregTechAPI.sBlockCasings1 : h < 4 ? (Block) g[0] : unit == 0 ? goodgenerator.loader.Loaders.impreciseUnitCasing : goodgenerator.loader.Loaders.preciseUnitCasing;
            t.world.setBlock(m.xCoord + o[0], m.yCoord + o[1], m.zCoord + o[2], b, h == 0 ? deck : h < 4 ? (Integer) g[1] : Math.max(0, unit - 1), 2);
        }
        m.live = null;
    }

    private void precise() {
        stand(GrandKind.PRECISE, 3);
        sockets(9, 4);
        for (int mode = 0; mode < 2; mode++) {
            int all = 0, seen = 0, above = 0, wide = 0;
            double faster = 1e9, use = 0;
            String s = "";
            for (GTRecipe r : (mode == 0 ? goodgenerator.api.recipe.GoodGeneratorRecipeMaps.preciseAssemblerRecipes : RecipeMaps.assemblerRecipes).getAllRecipes()) {
                if (!r.mEnabled || r.mFakeRecipe || r.mHidden || r.mOutputs.length != 1 || r.mOutputs[0] == null || mode == 1 && (r.mInputs.length > 9 || r.mFluidInputs.length > 1 || seen++ % 25 != 0 && r.mOutputs[0].stackSize <= 9 * r.mOutputs[0].getMaxStackSize())) continue;
                if (r.mEUt > ItemVoltageCore.volts(9)) { // a UHV floor lets a better core use its own voltage
                    above++;
                    if (r.mEUt > ItemVoltageCore.volts(ItemVoltageCore.MAX)) continue;
                }
                int tier = Math.max(5, SoloSelfTest.tierFor(r)), n = 0;
                boolean room = true;
                for (ItemStack q : r.mInputs) room &= q != null && q.stackSize <= q.getMaxStackSize();
                if (!room) {
                    wide++;
                    continue;
                }
                fresh(tier);
                m.mode = mode;
                SoloSelfTest.load(m, r, 1);
                all++;
                int got = run(r.mOutputs[0], 200_000);
                double theirs = r.mDuration * (mode == 0 ? 1 : .5), raw = (double) r.mEUt * theirs;
                for (long v = Math.max(32, r.mEUt) * 4L; v <= ItemVoltageCore.volts(tier) && theirs > 1; v *= 4) theirs = Math.max(1, theirs / 2);
                boolean empty = true;
                for (int i = 0; i < TileRecipeMachine.IN; i++) empty &= m.slots[i] == null || mode == 1;
                if (theirs > 8) faster = Math.min(faster, theirs / ticks);
                use = Math.max(use, eu / raw);
                if (got != r.mOutputs[0].stackSize && r.getOutputChance(0) == 10000 || !empty || ticks > Math.max(2, theirs / 2) || eu > raw * .5) s += r.mOutputs[0].getDisplayName() + " " + got + "/" + r.mOutputs[0].stackSize + " in " + ticks + " of " + (int) theirs + String.format(", %.0f%% EU, status %d, long %d; ", eu / raw * 100, m.status, m.length);
            }
            SelfTest.log(String.format("RIVAL Prismatic Assembler, mode %d: %d recipes, at least %.1f times as fast as the Precise Auto-Assembler, at most %.0f%% of its EU; %d above UHV, %d with more than a stack", mode, all, faster, use * 100, above, wide));
            SelfTest.check(all > 5 && s.isEmpty(), "Prismatic Assembler: " + (mode == 0 ? "every precise recipe" : "a share of the assembler's recipes") + ", at least twice as fast for half the EU (" + all + "; " + (s.length() > 700 ? s.substring(0, 700) : s) + ")");
        }
        // the lesson's micro heater, a unit too many taken out, and a restart
        GTRecipe heater = null;
        for (GTRecipe r : goodgenerator.api.recipe.GoodGeneratorRecipeMaps.preciseAssemblerRecipes.getAllRecipes()) if (heater == null && r.mSpecialValue <= 1 && r.mEUt <= 120) heater = r;
        String parts = "";
        if (heater != null) for (ItemStack q : heater.mInputs) parts += q.stackSize + " " + q.getDisplayName() + ", ";
        if (heater != null) for (FluidStack q : heater.mFluidInputs) parts += q.amount + " " + q.getLocalizedName() + ", ";
        SelfTest.log("Prismatic Assembler's first: " + parts + (heater == null ? "none" : "to " + heater.mOutputs[0].stackSize + " " + heater.mOutputs[0].getDisplayName() + ", " + heater.mEUt + " EU/t " + heater.mDuration + " ticks, units " + heater.mSpecialValue));
        GTRecipe r = null;
        for (GTRecipe q : goodgenerator.api.recipe.GoodGeneratorRecipeMaps.preciseAssemblerRecipes.getAllRecipes()) if (r == null && q.mSpecialValue == 3 && q.mDuration > 400) r = q;
        if (r == null) {
            SelfTest.check(false, "a precise recipe of the third grade");
            return;
        }
        int tier = Math.max(5, SoloSelfTest.tierFor(r));
        fresh(tier);
        sockets(Math.min(9, tier), 2);
        SoloSelfTest.load(m, r, 1);
        for (int i = 0; i < 120; i++) step();
        boolean refuses = m.job == null;
        sockets(Math.min(9, tier), 3);
        for (int i = 0; i < 120 && m.job == null; i++) step();
        boolean starts = m.job != null;
        int[] o = Shape.offset(m.facing, 2, 5, 1);
        Block was = t.world.getBlock(m.xCoord + o[0], m.yCoord + o[1], m.zCoord + o[2]);
        int meta = t.world.getBlockMetadata(m.xCoord + o[0], m.yCoord + o[1], m.zCoord + o[2]);
        t.world.setBlockToAir(m.xCoord + o[0], m.yCoord + o[1], m.zCoord + o[2]);
        for (int i = 0; i < 21; i++) step();
        double at = m.job == null ? -1 : m.job.done;
        for (int i = 0; i < 60; i++) step();
        boolean waits = m.job != null && m.job.done == at;
        NBTTagCompound tag = new NBTTagCompound();
        m.writeToNBT(tag);
        m.readFromNBT(tag);
        m.live = null;
        t.world.setBlock(m.xCoord + o[0], m.yCoord + o[1], m.zCoord + o[2], was, meta, 2);
        int got = run(r.mOutputs[0], 200_000);
        SelfTest.check(refuses && starts && waits && got == r.mOutputs[0].stackSize, "Prismatic Assembler: units of too low a grade do nothing; with one unit gone it waits, over a restart too, and then makes the thing once (" + refuses + starts + waits + " " + got + ")");
    }

    /** The two firsts the tutorials walk through, with just the parts they name. */
    static void lessons(SoloWorkSelfTest t) {
        LineSelfTest l = new LineSelfTest(t);
        int found = 0;
        String s = "";
        for (GTRecipe r : RecipeMaps.fusionRecipes.getAllRecipes()) {
            if (r.mFluidInputs.length != 2 || r.mFluidOutputs.length != 1) continue;
            String a = r.mFluidInputs[0].getFluid().getName() + " " + r.mFluidInputs[1].getFluid().getName();
            if (!a.contains("deuterium") || !a.contains("tritium")) continue;
            found++;
            s += r.mFluidInputs[0].amount + " and " + r.mFluidInputs[1].amount + " to " + r.mFluidOutputs[0].amount + " " + r.mFluidOutputs[0].getLocalizedName() + " from " + r.getMetadataOrDefault(GTRecipeConstants.FUSION_THRESHOLD, 0L) + " EU; ";
            if (r.mFluidInputs[0].amount != 125 || r.mFluidInputs[1].amount != 125 || r.mFluidOutputs[0].amount != 125 || r.getMetadataOrDefault(GTRecipeConstants.FUSION_THRESHOLD, 0L) != 40_000_000L) found = 99;
        }
        SelfTest.check(found == 1, "the fusion lesson's numbers are the pack's: " + s);
        String motor = "";
        boolean right = false;
        for (GTRecipe r : goodgenerator.api.recipe.GoodGeneratorRecipeMaps.componentAssemblyLineRecipes.getAllRecipes()) if (r.mOutputs.length == 1 && ItemList.Electric_Motor_LV.isStackEqual(r.mOutputs[0], false, true)) {
            int[] want = { 24, 48, 12, 6 }, have = new int[4];
            int n = 0;
            boolean plain = r.mFluidInputs.length == 0;
            for (ItemStack q : r.mInputs) {
                if (q.stackSize == 0) plain = false;
                motor += q.stackSize + " " + q.getDisplayName() + ", ";
                if (n < 4) have[n] = q.stackSize;
                n++;
            }
            java.util.Arrays.sort(want);
            java.util.Arrays.sort(have);
            right |= plain && n == 4 && java.util.Arrays.equals(want, have) && r.mOutputs[0].stackSize == 64;
            motor += "to " + r.mOutputs[0].stackSize + "; ";
        }
        SelfTest.check(right, "the component lesson's numbers are the pack's: " + motor);
    }

    static void heavy(SoloWorkSelfTest t) {
        LineSelfTest l = new LineSelfTest(t);
        l.components();
        l.cost();
        t.clear();
        l.fusion();
        l.cost();
        t.clear();
        l.siphon();
        l.cost();
    }

    private void put(int a, int h, int d, Block b, int meta) {
        int[] o = Shape.offset(m.facing, a, h, d);
        t.world.setBlock(m.xCoord + o[0], m.yCoord + o[1], m.zCoord + o[2], b, meta, 2);
    }

    /** Every component recipe with casings of its own tier; and one with better casings, and one with a casing gone. */
    private void components() {
        stand(GrandKind.COMPONENT, 4);
        Object[] g = glass(8);
        int cased = 0, all = 0, big = 0, high = 0, ran = 0, wide = 0, wideRan = 0, maxSlots = 0, maxFluids = 0;
        double faster = 1e9, use = 0;
        String s = "", odd = "", large = "";
        java.util.List<GTRecipe> list = new java.util.ArrayList<>(goodgenerator.api.recipe.GoodGeneratorRecipeMaps.componentAssemblyLineRecipes.getAllRecipes());
        list.sort(java.util.Comparator.comparingInt(r -> r.mSpecialValue));
        for (GTRecipe r : list) {
            if (!r.mEnabled || r.mFakeRecipe || r.getMetadata(GTRecipeConstants.RESEARCH_ITEM) != null) continue;
            all++;
            int stacks = 0, circuit = 0;
            for (ItemStack q : r.mInputs) if (q != null) {
                if (q.stackSize == 0) circuit = q.getItemDamage();
                else {
                    int cap = Math.max(1, Math.min(64, q.getMaxStackSize()));
                    stacks += (q.stackSize + cap - 1) / cap;
                }
            }
            maxSlots = Math.max(maxSlots, stacks);
            maxFluids = Math.max(maxFluids, r.mFluidInputs.length);
            boolean expanded = stacks > TileRecipeMachine.IN || r.mFluidInputs.length > TileGrandMachine.TANKS_IN;
            if (expanded) {
                wide++;
                SelfTest.log("Lumen wide " + r.mOutputs[0].getDisplayName() + " circuit " + circuit
                    + ", " + stacks + " stacks and " + r.mFluidInputs.length + " fluids, EU/t " + r.mEUt);
            }
            if (stacks > ComponentSlots.COUNT || r.mFluidInputs.length > m.fluidIn.length) {
                big++;
                if (big <= 6) large += r.mOutputs[0].getDisplayName() + " " + stacks + " stacks and " + r.mFluidInputs.length + " fluids; ";
                continue;
            }
            int tier = Math.max(1, SoloSelfTest.tierFor(r));
            if (tier > ItemVoltageCore.MAX || ItemVoltageCore.volts(tier) < r.mEUt) {
                high++;
                continue;
            }
            if (cased != r.mSpecialValue) {
                cased = r.mSpecialValue;
                for (int i = 0; i < 75; i++) {
                    int a = i % 5 - 2, d = i / 5 % 5 + 1, h = i / 25 + 2;
                    if (Math.abs(a) == 2) put(a, h, d, (Block) g[0], (Integer) g[1]);
                    else if (h == 4 && d == 5 && a != 0) put(a, h, d, GregTechAPI.sBlockCasings8, 7);
                    else put(a, h, d, goodgenerator.loader.Loaders.componentAssemblylineCasing, cased - 1);
                }
            }
            ran++;
            if (expanded) wideRan++;
            load(r, tier, circuit);
            int got = run(r.mOutputs[0], r.mDuration + 100);
            boolean empty = true;
            for (int i = 0; i < ComponentSlots.COUNT; i++) empty &= m.slots[ComponentSlots.index(i)] == null;
            for (FluidStack f : m.fluidIn) empty &= f == null;
            faster = Math.min(faster, (double) r.mDuration / ticks);
            use = Math.max(use, eu / ((double) r.mEUt * r.mDuration));
            if (got != makes(r) || !empty || ticks > r.mDuration || eu > (double) r.mEUt * r.mDuration)
                s += r.mOutputs[0].getDisplayName() + " " + got + "/" + makes(r) + " status " + m.status + " special " + r.mSpecialValue + "; ";
            if (ran == 1) {
                put(0, 3, 3, net.minecraft.init.Blocks.air, 0);
                load(r, tier, circuit);
                if (run(r.mOutputs[0], 300) != 0) odd += "runs with a casing gone; ";
                put(0, 3, 3, goodgenerator.loader.Loaders.componentAssemblylineCasing, cased - 1);
            }
        }
        SelfTest.log("Lumen capacity: " + wide + " above the old 9/6, " + wideRan
            + " advanced to execution after the independent core gate. Peak inputs " + maxSlots + "/" + maxFluids);
        SelfTest.check(big == 0 && m.slots.length == ComponentSlots.SIZE && m.fluidIn.length == ComponentSlots.TANKS,
            "registered Lumen inputs fit the two trays and eight tanks");
        SelfTest.log(String.format("RIVAL Lumen Component Line: %d recipes, %d too large for it and %d above a UXV core, %d run, at least %.1f times as fast as GregTech's, at most %.0f%% of its EU. Too large: %s", all, big, high, ran, faster, use * 100, large));
        SelfTest.check(ran > 0 && s.isEmpty() && odd.isEmpty(), "all " + ran + " component recipes that fit are made whole, faster and for less EU, and not with a casing gone (" + odd + (s.length() > 600 ? s.substring(0, 600) : s) + ")");
    }

    private void load(GTRecipe r, int tier, int circuit) {
        fresh(tier);
        m.circuit = circuit;
        int k = 0;
        for (ItemStack q : r.mInputs) for (int left = q == null ? 0 : q.stackSize; left > 0; left -= Math.min(64, q.getMaxStackSize())) {
            ItemStack c = q.copy();
            c.stackSize = Math.min(left, Math.min(64, q.getMaxStackSize()));
            m.slots[ComponentSlots.index(k++)] = c;
        }
        pour(r.mFluidInputs);
    }

    /** Lights a cold Mark I ring for real, then every fusion on the lowest mark that can do it, beside GregTech's own overclocks. */
    private void fusion() {
        stand(GrandKind.FUSION, 3);
        GrandShape f = GrandKind.FUSION.shape;
        for (int d = 0; d < 9; d++) for (int a = f.low(); a <= f.high(); a++) if (f.part(a, 1, d, 9) == 4) {
            int[] o = Shape.offset(m.facing, a, 1, d);
            if (t.world.getBlock(m.xCoord + o[0], m.yCoord + o[1], m.zCoord + o[2]) == com.valier.tweaks.ModBlocks.grandPart && hatches < 16) {
                put(a, 1, d, com.valier.tweaks.ModBlocks.grandHatch, 5);
                hatches++;
            }
        }
        long[] store = { 0, 160_000_000L, 320_000_000L, 640_000_000L, 5_120_000_000L, 20_480_000_000L };
        Block two = GregTechAPI.sBlockCasings4, four = gtPlusPlus.core.block.ModBlocks.blockCasings3Misc, five = gtPlusPlus.core.block.ModBlocks.blockCasings6Misc;
        Object[][] made = { null, { GregTechAPI.sBlockCasings1, 6, 15 }, { two, 6, 7 }, { two, 8, 7 }, { four, 12, 13 }, { five, 0, 1 } };
        ItemStack[] computer = { null, null, ItemList.FusionComputer_ZPMV.get(1), ItemList.FusionComputer_UV.get(1),
            gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.FusionComputer_UV2.get(1), gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.FusionComputer_UV3.get(1) };
        int all = 0;
        double faster = 1e9, use = 0;
        String s = "", first = "", marks = "";
        for (int mk = 1; mk <= 5; mk++) {
            for (int h = 2; h <= 4; h++) for (int d = 1; d <= 7; d++) for (int a = -3; a <= 3; a++) {
                int r = Math.max(Math.abs(a), Math.abs(d - 4));
                if (h != 3 || r == 1 || r == 3) put(a, h, d, (Block) made[mk][0], (Integer) made[mk][h == 3 ? 2 : 1]);
            }
            int n = 0;
            for (GTRecipe r : RecipeMaps.fusionRecipes.getAllRecipes()) {
                long start = r.getMetadataOrDefault(GTRecipeConstants.FUSION_THRESHOLD, 0L), volts = ItemVoltageCore.volts(mk + 5);
                if (!r.mEnabled || r.mFakeRecipe || start <= 0 || start > store[mk] || r.mEUt > volts || r.mFluidInputs.length != 2) continue;
                if (mk > 1 && start <= store[mk - 1] && r.mEUt <= volts / 4) continue;
                n++;
                all++;
                boolean cold = mk == 1 && n == 1;
                fresh(mk + 5);
                m.check();
                m.slots[0] = computer[mk] == null ? null : computer[mk].copy();
                if (!cold) m.own.setLong("FusionCapacitor", start);
                for (int i = 0; i < 2; i++) m.fluidIn[i] = new FluidStack(r.mFluidInputs[i], r.mFluidInputs[i].amount);
                eu = ticks = 0;
                int wait = 0;
                while (m.finished == 0 && ticks < 60_000) {
                    step();
                    if (m.job == null && m.finished == 0) wait++;
                }
                FluidStack out = m.fluidOut[0];
                gregtech.api.objects.overclockdescriber.FusionOverclockDescriber od = mk <= 3 ? new gregtech.api.objects.overclockdescriber.FusionOverclockDescriber((byte) (mk + 5), store[mk])
                    : new gregtech.api.util.AdvancedFusionOverclockDescriber((byte) (mk + 5), store[mk]);
                gregtech.api.util.OverclockCalculator oc = od.createCalculator(new gregtech.api.util.OverclockCalculator().setRecipeEUt(r.mEUt).setDuration(r.mDuration).setEUt(volts).setAmperage(1).setAmperageOC(false).setUnlimitedTierSkips(), r).calculate();
                int took = ticks - wait;
                double each = (double) oc.getConsumption() * oc.getDuration();
                faster = Math.min(faster, (double) oc.getDuration() / took);
                if (cold) first = String.format("%s lights after %d ticks and %.0f million EU, then %d ticks", r.mFluidOutputs[0].getLocalizedName(), wait, eu / 1e6, took);
                boolean spent = m.fluidIn[0] == null && m.fluidIn[1] == null;
                if (m.finished != 1 || out == null || !out.isFluidEqual(r.mFluidOutputs[0]) || out.amount != r.mFluidOutputs[0].amount || !spent || took > oc.getDuration())
                    s += "Mark " + mk + " " + r.mFluidOutputs[0].getLocalizedName() + " " + (out == null ? 0 : out.amount) + "/" + r.mFluidOutputs[0].amount + " in " + took + " of " + oc.getDuration() + " status " + m.status + "; ";
                if (cold) { // no more fuel: it goes cold, and a power cut in the middle keeps the fuel
                    for (int i = 0; i < 2; i++) m.fluidIn[i] = new FluidStack(r.mFluidInputs[i], r.mFluidInputs[i].amount);
                    m.fluidOut[0] = null;
                    m.own.setLong("FusionCapacitor", start);
                    m.changed = true;
                    for (int i = 0; i < 30 && m.job == null; i++) step();
                    boolean lit = m.job != null;
                    m.own.setLong("FusionCapacitor", 0);
                    m.eu = 0;
                    m.updateEntity();
                    if (!lit || m.job != null || m.fluidOut[0] != null || m.fluidIn[0] == null || m.fluidIn[0].amount != r.mFluidInputs[0].amount) s += "a power cut: lit " + lit + ", status " + m.status + "; ";
                }
            }
            marks += (mk == 1 ? "" : ", ") + n;
            large(mk, store);
        }
        SelfTest.log(String.format("RIVAL Aether Fusion Ring: %d fusions (Mark I to V: %s), at least %.2f times as fast as GregTech's on the same power. Cold: %s", all, marks, faster, first));
        SelfTest.check(all > 0 && s.isEmpty(), "all " + all + " fusions run on their mark, pay the ignition, and go cold without power, keeping their fuel (" + (s.length() > 600 ? s.substring(0, 600) : s) + ")");
    }

    private int hatches;

    /** The ring of that mark with a Compact Fusion Computer in it, beside GregTech's own: 64 fusions, more for easy ones. */
    private void large(int mk, long[] store) {
        String s = "";
        int[] extra = { 4, 3, 2, 1 };
        int n = 0;
        double least = 1e9;
        for (GTRecipe r : RecipeMaps.fusionRecipes.getAllRecipes()) {
            long start = r.getMetadataOrDefault(GTRecipeConstants.FUSION_THRESHOLD, 0L), volts = ItemVoltageCore.volts(mk + 5);
            if (!r.mEnabled || r.mFakeRecipe || start <= 0 || start > store[mk] || r.mEUt > volts || r.mFluidInputs.length != 2) continue;
            if (++n % (mk < 4 ? 5 : 9) != 1 && start <= store[mk - 1]) continue;
            fresh(Math.min(ItemVoltageCore.MAX, mk + 7));
            m.check();
            m.slots[0] = FusionWork.large(mk);
            if (!m.valid(0, m.slots[0])) s += "no place for a compact computer; ";
            m.own.setLong("FusionCapacitor", start);
            for (int i = 0; i < 2; i++) m.fluidIn[i] = new FluidStack(r.mFluidInputs[i], m.fluidCap());
            eu = ticks = 0;
            nanos = steps = 0;
            long first = 0, from = 0;
            double paid = 0;
            while (ticks < 60_000 && (first == 0 || m.finished < first * 6)) {
                boolean had = first > 0;
                step();
                for (int i = 0; i < 2; i++) if (m.fluidIn[i] == null || m.fluidIn[i].amount < m.fluidCap() / 2) m.fluidIn[i] = new FluidStack(r.mFluidInputs[i], m.fluidCap());
                java.util.Arrays.fill(m.fluidOut, null);
                if (!had && m.finished > 0) {
                    first = m.finished;
                    from = (long) ticks;
                }
                if (had) paid += m.used;
            }
            int most = 1;
            for (int low = mk; low > 1 && start < store[low - 1]; low--) most++;
            gregtech.api.objects.overclockdescriber.FusionOverclockDescriber od = mk <= 3 ? new gregtech.api.objects.overclockdescriber.FusionOverclockDescriber((byte) (mk + 5), store[mk])
                : new gregtech.api.util.AdvancedFusionOverclockDescriber((byte) (mk + 5), store[mk]);
            gregtech.api.util.OverclockCalculator oc = od.createCalculator(new gregtech.api.util.OverclockCalculator().setRecipeEUt(r.mEUt).setDuration(r.mDuration).setEUt(volts).setAmperage(1).setAmperageOC(false).setUnlimitedTierSkips(), r).calculate();
            double rate = (m.finished - first) / (double) (ticks - from), theirs = 64.0 * most / oc.getDuration(), each = paid / (m.finished - first), bill = (double) oc.getConsumption() * oc.getDuration();
            least = Math.min(least, rate / theirs);
            if (first == 0 || rate < 1.95 * theirs || each > .77 * bill) s += r.mFluidOutputs[0].getLocalizedName() + ": " + rate + " a tick against " + theirs + ", " + each + " EU against " + bill + ", status " + m.status + "; ";
            if (n == 1 || start > store[mk - 1]) SelfTest.log(String.format("RIVAL Aether Fusion Ring, compact mark %d, %s: %.1f fusions a tick for %.3g EU each; GregTech's %.1f for %.3g; %.2f us a tick", mk, r.mFluidOutputs[0].getLocalizedName(), rate, each, theirs, bill,
                nanos / 1000.0 / steps));
        }
        SelfTest.check(n > 0 && s.isEmpty(), String.format("a compact fusion computer of mark %d in the ring: at least %.2f times GregTech's fusions for 75%% of the EU (%s)", mk, least, s.length() > 600 ? s.substring(0, 600) : s));
    }

    /** The planets' tables, with this world told that it is a station over each of them. */
    private void siphon() {
        stand(GrandKind.SIPHON, 2);
        Block coil = GregTechAPI.sBlockCasings5;
        for (int i = 0; i < 45; i++) {
            int a = i % 3 - 1, d = i / 3 % 3 + 1, h = i / 9 + 2;
            if (h >= 4) put(a, h, d, GregTechAPI.sBlockCasingsSiphon, 0);
            else if (a == 0) put(a, h, d, bartworks.system.material.WerkstoffLoader.BWBlockCasingsAdvanced, 88);
            else put(a, h, d, coil, 0);
        }
        net.minecraft.world.WorldProvider was = t.world.provider;
        String s = "", said = "";
        int all = 0;
        try {
            fresh(8);
            m.circuit = 1;
            pipes(1);
            for (int i = 0; i < 30; i++) step();
            if (m.job != null) s += "it runs on the ground; ";
            for (gtnhintergalactic.recipe.GasSiphonRecipes.GasSiphonRecipe r : gtnhintergalactic.recipe.GasSiphonRecipes.RECIPES.values()) {
                micdoodle8.mods.galacticraft.core.dimension.WorldProviderOrbit o = station(r.planet);
                if (o == null || o.getCelestialBody() == null || !r.planet.equals(o.getPlanetToOrbit())) {
                    s += r.planet + " has no station: " + (o == null ? null : o.getPlanetToOrbit() + " " + o.getCelestialBody()) + "; ";
                    continue;
                }
                int sky = o.getCelestialBody().getTierRequirement();
                said += "(" + r.planet + " tier " + sky + ", in NEI " + r.tier + ") ";
                o.dimensionId = was.dimensionId;
                o.worldObj = t.world;
                cpw.mods.fml.relauncher.ReflectionHelper.setPrivateValue(net.minecraft.world.World.class, t.world, o, "provider", "field_73011_w");
                for (int depth : r.depths.keySet()) {
                    FluidStack gas = r.depths.get(depth);
                    long raw = (16L << (2 * sky)) * depth;
                    int tier = Math.max(4, ItemVoltageCore.requiredTier(raw));
                    if (raw <= 0 || tier > ItemVoltageCore.MAX) continue;
                    fresh(tier);
                    m.circuit = depth;
                    pipes(depth);
                    all++;
                    eu = ticks = 0;
                    long got = 0;
                    double spent = 0;
                    int last = 0;
                    for (int i = 0; i < 400; i++) {
                        step();
                        if (m.fluidOut[0] != null && m.fluidOut[0].isFluidEqual(gas)) {
                            got += m.fluidOut[0].amount;
                            last = ticks;
                            spent = eu;
                        }
                        m.fluidOut[0] = null;
                    }
                    double theirs = (double) last / (int) (20 / 2.1) * gas.amount; // GregTech's strokes with the same coils
                    double x = got / theirs;
                    int kept = 0;
                    for (int i = 0; i < TileRecipeMachine.IN; i++) if (m.slots[i] != null) kept += m.slots[i].stackSize;
                    if (x < 1.5 || kept != 64 * depth) s += r.planet + " depth " + depth + " " + String.format("%.2f", x) + "x status " + m.status + "; ";
                    said += r.planet.replace("planet.", "") + " " + depth + " " + gas.getLocalizedName() + String.format(" %.1fx for %.0f%% of the EU a bucket, ", x, 100 * (spent / got) / ((double) raw * (int) (20 / 2.1) / gas.amount));
                }
                cpw.mods.fml.relauncher.ReflectionHelper.setPrivateValue(net.minecraft.world.World.class, t.world, was, "provider", "field_73011_w");
            }
        } finally {
            if (t.world.provider != was) cpw.mods.fml.relauncher.ReflectionHelper.setPrivateValue(net.minecraft.world.World.class, t.world, was, "provider", "field_73011_w");
        }
        SelfTest.log("RIVAL Astral Gas Siphon, 400 ticks each: " + said);
        SelfTest.check(all > 0 && s.isEmpty(), "all " + all + " gases come up over their planets, keep the pipes, and none on the ground (" + (s.length() > 600 ? s.substring(0, 600) : s) + ")");
    }

    private void pipes(int stacks) {
        for (int i = 0; i < stacks; i++) {
            m.slots[i] = gregtech.api.util.GTModHandler.getIC2Item("miningPipe", 1).copy();
            m.slots[i].stackSize = 64;
        }
    }

    /** GalaxySpace's own station over that planet. */
    private static micdoodle8.mods.galacticraft.core.dimension.WorldProviderOrbit station(String planet) {
        String p = planet.substring(planet.lastIndexOf('.') + 1);
        try {
            return (micdoodle8.mods.galacticraft.core.dimension.WorldProviderOrbit) Class.forName("galaxyspace.SolarSystem.satellites." + p + ".dimension.WorldProvider" + Character.toUpperCase(p.charAt(0)) + p.substring(1) + "SS")
                .newInstance();
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private void stand(GrandKind k, int facing) {
        int x = t.bx + 16, z = t.bz + 16;
        MachineShots.grand(t.world, x, t.y, z, k, facing, true);
        m = (TileGrandMachine) t.world.getTileEntity(x, t.y, z);
        m.owner = SoloSelfTest.OWNER;
        fresh(1);
        m.check();
    }

    private void fresh(int tier) {
        SoloSelfTest.fresh(m);
        m.own = new NBTTagCompound();
        m.live = null;
        SoloSelfTest.tier(m, tier);
        m.eu = m.euCap();
        m.cleanroom = CLEAN;
    }

    private void tray(int i, Block b, int meta) {
        int[] o = Shape.offset(m.facing, i % 5 - 2, 2, 2 + i / 5);
        t.world.setBlock(m.xCoord + o[0], m.yCoord + o[1], m.zCoord + o[2], b, meta, 2);
    }

    private void step() {
        m.eu = m.euCap();
        m.cleanroom = CLEAN;
        long from = System.nanoTime();
        m.updateEntity();
        nanos += System.nanoTime() - from;
        steps++;
        eu += m.euCap() - m.eu;
        ticks++;
    }

    /** Runs what is in it to the end: how many of that item came out. */
    private int run(ItemStack want, int most) {
        eu = ticks = 0;
        int got = 0;
        do {
            step();
            for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + m.outs(); i++) if (m.slots[i] != null) {
                if (TileMachine.same(want, m.slots[i])) got += m.slots[i].stackSize;
                m.slots[i] = null;
                m.changed = true;
            }
        } while ((m.job != null || m.holding) && ticks < most);
        return got;
    }

    private static Object[] glass(int least) {
        for (Object o : Block.blockRegistry) for (int d = 0; d < 16; d++) {
            Integer g = GlassTier.getGlassBlockTier((Block) o, d);
            if (g != null && g >= least) return new Object[] { o, d };
        }
        return null;
    }

    private void fluids(GTRecipe r, int n) {
        for (int i = 0; i < r.mFluidInputs.length; i++) m.fluidIn[i] = new FluidStack(r.mFluidInputs[i], r.mFluidInputs[i].amount * n);
    }

    /** Equal fluids share a tank, as they do when piped in. */
    private void pour(FluidStack[] all) {
        for (FluidStack f : all) {
            int at = 0;
            while (m.fluidIn[at] != null && !m.fluidIn[at].isFluidEqual(f)) at++;
            if (m.fluidIn[at] == null) m.fluidIn[at] = f.copy();
            else m.fluidIn[at].amount += f.amount;
        }
    }

    private static int makes(GTRecipe r) {
        int n = 0;
        for (ItemStack q : r.mOutputs) if (q != null && TileMachine.same(q, r.mOutputs[0])) n += q.stackSize;
        return n;
    }

    private void boards() {
        stand(GrandKind.PCB, 3);
        Object[] g = glass(1);
        for (int i = 0; i < 15; i++) if (i % 5 == 0 || i % 5 == 4) tray(i, (Block) g[0], (Integer) g[1]);
        else tray(i, GregTechAPI.sBlockCasings8, 11);
        int all = 0;
        int bios = 0;
        double faster = 1e9, use = 0;
        String s = "", odd = "", alone = "";
        for (GTRecipe r : RecipeMaps.pcbFactoryRecipes.getAllRecipes()) {
            if (!r.mEnabled || r.mFakeRecipe || r.getMetadataOrDefault(PCBFactoryTierKey.INSTANCE, 1) != 1 || r.getMetadata(GTRecipeConstants.PCB_NANITE_MATERIAL) != null) continue;
            Object up = r.getMetadata(PCBFactoryUpgradeKey.INSTANCE);
            boolean bio = BioChamberWork.required(r);
            if (bio) bios++;
            if (up != null && !bio && !"NONE".equals(up.toString()) || r.mFluidInputs.length > m.fluidIn.length) continue;
            boolean one = false;
            for (ItemStack q : r.mInputs) one |= q != null && q.stackSize == 0 && TileMachine.same(q, SteamRecipes.circuit(1));
            if (!one || SoloSelfTest.tierFor(r) > ItemVoltageCore.MAX) continue; // circuits 2 and 3 are the better frameworks' recipes
            all++;
            for (int fine = 0; fine < 2; fine++) {
                fresh(SoloSelfTest.tierFor(r));
                m.circuit = 1;
                m.mode = fine;
                int k = 0;
                for (ItemStack q : r.mInputs) if (q != null && q.stackSize > 0) m.slots[k++] = q.copy();
                fluids(r, 1);
                if (bio) { // not without its chamber, and not with a stranger's
                    t.world.setBlockToAir(m.xCoord - 8, t.y, m.zCoord);
                    for (int i = 0; i < 120; i++) step();
                    if (m.job != null) alone += "starts alone; ";
                    MachineShots.grand(t.world, m.xCoord - 8, t.y, m.zCoord, GrandKind.BIO_CHAMBER, 3, true);
                    TileGrandMachine c = (TileGrandMachine) t.world.getTileEntity(m.xCoord - 8, t.y, m.zCoord);
                    c.check();
                    c.owner = new java.util.UUID(7, 7);
                    for (int i = 0; i < 120; i++) step();
                    if (m.job != null) alone += "starts with a stranger's chamber; ";
                    c.owner = SoloSelfTest.OWNER;
                    for (int i = 0; i < 120 && m.job == null; i++) step();
                    if (m.job == null) alone += "doesn't start with it (" + c.length + "); ";
                    else if (fine == 0) {
                        double done = m.job.done;
                        c.owner = new java.util.UUID(7, 7);
                        for (int i = 0; i < 20; i++) step();
                        if (m.job == null || m.job.done > done + 1) alone += "goes on without it; ";
                        c.owner = SoloSelfTest.OWNER;
                    }
                }
                int got = run(r.mOutputs[0], 200_000), due = makes(r) * (1 + fine);
                double theirs = r.mDuration * (fine == 1 ? 4.0 : 1), each = (double) r.mEUt * theirs * (bio ? Math.sqrt(2) : 1);
                boolean empty = true;
                for (int i = 0; i < TileRecipeMachine.IN; i++) empty &= m.slots[i] == null;
                faster = Math.min(faster, theirs / ticks);
                use = Math.max(use, eu / each);
                if (got != due || !empty || ticks > theirs || eu > each) s += r.mOutputs[0].getDisplayName() + (fine == 1 ? " fine " : " ") + got + "/" + due + " status " + m.status + "; ";
            }
        }
        SelfTest.log(String.format("RIVAL Runic PCB Factory: %d boards, at least %.1f times as fast as GregTech's, at most %.0f%% of its EU", all, faster, use * 100));
        SelfTest.check(all > 0 && s.isEmpty(), "all " + all + " first tier boards are made whole, plain and with fine traces, faster and for less EU (" + (s.length() > 600 ? s.substring(0, 600) : s) + ")");
        SelfTest.check(bios > 0 && alone.isEmpty(), "the " + bios + " BIO boards need the owner's Bloom Chamber eight blocks beside it, from start to end (" + alone + ")");
        better();
        // a piece of the tray gone
        for (GTRecipe r : RecipeMaps.pcbFactoryRecipes.getAllRecipes()) {
            if (r.getMetadataOrDefault(PCBFactoryTierKey.INSTANCE, 1) != 1 || !odd.isEmpty()) continue;
            fresh(6);
            m.circuit = 1;
            int k = 0;
            for (ItemStack q : r.mInputs) if (q != null && q.stackSize > 0) m.slots[k++] = q.copy();
            fluids(r, 1);
            step();
            if (m.job == null) continue;
            tray(7, net.minecraft.init.Blocks.air, 0);
            eu = 0;
            int got = 0;
            for (int i = 0; i < 2_000; i++) step();
            for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) if (m.slots[i] != null) got++;
            boolean stops = got == 0 && m.job != null;
            NBTTagCompound tag = new NBTTagCompound();
            m.writeToNBT(tag);
            m.readFromNBT(tag);
            m.live = null;
            tray(7, GregTechAPI.sBlockCasings8, 11);
            got = run(r.mOutputs[0], 200_000);
            odd = stops && got == makes(r) ? "ok" : "stops " + stops + ", " + got + " of " + makes(r);
        }
        SelfTest.check(odd.equals("ok"), "without a piece of its tray it stops and keeps the job; saved, loaded and mended it finishes it once (" + odd + ")");
    }

    /** Its rear annex, or air. */
    private void annex(int tier, int nanites) {
        net.minecraftforge.common.util.ForgeDirection f = net.minecraftforge.common.util.ForgeDirection.getOrientation(m.facing);
        for (int y = 0; y < 8; y++) for (int d = 8; d < 15; d++) for (int a = -3; a < 4; a++) {
            char c = tier > 0 && y < PcbWing.height(tier) ? PcbWing.cell(tier, a, y, d) : '.';
            int x = m.xCoord - f.offsetX * d - f.offsetZ * a, z = m.zCoord - f.offsetZ * d + f.offsetX * a;
            t.world.setBlockToAir(x, m.yCoord + y, z);
            if (c == 'H') t.world.setBlock(x, m.yCoord + y, z, GregTechAPI.sBlockFrames, gregtech.api.enums.Materials.Duranium.mMetaItemSubID, 2);
            else if (c != '.' && c != 'N') t.world.setBlock(x, m.yCoord + y, z, GregTechAPI.sBlockCasings8, c == 'G' ? 12 : c == 'I' ? 13 : 10, 2);
            else if (c == 'N') {
                int id = gregtech.api.enums.MetaTileEntityIDs.HATCH_NANITE.ID;
                t.world.setBlock(x, m.yCoord, z, GregTechAPI.sBlockMachines, GregTechAPI.METATILEENTITIES[id].getTileEntityBaseType(), 3);
                gregtech.api.metatileentity.BaseMetaTileEntity bus = (gregtech.api.metatileentity.BaseMetaTileEntity) t.world.getTileEntity(x, m.yCoord, z);
                bus.setInitialValuesAsNBT(new NBTTagCompound(), (short) id);
                bus.setFrontFacing(f.getOpposite());
                gregtech.api.metatileentity.implementations.MTEHatchNanite b = (gregtech.api.metatileentity.implementations.MTEHatchNanite) bus.getMetaTileEntity();
                b.setItemStack(gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.nanite, tier == 2 ? gregtech.api.enums.Materials.Silver : gregtech.api.enums.Materials.Gold, 1));
                b.setItemCount(nanites);
            }
        }
    }

    /** Boards of the second and third grade. */
    private void better() {
        String s = "", gone = "";
        int[] all = new int[4];
        double faster = 1e9, use = 0;
        for (int grade = 2; grade < 4; grade++) {
            annex(grade, 1);
            for (GTRecipe r : RecipeMaps.pcbFactoryRecipes.getAllRecipes()) {
                m.circuit = grade;
                if (!r.mEnabled || r.mFakeRecipe || !PcbWing.permitted(m, r) || r.mFluidInputs.length > m.fluidIn.length) continue;
                boolean bio = BioChamberWork.required(r);
                Object up = r.getMetadata(PCBFactoryUpgradeKey.INSTANCE);
                if (up != null && !bio && !"NONE".equals(up.toString())) continue;
                all[grade]++;
                fresh(SoloSelfTest.tierFor(r));
                m.circuit = grade;
                m.live = null;
                int k = 0;
                for (ItemStack q : r.mInputs) if (q != null && q.stackSize > 0) m.slots[k++] = q.copy();
                fluids(r, 1);
                if (gone.isEmpty()) { // the bus emptied during a job
                    step();
                    net.minecraftforge.common.util.ForgeDirection f = net.minecraftforge.common.util.ForgeDirection.getOrientation(m.facing);
                    gregtech.api.metatileentity.implementations.MTEHatchNanite bus = (gregtech.api.metatileentity.implementations.MTEHatchNanite) ((gregtech.api.metatileentity.BaseMetaTileEntity) t.world.getTileEntity(m.xCoord - 14 * f.offsetX, m.yCoord, m.zCoord - 14 * f.offsetZ)).getMetaTileEntity();
                    boolean ran = m.job != null;
                    bus.setItemCount(0);
                    for (int i = 0; i < 45; i++) step();
                    double done = m.job == null ? -1 : m.job.done;
                    for (int i = 0; i < 200; i++) step();
                    boolean waits = m.job != null && m.job.done == done;
                    bus.setItemCount(1);
                    gone = ran && waits ? "ok" : "ran " + ran + ", waits " + waits + " (bus " + bus.getItemStack() + ", status " + m.status + ")";
                    for (int i = 0; i < 45; i++) step();
                }
                int got = run(r.mOutputs[0], 200_000), due = makes(r);
                double each = (double) r.mEUt * r.mDuration * (bio ? Math.sqrt(2) : 1);
                if (gone.equals("ok") && all[2] == 1 && grade == 2) gone = "fine";
                else {
                    faster = Math.min(faster, (double) r.mDuration / ticks);
                    use = Math.max(use, eu / each);
                }
                if (got != due || eu > each) s += grade + ": " + r.mOutputs[0].getDisplayName() + " " + got + "/" + due + " status " + m.status + "; ";
            }
            annex(0, 0);
        }
        SelfTest.log(String.format("RIVAL Runic PCB Factory, better boards: %d of the second grade and %d of the third, at least %.1f times as fast as GregTech's with one nanite, at most %.0f%% of its EU", all[2], all[3], faster, use * 100));
        SelfTest.check(all[2] > 0 && all[3] > 0 && s.isEmpty() && gone.equals("fine"), "boards of the second and third grade are made whole with their annex, and wait without nanites (" + gone + "; " + (s.length() > 600 ? s.substring(0, 600) : s) + ")");
    }

    private void circuits() {
        stand(GrandKind.CIRCUIT_LINE, 4);
        Object[] g = glass(4);
        for (int i = 0; i < 15; i++) if (i % 5 == 0 || i % 5 == 4) tray(i, (Block) g[0], (Integer) g[1]);
        else if (i % 5 == 2) tray(i, GregTechAPI.sBlockCasings3, 10);
        else tray(i, GregTechAPI.sBlockCasings2, 5);
        int all = 0, bound = 0;
        double faster = 1e9, use = 0;
        String s = "", order = "";
        for (GTRecipe r : BartWorksRecipeMaps.circuitAssemblyLineRecipes.getAllRecipes()) {
            if (!r.mEnabled || r.mFakeRecipe || !(r.mSpecialItems instanceof ItemStack) || r.mInputs.length > 6) continue;
            CircuitImprint id = CircuitImprint.findCircuitImprintByImprintStack((ItemStack) r.mSpecialItems);
            if (id == null) continue;
            all++;
            fresh(Math.min(ItemVoltageCore.MAX, SoloSelfTest.tierFor(r)));
            boolean low = m.volts() < r.mEUt;
            if (low) continue;
            m.slots[8] = id.imprint.get(2);
            for (int i = 0; i < r.mInputs.length; i++) m.slots[i] = r.mInputs[i].copy();
            fluids(r, 1);
            int got = run(r.mOutputs[0], 200_000);
            double each = (double) r.mEUt * r.mDuration;
            faster = Math.min(faster, (double) r.mDuration / ticks);
            use = Math.max(use, eu / each);
            if (got != makes(r) || ticks > r.mDuration || eu > each || m.slots[8] == null || m.slots[8].stackSize != 1) s += r.mOutputs[0].getDisplayName() + " " + got + " of " + makes(r) + " from " + r.mInputs.length + " and " + r.mFluidInputs.length + " fluids, special " + r.mSpecialValue + ", outputs " + r.mOutputs.length + ", status " + m.status + "; ";
            if (r.mInputs.length > 1 && !r.mInputs[0].isItemEqual(r.mInputs[1])) { // set for good, and in order only
                bound++;
                m.slots[8] = null;
                for (int i = 0; i < r.mInputs.length; i++) m.slots[i] = r.mInputs[i == 0 ? 1 : i == 1 ? 0 : i].copy();
                fluids(r, 1);
                m.changed = true;
                if (run(r.mOutputs[0], 200) != 0 || eu > 0) order += r.mOutputs[0].getDisplayName() + " out of order; ";
                for (int i = 0; i < r.mInputs.length; i++) m.slots[i] = r.mInputs[i].copy();
                m.changed = true;
                if (run(r.mOutputs[0], 200_000) != makes(r)) order += r.mOutputs[0].getDisplayName() + " not again; ";
            }
        }
        SelfTest.log(String.format("RIVAL Arcane Circuit Line: %d circuits, at least %.1f times as fast as GregTech's, at most %.0f%% of its EU", all, faster, use * 100));
        SelfTest.check(all > 0 && s.isEmpty(), "all " + all + " circuits are made whole, faster and for less EU, and take one imprint (" + (s.length() > 600 ? s.substring(0, 600) : s) + ")");
        SelfTest.check(bound > 0 && order.isEmpty(), "the line keeps its imprint, and takes parts in order only (" + bound + " tried; " + (order.length() > 600 ? order.substring(0, 600) : order) + ")");
    }

    private static ItemStack stick(RecipeAssemblyLine r) {
        ItemStack s = ItemList.Tool_DataStick.get(1);
        s.setTagCompound(new NBTTagCompound());
        AssemblyLineUtils.setAssemblyLineRecipeOnDataStick(s, r);
        return s;
    }

    private void assembly() {
        stand(GrandKind.ASSEMBLY, 5);
        int all = 0, big = 0, high = 0, tried = 0;
        double faster = 1e9, use = 0;
        String s = "", odd = "";
        for (RecipeAssemblyLine r : RecipeAssemblyLine.sAssemblylineRecipes) {
            all++;
            if (r.mInputs.length > AssemblyWork.PARTS || r.mFluidInputs.length > m.fluidIn.length) {
                big++;
                continue;
            }
            int tier = Math.max(5, ItemVoltageCore.requiredTier(r.mEUt));
            if (tier > ItemVoltageCore.MAX) {
                high++;
                continue;
            }
            boolean fits = true;
            for (ItemStack q : r.mInputs) fits &= q != null && q.stackSize > 0 && q.stackSize <= q.getMaxStackSize();
            if (!fits) {
                big++;
                String w = r.mOutput.getDisplayName() + ":";
                for (ItemStack q : r.mInputs) if (q == null || q.stackSize <= 0 || q.stackSize > q.getMaxStackSize()) w += " " + (q == null ? "nothing" : q.stackSize + " " + q.getDisplayName() + " of " + q.getMaxStackSize());
                SelfTest.log("Assembly recipe with a missing part " + w);
                continue;
            }
            tried++;
            fresh(tier);
            m.slots[8] = stick(r);
            for (int i = 0; i < r.mInputs.length; i++) m.slots[AssemblyWork.slotOf(i)] = r.mInputs[i].copy();
            pour(r.mFluidInputs);
            int got = run(r.mOutput, r.mDuration + 100);
            double each = (double) r.mEUt * r.mDuration;
            boolean empty = m.slots[8] != null;
            for (int i = 0; i < AssemblyWork.PARTS; i++) empty &= m.slots[AssemblyWork.slotOf(i)] == null;
            faster = Math.min(faster, (double) r.mDuration / ticks);
            use = Math.max(use, eu / each);
            if (got != r.mOutput.stackSize || !empty || ticks > r.mDuration || eu > each) s += r.mOutput.getDisplayName() + " " + got + " status " + m.status + " " + java.util.Arrays.toString(r.mInputs) + "; ";
            if (odd.isEmpty() && r.mInputs.length > 2 && !r.mInputs[0].isItemEqual(r.mInputs[1])) {
                for (int n = 0; n < 3; n++) { // out of order; no stick; parts swapped before the end
                    fresh(tier);
                    if (n != 1) m.slots[8] = stick(r);
                    for (int i = 0; i < r.mInputs.length; i++) m.slots[AssemblyWork.slotOf(i)] = r.mInputs[n == 0 && i < 2 ? 1 - i : i].copy();
                    pour(r.mFluidInputs);
                    for (int i = 0; i < 25 && m.job == null; i++) step();
                    if (n < 2) {
                        if (m.job != null) odd += "started at " + n + "; ";
                        continue;
                    }
                    if (m.job == null) odd += "didn't start: " + r.mOutput.getDisplayName() + " status " + m.status + "; ";
                    m.slots[1] = null;
                    if (run(r.mOutput, 200_000) != 0) odd += "gave its product without a part; ";
                }
            }
        }
        SelfTest.log(String.format("RIVAL Arcane Assembly Line: %d recipes, %d of them broken in the pack and %d above a UXV core, %d run, at least %.1f times as fast as GregTech's, at most %.0f%% of its EU", all, big, high, tried, faster, use * 100));
        SelfTest.check(tried > 0 && s.isEmpty(), "all " + tried + " assembly line recipes that fit are made whole, faster and for less EU, and the stick stays (" + (s.length() > 600 ? s.substring(0, 600) : s) + ")");
        tagged();
        SelfTest.check(odd.isEmpty(), "out of order or without its stick it doesn't start, and with a part taken away it gives nothing (" + odd + ")");
    }

    /** Its stick in, its parts in barrels of one tag: they come to their own places, and it goes on by itself. */
    private void tagged() {
        String ch = "vt224-line-", err = "", names = "";
        RecipeAssemblyLine r = null;
        for (RecipeAssemblyLine q : RecipeAssemblyLine.sAssemblylineRecipes) {
            if (r != null || q.mInputs.length < 9 || q.mInputs.length > AssemblyWork.PARTS || q.mEUt > ItemVoltageCore.volts(9) || q.mFluidInputs.length > m.fluidIn.length) continue;
            boolean plain = true;
            for (int i = 0; i < q.mInputs.length; i++) plain &= q.mInputs[i] != null && q.mInputs[i].stackSize * 2 <= q.mInputs[i].getMaxStackSize() && !q.mInputs[i].hasTagCompound();
            if (plain) r = q;
        }
        if (r == null) {
            SelfTest.check(false, "an assembly line recipe of nine parts or more to feed by tags");
            return;
        }
        fresh(9);
        m.slots[8] = stick(r);
        int x = t.bx + 1;
        for (int i = 0; i < r.mInputs.length; i++) {
            err += ChannelRig.items(t.world, x + i, t.y, t.bz + 2, SoloSelfTest.OWNER, ch + i, r.mInputs[i].copy(), 2 * r.mInputs[i].stackSize);
            names += (i == 0 ? "" : ", ") + ch + i;
        }
        m.setTag(TileRecipeMachine.TAG_IN, names);
        for (int i = 0; i < r.mFluidInputs.length; i++) m.fluidIn[i] = new FluidStack(r.mFluidInputs[i], r.mFluidInputs[i].amount * 2);
        int got = 0;
        for (int i = 0; i < 60_000 && got < 2 * r.mOutput.stackSize; i++) {
            step();
            if (m.slots[9] != null && TileMachine.same(m.slots[9], r.mOutput)) {
                got += m.slots[9].stackSize;
                m.slots[9] = null;
                m.changed = true;
            }
        }
        m.setTag(TileRecipeMachine.TAG_IN, "");
        for (int i = 0; i < r.mInputs.length; i++) t.world.setBlockToAir(x + i, t.y, t.bz + 2);
        ChannelRig.clear(ch);
        SelfTest.check(got == 2 * r.mOutput.stackSize, "its " + r.mInputs.length + " parts come from tagged barrels to their own places, twice (" + got + " " + r.mOutput.getDisplayName() + ", status " + m.status + " " + err + ")");
    }

    private void research() {
        stand(GrandKind.RESEARCH, 2);
        int all = 0;
        String s = "", said = "";
        WirelessComputationPacket net = WirelessComputationPacket.getPacketByUserId(m.owner);
        boolean was = net.wirelessEnabled;
        net.wirelessEnabled = true;
        ResearchWork.testClock = 1_000_000_000L;
        try {
            for (TTResearchStationALRecipe r : TecTechRecipeMaps.researchableALRecipeList) {
                int tier = Math.max(8, ItemVoltageCore.requiredTier(Math.abs((long) r.mEUt)));
                if (r.mEUt == 0 || tier > ItemVoltageCore.MAX || r.mAmperage > m.amps() || r.mResearchItem == null || r.mOutput == null) continue;
                Collection<RecipeAssemblyLine> lines = AssemblyLineUtils.findALRecipeByOutput(r.mOutput);
                if (lines == null || lines.isEmpty() || all >= 12) continue;
                all++;
                double[] took = new double[2];
                for (int o = 0; o < 2; o++) {
                    fresh(tier);
                    m.overclock = o * 3;
                    m.slots[0] = r.mResearchItem.copy();
                    m.slots[1] = ItemList.Tool_DataStick.get(1);
                    long give = Math.max(r.mComputationRequiredPerSec, r.mComputation / 5 + 1); // done in about 100 ticks
                    int done = m.finished > 0 ? (int) m.finished : 0;
                    eu = ticks = 0;
                    while (m.finished == done && ticks < 2_000) {
                        m.charge = m.chargeCap();
                        WirelessComputationPacket.uploadData(m.owner, give, ResearchWork.testClock);
                        ResearchWork.testClock++;
                        step();
                    }
                    took[o] = ticks;
                    boolean written = false;
                    for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) written |= AssemblyLineUtils.isItemDataStick(m.slots[i]) && AssemblyLineUtils.doesDataStickHaveOutput(m.slots[i]);
                    double theirs = Math.ceil(r.mComputation * 20.0 / give);
                    if (!written || m.slots[1] != null || took[0] > theirs + 5 || eu > (double) Math.abs(r.mEUt) * r.mAmperage * theirs) s += r.mOutput.getDisplayName() + " x" + (1 + 3 * o) + " in " + ticks + " of " + theirs + ", status " + m.status + "; ";
                }
                if (took[1] > took[0] / 3) s += r.mOutput.getDisplayName() + " no faster on magic; ";
                said += r.mOutput.getDisplayName() + " " + (int) took[0] + ", x4 " + (int) took[1] + "; ";
            }
            SelfTest.log("Astral Research Station, ticks: " + said);
            SelfTest.check(all > 0 && s.isEmpty(), all + " researches write their data stick with the computation GregTech's takes, for less EU, and at x4 with a quarter of it (" + s + ")");
        } finally {
            net.wirelessEnabled = was;
            ResearchWork.testClock = 0;
        }
    }
}
