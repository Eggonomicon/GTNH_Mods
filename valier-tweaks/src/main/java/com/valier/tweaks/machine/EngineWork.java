package com.valier.tweaks.machine;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.grid.GridEnergy;

import gregtech.GTMod;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.common.pollution.Pollution;
import gregtech.common.pollution.PollutionConfig;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;

/** One immutable worker per engine type. Per-machine work, fuel and lubricant credit are saved by the host. */
final class EngineWork extends SoloWork {
    private final GrandKind kind;
    private final boolean extreme, semi;
    private final int nominal, depth, height, side, oxygenRate, gain;
    private final Fluid lube, oxygen;
    private final ItemStack extra;
    private final java.util.Map<Fluid, Integer> values = new java.util.IdentityHashMap<>();
    private static final String HEAT = "EngineHeat", BANKS = "EngineBanks", OIL = "EngineOil";

    static boolean handles(MachineKind k) {
        return k == GrandKind.LARGE_ENGINE || k == GrandKind.EXTREME_ENGINE || k == GrandKind.SEMI_BURNER;
    }

    static ItemStack donor(MachineKind k) {
        if (!MachineProfile.gregTech() || !handles(k)) return null;
        if (k == GrandKind.SEMI_BURNER) return GregtechItemList.Controller_LargeSemifluidGenerator.hasBeenSet()
            ? GregtechItemList.Controller_LargeSemifluidGenerator.get(1L) : null;
        ItemList ref = k == GrandKind.EXTREME_ENGINE ? ItemList.ExtremeCombustionEngine : ItemList.LargeCombustionEngine;
        return ref.hasBeenSet() ? ref.get(1L) : null;
    }

