package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import cpw.mods.fml.common.Loader;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/** 2.19.0: the steam machines' recipes are GregTech's own, looked up in its recipe maps. Only used with GregTech there. */
final class SteamRecipes {

    static final boolean ON = Loader.isModLoaded("gregtech");
    /** The dearest recipe a steam machine runs, in EU a tick: LV. */
    static final int VOLTAGE = 32;

    private SteamRecipes() {}

    static RecipeMap<?> map(SteamKind k, int mode) {
        switch (k) {
            case SQUASHER:
                return RecipeMaps.compressorRecipes;
            case MACERATOR:
                return RecipeMaps.maceratorRecipes;
            case WASHER:
                return mode == 1 ? RecipeMaps.simpleWasherRecipes : RecipeMaps.oreWasherRecipes;
            case SEPARATOR:
                return RecipeMaps.centrifugeRecipes;
            case HAMMER:
                return RecipeMaps.hammerRecipes;
            case FUSER:
                return RecipeMaps.alloySmelterRecipes;
            case FURNACE:
                return mode == 1 ? RecipeMaps.efrSmokingRecipes : mode == 2 ? RecipeMaps.efrBlastingRecipes : RecipeMaps.furnaceRecipes;
            default:
                return RecipeMaps.mixerNonCellRecipes;
        }
    }

    static boolean takes(SteamKind k, int mode, ItemStack s) {
        RecipeMap<?> m = map(k, mode);
        if (m == null || s == null || k != SteamKind.FURNACE) return m != null && s != null && m.containsInput(s);
        // Furnace recipes are made when asked for, and these maps say yes to any item: ask once for each and remember
        long key = (long) mode << 48 | (long) net.minecraft.item.Item.getIdFromItem(s.getItem()) << 16 | s.getItemDamage() & 0xFFFF;
        Boolean known = SMELTS.get(key);
        if (known == null) {
            if (SMELTS.size() > 20_000) SMELTS.clear();
            ItemStack one = s.copy();
            one.stackSize = 64;
            SMELTS.put(key, known = find(m, new ItemStack[] { one }, new FluidStack[0], null) != null);
        }
        return known;
    }

    private static final java.util.Map<Long, Boolean> SMELTS = new java.util.HashMap<>();

    private static GTRecipe find(RecipeMap<?> map, ItemStack[] in, FluidStack[] fl, Object last) {
        return map.findRecipeQuery()
            .items(in)
            .fluids(fl)
            .voltage(VOLTAGE)
            .cachedRecipe((GTRecipe) last)
            .find();
    }

    static boolean takes(SteamKind k, int mode, Fluid f) {
        RecipeMap<?> m = map(k, mode);
        return m != null && f != null && m.containsInput(f);
    }

    static ItemStack circuit(int n) {
        return GTUtility.getIntegratedCircuit(n);
    }

    /** What is in the machine, as GregTech wants it: no empty entries, the circuit last. */
    private static ItemStack[] items(TileSteamMachine m) {
        List<ItemStack> l = new ArrayList<>(TileSteamMachine.IN + 1);
        for (int i = 0; i < TileSteamMachine.IN; i++) if (m.slots[i] != null) l.add(m.slots[i]);
        if (m.circuit > 0) l.add(circuit(m.circuit));
        return l.toArray(new ItemStack[0]);
    }

    private static FluidStack[] fluids(TileSteamMachine m) {
        List<FluidStack> l = new ArrayList<>(2);
        for (FluidStack f : m.fluidIn) if (f != null && f.amount > 0) l.add(f);
        return l.toArray(new FluidStack[0]);
    }

    /**
     * Starts as many recipes at once as its size, what is in it and the room for every output allow: takes what they use
     * and returns the job. Null: nothing to do, or {@code m.blocked} for want of room.
     */
    static TileSteamMachine.Job start(TileSteamMachine m) {
        m.blocked = false;
        RecipeMap<?> map = map(m.kind(), m.mode);
        ItemStack[] in = items(m);
        FluidStack[] fl = fluids(m);
        if (map == null || in.length == (m.circuit > 0 ? 1 : 0) && fl.length == 0) return null;
        if (m.kind() == SteamKind.FURNACE) { // looks only at the first item it is given: offer each by itself
            for (int i = 0; i < TileSteamMachine.IN; i++) {
                if (m.slots[i] == null || !takes(m.kind(), m.mode, m.slots[i])) continue;
                TileSteamMachine.Job j = start(m, map, new ItemStack[] { m.slots[i] }, fl);
                if (j != null) {
                    m.blocked = false;
                    return j;
                }
            }
            return null;
        }
        return start(m, map, in, fl);
    }

    private static TileSteamMachine.Job start(TileSteamMachine m, RecipeMap<?> map, ItemStack[] in, FluidStack[] fl) {
        GTRecipe r = find(map, in, fl, m.kind() == SteamKind.FURNACE ? null : m.last);
        if (r == null) return null;
        int p = (int) Math.min(m.parallel(), r.maxParallelCalculatedByInputs(m.parallel(), fl, in));
        if (p <= 0) return null;
        while (p > 0 && !m.fits(r.mOutputs, r.mFluidOutputs, p)) p--;
        if (p == 0) {
            m.blocked = true;
            return null;
        }
        m.last = r;
        TileSteamMachine.Job j = new TileSteamMachine.Job();
        j.out = copy(r.mOutputs);
        j.fluid = copy(r.mFluidOutputs);
        j.chance = new int[j.out.length];
        for (int i = 0; i < j.out.length; i++) j.chance[i] = r.getOutputChance(i);
        j.fluidChance = new int[j.fluid.length];
        for (int i = 0; i < j.fluid.length; i++) j.fluidChance[i] = r.getFluidOutputChance(i);
        j.eut = Math.max(1, r.mEUt);
        j.parallel = p;
        j.total = Math.max(1, r.mDuration * TileSteamMachine.TIME);
        r.consumeInput(p, fl, in);
        for (int i = 0; i < TileSteamMachine.IN; i++) if (m.slots[i] != null && m.slots[i].stackSize <= 0) m.slots[i] = null;
        for (int i = 0; i < m.fluidIn.length; i++) if (m.fluidIn[i] != null && m.fluidIn[i].amount <= 0) m.fluidIn[i] = null;
        return j;
    }

    private static ItemStack[] copy(ItemStack[] a) {
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; a != null && i < a.length; i++) l.add(a[i] == null || a[i].getItem() == null ? null : a[i].copy());
        return l.toArray(new ItemStack[0]);
    }

    private static FluidStack[] copy(FluidStack[] a) {
        List<FluidStack> l = new ArrayList<>();
        for (int i = 0; a != null && i < a.length; i++) l.add(a[i] == null ? null : a[i].copy());
        return l.toArray(new FluidStack[0]);
    }

    /** At init: NEI shows the machines beside GregTech's own on their recipes' pages. */
    static void nei() {
        for (SteamKind k : SteamKind.ALL) for (int i = 0; i < Math.max(1, k.modes.length); i++) {
            RecipeMap<?> m = map(k, i);
            if (m == null) continue;
            String id = m == RecipeMaps.furnaceRecipes ? "smelting" : m.unlocalizedName;
            net.minecraft.nbt.NBTTagCompound t = new net.minecraft.nbt.NBTTagCompound();
            t.setString("handlerID", id);
            t.setString("itemName", "valiertweaks:steam_machine:" + k.ordinal());
            t.setInteger("priority", -10);
            cpw.mods.fml.common.event.FMLInterModComms.sendMessage("NotEnoughItems", "registerCatalystInfo", t);
        }
    }
}
