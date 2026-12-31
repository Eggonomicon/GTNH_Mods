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
import com.valier.tweaks.pipe.TeamScope;
import net.minecraft.init.Blocks;
import goodgenerator.blocks.tileEntity.MTEPreciseAssembler;
import gregtech.GTMod;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GlassTier;
import gregtech.common.pollution.Pollution;
import goodgenerator.loader.Loaders;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.common.blocks.ItemMachines;

/** Two native auto-assembler modes on the VT job clock. Native hardware is
 * fitted to untouched sockets, not owned or rewritten as VT shell blocks. */
final class PreciseWork extends GrandWork {
    private static MTEPreciseAssembler machine() {
        if (!MachineProfile.gregTech()) return null;
        try {
            int id = MetaTileEntityIDs.PreciseAssembler.ID;
            if (id != 32018 || id >= GregTechAPI.METATILEENTITIES.length) return null;
            IMetaTileEntity g = GregTechAPI.METATILEENTITIES[id];
            if (g == null || g.getClass() != MTEPreciseAssembler.class
                || GoodGeneratorRecipeMaps.preciseAssemblerRecipes == null || RecipeMaps.assemblerRecipes == null) return null;
            MTEPreciseAssembler a = (MTEPreciseAssembler) g;
            java.util.Collection<RecipeMap<?>> maps = a.getAvailableRecipeMaps();
            return maps.contains(GoodGeneratorRecipeMaps.preciseAssemblerRecipes) && maps.contains(RecipeMaps.assemblerRecipes)
                ? a : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static ItemStack donor() {
        MTEPreciseAssembler g = machine();
        if (g == null) return null;
        try {
            ItemStack s = g.getStackForm(1L);
            return s != null && s.stackSize == 1 && s.getItemDamage() == MetaTileEntityIDs.PreciseAssembler.ID
                && ItemMachines.getMetaTileEntity(s) == g ? s : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static boolean available() {
        return donor() != null;
    }

    private static RecipeMap<?> map(int mode) {
        return mode == 0 ? GoodGeneratorRecipeMaps.preciseAssemblerRecipes : RecipeMaps.assemblerRecipes;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return (mode == 0 || mode == 1) && s != null && s.getItem() != null && machine() != null
            && !GTUtility.isAnyIntegratedCircuit(s) && map(mode).containsInput(s);
    }

    @Override
    boolean takes(Fluid f) {
        return f != null && machine() != null && (map(0).containsInput(f) || map(1).containsInput(f));
    }

    @Override
    String[] pages() {
        return machine() == null ? new String[0] : new String[] { map(0).unlocalizedName, map(1).unlocalizedName };
    }

    @Override
    String note(TileSoloMachine base) {
        return base.mode == 0 ? "Precision | one lane | match the unit casing"
            : "Assembly | 16-256 lanes | IV or higher";
    }

    // Only a valid, surveyed server frame or its saved job can advertise parallelism.
    static int parallel(TileGrandMachine m) {
        if (m.mode != 1) return 1;
        if (m.job != null && m.job.extra != null) {
            int g = m.job.extra.getInteger("Unit");
            if (g >= 0 && g <= 4) return 16 << g;
        }
        return m.live instanceof Frame ? 16 << ((Frame) m.live).unit : 1;
    }

    private static final class Frame {
        int unit, floor, glass, again;
        long voltage, budget;
        long paidTick = Long.MIN_VALUE;
    }

    // 105 native sockets plus 63 open cells. A full check precedes every
    // transaction. At most four owner queries regardless of orientation.
    private static Frame survey(TileGrandMachine m) {
        World w = m.getWorldObj();
        if (w == null || w.isRemote || m.owner == null || m.length != 5 || m.facing < 2 || m.facing > 5
            || m.yCoord < 0 || m.yCoord > 251) return null;
        ForgeDirection f = ForgeDirection.getOrientation(m.facing);
        int cx = m.xCoord - 2 * f.offsetX, cz = m.zCoord - 2 * f.offsetZ;
        int dx = f.offsetX == 0 ? 4 : 2, dz = 6 - dx;
        if (!w.checkChunksExist(cx - dx, m.yCoord, cz - dz, cx + dx, m.yCoord + 4, cz + dz)) return null;
        for (int x = (cx - dx) >> 4; x <= (cx + dx) >> 4; x++)
            for (int z = (cz - dz) >> 4; z <= (cz + dz) >> 4; z++)
                if (!TeamScope.mayMine(m.owner, w, x << 4, z << 4)) return null;
        int unit = -1, floor = -1, glass = -1;
        Block pane = null;
        int state = -1;
        for (int h = 0; h < 5; h++) for (int d = 0; d < 5; d++) {
            int span = h == 4 ? 4 : 3;
            if (h == 0 && (d == 0 || d == 4)) continue;
            for (int a = -span; a <= span; a++) {
                if (h == 4 && d == 2 && Math.abs(a) < 2) continue;
                int x = m.xCoord - f.offsetX * d - f.offsetZ * a;
                int z = m.zCoord - f.offsetZ * d + f.offsetX * a;
                int y = m.yCoord + h;
                if (!w.blockExists(x, y, z)) return null;
                Block b = w.getBlock(x, y, z);
                if (b == null) return null;
                if (h > 0 && h < 4 && d % 2 == 0) {
                    if (b != Blocks.air) return null;
                    continue;
                }
                int meta = w.getBlockMetadata(x, y, z);
                if (h == 0) {
                    if (b != GregTechAPI.sBlockCasings1 || meta < 5 || meta > 9 || floor >= 0 && meta != floor) return null;
                    floor = meta;
                } else if (h == 4) {
                    int grade = b == Loaders.impreciseUnitCasing && meta == 0 ? 0
                        : b == Loaders.preciseUnitCasing && meta >= 0 && meta < 4 ? meta + 1 : -1;
                    if (grade < 0 || unit >= 0 && grade != unit) return null;
                    unit = grade;
                } else if (b != pane || meta != state) {
                    Integer tier = GlassTier.getGlassBlockTier(b, meta);
                    if (tier == null || tier < 4 || glass >= 0 && glass != tier) return null;
                    pane = b;
                    state = meta;
                    glass = tier;
                }
            }
        }
        if (unit < 0 || floor < 5 || glass < 4) return null;
        Frame frame = m.live instanceof Frame ? (Frame) m.live : new Frame();
        frame.unit = unit;
        frame.floor = floor;
        frame.glass = glass;
        frame.voltage = floor >= 9 ? m.volts() : Math.min(ItemVoltageCore.volts(floor), m.volts());
        // Two integrated IV energy hatches. The core raises their voltage, never their amperage.
        frame.budget = Math.min(4, m.amps()) * frame.voltage;
        m.live = frame;
        return frame;
    }

    /** While it works, its 168 places are looked at once a second. */
    private static Frame look(TileGrandMachine m) {
        if (m.live instanceof Frame && ((Frame) m.live).again-- > 0) return (Frame) m.live;
        Frame f = survey(m);
        if (f == null) m.live = null;
        else f.again = 19;
        return f;
    }

    private static boolean stop(TileGrandMachine m, int why) {
        m.why = why;
        return false;
    }

    private static boolean clean(FluidStack s) {
        return s != null && s.amount > 0 && s.tag == null && s.getFluid() != null
            && FluidRegistry.getFluid(s.getFluid().getName()) == s.getFluid();
    }

    // Called once by the successful payment path. The IV muffler releases
    // 50% of the donor's 780 per second. Partial seconds live on VT's ledger.
    static void paid(TileGrandMachine m) {
        if (!(m.live instanceof Frame) || m.kind() != GrandKind.PRECISE || m.job == null
            || m.status != TileRecipeMachine.RUNNING || !(m.used > 0) || !GTMod.proxy.mPollution) return;
        Frame f = (Frame) m.live;
        World w = m.getWorldObj();
        long now = w.getTotalWorldTime();
        if (f.paidTick == now) return;
        f.paidTick = now;
        PowerLedger l = m.ledger();
        if (++l.exhaust >= 20) {
            l.exhaust = 0;
            ForgeDirection face = ForgeDirection.getOrientation(m.facing);
            Pollution.addPollution(w, (m.xCoord - face.offsetX * 4) >> 4, (m.zCoord - face.offsetZ * 4) >> 4, 390);
        }
    }

    static boolean ready(TileGrandMachine m) {
        TileRecipeMachine.Job j = m.job;
        if (j == null) return true;
        NBTTagCompound e = j.extra;
        if (m.kind() != GrandKind.PRECISE || !MachineProfile.gregTech() || e == null
            || e.getInteger("Seal") != 32018 || m.mode != e.getInteger("Path") || m.mode < 0 || m.mode > 1
            || !m.allowed() || !MachineProfile.canRun(m) || m.circuit != e.getInteger("Config")
            || j.eut <= 0 || j.power <= 0 || !Double.isFinite(j.power) || j.total < 1 || !Double.isFinite(j.total)
            || !Double.isFinite(j.done) || j.done < 0 || j.done >= j.total || j.made != 0
            || j.out.length != 1 || j.out[0] == null || j.out[0].getItem() == null || j.out[0].stackSize < 1
            || j.out[0].stackSize != e.getInteger("Size") || j.chance.length != 1 || j.chance[0] < 1
            || j.chance[0] > 10000 || j.chance[0] != e.getInteger("Chance") || j.fluid.length != 0
            || j.parallel < 1 || j.parallel != e.getInteger("Orders")
            || j.eut != e.getInteger("RecipeEU") || j.power != e.getDouble("JobEU") || j.total != e.getDouble("JobTicks"))
            return stop(m, TileRecipeMachine.STOPPED);
        if (m.tier() < 5 || m.tier() < e.getInteger("Core")) return stop(m, TileSoloMachine.BETTER_CORE);
        if (e.getBoolean("Sterile") && SoloRecipes.cleanness(m.cleanroom) < 10000)
            return stop(m, TileSoloMachine.NO_CLEANROOM);
        Frame f = look(m);
        if (f == null || f.unit < e.getInteger("Unit") || f.glass < e.getInteger("Pane") || f.floor < e.getInteger("Deck"))
            return stop(m, TileSoloMachine.LACKS);
        if (j.eut > f.voltage || j.power > f.budget) return stop(m, TileSoloMachine.BETTER_CORE);
        if (!room(m, j.out[0], j.parallel)) return stop(m, TileRecipeMachine.FULL);
        m.why = 0;
        return true;
    }

    // The preflight limit below is deliberately the physical output bins. We
    // don't depend on the overflow queue, including when a saved job resumes.
    private static int capacity(TileGrandMachine m, ItemStack out) {
        if (m.holding) return 0;
        int max = Math.min(64, out.getMaxStackSize()), total = 0;
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) {
            ItemStack s = m.slots[i];
            if (s == null) total += max;
            else if (s.stackSize > 0 && s.stackSize < max && TileMachine.same(out, s)) total += max - s.stackSize;
        }
        // 2.25.0: sixteen of something that does not stack: one order, the rest of it waits inside
        return total >= out.stackSize ? total / out.stackSize : m.fits(new ItemStack[] { out }, null, 1) ? 1 : 0;
    }

    private static boolean room(TileGrandMachine m, ItemStack out, int orders) {
        return capacity(m, out) >= orders;
    }

    private static boolean sterile(GTRecipe r) {
        return r.mSpecialValue == -200 || Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.CLEANROOM));
    }

    private static int gates(TileGrandMachine m, GTRecipe r, Frame f, ItemStack selector) {
        if (r == null || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mEUt < 1 || r.mDuration < 1
            || r.mNeedsEmptyOutput || r.mSpecialItems != null || r.mOutputs.length != 1 || r.mOutputs[0] == null
            || r.mOutputs[0].getItem() == null || r.mOutputs[0].stackSize < 1 || r.mOutputs[0].stackSize > 576 // graphene comes by the 512
            || r.getOutputChance(0) < 1 || r.getOutputChance(0) > 10000
            || r.mInputs.length < 1 || r.mInputs.length > (m.mode == 0 ? 4 : 9)
            || r.mFluidInputs.length > (m.mode == 0 ? 4 : 1) || r.mFluidOutputs.length != 0)
            return TileRecipeMachine.IDLE;
        if (r.mEUt > f.voltage) return TileSoloMachine.BETTER_CORE;
        if (r.getMetadata(GTRecipeConstants.RESEARCH_ITEM) != null || r.getMetadata(GTRecipeConstants.SCANNING) != null
            || r.getMetadata(GTRecipeConstants.RESEARCH_STATION_DATA) != null) return TileSoloMachine.NO_RESEARCH;
        if (Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.LOW_GRAVITY)) || r.mSpecialValue == -100
            || r.mSpecialValue == -300) return TileSoloMachine.NO_LOW_GRAVITY;
        if (sterile(r) && SoloRecipes.cleanness(m.cleanroom) < 10000) return TileSoloMachine.NO_CLEANROOM;
        if (m.mode == 0) {
            if (r.mSpecialValue < 0 || r.mSpecialValue > f.unit
                || r.getMetadataOrDefault(GTRecipeConstants.PRECISE_ASSEMBLER_CASING_TIER, r.mSpecialValue) != r.mSpecialValue)
                return TileSoloMachine.LACKS;
        } else if (r.mSpecialValue != 0 && r.mSpecialValue != -200
            || r.getMetadata(GTRecipeConstants.PRECISE_ASSEMBLER_CASING_TIER) != null) return TileRecipeMachine.IDLE;
        int consumed = 0;
        for (int i = 0; i < r.mInputs.length; i++) {
            ItemStack s = r.mInputs[i];
            if (s == null || s.getItem() == null || s.stackSize < 0 || s.stackSize > 576 || r.getInputChance(i) != 10000)
                return TileRecipeMachine.IDLE;
            if (GTUtility.isAnyIntegratedCircuit(s)) {
                if (s.stackSize != 0 || selector == null || !TileMachine.same(s, selector)) return TileSoloMachine.PICK;
            } // else none of it is used up: a mold
            consumed += s.stackSize;
        }
        if (consumed == 0) return TileRecipeMachine.IDLE;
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
        final int[] bins = new int[TileRecipeMachine.IN];
        final int[] tanks;

