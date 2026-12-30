package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.pipe.TeamScope;

import gregtech.GTMod;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.IHeatingCoil;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.pollution.Pollution;
import gtnhlanth.api.recipe.LanthanidesRecipeMaps;
import gtnhlanth.common.tileentity.MTEDigester;

/** Lanthanides Digester. Read the actual coil ring and hollow reaction
 * chamber without making them VT parts or changing any placed block. */
final class DigesterWork extends GrandWork {
    private static final int ID = 10500;

    private static MTEDigester machine() {
        if (!MachineProfile.gregTech()) return null;
        try {
            if (ID >= GregTechAPI.METATILEENTITIES.length
                || LanthanidesRecipeMaps.digesterRecipes == null) return null;
            IMetaTileEntity g = GregTechAPI.METATILEENTITIES[ID];
            if (g == null || g.getClass() != MTEDigester.class) return null;
            MTEDigester t = (MTEDigester) g;
            return t.getRecipeMap() == LanthanidesRecipeMaps.digesterRecipes ? t : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static ItemStack donor() {
        MTEDigester t = machine();
        if (t == null) return null;
        try {
            ItemStack s = t.getStackForm(1L);
            return s != null && s.stackSize == 1 && s.getItemDamage() == ID && ItemMachines.getMetaTileEntity(s) == t ? s : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static boolean available() {
        return donor() != null;
    }

    private static boolean valid(ItemStack s) {
        return s != null && s.getItem() != null && s.stackSize > 0 && s.stackSize <= Math.min(64, s.getMaxStackSize())
            && !s.hasTagCompound() && !GTUtility.isAnyIntegratedCircuit(s);
    }

    private static boolean clean(FluidStack f) {
        return f != null && f.amount > 0 && f.tag == null && f.getFluid() != null
            && FluidRegistry.getFluid(f.getFluid().getName()) == f.getFluid();
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return mode == 0 && machine() != null && valid(s) && LanthanidesRecipeMaps.digesterRecipes.containsInput(s);
    }

    @Override
    boolean takes(Fluid f) {
        return f != null && machine() != null && LanthanidesRecipeMaps.digesterRecipes.containsInput(f);
    }

    @Override
    String[] pages() {
        return machine() == null ? new String[0] : new String[] { LanthanidesRecipeMaps.digesterRecipes.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine m) {
        return "IV | 16 matching heating coils | keep chamber and rear vent clear";
    }

    private static long budget(TileGrandMachine m) {
        return Math.min(4, m.amps()) * m.volts();
    }

    // Two rounded layers with 21 air cells each and a 3 by 3 opening above.
    // The real coil ring is on the first of those layers, one above the controller.
    private static int frame(TileGrandMachine m, int kelvin) {
        World w = m.getWorldObj();
        if (w == null || w.isRemote || m.owner == null || m.length != 7 || m.facing < 2 || m.facing > 5
            || m.yCoord < 0 || m.yCoord > 252) return TileSoloMachine.LACKS;
        ForgeDirection f = ForgeDirection.getOrientation(m.facing);
        int cx = m.xCoord - 3 * f.offsetX, cz = m.zCoord - 3 * f.offsetZ;
        if (!w.checkChunksExist(cx - 3, m.yCoord, cz - 3, cx + 3, m.yCoord + 3, cz + 3)) return TileSoloMachine.LACKS;
        for (int x = (cx - 3) >> 4; x <= (cx + 3) >> 4; x++)
            for (int z = (cz - 3) >> 4; z <= (cz + 3) >> 4; z++)
                if (!TeamScope.mayMine(m.owner, w, x << 4, z << 4)) return TileSoloMachine.LACKS;
        int vx = cx - 3 * f.offsetX - 2 * f.offsetZ, vz = cz - 3 * f.offsetZ + 2 * f.offsetX;
        if (!air(w, vx, m.yCoord + 2, vz)) return TileSoloMachine.LACKS;
        HeatingCoilLevel grade = null;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            int x = cx + dx, y = m.yCoord + 1, z = cz + dz;
            int far = Math.max(Math.abs(dx), Math.abs(dz)), near = Math.min(Math.abs(dx), Math.abs(dz));
            if (far <= 2 && near < 2) {
                if (!air(w, x, y, z) || !air(w, x, y + 1, z) || far <= 1 && !air(w, x, y + 2, z))
                    return TileSoloMachine.LACKS;
            } else if (far == 3 && near <= 1 || far == 2 && near == 2) {
                if (!w.blockExists(x, y, z)) return TileSoloMachine.LACKS;
                Block b = w.getBlock(x, y, z);
                if (!(b instanceof IHeatingCoil)) return TileSoloMachine.COILS;
                HeatingCoilLevel level = ((IHeatingCoil) b).getCoilHeat(w.getBlockMetadata(x, y, z));
                if (level == null || level == HeatingCoilLevel.None || grade != null && level != grade)
                    return TileSoloMachine.COILS;
                grade = level;
            }
        }
        return grade != null && grade.getHeat() >= kelvin ? 0 : TileSoloMachine.COLD;
    }

    private static boolean air(World w, int x, int y, int z) {
        return w.blockExists(x, y, z) && w.getBlock(x, y, z) == Blocks.air;
    }

    private static final class Pulse {
        long last = Long.MIN_VALUE;
        int again;
    }

    // The donor emits 400 per second. The integrated IV muffler passes half.
    static void paid(TileGrandMachine m) {
        if (m.kind() != GrandKind.DIGESTER || m.job == null || m.status != TileRecipeMachine.RUNNING
            || !(m.used > 0) || !GTMod.proxy.mPollution) return;
        World w = m.getWorldObj();
        Pulse p = m.live instanceof Pulse ? (Pulse) m.live : new Pulse();
        m.live = p;
        long now = w.getTotalWorldTime();
        if (p.last == now) return;
        p.last = now;
        PowerLedger l = m.ledger();
        if (++l.exhaust >= 20) {
            l.exhaust = 0;
            ForgeDirection f = ForgeDirection.getOrientation(m.facing);
            int x = m.xCoord - 6 * f.offsetX - 2 * f.offsetZ, z = m.zCoord - 6 * f.offsetZ + 2 * f.offsetX;
            Pollution.addPollution(w, x >> 4, z >> 4, 200);
        }
    }

    private static int capacity(TileGrandMachine m, ItemStack out, FluidStack fluid) {
        if (m.holding) return 0;
        int max = Math.min(64, out.getMaxStackSize()), total = 0;
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) {
            ItemStack s = m.slots[i];
            if (s == null) total += max;
            else if (s.stackSize > 0 && s.stackSize < max && TileMachine.same(out, s)) total += max - s.stackSize;
        }
        return Math.min(total / out.stackSize, m.add(m.fluidOut, fluid, m.fluidCap(), false) / fluid.amount);
    }

    private static boolean stop(TileGrandMachine m, int why) {
        m.why = why;
        return false;
    }

    /** Its places were looked at less than a second ago: once a tick would cost more than the work itself. */
    private static boolean seen(TileGrandMachine m) {
        if (!(m.live instanceof Pulse) || ((Pulse) m.live).again-- <= 0) return false;
        m.why = 0;
        return true;
    }

    private static void look(TileGrandMachine m) {
        Pulse p = m.live instanceof Pulse ? (Pulse) m.live : new Pulse();
        m.live = p;
        p.again = 19;
    }

    static boolean ready(TileGrandMachine m) {
        TileRecipeMachine.Job j = m.job;
        if (j == null) return true;
        NBTTagCompound e = j.extra;
        if (m.kind() != GrandKind.DIGESTER || m.mode != 0 || machine() == null || e == null
            || e.getInteger("Seal") != ID || !m.allowed() || !MachineProfile.canRun(m) || e.getInteger("Kelvin") <= 0
            || j.eut <= 0 || j.power <= 0 || !Double.isFinite(j.power) || j.total < 1 || !Double.isFinite(j.total)
            || !Double.isFinite(j.done) || j.done < 0 || j.done >= j.total || j.made != 0
            || j.out.length != 1 || !valid(j.out[0]) || j.out[0].stackSize != e.getInteger("Size")
            || j.out[0].getItemDamage() != e.getInteger("Meta") || j.chance.length != 1 || j.chance[0] != 10000
            || j.fluid.length != 1 || !clean(j.fluid[0]) || j.fluidChance.length != 1 || j.fluidChance[0] != 10000
            || j.fluid[0].amount != e.getInteger("Volume") || !j.fluid[0].getFluid().getName().equals(e.getString("Product"))
            || j.parallel < 1 || j.parallel != e.getInteger("Orders") || j.eut != e.getInteger("RecipeEU")
            || j.power != e.getDouble("JobEU") || j.total != e.getDouble("JobTicks"))
            return stop(m, TileRecipeMachine.STOPPED);
        if (m.circuit != e.getInteger("Program")) return stop(m, TileSoloMachine.PICK);
        if (m.tier() < 5 || m.tier() < e.getInteger("Core") || j.eut > budget(m) || j.power > budget(m))
            return stop(m, TileSoloMachine.BETTER_CORE);
        if (seen(m)) return true;
        if (capacity(m, j.out[0], j.fluid[0]) < j.parallel) return stop(m, TileRecipeMachine.FULL);
        m.why = frame(m, e.getInteger("Kelvin"));
        if (m.why != 0) return false;
        look(m);
        return true;
    }

    private static int gates(TileGrandMachine m, GTRecipe r, ItemStack selector) {
        if (r == null || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mEUt < 1 || r.mDuration < 1
            || r.mNeedsEmptyOutput || r.mSpecialItems != null || r.mInputs.length < 1 || r.mInputs.length > 3
            || r.mOutputs.length != 1 || !valid(r.mOutputs[0]) || r.getOutputChance(0) != 10000
            || r.mFluidInputs.length != 1 || r.mFluidOutputs.length != 1 || !clean(r.mFluidInputs[0])
            || !clean(r.mFluidOutputs[0]) || r.getFluidInputChance(0) != 10000 || r.getFluidOutputChance(0) != 10000)
            return TileRecipeMachine.IDLE;
        if (r.mEUt > budget(m)) return TileSoloMachine.BETTER_CORE;
        if (r.getMetadata(GTRecipeConstants.RESEARCH_ITEM) != null || r.getMetadata(GTRecipeConstants.SCANNING) != null
            || r.getMetadata(GTRecipeConstants.RESEARCH_STATION_DATA) != null) return TileSoloMachine.NO_RESEARCH;
        if (Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.LOW_GRAVITY))) return TileSoloMachine.NO_LOW_GRAVITY;
        if (Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.CLEANROOM))) return TileSoloMachine.NO_CLEANROOM;
        if (r.mSpecialValue < 1 || r.getMetadataOrDefault(GTRecipeConstants.COIL_HEAT, r.mSpecialValue) != r.mSpecialValue)
            return TileSoloMachine.COLD;
        for (int i = 0; i < r.mInputs.length; i++) {
            if (r.mInputs[i] != null && GTUtility.isAnyIntegratedCircuit(r.mInputs[i])) {
                if (r.mInputs[i].stackSize != 0 || selector == null || !TileMachine.same(r.mInputs[i], selector)) return TileSoloMachine.PICK;
            } else if (!valid(r.mInputs[i]) || r.getInputChance(i) != 10000) return TileRecipeMachine.IDLE;
        }
        return SoloRecipes.refuses(m, r);
    }

    /** Preserve the actual GT matcher's pooling and substitutions, but let only
     * copies see its debits until both item and fluid totals have been checked. */
    private static final class Stock {
        final List<ItemStack> items = new ArrayList<>();
        final List<FluidStack> fluids = new ArrayList<>();
        final int[] bins = new int[TileRecipeMachine.IN];
        final int[] tanks;

        Stock(TileGrandMachine m) {
            tanks = new int[m.fluidIn.length];
        }

        boolean read(TileGrandMachine m) {
            for (int i = 0; i < bins.length; i++) {
                ItemStack s = m.slots[i];
                if (s == null) continue;
                if (!valid(s)) return false;
                for (int k = 0; k < m.slots.length; k++) if (k != i && s == m.slots[k]) return false;
                bins[items.size()] = i;
                items.add(s.copy());
            }
            if (items.isEmpty()) return false;
            for (int i = 0; i < tanks.length; i++) {
                FluidStack f = m.fluidIn[i];
                if (f == null) continue;
                if (!clean(f) || f.amount > m.fluidCap()) return false;
                for (int k = 0; k < i; k++) if (f == m.fluidIn[k]) return false;
                for (FluidStack y : m.fluidOut) if (f == y) return false;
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
        if (m.kind() != GrandKind.DIGESTER || m.job != null || m.mode != 0 || m.holding || m.length != 7
            || m.getWorldObj() == null || m.getWorldObj().isRemote || !m.allowed() || !MachineProfile.canRun(m)
            || m.owner == null || machine() == null) return null;
        ItemStack selector = m.circuit > 0 ? SteamRecipes.circuit(m.circuit) : null; // the flower's four ways
        if (m.circuit > 0 && (selector == null || selector.getItem() == null || selector.stackSize != 0)) return null;
        if (m.tier() < 5) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        Stock stock = new Stock(m);
        if (!stock.read(m)) return null;
        ItemStack[] items = stock.items.toArray(new ItemStack[stock.items.size() + (selector == null ? 0 : 1)]);
        if (selector != null) items[items.length - 1] = selector.copy();
        FluidStack[] fluids = stock.fluids.toArray(new FluidStack[0]);
        GTRecipe r = LanthanidesRecipeMaps.digesterRecipes.findRecipeQuery()
            .items(items).fluids(fluids).voltage(budget(m)).find();
        m.why = gates(m, r, selector);
        if (m.why != 0) return null;
        ItemStack output = r.mOutputs[0];
        FluidStack product = r.mFluidOutputs[0];
        int room = capacity(m, output, product);
        if (room <= 0) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        m.why = frame(m, r.mSpecialValue);
        if (m.why != 0) return null;
        // One lane, perfect electrical OCs as on the original. The clock
        // handles magic separately, after the worker returns the job.
        double rate = r.mEUt * m.power();
        double ticks = r.mDuration * m.time();
        while (rate <= budget(m) / 4 && ticks > 1) {
            rate *= 4;
            ticks /= 4;
        }
        int limit = Math.min(room, (int) Math.ceil(TileSoloMachine.BATCH / ticks));
        int orders = (int) Math.min(limit, r.maxParallelCalculatedByInputs(limit, fluids, items));
        if (orders < 1 || !m.fits(r.mOutputs, r.mFluidOutputs, orders)) return null;
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.out = new ItemStack[] { output.copy() };
        j.chance = new int[] { 10000 };
        j.fluid = new FluidStack[] { product.copy() };
        j.fluidChance = new int[] { 10000 };
        j.eut = r.mEUt;
        j.parallel = orders;
        j.power = rate;
        j.total = ticks * orders;
        TileSoloMachine.wholeBatch(j);
        if (!Double.isFinite(j.power) || j.power <= 0 || j.power > budget(m) || j.total < 1) return null;
        NBTTagCompound e = j.extra = new NBTTagCompound();
        e.setInteger("Seal", ID);
        e.setInteger("Core", m.tier());
        e.setInteger("Program", m.circuit);
        e.setInteger("Kelvin", r.mSpecialValue);
        e.setInteger("Orders", orders);
        e.setInteger("RecipeEU", r.mEUt);
        e.setDouble("JobEU", j.power);
        e.setDouble("JobTicks", j.total);
        e.setInteger("Size", output.stackSize);
        e.setInteger("Meta", output.getItemDamage());
        e.setInteger("Volume", product.amount);
        e.setString("Product", product.getFluid().getName());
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
