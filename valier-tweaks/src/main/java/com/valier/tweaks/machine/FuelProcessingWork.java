package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import gregtech.GTMod;
import gregtech.api.enums.ItemList;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchMuffler;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.pollution.Pollution;
import gregtech.common.pollution.PollutionConfig;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.MTERefinery;

/** Shared Valier tanks. A single registered fuel row, the fixtures and the normal paid clock. */
final class FuelProcessingWork extends SoloWork {
    private static final String MARK = "Refinery71";
    private static final String VENT = "RefineryVent71";
    private static final ItemStack[] NONE = new ItemStack[0];
    private static final int[] NEED = {17, 7, 5, 4, 1, 1, 1, 1, 1};

    private static boolean plain(ItemStack s) {
        return s != null && s.getItem() != null && !s.hasTagCompound() && s.stackSize > 0
            && s.stackSize <= Math.min(64, s.getMaxStackSize());
    }

    private static ItemStack pick(GregtechItemList item, int n) {
        return item.hasBeenSet() ? item.get(n) : null;
    }

    private static ItemStack pick(ItemList item) {
        return item.hasBeenSet() ? item.get(1L) : null;
    }

    private static ItemStack get(int slot) {
        if (!MachineProfile.gregTech()) return null;
        try {
            ItemStack s;
            switch (slot) {
                case -3: s = pick(ItemList.Hatch_Output_EV); break;
                case 7: case 8: case -2: s = pick(ItemList.Hatch_Input_EV); break;
                case -1:
                    s = pick(GregtechItemList.Industrial_FuelRefinery, 1);
                    if (!plain(s) || s.getItemDamage() != 835 || s.stackSize != 1) return null;
                    Object donor = ItemMachines.getMetaTileEntity(s);
                    if (!(donor instanceof MTERefinery) || RecipeMaps.fissionFuelProcessingRecipes == null
                        || ((MTERefinery)donor).getRecipeMap() != RecipeMaps.fissionFuelProcessingRecipes
                        || RecipeMaps.fissionFuelProcessingRecipes.getAmperage() != 1) return null;
                    break;
                case 0: s = pick(GregtechItemList.Casing_Refinery_External, 17); break;
                case 1: s = pick(GregtechItemList.Casing_Refinery_Structural, 7); break;
                case 2: s = pick(GregtechItemList.Casing_Refinery_Internal, 5); break;
                case 3: s = pick(GregtechItemList.Casing_Reactor_II, 4); break;
                case 4: s = pick(ItemList.Hatch_Maintenance); break;
                case 5: s = pick(ItemList.Hatch_Muffler_LuV); if (muffler(s) == null) return null; break;
                case 6: s = pick(ItemList.Hatch_Energy_EV); if (tier(s) != 4) return null; break;
                default: return null;
            }
            return plain(s) && s.stackSize == (slot < 0 ? 1 : NEED[slot]) ? s : null;
        } catch (RuntimeException | LinkageError absent) {
            return null;
        }
    }

    static ItemStack input() { return get(-2); }
    static ItemStack output() { return get(-3); }
    static ItemStack donor() { return get(-1); }
    static ItemStack stock(int i) { return i < 0 ? null : get(i); }
    static boolean available() {
        for (int i = -3; i < NEED.length; i++) if (get(i) == null) return false;
        return true;
    }

    private final ItemStack extension = input();
    private final ItemStack[] fixed = { stock(0), stock(1), stock(2), stock(3), stock(4), stock(5) };

    private static MTEHatchMuffler muffler(ItemStack s) {
        if (!plain(s) || s.stackSize != 1) return null;
        Object raw = ItemMachines.getMetaTileEntity(s);
        if (!(raw instanceof MTEHatchMuffler)) return null;
        MTEHatchMuffler m = (MTEHatchMuffler)raw;
        return m.mTier == 6 ? m : null;
    }

