package com.valier.tweaks.machine;

import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;

import gregtech.api.interfaces.ICleanroom;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;

/**
 * {@code valiertweaks selftest allrecipes} (2.25.0, only when asked for): puts what each of GregTech's recipes needs into
 * the machine of ours for its page, and compares what goes in, what comes out, how likely, how long and for how much EU.
 */
public final class AllRecipesTest extends SoloSelfTest {

    private static final ICleanroom CLEAN = new ICleanroom() {

        @Override
        public int getCleanness() {
            return 10_000;
        }

        @Override
        public boolean isValidCleanroom() {
            return true;
        }

        @Override
        public void pollute() {}
    };

    /** Why a recipe didn't run: how many, and the first few. */
    private final Map<String, String[]> bad = new TreeMap<>();
    private int ran, other, skipped;

    private void note(String why, GTRecipe r) {
        String[] s = bad.computeIfAbsent(why, k -> new String[] { "0", "" });
        int n = Integer.parseInt(s[0]);
        s[0] = String.valueOf(n + 1);
        if (n < 3) s[1] += "\n      " + text(r);
    }

    private static String text(GTRecipe r) {
        StringBuilder s = new StringBuilder();
        for (ItemStack i : r.mInputs) if (i != null) s.append(i.stackSize).append(' ').append(name(i)).append(", ");
        for (FluidStack f : r.mFluidInputs) if (f != null) s.append(f.amount).append(" L ").append(f.getFluid().getName()).append(", ");
        s.append("=> ");
        for (ItemStack i : r.mOutputs) if (i != null) s.append(i.stackSize).append(' ').append(name(i)).append(", ");
        for (FluidStack f : r.mFluidOutputs) if (f != null) s.append(f.amount).append(" L ").append(f.getFluid().getName()).append(", ");
        return s + "| " + r.mEUt + " EU/t, " + r.mDuration + " ticks, special " + r.mSpecialValue;
    }

    private static String name(ItemStack i) {
        try {
            return i.getDisplayName();
        } catch (RuntimeException e) {
            return "?";
        }
    }

    @Override
    void tests() {
        made();
        long all = 0;
        for (SteamKind k : SteamKind.ALL) for (int i = 0; i < Math.max(1, k.modes.length); i++) if (SteamRecipes.map(k, i) != null) {
            world.setBlock(bx, y, bz, ModBlocks.steamMachine, k.ordinal(), 3);
            TileSteamMachine m = (TileSteamMachine) world.getTileEntity(bx, y, bz);
            m.length = LongShape.SHAPE.min();
            all += page(k.id + (k.modes.length > 0 ? " " + i : ""), m, SteamRecipes.map(k, i), i);
        }
        for (SoloKind k : SoloKind.ALL) for (int i = 0; i < Math.max(1, k.modes.length); i++)
            if (SoloWork.of(k) == null && !SoloRecipes.crafts(k, i) && SoloRecipes.map(k, i) != null) all += page(k.id + (k.modes.length > 0 ? " " + i : ""), machine(k, bx, bz), SoloRecipes.map(k, i), i);
        for (GrandKind k : GrandKind.ALL) for (int i = 0; i < Math.max(1, k.modes().length); i++) if (SoloWork.of(k) == null && GrandRecipes.map(k, i) != null) {
            MachineShots.grand(world, bx, y, bz, k, 2, false);
            all += page(k.id + (k.modes().length > 0 ? " " + i : ""), (TileRecipeMachine) world.getTileEntity(bx, y, bz), GrandRecipes.map(k, i), i);
        }
        check(all > 50_000, String.format("%,d recipes were tried", all));
    }

    /** GregTech's machines without a counterpart of ours, and the L.E.S.U.: which of them can be made in this pack at all? */
    private static final int[] OPEN = { 12600, 877, 1188, 12071, 12070, 9514, 3015, 3016, 3017, 3018, 15755, 15754, 15760, 15756, 15757, 32019, 15751, 1004, 14001, 14301, 15750, 14201, 9506, 965, 15412, 15413, 15415, 15414, 3013, 29990, 2731, 13115, 9500, 9504, 9513, 9510, 9508, 9509, 9512, 9505, 15311, 13001, 32027, 32028, 14004, 14007, 14012, 14010, 14013, 1033, 15315, 9511, 15314, 16000, 1006, 9507, 963, 15310, 11100 };

