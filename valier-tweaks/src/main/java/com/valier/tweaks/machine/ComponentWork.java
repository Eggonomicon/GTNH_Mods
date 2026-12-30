package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import goodgenerator.api.recipe.GoodGeneratorRecipeMaps;
import goodgenerator.loader.Loaders;
import gregtech.api.GregTechAPI;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.api.util.GlassTier;

/** One component line. Keep recipe voltage, casing tier and glass tier independent. */
final class ComponentWork extends SoloWork {
    private static final RecipeMap<?> MAP = GoodGeneratorRecipeMaps.componentAssemblyLineRecipes;
    private static final String CASE = "CoALCasing", CORE = "CoALCore", AIR = "CoALCleanAir";

    @Override String[] pages() { return new String[] { MAP.unlocalizedName }; }

    @Override boolean takes(Fluid f) { return f != null && MAP.containsInput(f); }

    @Override boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return s != null && !GTUtility.isAnyIntegratedCircuit(s) && MAP.containsInput(s);
    }

    @Override String note(TileSoloMachine base) {
        TileGrandMachine m = (TileGrandMachine) base;
        Frame f = m.live instanceof Frame ? (Frame) m.live : null;
        return f == null || !f.ok ? "43 casings of one tier, UV glass"
            : ItemVoltageCore.NAME[Math.min(f.tier, ItemVoltageCore.NAME.length - 1)] + " casings";
    }

    /** Shape.offset uses one-based height. Three 5 by 5 layers, starting one block up. */
    private static final class Frame {
        int checked, facing, tier, glass;
        boolean ok;

        boolean socket(TileGrandMachine m, int i) {
            int h = i / 25 + 2, d = i / 5 % 5 + 1, a = i % 5 - 2;
            int[] o = Shape.offset(m.facing, a, h, d);
            int x = m.xCoord + o[0], y = m.yCoord + o[1], z = m.zCoord + o[2];
            World w = m.getWorldObj();
            if (w == null || !w.blockExists(x, y, z)) return false;
            Block b = w.getBlock(x, y, z);
            if (b == null) return false;
            int meta = w.getBlockMetadata(x, y, z);
            if (Math.abs(a) == 2) {
                Integer t = GlassTier.getGlassBlockTier(b, meta);
                if (t == null || t < 8) return false;
                if (glass == 0) glass = t;
                return t == glass;
            }
            if (h == 4 && d == 5 && a != 0)
                return b == GregTechAPI.sBlockCasings8 && meta == 7;
            if (b != Loaders.componentAssemblylineCasing || meta < 0 || meta > 13) return false;
            if (tier == 0) tier = meta + 1;
            return meta + 1 == tier;
        }

        // All 75 at the start, every 40 ticks of a job and just before its end; nothing on the other ticks.
        int check(TileGrandMachine m, boolean full) {
            if (m.length != 7) return 0;
            int elapsed = m.clock - checked;
            if (facing == m.facing && elapsed >= 0 && (elapsed == 0 || !full && elapsed < (ok ? 40 : 10))) return ok ? tier : 0;
            checked = m.clock;
            facing = m.facing;
            ok = false;
            glass = tier = 0;
            for (int i = 0; i < 75; i++) if (!socket(m, i)) return 0;
            ok = true;
            return tier;
        }
    }

    private static int frame(TileGrandMachine m, boolean full) {
        if (!(m.live instanceof Frame)) m.live = new Frame();
        return ((Frame) m.live).check(m, full);
    }

    private static boolean stop(TileGrandMachine m, int why) {
        m.why = why;
        return false;
    }

    static boolean ready(TileGrandMachine m) {
        TileRecipeMachine.Job j = m.job;
        if (j == null) return true;
        NBTTagCompound n = j.extra;
        if (m.kind() != GrandKind.COMPONENT || n == null || !n.hasKey(AIR, 1)
            || n.getInteger(CASE) < 1 || n.getInteger(CASE) > 14 || n.getInteger(CORE) < 1
            || j.parallel < 1 || j.eut <= 0) return stop(m, TileRecipeMachine.STOPPED);
        if (m.tier() < n.getInteger(CORE) || m.volts() < j.eut) return stop(m, TileSoloMachine.BETTER_CORE);
        if (n.getBoolean(AIR) && SoloRecipes.cleanness(m.cleanroom) < 10000)
            return stop(m, TileSoloMachine.NO_CLEANROOM);
        if (frame(m, j.total - j.done <= 12) < n.getInteger(CASE))
            return stop(m, TileSoloMachine.LACKS);
        m.why = 0;
        return true;
    }

    private static boolean clean(GTRecipe r) {
        return Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.CLEANROOM));
    }

    private static int gates(TileGrandMachine m, GTRecipe r) {
        if (r == null || !r.mEnabled || r.mFakeRecipe || r.mDuration < 1 || r.mEUt < 1
            || r.mInputs.length == 0 || r.mOutputs.length != 1 || r.mFluidOutputs.length != 0
            || r.mSpecialItems != null || r.mNeedsEmptyOutput) return TileRecipeMachine.IDLE;
        if (r.mEUt > m.volts() || m.tier() < 1) return TileSoloMachine.BETTER_CORE;
        // The native controller and high casings are researched in their own recipes.
        // Never treat a research-bearing custom entry as an ordinary production run.
        if (r.getMetadata(GTRecipeConstants.RESEARCH_ITEM) != null
            || r.getMetadata(GTRecipeConstants.SCANNING) != null
            || r.getMetadata(GTRecipeConstants.RESEARCH_STATION_DATA) != null)
            return TileSoloMachine.NO_RESEARCH;
        if (Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.LOW_GRAVITY))) return TileSoloMachine.NO_LOW_GRAVITY;
        int why = SoloRecipes.refuses(m, r);
        if (why != 0) return why;
        if (clean(r) && SoloRecipes.cleanness(m.cleanroom) < 10000) return TileSoloMachine.NO_CLEANROOM;
        if (r.mSpecialValue < 1 || r.mSpecialValue > 14
            || r.getMetadataOrDefault(GTRecipeConstants.COAL_CASING_TIER, r.mSpecialValue) != r.mSpecialValue)
            return TileSoloMachine.LACKS;
        ItemStack out = r.mOutputs[0];
        if (out == null || out.getItem() == null || out.stackSize <= 0 || out.stackSize > 64
            || r.getOutputChance(0) != 10000) return TileRecipeMachine.IDLE;
        boolean selector = false;
        for (int i = 0; i < r.mInputs.length; i++) {
            ItemStack s = r.mInputs[i];
            if (s == null || s.stackSize < 0 || r.getInputChance(i) != 10000) return TileRecipeMachine.IDLE;
            if (s.stackSize == 0) {
                if (selector || m.circuit == 0 || !TileMachine.same(s, SteamRecipes.circuit(m.circuit)))
                    return TileSoloMachine.PICK;
                selector = true;
            }
        }
        if (selector != (m.circuit > 0)) return TileSoloMachine.PICK;
        for (int i = 0; i < r.mFluidInputs.length; i++)
            if (r.mFluidInputs[i] == null || r.mFluidInputs[i].amount <= 0 || r.getFluidInputChance(i) != 10000)
                return TileRecipeMachine.IDLE;
        return 0;
    }

    /** Scratch copies let GT unify and pool split stacks without a partial live debit. */
    private static final class Batch {
        final ItemStack[] slots = new ItemStack[TileRecipeMachine.IN];
        final FluidStack[] tanks;
        final List<ItemStack> items = new ArrayList<>();
        final List<FluidStack> liquids = new ArrayList<>();

        Batch(TileGrandMachine m) { tanks = new FluidStack[m.fluidIn.length]; }

        boolean read(TileGrandMachine m) {
            for (int i = 0; i < slots.length; i++) {
                ItemStack s = m.slots[i];
                if (s == null) continue;
                if (s.stackSize <= 0 || s.stackSize > Math.min(64, s.getMaxStackSize())
                    || GTUtility.isAnyIntegratedCircuit(s)) return false;
                for (int k = 0; k < i; k++) if (m.slots[k] == s) return false;
                slots[i] = s.copy();
                items.add(slots[i]);
            }
            if (items.isEmpty()) return false;
            if (m.circuit > 0) items.add(SteamRecipes.circuit(m.circuit));
            for (int i = 0; i < tanks.length; i++) {
                FluidStack f = m.fluidIn[i];
                if (f == null) continue;
                if (f.amount <= 0) return false;
                for (int k = 0; k < i; k++) if (m.fluidIn[k] == f) return false;
                tanks[i] = f.copy();
                liquids.add(tanks[i]);
            }
            return true;
        }

        boolean paidExactly(TileGrandMachine m, GTRecipe r, int n) {
            long want = 0, spent = 0;
            for (ItemStack need : r.mInputs) want += need.stackSize;
            for (int i = 0; i < slots.length; i++) if (slots[i] != null) {
                int left = slots[i].stackSize;
                if (left < 0 || left > m.slots[i].stackSize) return false;
                spent += m.slots[i].stackSize - left;
            }
            if (want == 0 || spent != want * n) return false;
            want = spent = 0;
            for (FluidStack need : r.mFluidInputs) want += need.amount;
            for (int i = 0; i < tanks.length; i++) if (tanks[i] != null) {
                int left = tanks[i].amount;
                if (left < 0 || left > m.fluidIn[i].amount) return false;
                spent += m.fluidIn[i].amount - left;
            }
            return spent == want * n;
        }

        void commit(TileGrandMachine m) {
            for (int i = 0; i < slots.length; i++) if (slots[i] != null) {
                if (slots[i].stackSize == 0) m.slots[i] = null;
                else m.slots[i].stackSize = slots[i].stackSize;
            }
            for (int i = 0; i < tanks.length; i++) if (tanks[i] != null) {
                if (tanks[i].amount == 0) m.fluidIn[i] = null;
                else m.fluidIn[i].amount = tanks[i].amount;
            }
        }
    }

    @Override TileRecipeMachine.Job start(TileSoloMachine base) {
        TileGrandMachine m = (TileGrandMachine) base;
        m.why = TileRecipeMachine.IDLE;
        if (m.kind() != GrandKind.COMPONENT || m.job != null || m.mode != 0
            || m.circuit < 0 || m.circuit > 24) return null;
        Batch b = new Batch(m);
        if (!b.read(m)) return null;
        ItemStack[] items = b.items.toArray(new ItemStack[0]);
        FluidStack[] fluids = b.liquids.toArray(new FluidStack[0]);
        GTRecipe r = MAP.findRecipeQuery().items(items).fluids(fluids).voltage(m.volts()).find();
        m.why = gates(m, r);
        if (m.why != 0 || !(r.maxParallelCalculatedByInputs(1, fluids, items) >= 1.0)) return null;
        if (!m.fits(r.mOutputs, r.mFluidOutputs, 1)) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        int tier = frame(m, true);
        if (tier < r.mSpecialValue) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        // Native casing bonus halves time per excess tier. Round up before VT clocking.
        int divisor = 1 << (tier - r.mSpecialValue);
        int duration = (int) ((r.mDuration + (long) divisor - 1) / divisor);
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.out = new ItemStack[] { r.mOutputs[0].copy() };
        j.chance = new int[] { 10000 };
        j.fluid = new FluidStack[0];
        j.fluidChance = new int[0];
        int most = m.parallel(), p = m.atOnce(r.mEUt, MAP.getAmperage(), (int) Math.min(most, r.maxParallelCalculatedByInputs(most, fluids, items)));
        while (p > 1 && !m.fits(r.mOutputs, r.mFluidOutputs, p)) p--;
        j.parallel = p;
        m.plan(j, r.mEUt, MAP.getAmperage(), duration);
        if (j.total < TileSoloMachine.BATCH) {
            int batch = (int) Math.min(100_000, Math.ceil(TileSoloMachine.BATCH / j.total) * p), all = Math.max(p, (int) r.maxParallelCalculatedByInputs(batch, fluids, items));
            while (all > p && !m.fits(r.mOutputs, r.mFluidOutputs, all)) all = Math.max(p, all * 3 / 4);
            j.total *= (double) all / p;
            j.parallel = p = all;
        }
        TileSoloMachine.wholeBatch(j);
        j.extra = new NBTTagCompound();
        j.extra.setInteger(CASE, tier);
        j.extra.setInteger(CORE, m.tier());
        j.extra.setBoolean(AIR, clean(r));
        r.consumeInput(p, fluids, items);
        if (!b.paidExactly(m, r, p)) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        b.commit(m);
        m.last = r;
        m.saveSoon();
        return j;
    }
}
