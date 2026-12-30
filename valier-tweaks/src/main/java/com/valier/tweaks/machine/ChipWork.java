package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ValierTweaks;

import gregtech.api.enums.ItemList;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMapBuilder;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.metadata.NanochipAssemblyMatrixTierKey;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeBuilder;
import gregtech.api.util.GTRecipeConstants;
import gregtech.common.tileentities.machines.multi.nanochip.util.CircuitCalibration;
import gregtech.common.tileentities.machines.multi.nanochip.util.CircuitComponent;

/**
 * 2.25.0, the Runelight Chipworks: GregTech's Nanochip Assembly Complex with all of its modules, in one. Real parts go in and
 * the finished circuit comes out: every step between them is added up from GregTech's own recipes, so it follows the pack.
 * It takes half the EU that GregTech's takes with all of its bonuses at once. For its drawers see {@link DrawerWork}.
 */
final class ChipWork extends DrawerWork {

    static final int MIN_TIER = 9;
    static final double SHARE = .5;
    static final RecipeMap<?> MAP = RecipeMapBuilder.of("valiertweaks.recipe.chipworks")
        .maxIO(28, 3, 10, 0)
        .frontend(ChipFrontend::new)
        .dontUseProgressBar()
        .neiTransferRect(130, 24, 16, 18)
        .neiRecipeBackgroundSize(170, 122)
        .neiHandlerInfo(b -> b.setDisplayStack(BlockGrandMachine.item(GrandKind.CHIPWORKS, 1)).setMaxRecipesPerPage(1))
        .build();

    /** One circuit from its real parts. */
    static final class Row extends DrawerWork.Row {

        /** What GregTech's takes: plainly, and with every bonus there is. */
        double plain, best;
        int eut;

        @Override
        double eu() {
            return best * SHARE;
        }
    }

    private static List<Row> rows;
    private static Map<String, List<Row>> made;

    static boolean available() {
        return MachineProfile.gregTech() && ItemList.Machine_Multi_NanochipAssemblyComplex.hasBeenSet() && ItemList.NanoChipModule_AssemblyMatrix.hasBeenSet();
    }

    static ItemStack donor() {
        return available() ? ItemList.Machine_Multi_NanochipAssemblyComplex.get(1) : null;
    }

    // ---- GregTech's steps, added up -----------------------------------------------------------------------------------

    private static final class Step {

        GTRecipe r;
        double best;
        long runs;
    }

    /** What is left of a step's EU with all that makes it cheaper: calibration, casings, lasers, water. */
    private static double best(RecipeMap<?> map, GTRecipe r) {
        if (map == RecipeMaps.nanochipAssemblyMatrixRecipes) {
            CircuitCalibration c = (CircuitCalibration) r.getMetadataOrDefault(GTRecipeConstants.CIRCUIT_CALIBRATION_TYPE, null);
            return Math.pow(.95, Math.max(0, 14 - r.getMetadataOrDefault(NanochipAssemblyMatrixTierKey.INSTANCE, 1))) * (c == CircuitCalibration.SPECIAL ? 1 : .64);
        }
        return map == RecipeMaps.nanochipBoardProcessorRecipes ? .56 : map == RecipeMaps.nanochipEtchingArray ? .02 : map == RecipeMaps.nanochipOpticalOrganizer ? .13 : .8;
    }

    private static List<RecipeMap<?>> maps() {
        List<RecipeMap<?>> l = new ArrayList<>();
        Collections.addAll(l, RecipeMaps.nanochipAssemblyMatrixRecipes, RecipeMaps.nanochipPartProcessorRecipes, RecipeMaps.nanochipBoardProcessorRecipes, RecipeMaps.nanochipCuttingChamber,
            RecipeMaps.nanochipEncasementWrapper, RecipeMaps.nanochipEtchingArray, RecipeMaps.nanochipOpticalOrganizer, RecipeMaps.nanochipSuperconductorSplitter, RecipeMaps.nanochipWireTracer,
            RecipeMaps.nanochipBiologicalCoordinator);
        return l;
    }

