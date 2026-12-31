package com.valier.tweaks.machine;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.valier.tweaks.ModBlocks;

import gregtech.api.recipe.RecipeMap;
import gregtech.api.util.GTRecipe;

/** For the web wiki (2.26.0, {@code selftest wikiexport}): what each of our machines makes and uses, from GregTech's own pages. */
public final class WikiFlows {

    private static final Map<String, String> NAMES = new HashMap<>();

    private WikiFlows() {}

    public static JsonObject all() {
        JsonArray a = new JsonArray();
        for (SteamKind k : SteamKind.ALL) {
            JsonArray m = new JsonArray();
            for (int i = 0; i < Math.max(1, k.modes.length); i++) mode(m, k.modes.length > 0 ? k.modes[i] : "", SteamRecipes.map(k, i));
            add(a, new ItemStack(ModBlocks.steamMachine, 1, k.ordinal()), k.id, k.title, "steam", m);
        }
        for (SoloKind k : SoloKind.ALL) {
            JsonArray m = new JsonArray();
            for (int i = 0; i < Math.max(1, k.modes.length); i++) if (SoloWork.of(k) == null && !SoloRecipes.crafts(k, i)) mode(m, k.modes.length > 0 ? k.modes[i] : "", SoloRecipes.map(k, i));
            own(add(a, BlockSoloMachine.item(k, 1), k.id, k.title, "solo", m), SoloWork.of(k), k.modes.length);
        }
        for (GrandKind k : GrandKind.ALL) {
            JsonArray m = new JsonArray();
            for (int i = 0; i < Math.max(1, k.modes().length); i++) if (SoloWork.of(k) == null) mode(m, k.modes().length > 0 ? k.modes()[i] : "", GrandRecipes.map(k, i));
            own(add(a, BlockGrandMachine.item(k, 1), k.id, k.title, "grand", m), SoloWork.of(k), 0);
        }
        JsonObject o = new JsonObject();
        o.add("machines", a);
        return o;
    }

    private static JsonObject add(JsonArray a, ItemStack s, String id, String title, String kind, JsonArray modes) {
        JsonObject o = new JsonObject();
        o.addProperty("item", cpw.mods.fml.common.registry.GameData.getItemRegistry().getNameForObject(s.getItem()) + ":" + s.getItemDamage());
        o.addProperty("id", id);
        o.addProperty("title", title);
        o.addProperty("kind", kind);
        o.add("modes", modes);
        a.add(o);
        return o;
    }

    /** What a machine makes from a recipe book of its own (2.27.0), by name. */
    private static void own(JsonObject to, SoloWork w, int modes) {
        java.util.Set<String> l = new java.util.TreeSet<>();
        if (w instanceof BookWork) for (int i = 0; i < modes; i++) for (BookWork.Row r : ((BookWork) w).rows(i)) {
            for (ItemStack s : r.out) l.add(name(s));
            if (r.to != null) l.add(name(r.to));
        }
        if (w instanceof DrawerWork) for (DrawerWork.Row r : ((DrawerWork) w).all()) if (r.out != null) for (ItemStack s : r.out) if (s != null && s.getItem() != null) l.add(name(s));
        if (l.isEmpty()) return;
        JsonArray a = new JsonArray();
        for (String s : l) a.add(new JsonPrimitive(s));
        to.add("own", a);
    }

    private static final class Best {

        int n;
        double score = -1;
        GTRecipe r;

        /** Keeps the recipe a player meets first: the lowest voltage, then one made for this product, then the fewest things. */
        void see(GTRecipe q, String of, double amount, boolean first) {
            n++;
            int tier = 0;
            while (tier < 14 && 8L << 2 * tier < q.mEUt) tier++;
            boolean poured = false; // out of its own cell: nothing is made
            int things = 0, plain = 0;
            for (ItemStack in : q.mInputs) {
                if (in == null) continue;
                String x = name(in);
                if (x.startsWith(of)) poured = true;
                if (in.stackSize > 0 && !x.equals("Empty Cell")) things++;
                if (x.equals("Water Cell") || x.equals("Compressed Air Cell")) plain = 1;
            }
            for (FluidStack in : q.mFluidInputs) {
                if (in == null) continue;
                things++;
                String x = name(in);
                if (x.equals("Water") || x.equals("Air") || x.equals("Liquid Air")) plain = 1; // what everybody has
            }
            double s = 1e7 - tier * 1e5 + (first ? 5e4 : 0) + plain * 7e4 - (poured ? 5e6 : 0) - 1e3 * things + Math.min(900, amount / Math.max(1.0, (double) q.mEUt * q.mDuration) * 100);
            if (s <= score) return;
            score = s;
            r = q;
        }
    }

