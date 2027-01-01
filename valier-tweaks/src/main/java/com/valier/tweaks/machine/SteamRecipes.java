package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import cpw.mods.fml.common.Loader;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/**
 * 2.19.0: Valier machines run GregTech's own recipes, looked up in its recipe maps: the steam machines' maps are here, the
 * single blocks' (2.20.0) in {@link SoloRecipes}. Only used with GregTech there.
 */
final class SteamRecipes {

    static final boolean ON = Loader.isModLoaded("gregtech");
    /** The dearest recipe a steam machine runs, in EU a tick: LV. */
    static final int VOLTAGE = 32;

    private SteamRecipes() {}

    static RecipeMap<?> map(SteamKind k, int mode) {
        switch (k) {
            case WATER_PUMP:
                return null; // Hydrostatic intake. Never fall through to the mixer's recipe map.
            case SQUASHER:
                return RecipeMaps.compressorRecipes;
            case MACERATOR:
                return RecipeMaps.maceratorRecipes;
            case WASHER:
                return mode == 1 ? RecipeMaps.simpleWasherRecipes : RecipeMaps.oreWasherRecipes;
            case SEPARATOR:
                return RecipeMaps.centrifugeRecipes;
            case HAMMER:
                return RecipeMaps.hammerRecipes;
            case FUSER:
                return RecipeMaps.alloySmelterRecipes;
            case FURNACE:
                return mode == 1 ? RecipeMaps.efrSmokingRecipes : mode == 2 ? RecipeMaps.efrBlastingRecipes : RecipeMaps.furnaceRecipes;
            default:
                return RecipeMaps.mixerNonCellRecipes;
        }
    }

    static RecipeMap<?> map(TileRecipeMachine m) {
        return m instanceof TileSoloMachine ? SoloRecipes.map(((TileSoloMachine) m).kind(), m.mode) : map(((TileSteamMachine) m).kind(), m.mode);
    }

    static boolean takes(TileRecipeMachine m, ItemStack s) {
        return m instanceof TileSoloMachine ? SoloRecipes.takes(((TileSoloMachine) m).kind(), m.filter, m.mode, s) : takes(((TileSteamMachine) m).kind(), m.mode, s);
    }

    static boolean takes(TileRecipeMachine m, Fluid f) {
        SoloWork w = m instanceof TileSoloMachine ? SoloWork.of(((TileSoloMachine) m).kind()) : null;
        if (w != null) return f != null && m.wet() && w.takes(f);
        RecipeMap<?> map = map(m);
        return map != null && f != null && m.wet() && (map.containsInput(f)
            || m instanceof TileSoloMachine && ((TileSoloMachine) m).kind() == SoloKind.BREWER && BrewerWork.potion(f));
    }

    static boolean takes(SteamKind k, int mode, ItemStack s) {
        RecipeMap<?> m = map(k, mode);
        return m != null && s != null && (k == SteamKind.FURNACE ? known(m, mode, s) : m.containsInput(s));
    }

    /** For maps whose recipes are made when asked for, and which say yes to any item: asks once for each and remembers. */
    static boolean known(RecipeMap<?> m, int mode, ItemStack s) {
        long key = (long) System.identityHashCode(m) << 34 ^ (long) mode << 32 ^ (long) net.minecraft.item.Item.getIdFromItem(s.getItem()) << 16 ^ s.getItemDamage() & 0xFFFF;
        Boolean known = SMELTS.get(key);
        if (known == null) {
            if (SMELTS.size() > 20_000) SMELTS.clear();
            ItemStack one = s.copy();
            one.stackSize = 64;
            SMELTS.put(key, known = find(m, new ItemStack[] { one }, new FluidStack[0], VOLTAGE, null) != null);
        }
        return known;
    }

    private static final java.util.Map<Long, Boolean> SMELTS = new java.util.HashMap<>();