    private static int tier(ItemStack s) {
        if (!plain(s) || s.stackSize != 1) return 0;
        Object raw = ItemMachines.getMetaTileEntity(s);
        if (raw == null || raw.getClass() != MTEHatchEnergy.class) return 0;
        int t = ((MTEHatchEnergy)raw).mTier;
        return t >= 4 && t <= ItemVoltageCore.MAX && t < ItemList.HATCHES_ENERGY.length
            && ItemList.HATCHES_ENERGY[t].hasBeenSet() && ItemList.HATCHES_ENERGY[t].isStackEqual(s, false, false) ? t : 0;
    }

    private boolean accepts(int i, ItemStack s) {
        if (i < 0 || i >= NEED.length || !plain(s)) return false;
        if (i == 6) return tier(s) != 0;
        if (i > 6) return s.stackSize == 1 && s.isItemEqual(extension);
        return (i < 4 || s.stackSize == 1) && s.isItemEqual(fixed[i]);
    }

    static boolean slot(int i, ItemStack s) {
        if (!MachineProfile.gregTech()) return false;
        SoloWork w = GrandWork.of(GrandKind.FUEL_PROCESSING);
        return w instanceof FuelProcessingWork && ((FuelProcessingWork)w).accepts(i, s);
    }

    static int grade(TileGrandMachine m) {
        if (!MachineProfile.gregTech() || m.tier() < 4 || m.tier() > ItemVoltageCore.MAX
            || !ItemVoltageCore.is(m.slots[TileSoloMachine.CORE]) || m.slots[TileSoloMachine.CORE].stackSize != 1) return 0;
        return Math.min(m.tier(), tier(m.slots[6]));
    }

    static boolean supply(TileGrandMachine m, long voltage) {
        int grade = grade(m);
        return grade >= 4 && voltage > 0 && voltage <= ItemVoltageCore.volts(grade)
            && m.length == 3 && !m.unloaded && !m.isInvalid() && m.allowed() && MachineProfile.canRun(m);
    }

    @Override boolean takes(ItemStack[] make, int mode, ItemStack s) { return false; }

    @Override boolean takes(Fluid f) {
        return f != null && FluidRegistry.getFluid(f.getName()) == f && RecipeMaps.fissionFuelProcessingRecipes.containsInput(f);
    }

    @Override String[] pages() { return new String[] { RecipeMaps.fissionFuelProcessingRecipes.unlocalizedName }; }

    @Override String note(TileSoloMachine m) {
        if (m.tier() < 4 || tier(m.slots[6]) < 4 || m.status == TileSoloMachine.BETTER_CORE) return "Check the core and slot 7 energy hatch";
        String[] names = {"sealant", "structural", "containment", "shield", "maintenance", "LuV muffler"};
        for (int i = 0; i < names.length; i++) if (!accepts(i, m.slots[i]) || m.slots[i].stackSize < NEED[i])
            return "Slot " + (i + 1) + " needs " + NEED[i] + " " + names[i];
        if (m.status == TileRecipeMachine.FULL) return "Drain a product before switching";
        if (m.status == TileSoloMachine.LACKS) return "Check rear vent and EV hatches 8-9";
        return "One recipe, two to four fluids";
    }

    private static boolean clean(FluidStack s) {
        return s != null && s.amount > 0 && s.tag == null && s.getFluid() != null
            && FluidRegistry.getFluid(s.getFluid().getName()) == s.getFluid();
    }

    /** Limit distinct input and output ports to what this donor can pipe. */
    static boolean allows(FluidStack[] tanks, Fluid f, int limit) {
        if (f == null) return false;
        int n = 0;
        boolean present = false;
        for (FluidStack t : tanks) {
            if (t == null) continue;
            if (!clean(t) || ++n > limit) return false;
            if (t.getFluid() == f) present = true;
        }
        return n < limit || present;
    }

    private int ports(TileGrandMachine m) {
        int n = 2;
        for (int i = 7; i <= 8; i++) {
            ItemStack s = m.slots[i];
            if (s == null) continue;
            if (!accepts(i, s) || i == 8 && s == m.slots[7]) return 0;
            n++;
        }
        return n;
    }

