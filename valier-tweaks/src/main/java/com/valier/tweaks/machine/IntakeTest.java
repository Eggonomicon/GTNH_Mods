package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.SelfTest;
import com.valier.tweaks.storage.ChannelAccess;
import com.valier.tweaks.storage.ChannelRig;

import gregtech.api.interfaces.ICleanroom;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.util.GTRecipe;

/**
 * {@code valiertweaks selftest intake} (2.30.0, only when asked for): every machine on its greediest recipes, once with more
 * in its slots and tanks than it can use and once from tagged barrels that never run out. What it makes must be the same.
 */
public final class IntakeTest extends SoloSelfTest {

    private static final ICleanroom CLEAN = new ICleanroom() {

        @Override
        public int getCleanness() {
            return 10_000;
        }

        @Override
        public boolean isValidCleanroom() {
            return true;
        }

        @Override
        public void pollute() {}
    };
    private static final int[] TIERS = { 1, 3, 5, 8, 11 };
    private static final int WARM = 300, RUN = 640;
    private final List<String> none = new ArrayList<>();
    private int tried, idle, slow;
    private final List<String> worst = new ArrayList<>();
    private final List<double[]> order = new ArrayList<>();

    @Override
    void tests() {
        exact();
        cost();
        for (SteamKind k : SteamKind.ALL) for (int i = 0; i < Math.max(1, k.modes.length); i++) if (SteamRecipes.map(k, i) != null) {
            world.setBlock(bx, y, bz, com.valier.tweaks.ModBlocks.steamMachine, k.ordinal(), 3);
            page(k.id + " " + i, (TileRecipeMachine) world.getTileEntity(bx, y, bz), SteamRecipes.map(k, i), i);
        }
        for (SoloKind k : SoloKind.ALL) for (int i = 0; i < Math.max(1, k.modes.length); i++)
            if (SoloWork.of(k) == null && !SoloRecipes.crafts(k, i) && SoloRecipes.map(k, i) != null) page(k.id + " " + i, machine(k, bx, bz), SoloRecipes.map(k, i), i);
        for (GrandKind k : GrandKind.ALL) for (int i = 0; i < Math.max(1, k.modes().length); i++) {
            if (k.focus58(i) || k == GrandKind.CONDENSER && i == 0) continue; // these two have a barrel link and a test of their own
            SoloWork w = SoloWork.of(k);
            RecipeMap<?> map = w == null ? GrandRecipes.map(k, i) : w.pages() != null && w.pages().length > 0 && !w.ticks() ? RecipeMap.ALL_RECIPE_MAPS.get(w.pages()[Math.min(i, w.pages().length - 1)]) : null;
            if (map == null) {
                if (!PowerRules.source(k)) none.add(k.id + " " + i);
                continue;
            }
            world.setBlock(bx, y, bz, Blocks.air, 0, 2);
            MachineShots.grand(world, bx, y, bz, k, 2, false);
            page(k.id + " " + i, (TileRecipeMachine) world.getTileEntity(bx, y, bz), map, i);
        }
        world.setBlock(bx, y, bz, Blocks.air, 0, 2);
        MachineShots.grand(world, bx, y, bz, GrandKind.LAPIDARY, 2, false);
        GTRecipe ore = gregtech.api.recipe.RecipeMaps.maceratorRecipes.getAllRecipes().iterator().next().copy();
        ore.mInputs = new ItemStack[] { OreSelfTest.natural("oreIron") };
        ore.mOutputs = new ItemStack[0];
        ore.mFluidOutputs = new FluidStack[0];
        ore.mFluidInputs = new FluidStack[] { new FluidStack(FluidRegistry.WATER, 1000), gregtech.api.enums.Materials.Mercury.getFluid(1000), gregtech.api.enums.Materials.SodiumPersulfate.getFluid(1000) };
        for (int i = 0; i < 6; i++) if (i != 3) for (int tier = 5; tier < 12; tier += 3) if (!one("lapidary_works " + i, (TileRecipeMachine) world.getTileEntity(bx, y, bz), i, tier, ore)) SelfTest.log("INTAKE lapidary " + i + " did nothing at " + tier);
        for (SoloKind k : SoloKind.ALL) if (PowerRules.source(k)) power(k.id, machine(k, bx, bz));
        for (GrandKind k : GrandKind.ALL) if (PowerRules.source(k)) {
            world.setBlock(bx, y, bz, Blocks.air, 0, 2);
            MachineShots.grand(world, bx, y, bz, k, 2, false);
            power(k.id, (TileSoloMachine) world.getTileEntity(bx, y, bz));
        }
        Integer[] by = new Integer[worst.size()];
        for (int i = 0; i < by.length; i++) by[i] = i;
        Arrays.sort(by, Comparator.comparingDouble(i -> order.get(i)[0]));
        for (int i = 0; i < by.length; i++) SelfTest.log("INTAKE " + worst.get(by[i]));
        SelfTest.log("INTAKE NOT TRIED " + none);
        check(tried > 200 && slow == 0, String.format("from tagged barrels every machine makes at least nine tenths of what it makes with its slots and tanks always full (%,d tried, %,d short, %,d had no recipe to try)", tried, slow, idle));
    }

