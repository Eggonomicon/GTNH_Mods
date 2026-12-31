package com.valier.tweaks.machine;

import java.math.BigDecimal;
import java.math.BigInteger;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import goodgenerator.items.GGMaterial;
import goodgenerator.loader.Loaders;
import gregtech.api.enums.Materials;
import gregtech.common.misc.WirelessNetworkManager;

/**
 * 2.25.0, the Eclipse Matrix: both of GregTech's antimatter machines in one. It holds a reserve that grows by itself, by what
 * GregTech's gains on average with the same stabilizers, twice over; and never shrinks. In Power the growth is annihilated as it
 * comes. All sums are made once a second. Without power, protomatter or matter it rests, and what it holds stays.
 */
final class EclipseWork extends GrandWork {

    static final int MIN_TIER = 11, GROW = 0, POWER = 1, EMPTY = 2, MOST = 2_000_000_000;
    /** Of GregTech's: antimatter gained, its EU, its protomatter, matter and stabilizers, and the EU of what is annihilated. */
    static final double MORE = 2, COST = .5, USE = .5, YIELD = 1.25;
    static final String HELD = "Held", GAIN = "Gain", NET = "Net";
    private static final int[] TIERS = { 3, 3, 2, 2 };
    private static final float[] STEP = { .1F, .05F, .05F, .05F };
    private static final double[] BY = { .5, .5, 2 / 7.0, 1 / 3.0 };
    private static Fluid[][] calm;
    private static Fluid[] matter;

    static boolean available() {
        return MachineProfile.gregTech() && cpw.mods.fml.common.Loader.isModLoaded("GoodGenerator") && donor() != null && antimatter() != null && proto() != null;
    }

    static ItemStack donor() {
        return MachineProfile.gregTech() && Loaders.AMForge != null ? Loaders.AMForge.copy() : null;
    }

    static ItemStack second() {
        return Loaders.AMGenerator;
    }

    static Fluid antimatter() {
        FluidStack f = Materials.Antimatter.getFluid(1);
        return f == null ? null : f.getFluid();
    }

    static Fluid proto() {
        FluidStack f = Materials.Protomatter.getFluid(1);
        return f == null ? null : f.getFluid();
    }

    /** What steadies it: against its upkeep, its work, for its growth, for its luck; each by grade. */
    static Fluid[][] calm() {
        if (calm != null) return calm;
        FluidStack[][] f = { { Materials.TengamPurified.getMolten(1), Materials.Time.getMolten(1), Materials.MagMatter.getMolten(1) },
            { Materials.SpaceTime.getMolten(1), Materials.Space.getMolten(1), Materials.Eternity.getMolten(1) }, { GGMaterial.shirabon.getMolten(1), Materials.MHDCSM.getMolten(1) },
            { GGMaterial.naquadahBasedFuelMkVDepleted.getFluidOrGas(1), GGMaterial.naquadahBasedFuelMkVIDepleted.getFluidOrGas(1) } };
        Fluid[][] c = new Fluid[4][];
        for (int i = 0; i < 4; i++) {
            c[i] = new Fluid[TIERS[i]];
            for (int k = 0; k < TIERS[i]; k++) c[i][k] = f[i][k] == null ? null : f[i][k].getFluid();
        }
        return calm = c;
    }

    /** Copper and two superconductors, worst first. */
    static Fluid[] matter() {
        if (matter == null) matter = new Fluid[] { Materials.Copper.getMolten(1).getFluid(), Materials.SuperconductorUIVBase.getMolten(1).getFluid(), Materials.SuperconductorUMVBase.getMolten(1).getFluid() };
        return matter;
    }

    private static final double[] POW = { 1, 1.02, 1.03 };

    /** How much of a stabilizer a second takes. */
    static int dose(int kind, long held) {
        return (int) Math.ceil(USE * Math.ceil(Math.pow(held, BY[kind])));
    }

    /** What GregTech's gains in a second, on average. */
    static double gain(long held, int containment, int activation) {
        return (.2 + STEP[3] * activation) * Math.pow(held, .5 + STEP[2] * containment) + 8; // it rounds up in each of 16 hatches
    }

    /** The EU GregTech's takes in a second: to hold it, and to work. */
    static double cost(long held, int magnetic, int gravity) {
        return 20 * (10_000_000 + Math.pow(held * 1000.0, 1.5 - STEP[0] * magnetic)) + Math.pow(held * 10_000.0, 1.5 - STEP[1] * gravity);
    }

    /** EU of so much a second, in GregTech's generator, which looks every five seconds. */
    static double burnt(double n, int matter) {
        return Math.pow(5 * n, POW[matter]) * 1e12 / 5;
    }

    static long held(TileGrandMachine m) {
        return m.own.getLong(HELD);
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return false;
    }

    @Override
    boolean takes(Fluid f) {
        if (f == null) return false;
        if (f == antimatter() || f == proto()) return true;
        for (Fluid q : matter()) if (q == f) return true;
        for (Fluid[] c : calm()) for (Fluid q : c) if (q == f) return true;
        return false;
    }

    @Override
    String[] pages() {
        return new String[0];
    }

    static String big(double n) {
        double a = Math.abs(n);
        return a < 1e5 ? String.format("%,.0f", n) : a < 1e9 ? String.format("%,.1fM", n / 1e6) : a < 1e12 ? String.format("%,.1fG", n / 1e9) : a < 1e15 ? String.format("%,.1fT", n / 1e12) : String.format("%,.1fP", n / 1e15);
    }

