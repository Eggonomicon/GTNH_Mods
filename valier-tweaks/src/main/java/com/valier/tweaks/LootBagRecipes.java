package com.valier.tweaks;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.TreeSet;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagList;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * 2.13.0: an Enhanced Loot Bag upgrades to its enchanted version with only a Fortune III book: the GTNH core mod's
 * recipes (the bag, the book and a part: a motor, resin, a Thaumcraft or Forestry item...) are taken out, and the bag
 * and the book make it on a crafting table (the core mod's own book matcher) and in an LV assembler. The enchanted bag
 * is the same as before.
 */
public final class LootBagRecipes {

    /** The bag ids whose old recipe was taken out, and the enchanted bags our recipes make. */
    public static final TreeSet<Integer> REMOVED = new TreeSet<>();
    public static final List<ItemStack> MADE = new ArrayList<>();

    private LootBagRecipes() {}

    public static Item bag() {
        return (Item) Item.itemRegistry.getObject("enhancedlootbags:lootbag");
    }

    /** Whether a stack is an enchanted loot bag (Fortune III on it). */
    public static boolean enchantedBag(ItemStack s) {
        if (s == null || s.getItem() != bag() || !s.hasTagCompound() || !s.getTagCompound()
            .hasKey("ench", 9)) return false;
        NBTTagList l = s.getTagCompound()
            .getTagList("ench", 10);
        for (int i = 0; i < l.tagCount(); i++) if (l.getCompoundTagAt(i)
            .getShort("id") == Enchantment.fortune.effectId) return true;
        return false;
    }

    /** A Fortune III enchanted book, as the enchanting table and the anvil make it. */
    public static ItemStack fortuneBook() {
        return Items.enchanted_book.getEnchantedItemStack(new EnchantmentData(Enchantment.fortune, 3));
    }

    /** Takes the old recipes out and adds ours; after every mod's postInit (the core mod adds its in its own). */
    public static void register() {
        Item bag = bag();
        if (bag == null || !TweaksConfig.lootBagFortuneOnly) return;
        List<ItemStack> outs = new ArrayList<>();
        for (Iterator<?> it = CraftingManager.getInstance()
            .getRecipeList()
            .iterator(); it.hasNext();) {
            IRecipe r = (IRecipe) it.next();
            ItemStack out = r.getRecipeOutput();
            if (!enchantedBag(out)) continue;
            it.remove();
            if (REMOVED.add(out.getItemDamage())) outs.add(out.copy());
        }
        Object matcher = matcher();
        for (ItemStack out : outs) {
            ItemStack in = new ItemStack(bag, 1, out.getItemDamage());
            try {
                if (matcher == null) throw new IllegalStateException("no book matcher");
                GameRegistry.addRecipe((IRecipe) Class.forName("com.dreammaster.recipes.ShapelessUniversalRecipe")
                    .getConstructor(ItemStack.class, Object[].class)
                    .newInstance(out.copy(), new Object[] { in, matcher }));
            } catch (Throwable e) {
                ValierTweaks.LOG.warn("Loot bags: couldn't add the crafting recipe for bag " + out.getItemDamage(), e);
                continue;
            }
            if (Loader.isModLoaded("gregtech")) Gt.assembler(out, in);
            MADE.add(out.copy());
        }
        ValierTweaks.LOG.info("Loot bags: " + REMOVED.size() + " enchanted bag recipes now take only the bag and a Fortune III book " + REMOVED);
    }

    /** The core mod's matcher for an enchanted book with Fortune III. */
    static Object matcher() {
        try {
            Object m = Class.forName("com.dreammaster.recipes.CustomItem$EnchantedBookMatcher")
                .getConstructor()
                .newInstance();
            return m.getClass()
                .getMethod("addEnchantment", int.class, int.class)
                .invoke(m, Enchantment.fortune.effectId, 3);
        } catch (Throwable e) {
            return null;
        }
    }

    /** Kept apart so nothing of GregTech's loads without it. */
    static final class Gt {

        static void assembler(ItemStack out, ItemStack in) {
            try {
                gregtech.api.enums.GTValues.RA.stdBuilder()
                    .itemInputs(in, fortuneBook())
                    .itemOutputs(out.copy())
                    .nbtSensitive()
                    .duration(5 * 20)
                    .eut(30)
                    .addTo(gregtech.api.recipe.RecipeMaps.assemblerRecipes);
            } catch (Throwable e) {
                ValierTweaks.LOG.warn("Loot bags: couldn't add the assembler recipe for bag " + out.getItemDamage(), e);
            }
        }
    }
}
