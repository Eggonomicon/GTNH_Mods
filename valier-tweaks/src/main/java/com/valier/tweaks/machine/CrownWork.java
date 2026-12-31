package com.valier.tweaks.machine;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.Materials;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.api.util.OverclockCalculator;
import gregtech.common.misc.WirelessNetworkManager;
import tectech.loader.recipe.Godforge;
import tectech.recipe.TecTechRecipeMaps;
import tectech.thing.CustomItemList;
import tectech.thing.metaTileEntity.multi.godforge.upgrade.ForgeOfGodsUpgrade;

/**
 * 2.26.0, the Empyrean Crown: GregTech's Forge of the Gods and its four modules in one. What it is told to make says which of
 * them it is. It ascends seven times, by the very items GregTech's asks for in its upgrades, but they stay in it and aren't used
 * up, and there are no shards, no milestones and no star to feed. At each ascension it has the lanes, the heat and the voltage
 * of a GregTech module with every upgrade that comes before the next of these; half the time, and an overclock costs no more EU.
 */
final class CrownWork extends DrawerWork {

    static final int MIN_TIER = 12, STEPS = 7, KEEP = 1 << 22, BATCH = 20;
    static final int SMELT = 0, MELT = 1, PLASMA = 2, EXOTIC = 3;
    static final double TIME = .5, POWER = .75;
    static final String OFFER = "Offer", HAUL = "Haul", NET = "Net";
    /** Of GregTech's before its next offering: the fuel factor it can burn at, the upgrades it can have, and its rings. */
    private static final int[] FUEL = { 1, 6, 6, 19, 37, 184, 184, 184 }, UPGRADES = { 0, 6, 7, 11, 26, 29, 30, 31 }, RINGS = { 0, 0, 0, 0, 1, 2, 2, 3 };
    private static final int[] BASE = { 1024, 512, 512, 64 };

    static final class Row extends DrawerWork.Row {

        int kind, rank, heat, eut, ticks;
        ItemStack[] item = {};
        int[] chance = {};
        FluidStack[] pours = {};
        /** GregTech's at one ascension: that, ticks, EU. */
        double[] rival;

        @Override
        double eu() {
            return (double) eut * ticks;
        }
    }

    private static List<Row> rows;
    private static Map<String, List<Row>> made;
    private static Map<Fluid, List<Row>> poured;
    private static Set<Fluid> drinks;
    /** For each ascension: all it asks for up to there. */
    private static List<Map<String, Integer>> offers;
    private static final Map<String, String> SAME = new HashMap<>();

    static boolean available() {
        return MachineProfile.gregTech() && CustomItemList.Machine_Multi_ForgeOfGods.hasBeenSet() && CustomItemList.Machine_Multi_SmeltingModule.hasBeenSet(); // its offerings are known only after our recipes are made
    }

    static ItemStack donor() {
        return CustomItemList.Machine_Multi_ForgeOfGods.hasBeenSet() ? CustomItemList.Machine_Multi_ForgeOfGods.get(1) : null;
    }

    static ItemStack second() {
        return CustomItemList.Machine_Multi_SmeltingModule.get(1);
    }

    // ---- what there is --------------------------------------------------------------------------------------------------

    static List<Map<String, Integer>> offers() {
        if (offers != null) return offers;
        List<Map<String, Integer>> l = new ArrayList<>();
        Map<String, Integer> all = new LinkedHashMap<>();
        for (ForgeOfGodsUpgrade u : new ForgeOfGodsUpgrade[] { ForgeOfGodsUpgrade.START, ForgeOfGodsUpgrade.FDIM, ForgeOfGodsUpgrade.GPCI, ForgeOfGodsUpgrade.QGPIU, ForgeOfGodsUpgrade.CD,
            ForgeOfGodsUpgrade.EE, ForgeOfGodsUpgrade.END }) {
            if (!u.hasExtraCost()) return Collections.emptyList();
            for (ItemStack s : u.getExtraCostNoNulls()) all.merge(same(name(s)), s.stackSize, Integer::sum);
            l.add(new LinkedHashMap<>(all));
        }
        return offers = l;
    }

    /** How many times it has ascended. */
    static int rank(TileGrandMachine m) {
        NBTTagCompound t = m.own.getCompoundTag(OFFER);
        int n = 0;
        next: for (Map<String, Integer> need : offers()) {
            for (Map.Entry<String, Integer> e : need.entrySet()) if (t.getInteger(e.getKey()) < e.getValue()) break next;
            n++;
        }
        return n;
    }