    static GTRecipe find(RecipeMap<?> map, ItemStack[] in, FluidStack[] fl, long volts, Object last) {
        return map.findRecipeQuery()
            .items(in)
            .fluids(fl)
            .voltage(volts)
            .cachedRecipe((GTRecipe) last)
            .find();
    }

    static ItemStack circuit(int n) {
        return GTUtility.getIntegratedCircuit(n);
    }

    /** A programmed circuit's number; -1: it isn't one. */
    static int circuit(ItemStack s) {
        return s != null && s.getItem() == gregtech.api.enums.ItemList.Circuit_Integrated.getItem() && s.getItemDamage() <= 24 ? s.getItemDamage() : -1;
    }

    /** What is in the machine, as GregTech wants it: no empty entries, the circuit last. */
    static ItemStack[] items(TileRecipeMachine m) {
        List<ItemStack> l = new ArrayList<>(TileRecipeMachine.IN + 1);
        for (int i = 0; i < TileRecipeMachine.IN; i++) if (m.slots[i] != null) l.add(m.slots[i]);
        if (m.circuit > 0) l.add(circuit(m.circuit));
        return l.toArray(new ItemStack[0]);
    }

    static FluidStack[] fluids(TileRecipeMachine m) {
        List<FluidStack> l = new ArrayList<>(2);
        for (FluidStack f : m.fluidIn) if (f != null && f.amount > 0) l.add(f);
        return l.toArray(new FluidStack[0]);
    }

    /**
     * Starts as many recipes at once as its size, what is in it and the room for every output allow: takes what they use
     * and returns the job. Null: nothing to do, or {@code m.why} says why not.
     */
    static TileRecipeMachine.Job start(TileRecipeMachine m) {
        m.why = 0;
        if (m instanceof TileGrandMachine && ((TileGrandMachine) m).kind().focus58(m.mode))
            return FocusWork.start((TileGrandMachine) m);
        SoloWork w = m instanceof TileSoloMachine ? SoloWork.of(((TileSoloMachine) m).kind()) : null;
        if (w != null && !w.draws()) return w.start((TileSoloMachine) m);
        // a potion is brewed from what one tank holds
        Draw d = m instanceof TileSoloMachine && ((TileSoloMachine) m).kind() == SoloKind.BREWER ? Draw.open(m, m.fluidCap()) : Draw.open(m);
        if (d == null) return w != null ? w.start((TileSoloMachine) m) : begin(m);
        try {
            return w != null ? w.start((TileSoloMachine) m) : begin(m);
        } finally {
            d.close();
        }
    }

    private static TileRecipeMachine.Job begin(TileRecipeMachine m) {
        RecipeMap<?> map = map(m);
        ItemStack[] in = items(m);
        FluidStack[] fl = fluids(m);
        if (map == null || in.length == (m.circuit > 0 ? 1 : 0) && fl.length == 0) return null;
        if (alone(m)) { // looks only at the first item it is given: offer each by itself
            for (int i = 0; i < TileRecipeMachine.IN; i++) {
                if (m.slots[i] == null || !takes(m, m.slots[i])) continue;
                TileRecipeMachine.Job j = start(m, map, new ItemStack[] { m.slots[i] }, fl);
                if (j != null) {
                    m.why = 0;
                    return j;
                }
            }
            return null;
        }
        return start(m, map, in, fl);
    }

    /** Books, maps and punch cards: what to print is on a data stick, which stays. */
    private static GTRecipe print(RecipeMap<?> map, ItemStack[] in, FluidStack[] fl, TileSoloMachine m) {
        ItemStack stick = null;
        List<ItemStack> l = new ArrayList<>();
        for (ItemStack s : in) if (stick(s)) stick = stick == null ? s : stick;
        else l.add(s);
        return l.isEmpty() ? null : map.findRecipeQuery().items(l.toArray(new ItemStack[0])).fluids(fl).specialSlot(stick).voltage(m.reach()).find();
    }

