package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.grid.GridEnergy;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IBasicEnergyContainer;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicGenerator;
import gregtech.api.metatileentity.implementations.MTECable;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.tileentities.generators.MTENaquadahReactor;
import gtPlusPlus.xmod.gregtech.common.tileentities.generators.MTERTGenerator;

/** 2.24.0: generators that burn items: radioactive pellets, and naquadah reactor fuels. */
final class IsotopeWork extends SoloWork {
    /** GregTech's give 1. */
    static final int AMPS = 4;

    private final SoloKind kind;

    IsotopeWork(SoloKind k) {
        kind = k;
    }

    static int tier(SoloKind k) {
        if (k == SoloKind.NAQUADAH_REACTOR_I) return 4;
        if (k == SoloKind.NAQUADAH_REACTOR_II) return 5;
        if (k == SoloKind.NAQUADAH_REACTOR_III) return 6;
        if (k == SoloKind.NAQUADAH_REACTOR_V) return 8;
        return k == SoloKind.RTG ? 3 : k == SoloKind.NAQUADAH_REACTOR ? 7 : 0;
    }

    private static int id(SoloKind k) {
        if (k == SoloKind.NAQUADAH_REACTOR_I) return MetaTileEntityIDs.NAQUADAH_REACTOR_EV.ID;
        if (k == SoloKind.NAQUADAH_REACTOR_II) return MetaTileEntityIDs.NAQUADAH_REACTOR_IV.ID;
        if (k == SoloKind.NAQUADAH_REACTOR_III) return MetaTileEntityIDs.NAQUADAH_REACTOR_LuV.ID;
        if (k == SoloKind.NAQUADAH_REACTOR_V) return MetaTileEntityIDs.NAQUADAH_REACTOR_UV.ID;
        return k == SoloKind.RTG ? MetaTileEntityIDs.RTG.ID : MetaTileEntityIDs.NAQUADAH_REACTOR_ZPM.ID;
    }

    static RecipeMap<?> gradeMap(SoloKind k) {
        if (k == SoloKind.RTG) return RecipeMaps.rtgFuels;
        if (k == SoloKind.NAQUADAH_REACTOR_I) return RecipeMaps.smallNaquadahReactorFuels;
        if (k == SoloKind.NAQUADAH_REACTOR_II) return RecipeMaps.largeNaquadahReactorFuels;
        if (k == SoloKind.NAQUADAH_REACTOR_III) return RecipeMaps.hugeNaquadahReactorFuels;
        if (k == SoloKind.NAQUADAH_REACTOR) return RecipeMaps.extremeNaquadahReactorFuels;
        return k == SoloKind.NAQUADAH_REACTOR_V ? RecipeMaps.ultraHugeNaquadahReactorFuels : null;
    }

    static int gradeEfficiency(SoloKind k) {
        int t = tier(k);
        return t == 4 ? 80 : t >= 5 ? 100 + 50 * (t - 5) : t == 3 ? 100 : 0;
    }

    private static MTEBasicGenerator machine(SoloKind k) {
        if (tier(k) == 0 || !MachineProfile.gregTech()) return null;
        try {
            int n = id(k);
            if (n < 0 || n >= GregTechAPI.METATILEENTITIES.length) return null;
            IMetaTileEntity tile = GregTechAPI.METATILEENTITIES[n];
            if (!(tile instanceof MTEBasicGenerator)) return null;
            MTEBasicGenerator g = (MTEBasicGenerator) tile;
            if (g.mTier != tier(k) || g.getRecipeMap() == null || g.getPollution() != 0) return null;
            if (k == SoloKind.RTG) return g.getClass() == MTERTGenerator.class && g.getEfficiency() == 100
                && g.getRecipeMap() == RecipeMaps.rtgFuels ? g : null;
            return g.getClass() == MTENaquadahReactor.class && g.getEfficiency() == gradeEfficiency(k)
                && g.getRecipeMap() == gradeMap(k) ? g : null;
        } catch (RuntimeException | LinkageError unavailable) {
            return null;
        }
    }

