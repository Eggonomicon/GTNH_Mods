package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import bartworks.API.recipe.BartWorksRecipeMaps;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTScannerResult;
import gregtech.api.util.recipe.Sievert;
import gregtech.common.items.behaviors.BehaviourDataOrb;
import gregtech.common.tileentities.machines.basic.MTEScanner;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;

/** 2.21.0: those that run GregTech's recipes by rules of their own. */
final class SoloGreg {

    private SoloGreg() {}

    private static final ItemStack[] NO_ITEMS = {};
    private static final FluidStack[] NO_FLUIDS = {};

    /** Extruding by what comes out, so no shape is needed: it forms the shape itself. */
    static final class Molder extends SoloWork {

        private Map<Long, List<GTRecipe>> by;

        private List<GTRecipe> of(ItemStack s) {
            if (by == null) {
                by = new HashMap<>();
                for (GTRecipe r : RecipeMaps.extruderRecipes.getAllRecipes()) {
                    ItemStack out = r.mOutputs.length == 0 ? null : r.mOutputs[0];
                    if (!r.mEnabled || r.mFakeRecipe || out == null || out.getItem() == null) continue;
                    by.computeIfAbsent(key(out), k -> new ArrayList<>())
                        .add(r);
                }
            }
            return by.getOrDefault(key(s), java.util.Collections.emptyList());
        }

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            for (ItemStack w : make) if (w != null) for (GTRecipe r : of(w)) {
                ItemStack one = s.copy();
                one.stackSize = 64;
                if (r.maxParallelCalculatedByInputs(1, NO_FLUIDS, with(r, one)) >= 1) return true;
            }
            return false;
        }

        /** Those items and the shape the recipe asks for. */
        private static ItemStack[] with(GTRecipe r, ItemStack... in) {
            List<ItemStack> l = new ArrayList<>(java.util.Arrays.asList(in));
            for (ItemStack s : r.mInputs) if (s != null && s.stackSize == 0) {
                ItemStack shape = s.copy();
                shape.stackSize = 1;
                l.add(shape);
            }
            return l.toArray(new ItemStack[0]);
        }

        @Override
        boolean makes(ItemStack s) {
            return !of(s).isEmpty();
        }

        @Override
        TileRecipeMachine.Job start(TileSoloMachine m) {
            if (!told(m.filter)) {
                m.why = TileSoloMachine.PICK;
                return null;
            }
            ItemStack[] in = SteamRecipes.items(m);
            if (in.length == 0) return null;
            for (ItemStack w : m.filter) if (w != null) for (GTRecipe r : of(w)) {
                ItemStack[] all = with(r, in);
                if (r.maxParallelCalculatedByInputs(1, NO_FLUIDS, all) < 1) continue;
                if (r.mEUt > m.volts()) {
                    m.why = TileSoloMachine.BETTER_CORE;
                    continue;
                }
                TileRecipeMachine.Job j = SteamRecipes.run(m, r, 1, all, NO_FLUIDS);
                if (j != null) {
                    m.why = 0;
                    return j;
                }
            }
            return null;
        }