    private static void mode(JsonArray to, String name, RecipeMap<?> map) {
        if (map == null) return;
        Map<String, Best> fout = new TreeMap<>(), iout = new TreeMap<>();
        Map<String, Integer> fin = new TreeMap<>(), iin = new TreeMap<>();
        int n = 0;
        for (GTRecipe r : map.getAllRecipes()) {
            if (r == null || !r.mEnabled || r.mHidden) continue;
            n++;
            for (int i = 0; i < r.mFluidOutputs.length; i++) if (r.mFluidOutputs[i] != null) fout.computeIfAbsent(name(r.mFluidOutputs[i]), q -> new Best()).see(r, name(r.mFluidOutputs[i]), r.mFluidOutputs[i].amount, i == 0);
            for (int i = 0; i < r.mOutputs.length; i++) if (r.mOutputs[i] != null) iout.computeIfAbsent(name(r.mOutputs[i]), q -> new Best()).see(r, name(r.mOutputs[i]), r.mOutputs[i].stackSize, i == 0);
            for (FluidStack f : r.mFluidInputs) if (f != null) fin.merge(name(f), 1, Integer::sum);
            for (ItemStack s : r.mInputs) if (s != null) iin.merge(name(s), 1, Integer::sum);
        }
        JsonObject o = new JsonObject();
        o.addProperty("mode", name);
        o.addProperty("page", net.minecraft.util.StatCollector.translateToLocal(map.unlocalizedName));
        o.addProperty("n", n);
        o.add("fluidsOut", best(fout));
        o.add("itemsOut", best(iout));
        o.add("fluidsIn", counts(fin));
        o.add("itemsIn", counts(iin));
        to.add(o);
    }

    /** Every recipe of these pages that has to do with these things, for the wiki's sample lines. */
    static JsonArray lines(String pattern, RecipeMap<?>... maps) {
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
        JsonArray a = new JsonArray();
        for (RecipeMap<?> map : maps) for (GTRecipe r : map.getAllRecipes()) {
            if (r == null || !r.mEnabled || r.mHidden || r.mFakeRecipe) continue;
            JsonArray in = new JsonArray(), out = new JsonArray();
            for (ItemStack s : r.mInputs) if (s != null) in.add(new JsonPrimitive(s.stackSize + "|" + name(s) + (s.getItem() == SteamRecipes.circuit(1).getItem() ? " " + s.getItemDamage() : "")));
            for (FluidStack f : r.mFluidInputs) if (f != null) in.add(new JsonPrimitive(f.amount + "|~" + name(f)));
            for (int i = 0; i < r.mOutputs.length; i++) if (r.mOutputs[i] != null) out.add(new JsonPrimitive(r.mOutputs[i].stackSize * r.getOutputChance(i) / 10000.0 + "|" + name(r.mOutputs[i])));
            for (FluidStack f : r.mFluidOutputs) if (f != null) out.add(new JsonPrimitive(f.amount + "|~" + name(f)));
            if (!p.matcher(in + " " + out).find()) continue;
            JsonObject o = new JsonObject();
            o.addProperty("map", map.unlocalizedName);
            o.addProperty("eu", r.mEUt);
            o.addProperty("ticks", r.mDuration);
            o.addProperty("special", r.mSpecialValue);
            o.add("in", in);
            o.add("out", out);
            a.add(o);
        }
        return a;
    }

    static String named(ItemStack s) {
        return name(s);
    }

    private static JsonObject counts(Map<String, Integer> m) {
        JsonObject o = new JsonObject();
        for (Map.Entry<String, Integer> e : m.entrySet()) o.addProperty(e.getKey(), e.getValue());
        return o;
    }

    private static JsonObject best(Map<String, Best> m) {
        JsonObject o = new JsonObject();
        for (Map.Entry<String, Best> e : m.entrySet()) {
            GTRecipe r = e.getValue().r;
            JsonArray a = new JsonArray(), in = new JsonArray(), out = new JsonArray();
            for (ItemStack s : r.mInputs) if (s != null) in.add(new JsonPrimitive((s.stackSize == 0 ? "" : s.stackSize + " ") + name(s) + (s.stackSize == 0 ? " (stays)" : "")));
            for (FluidStack f : r.mFluidInputs) if (f != null) in.add(new JsonPrimitive(String.format("%,d mB %s", f.amount, name(f))));
            for (FluidStack f : r.mFluidOutputs) if (f != null) out.add(new JsonPrimitive(String.format("%,d mB %s", f.amount, name(f))));
            for (ItemStack s : r.mOutputs) if (s != null) out.add(new JsonPrimitive(s.stackSize + " " + name(s)));
            a.add(new JsonPrimitive(e.getValue().n));
            a.add(in);
            a.add(out);
            a.add(new JsonPrimitive(r.mEUt));
            o.add(e.getKey(), a);
        }
        return o;
    }

    private static String name(FluidStack f) {
        String s = f.getLocalizedName();
        return s == null || s.isEmpty() ? f.getFluid().getName() : com.valier.tweaks.wiki.WikiExport.plain(s);
    }

    private static String name(ItemStack s) {
        String k = net.minecraft.item.Item.getIdFromItem(s.getItem()) + ":" + s.getItemDamage() + (s.hasTagCompound() ? s.getTagCompound().hashCode() : "");
        return NAMES.computeIfAbsent(k, q -> {
            try {
                return com.valier.tweaks.wiki.WikiExport.plain(s.getDisplayName());
            } catch (RuntimeException e) {
                return "?";
            }
        });
    }
}
