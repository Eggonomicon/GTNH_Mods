package com.valier.tweaks.wiki;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.valier.tweaks.SelfTest;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameData;

/**
 * {@code valiertweaks selftest wikiexport} (2.26.0, test servers only): what the web wiki can't read from the sources, as the
 * whole pack has it: the names of our things and how each is made. Reads the wanted things from wiki-items.txt (id:damage, one
 * a line), adds everything of ours that has a recipe, and writes wiki-items.json. tools/wiki uses it.
 */
public final class WikiExport {

    private static final Map<String, String> NAMES = new TreeMap<>();
    private static final Map<String, JsonArray> RECIPES = new TreeMap<>();

    private WikiExport() {}

    public static void run() throws IOException {
        NAMES.clear();
        RECIPES.clear();
        int missing = 0;
        Path in = Paths.get("wiki-items.txt");
        for (String l : Files.exists(in) ? Files.readAllLines(in, StandardCharsets.UTF_8) : new ArrayList<String>()) {
            int at = l.lastIndexOf(':');
            if (at < 1) continue;
            Item i = GameData.getItemRegistry()
                .getObject(l.substring(0, at));
            if (i == null) {
                missing++;
                SelfTest.log("wikiexport: no " + l);
            } else key(new ItemStack(i, 1, Integer.parseInt(l.substring(at + 1))));
        }
        for (Object o : CraftingManager.getInstance()
            .getRecipeList()) try {
                IRecipe r = (IRecipe) o;
                if (ours(r.getRecipeOutput())) crafting(r);
            } catch (RuntimeException | ReflectiveOperationException e) {
                SelfTest.log("wikiexport: " + o.getClass() + " " + e);
            }
        if (Loader.isModLoaded("gregtech")) Gt.run();
        if (Loader.isModLoaded("Thaumcraft")) Tc.run();
        JsonObject all = new JsonObject(), names = new JsonObject(), recipes = new JsonObject();
        for (Map.Entry<String, String> e : NAMES.entrySet()) names.addProperty(e.getKey(), e.getValue());
        for (Map.Entry<String, JsonArray> e : RECIPES.entrySet()) recipes.add(e.getKey(), e.getValue());
        all.add("names", names);
        all.add("recipes", recipes);
        Files.write(Paths.get("wiki-items.json"), new Gson().toJson(all)
            .getBytes(StandardCharsets.UTF_8));
        if (Loader.isModLoaded("gregtech")) Files.write(Paths.get("wiki-flows.json"), new Gson().toJson(com.valier.tweaks.machine.WikiFlows.all())
            .getBytes(StandardCharsets.UTF_8));
        SelfTest.check(missing == 0 && !RECIPES.isEmpty(), "wikiexport: " + NAMES.size() + " names, recipes of " + RECIPES.size() + " things, " + missing + " unknown");
    }

    /** Without colour codes. */
    public static String plain(String s) {
        return s == null ? "?" : s.replaceAll("\u00a7.", "");
    }

    private static boolean ours(ItemStack s) {
        return s != null && s.getItem() != null && id(s).startsWith("valier");
    }

    private static String id(ItemStack s) {
        return String.valueOf(
            GameData.getItemRegistry()
                .getNameForObject(s.getItem()));
    }

    static String key(ItemStack s) {
        int d = s.getItemDamage() == OreDictionary.WILDCARD_VALUE ? 0 : s.getItemDamage();
        String k = id(s) + ":" + d;
        if (!NAMES.containsKey(k)) try {
            NAMES.put(k, com.valier.tweaks.wiki.WikiExport.plain(new ItemStack(s.getItem(), 1, d).getDisplayName()));
        } catch (RuntimeException e) {
            NAMES.put(k, k);
        }
        return k;
    }

    /** What a place in a recipe takes: a thing, or the first of several with the name they share. */
    static JsonObject part(Object o) {
        if (o instanceof ItemStack[]) o = Arrays.asList((ItemStack[]) o);
        JsonObject j = new JsonObject();
        if (o instanceof Collection) {
            Collection<?> c = (Collection<?>) o;
            if (c.isEmpty()) return null;
            ItemStack first = (ItemStack) c.iterator()
                .next();
            j.addProperty("id", key(first));
            if (c.size() > 1) {
                j.addProperty("any", c.size());
                String ore = ore(first, c);
                if (ore != null) j.addProperty("ore", ore);
            }
            return j;
        }
        if (!(o instanceof ItemStack) || ((ItemStack) o).getItem() == null) return null;
        ItemStack s = (ItemStack) o;
        j.addProperty("id", key(s));
        if (s.stackSize != 1) j.addProperty("n", s.stackSize);
        return j;
    }

    private static String ore(ItemStack first, Collection<?> c) {
        for (int i : OreDictionary.getOreIDs(first)) {
            String n = OreDictionary.getOreName(i);
            if (OreDictionary.getOres(n)
                .size() == c.size()) return n;
        }
        return null;
    }

