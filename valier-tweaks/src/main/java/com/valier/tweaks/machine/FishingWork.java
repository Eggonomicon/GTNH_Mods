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
import gregtech.api.util.ParallelHelper;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.pollution.Pollution;
import gregtech.common.pollution.PollutionConfig;
import gregtech.common.tileentities.machines.multi.MTEIndustrialFishingPond;

/** GT's live catch table, rolled only after a fully paid VT job.
 * Source water is inspected in place. This worker never edits the world. */
final class FishingWork extends GrandWork {
    private static final int ID = 15544, ROWS = TileRecipeMachine.HOLD; // this pack's seas have more than 25 kinds of fish
    private static final FluidStack[] DRY = new FluidStack[0];
    private static final int[] NONE = new int[0];

    private static MTEIndustrialFishingPond machine() {
        if (!MachineProfile.gregTech()) return null;
        try {
            if (MetaTileEntityIDs.FishingPort.ID != ID || ID >= GregTechAPI.METATILEENTITIES.length
                || RecipeMaps.fishPondRecipes == null) return null;
            IMetaTileEntity g = GregTechAPI.METATILEENTITIES[ID];
            if (g == null || g.getClass() != MTEIndustrialFishingPond.class) return null;
            MTEIndustrialFishingPond t = (MTEIndustrialFishingPond) g;
            return t.getRecipeMap() == RecipeMaps.fishPondRecipes ? t : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static ItemStack donor() {
        MTEIndustrialFishingPond t = machine();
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

    private static boolean selector(int circuit) {
        return circuit == MTEIndustrialFishingPond.FISH_MODE || circuit == MTEIndustrialFishingPond.JUNK_MODE
            || circuit == MTEIndustrialFishingPond.TREASURE_MODE;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return false;
    }

    @Override
    boolean takes(Fluid f) {
        return false;
    }

    @Override
    String[] pages() {
        return machine() == null ? new String[0] : new String[] { RecipeMaps.fishPondRecipes.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine m) {
        return "14 fish | 15 junk | 16 treasure | 40 still water blocks";
    }

    static int parallel(TileGrandMachine m) {
        return 2 * (1 + m.tier());
    }

    private static long budget(TileGrandMachine m) {
        return Math.min(4, m.amps()) * m.volts();
    }

    // A 7 by 7 pool surrounds a solid 3 by 3 island. The outer casing and
    // supports are VT parts. Every water cell is a non-formed, read-only hole.
    private static boolean pond(TileGrandMachine m) {
        World w = m.getWorldObj();
        if (w == null || w.isRemote || m.owner == null || m.length != 9 || m.facing < 2 || m.facing > 5
            || m.yCoord < 0 || m.yCoord > 252) return false;
        ForgeDirection f = ForgeDirection.getOrientation(m.facing);
        int cx = m.xCoord - 4 * f.offsetX, cz = m.zCoord - 4 * f.offsetZ;
        if (!w.checkChunksExist(cx - 4, m.yCoord, cz - 4, cx + 4, m.yCoord + 3, cz + 4)) return false;
        for (int x = (cx - 4) >> 4; x <= (cx + 4) >> 4; x++)
            for (int z = (cz - 4) >> 4; z <= (cz + 4) >> 4; z++)
                if (!TeamScope.mayMine(m.owner, w, x << 4, z << 4)) return false;
        int vx = cx - 4 * f.offsetX, vz = cz - 4 * f.offsetZ;
        if (!w.blockExists(vx, m.yCoord + 3, vz) || w.getBlock(vx, m.yCoord + 3, vz) != Blocks.air) return false;
        int y = m.yCoord + 1;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) continue;
            int x = cx + dx, z = cz + dz;
            if (!w.blockExists(x, y, z)) return false;
            Block b = w.getBlock(x, y, z);
            if (b == null || !GTUtility.isSourceWater(b, w, x, y, z)) return false;
        }
        return true;
    }

    private static final class Pulse {
        long last = Long.MIN_VALUE;
        int again;
    }

    // Successful payments only. The LV muffler passes the native rate through.
    static void paid(TileGrandMachine m) {
        if (m.kind() != GrandKind.FISHING || m.job == null || m.status != TileRecipeMachine.RUNNING
            || !(m.used > 0) || !GTMod.proxy.mPollution || PollutionConfig.pollutionPerSecondMultiIndustrialFishingPond <= 0) return;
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
            int x = m.xCoord - 8 * f.offsetX, z = m.zCoord - 8 * f.offsetZ;
            Pollution.addPollution(w, x >> 4, z >> 4, PollutionConfig.pollutionPerSecondMultiIndustrialFishingPond);
        }
    }

    private static boolean product(ItemStack s) {
        return s != null && s.getItem() != null && s.stackSize > 0 && s.stackSize <= Math.min(64, s.getMaxStackSize());
    }

    // The standard VT preflight requires every distinct output to fit in the
    // nine visible slots. GT has up to 25 separate catch rows. Reserve a full
    // worst-case spill instead, using the same 64 saved held slots as VT.
    private static int space(TileGrandMachine m, ItemStack[] out) {
        if (m.holding) return 0;
        for (ItemStack s : m.held) if (s != null) return 0;
        int empty = 0;
        boolean usable = false;
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) {
            ItemStack s = m.slots[i];
            if (s == null) empty++;
            else if (!usable && product(s) && s.stackSize < Math.min(64, s.getMaxStackSize())) {
                for (ItemStack y : out) if (TileMachine.same(y, s)) {
                    usable = true;
                    break;
                }
            }
        }
        return empty == 0 && !usable ? 0 : m.held.length + empty;
    }

