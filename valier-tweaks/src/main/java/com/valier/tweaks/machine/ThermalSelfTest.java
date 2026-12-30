package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;

import gregtech.api.enums.ItemList;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;

/** Part of {@code selftest progression}: the Infernal Furnace, the Arcane Coke Retort and the Crucible of Alloys at work, and all new machines beside GregTech's. */
final class ThermalSelfTest {

    private static final UUID OWNER = UUID.nameUUIDFromBytes("vtweaks-progression".getBytes());
    private static final GrandKind[] ALL = { GrandKind.INFERNAL, GrandKind.RETORT, GrandKind.ALLOY_CRUCIBLE };
    private static final int IN = TileRecipeMachine.IN, OUT = TileRecipeMachine.OUT, BANK = IN - 1;
    private static final ItemList[] COILS = { ItemList.Casing_Coil_Cupronickel, ItemList.Casing_Coil_Kanthal, ItemList.Casing_Coil_Nichrome, ItemList.Casing_Coil_TungstenSteel, ItemList.Casing_Coil_HSSG };
    private static final int[] HEAT = { 1801, 2701, 3601, 4501, 5401 };
    private final WorldServer w;
    private final int x, y, z;

    private ThermalSelfTest(WorldServer w, int x, int y, int z) {
        this.w = w;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    private interface Part {

        void go() throws Exception;
    }

    static void run(WorldServer w, int x, int y, int z) {
        ThermalSelfTest t = new ThermalSelfTest(w, x + 20, y, z + 20);
        for (Part p : new Part[] { t::gates, t::bank, t::gone, t::magic, t::cooling, t::retort, t::crucible, t::full, t::boosts, t::edges, t::oil, t::rivals, t::cost }) {
            t.clear();
            try {
                p.go();
            } catch (Throwable e) {
                com.valier.tweaks.ValierTweaks.LOG.error("[ValierTweaks SelfTest] thermal", e);
                check(false, "the high heat machines ran without an exception (" + e + ")");
            }
        }
        t.clear();
    }

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    private void clear() {
        for (int a = -8; a < 28; a++) for (int c = -8; c < 28; c++) for (int h = y - 2; h < y + 9; h++) if (!w.isAirBlock(x + a, h, z + c)) w.setBlock(x + a, h, z + c, Blocks.air, 0, 2);
    }

    private TileGrandMachine build(GrandKind k, int cx, int cz, int facing, int tier) {
        MachineShots.grand(w, cx, y, cz, k, facing, true);
        TileGrandMachine b = (TileGrandMachine) w.getTileEntity(cx, y, cz);
        b.owner = OWNER;
        SoloSelfTest.fresh(b);
        SoloSelfTest.tier(b, tier);
        b.check();
        return b;
    }

    private TileGrandMachine build(GrandKind k, int tier) {
        return build(k, x, z, 2, tier);
    }

    private static int need(GrandKind k) {
        return k == GrandKind.INFERNAL || k == GrandKind.OIL ? 16 : k == GrandKind.PYRO ? 12 : k == GrandKind.RETORT ? 8 : 0;
    }

    /** Empty but for a coil bank (-1: none) and n of a recipe. */
    private static void load(TileGrandMachine b, int tier, int coil, GTRecipe r, int n) {
        SoloSelfTest.fresh(b);
        SoloSelfTest.tier(b, tier);
        if (r != null) SoloSelfTest.load(b, r, n);
        if (coil >= 0) b.slots[BANK] = COILS[coil].get(need(b.kind()));
        b.changed = true;
        b.eu = b.euCap();
    }

    private static void tick(TileGrandMachine b, int n) {
        for (int i = 0; i < n; i++) {
            b.eu = b.euCap();
            b.updateEntity();
        }
    }

    /** {ticks, EU} to the end of n recipes. */
    private static double[] finish(TileGrandMachine b, long n) {
        double eu = 0;
        int t = 0;
        while (b.finished < n && t < 400_000) {
            b.eu = b.euCap();
            b.updateEntity();
            eu += b.euCap() - b.eu;
            t++;
        }
        return new double[] { t, eu };
    }

    private static int items(TileGrandMachine b, ItemStack what) {
        int n = 0;
        for (int i = IN; i < IN + OUT; i++) if (b.slots[i] != null && TileMachine.same(b.slots[i], what)) n += b.slots[i].stackSize;
        return n;
    }

    private static int left(TileGrandMachine b) {
        int n = 0;
        for (int i = 0; i < BANK; i++) if (b.slots[i] != null) n += b.slots[i].stackSize;
        for (FluidStack f : b.fluidIn) if (f != null) n += f.amount;
        return n;
    }

    private static boolean made(TileGrandMachine b, GTRecipe r, int n) {
        boolean ok = b.finished == n;
        for (int i = 0; i < r.mOutputs.length; i++) if (r.mOutputs[i] != null) {
            int got = items(b, r.mOutputs[i]), most = 0, least = 0;
            for (int q = 0; q < r.mOutputs.length; q++) if (r.mOutputs[q] != null && TileMachine.same(r.mOutputs[q], r.mOutputs[i])) {
                most += n * r.mOutputs[q].stackSize;
                if (r.getOutputChance(q) >= 10_000) least += n * r.mOutputs[q].stackSize;
            }
            ok &= got >= least && got <= most;
        }
        for (FluidStack f : r.mFluidOutputs) ok &= f == null || GrandSaveTest.held(b, f) == n * GrandSaveTest.total(r, f);
        return ok;
    }

    private static boolean plain(GTRecipe r, int slots) {
        if (!r.mEnabled || r.mFakeRecipe || r.mSpecialItems != null || r.mInputs.length > slots || r.mOutputs.length > 9 || r.mDuration > 40_000 || r.mDuration < 20) return false;
        for (ItemStack s : r.mInputs) if (s == null || s.getItemDamage() == 32767 || s.stackSize * 4 > 64 && !SoloSelfTest.circuit(s)) return false;
        for (ItemStack s : r.mOutputs) if (s == null || s.stackSize * 4 > 64) return false;
        return r.mOutputs.length > 0 && r.mOutputs[0] != null || r.mFluidOutputs.length > 0 && r.mFluidOutputs[0] != null;
    }

    private static String name(GTRecipe r) {
        return (r.mOutputs.length > 0 && r.mOutputs[0] != null ? r.mOutputs[0].getDisplayName() : r.mFluidOutputs[0].getLocalizedName()) + " (" + r.mEUt + " EU/t, " + r.mDuration + " ticks, " + r.mSpecialValue + " K)";
    }

    /** GregTech itself finds this recipe for its inputs, and no other. */
    private static boolean own(RecipeMap<?> map, GTRecipe r) {
        return SteamRecipes.find(map, copies(r), r.mFluidInputs, Integer.MAX_VALUE, null) == r;
    }

    private static ItemStack[] copies(GTRecipe r) {
        ItemStack[] a = new ItemStack[r.mInputs.length];
        for (int i = 0; i < a.length; i++) {
            a[i] = r.mInputs[i].copy();
            a[i].stackSize = Math.max(1, a[i].stackSize) * (SoloSelfTest.circuit(a[i]) ? 1 : 4);
        }
        return a;
    }

    /** The recipe nearest a heat, over or under it, that a tier has the voltage for. */
    private static GTRecipe near(int kelvin, boolean over, int tier, boolean gas) {
        GTRecipe best = null;
        for (GTRecipe r : RecipeMaps.blastFurnaceRecipes.getAllRecipes()) {
            int d = over ? r.mSpecialValue - kelvin : kelvin - r.mSpecialValue;
            if (d < (over ? 1 : 0) || best != null && d >= (over ? best.mSpecialValue - kelvin : kelvin - best.mSpecialValue)) continue;
            if (!plain(r, 7) || r.mEUt > ItemVoltageCore.volts(tier) || gas && (r.mFluidInputs.length == 0 || r.mFluidInputs[0] == null) || !own(RecipeMaps.blastFurnaceRecipes, r)) continue;
            best = r;
        }
        return best;
    }

    // ---- the Infernal Furnace -------------------------------------------------------------------------------------------------

    private void gates() {
        TileGrandMachine b = build(GrandKind.INFERNAL, 2);
        String s = "", said = "";
        for (int c = 0; c < COILS.length; c++) for (int t = 2; t <= 6; t++) {
            int cap = HEAT[c] + 100 * (t - 2);
            GTRecipe can = near(cap, false, t, false), cannot = near(cap, true, t, false);
            if (can != null) {
                load(b, t, c, can, 2);
                finish(b, 2);
                if (!made(b, can, 2) || b.slots[BANK] == null || b.slots[BANK].stackSize != 16 || left(b) != 0) s += cap + " K at " + ItemVoltageCore.NAME[t] + " doesn't make " + name(can) + " (" + b.finished + ", " + b.status + "); ";
            }
            if (cannot != null) {
                load(b, t, c, cannot, 2);
                int had = left(b);
                b.charge = b.chargeCap();
                b.overclock = 3;
                tick(b, 210);
                if (b.job != null || b.finished > 0 || left(b) != had || b.charge != b.chargeCap() || b.status != TileSoloMachine.COLD) s += cap + " K at " + ItemVoltageCore.NAME[t] + " and magic: " + name(cannot) + " status " + b.status + "; ";
            }
            if (t == 2 && c < 2) said += cap + " K at MV: makes " + (can == null ? "none" : name(can)) + ", not " + (cannot == null ? "none" : name(cannot)) + "; ";
        }
        SelfTest.log("Infernal Furnace, " + said);
        check(s.isEmpty(), "Infernal Furnace: five coils at MV to LuV make the hottest recipe within their heat and wait on the next one above it, whatever magic there is, taking nothing (" + cut(s) + ")");
        // the core, the gas
        GTRecipe hv = null;
        for (GTRecipe r : RecipeMaps.blastFurnaceRecipes.getAllRecipes()) if (hv == null && plain(r, 7) && r.mEUt > 128 && r.mEUt <= 512 && r.mSpecialValue <= 1801 && r.mFluidInputs.length > 0 && r.mFluidInputs[0] != null
            && own(RecipeMaps.blastFurnaceRecipes, r)) hv = r;
        s = "";
        if (hv == null) s = "no HV recipe with gas; ";
        else {
            load(b, 2, 0, hv, 2);
            b.charge = b.chargeCap();
            b.overclock = 3;
            tick(b, 210);
            if (b.job != null || b.status != TileSoloMachine.BETTER_CORE) s += "MV core starts " + name(hv) + " " + b.status + "; ";
            load(b, 1, 4, near(1801, false, 1, false), 2);
            tick(b, 210);
            if (b.job != null || b.finished > 0) s += "an LV core works; ";
            load(b, 3, 0, hv, 2);
            Arrays.fill(b.fluidIn, null);
            b.charge = b.chargeCap();
            b.overclock = 3;
            tick(b, 210);
            if (b.job != null || b.finished > 0 || b.charge != b.chargeCap()) s += "works without its gas; ";
        }
        check(s.isEmpty(), "a recipe over its voltage, an LV core or missing gas (" + (hv == null ? "" : name(hv) + ", " + hv.mFluidInputs[0].getLocalizedName()) + ") keep it from starting, with x4 and a full charge too (" + s + ")");
    }

    private void bank() {
        TileGrandMachine b = build(GrandKind.INFERNAL, 3);
        GTRecipe r = near(1801, false, 3, false);
        String s = "";
        for (int i = 0; i < 6; i++) {
            load(b, 3, -1, r, 2);
            if (i == 1) b.slots[BANK] = COILS[0].get(15);
            if (i == 2) {
                b.slots[BANK] = COILS[0].get(8);
                b.slots[BANK - 1] = COILS[0].get(8);
            }
            if (i == 3) {
                b.slots[BANK] = COILS[0].get(16);
                b.slots[BANK - 1] = COILS[1].get(16);
            }
            if (i == 4) b.slots[BANK] = new ItemStack(Items.coal, 16);
            if (i == 5) b.slots[BANK] = COILS[0].get(20);
            tick(b, 210);
            if (i < 5 ? b.job != null || b.finished > 0 || i != 4 && b.status != TileSoloMachine.COILS : b.job == null && b.finished == 0) s += "bank " + i + ": " + b.finished + " status " + b.status + "; ";
        }
        // pipes bring one in and can't take it out
        load(b, 3, 0, null, 0);
        boolean in = b.valid(0, COILS[1].get(1)) && !b.valid(0, new ItemStack(Items.bone));
        int[] at = new int[3];
        b.each((a, h, c) -> {
            if (w.getTileEntity(a, h, c) instanceof TileMachineIO) {
                at[0] = a;
                at[1] = h;
                at[2] = c;
            }
        });
        boolean stays = !((TileMachineIO) w.getTileEntity(at[0], at[1], at[2])).canExtractItem(BANK, b.slots[BANK], 1);
        check(s.isEmpty() && in && stays, "Infernal Furnace: no coils, 15, two halves or two kinds don't work, one stack of 16 or more does; pipes can bring coils, not take them out (" + s + in + stays + ")");
    }

    /** The bank or the core gone in the middle of a job, and the machine saved so. */
    private void gone() {
        for (GrandKind k : ALL) {
            TileGrandMachine b = build(k, 5);
            GTRecipe r = sample(k, 4);
            int coil = need(k) == 0 ? -1 : 2;
            String s = "";
            load(b, 5, coil, r, 2);
            b.charge = 10_000;
            b.overclock = 1;
            tick(b, 1);
            if (b.job != null) b.job.total = Math.max(b.job.total, 500); // long enough to interrupt
            tick(b, 4);
            boolean ran = b.job != null;
            for (int i = need(k) == 0 ? 3 : 0; i < 4; i++) {
                ItemStack core = b.slots[TileSoloMachine.CORE], bank = b.slots[BANK];
                if (i == 0) b.slots[BANK] = null;
                if (i == 1) b.slots[BANK] = COILS[0].get(need(k)); // colder than it was planned with
                if (i == 2) b.slots[BANK] = COILS[2].get(need(k) - 1);
                if (i == 3) SoloSelfTest.tier(b, 4);
                double done = b.job == null ? -1 : b.job.done, charge = b.charge;
                double eu = b.eu = Math.min(b.euCap(), 1000);
                for (int q = 0; q < 50; q++) b.updateEntity();
                NBTTagCompound t = new NBTTagCompound();
                b.writeToNBT(t);
                b.readFromNBT(t);
                for (int q = 0; q < 50; q++) b.updateEntity();
                int want = i == 3 ? TileSoloMachine.BETTER_CORE : i == 1 ? TileSoloMachine.COLD : TileSoloMachine.COILS;
                if (b.job == null || b.job.done != done || b.charge != charge || b.eu != eu || b.status != want) s += "case " + i + " status " + b.status + " done " + (b.job == null ? "none" : b.job.done + " of " + done) + "; ";
                b.slots[BANK] = bank;
                b.slots[TileSoloMachine.CORE] = core;
                tick(b, 1);
                if (b.job != null && b.job.done <= done) s += "case " + i + " doesn't go on; ";
                if (b.job == null && b.finished == 0) s += "case " + i + " lost its job; ";
                if (b.job == null) {
                    s += "too short a job; ";
                    break;
                }
            }
            finish(b, 2);
            check(ran && s.isEmpty() && made(b, r, 2) && (coil < 0 || b.slots[BANK].stackSize == need(k)), k.title + ": " + (coil < 0 ? "a lower core" : "its coils taken out, colder ones, one coil fewer, and a lower core")
                + " in the middle of a job, saved and loaded so: it stands still at no EU or charge, goes on when put back, and gives everything once (" + name(r) + ") (" + s + b.finished + ")");
            clear();
        }
    }

    /** Valier Magic's own materials. */
    private void magic() {
        if (!cpw.mods.fml.common.Loader.isModLoaded("valiermagic")) {
            SelfTest.log("SKIPPED Valier Magic's blast recipes: it isn't here");
            return;
        }
        TileGrandMachine b = build(GrandKind.INFERNAL, 3);
        int n = 0, ok = 0;
        String s = "", first = "";
        for (GTRecipe r : RecipeMaps.blastFurnaceRecipes.getAllRecipes()) {
            if (!plain(r, 7) || !ours(r) || r.mEUt > ItemVoltageCore.volts(8) || r.mSpecialValue > HEAT[4] + 600) continue;
            int t = Math.max(2, SoloSelfTest.tierFor(r)), c = 0;
            while (c < 4 && HEAT[c] + 100 * (t - 2) < r.mSpecialValue) c++;
            while (HEAT[c] + 100 * (t - 2) < r.mSpecialValue) t++;
            n++;
            load(b, t, c, r, 2);
            finish(b, 2);
            if (made(b, r, 2)) ok++;
            else s += name(r) + " (" + b.finished + ", " + b.status + "); ";
            if (first.isEmpty()) first = name(r);
        }
        check(n > 0 && ok == n, "Infernal Furnace: " + ok + " of " + n + " of Valier Magic's blast recipes, such as " + first + " (" + cut(s) + ")");
    }

    private static final List<ItemStack> DUSTS = new ArrayList<>();

    /** From a dust of one of Valier Magic's metals, which are GregTech materials. */
    private static boolean ours(GTRecipe r) {
        if (DUSTS.isEmpty()) try {
            Class<?> m = Class.forName("com.valier.magic.material.MagicMaterial");
            java.lang.reflect.Method get = Class.forName("com.valier.magic.material.MagicMaterials")
                .getMethod("get", m, gregtech.api.enums.OrePrefixes.class, int.class);
            for (Object o : m.getEnumConstants()) {
                ItemStack s = (ItemStack) get.invoke(null, o, gregtech.api.enums.OrePrefixes.dust, 1);
                if (s != null) DUSTS.add(s);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        for (ItemStack s : r.mInputs) for (ItemStack d : DUSTS) if (s != null && TileMachine.same(s, d)) return true;
        return false;
    }

    /** A hot ingot out of the furnace, cooled in the Cryogenic Condenser. */
    private void cooling() {
        TileGrandMachine b = build(GrandKind.INFERNAL, 5), c = build(GrandKind.CRYO, x + 14, z, 2, 5);
        String s = "", said = "";
        int n = 0;
        java.util.Set<String> had = new java.util.HashSet<>();
        for (GTRecipe r : RecipeMaps.blastFurnaceRecipes.getAllRecipes()) {
            if (n >= 8) break;
            if (!plain(r, 7) || r.mOutputs.length != 1 && r.mOutputs.length != 2 || r.mEUt > ItemVoltageCore.volts(5) || r.mSpecialValue > 4801 || r.mSpecialValue < 1800 || !own(RecipeMaps.blastFurnaceRecipes, r)) continue;
            ItemStack hot = r.mOutputs[0].copy();
            hot.stackSize = 4;
            GTRecipe cool = SteamRecipes.find(GrandRecipes.map(GrandKind.CRYO, 0), new ItemStack[] { hot }, new FluidStack[0], ItemVoltageCore.volts(5), null);
            if (cool == null || cool.mInputs.length != 1 || !had.add(r.mOutputs[0].getDisplayName())) continue;
            n++;
            load(b, 5, 3, r, 4);
            finish(b, 4);
            int got = items(b, r.mOutputs[0]);
            load(c, 5, -1, null, 0);
            for (int i = IN, q = 0; i < IN + OUT; i++) if (b.slots[i] != null && TileMachine.same(b.slots[i], r.mOutputs[0])) c.slots[q++] = b.slots[i].copy();
            c.changed = true;
            finish(c, got / cool.mInputs[0].stackSize);
            int cold = items(c, cool.mOutputs[0]);
            if (!made(b, r, 4) || got != 4 * r.mOutputs[0].stackSize || cold != got / cool.mInputs[0].stackSize * cool.mOutputs[0].stackSize) s += name(r) + ": " + got + " hot, " + cold + " cold; ";
            said += got + " " + r.mOutputs[0].getDisplayName() + " to " + cold + " " + cool.mOutputs[0].getDisplayName() + "; ";
        }
        SelfTest.log("cooled: " + said);
        check(n > 0 && s.isEmpty(), n + " kinds of hot ingots from the Infernal Furnace cooled in the Cryogenic Condenser, none lost (" + s + ")");
    }

    // ---- the other two --------------------------------------------------------------------------------------------------------

    /** A long recipe of a map at a voltage, with nothing left to luck where there is one. */
    private static GTRecipe sample(GrandKind k, int tier) {
        RecipeMap<?> map = GrandRecipes.map(k, 0);
        GTRecipe best = null;
        for (GTRecipe r : map.getAllRecipes()) {
            if (!plain(r, k == GrandKind.ALLOY_CRUCIBLE ? 9 : 7) || k == GrandKind.INFERNAL && r.mSpecialValue > 3601 || r.mEUt > ItemVoltageCore.volts(tier) || r.mFluidInputs.length > TileGrandMachine.TANKS_IN || !own(map, r)) continue;
            if (best == null || r.mDuration > best.mDuration) best = r;
        }
        return best;
    }

    private void retort() {
        TileGrandMachine b = build(GrandKind.RETORT, 3);
        GTRecipe r = sample(GrandKind.RETORT, 3);
        String s = "", said = "";
        double first = 0;
        for (int c = 0; c < COILS.length; c++) {
            load(b, 3, c, r, 2);
            double[] t = finish(b, 2);
            if (c == 0) first = t[1];
            double want = first * Math.pow(.98, c);
            said += String.format("%s %,.0f EU; ", COILS[c].get(1)
                .getDisplayName(), t[1]);
            if (!made(b, r, 2) || Math.abs(t[1] - want) > want * .004 || left(b) != 0 || b.slots[BANK].stackSize != 8) s += "coil " + c + ": " + b.finished + ", " + t[1] + " of " + want + "; ";
        }
        SelfTest.log("Arcane Coke Retort, two of " + name(r) + ": " + said);
        load(b, 2, 0, r, 2);
        b.charge = b.chargeCap();
        tick(b, 210);
        if (b.job != null || b.finished > 0) s += "an MV core works; ";
        check(s.isEmpty(), "Arcane Coke Retort: 2% less EU for each better coil, the same coke and creosote, and nothing with an MV core (" + s + ")");
    }

    private void crucible() {
        TileGrandMachine b = build(GrandKind.ALLOY_CRUCIBLE, 4);
        RecipeMap<?> map = RecipeMaps.alloyBlastSmelterRecipes;
        GTRecipe many = null, wet = null;
        int most = 0, wets = 0, volts = 0;
        for (GTRecipe r : map.getAllRecipes()) {
            if (!r.mEnabled || r.mFakeRecipe) continue;
            most = Math.max(most, r.mInputs.length);
            wets = Math.max(wets, r.mFluidInputs.length);
            if (r.mInputs.length > 9 || r.mEUt > ItemVoltageCore.volts(9)) continue;
            if (!plain(r, 9) || !own(map, r)) continue;
            if (many == null || r.mInputs.length > many.mInputs.length) many = r;
            if (r.mFluidInputs.length > 0 && r.mFluidInputs[0] != null && (wet == null || r.mFluidInputs.length > wet.mFluidInputs.length)) wet = r;
        }
        String s = most > 10 || wets > TileGrandMachine.TANKS_IN ? "a recipe has " + most + " inputs and " + wets + " fluids; " : "", said = "";
        for (GTRecipe r : new GTRecipe[] { many, wet }) if (r != null) {
            int t = Math.max(4, SoloSelfTest.tierFor(r));
            load(b, t, -1, r, 2);
            finish(b, 2);
            said += r.mInputs.length + " items and " + r.mFluidInputs.length + " fluids to " + name(r) + "; ";
            if (!made(b, r, 2) || left(b) != 0) s += name(r) + " made " + b.finished + " (" + b.status + "); ";
        }
        SelfTest.log("Crucible of Alloys (at most " + most + " items, " + wets + " fluids in a recipe): " + said);
        // not a furnace for anything else, and its hardware
        load(b, 4, -1, near(1801, false, 2, false), 2);
        for (int i = 0; i < b.fluidIn.length; i++) b.fluidIn[i] = null;
        tick(b, 210);
        GTRecipe made = b.last instanceof GTRecipe ? (GTRecipe) b.last : null;
        if (made != null && !map.getAllRecipes()
            .contains(made)) s += "it runs a recipe of another map; ";
        load(b, 3, -1, sample(GrandKind.ALLOY_CRUCIBLE, 3), 2);
        tick(b, 210);
        if (b.job != null || b.finished > 0) s += "an HV core works; ";
        ItemStack item = BlockGrandMachine.item(GrandKind.ALLOY_CRUCIBLE, 1);
        int found = 0;
        for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) if (r.mEnabled && r.mOutputs.length > 0 && r.mOutputs[0] != null && item.isItemEqual(r.mOutputs[0])) for (ItemStack i : r.mInputs)
            if (i != null && i.stackSize == 16) {
                found++;
                SelfTest.log("the Crucible is assembled at " + r.mEUt + " EU/t from 16 " + i.getDisplayName() + " and " + (r.mInputs[0] == i ? "" : r.mInputs[0].getDisplayName()));
            }
        check(s.isEmpty() && found == 1, "Crucible of Alloys: its longest and wettest recipes whole, only alloy blast recipes, an EV core, and 16 containment coils in its assembler recipe (" + s + found + ")");
    }

    private void full() {
        String s = "";
        for (GrandKind k : ALL) {
            TileGrandMachine b = build(k, 5);
            GTRecipe r = sample(k, 4);
            load(b, 5, need(k) == 0 ? -1 : 3, r, 2);
            for (int i = IN; i < IN + OUT; i++) b.slots[i] = new ItemStack(Items.stick, 64);
            for (int i = 0; i < b.fluidOut.length; i++) {
                b.fluidOut[i] = new FluidStack(net.minecraftforge.fluids.FluidRegistry.LAVA, b.fluidCap());
                b.fluidOut[i].tag = new NBTTagCompound();
                b.fluidOut[i].tag.setInteger("n", i);
            }
            List<int[]> ports = new ArrayList<>();
            b.each((a, h, c) -> {
                if (GrandShape.port(w.getBlockMetadata(a, h, c) & 7)) ports.add(new int[] { a, h, c });
            });
            int[] p = ports.get(0);
            w.setBlock(p[0], p[1], p[2], ModBlocks.grandHatch, BlockGrandPart.MAINTENANCE, 3);
            b.check();
            int had = left(b);
            tick(b, 130);
            int on = w.getBlock(p[0], p[1], p[2])
                .isProvidingWeakPower(w, p[0], p[1], p[2], 1);
            boolean waits = b.job == null && b.status == TileRecipeMachine.FULL && left(b) == had;
            for (int i = IN; i < IN + OUT; i++) b.slots[i] = null;
            Arrays.fill(b.fluidOut, null);
            b.changed = true;
            finish(b, 2);
            tick(b, 30);
            if (!waits || on != 15 || !made(b, r, 2)) s += k.title + ": " + waits + ", signal " + on + ", " + b.finished + "; ";
            if (need(k) > 0) { // and the signal for missing coils
                load(b, 5, -1, r, 2);
                tick(b, 130);
                on = w.getBlock(p[0], p[1], p[2])
                    .isProvidingWeakPower(w, p[0], p[1], p[2], 1);
                if (on != 15) s += k.title + ": no signal without coils; ";
            }
            clear();
        }
        check(s.isEmpty(), "full, the three wait and use nothing; the maintenance hatch signals that and missing coils; emptied, they go on (" + s + ")");
    }

    private void boosts() {
        String s = "", said = "";
        for (GrandKind k : ALL) {
            TileGrandMachine b = build(k, 5);
            GTRecipe r = sample(k, 5);
            double plain = 0, eu = 0;
            for (int o = 0; o < 4; o++) for (int magic = 0; magic < 2; magic++) {
                if (o == 0 && magic == 1) continue;
                load(b, 5, need(k) == 0 ? -1 : 3, r, 4);
                b.overclock = o;
                b.charge = magic * 190_000;
                double[] t = finish(b, 4);
                if (o == 0) {
                    plain = t[0];
                    eu = t[1];
                }
                int mult = o == 0 ? 1 : magic > 0 ? TileRecipeMachine.MULT[o] : 1;
                double want = eu / mult, paid = magic * 190_000 - b.charge, charge = magic * b.drain(o) * t[0];
                said += String.format("%s x%d%s: %.0f ticks, %,.0f EU, %.0f charge; ", k.title, mult, magic > 0 ? " magic" : "", t[0], t[1], paid);
                if (!made(b, r, 4) || Math.abs(t[0] - plain / mult) > 2 || Math.abs(t[1] - want) > want * .05 + eu / plain * 5 || Math.abs(paid - charge) > charge * .1 + 20) s += k + " x" + (o + 1) + " magic " + magic + "; ";
            }
            clear();
        }
        SelfTest.log("at IV, four at once: " + said);
        check(s.isEmpty(), "the three with x2, x3 and x4 by magic at the same EU a tick, x1 without (" + s + ")");
    }

    private void edges() {
        String s = "";
        int tried = 0;
        for (GrandKind k : ALL) for (int f = 2; f <= 5; f++) {
            clear();
            ForgeDirection d = ForgeDirection.getOrientation(f);
            int cx = x + 5, cz = z + 5, bx = (x + 12 >> 4) << 4, bz = (z + 12 >> 4) << 4, far = 3;
            if (d.offsetX > 0) cx = bx + far - 1;
            if (d.offsetX < 0) cx = bx - far;
            if (d.offsetZ > 0) cz = bz + far - 1;
            if (d.offsetZ < 0) cz = bz - far;
            TileGrandMachine b = build(k, cx, cz, f, 5);
            GTRecipe r = sample(k, 4);
            load(b, 5, need(k) == 0 ? -1 : 3, r, 2);
            tick(b, 3);
            int whole = b.length, qx = cx - far * d.offsetX >> 4, qz = cz - far * d.offsetZ >> 4;
            if (qx == cx >> 4 && qz == cz >> 4 || !PumpSelfTest.unload(w, qx, qz)) {
                SelfTest.log("SKIPPED " + k.title + " facing " + f + " over the edge: the server kept that chunk");
                continue;
            }
            tried++;
            b.checkIn = 1;
            tick(b, 60);
            boolean kept = whole > 0 && b.length == whole && !w.theChunkProviderServer.chunkExists(qx, qz);
            w.theChunkProviderServer.loadChunk(qx, qz);
            tick(b, 60);
            finish(b, 2);
            if (!kept || b.length != whole || !made(b, r, 2)) s += k + " facing " + f + ": " + kept + " " + b.length + " " + b.finished + "; ";
        }
        if (tried > 0) check(s.isEmpty(), "the three over a chunk's edge, " + tried + " ways: whole and at work without loading the other chunk, everything given once (" + s + ")");
    }

    // ---- beside GregTech's -------------------------------------------------------------------------------------------------

    /**
     * {recipes a minute, EU each} of a GregTech multiblock at a tier on the same amps as ours: its recipes at once, speed and EU as in
     * the 2.9.2 jar; first recipes at once, then overclocks (perfect ones for coils), as it does.
     */
    private static double[] theirs(GTRecipe r, int tier, int amps, int parallel, double speed, double eu, int spare) {
        double power = r.mEUt * eu * Math.pow(.95, spare / 900), time = r.mDuration / speed, budget = (double) ItemVoltageCore.volts(tier) * amps;
        int good = spare / 1800;
        parallel = (int) Math.min(parallel, budget / power);
        for (long v = Math.max(r.mEUt, 32) * 4L; v <= ItemVoltageCore.volts(tier) && time >= 2 && parallel * power * 4 <= budget; v *= 4) {
            power *= 4;
            time /= good-- > 0 ? 4 : 2;
        }
        return new double[] { parallel * 1200 / time, power * time };
    }

    /** {recipes a minute, EU each}, measured over at least three full jobs. */
    private double[] measured(GrandKind k, int tier, int coil, GTRecipe r, int amps) {
        TileGrandMachine b = build(k, tier);
        List<int[]> ports = new ArrayList<>();
        b.each((a, h, c) -> {
            if (GrandShape.port(w.getBlockMetadata(a, h, c) & 7)) ports.add(new int[] { a, h, c });
        });
        for (int i = 0; i < amps / TileGrandMachine.AMPS - 1; i++) w.setBlock(ports.get(i)[0], ports.get(i)[1], ports.get(i)[2], ModBlocks.grandHatch, BlockGrandPart.ENERGY, 3);
        b.check();
        if (b.amps() != amps) throw new IllegalStateException(b.amps() + " A, not " + amps);
        load(b, tier, coil, null, 0);
        double eu = 0;
        int t = 0, jobs = 0;
        long from = -1, did = 0;
        while (jobs < 4 && t < 400_000) {
            if (b.job == null) {
                for (int i = 0; i < IN + OUT; i++) if (i != BANK || need(k) == 0) b.slots[i] = null;
                Arrays.fill(b.fluidIn, null);
                Arrays.fill(b.fluidOut, null);
                stock(b, r);
                if (b.finished > did || from < 0) {
                    if (from < 0) from = 0;
                    else jobs++;
                    did = b.finished;
                }
            }
            b.eu = b.euCap();
            b.updateEntity();
            eu += b.euCap() - b.eu;
            t++;
        }
        clear();
        return new double[] { did * 1200.0 / t, eu / Math.max(1, did) };
    }

    /** As much of a recipe as its slots hold. */
    private static void stock(TileGrandMachine b, GTRecipe r) {
        int room = need(b.kind()) == 0 ? IN : BANK, i = 0, kinds = 0;
        for (ItemStack s : r.mInputs) if (s != null && !SoloSelfTest.circuit(s)) kinds++;
        for (int round = 0; kinds > 0 && round < room / kinds; round++) for (ItemStack s : r.mInputs) if (s != null && !SoloSelfTest.circuit(s)) {
            b.slots[i] = s.copy();
            b.slots[i++].stackSize = s.getMaxStackSize();
        }
        for (ItemStack s : r.mInputs) if (s != null && SoloSelfTest.circuit(s)) b.circuit = s.getItemDamage();
        for (int q = 0; q < r.mFluidInputs.length; q++) if (r.mFluidInputs[q] != null) {
            b.fluidIn[q] = r.mFluidInputs[q].copy();
            b.fluidIn[q].amount = b.fluidCap();
        }
        b.changed = true;
    }

    /** One step of a route: what a machine makes of what it is given, until it stops. */
    private String step(GrandKind k, int tier, int coil, int circuit, ItemStack in, FluidStack[] fluids, ItemStack out, FluidStack[] want) {
        TileGrandMachine b = build(k, tier);
        load(b, tier, coil, null, 0);
        b.circuit = circuit;
        b.slots[0] = in;
        for (int i = 0; i < fluids.length; i++) b.fluidIn[i] = fluids[i];
        b.changed = true;
        for (int i = 0; i < 40_000 && (i < 40 || b.job != null || b.status == TileRecipeMachine.RUNNING); i++) tick(b, 1);
        String s = "";
        if (out != null && items(b, out) != out.stackSize) s += items(b, out) + " of " + out.stackSize + " " + out.getDisplayName() + "; ";
        for (FluidStack f : want) {
            int n = 0;
            for (FluidStack g : b.fluidOut) if (g != null && g.isFluidEqual(f)) n += g.amount;
            if (n != f.amount) s += n + " of " + f.amount + " mB " + f.getFluid().getName() + "; ";
        }
        for (FluidStack f : b.fluidIn) if (f != null) s += f.amount + " mB " + f.getFluid().getName() + " left; ";
        clear();
        return s.isEmpty() ? "" : k.title + " (status " + b.status + "): " + s;
    }

    /** Codex's two routes to plastic (07-oil/README.md), on the pack's own recipes. */
    private void oil() {
        FluidStack[] none = {};
        String s = step(GrandKind.PYRO, 2, 0, 5, new ItemStack(Blocks.log, 32), none, new ItemStack(Items.coal, 40, 1), new FluidStack[] { gregtech.api.enums.Materials.WoodGas.getGas(3000) });
        s += step(GrandKind.FRACTIONATOR, 3, -1, 1, null, new FluidStack[] { gregtech.api.enums.Materials.WoodGas.getGas(3000) }, null, new FluidStack[] { gregtech.api.enums.Materials.Ethylene.getGas(360) });
        check(s.isEmpty(), "wood: 32 logs make 40 charcoal and 3,000 mB of wood gas, and that 360 mB of ethylene (" + s + ")");
        s = step(GrandKind.FRACTIONATOR, 3, -1, 9, null, new FluidStack[] { gregtech.api.enums.Materials.Oil.getFluid(30_000) }, null, new FluidStack[] { gregtech.api.enums.Materials.SulfuricNaphtha.getFluid(12_000) });
        s += step(GrandKind.OIL, 3, 1, 1, null, new FluidStack[] { gregtech.api.enums.Materials.Naphtha.getFluid(12_000), new FluidStack(TileArcaneBoiler.steam(), 12_000) }, null, new FluidStack[] { gregtech.api.enums.Materials.Naphtha.getLightlySteamCracked(14_400) });
        s += step(GrandKind.FRACTIONATOR, 3, -1, 0, null, new FluidStack[] { gregtech.api.enums.Materials.Naphtha.getLightlySteamCracked(14_000) }, null, new FluidStack[] { gregtech.api.enums.Materials.Ethylene.getGas(2800) });
        check(s.isEmpty(), "crude: 30,000 oil gives 12,000 sulfuric naphtha; 12,000 naphtha and as much steam 14,400 cracked, and 14,000 of that 2,800 ethylene (" + s + ")");
        // wrong or missing: nothing is used up
        String w1 = "";
        for (GrandKind k : new GrandKind[] { GrandKind.PYRO, GrandKind.OIL }) for (int bad = 0; bad < 4; bad++) {
            TileGrandMachine b = build(k, 3);
            GTRecipe r = busy(GrandRecipes.map(k, 0), 3, 0);
            load(b, bad == 0 ? k == GrandKind.PYRO ? 1 : 2 : 3, bad == 1 ? -1 : 1, null, 0);
            stock(b, r);
            if (bad == 2) b.slots[BANK].stackSize--;
            if (bad == 3) for (int i = 0; i < b.fluidOut.length; i++) b.fluidOut[i] = new FluidStack(net.minecraftforge.fluids.FluidRegistry.LAVA, b.fluidCap());
            int items = left(b), wet = 0, wet2 = 0;
            for (FluidStack f : b.fluidIn) wet += f == null ? 0 : f.amount;
            tick(b, 60);
            for (FluidStack f : b.fluidIn) wet2 += f == null ? 0 : f.amount;
            if (left(b) != items || wet != wet2 || b.job != null) w1 += k.title + " " + bad + " (status " + b.status + "); ";
            // coils out in the middle: it waits, and ends whole once they are back
            if (bad == 0) {
                load(b, 3, 1, null, 0);
                stock(b, r);
                tick(b, 2);
                ItemStack coils = b.slots[BANK];
                b.slots[BANK] = null;
                double at = b.job == null ? -1 : b.job.done;
                tick(b, 50);
                boolean held = b.job != null && b.job.done == at;
                b.slots[BANK] = coils;
                finish(b, 1);
                if (!held || b.finished < 1) w1 += k.title + " without coils in the middle; ";
            }
            clear();
        }
        check(w1.isEmpty(), "a low core, no coils, one coil short or full tanks start nothing and use nothing up; coils taken out in the middle pause it (" + w1 + ")");
    }

    private void rivals() {
        String s = "";
        for (GrandKind k : new GrandKind[] { GrandKind.COKERY, GrandKind.BLOOM }) {
            GTRecipe r = null;
            for (GTRecipe q : GrandRecipes.map(k, 0)
                .getAllRecipes()) if (r == null && q.mEnabled && !q.mFakeRecipe && q.mInputs.length > 0 && q.mInputs[0] != null && (k == GrandKind.COKERY ? q.mInputs[0].getItem() == Items.coal : q.mInputs[0].getItem() == Items.iron_ingot)) r = q;
            if (r == null) continue;
            double[] a = measured(k, 1, -1, r, TileGrandMachine.AMPS), g = { 1200.0 / r.mDuration, 0 };
            SelfTest.log(String.format("RIVAL %s at LV: %.1f a minute, %s %.2f: %.1f times", k.title, a[0], k == GrandKind.COKERY ? "GregTech's Coke Oven" : "the Bricked Blast Furnace", g[0], a[0] / g[0]));
            if (a[0] < g[0] * 4) s += k.title + "; ";
        }
        // the electric ones, each at its voltage with the coils of that age, on 16 A and with two energy hatches on 48
        for (int amps = TileGrandMachine.AMPS; amps <= 3 * TileGrandMachine.AMPS; amps += 2 * TileGrandMachine.AMPS) for (int t = 2; t <= 6; t++) {
            int spare = HEAT[t - 2] + 100 * (t - 2);
            GTRecipe r = busy(RecipeMaps.blastFurnaceRecipes, t, HEAT[t - 2]);
            double[] a = measured(GrandKind.INFERNAL, t, t - 2, r, amps);
            s += beside(GrandKind.INFERNAL, "the Electric Blast Furnace", t, amps, r, a, theirs(r, t, amps, 1, 1, 1, spare - r.mSpecialValue), 4);
            s += beside(GrandKind.INFERNAL, "the Volcanus", t, amps, r, a, theirs(r, t, amps, 8, 2.2, .9, spare - r.mSpecialValue), 1.2);
            // both do one recipe at a time: the oven (1 + coil) / 2 times as fast, the cracker for 10% less EU a coil
            r = busy(RecipeMaps.pyrolyseRecipes, t, 0);
            s += beside(GrandKind.PYRO, "the Pyrolyse Oven", t, amps, r, measured(GrandKind.PYRO, t, t - 2, r, amps), theirs(r, t, amps, 1, (t - 1) / 2.0, 1, 0), 4);
            if (t >= 3) {
                r = busy(RecipeMaps.crackingRecipes, t, 0);
                s += beside(GrandKind.OIL, "the Oil Cracker", t, amps, r, measured(GrandKind.OIL, t, t - 2, r, amps), theirs(r, t, amps, 1, 1, 1 - .1 * (t - 1), 0), 4);
                r = busy(RecipeMaps.industrialCokeOvenRecipes, t, 0);
                a = measured(GrandKind.RETORT, t, t - 2, r, amps);
                s += beside(GrandKind.RETORT, "the Industrial Coke Oven, " + (t < 5 ? 56 : 112) + " at once", t, amps, r, a, theirs(r, t, amps, t < 5 ? 56 : 112, 1, Math.pow(.98, t - 1), 0), 1.2);
            }
            if (t >= 4) {
                r = busy(RecipeMaps.alloyBlastSmelterRecipes, t, 0);
                s += beside(GrandKind.ALLOY_CRUCIBLE, "the Alloy Blast Smelter", t, amps, r, measured(GrandKind.ALLOY_CRUCIBLE, t, -1, r, amps), theirs(r, t, amps, 1, 1, 1, 0), 4);
            }
        }
        check(s.isEmpty(), "every new furnace makes more a minute than the GregTech machines it replaces, for less EU each, at every voltage (" + s + ")");
    }

    private static String beside(GrandKind k, String theirs, int t, int amps, GTRecipe r, double[] a, double[] g, double times) {
        SelfTest.log(String.format("RIVAL %s at %s on %d A, %s: %.1f a minute at %,.0f EU; %s %.1f at %,.0f: %.1f times as fast for %.0f%% of the EU", k.title, ItemVoltageCore.NAME[t], amps, name(r), a[0], a[1], theirs, g[0], g[1], a[0] / g[0],
            100 * a[1] / g[1]));
        return a[0] < g[0] * times || a[1] > g[1] * .95 ? k.title + " at " + ItemVoltageCore.NAME[t] + " on " + amps + " A beside " + theirs + "; " : "";
    }

    /** A common recipe of a voltage: small inputs, so that slots aren't what holds a machine back, and the most EU a tick. */
    private static GTRecipe busy(RecipeMap<?> map, int tier, int heat) {
        GTRecipe best = null;
        for (GTRecipe r : map.getAllRecipes()) {
            if (!plain(r, 3) || r.mDuration < 100 || r.mEUt > ItemVoltageCore.volts(tier) || heat > 0 && r.mSpecialValue > heat || !own(map, r)) continue;
            boolean small = true;
            for (ItemStack s : r.mInputs) small &= s.stackSize <= 2 || SoloSelfTest.circuit(s);
            for (ItemStack s : r.mOutputs) small &= s.stackSize <= 2;
            if (small && (best == null || r.mEUt > best.mEUt)) best = r;
        }
        if (best == null) for (GTRecipe r : map.getAllRecipes()) if (plain(r, 9) && r.mEUt <= ItemVoltageCore.volts(tier) && (heat == 0 || r.mSpecialValue <= heat) && own(map, r) && (best == null || r.mEUt > best.mEUt)) best = r;
        return best;
    }

    private void cost() {
        for (GrandKind k : new GrandKind[] { GrandKind.INFERNAL, GrandKind.RETORT, GrandKind.ALLOY_CRUCIBLE, GrandKind.PYRO, GrandKind.OIL }) {
            TileGrandMachine b = build(k, 5);
            GTRecipe r = sample(k, 5);
            double[] us = new double[2];
            for (int busy = 0; busy < 2; busy++) {
                double[] t = new double[7];
                for (int n = -2; n < 7; n++) {
                    load(b, 5, need(k) == 0 ? -1 : 3, null, 0);
                    long t0 = 0;
                    for (int i = -300; i < 10_000; i++) {
                        if (i == 0) t0 = System.nanoTime();
                        if (busy > 0 && b.job == null) {
                            for (int q = IN; q < IN + OUT; q++) b.slots[q] = null;
                            Arrays.fill(b.fluidOut, null);
                            stock(b, r);
                        }
                        b.eu = b.euCap();
                        b.updateEntity();
                    }
                    if (n >= 0) t[n] = (System.nanoTime() - t0) / 1.0e7;
                }
                Arrays.sort(t);
                us[busy] = t[3];
            }
            SelfTest.log(String.format("COST %s: %.2f microseconds a tick idle, %.2f at work", k.title, us[0], us[1]));
            check(us[0] < 20 && us[1] < 20, k.title + ": under 20 microseconds a tick");
            clear();
        }
    }

    private static String cut(String s) {
        return s.length() > 700 ? s.substring(0, 700) : s;
    }
}
