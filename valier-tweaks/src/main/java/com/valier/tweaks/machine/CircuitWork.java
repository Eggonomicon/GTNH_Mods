package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import bartworks.API.enums.CircuitImprint;
import bartworks.API.recipe.BartWorksRecipeMaps;
import gregtech.api.GregTechAPI;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.metadata.PCBFactoryUpgrade;
import gregtech.api.recipe.metadata.PCBFactoryUpgradeKey;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.api.util.GlassTier;

/** One physical line. No generic circuit assembler fallback and no virtual nanite hatches. */
final class CircuitWork extends SoloWork {
    private static final int DIE = 8;
    private static final String IMPRINT = "CircuitImprint";
    private final boolean pcb;
    private final RecipeMap<?> map;

    CircuitWork(GrandKind k) {
        if (k != GrandKind.PCB && k != GrandKind.CIRCUIT_LINE) throw new IllegalArgumentException();
        pcb = k == GrandKind.PCB;
        map = pcb ? RecipeMaps.pcbFactoryRecipes : BartWorksRecipeMaps.circuitAssemblyLineRecipes;
    }

    @Override String[] pages() { return new String[] { map.unlocalizedName }; }
    @Override boolean takes(Fluid f) { return f != null && map.containsInput(f); }

    @Override boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return s != null && !GTUtility.isAnyIntegratedCircuit(s)
            && (map.containsInput(s) || !pcb && die(s) != null);
    }

    private static CircuitImprint die(ItemStack s) {
        if (s == null || s.stackSize <= 0) return null;
        CircuitImprint id = CircuitImprint.findCircuitImprintByImprintStack(s);
        return id != null && TileMachine.same(id.imprint.get(1), s) ? id : null;
    }

    /** Last input is reserved for the one-time engraving. Route all insertion paths here. */
    static boolean slot(TileGrandMachine m, int index, ItemStack s) {
        if (m.kind() != GrandKind.CIRCUIT_LINE) return true;
        if (s == null || s.stackSize <= 0 || GTUtility.isAnyIntegratedCircuit(s)) return false;
        if (index == DIE) return !m.own.hasKey(IMPRINT) && die(s) != null;
        return index >= 0 && index < 6 && die(s) == null
            && BartWorksRecipeMaps.circuitAssemblyLineRecipes.containsInput(s);
    }

    /** The parts of its circuit's recipes that an item is, among those that go with what is in it already. */
    static int wants(TileGrandMachine m, ItemStack s) {
        CircuitImprint id = bound(m);
        if (id == null) id = die(m.slots[DIE]);
        if (id == null) return !m.own.hasKey(IMPRINT) && m.slots[DIE] == null && die(s) != null ? 1 << DIE : 0;
        int all = 0;
        for (GTRecipe r : BartWorksRecipeMaps.circuitAssemblyLineRecipes.getAllRecipes()) {
            if (r.mInputs.length > 6 || !(r.mSpecialItems instanceof ItemStack) || !TileMachine.same(id.imprint.get(1), (ItemStack) r.mSpecialItems)) continue;
            int bits = 0;
            boolean goes = true;
            for (int i = 0; i < 6 && goes; i++) {
                ItemStack has = m.slots[i], need = i < r.mInputs.length ? r.mInputs[i] : null;
                if (has != null) goes = need != null && GTUtility.areStacksEqual(need, has, true);
                if (need != null && GTUtility.areStacksEqual(need, s, true)) bits |= 1 << i;
            }
            if (goes) all |= bits;
        }
        return all;
    }

    @Override String note(TileSoloMachine base) {
        TileGrandMachine m = (TileGrandMachine) base;
        if (pcb) return PcbWing.note(m, probe(m).wing);
        CircuitImprint id = bound(m);
        return id == null ? "Imprint in slot 9, parts by NEI's order" : "Makes " + id.circuit.get(1).getDisplayName();
    }

    private static CircuitImprint bound(TileGrandMachine m) {
        if (!m.own.hasKey(IMPRINT, 3)) return null;
        return CircuitImprint.IMPRINT_LOOKUPS_BY_IDS.get(m.own.getInteger(IMPRINT));
    }

    private static boolean block(TileGrandMachine m, Probe p, int i) {
        int a = i % 5 - 2, d = 2 + i / 5;
        int[] o = Shape.offset(m.facing, a, 2, d);
        int x = m.xCoord + o[0], y = m.yCoord + o[1], z = m.zCoord + o[2];
        World w = m.getWorldObj();
        if (w == null || !w.blockExists(x, y, z)) return false;
        Block b = w.getBlock(x, y, z);
        if (b == null) return false;
        int meta = w.getBlockMetadata(x, y, z);
        boolean board = m.kind() == GrandKind.PCB;
        if (Math.abs(a) == 2) {
            Integer tier = GlassTier.getGlassBlockTier(b, meta);
            if (board) return tier != null;
            if (tier == null) return false;
            if (p.glass < 0) p.glass = tier;
            return tier >= 4 && p.glass == tier;
        }
        if (board) return b == GregTechAPI.sBlockCasings8 && meta == 11;
        return a == 0 ? b == GregTechAPI.sBlockCasings3 && meta == 10
            : b == GregTechAPI.sBlockCasings2 && meta == 5;
    }

    private static final class Probe {
        final PcbWing.Probe wing = new PcbWing.Probe();
        boolean seen;
        int tick, facing, glass;
        boolean ok;
    }

    private static Probe probe(TileGrandMachine m) {
        Probe p = m.live instanceof Probe ? (Probe) m.live : null;
        if (p == null || p.facing != m.facing) {
            p = new Probe();
            p.facing = m.facing;
            m.live = p;
        }
        return p;
    }

    // All fifteen at the start, every 40 ticks of a job and just before its end; nothing on the other ticks.
    private static boolean hardware(TileGrandMachine m, boolean full) {
        if (m.length <= 0) return false;
        Probe p = probe(m);
        if (!full && p.seen && m.clock - p.tick < (p.ok ? 40 : 10)) return p.ok;
        p.seen = true;
        p.tick = m.clock;
        p.glass = -1;
        p.ok = false;
        for (int i = 0; i < 15; i++) if (!block(m, p, i)) return false;
        return p.ok = true;
    }

    private static boolean stop(TileGrandMachine m, int why) {
        m.why = why;
        return false;
    }

    /** Before paying, including the first tick after an NBT reload. Keep the paid job on a pause. */
    static boolean ready(TileGrandMachine m) {
        return ready(m, 12);
    }

    static boolean ready(TileGrandMachine m, double workTicks) {
        TileRecipeMachine.Job j = m.job;
        if (j == null) return true;
        boolean board = m.kind() == GrandKind.PCB;
        NBTTagCompound n = j.extra;
        if (n == null || n.getInteger("CircuitWork") != (board ? 1 : 2)
            || j.parallel < 1 || j.eut <= 0 || !n.hasKey("NeedsCleanAir", 1))
            return stop(m, TileRecipeMachine.STOPPED);
        if (m.volts() < j.eut) return stop(m, TileSoloMachine.BETTER_CORE);
        if (n.getBoolean("NeedsCleanAir") && SoloRecipes.cleanness(m.cleanroom) < 10000)
            return stop(m, TileSoloMachine.NO_CLEANROOM);
        if (!board) {
            CircuitImprint id = bound(m);
            if (id == null || !n.hasKey(IMPRINT, 3) || id.id != n.getInteger(IMPRINT))
                return stop(m, TileSoloMachine.PICK);
        }
        int grade = n.getInteger("BoardGrade");
        if (grade > 1 && (m.circuit != grade || PcbWing.more(m, probe(m).wing, j.total - j.done <= workTicks)
            < Math.max(1, n.getInteger("BoardExtraLanes")))) return stop(m, TileSoloMachine.LACKS);
        if (board && !BioChamberWork.ready(m, j)) return stop(m, TileSoloMachine.LACKS);
        if (!hardware(m, j.total - j.done <= workTicks)) return stop(m, TileRecipeMachine.STOPPED);
        m.why = 0;
        return true;
    }

    private static boolean clean(GTRecipe r) {
        return r.mSpecialValue == -200 || r.mSpecialValue == -300
            || Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.CLEANROOM));
    }

    private static int checks(TileGrandMachine m, GTRecipe r, CircuitImprint imprint, List<ItemStack> inputs) {
        if (r == null || !r.mEnabled || r.mFakeRecipe || r.mDuration <= 0 || r.mEUt <= 0
            || r.mInputs.length == 0 || r.mOutputs.length == 0 || r.mFluidInputs.length == 0
            || r.mFluidOutputs.length != 0 || r.mNeedsEmptyOutput) return TileRecipeMachine.IDLE;
        if (r.mEUt > m.volts()) return TileSoloMachine.BETTER_CORE;
        if (r.getMetadata(GTRecipeConstants.RESEARCH_ITEM) != null
            || r.getMetadata(GTRecipeConstants.SCANNING) != null
            || r.getMetadata(GTRecipeConstants.RESEARCH_STATION_DATA) != null)
            return TileSoloMachine.NO_RESEARCH;
        int reason = SoloRecipes.refuses(m, r);
        if (reason != 0) return reason;
        if (clean(r) && SoloRecipes.cleanness(m.cleanroom) < 10000) return TileSoloMachine.NO_CLEANROOM;
        // Reject unknown environment requirements instead of discarding them on save.
        if ((r.mSpecialValue != 0 && r.mSpecialValue != -200)
            || Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.LOW_GRAVITY))) return TileRecipeMachine.IDLE;
        for (int i = 0; i < r.mOutputs.length; i++) {
            ItemStack s = r.mOutputs[i];
            if (s == null || s.stackSize <= 0 || r.getOutputChance(i) != 10000)
                return TileRecipeMachine.IDLE;
        }
        for (int i = 0; i < r.mFluidInputs.length; i++)
            if (r.mFluidInputs[i] == null || r.mFluidInputs[i].amount <= 0 || r.getFluidInputChance(i) != 10000)
                return TileRecipeMachine.IDLE;
        boolean board = m.kind() == GrandKind.PCB;
        PCBFactoryUpgrade upgrade = r.getMetadata(PCBFactoryUpgradeKey.INSTANCE);
        if (!(board ? PcbWing.permitted(m, r) : r.getMetadata(GTRecipeConstants.PCB_NANITE_MATERIAL) == null)
            || upgrade != null && upgrade != PCBFactoryUpgrade.NONE && !(board && upgrade == PCBFactoryUpgrade.BIO)) return TileSoloMachine.LACKS;
        if (board) {
            if (r.mSpecialItems != null) return TileSoloMachine.LACKS;
        } else if (!(r.mSpecialItems instanceof ItemStack) || imprint == null
            || !TileMachine.same(imprint.imprint.get(1), (ItemStack) r.mSpecialItems)
            || inputs.size() != r.mInputs.length) return TileSoloMachine.PICK;
        int selectors = 0;
        for (int i = 0; i < r.mInputs.length; i++) {
            ItemStack need = r.mInputs[i];
            if (need == null || need.stackSize < 0 || r.getInputChance(i) != 10000) return TileRecipeMachine.IDLE;
            if (board && need.stackSize == 0 && TileMachine.same(need, SteamRecipes.circuit(m.circuit))) {
                selectors++;
                continue;
            }
            if (need.stackSize == 0) return TileSoloMachine.LACKS;
            if (!board && (!GTUtility.areStacksEqual(need, inputs.get(i), true)
                || inputs.get(i).stackSize < need.stackSize)) return TileSoloMachine.PICK;
        }
        return board && (selectors != 1 || r.mInputs.length < 2) ? TileSoloMachine.PICK : 0;
    }

    @Override TileRecipeMachine.Job start(TileSoloMachine base) {
        TileGrandMachine m = (TileGrandMachine) base;
        m.why = TileSoloMachine.PICK;
        if (m.job != null || m.kind() != (pcb ? GrandKind.PCB : GrandKind.CIRCUIT_LINE)
            || (pcb ? m.circuit < 1 || m.circuit > 3 : m.circuit != 0)) return null;
        boolean fine = pcb && m.mode == 1;
        boolean engrave = !pcb && !m.own.hasKey(IMPRINT);
        CircuitImprint imprint = null;
        if (!pcb) {
            imprint = engrave ? die(m.slots[DIE]) : bound(m);
            if (imprint == null || (!engrave && m.slots[DIE] != null && die(m.slots[DIE]) != imprint)
                || m.slots[6] != null || m.slots[7] != null)
                return null;
        }
        List<ItemStack> inputs = new ArrayList<>();
        for (int i = 0; i < (pcb ? TileRecipeMachine.IN : 6); i++) {
            ItemStack s = m.slots[i];
            if (s == null) continue;
            if (s.stackSize <= 0 || GTUtility.isAnyIntegratedCircuit(s)
                || !pcb && (i != inputs.size() || die(s) != null)) return null;
            inputs.add(s);
        }
        if (inputs.isEmpty()) return null;
        if (pcb) inputs.add(SteamRecipes.circuit(m.circuit));
        ItemStack[] items = inputs.toArray(new ItemStack[0]);
        FluidStack[] liquids = SteamRecipes.fluids(m);
        if (liquids.length == 0) return null;
        GTRecipe r = map.findRecipeQuery().items(items).fluids(liquids)
            .specialSlot(pcb ? null : imprint.imprint.get(1)).voltage(m.volts()).find();
        m.why = checks(m, r, imprint, inputs);
        if (m.why != 0) return null;
        if (!hardware(m, true)) {
            m.why = TileRecipeMachine.STOPPED;
            return null;
        }
        boolean bio = pcb && BioChamberWork.required(r);
        int more = pcb ? PcbWing.more(m, probe(m).wing, true) : 0;
        if (pcb && m.circuit > 1 && more == 0) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        int eut = bio ? (int) Math.ceil(r.mEUt * Math.sqrt(2)) : r.mEUt; // GregTech's price for a second structure
        int most = m.parallel() + more, p = m.atOnce(eut, map.getAmperage(), (int) Math.min(most, r.maxParallelCalculatedByInputs(most, liquids, items)));
        while (p > 0 && !m.fits(r.mOutputs, r.mFluidOutputs, p * (fine ? 2 : 1))) p--;
        if (p < 1 || !(r.maxParallelCalculatedByInputs(1, liquids, items) >= 1)) {
            if (p < 1) m.why = TileRecipeMachine.FULL;
            return null;
        }
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.out = new ItemStack[r.mOutputs.length];
        j.chance = new int[j.out.length];
        for (int i = 0; i < j.out.length; i++) {
            j.out[i] = GrandWork.times(r.mOutputs[i], r.mOutputs[i].stackSize * (fine ? 2 : 1));
            j.chance[i] = 10000;
        }
        j.fluid = new FluidStack[0];
        j.fluidChance = new int[0];
        j.parallel = p;
        j.eut = r.mEUt;
        j.extra = new NBTTagCompound();
        j.extra.setInteger("CircuitWork", pcb ? 1 : 2);
        j.extra.setBoolean("NeedsCleanAir", clean(r));
        if (pcb && m.circuit > 1) j.extra.setInteger("BoardGrade", m.circuit);
        if (bio && !BioChamberWork.link(m, j)) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        int time = r.mDuration * (fine ? 4 : 1);
        j.parallel = p = SteamRecipes.quickest(m, eut, map.getAmperage(), time, p, null);
        // Bind the simultaneous bonus before a short-job group extends the duration.
        if (pcb && m.circuit > 1) j.extra.setInteger("BoardExtraLanes", Math.max(1, p - (most - more)));
        m.plan(j, eut, map.getAmperage(), time);
        j.eut = r.mEUt;
        if (j.total < TileSoloMachine.BATCH) {
            int batch = (int) Math.min(100_000, Math.ceil(TileSoloMachine.BATCH / j.total) * p), all = Math.max(p, (int) r.maxParallelCalculatedByInputs(batch, liquids, items));
            while (all > p && !m.fits(j.out, j.fluid, all)) all = Math.max(p, all * 3 / 4);
            j.total *= (double) all / p;
            j.parallel = p = all;
        }
        TileSoloMachine.wholeBatch(j);
        if (!pcb) j.extra.setInteger(IMPRINT, imprint.id);
        // One payment, the imprint apart from the parts
        r.consumeInput(p, liquids, items);
        if (engrave) {
            m.slots[DIE].stackSize--;
            m.own.setInteger(IMPRINT, imprint.id);
        }
        for (int i = 0; i < TileRecipeMachine.IN; i++)
            if (m.slots[i] != null && m.slots[i].stackSize <= 0) m.slots[i] = null;
        for (int i = 0; i < m.fluidIn.length; i++)
            if (m.fluidIn[i] != null && m.fluidIn[i].amount <= 0) m.fluidIn[i] = null;
        m.last = r;
        m.saveSoon();
        return j;
    }
}
