package com.valier.tweaks.machine;

/** Shared drive for machines whose paid speed and tier floor must also survive a reload. */
final class ArcaneDrive {
    private ArcaneDrive() {}

    static int minimum(MachineKind k) {
        if (k == GrandKind.PCB || k == GrandKind.CIRCUIT_LINE) return 1;
        if (k == GrandKind.RESEARCH) return ResearchWork.MIN_TIER;
        if (k == GrandKind.ASSEMBLY) return AssemblyWork.MIN_TIER;
        if (k == GrandKind.COMPONENT) return 1;
        if (k == GrandKind.MOLECULAR) return 2;
        if (k == GrandKind.SIPHON) return 4;
        if (k == GrandKind.ELEVATOR) return 5;
        if (k == GrandKind.FUSION) return 6;
        if (k == GrandKind.STAR_FORGE) return 12;
        if (k == GrandKind.HARMONY) return 8;
        if (k == GrandKind.COOLING || k == GrandKind.EXTREME) return 8;
        if (k == GrandKind.THERMAL_BOILER || k == SoloKind.GEOTHERMAL) return 4;
        if (k == GrandKind.AIR_FILTER) return 1;
        if (PowerRules.rotating(k)) return k == GrandKind.PLASMA_TURBINE ? 8 : 5;
        if (k == GrandKind.NUCLEAR_SALT) return 5;
        if (PowerRules.xl(k) > 0) return PowerRules.xl(k);
        if (k == GrandKind.UNIVERSAL_ENGINE) return 6;
        if (k == GrandKind.ROCKETDYNE) return 5;
        if (k == GrandKind.MICROWAVE_GRINDER) return 3;
        if (k == GrandKind.ALGAE_POND) return 2;
        if (k == GrandKind.CULTURE_VAT) return 3;
        if (k == GrandKind.DEEP_RIG) return 9;
        if (k == GrandKind.MASS_ARRAY) return 5;
        if (k == GrandKind.ZYNGEN) return 4;
        if (k == GrandKind.QUENCH) return 4;
        if (k == GrandKind.WAREHOUSE) return 5;
        if (k == GrandKind.VOID_MINER) return 6;
        if (k == GrandKind.MEGA_CRACKER) return 6;
        if (k == GrandKind.PRISM) return 8;
        if (k == GrandKind.WYRM) return 8;
        if (k == GrandKind.VACUUM) return 6;
        if (k == GrandKind.NANO_FORGE) return 10;
        if (k == GrandKind.MEGA_ALLOY) return 8;
        if (k == GrandKind.PROCESSION) return 6;
        if (k == GrandKind.SOLAR_FACTORY) return 3;
        if (k == GrandKind.SCRIPTORIUM) return 2;
        if (k == GrandKind.SMELTERY) return SmelteryWork.MIN_TIER;
        if (k == GrandKind.DECAY) return DecayWork.MIN_TIER;
        if (k == GrandKind.PLASMA) return PlasmaWork.MIN_TIER;
        if (k == GrandKind.STILLPOINT) return StillWork.MIN_TIER;
        if (k instanceof GrandKind && ((GrandKind) k).ley()) return LeyWork.MIN_TIER;
        if (k == GrandKind.PILLAR) return PillarWork.MIN_TIER;
        if (k == GrandKind.STARFALL) return StarfallWork.MIN_TIER;
        if (k == GrandKind.EVERBLOOM) return EverbloomWork.MIN_TIER;
        if (k == GrandKind.LIBRARIUM) return LibraryWork.MIN_TIER;
        if (k == GrandKind.OBSERVATORY) return ObservatoryWork.MIN_TIER;
        if (k == GrandKind.GROVE) return GroveWork.MIN_TIER;
        if (k == GrandKind.CHALICE) return ChaliceWork.MIN_TIER;
        if (k == GrandKind.MOONSHADE) return MoonshadeWork.MIN_TIER;
        if (k == GrandKind.CROWN) return CrownWork.MIN_TIER;
        if (k == GrandKind.ECLIPSE) return EclipseWork.MIN_TIER;
        if (k == GrandKind.DAYSTAR) return DaystarWork.MIN_TIER;
        if (k == GrandKind.STARDOCK) return DockWork.MIN_TIER;
        if (k == GrandKind.CHIPWORKS) return ChipWork.MIN_TIER;
        if (k == GrandKind.COLLIDER) return CollideWork.MIN_TIER;
        if (k == GrandKind.ARENA) return ArenaWork.MIN_TIER;
        if (k == GrandKind.QUANTUM) return QuantumWork.MIN_TIER;
        if (k == GrandKind.LFTR) return 4;
        if (k == GrandKind.SPARGE) return 5;
        if (k == GrandKind.HTGR) return 5;
        if (k == GrandKind.THORIUM) return 5;
        if (k == GrandKind.FUEL_PROCESSING) return 4;
        if (k == GrandKind.XL_EXCHANGER) return 6;
        if (k == GrandKind.LAPOTRONIC) return 4;
        if (k == GrandKind.ACTIVE_TRANSFORMER) return 6;
        if (k == GrandKind.NEUTRAL_ENGINE) return 4;
        if (k == GrandKind.EXOTHERMIC_HEARTH) return 7;
        if (k == GrandKind.ELECTRIC_IMPLOSION) return 10;
        if (k == GrandKind.IMPLOSION) return 1;
        if (k == GrandKind.OXIDE) return 4;
        if (PowerRules.engine(k)) return k == GrandKind.EXTREME_ENGINE ? 5 : 4;
        if (k == GrandKind.LARGE_REACTOR) return 8;
        if (k == GrandKind.NAQUADAH_REFINERY) return 9;
        if (k == SoloKind.BIO_LAB) return 3;
        if (k == GrandKind.BIO_CHAMBER) return 0;
        if (k == GrandKind.PRECISE) return 5;
        if (k == GrandKind.TRANSFORM) return 6;
        if (k == GrandKind.FISHING) return 1;
        if (k == GrandKind.DIGESTER) return 5;
        if (k == GrandKind.CHEMICAL) return 2;
        if (k == GrandKind.BACKFILL) return 2;
        if (k == GrandKind.SOLAR_TOWER) return 4;
        if (k == GrandKind.MANUAL) return 3;
        if (k == GrandKind.THERMAL_WELL) return 3;
        if (k == GrandKind.COPIER) return 4;
        if (SoloKind.genetics(k)) return k == SoloKind.CROP_SYNTH || k == SoloKind.GENE_EXTRACTOR ? 4 : 1;
        if (k == SoloKind.ITEM_ROUTER || k == SoloKind.RECIPE_FILTER) return 1;
        if (k == SoloKind.AUTO_CHISEL || k == SoloKind.DRAWER_FRAMER) return 1;
        if (k == SoloKind.RAY_OVEN) return 1;
        if (k == SoloKind.FROST_PARLOUR) return 2;
        if (k == SoloKind.AMPLIFAB || k == SoloKind.MASSFAB) return 1;
        return FarmKinds.minimum(k);
    }

    static int required(MachineKind k, TileRecipeMachine.Job j) {
        return Math.max(minimum(k), FarmKinds.required(k, j));
    }
}