    private static boolean number(ItemStack s) {
        return SteamRecipes.circuit(s) >= 0;
    }

    /** Nothing lost and nothing twice: what left the barrels is in what it made, in its job, its slots and its tanks. */
    private void exact() {
        int ran = 0;
        String bad = "";
        SoloKind[] kinds = { SoloKind.ASSEMBLER, SoloKind.WIREMILL, SoloKind.CENTRIFUGE, SoloKind.ELECTROLYZER, SoloKind.BENDER };
        for (SoloKind k : kinds) for (int tier = 1; tier < 12; tier += 5) {
            TileSoloMachine m = machine(k, bx, bz);
            int tries = 0;
            for (GTRecipe r : SoloRecipes.map(k, 0).getAllRecipes()) {
                boolean good = r.mEnabled && !r.mFakeRecipe && r.mEUt <= ItemVoltageCore.volts(tier) && r.mInputs.length > 0 && r.mInputs.length < 4 && r.mFluidInputs.length < 3;
                int circuit = 0;
                for (int i = 0; good && i < r.mInputs.length; i++) {
                    ItemStack a = r.mInputs[i];
                    good = a != null && a.getItem() != null && a.getItemDamage() != 32767 && a.stackSize > 0 | number(a);
                    for (int q = 0; good && q < i; q++) good = !TileMachine.same(a, r.mInputs[q]);
                    if (good && number(a)) circuit = a.getItemDamage();
                }
                if (!good || tries++ % 7 != 0) continue;
                if (tries > 200) break;
                ready(m, 0, tier, tier % 2 * 3);
                m.circuit = circuit;
                String[] tags = barrels(r.mInputs, r.mFluidInputs);
                // every name twice: it is still one barrel
                m.tags[TileRecipeMachine.TAG_IN] = tags[0].isEmpty() ? "" : tags[0] + "," + tags[0];
                m.tags[TileRecipeMachine.TAG_FLUID_IN] = tags[1].isEmpty() ? "" : tags[1] + ", " + tags[1];
                long[] had = new long[8];
                int at = 0;
                for (ItemStack i : r.mInputs) if (!number(i)) ChannelRig.set(scope, CH + "i" + at, false, had[at++] = ran % 2 == 0 ? 777 + 1003L * i.stackSize : 5 + 37L * i.stackSize);
                at = 0;
                for (FluidStack f : r.mFluidInputs) if (f != null) ChannelRig.set(scope, CH + "f" + at, true, had[4 + at++] = ran % 2 == 0 ? 777 + 1501L * f.amount : 5 + 37L * f.amount);
                m.finished = 0;
                for (int t = 0; t < 400; t++) {
                    live(m);
                    out(m);
                    m.updateEntity();
                }
                long did = m.finished + (m.job == null ? 0 : m.job.count());
                if (did == 0 || m.last != r) continue; // another recipe of the same things
                ran++;
                at = 0;
                for (ItemStack i : r.mInputs) if (!number(i)) {
                    long now = Math.max(0, ChannelRig.items(scope, CH + "i" + at)) + did * i.stackSize;
                    for (int q = 0; q < TileRecipeMachine.IN; q++) if (m.slots[q] != null && TileMachine.same(m.slots[q], i)) {
                        now += m.slots[q].stackSize;
                        if (m.slots[q].stackSize > 64) bad += k.id + " shows " + m.slots[q].stackSize + "; ";
                    }
                    if (now != had[at]) bad += k.id + " " + i.getUnlocalizedName() + " " + now + " of " + had[at] + "; ";
                    at++;
                }
                at = 0;
                for (FluidStack f : r.mFluidInputs) if (f != null) {
                    long now = Math.max(0, ChannelRig.tank(com.valier.tweaks.storage.BlockTankBarrel.FLUID, scope, CH + "f" + at)) + did * f.amount;
                    for (FluidStack q : m.fluidIn) if (q != null && q.isFluidEqual(f)) now += q.amount;
                    if (now != had[4 + at]) bad += k.id + " " + f.getFluid().getName() + " " + now + " of " + had[4 + at] + "; ";
                    at++;
                }
            }
        }
        check(ran > 50 && bad.isEmpty(), "drawing straight from the barrels loses nothing and makes nothing twice (" + ran + " recipes; " + (bad.length() > 600 ? bad.substring(0, 600) : bad) + ")");
    }

