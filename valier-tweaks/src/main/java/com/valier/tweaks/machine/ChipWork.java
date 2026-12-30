package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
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
 * It takes half the EU that GregTech's takes with all of its bonuses at once. What it was told to make decides which parts it
 * lets in; those wait in drawers of their own, as some circuits want more kinds than it has slots.
 */
final class ChipWork extends GrandWork {

    static final int MIN_TIER = 9, LANES = 64, LONG = 400, STOCK = 4096;
    static final double SHARE = .5;
    private static final String PARTS = "Parts";
    static final RecipeMap<?> MAP = RecipeMapBuilder.of("valiertweaks.recipe.chipworks")
        .maxIO(28, 3, 10, 0)
        .frontend(ChipFrontend::new)
        .dontUseProgressBar()
        .neiTransferRect(130, 24, 16, 18)
        .neiRecipeBackgroundSize(170, 122)
        .neiHandlerInfo(b -> b.setDisplayStack(BlockGrandMachine.item(GrandKind.CHIPWORKS, 1)).setMaxRecipesPerPage(1))
        .build();

    /** One circuit from its real parts. */
    static final class Row {

        ItemStack[] out;
        /** By {@link #name}: the item and how many. */
        final Map<String, ItemStack> in = new LinkedHashMap<>();
        final List<FluidStack> fluid = new ArrayList<>();
        /** What GregTech's takes: plainly, and with every bonus there is. */
        double plain, best;
        int eut, tier;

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

    static String name(ItemStack s) {
        return Item.itemRegistry.getNameForObject(s.getItem()) + "@" + s.getItemDamage();
    }

