package com.valier.tweaks.machine;

/** No optional API types. Safe to use in menus and at the block boundary before GT loads. */
public final class PowerRules {
    private PowerRules() {}

    public static boolean solar(MachineKind k) {
        return k == SoloKind.SOLAR_BOILER || k == SoloKind.SOLAR_ADVANCED || k == SoloKind.SOLAR_PANEL;
    }

    public static boolean managed(MachineKind k) {
        return GridWork.managed(k) || solar(k) || source(k) || link(k) || k == SoloKind.POLLUTION_DETECTOR || k == SoloKind.SCRUBBER;
    }

    /** 2.24.0: the four generators GregTech begins at MV or EV. */
    public static boolean fuelled(MachineKind k) {
        return k == SoloKind.GEOTHERMAL || k == SoloKind.ACID_GENERATOR || k == SoloKind.ROCKET_ENGINE || k == SoloKind.PLASMA_GENERATOR;
    }

    /** Item fuel; the voltage is the fuel's. */
    public static boolean isotope(MachineKind k) {
        return k == SoloKind.RTG || k == SoloKind.NAQUADAH_REACTOR
            || k == SoloKind.NAQUADAH_REACTOR_I || k == SoloKind.NAQUADAH_REACTOR_II
            || k == SoloKind.NAQUADAH_REACTOR_III || k == SoloKind.NAQUADAH_REACTOR_V;
    }

    static int isotopeTier(MachineKind k) {
        if (k == SoloKind.RTG) return 3;
        if (k == SoloKind.NAQUADAH_REACTOR_I) return 4;
        if (k == SoloKind.NAQUADAH_REACTOR_II) return 5;
        if (k == SoloKind.NAQUADAH_REACTOR_III) return 6;
        if (k == SoloKind.NAQUADAH_REACTOR) return 7;
        return k == SoloKind.NAQUADAH_REACTOR_V ? 8 : 0;
    }

    /** The lowest core a generator works with. */
    public static int xl(MachineKind k) {
        if (k == GrandKind.XL_PLASMA) return 7;
        if (k == GrandKind.XL_GAS) return 6;
        if (k == GrandKind.XL_SC) return 7;
        if (k == GrandKind.XL_HP) return 5;
        return k == GrandKind.XL_STEAM ? 4 : 0;
    }

    static int floor(MachineKind k) {
        if (xl(k) > 0) return xl(k);
        if (k instanceof GrandKind && ((GrandKind) k).ley()) return LeyWork.MIN_TIER;
        if (k == GrandKind.DAYSTAR) return 10;
        if (k == GrandKind.UNIVERSAL_ENGINE) return 6;
        if (k == GrandKind.ROCKETDYNE) return 5;
        if (k == GrandKind.NEUTRAL_ENGINE) return 4;
        if (k == GrandKind.LFTR) return 4;
        return k == SoloKind.ACID_GENERATOR ? 2 : fuelled(k) ? 4 : k instanceof GrandKind ? 3 : 1;
    }

    /** 2.24.0: the large turbines that also give back what they were fed. */
    public static boolean rotating(MachineKind k) {
        return k == GrandKind.HP_TURBINE || k == GrandKind.SC_TURBINE || k == GrandKind.PLASMA_TURBINE;
    }

    /** 2.24.0: the large engines. */
    public static boolean engine(MachineKind k) {
        return k == GrandKind.LARGE_ENGINE || k == GrandKind.EXTREME_ENGINE || k == GrandKind.SEMI_BURNER;
    }

    public static int vesper(MachineKind k) {
        if (k == SoloKind.MAGIC_CONVERTER) return 1;
        if (k == SoloKind.MAGIC_CONVERTER_MV) return 2;
        if (k == SoloKind.MAGIC_CONVERTER_HV) return 3;
        return 0;
    }

    public static boolean storm(MachineKind k) {
        return k == SoloKind.ABSORBER || k == SoloKind.LIGHTNING;
    }