    private static boolean fits(int slots, ItemStack[] out, int[] chances, int orders) {
        for (int i = 0; i < out.length; i++) {
            int max = Math.min(64, out[i].getMaxStackSize());
            long units = (long) out[i].stackSize * orders * ((chances[i] + 9999L) / 10000L);
            long needed = (units + max - 1) / max;
            if (needed > slots) return false;
            slots -= (int) needed;
        }
        return true;
    }

    private static int capacity(TileGrandMachine m, ItemStack[] out, int[] chances) {
        int slots = space(m, out);
        if (slots == 0) return 0;
        int low = 0, high = 64 * slots;
        while (low < high) {
            int mid = (low + high + 1) / 2;
            if (fits(slots, out, chances, mid)) low = mid;
            else high = mid - 1;
        }
        return low;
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
        if (m.kind() != GrandKind.FISHING || m.mode != 0 || machine() == null || e == null
            || e.getInteger("Seal") != ID || !m.allowed() || !MachineProfile.canRun(m)
            || j.eut <= 0 || j.power <= 0 || !Double.isFinite(j.power) || j.total < 1 || !Double.isFinite(j.total)
            || !Double.isFinite(j.done) || j.done < 0 || j.done >= j.total || j.made != 0
            || j.out.length < 1 || j.out.length > ROWS || j.out.length != e.getInteger("Pool")
            || j.chance.length != j.out.length || j.fluid.length != 0
            || j.parallel < 1 || j.parallel > 64 * (TileRecipeMachine.OUT + TileRecipeMachine.HOLD)
            || j.parallel != e.getInteger("Casts") || j.eut != e.getInteger("RecipeEU")
            || j.power != e.getDouble("JobEU") || j.total != e.getDouble("JobTicks"))
            return stop(m, TileRecipeMachine.STOPPED);
        if (!selector(m.circuit) || m.circuit != e.getInteger("Program")) return stop(m, TileSoloMachine.PICK);
        if (m.tier() < 1 || m.tier() < e.getInteger("Core") || j.eut > budget(m) || j.power > budget(m))
            return stop(m, TileSoloMachine.BETTER_CORE);
        if (seen(m)) return true;
        for (int i = 0; i < j.out.length; i++)
            if (!product(j.out[i]) || j.chance[i] <= 0) return stop(m, TileRecipeMachine.STOPPED);
        if (!fits(space(m, j.out), j.out, j.chance, j.parallel)) return stop(m, TileRecipeMachine.FULL);
        if (!pond(m)) return stop(m, TileSoloMachine.LACKS);
        m.why = 0;
        look(m);
        return true;
    }

