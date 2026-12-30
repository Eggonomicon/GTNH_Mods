package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import bartworks.API.recipe.BartWorksRecipeMaps;
import bartworks.common.tileentities.tiered.MTEBioLab;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.common.blocks.ItemMachines;

/** Only the ordinary game recipe map. Private controller actions and display
 * entries remain on their original machine. Keep the rolled item's exact tag. */
final class BioLabWork extends SoloWork {
    private static MTEBioLab machine() {
        if (!MachineProfile.gregTech()) return null;
        try {
            int id = MetaTileEntityIDs.BioLab_HV.ID;
            if (id != 12699 || id >= GregTechAPI.METATILEENTITIES.length) return null;
            IMetaTileEntity g = GregTechAPI.METATILEENTITIES[id];
            if (g == null || g.getClass() != MTEBioLab.class
                || BartWorksRecipeMaps.bioLabRecipes == null) return null;
            MTEBioLab lab = (MTEBioLab) g;
            return lab.getRecipeMap() == BartWorksRecipeMaps.bioLabRecipes ? lab : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static ItemStack donor() {
        MTEBioLab g = machine();
        if (g == null) return null;
        try {
            ItemStack s = g.getStackForm(1L);
            return s != null && s.stackSize == 1 && s.getItemDamage() == MetaTileEntityIDs.BioLab_HV.ID
                && ItemMachines.getMetaTileEntity(s) == g ? s : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static boolean available() {
        return donor() != null;
    }

    private static boolean clean(FluidStack f) {
        return f != null && f.getFluid() != null && f.tag == null && f.amount > 0
            && FluidRegistry.getFluid(f.getFluid().getName()) == f.getFluid();
    }

    private static boolean ordinary(GTRecipe r) {
        if (r == null || r.mFakeRecipe || !r.mEnabled || r.mHidden || r.mNeedsEmptyOutput || r.mSpecialItems != null
            || r.mSpecialValue != 0 || r.mDuration < 1 || r.mEUt < 1 || r.mInputs.length != 2
            || r.mFluidInputs.length != 1 || !clean(r.mFluidInputs[0]) || r.getFluidInputChance(0) != 10000
            || r.mFluidOutputs.length != 0 || r.mOutputs.length < 1 || r.mOutputs.length > 2
            || r.getMetadata(GTRecipeConstants.RESEARCH_ITEM) != null || r.getMetadata(GTRecipeConstants.SCANNING) != null
            || r.getMetadata(GTRecipeConstants.RESEARCH_STATION_DATA) != null
            || Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.LOW_GRAVITY))
            || Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.CLEANROOM))) return false;
        for (int i = 0; i < r.mInputs.length; i++) {
            ItemStack s = r.mInputs[i];
            if (s == null || s.getItem() == null || s.stackSize < 1 || s.stackSize > 64 || r.getInputChance(i) != 10000
                || GTUtility.isAnyIntegratedCircuit(s)) return false;
        }
        if (!ItemList.EmptyPetriDish.isStackEqual(r.mInputs[0], false, false)) return false;
        for (int i = 0; i < r.mOutputs.length; i++) {
            ItemStack s = r.mOutputs[i];
            int chance = r.getOutputChance(i);
            if (s == null || s.getItem() == null || s.stackSize != 1 || chance < 1 || chance > 10000
                || i > 0 && chance != 10000) return false;
        }
        return true;
    }

    // Delay the small index until a real input query after GT recipe loading.
    // The execution path always rechecks the live map, including removal and disabling.
    private volatile GTRecipe[] accepted;

    private GTRecipe[] index() {
        GTRecipe[] choices = accepted;
        if (choices != null) return choices;
        List<GTRecipe> list = new ArrayList<>();
        for (GTRecipe r : BartWorksRecipeMaps.bioLabRecipes.getAllRecipes()) if (ordinary(r)) list.add(r);
        choices = list.toArray(new GTRecipe[0]);
        if (choices.length > 0) accepted = choices;
        return choices;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        if (mode != 0 || s == null || s.getItem() == null || machine() == null || GTUtility.isAnyIntegratedCircuit(s))
            return false;
        for (GTRecipe r : index()) if (r.mEnabled && !r.mFakeRecipe && !r.mHidden)
            for (ItemStack ingredient : r.mInputs) if (TileMachine.same(ingredient, s)) return true;
        return false;
    }

    @Override
    boolean takes(Fluid f) {
        if (f != null && machine() != null)
            for (GTRecipe r : index()) if (r.mEnabled && !r.mHidden && !r.mFakeRecipe && r.mFluidInputs[0].getFluid() == f)
                return true;
        return false;
    }