    public static boolean source(MachineKind k) {
        if (xl(k) > 0) return true;
        if (k == GrandKind.UNIVERSAL_ENGINE || k == GrandKind.DAYSTAR || k instanceof GrandKind && ((GrandKind) k).ley()) return true;
        if (k == GrandKind.ROCKETDYNE) return true;
        if (k == GrandKind.LFTR) return true;
        if (k == GrandKind.NEUTRAL_ENGINE) return true;
        if (k == GrandKind.OXIDE) return true;
        if (vesper(k) != 0) return true;
        if (storm(k)) return true;
        return k == GrandKind.LARGE_REACTOR || engine(k) || rotating(k) || fuelled(k) || isotope(k) || k == SoloKind.SOLAR_PANEL || k == SoloKind.STEAM_TURBINE || k == SoloKind.COMBUSTION || k == SoloKind.GAS_TURBINE
            || k == SoloKind.SEMIFLUID || k == GrandKind.TEMPEST || k == GrandKind.STARFIRE;
    }

    /**
     * 2.30.0: those that burn as they please and keep the EU until it is wanted: how many times their voltage they hold.
     * 0: the others, which turn fuel to EU as it leaves.
     */
    static int store(MachineKind k) {
        if (k == SoloKind.STEAM_TURBINE || k == SoloKind.COMBUSTION || k == SoloKind.GAS_TURBINE || k == SoloKind.SEMIFLUID || fuelled(k)) return 8192;
        return k == SoloKind.ACCUMULATOR || k == GrandKind.TEMPEST || k == GrandKind.STARFIRE || engine(k) ? 32768 : 0;
    }

    /** 2.30.0: the small burners give their power on every side. */
    public static boolean anySide(MachineKind k) {
        return k instanceof SoloKind && k != SoloKind.ACCUMULATOR && store(k) > 0;
    }

    /** 2.30.0: what a power tag does for it ({@link com.valier.tweaks.grid.PowerTag}). mode: a bank's third one supplies. */
    public static int tagged(MachineKind k, int mode) {
        if (k == SoloKind.ACCUMULATOR || k == GrandKind.LAPOTRONIC) return mode == 2 ? 2 : 1;
        if (source(k)) return 2;
        if (k instanceof SoloKind) return k == SoloKind.BEAM || k == SoloKind.LOCKER || GridWork.managed(k) || solar(k) || k == SoloKind.TRANSFORMER || k == SoloKind.POLLUTION_DETECTOR || RoutingWork.handles(k)
            || TileSignal.handles((SoloKind) k) || TesseractWork.handles((SoloKind) k) || TileEngraving.handles((SoloKind) k) || k == SoloKind.SEISMIC ? 0 : 1;
        GrandKind g = (GrandKind) k;
        switch (g) {
            case ACTIVE_TRANSFORMER:
            case MANUAL:
            case SOLAR_TOWER:
            case XL_EXCHANGER:
            case PILE:
            case WINDMILL:
            case THERMAL_BOILER:
            case BIO_CHAMBER:
            case COOLING:
            case EXTREME:
            case RAIN:
                return 0;
            default:
                return g.kiln() ? 0 : 1;
        }
    }

    /** Whether what it says is that nobody takes its power. */
    public static boolean brimming(MachineKind k, int status, double eu, double cap) {
        return status == TileRecipeMachine.FULL && store(k) > 0 && cap > 0 && eu >= cap * .98;
    }

    public static boolean link(MachineKind k) {
        return k == SoloKind.TRANSFORMER || k == SoloKind.ACCUMULATOR;
    }

    static boolean input(MachineKind k, int mode, int face, int side) {
        if (k == SoloKind.TRANSFORMER) return TransformerFlow.port(mode, face, side, true);
        if (GridWork.managed(k)) return GridWork.port(k, mode, face, side, true);
        if (side < 0 || side >= 6 || solar(k) || source(k) || k == SoloKind.POLLUTION_DETECTOR) return false;
        if (link(k) && side == face) return false;
        return k != SoloKind.ACCUMULATOR || mode != 2;
    }

