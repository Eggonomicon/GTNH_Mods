package com.valier.tweaks.machine;

import java.io.File;
import java.io.PrintWriter;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.SelfTest;

import gregtech.api.recipe.RecipeMap;
import gregtech.api.util.GTRecipe;

/** {@code valiertweaks selftest recipedump}: every recipe of our machines to logs/recipes/, to check what quests and guide say. */
public final class RecipeDump {

    private RecipeDump() {}

    public static void run() {
        File dir = new File("logs/recipes");
        dir.mkdirs();
        int n = 0;
        for (SoloKind k : SoloKind.ALL) for (int i = 0; i < Math.max(1, k.modes.length); i++) if (!SoloRecipes.crafts(k, i)) n += dump(dir, k.id + (i > 0 ? "_" + i : ""), SoloRecipes.map(k, i));
        for (GrandKind k : GrandKind.ALL) for (int i = 0; i < Math.max(1, k.modes().length); i++) n += dump(dir, k.id + (i > 0 ? "_" + i : ""), GrandRecipes.map(k, i));
        String more = System.getenv("VALIER_DUMP"); // any of GregTech's own pages by name, too
        if (more != null) for (java.util.Map.Entry<String, RecipeMap<?>> e : RecipeMap.ALL_RECIPE_MAPS.entrySet()) if (e.getKey().matches(more)) n += dump(dir, "gt_" + e.getKey().replaceAll("[^A-Za-z0-9.]", "_"), e.getValue());
        SelfTest.check(n > 1000, n + " recipes written to " + dir.getAbsolutePath());
        SelfTest.summary();
    }

    private static int dump(File dir, String name, RecipeMap<?> map) {
        if (map == null) return 0;
        int n = 0;
        try (PrintWriter w = new PrintWriter(new File(dir, name + ".txt"), "UTF-8")) {
            for (GTRecipe r : map.getAllRecipes()) if (r.mEnabled && !r.mFakeRecipe) {
                StringBuilder s = new StringBuilder();
                for (ItemStack i : r.mInputs) item(s, i, "");
                for (FluidStack f : r.mFluidInputs) fluid(s, f);
                s.append("=> ");
                for (int i = 0; i < r.mOutputs.length; i++) item(s, r.mOutputs[i], r.getOutputChance(i) < 10_000 ? " " + r.getOutputChance(i) / 100.0 + "%" : "");
                for (FluidStack f : r.mFluidOutputs) fluid(s, f);
                w.println(s + "| " + r.mEUt + " EU/t " + r.mDuration + " ticks" + (r.mSpecialValue != 0 ? " special " + r.mSpecialValue : ""));
                n++;
            }
        } catch (java.io.IOException e) {
            SelfTest.check(false, name + ": " + e);
        }
        return n;
    }

    private static void item(StringBuilder s, ItemStack i, String more) {
        if (i == null) return;
        String name;
        try {
            name = SoloSelfTest.circuit(i) ? "circuit " + i.getItemDamage() : i.getDisplayName();
        } catch (RuntimeException e) {
            name = "?";
        }
        s.append(i.stackSize)
            .append(' ')
            .append(name)
            .append(more)
            .append("; ");
    }

    private static void fluid(StringBuilder s, FluidStack f) {
        if (f != null) s.append(f.amount)
            .append(" L ")
            .append(f.getLocalizedName())
            .append("; ");
    }
}
