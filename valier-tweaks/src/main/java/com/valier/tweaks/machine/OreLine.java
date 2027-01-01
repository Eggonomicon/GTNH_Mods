package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;

/**
 * Compose one guaranteed primary stream on scratch stacks. Never spend an uncertain byproduct. 2.24.0: what one feed takes and gives is
 * worked out once, and as many as there is ore, liquid, room and power for are made at once.
 */
final class OreLine extends SoloWork {
    private static final RecipeMap<?>[] MAPS = { RecipeMaps.maceratorRecipes, RecipeMaps.oreWasherRecipes,
        RecipeMaps.thermalCentrifugeRecipes, RecipeMaps.centrifugeRecipes, RecipeMaps.sifterRecipes,
        RecipeMaps.chemicalBathRecipes, RecipeMaps.hammerRecipes, RecipeMaps.simpleWasherRecipes };
    /** What GregTech's ore factory takes for these, at 30 EU a tick an ore. */
    private static final int[] SECONDS = { 30, 15, 10, 20, 17, 32, 1 };
    private static final int[][] ROUTES = {
        {0,1,2,0}, {0,1,0,3}, {0,0,3}, {0,1,4}, {0,5,0,3}, {0,5,2,0}, {6,6,7}
    };

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return s != null && mode >= 0 && mode < ROUTES.length && MAPS[ROUTES[mode][0]].containsInput(s);
    }

    @Override
    boolean takes(Fluid f) {
        if (f == null) return false;
        for (RecipeMap<?> map : MAPS) if (map.containsInput(f)) return true;
        return false;
    }

    @Override
    String[] pages() {
        String[] p = new String[MAPS.length];
        for (int i = 0; i < p.length; i++) p[i] = MAPS[i].unlocalizedName;
        return p;
    }

    @Override
    String note(TileSoloMachine m) {
        if (m.tier() < 4) return "EV core or higher";
        return "One feed, reserve all tailings";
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
        int slot = -1;
        for (int i = 0; i < TileRecipeMachine.IN; i++) if (takes(null, m.mode, m.slots[i])) {
            slot = i;
            break;
        }
        if (slot < 0) return null;
        int[] route = ROUTES[m.mode];
        ItemStack feed = m.slots[slot].copy();
        ItemStack stream = feed;
        FluidStack[] tanks = new FluidStack[m.fluidIn.length];
        for (int i = 0; i < tanks.length; i++) if (m.fluidIn[i] != null) tanks[i] = m.fluidIn[i].copy();
        List<ItemStack> items = new ArrayList<>();
        List<Integer> chances = new ArrayList<>();
        List<FluidStack> liquids = new ArrayList<>();
        List<Integer> odds = new ArrayList<>();
        int peak = 1;
        double energy = 0;
        for (int i = 0; i < route.length; i++) {
            RecipeMap<?> map = MAPS[route[i]];
            List<FluidStack> available = new ArrayList<>();
            for (FluidStack tank : tanks) if (tank != null && tank.amount > 0) available.add(tank);
            FluidStack[] fluids = available.toArray(new FluidStack[0]);
            ItemStack[] inputs = m.circuit > 0 ? new ItemStack[] {stream, SteamRecipes.circuit(m.circuit)} : new ItemStack[] {stream};
            GTRecipe recipe = SteamRecipes.find(map, inputs, fluids, m.volts(), null);
            if (recipe == null || !recipe.mEnabled || recipe.mFakeRecipe || recipe.mOutputs.length == 0
                || recipe.mOutputs[0] == null || recipe.mEUt < 0 || recipe.mEUt > m.volts()) return null;
            m.why = SoloRecipes.refuses(m, recipe);
            if (m.why != 0 || SoloRecipes.clean(m, recipe) < 10000) return null;
            int parallel = (int) recipe.maxParallelCalculatedByInputs(i == 0 ? 1 : 16, fluids, inputs);
            if (parallel < 1 || parallel > 16) return null;
            int old = stream.stackSize;
            int circuitSize = inputs.length > 1 ? inputs[1].stackSize : 0;
            recipe.consumeInput(parallel, fluids, inputs);
            if (stream.stackSize >= old || stream.stackSize < 0 || inputs.length > 1 && inputs[1].stackSize != circuitSize) return null;
            if (i > 0 && stream.stackSize > 0) {
                items.add(stream.copy());
                chances.add(10000);
            }
            int next = i + 1 < route.length ? 1 : 0;
            if (next == 1) {
                if (recipe.getOutputChance(0) < 10000) return null;
                stream = recipe.mOutputs[0].copy();
                if (stream.stackSize <= 0 || stream.stackSize > 64 / parallel) return null;
                stream.stackSize *= parallel;
            }
            for (int j = next; j < recipe.mOutputs.length; j++) {
                ItemStack item = recipe.mOutputs[j];
                if (item == null || item.stackSize <= 0) continue;
                if (item.stackSize > 64 || items.size() + parallel > 32) return null;
                for (int n = 0; n < parallel; n++) {
                    // Slot zero is the primary in TileRecipeMachine.finish, other slots may get a bonus.
                    int at = j == 0 ? n : items.size();
                    items.add(at, item.copy());
                    chances.add(at, recipe.getOutputChance(j));
                }
            }
            for (int j = 0; j < recipe.mFluidOutputs.length; j++) {
                FluidStack fluid = recipe.mFluidOutputs[j];
                if (fluid == null || fluid.amount <= 0) continue;
                if (liquids.size() + parallel > m.fluidOut.length) return null;
                for (int n = 0; n < parallel; n++) {
                    liquids.add(fluid.copy());
                    odds.add(recipe.getFluidOutputChance(j));
                }
            }
            long power = Math.max(1L, recipe.mEUt) * Math.max(1L, map.getAmperage());
            if (power > m.volts() || power > Integer.MAX_VALUE || recipe.mDuration < 1) return null;
            peak = Math.max(peak, (int) power);
            energy += power * (double) recipe.mDuration * parallel;
        }
        if (items.isEmpty() || items.size() > 32 || energy / peak > Integer.MAX_VALUE) return null;
        int each = m.slots[slot].stackSize - feed.stackSize, have = 0;
        if (each < 1) return null;
        for (int i = 0; i < TileRecipeMachine.IN; i++) if (same(m.slots[slot], m.slots[i])) have += m.slots[i].stackSize;
        int p = have / each;
        for (int i = 0; i < tanks.length; i++) if (tanks[i] != null && m.fluidIn[i].amount > tanks[i].amount) p = Math.min(p, m.fluidIn[i].amount / (m.fluidIn[i].amount - tanks[i].amount));
        // The steps' own EU, but never more than half of what GregTech's ore factory takes for the same route
        double one = Math.min(energy * m.power(), each * SECONDS[m.mode] * 300.0), rate = m.amps() * (double) m.volts();
        p = Math.min(p, Math.max(m.parallel(), (int) Math.ceil(TileSoloMachine.BATCH * rate / one)));
        ItemStack[] out = items.toArray(new ItemStack[0]);
        FluidStack[] wet = liquids.toArray(new FluidStack[0]);
        int over = 0;
        while (p > 0 && !m.fits(out, wet, p)) {
            over = p;
            p = p * 3 / 4;
        }
        for (int i = 0; i < 4 && p > 0 && over - p > 1; i++) { // and closer to what there is room for
            int mid = (p + over) / 2;
            if (m.fits(out, wet, mid)) p = mid;
            else over = mid;
        }
        if (p < 1) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        int[] rates = chances.stream().mapToInt(Integer::intValue).toArray();
        int[] fluidRates = odds.stream().mapToInt(Integer::intValue).toArray();
        TileRecipeMachine.Job job = GrandWork.parts(m, items, rates, liquids, fluidRates, p, 0, peak, Math.ceil(energy / peak));
        job.total = Math.max(5, p * one / rate); // all its amps go into speed
        job.power = p * one / job.total;
        ItemStack like = m.slots[slot].copy();
        int left = p * each;
        for (int i = 0; i < TileRecipeMachine.IN && left > 0; i++) if (same(like, m.slots[i])) {
            int go = Math.min(left, m.slots[i].stackSize);
            left -= go;
            if ((m.slots[i].stackSize -= go) <= 0) m.slots[i] = null;
        }
        for (int i = 0; i < tanks.length; i++) if (tanks[i] != null) {
            int used = (m.fluidIn[i].amount - tanks[i].amount) * p;
            if (used > 0 && (m.fluidIn[i].amount -= used) <= 0) m.fluidIn[i] = null;
        }
        m.saveSoon();
        return job;
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return b != null && a.isItemEqual(b) && ItemStack.areItemStackTagsEqual(a, b);
    }
}