    /** The first it lacks for this ascension, and how many kinds. */
    private static String wants(TileGrandMachine m, int rank) {
        if (rank < 1 || rank > offers().size()) return null;
        NBTTagCompound t = m.own.getCompoundTag(OFFER);
        String s = null;
        int kinds = 0;
        for (Map.Entry<String, Integer> e : offers().get(rank - 1).entrySet()) {
            int left = e.getValue() - t.getInteger(e.getKey());
            if (left <= 0) continue;
            ItemStack i = stack(e.getKey(), 1);
            if (kinds++ == 0) s = left + " " + (i == null ? e.getKey() : i.getDisplayName());
        }
        return kinds > 1 ? s + ", and " + (kinds - 1) + " more" : s;
    }

    static List<Row> rows() {
        if (rows != null) return rows;
        List<Row> l = new ArrayList<>();
        if (!available()) return l;
        for (GTRecipe r : RecipeMaps.blastFurnaceRecipes.getAllRecipes()) add(l, r, SMELT, 1);
        for (Object o : FurnaceRecipes.smelting().getSmeltingList().entrySet()) {
            ItemStack in = (ItemStack) ((Map.Entry<?, ?>) o).getKey(), out = (ItemStack) ((Map.Entry<?, ?>) o).getValue();
            if (in == null || in.getItem() == null || out == null || out.getItem() == null || in.getItemDamage() == 32767) continue;
            Row w = new Row();
            w.kind = SMELT;
            w.rank = 1;
            w.eut = 4;
            w.ticks = 128;
            w.in.put(same(name(in)), new ItemStack(in.getItem(), 1, in.getItemDamage()));
            w.item = new ItemStack[] { out.copy() };
            w.chance = new int[] { 10_000 };
            l.add(w);
        }
        for (GTRecipe r : TecTechRecipeMaps.godforgeMoltenRecipes.getAllRecipes()) add(l, r, MELT, 2);
        for (GTRecipe r : TecTechRecipeMaps.godforgePlasmaRecipes.getAllRecipes()) {
            int t = r.getMetadataOrDefault(GTRecipeConstants.FOG_PLASMA_TIER, 0);
            boolean steps = r.getMetadataOrDefault(GTRecipeConstants.FOG_PLASMA_MULTISTEP, false);
            add(l, r, PLASMA, t > 1 ? 6 : t == 1 || steps ? 4 : 3);
        }
        Map<String, List<Row>> by = new HashMap<>();
        Map<Fluid, List<Row>> flows = new HashMap<>();
        Set<Fluid> in = new HashSet<>();
        for (Row w : l) {
            for (int i = 0; i < w.item.length; i++) if (w.chance[i] >= 10_000 || i == 0) by.computeIfAbsent(name(w.item[i]), k -> new ArrayList<>()).add(w);
            if (w.kind != SMELT && w.pours.length > 0) flows.computeIfAbsent(w.pours[0].getFluid(), k -> new ArrayList<>()).add(w);
            for (FluidStack f : w.fluid) in.add(f.getFluid());
        }
        for (Fluid f : plasmas(false).keySet()) in.add(f);
        for (Fluid f : plasmas(true).keySet()) in.add(f);
        in.add(Materials.Time.getMolten(1).getFluid());
        in.add(Materials.Space.getMolten(1).getFluid());
        made = by;
        poured = flows;
        drinks = in;
        if (MachineProfile.loaded() && !l.isEmpty()) rows = l;
        return l;
    }