    static ItemStack donor(SoloKind k) {
        MTEBasicGenerator g = machine(k);
        if (g == null) return null;
        try {
            ItemStack s = g.getStackForm(1L);
            return s != null && s.stackSize == 1 && s.getItemDamage() == id(k)
                && ItemMachines.getMetaTileEntity(s) == g ? s : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    // Dry generators have no water remainder. Condensing stores only a stable voltage code for the paid pellet.
    private static final int[] VOLTS = { 0, 7, 15, 30, 60, 480 };

    private static int code(int v) {
        for (int i = 1; i < VOLTS.length; i++) if (VOLTS[i] == v) return i;
        return 0;
    }

    private static final class Fuel {
        final long energy;
        final int v;
        final ItemStack result;

        /** A tenth more of it than GregTech's get. */
        Fuel(long eu, int voltage, ItemStack out) {
            energy = eu / 10 * 11;
            v = voltage;
            result = out;
        }
    }

    // Only a new fuel needs a recipe query. Require exact, ordinary stacks and one deterministic debit.
    private static Fuel quote(MTEBasicGenerator g, ItemStack s) {
        if (g == null || s == null || s.getItem() == null || s.stackSize <= 0 || s.hasTagCompound()
            || s.stackSize > Math.min(64, s.getMaxStackSize())) return null;
        try {
            GTRecipe r = g.getRecipeMap().findRecipeQuery().items(s).find();
            if (r == null || !r.mEnabled || r.mHidden || r.mFakeRecipe || r.mSpecialItems != null
                || r.mSpecialValue <= 0 || r.mDuration != 0 || r.mInputs.length != 1
                || r.mInputs[0] == null || r.mInputs[0].stackSize != 1 || !TileMachine.same(s, r.mInputs[0])
                || r.mFluidInputs.length != 0 || r.mFluidOutputs.length != 0) return null;
            if (GTUtility.getFluidForFilledItem(s, true) != null) return null;
            if (g instanceof MTERTGenerator) {
                if (code(r.mEUt) == 0 || r.mOutputs.length != 0 || r.mSpecialValue > 365) return null;
                // Direct getFuelValue mutates the shared registry machine's tier and current pellet.
                int ticks = MTERTGenerator.convertDaysToTicks(r.mSpecialValue);
                long total = Math.min(Integer.MAX_VALUE, MTERTGenerator.getTotalEUGenerated(ticks, r.mEUt));
                return total < r.mEUt ? null : new Fuel(total, r.mEUt, null);
            }
            if (!g.solidFuelOverride(s) || r.mEUt != 0 || r.mOutputs.length > 1) return null;
            ItemStack result = null;
            if (r.mOutputs.length == 1) {
                result = r.mOutputs[0];
                if (result == null || result.getItem() == null || result.stackSize != 1 || result.hasTagCompound()
                    || result.getMaxStackSize() < 1 || r.getOutputChance(0) != 10000 || TileMachine.same(s, result))
                    return null;
            }
            long eu = g.getFuelValue(s, true);
            // The UV Naquadria rod exceeds signed int range even before the VT bonus.
            int voltage = 8 << (2 * g.mTier);
            long ceiling = g.mTier == 8 ? 2_500_000_000L : Integer.MAX_VALUE;
            if (eu != 10L * r.mSpecialValue * g.getEfficiency() || eu < voltage || eu > ceiling) return null;
            return new Fuel(eu, voltage, result);
        } catch (RuntimeException | LinkageError unavailable) {
            return null;
        }
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return quote(machine(kind), s) != null;
    }

    @Override
    String[] pages() {
        MTEBasicGenerator g = machine(kind);
        return g == null ? new String[0] : new String[] { g.getRecipeMap().unlocalizedName };
    }

    @Override
    String note(TileSoloMachine m) {
        if (kind != SoloKind.RTG) return String.format("Fuel in, %,d V out the front", 8L << 2 * tier(kind));
        int c = m.ledger == null ? 0 : m.ledger.steam;
        return c > 0 && c < VOLTS.length && m.ledger.milli >= VOLTS[c] * 1000L
            ? VOLTS[c] + " V out the front" : "Pellet in, EU out the front";
    }

    @Override
    boolean ticks() {
        return true;
    }

    private static long ampLimit(TileEntity te, long offer) {
        if (te instanceof IGregTechTileEntity) {
            Object meta = ((IGregTechTileEntity) te).getMetaTileEntity();
            if (meta instanceof MTECable) return Math.min(offer, ((MTECable) meta).mAmperage);
        }
        if (te instanceof IBasicEnergyContainer)
            return Math.min(offer, ((IBasicEnergyContainer) te).getInputAmperage());
        return offer;
    }

    private static int room(TileSoloMachine m, ItemStack result) {
        int empty = -1;
        int max = Math.min(64, result.getMaxStackSize());
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) {
            ItemStack s = m.slots[i];
            if (s == null) {
                if (empty < 0) empty = i;
            } else if (s.stackSize > 0 && s.stackSize < max && TileMachine.same(s, result)) return i;
        }
        return empty;
    }

    /**
     * Straight from the fuel to the block in front: 4 A, as many again for each step of magic. An item is only used up
     * when the first of its EU has been taken, and what is left of it stays in the ledger, with its voltage.
     */
    @Override
    void tick(TileSoloMachine m) {
        World w = m.getWorldObj();
        m.level = 0;
        m.used = 0;
        m.onMagic = false;
        PowerLedger l = m.ledger();
        l.sent = 0;
        boolean waiting = m.status == TileRecipeMachine.IDLE || m.status == TileRecipeMachine.FULL;
        if (!m.changed && waiting && m.clock % 20 != 0) return;
        m.changed = false;
        m.status = TileRecipeMachine.IDLE;
        if (l.steam < 0 || l.steam >= VOLTS.length) l.steam = 0;
        long v = kind == SoloKind.RTG ? VOLTS[l.steam] : 8L << (2 * tier(kind)), bank = l.milli;
        Fuel fuel = null;
        int input = -1, output = -1;
        if (v == 0 || bank < v * AMPS * 1000) {
            MTEBasicGenerator g = machine(kind);
            if (g == null) return;
            for (int i = 0; i < TileRecipeMachine.IN && fuel == null; i++) {
                Fuel next = quote(g, m.slots[i]);
                if (next == null || v != 0 && bank >= v * 1000 && next.v != v) continue; // another voltage waits for the last of this
                if (next.result != null && (output = room(m, next.result)) < 0) {
                    m.status = TileRecipeMachine.FULL;
                    break;
                }
                fuel = next;
                input = i;
                v = next.v;
                bank += next.energy * 1000;
            }
            if (v == 0 || bank < v * 1000) return;
        }
        ForgeDirection front = ForgeDirection.getOrientation(m.facing);
        int x = m.xCoord + front.offsetX, y = m.yCoord, z = m.zCoord + front.offsetZ;
        if (!w.blockExists(x, y, z)) return;
        TileEntity te = com.valier.tweaks.grid.PowerTag.front(m, w, x, y, z);
        if (te == null || te == m || te.isInvalid() || TileSoloMachine.of(te) == m) return;
        int level = PowerRules.boost(m.overclock, m.charge, m.drain(m.overclock));
        long packets = ampLimit(te, Math.min(AMPS, bank / (v * 1000)) * (1L + level));
        long sent = packets < 1 ? 0 : GridEnergy.pushRated(te, front, packets * v, v, packets);
        if (sent <= 0) {
            m.status = TileRecipeMachine.FULL;
            return;
        }
        // what was left of the last one was enough: the new one stays whole
        if (fuel != null && (sent + level) / (1 + level) * 1000 <= l.milli) {
            fuel = null;
            bank = l.milli;
        }
        if (fuel != null) {
            if (--m.slots[input].stackSize == 0) m.slots[input] = null;
            if (output >= 0) {
                if (m.slots[output] == null) m.slots[output] = fuel.result.copy();
                else m.slots[output].stackSize++;
            }
        }
        long base = sent;
        if (level > 0) { // the magic pays for the rest: the fuel lasts as long as at x1
            base = (sent + level) / (1 + level);
            m.charge = Math.max(0, m.charge - m.drain(level));
            m.level = level;
        }
        l.milli = bank - 1000 * base;
        l.steam = kind == SoloKind.RTG ? code((int) v) : 0;
        l.sent = sent;
        m.status = TileRecipeMachine.RUNNING;
        m.saveSoon();
    }
}
