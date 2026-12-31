package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.apache.commons.lang3.tuple.Pair;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gtPlusPlus.core.material.MaterialsElements;
import gtnhintergalactic.recipe.IGRecipeMaps;
import gtnhintergalactic.recipe.SpaceMiningData;
import gtnhintergalactic.recipe.SpacePumpingRecipes;
import gtnhintergalactic.tile.multi.elevator.ElevatorUtil;

/**
 * 2.25.0, the Starward Dock: the Space Elevator's Assembler, Mining and Pumping modules in one, without an elevator. What lies
 * under Make says what it does: a part that is built in space, a cell of a fluid that is pumped there, or an ore that drones
 * bring. At every core at least twice what GregTech's best module of that voltage does, for half the EU or less. Drones need no
 * computer here, and no plasma, though they bring more with some.
 */
final class DockWork extends DrawerWork {

    static final int MIN_TIER = 8;
    /** Of the EU GregTech's first module takes: for a part (its best one takes half), a load of fluid, a flight (its cheapest takes half). */
    static final double BUILD = .2, PUMP = .5, MINE = .25;
    static final String HAUL = "Haul";
    private static final String TURN = "Turn";
    /** Helium to plutonium: how much of each GregTech's drones take for a flight. */
    static final int[] PLASMA = { 825, 550, 375, 250, 150 };

    static final class Row extends DrawerWork.Row {

        String project, place;
        double eu;

        @Override
        double eu() {
            return eu * BUILD;
        }
    }

    /** One kind of asteroid with one kind of drone. */
    static final class Rock {

        int id, tier, drone;
        String name;
        double eu, ticks;
        int least, most;
        String[] kit;
        int[] use;
        ItemStack[] ore;
        /** Of each ore: its part of all stacks. */
        double[] part;

        /** Stacks a flight brings. */
        double stacks(int plasma) {
            return least + (most - least) * (.25 + .15 * plasma);
        }
    }

    private static List<Row> rows;
    private static Map<String, List<Row>> made;
    private static Map<Fluid, Integer> wells;
    private static List<Rock> rocks;
    private static Map<String, List<Rock>> ores;
    private static final Map<String, String> SAME = new HashMap<>();

    static boolean available() {
        return MachineProfile.gregTech() && cpw.mods.fml.common.Loader.isModLoaded("gtnhintergalactic") && ItemList.SpaceElevatorModuleAssemblerT1.hasBeenSet()
            && ItemList.SpaceElevatorModuleMinerT1.hasBeenSet() && ItemList.SpaceElevatorModulePumpT1.hasBeenSet();
    }

    static ItemStack donor() {
        return available() ? ItemList.SpaceElevatorModuleAssemblerT1.get(1) : null;
    }

    // ---- what there is ----------------------------------------------------------------------------------------------------

    static List<Row> rows() {
        if (rows != null) return rows;
        List<Row> l = new ArrayList<>();
        if (!available()) return l;
        Map<String, List<Row>> m = new HashMap<>();
        for (GTRecipe r : IGRecipeMaps.spaceAssemblerRecipes.getAllRecipes()) {
            if (!r.mEnabled || r.mFakeRecipe || r.mOutputs.length == 0 || r.mOutputs[0] == null) continue;
            Row w = new Row();
            for (ItemStack i : r.mInputs) if (i != null && i.stackSize > 0) {
                ItemStack has = w.in.computeIfAbsent(same(name(i)), k -> new ItemStack(i.getItem(), 0, i.getItemDamage()));
                has.stackSize += i.stackSize;
            }
            for (FluidStack f : r.mFluidInputs) if (f != null) w.fluid.add(f.copy());
            w.out = new ItemStack[] { r.mOutputs[0].copy() };
            w.tier = Math.max(7 + 2 * r.getMetadataOrDefault(IGRecipeMaps.MODULE_TIER, 1), Math.min(13, ItemVoltageCore.requiredTier(r.mEUt)));
            w.eu = (double) r.mEUt * r.mDuration;
            w.project = r.getMetadata(IGRecipeMaps.SPACE_PROJECT);
            w.place = r.getMetadata(IGRecipeMaps.SPACE_LOCATION);
            l.add(w);
            m.computeIfAbsent(name(w.out[0]), k -> new ArrayList<>()).add(w);
        }
        made = m;
        if (MachineProfile.loaded() && !l.isEmpty()) rows = l;
        return l;
    }