    static boolean stick(ItemStack s) {
        return s != null && gregtech.api.enums.ItemList.Tool_DataStick.isStackEqual(s, false, true);
    }

    /** Its recipes are made from one item when asked for. */
    private static boolean alone(TileRecipeMachine m) {
        return m instanceof TileSoloMachine ? SoloRecipes.alone(((TileSoloMachine) m).kind(), m.mode) : ((TileSteamMachine) m).kind() == SteamKind.FURNACE;
    }

    private static TileRecipeMachine.Job start(TileRecipeMachine m, RecipeMap<?> map, ItemStack[] in, FluidStack[] fl) {
        TileSoloMachine solo = m instanceof TileSoloMachine ? (TileSoloMachine) m : null;
        GTRecipe r = solo != null && SoloRecipes.crafts(solo.kind(), m.mode) ? SoloRecipes.craft(m.mode, in[0]) : solo != null && solo.kind() == SoloKind.PRINTER ? print(map, in, fl, solo)
            : find(map, in, fl, solo != null ? solo.reach() : m.volts(), alone(m) ? null : m.last);
        if (r != null) return run(m, r, map.getAmperage(), in, fl);
        return solo != null && solo.kind() == SoloKind.BREWER ? BrewerWork.start(solo) : null;
    }

    /** Starts a recipe that was found, as many at once as it can. */
    static TileRecipeMachine.Job run(TileRecipeMachine m, GTRecipe r, int amps, ItemStack[] in, FluidStack[] fl) {
        return run(m, r, amps, in, fl, null);
    }

    static TileRecipeMachine.Job run(TileRecipeMachine m, GTRecipe r, int amps, ItemStack[] in, FluidStack[] fl,
        FocusWork.Rating optics) {
        TileSoloMachine solo = m instanceof TileSoloMachine ? (TileSoloMachine) m : null;
        int clean = 10_000;
        if (solo != null) {
            if ((m.why = SoloRecipes.refuses(solo, r)) != 0) return null;
            clean = SoloRecipes.clean(solo, r);
        }
        int lanes = optics == null ? m.parallel() : optics.lanes;
        int p = (int) Math.min(lanes, r.maxParallelCalculatedByInputs(lanes, fl, in));
        if (p <= 0) return null;
        p = m.atOnce(r.mEUt, amps, p);
        while (p > 0 && !m.fits(r.mOutputs, r.mFluidOutputs, p)) p--;
        if (p == 0) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        m.last = r;
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.out = copy(r.mOutputs);
        j.fluid = copy(r.mFluidOutputs);
        j.chance = new int[j.out.length];
        for (int i = 0; i < j.out.length; i++) j.chance[i] = (int) ((long) r.getOutputChance(i) * clean / 10_000);
        j.fluidChance = new int[j.fluid.length];
        for (int i = 0; i < j.fluid.length; i++) j.fluidChance[i] = r.getFluidOutputChance(i);
        if (solo != null) p = quickest(solo, r.mEUt, amps, r.mDuration, p, optics);
        j.parallel = p;
        plan(m, j, r.mEUt, amps, r.mDuration, optics);
        if (solo != null && j.total < TileSoloMachine.BATCH) {
            int most = (int) Math.min(100_000, Math.ceil(TileSoloMachine.BATCH / j.total) * p), all = Math.max(p, (int) r.maxParallelCalculatedByInputs(most, fl, in));
            while (all > p && !m.fits(r.mOutputs, r.mFluidOutputs, all)) all = Math.max(p, all * 3 / 4);
            j.total *= (double) all / p;
            j.parallel = p = all;
        }
        if (solo != null) TileSoloMachine.wholeBatch(j);
        r.consumeInput(p, fl, in);
        for (int i = 0; i < TileRecipeMachine.IN; i++) if (m.slots[i] != null && m.slots[i].stackSize <= 0) m.slots[i] = null;
        for (int i = 0; i < m.fluidIn.length; i++) if (m.fluidIn[i] != null && m.fluidIn[i].amount <= 0) m.fluidIn[i] = null;
        return j;
    }

