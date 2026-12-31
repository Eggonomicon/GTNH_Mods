package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.NaniteTier;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import tectech.recipe.TecTechRecipeMaps;
import tectech.thing.CustomItemList;

/**
 * 2.25.0, the Stillpoint Forge: GregTech's five Bose-Einstein machines in one. The molten fluids go in as they are; it stills
 * them itself for half the EU. The nanites live in it and are not used up. As in GregTech's, their number is the speed, but every
 * nanite that is good enough for a part works on it: a better one is not slower, and other fluids don't clog it. Twice as fast as
 * GregTech's with the same nanites, at the same power, so half the EU for each.
 */
final class StillWork extends DrawerWork {

    static final int MIN_TIER = 12, SWARM = 30_720;
    static final double SHARE = .5;
    static final String NANITES = "Nanites";

    static final class Row extends DrawerWork.Row {

        /** Of GregTech's: how many nanite ticks for each grade of nanites, and EU for what it stills. */
        final int[] steps = new int[11];
        double stills;
        int eut, best;

        @Override
        double eu() {
            return stills * SHARE;
        }

        int ticks() {
            int n = 0;
            for (int s : steps) n += s;
            return n;
        }
    }

    private static List<Row> rows;
    private static Map<String, List<Row>> made;
    private static Map<String, Integer> grades;
    private static final Map<String, String> SAME = new HashMap<>();

    static boolean available() {
        return MachineProfile.gregTech() && CustomItemList.Machine_Multi_BECGenerator.hasBeenSet() && CustomItemList.Machine_Multi_BECAssembler.hasBeenSet();
    }

    static ItemStack donor() {
        return available() ? CustomItemList.Machine_Multi_BECGenerator.get(1) : null;
    }

    static ItemStack second() {
        return CustomItemList.Machine_Multi_BECAssembler.get(1);
    }

    static List<Row> rows() {
        if (rows != null) return rows;
        List<Row> l = new ArrayList<>();
        if (!available()) return l;
        Map<Fluid, GTRecipe> still = new HashMap<>();
        for (GTRecipe r : TecTechRecipeMaps.condensateGeneratorRecipes.getAllRecipes()) if (r.mEnabled && r.mFluidOutputs.length > 0) still.putIfAbsent(r.mFluidOutputs[0].getFluid(), r);
        Map<String, List<Row>> m = new HashMap<>();
        next: for (GTRecipe r : TecTechRecipeMaps.condensateAssemblingRecipes.getAllRecipes()) {
            NaniteTier[] n = r.getMetadata(GTRecipeConstants.NANITE_TIERS);
            FluidStack[] c = r.getMetadata(GTRecipeConstants.CONDENSATE_INPUT);
            if (!r.mEnabled || r.mFakeRecipe || n == null || n.length == 0) continue;
            Row w = new Row();
            if (c != null) for (FluidStack f : c) if (f != null) {
                GTRecipe q = still.get(f.getFluid());
                if (q == null) continue next;
                double times = f.amount / (double) q.mFluidOutputs[0].amount;
                w.fluid.add(new FluidStack(q.mFluidInputs[0].getFluid(), (int) Math.ceil(q.mFluidInputs[0].amount * times)));
                w.stills += times * q.mEUt * q.mDuration;
            }
            for (ItemStack i : r.mInputs) if (i != null) {
                ItemStack has = w.in.computeIfAbsent(same(name(i)), k -> new ItemStack(i.getItem(), 0, i.getItemDamage()));
                has.stackSize += i.stackSize;
            }
            for (int i = 0; i < n.length; i++) { // as GregTech's shares them out
                w.steps[n[i].tier] += r.mDuration / n.length + (i < r.mDuration % n.length ? 1 : 0);
                w.best = Math.max(w.best, n[i].tier);
            }
            w.eut = r.mEUt;
            w.tier = Math.max(MIN_TIER, Math.min(13, ItemVoltageCore.requiredTier(r.mEUt)));
            w.out = new ItemStack[] { r.mOutputs[0].copy() };
            l.add(w);
            m.computeIfAbsent(name(w.out[0]), k -> new ArrayList<>()).add(w);
        }
        made = m;
        if (MachineProfile.loaded() && !l.isEmpty()) rows = l;
        return l;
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
        return new String[] { TecTechRecipeMaps.condensateAssemblingRecipes.unlocalizedName, TecTechRecipeMaps.condensateGeneratorRecipes.unlocalizedName };
    }

    @Override
    String thing() {
        return "item to make";
    }

    /** As GregTech's: any circuit of a tier, and any mod's plate of a metal. */
    private static String same(String name) {
        return SAME.computeIfAbsent(name, k -> {
            ItemStack s = stack(k, 1), u = s == null ? null : GTOreDictUnificator.get_nocopy(false, s);
            return u == null || u.getItem() == null ? k : name(u);
        });
    }

