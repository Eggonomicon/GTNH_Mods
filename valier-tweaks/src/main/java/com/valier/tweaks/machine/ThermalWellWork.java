package com.valier.tweaks.machine;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import cpw.mods.fml.common.Loader;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.enums.TierEU;
import gregtech.api.util.GTModHandler;

/**
 * GregTech's Deep Earth Heating Pump: distilled water to superheated steam, or coolant to hot coolant, with the heat of the bedrock
 * under it. Twice as much a tick for a third of the EU, in batches. The mining pipes that reach down stay in its slots, so nothing is
 * dug and no shaft is looked at. It pauses without water, where GregTech's explodes.
 */
final class ThermalWellWork extends GrandWork {

    static final int WATER = 160, STEAM = 25_600, COOLANT = 192, MOST = 256;
    static final double RUSH = 2, SHARE = .32;

    private final ItemStack pipe = GTModHandler.getIC2Item("miningPipe", 1);
    private final Fluid water = GTModHandler.getDistilledWater(1).getFluid(), cold = GTModHandler.getIC2Coolant(1).getFluid();

    static ItemStack donor() {
        if (!MachineProfile.gregTech() || !Loader.isModLoaded("IC2")) return null;
        try {
            int id = MetaTileEntityIDs.DeepEarthHeatingPump.ID;
            return id < GregTechAPI.METATILEENTITIES.length && GregTechAPI.METATILEENTITIES[id] != null ? GregTechAPI.METATILEENTITIES[id].getStackForm(1) : null;
        } catch (RuntimeException | LinkageError none) {
            return null;
        }
    }

    static boolean available() {
        return donor() != null && GTModHandler.getIC2Item("miningPipe", 1) != null && GTModHandler.getDistilledWater(1) != null && GTModHandler.getIC2Coolant(1) != null
            && FluidRegistry.isFluidRegistered("ic2superheatedsteam") && FluidRegistry.isFluidRegistered("ic2hotcoolant");
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return s != null && TileMachine.same(pipe, s);
    }

    @Override
    boolean takes(Fluid f) {
        return f == water || f == cold;
    }

    private int pipes(TileSoloMachine m) {
        int n = 0;
        for (int i = 0; i < TileRecipeMachine.IN; i++) if (takes(null, 0, m.slots[i])) n += m.slots[i].stackSize;
        return n;
    }

    @Override
    String note(TileSoloMachine m) {
        int have = pipes(m);
        return have < m.yCoord ? "Mining pipes: " + have + " of " + m.yCoord : m.mode == 1 ? "Heats coolant" : "Makes superheated steam";
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        if (m.tier() < 3) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        if (pipes(m) < m.yCoord) {
            m.why = TileRecipeMachine.IDLE;
            return null;
        }
        boolean steam = m.mode != 1;
        Fluid in = steam ? water : cold;
        int need = steam ? WATER : COOLANT, make = steam ? STEAM : COOLANT, have = 0;
        for (FluidStack f : m.fluidIn) if (f != null && f.getFluid() == in) have += f.amount;
        int n = Math.min(MOST, have / need);
        if (n == 0) {
            m.why = TileRecipeMachine.IDLE;
            return null;
        }
        Fluid out = FluidRegistry.getFluid(steam ? "ic2superheatedsteam" : "ic2hotcoolant");
        while (n > 0 && !m.fits(new ItemStack[0], new FluidStack[] { new FluidStack(out, make * n) }, 1)) n /= 2;
        if (n == 0) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        World w = m.getWorldObj();
        int[] mid = Shape.offset(m.facing, 0, 0, 1);
        int x = m.xCoord + mid[0], z = m.zCoord + mid[2], y = 0;
        if (w == null || !w.blockExists(x, 0, z)) {
            m.why = TileSoloMachine.DRY;
            return null;
        }
        while (y < 6 && w.getBlock(x, y, z) != Blocks.bedrock) y++;
        if (y == 6) {
            m.why = TileSoloMachine.DRY; // no bedrock, no heat
            return null;
        }
        int left = n * need;
        for (int i = 0; i < m.fluidIn.length && left > 0; i++) {
            FluidStack f = m.fluidIn[i];
            if (f == null || f.getFluid() != in) continue;
            int k = Math.min(left, f.amount);
            f.amount -= k;
            left -= k;
            if (f.amount <= 0) m.fluidIn[i] = null;
        }
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.out = new ItemStack[0];
        j.chance = new int[0];
        j.fluid = new FluidStack[] { new FluidStack(out, make * n) };
        j.fluidChance = new int[] { 10_000 };
        j.parallel = 1;
        j.eut = (int) TierEU.RECIPE_HV;
        j.total = Math.max(1, n / RUSH);
        j.power = TierEU.RECIPE_HV * RUSH * SHARE;
        TileSoloMachine.wholeBatch(j);
        return j;
    }
}
