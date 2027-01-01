package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.grid.GridEnergy;
import com.valier.tweaks.pipe.TeamScope;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IBasicEnergyContainer;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTECable;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.tileentities.generators.MTEMagicEnergyConverter;

/** Three fixed donor grades. Paid work is held only in the persistent
 * PowerLedger. A magic boost changes the delivery multiplier, not voltage. */
final class MagicConverterWork extends SoloWork {
    private static final long LIMIT = 4L * 2147483647000L; // PowerLedger.read
    private final SoloKind kind;

    MagicConverterWork(SoloKind k) {
        kind = k;
    }

    static int tier(SoloKind k) {
        return k == SoloKind.MAGIC_CONVERTER ? 1 : k == SoloKind.MAGIC_CONVERTER_MV ? 2
            : k == SoloKind.MAGIC_CONVERTER_HV ? 3 : 0;
    }

    private static MTEMagicEnergyConverter machine(SoloKind k) {
        int t = tier(k), id = 1122 + t;
        if (t == 0 || !MachineProfile.gregTech()) return null;
        try {
            if (id >= GregTechAPI.METATILEENTITIES.length || RecipeMaps.magicFuels == null) return null;
            IMetaTileEntity g = GregTechAPI.METATILEENTITIES[id];
            if (g == null || g.getClass() != MTEMagicEnergyConverter.class) return null;
            MTEMagicEnergyConverter base = (MTEMagicEnergyConverter) g;
            return base.mTier == t && base.getRecipeMap() == RecipeMaps.magicFuels
                && base.getEfficiency() == 100 - t * 5 && base.getPollution() == 0 ? base : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static ItemStack donor(SoloKind k) {
        MTEMagicEnergyConverter g = machine(k);
        if (g == null) return null;
        try {
            ItemStack s = (tier(k) == 1 ? ItemList.MagicEnergyConverter_LV : tier(k) == 2
                ? ItemList.MagicEnergyConverter_MV : ItemList.MagicEnergyConverter_HV).get(1L);
            return s != null && s.stackSize == 1 && s.getItemDamage() == 1122 + tier(k)
                && ItemMachines.getMetaTileEntity(s) == g ? s : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static boolean available(SoloKind k) {
        return donor(k) != null;
    }

    private static boolean fuel(GTRecipe r) {
        return r != null && r.mEnabled && !r.mHidden && !r.mFakeRecipe && r.mSpecialItems == null
            && r.mEUt == 0 && r.mDuration == 0 && r.mSpecialValue > 0 && !r.mNeedsEmptyOutput
            && r.mFluidOutputs.length == 0 && r.mOutputs.length <= 1
            && r.getMetadata(GTRecipeConstants.RESEARCH_ITEM) == null && r.getMetadata(GTRecipeConstants.SCANNING) == null
            && r.getMetadata(GTRecipeConstants.RESEARCH_STATION_DATA) == null
            && !Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.LOW_GRAVITY))
            && !Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.CLEANROOM));
    }

    private static boolean plain(ItemStack s) {
        return s != null && s.getItem() != null && !s.hasTagCompound() && s.stackSize >= 1
            && s.stackSize <= Math.min(64, s.getMaxStackSize());
    }

    private static final class Offer {
        final long milli;
        final ItemStack result;
        Offer(long value, ItemStack out) {
            milli = value * 1100L; // native whole EU plus VT's tenth, including all fractional carry
            result = out;
        }
    }

    /** Only real solid fuel or a filled item with its actual matching
     * container return. The donor itself quotes each item in whole EU. */
    private static Offer solid(MTEMagicEnergyConverter g, ItemStack input) {
        if (g == null || !plain(input)) return null;
        try {
            ItemStack one = input.copy();
            one.stackSize = 1;
            GTRecipe r = RecipeMaps.magicFuels.findRecipeQuery().items(one).find();
            if (!fuel(r) || r.mInputs.length != 1 || !plain(r.mInputs[0]) || r.mInputs[0].stackSize != 1
                || !TileMachine.same(one, r.mInputs[0]) || r.getInputChance(0) != 10000
                || r.mFluidInputs.length != 0) return null;
            FluidStack inside = GTUtility.getFluidForFilledItem(one, true);
            if (inside == null && !g.solidFuelOverride(one)) return null;
            ItemStack result = g.getEmptyContainer(one);
            if (r.mOutputs.length == 1) {
                if (!plain(result) || !plain(r.mOutputs[0]) || r.mOutputs[0].stackSize != result.stackSize
                    || !TileMachine.same(r.mOutputs[0], result) || r.getOutputChance(0) != 10000
                    || TileMachine.same(one, result)) return null;
            } else if (result != null) return null;
            if (inside != null) {
                ItemStack empty = GTUtility.getContainerItem(one, true);
                if (inside.amount < 1 || inside.amount > 1000 || inside.tag != null || !plain(empty) || empty.stackSize != 1
                    || result != null && !TileMachine.same(result, empty)) return null;
                result = empty; // most fuels in cells don't list the empty one: it comes back all the same
            }
            long eu = g.getFuelValue(one, true);
            if (eu != r.mSpecialValue * 10L * g.getEfficiency() || eu > LIMIT / 1100) return null;
            return new Offer(inside == null ? eu : eu * inside.amount / 1000, result); // a vial holds a quarter of a bucket
        } catch (RuntimeException | LinkageError unsupported) {
            return null;
        }
    }

