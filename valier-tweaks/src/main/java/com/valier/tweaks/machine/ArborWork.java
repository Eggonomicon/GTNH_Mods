package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.recipe.RecipeMaps;
import gregtech.common.tileentities.machines.multi.MTETreeFarm;
import gregtech.common.tileentities.machines.multi.MTETreeFarm.Mode;

/** GregTech's Tree Growth Simulator without its tools: a third more than its best, for a fifth less EU a tick. The sapling stays. */
final class ArborWork extends SoloWork {
    private static final int WATER = 1000;

    private static boolean meal(ItemStack s) {
        return s != null && s.getItem() == Items.dye && s.getItemDamage() == 15 && !s.hasTagCompound() && s.stackSize > 0;
    }

    private static String exactKey(ItemStack s) {
        if (s == null || s.getItem() == null || s.stackSize < 1 || s.hasTagCompound()
            || s.getItemDamage() < 0 || s.getItemDamage() >= 32767) return null;
        String id = Item.itemRegistry.getNameForObject(s.getItem());
        if (id == null || id.isEmpty() || "Forestry:sapling".equalsIgnoreCase(id)) return null;
        return id + ":" + s.getItemDamage();
    }

    private static EnumMap<Mode, ItemStack> tree(ItemStack s) {
        String key = exactKey(s);
        if (key == null) return null;
        EnumMap<Mode, ItemStack> row = MTETreeFarm.treeProductsMap.get(key);
        return row == null || row.get(Mode.LOG) == null ? null : row;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return meal(s) || tree(s) != null;
    }

    @Override
    boolean takes(Fluid f) {
        return f == FluidRegistry.WATER;
    }

    @Override
    String[] pages() {
        // The GT page lists species and products only. This controller has its own costs and yields.
        return new String[] { RecipeMaps.treeGrowthSimulatorFakeRecipes.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine m) {
        return m.tier() < 4 ? "EV core or higher" : "One sapling + bone meal + 1 B water";
    }

    private static boolean water(FluidStack f) {
        return f != null && f.getFluid() == FluidRegistry.WATER && f.tag == null && f.amount > 0;
    }

    /** GregTech's multiplier for a voltage tier. */
    static int multiplier(int tier) {
        return 2 * tier * tier - 2 * tier + 5;
    }

    /** What a unit gives: GregTech's with its best tools (four times the plain ones), which none wear out here. */
    private static final int[] EACH = { 20, 8, 4, 15 };
    private static final Mode[] MODES = { Mode.LOG, Mode.LEAVES, Mode.FRUIT, Mode.SAPLING };
    private static final double BETTER = 1.3;

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        if (m.tier() < 4) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        ItemStack stock = null;
        int feed = -1;
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack s = m.slots[i];
            if (s == null) continue;
            if (meal(s)) {
                if (feed < 0) feed = i;
            } else if (stock == null) stock = s;
            else if (!TileMachine.same(stock, s)) {
                m.why = TileSoloMachine.LACKS;
                return null;
            }
        }
        if (stock == null && feed < 0) return null;
        EnumMap<Mode, ItemStack> row = tree(stock);
        if (row == null || feed < 0) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        int left = WATER;
        for (FluidStack f : m.fluidIn) if (water(f)) left -= Math.min(left, f.amount);
        if (left != 0) {
            m.why = TileSoloMachine.NO_WATER;
            return null;
        }
        // as many units as the output slots hold, in the time those take: GregTech makes multiplier(tier) in 100 ticks
        int most = (int) (BETTER * multiplier(m.tier())), units = 0, kinds = m.mode == 1 ? 4 : 3;
        for (int u = most; u > 0 && units == 0; u--) {
            int stacks = 0;
            for (int k = 0; k < kinds; k++) if (row.get(MODES[k]) != null) stacks += (EACH[k] * u * row.get(MODES[k]).stackSize + 63) / 64;
            if (stacks <= TileRecipeMachine.OUT + TileRecipeMachine.HOLD - 1) units = u;
        }
        if (units == 0) units = 1;
        List<ItemStack> out = new ArrayList<>();
        for (int k = 0; k < kinds; k++) if (row.get(MODES[k]) != null) out.add(GrandWork.times(row.get(MODES[k]), EACH[k] * units * row.get(MODES[k]).stackSize));
        TileRecipeMachine.Job j = job(m, out, 1, 1, 1);
        if (!m.fits(j.out, null, 1)) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        j.total = Math.max(5, 100.0 * units / most);
        j.power = .8 * ItemVoltageCore.volts(m.tier()) * 15 / 16;
        if (--m.slots[feed].stackSize == 0) m.slots[feed] = null;
        left = WATER;
        for (int i = 0; i < m.fluidIn.length && left > 0; i++) {
            FluidStack f = m.fluidIn[i];
            if (!water(f)) continue;
            int take = Math.min(left, f.amount);
            left -= take;
            f.amount -= take;
            if (f.amount == 0) m.fluidIn[i] = null;
        }
        m.saveSoon();
        return j;
    }
}
