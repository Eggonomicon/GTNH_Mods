package com.valier.tweaks.machine;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.grid.GridEnergy;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IBasicEnergyContainer;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.api.metatileentity.implementations.MTECable;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.TurbineStatCalculator;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.tileentities.machines.multi.turbines.MTELargeTurbineBase;
import gregtech.common.tileentities.machines.multi.turbines.MTELargeTurbineHPSteam;
import gregtech.common.tileentities.machines.multi.turbines.MTELargeTurbinePlasma;
import gregtech.common.tileentities.machines.multi.turbines.MTELargeTurbineSCSteam;

/** Meter a single rotor at its native optimum. Only accepted packets commit fluid,
 * the matching condensate, component wear and the paid overclock. */
final class TurbineWork extends GrandWork {
    private final GrandKind kind;
    private final boolean plasma;

    TurbineWork(GrandKind k) {
        kind = k;
        plasma = k == GrandKind.PLASMA_TURBINE;
    }

    static int tier(GrandKind k) {
        if (k == GrandKind.PLASMA_TURBINE) return 8;
        return k == GrandKind.HP_TURBINE || k == GrandKind.SC_TURBINE ? 5 : 0;
    }

    private static int id(GrandKind k) {
        return k == GrandKind.HP_TURBINE ? MetaTileEntityIDs.HPSteamTurbine.ID
            : k == GrandKind.SC_TURBINE ? MetaTileEntityIDs.SCSteamTurbine.ID : MetaTileEntityIDs.PlasmaTurbine.ID;
    }

    private static MTELargeTurbineBase machine(GrandKind k) {
        if (tier(k) == 0 || !MachineProfile.gregTech()) return null;
        try {
            int n = id(k);
            if (n < 0 || n >= GregTechAPI.METATILEENTITIES.length) return null;
            IMetaTileEntity g = GregTechAPI.METATILEENTITIES[n];
            Class<?> expected = k == GrandKind.HP_TURBINE ? MTELargeTurbineHPSteam.class
                : k == GrandKind.SC_TURBINE ? MTELargeTurbineSCSteam.class : MTELargeTurbinePlasma.class;
            return g != null && g.getClass() == expected ? (MTELargeTurbineBase) g : null;
        } catch (LinkageError | RuntimeException missing) {
            return null;
        }
    }