    /**
     * Adds up the steps to these: {@code want} by component id. Steps that give more than one thing are run as often as the one
     * most wanted needs. {@code also}: the second of two ways, for those with a choice of rubber. Null: it can't be made whole.
     */
    private static Row add(Map<Integer, List<Step>> by, Map<Integer, Long> want, Step top, boolean also, Row row) {
        Map<Integer, Step> of = new HashMap<>();
        Map<Step, Step> runs = new IdentityHashMap<>(); // a step and its count here
        Map<Integer, Long> need = want;
        for (int pass = 0; pass < 40; pass++) {
            boolean moved = false;
            for (Map.Entry<Integer, Long> e : need.entrySet()) {
                int id = e.getKey();
                if (!want.containsKey(id) && real(id) != null || top != null && id == CircuitComponent.CosmologicalStrands.metaId) continue; // that one: see the rack below
                List<Step> l = by.get(id);
                if (l == null) return null;
                Step s = l.get(also && l.size() > 1 && l.get(0).r.mInputs.length == l.get(1).r.mInputs.length && l.get(0).r.mFluidInputs.length == 0 ? 1 : 0);
                of.put(id, s);
                Step n = runs.computeIfAbsent(s, k -> new Step());
                long times = (e.getValue() + gives(s.r, id) - 1) / gives(s.r, id);
                if (times > n.runs) {
                    n.runs = times;
                    moved = true;
                }
            }
            if (!moved) break;
            need = new HashMap<>(want);
            for (Map.Entry<Step, Step> e : runs.entrySet()) inputs(e.getKey(), e.getValue().runs, need);
        }
        if (top != null) {
            use(row, top, 1);
            need = new HashMap<>();
            inputs(top, 1, need);
        } else need = new HashMap<>();
        for (Map.Entry<Step, Step> e : runs.entrySet()) {
            use(row, e.getKey(), e.getValue().runs);
            inputs(e.getKey(), e.getValue().runs, need);
        }
        for (Map.Entry<Integer, Long> e : need.entrySet()) {
            ItemStack r = real(e.getKey());
            if (r == null || want.containsKey(e.getKey()) && top == null) continue;
            String k = name(r);
            ItemStack has = row.in.get(k);
            if (has == null) row.in.put(k, has = new ItemStack(r.getItem(), 0, r.getItemDamage()));
            has.stackSize += e.getValue();
        }
        return row;
    }

    private static void use(Row row, Step s, long runs) {
        double eu = (double) s.r.mEUt * s.r.mDuration * runs;
        row.plain += eu;
        row.best += eu * s.best;
        row.eut = Math.max(row.eut, s.r.mEUt);
        for (FluidStack f : s.r.mFluidInputs) if (f != null) {
            FluidStack has = null;
            for (FluidStack q : row.fluid) if (q.isFluidEqual(f)) has = q;
            if (has == null) row.fluid.add(has = new FluidStack(f, 0));
            has.amount += f.amount * runs;
        }
    }

    private static void inputs(Step s, long runs, Map<Integer, Long> need) {
        for (ItemStack i : s.r.mInputs) if (i != null) need.merge(i.getItemDamage(), i.stackSize * runs, Long::sum);
    }

    private static long gives(GTRecipe r, int id) {
        for (ItemStack o : r.mOutputs) if (o != null && o.getItemDamage() == id) return o.stackSize;
        return 1;
    }

    private static ItemStack real(int id) {
        CircuitComponent c = CircuitComponent.tryGetFromMetaId(id);
        return c == null || c.isProcessed || c.realComponent == null ? null : (ItemStack) c.realComponent.get();
    }

