package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.interfaces.IHeatingCoil;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.util.GTRecipe;

/** GT-only worker. The heating bank is excluded from recipe search, matching and payment. */
final class GrandThermal extends SoloWork {
    private final GrandKind kind;
    private final RecipeMap<?> map;
    private final int need;
    private final int floor;

    GrandThermal(GrandKind kind) {
        this.kind = kind;
        map = GrandRecipes.map(kind, 0);
        need = kind == GrandKind.PYRO ? 12 : kind == GrandKind.OIL || kind == GrandKind.INFERNAL ? 16 : kind == GrandKind.RETORT ? 8 : 0;
        floor = kind == GrandKind.PYRO || kind == GrandKind.INFERNAL ? 2 : need > 0 ? 3 : 4;
    }

    private static int heat(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) return 0;
        Block block = Block.getBlockFromItem(stack.getItem());
        if (!(block instanceof IHeatingCoil)) return 0;
        HeatingCoilLevel coil = ((IHeatingCoil) block).getCoilHeat(stack.getItemDamage());
        return coil == null ? 0 : (int) coil.getHeat();
    }

    /** Exactly one bank. Two mixed or partial stacks cannot silently qualify. */
    private int bank(TileSoloMachine m) {
        if (need == 0) return -1;
        int index = -1;
        for (int i = 0; i < TileRecipeMachine.IN; i++) if (heat(m.slots[i]) != 0) {
            if (index >= 0) return -1;
            index = i;
        }
        return index;
    }

    private int gate(TileSoloMachine m, int slot, int requiredTier, int eut, int kelvin) {
        ItemStack stack = slot >= 0 ? m.slots[slot] : null;
        return ThermalLimit.gate(m.tier(), Math.max(floor, requiredTier), m.volts(), eut,
            stack == null ? 0 : stack.stackSize, need, heat(stack), kelvin);
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack stack) {
        return need > 0 && heat(stack) >= 1801 || map.containsInput(stack);
    }

    @Override
    boolean takes(Fluid fluid) {
        return map.containsInput(fluid);
    }

    @Override
    String[] pages() {
        return new String[] { map.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine m) {
        if (m.tier() < floor) return "Core: " + ItemVoltageCore.NAME[floor] + " or higher";
        if (need == 0) return "16 containment coils built in";
        int slot = bank(m);
        if (slot < 0 || m.slots[slot].stackSize < need) return "One stack of " + need + " coils needed";
        if (kind == GrandKind.PYRO) return "12 coils / select a circuit";
        if (kind == GrandKind.OIL) return "16 coils / two feeds + circuit";
        if (kind == GrandKind.RETORT) return "8 coils fitted";
        int kelvin = m.job != null && m.job.extra != null ? m.job.extra.getInteger("Kelvin") : 0;
        int max = ThermalLimit.capacity(heat(m.slots[slot]), m.tier());
        return kelvin == 0 ? "Furnace: " + max + " K" : max + " K, needs " + kelvin + " K";
    }

    @Override
    boolean draws() {
        return true;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        int slot = bank(m);
        m.why = gate(m, slot, floor, 0, 0);
        if (m.why != 0) return null;
        ItemStack[] items = SteamRecipes.items(m);
        if (slot >= 0) {
            int w = 0;
            for (ItemStack stack : items) if (stack != m.slots[slot]) items[w++] = stack;
            if (w != items.length - 1) return null;
            items = java.util.Arrays.copyOf(items, w);
        }
        FluidStack[] fluids = SteamRecipes.fluids(m);
        if (items.length == (m.circuit > 0 ? 1 : 0) && fluids.length == 0) return null;
        GTRecipe r = SteamRecipes.find(map, items, fluids, m.volts(), m.last);
        if (r == null) {
            if (SteamRecipes.find(map, items, fluids, Integer.MAX_VALUE, null) != null) m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        int kelvin = kind == GrandKind.INFERNAL ? Math.max(0, r.mSpecialValue) : 0;
        int retortHeat = kind == GrandKind.RETORT || kind == GrandKind.PYRO || kind == GrandKind.OIL ? heat(m.slots[slot]) : 0;
        m.why = gate(m, slot, floor, r.mEUt, kelvin);
        if (m.why != 0) return null;
        TileGrandMachine g = (TileGrandMachine) m;
        if (kind == GrandKind.INFERNAL) g.spare = Math.max(0, ThermalLimit.capacity(heat(m.slots[slot]), m.tier()) - kelvin);
        TileRecipeMachine.Job job;
        try {
            job = SteamRecipes.run(m, r, map.getAmperage(), items, fluids);
        } finally {
            g.spare = 0;
        }
        if (job != null) {
            job.extra = new NBTTagCompound();
            job.extra.setInteger("Kelvin", kelvin);
            job.extra.setInteger("PlanTier", m.tier());
            if (kind == GrandKind.INFERNAL) job.extra.setInteger("BankHeat", heat(m.slots[slot])); // what its saving was planned with
            if (retortHeat > 0) {
                // Apply the industrial retort's coil discount once. Replacing the bank must not buy it twice.
                int grade = Math.min(14, Math.max(1, (retortHeat - 901) / 900));
                if (kind == GrandKind.PYRO) job.total = Math.max(1, job.total * 2.0 / grade);
                else if (kind == GrandKind.OIL) job.power *= 1 - .10 * Math.min(5, grade);
                else job.power *= Math.pow(.98, grade);
                job.extra.setInteger("RetortHeat", retortHeat);
            }
        }
        return job;
    }

    /** Recheck on every paid tick, even after unloading. Stalling leaves the paid inputs and progress in the job. */
    static int hold(TileGrandMachine m) {
        GrandThermal worker = (GrandThermal) GrandWork.of(m.kind());
        NBTTagCompound tag = m.job.extra;
        if (tag == null || !tag.hasKey("Kelvin") || !tag.hasKey("PlanTier")) return TileSoloMachine.COLD;
        int slot = worker.bank(m);
        int limit = worker.gate(m, slot, tag.getInteger("PlanTier"), m.job.eut, tag.getInteger("Kelvin"));
        if (limit != 0) return limit;
        if (slot >= 0 && heat(m.slots[slot]) < Math.max(tag.getInteger("RetortHeat"), tag.getInteger("BankHeat"))) return TileSoloMachine.COLD;
        return 0;
    }
}
