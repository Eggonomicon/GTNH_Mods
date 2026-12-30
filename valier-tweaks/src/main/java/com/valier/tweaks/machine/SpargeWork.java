package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.ItemList;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.common.blocks.ItemMachines;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.processing.MTESpargeTower;

/** One ordered seven-fluid distillation. The ordinary job stores the already rolled output stacks. */
final class SpargeWork extends SoloWork {
    private static final ItemStack[] NO_ITEMS = new ItemStack[0];
    private static final int[] NO_CHANCE = new int[0];
    private static final String MARK = "Sparge69";
    private final ItemStack exterior, maintenance;

    static ItemStack donor() {
        if (!MachineProfile.gregTech()) return null;
        try {
            if (!GregtechItemList.Controller_Sparge_Tower.hasBeenSet()) return null;
            ItemStack stack = GregtechItemList.Controller_Sparge_Tower.get(1L);
            if (!plain(stack) || stack.stackSize != 1 || stack.getItemDamage() != 31035) return null;
            Object device = ItemMachines.getMetaTileEntity(stack);
            if (!(device instanceof MTESpargeTower) || RecipeMaps.spargeTowerRecipes == null
                || ((MTESpargeTower)device).getRecipeMap() != RecipeMaps.spargeTowerRecipes) return null;
            return stack;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            return donor() != null && GregtechItemList.Casing_Sparge_Tower_Exterior.hasBeenSet()
                && plain(GregtechItemList.Casing_Sparge_Tower_Exterior.get(45L))
                && ItemList.Hatch_Maintenance.hasBeenSet() && plain(ItemList.Hatch_Maintenance.get(1L))
                && RecipeMaps.spargeTowerRecipes.getAmperage() == 1;
        } catch (RuntimeException | LinkageError missing) {
            return false;
        }
    }

    SpargeWork() {
        exterior = GregtechItemList.Casing_Sparge_Tower_Exterior.get(1L);
        maintenance = ItemList.Hatch_Maintenance.get(1L);
    }

    private static boolean plain(ItemStack s) {
        return s != null && s.getItem() != null && !s.hasTagCompound() && s.stackSize > 0
            && s.stackSize <= Math.min(64, s.getMaxStackSize());
    }

    private boolean part(int i, ItemStack s) {
        return plain(s) && (i == 0 ? s.isItemEqual(exterior) : i == 1 && s.stackSize == 1 && s.isItemEqual(maintenance));
    }

    static boolean slot(int i, ItemStack s) {
        if (i < 0 || i > 1 || !MachineProfile.gregTech()) return false;
        SoloWork work = GrandWork.of(GrandKind.SPARGE);
        return work instanceof SpargeWork && ((SpargeWork)work).part(i, s);
    }

    @Override boolean takes(ItemStack[] make, int mode, ItemStack s) { return false; }

    @Override boolean takes(Fluid f) {
        return f != null && FluidRegistry.getFluid(f.getName()) == f && RecipeMaps.spargeTowerRecipes.containsInput(f);
    }

    @Override String[] pages() { return new String[] { RecipeMaps.spargeTowerRecipes.unlocalizedName }; }

    @Override String note(TileSoloMachine m) {
        if (m.tier() < 5) return "Needs an IV core";
        if (!part(0, m.slots[0]) || m.slots[0].stackSize < 45) return "45 tower exteriors in slot 1";
        if (!part(1, m.slots[1])) return "Maintenance hatch in slot 2";
        if (m.status == TileRecipeMachine.FULL) return "Drain all seven products";
        if (m.status == TileSoloMachine.LACKS) return "Clear six central air spaces";
        return "Gas and salt. Seven fluid outputs.";
    }

    private static boolean clean(FluidStack f) {
        return f != null && f.tag == null && f.getFluid() != null
            && f.getFluid() == FluidRegistry.getFluid(f.getFluid().getName());
    }