    static boolean intake(TileGrandMachine m, FluidStack s) {
        if (!MachineProfile.gregTech() || !clean(s)) return false;
        SoloWork w = GrandWork.of(GrandKind.FUEL_PROCESSING);
        if (!(w instanceof FuelProcessingWork)) return false;
        int n = ((FuelProcessingWork)w).ports(m);
        return n >= 2 && w.takes(s.getFluid()) && allows(m.fluidIn, s.getFluid(), n);
    }

    private static boolean open(TileGrandMachine m) {
        World w = m.getWorldObj();
        if (w == null || w.isRemote || w.provider == null || m.facing < 2 || m.facing > 5 || m.yCoord < 0
            || m.yCoord + 7 >= w.getActualHeight() || m.length != 3 || m.unloaded || m.isInvalid() || m.checkIn != 0) return false;
        ForgeDirection front = ForgeDirection.getOrientation(m.facing);
        int x = m.xCoord - 3 * front.offsetX, z = m.zCoord - 3 * front.offsetZ;
        return w.blockExists(x + front.offsetX, m.yCoord + 1, z + front.offsetZ)
            && w.blockExists(x, m.yCoord + 1, z) && w.isAirBlock(x, m.yCoord + 1, z);
    }

    private int setup(TileGrandMachine m) {
        m.why = TileRecipeMachine.STOPPED;
        if (m.kind() != GrandKind.FUEL_PROCESSING || !MachineProfile.canRun(m) || m.mode != 0 || !m.allowed()) return 0;
        m.why = TileSoloMachine.BETTER_CORE;
        int t = grade(m);
        if (t < 4) return 0;
        m.why = TileSoloMachine.LACKS;
        for (int i = 0; i < fixed.length; ++i) if (!accepts(i, m.slots[i]) || m.slots[i].stackSize < NEED[i]) return 0;
        if (ports(m) < 2 || !open(m)) return 0;
        m.why = 0;
        return t;
    }