    /** Millibuckets of each fluid in one load. */
    static Map<Fluid, Integer> wells() {
        if (wells != null) return wells;
        Map<Fluid, Integer> m = new HashMap<>();
        if (!available()) return m;
        for (Map.Entry<Pair<Integer, Integer>, FluidStack> e : SpacePumpingRecipes.RECIPES.entrySet()) if (e.getValue() != null) m.merge(e.getValue().getFluid(), e.getValue().amount, Math::max);
        if (MachineProfile.loaded() && !m.isEmpty()) wells = m;
        return m;
    }

    static List<Rock> rocks() {
        if (rocks != null) return rocks;
        List<Rock> l = new ArrayList<>();
        if (!available()) return l;
        Map<String, List<Rock>> m = new HashMap<>();
        for (GTRecipe r : IGRecipeMaps.spaceMiningRecipes.getAllRecipes()) {
            SpaceMiningData d = r.getMetadata(IGRecipeMaps.SPACE_MINING_DATA);
            if (!r.mEnabled || d == null || r.mInputs.length == 0 || r.mInputs[0] == null) continue;
            Rock k = new Rock();
            k.id = l.size();
            k.name = d.asteroidName;
            k.drone = r.mInputs[0].getItemDamage();
            k.tier = Math.max(7 + r.getMetadataOrDefault(IGRecipeMaps.MODULE_TIER, 1), ItemVoltageCore.requiredTier(r.mEUt));
            k.eu = (double) r.mEUt * r.mDuration;
            k.ticks = r.mDuration;
            k.least = d.minSize;
            k.most = d.maxSize;
            List<String> kit = new ArrayList<>();
            List<Integer> use = new ArrayList<>();
            for (ItemStack i : r.mInputs) if (i != null) {
                kit.add(same(name(i)));
                use.add(Math.max(0, i.stackSize));
            }
            k.kit = kit.toArray(new String[0]);
            k.use = use.stream().mapToInt(Integer::intValue).toArray();
            List<ItemStack> out = new ArrayList<>();
            List<Double> part = new ArrayList<>();
            double all = 0;
            for (int i = 0; i < r.mOutputs.length; i++) if (r.mOutputs[i] != null) {
                double c = r.mOutputChances == null ? 10_000 : r.mOutputChances[i];
                out.add(r.mOutputs[i].copy());
                part.add(c);
                all += c;
            }
            k.ore = out.toArray(new ItemStack[0]);
            k.part = new double[k.ore.length];
            for (int i = 0; i < k.part.length; i++) k.part[i] = part.get(i) / all;
            l.add(k);
            Set<String> seen = new HashSet<>();
            for (ItemStack o : k.ore) if (seen.add(ore(o))) m.computeIfAbsent(ore(o), q -> new ArrayList<>()).add(k);
        }
        ores = m;
        if (MachineProfile.loaded() && !l.isEmpty()) rocks = l;
        return l;
    }

    /** An ore is the same in any stone, as for GregTech's own filter. */
    static String ore(ItemStack s) {
        return s.getUnlocalizedName().startsWith("gt.blockores") ? s.getItem().getUnlocalizedName() + "@" + s.getItemDamage() % 1000 : name(s);
    }

    static List<Rock> rocks(ItemStack s) {
        rocks();
        List<Rock> l = s == null || s.getItem() == null || ores == null ? null : ores.get(ore(s));
        return l == null ? Collections.<Rock>emptyList() : l;
    }

