package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.SelfTest;
import com.valier.tweaks.storage.ChannelRig;

import forestry.api.apiculture.EnumBeeType;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.common.Thaumcraft;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.tiles.TileJarFillable;

/** {@code valiertweaks selftest soloworks} (2.21.0): the machines with work of their own ({@link SoloWork}), each doing it for real. */
public final class SoloWorkSelfTest extends SoloSelfTest {

    private TileSoloMachine at(SoloKind k) {
        return machine(k, bx + 10, bz + 10);
    }

    private static void until(TileSoloMachine b, int n, int most) {
        for (int i = 0; i < most && b.finished < n; i++) run(b, 1);
    }

    private static int in(TileSoloMachine b) {
        int n = 0;
        for (int i = 0; i < TileSoloMachine.IN; i++) if (b.slots[i] != null) n += b.slots[i].stackSize;
        return n;
    }

    /** How many of an item it made, whatever their tags. */
    private static int kind(TileSoloMachine b, ItemStack want) {
        int n = 0;
        for (int i = TileSoloMachine.IN; i < TileSoloMachine.IN + TileSoloMachine.OUT; i++)
            if (b.slots[i] != null && b.slots[i].getItem() == want.getItem() && (want.getItemDamage() == 32767 || b.slots[i].getItemDamage() == want.getItemDamage()
                || want.getItem() instanceof gregtech.api.items.MetaGeneratedTool && b.slots[i].getItemDamage() == want.getItemDamage() + 1)) n += b.slots[i].stackSize;
        return n;
    }

    /** One more of a part, in stacks no bigger than it makes. */
    private static void add(List<ItemStack> l, ItemStack s) {
        for (ItemStack q : l) if (TileMachine.same(q, s) && q.stackSize < q.getMaxStackSize()) {
            q.stackSize++;
            return;
        }
        l.add(s);
    }

    private static String cut(String s) {
        return s.length() > 500 ? s.substring(0, 500) : s;
    }

    private interface Try {

        void go();
    }

    /** One that throws shouldn't hide what the rest do. */
    /** VALIER_PART=ore: that part alone. */
    private static final String ONE = System.getenv("VALIER_PART");

    private void part(String name, Try t) {
        if (ONE != null && !ONE.equals(name)) return;
        try {
            t.go();
        } catch (Throwable e) {
            com.valier.tweaks.ValierTweaks.LOG.error("[ValierTweaks SelfTest] soloworks " + name, e);
            check(false, name + " ran without an exception (" + e + ")");
        }
        clear();
        ChannelRig.clear(CH);
    }

    @Override
    void tests() {
        if (LateSelfTest.LAST > 0) { // VALIER_LATE=n: the newest n machines alone
            part("late", () -> LateSelfTest.go(this));
            return;
        }
        part("rolling", () -> crafts(SoloKind.ROLLER, 60));
        part("worktable", () -> crafts(SoloKind.WORKTABLE, 300));
        part("tools", this::tools);
        part("press", this::press);
        part("vat", this::vat);
        part("algae", this::algae);
        part("bees", this::bees);
        part("regulator", this::regulator);
        part("transposer", this::transposer);
        part("infuser", this::infuser);
        part("scanner", this::scanner);
        part("charger", this::charger);
        part("power flow", this::powerFlow);
        part("power", () -> PowerSelfTest.run(this));
        part("ore", () -> OreSelfTest.run(this));
        part("farms", () -> FarmSelfTest.run(this));
        part("mass", () -> MassSelfTest.go(this));
        part("lines", () -> LineSelfTest.go(this));
        part("late", () -> LateSelfTest.go(this));
        part("heavy", () -> LineSelfTest.heavy(this));
        part("sun", this::sun);
        part("slices", () -> SliceSelfTest.run(this));
        part("lessons", () -> LineSelfTest.lessons(this));
        part("siphon", this::siphon);
        part("rock bed", this::rockBed);
        part("fluid canner", this::fluidCanner);
        part("ore maps", this::oreMaps);
        part("skywell", this::skywell);
        part("station", this::station);
    }

    // ---- sunlight (2.24.0) --------------------------------------------------------------------------------------------------

