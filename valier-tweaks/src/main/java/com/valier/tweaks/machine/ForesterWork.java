package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import cpw.mods.fml.common.registry.GameRegistry;
import forestry.api.fuels.FuelManager;
import forestry.api.fuels.MoistenerFuel;
import forestry.api.recipes.ICarpenterRecipe;
import forestry.api.recipes.IDescriptiveRecipe;
import forestry.api.recipes.IFabricatorRecipe;
import forestry.api.recipes.IFabricatorSmeltingRecipe;
import forestry.api.recipes.IFermenterRecipe;
import forestry.api.recipes.IMoistenerRecipe;
import forestry.api.recipes.ISqueezerRecipe;
import forestry.api.recipes.IStillRecipe;
import forestry.api.recipes.IVariableFermentable;
import forestry.api.recipes.RecipeManagers;

/**
 * 2.27.0, the Arcane Forester's Bench: Forestry's Carpenter, Thermionic Fabricator, Squeezer, Still, Fermenter and Moistener
 * in one. Sand and glass melt in it by themselves, saplings ferment without fertilizer, and it needs no darkness.
 */
final class ForesterWork extends BookWork {

    static final int CARPENTER = 0, FABRICATOR = 1, SQUEEZER = 2, STILL = 3, FERMENTER = 4, MOISTENER = 5;
    /** RF their machines use for a unit of recipe time, and for one of a thing that has no time of its own. */
    private static final double WOOD = 204, PRESS = 200, GLASS = 200, FERMENT = 4200 / 56.0, DAMP = 1;

    private List<IFabricatorSmeltingRecipe> smelts;

    ForesterWork() {
        super(6);
    }

    /** Forestry's Thermionic Fabricator, or its Carpenter. */
    static ItemStack donor(boolean glass) {
        net.minecraft.item.Item i = GameRegistry.findItem("Forestry", glass ? "factory2" : "factory");
        return i == null ? null : new ItemStack(i, 1, glass ? 0 : 1);
    }

    @Override
    boolean picks(int mode) {
        return mode == CARPENTER || mode == FABRICATOR;
    }

    private static double eu(double rf) {
        return Math.max(1, rf / 4 * CHEAP);
    }

    @Override
    Collection<Row> read(int mode) {
        List<Row> l = new ArrayList<>();
        switch (mode) {
            case CARPENTER:
                for (ICarpenterRecipe q : RecipeManagers.carpenterManager.recipes()) {
                    IDescriptiveRecipe g = q.getCraftingGridRecipe();
                    Row r = new Row().give(g.getRecipeOutput(), 10_000);
                    r.in = fluid(q.getFluidResource(), 1);
                    r.eu = eu(WOOD * Math.max(1, q.getPackagingTime()));
                    r.keeps = g.preserveNBT();
                    if (q.getBox() != null && !grid(r, q.getBox())) continue;
                    if (grid(r, g.getIngredients())) l.add(r);
                }
                break;
            case FABRICATOR:
                for (IFabricatorRecipe q : RecipeManagers.fabricatorManager.recipes()) {
                    Row r = new Row().give(q.getRecipeOutput(), 10_000);
                    r.in = fluid(q.getLiquid(), 1);
                    r.eu = eu(GLASS);
                    r.keeps = q.preservesNbt();
                    if (grid(r, q.getIngredients())) l.add(r); // a wax cast is not worn out
                }
                break;
            case SQUEEZER:
                for (ISqueezerRecipe q : RecipeManagers.squeezerManager.recipes()) {
                    Row r = new Row().give(q.getRemnants(), Math.round(10_000 * q.getRemnantsChance()));
                    r.to = fluid(q.getFluidOutput(), 1);
                    r.eu = eu(PRESS * Math.max(1, q.getProcessingTime()));
                    boolean ok = true;
                    for (ItemStack s : q.getResources()) if (s != null) for (int i = 0; i < s.stackSize && ok; i++) ok = grid(r, s);
                    if (ok) l.add(r);
                }
                break;
            case STILL:
                for (IStillRecipe q : RecipeManagers.stillManager.recipes()) {
                    // a hundred of their units at once, so that every one is whole
                    Row r = new Row();
                    r.in = fluid(q.getInput(), 100);
                    r.to = fluid(q.getOutput(), 100);
                    r.eu = eu(PRESS * q.getCyclesPerUnit());
                    l.add(r);
                }
                break;
            case FERMENTER:
                for (IFermenterRecipe q : RecipeManagers.fermenterManager.recipes()) {
                    ItemStack one = q.getResource();
                    if (one == null || q.getFluidResource() == null || q.getOutput() == null) continue;
                    Row r = new Row().need(1, one);
                    r.in = new FluidStack(q.getFluidResource().getFluid(), q.getFermentationValue());
                    r.to = new FluidStack(q.getOutput(), Math.max(1, Math.round(q.getFermentationValue() * q.getModifier())));
                    r.eu = eu(FERMENT * q.getFermentationValue());
                    l.add(r);
                }
                break;
            default:
                Damp.read(l);
        }
        return l;
    }