    /** The fluid that an item stands for, if it can be pumped. */
    static Fluid well(ItemStack s) {
        if (s == null || s.getItem() == null) return null;
        FluidStack f = GTUtility.getFluidFromDisplayStack(s);
        if (f == null) f = GTUtility.getFluidForFilledItem(s, true);
        if (f == null) f = FluidContainerRegistry.getFluidForFilledItem(s);
        return f != null && wells().containsKey(f.getFluid()) ? f.getFluid() : null;
    }

    static FluidStack plasma(int n) {
        return n == 1 ? Materials.Helium.getPlasma(1) : n == 2 ? Materials.Bismuth.getPlasma(1) : n == 3 ? Materials.Radon.getPlasma(1)
            : n == 4 ? new FluidStack(MaterialsElements.getInstance().TECHNETIUM.getPlasma(), 1) : Materials.Plutonium241.getPlasma(1);
    }

    /** As GregTech's: any circuit of a tier, and any mod's drill head of a metal. */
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

    @Override
    List<Row> of(ItemStack out) {
        rows();
        List<Row> l = out == null || out.getItem() == null || made == null ? null : made.get(name(out));
        return l == null ? Collections.<Row>emptyList() : l;
    }

    @Override
    List<Row> all() {
        return rows();
    }

    @Override
    boolean makes(ItemStack s) {
        return super.makes(s) || well(s) != null || !rocks(s).isEmpty();
    }

    @Override
    int keeps(ItemStack[] make, String part) {
        int n = super.keeps(make, part);
        for (ItemStack w : make) if (w != null) for (Rock r : rocks(w)) for (int i = 0; i < r.kit.length; i++) if (r.kit[i].equals(part)) n = Math.max(n, r.use[i] == 0 ? 1 : 1024);
        return n;
    }

    @Override
    boolean takes(Fluid f) {
        for (int i = 1; i <= PLASMA.length; i++) if (plasma(i).getFluid() == f) return true;
        return super.takes(f);
    }

    @Override
    String[] pages() {
        return new String[] { IGRecipeMaps.spaceAssemblerRecipes.unlocalizedName, IGRecipeMaps.spaceMiningRecipes.unlocalizedName };
    }

    @Override
    String thing() {
        return "part, ore or fluid cell";
    }

    // ---- its work ---------------------------------------------------------------------------------------------------------

    /** Loads of fluid at once: GregTech's pumps do 4, 16, and from UMV 256. */
    static int pumps(int tier) {
        return tier < 9 ? 0 : tier == 9 ? 8 : tier >= 13 ? 512 : 32 << tier - 10;
    }

    /** Drones in flight at once: GregTech's fly 2, 4 and 8, half as fast. */
    static int drones(int tier) {
        return tier < 8 ? 0 : 4 << tier - 8;
    }

    static int amps(int tier) {
        return tier < 10 ? 4 : tier < 13 ? 16 : 64;
    }

    @Override
    String lacks(TileGrandMachine m, DrawerWork.Row r) {
        Row w = (Row) r;
        if (w.project == null || w.project.isEmpty() || m.owner != null && ElevatorUtil.isProjectAvailable(m.owner, w.project, w.place)) return null;
        return "Lacks the space project " + net.minecraft.util.StatCollector.translateToLocal("gt.spaceproject." + w.project + ".name");
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (m.tier() < MIN_TIER) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        if (!told(m.filter)) {
            m.why = TileSoloMachine.PICK;
            return null;
        }
        // What is under Make takes turns, so that a fluid that never ends doesn't keep it from the rest
        int why = 0, n = m.filter.length, turn = m.own.getByte(TURN);
        for (int i = 0; i < n; i++) {
            int at = (turn + i) % n;
            ItemStack w = m.filter[at];
            if (w == null) continue;
            m.why = 0;
            TileRecipeMachine.Job j;
            Fluid f = well(w);
            if (f != null) j = pump(m, f);
            else if (!rocks(w).isEmpty()) j = fly(m, w);
            else {
                ItemStack[] all = m.filter.clone();
                java.util.Arrays.fill(m.filter, null);
                m.filter[0] = w;
                try {
                    j = super.start(m);
                } finally {
                    System.arraycopy(all, 0, m.filter, 0, n);
                }
            }
            if (j != null) {
                m.own.setByte(TURN, (byte) ((at + 1) % n));
                m.why = 0;
                return j;
            }
            if (why == 0 || m.why == TileRecipeMachine.FULL) why = m.why;
        }
        m.why = why;
        return null;
    }

