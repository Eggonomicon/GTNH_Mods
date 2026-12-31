package com.valier.tweaks.machine;

import java.io.File;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.SelfTest;

/**
 * {@code valiertweaks selftest modrecipes}: other mods' own recipe lists to logs/recipes/mod_*.txt, whatever their classes: to
 * see what this pack leaves in them before one of our machines takes them over.
 */
public final class ModRecipeDump {

    private static final String[][] LISTS = { { "witchery_distillery", "com.emoniph.witchery.crafting.DistilleryRecipes", "instance()", "recipes" },
        { "witchery_kettle", "com.emoniph.witchery.crafting.KettleRecipes", "instance()", "recipes" },
        { "witchery_spinning", "com.emoniph.witchery.crafting.SpinningRecipes", "instance()", "recipes" },
        { "witchery_cauldron", "com.emoniph.witchery.brewing.WitcheryBrewRegistry", "INSTANCE", "getRecipes()" },
        { "witchery_cauldron_ingredients", "com.emoniph.witchery.brewing.WitcheryBrewRegistry", "INSTANCE", "ingredients" },
        { "witchery_rites", "com.emoniph.witchery.ritual.RiteRegistry", "instance()", "rituals" },
        { "thaumcraft", "thaumcraft.api.ThaumcraftApi", "getCraftingRecipes()" },
        { "blood_altar", "WayofTime.alchemicalWizardry.api.altarRecipeRegistry.AltarRecipeRegistry", "altarRecipes" },
        { "blood_alchemy", "WayofTime.alchemicalWizardry.api.alchemy.AlchemyRecipeRegistry", "recipes" },
        { "blood_binding", "WayofTime.alchemicalWizardry.api.bindingRegistry.BindingRegistry", "bindingRecipes" },
        { "botania_pool", "vazkii.botania.api.BotaniaAPI", "manaInfusionRecipes" }, { "botania_petals", "vazkii.botania.api.BotaniaAPI", "petalRecipes" },
        { "botania_runes", "vazkii.botania.api.BotaniaAPI", "runeAltarRecipes" }, { "botania_elven", "vazkii.botania.api.BotaniaAPI", "elvenTradeRecipes" },
        { "botania_daisy", "vazkii.botania.api.BotaniaAPI", "pureDaisyRecipes" }, { "botania_brews", "vazkii.botania.api.BotaniaAPI", "brewRecipes" },
        { "forestry_fabricator", "forestry.api.recipes.RecipeManagers", "fabricatorManager", "recipes()" },
        { "forestry_fabricator_smelting", "forestry.api.recipes.RecipeManagers", "fabricatorSmeltingManager", "recipes()" },
        { "forestry_carpenter", "forestry.api.recipes.RecipeManagers", "carpenterManager", "recipes()" },
        { "forestry_squeezer", "forestry.api.recipes.RecipeManagers", "squeezerManager", "recipes()" },
        { "forestry_still", "forestry.api.recipes.RecipeManagers", "stillManager", "recipes()" },
        { "forestry_fermenter", "forestry.api.recipes.RecipeManagers", "fermenterManager", "recipes()" },
        { "forestry_moistener", "forestry.api.recipes.RecipeManagers", "moistenerManager", "recipes()" },
        { "forestry_centrifuge", "forestry.api.recipes.RecipeManagers", "centrifugeManager", "recipes()" },
        { "enderio_slice", "crazypants.enderio.machine.slicensplice.SliceAndSpliceRecipeManager", "getInstance()", "getRecipes()" },
        { "enderio_vat", "crazypants.enderio.machine.vat.VatRecipeManager", "getInstance()", "getRecipes()" },
        { "enderio_alloy", "crazypants.enderio.machine.alloy.AlloyRecipeManager", "getInstance()", "getRecipes()" },
        { "enderio_sag", "crazypants.enderio.machine.crusher.CrusherRecipeManager", "getInstance()", "getRecipes()" },
        { "enderio_machines", "crazypants.enderio.machine.MachineRecipeRegistry", "instance", "machineRecipes" } };

    private ModRecipeDump() {}