    private void made() {
        Map<Integer, String> by = new TreeMap<>();
        for (Map.Entry<String, RecipeMap<?>> e : RecipeMap.ALL_RECIPE_MAPS.entrySet()) for (GTRecipe r : e.getValue().getAllRecipes()) if (r.mEnabled && r.mOutputs != null)
            for (ItemStack o : r.mOutputs) made(by, o, e.getKey() + " at " + r.mEUt + " EU/t");
        for (GTRecipe.RecipeAssemblyLine r : GTRecipe.RecipeAssemblyLine.sAssemblylineRecipes) made(by, r.mOutput, "assembly line at " + r.mEUt + " EU/t");
        for (Object o : net.minecraft.item.crafting.CraftingManager.getInstance().getRecipeList()) made(by, ((net.minecraft.item.crafting.IRecipe) o).getRecipeOutput(), "crafting");
        for (Object o : thaumcraft.api.ThaumcraftApi.getCraftingRecipes()) if (o instanceof thaumcraft.api.crafting.InfusionRecipe && ((thaumcraft.api.crafting.InfusionRecipe) o).getRecipeOutput() instanceof ItemStack)
            made(by, (ItemStack) ((thaumcraft.api.crafting.InfusionRecipe) o).getRecipeOutput(), "infusion");
        for (int id : OPEN) SelfTest.log("MADE " + id + " " + name(new ItemStack(gregtech.api.GregTechAPI.sBlockMachines, 1, id)) + ": " + by.getOrDefault(id, "NOWHERE"));
    }

    private static void made(Map<Integer, String> by, ItemStack s, String how) {
        if (s != null && s.getItem() == net.minecraft.item.Item.getItemFromBlock(gregtech.api.GregTechAPI.sBlockMachines)) by.merge(s.getItemDamage(), how, (a, b) -> a.contains(b) || a.length() > 160 ? a : a + "; " + b);
    }

    private int page(String name, TileRecipeMachine m, RecipeMap<?> map, int mode) {
        bad.clear();
        ran = other = skipped = 0;
        long t = System.nanoTime();
        for (GTRecipe r : map.getAllRecipes()) if (r.mEnabled && !r.mFakeRecipe) try {
            one(m, map, mode, r);
        } catch (RuntimeException e) {
            note("threw " + e, r);
        }
        int n = 0;
        StringBuilder s = new StringBuilder();
        for (Map.Entry<String, String[]> e : bad.entrySet()) {
            n += Integer.parseInt(e.getValue()[0]);
            s.append("\n   ").append(e.getValue()[0]).append(" x ").append(e.getKey()).append(e.getValue()[1]);
        }
        SelfTest.log(String.format("RECIPES %s: %,d as GregTech's or better, %,d GregTech answers with another recipe, %,d not for it, %,d wrong (%.1f s)", name, ran, other, skipped, n, (System.nanoTime() - t) / 1e9) + s);
        check(n == 0, name + " runs every recipe of its page (" + ran + ", " + n + " not)");
        return ran + other + n;
    }