    @Override
    String note(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (m.status == TileSoloMachine.BETTER_CORE) return "UIV core or higher";
        long n = held(m);
        if (m.mode == EMPTY) return n == 0 ? "The reserve is empty" : "Giving out, " + big(n) + " left";
        if (m.status == TileSoloMachine.LACKS) return m.own.getString("Lacks");
        if (m.status == TileRecipeMachine.NO_POWER) return "Needs " + big(m.own.getDouble(NET) / -20) + " EU/t";
        if (m.status == TileRecipeMachine.RUNNING) return big(n) + (m.mode == GROW ? " +" + big(m.own.getDouble(GAIN)) + "/s, " : " held, ") + signed(m.own.getDouble(NET)) + " EU/t";
        return big(n) + " held";
    }

    private static String signed(double net) {
        return (net > 0 ? "+" : "") + big(net / 20);
    }

    /** Broken, or its core gone: what it held is in a barrel. */
    static void broken(TileGrandMachine m) {
        long n = held(m);
        m.own.removeTag(HELD);
        if (n > 0 && antimatter() != null) DrawerWork.drop(m, com.valier.tweaks.storage.BarrelClicks.filled(antimatter(), n));
    }

    private static double network(TileGrandMachine m) {
        return m.owner == null ? 0 : WirelessNetworkManager.getUserEU(m.owner).doubleValue();
    }

    private static boolean book(TileGrandMachine m, double eu) {
        if (m.owner == null) return false;
        WirelessNetworkManager.strongCheckOrAddUser(m.owner);
        BigInteger n = new BigDecimal(eu).toBigInteger();
        return WirelessNetworkManager.addEUToGlobalEnergyMap(m.owner, n);
    }

    private static void lacks(TileGrandMachine m, Fluid f, long n) {
        m.status = TileSoloMachine.LACKS;
        m.own.setString("Lacks", String.format("Lacks %,d mB %s", n, new FluidStack(f, 1).getLocalizedName()));
    }

    @Override
    void tick(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        World w = m.getWorldObj();
        if (w == null || w.isRemote || m.clock % 20 != 0) return;
        m.used = 0;
        m.level = 0;
        m.onMagic = false;
        PowerLedger l = m.ledger();
        l.sent = 0;
        if (m.tier() < MIN_TIER) {
            m.status = TileSoloMachine.BETTER_CORE;
            return;
        }
        long held = held(m), was = held;
        Fluid anti = antimatter();
        if (m.mode == EMPTY) {
            for (int i = 0; i < m.fluidOut.length && held > 0; i++) {
                FluidStack f = m.fluidOut[i];
                if (f != null && f.getFluid() != anti) continue;
                int go = (int) Math.min(held, m.fluidCap() - (f == null ? 0 : f.amount));
                if (go <= 0) continue;
                if (f == null) m.fluidOut[i] = new FluidStack(anti, go);
                else f.amount += go;
                held -= go;
            }
            if (held > 0) m.own.setLong(HELD, held);
            else m.own.removeTag(HELD);
            m.status = held != was ? TileRecipeMachine.RUNNING : held > 0 ? TileRecipeMachine.FULL : TileRecipeMachine.IDLE;
            if (held != was) m.saveSoon();
            return;
        }
        int given = (int) Math.min(has(m, anti), MOST - held); // GregTech's joins the reserve
        if (given > 0) {
            use(m, anti, given);
            held += given;
            m.own.setLong(HELD, held);
            m.saveSoon();
        }
        m.status = TileRecipeMachine.IDLE;
        if (!m.allowed()) {
            m.status = TileRecipeMachine.STOPPED;
            return;
        }
        if (has(m, proto()) == 0 && held == 0) return;
        if (m.mode == GROW && held >= MOST) {
            m.status = TileRecipeMachine.FULL;
            return;
        }
        int[] grade = new int[4], dose = new int[4];
        for (int i = 0; i < 4; i++) {
            dose[i] = dose(i, held);
            for (int k = TIERS[i]; k > 0 && grade[i] == 0; k--) if (dose[i] > 0 && has(m, calm()[i][k - 1]) >= dose[i]) grade[i] = k;
        }
        double base = MORE * gain(held, grade[2], grade[3]);
        int need = (int) Math.ceil(base * USE), kind = 0;
        if (has(m, proto()) < need) {
            lacks(m, proto(), need);
            return;
        }
        if (m.mode == POWER) {
            for (kind = 2; kind >= 0 && has(m, matter()[kind]) < need; kind--);
            if (kind < 0) {
                lacks(m, matter()[0], need);
                return;
            }
        }
        int level = PowerRules.boost(m.overclock, m.charge, m.drain(m.overclock) * 20);
        double made = base * (1 + level) * (level == 3 ? 1.1 : 1), cost = COST * cost(held, grade[0], grade[1]), net = (m.mode == POWER ? YIELD * burnt(made, kind) : 0) - cost;
        m.own.setDouble(GAIN, made);
        m.own.setDouble(NET, net);
        if (net < 0) { // from its cables first, then from the wireless network
            double own = Math.min(m.eu, -net);
            if (network(m) < -net - own || -net > own && !book(m, net + own)) {
                m.status = TileRecipeMachine.NO_POWER;
                return;
            }
            m.eu -= own;
        } else if (!book(m, net)) {
            m.status = TileRecipeMachine.NO_POWER;
            return;
        }
        for (int i = 0; i < 4; i++) if (grade[i] > 0) use(m, calm()[i][grade[i] - 1], dose[i]);
        use(m, proto(), need);
        if (m.mode == POWER) use(m, matter()[kind], need);
        else m.own.setLong(HELD, Math.min(MOST, held + (long) made));
        if (level > 0) m.charge = Math.max(0, m.charge - m.drain(level) * 20);
        m.level = level;
        m.onMagic = level > 0;
        m.status = TileRecipeMachine.RUNNING;
        m.finished++;
        m.changed = true;
        m.saveSoon();
    }
}