    /** What its barrels cost the server: 32 steam turbines at x4, and 32 wiremills, all on tags. By reflection, so that older builds run it too. */
    private void cost() {
        java.lang.reflect.Field eager = null;
        try {
            eager = TileRecipeMachine.class.getDeclaredField("EAGER");
        } catch (NoSuchFieldException e) {}
        GTRecipe wire = null;
        for (GTRecipe q : gregtech.api.recipe.RecipeMaps.wiremillRecipes.getAllRecipes()) if (q.mEnabled && !q.mFakeRecipe && q.mEUt <= 30 && q.mInputs.length > 0 && q.mInputs[0] != null && q.mInputs[0].stackSize == 1 && q.mDuration >= 100 && q.mOutputs.length == 1) {
            wire = q;
            break;
        }
        for (int what = 0; what < 2; what++) for (int tier = 3; tier <= 5; tier += 2) try {
            List<TileSoloMachine> l = new ArrayList<>();
            for (int i = 0; i < 32; i++) l.add(machine(what == 0 ? SoloKind.STEAM_TURBINE : SoloKind.WIREMILL, bx + i % 8, bz + i / 8));
            FluidStack steam = new FluidStack(TileArcaneBoiler.steam(), 1000);
            String[] tags = what == 0 ? barrels(new ItemStack[0], new FluidStack[] { steam }) : barrels(wire.mInputs, new FluidStack[0]), to = what == 0 ? new String[] { "", "" } : outs(wire);
            for (TileSoloMachine m : l) {
                ready(m, 0, tier, 3);
                if (what == 1) for (ItemStack i : wire.mInputs) if (number(i)) m.circuit = i.getItemDamage();
                m.tags[TileRecipeMachine.TAG_IN] = tags[0];
                m.tags[TileRecipeMachine.TAG_FLUID_IN] = tags[1];
                m.tags[TileRecipeMachine.TAG_OUT] = to[0];
            }
            double[] best = { 1e9, 1e9 };
            double made = 0, from = 0;
            for (int round = -20; round < 100; round++) { // by turns, so that whatever else the PC does hits both
                int old = eager == null ? 0 : round & 1;
                if (eager != null) eager.setBoolean(null, old == 1);
                long spent = 0;
                for (int t = 0; t < 120; t++) {
                    if (what == 0) ChannelRig.set(scope, CH + "f0", true, 1_000_000_000_000L);
                    else stock(wire);
                    for (TileSoloMachine m : l) {
                        m.charge = m.chargeCap();
                        if (what == 1) m.eu = m.euCap();
                        else {
                            if (round >= 0) made += m.eu;
                            m.eu = 0;
                            m.fluidOut[0] = null;
                        }
                    }
                    long t0 = System.nanoTime();
                    for (TileSoloMachine m : l) m.updateEntity();
                    spent += System.nanoTime() - t0;
                }
                if (round == -1) for (TileSoloMachine m : l) from += made(m);
                if (round >= 0) best[old] = Math.min(best[old], spent / 1000.0 / 120 / 32);
            }
            if (what == 1) {
                for (TileSoloMachine m : l) made += made(m);
                made -= from;
            }
            made /= 100.0 * 120 * 32;
            for (int old = 0; old < (eager == null ? 1 : 2); old++) SelfTest.log(String.format("INTAKE COST %s %s x4, %s: %.3f us a tick for %,.2f %s, %.4f us for each 1000 EU or item", what == 0 ? "steam turbine" : "wiremill", ItemVoltageCore.NAME[tier], eager == null ? "before" : old == 1 ? "a look every half second" : "a look at half",
                best[old], made, what == 0 ? "EU" : "items", what == 0 ? best[old] / made * 1000 : best[old] / made));
            clear();
        } catch (IllegalAccessException e) {
            check(false, "the field is there");
        }
        if (eager != null) try {
            eager.setBoolean(null, false);
        } catch (IllegalAccessException e) {}
    }

