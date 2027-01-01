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

import gregtech.api.GregTechAPI;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.IHeatingCoil;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.api.util.ParallelHelper;
import gregtech.common.blocks.ItemMachines;
import gtPlusPlus.core.block.ModBlocks;
import gtPlusPlus.core.item.chemistry.general.ItemGenericChemBase;
import gtPlusPlus.core.util.math.MathUtils;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.nbthandlers.MTEHatchCatalysts;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.chemplant.MTEChemicalPlant;
import net.minecraft.item.Item;

/** Alembic Court. Native Chemical Plant map and physical inserts, pinned to
 * GT 5.09.54.277 (four pipe tiers). The VT host owns the clock and payment. */
final class ChemicalWork extends GrandWork {
    private static final int ID = 998, BUS = 31030, SOCKET = 8, LIFE = 50;

    private static MTEChemicalPlant machine() {
        if (!MachineProfile.gregTech()) return null;
        try {
            if (BUS >= GregTechAPI.METATILEENTITIES.length || RecipeMaps.chemicalPlantRecipes == null) return null;
            IMetaTileEntity g = GregTechAPI.METATILEENTITIES[ID], b = GregTechAPI.METATILEENTITIES[BUS];
            if (g == null || g.getClass() != MTEChemicalPlant.class || b == null
                || b.getClass() != MTEHatchCatalysts.class) return null;
            MTEChemicalPlant t = (MTEChemicalPlant) g;
            return t.getRecipeMap() == RecipeMaps.chemicalPlantRecipes && t.getMaxCatalystDurability() == LIFE ? t : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    private static ItemStack hardware(int id) {
        if (machine() == null) return null;
        try {
            ItemStack s = (id == ID ? GregtechItemList.ChemicalPlant_Controller : GregtechItemList.Bus_Catalysts).get(1);
            return s != null && s.stackSize == 1 && s.getItemDamage() == id
                && ItemMachines.getMetaTileEntity(s) == GregTechAPI.METATILEENTITIES[id] ? s : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static ItemStack donor() { return hardware(ID); }
    static ItemStack housing() { return hardware(BUS); }
    static boolean available() { return donor() != null && housing() != null; }

    private static boolean plain(ItemStack s) {
        return s != null && s.getItem() != null && s.stackSize > 0 && s.stackSize <= Math.min(64, s.getMaxStackSize())
            && !s.hasTagCompound() && !GTUtility.isAnyIntegratedCircuit(s) && !MTEChemicalPlant.isCatalyst(s);
    }

    /** An ingredient: Forestry's leaves carry their kind in a tag, and GregTech takes them. */
    private static boolean raw(ItemStack s) {
        return s != null && s.getItem() != null && s.stackSize > 0 && s.stackSize <= Math.min(64, s.getMaxStackSize())
            && !GTUtility.isAnyIntegratedCircuit(s) && !MTEChemicalPlant.isCatalyst(s);
    }

    private static boolean clean(FluidStack f) {
        return f != null && f.amount > 0 && f.tag == null && f.getFluid() != null
            && FluidRegistry.getFluid(f.getFluid().getName()) == f.getFluid();
    }

    // Inspect a copy only. The GT damage getter creates NBT for fresh stacks.
    private static int damage(ItemStack s) {
        if (s == null || s.getItem() == null || s.stackSize != 1 || !MTEChemicalPlant.isCatalyst(s)) return -1;
        if (!s.hasTagCompound()) return 0;
        NBTTagCompound n = s.getTagCompound().getCompoundTag("catalyst");
        if (!n.hasKey("Damage", 99) || n.getLong("MaxDamage") != LIFE) return -1;
        long wear = n.getLong("Damage");
        return wear >= 0 && wear < LIFE ? (int) wear : -1;
    }

    private static boolean feed(ItemStack s) {
        return raw(s) && RecipeMaps.chemicalPlantRecipes.containsInput(s);
    }

    static boolean slot(TileGrandMachine m, int i, ItemStack s) {
        if (i < 0 || i > SOCKET || m != null && (m.kind() != GrandKind.CHEMICAL || m.mode != 0) || machine() == null) return false;
        return i == SOCKET ? (m == null || m.slots[SOCKET] == null) && damage(s) >= 0 : feed(s);
    }

    // Slot nine is a manually fitted use slot, not an ordinary tag destination.
    static int wants(TileGrandMachine m, ItemStack s) {
        if (!slot(m, 0, s)) return 0;
        int empty = 0;
        for (int i = 0; i < SOCKET; i++) {
            ItemStack have = m.slots[i];
            if (have == null) {
                if (empty == 0) empty = 1 << i;
            } else if (TileMachine.same(have, s)) return have.stackSize < Math.min(64, have.getMaxStackSize()) ? 1 << i : 0;
        }
        return empty;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return mode == 0 && machine() != null && (feed(s) || damage(s) >= 0);
    }

    @Override
    boolean takes(Fluid f) {
        return f != null && machine() != null && RecipeMaps.chemicalPlantRecipes.containsInput(f);
    }

    @Override
    String[] pages() {
        return machine() == null ? new String[0] : new String[] { RecipeMaps.chemicalPlantRecipes.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine m) {
        return "MV+ | Set the circuit from NEI | Fit one listed catalyst in slot 9";
    }

    private static long budget(TileGrandMachine m) {
        return Math.min(4, m.amps()) * m.volts();
    }

    private static int material(Block b, int meta) {
        if (b == ModBlocks.blockCustomMachineCasings)
            return meta == 0 ? 0 : meta == 1 ? 2 : meta == 2 ? 6 : meta == 3 ? 7 : -1;
        if (b == GregTechAPI.sBlockCasings2 && meta == 0) return 1;
        if (b == GregTechAPI.sBlockCasings4) return meta == 1 ? 3 : meta == 2 ? 4 : meta == 0 ? 5 : -1;
        return -1;
    }

    /** Its 321 places were looked at less than a second ago. */
    private static final class Look {
        int again;
    }

    private static final class Frame {
        int shell = -1, machine = -1, pipe = -1, coil = -1;
    }

    // Only the bottom service rail belongs to GrandShape. The 321 remaining
    // cells are read-only. Query claims once per chunk before touching blocks.
    private static int frame(TileGrandMachine m, Frame h) {
        World w = m.getWorldObj();
        if (w == null || w.isRemote || m.owner == null || m.length != 7 || m.facing < 2 || m.facing > 5
            || m.yCoord < 0 || m.yCoord > 249) return TileSoloMachine.LACKS;
        ForgeDirection f = ForgeDirection.getOrientation(m.facing);
        int cx = m.xCoord - 3 * f.offsetX, cz = m.zCoord - 3 * f.offsetZ;
        if (!w.checkChunksExist(cx - 3, m.yCoord, cz - 3, cx + 3, m.yCoord + 6, cz + 3)) return TileSoloMachine.LACKS;
        for (int x = (cx - 3) >> 4; x <= (cx + 3) >> 4; x++)
            for (int z = (cz - 3) >> 4; z <= (cz + 3) >> 4; z++)
                if (!TeamScope.mayMine(m.owner, w, x << 4, z << 4)) return TileSoloMachine.LACKS;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            int far = Math.max(Math.abs(dx), Math.abs(dz));
            boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
            int x = cx + dx, z = cz + dz;
            boolean rear = corner && dx * f.offsetX + dz * f.offsetZ == -3;
            for (int i = far == 3 && !rear ? 1 : 0; i <= 6; i++) {
                int y = m.yCoord + i;
                if (!w.blockExists(x, y, z)) return TileSoloMachine.LACKS;
                Block b = w.getBlock(x, y, z);
                if (b == null) return TileSoloMachine.LACKS;
                if (corner || i == 6) {
                    int t = material(b, w.getBlockMetadata(x, y, z));
                    if (t < 0 || h.shell >= 0 && h.shell != t) return TileSoloMachine.LACKS;
                    h.shell = t;
                } else if (i == 0 || far == 2 && (i == 1 || i == 5)) {
                    int t = w.getBlockMetadata(x, y, z);
                    if (b != GregTechAPI.sBlockCasings1 || t < 0 || t > 9 || h.machine >= 0 && h.machine != t)
                        return TileSoloMachine.LACKS;
                    h.machine = t;
                } else if (far <= 1 && i % 2 == 1) {
                    if (!(b instanceof IHeatingCoil)) return TileSoloMachine.COILS;
                    HeatingCoilLevel level = ((IHeatingCoil) b).getCoilHeat(w.getBlockMetadata(x, y, z));
                    if (level == null || level.getTier() < 0 || h.coil >= 0 && h.coil != level.getTier())
                        return TileSoloMachine.COILS;
                    h.coil = level.getTier();
                } else if (far <= 1) {
                    int t = w.getBlockMetadata(x, y, z) - 11;
                    if (b != GregTechAPI.sBlockCasings2 || t < 1 || t > 4 || h.pipe >= 0 && h.pipe != t)
                        return TileSoloMachine.LACKS;
                    h.pipe = t;
                } else if (b != Blocks.air) return TileSoloMachine.LACKS;
            }
        }
        return h.machine < Math.min(9, m.tier()) ? TileSoloMachine.BETTER_CORE : 0;
    }

    private static boolean stop(TileGrandMachine m, int why) {
        m.why = why;
        return false;
    }

    // Same roll and durability as .277. A break returns a single carrier
    // through the stored job, and ends this use slot's rolls for that batch.
    private static boolean wear(ItemStack s, Frame h, int orders) {
        if (h.coil >= 10 && h.pipe >= 4) return false;
        int n = ItemGenericChemBase.getCatalystDamage(s);
        for (int k = 0; k < orders; k++) {
            if (MathUtils.randFloat(0, 10000000) / 10000000f < 1.2f - .2D * h.pipe && ++n >= LIFE) return true;
        }
        ItemGenericChemBase.setCatalystDamage(s, n);
        return false;
    }

    // Reserve worst-case outputs, including one carrier if the catalyst can
    // break. Carrier is a single item for the job, never one per parallel.
    private static boolean fits(TileGrandMachine m, ItemStack[] out, FluidStack[] fluid, int n, ItemStack carrier) {
        for (FluidStack f : fluid) if ((long) f.amount * n > Integer.MAX_VALUE) return false;
        if (carrier == null) return m.fits(out, fluid, n);
        ItemStack[] expanded = new ItemStack[out.length + 1];
        for (int i = 0; i < out.length; i++) {
            expanded[i] = out[i].copy();
            expanded[i].stackSize *= n;
        }
        expanded[out.length] = carrier;
        FluidStack[] volumes = new FluidStack[fluid.length];
        for (int i = 0; i < fluid.length; i++) {
            volumes[i] = fluid[i].copy();
            volumes[i].amount *= n;
        }
        return m.fits(expanded, volumes, 1);
    }

    // Detect damaged or truncated job data, including chance tables.
    private static int products(TileRecipeMachine.Job j) {
        int value = 97;
        for (int i = 0; i < j.out.length; i++) {
            ItemStack s = j.out[i];
            if (!plain(s) || j.chance[i] <= 0 || j.chance[i] > 10000) return 0;
            String id = Item.itemRegistry.getNameForObject(s.getItem());
            if (id == null) return 0;
            value = 31 * value + id.hashCode();
            value = 31 * value + s.getItemDamage();
            value = 31 * value + s.stackSize;
            value = 31 * value + j.chance[i];
        }
        for (int i = 0; i < j.fluid.length; i++) {
            FluidStack f = j.fluid[i];
            if (!clean(f) || j.fluidChance[i] <= 0 || j.fluidChance[i] > 10000) return 0;
            value = 31 * value + f.getFluid().getName().hashCode();
            value = 31 * value + f.amount;
            value = 31 * value + j.fluidChance[i];
        }
        return value == 0 ? 1 : value;
    }

    static boolean ready(TileGrandMachine m) {
        TileRecipeMachine.Job j = m.job;
        if (j == null) return true;
        NBTTagCompound e = j.extra;
        if (m.live instanceof Look && ((Look) m.live).again-- > 0 && e != null && m.circuit == e.getInteger("Program") && m.tier() >= e.getInteger("Core")
            && m.allowed() && MachineProfile.canRun(m)) {
            m.why = 0;
            return true;
        }
        if (m.kind() != GrandKind.CHEMICAL || m.mode != 0 || machine() == null || e == null
            || e.getInteger("Seal") != ID || !m.allowed() || !MachineProfile.canRun(m)
            || j.eut <= 0 || j.power <= 0 || !Double.isFinite(j.power) || j.total < 1 || !Double.isFinite(j.total)
            || !Double.isFinite(j.done) || j.done < 0 || j.done >= j.total || j.made != 0
            || j.parallel < 1 || j.parallel > 512 || j.parallel != e.getInteger("Orders")
            || j.eut != e.getInteger("RecipeEU") || j.power != e.getDouble("JobEU") || j.total != e.getDouble("JobTicks")
            || j.out.length != j.chance.length || j.fluid.length != j.fluidChance.length
            || j.out.length != e.getInteger("Items") || j.fluid.length != e.getInteger("Fluids")
            || e.getInteger("Products") == 0 || products(j) != e.getInteger("Products"))
            return stop(m, TileRecipeMachine.STOPPED);
        if (m.circuit != e.getInteger("Program")) return stop(m, TileSoloMachine.PICK);
        if (m.tier() < 2 || m.tier() < e.getInteger("Core") || j.eut > budget(m) || j.power > budget(m))
            return stop(m, TileSoloMachine.BETTER_CORE);
        Frame h = new Frame();
        m.why = frame(m, h);
        if (m.why != 0) return false;
        if (h.coil != e.getInteger("Coil") || h.pipe != e.getInteger("Pipe")
            || h.shell != e.getInteger("Metal") || h.machine != e.getInteger("Machine"))
            return stop(m, TileSoloMachine.LACKS);
        int n = j.out.length;
        boolean spent = e.getBoolean("Spent");
        if (spent && n == 0) return stop(m, TileRecipeMachine.STOPPED);
        ItemStack[] out = spent ? java.util.Arrays.copyOf(j.out, n - 1) : j.out;
        if (!fits(m, out, j.fluid, j.parallel, spent ? j.out[n - 1] : null)) return stop(m, TileRecipeMachine.FULL);
        Look l = m.live instanceof Look ? (Look) m.live : new Look();
        m.live = l;
        l.again = 19;
        return true;
    }

    private static int gates(TileGrandMachine m, GTRecipe r) {
        if (r == null || !r.mEnabled || r.mFakeRecipe || r.mHidden || r.mEUt < 1 || r.mDuration < 1
            || r.mNeedsEmptyOutput || r.mSpecialItems != null || r.mInputs.length > 4 || r.mOutputs.length > 6
            || r.mFluidInputs.length > 4 || r.mFluidOutputs.length > 3 || r.mOutputs.length + r.mFluidOutputs.length == 0)
            return TileRecipeMachine.IDLE;
        if (r.mEUt > budget(m)) return TileSoloMachine.BETTER_CORE;
        if (r.getMetadata(GTRecipeConstants.RESEARCH_ITEM) != null || r.getMetadata(GTRecipeConstants.SCANNING) != null
            || r.getMetadata(GTRecipeConstants.RESEARCH_STATION_DATA) != null) return TileSoloMachine.NO_RESEARCH;
        if (Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.LOW_GRAVITY))) return TileSoloMachine.NO_LOW_GRAVITY;
        if (Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.CLEANROOM))) return TileSoloMachine.NO_CLEANROOM;
        if (r.mSpecialValue < 0 || r.mSpecialValue > 7
            || r.getMetadataOrDefault(GTRecipeConstants.CHEMPLANT_CASING_TIER, r.mSpecialValue) != r.mSpecialValue)
            return TileSoloMachine.LACKS;
        boolean cost = r.mFluidInputs.length > 0, catalyst = false, circuit = false;
        for (int i = 0; i < r.mInputs.length; i++) {
            ItemStack s = r.mInputs[i];
            if (s == null || s.getItem() == null || r.getInputChance(i) != 10000) return TileRecipeMachine.IDLE;
            if (MTEChemicalPlant.isCatalyst(s)) {
                if (s.stackSize != 0 || catalyst || damage(m.slots[SOCKET]) < 0
                    || !GTUtility.areStacksEqual(s, m.slots[SOCKET], true)) return TileSoloMachine.LACKS;
                catalyst = true;
            } else if (GTUtility.isAnyIntegratedCircuit(s)) {
                if (s.stackSize != 0 || circuit || s.getItemDamage() != m.circuit) return TileSoloMachine.PICK;
                circuit = true;
            } else if (raw(s)) cost = true;
            else return TileRecipeMachine.IDLE;
        }
        if (!cost) return TileRecipeMachine.IDLE;
        for (int i = 0; i < r.mFluidInputs.length; i++)
            if (!clean(r.mFluidInputs[i]) || r.getFluidInputChance(i) != 10000) return TileRecipeMachine.IDLE;
        for (int i = 0; i < r.mOutputs.length; i++)
            if (!plain(r.mOutputs[i]) || r.getOutputChance(i) < 1 || r.getOutputChance(i) > 10000) return TileRecipeMachine.IDLE;
        for (int i = 0; i < r.mFluidOutputs.length; i++)
            if (!clean(r.mFluidOutputs[i]) || r.getFluidOutputChance(i) < 1 || r.getFluidOutputChance(i) > 10000)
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
                if (i == SOCKET ? damage(s) < 0 : !raw(s)) return false;
                for (int k = 0; k < m.slots.length; k++) if (k != i && s == m.slots[k]) return false;
                bins[items.size()] = i;
                items.add(s.copy());
            }
            for (int i = 0; i < tanks.length; i++) {
                FluidStack f = m.fluidIn[i];
                if (f == null) continue;
                if (!clean(f) || f.amount > m.fluidCap()) return false;
                for (int k = 0; k < i; k++) if (f == m.fluidIn[k]) return false;
                for (FluidStack y : m.fluidOut) if (f == y) return false;
                tanks[fluids.size()] = i;
                fluids.add(f.copy());
            }
            return !fluids.isEmpty() || items.size() > (m.slots[SOCKET] == null ? 0 : 1);
        }

        boolean exact(TileGrandMachine m, GTRecipe r, int orders) {
            long wanted = 0, used = 0;
            for (ItemStack s : r.mInputs) wanted += s.stackSize;
            for (int i = 0; i < items.size(); i++) {
                ItemStack s = m.slots[bins[i]];
                ItemStack left = items.get(i);
                if (bins[i] == SOCKET && left.stackSize != 1) return false;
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

    // Avoid a world/claim survey just for a menu tooltip.
    static int parallel(TileGrandMachine m) {
        return m == null || m.job == null || m.job.extra == null ? 8
            : Math.max(1, Math.min(8, m.job.extra.getInteger("Lanes")));
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine base) {
        if (!(base instanceof TileGrandMachine)) return null;
        TileGrandMachine m = (TileGrandMachine) base;
        m.why = TileRecipeMachine.IDLE;
        if (m.kind() != GrandKind.CHEMICAL || m.job != null || m.mode != 0 || m.holding || m.length != 7
            || m.getWorldObj() == null || m.getWorldObj().isRemote || !m.allowed() || !MachineProfile.canRun(m)
            || m.owner == null || machine() == null) return null;
        if (m.circuit < 0 || m.circuit > 24) {
            m.why = TileSoloMachine.PICK;
            return null;
        }
        if (m.tier() < 2) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        Stock stock = new Stock(m);
        if (!stock.read(m)) return null;
        ItemStack[] items = stock.items.toArray(new ItemStack[stock.items.size() + 1]);
        ItemStack circuit = SteamRecipes.circuit(m.circuit);
        if (!GTUtility.isAnyIntegratedCircuit(circuit) || circuit.stackSize != 0 || circuit.getItemDamage() != m.circuit)
            return null;
        items[items.length - 1] = circuit.copy();
        FluidStack[] fluids = stock.fluids.toArray(new FluidStack[0]);
        GTRecipe r = RecipeMaps.chemicalPlantRecipes.findRecipeQuery()
            .items(items).fluids(fluids).voltage(budget(m)).find();
        m.why = gates(m, r);
        if (m.why != 0) return null;
        Frame h = new Frame();
        m.why = frame(m, h);
        if (m.why != 0) return null;
        if (h.shell < r.mSpecialValue) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        ItemStack catalyst = null;
        for (ItemStack s : r.mInputs) if (MTEChemicalPlant.isCatalyst(s)) catalyst = m.slots[SOCKET].copy();

        // Gate the unscaled GT recipe before applying the host's rate.
        double price = r.mEUt * m.power();
        double ticks = r.mDuration * (2 * m.time()) / (1 + h.coil);
        if (!(price > 0) || !Double.isFinite(price) || !(ticks > 0) || !Double.isFinite(ticks)) return null;
        int cap = (int) Math.min(h.pipe * 2, budget(m) / price);
        int available = (int) Math.min(512, r.maxParallelCalculatedByInputs(512, fluids, items));
        if (available < 1 || cap < 1) return null;
        int lanes = Math.min(cap, available);
        double rate = lanes * price;
        while (rate <= budget(m) / 4.0 && ticks > 1) {
            ticks /= 4;
            rate *= 4;
        }

        // Adjacent short runs can share a clock job. Never use a last
        // catalyst to cover a second run after it could already have broken.
        int rounds = (int) Math.ceil(TileSoloMachine.BATCH / ticks);
        int orders = Math.min(available, lanes * Math.min(64, rounds));
        boolean wearing = catalyst != null && (h.coil < 10 || h.pipe < 4);
        int life = wearing ? LIFE - damage(catalyst) : Integer.MAX_VALUE;
        if (wearing) orders = Math.min(orders, Math.max(lanes, life));
        ItemStack carrier = orders >= life ? GregtechItemList.EmptyCatalystCarrier.get(1) : null;
        if (orders >= life && (!plain(carrier) || carrier.stackSize != 1)) return null;
        int lo = 0, hi = orders;
        while (lo < hi) {
            int n = (lo + hi + 1) >>> 1;
            if (fits(m, r.mOutputs, r.mFluidOutputs, n, n >= life ? carrier : null)) lo = n;
            else hi = n - 1;
        }
        if (lo < 1) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        orders = lo;
        if (orders < lanes) {
            rate = rate / lanes * orders;
            lanes = orders;
        }
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.eut = r.mEUt;
        j.parallel = orders;
        j.power = rate;
        j.total = ticks * orders / lanes;
        TileSoloMachine.wholeBatch(j);
        if (!Double.isFinite(j.power) || j.power <= 0 || j.power > budget(m) || j.total < 1) return null;
        r.consumeInput(orders, fluids, items);
        if (items[items.length - 1].stackSize != 0 || !stock.exact(m, r, orders)) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        boolean spent = wearing && wear(catalyst, h, orders);
        if (spent && carrier == null) return null;
        int outputs = r.mOutputs.length;
        j.out = new ItemStack[outputs + (spent ? 1 : 0)];
        j.chance = new int[j.out.length];
        for (int i = 0; i < outputs; i++) {
            j.out[i] = r.mOutputs[i].copy();
            j.chance[i] = r.getOutputChance(i);
        }
        if (spent) {
            j.out[outputs] = carrier.copy();
            j.chance[outputs] = 10000;
        }
        j.fluid = new FluidStack[r.mFluidOutputs.length];
        j.fluidChance = new int[j.fluid.length];
        for (int i = 0; i < j.fluid.length; i++) {
            j.fluid[i] = r.mFluidOutputs[i].copy();
            j.fluidChance[i] = r.getFluidOutputChance(i);
        }
        int stamp = products(j);
        if (stamp == 0) return null;
        NBTTagCompound e = j.extra = new NBTTagCompound();
        e.setInteger("Seal", ID);
        e.setInteger("Core", m.tier());
        e.setInteger("Program", m.circuit);
        e.setInteger("Metal", h.shell);
        e.setInteger("Machine", h.machine);
        e.setInteger("Coil", h.coil);
        e.setInteger("Pipe", h.pipe);
        e.setInteger("Lanes", lanes);
        e.setInteger("Orders", orders);
        e.setInteger("RecipeEU", r.mEUt);
        e.setDouble("JobEU", j.power);
        e.setDouble("JobTicks", j.total);
        e.setInteger("Items", j.out.length);
        e.setInteger("Fluids", j.fluid.length);
        e.setInteger("Products", stamp);
        e.setBoolean("Spent", spent);
        stock.commit(m);
        if (wearing) m.slots[SOCKET] = spent ? null : catalyst;
        m.last = r;
        m.saveSoon();
        return j;
    }

    // Roll once, after payment. VT then puts away those exact amounts,
    // without applying its secondary-output multiplier or multiplying the carrier.
    @Override
    void done(TileSoloMachine m, TileRecipeMachine.Job j) {
        int n = j.parallel;
        for (int i = 0; i < j.out.length; i++) {
            if (i == j.out.length - 1 && j.extra.getBoolean("Spent")) break;
            long times = ParallelHelper.calculateIntegralChancedOutputMultiplier(j.chance[i], n);
            if (times <= 0) j.out[i] = null;
            else j.out[i].stackSize *= (int) times;
            j.chance[i] = 10000;
        }
        for (int i = 0; i < j.fluid.length; i++) {
            long times = ParallelHelper.calculateIntegralChancedOutputMultiplier(j.fluidChance[i], n);
            if (times <= 0) j.fluid[i] = null;
            else j.fluid[i].amount *= (int) times;
            j.fluidChance[i] = 10000;
        }
        j.parallel = 1;
    }
}