    /** A sapling with more sap ferments to more, as in their Fermenter. */
    @Override
    Row fit(TileSoloMachine m, Row r) {
        if (Math.floorMod(m.mode, 6) != FERMENTER || r.any.isEmpty()) return r;
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack s = m.slots[i];
            if (s == null || !(s.getItem() instanceof IVariableFermentable) || !is(r.any.get(0), s)) continue;
            double by = ((IVariableFermentable) s.getItem()).getFermentationModifier(s);
            if (by <= 0 || by == 1) return r;
            ItemStack one = s.copy();
            one.stackSize = 1;
            Row q = new Row().need(1, one);
            q.in = new FluidStack(r.in, Math.max(1, (int) Math.round(r.in.amount * by)));
            q.to = new FluidStack(r.to, Math.max(1, (int) Math.round(r.to.amount * by)));
            q.eu = r.eu * by;
            return q;
        }
        return r;
    }

    /** Wheat rots to mulch while it keeps the other thing damp: a wheat lasts for the sum of its stages. */
    private static final class Damp {

        static void read(List<Row> l) {
            Map<ItemStack, MoistenerFuel> stages = FuelManager.moistenerResource;
            for (MoistenerFuel first : stages.values()) if (first.stage == 0 && first.item != null) {
                ItemStack end = first.item;
                int lasts = 0;
                for (int i = 0; i < 8; i++) {
                    MoistenerFuel next = null;
                    for (MoistenerFuel f : stages.values()) if (f.item != null && f.product != null && f.item.isItemEqual(end)) next = f;
                    if (next == null) break;
                    lasts += next.moistenerValue;
                    end = next.product;
                }
                if (lasts <= 0) continue;
                ItemStack mulch = end.copy();
                mulch.stackSize = 1;
                Row plain = new Row().need(1, first.item).give(mulch, 10_000);
                plain.in = FluidRegistry.getFluidStack("water", Math.max(1, lasts / 4));
                plain.eu = eu(DAMP * lasts);
                l.add(plain);
                for (IMoistenerRecipe q : RecipeManagers.moistenerManager.recipes()) {
                    if (q.getResource() == null || q.getProduct() == null) continue;
                    int wheat = Math.max(1, (int) Math.ceil(q.getTimePerItem() / (double) lasts));
                    ItemStack rest = mulch.copy();
                    rest.stackSize = wheat;
                    Row r = new Row().need(1, q.getResource()).need(wheat, first.item).give(q.getProduct(), 10_000).give(rest, 10_000);
                    r.in = FluidRegistry.getFluidStack("water", Math.max(1, q.getTimePerItem() / 4));
                    r.eu = eu(DAMP * q.getTimePerItem());
                    l.add(r);
                }
            }
        }
    }

    // ---- glass ---------------------------------------------------------------------------------------------------------------

    private List<IFabricatorSmeltingRecipe> smelts() {
        if (smelts != null) return smelts;
        List<IFabricatorSmeltingRecipe> l = new ArrayList<>(RecipeManagers.fabricatorSmeltingManager.recipes());
        if (MachineProfile.loaded()) smelts = l;
        return l;
    }

    @Override
    boolean melts(int mode, ItemStack s) {
        if (mode != FABRICATOR) return false;
        for (IFabricatorSmeltingRecipe q : smelts()) if (is(q.getResource(), s)) return true;
        return false;
    }

    @Override
    boolean melt(TileSoloMachine m, FluidStack want, long has) {
        int tank = -1;
        for (int i = 0; i < m.fluidIn.length; i++) if (m.fluidIn[i] != null && m.fluidIn[i].isFluidEqual(want)) tank = i;
        for (int i = 0; i < m.fluidIn.length && tank < 0; i++) if (m.fluidIn[i] == null) tank = i;
        if (tank < 0) return false;
        boolean did = false;
        for (IFabricatorSmeltingRecipe q : smelts()) if (q.getProduct() != null && q.getProduct().isFluidEqual(want)) for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack s = m.slots[i];
            if (s == null || !is(q.getResource(), s)) continue;
            while (s.stackSize > 0 && has < 8L * want.amount) {
                s.stackSize--;
                has += q.getProduct().amount;
                if (m.fluidIn[tank] == null) m.fluidIn[tank] = q.getProduct().copy();
                else m.fluidIn[tank].amount += q.getProduct().amount;
                did = true;
            }
            if (s.stackSize <= 0) m.slots[i] = null;
        }
        if (did) m.changed = true;
        return did;
    }

    @Override
    String[] pages() {
        return new String[] { "forestry.carpenter", "forestry.fabricator", "forestry.squeezer", "forestry.still", "forestry.fermenter", "forestry.moistener" };
    }
}