    /** FuelBackend also indexes cell recipes by their contained liquid.
     * A tank can use that route only when the cell's sole output is its shell. */
    private static Offer liquid(MTEMagicEnergyConverter g, FluidStack input) {
        if (g == null || input == null || input.amount < 1 || input.tag != null || input.getFluid() == null
            || FluidRegistry.getFluid(input.getFluid().getName()) != input.getFluid()) return null;
        try {
            FluidStack one = new FluidStack(input.getFluid(), 1);
            GTRecipe r = RecipeMaps.magicFuels.getBackend().findFuel(one);
            if (!fuel(r) || g.consumedFluidPerOperation(one) != 1) return null;
            if (r.mInputs.length == 0) {
                if (r.mFluidInputs.length != 1 || r.mFluidInputs[0] == null || r.mFluidInputs[0].amount < 1
                    || !one.isFluidEqual(r.mFluidInputs[0]) || r.getFluidInputChance(0) != 10000
                    || r.mOutputs.length != 0) return null;
            } else {
                if (r.mInputs.length != 1 || !plain(r.mInputs[0]) || r.mInputs[0].stackSize != 1
                    || r.mFluidInputs.length != 0 || r.mOutputs.length > 1 || r.getInputChance(0) != 10000) return null;
                ItemStack cell = r.mInputs[0].copy();
                FluidStack inside = GTUtility.getFluidForFilledItem(cell, true);
                if (inside == null || !one.isFluidEqual(inside)) return null;
                if (r.mOutputs.length > 0) {
                    ItemStack empty = GTUtility.getContainerItem(cell, true);
                    if (!plain(empty) || !plain(r.mOutputs[0]) || !TileMachine.same(empty, r.mOutputs[0])
                        || r.mOutputs[0].stackSize != 1 || r.getOutputChance(0) != 10000) return null;
                }
            }
            long eu = g.getFuelValue(one, true);
            return eu > 0 && eu == (long) r.mSpecialValue * g.getEfficiency() / 100 ? new Offer(eu, null) : null;
        } catch (RuntimeException | LinkageError unsupported) {
            return null;
        }
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return mode == 0 && solid(machine(kind), s) != null;
    }

    @Override
    boolean takes(Fluid f) {
        return f != null && liquid(machine(kind), new FluidStack(f, 1)) != null;
    }

    @Override
    String[] pages() {
        return machine(kind) == null ? new String[0] : new String[] { RecipeMaps.magicFuels.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine m) {
        return "Magic fuel in | " + (8 << (2 * tier(kind))) + " V front | 4 A, up to 16 A with charge";
    }

    @Override
    boolean ticks() { return true; }

    private static int room(TileSoloMachine m, ItemStack s) {
        int empty = -1, max = Math.min(64, s.getMaxStackSize());
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) {
            ItemStack a = m.slots[i];
            if (a == null) {
                if (empty < 0) empty = i;
            } else if (a.stackSize > 0 && a.stackSize + s.stackSize <= max && TileMachine.same(a, s)) return i;
        }
        return empty;
    }

    private static long amps(TileEntity te, long offer) {
        if (te instanceof IGregTechTileEntity) {
            Object meta = ((IGregTechTileEntity) te).getMetaTileEntity();
            if (meta instanceof MTECable) return Math.min(offer, ((MTECable) meta).mAmperage);
        }
        if (te instanceof IBasicEnergyContainer)
            return Math.min(offer, ((IBasicEnergyContainer) te).getInputAmperage());
        return offer;
    }