    static void add(ItemStack out, JsonObject r) {
        if (out.stackSize != 1) r.addProperty("makes", out.stackSize);
        RECIPES.computeIfAbsent(key(out), k -> new JsonArray())
            .add(r);
    }

    private static void crafting(IRecipe r) throws ReflectiveOperationException {
        int w = 0;
        Object[] in;
        if (r instanceof ShapedOreRecipe) {
            java.lang.reflect.Field f = ShapedOreRecipe.class.getDeclaredField("width");
            f.setAccessible(true);
            w = f.getInt(r);
            in = ((ShapedOreRecipe) r).getInput();
        } else if (r instanceof ShapelessOreRecipe) in = ((ShapelessOreRecipe) r).getInput()
            .toArray();
        else if (r instanceof ShapedRecipes) {
            w = ((ShapedRecipes) r).recipeWidth;
            in = ((ShapedRecipes) r).recipeItems;
        } else if (r instanceof ShapelessRecipes) in = ((ShapelessRecipes) r).recipeItems.toArray();
        else {
            SelfTest.log("wikiexport: a recipe of its own kind, " + r.getClass()
                .getName() + " for " + key(r.getRecipeOutput()));
            return;
        }
        JsonObject j = new JsonObject();
        j.addProperty("kind", w > 0 ? "table" : "loose");
        if (w > 0) j.addProperty("w", w);
        JsonArray a = new JsonArray();
        for (Object o : in) a.add(part(o));
        j.add("in", a);
        add(r.getRecipeOutput(), j);
    }

    private static final class Gt {

        static void run() {
            for (gregtech.api.recipe.RecipeMap<?> m : gregtech.api.recipe.RecipeMap.ALL_RECIPE_MAPS.values()) {
                java.util.Set<gregtech.api.util.GTRecipe> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
                for (gregtech.api.util.GTRecipe r : m.getAllRecipes()) {
                    if (r == null || r.mHidden || r.mFakeRecipe || r.mOutputs == null || r.mOutputs.length == 0 || !ours(r.mOutputs[0]) || !seen.add(r)) continue;
                    JsonObject j = new JsonObject();
                    j.addProperty("kind", "machine");
                    j.addProperty("page", net.minecraft.util.StatCollector.translateToLocal(m.unlocalizedName));
                    JsonArray a = new JsonArray();
                    for (ItemStack s : r.mInputs) if (s != null && s.getItem() != null) a.add(part(s));
                    j.add("in", a);
                    JsonArray f = new JsonArray();
                    for (FluidStack s : r.mFluidInputs) if (s != null) f.add(new JsonPrimitive(String.format("%,d mB %s", s.amount, s.getLocalizedName())));
                    if (f.size() > 0) j.add("fluids", f);
                    j.addProperty("eut", r.mEUt);
                    j.addProperty("ticks", r.mDuration);
                    add(r.mOutputs[0], j);
                }
            }
        }
    }

    private static final class Tc {

        static void run() {
            for (Object o : thaumcraft.api.ThaumcraftApi.getCraftingRecipes()) {
                Object out = null, middle = null;
                Object[] in = null;
                int w = 0;
                String kind = "arcane";
                thaumcraft.api.aspects.AspectList need = null;
                if (o instanceof thaumcraft.api.crafting.ShapedArcaneRecipe) {
                    thaumcraft.api.crafting.ShapedArcaneRecipe r = (thaumcraft.api.crafting.ShapedArcaneRecipe) o;
                    out = r.output;
                    in = r.input;
                    w = r.width;
                    need = r.aspects;
                } else if (o instanceof thaumcraft.api.crafting.ShapelessArcaneRecipe) {
                    thaumcraft.api.crafting.ShapelessArcaneRecipe r = (thaumcraft.api.crafting.ShapelessArcaneRecipe) o;
                    out = r.getRecipeOutput();
                    in = r.getInput()
                        .toArray();
                    need = r.aspects;
                } else if (o instanceof thaumcraft.api.crafting.InfusionRecipe) {
                    thaumcraft.api.crafting.InfusionRecipe r = (thaumcraft.api.crafting.InfusionRecipe) o;
                    if (r.getClass() != thaumcraft.api.crafting.InfusionRecipe.class) continue; // Thaumcraft's own, which want a real thing
                    out = r.getRecipeOutput();
                    in = r.getComponents();
                    middle = r.getRecipeInput();
                    need = r.getAspects();
                    kind = "infusion";
                }
                if (!(out instanceof ItemStack) || !ours((ItemStack) out)) continue;
                JsonObject j = new JsonObject();
                j.addProperty("kind", kind);
                if (w > 0) j.addProperty("w", w);
                JsonArray a = new JsonArray();
                for (Object i : in) a.add(part(i));
                j.add("in", a);
                if (middle != null) j.add("middle", part(middle));
                JsonObject q = new JsonObject();
                if (need != null) for (thaumcraft.api.aspects.Aspect i : need.getAspectsSorted()) if (i != null) q.addProperty(i.getName(), need.getAmount(i));
                j.add("aspects", q);
                add((ItemStack) out, j);
            }
        }
    }
}