    static boolean available(MachineKind k) {
        if (!handles(k) || !MachineProfile.gregTech()) return false;
        try {
            return donor(k) != null
                && Materials.Lubricant.getFluid(1L) != null && booster(k) != null;
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }

    private static FluidStack booster(MachineKind k) {
        return k == GrandKind.EXTREME_ENGINE ? Materials.LiquidOxygen.getFluid(1L) : Materials.Oxygen.getGas(1L);
    }

    private static boolean same(ItemStack item, ItemStack ref) {
        return item != null && item.stackSize == 1 && item.getItem() != null && !item.hasTagCompound()
            && ref != null && item.isItemEqual(ref);
    }

    static boolean slot(GrandKind k, int index, ItemStack item) {
        if (index < 0 || index >= 3 || !available(k)) return false;
        return same(item, donor(k));
    }

    EngineWork(GrandKind k) {
        if (!available(k)) throw new IllegalStateException("Missing engine hardware");
        kind = k;
        extreme = k == GrandKind.EXTREME_ENGINE;
        semi = k == GrandKind.SEMI_BURNER;
        nominal = extreme ? 21_800 : 4_096; // twice GregTech's, for one engine's lubricant, oxygen and smoke
        depth = extreme ? 10 : semi ? 4 : 8;
        height = extreme ? 5 : 3;
        side = extreme ? 2 : 1;
        oxygenRate = semi ? 4 : 2;
        gain = extreme ? 20 : 15;
        lube = Materials.Lubricant.getFluid(1L).getFluid();
        oxygen = booster(k).getFluid();
        if (lube == null || oxygen == null || lube == oxygen) throw new IllegalStateException("Invalid additives");
        extra = donor(k);
    }

    @Override boolean ticks() { return true; }

    @Override
    String[] pages() {
        return new String[] {semi ? RecipeMaps.semiFluidFuels.unlocalizedName : RecipeMaps.dieselFuels.unlocalizedName};
    }

    private int fuel(Fluid f) {
        if (f == null || f == oxygen || f == lube || f == FluidRegistry.WATER
            || f != FluidRegistry.getFluid(f.getName())) return 0;
        Integer known = values.get(f); // asked every tick
        if (known != null) return known;
        GTRecipe r = (semi ? RecipeMaps.semiFluidFuels : RecipeMaps.dieselFuels).getBackend().findFuel(f);
        if (r == null || !r.mEnabled || r.mFakeRecipe || r.mSpecialValue <= 0) return 0;
        values.put(f, r.mSpecialValue);
        return r.mSpecialValue;
    }

    @Override
    boolean takes(Fluid f) {
        return f == oxygen || f == lube || fuel(f) > 0;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return mode == 0 && same(s, extra);
    }

    /** Itself, and each controller of GregTech's engine in its first three slots. */
    private int banks(TileSoloMachine m) {
        int count = 1;
        for (int i = 0; i < 3; i++) if (same(m.slots[i], extra)) count++;
        return count;
    }

    @Override
    String note(TileSoloMachine m) {
        if (m.tier() < (extreme ? 5 : 4)) return extreme ? "Needs an IV core" : "Needs an EV core";
        if (m.status == TileRecipeMachine.FULL) return "Nothing takes the EU in front";
        if (m.status == TileSoloMachine.LACKS) return "Needs lubricant and a free chimney";
        if (m.status == TileRecipeMachine.RUNNING && m instanceof TileGrandMachine)
            return "Engines: " + banks(m) + ", power " + ((TileGrandMachine) m).own.getInteger(HEAT) / 100 + "%";
        return "Fuel, lubricant" + (extreme ? ", liquid oxygen" : ", oxygen");
    }

    private boolean clear(TileGrandMachine m, ForgeDirection dir, World world) {
        int dx = dir.offsetX, dz = dir.offsetZ;
        int x = m.xCoord - dx * (depth - 1), z = m.zCoord - dz * (depth - 1);
        int rx = Math.abs(dz) * side, rz = Math.abs(dx) * side;
        if (!world.checkChunksExist(Math.min(x, m.xCoord) - rx, m.yCoord, Math.min(z, m.zCoord) - rz,
            Math.max(x, m.xCoord) + rx, m.yCoord + height, Math.max(z, m.zCoord) + rz)) return false;
        return world.getBlock(x + dx, m.yCoord + height, z + dz) == Blocks.air;
    }

    private void send(TileGrandMachine m, ForgeDirection dir, World world, int speed, PowerLedger pay) {
        long voltage = m.volts();
        if (m.eu < voltage) return;
        int x = m.xCoord + dir.offsetX, z = m.zCoord + dir.offsetZ;
        if (!world.blockExists(x, m.yCoord, z)) return;
        TileEntity te = world.getTileEntity(x, m.yCoord, z);
        if (te == null || te == m || te.isInvalid() || te.getWorldObj() != world || TileSoloMachine.of(te) == m) return;
        long budget = Math.min((long)m.eu, 16L * speed * voltage);
        long sent = GridEnergy.pushRated(te, dir, budget, voltage, 16L * speed);
        if (sent <= 0) return;
        pay.sent = Math.min(sent, budget);
        m.eu -= pay.sent;
        m.saveSoon();
    }

    private int emission() {
        return Math.max(0, semi ? PollutionConfig.pollutionPerSecondMultiLargeSemiFluidGenerator
            : extreme ? GTMod.proxy.mPollutionExtremeCombustionEnginePerSecond : GTMod.proxy.mPollutionLargeCombustionEnginePerSecond);
    }

    private static void consume(FluidStack[] tanks, int i, int amount) {
        if (amount == 0) return;
        if ((tanks[i].amount -= amount) == 0) tanks[i] = null;
    }

    /** One output reserve and one fuel debit for all installed banks. No fractional fuel rounds down for free. */
    private boolean fire(TileGrandMachine m, PowerLedger pay, int lanes, int level) {
        int boostTank = -1, oilTank = -1;
        FluidStack[] in = m.fluidIn;
        for (int i = 0; i < in.length; i++) {
            FluidStack f = in[i];
            if (f == null) continue;
            if (f.amount <= 0 || f.amount > m.fluidCap() || f.tag != null || f.getFluid() == null) return false;
            for (int j = 0; j < i; j++) if (in[j] == f) return false;
            if (f.getFluid() == oxygen) boostTank = i;
            if (f.getFluid() == lube) oilTank = i;
        }
        // A paid overclock accelerates work only. Real fuel, oxygen, oil and emissions follow the physical banks.
        int speed = 1 + level, cycles = lanes;
        boolean boosted = boostTank >= 0 && in[boostTank].amount >= cycles * oxygenRate;
        int demand = cycles * (boosted ? 2 : 1);
        NBTTagCompound state = m.own;
        int oil = state.getInteger(OIL);
        if (oil < 0 || oil >= 72 || pay.milli < 0 || pay.milli >= Integer.MAX_VALUE * 1000L) return false;
        int drawOil = oil >= demand ? 0 : 1;
        if (drawOil > 0 && oilTank < 0) {
            m.status = TileSoloMachine.LACKS;
            return false;
        }

        // Each mB gives a tenth more than GregTech's. Oxygen doubles the fuel and triples the EU at full heat.
        long need = (long) (1000L * demand * nominal / PowerWork.GAIN);
        int tank = -1, debit = 0;
        long balance = pay.milli - need;
        if (balance < 0) {
            for (int i = 0; i < in.length; ++i) {
                if (in[i] == null || i == oilTank || i == boostTank) continue;
                int value = fuel(in[i].getFluid());
                if (value == 0) continue;
                long unit = value * 1000L;
                long n = 1 + (-balance - 1) / unit;
                if (n > in[i].amount) continue;
                tank = i;
                debit = (int)n;
                balance += n * unit;
                break;
            }
            if (tank < 0) return false;
        }
        int limit = boosted ? (semi ? 15_000 : 30_000) : 10_000;
        int heat = Math.max(0, Math.min(limit, state.getInteger(HEAT)));
        int previous = state.getInteger(BANKS);
        if (previous < lanes) heat = Math.max(0, Math.min(4, previous)) * heat / lanes;
        long made = 0;
        for (int j = 0; j < speed; j++) {
            if (heat >= 2_000) made += (long)nominal * lanes * (semi && boosted ? 2 : 1) * heat / 10_000;
            heat = Math.min(limit, heat + gain);
        }
        if (made > m.euCap() - m.eu) {
            m.status = TileRecipeMachine.FULL;
            return false;
        }
        int smoke = emission();
        double fee = level == 0 ? 0 : m.drain(level);
        if (!Double.isFinite(fee) || fee < 0 || level > 0 && (fee == 0 || m.charge < fee)) return false;
        consume(in, tank, debit);
        consume(in, oilTank, drawOil);
        consume(in, boostTank, boosted ? cycles * oxygenRate : 0);
        pay.milli = balance;
        state.setInteger(OIL, oil + 72 * drawOil - demand);
        if (previous != lanes) state.setInteger(BANKS, lanes);
        if (state.getInteger(HEAT) != heat) state.setInteger(HEAT, heat);
        m.charge -= fee;
        m.eu += made;
        m.level = level;
        m.onMagic = level > 0;
        m.status = TileRecipeMachine.RUNNING;
        // Pay in advance, at most one real GT pollution call per 20 bank-ticks, including warm-up.
        pay.exhaust -= cycles;
        if (pay.exhaust < 0) {
            pay.exhaust += 20;
            if (smoke > 0) Pollution.addPollution(m, smoke);
        }
        m.saveSoon();
        return true;
    }

    @Override
    void tick(TileSoloMachine tile) {
        if (!(tile instanceof TileGrandMachine) || tile.kind() != kind) return;
        TileGrandMachine m = (TileGrandMachine)tile;
        World w = m.getWorldObj();
        if (w == null || w.isRemote || m.isInvalid() || m.unloaded) return;
        int last = m.status;
        if (m.ledger != null) m.ledger.sent = 0;
        m.used = 0;
        m.level = 0;
        m.onMagic = false;
        if (m.length != depth || m.checkIn > 0 || !m.allowed() || m.facing < 2 || m.facing > 5
            || m.mode != 0 || m.job != null || !MachineProfile.gregTech() || !Double.isFinite(m.eu) || m.eu < 0
            || m.eu > m.euCap() || !Double.isFinite(m.charge) || m.charge < 0) {
            m.status = TileRecipeMachine.STOPPED;
            return;
        }
        if (m.tier() < (extreme ? 5 : 4)) {
            m.status = TileSoloMachine.BETTER_CORE;
            return;
        }
        if (!m.changed && last != TileRecipeMachine.RUNNING && last != TileRecipeMachine.STOPPED && m.clock % 20 != 0) return;
        m.changed = false;
        int lanes = banks(m);
        ForgeDirection dir = ForgeDirection.getOrientation(m.facing);
        if (!clear(m, dir, w)) {
            m.status = TileSoloMachine.LACKS;
            return;
        }
        PowerLedger pay = m.ledger();
        m.status = TileRecipeMachine.IDLE;
        int request = m.overclock;
        int level = request >= 1 && request <= 3 && m.charge >= m.drain(request) ? request : 0;
        boolean ran = fire(m, pay, lanes, level);
        if (!ran && level != 0 && m.status == TileRecipeMachine.FULL) {
            m.status = TileRecipeMachine.IDLE;
            ran = fire(m, pay, lanes, 0);
        }
        if (!ran && m.status == TileRecipeMachine.IDLE && m.own.getInteger(HEAT) != 0) {
            m.own.setInteger(HEAT, 0);
            m.saveSoon();
        }
        send(m, dir, w, m.level + 1, pay);
        if (!ran && pay.sent > 0) m.changed = true;
    }
}
