package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gtPlusPlus.core.item.chemistry.general.ItemGenericChemBase;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.processing.MTEIsaMill;

/** One physical media charge for each load of as many as it does at once. Flotation binds only after an accepted batch. */
final class OreFinishing extends SoloWork {
    private final boolean mill;
    private final RecipeMap<?> map;

    OreFinishing(GrandKind k) {
        mill = k == GrandKind.MILL;
        map = mill ? RecipeMaps.millingRecipes : RecipeMaps.flotationCellRecipes;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return s != null && (mill && MTEIsaMill.isMillingBall(s) || map.containsInput(s));
    }

    @Override
    boolean takes(Fluid f) {
        return f != null && map.containsInput(f);
    }

    @Override
    String[] pages() {
        return new String[] { map.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine m) {
        if (m.tier() < 4) return "Needs EV or higher";
        if (mill) return "One grinding ball + circuit";
        String lock = ((TileGrandMachine) m).own.getString("FrothMaterial");
        return lock.isEmpty() ? "Unbound flotation cell" : "Bound: " + lock;
    }

    private static String milled(GTRecipe recipe) {
        for (ItemStack stack : recipe.mInputs) if (stack != null)
            for (int id : OreDictionary.getOreIDs(stack)) {
                String name = OreDictionary.getOreName(id);
                if (name.startsWith("milled") && name.length() > 6) return name;
            }
        return "";
    }

    @Override
    boolean draws() {
        return true;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        if (m.tier() < 4) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        ItemStack[] items = SteamRecipes.items(m);
        if (items.length == 0) return null;
        FluidStack[] fluids = SteamRecipes.fluids(m);
        int slot = -1;
        ItemStack next = null;
        if (mill) {
            for (int i = 0; i < TileRecipeMachine.IN; i++) {
                ItemStack s = m.slots[i];
                if (s == null || !MTEIsaMill.isMillingBall(s)) continue;
                if (slot >= 0 || s.stackSize != 1) return null;
                slot = i;
            }
            if (slot < 0) return null;
            next = m.slots[slot].copy();
            int damage = ItemGenericChemBase.getMillingBallDamage(next);
            int max = ItemGenericChemBase.getMaxBallDurability(next);
            if (damage < 0 || damage >= max) return null;
        }
        GTRecipe recipe = SteamRecipes.find(map, items, fluids, m.volts(), m.last);
        if (recipe == null || recipe.mFakeRecipe || !recipe.mEnabled || recipe.mEUt > m.volts()) return null;
        TileGrandMachine large = (TileGrandMachine) m;
        String lock = large.own.getString("FrothMaterial");
        String material = "";
        if (mill) {
            boolean found = false;
            for (ItemStack s : recipe.mInputs) if (s != null && MTEIsaMill.isMillingBall(s)) {
                if (found || s.stackSize != 0 || !s.isItemEqual(m.slots[slot])) return null;
                found = true;
            }
            if (!found) return null;
        } else {
            material = milled(recipe);
            if (material.isEmpty() || !lock.isEmpty() && !lock.equals(material)) return null;
        }
        TileRecipeMachine.Job job = SteamRecipes.run(m, recipe, map.getAmperage(), items, fluids);
        if (job == null) return null;
        if (mill) { // one use for each full load of its {@link TileSoloMachine#parallel}
            int worn = ItemGenericChemBase.getMillingBallDamage(next) + (job.count() + m.parallel() - 1) / m.parallel();
            if (worn >= ItemGenericChemBase.getMaxBallDurability(next)) next = null;
            else ItemGenericChemBase.setMillingBallDamage(next, worn);
            m.slots[slot] = next;
        }
        else large.own.setString("FrothMaterial", material);
        m.saveSoon();
        return job;
    }
}
