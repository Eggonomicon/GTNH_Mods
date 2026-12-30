package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.pipe.TeamScope;

import gregtech.GTMod;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GlassTier;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.pollution.Pollution;
import gregtech.common.pollution.PollutionConfig;
import gregtech.common.tileentities.machines.multi.MTEIndustrialMolecularTransformer;

/** GT's one-input, one-output transformation chamber. Every order comes
 * from the live GT map. VT groups consecutive work on the existing clock. */
final class TransformWork extends GrandWork {
    private static final int ID = 15558;
    private static final FluidStack[] DRY = new FluidStack[0];
    private static final int[] NONE = new int[0];

    private static MTEIndustrialMolecularTransformer machine() {
        if (!MachineProfile.gregTech()) return null;
        try {
            if (MetaTileEntityIDs.MolecularTransformer.ID != ID || ID >= GregTechAPI.METATILEENTITIES.length
                || RecipeMaps.molecularTransformerRecipes == null) return null;
            IMetaTileEntity g = GregTechAPI.METATILEENTITIES[ID];
            if (g == null || g.getClass() != MTEIndustrialMolecularTransformer.class) return null;
            MTEIndustrialMolecularTransformer t = (MTEIndustrialMolecularTransformer) g;
            return t.getRecipeMap() == RecipeMaps.molecularTransformerRecipes ? t : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static ItemStack donor() {
        MTEIndustrialMolecularTransformer t = machine();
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

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return mode == 0 && machine() != null && valid(s) && RecipeMaps.molecularTransformerRecipes.containsInput(s);
    }

    @Override
    boolean takes(Fluid f) {
        return false;
    }

    @Override
    String[] pages() {
        return machine() == null ? new String[0] : new String[] { RecipeMaps.molecularTransformerRecipes.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine m) {
        return "LuV | one material at a time | keep the rear vent clear";
    }

    // One regular energy hatch would operate at one amp. Two integral
    // LuV hatches provide four and permit at most the usual one tier skip.
    private static long budget(TileGrandMachine m) {
        return Math.min(4, m.amps()) * m.volts();
    }

    private static boolean frame(TileGrandMachine m) {
        World w = m.getWorldObj();
        if (w == null || w.isRemote || m.owner == null || m.length != 7 || m.facing < 2 || m.facing > 5
            || m.yCoord < 0 || m.yCoord > 247) return false;
        ForgeDirection f = ForgeDirection.getOrientation(m.facing);
        int cx = m.xCoord - 3 * f.offsetX, cz = m.zCoord - 3 * f.offsetZ;
        if (!w.checkChunksExist(cx - 3, m.yCoord, cz - 3, cx + 3, m.yCoord + 8, cz + 3)) return false;
        for (int x = (cx - 3) >> 4; x <= (cx + 3) >> 4; x++)
            for (int z = (cz - 3) >> 4; z <= (cz + 3) >> 4; z++)
                if (!TeamScope.mayMine(m.owner, w, x << 4, z << 4)) return false;
        int vx = cx - 3 * f.offsetX - f.offsetZ, vz = cz - 3 * f.offsetZ + f.offsetX;
        if (!w.blockExists(vx, m.yCoord + 1, vz) || w.getBlock(vx, m.yCoord + 1, vz) != Blocks.air) return false;

        // The donor's chainAllGlasses() permits mixed tiers. GT glass sockets
        // are kept out of the formed VT blocks so metadata is left alone.
        Block last = null;
        int state = -1;
        for (int d = -2; d <= 2; d++) {
            if (d == 0) continue;
            int span = 2 - Math.abs(d);
            for (int a = -span; a <= span; a += 2) {
                int x = cx - f.offsetX * d - f.offsetZ * a, z = cz - f.offsetZ * d + f.offsetX * a;
                for (int h = 2; h <= 6; h++) {
                    int y = m.yCoord + h;
                    if (!w.blockExists(x, y, z)) return false;
                    Block b = w.getBlock(x, y, z);
                    if (b == null || b == Blocks.air) return false;
                    int meta = w.getBlockMetadata(x, y, z);
                    if (last != b || state != meta) {
                        Integer tier = GlassTier.getGlassBlockTier(b, meta);
                        if (tier == null || tier < 0) return false;
                        last = b;
                        state = meta;
                    }
                }
            }
        }
        return true;
    }

    private static final class Pulse {
        long last = Long.MIN_VALUE;
        int again;
    }

    // Successful paid ticks only. Use the real LuV muffler fraction (37.5%)
    // and the current pack configuration, credited in the rear vent's chunk.
    static void paid(TileGrandMachine m) {
        if (m.kind() != GrandKind.TRANSFORM || m.job == null || m.status != TileRecipeMachine.RUNNING
            || !(m.used > 0) || !GTMod.proxy.mPollution || PollutionConfig.pollutionPerSecondMultiMolecularTransformer <= 0) return;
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
            int vx = m.xCoord - 6 * f.offsetX - f.offsetZ, vz = m.zCoord - 6 * f.offsetZ + f.offsetX;
            int emission = (int) (PollutionConfig.pollutionPerSecondMultiMolecularTransformer * .375F);
            if (emission > 0) Pollution.addPollution(w, vx >> 4, vz >> 4, emission);
        }
    }

    private static int capacity(TileGrandMachine m, ItemStack out) {
        if (m.holding) return 0;
        int max = Math.min(64, out.getMaxStackSize()), total = 0;
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) {
            ItemStack s = m.slots[i];
            if (s == null) total += max;
            else if (s.stackSize > 0 && s.stackSize < max && TileMachine.same(out, s)) total += max - s.stackSize;
        }
        return total / out.stackSize;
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
        if (m.kind() != GrandKind.TRANSFORM || m.mode != 0 || machine() == null || e == null
            || e.getInteger("Seal") != ID || !m.allowed() || !MachineProfile.canRun(m)
            || j.eut <= 0 || j.power <= 0 || !Double.isFinite(j.power) || j.total < 1 || !Double.isFinite(j.total)
            || !Double.isFinite(j.done) || j.done < 0 || j.done >= j.total || j.made != 0
            || j.out.length != 1 || !valid(j.out[0]) || j.out[0].stackSize != e.getInteger("Size")
            || j.out[0].getItemDamage() != e.getInteger("Meta") || j.chance.length != 1 || j.chance[0] != 10000
            || j.fluid.length != 0 || j.parallel < 1 || j.parallel > 64 || j.parallel != e.getInteger("Orders")
            || j.eut != e.getInteger("RecipeEU") || j.power != e.getDouble("JobEU") || j.total != e.getDouble("JobTicks"))
            return stop(m, TileRecipeMachine.STOPPED);
        if (m.circuit != 0) return stop(m, TileSoloMachine.PICK);
        if (m.tier() < 6 || m.tier() < e.getInteger("Core") || j.eut > budget(m) || j.power > budget(m))
            return stop(m, TileSoloMachine.BETTER_CORE);
        if (seen(m)) return true;
        if (capacity(m, j.out[0]) < j.parallel) return stop(m, TileRecipeMachine.FULL);
        if (!frame(m)) return stop(m, TileSoloMachine.LACKS);
        m.why = 0;
        look(m);
        return true;
    }

    private static int gates(TileGrandMachine m, GTRecipe r) {
        if (r == null || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mEUt < 1 || r.mDuration < 1
            || r.mNeedsEmptyOutput || r.mSpecialItems != null || r.mInputs.length != 1 || !valid(r.mInputs[0])
            || r.mOutputs.length != 1 || !valid(r.mOutputs[0]) || r.getInputChance(0) != 10000
            || r.getOutputChance(0) != 10000 || r.mFluidInputs.length != 0 || r.mFluidOutputs.length != 0)
            return TileRecipeMachine.IDLE;
        if (r.mEUt > budget(m)) return TileSoloMachine.BETTER_CORE;
        if (r.getMetadata(GTRecipeConstants.RESEARCH_ITEM) != null || r.getMetadata(GTRecipeConstants.SCANNING) != null
            || r.getMetadata(GTRecipeConstants.RESEARCH_STATION_DATA) != null) return TileSoloMachine.NO_RESEARCH;
        if (Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.LOW_GRAVITY))) return TileSoloMachine.NO_LOW_GRAVITY;
        if (Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.CLEANROOM))) return TileSoloMachine.NO_CLEANROOM;
        if (r.mSpecialValue != 0 || TileMachine.same(r.mInputs[0], r.mOutputs[0])) return TileRecipeMachine.IDLE;
        return SoloRecipes.refuses(m, r);
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine base) {
        if (!(base instanceof TileGrandMachine)) return null;
        TileGrandMachine m = (TileGrandMachine) base;
        m.why = TileRecipeMachine.IDLE;
        if (m.kind() != GrandKind.TRANSFORM || m.job != null || m.mode != 0 || m.holding || m.length != 7
            || m.getWorldObj() == null || m.getWorldObj().isRemote || !m.allowed() || !MachineProfile.canRun(m)
            || m.owner == null || machine() == null) return null;
        if (m.circuit != 0) {
            m.why = TileSoloMachine.PICK;
            return null;
        }
        if (m.tier() < 6) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        boolean surveyed = false;
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack s = m.slots[i];
            if (s == null) continue;
            if (!valid(s)) return null;
            // Never write through an aliased input, output, core or filter.
            for (int k = 0; k < m.slots.length; k++) if (k != i && m.slots[k] == s) return null;
            if (!surveyed) {
                if (!frame(m)) {
                    m.why = TileSoloMachine.LACKS;
                    return null;
                }
                surveyed = true;
            }
            ItemStack[] items = new ItemStack[] { s.copy() };
            GTRecipe r = RecipeMaps.molecularTransformerRecipes.findRecipeQuery()
                .caching(false).items(items).fluids(DRY).voltage(budget(m)).find();
            int why = gates(m, r);
            if (why != 0) {
                if (m.why == TileRecipeMachine.IDLE) m.why = why;
                continue;
            }
            ItemStack output = r.mOutputs[0];
            int room = capacity(m, output);
            if (room < 1) {
                m.why = TileRecipeMachine.FULL;
                continue;
            }
            // One native lane. Consecutive units of this one source stack
            // share a 64-tick VT job without mixing unlike inputs.
            double rate = r.mEUt * m.power();
            double ticks = r.mDuration * m.time();
            while (rate <= budget(m) / 4 && ticks > 1) {
                rate *= 4;
                ticks /= 4;
            }
            int limit = Math.min(s.stackSize / r.mInputs[0].stackSize, Math.min(room, (int) Math.ceil(TileSoloMachine.BATCH / ticks)));
            int orders = (int) Math.min(limit, r.maxParallelCalculatedByInputs(limit, DRY, items));
            if (orders < 1 || !m.fits(r.mOutputs, null, orders)) continue;
            TileRecipeMachine.Job j = new TileRecipeMachine.Job();
            j.out = new ItemStack[] { output.copy() };
            j.chance = new int[] { 10000 };
            j.fluid = DRY;
            j.fluidChance = NONE;
            j.eut = r.mEUt;
            j.parallel = orders;
            j.power = rate;
            j.total = ticks * orders;
            TileSoloMachine.wholeBatch(j);
            if (!Double.isFinite(j.power) || j.power <= 0 || j.power > budget(m) || j.total < 1) return null;
            NBTTagCompound e = j.extra = new NBTTagCompound();
            e.setInteger("Seal", ID);
            e.setInteger("Core", m.tier());
            e.setInteger("Orders", orders);
            e.setInteger("RecipeEU", r.mEUt);
            e.setDouble("JobEU", j.power);
            e.setDouble("JobTicks", j.total);
            e.setInteger("Size", output.stackSize);
            e.setInteger("Meta", output.getItemDamage());
            r.consumeInput(orders, DRY, items);
            int left = s.stackSize - orders * r.mInputs[0].stackSize;
            if (left < 0 || items[0] == null || items[0].stackSize != left || !TileMachine.same(s, items[0])) {
                m.why = TileSoloMachine.LACKS;
                return null;
            }
            if (left == 0) m.slots[i] = null;
            else s.stackSize = left;
            m.last = null;
            m.why = 0;
            m.saveSoon();
            return j;
        }
        return null;
    }
}