    private static double items(GTRecipe r) {
        double n = 0;
        for (ItemStack i : r.mInputs) if (i != null && !number(i)) n = Math.max(n, i.stackSize * 64.0 / Math.max(1, i.getMaxStackSize()));
        return n / ((double) Math.max(1, r.mEUt) * Math.max(1, r.mDuration));
    }

    private static double fluids(GTRecipe r) {
        double n = 0;
        for (FluidStack f : r.mFluidInputs) if (f != null) n = Math.max(n, f.amount);
        return n / ((double) Math.max(1, r.mEUt) * Math.max(1, r.mDuration));
    }

    private void page(String name, TileRecipeMachine m, RecipeMap<?> map, int mode) {
        List<GTRecipe> all = new ArrayList<>();
        for (GTRecipe r : map.getAllRecipes()) {
            if (!r.mEnabled || r.mFakeRecipe || r.mInputs.length > 6 || r.mFluidInputs.length > m.fluidIn.length || r.mFluidInputs.length > 0 && !m.wet()) continue;
            boolean good = true;
            for (ItemStack i : r.mInputs) good &= i != null && i.getItem() != null && i.getItemDamage() != 32767 && (number(i) || i.stackSize <= 128);
            for (ItemStack o : r.mOutputs) good &= o != null && o.getItem() != null;
            if (good) all.add(r);
        }
        if (all.isEmpty() && m.draws()) for (ItemStack i : new ItemStack[] { new ItemStack(Blocks.iron_ore, 64), new ItemStack(Blocks.cobblestone, 64) }) { // pages that are made when asked for
            GTRecipe r = SteamRecipes.find(map, new ItemStack[] { i }, new FluidStack[0], 32, null);
            if (r != null) all.add(r);
        }
        boolean ever = false;
        for (int tier : TIERS) {
            TileSoloMachine solo = m instanceof TileSoloMachine ? (TileSoloMachine) m : null;
            if (solo == null && tier > 1) break;
            long volts = solo == null ? SteamRecipes.VOLTAGE : ItemVoltageCore.volts(tier), least = solo == null || tier == 1 ? 0 : ItemVoltageCore.volts(tier) / 64;
            List<GTRecipe> may = new ArrayList<>();
            for (GTRecipe r : all) if (r.mEUt <= volts && r.mEUt > least) may.add(r); // what one uses such a core for
            boolean any = false;
            for (int by = 0; by < 2; by++) {
                may.sort(Comparator.comparingDouble(by == 0 ? r -> -items(r) : r -> -fluids(r)));
                int did = 0;
                for (int i = 0; i < may.size() && i < 12 && did < 1; i++) {
                    GTRecipe r = may.get(i);
                    if ((by == 0 ? items(r) : fluids(r)) <= 0) break;
                    if (one(name, m, mode, tier, r)) did++;
                }
                any |= did > 0;
            }
            if (!any) idle++;
            ever |= any;
        }
        if (!ever) none.add(name);
    }