    private static int gates(TileGrandMachine m, GTRecipe r, ItemStack program) {
        if (r == null || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mEUt < 1 || r.mDuration < 1
            || r.mNeedsEmptyOutput || r.mSpecialItems != null || r.mInputs.length != 1 || r.mInputs[0] == null
            || r.mInputs[0].stackSize != 0 || !TileMachine.same(r.mInputs[0], program)
            || r.mOutputs.length < 1 || r.mOutputs.length > ROWS || r.getInputChance(0) != 10000
            || r.mFluidInputs.length != 0 || r.mFluidOutputs.length != 0 || r.mSpecialValue != 0)
            return TileRecipeMachine.IDLE;
        if (r.mEUt > budget(m)) return TileSoloMachine.BETTER_CORE;
        if (r.getMetadata(GTRecipeConstants.RESEARCH_ITEM) != null || r.getMetadata(GTRecipeConstants.SCANNING) != null
            || r.getMetadata(GTRecipeConstants.RESEARCH_STATION_DATA) != null) return TileSoloMachine.NO_RESEARCH;
        if (Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.LOW_GRAVITY))) return TileSoloMachine.NO_LOW_GRAVITY;
        if (Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.CLEANROOM))) return TileSoloMachine.NO_CLEANROOM;
        for (int i = 0; i < r.mOutputs.length; i++)
            if (!product(r.mOutputs[i]) || r.getOutputChance(i) <= 0) return TileRecipeMachine.IDLE;
        return SoloRecipes.refuses(m, r);
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine base) {
        if (!(base instanceof TileGrandMachine)) return null;
        TileGrandMachine m = (TileGrandMachine) base;
        m.why = TileRecipeMachine.IDLE;
        if (m.kind() != GrandKind.FISHING || m.job != null || m.mode != 0 || m.holding || m.length != 9
            || m.getWorldObj() == null || m.getWorldObj().isRemote || !m.allowed() || !MachineProfile.canRun(m)
            || m.owner == null || machine() == null) return null;
        if (!selector(m.circuit)) {
            m.why = TileSoloMachine.PICK;
            return null;
        }
        if (m.tier() < 1) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        for (int i = 0; i < TileRecipeMachine.IN; i++) if (m.slots[i] != null) return null;
        if (!pond(m)) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        ItemStack program = SteamRecipes.circuit(m.circuit);
        if (program == null || program.getItem() == null || program.stackSize != 0
            || !GTUtility.isAnyIntegratedCircuit(program)) return null;
        GTRecipe r = RecipeMaps.fishPondRecipes.findRecipeQuery()
            .items(program.copy()).fluids(DRY).voltage(budget(m)).find();
        m.why = gates(m, r, program);
        if (m.why != 0) return null;
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.out = new ItemStack[r.mOutputs.length];
        j.chance = new int[j.out.length];
        for (int i = 0; i < j.out.length; i++) {
            j.out[i] = r.mOutputs[i].copy();
            j.chance[i] = r.getOutputChance(i);
        }
        int room = capacity(m, j.out, j.chance);
        if (room <= 0) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        int lanes = (int) Math.min(Math.min(parallel(m), room), budget(m) / r.mEUt);
        if (lanes < 1) return null;
        double rate = (double) lanes * r.mEUt * m.power();
        double ticks = r.mDuration * m.time();
        while (rate <= budget(m) / 4 && ticks > 1) {
            rate *= 4;
            ticks /= 4;
        }
        int orders = Math.min(room, lanes * (int) Math.ceil(TileSoloMachine.BATCH / ticks));
        j.fluid = DRY;
        j.fluidChance = NONE;
        j.eut = r.mEUt;
        j.parallel = orders;
        j.power = rate;
        j.total = ticks * orders / lanes;
        TileSoloMachine.wholeBatch(j);
        if (!Double.isFinite(j.power) || j.power <= 0 || j.power > budget(m) || j.total < 1) return null;
        NBTTagCompound e = j.extra = new NBTTagCompound();
        e.setInteger("Seal", ID);
        e.setInteger("Program", m.circuit);
        e.setInteger("Core", m.tier());
        e.setInteger("Pool", j.out.length);
        e.setInteger("Casts", orders);
        e.setInteger("RecipeEU", r.mEUt);
        e.setDouble("JobEU", j.power);
        e.setDouble("JobTicks", j.total);
        m.last = r;
        m.saveSoon();
        return j;
    }

    // TileRecipeMachine.finish invokes this only after all work is paid.
    // Convert native roll counts into already-sized guaranteed stacks so VT
    // stows each result once without applying a second random/byproduct roll.
    @Override
    void done(TileSoloMachine m, TileRecipeMachine.Job j) {
        int casts = j.parallel;
        for (int i = 0; i < j.out.length; i++) {
            long times = ParallelHelper.calculateIntegralChancedOutputMultiplier(j.chance[i], casts);
            if (times <= 0) j.out[i] = null;
            else j.out[i].stackSize *= (int) times;
            j.chance[i] = 10000;
        }
        j.parallel = 1;
    }
}