    private static void add(List<Row> l, GTRecipe r, int kind, int rank) {
        if (!r.mEnabled || r.mFakeRecipe) return;
        Row w = new Row();
        w.kind = kind;
        w.rank = rank;
        w.heat = kind == PLASMA ? 0 : r.mSpecialValue;
        w.eut = Math.max(1, r.mEUt);
        w.ticks = Math.max(1, r.mDuration);
        for (ItemStack i : r.mInputs) if (i != null && i.stackSize > 0) {
            ItemStack has = w.in.computeIfAbsent(same(name(i)), k -> new ItemStack(i.getItem(), 0, i.getItemDamage()));
            has.stackSize += i.stackSize;
        }
        for (FluidStack f : r.mFluidInputs) if (f != null) w.fluid.add(f.copy());
        List<ItemStack> out = new ArrayList<>();
        List<Integer> chance = new ArrayList<>();
        for (int i = 0; i < r.mOutputs.length; i++) if (r.mOutputs[i] != null) {
            out.add(r.mOutputs[i].copy());
            chance.add(r.getOutputChance(i));
        }
        w.item = out.toArray(new ItemStack[0]);
        w.chance = chance.stream().mapToInt(Integer::intValue).toArray();
        List<FluidStack> pours = new ArrayList<>();
        for (FluidStack f : r.mFluidOutputs) if (f != null) pours.add(f.copy());
        w.pours = pours.toArray(new FluidStack[0]);
        if (w.item.length + w.pours.length > 0 && w.in.size() + w.fluid.size() > 0) l.add(w);
    }

    /** What GregTech's draws its plasmas from, and how many millibuckets of each it asks for on average. */
    static Map<Fluid, Integer> plasmas(boolean magmatter) {
        Map<Fluid, Integer> m = new LinkedHashMap<>();
        for (Object o : (magmatter ? Godforge.exoticModuleMagmatterItemMap : Godforge.exoticModulePlasmaItemMap).keySet()) {
            for (int id : net.minecraftforge.oredict.OreDictionary.getOreIDs((ItemStack) o)) {
                String ore = net.minecraftforge.oredict.OreDictionary.getOreName(id);
                Fluid f = ore.length() < 5 ? null : net.minecraftforge.fluids.FluidRegistry.getFluid("plasma." + ore.substring(4).toLowerCase());
                if (f == null) continue;
                m.put(f, magmatter ? 144 * 50 : 144 * 9 * 4);
                break;
            }
        }
        if (!magmatter) for (Object o : Godforge.exoticModulePlasmaFluidMap.keySet()) {
            String[] n = ((FluidStack) o).getUnlocalizedName().split("\\.");
            Fluid f = net.minecraftforge.fluids.FluidRegistry.getFluid("plasma." + n[n.length - 1]);
            if (f != null) m.put(f, 32_500);
        }
        return m;
    }

    /** As GregTech's: any mod's dust of a metal. */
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

    /** The fluid that an item under Make stands for. */
    static Fluid fluid(ItemStack s) {
        if (s == null || s.getItem() == null) return null;
        FluidStack f = GTUtility.getFluidFromDisplayStack(s);
        if (f == null) f = GTUtility.getFluidForFilledItem(s, true);
        if (f == null) f = FluidContainerRegistry.getFluidForFilledItem(s);
        return f == null ? null : f.getFluid();
    }

    static boolean quark(Fluid f) {
        return f != null && f == Materials.QuarkGluonPlasma.getFluid(1).getFluid();
    }

    static boolean magmatter(Fluid f) {
        return f != null && f == Materials.MagMatter.getMolten(1).getFluid();
    }

    @Override
    List<Row> of(ItemStack out) {
        rows();
        if (out == null || out.getItem() == null || made == null) return Collections.emptyList();
        Fluid f = fluid(out);
        List<Row> l = f != null ? poured.get(f) : made.get(name(out));
        return l == null ? Collections.<Row>emptyList() : l;
    }

    @Override
    List<Row> all() {
        return rows();
    }

    @Override
    boolean makes(ItemStack s) {
        Fluid f = fluid(s);
        return quark(f) || magmatter(f) || super.makes(s);
    }

    @Override
    boolean takes(Fluid f) {
        rows();
        return f != null && drinks != null && drinks.contains(f);
    }

    @Override
    String[] pages() {
        return new String[] { RecipeMaps.blastFurnaceRecipes.unlocalizedName, TecTechRecipeMaps.godforgeMoltenRecipes.unlocalizedName, TecTechRecipeMaps.godforgePlasmaRecipes.unlocalizedName,
            TecTechRecipeMaps.godforgeExoticMatterRecipes.unlocalizedName };
    }

    @Override
    String thing() {
        return "metal, or a cell of the fluid";
    }

    // ---- its drawers ------------------------------------------------------------------------------------------------------

    @Override
    int keeps(ItemStack[] make, String part) {
        long n = 0;
        for (ItemStack w : make) if (w != null) for (Row r : of(w)) {
            ItemStack i = r.in.get(part);
            if (i != null) n = Math.max(n, Math.min(KEEP, i.stackSize * 65_536L));
        }
        return (int) n;
    }