    private void ready(TileRecipeMachine m, int mode, int tier, int level) {
        Arrays.fill(m.slots, null);
        Arrays.fill(m.tags, "");
        Arrays.fill(m.fluidIn, null);
        Arrays.fill(m.fluidOut, null);
        Arrays.fill(m.held, null);
        m.holding = false;
        m.job = null;
        m.last = null;
        m.owner = OWNER;
        m.carry = 0;
        m.circuit = m.redstone = m.why = 0;
        m.mode = mode;
        m.overclock = level;
        m.changed = true;
        m.clock = 0;
        if (m instanceof TileSoloMachine) {
            TileSoloMachine s = (TileSoloMachine) m;
            Arrays.fill(s.filter, null);
            s.cleanroom = CLEAN;
            s.ledger = null;
            s.slots[TileSoloMachine.CORE] = tier < 2 ? null : new ItemStack(com.valier.tweaks.ModBlocks.voltageCore, 1, tier);
        }
        GrandKind hot = m instanceof TileGrandMachine ? ((TileGrandMachine) m).kind() : null;
        if (hot == GrandKind.INFERNAL || hot == GrandKind.RETORT || hot == GrandKind.PYRO || hot == GrandKind.OIL) m.slots[TileRecipeMachine.IN - 1] = new ItemStack(gregtech.api.GregTechAPI.sBlockCasings5, 16, 9); // its coils
        live(m);
    }

    private static void live(TileRecipeMachine m) {
        m.length = Math.max(1, m.shape() == null ? 1 : m.shape().min());
        m.scanIn = 1 << 28;
        m.charge = m.overclock > 0 ? m.chargeCap() : 0;
        if (m instanceof TileSoloMachine) ((TileSoloMachine) m).eu = ((TileSoloMachine) m).euCap();
        else ((TileSteamMachine) m).steam = TileSteamMachine.STEAM_CAP;
    }

