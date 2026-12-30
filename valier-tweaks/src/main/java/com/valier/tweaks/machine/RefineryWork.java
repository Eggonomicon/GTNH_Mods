package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import goodgenerator.api.recipe.GoodGeneratorRecipeMaps;
import goodgenerator.items.GGMaterial;
import goodgenerator.loader.Loaders;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.tileentities.machines.multi.MTENaquadahFuelRefinery;

/** 2.24.0: the Astral Fractionator: GregTech's Naquadah Fuel Refinery in a ninth of the room, at twice the speed for half the EU.
 * Its 72 field coils lie in the last two slots: each grade gives four at once, each spare grade a perfect overclock. */
final class RefineryWork extends GrandWork {
    private static MTENaquadahFuelRefinery machine() {
        if (!MachineProfile.gregTech()) return null;
        try {
            int id = MetaTileEntityIDs.NaquadahFuelRefinery.ID;
            if (id != 15536 || id >= GregTechAPI.METATILEENTITIES.length) return null;
            IMetaTileEntity g = GregTechAPI.METATILEENTITIES[id];
            if (g == null || g.getClass() != MTENaquadahFuelRefinery.class
                || GoodGeneratorRecipeMaps.naquadahFuelRefineFactoryRecipes == null) return null;
            MTENaquadahFuelRefinery refinery = (MTENaquadahFuelRefinery) g;
            return refinery.getRecipeMap() == GoodGeneratorRecipeMaps.naquadahFuelRefineFactoryRecipes ? refinery : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static ItemStack donor() {
        MTENaquadahFuelRefinery g = machine();
        if (g == null) return null;
        try {
            ItemStack s = g.getStackForm(1L);
            return s != null && s.stackSize == 1 && s.getItemDamage() == MetaTileEntityIDs.NaquadahFuelRefinery.ID
                && ItemMachines.getMetaTileEntity(s) == g ? s : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static boolean available() {
        return donor() != null;
    }

    private static int coil(Block block, int meta) {
        if (block == null || meta != 0 || !MachineProfile.gregTech()) return 0;
        try {
            if (block == Loaders.FRF_Coil_1) return 1;
            if (block == Loaders.FRF_Coil_2) return 2;
            if (block == Loaders.FRF_Coil_3) return 3;
            if (block == Loaders.FRF_Coil_4) return 4;
        } catch (RuntimeException | LinkageError missing) {
            return 0;
        }
        return 0;
    }

    static int coil(ItemStack s) {
        if (s == null || s.getItem() == null || s.hasTagCompound() || !MachineProfile.gregTech()) return 0;
        return coil(Block.getBlockFromItem(s.getItem()), s.getItemDamage());
    }

    private static final int FIRST_COIL = 7, LAST_COIL = 8;

    private static boolean feed(ItemStack s) {
        return !GTUtility.isAnyIntegratedCircuit(s) && GoodGeneratorRecipeMaps.naquadahFuelRefineFactoryRecipes.containsInput(s);
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return mode == 0 && s != null && s.getItem() != null && !s.hasTagCompound() && machine() != null
            && (coil(s) > 0 || feed(s));
    }

    static boolean slot(TileGrandMachine m, int index, ItemStack s) {
        if (m.kind() != GrandKind.NAQUADAH_REFINERY || index < 0 || index > LAST_COIL || m.mode != 0
            || machine() == null || s == null || s.getItem() == null || s.stackSize <= 0 || s.hasTagCompound()) return false;
        int tier = coil(s);
        if (index < FIRST_COIL) return tier == 0 && feed(s);
        ItemStack other = m.slots[index == FIRST_COIL ? LAST_COIL : FIRST_COIL];
        return tier > 0 && (other == null || coil(other) == tier);
    }

    /** Tag pulls top up one stack per ingredient. Coils are fitted separately. */
    static int wants(TileGrandMachine m, ItemStack s) {
        if (!slot(m, 0, s)) return 0;
        int empty = 0;
        for (int i = 0; i < FIRST_COIL; i++) {
            ItemStack have = m.slots[i];
            if (have == null) {
                if (empty == 0) empty = 1 << i;
            } else if (TileMachine.same(have, s)) return have.stackSize < Math.min(64, have.getMaxStackSize()) ? 1 << i : 0;
        }
        return empty;
    }

    @Override
    boolean takes(Fluid f) {
        return f != null && machine() != null && GoodGeneratorRecipeMaps.naquadahFuelRefineFactoryRecipes.containsInput(f);
    }

    @Override
    String[] pages() {
        return machine() == null ? new String[0]
            : new String[] { GoodGeneratorRecipeMaps.naquadahFuelRefineFactoryRecipes.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine base) {
        int lanes = base instanceof TileGrandMachine ? parallel((TileGrandMachine) base) : 1;
        return lanes == 1 ? "Needs 72 field restriction coils of one grade" : "Coils of grade " + (lanes / 4) + ": up to " + lanes + " at once";
    }

    static int parallel(TileGrandMachine m) {
        return Math.max(1, 4 * fitted(m));
    }

    // VT forms its own spindle blocks. Keep the 72 native blocks as intact
    // hardware in dedicated sockets so world metadata is never applied to them.
    private static int fitted(TileGrandMachine m) {
        ItemStack a = m.slots[FIRST_COIL], b = m.slots[LAST_COIL];
        if (a == null || b == null || a == b || a.stackSize != 64 || b.stackSize < 8 || b.stackSize > 64
            || a.stackSize > a.getMaxStackSize() || b.stackSize > b.getMaxStackSize()) return 0;
        int tier = coil(a);
        return tier > 0 && coil(b) == tier ? tier : 0;
    }

    private static int frame(TileGrandMachine m) {
        World w = m.getWorldObj();
        if (w == null || w.isRemote || m.length != 9 || m.facing < 2 || m.facing > 5
            || m.yCoord < 0 || m.yCoord > 247) return 0;
        ForgeDirection f = ForgeDirection.getOrientation(m.facing);
        int cx = m.xCoord - 4 * f.offsetX, cz = m.zCoord - 4 * f.offsetZ;
        return w.checkChunksExist(cx - 4, m.yCoord, cz - 4, cx + 4, m.yCoord + 8, cz + 4) ? fitted(m) : 0;
    }

    private static long budget(TileGrandMachine m) {
        return Math.min(m.amps(), 16) * m.volts();
    }

    private static boolean stop(TileGrandMachine m, int why) {
        m.why = why;
        return false;
    }

    private static boolean clean(FluidStack s) {
        return s != null && s.amount > 0 && s.tag == null && s.getFluid() != null
            && FluidRegistry.getFluid(s.getFluid().getName()) == s.getFluid();
    }

    private static int product(FluidStack f) {
        if (!clean(f)) return 0;
        if (f.isFluidEqual(GGMaterial.naquadahBasedFuelMkIII.getFluidOrGas(1))) return 3;
        if (f.isFluidEqual(GGMaterial.naquadahBasedFuelMkIV.getFluidOrGas(1))) return 4;
        if (f.isFluidEqual(GGMaterial.naquadahBasedFuelMkV.getFluidOrGas(1))) return 5;
        if (f.isFluidEqual(GGMaterial.naquadahBasedFuelMkVI.getFluidOrGas(1))) return 6;
        return 0;
    }

    static boolean ready(TileGrandMachine m) {
        TileRecipeMachine.Job j = m.job;
        if (j == null) return true;
        NBTTagCompound e = j.extra;
        if (machine() == null || m.kind() != GrandKind.NAQUADAH_REFINERY || m.mode != 0 || e == null
            || j.eut <= 0 || j.power <= 0 || !Double.isFinite(j.power) || j.total < 1 || !Double.isFinite(j.total)
            || !Double.isFinite(j.done) || j.done < 0 || j.done >= j.total || j.made != 0
            || j.out.length != 0 || j.fluid.length != 1 || j.fluidChance.length != 1 || j.fluidChance[0] != 10000
            || !clean(j.fluid[0]) || j.parallel < 1 || j.parallel != e.getInteger("Orders")
            || j.eut != e.getInteger("RecipeEU") || j.power != e.getDouble("JobEU") || j.total != e.getDouble("JobTicks")
            || j.fluid[0].amount != e.getInteger("Volume") || !j.fluid[0].getFluid().getName().equals(e.getString("Product")))
            return stop(m, TileRecipeMachine.STOPPED);
        int tier = e.getInteger("FieldCoil");
        int core = e.getInteger("Core");
        if (core < 9 || m.tier() < core || j.power > budget(m) || j.eut > budget(m))
            return stop(m, TileSoloMachine.BETTER_CORE);
        if (tier < 1 || tier > 4 || frame(m) < tier)
            return stop(m, TileSoloMachine.LACKS);
        long amount = (long) j.parallel * j.fluid[0].amount;
        if (amount > m.fluidCap() || m.add(m.fluidOut, j.fluid[0], (int) amount, false) != amount)
            return stop(m, TileRecipeMachine.FULL);
        m.why = 0;
        return true;
    }

    private static int gates(TileGrandMachine m, GTRecipe r) {
        if (r == null || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mEUt < 1 || r.mDuration < 1
            || r.mNeedsEmptyOutput || r.mSpecialItems != null || r.mOutputs.length != 0
            || r.mInputs.length < 1 || r.mInputs.length > 6 || r.mFluidInputs.length < 1 || r.mFluidInputs.length > 4
            || r.mFluidOutputs.length != 1 || r.getFluidOutputChance(0) != 10000 || product(r.mFluidOutputs[0]) == 0)
            return TileRecipeMachine.IDLE;
        if (r.mEUt > budget(m)) return TileSoloMachine.BETTER_CORE;
        if (r.getMetadata(GTRecipeConstants.RESEARCH_ITEM) != null || r.getMetadata(GTRecipeConstants.SCANNING) != null
            || r.getMetadata(GTRecipeConstants.RESEARCH_STATION_DATA) != null) return TileSoloMachine.NO_RESEARCH;
        if (Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.LOW_GRAVITY))) return TileSoloMachine.NO_LOW_GRAVITY;
        if (Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.CLEANROOM))) return TileSoloMachine.NO_CLEANROOM;
        if (r.mSpecialValue < 1 || r.mSpecialValue > 4
            || r.getMetadataOrDefault(GTRecipeConstants.NFR_COIL_TIER, r.mSpecialValue) != r.mSpecialValue)
            return TileSoloMachine.LACKS;
        for (int i = 0; i < r.mInputs.length; i++) {
            ItemStack s = r.mInputs[i];
            if (s == null || s.getItem() == null || s.stackSize < 1 || s.stackSize > 64 || s.hasTagCompound()
                || GTUtility.isAnyIntegratedCircuit(s) || r.getInputChance(i) != 10000) return TileRecipeMachine.IDLE;
        }
        for (int i = 0; i < r.mFluidInputs.length; i++)
            if (!clean(r.mFluidInputs[i]) || r.mFluidInputs[i].amount > m.fluidCap() || r.getFluidInputChance(i) != 10000)
                return TileRecipeMachine.IDLE;
        return SoloRecipes.refuses(m, r);
    }

    /** Preserve the actual GT matcher's pooling and substitutions, but let only
     * copies see its debits until both item and fluid totals have been checked. */
    private static final class Stock {
        final List<ItemStack> items = new ArrayList<>();
        final List<FluidStack> fluids = new ArrayList<>();
        final int[] bins = new int[FIRST_COIL];
        final int[] tanks;

        Stock(TileGrandMachine m) {
            tanks = new int[m.fluidIn.length];
        }

        boolean read(TileGrandMachine m) {
            for (int i = 0; i < bins.length; i++) {
                ItemStack s = m.slots[i];
                if (s == null) continue;
                if (s.getItem() == null || s.hasTagCompound() || s.stackSize < 1 || s.stackSize > Math.min(64, s.getMaxStackSize())
                    || coil(s) > 0 || GTUtility.isAnyIntegratedCircuit(s)) return false;
                for (int k = 0; k < i; k++) if (s == m.slots[k]) return false;
                bins[items.size()] = i;
                items.add(s.copy());
            }
            if (items.isEmpty()) return false;
            for (int i = 0; i < tanks.length; i++) {
                FluidStack f = m.fluidIn[i];
                if (f == null) continue;
                if (!clean(f) || f.amount > m.fluidCap()) return false;
                for (int k = 0; k < i; k++) if (f == m.fluidIn[k]) return false;
                tanks[fluids.size()] = i;
                fluids.add(f.copy());
            }
            return !fluids.isEmpty();
        }

        boolean exact(TileGrandMachine m, GTRecipe r, int orders) {
            long wanted = 0, used = 0;
            for (ItemStack s : r.mInputs) wanted += s.stackSize;
            for (int i = 0; i < items.size(); i++) {
                ItemStack s = m.slots[bins[i]];
                ItemStack left = items.get(i);
                if (left.stackSize < 0 || left.stackSize > s.stackSize || !TileMachine.same(s, left)) return false;
                used += s.stackSize - left.stackSize;
            }
            if (used != wanted * orders) return false;
            wanted = used = 0;
            for (FluidStack f : r.mFluidInputs) wanted += f.amount;
            for (int i = 0; i < fluids.size(); i++) {
                FluidStack f = m.fluidIn[tanks[i]];
                FluidStack left = fluids.get(i);
                if (left.amount < 0 || left.amount > f.amount || !f.isFluidEqual(left)) return false;
                used += f.amount - left.amount;
            }
            return used == wanted * orders;
        }

        void commit(TileGrandMachine m) {
            for (int i = 0; i < items.size(); i++) {
                int left = items.get(i).stackSize;
                if (left == 0) m.slots[bins[i]] = null;
                else m.slots[bins[i]].stackSize = left;
            }
            for (int i = 0; i < fluids.size(); i++) {
                int left = fluids.get(i).amount;
                if (left == 0) m.fluidIn[tanks[i]] = null;
                else m.fluidIn[tanks[i]].amount = left;
            }
        }
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine base) {
        if (!(base instanceof TileGrandMachine)) return null;
        TileGrandMachine m = (TileGrandMachine) base;
        m.why = TileRecipeMachine.IDLE;
        if (m.kind() != GrandKind.NAQUADAH_REFINERY || m.job != null || m.mode != 0 || m.length != 9 || m.holding
            || m.getWorldObj() == null || m.getWorldObj().isRemote || !m.allowed() || !MachineProfile.canRun(m)
            || machine() == null) return null;
        if (m.circuit != 0) {
            m.why = TileSoloMachine.PICK;
            return null;
        }
        if (m.tier() < 9 || budget(m) <= 0) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        Stock stock = new Stock(m);
        if (!stock.read(m)) return null;
        ItemStack[] items = stock.items.toArray(new ItemStack[0]);
        FluidStack[] fluids = stock.fluids.toArray(new FluidStack[0]);
        GTRecipe r = GoodGeneratorRecipeMaps.naquadahFuelRefineFactoryRecipes.findRecipeQuery()
            .items(items).fluids(fluids).voltage(budget(m)).find();
        m.why = gates(m, r);
        if (m.why != 0) return null;
        FluidStack output = r.mFluidOutputs[0];
        int room = m.add(m.fluidOut, output, m.fluidCap(), false) / output.amount;
        if (room <= 0) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        int tier = frame(m);
        if (tier < r.mSpecialValue) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        // Unlimited input tier skips, with four lanes per field coil tier. The
        // standard VT clock handles paid magic separately from electrical OCs.
        int possible = (int) Math.min(4 * tier, budget(m) / r.mEUt);
        int lanes = (int) Math.min(Math.min(room, possible), r.maxParallelCalculatedByInputs(possible, fluids, items));
        if (lanes < 1) return null;
        long rate = (long) lanes * r.mEUt;
        double ticks = r.mDuration * .5; // half the time at the same EU a tick
        for (int oc = tier - r.mSpecialValue; oc > 0 && rate <= budget(m) / 4 && ticks > 1; oc--) {
            rate *= 4;
            ticks /= 4;
        }
        int limit = Math.min(room, (int) Math.min(100000, lanes * Math.ceil(TileSoloMachine.BATCH / ticks)));
        int orders = (int) Math.min(limit, r.maxParallelCalculatedByInputs(limit, fluids, items));
        if (orders < lanes) return null;
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.out = new ItemStack[0];
        j.chance = new int[0];
        j.fluid = new FluidStack[] { output.copy() };
        j.fluidChance = new int[] { 10000 };
        j.eut = r.mEUt;
        j.parallel = orders;
        j.power = rate;
        j.total = ticks * orders / lanes;
        TileSoloMachine.wholeBatch(j);
        if (!Double.isFinite(j.power) || j.power <= 0 || j.power > budget(m) || j.total < 1) return null;
        j.extra = new NBTTagCompound();
        j.extra.setInteger("Core", m.tier());
        j.extra.setInteger("FieldCoil", tier);
        j.extra.setInteger("Orders", orders);
        j.extra.setInteger("RecipeEU", r.mEUt);
        j.extra.setDouble("JobEU", j.power);
        j.extra.setDouble("JobTicks", j.total);
        j.extra.setInteger("Volume", output.amount);
        j.extra.setString("Product", output.getFluid().getName());
        r.consumeInput(orders, fluids, items);
        if (!stock.exact(m, r, orders)) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        stock.commit(m);
        m.last = r;
        m.saveSoon();
        return j;
    }
}
