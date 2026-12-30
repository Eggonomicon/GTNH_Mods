package com.valier.tweaks.machine;

/**
 * 2.20.0: the single block machines, sixteen to a block ({@link BlockSoloMachine}), in the order of their metadata: only ever
 * add at the end.
 */
public enum SoloKind implements MachineKind {

    BENDER("bender", "Bending Machine", 0xFF8A20, 0, false),
    EXTRUDER("extruder", "Extruder", 0xFF8A20, 2, false),
    LATHE("lathe", "Lathe", 0xFFC040, 0, false),
    WIREMILL("wiremill", "Wiremill", 0xFFB030, 0, false),
    CUTTER("cutter", "Cutting Machine", 0x50C8FF, 0, true),
    PRESS("press", "Forming Press", 0xFF9030, 2, false),
    THERMAL("thermal_centrifuge", "Thermal Centrifuge", 0xFF7020, 0, false),
    MAGNET("electromagnetic_separator", "Electromagnetic Separator", 0x60A0FF, 0, false),
    POLARIZER("polarizer", "Polarizer", 0xB070FF, 0, false),
    REACTOR("chemical_reactor", "Chemical Reactor", 0xC050FF, 2, true),
    ARC("arc_furnace", "Arc Furnace", 0xD060FF, 0, true),
    RECYCLER("recycler", "Recycler", 0x70E040, 0, false),
    ASSEMBLER("assembler", "Assembler", 0xC070FF, 1, true),
    CIRCUIT("circuit_assembler", "Circuit Assembler", 0xD070FF, 1, true),
    ENGRAVER("laser_engraver", "Laser Engraver", 0xE060FF, 2, false),
    CANNER("canner", "Canner", 0xC060FF, 2, true),
    PACKAGER("packaging_unit", "Packaging Unit", 0xD0A060, 2, false, "Pack", "2x2 crafting", "3x3 crafting"),
    AUTOCLAVE("autoclave", "Autoclave", 0x50E0F0, 2, true),
    // The rest of the user's catalogue that runs on GregTech's recipes
    UNPACKAGER("unpackager", "Unpackager", 0xC070FF, 0, false),
    FURNACE("electric_furnace", "Furnace", 0xFF9020, 0, false),
    MACERATOR("grinder", "Macerator", 0xC060FF, 0, false),
    COMPRESSOR("compressor", "Compressor", 0xB060FF, 0, false),
    EXTRACTOR("extractor", "Extractor", 0x40C0FF, 0, true, "Extract", "Fluid extraction"),
    MIXER("blender", "Mixer", 0xC060FF, 1, true, "Fluids by pipe", "Fluids in cells"),
    ALLOY("alloy_smelter", "Alloy Smelter", 0xFFB030, 2, false),
    BATH("chemical_bath", "Chemical Bath", 0x40B0FF, 2, true),
    DISTILLERY("distillery", "Distillery", 0xC060FF, 2, true),
    ELECTROLYZER("electrolyzer", "Electrolyzer", 0xC080FF, 2, true, "Fluids by pipe", "Fluids in cells"),
    CENTRIFUGE("centrifuge", "Centrifuge", 0xB060FF, 2, true, "Fluids by pipe", "Fluids in cells"),
    HEATER("fluid_heater", "Fluid Heater", 0xFF7020, 2, true),
    COOLER("fluid_cooler", "Fluid Cooler", 0x50D0FF, 2, true),
    HAMMER("sledgehammer", "Sledgehammer", 0xB080FF, 2, true),
    PRINTER("printer", "3D Printer", 0xC070FF, 2, true),
    FERMENTER("fermenter", "Fermenter", 0x80E040, 2, true),
    BREWER("brewer", "Brewer", 0xD060FF, 2, true),
    FREEZER("void_freezer", "Void Freezer", 0x60D8FF, 2, true),
    IMPLOSION("void_compressor", "Void Compressor", 0xA040FF, 2, false),
    // 2.21.0: the rest of the catalogue. Those with work of their own say so in SoloWork
    ROLLER("rolling_machine", "Rolling Machine", 0xC075FF, 1, false),
    PLATER("plating_machine", "Plating Machine", 0xF9A2E7, 1, true),
    MOLDER("material_press", "Material Press", 0xC275FF, 2, false),
    WORKTABLE("worktable", "Worktable", 0xD289FF, 2, false),
    VAT("bacterial_vat", "Bacterial Vat", 0xA8ED5B, 2, true),
    ALGAE("algae_reactor", "Algae Reactor", 0x90E050, 0, false),
    APIARY("apiary", "Apiary", 0xFFC567, 0, false, "Keep breeding", "Give all the bees"),
    REGULATOR("temperature_regulator", "Temperature Regulator", 0xF78D91, 0, false),
    TRANSPOSER("essentia_transposer", "Essentia Transposer", 0xC275FF, 0, false),
    INFUSER("infuser", "Infuser", 0xC860FF, 1, false),
    ANALYZER("analyzer", "Analyzer", 0xF9A2E7, 4, true),
    REPLICATOR("replicator", "Replicator", 0xB070FF, 0, true),
    CHARGER("charger", "Charger", 0xD289FF, 0, false),
    STATION("maintenance_station", "Maintenance Station", 0xF9A2E7, 0, false),
    SKYWELL("skywell", "Skywell", 0x6FE8FA, 0, true, "Still - water to distilled", "W-O2 - water to O2 + H2",
        "A-O2 - air to O2 + nitrogen", "W-LQ - water to liquid O2 + H2 (HV)", "A-LQ - air to liquid O2 + nitrogen (HV)"),
    SIPHON("siphon", "Siphon", 0x60CEF0, 1, true),
    ROCK_BREAKER("rock_breaker", "Rock Breaker", 0xF89638, 2, false),
    SIFTER("sifter", "Sifter", 0xD69BFF, 0, false),
    ORE_WASHER("ore_washer", "Ore Washer", 0x5BEBBD, 0, true, "Ore washing", "Simple washing");