    static List<Row> rows() {
        if (rows != null) return rows;
        List<Row> l = new ArrayList<>();
        if (!available()) return l;
        Map<Integer, List<Step>> by = new HashMap<>();
        List<Step> last = new ArrayList<>();
        for (RecipeMap<?> map : maps()) for (GTRecipe r : map.getAllRecipes()) {
            if (!r.mEnabled || r.mFakeRecipe) continue;
            Step s = new Step();
            s.r = r;
            s.best = best(map, r);
            for (ItemStack o : r.mOutputs) if (o != null) by.computeIfAbsent(o.getItemDamage(), k -> new ArrayList<>()).add(s);
            if (map == RecipeMaps.nanochipAssemblyMatrixRecipes) last.add(s);
        }
        for (Step s : last) {
            ItemStack out = real(s.r.mOutputs[0].getItemDamage());
            if (out == null) continue; // only a step
            Map<Integer, Long> want = new HashMap<>();
            inputs(s, 1, want);
            Map<Integer, Long> steps = new HashMap<>();
            for (Map.Entry<Integer, Long> e : want.entrySet()) if (real(e.getKey()) == null) steps.put(e.getKey(), e.getValue());
            Row first = null;
            for (int way = 0; way < 2; way++) {
                Row row = add(by, steps, s, way == 1, new Row());
                if (row == null) continue;
                out.stackSize = s.r.mOutputs[0].stackSize;
                row.out = new ItemStack[] { out.copy() };
                if (first != null && first.in.keySet().equals(row.in.keySet())) continue;
                if (first == null) first = row;
                l.add(row);
            }
        }
        // The rack of the last circuit, and with it the strands that its residue spins: three kinds at once. Two of them come back
        // as items for that circuit, as many as the third, so that one is paid for here.
        Map<Integer, Long> want = new HashMap<>();
        want.put(CircuitComponent.LostQuantumCircuitRack.metaId, 1L);
        want.put(CircuitComponent.MacrocosmicStrands.metaId, 4L);
        want.put(CircuitComponent.PulsatingWhiteDwarfMatterStrands.metaId, 4L);
        Row rack = add(by, want, null, false, new Row());
        if (rack != null) {
            rack.out = new ItemStack[] { real(CircuitComponent.LostQuantumCircuitRack.metaId), real(CircuitComponent.MacrocosmicStrands.metaId), real(CircuitComponent.PulsatingWhiteDwarfMatterStrands.metaId) };
            rack.out[1].stackSize = rack.out[2].stackSize = 4;
            l.add(rack);
        }
        Map<String, List<Row>> m = new HashMap<>();
        for (Row r : l) {
            r.tier = Math.min(13, ItemVoltageCore.requiredTier(r.eut));
            for (ItemStack o : r.out) m.computeIfAbsent(name(o), k -> new ArrayList<>()).add(r);
        }
        made = m;
        if (MachineProfile.loaded() && !l.isEmpty()) rows = l;
        return l;
    }

    /** Once all recipes are there: its page in NEI. */
    static void page() {
        if (!available()) return;
        List<Row> l = rows();
        for (Row r : l) try {
            List<ItemStack> in = new ArrayList<>();
            for (ItemStack i : r.in.values()) in.add(i.copy());
            int eut = (int) ItemVoltageCore.volts(r.tier) / 16 * 15;
            GTRecipeBuilder.builder()
                .itemInputs(in.toArray(new ItemStack[0]))
                .fluidInputs(r.fluid.toArray(new FluidStack[0]))
                .itemOutputs(r.out)
                .eut(eut)
                .duration((int) Math.max(1, Math.min(Integer.MAX_VALUE, Math.ceil(r.eu() / eut))))
                .addTo(MAP);
        } catch (RuntimeException e) {
            ValierTweaks.LOG.error("No NEI page for {}", r.out[0], e);
        }
        ValierTweaks.LOG.info("[Machines] The Chipworks knows {} circuits, {} pages", l.size(), MAP.getAllRecipes().size());
    }

    @Override
    List<Row> of(ItemStack out) {
        rows();
        List<Row> l = out == null || made == null ? null : made.get(name(out));
        return l == null ? Collections.<Row>emptyList() : l;
    }

    @Override
    List<Row> all() {
        return rows();
    }

    @Override
    String[] pages() {
        return new String[] { MAP.unlocalizedName };
    }
}
