package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;

/**
 * 2.25.0, the Waning Vault: GregTech's Decay Warehouse without the wait. That one keeps a store of one dust, of which a part
 * decays each second, worked out again every second; this one ages whole loads, for half the EU a dust. What decays by alpha
 * leaves helium, and more of it on magic.
 */
final class DecayWork extends GrandWork {

    static final int MIN_TIER = 4, LANES = 576, EU = 512;
    /** mB for each dust that decays by alpha, at no overclock. */
    static final int HELIUM = 25;

    static final class Rot {

        ItemStack in, out;
        double half;
        boolean alpha;
    }

    private static Map<Long, Rot> all;

    static ItemStack donor() {
        return MachineProfile.gregTech() && ItemList.DecayWarehouse.hasBeenSet() ? ItemList.DecayWarehouse.get(1) : null;
    }

    static boolean available() {
        return donor() != null;
    }

    static Map<Long, Rot> table() {
        if (all != null) return all;
        Map<Long, Rot> t = new HashMap<>();
        for (GTRecipe r : RecipeMaps.isotopeDecay.getAllRecipes()) {
            if (r.mInputs.length < 1 || r.mOutputs.length < 1 || r.mInputs[0] == null || r.mOutputs[0] == null) continue;
            Rot o = new Rot();
            o.in = r.mInputs[0];
            o.out = r.mOutputs[0];
            o.half = r.getMetadataOrDefault(GTRecipeConstants.HALF_LIFE, 0.0);
            o.alpha = r.getMetadata(GTRecipeConstants.DECAY_TYPE) == GTRecipeConstants.DecayType.Alpha;
            t.put(key(o.in), o);
        }
        if (MachineProfile.loaded()) all = t;
        return t;
    }

    static Rot rot(ItemStack s) {
        return s == null || s.getItem() == null ? null : table().get(key(s));
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return rot(s) != null;
    }

    @Override
    String[] pages() {
        return new String[] { RecipeMaps.isotopeDecay.unlocalizedName };
    }

    static int ticks(int tier) {
        return tier <= 4 ? 40 : tier == 5 ? 20 : tier == 6 ? 10 : 5;
    }

    @Override
    String note(TileSoloMachine m) {
        if (m.tier() < MIN_TIER) return "Core: EV or higher";
        return "Up to " + LANES + " dusts at once, " + EU + " EU each";
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        if (m.tier() < MIN_TIER) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        Rot o = null;
        for (int i = 0; i < TileRecipeMachine.IN && o == null; i++) o = rot(m.slots[i]);
        if (o == null) return null;
        int per = Math.max(1, o.in.stackSize), p = Math.min(LANES, has(m, o.in) / per);
        if (p < 1) return null;
        while (p > 0 && !m.fits(new ItemStack[] { o.out }, null, p)) p -= Math.min(p, 64);
        if (p < 1) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        use(m, o.in, p * per);
        List<ItemStack> out = new ArrayList<>();
        out.add(times(o.out, p * o.out.stackSize));
        TileRecipeMachine.Job j = job(m, out, p, 1, 1);
        int d = ticks(m.tier());
        j.total = d;
        j.power = (double) EU * p / d;
        j.eut = (int) Math.ceil(j.power / p);
        if (o.alpha && Materials.Helium.mGas != null) {
            j.fluid = new FluidStack[] { new FluidStack(Materials.Helium.mGas, HELIUM * p) };
            j.fluidChance = new int[] { 10_000 };
        }
        return j;
    }

    /** No room for helium doesn't stop it: what doesn't fit is let go. */
    @Override
    void done(TileSoloMachine m, TileRecipeMachine.Job j) {
        if (j.fluid.length == 1 && j.fluid[0] != null && j.done > 0) j.fluid[0].amount = (int) (j.fluid[0].amount * j.bonus / j.done);
    }
}
