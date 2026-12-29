package com.valier.tweaks.machine;

/**
 * 2.20.0: the single block machines, sixteen to a block ({@link BlockSoloMachine}), in the order of their metadata: only ever
 * add at the end.
 */
public enum SoloKind {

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
    MOLDER("material_press", "Material Press", 0xC275FF, 0, false),
    WORKTABLE("worktable", "Worktable", 0xD289FF, 2, false),
    VAT("bacterial_vat", "Bacterial Vat", 0xA8ED5B, 2, true),
    ALGAE("algae_reactor", "Algae Reactor", 0x90E050, 0, true),
    APIARY("apiary", "Apiary", 0xFFC567, 0, false),
    REGULATOR("temperature_regulator", "Temperature Regulator", 0xF78D91, 0, true),
    TRANSPOSER("essentia_transposer", "Essentia Transposer", 0xC275FF, 0, false),
    INFUSER("infuser", "Infuser", 0xC860FF, 1, false),
    ANALYZER("analyzer", "Analyzer", 0xF9A2E7, 0, true),
    REPLICATOR("replicator", "Replicator", 0xB070FF, 0, true),
    CHARGER("charger", "Charger", 0xD289FF, 0, false),
    STATION("maintenance_station", "Maintenance Station", 0xF9A2E7, 0, false);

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

    /** Fluids are part of its recipes. */
    public boolean wet() {
        return wet;
    }

    /** Null when there is none of that number. */
    public static SoloKind at(int page, int meta) {
        int n = page * PAGE + (meta & PAGE - 1);
        return n < ALL.length ? ALL[n] : null;
    }
}