    @Override
    String part(String name) {
        return same(name);
    }

    // ---- the nanites ----------------------------------------------------------------------------------------------------

    /** 1 to 10, or 0: no nanite. */
    static int grade(String name) {
        if (grades == null) {
            Map<String, Integer> g = new HashMap<>();
            for (NaniteTier t : NaniteTier.values()) if (t.getStack() != null) g.put(name(t.getStack()), t.tier);
            grades = g;
        }
        return grades.getOrDefault(name, 0);
    }

    /** How many work on a part that asks for this grade. */
    static int swarm(TileGrandMachine m, int grade) {
        NBTTagCompound t = m.own.getCompoundTag(NANITES);
        long n = 0;
        for (Object o : t.func_150296_c()) if (grade((String) o) >= grade) n += t.getInteger((String) o);
        return (int) Math.min(SWARM, n);
    }

    /** A recipe that takes nanites gets its fill first; the others join the swarm. */
    private int joins(TileGrandMachine m, String name) {
        return grade(name) == 0 || !told(m.filter) ? 0 : Math.max(0, SWARM - m.own.getCompoundTag(NANITES).getInteger(name));
    }

    @Override
    int room(TileGrandMachine m, ItemStack s) {
        String k = label(s);
        if (k == null) return 0;
        return room(m, k) + joins(m, k);
    }

    @Override
    void put(TileGrandMachine m, String name, int n) {
        int part = Math.min(n, room(m, name));
        add(m, PARTS, name, part);
        add(m, NANITES, name, n - part);
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return super.takes(make, mode, s) || s != null && s.getItem() != null && !s.hasTagCompound() && told(make) && grade(name(s)) > 0;
    }

    @Override
    void back(TileGrandMachine m) {
        if (!parts(m).hasNoTags()) super.back(m);
        if (!told(m.filter)) for (Object o : m.own.getCompoundTag(NANITES).func_150296_c().toArray()) {
            back(m, NANITES, (String) o);
            return;
        }
    }

    // ---- its work -------------------------------------------------------------------------------------------------------

    /** Ticks for the nanites alone. */
    private static double works(TileGrandMachine m, int[] steps) {
        double t = 0;
        for (int g = 1; g < steps.length; g++) if (steps[g] > 0) t += steps[g] * SHARE / Math.max(1, swarm(m, g));
        return t;
    }

    @Override
    String lacks(TileGrandMachine m, DrawerWork.Row r) {
        int g = ((Row) r).best;
        if (swarm(m, g) > 0) return null;
        for (NaniteTier t : NaniteTier.values()) if (t.tier == g && t.getStack() != null) return "Lacks " + t.getStack().getDisplayName() + " or better";
        return "Lacks better nanites";
    }

    @Override
    double eu(TileGrandMachine m, DrawerWork.Row r) {
        return ((Row) r).eut * works(m, ((Row) r).steps) + r.eu();
    }

    @Override
    double ticks(TileGrandMachine m, DrawerWork.Row r) {
        return Math.max(works(m, ((Row) r).steps), eu(m, r) / (m.amps() * (double) m.volts()));
    }

    @Override
    void begun(TileGrandMachine m, DrawerWork.Row r, TileRecipeMachine.Job j) {
        Row w = (Row) r;
        j.extra = new NBTTagCompound();
        j.extra.setIntArray("StillSteps", w.steps);
        j.extra.setInteger("StillEUt", w.eut);
        j.extra.setDouble("StillEU", w.eu());
        j.extra.setInteger("StillSwarm", swarm(m, 1));
    }

    /** More nanites join in the middle of a long job: what is left of it goes faster at once. */
    @Override
    void swept(TileGrandMachine m) {
        TileRecipeMachine.Job j = m.job;
        if (j == null || j.extra == null || !j.extra.hasKey("StillSteps")) return;
        int now = swarm(m, 1);
        if (now <= j.extra.getInteger("StillSwarm")) return;
        j.extra.setInteger("StillSwarm", now);
        double t = works(m, j.extra.getIntArray("StillSteps")), eu = j.extra.getInteger("StillEUt") * t + j.extra.getDouble("StillEU");
        double total = Math.max(2, Math.ceil(Math.max(t, eu / (m.amps() * (double) m.volts())) * j.parallel));
        if (total >= j.total) return;
        double f = total / j.total;
        j.total = total;
        j.done *= f;
        j.bonus *= f;
        j.power = eu * j.parallel / total;
        j.eut = (int) Math.max(1, Math.min(Integer.MAX_VALUE, Math.ceil(j.power / j.parallel)));
        m.changed = true;
    }

    @Override
    String busy(TileGrandMachine m) {
        return "At work with " + String.format("%,d", swarm(m, 1)) + " nanites";
    }
}