    /** What it lacks of this for its next ascension; it doesn't take what is for later ones. */
    private static int asks(TileGrandMachine m, String name) {
        int r = rank(m);
        if (r >= offers().size()) return 0;
        String k = same(name);
        return Math.max(0, offers().get(r).getOrDefault(k, 0) - m.own.getCompoundTag(OFFER).getInteger(k));
    }

    @Override
    int room(TileGrandMachine m, ItemStack s) {
        String k = label(s);
        if (k == null) return 0;
        return (int) Math.min(1 << 30, (long) room(m, k) + asks(m, k));
    }

    @Override
    void put(TileGrandMachine m, String name, int n) {
        int to = Math.min(n, asks(m, name));
        add(m, OFFER, same(name), to);
        add(m, PARTS, name, n - to);
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return super.takes(make, mode, s) || s != null && s.getItem() != null && !s.hasTagCompound() && !offers().isEmpty() && offers().get(offers().size() - 1).containsKey(same(name(s)));
    }

    // ---- what it can do ---------------------------------------------------------------------------------------------------

    /** Kelvin of its star. */
    static int heat(int rank, int kind) {
        double base = rank < 4 ? 1.5 : kind == SMELT ? 1.12 : 1.18;
        return 12_601 + (int) (Math.log(FUEL[rank]) / Math.log(base) * 1000);
    }

    /** Of these, what counts for speed. */
    private static int spare(int rank, int kind) {
        int h = heat(rank, kind);
        return rank < 4 ? Math.min(h, 15_000) : h <= 30_000 ? h : 30_000 + (int) Math.pow(h - 30_000, kind == SMELT ? .85 : .8);
    }

    private static int fuel(int rank) {
        int f = FUEL[rank];
        return f <= 43 ? f : 43 + (int) Math.floor(Math.pow(f - 43, .4));
    }

    /** How many it does at once. */
    static int lanes(int rank, int kind) {
        if (rank < 1) return 0;
        boolean good = kind == MELT || kind == SMELT && rank >= 4;
        double n = 1 + fuel(rank) / 15.0;
        if (rank >= 3) n *= 2;
        if (rank >= 4) n *= (good ? 3 : 2) * (1 + heat(rank, kind) / (good ? 15_000.0 : 25_000.0)) * (1 + UPGRADES[rank] / (good ? 5.0 : 8.0));
        return (int) (BASE[kind] * (kind == EXOTIC ? Math.sqrt(n) : n));
    }

    static double volt(int rank) {
        return (2e9 + (rank < 1 ? 0 : fuel(rank) * 1e8)) * Math.pow(4, RINGS[rank]);
    }

    /** The upgrades that GregTech's can have before its next offering. */
    static Set<ForgeOfGodsUpgrade> upgrades(int rank) {
        if (upgrades[rank] != null) return upgrades[rank];
        ForgeOfGodsUpgrade[] step = { ForgeOfGodsUpgrade.START, ForgeOfGodsUpgrade.FDIM, ForgeOfGodsUpgrade.GPCI, ForgeOfGodsUpgrade.QGPIU, ForgeOfGodsUpgrade.CD, ForgeOfGodsUpgrade.EE, ForgeOfGodsUpgrade.END };
        Set<ForgeOfGodsUpgrade> has = EnumSet.allOf(ForgeOfGodsUpgrade.class);
        for (int i = rank; i < step.length; i++) has.remove(step[i]);
        for (boolean more = true; more;) { // and what hangs on those
            more = false;
            for (ForgeOfGodsUpgrade u : ForgeOfGodsUpgrade.VALUES) if (has.contains(u) && u.getPrerequisites().length > 0) {
                int no = 0;
                for (ForgeOfGodsUpgrade b : u.getPrerequisites()) if (!has.contains(b)) no++;
                if (u.requiresAllPrerequisites() ? no > 0 : no == u.getPrerequisites().length) more |= has.remove(u);
            }
        }
        return upgrades[rank] = has;
    }

    private static final Set<ForgeOfGodsUpgrade>[] upgrades = new Set[STEPS + 1];

