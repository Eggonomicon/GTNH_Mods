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
        t.clear();
        l.circuits();
        t.clear();
        l.assembly();
        t.clear();
        l.research();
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
        m.updateEntity();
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
        double faster = 1e9, use = 0;
        String s = "", odd = "";
        for (GTRecipe r : RecipeMaps.pcbFactoryRecipes.getAllRecipes()) {
            if (!r.mEnabled || r.mFakeRecipe || r.getMetadataOrDefault(PCBFactoryTierKey.INSTANCE, 1) != 1 || r.getMetadata(GTRecipeConstants.PCB_NANITE_MATERIAL) != null) continue;
            Object up = r.getMetadata(PCBFactoryUpgradeKey.INSTANCE);
            if (up != null && !"NONE".equals(up.toString()) || r.mFluidInputs.length > m.fluidIn.length) continue;
            boolean one = false;
            for (ItemStack q : r.mInputs) one |= q != null && q.stackSize == 0 && TileMachine.same(q, SteamRecipes.circuit(1));
            if (!one) continue; // circuits 2 and 3 are the better frameworks' recipes
            all++;
            for (int fine = 0; fine < 2; fine++) {
                fresh(SoloSelfTest.tierFor(r));
                m.circuit = 1;
                m.mode = fine;
                int k = 0;
                for (ItemStack q : r.mInputs) if (q != null && q.stackSize > 0) m.slots[k++] = q.copy();
                fluids(r, 1);
                int got = run(r.mOutputs[0], 200_000), due = makes(r) * (1 + fine);
                double theirs = r.mDuration * (fine == 1 ? 4.0 : 1), each = (double) r.mEUt * theirs;
                boolean empty = true;
                for (int i = 0; i < TileRecipeMachine.IN; i++) empty &= m.slots[i] == null;
                faster = Math.min(faster, theirs / ticks);
                use = Math.max(use, eu / each);
                if (got != due || !empty || ticks > theirs || eu > each) s += r.mOutputs[0].getDisplayName() + (fine == 1 ? " fine " : " ") + got + "/" + due + " status " + m.status + "; ";
            }
        }
        SelfTest.log(String.format("RIVAL Runic PCB Factory: %d boards, at least %.1f times as fast as GregTech's, at most %.0f%% of its EU", all, faster, use * 100));
        SelfTest.check(all > 0 && s.isEmpty(), "all " + all + " first tier boards are made whole, plain and with fine traces, faster and for less EU (" + (s.length() > 600 ? s.substring(0, 600) : s) + ")");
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
            fresh(Math.min(13, SoloSelfTest.tierFor(r)));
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
            int tier = 5;
            while (tier < 14 && ItemVoltageCore.volts(tier) < r.mEUt) tier++;
            if (tier > ItemVoltageCore.MAX) {
                high++;
                continue;
            }
            boolean fits = true;
            for (ItemStack q : r.mInputs) fits &= q != null && q.stackSize <= q.getMaxStackSize();
            if (!fits) {
                big++;
                continue;
            }
            tried++;
            fresh(tier);
            m.slots[8] = stick(r);
            for (int i = 0; i < r.mInputs.length; i++) m.slots[AssemblyWork.slotOf(i)] = r.mInputs[i].copy();
            for (int i = 0; i < r.mFluidInputs.length; i++) {
                int at = 0;
                while (m.fluidIn[at] != null && !m.fluidIn[at].isFluidEqual(r.mFluidInputs[i])) at++;
                if (m.fluidIn[at] == null) m.fluidIn[at] = r.mFluidInputs[i].copy();
                else m.fluidIn[at].amount += r.mFluidInputs[i].amount;
            }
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
                    for (int i = 0; i < r.mFluidInputs.length; i++) m.fluidIn[i] = r.mFluidInputs[i].copy();
                    for (int i = 0; i < 25 && m.job == null; i++) step();
                    if (n < 2) {
                        if (m.job != null) odd += "started at " + n + "; ";
                        continue;
                    }
                    if (m.job == null) odd += "didn't start; ";
                    m.slots[1] = null;
                    if (run(r.mOutput, 200_000) != 0) odd += "gave its product without a part; ";
                }
            }
        }
        SelfTest.log(String.format("RIVAL Arcane Assembly Line: %d recipes, %d of them too large for it and %d above a UMV core, %d run, at least %.1f times as fast as GregTech's, at most %.0f%% of its EU", all, big, high, tried, faster, use * 100));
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
                int tier = 8;
                while (tier < 14 && ItemVoltageCore.volts(tier) < Math.abs(r.mEUt)) tier++;
                if (ItemVoltageCore.volts(tier) < Math.abs(r.mEUt) || r.mAmperage > m.amps() || r.mResearchItem == null || r.mOutput == null) continue;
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
