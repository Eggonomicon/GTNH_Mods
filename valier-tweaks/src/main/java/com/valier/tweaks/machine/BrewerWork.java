package com.valier.tweaks.machine;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.common.tileentities.machines.basic.MTEPotionBrewer;

/**
 * Extra potion conversions for the existing Brewer. Called only on a GT map miss.
 * A regular recipe, including one that needs more voltage or ingredients, owns its input pair.
 */
final class BrewerWork {
    private static final int DOSE = 750, EU = 4, TICKS = 128;
    private static final int NONE = 0, EYE = 1, GLOW = 2, RED = 3, POWDER = 4;

    private BrewerWork() {}

    private static final class Native {
        static boolean ready() {
            return GregTechAPI.METATILEENTITIES != null && GregTechAPI.METATILEENTITIES.length > 491
                && GregTechAPI.METATILEENTITIES[491] instanceof MTEPotionBrewer
                && ((MTEPotionBrewer) GregTechAPI.METATILEENTITIES[491]).mTier == 1
                && RecipeMaps.brewingRecipes != null
                && ((MTEPotionBrewer) GregTechAPI.METATILEENTITIES[491]).getRecipeMap() == RecipeMaps.brewingRecipes;
        }

        private static boolean dust(ItemStack item, Materials material) {
            ItemStack exact = GTOreDictUnificator.get(OrePrefixes.dust, material, 1L);
            return exact != null && exact.getItem() != null && TileMachine.same(item, exact);
        }

        static int modifier(ItemStack item) {
            if (item == null || item.getItem() == null || item.hasTagCompound() || item.stackSize < 1
                || item.stackSize > Math.min(64, item.getMaxStackSize()) || item.getItemDamage() < 0
                || item.getItemDamage() == 32767 || item.getItem().hasContainerItem(item)) return NONE;
            if (item.getItem() == Items.fermented_spider_eye && item.getItemDamage() == 0) return EYE;
            if (dust(item, Materials.Glowstone)) return GLOW;
            if (dust(item, Materials.Redstone)) return RED;
            if (dust(item, Materials.Gunpowder)) return POWDER;
            return NONE;
        }

        static boolean reserved(ItemStack item, FluidStack fluid) {
            // Query copies. High voltage, insufficient quantities and ordinary requirements must never divert to us.
            return RecipeMaps.brewingRecipes.findRecipeQuery()
                .items(item.copy())
                .fluids(fluid.copy())
                .voltage(Integer.MAX_VALUE)
                .dontCheckStackSizes(true)
                .find() != null;
        }
    }

    static boolean reagent(ItemStack item) {
        if (!MachineProfile.gregTech()) return false;
        try {
            return Native.ready() && Native.modifier(item) != NONE;
        } catch (RuntimeException | LinkageError missing) {
            return false;
        }
    }

    private static boolean effect(String key) {
        if (key == null) return false;
        switch (key) {
            case "damage":
            case "health":
            case "speed":
            case "strength":
            case "regen":
            case "poison":
            case "fireresistance":
            case "nightvision":
            case "weakness":
            case "slowness":
            case "waterbreathing":
            case "invisibility":
                return true;
            default:
                return false;
        }
    }

    /** Only plain and splash effect inputs have an unambiguous legal next modifier. */
    private static String base(Fluid fluid) {
        if (fluid == null) return null;
        String name = fluid.getName();
        if (name == null || !name.startsWith("potion.") || name.length() > 32 || FluidRegistry.getFluid(name) != fluid) return null;
        String key = name.substring(7);
        if (key.endsWith(".splash")) key = key.substring(0, key.length() - 7);
        return effect(key) ? key : null;
    }

    static boolean potion(Fluid fluid) {
        if (!MachineProfile.gregTech()) return false;
        try {
            return base(fluid) != null && Native.ready();
        } catch (RuntimeException | LinkageError missing) {
            return false;
        }
    }