        @Override
        String[] pages() {
            return new String[] { RecipeMaps.extruderRecipes.unlocalizedName };
        }
    }

    /**
     * BartWorks' bacterial vat in a block. The culture dish stays in it. The big one makes up to 1,001 times a recipe while
     * its tank is kept half full; this one always makes {@link #TIMES} times. Its core stands for the glass, and magical charge
     * for the radio hatch.
     */
    static final class Vat extends SoloWork {

        static final int TIMES = 100;
        private List<GTRecipe> all;

        List<GTRecipe> all() {
            if (all == null || all.isEmpty()) {
                all = new ArrayList<>();
                for (GTRecipe r : BartWorksRecipeMaps.bacterialVatRecipes.getAllRecipes())
                    if (r.mEnabled && !r.mFakeRecipe && r.mFluidInputs.length > 0 && r.mFluidOutputs.length > 0) all.add(r);
            }
            return all;
        }

        static ItemStack culture(GTRecipe r) {
            return r.mSpecialItems instanceof ItemStack ? (ItemStack) r.mSpecialItems : null;
        }

        static int sievert(GTRecipe r) {
            Sievert s = r.getMetadataOrDefault(GTRecipeConstants.SIEVERT, null);
            return s == null ? 0 : s.sievert;
        }

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            if (BartWorksRecipeMaps.bacterialVatRecipes.containsInput(s)) return true;
            for (GTRecipe r : all()) if (culture(r) != null && TileMachine.same(culture(r), s)) return true;
            return false;
        }

        @Override
        boolean takes(Fluid f) {
            return BartWorksRecipeMaps.bacterialVatRecipes.containsInput(f);
        }

        @Override
        TileRecipeMachine.Job start(TileSoloMachine m) {
            ItemStack[] in = SteamRecipes.items(m);
            FluidStack[] fl = SteamRecipes.fluids(m);
            if (fl.length == 0) return null;
            for (GTRecipe r : all()) {
                ItemStack dish = culture(r);
                boolean has = dish == null;
                for (ItemStack s : in) has |= dish != null && TileMachine.same(dish, s);
                if (!has || r.maxParallelCalculatedByInputs(1, fl, in) < 1) continue;
                if (r.mEUt > m.volts() || r.getMetadataOrDefault(GTRecipeConstants.GLASS, 0) > m.tier()) {
                    m.why = TileSoloMachine.BETTER_CORE;
                    continue;
                }
                int rays = sievert(r);
                if (m.charge < rays) {
                    m.why = TileSoloMachine.NO_MAGIC;
                    continue;
                }
                int times = TIMES;
                for (FluidStack f : fl) if (f.isFluidEqual(r.mFluidInputs[0])) times = Math.min(times, f.amount / Math.max(1, r.mFluidInputs[0].amount));
                GTRecipe many = r.copy();
                many.mFluidInputs[0].amount *= Math.max(1, times);
                many.mFluidOutputs[0].amount *= Math.max(1, times);
                TileRecipeMachine.Job j = SteamRecipes.run(m, many, 1, in, fl);
                if (j == null) continue;
                m.charge -= rays;
                m.why = 0;
                return j;
            }
            return null;
        }

        @Override
        String[] pages() {
            return new String[] { BartWorksRecipeMaps.bacterialVatRecipes.unlocalizedName };
        }
    }

    /** The algae pond in a block: nothing goes in but power, and compost for the next tier's harvest. */
    static final class Algae extends SoloWork {

        private static ItemStack compost(int n) {
            return GregtechItemList.Compost.hasBeenSet() ? GregtechItemList.Compost.get(n) : null;
        }

        static int compostFor(int tier) {
            return tier > 1 ? Math.min(64, 1 << tier - 1) : 1;
        }

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            ItemStack c = compost(1);
            return c != null && c.getItem() == s.getItem() && c.getItemDamage() == s.getItemDamage();
        }

        @Override
        TileRecipeMachine.Job start(TileSoloMachine m) {
            int t = m.tier(), need = compostFor(t), has = 0;
            ItemStack[] in = SteamRecipes.items(m);
            for (ItemStack s : in) if (takes(m.filter, 0, s)) has += s.stackSize;
            TileRecipeMachine.Job j = has >= need ? grow(m, t + 1, in) : null;
            if (j == null) return grow(m, t, in);
            for (int i = 0; i < TileSoloMachine.IN && need > 0; i++) if (m.slots[i] != null && takes(m.filter, 0, m.slots[i])) { // one dose for all of it
                int n = Math.min(need, m.slots[i].stackSize);
                m.slots[i].stackSize -= n;
                need -= n;
            }
            tidy(m);
            return j;
        }

        private static TileRecipeMachine.Job grow(TileSoloMachine m, int tier, ItemStack[] in) {
            for (GTRecipe r : RecipeMaps.algaePondRecipes.getAllRecipes()) if (r.mSpecialValue == tier) {
                GTRecipe q = r.copy();
                q.mInputs = NO_ITEMS;
                q.mEUt = (int) (m.volts() * 9 / 10);
                return SteamRecipes.run(m, q, 1, in, NO_FLUIDS);
            }
            return null;
        }

        @Override
        String[] pages() {
            return new String[] { RecipeMaps.algaePondRecipes.unlocalizedName };
        }
    }

    /** GregTech's scanner. What the scanner has a slot for (a data stick or orb) is just another item here. */
    static final class Analyzer extends SoloWork {

        private MetaTileEntity scanner;

        private MetaTileEntity scanner() {
            if (scanner == null) for (IMetaTileEntity t : GregTechAPI.METATILEENTITIES) if (t instanceof MTEScanner) scanner = (MetaTileEntity) t;
            return scanner;
        }

        private static boolean data(ItemStack s) {
            return ItemList.Tool_DataStick.isStackEqual(s, false, true) || ItemList.Tool_DataOrb.isStackEqual(s, false, true);
        }

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            if (data(s)) return true;
            ItemStack q = s.copy();
            q.stackSize = Math.max(1, q.stackSize);
            FluidStack honey = honey();
            for (int i = 0; i < 3; i++) {
                ItemStack with = i == 0 ? null : (i == 1 ? ItemList.Tool_DataOrb : ItemList.Tool_DataStick).get(1);
                if (ask(q, with, honey) != null) return true;
            }
            return RecipeMaps.scannerFakeRecipes.containsInput(s);
        }

        private static FluidStack honey() {
            Fluid f = net.minecraftforge.fluids.FluidRegistry.getFluid("for.honey");
            return f == null ? null : new FluidStack(f, 1000);
        }

        @Override
        boolean takes(Fluid f) {
            return "for.honey".equals(f.getName()) || RecipeMaps.scannerFakeRecipes.containsInput(f);
        }

        private GTScannerResult ask(ItemStack in, ItemStack with, FluidStack f) {
            return scanner() == null ? null : RecipeMaps.scannerHandlers.findRecipe(scanner(), in, with, f);
        }

        @Override
        TileRecipeMachine.Job start(TileSoloMachine m) {
            FluidStack f = m.fluidIn[0] != null ? m.fluidIn[0] : m.fluidIn[1];
            for (int i = 0; i < TileSoloMachine.IN; i++) if (m.slots[i] != null) for (int k = -1; k < TileSoloMachine.IN; k++) {
                ItemStack in = m.slots[i], with = k < 0 ? null : m.slots[k];
                if (k == i || k >= 0 && (with == null || !data(with))) continue;
                GTScannerResult r = ask(in, with, f);
                if (r == null || r.isNotMet() || r.output == null) continue;
                if (r.eut > m.volts()) {
                    m.why = TileSoloMachine.BETTER_CORE;
                    continue;
                }
                int p = m.atOnce(r.eut, 1, m.parallel());
                if (r.inputConsume > 0) p = Math.min(p, in.stackSize / r.inputConsume);
                if (r.specialConsume > 0) p = Math.min(p, with == null ? 0 : with.stackSize / r.specialConsume);
                if (r.fluidConsume > 0) p = Math.min(p, f == null ? 0 : f.amount / r.fluidConsume);
                ItemStack out = r.output.copy();
                while (p > 0 && !m.fits(new ItemStack[] { out }, null, p)) p--;
                if (p <= 0) {
                    m.why = TileRecipeMachine.FULL;
                    continue;
                }
                in.stackSize -= p * r.inputConsume;
                if (with != null) with.stackSize -= p * r.specialConsume;
                if (f != null) f.amount -= p * r.fluidConsume;
                tidy(m);
                out.stackSize *= p;
                m.why = 0;
                return job(m, java.util.Collections.singletonList(out), p, r.eut, r.duration);
            }
            return null;
        }

        @Override
        String[] pages() {
            return new String[] { RecipeMaps.scannerFakeRecipes.unlocalizedName };
        }
    }

    /** GregTech's replicator: a data orb with an element on it stays in; UU-Matter goes in by pipe or tag. */
    static final class Replicator extends SoloWork {

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            return ItemList.Tool_DataOrb.isStackEqual(s, false, true) && "Elemental-Scan".equals(BehaviourDataOrb.getDataTitle(s));
        }

        @Override
        boolean takes(Fluid f) {
            return Materials.UUMatter.getFluid(1)
                .getFluid() == f;
        }

        @Override
        TileRecipeMachine.Job start(TileSoloMachine m) {
            FluidStack[] fl = SteamRecipes.fluids(m);
            if (fl.length == 0) return null;
            RecipeMap<?> map = RecipeMaps.replicatorRecipes;
            for (int i = 0; i < TileSoloMachine.IN; i++) {
                if (m.slots[i] == null || !takes(m.filter, 0, m.slots[i])) continue;
                GTRecipe r = map.findRecipeQuery()
                    .items(NO_ITEMS)
                    .fluids(fl)
                    .specialSlot(m.slots[i])
                    .voltage(m.volts())
                    .find();
                TileRecipeMachine.Job j = r == null ? null : SteamRecipes.run(m, r, 1, NO_ITEMS, fl);
                if (j != null) {
                    m.why = 0;
                    return j;
                }
            }
            return null;
        }

        @Override
        String[] pages() {
            return new String[] { RecipeMaps.replicatorRecipes.unlocalizedName };
        }
    }
}
