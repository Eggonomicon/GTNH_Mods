package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import cpw.mods.fml.common.registry.GameRegistry;
import crazypants.enderio.machine.alloy.AlloyRecipeManager;
import crazypants.enderio.machine.crusher.CrusherRecipeManager;
import crazypants.enderio.machine.recipe.IRecipe;
import crazypants.enderio.machine.recipe.RecipeBonusType;
import crazypants.enderio.machine.recipe.RecipeInput;
import crazypants.enderio.machine.recipe.RecipeOutput;
import crazypants.enderio.machine.slicensplice.SliceAndSpliceRecipeManager;
import crazypants.enderio.machine.vat.VatRecipeManager;

/**
 * 2.27.0, the Arcane Splice Bench: EnderIO's Slice'N'Splice, Alloy Smelter, SAG Mill and Vat in one. It wears out no axe and
 * no shears, and the mill grinds as if every one of its best balls were in it at once.
 */
final class SpliceWork extends BookWork {

    static final int SPLICE = 0, ALLOY = 1, SAG = 2, VAT = 3;
    /** More than the best of the mill's balls each do: yield, chance, and their share of its power. */
    static final double YIELD = 1.8, CHANCE = 2, GRIND = .3;

    SpliceWork() {
        super(4);
    }

    static ItemStack donor(String block) {
        net.minecraft.item.Item i = GameRegistry.findItem("EnderIO", block);
        return i == null ? null : new ItemStack(i);
    }

    /** What EnderIO's own test of an ingredient lets through. */
    static ItemStack[] any(RecipeInput q) {
        ItemStack s = q.getInput();
        if (s == null || s.getItem() == null) return new ItemStack[0];
        List<ItemStack> l = new ArrayList<>();
        ItemStack[] more = q.getEquivelentInputs();
        if (more != null) for (ItemStack e : more) if (e != null && e.getItem() != null) l.add(e);
        ItemStack other = new ItemStack(s.getItem(), 1, s.getItemDamage() == 11 ? 12 : 11);
        if (l.isEmpty()) l.add(s.getHasSubtypes() && q.isInput(other) || !s.getHasSubtypes() && q.isInput(other) ? new ItemStack(s.getItem(), 1, OreDictionary.WILDCARD_VALUE) : new ItemStack(s.getItem(), 1, s.getItemDamage()));
        return l.toArray(new ItemStack[0]);
    }

    @Override
    Collection<Row> read(int mode) {
        List<Row> l = new ArrayList<>();
        List<?> from = mode == SPLICE ? SliceAndSpliceRecipeManager.getInstance().getRecipes() : mode == ALLOY ? AlloyRecipeManager.getInstance().getRecipes()
            : mode == SAG ? CrusherRecipeManager.getInstance().getRecipes() : VatRecipeManager.getInstance().getRecipes();
        for (Object o : from) {
            IRecipe q = (IRecipe) o;
            if (!q.isValid()) continue;
            if (mode == VAT) {
                vat(l, q);
                continue;
            }
            Row r = new Row();
            r.eu = Math.max(1, q.getEnergyRequired() / 4.0 * (mode == SAG ? GRIND : CHEAP));
            boolean ok = true;
            for (RecipeInput i : q.getInputs()) {
                ItemStack[] any = i.isFluid() ? null : any(i);
                if (any == null) r.in = fluid(i.getFluidInput(), 1);
                else if (any.length == 0) ok = false;
                else r.need(Math.max(1, i.getInput().stackSize), any);
            }
            boolean multiply = mode == SAG && q.getBonusType() == RecipeBonusType.MULTIPLY_OUTPUT;
            for (RecipeOutput p : q.getOutputs()) {
                if (p.isFluid()) {
                    r.to = fluid(p.getFluidOutput(), 1);
                    continue;
                }
                double chance = p.getChance() * (mode == SAG && q.getBonusType() != RecipeBonusType.NONE && p.getChance() < 1 ? CHANCE : 1), all = Math.min(1, chance) * (multiply ? YIELD : 1);
                r.give(p.getOutput(), (int) Math.round(10_000 * Math.min(1, all)));
                if (all > 1) r.give(p.getOutput(), (int) Math.round(10_000 * (all - 1)));
            }
            if (ok) l.add(r);
        }
        return l;
    }

    /** One row for each pair of what goes into its two places: those set how much of the fluids it is. */
    private static void vat(List<Row> l, IRecipe q) {
        List<RecipeInput> first = new ArrayList<>(), second = new ArrayList<>(), fluids = new ArrayList<>();
        for (RecipeInput i : q.getInputs()) (i.isFluid() ? fluids : i.getSlotNumber() == 1 ? second : first).add(i);
        if (second.isEmpty()) second.add(null);
        for (RecipeInput a : first) for (RecipeInput b : second) for (RecipeInput f : fluids) for (RecipeOutput p : q.getOutputs()) if (p.isFluid()) {
            ItemStack[] x = any(a), y = b == null ? null : any(b);
            if (x.length == 0 || y != null && y.length == 0) continue;
            double many = a.getMulitplier() * (b == null ? 1 : b.getMulitplier());
            Row r = new Row().need(Math.max(1, a.getInput().stackSize), x);
            if (y != null) r.need(Math.max(1, b.getInput().stackSize), y);
            r.in = new net.minecraftforge.fluids.FluidStack(f.getFluidInput().getFluid(), (int) Math.max(1, Math.round(1000 * many)));
            r.to = new net.minecraftforge.fluids.FluidStack(p.getFluidOutput().getFluid(), (int) Math.max(1, Math.round(1000 * many * f.getMulitplier())));
            r.eu = Math.max(1, q.getEnergyRequired() / 4.0 * CHEAP);
            l.add(r);
        }
    }

    @Override
    String[] pages() {
        return new String[] { "EnderIOSliceAndSplice", "EnderIOAlloySmelter", "EnderIOSagMill", "EnderIOVat" };
    }
}