    private void one(TileRecipeMachine m, RecipeMap<?> map, int mode, GTRecipe r) {
        TileSoloMachine solo = m instanceof TileSoloMachine ? (TileSoloMachine) m : null;
        if (r.getMetadataOrDefault(GTRecipeConstants.COMPRESSION_TIER, 0) > 0 || solo == null && r.mEUt > SteamRecipes.VOLTAGE) {
            skipped++;
            return;
        }
        Arrays.fill(m.slots, null);
        Arrays.fill(m.fluidIn, null);
        Arrays.fill(m.fluidOut, null);
        m.job = null;
        m.last = null;
        m.circuit = m.overclock = m.why = 0;
        m.mode = mode;
        if (solo != null) {
            Arrays.fill(solo.filter, null);
            solo.cleanroom = CLEAN;
            int tier = solo.kind() == SoloKind.DEHYDRATOR ? 2 : 1;
            while (tier < ItemVoltageCore.MAX && ItemVoltageCore.volts(tier) < r.mEUt) tier++;
            solo.slots[TileSoloMachine.CORE] = tier < 2 ? null : new ItemStack(ModBlocks.voltageCore, 1, tier);
            if (solo.reach() < r.mEUt) {
                note("needs more than our best core", r);
                return;
            }
        }
        boolean broken = false; // GregTech's canner lists a food that does not exist
        for (ItemStack i : r.mInputs) if (i != null) try {
            broken |= i.getDisplayName().contains(".32767");
        } catch (RuntimeException e) {
            broken = true;
        }
        boolean one = !(m instanceof TileGrandMachine);
        int fluids = 0, made = 0;
        for (FluidStack f : r.mFluidInputs) if (f != null) fluids++;
        for (FluidStack f : r.mFluidOutputs) if (f != null) made++;
        if (broken || one && (fluids > m.fluidIn.length || made > m.fluidOut.length) || solo == null && fluids > 0 && !m.wet() || r.mSpecialItems != null && solo != null && solo.kind() == SoloKind.PRINTER) {
            skipped++;
            return;
        }
        int at = 0;
        for (ItemStack i : r.mInputs) if (i != null) {
            if (circuit(i)) {
                if (m.circuit > 0) note("two circuits", r);
                m.circuit = i.getItemDamage();
                continue;
            }
            for (int left = Math.max(1, i.stackSize); left > 0; at++) {
                if (at >= TileRecipeMachine.IN) {
                    if (solo.kind() == GrandKind.CONDENSER || r.mInputs.length > 4) { // it draws them from a linked barrel; or by the bus: the Prismatic Assembler
                        skipped++;
                        return;
                    }
                    note("more stacks than slots", r);
                    return;
                }
                ItemStack c = i.copy();
                if (c.getItemDamage() == 32767) c.setItemDamage(0);
                c.stackSize = Math.min(left, Math.max(1, i.getMaxStackSize()));
                left -= c.stackSize;
                if (!SteamRecipes.takes(m, c)) note("doesn't take " + (i.hasTagCompound() ? "an item with data" : "an item"), r);
                m.slots[at] = c;
            }
        }
        int tank = 0;
        for (FluidStack f : r.mFluidInputs) if (f != null) {
            if (tank >= m.fluidIn.length || f.amount > m.fluidCap()) {
                note(tank >= m.fluidIn.length ? "more fluids than tanks" : "tank too small", r);
                return;
            }
            if (!SteamRecipes.takes(m, f.getFluid())) note("doesn't take a fluid", r);
            m.fluidIn[tank++] = f.copy();
        }
        ItemStack[] had = new ItemStack[TileRecipeMachine.IN];
        for (int i = 0; i < had.length; i++) had[i] = m.slots[i] == null ? null : m.slots[i].copy();
        TileRecipeMachine.Job j = SteamRecipes.start(m);
        if (j == null) {
            if (m.why == TileSoloMachine.NO_LOW_GRAVITY) skipped++;
            else note("didn't start, status " + m.why, r);
            return;
        }
        GTRecipe did = (GTRecipe) m.last;
        if (did != r) { // the same question to the same page: a player's GregTech machine does this one too
            other++;
            return;
        }
        int p = j.parallel;
        String s = "";
        if (p != 1) s = "ran " + p + " from the inputs of one";
        for (int i = 0; i < r.mOutputs.length; i++) if (r.mOutputs[i] != null && (!ItemStack.areItemStacksEqual(r.mOutputs[i], j.out[i]) || j.chance[i] < r.getOutputChance(i))) s = "item output differs";
        for (int i = 0; i < r.mFluidOutputs.length; i++) if (r.mFluidOutputs[i] != null
            && (!r.mFluidOutputs[i].isFluidStackIdentical(j.fluid[i]) || j.fluidChance[i] < r.getFluidOutputChance(i))) s = "fluid output differs";
        double eu = (double) r.mEUt * map.getAmperage() * Math.max(1, r.mDuration);
        if (solo != null && j.power * j.total > eu * 1.001 + 1) s = "more EU than GregTech's";
        if (j.total > Math.max(1, r.mDuration) * 1.001) s = "slower than GregTech's";
        for (int i = 0; i < r.mInputs.length; i++) if (r.mInputs[i] != null && r.mInputs[i].stackSize == 0 && !circuit(r.mInputs[i])) {
            int left = 0;
            for (int k = 0; k < had.length; k++) if (m.slots[k] != null && m.slots[k].getItem() == r.mInputs[i].getItem()) left += m.slots[k].stackSize;
            if (left == 0) s = "used up a mould";
        }
        int before = 0, after = 0, needs = 0;
        for (int k = 0; k < had.length; k++) {
            before += had[k] == null ? 0 : had[k].stackSize;
            after += m.slots[k] == null ? 0 : m.slots[k].stackSize;
        }
        for (ItemStack i : r.mInputs) if (i != null && !circuit(i)) needs += i.stackSize;
        if (before - after != needs) s = "took other amounts";
        for (FluidStack f : m.fluidIn) if (f != null && f.amount > 0) s = "left some fluid";
        if (s.isEmpty()) ran++;
        else note(s, r);
    }
}