    private static void out(TileRecipeMachine m) {
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) m.slots[i] = null;
        Arrays.fill(m.fluidOut, null);
        Arrays.fill(m.held, null);
        if (m.holding) m.changed = true;
        m.holding = false;
    }

    private static double made(TileRecipeMachine m) {
        return m.finished + (m.job == null || m.job.total <= 0 ? 0 : m.job.count() * Math.min(1, m.job.done / m.job.total));
    }

    /** How many recipes in RUN ticks; hand: its slots and tanks are filled up each tick. */
    private double run(TileRecipeMachine m, GTRecipe r, boolean hand) {
        double from = 0;
        for (int t = 0; t < WARM + RUN; t++) {
            if (t == WARM) from = made(m);
            live(m);
            if (hand) {
                out(m);
                int at = 0, kinds = 0;
                for (ItemStack i : r.mInputs) if (!number(i)) kinds++;
                for (ItemStack i : r.mInputs) if (!number(i)) for (int n = 0; n < (m.draws() || i.stackSize == 0 ? 1 : Math.max(1, Math.min(4, 8 / kinds))) && at < 9; n++) {
                    m.slots[at] = i.copy();
                    m.slots[at++].stackSize = i.stackSize == 0 ? 1 : m.draws() ? 1_000_000 : i.getMaxStackSize();
                }
                at = 0;
                for (FluidStack f : r.mFluidInputs) if (f != null) (m.fluidIn[at++] = f.copy()).amount = m.fluidCap();
                m.changed |= m.job == null;
            } else {
                if (m.tags[TileRecipeMachine.TAG_OUT].isEmpty() && m.tags[TileRecipeMachine.TAG_FLUID_OUT].isEmpty()) out(m);
                stock(r);
                int at = TileRecipeMachine.IN - 1; // a mill's ball wears out
                for (ItemStack i : r.mInputs) if (i.stackSize == 0 && !number(i)) (m.slots[at--] = i.copy()).stackSize = 1;
            }
            m.updateEntity();
        }
        return made(m) - from;
    }

    private void stock(GTRecipe r) {
        int at = 0;
        for (ItemStack i : r.mInputs) if (!number(i) && i.stackSize > 0) {
            ChannelAccess.putItem(scope, CH + "i" + at, i.copy());
            ChannelRig.set(scope, CH + "i" + at++, false, 1_000_000_000_000L);
        }
        at = 0;
        for (FluidStack f : r.mFluidInputs) if (f != null) {
            ChannelAccess.putFluid(scope, CH + "f" + at, f.copy());
            ChannelRig.set(scope, CH + "f" + at++, true, 1_000_000_000_000L);
        }
        for (int i = 0; i < 9; i++) {
            ChannelRig.set(scope, CH + "o" + i, false, 0);
            ChannelRig.set(scope, CH + "p" + i, true, 0);
        }
    }

    /** Barrels for what it takes; the names for its two tags. */
    private String[] barrels(ItemStack[] in, FluidStack[] fl) {
        ChannelRig.clear(CH);
        String a = "", b = "";
        for (int x = 0; x < 8; x++) for (int h = 0; h < 2; h++) world.setBlock(bx + 30 + x, y + h, bz - 1, Blocks.air, 0, 2);
        int at = 0;
        for (ItemStack i : in) if (!number(i) && i.stackSize > 0) {
            ChannelRig.items(world, bx + 30 + at, y, bz - 1, OWNER, CH + "i" + at, i, 64);
            a += (a.isEmpty() ? "" : ", ") + CH + "i" + at++;
        }
        at = 0;
        for (FluidStack f : fl) if (f != null) {
            ChannelRig.fluid(world, bx + 30 + at, y + 1, bz - 1, OWNER, CH + "f" + at, f);
            b += (b.isEmpty() ? "" : ", ") + CH + "f" + at++;
        }
        return new String[] { a, b };
    }

    /** And empty ones for what it makes. */
    private String[] outs(GTRecipe r) {
        String a = "", b = "";
        int at = 0;
        List<ItemStack> seen = new ArrayList<>();
        for (ItemStack i : r.mOutputs) {
            boolean had = i == null;
            for (ItemStack o : seen) had |= TileMachine.same(o, i);
            if (had) continue;
            seen.add(i);
            world.setBlock(bx + 30 + at, y, bz - 3, Blocks.air, 0, 2);
            ChannelRig.items(world, bx + 30 + at, y, bz - 3, OWNER, CH + "o" + at, null, 0);
            a += (a.isEmpty() ? "" : ", ") + CH + "o" + at++;
        }
        at = 0;
        for (FluidStack f : r.mFluidOutputs) if (f != null) {
            world.setBlock(bx + 30 + at, y + 1, bz - 3, Blocks.air, 0, 2);
            ChannelRig.fluid(world, bx + 30 + at, y + 1, bz - 3, OWNER, CH + "p" + at, null);
            b += (b.isEmpty() ? "" : ", ") + CH + "p" + at++;
        }
        return new String[] { a, b };
    }

    private boolean one(String name, TileRecipeMachine m, int mode, int tier, GTRecipe r) {
        try {
            for (int level = 0; level <= 3; level += 3) {
                ready(m, mode, tier, level);
                int circuit = 0;
                for (ItemStack i : r.mInputs) if (number(i)) circuit = i.getItemDamage();
                m.circuit = circuit;
                double ideal = run(m, r, true);
                if (ideal <= 0) return false;
                ready(m, mode, tier, level);
                m.circuit = circuit;
                String[] tags = barrels(r.mInputs, r.mFluidInputs);
                m.tags[TileRecipeMachine.TAG_IN] = tags[0];
                m.tags[TileRecipeMachine.TAG_FLUID_IN] = tags[1];
                String[] to = outs(r);
                m.tags[TileRecipeMachine.TAG_OUT] = to[0];
                m.tags[TileRecipeMachine.TAG_FLUID_OUT] = to[1];
                int at = 0;
                for (ItemStack i : r.mInputs) if (i.stackSize == 0 && !number(i)) m.slots[TileRecipeMachine.IN - 1 - at++] = i.copy();
                for (int i = 0; i < at; i++) m.slots[TileRecipeMachine.IN - 1 - i].stackSize = 1;
                note(String.format("%s %s x%d", name, ItemVoltageCore.NAME[tier], level + 1), run(m, r, false), ideal, text(r));
            }
        } catch (RuntimeException e) {
            SelfTest.log("INTAKE " + name + " threw " + e + " at " + e.getStackTrace()[0]);
            return false;
        }
        return true;
    }

    private void note(String name, double got, double ideal, String what) {
        tried++;
        double part = got / ideal;
        if (part >= .9) return;
        slow++;
        worst.add(String.format(Locale.ROOT, "%.3f %s: %.1f a tick of %.1f | %s", part, name, got / RUN, ideal / RUN, what));
        order.add(new double[] { part });
    }

    private static String text(GTRecipe r) {
        StringBuilder s = new StringBuilder();
        for (ItemStack i : r.mInputs) s.append(i.stackSize).append(' ').append(i.getUnlocalizedName()).append(", ");
        for (FluidStack f : r.mFluidInputs) if (f != null) s.append(f.amount).append(" mB ").append(f.getFluid().getName()).append(", ");
        return s + "" + r.mEUt + " EU/t, " + r.mDuration + " ticks";
    }

    // ---- what burns a fluid ---------------------------------------------------------------------------------------------

    private void power(String name, TileSoloMachine m) {
        SoloWork w = SoloWork.of(m.kind());
        if (w == null) return;
        List<Fluid> l = new ArrayList<>();
        for (Fluid f : FluidRegistry.getRegisteredFluids().values()) try {
            if (w.takes(f)) l.add(f);
        } catch (RuntimeException e) {}
        if (l.isEmpty()) return;
        for (int tier : TIERS) {
            boolean any = false;
            for (int level = 0; level <= 3; level += 3) {
                Fluid fuel = null; // the one it burns most of
                double ideal = 0, drank = 0;
                for (int i = 0; i < l.size() && i < 24; i++) {
                    ready(m, 0, tier, level);
                    double[] v = burn(m, l.get(i), true, 60);
                    if (v[0] > 0 && v[1] > drank) {
                        fuel = l.get(i);
                        drank = v[1];
                    }
                }
                if (fuel == null) continue;
                if (drank >= 60L * m.fluidCap() * .9) SelfTest.log("INTAKE TANK " + name + " " + ItemVoltageCore.NAME[tier] + " empties its whole tank each tick: " + m.fluidCap());
                any = true;
                ready(m, 0, tier, level);
                ideal = burn(m, fuel, true, RUN)[0];
                ready(m, 0, tier, level);
                m.tags[TileRecipeMachine.TAG_FLUID_IN] = barrels(new ItemStack[0], new FluidStack[] { new FluidStack(fuel, 1000) })[1];
                note(String.format("%s %s x%d", name, ItemVoltageCore.NAME[tier], level + 1), burn(m, fuel, false, RUN)[0], ideal, String.format("%.0f mB of %s a tick", drank / 60, fuel.getName()));
            }
            if (!any) idle++;
        }
    }

    /** EU made and mB drunk. */
    private double[] burn(TileSoloMachine m, Fluid f, boolean hand, int ticks) {
        double eu = 0, mb = 0;
        int warm = hand ? 0 : WARM;
        for (int t = 0; t < warm + ticks; t++) {
            live(m);
            m.eu = 0;
            Arrays.fill(m.fluidOut, null);
            if (hand) m.fluidIn[0] = new FluidStack(f, m.fluidCap());
            else ChannelRig.set(scope, CH + "f0", true, 1_000_000_000_000L);
            m.changed = true;
            m.updateEntity();
            if (t < warm) continue;
            eu += m.eu;
            if (hand) mb += m.fluidCap() - (m.fluidIn[0] == null ? 0 : m.fluidIn[0].amount);
        }
        return new double[] { eu, mb };
    }
}
