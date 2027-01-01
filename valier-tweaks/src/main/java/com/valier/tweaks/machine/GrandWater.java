package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.common.tileentities.machines.multi.purification.MTEPurificationUnitUVTreatment;

/**
 * 2.22.0: purified water, one of eight grades from the last. GregTech's plant has a unit for each and each unit a riddle to
 * solve every two minutes, or the batch is lost; here a batch takes a fixed dose of what that unit uses and never fails. EU
 * for each 1,000 L is GregTech's, at 4/5, in half the time.
 */
final class GrandWater {

    private GrandWater() {}

    /** What a grade costs: a dose for the whole batch, however large. */
    static final class Grade {

        FluidStack from, to, also;
        final List<FluidStack> fluids = new ArrayList<>();
        final List<ItemStack> items = new ArrayList<>();
        /** Of 10,000, for the items to be used up. */
        int uses = 10_000;
        final List<ItemStack> out = new ArrayList<>();
        final List<Integer> chance = new ArrayList<>();
        int eut;

        Grade more(ItemStack s, int c) {
            if (s == null) return this;
            out.add(s);
            chance.add(c);
            return this;
        }
    }

    private static Grade[] all;

    private static FluidStack water(int grade, int n) {
        Materials[] w = { Materials.Water, Materials.Grade1PurifiedWater, Materials.Grade2PurifiedWater, Materials.Grade3PurifiedWater, Materials.Grade4PurifiedWater,
            Materials.Grade5PurifiedWater, Materials.Grade6PurifiedWater, Materials.Grade7PurifiedWater, Materials.Grade8PurifiedWater };
        return w[grade].getFluid(n);
    }

    /** 0 for grade 1. */
    static Grade grade(int n) {
        if (all == null) {
            Grade[] g = new Grade[8];
            long[] volts = { GTValues.VP[6], GTValues.VP[6], GTValues.VP[7], GTValues.VP[7], GTValues.VP[8], GTValues.VP[8], GTValues.VP[9], GTValues.VP[10] };
            for (int i = 0; i < 8; i++) {
                g[i] = new Grade();
                g[i].from = water(i, 1000);
                g[i].to = water(i + 1, 900);
                g[i].eut = (int) volts[i];
            }
            g[0].items.add(ItemList.ActivatedCarbonFilterMesh.get(1));
            g[0].uses = 2_000;
            g[0].more(new ItemStack(Items.stick), 1_000)
                .more(Materials.Stone.getDust(1), 500)
                .more(Materials.Gold.getNuggets(1), 100);
            g[1].fluids.add(Materials.Ozone.getGas(512_000));
            g[1].more(Materials.Manganese.getDust(1), 500)
                .more(Materials.Iron.getDust(1), 500)
                .more(Materials.Sulfur.getDust(1), 500);
            g[2].fluids.add(Materials.PolyAluminiumChloride.getFluid(400_000));
            g[2].also = Materials.FlocculationWasteLiquid.getFluid(400_000);
            g[2].more(new ItemStack(Items.clay_ball), 1_000)
                .more(Materials.QuartzSand.getDust(1), 500)
                .more(Materials.PolyvinylChloride.getNuggets(1), 100);
            g[3].items.add(Materials.SodiumHydroxide.getDust(64));
            g[3].fluids.add(Materials.HydrochloricAcid.getFluid(1_000));
            g[4].fluids.add(Materials.Helium.getPlasma(300));
            g[4].fluids.add(Materials.SuperCoolant.getFluid(6_000));
            g[6].fluids.add(Materials.Helium.getGas(10_000));
            g[6].fluids.add(Materials.SuperCoolant.getFluid(10_000));
            g[6].fluids.add(Materials.Neutronium.getMolten(4_608));
            g[7].fluids.add(Materials.Infinity.getMolten(288));
            g[7].also = Materials.StableBaryonicMatter.getFluid(500);
            all = g;
        }
        return all[n];
    }