    @Override
    String[] pages() {
        return machine() == null ? new String[0] : new String[] { BartWorksRecipeMaps.bioLabRecipes.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine m) {
        return "HV | ordinary rows, no module";
    }

    private static boolean pause(TileSoloMachine m, int why) {
        m.why = why;
        return false;
    }

    static boolean ready(TileSoloMachine m) {
        TileRecipeMachine.Job j = m.job;
        if (j == null) return true;
        NBTTagCompound e = j.extra;
        if (machine() == null || m.kind() != SoloKind.BIO_LAB || e == null || m.mode != 0 || m.circuit != 0
            || j.parallel < 1 || j.parallel > TileSoloMachine.BATCH || j.parallel != e.getInteger("Orders")
            || j.eut <= 0 || !Double.isFinite(j.power) || j.power <= 0 || e.getDouble("JobEU") != j.power
            || !Double.isFinite(j.total) || j.total < 1 || e.getDouble("JobTicks") != j.total
            || j.out.length < 1 || j.out.length > 2 || j.out.length != j.chance.length || j.fluid.length != 0
            || j.chance[0] <= 0 || j.chance[0] > 10000 || j.chance[0] != e.getInteger("Chance")
            || j.out.length == 2 && j.chance[1] != 10000) return pause(m, TileRecipeMachine.STOPPED);
        if (e.getInteger("Core") < 3 || m.tier() < e.getInteger("Core") || j.eut > m.volts()
            || j.power > m.volts() * m.amps()) return pause(m, TileSoloMachine.BETTER_CORE);
        if (j.total - j.done <= 12 && !m.fits(j.out, j.fluid, j.parallel)) return pause(m, TileRecipeMachine.FULL);
        m.why = 0;
        return true;
    }

    /** Preserve the actual GT matcher's pooling and substitutions, but let only
     * copies see its debits until both item and fluid totals have been checked. */
    private static final class Stock {
        final List<ItemStack> items = new ArrayList<>();
        final List<FluidStack> fluids = new ArrayList<>();
        final int[] bins = new int[TileRecipeMachine.IN];
        final int[] tanks;

        Stock(TileSoloMachine m) {
            tanks = new int[m.fluidIn.length];
        }

        boolean read(TileSoloMachine m) {
            for (int i = 0; i < bins.length; i++) {
                ItemStack s = m.slots[i];
                if (s == null) continue;
                if (s.getItem() == null || s.stackSize < 1 || s.stackSize > Math.min(64, s.getMaxStackSize())
                    || GTUtility.isAnyIntegratedCircuit(s)) return false;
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

        boolean exact(TileSoloMachine m, GTRecipe r, int orders) {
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

        void commit(TileSoloMachine m) {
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
    TileRecipeMachine.Job start(TileSoloMachine m) {
        m.why = TileRecipeMachine.IDLE;
        if (m.kind() != SoloKind.BIO_LAB || m.job != null || m.mode != 0 || m.holding || !m.allowed()
            || m.getWorldObj() == null || m.getWorldObj().isRemote || !MachineProfile.canRun(m) || machine() == null)
            return null;
        if (m.circuit != 0) {
            m.why = TileSoloMachine.PICK;
            return null;
        }
        if (m.tier() < 3) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        Stock stock = new Stock(m);
        if (!stock.read(m)) return null;
        ItemStack[] items = stock.items.toArray(new ItemStack[0]);
        FluidStack[] fluids = stock.fluids.toArray(new FluidStack[0]);
        GTRecipe r = BartWorksRecipeMaps.bioLabRecipes.findRecipeQuery()
            .items(items).fluids(fluids).specialSlot(null).voltage(m.volts()).find();
        if (!ordinary(r) || r.mEUt > m.volts() || SoloRecipes.refuses(m, r) != 0
            || !(r.maxParallelCalculatedByInputs(1, fluids, items) >= 1)) return null;
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.fluid = new FluidStack[0];
        j.fluidChance = new int[0];
        j.out = new ItemStack[r.mOutputs.length];
        j.chance = new int[j.out.length];
        for (int i = 0; i < j.out.length; i++) {
            j.out[i] = r.mOutputs[i].copy();
            j.chance[i] = r.getOutputChance(i);
        }
        j.parallel = 1;
        m.plan(j, r.mEUt, 1, r.mDuration);
        if (!(j.total >= 1) || !Double.isFinite(j.total) || !Double.isFinite(j.power) || j.power <= 0
            || j.power > m.volts() * m.amps()) return null;
        int limit = (int) Math.ceil(TileSoloMachine.BATCH / j.total);
        int n = (int) Math.min(limit, r.maxParallelCalculatedByInputs(limit, fluids, items));
        while (n > 0 && !m.fits(j.out, j.fluid, n)) n--;
        if (n == 0) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        j.parallel = n;
        j.total *= n;
        TileSoloMachine.wholeBatch(j);
        j.extra = new NBTTagCompound();
        j.extra.setInteger("Core", m.tier());
        j.extra.setInteger("Orders", n);
        j.extra.setInteger("Chance", j.chance[0]);
        j.extra.setDouble("JobEU", j.power);
        j.extra.setDouble("JobTicks", j.total);
        r.consumeInput(n, fluids, items);
        if (!stock.exact(m, r, n)) return null;
        stock.commit(m);
        m.last = r;
        m.why = 0;
        m.saveSoon();
        return j;
    }
}