    static boolean output(MachineKind k, int mode, int face, int side) {
        if (k == SoloKind.TRANSFORMER) return TransformerFlow.port(mode, face, side, false);
        if (GridWork.managed(k)) return GridWork.port(k, mode, face, side, false);
        if (anySide(k)) return side >= 0 && side < 6;
        return side == face && (source(k) || link(k)) && (k != SoloKind.ACCUMULATOR || mode != 1);
    }

    /** Amps a tick. GregTech's: 1 for a generator, 1 to 4 for a transformer, 1 a battery for a buffer. */
    static int packets(MachineKind k, int mode, boolean input) {
        if (xl(k) > 0) return input ? 0 : 16;
        if (k == GrandKind.UNIVERSAL_ENGINE) return input ? 0 : 16;
        if (k == GrandKind.DAYSTAR) return input ? 0 : 4096;
        if (k instanceof GrandKind && ((GrandKind) k).ley()) return input ? 0 : 4 * LeyWork.AMPS;
        if (k == GrandKind.ROCKETDYNE) return input ? 0 : 16;
        if (k == GrandKind.NEUTRAL_ENGINE) return input ? 0 : 1; // nameplate alone. Actual fitted amps govern send.
        if (k == GrandKind.LFTR) return input ? 0 : 32;
        if (vesper(k) != 0) return input ? 0 : 4;
        if (storm(k)) return input ? 0 : (k == SoloKind.LIGHTNING ? 512 : 8);
        if (solar(k)) return !input && k == SoloKind.SOLAR_PANEL ? 2 : 0;
        if (k == SoloKind.TRANSFORMER) return TransformerFlow.packets(mode, input);
        return k == SoloKind.ACCUMULATOR || k instanceof GrandKind ? 16 : 4;
    }

    static long voltage(MachineKind k, int mode, long rated, boolean input) {
        if (xl(k) > 0) return input ? 0 : rated;
        if (k == GrandKind.UNIVERSAL_ENGINE || k == GrandKind.DAYSTAR || k instanceof GrandKind && ((GrandKind) k).ley()) return input ? 0 : rated;
        if (k == GrandKind.ROCKETDYNE) return input ? 0 : rated;
        if (k == GrandKind.LFTR) return 0; // Only an active fuel ticket supplies voltage.
        if (solar(k)) return !input && k == SoloKind.SOLAR_PANEL ? 8 : 0;
        return k == SoloKind.TRANSFORMER ? TransformerFlow.voltage(mode, rated, input) : rated;
    }

    static long accept(long volts, long amps, long limit, long used, long max, double room) {
        if (volts <= 0 || volts > limit || amps <= 0 || room < volts || max <= used) return 0;
        return Math.min(amps, Math.min(max - used, (long) room / volts));
    }

    static int signal(int pollution, int mode) {
        int scale = mode == 3 ? 1000000 : mode == 2 ? 100000 : mode == 1 ? 10000 : 1000;
        return pollution <= 0 ? 0 : (int) Math.min(15, (pollution + (long) scale - 1) / scale);
    }

    static int boost(int requested, double charge, double cost) {
        return requested >= 1 && requested <= 3 && charge >= cost ? requested : 0;
    }

    static byte shown(boolean running, int level) {
        return (byte) (running && level > 0 && level <= 3 ? level | 8 : 0);
    }

    static int sampleTicks(int level) {
        return (20 + level) / (1 + level);
    }

    /** Pollution one use of a filter takes out. GT++'s reconditioner needs a rotor as well and does about half at LV with a steel one. */
    static int filterUse(int tier) {
        return 4500 * tier * tier;
    }

    static int wash(int pollution, int tier, int level) {
        return Math.max(0, Math.min(pollution, filterUse(tier) * (1 + level)));
    }

    /** 2 EU for 15: a full wash stays under one amp. */
    static long washCost(int removed) {
        return (removed * 2L + 14) / 15;
    }
}