    private static String convert(String key, boolean splash, int reagent) {
        String suffix = splash ? ".splash" : "";
        switch (reagent) {
            case POWDER:
                return splash ? null : key + ".splash";
            case GLOW:
                switch (key) {
                    case "damage":
                    case "health":
                    case "speed":
                    case "strength":
                    case "regen":
                    case "poison":
                        return key + ".strong" + suffix;
                    default:
                        return null;
                }
            case RED:
                return "damage".equals(key) || "health".equals(key) ? null : key + ".long" + suffix;
            case EYE:
                if (splash) return null;
                switch (key) {
                    case "poison":
                    case "health":
                    case "waterbreathing":
                        return "damage";
                    case "nightvision":
                        return "invisibility";
                    case "fireresistance":
                    case "speed":
                        return "slowness";
                    case "strength":
                        return "weakness";
                    case "regen":
                        return "poison";
                    default:
                        return null;
                }
            default:
                return null;
        }
    }

    static TileRecipeMachine.Job start(TileSoloMachine m) {
        if (m == null || !MachineProfile.gregTech() || m.job != null || m.why != 0 || m.length != 1
            || m.kind() != SoloKind.BREWER || m.mode != 0 || m.circuit != 0 || !m.wet() || m.tier() < 1 || m.volts() < 32)
            return null;
        try {
            return plan(m);
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    private static TileRecipeMachine.Job plan(TileSoloMachine m) {
        // Match the native single reagent and input vessel. Never choose between unrelated mixtures.
        int slot = -1, tank = -1;
        for (int n = 0; n < TileRecipeMachine.IN; n++) {
            if (m.slots[n] == null) continue;
            if (slot >= 0) return null;
            slot = n;
        }
        if (slot < 0) return null;
        for (int n = 0; n < m.fluidIn.length; n++) {
            if (m.fluidIn[n] == null) continue;
            if (tank >= 0) return null;
            tank = n;
        }
        if (tank < 0) return null;
        FluidStack liquid = m.fluidIn[tank];
        if (liquid.tag != null || liquid.amount < DOSE || liquid.amount > m.fluidCap()) return null;
        String key = base(liquid.getFluid());
        if (key == null || !Native.ready()) return null;
        ItemStack item = m.slots[slot];
        int modifier = Native.modifier(item);
        if (modifier == NONE || !m.passes(item)) return null;
        String target = convert(key, liquid.getFluid().getName().endsWith(".splash"), modifier);
        if (target == null || Native.reserved(item, liquid)) return null;
        String name = "potion." + target;
        Fluid result = FluidRegistry.getFluid(name);
        if (result == null || result == liquid.getFluid() || !name.equals(result.getName())) return null;
        ItemStack request = item.copy();
        FluidStack input = liquid.copy();
        TileRecipeMachine.Job job = new TileRecipeMachine.Job();
        job.out = new ItemStack[0];
        job.chance = new int[0];
        job.fluid = new FluidStack[] { new FluidStack(result, DOSE) };
        job.fluidChance = new int[] { 10_000 };
        int supply = Math.min(request.stackSize, input.amount / DOSE);
        int lanes = m.atOnce(EU, 1, Math.min(supply, m.parallel()));
        if (lanes <= 0 || lanes > supply) return null;
        job.parallel = lanes;
        m.plan(job, EU, 1, TICKS);
        if (!Double.isFinite(job.total) || job.total <= 0 || !Double.isFinite(job.power) || job.power <= 0) return null;
        // Same bounded fast-job grouping as ordinary VT brewing. Never promise more than one stack or tank.
        int count = (int) Math.min(supply, Math.ceil(TileSoloMachine.BATCH / job.total) * lanes);
        job.total *= (double) count / lanes;
        job.parallel = count;
        TileSoloMachine.wholeBatch(job);
        if (!m.fits(job.out, job.fluid, count)) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        if (item != m.slots[slot] || liquid != m.fluidIn[tank] || !ItemStack.areItemStacksEqual(item, request)
            || !input.isFluidEqual(liquid) || input.amount != liquid.amount || m.job != null) return null;
        request.stackSize -= count;
        input.amount -= count * DOSE;
        m.slots[slot] = request.stackSize == 0 ? null : request;
        m.fluidIn[tank] = input.amount == 0 ? null : input;
        m.last = null;
        return job;
    }
}