    /** What GregTech's module would take with all of those: ticks for one load of its lanes, and EU for one. */
    private static double[] theirs(int rank, Row r) {
        if (r.rival != null && r.rival[0] == rank) return r.rival;
        Set<ForgeOfGodsUpgrade> u = upgrades(rank);
        boolean hot = r.kind == SMELT || r.kind == MELT, exotic = r.kind == EXOTIC;
        double speed = 1, cost = 1, by = 2;
        if (u.contains(ForgeOfGodsUpgrade.IGCC)) speed *= Math.pow(heat(rank, r.kind), -.01);
        if (u.contains(ForgeOfGodsUpgrade.DOR)) speed /= Math.pow(lanes(rank, r.kind), r.kind == PLASMA ? .02 : .012);
        if (u.contains(ForgeOfGodsUpgrade.REC)) cost *= 1 - (1 - Math.pow(1.05, -5)) / 20;
        if (u.contains(ForgeOfGodsUpgrade.IMKG)) cost *= r.kind == PLASMA ? .85 : .9;
        if (u.contains(ForgeOfGodsUpgrade.GGEBE)) by = r.kind == PLASMA ? 4 - 25_000.0 / heat(rank, PLASMA) : exotic ? 2.0225 : 2.15;
        if (exotic) {
            boolean pa = u.contains(ForgeOfGodsUpgrade.PA);
            speed = pa ? Math.sqrt(speed) : 1;
            cost = pa ? Math.sqrt(cost) : 1;
            if (!pa) by = 2;
        }
        int lanes = lanes(rank, r.kind);
        OverclockCalculator c = new OverclockCalculator().setRecipeEUt(r.eut).setDuration(r.ticks).setParallel(lanes).setEUt((long) volt(rank)).setAmperage(Integer.MAX_VALUE).setAmperageOC(false).setDurationModifier(speed)
            .setEUtDiscount(cost).setDurationDecreasePerOC(by);
        if (hot) c.setRecipeHeat(r.heat).setHeatOC(true).setHeatDiscount(true).setMachineHeat(Math.max(r.heat, spare(rank, r.kind))).setHeatDiscountMultiplier(rank < 4 ? .95 : .92);
        double n = Math.min(Integer.MAX_VALUE, lanes * c.calculateMultiplierUnderOneTick());
        c.calculate();
        return r.rival = new double[] { rank, c.getDuration() * (lanes / n), c.getConsumption() * (double) c.getDuration() / n };
    }

    /** Ticks for one load of its lanes; less than one: that much of a tick. */
    static double ticks(int rank, Row r) {
        return theirs(rank, r)[1] * TIME;
    }

    /** EU for one: an overclock costs no more, and where GregTech's costs less than the recipe says, less than that. */
    static double eu(int rank, Row r) {
        return Math.min(r.eu(), theirs(rank, r)[2]) * POWER;
    }

    // ---- its work ---------------------------------------------------------------------------------------------------------

    private static double network(TileGrandMachine m) {
        return m.owner == null ? 0 : WirelessNetworkManager.getUserEU(m.owner).doubleValue();
    }

    private static long pours(TileGrandMachine m, FluidStack f) {
        long n = 0;
        for (FluidStack q : m.fluidIn) if (q != null && q.isFluidEqual(f)) n += q.amount;
        return n;
    }