    private static TileRecipeMachine.Job job(TileGrandMachine m, int p, double each, double ticks) {
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.parallel = p;
        j.total = Math.max(2, Math.ceil(ticks));
        j.power = each * p / j.total;
        j.eut = (int) Math.max(1, Math.min(Integer.MAX_VALUE, Math.ceil(j.power / p)));
        j.out = new ItemStack[0];
        j.chance = new int[0];
        j.fluid = new FluidStack[0];
        j.fluidChance = new int[0];
        m.last = null;
        m.changed = true;
        return j;
    }

    private static TileRecipeMachine.Job pump(TileGrandMachine m, Fluid f) {
        int most = pumps(m.tier());
        if (most == 0) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        FluidStack one = new FluidStack(f, wells().get(f));
        FluidStack[] out = { one, one.copy() };
        int p = most;
        while (p > 0 && !m.fits(null, out, p)) p = p * 3 / 4;
        if (p < 1) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        double each = PUMP * GTValues.VP[9] * 20 * m.power();
        TileRecipeMachine.Job j = job(m, p, each, Math.max(20.0 * p / most * m.time(), each * p / (m.amps() * (double) m.volts())));
        j.fluid = out;
        j.fluidChance = new int[] { 10_000, 0 }; // on magic, now and then once more
        return j;
    }

    /** The best plasma there is for a flight, or 0. */
    static int plasma(TileGrandMachine m) {
        for (int i = PLASMA.length; i > 0; i--) if (has(m, plasma(i).getFluid()) >= PLASMA[i - 1]) return i;
        return 0;
    }

    private TileRecipeMachine.Job fly(TileGrandMachine m, ItemStack want) {
        if (m.own.hasKey(HAUL)) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        Map<String, Long> stock = stock(m);
        int gas = plasma(m), why = stock.isEmpty() ? 0 : TileSoloMachine.LACKS;
        Rock best = null;
        double worth = 0;
        for (Rock r : rocks(want)) {
            boolean kit = true;
            for (int i = 0; i < r.kit.length; i++) kit &= stock.getOrDefault(r.kit[i], 0L) >= Math.max(1, r.use[i] / 2);
            if (!kit) continue;
            if (r.tier > m.tier()) {
                why = TileSoloMachine.BETTER_CORE;
                continue;
            }
            double w = 0;
            for (int i = 0; i < r.ore.length; i++) if (ore(r.ore[i]).equals(ore(want))) w += r.part[i] * r.stacks(gas) / r.ticks;
            if (w > worth) {
                worth = w;
                best = r;
            }
        }
        if (best == null) {
            m.why = why;
            return null;
        }
        double each = MINE * best.eu * m.power(),
            one = Math.max(best.ticks * .5 * (gas == 0 ? 1 : 1 - .1 * (gas - 1)) / drones(m.tier()) * m.time(), each / (m.amps() * (double) m.volts()));
        int p = (int) Math.max(1, Math.min(drones(m.tier()), LONG / one));
        for (int i = 0; i < best.kit.length; i++) if (best.use[i] > 0) p = (int) Math.min(p, stock.get(best.kit[i]) / Math.max(1, best.use[i] / 2));
        if (gas > 0) p = Math.min(p, has(m, plasma(gas).getFluid()) / PLASMA[gas - 1]);
        TileRecipeMachine.Job j = job(m, p, each, one * p);
        for (int i = 0; i < best.kit.length; i++) if (best.use[i] > 0) use(m, best.kit[i], Math.max(1, best.use[i] / 2) * p);
        if (gas > 0) use(m, plasma(gas).getFluid(), PLASMA[gas - 1] * p);
        j.extra = new NBTTagCompound();
        NBTTagCompound load = new NBTTagCompound();
        for (int i = 0; i < best.ore.length; i++) {
            double n = best.part[i] * best.stacks(gas) * p * best.ore[i].stackSize;
            String k = name(best.ore[i]);
            load.setDouble(k, load.getDouble(k) + n);
        }
        j.extra.setTag("Load", load);
        j.extra.setString("Main", name(best.ore[0]));
        j.extra.setString("Rock", best.name);
        return j;
    }