    private static int maximum(GTRecipe r) {
        return r.getMetadataOrDefault(GTRecipeConstants.SPARGE_MAX_BYPRODUCT, 0);
    }

    /** The supplier's output placeholders can have zero amount, or carry its previous roll.
     * Only the first amount and the identities are authoritative. Never write through the shared array. */
    private static boolean route(GTRecipe r) {
        if (r == null || r.mFakeRecipe || r.mHidden || !r.mEnabled || r.mNeedsEmptyOutput || r.mSpecialItems != null
            || r.mSpecialValue != 0 || r.mDuration <= 0 || r.mEUt <= 0 || r.mInputs.length != 0 || r.mOutputs.length != 0
            || r.mFluidInputs.length != 2 || r.mFluidOutputs.length != 7 || r.getFluidInputChance(0) != 10000
            || r.getFluidInputChance(1) != 10000 || r.getMetadata(GTRecipeConstants.RESEARCH_ITEM) != null
            || r.getMetadata(GTRecipeConstants.SCANNING) != null || r.getMetadata(GTRecipeConstants.RESEARCH_STATION_DATA) != null
            || Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.CLEANROOM))
            || Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.LOW_GRAVITY))) return false;
        FluidStack gas = r.mFluidInputs[0], salt = r.mFluidInputs[1];
        if (!clean(gas) || !clean(salt) || gas.isFluidEqual(salt) || salt.amount != 50) return false;
        int cap = maximum(r);
        if (!(gas.amount == 1000 && cap == 200 || gas.amount == 100 && (cap == 10 || cap == 20))) return false;
        for (int i = 0; i < 7; ++i) {
            FluidStack f = r.mFluidOutputs[i];
            if (!clean(f) || f.isFluidEqual(salt) || r.getFluidOutputChance(i) != 10000) return false;
            for (int k = 0; k < i; ++k) if (r.mFluidOutputs[k].isFluidEqual(f)) return false;
        }
        return r.mFluidOutputs[0].amount == salt.amount && r.mFluidOutputs[1].isFluidEqual(gas);
    }

    private boolean setup(TileGrandMachine m) {
        m.why = TileRecipeMachine.STOPPED;
        if (m.getWorldObj() == null || m.getWorldObj().isRemote || m.isInvalid() || m.unloaded
            || m.kind() != GrandKind.SPARGE || m.length != 3 || m.mode != 0 || m.facing < 2 || m.facing > 5
            || !m.allowed() || !MachineProfile.canRun(m)) return false;
        if (m.tier() < 5) {
            m.why = TileSoloMachine.BETTER_CORE;
            return false;
        }
        m.why = TileSoloMachine.LACKS;
        if (!part(0, m.slots[0]) || m.slots[0].stackSize < 45 || !part(1, m.slots[1])) return false;
        for (int i = 2; i < TileRecipeMachine.IN; ++i) if (m.slots[i] != null) return false;
        m.why = 0;
        return true;
    }

    private static boolean open(TileGrandMachine m) {
        World world = m.getWorldObj();
        ForgeDirection front = ForgeDirection.getOrientation(m.facing);
        int x = m.xCoord - front.offsetX, z = m.zCoord - front.offsetZ;
        if (m.yCoord < 0 || m.yCoord > 248 || !world.blockExists(x, m.yCoord + 1, z)) return false;
        for (int i = 1; i <= 6; ++i) if (!world.isAirBlock(x, m.yCoord + i, z)) return false;
        return true;
    }

    /** Reserve the maxima before rolling so a partly full outlet cannot select a favorable draw. */
    private static FluidStack[] reserve(GTRecipe r) {
        FluidStack[] f = new FluidStack[7];
        for (int i = 0; i < 7; ++i) {
            f[i] = r.mFluidOutputs[i].copy();
            if (i == 1) f[i].amount = r.mFluidInputs[0].amount - 5;
            else if (i > 1) f[i].amount = maximum(r);
        }
        return f;
    }

    private static void split(FluidStack[] f, int gas, int cap, java.util.Random rng) {
        int remaining = gas;
        for (int i = 2; i < f.length; i++) {
            int n = 1 + rng.nextInt(Math.min(cap, remaining - 1));
            f[i].amount = n;
            remaining -= n;
        }
        f[1].amount = remaining;
    }

    private static int tank(TileGrandMachine m, FluidStack f) {
        for (int i = 0; i < m.fluidIn.length; ++i) {
            FluidStack s = m.fluidIn[i];
            if (clean(s) && s.isFluidEqual(f) && s.amount >= f.amount && s.amount <= m.fluidCap()) return i;
        }
        return -1;
    }

    /** The only cache is a reference to the current job and its source recipe, invalidated across unload. */
    private static final class Active {
        final TileRecipeMachine.Job job;
        final GTRecipe row;
        Active(TileRecipeMachine.Job j, GTRecipe r) { job = j; row = r; }
    }

    private static boolean matches(TileRecipeMachine.Job j, GTRecipe r) {
        if (!route(r) || maximum(r) != j.extra.getInteger("Cap") || j.eut != r.mEUt
            || !j.extra.getString("Gas").equals(r.mFluidInputs[0].getFluid().getName())
            || !j.extra.getString("Salt").equals(r.mFluidInputs[1].getFluid().getName())) return false;
        int sum = 0;
        for (int i = 0; i < 7; ++i) {
            FluidStack s = j.fluid[i];
            if (!clean(s) || !s.isFluidEqual(r.mFluidOutputs[i]) || j.fluidChance[i] != 10000 || s.amount < 1
                || s.amount > (i == 0 ? 50 : i == 1 ? r.mFluidInputs[0].amount : maximum(r))) return false;
            if (i > 0) sum += s.amount;
        }
        return sum == r.mFluidInputs[0].amount && j.fluid[0].amount == 50;
    }

    static boolean ready(TileGrandMachine m) {
        SoloWork worker = GrandWork.of(GrandKind.SPARGE);
        if (!(worker instanceof SpargeWork)) return false;
        TileRecipeMachine.Job j = m.job;
        if (j == null) return true;
        if (m.live instanceof Active && ((Active) m.live).job == j && m.status == TileRecipeMachine.RUNNING && !m.changed && m.clock % 20 != 0 && j.total - j.done > 10 && m.allowed()) {
            m.why = 0; // all of the below once a second is enough
            return true;
        }
        SpargeWork w = (SpargeWork)worker;
        if (!w.setup(m)) return false;
        m.why = TileRecipeMachine.STOPPED;
        NBTTagCompound t = j.extra;
        if (t == null || !t.getBoolean(MARK) || j.out.length != 0 || j.fluid.length != 7 || j.fluidChance.length != 7
            || j.parallel != 1 || j.count() != 1 || !(j.power > 0) || !Double.isFinite(j.power)
            || !(j.total >= 1) || !Double.isFinite(j.total) || !Double.isFinite(j.done) || j.done < 0 || j.done >= j.total
            || j.power != t.getDouble("Power") || j.total != t.getDouble("Ticks")) return false;
        if (t.getInteger("Core") < 5 || m.tier() < t.getInteger("Core")) {
            m.why = TileSoloMachine.BETTER_CORE;
            return false;
        }
        Active active = m.live instanceof Active ? (Active)m.live : null;
        boolean restored = active == null || active.job != j;
        if (restored) {
            for (GTRecipe r : RecipeMaps.spargeTowerRecipes.getAllRecipes()) {
                if (matches(j, r)) {
                    m.live = active = new Active(j, r);
                    break;
                }
            }
            if (active == null || active.job != j) return false;
        }
        if (!active.row.mEnabled || active.row.mFakeRecipe) return false;
        boolean last = j.total - j.done <= 8;
        if (restored || m.clock % 20 == 0 || last || m.status == TileSoloMachine.LACKS) {
            if (!open(m)) {
                m.why = TileSoloMachine.LACKS;
                return false;
            }
        }
        if (restored || last || m.status == TileRecipeMachine.FULL || m.changed) {
            if (!m.fits(j.out, j.fluid, 1)) {
                m.why = TileRecipeMachine.FULL;
                return false;
            }
        }
        m.why = 0;
        return true;
    }

    @Override TileRecipeMachine.Job start(TileSoloMachine tile) {
        if (!(tile instanceof TileGrandMachine) || tile.job != null || !MachineProfile.gregTech()) return null;
        TileGrandMachine m = (TileGrandMachine)tile;
        int present = 0;
        for (int i = 0; i < m.fluidIn.length; i++) {
            FluidStack f = m.fluidIn[i];
            if (f == null) continue;
            if (!clean(f) || f.amount <= 0 || f.amount > m.fluidCap()) return null;
            for (int k = 0; k < i; k++) if (f == m.fluidIn[k]) return null;
            present++;
        }
        if (present < 2 || m.holding || !setup(m)) return null;
        if (!open(m)) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        for (GTRecipe r : RecipeMaps.spargeTowerRecipes.getAllRecipes()) {
            if (!route(r) || r.mEUt > m.volts() || SoloRecipes.refuses(m, r) != 0) continue;
            int i = tank(m, r.mFluidInputs[0]), k = tank(m, r.mFluidInputs[1]);
            if (i < 0 || k < 0 || i == k) continue;
            FluidStack[] inputs = {m.fluidIn[i].copy(), m.fluidIn[k].copy()};
            if (!(r.maxParallelCalculatedByInputs(1, inputs, NO_ITEMS) >= 1)) continue;
            TileRecipeMachine.Job j = new TileRecipeMachine.Job();
            j.out = NO_ITEMS;
            j.chance = NO_CHANCE;
            j.fluid = reserve(r);
            if (!m.fits(j.out, j.fluid, 1)) {
                m.why = TileRecipeMachine.FULL;
                return null;
            }
            j.fluidChance = new int[7];
            java.util.Arrays.fill(j.fluidChance, 10000);
            j.parallel = 1;
            m.plan(j, r.mEUt, 1, r.mDuration);
            TileSoloMachine.wholeBatch(j);
            if (!(j.power > 0) || !Double.isFinite(j.power) || !(j.total >= 1)
                || !Double.isFinite(j.total) || j.power > m.volts() * (double)m.amps()) return null;
            int gas = r.mFluidInputs[0].amount, salt = r.mFluidInputs[1].amount;
            int gasLeft = inputs[0].amount - gas, saltLeft = inputs[1].amount - salt;
            r.consumeInput(1, inputs, NO_ITEMS);
            if (inputs[0] == null || inputs[1] == null || inputs[0].amount != gasLeft || inputs[1].amount != saltLeft)
                return null;
            j.extra = new NBTTagCompound();
            j.extra.setBoolean(MARK, true);
            j.extra.setInteger("Core", m.tier());
            j.extra.setInteger("Cap", maximum(r));
            j.extra.setString("Gas", m.fluidIn[i].getFluid().getName());
            j.extra.setString("Salt", m.fluidIn[k].getFluid().getName());
            j.extra.setDouble("Power", j.power);
            j.extra.setDouble("Ticks", j.total);
            split(j.fluid, gas, maximum(r), m.getWorldObj().rand);
            if (gasLeft == 0) m.fluidIn[i] = null;
            else m.fluidIn[i].amount = gasLeft;
            if (saltLeft == 0) m.fluidIn[k] = null;
            else m.fluidIn[k].amount = saltLeft;
            m.live = new Active(j, r);
            m.saveSoon();
            return j;
        }
        return null;
    }

    @Override void done(TileSoloMachine m, TileRecipeMachine.Job j) {
        ((TileGrandMachine)m).live = null;
        j.bonus = j.done;
    }
}