    private static void plan(TileRecipeMachine m, TileRecipeMachine.Job j, int eut, int amps, int duration, FocusWork.Rating optics) {
        if (optics == null) m.plan(j, eut, amps, duration);
        else {
            TileSoloMachine solo = (TileSoloMachine) m;
            solo.planAt(j, eut, amps, duration, optics.volts, optics.power, solo.time() * .95);
        }
    }

    /** How many of at most p to do at once: fewer may leave the amps for one more overclock, and so make more a tick for the same EU. */
    static int quickest(TileSoloMachine m, int eut, int amps, int duration, int p, FocusWork.Rating optics) {
        TileRecipeMachine.Job t = new TileRecipeMachine.Job();
        double may = m.amps() * (double) m.volts(), fast = 0, eu = 0;
        int best = p;
        for (int q = p; q > 0;) {
            t.parallel = q;
            plan(m, t, eut, amps, duration, optics);
            double rate = q / t.total, each = t.power * t.total / q;
            if (q == p || rate > fast * 1.001 && each <= eu * 1.001) {
                best = q;
                fast = rate;
                if (q == p) eu = each;
            }
            double lane = t.power / Math.max(1, amps) / q * 4;
            int next = lane > 0 ? (int) (may / lane) : q;
            if (next >= q) break;
            q = next;
        }
        return best;
    }

    private static ItemStack[] copy(ItemStack[] a) {
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; a != null && i < a.length; i++) l.add(a[i] == null || a[i].getItem() == null ? null : a[i].copy());
        return l.toArray(new ItemStack[0]);
    }

    private static FluidStack[] copy(FluidStack[] a) {
        List<FluidStack> l = new ArrayList<>();
        for (int i = 0; a != null && i < a.length; i++) l.add(a[i] == null ? null : a[i].copy());
        return l.toArray(new FluidStack[0]);
    }

    /** At init: NEI shows the machines beside GregTech's own on their recipes' pages. */
    static void nei() {
        SoloRecipes.nei();
        for (SteamKind k : SteamKind.ALL) for (int i = 0; i < Math.max(1, k.modes.length); i++) {
            RecipeMap<?> m = map(k, i);
            if (m == null) continue;
            nei(m == RecipeMaps.furnaceRecipes ? "smelting" : m.unlocalizedName, "valiertweaks:steam_machine:" + k.ordinal());
        }
    }

    /** What NEI was told at startup: page and machine. */
    static final java.util.Set<String> NEI_SENT = new java.util.LinkedHashSet<>();

    /** GregTech shows some of a list's recipes on pages of their own, such as the alloy smelter's moulding: all of them. */
    static java.util.Set<String> neiPages(String handler) {
        java.util.Set<String> l = new java.util.LinkedHashSet<>();
        l.add(handler);
        Object made = gregtech.api.recipe.RecipeCategories.arcFurnaceRecycling; // GregTech makes them only when first asked for
        for (gregtech.api.recipe.RecipeCategory c : gregtech.api.recipe.RecipeCategory.ALL_RECIPE_CATEGORIES.values()) if (c.recipeMap != null && handler.equals(c.recipeMap.unlocalizedName)) l.add(c.unlocalizedName);
        return l;
    }

    static void nei(String handler, String item) {
        for (String page : neiPages(handler)) neiPage(page, item);
    }

    private static void neiPage(String handler, String item) {
        NEI_SENT.add(handler + " " + item);
        net.minecraft.nbt.NBTTagCompound t = new net.minecraft.nbt.NBTTagCompound();
        t.setString("handlerID", handler);
        t.setString("itemName", item);
        t.setInteger("priority", -10);
        cpw.mods.fml.common.event.FMLInterModComms.sendMessage("NotEnoughItems", "registerCatalystInfo", t);
    }
}
