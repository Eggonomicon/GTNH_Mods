package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.grid.GridEnergy;

import goodgenerator.api.recipe.GoodGeneratorRecipeMaps;
import goodgenerator.items.GGMaterial;
import goodgenerator.main.GGConfigLoader;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.Materials;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IBasicEnergyContainer;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTECable;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTRecipe;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.tileentities.machines.multi.MTELargeNaquadahReactor;
import gtPlusPlus.xmod.thermalfoundation.fluid.TFFluids;

/** 2.24.0: the Celestial Crucible: GregTech's Large Naquadah Reactor at twice its power and a tenth more EU per mB.
 * It pays air, coolant and exciter for 20 of GregTech's ticks at a time and gives the spent fuel back with the last EU. */
final class LargeReactorWork extends GrandWork {
    private static final String KEY = "LargeNaquadah";
    private static final int AMPS = 16;

    private static MTELargeNaquadahReactor machine() {
        if (!MachineProfile.gregTech()) return null;
        try {
            int id = MetaTileEntityIDs.LargeNaquadahReactor.ID;
            if (id != 15537 || id >= GregTechAPI.METATILEENTITIES.length) return null;
            IMetaTileEntity g = GregTechAPI.METATILEENTITIES[id];
            if (g == null || g.getClass() != MTELargeNaquadahReactor.class
                || GoodGeneratorRecipeMaps.naquadahReactorFuels == null) return null;
            MTELargeNaquadahReactor reactor = (MTELargeNaquadahReactor) g;
            return reactor.getRecipeMap() == GoodGeneratorRecipeMaps.naquadahReactorFuels ? reactor : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static ItemStack donor() {
        MTELargeNaquadahReactor g = machine();
        if (g == null) return null;
        try {
            ItemStack s = g.getStackForm(1L);
            return s != null && s.stackSize == 1 && s.getItemDamage() == MetaTileEntityIDs.LargeNaquadahReactor.ID
                && ItemMachines.getMetaTileEntity(s) == g ? s : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static boolean available() {
        return donor() != null;
    }

    /** Load after GT's gate only. Fluid templates are for identity checks, never debited. */
    private static final class Supplies {
        static final FluidStack[] FUEL = {
            GGMaterial.uraniumBasedLiquidFuelExcited.getFluidOrGas(1),
            GGMaterial.thoriumBasedLiquidFuelExcited.getFluidOrGas(1),
            GGMaterial.plutoniumBasedLiquidFuelExcited.getFluidOrGas(1),
            GGMaterial.naquadahBasedFuelMkI.getFluidOrGas(1), GGMaterial.naquadahBasedFuelMkII.getFluidOrGas(1),
            GGMaterial.naquadahBasedFuelMkIII.getFluidOrGas(1), GGMaterial.naquadahBasedFuelMkIV.getFluidOrGas(1),
            GGMaterial.naquadahBasedFuelMkV.getFluidOrGas(1), GGMaterial.naquadahBasedFuelMkVI.getFluidOrGas(1) };
        static final FluidStack[] SPENT = {
            GGMaterial.uraniumBasedLiquidFuelDepleted.getFluidOrGas(1),
            GGMaterial.thoriumBasedLiquidFuelDepleted.getFluidOrGas(1),
            GGMaterial.plutoniumBasedLiquidFuelDepleted.getFluidOrGas(1),
            GGMaterial.naquadahBasedFuelMkIDepleted.getFluidOrGas(1), GGMaterial.naquadahBasedFuelMkIIDepleted.getFluidOrGas(1),
            GGMaterial.naquadahBasedFuelMkIIIDepleted.getFluidOrGas(1), GGMaterial.naquadahBasedFuelMkIVDepleted.getFluidOrGas(1),
            GGMaterial.naquadahBasedFuelMkVDepleted.getFluidOrGas(1), GGMaterial.naquadahBasedFuelMkVIDepleted.getFluidOrGas(1) };
        static final FluidStack AIR = Materials.LiquidAir.getFluid(1);
        static final FluidStack[] EXCITER = { Materials.Space.getMolten(20),
            GGMaterial.atomicSeparationCatalyst.getMolten(20), Materials.Naquadah.getMolten(20),
            Materials.Uranium235.getMolten(180), Materials.Caesium.getMolten(180) };
        static final FluidStack[] COOLANT = { Materials.Time.getMolten(20),
            TFFluids.fluidCryotheum == null ? null : new FluidStack(TFFluids.fluidCryotheum, 1000),
            Materials.SuperCoolant.getFluid(1000), GTModHandler.getIC2Coolant(1000) };
    }

    private static boolean clean(FluidStack s) {
        return s != null && s.tag == null && s.amount > 0 && s.getFluid() != null
            && FluidRegistry.getFluid(s.getFluid().getName()) == s.getFluid();
    }

    private static int find(FluidStack[] choices, Fluid f) {
        for (int i = 0; i < choices.length; i++)
            if (clean(choices[i]) && f == choices[i].getFluid()) return i;
        return -1;
    }

    private static GTRecipe recipe(int grade) {
        if (grade < 0 || grade >= Supplies.FUEL.length) return null;
        FluidStack f = Supplies.FUEL[grade], out = Supplies.SPENT[grade];
        if (!clean(f) || !clean(out) || f.isFluidEqual(out)) return null;
        GTRecipe r = GoodGeneratorRecipeMaps.naquadahReactorFuels.getBackend().findFuel(f);
        return r != null && r.mEnabled && !r.mFakeRecipe && !r.mHidden && r.mSpecialItems == null
            && r.mEUt == 0 && r.mDuration > 0 && r.mSpecialValue > 0 && r.mInputs.length == 0 && r.mOutputs.length == 0
            && r.mFluidInputs.length == 1 && r.mFluidOutputs.length == 1 && f.isFluidEqual(r.mFluidInputs[0])
            && r.mFluidInputs[0].amount == 1 && out.isFluidEqual(r.mFluidOutputs[0]) && r.mFluidOutputs[0].amount == 1
            ? r : null;
    }

    @Override
    boolean takes(Fluid f) {
        if (f == null || machine() == null) return false;
        return GGConfigLoader.LiquidAirConsumptionPerSecond > 0 && clean(Supplies.AIR) && f == Supplies.AIR.getFluid()
            || find(Supplies.EXCITER, f) >= 0 || find(Supplies.COOLANT, f) >= 0 || recipe(find(Supplies.FUEL, f)) != null;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return false;
    }

    @Override
    String[] pages() {
        return machine() != null ? new String[] { GoodGeneratorRecipeMaps.naquadahReactorFuels.unlocalizedName }
            : new String[0];
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    String note(TileSoloMachine m) {
        if (m.status == TileRecipeMachine.FULL) return "Nothing takes the EU, or no room for the spent fuel";
        if (m.status == TileRecipeMachine.IDLE) return "Needs fuel, liquid air and the exciter it began with";
        return "EU at the front";
    }

    private static long ampLimit(TileEntity te, long offer) {
        if (te instanceof IGregTechTileEntity) {
            Object meta = ((IGregTechTileEntity) te).getMetaTileEntity();
            if (meta instanceof MTECable) return Math.min(offer, ((MTECable) meta).mAmperage);
        }
        if (te instanceof IBasicEnergyContainer)
            return Math.min(offer, ((IBasicEnergyContainer) te).getInputAmperage());
        return offer;
    }

    private static int tank(TileGrandMachine m, FluidStack need, int quantity) {
        if (!clean(need) || quantity <= 0) return -1;
        for (int i = 0; i < m.fluidIn.length; i++) {
            FluidStack have = m.fluidIn[i];
            if (have != null && have.amount >= quantity && have.amount <= m.fluidCap() && need.isFluidEqual(have))
                return i;
        }
        return -1;
    }

    // One based, zero is ordinary operation. These lists have the donor's priority order.
    private static int choose(TileGrandMachine m, FluidStack[] choices) {
        for (int i = 0; i < choices.length; i++) {
            FluidStack s = choices[i];
            if (s != null && tank(m, s, s.amount) >= 0) return i + 1;
        }
        return 0;
    }

    private static int factor(int[] config, int index, int def) {
        return index == 0 ? def : config != null && index > 0 && index <= config.length ? config[index - 1] : 0;
    }

    private static void debit(TileGrandMachine m, int i, int n) {
        m.fluidIn[i].amount -= n;
        if (m.fluidIn[i].amount == 0) m.fluidIn[i] = null;
    }

    private static long rate(int base, int count, int efficiency) {
        if (count <= 0 || efficiency <= 0) return 0;
        try {
            long nativeRate = Math.multiplyExact((long) base * count, efficiency) / 100;
            return Math.multiplyExact(nativeRate, 11L) / 10L;
        } catch (ArithmeticException impossible) {
            return 0;
        }
    }

    private static boolean loaded(TileGrandMachine m, World w, ForgeDirection d) {
        int x = m.xCoord, y = m.yCoord, z = m.zCoord;
        int ax = x + d.offsetX - 3 * d.offsetZ, az = z + d.offsetZ + 3 * d.offsetX;
        int bx = x - 6 * d.offsetX + 3 * d.offsetZ, bz = z - 6 * d.offsetZ - 3 * d.offsetX;
        return y >= 0 && y <= 245 && w.checkChunksExist(Math.min(ax, bx), y, Math.min(az, bz),
            Math.max(ax, bx), y + 10, Math.max(az, bz));
    }

    @Override
    void tick(TileSoloMachine machine) {
        if (!(machine instanceof TileGrandMachine)) return;
        TileGrandMachine m = (TileGrandMachine) machine;
        World w = m.getWorldObj();
        if (w == null || w.isRemote || m.isInvalid() || m.kind() != GrandKind.LARGE_REACTOR) return;
        long now = w.getTotalWorldTime();
        if (m.ampTick == now) return;
        m.ampTick = now;
        PowerLedger ledger = m.ledger();
        ledger.sent = 0;
        m.level = 0;
        m.used = 0;
        m.onMagic = false;
        if (!m.changed && (m.status == TileRecipeMachine.IDLE || m.status == TileRecipeMachine.FULL
            || m.status == TileRecipeMachine.UNFINISHED) && m.clock % 20 != 0) return;
        m.changed = false;
        m.status = TileRecipeMachine.IDLE;
        if (m.tier() < 8) {
            m.status = TileSoloMachine.BETTER_CORE;
            return;
        }
        if (m.length != 7 || m.facing < 2 || m.facing > 5 || m.mode != 0 || !m.allowed() || !MachineProfile.canRun(m)
            || m.job != null || m.volts() <= 0 || machine() == null) {
            m.status = TileRecipeMachine.STOPPED;
            return;
        }
        boolean fresh = !m.own.hasKey(KEY);
        NBTTagCompound burn = fresh ? null : m.own.getCompoundTag(KEY);
        int grade = -1, fuel = -1;
        if (fresh) {
            for (int i = 0; i < m.fluidIn.length; i++) {
                FluidStack f = m.fluidIn[i];
                if (clean(f) && f.amount <= m.fluidCap() && (grade = find(Supplies.FUEL, f.getFluid())) >= 0) {
                    fuel = i;
                    break;
                }
            }
            if (fuel < 0) return;
        } else grade = burn.getInteger("Grade") - 1;
        GTRecipe r = recipe(grade);
        if (r == null) return;
        int exciter = fresh ? choose(m, Supplies.EXCITER) : burn.getInteger("Exciter");
        if (exciter < 0 || exciter > Supplies.EXCITER.length) return;
        int count = factor(GGConfigLoader.ExcitedLiquidCoe, exciter, 1);
        int air = GGConfigLoader.LiquidAirConsumptionPerSecond;
        if (count < 1 || count > m.fluidCap() || air < 0 || air > m.fluidCap()) return;
        int ticks = fresh ? r.mDuration : burn.getInteger("Future");
        long credit = fresh ? 0L : burn.getLong("Credit");
        if (fresh) {
            if (m.fluidIn[fuel].amount < count) return;
        } else if (burn.getInteger("Load") != count || burn.getInteger("Base") != r.mSpecialValue
            || burn.getInteger("Duration") != r.mDuration || burn.getInteger("Air") != air
            || ticks < 0 || ticks >= r.mDuration || credit < 0 || ticks == 0 && credit == 0
            || ticks != 0 && (r.mDuration - ticks) % 20 != 0) return;
        boolean purchase = credit == 0;
        int coolant = purchase ? choose(m, Supplies.COOLANT) : burn.getInteger("Coolant");
        if (coolant < 0 || coolant > Supplies.COOLANT.length) return;
        int eff = factor(GGConfigLoader.CoolantEfficiency, coolant, 100);
        long rate = rate(r.mSpecialValue, count, eff);
        if (rate <= 0 || rate > Long.MAX_VALUE / 20L) return;
        int airTank = -1, exciterTank = -1, coolerTank = -1;
        if (purchase) {
            if (air > 0 && (airTank = tank(m, Supplies.AIR, air)) < 0) return;
            if (exciter > 0) {
                FluidStack x = Supplies.EXCITER[exciter - 1];
                if (x == null || (exciterTank = tank(m, x, x.amount)) < 0 || exciterTank == airTank) return;
            }
            if (coolant > 0) {
                FluidStack c = Supplies.COOLANT[coolant - 1];
                if ((coolerTank = tank(m, c, c.amount)) < 0 || coolerTank == exciterTank || coolerTank == airTank)
                    return;
            }
            if (fresh && (fuel == exciterTank || fuel == coolerTank || fuel == airTank)) return;
            int span = Math.min(20, ticks);
            credit = rate * span;
            ticks -= span;
        } else {
            int span = ticks == 0 && r.mDuration % 20 != 0 ? r.mDuration % 20 : Math.min(20, r.mDuration);
            if (credit > rate * span || burn.getInteger("Efficiency") != eff) return;
        }
        FluidStack out = r.mFluidOutputs[0];
        if (m.add(m.fluidOut, out, count, false) != count) {
            m.status = TileRecipeMachine.FULL;
            return;
        }
        ForgeDirection front = ForgeDirection.getOrientation(m.facing);
        int x = m.xCoord + front.offsetX, y = m.yCoord, z = m.zCoord + front.offsetZ;
        if (!loaded(m, w, front) || !w.blockExists(x, y, z)) {
            m.status = TileRecipeMachine.UNFINISHED;
            return;
        }
        TileEntity te = com.valier.tweaks.grid.PowerTag.front(m, w, x, y, z);
        if (te == null || te == m || te.isInvalid() || te.getWorldObj() != w
            || te.xCoord != x || te.yCoord != y || te.zCoord != z || TileSoloMachine.of(te) == m) return;
        long limit = Math.min((long) (rate * PowerWork.RUSH), m.volts() * AMPS); // the same fuel in half the time
        long offer = Math.min(credit, limit);
        long amps = 1L + (offer - 1L) / m.volts();
        for (long a = amps; a <= AMPS; a++) if (offer % a == 0) {
            amps = a;
            break;
        }
        long v = offer / amps;
        int level = m.overclock >= 1 && m.overclock <= 3 && Double.isFinite(m.charge)
            ? PowerRules.boost(m.overclock, m.charge, m.drain(m.overclock)) : 0;
        long packets = ampLimit(te, amps * (1L + level));
        long sent = packets < 1 ? 0 : GridEnergy.pushRated(te, front, packets * v, v, packets);
        if (sent <= 0) {
            m.status = TileRecipeMachine.FULL;
            return;
        }
        if (fresh) {
            debit(m, fuel, count);
            burn = new NBTTagCompound();
            burn.setInteger("Grade", grade + 1);
            burn.setInteger("Exciter", exciter);
            burn.setInteger("Load", count);
            burn.setInteger("Base", r.mSpecialValue);
            burn.setInteger("Duration", r.mDuration);
            burn.setInteger("Air", air);
            m.own.setTag(KEY, burn);
        }
        if (purchase) {
            if (air > 0) debit(m, airTank, air);
            if (exciter > 0) debit(m, exciterTank, Supplies.EXCITER[exciter - 1].amount);
            if (coolant > 0) debit(m, coolerTank, Supplies.COOLANT[coolant - 1].amount);
            burn.setInteger("Coolant", coolant);
            burn.setInteger("Efficiency", eff);
            burn.setInteger("Future", ticks);
        }
        credit -= (sent + level) / (1 + level);
        if (credit == 0 && ticks == 0) {
            m.add(m.fluidOut, out, count, true);
            m.own.removeTag(KEY);
        } else burn.setLong("Credit", credit);
        if (level > 0) m.charge = Math.max(0, m.charge - m.drain(level));
        ledger.sent = sent;
        ledger.rotorLimit = limit;
        m.level = level;
        m.status = TileRecipeMachine.RUNNING;
        m.saveSoon();
    }
}