    /** What the three tutorials promise: so much a pulse, at x1 and on magic, none under a roof, and nothing lost when it is full. */
    private void sun() {
        long was = world.getWorldTime();
        world.setWorldTime(6000);
        net.minecraft.world.storage.WorldInfo info = world.getWorldInfo();
        boolean rain = info.isRaining(), storm = info.isThundering();
        info.setRaining(false);
        world.rainingStrength = world.prevRainingStrength = 0; // it ebbs away slowly
        info.setThundering(false);
        int dark0 = world.skylightSubtracted;
        world.skylightSubtracted = 0; // the world only works this out on its own tick
        try {
            SoloKind[] kinds = { SoloKind.SOLAR_BOILER, SoloKind.SOLAR_ADVANCED, SoloKind.SOLAR_PANEL };
            int[] want = { 1200, 3600, 200 }, theirs = { 480, 1440, 80 };
            for (int k = 0; k < 3; k++) for (int level = 0; level < 4; level++) {
                TileSoloMachine b = at(kinds[k]);
                boolean panel = k == 2;
                String s = "";
                b.eu = 0;
                if (!panel) b.fluidIn[0] = new FluidStack(net.minecraftforge.fluids.FluidRegistry.getFluid("ic2distilledwater"), 1000);
                b.overclock = level;
                b.charge = level == 0 ? 0 : 1000;
                b.changed = true;
                int t = 0;
                while (b.finished == 0 && t++ < 400) b.updateEntity();
                double paid = level == 0 ? 0 : 1000 - b.charge;
                int got = panel ? (int) b.eu : b.fluidOut[0] == null ? 0 : b.fluidOut[0].amount, due = want[k] * (level + 1);
                int[] fee = { 0, 40, 80, 160 };
                if (got != due || Math.abs(paid - fee[level]) > .01) s += got + " of " + due + " for " + paid + " magic; ";
                int from = t;
                while (b.finished == 1 && t++ < 800) b.updateEntity();
                if (t - from != SolarWork.PERIOD) s += (t - from) + " ticks a pulse; ";
                check(s.isEmpty(), String.format("%s at x%d: %d %s every %d ticks, %.1f times GregTech's (%s)", kinds[k].title, level + 1, due, panel ? "EU" : "mB of steam", SolarWork.PERIOD, (double) due / theirs[k], s));
                clear();
            }
            TileSoloMachine b = at(SoloKind.SOLAR_BOILER);
            b.fluidIn[0] = new FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, 1000);
            world.setBlock(b.xCoord, b.yCoord + 3, b.zCoord, net.minecraft.init.Blocks.stone);
            b.changed = true;
            for (int i = 0; i < 400; i++) b.updateEntity();
            boolean dark = b.finished == 0 && b.fluidIn[0].amount == 1000;
            world.setBlockToAir(b.xCoord, b.yCoord + 3, b.zCoord);
            world.setWorldTime(18000);
            world.skylightSubtracted = 11;
            for (int i = 0; i < 400; i++) b.updateEntity();
            boolean night = b.finished == 0;
            world.setWorldTime(6000);
            world.skylightSubtracted = 0;
            for (int i = 0; i < 400; i++) b.updateEntity();
            check(dark && night && b.finished > 0, "no steam under a roof (" + dark + ") or at night (" + night + "), and it goes on by itself in the sun (" + b.finished + " pulses)");
        } finally {
            world.setWorldTime(was);
            world.skylightSubtracted = dark0;
            info.setRaining(rain);
            info.setThundering(storm);
        }
    }

    // ---- crafting -----------------------------------------------------------------------------------------------------------

    private static ItemStack any(Object o) {
        ItemStack s = o instanceof ItemStack ? (ItemStack) o : (ItemStack) ((List<?>) o).get(0);
        s = s.copy();
        s.stackSize = 1;
        if (s.getItemDamage() == 32767) s.setItemDamage(0);
        return s;
    }

    /** Puts what a plan asks for in its slots, n times over; false when it won't go in as pipes bring it. */
    private static boolean fill(TileSoloMachine b, SoloCrafts.Plan p, int n) {
        for (Object o : p.at) if (o != null) for (int k = 0; k < n; k++) {
            ItemStack s = any(o);
            boolean in = false;
            for (int i = 0; i < TileSoloMachine.IN && !in; i++) {
                if (!b.isItemValidForSlot(i, s)) continue;
                if (b.slots[i] == null) b.slots[i] = s;
                else if (TileMachine.same(b.slots[i], s) && b.slots[i].stackSize < s.getMaxStackSize()) b.slots[i].stackSize++;
                else continue;
                in = true;
            }
            if (!in) return false;
        }
        b.changed = true;
        return true;
    }

    @SuppressWarnings("unchecked")
    private void crafts(SoloKind k, int n) {
        boolean rolls = k == SoloKind.ROLLER;
        List<IRecipe> all = rolls ? mods.railcraft.api.crafting.RailcraftCraftingManager.rollingMachine.getRecipeList()
            : CraftingManager.getInstance()
                .getRecipeList();
        List<SoloCrafts.Plan> plans = new ArrayList<>();
        Map<String, Integer> not = new TreeMap<>();
        for (IRecipe r : all) {
            SoloCrafts.Plan p = r.getRecipeOutput() == null ? null : SoloCrafts.plan(r);
            boolean plain = p != null;
            if (plain) for (Object o : p.at) plain &= o == null || !any(o).getItem()
                .hasContainerItem(any(o));
            if (plain) plans.add(p);
            else if (p == null) not.merge(r.getClass()
                .getSimpleName(), 1, Integer::sum);
        }
        SelfTest.log(k.title + ": " + all.size() + " recipes, " + plans.size() + " with no tools or buckets; of a kind it can't do: " + not);
        TileSoloMachine b = at(k);
        int right = 0, tried = 0;
        long slow = 0;
        String bad = "";
        for (int i = 0; i < n && i < plans.size(); i++) {
            SoloCrafts.Plan p = plans.get((int) ((long) i * plans.size() / Math.min(n, plans.size())));
            ItemStack want = p.r.getRecipeOutput();
            fresh(b);
            b.filter[0] = want.copy();
            long t0 = System.nanoTime();
            boolean made = SoloWork.of(k)
                .makes(want);
            slow = Math.max(slow, System.nanoTime() - t0);
            tried++;
            if (!made || !fill(b, p, 2)) {
                bad += want.getUnlocalizedName() + " won't go in; ";
                continue;
            }
            int had = in(b);
            until(b, 2, 400);
            int got = kind(b, want); // some, like GregTech's tools, only get their tags as they are made
            if (b.finished == 2 && got == 2 * want.stackSize && in(b) < had) right++;
            else bad += want.getUnlocalizedName() + " gave " + got + " (" + b.finished + " done, " + in(b) + " of " + had + " left, status " + b.status + ", out " + java.util.Arrays.toString(java.util.Arrays.copyOfRange(b.slots, TileSoloMachine.IN, TileSoloMachine.IN + 4)) + "); ";
        }
        check(right >= tried * 0.97 && right > 0, k.title + ": told what to make, it made " + right + " of " + tried + " things twice from their parts; finding a recipe took up to "
            + slow / 1000 / 1000.0 + " ms (" + cut(bad) + ")");
        fresh(b);
        b.slots[0] = new ItemStack(Items.iron_ingot, 64);
        run(b, 5);
        if (!rolls) check(b.job == null && b.status == TileSoloMachine.PICK && !b.valid(0, new ItemStack(Items.iron_ingot)), k.title + ": told nothing, it takes nothing and says so");
        else {
            fresh(b);
            int did = 0;
            for (SoloCrafts.Plan p : plans) if (did < 10) {
                fresh(b);
                if (!fill(b, p, 1)) continue;
                until(b, 1, 400);
                if (b.finished == 1) did++;
            }
            check(did == 10, k.title + ": told nothing, it rolls whatever it has the parts for");
        }
    }

    /** A tool wears and stays, and empty buckets come out. */
    @SuppressWarnings("unchecked")
    private void tools() {
        TileSoloMachine b = at(SoloKind.WORKTABLE);
        int toolOk = 0, toolTried = 0, bucketOk = 0, bucketTried = 0;
        String bad = "";
        for (IRecipe r : (List<IRecipe>) CraftingManager.getInstance()
            .getRecipeList()) {
            if (toolTried >= 25 && bucketTried >= 15) break;
            SoloCrafts.Plan p = r.getRecipeOutput() == null ? null : SoloCrafts.plan(r);
            if (p == null) continue;
            int tools = 0, buckets = 0;
            for (Object o : p.at) if (o != null) {
                ItemStack s = any(o);
                if (!s.getItem()
                    .hasContainerItem(s)) continue;
                ItemStack c = s.getItem()
                    .getContainerItem(s);
                if (c != null && c.getItem() == s.getItem()) tools++;
                else if (c != null && c.getItem() == Items.bucket) buckets++;
                else tools += 100;
            }
            if (tools + buckets == 0 || tools > 9 || tools > 0 && buckets > 0 || tools > 0 && toolTried >= 25 || buckets > 0 && bucketTried >= 15) continue;
            fresh(b);
            ItemStack want = r.getRecipeOutput();
            b.filter[0] = want.copy();
            if (want.getItem() == Items.bucket || !fill(b, p, 1)) continue;
            until(b, 1, 200);
            int got = out(b, want), kept = 0;
            for (int i = 0; i < TileSoloMachine.IN; i++) if (b.slots[i] != null && b.slots[i].getItem()
                .hasContainerItem(b.slots[i])) kept++;
            if (tools > 0) {
                toolTried++;
                if (got >= want.stackSize && kept == tools) toolOk++;
                else bad += want.getUnlocalizedName() + " kept " + kept + " of " + tools + ", gave " + got + "; ";
            } else {
                bucketTried++;
                if (got >= want.stackSize && out(b, new ItemStack(Items.bucket)) == buckets) bucketOk++;
                else bad += want.getUnlocalizedName() + " gave back " + out(b, new ItemStack(Items.bucket)) + " of " + buckets + " buckets, made " + got + "; ";
            }
        }
        check(toolOk == toolTried && bucketOk == bucketTried && toolTried + bucketTried > 0, "Arcane Worktable: tools stay in it (" + toolOk + " of " + toolTried + ") and buckets come back out (" + bucketOk + " of "
            + bucketTried + ") (" + cut(bad) + ")");
    }

    private void press() {
        TileSoloMachine b = at(SoloKind.MOLDER);
        List<GTRecipe> l = some(RecipeMaps.extruderRecipes, 80);
        int right = 0;
        String bad = "";
        for (GTRecipe r : l) {
            fresh(b);
            tier(b, 12);
            b.filter[0] = r.mOutputs[0].copy();
            int n = 0;
            boolean goes = true;
            for (ItemStack s : r.mInputs) if (s.stackSize > 0) {
                ItemStack in = s.copy();
                in.stackSize *= 2;
                goes &= b.isItemValidForSlot(n, in);
                b.slots[n++] = in;
            }
            b.changed = true;
            until(b, 2, 20_000);
            if (goes && b.finished == 2 && out(b, r.mOutputs[0]) > 0 && in(b) == 0) right++;
            else bad += r.mOutputs[0].getDisplayName() + (goes ? "" : " (won't go in)") + " " + b.finished + " done, " + in(b) + " left, status " + b.status + "; ";
        }
        fresh(b);
        run(b, 3);
        check(right >= l.size() * .95 && b.status == TileSoloMachine.PICK, "Arcane Material Press: " + right + " of " + l.size() + " extruder recipes made with no shape in it; told nothing, it says so (" + cut(bad) + ")");
    }

    // ---- things that grow ------------------------------------------------------------------------------------------------------

    private void vat() {
        TileSoloMachine b = at(SoloKind.VAT);
        SoloGreg.Vat w = (SoloGreg.Vat) SoloWork.of(SoloKind.VAT);
        int right = 0, rays = 0;
        String bad = "";
        for (GTRecipe r : w.all()) {
            fresh(b);
            b.setCleanroom(new Room());
            for (ItemStack s : r.mInputs) if (s != null && circuit(s)) b.circuit = s.getItemDamage();
            tier(b, 12);
            int n = 0;
            boolean goes = true;
            ItemStack dish = SoloGreg.Vat.culture(r);
            if (dish != null) {
                goes = b.isItemValidForSlot(0, dish);
                b.slots[n++] = dish.copy();
            }
            for (ItemStack s : r.mInputs) if (s != null && s.stackSize > 0) {
                goes &= b.isItemValidForSlot(n, s);
                b.slots[n++] = s.copy();
            }
            FluidStack f = r.mFluidInputs[0].copy();
            f.amount = Math.min(b.fluidCap(), f.amount * SoloGreg.Vat.TIMES);
            int times = f.amount / r.mFluidInputs[0].amount;
            goes &= b.pour(f, true) == f.amount;
            if (SoloGreg.Vat.sievert(r) > 0) {
                rays++;
                run(b, 2);
                goes &= b.job == null && b.status == TileSoloMachine.NO_MAGIC;
                b.charge = SoloGreg.Vat.sievert(r);
            }
            b.changed = true;
            until(b, 1, 200_000);
            boolean kept = dish == null || b.slots[0] != null && TileMachine.same(b.slots[0], dish);
            if (goes && kept && b.finished >= 1 && b.fluidOut[0] != null && b.fluidOut[0].amount == r.mFluidOutputs[0].amount * times) right++;
            else bad += r.mFluidOutputs[0].getLocalizedName() + (goes ? "" : " (won't go in)") + " " + (b.fluidOut[0] == null ? 0 : b.fluidOut[0].amount) + " mB, " + b.finished + " done, status " + b.status + ", of " + times + "x " + f.getLocalizedName() + " and " + java.util.Arrays.toString(r.mInputs) + " with " + dish + "; ";
        }
        check(right > 0 && right == w.all()
            .size(), "Arcane Bacterial Vat: " + right + " of " + w.all()
                .size() + " vat recipes, up to 100 times at once, the culture kept; " + rays + " of them wait for magic as their radiation (" + cut(bad) + ")");
    }

    private void algae() {
        TileSoloMachine b = at(SoloKind.ALGAE);
        String s = "", bad = "";
        for (int t = 1; t <= ItemVoltageCore.MAX; t++) for (int with = 0; with < 2; with++) {
            fresh(b);
            tier(b, t);
            int need = SoloGreg.Algae.compostFor(t);
            if (with == 1) b.slots[0] = gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Compost.get(need);
            b.changed = true;
            until(b, 1, 20_000);
            int n = 0;
            for (int i = TileSoloMachine.IN; i < TileSoloMachine.IN + TileSoloMachine.OUT; i++) if (b.slots[i] != null) n += b.slots[i].stackSize;
            if (with == 0) s += (t > 1 ? ", " : "") + ItemVoltageCore.NAME[t] + " " + n;
            else s += "/" + n;
            if (n == 0 || with == 1 && b.slots[0] != null) bad += ItemVoltageCore.NAME[t] + (with == 1 ? " with compost" : "") + " gave " + n + ", status " + b.status + "; ";
        }
        check(bad.isEmpty(), "Arcane Algae Reactor: grows on power alone, and more on compost (first harvest " + s + ") (" + cut(bad) + ")");
    }

    private void bees() {
        TileSoloMachine b = at(SoloKind.APIARY);
        forestry.api.apiculture.IBeeRoot root = forestry.api.apiculture.BeeManager.beeRoot;
        int right = 0, tried = 0;
        String bad = "", made = "";
        for (int i = 0; i < 6; i++) {
            forestry.api.apiculture.IBee bee = root.getIndividualTemplates()
                .get(i * 5 % root.getIndividualTemplates()
                    .size());
            ItemStack princess = root.getMemberStack(bee, EnumBeeType.PRINCESS.ordinal()), drone = root.getMemberStack(bee, EnumBeeType.DRONE.ordinal());
            fresh(b);
            tier(b, 3);
            tried++;
            boolean goes = b.isItemValidForSlot(0, princess) && b.isItemValidForSlot(1, drone) && !b.isItemValidForSlot(2, new ItemStack(Items.egg));
            b.slots[0] = princess;
            b.slots[1] = drone;
            b.changed = true;
            int queens = 0, goods = 0;
            for (int n = 0; n < 200_000 && b.finished < 14; n++) {
                run(b, 1);
                for (int k = TileSoloMachine.IN; k < TileSoloMachine.IN + TileSoloMachine.OUT; k++) if (b.slots[k] != null) {
                    if (SoloBees.type(b.slots[k]) == EnumBeeType.NONE) goods += b.slots[k].stackSize;
                    b.slots[k] = null;
                }
            }
            int bees = 0;
            for (int k = 0; k < TileSoloMachine.IN; k++) if (SoloBees.type(b.slots[k]) != EnumBeeType.NONE) bees++;
            queens = (int) b.finished;
            made += goods + " ";
            if (goes && queens >= 14 && goods > 0) right++;
            else bad += princess.getDisplayName() + (goes ? "" : " (won't go in)") + ": " + queens + " done, " + goods + " goods, " + bees + " bees in it, status " + b.status + "; ";
        }
        fresh(b);
        b.mode = 1;
        forestry.api.apiculture.IBee bee = root.getIndividualTemplates()
            .get(0);
        b.slots[0] = root.getMemberStack(bee, EnumBeeType.PRINCESS.ordinal());
        b.slots[1] = root.getMemberStack(bee, EnumBeeType.DRONE.ordinal());
        b.changed = true;
        for (int n = 0; n < 200_000 && (n < 200 || b.job != null); n++) run(b, 1);
        int out = 0;
        for (int k = TileSoloMachine.IN; k < TileSoloMachine.IN + TileSoloMachine.OUT; k++) if (SoloBees.type(b.slots[k]) == EnumBeeType.PRINCESS) out++;
        check(right == tried, "Arcane Apiary: " + right + " of " + tried + " kinds of bee mate, live and breed on by themselves (goods: " + made + ") (" + cut(bad) + ")");
        check(out == 1 && b.job == null, "Arcane Apiary: told to give all its bees, it lives one life and the princess comes out (" + out + ", status " + b.status + ")");
    }

    // ---- helpers ------------------------------------------------------------------------------------------------------------------

    private void regulator() {
        bend = bending();
        double[] did = new double[4];
        long[] eu = new long[4];
        for (int c = 0; c < 4; c++) {
            clear();
            TileSoloMachine b = at(SoloKind.BENDER);
            TileSoloMachine r = c == 0 ? null : machine(SoloKind.REGULATOR, bx + 11, bz + 10);
            if (c == 3) r.redstone = 1;
            if (c == 2) r.overclock = 3;
            for (int i = 0; i < 4000; i++) {
                load(b, bend, 1);
                for (int s = 0; s < bend.mInputs.length; s++) if (b.slots[s] != null) b.slots[s].stackSize = 64;
                for (int s = TileSoloMachine.IN; s < TileSoloMachine.IN + TileSoloMachine.OUT; s++) b.slots[s] = null;
                b.eu = b.euCap();
                if (r != null) {
                    r.eu = r.euCap();
                    if (c == 2) r.charge = 10_000;
                    double had = r.eu;
                    r.updateEntity();
                    eu[c] += (long) (had - r.eu);
                }
                b.updateEntity();
            }
            did[c] = b.finished;
        }
        check(did[1] > did[0] * 1.15 && did[1] < did[0] * 1.25 && did[2] > did[0] * 1.4 && did[2] < did[0] * 1.6 && did[3] == did[0] && eu[1] > 0,
            "Arcane Temperature Regulator: a machine beside it did " + (int) did[1] + " recipes against " + (int) did[0] + ", " + (int) did[2] + " on magic, " + (int) did[3] + " switched off, for " + eu[1] / 4000 + " EU a tick");
    }

    private void charger() {
        TileSoloMachine b = at(SoloKind.CHARGER);
        String s = "", bad = "";
        for (ItemList i : new ItemList[] { ItemList.Battery_RE_LV_Lithium, ItemList.Battery_RE_MV_Lithium, ItemList.Battery_RE_LV_Cadmium }) {
            fresh(b);
            ItemStack q = i.get(1);
            boolean goes = b.isItemValidForSlot(0, q);
            q.stackSize = 2;
            b.slots[0] = q;
            double eu = 0;
            int n = 0;
            for (; n < 60_000 && b.finished < 2; n++) {
                b.eu = b.euCap();
                b.updateEntity();
                eu += b.euCap() - b.eu;
            }
            ItemStack o = b.slots[TileSoloMachine.IN];
            double has = o == null ? 0 : ic2.api.item.ElectricItem.manager.getCharge(o), max = o == null ? 1 : ((ic2.api.item.IElectricItem) o.getItem()).getMaxCharge(o);
            s += (int) has + " EU in " + n + " ticks, ";
            if (!goes || b.finished != 2 || has < max || Math.abs(eu - 2 * max) > max * .02) bad += i + (goes ? "" : " (won't go in)") + ": " + (int) has + " of " + (int) max + ", used " + (int) eu + ", status " + b.status + "; ";
        }
        fresh(b);
        ItemStack wand = new ItemStack(thaumcraft.common.config.ConfigItems.itemWandCasting);
        thaumcraft.common.items.wands.ItemWandCasting w = (thaumcraft.common.items.wands.ItemWandCasting) wand.getItem();
        boolean goes = b.isItemValidForSlot(0, wand);
        b.slots[0] = wand;
        b.charge = 15_000;
        run(b, 4000);
        ItemStack o = b.slots[TileSoloMachine.IN];
        int vis = o == null ? -1 : w.getAllVis(o)
            .visSize();
        check(bad.isEmpty() && goes && o != null && vis == 6 * w.getMaxVis(o) && b.charge < 15_000, "Arcane Charger: batteries filled one by one with no loss (" + s + ") and a wand with " + vis + " vis for "
            + (int) (15_000 - b.charge) + " charge (" + bad + ")");
        check(!b.isItemValidForSlot(0, new ItemStack(Items.iron_ingot)), "Arcane Charger: takes only what holds power");
    }

    private void powerFlow() {
        TileSoloMachine b = at(SoloKind.STEAM_TURBINE);
        TileSoloMachine sink = machine(SoloKind.ACCUMULATOR, b.xCoord, b.zCoord - 1);
        b.check();
        sink.check();
        b.eu = sink.eu = 0;
        b.overclock = 3;
        b.charge = 2;
        boolean ok = b.pour(new FluidStack(FluidRegistry.WATER, 1000), true) == 0;
        ok &= b.pour(new FluidStack(TileArcaneBoiler.steam(), 320), true) == 320;
        b.work();
        ok &= b.level == 3 && b.charge == 0 && b.eu + sink.eu == 512 && sink.eu > 0 && sink.eu % 32 == 0 && b.fluidIn[0] != null && b.fluidIn[0].amount == 64;
        ok &= b.pour(new FluidStack(TileArcaneBoiler.steam(), 100), true) == 100;
        b.work();
        ok &= b.level == 0 && b.eu + sink.eu == 594 && sink.eu % 32 == 0 && b.fluidIn[0] == null && b.fluidOut[0].amount == 2;
        ok &= !b.inputEnergyFrom(net.minecraftforge.common.util.ForgeDirection.SOUTH);
        ok &= b.outputsEnergyTo(net.minecraftforge.common.util.ForgeDirection.NORTH);
        check(ok, "256 steam gives 512 EU in a tick at x4, 164 then 82 at x1, and two distilled water; its front sends whole packets only, and only the boosted tick is paid (level " + b.level + ", charge " + b.charge + ", " + b.eu + " + " + sink.eu + " EU, " + b.fluidIn[0] + ", " + (b.fluidOut[0] == null ? 0 : b.fluidOut[0].amount) + " mB)");
        double held = b.eu;
        b.fluidOut[0].amount = b.fluidCap();
        b.fluidIn[0] = new FluidStack(TileArcaneBoiler.steam(), 100);
        sink.eu = sink.euCap();
        b.work();
        check(b.fluidIn[0].amount == 100 && b.eu == held, "no steam consumed while the water outlet is blocked");
        b.ledger().steam = 159;
        b.ledger().milli = 987;
        NBTTagCompound save = new NBTTagCompound();
        b.writeToNBT(save);
        TileSoloMachine again = new TileSoloMachine();
        again.readFromNBT(save);
        check(again.eu == held && again.ledger().steam == 159 && again.ledger().milli == 987, "condensate and fuel fractions survive NBT");
        world.setBlockToAir(sink.xCoord, sink.yCoord, sink.zCoord);
        TileSoloMachine link = at(SoloKind.TRANSFORMER);
        link.check();
        link.eu = 0;
        net.minecraftforge.common.util.ForgeDirection rear = net.minecraftforge.common.util.ForgeDirection.SOUTH;
        check(link.injectEnergyUnits(rear, 33, 1) == 0 && link.injectEnergyUnits(rear, 32, 9) == 4
            && link.injectEnergyUnits(rear, 32, 1) == 0 && link.eu == 128, "one input budget per tick and no overvoltage");
        for (SoloKind k : new SoloKind[] { SoloKind.COMBUSTION, SoloKind.GAS_TURBINE, SoloKind.SEMIFLUID }) {
            TileSoloMachine generator = at(k);
            check(!generator.pours(FluidRegistry.WATER) && !generator.pours(TileArcaneBoiler.steam())
                && ((PowerWork) SoloWork.of(k)).fuelCount() > 0, k.title + " binds a live fuel list and rejects water and steam");
        }
        check(PowerRules.signal(1, 0) == 1 && PowerRules.signal(15001, 0) == 15 && PowerRules.signal(15001, 1) == 2,
            "pollution comparator scaling and saturation");
    }

    private void siphon() {
        TileSoloMachine b = at(SoloKind.SIPHON);
        int x = b.xCoord, h = b.yCoord - 1, z = b.zCoord;
        world.setBlock(x, h, z, net.minecraft.init.Blocks.water, 0, 2);
        b.fluidOut[0] = new FluidStack(FluidRegistry.WATER, b.fluidCap() - 1);
        check(SteamRecipes.start(b) == null && b.why == TileRecipeMachine.FULL && world.getBlock(x, h, z) == net.minecraft.init.Blocks.water,
            "Siphon waits for a whole bucket");
        fresh(b);
        run(b, 1);
        check(b.job != null && world.getBlock(x, h, z) == net.minecraft.init.Blocks.water, "Siphon waits for a paid stroke");
        world.setBlock(x, h, z, net.minecraft.init.Blocks.stone, 0, 2);
        run(b, 100);
        check(b.finished == 0 && b.fluidOut[0] == null && world.getBlock(x, h, z) == net.minecraft.init.Blocks.stone,
            "Replacement is neither harvested nor duplicated");
        world.setBlock(x, h, z, net.minecraft.init.Blocks.water, 0, 2);
        fresh(b);
        until(b, 1, 100);
        check(b.finished == 1 && b.fluidOut[0] != null && b.fluidOut[0].amount == 1000
            && b.fluidOut[0].getFluid() == FluidRegistry.WATER && world.isAirBlock(x, h, z), "Siphon lifts one real bucket");
    }

    private void rockBed() {
        TileSoloMachine b = at(SoloKind.ROCK_BREAKER);
        int x = b.xCoord, h = b.yCoord, z = b.zCoord;
        world.setBlock(x - 1, h, z, net.minecraft.init.Blocks.water, 0, 2);
        world.setBlock(x + 1, h, z, net.minecraft.init.Blocks.lava, 0, 2);
        until(b, 2, 60);
        check(b.finished == 2 && out(b, new ItemStack(net.minecraft.init.Blocks.cobblestone)) == 2, "Side water and lava give cobble");
        fresh(b);
        b.circuit = 1;
        check(SteamRecipes.start(b) == null, "A missing reagent does not silently make cobblestone");
        b.slots[0] = GTOreDictUnificator.get(OrePrefixes.dust, Materials.Redstone, 2);
        until(b, 2, 180);
        check(b.finished == 2 && b.slots[0] == null && out(b, new ItemStack(net.minecraft.init.Blocks.obsidian)) == 2, "One redstone per obsidian");
    }

    private void taggedDrain(TileSoloMachine b) {
        fresh(b);
        FluidStack f = new FluidStack(FluidRegistry.WATER, 250);
        f.tag = new NBTTagCompound();
        f.tag.setString("ValierTest", "retained");
        b.fluidOut[0] = f.copy();
        NBTTagCompound t = new NBTTagCompound();
        b.writeToNBT(t);
        TileSoloMachine restored = new TileSoloMachine();
        restored.readFromNBT(t);
        FluidStack requested = f.copy();
        requested.amount = 100;
        FluidStack sample = restored.drain(requested, 100, false);
        boolean ok = sample != null && sample.amount == 100 && sample.isFluidEqual(f)
            && restored.fluidOut[0] != null && restored.fluidOut[0].amount == 250;
        FluidStack taken = restored.drain(requested, 100, true);
        check(ok && taken != null && taken.amount == 100 && taken.isFluidEqual(f)
            && restored.fluidOut[0] != null && restored.fluidOut[0].amount == 150 && restored.fluidOut[0].isFluidEqual(f),
            "Canner output saves tags across reload and a simulated then real partial drain");
    }

    private void fluidCanner() {
        TileSoloMachine b = at(SoloKind.CANNER);
        taggedDrain(b);
        fresh(b);
        ItemStack cell = ItemList.Cell_Empty.get(1);
        check(b.pour(new FluidStack(FluidRegistry.WATER, 1000), true) == 1000 && b.valid(0, cell), "Canner accepts a water feed and empty cell");
        b.slots[0] = cell.copy();
        until(b, 1, 600);
        ItemStack filled = b.slots[TileRecipeMachine.IN];
        FluidStack contents = filled == null ? null : gregtech.api.util.GTUtility.getFluidForFilledItem(filled, true);
        boolean ok = b.finished == 1 && contents != null && contents.amount == 1000 && contents.getFluid() == FluidRegistry.WATER && b.fluidIn[0] == null;
        check(ok, "Canner trades 1000 mB and one empty cell for one water cell");
        if (!ok) return;
        fresh(b);
        b.slots[0] = filled.copy();
        b.fluidOut[0] = new FluidStack(FluidRegistry.WATER, b.fluidCap() - 1);
        check(SteamRecipes.start(b) == null && b.why == TileRecipeMachine.FULL && b.slots[0] != null, "Canner cannot drain into a full outlet");
        b.fluidOut[0] = null;
        until(b, 1, 600);
        check(b.finished == 1 && out(b, cell) == 1 && b.fluidOut[0] != null && b.fluidOut[0].isFluidEqual(contents)
            && b.fluidOut[0].amount == 1000 && b.slots[0] == null, "Canner returns the cell and every mB");
    }

    private void oreMaps() {
        check(SoloRecipes.map(SoloKind.ORE_WASHER, 0) == RecipeMaps.oreWasherRecipes
            && SoloRecipes.map(SoloKind.ORE_WASHER, 1) == RecipeMaps.simpleWasherRecipes
            && SoloRecipes.map(SoloKind.SIFTER, 0) == RecipeMaps.sifterRecipes
            && SoloRecipes.map(SoloKind.CANNER, 0) == RecipeMaps.cannerRecipes,
            "Compact ore processing and both canning paths use GT's recipe backends");
    }

    private void skywell() {
        TileSoloMachine b = at(SoloKind.SKYWELL);
        for (int i = 0; i < 5; i++) {
            fresh(b);
            boolean air = i == 2 || i == 4, cold = i >= 3;
            b.mode = i;
            FluidStack in = air ? Materials.Air.getGas(10000) : new FluidStack(FluidRegistry.WATER, i == 0 ? 100 : 1000);
            boolean ok = b.pour(in, true) == in.amount;
            if (cold) {
                ok &= SteamRecipes.start(b) == null && b.why == TileSoloMachine.BETTER_CORE && b.fluidIn[0] != null;
                tier(b, 3);
            }
            if (i > 0) {
                b.fluidOut[0] = new FluidStack(FluidRegistry.LAVA, 1);
                ok &= SteamRecipes.start(b) == null && b.why == TileRecipeMachine.FULL && b.fluidIn[0] != null;
                b.fluidOut[0] = null;
            }
            until(b, 1, 4000);
            FluidStack first = i == 0 ? gregtech.api.util.GTModHandler.getDistilledWater(100)
                : cold ? Materials.LiquidOxygen.getFluid(1000) : Materials.Oxygen.getGas(1000);
            FluidStack second = i == 0 ? null : air ? Materials.Nitrogen.getGas(3900) : Materials.Hydrogen.getGas(2000);
            check(ok && b.finished == 1 && b.fluidIn[0] == null && contains(b, first) && (second == null || contains(b, second)),
                "Skywell mode " + i + " pays for one batch and keeps every output");
        }
    }

    private static boolean contains(TileSoloMachine b, FluidStack expected) {
        for (FluidStack f : b.fluidOut) if (f != null && f.isFluidEqual(expected) && f.amount == expected.amount) return true;
        return false;
    }

    private void station() {
        TileSoloMachine b = at(SoloKind.STATION);
        IGregTechTileEntity g = place(ItemList.Machine_Multi_BlastFurnace.get(1), bx + 14, bz + 12);
        MTEMultiBlockBase m = g == null ? null : (MTEMultiBlockBase) g.getMetaTileEntity();
        if (m == null) {
            check(false, "a blast furnace to maintain");
            return;
        }
        boolean off = MTEMultiBlockBase.disableMaintenance;
        MTEMultiBlockBase.disableMaintenance = false;
        boolean needs = m.shouldCheckMaintenance();
        m.mWrench = m.mCrowbar = m.mHardHammer = m.mSoftMallet = m.mScrewdriver = m.mSolderingTool = false;
        int was = m.getRepairStatus();
        ItemStack pick = new ItemStack(Items.iron_pickaxe, 1, 100);
        boolean goes = b.isItemValidForSlot(0, pick) && !b.isItemValidForSlot(0, new ItemStack(Items.iron_ingot));
        b.slots[0] = pick;
        double eu = 0;
        for (int i = 0; i < 3000; i++) {
            b.eu = b.euCap();
            b.updateEntity();
            eu += b.euCap() - b.eu;
        }
        MTEMultiBlockBase.disableMaintenance = off;
        ItemStack o = b.slots[TileSoloMachine.IN];
        check(goes && o != null && o.getItemDamage() == 0 && (!needs || was < m.getIdealStatus() && m.getRepairStatus() == m.getIdealStatus()), "Arcane Maintenance Station: a blast furnace " + (needs ? "went from " + was + " to "
            + m.getRepairStatus() + " of " + m.getIdealStatus() : "needs no maintenance here") + ", and a worn pickaxe came out whole, for " + (int) eu + " EU");
        // GregTech's tools, but no rotors; and what someone beside it carries
        fresh(b);
        ItemStack wrench = gregtech.common.items.MetaGeneratedTool01.INSTANCE.getToolWithStats(gregtech.common.items.IDMetaTool01.WRENCH.ID, 1, Materials.Steel, Materials.Steel, null),
            rotor = gregtech.common.items.MetaGeneratedTool01.INSTANCE.getToolWithStats(gregtech.common.items.IDMetaTool01.TURBINE_SMALL.ID, 1, Materials.Steel, Materials.Steel, null);
        gregtech.api.items.MetaGeneratedTool.setToolDamage(wrench, 5_000);
        gregtech.api.items.MetaGeneratedTool.setToolDamage(rotor, 5_000);
        goes = b.isItemValidForSlot(0, wrench) && !b.isItemValidForSlot(0, rotor);
        ItemStack sword = new ItemStack(Items.iron_sword, 1, 30), boots = new ItemStack(Items.iron_boots, 1, 40);
        ItemStack[] belt = player.inventory.mainInventory.clone(), armour = player.inventory.armorInventory.clone();
        double px = player.posX, py = player.posY, pz = player.posZ;
        boolean there = world.playerEntities.contains(player);
        try {
            player.inventory.mainInventory[3] = wrench;
            player.inventory.mainInventory[4] = sword;
            player.inventory.mainInventory[5] = rotor;
            player.inventory.armorInventory[0] = boots;
            if (!there) world.playerEntities.add(player);
            player.posX = b.xCoord + 30;
            player.posY = b.yCoord;
            player.posZ = b.zCoord;
            power(b, 200);
            boolean far = sword.getItemDamage() == 30;
            player.posX = b.xCoord + 3;
            power(b, 1200);
            check(goes && far && sword.getItemDamage() == 0 && boots.getItemDamage() == 0 && gregtech.api.items.MetaGeneratedTool.getToolDamage(wrench) == 0
                && gregtech.api.items.MetaGeneratedTool.getToolDamage(rotor) == 5_000, "Arcane Maintenance Station: repairs the wrench, sword and boots of a player near it, not of one 30 blocks away, and no turbine rotors (sword "
                    + sword.getItemDamage() + ", boots " + boots.getItemDamage() + ", wrench " + gregtech.api.items.MetaGeneratedTool.getToolDamage(wrench) + ")");
        } finally {
            if (!there) world.playerEntities.remove(player);
            System.arraycopy(belt, 0, player.inventory.mainInventory, 0, belt.length);
            System.arraycopy(armour, 0, player.inventory.armorInventory, 0, armour.length);
            player.posX = px;
            player.posY = py;
            player.posZ = pz;
        }
    }

    private static void power(TileSoloMachine b, int n) {
        for (int i = 0; i < n; i++) {
            b.eu = b.euCap();
            b.updateEntity();
        }
    }

    // ---- essentia --------------------------------------------------------------------------------------------------------------------

    private void transposer() {
        TileSoloMachine b = at(SoloKind.TRANSPOSER);
        ItemStack iron = new ItemStack(Items.blaze_powder, 64);
        AspectList l = SoloThaum.Transposer.of(iron);
        int want = 0, kinds = 0;
        for (Aspect a : l.getAspects()) if (a != null) {
            want += 64 * l.getAmount(a);
            kinds++;
        }
        boolean goes = b.isItemValidForSlot(0, iron);
        Aspect first = l.getAspects()[0];
        // The first aspect to a barrel by tag, the rest to jars beside it
        String err = ChannelRig.essentia(world, bx + 20, y, bz + 4, OWNER, CH + "ess", first.getTag(), 1);
        b.setTag(TileSoloMachine.TAG_FLUID_OUT, CH + "ess");
        b.overclock = 0;
        TileJarFillable[] jars = new TileJarFillable[2];
        for (int i = 0; i < 2; i++) {
            world.setBlock(bx + 9 + 2 * i, y, bz + 10, ConfigBlocks.blockJar, 0, 3);
            jars[i] = (TileJarFillable) world.getTileEntity(bx + 9 + 2 * i, y, bz + 10);
        }
        b.slots[0] = iron.copy();
        b.changed = true;
        run(b, 6);
        NBTTagCompound t = new NBTTagCompound(), u = new NBTTagCompound(); // saved while it works
        b.writeToNBT(t);
        TileSoloMachine c = new TileSoloMachine();
        c.readFromNBT(t);
        c.writeToNBT(u);
        until(b, 64, 20_000);
        run(b, 10);
        long barrel = ChannelRig.tank(com.valier.tweaks.storage.BlockTankBarrel.ESSENTIA, scope, CH + "ess") - 1;
        int all = (int) barrel + b.essentiaHeld() + jars[0].amount + jars[1].amount;
        check(err == null && goes && t.equals(u) && b.finished == 64 && all == want && barrel == 64 * l.getAmount(first), "Arcane Essentia Transposer: 64 blaze powder gave " + all + " of " + want + " essentia (" + kinds
            + " aspects): " + barrel + " to a barrel by tag, " + (jars[0].amount + jars[1].amount) + " to jars beside it, " + b.essentiaHeld() + " still in it; saved and loaded mid-job the same");
        // A tube may take what is left, and nothing goes back in as fuel
        b.essentia.put("ignis", 5);
        check(b.canOutputTo(net.minecraftforge.common.util.ForgeDirection.UP) && b.takeEssentia(Aspect.getAspect("ignis"), 3, net.minecraftforge.common.util.ForgeDirection.UP) == 3 && b.essentia.get("ignis") == 2
            && b.getSuctionAmount(net.minecraftforge.common.util.ForgeDirection.UP) == 0 && b.charge == 0, "Arcane Essentia Transposer: tubes take essentia out, and it burns none of it");
    }

    /** An infusion may want many barrels, and their names go in one tag. */
    private static final String SHORT = "sst";

    private void infuser() {
        TileSoloMachine b = at(SoloKind.INFUSER);
        String who = "SoloTester";
        SoloThaum.Infuser.tester = who;
        Map<String, ArrayList<String>> done = Thaumcraft.proxy.getCompletedResearch();
        ArrayList<String> had = done.get(who);
        done.put(who, new ArrayList<>());
        int right = 0, tried = 0, all = 0, asked = 0, unsure = 0, many = 0;
        String bad = "";
        try {
            List<InfusionRecipe> l = new ArrayList<>();
            for (Object o : ThaumcraftApi.getCraftingRecipes()) if (o instanceof InfusionRecipe) {
                all++;
                if (SoloWork.of(SoloKind.INFUSER) != null && ((InfusionRecipe) o).getRecipeOutput() instanceof ItemStack && SoloWork.of(SoloKind.INFUSER)
                    .makes((ItemStack) ((InfusionRecipe) o).getRecipeOutput())) l.add((InfusionRecipe) o);
            }
            l.removeIf(r -> thaumcraft.api.research.ResearchCategories.getResearch(r.getResearch()) == null); // no one can do those
            for (int i = 0; i < 80 && i < l.size(); i++) {
                InfusionRecipe r = l.get((int) ((long) i * l.size() / Math.min(80, l.size())));
                ItemStack want = (ItemStack) r.getRecipeOutput();
                fresh(b);
                tier(b, 6);
                b.filter[0] = want.copy();
                List<ItemStack> parts = new ArrayList<>();
                boolean real = r.getRecipeInput()
                    .getItem() != null;
                if (real) add(parts, any(r.getRecipeInput()));
                for (ItemStack c : r.getComponents()) if (c == null || c.getItem() == null) real = false;
                else add(parts, any(c));
                if (!real) {
                    unsure++;
                    continue;
                }
                tried++;
                boolean goes = true;
                ChannelRig.clear(SHORT);
                String far = "", odd = "";
                for (ItemStack q : parts) odd += SoloWork.of(SoloKind.INFUSER)
                    .takes(b.filter, 0, q) ? "y" : "n" + q.getTagCompound();
                if (parts.size() > TileSoloMachine.IN) many++;
                for (int n = 0; n < parts.size(); n++) { // the first in its slots, what is over nine in barrels
                    if (n < TileSoloMachine.IN) {
                        goes &= b.isItemValidForSlot(n, parts.get(n));
                        b.slots[n] = parts.get(n);
                        continue;
                    }
                    ChannelRig.items(world, bx + 20 + n % 10, y, bz + 8 + n / 10, OWNER, SHORT + "p" + n, parts.get(n), parts.get(n).stackSize);
                    far += (far.isEmpty() ? "" : ",") + SHORT + "p" + n;
                }
                b.setTag(TileSoloMachine.TAG_IN, far);
                done.get(who)
                    .clear();
                run(b, 1);
                boolean refused = r.getResearch() == null || r.getResearch()
                    .isEmpty() || b.job == null && b.why == TileSoloMachine.NO_RESEARCH;
                if (refused) asked++;
                if (r.getResearch() != null) done.get(who)
                    .add(r.getResearch());
                b.changed = true;
                run(b, 1);
                boolean dry = SoloThaum.Infuser.essentia(r) == 0 || b.job == null && b.why == TileSoloMachine.NO_ESSENTIA;
                String names = "";
                int x = 0;
                for (Aspect a : r.getAspects()
                    .getAspects()) if (a != null) {
                        ChannelRig.essentia(world, bx + 20 + x % 10, y, bz + 4 + x / 10, OWNER, SHORT + a.getTag(), a.getTag(), r.getAspects()
                            .getAmount(a));
                        names += (names.isEmpty() ? "" : ",") + SHORT + a.getTag();
                        x++;
                    }
                if (names.length() > TileMachine.MAX_TAGS_TEXT) { // the tag's text has its limit: jars' worth by hand
                    unsure++;
                    tried--;
                    continue;
                }
                b.setTag(TileSoloMachine.TAG_FLUID_IN, names);
                b.changed = true;
                until(b, 1, 100_000);
                long left = 0;
                for (String n : TileMachine.names(names)) left += ChannelRig.tank(com.valier.tweaks.storage.BlockTankBarrel.ESSENTIA, scope, n);
                if (goes && refused && dry && b.finished == 1 && out(b, want) == want.stackSize && in(b) == 0 && left == 0) right++;
                else bad += want.getDisplayName() + (goes ? "" : " (won't go in)") + (refused ? "" : " (no research asked)") + (dry ? "" : " (no essentia asked)") + ": " + b.finished + " done, " + in(b) + " parts and " + left
                    + " essentia left, status " + b.status + ", from " + parts + ", takes " + odd + " " + r.getClass().getName() + "; ";
            }
            check(right > 0 && right == tried, "Arcane Infuser: " + right + " of " + tried + " infusions, by tag, with exactly their parts and essentia, once researched (" + all + " in all, " + l.size()
                + " it can be told; " + many + " with more than nine kinds of part, those from barrels; " + unsure + " not tried) (" + cut(bad) + ")");
            ItemStack[] none = new ItemStack[] { null };
            check(!SoloWork.of(SoloKind.INFUSER)
                .takes(none, 0, new ItemStack(Items.iron_ingot)), "Arcane Infuser: told nothing, it takes nothing");
        } finally {
            SoloThaum.Infuser.tester = null;
            ChannelRig.clear(SHORT);
            if (had == null) done.remove(who);
            else done.put(who, had);
        }
    }

    // ---- scanning and copying -----------------------------------------------------------------------------------------------------------

    private void scanner() {
        TileSoloMachine b = at(SoloKind.ANALYZER);
        tier(b, 5);
        ItemStack dust = GTOreDictUnificator.get(OrePrefixes.dust, Materials.Iron, 1);
        boolean goes = b.isItemValidForSlot(0, dust) && b.isItemValidForSlot(1, ItemList.Tool_DataOrb.get(1));
        b.slots[0] = dust;
        b.slots[1] = ItemList.Tool_DataOrb.get(1);
        b.changed = true;
        until(b, 1, 600_000);
        ItemStack orb = b.slots[TileSoloMachine.IN];
        boolean scanned = orb != null && SoloWork.of(SoloKind.REPLICATOR)
            .takes(null, 0, orb);
        check(goes && scanned && in(b) == 0, "Arcane Analyzer: an element scanned to a data orb (" + (orb == null ? "nothing, status " + b.status : orb.getDisplayName()) + ")");
        if (!scanned) return;
        // The orb copied to empty ones, itself kept
        fresh(b);
        tier(b, 5);
        b.slots[0] = ItemList.Tool_DataOrb.get(2);
        b.slots[1] = orb.copy();
        b.changed = true;
        until(b, 2, 200_000);
        check(out(b, orb) == 2 && b.slots[1] != null && TileMachine.same(b.slots[1], orb) && b.slots[0] == null, "Arcane Analyzer: a data orb copied twice, itself kept (" + out(b, orb) + " copies)");
        // A bee, with honey
        forestry.api.apiculture.IBeeRoot root = forestry.api.apiculture.BeeManager.beeRoot;
        fresh(b);
        ItemStack drone = root.getMemberStack(root.getIndividualTemplates()
            .get(0)
            .copy(), EnumBeeType.DRONE.ordinal());
        goes = b.isItemValidForSlot(0, drone) && b.pour(new FluidStack(FluidRegistry.getFluid("for.honey"), 1000), true) == 1000;
        b.slots[0] = drone;
        b.changed = true;
        until(b, 1, 20_000);
        ItemStack o = b.slots[TileSoloMachine.IN];
        check(goes && o != null && root.getMember(o)
            .isAnalyzed(), "Arcane Analyzer: a bee analysed with honey");
        clear();
        TileSoloMachine r = at(SoloKind.REPLICATOR);
        tier(r, 5);
        goes = r.isItemValidForSlot(0, orb) && !r.isItemValidForSlot(0, ItemList.Tool_DataOrb.get(1)) && r.pour(Materials.UUMatter.getFluid(16_000), true) == 16_000;
        r.slots[0] = orb.copy();
        r.changed = true;
        until(r, 3, 400_000);
        o = r.slots[TileSoloMachine.IN];
        check(goes && o != null && r.finished >= 3 && r.slots[0] != null && r.fluidIn[0] != null && r.fluidIn[0].amount < 16_000, "Arcane Replicator: " + (o == null ? "nothing, status " + r.status : o.stackSize + " " + o.getDisplayName())
            + " out of UU-Matter, the orb kept (" + (r.fluidIn[0] == null ? 16_000 : 16_000 - r.fluidIn[0].amount) + " mB used)");
    }
}