    private static ItemStack[] quarks() {
        return new ItemStack[] { ItemList.Quark_Creation_Catalyst_Up.get(1), ItemList.Quark_Creation_Catalyst_Down.get(1), ItemList.Quark_Creation_Catalyst_Bottom.get(1),
            ItemList.Quark_Creation_Catalyst_Top.get(1), ItemList.Quark_Creation_Catalyst_Strange.get(1), ItemList.Quark_Creation_Catalyst_Charm.get(1) };
    }

    /** Which of a grade's lenses (6) or catalysts (8) an item is, or -1. */
    private static int which(int n, ItemStack s) {
        if (n == 5) {
            List<?> l = MTEPurificationUnitUVTreatment.LENS_ITEMS;
            for (int i = 0; i < l.size(); i++) if (TileMachine.same((ItemStack) l.get(i), s)) return i;
        } else if (n == 7) {
            ItemStack[] q = quarks();
            for (int i = 0; i < q.length; i++) if (TileMachine.same(q[i], s)) return i;
        }
        return -1;
    }

    static final int LENSES = 3, QUARKS = 2, TIME = 2400;

    static boolean takes(int n, ItemStack s) {
        for (ItemStack i : grade(n).items) if (TileMachine.same(i, s)) return true;
        return which(n, s) >= 0;
    }

    static boolean takes(int n, Fluid f) {
        if (grade(n).from.getFluid() == f) return true;
        for (FluidStack q : grade(n).fluids) if (q.getFluid() == f) return true;
        return false;
    }

    /** As much as its amps allow, a batch at a time. */
    static TileRecipeMachine.Job start(TileSoloMachine m, int n) {
        Grade g = grade(n);
        if (GrandWork.has(m, g.from.getFluid()) < 1000) return null;
        if (g.eut > m.volts()) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        for (ItemStack s : g.items) if (GrandWork.has(m, s) < s.stackSize) return lacks(m);
        for (FluidStack f : g.fluids) if (GrandWork.has(m, f.getFluid()) < f.amount) return lacks(m);
        int want = n == 5 ? LENSES : n == 7 ? QUARKS : 0;
        Set<Integer> kinds = new HashSet<>();
        List<ItemStack> used = new ArrayList<>();
        for (int i = 0; i < TileSoloMachine.IN && kinds.size() < want; i++) if (m.slots[i] != null && which(n, m.slots[i]) >= 0 && kinds.add(which(n, m.slots[i])))
            used.add(m.slots[i]);
        if (kinds.size() < want) return lacks(m);
        int p = m.atOnce(g.eut, 1, Math.min(1024, GrandWork.has(m, g.from.getFluid()) / 1000));
        List<FluidStack> fl = new ArrayList<>();
        fl.add(g.to);
        // What comes of the dose comes once, whatever the batch: put away when it is done
        while (p > 0 && !m.fits(g.out.toArray(new ItemStack[0]), new FluidStack[] { g.to, n == 7 ? g.also : null }, p)) p /= 2;
        if (p <= 0) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        if (n == 2) {
            if (!m.fits(null, new FluidStack[] { g.also }, 1)) {
                m.why = TileRecipeMachine.FULL;
                return null;
            }
            GrandWork.use(m, g.from.getFluid(), p * 1000);
            m.add(m.fluidOut, g.also, g.also.amount, true);
        } else GrandWork.use(m, g.from.getFluid(), p * 1000);
        if (n == 7) fl.add(g.also);
        for (FluidStack f : g.fluids) GrandWork.use(m, f.getFluid(), f.amount);
        if (g.uses >= 10_000 || m.getWorldObj().rand.nextInt(10_000) < g.uses) for (ItemStack s : g.items) GrandWork.use(m, s, s.stackSize);
        List<ItemStack> out = new ArrayList<>(g.out);
        int[] chance = new int[out.size()];
        for (int i = 0; i < chance.length; i++) chance[i] = g.chance.get(i);
        if (n == 7) for (ItemStack s : used) { // the pair comes back unaligned
            s.stackSize--;
            ItemStack back = ItemList.Quark_Creation_Catalyst_Unaligned.get(1);
            for (int i = TileSoloMachine.IN; i < TileSoloMachine.IN + TileSoloMachine.OUT; i++) {
                if (m.slots[i] != null && (!TileMachine.same(m.slots[i], back) || m.slots[i].stackSize >= back.getMaxStackSize())) continue;
                if (m.slots[i] == null) m.slots[i] = back;
                else m.slots[i].stackSize++;
                break;
            }
        }
        SoloWork.tidy(m);
        m.why = 0;
        return GrandWork.parts(m, out, chance, fl, GrandWork.sure(fl.size()), p, p, g.eut, TIME);
    }