    static ItemStack stack(String name, int n) {
        int at = name.lastIndexOf('@');
        Item i = at < 1 ? null : (Item) Item.itemRegistry.getObject(name.substring(0, at));
        return i == null ? null : new ItemStack(i, n, Integer.parseInt(name.substring(at + 1)));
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

    // ---- what it was told to make, and the parts for it ---------------------------------------------------------------

    private static List<Row> of(ItemStack out) {
        rows();
        List<Row> l = out == null || made == null ? null : made.get(name(out));
        return l == null ? Collections.<Row>emptyList() : l;
    }

    /** How many of a part it keeps for what it was told to make; 0: it is none of its parts. */
    static int keeps(ItemStack[] make, String part) {
        int n = 0;
        for (ItemStack w : make) if (w != null) for (Row r : of(w)) {
            ItemStack i = r.in.get(part);
            if (i != null) n = Math.max(n, Math.max(2 * i.stackSize, Math.min(STOCK, i.stackSize * LANES)));
        }
        return n;
    }

    @Override
    boolean makes(ItemStack s) {
        return s != null && s.getItem() != null && !of(s).isEmpty();
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return s != null && s.getItem() != null && !s.hasTagCompound() && keeps(make, name(s)) > 0;
    }

    @Override
    boolean takes(Fluid f) {
        for (Row r : rows()) for (FluidStack q : r.fluid) if (q.getFluid() == f) return true;
        return false;
    }

    /** The drawers: parts by name. */
    static NBTTagCompound parts(TileGrandMachine m) {
        return m.own.getCompoundTag(PARTS); // without any: an empty one that is not kept
    }

    static boolean room(TileGrandMachine m, ItemStack s) {
        if (s == null || s.getItem() == null || s.hasTagCompound()) return false;
        String k = name(s);
        return parts(m).getInteger(k) < keeps(m.filter, k);
    }

    static boolean slot(int i) {
        return i >= 0 && i < TileRecipeMachine.IN || i == ComponentSlots.FIRST || i == ComponentSlots.FIRST + 1;
    }

    /** Puts what lies in its slots into the drawers, and gives back what it has no use for any more. */
    static void sweep(TileGrandMachine m) {
        NBTTagCompound t = parts(m);
        for (int i = 0; i < m.slots.length; i++) {
            if (!slot(i) || m.slots[i] == null || !room(m, m.slots[i])) continue;
            String k = name(m.slots[i]);
            t.setInteger(k, t.getInteger(k) + m.slots[i].stackSize);
            m.own.setTag(PARTS, t);
            m.slots[i] = null;
            m.changed = true;
        }
        if (m.job != null || t.hasNoTags()) return;
        for (Object o : t.func_150296_c().toArray()) {
            String k = (String) o;
            int n = t.getInteger(k);
            if (n > 0 && keeps(m.filter, k) > 0) continue;
            ItemStack s = stack(k, 1);
            for (int i = TileRecipeMachine.IN; s != null && n > 0 && i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) if (m.slots[i] == null) {
                m.slots[i] = s.copy();
                n -= m.slots[i].stackSize = Math.min(n, Math.min(64, s.getMaxStackSize()));
            }
            if (n > 0) t.setInteger(k, n);
            else t.removeTag(k);
            m.changed = true;
            return; // one kind at a time
        }
    }

    static void broken(TileGrandMachine m) {
        NBTTagCompound t = parts(m);
        for (Object o : t.func_150296_c()) for (int n = t.getInteger((String) o); n > 0; n -= 64) {
            ItemStack s = stack((String) o, Math.min(64, n));
            if (s != null) m.getWorldObj().spawnEntityInWorld(new EntityItem(m.getWorldObj(), m.xCoord + .5, m.yCoord + .5, m.zCoord + .5, s));
        }
        m.own.removeTag(PARTS);
    }

    private static long pours(TileSoloMachine m, FluidStack f) {
        long n = 0;
        for (FluidStack q : m.fluidIn) if (q != null && q.isFluidEqual(f)) n += q.amount;
        return n;
    }

    /** How many of a circuit its parts and fluids are enough for. */
    private static int enough(TileGrandMachine m, Row r) {
        NBTTagCompound t = parts(m);
        long n = LANES;
        for (Map.Entry<String, ItemStack> e : r.in.entrySet()) n = Math.min(n, t.getInteger(e.getKey()) / e.getValue().stackSize);
        for (FluidStack f : r.fluid) if (n > 0) n = Math.min(n, pours(m, f) / f.amount);
        return (int) n;
    }

    @Override
    String[] pages() {
        return new String[] { MAP.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (!told(m.filter)) return "Put the circuit under Make";
        if (m.job != null) return null;
        String lack = null;
        int few = Integer.MAX_VALUE;
        for (ItemStack w : m.filter) for (Row r : of(w)) {
            if (r.tier > m.tier()) {
                if (lack == null) lack = "Core: " + gregtech.api.enums.GTValues.VN[r.tier] + " or higher";
                continue;
            }
            NBTTagCompound t = parts(m);
            int kinds = 0;
            String s = null;
            for (Map.Entry<String, ItemStack> e : r.in.entrySet()) {
                int left = e.getValue().stackSize - t.getInteger(e.getKey());
                if (left > 0 && kinds++ == 0) s = "Lacks " + left + " " + e.getValue().getDisplayName();
            }
            for (FluidStack f : r.fluid) {
                long left = f.amount - pours(m, f);
                if (left > 0 && kinds++ == 0) s = "Lacks " + left + " mB " + f.getLocalizedName();
            }
            if (kinds > 0 && kinds < few) {
                few = kinds;
                lack = kinds > 1 ? s + ", and " + (kinds - 1) + " more" : s;
            }
        }
        return lack;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (!told(m.filter)) {
            m.why = TileSoloMachine.PICK;
            return null;
        }
        int why = 0;
        for (ItemStack w : m.filter) for (Row r : of(w)) {
            if (r.tier > m.tier()) {
                if (why == 0) why = TileSoloMachine.BETTER_CORE;
                continue;
            }
            int have = enough(m, r);
            if (have < 1) {
                if (!parts(m).hasNoTags()) why = TileSoloMachine.LACKS;
                continue;
            }
            double each = r.eu() * m.power(), one = each / (m.amps() * (double) m.volts());
            int p = (int) Math.max(1, Math.min(have, LONG / one));
            ItemStack[] out = new ItemStack[r.out.length + 1];
            for (int i = 0; i < r.out.length; i++) out[i] = r.out[i].copy();
            out[r.out.length] = r.out[0].copy(); // on magic, now and then once more
            while (p > 0 && !m.fits(out, null, p)) p = p * 3 / 4;
            if (p < 1) {
                m.why = TileRecipeMachine.FULL;
                return null;
            }
            TileRecipeMachine.Job j = new TileRecipeMachine.Job();
            j.out = out;
            j.chance = sure(out.length);
            j.chance[r.out.length] = 0;
            j.fluid = new FluidStack[0];
            j.fluidChance = new int[0];
            j.parallel = p;
            j.total = Math.max(2, Math.ceil(one * p));
            j.power = each * p / j.total;
            j.eut = (int) Math.max(1, Math.min(Integer.MAX_VALUE, Math.ceil(j.power / p)));
            NBTTagCompound t = parts(m);
            for (Map.Entry<String, ItemStack> e : r.in.entrySet()) {
                int left = t.getInteger(e.getKey()) - e.getValue().stackSize * p;
                if (left > 0) t.setInteger(e.getKey(), left);
                else t.removeTag(e.getKey());
            }
            for (FluidStack f : r.fluid) {
                long left = (long) f.amount * p;
                for (int i = 0; i < m.fluidIn.length && left > 0; i++) if (m.fluidIn[i] != null && m.fluidIn[i].isFluidEqual(f)) {
                    int go = (int) Math.min(left, m.fluidIn[i].amount);
                    m.fluidIn[i].amount -= go;
                    left -= go;
                }
            }
            tidy(m);
            m.why = 0;
            m.changed = true;
            return j;
        }
        m.why = why;
        return null;
    }

    /** At x4 one in ten is made twice, from the parts for one. */
    @Override
    void done(TileSoloMachine m, TileRecipeMachine.Job j) {
        double b = j.done <= 0 ? 1 : j.bonus / j.done;
        j.chance[j.chance.length - 1] = b <= 1 ? 0 : (int) Math.round(500 * (b - 1) / b); // done with b again when it is given
    }
}