    public static void run() {
        File dir = new File("logs/recipes");
        dir.mkdirs();
        int lists = 0;
        for (String[] l : LISTS) try {
            Object o = null;
            Class<?> c = Class.forName(l[1]);
            for (int i = 2; i < l.length; i++) {
                o = get(c, o, l[i]);
                if (o == null) break;
                c = o.getClass();
            }
            Collection<?> all = o instanceof Map ? ((Map<?, ?>) o).entrySet() : (Collection<?>) o;
            if (all == null) throw new IllegalStateException("no list");
            try (PrintWriter w = new PrintWriter(new File(dir, "mod_" + l[0] + ".txt"), "UTF-8")) {
                for (Object r : all) w.println(say(r, 0));
            }
            SelfTest.log("MODRECIPES " + l[0] + " " + all.size());
            lists++;
        } catch (Throwable e) {
            SelfTest.log("MODRECIPES " + l[0] + " failed: " + e);
        }
        SelfTest.check(lists > 10, lists + " lists written");
        SelfTest.summary();
    }

    private static Object get(Class<?> c, Object on, String name) throws Exception {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) try {
            if (name.endsWith("()")) {
                Method m = k.getDeclaredMethod(name.substring(0, name.length() - 2));
                m.setAccessible(true);
                return m.invoke(on);
            }
            Field f = k.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(on);
        } catch (NoSuchMethodException | NoSuchFieldException e) {}
        throw new NoSuchFieldException(name + " in " + c);
    }

    private static String say(Object o, int deep) {
        if (o == null) return "-";
        if (o instanceof ItemStack) {
            ItemStack s = (ItemStack) o;
            String n;
            try {
                n = s.getDisplayName();
            } catch (RuntimeException e) {
                n = "?";
            }
            return s.stackSize + " " + n + " <" + Item.itemRegistry.getNameForObject(s.getItem()) + "@" + s.getItemDamage() + (s.hasTagCompound() ? "+" : "") + ">";
        }
        if (o instanceof FluidStack) return ((FluidStack) o).amount + " mB " + ((FluidStack) o).getFluid().getName();
        if (o instanceof Fluid) return ((Fluid) o).getName();
        if (o instanceof Item) return "item " + Item.itemRegistry.getNameForObject(o);
        if (o instanceof Block) return "block " + Block.blockRegistry.getNameForObject(o);
        if (o instanceof String || o instanceof Number || o instanceof Boolean || o instanceof Enum) return o.toString();
        if (o instanceof Class) return ((Class<?>) o).getSimpleName();
        if (deep > 5) return "..";
        StringBuilder b = new StringBuilder();
        if (o.getClass().isArray()) {
            b.append('[');
            for (int i = 0; i < java.lang.reflect.Array.getLength(o); i++) b.append(i > 0 ? ", " : "").append(say(java.lang.reflect.Array.get(o, i), deep + 1));
            return b.append(']').toString();
        }
        if (o instanceof Collection) {
            b.append('(');
            int n = 0;
            for (Object q : (Collection<?>) o) {
                if (n++ > 0) b.append(" / ");
                if (n > 12) return b.append(((Collection<?>) o).size()).append(" in all)").toString();
                b.append(say(q, deep + 1));
            }
            return b.append(')').toString();
        }
        if (o instanceof Map) {
            b.append('{');
            for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) b.append(say(e.getKey(), deep + 1)).append('=').append(say(e.getValue(), deep + 1)).append("; ");
            return b.append('}').toString();
        }
        if (o instanceof Map.Entry) return say(((Map.Entry<?, ?>) o).getKey(), deep) + " => " + say(((Map.Entry<?, ?>) o).getValue(), deep);
        if (o.getClass().getName().equals("thaumcraft.api.aspects.Aspect")) try {
            return String.valueOf(get(o.getClass(), o, "tag"));
        } catch (Exception e) {
            return "?";
        }
        b.append(o.getClass().getSimpleName()).append('{');
        for (Class<?> k = o.getClass(); k != null && k != Object.class; k = k.getSuperclass()) for (Field f : k.getDeclaredFields()) if (!Modifier.isStatic(f.getModifiers())) try {
            f.setAccessible(true);
            b.append(f.getName()).append('=').append(say(f.get(o), deep + 1)).append("; ");
        } catch (Exception e) {
            b.append(f.getName()).append("=?; ");
        }
        return b.append('}').toString();
    }
}