    private static TileRecipeMachine.Job lacks(TileSoloMachine m) {
        m.why = TileSoloMachine.LACKS;
        return null;
    }

    static String needs(int n) {
        String[] s = { "an Activated Carbon Filter Mesh", "512,000 L Ozone", "400,000 L Polyaluminium Chloride", "64 Sodium Hydroxide, 1,000 L Hydrochloric Acid",
            "300 L Helium Plasma, 6,000 L Super Coolant", LENSES + " kinds of its lenses (kept)", "10,000 L Helium and Super Coolant, 4,608 L Neutronium",
            QUARKS + " kinds of quark catalyst, 288 L Infinity" };
        return "Each batch: " + s[n];
    }

    /** All eight. */
    static final class Purifier extends SoloWork {

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            return GrandWater.takes(mode & 7, s);
        }

        @Override
        boolean takes(Fluid f) {
            for (int i = 0; i < 8; i++) if (GrandWater.takes(i, f)) return true;
            return false;
        }

        @Override
        TileRecipeMachine.Job start(TileSoloMachine m) {
            return GrandWater.start(m, m.mode & 7);
        }

        @Override
        String note(TileSoloMachine m) {
            return needs(m.mode & 7);
        }

        @Override
        String[] pages() {
            return new String[] { RecipeMaps.purificationClarifierRecipes.unlocalizedName, RecipeMaps.purificationOzonationRecipes.unlocalizedName,
                RecipeMaps.purificationFlocculationRecipes.unlocalizedName, RecipeMaps.purificationPhAdjustmentRecipes.unlocalizedName,
                RecipeMaps.purificationPlasmaHeatingRecipes.unlocalizedName, RecipeMaps.purificationUVTreatmentRecipes.unlocalizedName,
                RecipeMaps.purificationDegasifierRecipes.unlocalizedName, RecipeMaps.purificationParticleExtractionRecipes.unlocalizedName };
        }
    }

    /** Large chemical reactor recipes; or grade 4 water, which is neutralizing it. */
    static final class Basin extends SoloWork {

        private static RecipeMap<?> map() {
            return RecipeMaps.multiblockChemicalReactorRecipes;
        }

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            return mode == 1 ? GrandWater.takes(3, s) : map().containsInput(s);
        }

        @Override
        boolean takes(Fluid f) {
            return map().containsInput(f) || GrandWater.takes(3, f);
        }

        @Override
        boolean draws() {
            return true;
        }

        @Override
        TileRecipeMachine.Job start(TileSoloMachine m) {
            if (m.mode == 1) return GrandWater.start(m, 3);
            ItemStack[] in = SteamRecipes.items(m);
            FluidStack[] fl = SteamRecipes.fluids(m);
            if (in.length == (m.circuit > 0 ? 1 : 0) && fl.length == 0) return null;
            GTRecipe r = SteamRecipes.find(map(), in, fl, m.volts(), m.last);
            return r == null ? null : SteamRecipes.run(m, r, map().getAmperage(), in, fl);
        }

        @Override
        String note(TileSoloMachine m) {
            return m.mode == 1 ? needs(3) : null;
        }

        @Override
        String[] pages() {
            return new String[] { map().unlocalizedName, RecipeMaps.purificationPhAdjustmentRecipes.unlocalizedName };
        }
    }
}