    /** The recipe for one of these fluids from what is in its tanks: any seven of the plasmas, or one with time and space. */
    static Row exotic(TileGrandMachine m, boolean magmatter) {
        Map<Fluid, Integer> can = plasmas(magmatter);
        Row w = new Row();
        w.kind = EXOTIC;
        w.rank = magmatter ? 6 : 4;
        w.eut = Integer.MAX_VALUE;
        w.ticks = 200;
        for (FluidStack f : m.fluidIn) if (f != null && can.containsKey(f.getFluid()) && w.fluid.size() < (magmatter ? 1 : 7) && f.amount >= can.get(f.getFluid()) / 2) {
            boolean twice = false;
            for (FluidStack q : w.fluid) twice |= q.isFluidEqual(f);
            if (!twice) w.fluid.add(new FluidStack(f.getFluid(), can.get(f.getFluid()) / 2));
        }
        if (w.fluid.size() < (magmatter ? 1 : 7)) return null;
        if (magmatter) {
            w.fluid.add(Materials.Time.getMolten(13));
            w.fluid.add(Materials.Space.getMolten(38));
        }
        w.pours = new FluidStack[] { magmatter ? Materials.MagMatter.getMolten(576) : Materials.QuarkGluonPlasma.getFluid(1000) };
        return w;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (m.tier() < MIN_TIER) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        int rank = rank(m);
        if (rank == 0) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        if (!told(m.filter)) {
            m.why = TileSoloMachine.PICK;
            return null;
        }
        if (m.own.hasKey(HAUL)) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        int why = 0, n = m.filter.length, turn = m.own.getByte("Turn");
        Map<String, Long> stock = stock(m);
        for (int i = 0; i < n; i++) {
            int at = (turn + i) % n;
            ItemStack want = m.filter[at];
            if (want == null) continue;
            Fluid f = fluid(want);
            List<Row> ways = of(want);
            if (quark(f) || magmatter(f)) {
                Row x = exotic(m, magmatter(f));
                ways = x == null ? Collections.<Row>emptyList() : Collections.singletonList(x);
            }
            for (Row r : ways) {
                if (r.rank > rank || r.kind != PLASMA && r.heat > heat(rank, r.kind)) {
                    if (why == 0) why = TileSoloMachine.LACKS;
                    continue;
                }
                m.why = 0;
                TileRecipeMachine.Job j = go(m, r, rank, stock);
                if (j != null) {
                    m.own.setByte("Turn", (byte) ((at + 1) % n));
                    m.why = 0;
                    return j;
                }
                if (m.why != 0) why = m.why;
            }
        }
        m.why = why;
        return null;
    }

    private TileRecipeMachine.Job go(TileGrandMachine m, Row r, int rank, Map<String, Long> stock) {
        double each = eu(rank, r), one = ticks(rank, r);
        int lanes = lanes(rank, r.kind);
        // Its drawers and tanks set how many go in one batch: many small loads go one after another
        double most = Math.max(lanes, lanes * (LONG / Math.max(one, 1e-9)));
        for (Map.Entry<String, ItemStack> e : r.in.entrySet()) most = Math.min(most, stock.getOrDefault(e.getKey(), 0L) / e.getValue().stackSize);
        // An exotic one takes its plasmas once for all of its lanes, as GregTech's does
        boolean once = r.kind == EXOTIC;
        long loads = once ? (long) Math.max(1, Math.min(1000, LONG / one)) : 0;
        for (FluidStack f : r.fluid) if (once) loads = Math.min(loads, pours(m, f) / f.amount);
        else most = Math.min(most, pours(m, f) / f.amount);
        if (once) most = loads * (double) lanes;
        for (FluidStack f : r.pours) most = Math.min(most, m.fluidCap() / f.amount);
        for (ItemStack s : r.item) most = Math.min(most, (1 << 30) / s.stackSize);
        if (most < 1) return null;
        double net = network(m);
        boolean wireless = net >= each;
        if (wireless) most = Math.min(most, net / each);
        else most = Math.min(most, Math.max(1, m.amps() * (double) m.volts() * LONG / each));
        int p = (int) Math.min(1 << 30, most);
        while (p > 0 && !m.fits(null, r.pours, p)) p = p * 3 / 4;
        if (p < 1) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        double bill = each * p, total = Math.max(BATCH, Math.ceil(Math.max(1, p / (double) lanes) * one));
        if (!wireless) total = Math.max(total, Math.ceil(bill / (m.amps() * (double) m.volts())));
        if (wireless && !WirelessNetworkManager.addEUToGlobalEnergyMap(m.owner, new BigDecimal(bill).toBigInteger().negate())) {
            m.why = TileRecipeMachine.NO_POWER;
            return null;
        }
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.out = new ItemStack[0];
        j.chance = new int[0];
        j.fluid = new FluidStack[r.pours.length];
        for (int i = 0; i < j.fluid.length; i++) j.fluid[i] = r.pours[i].copy();
        j.fluidChance = sure(j.fluid.length);
        j.parallel = p;
        j.total = total;
        j.power = wireless ? 0 : bill / total;
        j.eut = r.eut;
        j.extra = new NBTTagCompound();
        if (wireless) j.extra.setDouble(NET, bill);
        NBTTagCompound load = new NBTTagCompound();
        for (int i = 0; i < r.item.length; i++) {
            String k = name(r.item[i]);
            load.setDouble(k, load.getDouble(k) + (double) r.item[i].stackSize * p * r.chance[i] / 10_000);
        }
        if (!load.hasNoTags()) j.extra.setTag("Load", load);
        for (Map.Entry<String, ItemStack> e : r.in.entrySet()) use(m, e.getKey(), e.getValue().stackSize * p);
        long times = once ? (p + lanes - 1L) / lanes : p;
        for (FluidStack f : r.fluid) {
            long left = f.amount * times;
            for (int i = 0; i < m.fluidIn.length && left > 0; i++) if (m.fluidIn[i] != null && m.fluidIn[i].isFluidEqual(f)) {
                int go = (int) Math.min(left, m.fluidIn[i].amount);
                m.fluidIn[i].amount -= go;
                left -= go;
            }
        }
        tidy(m);
        m.last = null;
        m.changed = true;
        return j;
    }