    public static final SoloKind[] ALL = values();
    public static final int PAGE = 16, PAGES = (ALL.length + PAGE - 1) / PAGE;

    public final String id, does, title;
    public final int colour;
    /** Slots one item may fill, so the rest of a recipe has room; 0: all of them. */
    final int most;
    private final boolean wet;
    /** Sets of recipes it can be switched between; none: it has one. */
    public final String[] modes;

    SoloKind(String id, String does, int colour, int most, boolean wet, String... modes) {
        this.id = "arcane_" + id;
        this.does = does;
        title = "Arcane " + does;
        this.colour = colour;
        this.most = most;
        this.wet = wet;
        this.modes = modes;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public String title() {
        return title;
    }

    @Override
    public int colour() {
        return colour;
    }

    @Override
    public int most() {
        return most;
    }

    @Override
    public String[] modes() {
        return modes;
    }

    /** Fluids are part of its recipes. */
    @Override
    public boolean wet() {
        return wet;
    }

    /** It is told what to make: its filter holds that instead. */
    @Override
    public boolean makes() {
        return this == WORKTABLE || this == ROLLER || this == MOLDER || this == INFUSER;
    }

    /** What it does, for its tooltip and the guide. */
    public String tip() {
        switch (this) {
            case ROLLER:
                return "Railcraft's rolling recipes. Set one to make, or let it roll what it can.";
            case PLATER:
                return "GregTech's cable recipes: covers wires in rubber and plastics.";
            case MOLDER:
                return "GregTech's extruder recipes with no shapes: set what to make.";
            case WORKTABLE:
                return "Crafts what you set, tools and buckets included.";
            case VAT:
                return "GregTech's bacterial vat recipes. The culture stays in it.";
            case ALGAE:
                return "Grows algae on power alone, and more of it on compost.";
            case APIARY:
                return "Keeps Forestry's bees, whatever the weather, light or flowers.";
            case REGULATOR:
                return "Valier machines touching it work 20% faster, up to 50% on magic.";
            case TRANSPOSER:
                return "Breaks items down into all their essentia.";
            case INFUSER:
                return "Thaumcraft's infusions with no altar and no instability.";
            case ANALYZER:
                return "GregTech's scanner: elements, data orbs, bees, plants and maps.";
            case REPLICATOR:
                return "Copies the element on a data orb out of UU-Matter.";
            case CHARGER:
                return "Charges batteries, tools and armour, and wands from magic.";
            case SIPHON:
                return "Lift one real source below. Each retained mining pipe reaches one block deeper, up to 16.";
            case ROCK_BREAKER:
                return "Side water and lava make rock. Circuits 1 and 6 use catalysts. Hold G for layouts.";
            case SIFTER:
                return "Sifts ores. Reserve space for every possible gem before starting.";
            case ORE_WASHER:
                return "Switch between ore and simple washing. Supply the selected recipe by pipe.";
            case CANNER:
                return "Fill or drain fluid containers through the existing canning process.";
            case SKYWELL:
                return "Water or air in. Distil or separate. HV liquefies oxygen. Drain both outputs.";
            case STATION:
                return "Repairs tools and armour: put in it, or on players near it.";
            default:
                return "GregTech's " + does + " recipes.";
        }
    }

    /** It does its work a few at a time, more with each core; the rest work in their own way. */
    public boolean batches() {
        return this != SIPHON && this != REGULATOR && this != CHARGER && this != STATION && this != APIARY;
    }

    /** Null when there is none of that number. */
    public static SoloKind at(int page, int meta) {
        int n = page * PAGE + (meta & PAGE - 1);
        return n < ALL.length ? ALL[n] : null;
    }
}