    @Override
    void tick(TileSoloMachine m) {
        World w = m.getWorldObj();
        if (w == null || w.isRemote || m.isInvalid() || m.unloaded) return;
        PowerLedger l = m.ledger();
        // Like StormWork, use this non-rotating machine's transient ledger
        // timer to prevent duplicate emission from a re-entrant call.
        long tick = w.getTotalWorldTime() + 1;
        if (l.rotorLimit == tick) return;
        l.rotorLimit = tick;
        m.level = 0;
        m.used = 0;
        m.onMagic = false;
        l.sent = 0;
        boolean waiting = m.status == TileRecipeMachine.IDLE || m.status == TileRecipeMachine.FULL;
        if (waiting && !m.changed && m.clock % 20 != 0) return;
        m.changed = false;
        m.status = TileRecipeMachine.STOPPED;
        int tier = tier(kind);
        long v = 8L << (2 * tier);
        if (m.length != 1 || m.checkIn != 0 || m.owner == null || m.facing < 2 || m.facing > 5 || m.job != null
            || m.mode != 0 || m.circuit != 0 || m.holding || !MachineProfile.gregTech() || !MachineProfile.canRun(m)
            || !w.blockExists(m.xCoord, m.yCoord, m.zCoord) || w.getTileEntity(m.xCoord, m.yCoord, m.zCoord) != m
            || m.kind() != kind || tier == 0 || m.tier() != tier || m.volts() != v || !m.allowed()
            || l.milli < 0 || l.milli > LIMIT || !Double.isFinite(m.charge) || m.charge < 0) return;
        MTEMagicEnergyConverter g = machine(kind);
        if (g == null) return;
        m.status = TileRecipeMachine.IDLE;
        long target = 4 * v;
        int slot = -1, tank = -1, output = -1;
        Offer offer = null;
        if (l.milli < target * 1000) {
            for (int i = 0; i < TileRecipeMachine.IN && offer == null; i++) {
                if (m.slots[i] == null || !m.passes(m.slots[i])) continue;
                Offer f = solid(g, m.slots[i]);
                if (f == null || f.milli > LIMIT - l.milli) continue;
                if (f.result != null && (output = room(m, f.result)) < 0) {
                    m.status = TileRecipeMachine.FULL;
                    continue;
                }
                offer = f;
                slot = i;
            }
            if (offer == null) for (int i = 0; i < m.fluidIn.length; i++) {
                Offer f = liquid(g, m.fluidIn[i]);
                if (f == null || m.fluidIn[i].amount > m.fluidCap()) continue;
                offer = f;
                tank = i;
                break;
            }
        }
        int units = slot >= 0 ? 1 : tank >= 0 ? m.fluidIn[tank].amount : 0;
        long unit = offer == null ? 0 : offer.milli;
        long base = l.reserve(target, units, unit, false, 0);
        if (base < v) return;
        ForgeDirection face = ForgeDirection.getOrientation(m.facing);
        int x = m.xCoord + face.offsetX, y = m.yCoord, z = m.zCoord + face.offsetZ;
        if (!w.blockExists(x, y, z) || !TeamScope.mayMine(m.owner, w, m.xCoord, m.zCoord)
            || !TeamScope.mayMine(m.owner, w, x, z)) return;
        TileEntity te = com.valier.tweaks.grid.PowerTag.front(m, w, x, y, z);
        if (te == null || te == m || te.isInvalid() || te.getWorldObj() != w || TileSoloMachine.of(te) == m) return;
        int request = m.overclock >= 1 && m.overclock <= 3 ? m.overclock : 0;
        int level = PowerRules.boost(request, m.charge, m.drain(request));
        long packets = amps(te, (base / v) * (1L + level));
        long sent = packets < 1 ? 0 : GridEnergy.pushRated(te, face, packets * v, v, packets);
        if (sent <= 0) {
            m.status = TileRecipeMachine.FULL;
            return;
        }

        // Match the fixed-grade generators. The extra delivered share costs
        // charge. Re-reserve exactly the paid base for a partial acceptance.
        long debit = (sent + level) / (1L + level);
        l.reserve(debit, units, unit, false, 0);
        if (l.take > 0) {
            if (slot >= 0) {
                if (--m.slots[slot].stackSize == 0) m.slots[slot] = null;
                if (output >= 0) {
                    if (m.slots[output] == null) m.slots[output] = offer.result.copy();
                    else m.slots[output].stackSize += offer.result.stackSize;
                }
            } else {
                m.fluidIn[tank].amount -= l.take;
                if (m.fluidIn[tank].amount == 0) m.fluidIn[tank] = null;
            }
        }
        l.commit();
        if (level > 0) m.charge = Math.max(0, m.charge - m.drain(level));
        l.sent = sent;
        m.level = level;
        m.onMagic = level > 0;
        m.status = TileRecipeMachine.RUNNING;
        m.saveSoon();
    }
}
