package com.valier.tweaks.machine;

import java.lang.reflect.Proxy;

import net.minecraft.block.Block;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.SelfTest;

import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.interfaces.ICleanroom;
import gregtech.api.interfaces.tileentity.IEnergyConnected;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GlassTier;

/** Part of {@code selftest soloworks}, 2.24.0: batches 42 to 47, beside GregTech's own. */
final class LateSelfTest {

    private interface Part {

        void go() throws Exception;
    }

    private static final ICleanroom CLEAN = (ICleanroom) Proxy.newProxyInstance(
        LateSelfTest.class.getClassLoader(),
        new Class<?>[] { ICleanroom.class },
        (p, q, a) -> q.getReturnType() == int.class ? (Object) 10_000 : q.getReturnType() == boolean.class ? (Object) true : null);

    private final SoloWorkSelfTest t;
    private TileSoloMachine m;
    private double eu, magic;
    private int ticks;
    private long nanos, steps, items;

    private LateSelfTest(SoloWorkSelfTest t) {
        this.t = t;
    }

    static void go(SoloWorkSelfTest t) {
        LateSelfTest l = new LateSelfTest(t);
        for (Part q : new Part[] { l::pile, l::storm, l::transform, l::fishing, l::signals, l::digester, l::chemical }) {
            l.nanos = l.steps = 0;
            try {
                q.go();
                if (l.steps > 0) SelfTest.log(String.format("TPS %s: %.2f us a tick over %d ticks", l.m.kind().title(), l.nanos / 1000.0 / l.steps, l.steps));
            } catch (Throwable e) {
                com.valier.tweaks.ValierTweaks.LOG.error("[ValierTweaks SelfTest] batches 42 to 47", e);
                check(false, "the newest machines ran without an exception (" + e + ")");
            }
            t.clear();
        }
    }

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    private void fresh(int tier) {
        SoloSelfTest.fresh(m);
        if (m instanceof TileGrandMachine) {
            ((TileGrandMachine) m).own = new NBTTagCompound();
            ((TileGrandMachine) m).live = null;
        }
        if (tier > 0) SoloSelfTest.tier(m, tier);
        m.cleanroom = CLEAN;
        m.overclock = 0;
        m.charge = 0;
    }

    private TileGrandMachine stand(GrandKind k) {
        int x = t.bx + 16, z = t.bz + 16;
        MachineShots.grand(t.world, x, t.y, z, k, 3, true);
        TileGrandMachine g = (TileGrandMachine) t.world.getTileEntity(x, t.y, z);
        m = g;
        g.owner = SoloSelfTest.OWNER;
        g.check();
        for (int i = 0; i < 25; i++) g.updateEntity();
        return g;
    }

    private void step(int level) {
        m.eu = m.euCap();
        m.cleanroom = CLEAN;
        m.overclock = level;
        m.charge = level > 0 ? 10_000 : 0;
        long from = System.nanoTime();
        m.updateEntity();
        nanos += System.nanoTime() - from;
        steps++;
        eu += m.euCap() - m.eu;
        magic += level > 0 ? 10_000 - m.charge : 0;
        ticks++;
    }

