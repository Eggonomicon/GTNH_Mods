package com.valier.tweaks.machine;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.Materials;
import gregtech.api.util.GTModHandler;

/** Five pipe-only modes. Base EU includes every upstream operation. The common job owns payment and persistence. */
final class SkywellWork extends SoloWork {

    static final int STILL = 0, WATER = 1, AIR = 2, WATER_LOX = 3, AIR_LOX = 4;

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return false;
    }

    @Override
    boolean takes(Fluid f) {
        return f == FluidRegistry.WATER || (f != null && Materials.Air.getGas(1) != null && f == Materials.Air.getGas(1).getFluid());
    }

    @Override
    String note(TileSoloMachine m) {
        if (m.job != null) return null;
        if (m.mode >= WATER_LOX && m.tier() < 3) return "HV core for liquid O2";
        if (m.why == TileRecipeMachine.FULL) return "Drain both outputs";
        if (m.mode == STILL) return "100 water > distilled";
        if (m.mode >= WATER_LOX) return m.mode == AIR_LOX ? "10k air > LOX + N2" : "1k water > LOX + H2";
        return m.mode == AIR || m.mode == AIR_LOX ? "10k air > O2 + N2" : "1k water > O2 + H2";
    }

    private static boolean valid(FluidStack f) {
        return f != null && f.getFluid() != null && f.amount > 0;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        int mode = m.mode;
        if (mode < STILL || mode > AIR_LOX) return null;
        boolean air = mode == AIR || mode == AIR_LOX, cold = mode >= WATER_LOX;
        if (cold && m.tier() < 3) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        FluidStack feed = air ? Materials.Air.getGas(10000) : new FluidStack(FluidRegistry.WATER, mode == STILL ? 100 : 1000);
        if (!valid(feed)) return null;
        FluidStack tank = null;
        for (FluidStack f : m.fluidIn) if (f != null && feed.isFluidEqual(f) && f.amount >= feed.amount) {
            tank = f;
            break;
        }
        if (tank == null) return null;

        FluidStack[] outputs;
        if (mode == STILL) {
            outputs = new FluidStack[] { GTModHandler.getDistilledWater(100) };
        } else {
            outputs = new FluidStack[] { cold ? Materials.LiquidOxygen.getFluid(1000) : Materials.Oxygen.getGas(1000),
                air ? Materials.Nitrogen.getGas(3900) : Materials.Hydrogen.getGas(2000) };
        }
        for (FluidStack f : outputs) if (!valid(f)) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        // Combine stage EU exactly, then round up once at the highest required recipe voltage.
        int ulv = (int) gregtech.api.enums.TierEU.RECIPE_ULV;
        int lv = (int) gregtech.api.enums.TierEU.RECIPE_LV;
        int hv = (int) gregtech.api.enums.TierEU.RECIPE_HV;
        int energy = mode == STILL ? 250 * ulv : air ? 1600 * ulv : 2500 * ulv + 2000 * lv;
        int eut = cold ? hv : air || mode == STILL ? ulv : lv;
        if (cold) energy += 1200 * hv;
        int batches = m.atOnce(eut, 1, Math.min(m.parallel(), tank.amount / feed.amount));
        while (batches > 0 && !m.fits(null, outputs, batches)) batches--;
        if (batches <= 0) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        TileRecipeMachine.Job work = job(m, Collections.<ItemStack>emptyList(), batches, eut, (energy + eut - 1) / eut);
        work.fluid = outputs;
        work.fluidChance = new int[outputs.length];
        Arrays.fill(work.fluidChance, 10000);
        work.parallel = batches;
        tank.amount -= batches * feed.amount;
        tidy(m);
        m.markDirty();
        return work;
    }
}