    /** The map is used as registered. Never strip recipe predicates to make an unsupported extension fit. */
    private static boolean route(GTRecipe r) {
        if (r == null || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mNeedsEmptyOutput || r.mSpecialValue != 0
            || r.mSpecialItems != null || r.mInputs.length != 0 || r.mOutputs.length != 0 || r.mDuration < 1
            || r.mEUt < 1 || r.mFluidInputs.length != 2 && r.mFluidInputs.length != 4 || r.mFluidOutputs.length != 1
            || !clean(r.mFluidOutputs[0]) || r.getFluidOutputChance(0) != 10000
            || r.getMetadata(GTRecipeConstants.RESEARCH_ITEM) != null || r.getMetadata(GTRecipeConstants.SCANNING) != null
            || r.getMetadata(GTRecipeConstants.RESEARCH_STATION_DATA) != null
            || r.getMetadataOrDefault(GTRecipeConstants.COMPRESSION_TIER, 0) != 0
            || Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.CLEANROOM))
            || Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.LOW_GRAVITY))) return false;
        int n = 0;
        for (int i = 0; i < r.mFluidInputs.length; ++i) {
            FluidStack s = r.mFluidInputs[i];
            if (!clean(s) || s.amount > 1000 || r.getFluidInputChance(i) != 10000 || s.isFluidEqual(r.mFluidOutputs[0])) return false;
            for (int k = 0; k < i; ++k) if (s.isFluidEqual(r.mFluidInputs[k])) return false;
            n += s.amount;
        }
        return n == 1000 && r.mFluidOutputs[0].amount == n;
    }

    private static boolean room(TileGrandMachine m, TileRecipeMachine.Job j) {
        return allows(m.fluidOut, j.fluid[0].getFluid(), 2) && m.add(m.fluidOut, j.fluid[0], j.fluid[0].amount, false) == j.fluid[0].amount;
    }

    private static final class Active {
        final TileRecipeMachine.Job job;
        final GTRecipe row;
        Active(TileRecipeMachine.Job j, GTRecipe r) { job = j; row = r; }
    }

    private static boolean matches(TileGrandMachine m, TileRecipeMachine.Job j, GTRecipe r) {
        NBTTagCompound t = j.extra;
        if (!route(r) || j.eut != r.mEUt || r.mDuration != t.getInteger("Duration")
            || r.mFluidInputs.length != t.getInteger("Ports") || !r.mFluidOutputs[0].isFluidEqual(j.fluid[0])
            || r.mFluidOutputs[0].amount != j.fluid[0].amount || SoloRecipes.refuses(m, r) != 0) return false;
        for (int i = 0; i < r.mFluidInputs.length; i++) {
            FluidStack s = r.mFluidInputs[i];
            if (!t.getString("Fluid" + i).equals(s.getFluid().getName()) || t.getInteger("Amount" + i) != s.amount) return false;
        }
        return true;
    }

    static boolean ready(TileGrandMachine m) {
        SoloWork worker = GrandWork.of(GrandKind.FUEL_PROCESSING);
        if (!(worker instanceof FuelProcessingWork)) return false;
        TileRecipeMachine.Job j = m.job;
        if (j == null) return true;
        if (m.live instanceof Active && ((Active) m.live).job == j && m.status == TileRecipeMachine.RUNNING && !m.changed && m.clock % 20 != 0 && j.total - j.done > 10 && m.allowed()) {
            m.why = 0; // all of the below once a second is enough
            return true;
        }
        int grade = ((FuelProcessingWork)worker).setup(m);
        if (grade == 0) return false;
        m.why = TileRecipeMachine.STOPPED;
        NBTTagCompound t = j.extra;
        if (t == null || !t.getBoolean(MARK) || j.out.length != 0 || j.fluid.length != 1 || j.fluidChance.length != 1
            || j.fluidChance[0] != 10000 || !clean(j.fluid[0]) || j.parallel != 1 || j.count() != 1
            || !(j.power > 0) || !Double.isFinite(j.power) || !(j.total >= 1) || !Double.isFinite(j.total)
            || !Double.isFinite(j.done) || j.done < 0 || j.done >= j.total || j.power != t.getDouble("Power")
            || j.total != t.getDouble("Ticks") || t.getInteger("Grade") < 4) return false;
        if (((FuelProcessingWork)worker).ports(m) < t.getInteger("Ports")) {
            m.why = TileSoloMachine.LACKS;
            return false;
        }
        if (grade < t.getInteger("Grade") || ItemVoltageCore.volts(grade) < j.eut) {
            m.why = TileSoloMachine.BETTER_CORE;
            return false;
        }
        Active active = m.live instanceof Active ? (Active)m.live : null;
        if (active == null || active.job != j) {
            for (GTRecipe r : RecipeMaps.fissionFuelProcessingRecipes.getAllRecipes()) {
                if (matches(m, j, r)) {
                    m.live = active = new Active(j, r);
                    break;
                }
            }
            if (active == null || active.job != j) return false;
        }
        if (!active.row.mEnabled || active.row.mFakeRecipe) return false;
        if (!room(m, j)) {
            m.why = TileRecipeMachine.FULL;
            return false;
        }
        m.why = 0;
        return true;
    }

    /** Host calls this at the actual payment boundary. Keep the native 10,000-gibbl vent quantum and save the remainder. */
    static boolean pay(TileGrandMachine m, int level, boolean magic) {
        if (m.job == null || !(m.live instanceof Active) || ((Active)m.live).job != m.job) return false;
        if (!GTMod.proxy.mPollution) return m.pay(m.needs(level, magic), magic ? m.drain(level) : 0);
        int rate = Math.max(0, PollutionConfig.pollutionPerSecondMultiRefinery / 20);
        int prev = m.own.getInteger(VENT);
        if (prev < 0 || prev >= 10000) return false;
        int next = prev + rate;
        MTEHatchMuffler exhaust = next >= 10000 ? muffler(m.slots[5]) : null;
        if (next >= 10000 && exhaust == null) return false;
        if (!m.pay(m.needs(level, magic), magic ? m.drain(level) : 0)) return false;
        if (rate > 0) m.own.setInteger(VENT, next % 10000);
        if (exhaust != null) {
            int emitted = exhaust.calculatePollutionReduction(10000) * (next / 10000);
            if (emitted > 0) {
                ForgeDirection front = ForgeDirection.getOrientation(m.facing);
                int x = m.xCoord - 2 * front.offsetX, z = m.zCoord - 2 * front.offsetZ;
                Pollution.addPollution(m.getWorldObj(), x >> 4, z >> 4, emitted);
            }
        }
        return true;
    }

    @Override TileRecipeMachine.Job start(TileSoloMachine tile) {
        if (!(tile instanceof TileGrandMachine) || tile.job != null || !MachineProfile.gregTech()) return null;
        TileGrandMachine m = (TileGrandMachine)tile;
        int present = 0;
        for (int i = 0; i < m.fluidIn.length; i++) {
            FluidStack s = m.fluidIn[i];
            if (s == null) continue;
            if (!clean(s) || s.amount > m.fluidCap()) return null;
            for (int k = 0; k < i; k++) if (m.fluidIn[k] != null && s.isFluidEqual(m.fluidIn[k])) return null;
            ++present;
        }
        if (present < 2 || present > 4 || m.holding) return null;
        int grade = setup(m);
        if (grade == 0) return null;
        if (present > ports(m)) { m.why = TileSoloMachine.LACKS; return null; }
        long limit = ItemVoltageCore.volts(grade);
        for (GTRecipe r : RecipeMaps.fissionFuelProcessingRecipes.getAllRecipes()) {
            if (!route(r) || r.mFluidInputs.length > present || SoloRecipes.refuses(m, r) != 0) continue;
            int[] index = new int[r.mFluidInputs.length];
            boolean found = true;
            for (int i = 0; i < index.length; ++i) {
                index[i] = -1;
                FluidStack need = r.mFluidInputs[i];
                for (int k = 0; k < m.fluidIn.length; k++) {
                    FluidStack s = m.fluidIn[k];
                    if (s != null && s.isFluidEqual(need) && s.amount >= need.amount) {
                        index[i] = k;
                        break;
                    }
                }
                if (index[i] < 0) { found = false; break; }
            }
            if (!found) continue;
            if (r.mEUt > limit) {
                m.why = TileSoloMachine.BETTER_CORE;
                continue;
            }
            FluidStack[] copied = new FluidStack[index.length];
            for (int i = 0; i < index.length; i++) copied[i] = m.fluidIn[index[i]].copy();
            if (!(r.maxParallelCalculatedByInputs(1, copied, NONE) >= 1)) continue;
            TileRecipeMachine.Job j = new TileRecipeMachine.Job();
            j.out = NONE;
            j.chance = new int[0];
            j.fluid = new FluidStack[] {r.mFluidOutputs[0].copy()};
            j.fluidChance = new int[] {10000};
            j.parallel = 1;
            if (!room(m, j)) {
                m.why = TileRecipeMachine.FULL;
                return null;
            }
            m.planAt(j, r.mEUt, 1, r.mDuration, limit, m.power(), m.time());
            TileSoloMachine.wholeBatch(j);
            if (!(j.power > 0) || !Double.isFinite(j.power) || !(j.total >= 1) || !Double.isFinite(j.total)
                || j.power > limit * 2.0) return null;
            r.consumeInput(1, copied, NONE);
            NBTTagCompound t = j.extra = new NBTTagCompound();
            for (int i = 0; i < index.length; i++) {
                FluidStack need = r.mFluidInputs[i];
                if (copied[i] == null || m.fluidIn[index[i]].amount - copied[i].amount != need.amount) return null;
                t.setString("Fluid" + i, need.getFluid().getName());
                t.setInteger("Amount" + i, need.amount);
            }
            t.setBoolean(MARK, true);
            t.setInteger("Grade", grade);
            t.setInteger("Ports", index.length);
            t.setInteger("Duration", r.mDuration);
            t.setDouble("Power", j.power);
            t.setDouble("Ticks", j.total);
            for (int i = 0; i < index.length; i++) m.fluidIn[index[i]] = copied[i].amount == 0 ? null : copied[i];
            m.live = new Active(j, r);
            m.why = 0;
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