    static ItemStack donor(GrandKind k) {
        MTELargeTurbineBase g = machine(k);
        if (g == null) return null;
        try {
            ItemStack s = g.getStackForm(1L);
            return s != null && s.stackSize == 1 && s.getItemDamage() == id(k)
                && ItemMachines.getMetaTileEntity(s) == g ? s : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    private final java.util.Map<Fluid, Fuel> quotes = new java.util.IdentityHashMap<>();

    /** Remembered for each fluid: it is asked every tick. */
    private Fuel fuel(FluidStack f) {
        if (f == null || f.tag != null || f.amount <= 0 || f.getFluid() == null) return null;
        Fuel q = quotes.get(f.getFluid());
        if (q == null && (q = quote(f)) != null) quotes.put(f.getFluid(), q);
        return q;
    }

    private static final class Fuel {
        final FluidStack out;
        final int value;

        Fuel(FluidStack f, int euPerMb) {
            out = f;
            value = euPerMb;
        }
    }

    private Fuel quote(FluidStack f) {
        if (f == null || f.tag != null || f.getFluid() == null || f.amount <= 0
            || FluidRegistry.getFluid(f.getFluid().getName()) != f.getFluid()) return null;
        FluidStack out;
        int raw = 1;
        if (plasma) {
            GTRecipe recipe = RecipeMaps.plasmaFuels.getBackend().findFuel(f);
            if (recipe == null || !recipe.mEnabled || recipe.mHidden || recipe.mFakeRecipe
                || recipe.mSpecialItems != null || recipe.mSpecialValue <= 0 || recipe.mFluidOutputs.length != 0
                || recipe.mOutputs.length > 1) return null;
            if (recipe.mOutputs.length > 0 && (recipe.mOutputs[0] == null || recipe.mOutputs[0].stackSize != 1
                || !ItemList.Cell_Empty.isStackEqual(recipe.mOutputs[0], false, false))) return null;
            if (recipe.mInputs.length == 1) {
                if (recipe.mInputs[0] == null || recipe.mInputs[0].stackSize != 1 || recipe.mFluidInputs.length != 0)
                    return null;
            } else if (recipe.mInputs.length != 0 || recipe.mFluidInputs.length != 1
                || recipe.mFluidInputs[0] == null || recipe.mFluidInputs[0].tag != null
                || recipe.mFluidInputs[0].getFluid() != f.getFluid() || recipe.mOutputs.length != 0) return null;
            raw = recipe.mSpecialValue;
            String name = f.getFluid().getName();
            if (!name.startsWith("plasma.") || name.length() <= 7) return null;
            String base = name.substring(7);
            out = FluidRegistry.getFluidStack(base, 1);
            if (out == null) out = FluidRegistry.getFluidStack("molten." + base, 1);
        } else if (kind == GrandKind.HP_TURBINE) {
            if (!GTModHandler.isSuperHeatedSteam(f)) return null;
            out = Materials.Steam.getGas(1);
        } else {
            if (f.getFluid() != FluidRegistry.getFluid("supercriticalsteam")) return null;
            out = FluidRegistry.getFluidStack("ic2superheatedsteam", 1);
        }
        return out == null || out.getFluid() == null || out.tag != null || out.getFluid() == f.getFluid()
            ? null : new Fuel(out, raw);
    }

    @Override
    boolean takes(Fluid f) {
        return f != null && machine(kind) != null && quote(new FluidStack(f, 1)) != null;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        MTELargeTurbineBase g = machine(kind);
        return g != null && PowerWork.rotor(s) && g.isCorrectMachinePart(s);
    }

    @Override
    String[] pages() {
        return plasma && machine(kind) != null ? new String[] { RecipeMaps.plasmaFuels.unlocalizedName } : new String[0];
    }

    @Override
    String note(TileSoloMachine m) {
        if (m.status == TileSoloMachine.ROTOR) return "Needs a GT turbine rotor";
        if (m.status == TileRecipeMachine.UNFINISHED) return "Something blocks its front";
        if (m.status == TileRecipeMachine.FULL) return "EU or fluid has nowhere to go";
        if (plasma) return "Plasma in, cooled fluid out";
        return kind == GrandKind.HP_TURBINE ? "Superheated in, steam out" : "Supercritical in, superheated out";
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

    // Block-space in the external 3 by 3 rotor plane, except the VT bottom-centre outlet.
    private static boolean clear(TileGrandMachine m, World w, ForgeDirection d) {
        int x = m.xCoord, y = m.yCoord, z = m.zCoord;
        int ax = x + d.offsetX - d.offsetZ, az = z + d.offsetZ + d.offsetX;
        int bx = x - 5 * d.offsetX + d.offsetZ, bz = z - 5 * d.offsetZ - d.offsetX;
        if (y < 0 || y > 253 || !w.checkChunksExist(Math.min(ax, bx), y, Math.min(az, bz),
            Math.max(ax, bx), y + 2, Math.max(az, bz))) return false;
        for (int a = -1; a <= 1; a++) for (int h = 0; h <= 2; h++) {
            if (a == 0 && h == 0) continue;
            if (w.getBlock(x + d.offsetX - d.offsetZ * a, y + h, z + d.offsetZ + d.offsetX * a) != Blocks.air)
                return false;
        }
        return true;
    }

    private long optimal(TurbineStatCalculator t, boolean loose, int value) {
        double flow = plasma ? (loose ? t.getOptimalLoosePlasmaFlow() : t.getOptimalPlasmaFlow())
            : (loose ? t.getOptimalLooseSteamFlow() : t.getOptimalSteamFlow());
        if (!(flow >= 1) || !Double.isFinite(flow)) return 0;
        if (!plasma) return (long) flow;
        // GT rounds plasma consumption up to a whole mB for each 20 tick window.
        // The saved fractional EU reserve meters that energy out as it is accepted.
        return (long) (Math.ceil(flow * 20 / value) * value / 20);
    }

    private static int stock(TileGrandMachine m, Fluid fuel) {
        int n = 0;
        for (FluidStack f : m.fluidIn) {
            if (f != null && f.amount > 0 && f.tag == null && f.getFluid() == fuel)
                n += Math.min(m.fluidCap() - n, f.amount);
        }
        return n;
    }

    private static void debit(TileGrandMachine m, Fluid fuel, int n) {
        for (int i = 0; i < m.fluidIn.length && n > 0; i++) {
            FluidStack f = m.fluidIn[i];
            if (f == null || f.getFluid() != fuel || f.tag != null || f.amount <= 0) continue;
            int use = Math.min(n, f.amount);
            n -= use;
            f.amount -= use;
            if (f.amount == 0) m.fluidIn[i] = null;
        }
    }

    @Override
    void tick(TileSoloMachine machine) {
        if (!(machine instanceof TileGrandMachine)) return;
        TileGrandMachine m = (TileGrandMachine) machine;
        World w = m.getWorldObj();
        if (w == null || w.isRemote || m.isInvalid() || m.kind() != kind) return;
        long now = w.getTotalWorldTime();
        if (m.ampTick == now) return;
        m.ampTick = now;
        PowerLedger l = m.ledger();
        l.sent = 0;
        m.level = 0;
        m.used = 0;
        m.onMagic = false;
        if (!m.changed && (m.status == TileRecipeMachine.IDLE || m.status == TileRecipeMachine.FULL
            || m.status == TileSoloMachine.ROTOR || m.status == TileRecipeMachine.UNFINISHED) && m.clock % 20 != 0)
            return;
        m.changed = false;
        m.status = TileRecipeMachine.IDLE;
        if (m.tier() < tier(kind)) {
            m.status = TileSoloMachine.BETTER_CORE;
            return;
        }
        if (m.length != 6 || m.facing < 2 || m.facing > 5 || m.mode < 0 || m.mode > 1 || !m.allowed()
            || !MachineProfile.canRun(m) || m.job != null || m.volts() <= 0) {
            m.status = TileRecipeMachine.STOPPED;
            return;
        }
        MTELargeTurbineBase g = machine(kind);
        if (g == null || g.damageFactorLow <= 0 || !Float.isFinite(g.damageFactorHigh)) return;
        int slot = -1;
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack s = m.slots[i];
            if (PowerWork.rotor(s) && g.isCorrectMachinePart(s)) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            m.status = TileSoloMachine.ROTOR;
            return;
        }
        Fuel f = null;
        Fluid selected = null;
        for (FluidStack fs : m.fluidIn) {
            f = fuel(fs);
            if (f != null) {
                selected = fs.getFluid();
                break;
            }
        }
        if (f == null && l.milli < 1000) return;
        ForgeDirection front = ForgeDirection.getOrientation(m.facing);
        // eight blocks to look at: once a second is enough
        if (m.live != Boolean.TRUE || m.clock % 20 == 0) m.live = clear(m, w, front) ? Boolean.TRUE : null;
        if (m.live == null) {
            m.status = TileRecipeMachine.UNFINISHED;
            return;
        }
        int x = m.xCoord + front.offsetX, y = m.yCoord, z = m.zCoord + front.offsetZ;
        if (!w.blockExists(x, y, z)) return;
        TileEntity te = com.valier.tweaks.grid.PowerTag.front(m, w, x, y, z);
        if (te == null || te == m || te.isInvalid() || te.getWorldObj() != w
            || te.xCoord != x || te.yCoord != y || te.zCoord != z || TileSoloMachine.of(te) == m) return;
        ItemStack blade = m.slots[slot];
        MetaGeneratedTool tool = (MetaGeneratedTool) blade.getItem();
        TurbineStatCalculator t = new TurbineStatCalculator(tool, blade);
        boolean loose = m.mode == 1;
        float eff = plasma ? (loose ? t.getLoosePlasmaEfficiency() : t.getPlasmaEfficiency())
            : (loose ? t.getLooseSteamEfficiency() : t.getSteamEfficiency());
        int value = f == null ? 1 : f.value;
        long optimum = optimal(t, loose, value);
        long yield = (long) (value * (double) eff * PowerWork.GAIN * 1000);
        long limit = (long) (optimum * (double) eff * PowerWork.RUSH * PowerWork.GAIN); // like the Tempest
        if (limit <= 0 || limit > Integer.MAX_VALUE || yield <= 0 || yield > Integer.MAX_VALUE * 1000L) {
            m.status = TileSoloMachine.ROTOR;
            return;
        }
        l.rotorLimit = Math.min(16L * m.volts(), limit);
        // Match the GT acceleration step. No energy is produced by coast-down or after idle.
        long spin = m.own.getLong("TurbineLast") == now - 1 ? m.own.getLong("TurbineRun") : 0;
        spin = Math.max(0, Math.min(l.rotorLimit, spin));
        long goal = Math.min(l.rotorLimit, spin + Math.max(10L, (l.rotorLimit - spin) / 100L));
        int available = 0;
        if (f != null && l.milli < goal * 1000) {
            int room = m.add(m.fluidOut, f.out, m.fluidCap(), false);
            if (room <= 0 && l.milli < 1000) {
                m.status = TileRecipeMachine.FULL;
                return;
            }
            available = Math.min(room, stock(m, selected));
        }
        long ordinary = l.reserve(goal, available, yield, false, 0);
        if (ordinary <= 0) return;
        long amps = 1 + (ordinary - 1) / m.volts();
        long v = ordinary / amps;
        int level = m.overclock >= 1 && m.overclock <= 3 && Double.isFinite(m.charge)
            ? PowerRules.boost(m.overclock, m.charge, m.drain(m.overclock)) : 0;
        long packets = ampLimit(te, amps * (1 + level));
        if (packets < 1) return;
        // Fixed-point mean of native damage per 1002 productive ticks (quarters for loose fit).
        int factor = kind == GrandKind.SC_TURBINE ? (loose ? 2 : 8)
            : kind == GrandKind.HP_TURBINE && loose ? 3 : 4;
        double load = ordinary / PowerWork.RUSH;
        long unit = (long) Math.min(load / g.damageFactorLow, Math.pow(load, g.damageFactorHigh));
        long wear = m.own.getInteger("TurbineWear");
        if (wear < 0 || wear >= 4008) return;
        wear += unit * factor;
        ItemStack worn = null;
        if (wear >= 4008) {
            worn = blade.copy();
            if (!tool.doDamage(worn, wear / 4008)) {
                m.status = TileSoloMachine.ROTOR;
                return;
            }
        }
        long sent = GridEnergy.pushRated(te, front, v * packets, v, packets);
        if (sent <= 0) {
            m.status = TileRecipeMachine.FULL;
            return;
        }
        long base = (sent + level) / (1 + level);
        l.reserve(base, available, yield, false, 0);
        if (l.take > 0) {
            debit(m, selected, l.take);
            m.add(m.fluidOut, f.out, l.take, true);
        }
        l.commit();
        l.sent = sent;
        if (worn != null) m.slots[slot] = worn.stackSize == 0 ? null : worn;
        m.own.setInteger("TurbineWear", (int) (wear % 4008));
        m.own.setLong("TurbineRun", goal);
        m.own.setLong("TurbineLast", now);
        if (level > 0) m.charge -= m.drain(level);
        m.level = level;
        m.status = TileRecipeMachine.RUNNING;
        m.saveSoon();
    }
}