    /** At x4 one load in ten comes twice; and drones bring more of all but the first ore of an asteroid. */
    @Override
    void done(TileSoloMachine o, TileRecipeMachine.Job j) {
        double b = j.done <= 0 ? 1 : j.bonus / j.done;
        if (j.extra != null && j.extra.hasKey("Load")) {
            TileGrandMachine m = (TileGrandMachine) o;
            NBTTagCompound load = j.extra.getCompoundTag("Load");
            for (Object k : load.func_150296_c()) {
                double n = load.getDouble((String) k) * (k.equals(j.extra.getString("Main")) ? 1 : (1 + b) / 2);
                int whole = (int) (n + 1e-9);
                if (n - whole > 1e-6 && m.getWorldObj().rand.nextDouble() < n - whole) whole++;
                add(m, HAUL, (String) k, whole);
            }
            unload(m);
        } else if (j.fluid.length == 2) j.fluidChance[1] = b <= 1 ? 0 : (int) Math.round(500 * (b - 1) / b);
        else super.done(o, j);
    }

    /** What the drones brought goes to the barrels at once, or by its slots. */
    private static void unload(TileGrandMachine m) {
        if (m.own.hasKey(HAUL)) for (Object k : m.own.getCompoundTag(HAUL).func_150296_c().toArray()) back(m, HAUL, (String) k);
    }

    @Override
    void swept(TileGrandMachine m) {
        unload(m);
    }

    @Override
    String busy(TileGrandMachine m) {
        if (m.job.extra != null && m.job.extra.hasKey("Rock")) return m.job.parallel + " flights to a " + title(m.job.extra.getString("Rock"));
        if (m.job.fluid.length == 2) return "Pumping " + m.job.fluid[0].getLocalizedName();
        return null;
    }

    /** "coalAsteroid": "coal asteroid". */
    static String title(String id) {
        return id.replaceAll("([a-z])([A-Z])", "$1 $2").toLowerCase();
    }

    @Override
    String note(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (m.tier() < MIN_TIER) return "Core: UV or higher";
        if (m.job != null || !told(m.filter)) return super.note(o);
        String part = super.note(o);
        if (part != null) return part;
        Map<String, Long> t = stock(m);
        for (ItemStack w : m.filter) if (w != null) {
            if (well(w) != null && m.tier() < 9) return "Pumping: UHV core or higher";
            if (well(w) != null || rocks(w).isEmpty()) continue;
            Rock near = null;
            int few = 9;
            for (Rock r : rocks(w)) {
                int no = 0;
                for (int i = 0; i < r.kit.length; i++) if (t.getOrDefault(r.kit[i], 0L) < Math.max(1, r.use[i] / 2)) no += i == 0 ? 3 : 1; // a drone counts most
                if (no < few || no == few && near != null && r.tier < near.tier) {
                    few = no;
                    near = r;
                }
            }
            if (few > 0) for (int i = 0; i < near.kit.length; i++) if (t.getOrDefault(near.kit[i], 0L) < Math.max(1, near.use[i] / 2)) return "Lacks " + Math.max(1, near.use[i] / 2) + " " + stack(near.kit[i], 1).getDisplayName();
            if (near.tier > m.tier()) return "Core: " + GTValues.VN[near.tier] + " or higher";
        }
        return null;
    }
}