    /** Runs what is in it to the end, taking everything out: how many of that item, or null for all. */
    private int run(ItemStack want, int level, int most) {
        eu = magic = ticks = 0;
        items = 0;
        int got = 0;
        do {
            step(level);
            for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + m.outs(); i++) if (m.slots[i] != null) {
                if (want == null || TileMachine.same(want, m.slots[i])) got += m.slots[i].stackSize;
                items += m.slots[i].stackSize;
                m.slots[i] = null;
                m.changed = true;
            }
        } while ((m.job != null || m.holding) && ticks < most);
        return got;
    }

    private void reload() {
        NBTTagCompound tag = new NBTTagCompound();
        m.writeToNBT(tag);
        m.readFromNBT(tag);
        ((TileGrandMachine) m).live = null;
    }

    private void put(int dx, int y, int dz, Block b, int meta) {
        t.world.setBlock(m.xCoord + dx, m.yCoord + y, m.zCoord + dz, b, meta, 2);
    }

    // ---- 42 ---------------------------------------------------------------------------------------------------------------------

    private void pile() {
        stand(GrandKind.PILE);
        ItemStack brittle = gregtech.api.enums.ItemList.Block_BrittleCharcoal.get(1);
        String s = "";
        for (int n : new int[] { 1, 64, 576 }) for (int level = 0; level < 4; level += 3) {
            fresh(0);
            for (int left = n, i = 0; left > 0; left -= 64, i++) m.slots[i] = new ItemStack(i % 2 == 0 ? Blocks.log : Blocks.log2, Math.min(64, left), i % 2);
            m.changed = true;
            int got = run(brittle, level, 100_000), theirs = PileWork.nativeTicks(n);
            if (got != n || eu != 0 || ticks > theirs * (level == 0 ? .42 : .12) + 3 || level == 0 && magic != 0) s += n + " logs x" + (level + 1) + ": " + got + " in " + ticks + " of " + theirs + " ticks, " + eu + " EU; ";
            if (n == 64) SelfTest.log(String.format("RIVAL Earthfire Retort x%d: 64 logs in %d ticks, GregTech's pile %d; no EU, %.0f magic", level + 1, ticks, theirs, magic));
        }
        check(m.length == 5 && s.isEmpty(), "Earthfire Retort: 1, 64 and 576 logs, a brittle block each, 2.5 times as fast as a pile, 10 times on magic (" + s + ")");
        fresh(0);
        m.slots[0] = new ItemStack(Blocks.planks, 64);
        for (int i = 0; i < 200; i++) step(0);
        boolean plank = m.job == null && m.slots[0].stackSize == 64;
        fresh(0);
        m.slots[0] = new ItemStack(Blocks.log, 32);
        for (int i = 0; i < 300; i++) step(0);
        boolean busy = m.job != null && m.slots[0] == null;
        reload();
        int got = run(brittle, 0, 10_000);
        fresh(0);
        for (int i = 0; i < 9; i++) m.slots[TileRecipeMachine.IN + i] = new ItemStack(Blocks.dirt, 64);
        m.slots[0] = new ItemStack(Blocks.log, 8);
        for (int i = 0; i < 200; i++) step(0);
        check(plank && busy && got == 32 && m.job == null && m.slots[0].stackSize == 8, "Earthfire Retort: takes no planks, brings its batch over a restart once (" + got + "), and with no room keeps the logs");
    }

    // ---- 43 ---------------------------------------------------------------------------------------------------------------------

    private static final class Sink extends TileEntityChest implements IEnergyConnected {

        long amps, volts, got, most;

        @Override
        public long injectEnergyUnits(ForgeDirection side, long v, long a) {
            long take = Math.min(a, amps);
            volts = Math.max(volts, v);
            most = Math.max(most, take);
            got += take * v;
            return take;
        }

        @Override
        public void updateEntity() {}

        @Override
        public boolean inputEnergyFrom(ForgeDirection side) {
            return true;
        }

        @Override
        public boolean outputsEnergyTo(ForgeDirection side) {
            return false;
        }

        @Override
        public byte getColorization() {
            return -1;
        }

        @Override
        public byte setColorization(byte c) {
            return -1;
        }
    }

    private TileSoloMachine solo(SoloKind k) {
        TileSoloMachine b = t.machine(k, t.bx + 12, t.bz + 12);
        SoloSelfTest.fresh(b);
        b.ledger = null;
        b.owner = SoloSelfTest.OWNER;
        b.check();
        return b;
    }

    private Sink sink(TileSoloMachine b, long amps) {
        ForgeDirection f = ForgeDirection.getOrientation(b.facing);
        int x = b.xCoord + f.offsetX, z = b.zCoord + f.offsetZ;
        t.world.setBlock(x, b.yCoord, z, Blocks.chest, 2, 2);
        Sink s = new Sink();
        s.amps = amps;
        t.world.setTileEntity(x, b.yCoord, z, s);
        return s;
    }

    private void tick(int level) {
        t.world.getWorldInfo().incrementTotalWorldTime(t.world.getTotalWorldTime() + 1);
        m.overclock = level;
        if (level > 0) m.charge = 1000;
        long from = System.nanoTime();
        m.updateEntity();
        nanos += System.nanoTime() - from;
        steps++;
        if (level > 0) magic += 1000 - m.charge;
    }

    private void storm() {
        net.minecraft.world.storage.WorldInfo info = t.world.getWorldInfo();
        long was = info.getWorldTotalTime();
        boolean rain = info.isRaining(), thunder = info.isThundering();
        float r0 = t.world.rainingStrength, r1 = t.world.prevRainingStrength, h0 = t.world.thunderingStrength, h1 = t.world.prevThunderingStrength;
        try {
            Enchantment e = Enchantment.sharpness;
            double each = 1_000_000.0 / e.getWeight();
            String s = "";
            for (int level = 0; level < 4; level += 3) {
                m = solo(SoloKind.ABSORBER);
                m.eu = 0;
                Sink k = sink(m, 1000);
                m.slots[0] = Items.enchanted_book.getEnchantedItemStack(new EnchantmentData(e, e.getMaxLevel()));
                m.changed = true;
                magic = 0;
                int n = 0;
                while (n < 20_000 && (n < 60 || m.eu >= 32)) {
                    tick(level);
                    n++;
                }
                double got = k.got + m.eu;
                ItemStack out = m.slots[TileRecipeMachine.IN];
                if (Math.abs(got - each * 1.1) > 1 || k.volts != 32 || k.most != (level == 0 ? 2 : 8) || out == null || out.getItem() != Items.book || out.hasTagCompound() || m.slots[0] != null) s += "x" + (level + 1) + " " + got + " of " + each + " EU at " + k.most + " A of " + k.volts + " V, left " + out + "; ";
                SelfTest.log(String.format("RIVAL Rune Siphon x%d: a book of the best Sharpness gives %.0f EU (GregTech's %.0f) at %d A (1), %d ticks, %.0f magic", level + 1, got, each, k.most, n, magic));
                t.clear();
            }
            m = solo(SoloKind.ABSORBER);
            m.eu = 0;
            sink(m, 1000);
            ItemStack sword = new ItemStack(Items.diamond_sword);
            sword.addEnchantment(e, 1);
            ItemStack bound = sword.copy();
            bound.getTagCompound().setString("Owner", "someone");
            m.slots[0] = bound;
            m.slots[1] = new ItemStack(Items.diamond_sword);
            m.changed = true;
            for (int i = 0; i < 60; i++) tick(0);
            check(s.isEmpty() && m.eu == 0 && m.slots[0] != null && m.slots[1] != null && !m.pulls(), "Rune Siphon: a tenth more EU a book at twice the amps, eight on magic, the plain book back; leaves gear alone that has unknown marks (" + s + ")");
            for (int i = 0; i < 20_000; i++) tick(0);
            t.clear();

            s = "";
            for (int level = 0; level < 4; level += 3) {
                m = solo(SoloKind.LIGHTNING);
                Sink k = sink(m, 1000);
                m.eu = StormWork.HV_CAP;
                magic = 0;
                int n = 0;
                while (n < 5000 && m.eu > 0) {
                    tick(level);
                    n++;
                }
                double rod = 50_000_000, sent = 0;
                while (rod > 0) {
                    double loss = Math.floor(rod / 100) + 1, out = Math.min(512, Math.floor(Math.max(0, rod - loss) / 512)) * 512;
                    rod -= loss + out;
                    sent += out;
                }
                if (k.volts != 512 || k.most != 512 || k.got < sent * (level == 0 ? 1.2 : 1.6)) s += "x" + (level + 1) + " " + k.got + " of " + sent + "; ";
                SelfTest.log(String.format("RIVAL Storm Spire x%d: %.1f M EU of a strike arrive (GregTech's rod %.1f M), %d ticks, %.0f magic", level + 1, k.got / 1e6, sent / 1e6, n, magic));
                t.clear();
            }
            // a mast to the sky, thunder, and spare fences
            m = solo(SoloKind.LIGHTNING);
            sink(m, 0);
            m.eu = 0;
            Block fence = Casings.IronFence.getBlock();
            for (int y = m.yCoord + 1; y < 200; y++) t.world.setBlock(m.xCoord, y, m.zCoord, fence, 0, 2);
            info.setRaining(true);
            info.setThundering(true);
            t.world.rainingStrength = t.world.prevRainingStrength = t.world.thunderingStrength = t.world.prevThunderingStrength = 1;
            for (int i = 0; i < 3000; i++) tick(0);
            boolean without = m.eu == 0;
            m.slots[0] = new ItemStack(fence, 5);
            m.changed = true;
            int n = 0;
            while (n < 100_000 && m.eu < 1_000_000) {
                tick(0);
                n++;
            }
            int left = m.slots[0] == null ? 0 : m.slots[0].stackSize;
            boolean mast = t.world.getBlock(m.xCoord, 199, m.zCoord) == fence;
            for (int y = m.yCoord + 1; y < 200; y++) t.world.setBlock(m.xCoord, y, m.zCoord, Blocks.air, 0, 2);
            check(s.isEmpty() && without && left == 4 && mast, "Storm Spire: more of a strike arrives than from GregTech's rod; in a thunderstorm it waits for a spare fence, uses one (" + left + " left after " + n + " ticks) and leaves the mast whole (" + s + ")");
            t.clear();
            m = solo(SoloKind.LIGHTNING);
            m.eu = 0;
            nanos = steps = 0;
            for (int i = 0; i < 20_000; i++) tick(0);
        } finally {
            info.incrementTotalWorldTime(was);
            info.setRaining(rain);
            info.setThundering(thunder);
            t.world.rainingStrength = r0;
            t.world.prevRainingStrength = r1;
            t.world.thunderingStrength = h0;
            t.world.prevThunderingStrength = h1;
        }
    }

    // ---- 44, 45, 47 ---------------------------------------------------------------------------------------------------------------

    /** Every recipe of a map in a large machine with one lane: faster than GregTech's own, for less, and all of it comes out. */
    private void every(RecipeMap<?> map, int least, int perfect, String rival) {
        int all = 0, above = 0, off = 0;
        double faster = 1e9, use = 0, boost = 1e9;
        String s = "";
        for (GTRecipe r : map.getAllRecipes()) {
            if (r.mFakeRecipe || r.mHidden) continue;
            if (!r.mEnabled) {
                off++;
                continue;
            }
            int tier = Math.max(least, SoloSelfTest.tierFor(r));
            if (r.mEUt > ItemVoltageCore.volts(11)) {
                above++;
                continue;
            }
            all++;
            for (int level = 0; level < 4; level += 3) {
                fresh(tier);
                SoloSelfTest.load(m, r, 1);
                int got = run(r.mOutputs[0], level, 400_000), wet = 0;
                for (int i = 0; i < m.fluidOut.length; i++) if (m.fluidOut[i] != null) wet += m.fluidOut[i].amount;
                double theirs = r.mDuration, raw = (double) r.mEUt * theirs;
                for (long v = Math.max(32, r.mEUt) * 4L; v <= ItemVoltageCore.volts(tier) && theirs > 1; v *= 4) theirs = Math.max(1, theirs / perfect);
                if (level == 0) {
                    if (theirs > 8) faster = Math.min(faster, theirs / ticks);
                    use = Math.max(use, eu / raw);
                } else if (theirs > 40) boost = Math.min(boost, theirs / ticks);
                if (got != r.mOutputs[0].stackSize || r.mFluidOutputs.length > 0 && wet != r.mFluidOutputs[0].amount || m.slots[0] != null || ticks > Math.max(2, theirs / (level == 0 ? 2 : 7)) || eu > raw * .5)
                    s += r.mOutputs[0].getDisplayName() + " x" + (level + 1) + " " + got + "/" + r.mOutputs[0].stackSize + " and " + wet + " mB in " + ticks + " of " + (int) theirs + ", " + (int) (eu / raw * 100) + "% EU, status " + m.status + "; ";
            }
        }
        SelfTest.log(String.format("RIVAL %s: %d recipes, at least %.1f times as fast as the %s, at least %.1f times on magic, at most %.0f%% of its EU; %d above UMV, %d switched off", m.kind().title(), all, faster, rival, boost, use * 100, above, off));
        check(all > 0 && s.isEmpty(), m.kind().title() + ": all " + all + " recipes, at least twice as fast for half the EU (" + (s.length() > 700 ? s.substring(0, 700) : s) + ")");
    }

    /** One of its blocks gone for a while, and a restart in the middle: it waits, and then makes the thing once. */
    private void gap(GTRecipe r, int tier, int dx, int y, int dz) {
        fresh(tier);
        SoloSelfTest.load(m, r, 8);
        for (int i = 0; i < 3; i++) step(0);
        boolean starts = m.job != null;
        Block was = t.world.getBlock(m.xCoord + dx, m.yCoord + y, m.zCoord + dz);
        int meta = t.world.getBlockMetadata(m.xCoord + dx, m.yCoord + y, m.zCoord + dz);
        put(dx, y, dz, Blocks.air, 0);
        for (int i = 0; i < 21; i++) step(0);
        double at = m.job == null ? -1 : m.job.done;
        for (int i = 0; i < 60; i++) step(0);
        boolean waits = m.job != null && m.job.done == at;
        reload();
        put(dx, y, dz, was, meta);
        int got = run(r.mOutputs[0], 0, 400_000);
        check(starts && waits && got == 8 * r.mOutputs[0].stackSize, m.kind().title() + ": with one block gone it waits, over a restart too, and then makes the eight things once (" + starts + waits + got + ")");
        fresh(tier);
        nanos = steps = 0;
        for (int i = 0; i < 4000; i++) {
            if (m.slots[0] == null || m.slots[0].stackSize < 32) SoloSelfTest.load(m, r, 64 / r.mInputs[0].stackSize);
            step(0);
            for (int q = TileRecipeMachine.IN; q < TileRecipeMachine.IN + m.outs(); q++) m.slots[q] = null;
            for (int q = 0; q < m.fluidOut.length; q++) m.fluidOut[q] = null;
        }
    }

    private static GTRecipe slow(RecipeMap<?> map, int tier) {
        GTRecipe best = null;
        for (GTRecipe r : map.getAllRecipes()) if (r.mEnabled && !r.mFakeRecipe && r.mEUt <= ItemVoltageCore.volts(tier) && (best == null || r.mDuration > best.mDuration)) best = r;
        return best;
    }

    private void transform() {
        stand(GrandKind.TRANSFORM);
        Object[] glass = null;
        for (Object o : Block.blockRegistry) for (int i = 0; i < 16 && glass == null; i++) {
            Integer tier = GlassTier.getGlassBlockTier((Block) o, i);
            if (tier != null && tier >= 4) glass = new Object[] { o, i };
        }
        // facing 3: its depth goes to -z
        for (int d = -2; d <= 2; d++) for (int a = -2; a <= 2; a++) if (d != 0 && Math.abs(a) + Math.abs(d) == 2 || d != 0 && Math.abs(d) == 1 && Math.abs(a) == 1)
            for (int h = 2; h <= 6; h++) put(-a, h, -3 - d, (Block) glass[0], (Integer) glass[1]);
        every(RecipeMaps.molecularTransformerRecipes, 6, 2, "Molecular Transformer");
        GTRecipe r = slow(RecipeMaps.molecularTransformerRecipes, 6);
        gap(r, 6, 0, 4, -1);
        // the lesson: a stack of nether quartz dust is one lane, one after the other
        fresh(6);
        for (GTRecipe q : RecipeMaps.molecularTransformerRecipes.getAllRecipes()) if (q.mEUt <= ItemVoltageCore.volts(6)) SelfTest.log("Prism Inverter makes " + q.mInputs[0].stackSize + " " + q.mInputs[0].getDisplayName() + " into " + q.mOutputs[0].stackSize + " " + q.mOutputs[0].getDisplayName() + ", " + q.mEUt + " EU/t " + q.mDuration + " ticks");
    }

    private void digester() {
        stand(GrandKind.DIGESTER);
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            int far = Math.max(Math.abs(dx), Math.abs(dz)), near = Math.min(Math.abs(dx), Math.abs(dz));
            if (far == 3 && near <= 1 || far == 2 && near == 2) put(dx, 1, -3 + dz, GregTechAPI.sBlockCasings5, 0);
        }
        RecipeMap<?> map = gtnhlanth.api.recipe.LanthanidesRecipeMaps.digesterRecipes;
        int hot = 0, warm = 0;
        for (GTRecipe r : map.getAllRecipes()) {
            hot = Math.max(hot, r.mSpecialValue);
            fresh(Math.max(5, SoloSelfTest.tierFor(r)));
            SoloSelfTest.load(m, r, 1);
            for (int i = 0; i < 3; i++) step(0);
            if (m.job != null && r.mSpecialValue > 1801) warm++;
            SelfTest.log("Solstice Digester makes " + r.mInputs[0].stackSize + " " + r.mInputs[0].getDisplayName() + " and " + r.mFluidInputs[0].amount + " " + r.mFluidInputs[0].getLocalizedName() + " into " + r.mOutputs[0].stackSize + " " + r.mOutputs[0].getDisplayName() + " and " + r.mFluidOutputs[0].amount + " " + r.mFluidOutputs[0].getLocalizedName() + ", " + r.mEUt + " EU/t " + r.mDuration + " ticks " + r.mSpecialValue + " K");
        }
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) if (t.world.getBlock(m.xCoord + dx, m.yCoord + 1, m.zCoord - 3 + dz) == GregTechAPI.sBlockCasings5) put(dx, 1, -3 + dz, GregTechAPI.sBlockCasings5, 6);
        check(warm == 0, "Solstice Digester: cupronickel coils don't do for a hotter recipe (" + warm + ", the hottest " + hot + " K)");
        every(map, 5, 4, "Digester");
        gap(slow(map, 5), 5, 3, 1, -3);
    }

    private void fishing() {
        stand(GrandKind.FISHING);
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) if (Math.abs(dx) > 1 || Math.abs(dz) > 1) put(dx, 1, -4 + dz, Blocks.water, 0);
        String s = "";
        for (int circuit = 14; circuit <= 16; circuit++) {
            GTRecipe r = null;
            for (GTRecipe q : RecipeMaps.fishPondRecipes.getAllRecipes()) if (q.mInputs.length > 0 && q.mInputs[0] != null && q.mInputs[0].getItemDamage() == circuit) r = q;
            if (r == null) {
                s += "no recipe for " + circuit + "; ";
                continue;
            }
            double due = 0;
            for (int i = 0; i < r.mOutputs.length; i++) due += r.mOutputs[i].stackSize * r.getOutputChance(i) / 10000.0;
            for (int tier = 1; tier < 6; tier += 4) for (int level = 0; level < 4; level += 3) {
                fresh(tier);
                m.circuit = circuit;
                eu = magic = ticks = 0;
                long got = 0, from = m.finished;
                // jobs shorter than a tick come and go unseen: count what it says it finished
                while (ticks < 200_000 && (m.job != null || m.holding || m.finished - from < 3000 && ticks < 60_000)) {
                    m.circuit = m.job != null || m.finished - from < 3000 ? circuit : 0;
                    step(level);
                    for (int q = TileRecipeMachine.IN; q < TileRecipeMachine.IN + m.outs(); q++) if (m.slots[q] != null) {
                        got += m.slots[q].stackSize;
                        m.slots[q] = null;
                        m.changed = true;
                    }
                }
                long casts = m.finished - from;
                double theirs = r.mDuration;
                for (long v = Math.max(32, r.mEUt * 2L * (tier + 1)) * 4; v <= ItemVoltageCore.volts(tier); v *= 4) theirs /= 2;
                double fast = theirs / (2 * (tier + 1)) / (ticks / (double) casts), cost = eu / casts / ((double) r.mEUt * r.mDuration), yield = got / (casts * due);
                SelfTest.log(String.format("RIVAL Tideglass Fishery, circuit %d, core %d, x%d: %.1f times the Fishing Port's casts for %.0f%% of its EU, %d casts, %.0f%% of the table's catch", circuit, tier, level + 1, fast, cost * 100, casts, yield * 100));
                if (casts < 50 || fast < (level == 0 ? 2 : 7) || cost > .5 || Math.abs(yield - 1) > (casts < 1000 ? .35 : .15)) s += "circuit " + circuit + " core " + tier + " x" + (level + 1) + " " + casts + " casts, status " + m.status + "; ";
            }
        }
        check(s.isEmpty(), "Tideglass Fishery: fish, junk and treasure as GregTech's table has them, at least twice as fast for half the EU (" + s + ")");
        fresh(1);
        m.circuit = 14;
        step(0);
        boolean starts = m.job != null;
        put(3, 1, -4, Blocks.air, 0);
        for (int i = 0; i < 21; i++) step(0);
        double at = m.job == null ? -1 : m.job.done;
        for (int i = 0; i < 60; i++) step(0);
        boolean waits = m.job != null && m.job.done == at;
        reload();
        put(3, 1, -4, Blocks.water, 0);
        long before = m.finished;
        for (int i = 0; i < 20_000 && m.finished == before; i++) step(0);
        check(starts && waits && m.finished == before + 4, "Tideglass Fishery: without one of its waters it waits, over a restart too, and goes on when it is back (" + starts + waits + m.finished + ")");
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) if (Math.abs(dx) > 1 || Math.abs(dz) > 1) put(dx, 1, -4 + dz, Blocks.air, 0);
    }

    // ---- 48 ---------------------------------------------------------------------------------------------------------------------

    private void court(int shell, int casing, int coil, int pipe) {
        Block custom = gtPlusPlus.core.block.ModBlocks.blockCustomMachineCasings;
        Object[][] metal = { { custom, 0 }, { GregTechAPI.sBlockCasings2, 0 }, { custom, 1 }, { GregTechAPI.sBlockCasings4, 1 }, { GregTechAPI.sBlockCasings4, 2 }, { GregTechAPI.sBlockCasings4, 0 }, { custom, 2 }, { custom, 3 } };
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            int far = Math.max(Math.abs(dx), Math.abs(dz));
            boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
            for (int i = far == 3 && !(corner && dz == -3) ? 1 : 0; i <= 6; i++) {
                if (corner || i == 6) put(dx, i, dz - 3, (Block) metal[shell][0], (Integer) metal[shell][1]);
                else if (i == 0 || far == 2 && (i == 1 || i == 5)) put(dx, i, dz - 3, GregTechAPI.sBlockCasings1, casing);
                else if (far <= 1) put(dx, i, dz - 3, i % 2 == 1 ? GregTechAPI.sBlockCasings5 : GregTechAPI.sBlockCasings2, i % 2 == 1 ? coil : 11 + pipe);
            }
        }
        ((TileGrandMachine) m).live = null;
    }

    private boolean stock(GTRecipe r, int p) {
        int n = 0;
        for (ItemStack q : r.mInputs) {
            if (gregtech.api.util.GTUtility.isAnyIntegratedCircuit(q)) m.circuit = q.getItemDamage();
            else {
                boolean fixed = q.stackSize == 0;
                if (q.stackSize * p > q.getMaxStackSize()) return false;
                ItemStack in = q.copy();
                in.stackSize = fixed ? 1 : q.stackSize * p;
                m.slots[fixed ? 8 : n++] = in;
            }
        }
        for (int i = 0; i < r.mFluidInputs.length; i++) {
            m.fluidIn[i] = r.mFluidInputs[i].copy();
            m.fluidIn[i].amount *= p;
        }
        m.changed = true;
        return true;
    }

    private void chemical() {
        stand(GrandKind.CHEMICAL);
        int all = 0, wide = 0, above = 0;
        double faster = 1e9, use = 0;
        String s = "";
        GTRecipe acid = null, worn = null;
        for (GTRecipe r : RecipeMaps.chemicalPlantRecipes.getAllRecipes()) {
            if (r.mFakeRecipe || r.mHidden || !r.mEnabled) continue;
            int tier = Math.max(2, SoloSelfTest.tierFor(r));
            if (tier > 11) {
                above++;
                continue;
            }
            boolean cat = false;
            for (ItemStack q : r.mInputs) cat |= gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.chemplant.MTEChemicalPlant.isCatalyst(q);
            court(r.mSpecialValue, Math.min(9, tier), 0, 1);
            fresh(tier);
            if (!stock(r, 1)) {
                wide++;
                continue;
            }
            all++;
            if (cat && worn == null && r.mOutputs.length < 3) worn = r;
            if (acid == null && !cat && r.mInputs.length == 2 && r.mFluidInputs.length == 1) acid = r;
            int got = r.mOutputs.length == 0 ? run(null, 0, 400_000) : run(r.mOutputs[0], 0, 400_000), wet = 0, due = r.mOutputs.length == 0 ? 0 : r.mOutputs[0].stackSize;
            for (int i = 0; i < m.fluidOut.length; i++) if (m.fluidOut[i] != null) wet += m.fluidOut[i].amount;
            int want = 0;
            for (int i = 0; i < r.mFluidOutputs.length; i++) want += r.mFluidOutputs[i].amount;
            double theirs = 2.0 * r.mDuration / 1, raw = r.mEUt * theirs; // cupronickel: twice the listed time
            for (long v = Math.max(32, r.mEUt) * 4L; v <= ItemVoltageCore.volts(tier) && theirs > 1; v *= 4) theirs = Math.max(1, theirs / 2);
            if (theirs > 8) faster = Math.min(faster, theirs / ticks);
            use = Math.max(use, eu / raw);
            if ((r.mOutputs.length > 0 && r.getOutputChance(0) == 10000 && got < due) || wet < want && r.mFluidOutputs.length > 0 && r.getFluidOutputChance(0) == 10000 || ticks > Math.max(2, theirs / 2) || eu > raw * .5)
                s += (r.mOutputs.length > 0 ? r.mOutputs[0].getDisplayName() : r.mFluidOutputs[0].getLocalizedName()) + " " + got + "/" + due + " and " + wet + "/" + want + " mB in " + ticks + " of " + (int) theirs + ", " + (int) (eu / raw * 100) + "% EU, tier " + r.mSpecialValue + ", status " + m.status + "; ";
        }
        SelfTest.log(String.format("RIVAL Alembic Court: %d recipes, at least %.1f times as fast as the Chemical Plant with the same blocks, at most %.0f%% of its EU; %d with more than a stack, %d above UMV", all, faster, use * 100, wide, above));
        check(all > 20 && s.isEmpty(), "Alembic Court: " + all + " Chemical Plant recipes, at least twice as fast for half the EU (" + (s.length() > 700 ? s.substring(0, 700) : s) + ")");

        // a catalyst lasts fifty runs with the first pipes, and its carrier comes back once
        ItemStack carrier = gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.EmptyCatalystCarrier.get(1);
        int runs = 0, back = 0;
        if (worn != null) {
            int tier = Math.max(2, SoloSelfTest.tierFor(worn));
            court(worn.mSpecialValue, Math.min(9, tier), 0, 1);
            fresh(tier);
            stock(worn, 1);
            ItemStack cat = m.slots[8];
            long from = m.finished;
            for (int i = 0; i < 80 && m.slots[8] != null; i++) {
                stock(worn, 1);
                m.slots[8] = cat;
                back += run(carrier, 0, 400_000);
                cat = m.slots[8];
            }
            runs = (int) (m.finished - from);
        }
        check(runs == 50 && back == 1, "Alembic Court: a catalyst lasts 50 runs, and its carrier comes back once (" + runs + ", " + back + ")");
        if (acid == null) return;
        int tier = Math.max(2, SoloSelfTest.tierFor(acid));
        court(acid.mSpecialValue, Math.min(9, tier), 0, 1);
        fresh(tier);
        stock(acid, 1);
        for (int i = 0; i < 2; i++) step(0);
        boolean starts = m.job != null;
        put(0, 1, -3, Blocks.air, 0);
        for (int i = 0; i < 21; i++) step(0);
        double at = m.job == null ? -1 : m.job.done;
        for (int i = 0; i < 60; i++) step(0);
        boolean waits = m.job != null && m.job.done == at;
        reload();
        put(0, 1, -3, GregTechAPI.sBlockCasings5, 0);
        long before = m.finished;
        run(null, 0, 100_000);
        check(starts && waits && m.finished == before + 1, "Alembic Court: with a coil gone it waits, over a restart too, and then finishes once (" + starts + waits + (m.finished - before) + ")");
        fresh(tier);
        nanos = steps = 0;
        for (int i = 0; i < 4000; i++) {
            if (m.job == null) stock(acid, 1);
            step(0);
            for (int q = TileRecipeMachine.IN; q < TileRecipeMachine.IN + m.outs(); q++) m.slots[q] = null;
            for (int q = 0; q < m.fluidOut.length; q++) m.fluidOut[q] = null;
        }
        for (int dx = -3; dx <= 3; dx++) for (int dz = -6; dz <= 0; dz++) for (int i = 0; i <= 6; i++) if (!(t.world.getBlock(m.xCoord + dx, m.yCoord + i, m.zCoord + dz) instanceof BlockGrandMachine)) put(dx, i, dz, Blocks.air, 0);
    }

    // ---- 46 ---------------------------------------------------------------------------------------------------------------------

    private void signals() {
        m = solo(SoloKind.SIGNAL_LAMP);
        int x = m.xCoord, y = m.yCoord, z = m.zCoord;
        Block b = m.getBlockType();
        for (int i = 0; i < 3; i++) m.updateEntity();
        int dark = b.getLightValue(t.world, x, y, z);
        t.world.setBlock(x + 1, y, z, Blocks.redstone_block, 0, 3);
        for (int i = 0; i < 25; i++) m.updateEntity();
        int lit = b.getLightValue(t.world, x, y, z);
        nanos = System.nanoTime();
        for (int i = 0; i < 20_000; i++) m.updateEntity();
        double on = (System.nanoTime() - nanos) / 2e7;
        t.world.setBlock(x + 1, y, z, Blocks.air, 0, 3);
        for (int i = 0; i < 25; i++) m.updateEntity();
        int out = b.getLightValue(t.world, x, y, z);
        nanos = System.nanoTime();
        for (int i = 0; i < 20_000; i++) m.updateEntity();
        double off = (System.nanoTime() - nanos) / 2e7;
        SelfTest.log(String.format("TPS Signal Lantern: %.3f us a tick lit, %.3f us dark", on, off));
        check(dark == 0 && lit == 15 && out == 0, "Signal Lantern: dark, 15 beside a redstone block, dark again (" + dark + " " + lit + " " + out + ")");
        t.clear();
        m = solo(SoloKind.OWNER_DETECTOR);
        for (int i = 0; i < 25; i++) m.updateEntity();
        boolean rest = !((TileSignal) m).isArmed() && m.comparator() == 0;
        m.click(net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(t.world));
        for (int i = 0; i < 25; i++) m.updateEntity();
        boolean fake = !((TileSignal) m).isArmed();
        NBTTagCompound tag = new NBTTagCompound();
        m.writeToNBT(tag);
        tag.setByte("BeaconConsent", (byte) 2);
        m.readFromNBT(tag);
        for (int i = 0; i < 25; i++) m.updateEntity();
        boolean armed = ((TileSignal) m).isArmed() && m.comparator() == 0; // its owner isn't online
        tag = new NBTTagCompound();
        m.writeToNBT(tag);
        nanos = System.nanoTime();
        for (int i = 0; i < 20_000; i++) m.updateEntity();
        SelfTest.log(String.format("TPS Oath Beacon: %.3f us a tick armed", (System.nanoTime() - nanos) / 2e7));
        nanos = steps = 0;
        check(rest && fake && armed && tag.getByte("BeaconConsent") == 2, "Oath Beacon: off when placed, no machine can arm it, armed it is saved and gives nothing while its owner is away (" + rest + fake + armed + ")");
    }
}