        Stock(TileGrandMachine m) {
            tanks = new int[m.fluidIn.length];
        }

        boolean read(TileGrandMachine m) {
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
            return true;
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
        if (m.kind() != GrandKind.PRECISE || m.job != null || m.mode < 0 || m.mode > 1 || m.length != 5 || m.holding
            || m.getWorldObj() == null || m.getWorldObj().isRemote || !m.allowed() || !MachineProfile.canRun(m)
            || m.owner == null) return null;
        if (m.circuit < 0 || m.circuit > 24) {
            m.why = TileSoloMachine.PICK;
            return null;
        }
        if (m.tier() < 5) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        Stock stock = new Stock(m);
        if (!stock.read(m) || machine() == null) return null;
        ItemStack selector = m.circuit > 0 ? SteamRecipes.circuit(m.circuit) : null;
        if (m.circuit > 0 && (selector == null || selector.getItem() == null || selector.stackSize != 0)) return null;
        ItemStack[] items = stock.items.toArray(new ItemStack[stock.items.size() + (selector == null ? 0 : 1)]);
        if (selector != null) items[items.length - 1] = selector.copy();
        FluidStack[] fluids = stock.fluids.toArray(new FluidStack[0]);
        Frame f = survey(m);
        if (f == null) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        GTRecipe r = map(m.mode).findRecipeQuery().items(items).fluids(fluids).voltage(f.voltage).find();
        m.why = gates(m, r, f, selector);
        if (m.why != 0) return null;
        int room = capacity(m, r.mOutputs[0]);
        if (room <= 0) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        // A precise order never runs in parallel. Consecutive work may share
        // one paid job, but costs the sum of all per-order times and materials.
        int cap = m.mode == 0 ? 1 : 16 << f.unit;
        int available = (int) Math.min(room, r.maxParallelCalculatedByInputs(room, fluids, items));
        int lanes = (int) Math.min(Math.min(cap, available), f.budget / (r.mEUt * m.power()));
        if (lanes < 1) return null;
        // GregTech's: all of the time for Precision, half of it for Assembler
        double rate = (double) lanes * r.mEUt * m.power(), ticks = r.mDuration * m.time() * (m.mode == 0 ? 1 : .5);
        while (rate <= f.budget / 4.0 && ticks > 1) {
            rate *= 4;
            ticks /= 4;
        }
        int orders = Math.min(available, lanes * (int) Math.ceil(TileSoloMachine.BATCH / ticks));
        if (orders < lanes || !m.fits(r.mOutputs, null, orders)) return null;
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.out = new ItemStack[] { r.mOutputs[0].copy() };
        j.chance = new int[] { r.getOutputChance(0) };
        j.fluid = new FluidStack[0];
        j.fluidChance = new int[0];
        j.eut = r.mEUt;
        j.parallel = orders;
        j.power = rate;
        j.total = ticks * orders / lanes;
        TileSoloMachine.wholeBatch(j);
        if (!Double.isFinite(j.power) || j.power <= 0 || j.power > f.budget || j.total < 1) return null;
        NBTTagCompound e = j.extra = new NBTTagCompound();
        e.setInteger("Seal", 32018);
        e.setInteger("Path", m.mode);
        e.setInteger("Config", m.circuit);
        e.setInteger("Core", m.tier());
        e.setInteger("Unit", f.unit);
        e.setInteger("Deck", f.floor);
        e.setInteger("Pane", f.glass);
        e.setBoolean("Sterile", sterile(r));
        e.setInteger("Orders", orders);
        e.setInteger("RecipeEU", r.mEUt);
        e.setDouble("JobEU", j.power);
        e.setDouble("JobTicks", j.total);
        e.setInteger("Size", j.out[0].stackSize);
        e.setInteger("Chance", j.chance[0]);
        r.consumeInput(orders, fluids, items);
        if (!stock.exact(m, r, orders) || selector != null && items[items.length - 1].stackSize != 0) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        stock.commit(m);
        m.last = r;
        m.saveSoon();
        return j;
    }
}