    /** At x4 a tenth more of all it makes. */
    @Override
    void done(TileSoloMachine o, TileRecipeMachine.Job j) {
        TileGrandMachine m = (TileGrandMachine) o;
        double more = j.done <= 0 ? 1 : 1 + Math.max(0, j.bonus / j.done - 1) / 20;
        for (FluidStack f : j.fluid) if (f != null && more > 1) f.amount = (int) Math.min(2_000_000_000, f.amount * (double) j.parallel * more);
        if (j.fluid.length > 0 && more > 1) j.parallel = 1; // it has no other outputs
        if (j.extra == null || !j.extra.hasKey("Load")) return;
        NBTTagCompound load = j.extra.getCompoundTag("Load");
        for (Object k : load.func_150296_c()) {
            double n = load.getDouble((String) k) * more;
            int whole = (int) (n + 1e-9);
            if (n - whole > 1e-6 && m.getWorldObj().rand.nextDouble() < n - whole) whole++;
            add(m, HAUL, (String) k, whole);
        }
        swept(m);
    }

    /** What it has made goes to the barrels at once, or by its slots. */
    @Override
    void swept(TileGrandMachine m) {
        if (m.own.hasKey(HAUL)) for (Object k : m.own.getCompoundTag(HAUL).func_150296_c().toArray()) back(m, HAUL, (String) k);
    }

    @Override
    String note(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (m.tier() < MIN_TIER) return "Core: UMV or higher";
        int rank = rank(m);
        if (m.job != null) return m.job.extra != null && m.job.extra.hasKey(NET) ? "Paid " + EclipseWork.big(m.job.extra.getDouble(NET)) + " EU from the network" : "Ascension " + rank + " of " + STEPS;
        if (rank == 0) return "Offer " + wants(m, 1);
        if (!told(m.filter)) return "Ascension " + rank + ": put the " + thing() + " under Make";
        int near = 0;
        String lack = null;
        int few = Integer.MAX_VALUE;
        Map<String, Long> t = stock(m);
        for (ItemStack w : m.filter) if (w != null) {
            Fluid f = fluid(w);
            if (quark(f) || magmatter(f)) {
                int need = magmatter(f) ? 6 : 4;
                if (rank < need) near = near == 0 ? need : Math.min(near, need);
                else if (few == Integer.MAX_VALUE) lack = magmatter(f) ? "Lacks 3,600 mB of a heavy plasma, molten time or space" : "Lacks seven different plasmas";
                continue;
            }
            for (Row r : of(w)) {
                if (r.rank > rank || r.heat > heat(rank, r.kind)) {
                    int need = r.rank;
                    while (need < STEPS && r.heat > heat(need, r.kind)) need++;
                    near = near == 0 ? need : Math.min(near, need);
                    continue;
                }
                int kinds = 0;
                String s = null;
                for (Map.Entry<String, ItemStack> e : r.in.entrySet()) {
                    long left = e.getValue().stackSize - t.getOrDefault(e.getKey(), 0L);
                    if (left > 0 && kinds++ == 0) s = "Lacks " + left + " " + e.getValue().getDisplayName();
                }
                for (FluidStack q : r.fluid) {
                    long left = q.amount - pours(m, q);
                    if (left > 0 && kinds++ == 0) s = "Lacks " + left + " mB " + q.getLocalizedName();
                }
                if (kinds > 0 && kinds < few) {
                    few = kinds;
                    lack = kinds > 1 ? s + ", and " + (kinds - 1) + " more" : s;
                }
            }
        }
        if (lack != null) return lack;
        return near > rank ? "Ascension " + near + ": offer " + wants(m, rank + 1) : null;
    }
}
