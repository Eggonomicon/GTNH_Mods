package com.valier.tweaks.machine;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.Loader;

/**
 * 2.18.0: the liquids and gases a Valier boiler burns, and the burn ticks in a bucket of each: Railcraft's boiler fuels,
 * and every fuel of GregTech's diesel generators, gas turbines and semifluid generators. A GregTech fuel gives, as
 * steam, the energy GregTech says it holds (2 mB of steam are 1 EU); a fluid on both lists has the better of the two.
 * Plasmas, naquadah and rocket fuels are no boiler fuels. GregTech's lists are read once, when first asked for.
 */
public final class LiquidFuels {

    /** Burn ticks a bucket for each EU in a mB: 1,000 mB of it, 2 mB of steam an EU, {@code FUEL_PER_MB} for a mB of steam. */
    static final double PER_EU = 1000 * 2 * TileArcaneBoiler.FUEL_PER_MB;

    private static Map<String, Integer> gt;

    private LiquidFuels() {}

    /** Burn ticks in a bucket; 0: not a fuel. */
    static int value(Fluid f) {
        if (f == null) return 0;
        int rc = Loader.isModLoaded("Railcraft") ? Rc.value(f) : 0;
        Integer g = gregtech().get(f.getName());
        return g == null ? rc : Math.max(rc, g);
    }

    static Map<String, Integer> gregtech() {
        if (gt == null) {
            Map<String, Integer> m = new HashMap<>();
            if (Loader.isModLoaded("gregtech")) {
                try {
                    Gt.read(m);
                } catch (Throwable e) {
                    ValierTweaks.LOG.warn("GregTech's liquid fuels couldn't be read: boilers burn Railcraft's only", e);
                }
            }
            ValierTweaks.LOG.info("Valier boilers burn {} GregTech liquid and gas fuels", m.size());
            gt = Collections.unmodifiableMap(m);
        }
        return gt;
    }

    private static final class Rc {

        static int value(Fluid f) {
            return mods.railcraft.api.fuel.FuelManager.getBoilerFuelValue(f);
        }
    }

    static final class FuelCell {
        static FluidStack fluid(gregtech.api.util.GTRecipe r) {
            FluidStack f = r.mFluidInputs != null && r.mFluidInputs.length > 0 ? r.mFluidInputs[0] : null;
            ItemStack cell = f == null && r.mInputs != null && r.mInputs.length > 0 ? r.mInputs[0] : null;
            if (cell != null) {
                f = gregtech.api.util.GTUtility.getFluidForFilledItem(cell, true);
                if (f == null) f = FluidContainerRegistry.getFluidForFilledItem(cell);
            }
            return f;
        }
    }

    private static final class Gt {

        static void read(Map<String, Integer> into) {
            read(gregtech.api.recipe.RecipeMaps.dieselFuels, into);
            read(gregtech.api.recipe.RecipeMaps.gasTurbineFuels, into);
            read(gregtech.api.recipe.RecipeMaps.semiFluidFuels, into);
        }

        static void read(gregtech.api.recipe.RecipeMap<?> map, Map<String, Integer> into) {
            for (gregtech.api.util.GTRecipe r : map.getAllRecipes()) {
                FluidStack f = FuelCell.fluid(r);
                if (f == null || f.getFluid() == null || r.mSpecialValue <= 0) continue;
                if (f.getFluid() == FluidRegistry.WATER || f.getFluid() == TileArcaneBoiler.steam()) continue;
                into.merge(f.getFluid()
                    .getName(), (int) Math.min(10_000_000, Math.round(r.mSpecialValue * PER_EU)), Math::max);
            }
        }
    }
}
