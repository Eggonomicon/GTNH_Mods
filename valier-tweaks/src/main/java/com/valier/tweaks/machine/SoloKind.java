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
    PRESS("press", "Forming Press", 0xFF9030, 2, true),
    THERMAL("thermal_centrifuge", "Thermal Centrifuge", 0xFF7020, 0, false),
    MAGNET("electromagnetic_separator", "Electromagnetic Separator", 0x60A0FF, 0, false),
    POLARIZER("polarizer", "Polarizer", 0xB070FF, 0, false),
    REACTOR("chemical_reactor", "Chemical Reactor", 0xC050FF, 2, true),
    ARC("arc_furnace", "Arc Furnace", 0xD060FF, 0, true),
    RECYCLER("recycler", "Recycler", 0x70E040, 0, false),
    ASSEMBLER("assembler", "Assembler", 0xC070FF, 1, true),
    CIRCUIT("circuit_assembler", "Circuit Assembler", 0xD070FF, 1, true),
    ENGRAVER("laser_engraver", "Laser Engraver", 0xE060FF, 2, true),
    CANNER("canner", "Canner", 0xC060FF, 2, true),
    PACKAGER("packaging_unit", "Packaging Unit", 0xD0A060, 2, false, "Pack", "2x2 crafting", "3x3 crafting"),
    AUTOCLAVE("autoclave", "Autoclave", 0x50E0F0, 2, true),
    // The rest of the user's catalogue that runs on GregTech's recipes
    UNPACKAGER("unpackager", "Unpackager", 0xC070FF, 0, false),
    FURNACE("electric_furnace", "Furnace", 0xFF9020, 0, false),
    MACERATOR("grinder", "Macerator", 0xC060FF, 0, false),
    COMPRESSOR("compressor", "Compressor", 0xB060FF, 0, true),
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
    SIFTER("sifter", "Sifter", 0xD69BFF, 0, true),
    ORE_WASHER("ore_washer", "Ore Washer", 0x5BEBBD, 0, true, "Ore washing", "Simple washing"),
    STEAM_TURBINE("steam_turbine", "Steam Turbine", 0x85EAF4, 1, true),
    COMBUSTION("combustion_generator", "Combustion Generator", 0xFFA344, 1, true),
    GAS_TURBINE("gas_turbine", "Gas Turbine", 0x88FFD1, 1, true),
    SEMIFLUID("semifluid_generator", "Semifluid Generator", 0xF3976A, 1, true),
    TRANSFORMER("transformer", "Transformer", 0xD094FF, 1, false, "Step down", "Step up", "Half down", "Half up", "Front in", "Half front in"),
    ACCUMULATOR("battery_buffer", "Battery Buffer", 0x69CAFF, 0, false, "Auto", "Store", "Supply"),
    POLLUTION_DETECTOR("pollution_detector", "Pollution Detector", 0x92E397, 1, false, "15k", "150k", "1.5M", "15M"),
    SCRUBBER("pollution_scrubber", "Pollution Scrubber", 0xB9F985, 1, false),
    DEHYDRATOR("dehydrator", "Dehydrator", 0xFFA866, 0, true),
    PROSPECTOR("prospector", "Prospector", 0x79DDFF, 1, false),
    CROP_MANAGER("crop_manager", "Crop Manager", 0x7EEFA7, 1, true),
    AMPLIFAB("amplifabricator", "Amplifabricator", 0xFBA954, 0, true),
    MASSFAB("mass_fabricator", "Mass Fabricator", 0xD58DFF, 0, true),
    SOLAR_BOILER("sun_boiler", "Sun Boiler", 0xFFD56B, 0, true),
    SOLAR_ADVANCED("high_sun_boiler", "High Sun Boiler", 0x8DE5F8, 0, true),
    SOLAR_PANEL("dawn_panel", "Dawn Panel", 0xCEBCFF, 0, false),
    RAY_OVEN("ray_oven", "Ray Oven", 0xFFA851, 0, false),
    FROST_PARLOUR("frost_parlour", "Frost Parlour", 0xB6EFFF, 0, false),
    SEED_GENERATOR("seed_press", "Seed Press", 0x8CEB73, 1, true),
    CROP_BREEDER("crossing_basin", "Crossing Basin", 0xF7C056, 1, true),
    GENE_EXTRACTOR("gene_stylus", "Gene Stylus", 0x8ADFFF, 1, false),
    CROP_SYNTH("seed_loom", "Seed Loom", 0xD794FF, 1, true),
    BUCK("prism_buck", "Prism Buck", 0xAB97FF, 0, false, "1 A","2 A","4 A","8 A","16 A","32 A","64 A"),
    DIODE("current_seal", "Current Seal", 0x78EADB, 0, false, "ULV","Core"),
    WET_TRANSFORMER("tide_transformer", "Tide Transformer", 0x65C8FF, 0, false, "Step down","Step up","Half down","Half up"),
    ITEM_ROUTER("stock_regulator", "Stock Regulator", 0x96EF9E, 0, false),
    RECIPE_FILTER("recipe_sieve", "Recipe Sieve", 0xC490FA, 0, false, "Allow","Deny","Allow+ NBT","Deny+ NBT"),
    GEOTHERMAL("caldera", "Caldera", 0xFF873C, 0, true),
    ACID_GENERATOR("vitriol_cell", "Vitriol Cell", 0xB5D95F, 0, true),
    ROCKET_ENGINE("comet_engine", "Comet Engine", 0xFF9356, 0, true),
    PLASMA_GENERATOR("plasma_orb", "Plasma Orb", 0xBA99FF, 0, true),
    AUTO_CHISEL("glyph_carver", "Glyph Carver", 0xDDB06B, 0, false),
    DRAWER_FRAMER("inlay_bench", "Inlay Bench", 0x88DEBD, 0, false),
    RTG("afterglow_cell", "Afterglow Cell", 0x84EECC, 0, false),
    NAQUADAH_REACTOR("resonance_reactor", "Resonance Reactor IV", 0xBC86FF, 0, false),
    NAME_REMOVER("name_eraser", "Name Eraser", 0xB29FED, 0, false),
    MODIFICATION_TABLE("aegis_bench", "Aegis Bench", 0xDDA452, 0, false),
    NAQUADAH_REACTOR_I("resonance_reactor_i", "Resonance Reactor I", 0x73D5C5, 0, false),
    NAQUADAH_REACTOR_II("resonance_reactor_ii", "Resonance Reactor II", 0xE2B868, 0, false),
    NAQUADAH_REACTOR_III("resonance_reactor_iii", "Resonance Reactor III", 0x70B6F2, 0, false),
    NAQUADAH_REACTOR_V("resonance_reactor_v", "Resonance Reactor V", 0xFE859E, 0, false),
    SEISMIC("echo_sounder", "Echo Sounder", 0x48DCD1, 0, false),
    BIO_LAB("dewglass_lab", "Dewglass Lab", 0x89E8AC, 2, true),
    ABSORBER("rune_siphon", "Rune Siphon", 0xDBA4FC, 0, false),
    LIGHTNING("storm_spire", "Storm Spire", 0xA4E7FF, 0, false),
    OWNER_DETECTOR("oath_beacon", "Oath Beacon", 0x74E8CD, 0, false),
    SIGNAL_LAMP("signal_lantern", "Signal Lantern", 0xFFE191, 0, false),
    MAGIC_CONVERTER("vesper_font", "Vesper Font", 0x61EAB8, 0, true),
    MAGIC_CONVERTER_MV("vesper_prism", "Vesper Prism", 0x70C3FF, 0, true),
    MAGIC_CONVERTER_HV("vesper_crown", "Vesper Crown", 0xF7A352, 0, true),
    LOCKER("aegis_locker", "Aegis Locker", 0x81C6FE, 0, false),
    BEAM("lumen_bridge", "Lumen Bridge", 0x94DDFF, 0, false),
    TESSERACT_GENERATOR("fold_anchor", "Fold Anchor", 0xFFD08D, 0, false),
    TESSERACT_TERMINAL("fold_mirror", "Fold Mirror", 0x77E2E0, 0, false),
    SALT_PROCESSOR("salt_processor", "Runic Salt Processor", 0x78DD96, 2, true),
    COLD_TRAP("cold_trap", "Crystal Cold Trap", 0x88DAFF, 2, true),
    // 2.25.0
    WARD("nightward", "Nightward", 0xA8B4FF, 0, false, "Full reach", "Half reach", "Quarter reach", "Eighth reach"),
    // 2.27.0
    FORESTER("foresters_bench", "Forester's Bench", 0x9FD66B, 1, true, "Carpenter", "Fabricator", "Squeezer", "Still", "Fermenter", "Moistener"),
    SPLICER("splice_bench", "Splice Bench", 0xFF7A8C, 1, true, "Slice'N'Splice", "Alloy Smelter", "SAG Mill", "Vat"),
    SOUL_VESSEL("soul_vessel", "Soul Vessel", 0x74E0E8, 0, true),
    PAINTER("veil_painter", "Veil Painter", 0xE79CFF, 0, false),
    // 2.30.0
    LECTERN("lectern", "Lectern", 0x4C7CFF, 3, true, "Write", "Enchant", "Bind", "Unbind");

    public static boolean salt(MachineKind k) {
        return k == SALT_PROCESSOR || k == COLD_TRAP;
    }

    /** One recipe at a time, whatever the core. */
    static boolean oneLane(MachineKind k) {
        return k == BIO_LAB || genetics(k);
    }

    public static boolean genetics(MachineKind k) {
        return k == SEED_GENERATOR || k == CROP_BREEDER || k == GENE_EXTRACTOR || k == CROP_SYNTH;
    }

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
        return this == AUTO_CHISEL || this == WORKTABLE || this == ROLLER || this == MOLDER || this == INFUSER || this == FORESTER || this == SPLICER;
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
            case FORESTER:
                return "Six Forestry machines in one. Set what to make for Carpenter and Fabricator recipes.";
            case SPLICER:
                return "EnderIO's Slice'N'Splice, Alloy Smelter, SAG Mill and Vat. No tools or balls wear out.";
            case SOUL_VESSEL:
                return "Runs the Soul Binder's recipes, with liquid experience.";
            case LECTERN:
                return "Writes EnderIO's enchanted books, enchants at level 30, binds books to gear and takes enchantments off.";
            case PAINTER:
                return "EnderIO's Painter. What it shall look like goes in the last slot, and stays there.";
            case WARD:
                return "Keeps monsters and bats from spawning around it.";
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
            case SOLAR_BOILER:
            case SOLAR_ADVANCED:
                return "Steam from water and sunlight. Distilled water keeps it clean.";
            case SOLAR_PANEL:
                return "EU from sunlight, 8 V out of its front.";
            case BUCK:
                return "IV core. Power in at the back, a lower voltage out of the four sides. The circuit picks it, the mode the amps.";
            case DIODE:
                return "Lets power through one way, out of its front. The circuit sets the amps, 1 to 16.";
            case WET_TRANSFORMER:
                return "The higher voltage is at its front, a quarter of it on the other sides: 16 amps to 64, or back.";
            case NAME_REMOVER:
                return "Takes the name, the dye or the paint off what you hold.";
            case MODIFICATION_TABLE:
                return "Puts frames, cores and augments into mechanical armour, and takes them out again.";
            case AUTO_CHISEL:
                return "Carves blocks into another look: show it the one you want in a ghost slot.";
            case DRAWER_FRAMER:
                return "Frames custom drawers: drawer, sides, trim and front in slots 1 to 4.";
            case NAQUADAH_REACTOR_I:
                return "Burns enriched naquadah or tiberium bolts and gives EV. It needs no core.";
            case NAQUADAH_REACTOR_II:
                return "Burns enriched naquadah or tiberium rods and gives IV. It needs no core.";
            case NAQUADAH_REACTOR_III:
                return "Burns long rods of enriched naquadah or tiberium and gives LuV. It needs no core.";
            case NAQUADAH_REACTOR_V:
                return "Burns naquadria rods or long tiberium rods and gives UV. It needs no core.";
            case SALT_PROCESSOR:
                return "Reactor salt and cells into gas. Circuits 1, 7, 8, 17 and 18, from IV.";
            case COLD_TRAP:
                return "Uranium gases and sodium fluoride cells into crystals. Circuit 8, from IV.";
            case SEISMIC:
                return "Finds the ores and oil around it and writes them on a data stick, for 16 TNT.";
            case OWNER_DETECTOR:
                return "Off by default. Empty hand cycles local, all worlds, off. Sneak-click to turn off.";
            case SIGNAL_LAMP:
                return "Redstone strength sets light from 0 to 15. No energy, fuel or inventory.";
            case ABSORBER:
                return "LV. Spend an enchantment for energy. Use expendable books or tools.";
            case LIGHTNING:
                return "HV. Fit a GT iron fence mast. Leave clear sky above. Load spare fences for thunder.";
            case MAGIC_CONVERTER:
                return "LV. Convert listed magical fuels. Face the font toward an LV buffer.";
            case MAGIC_CONVERTER_MV:
                return "MV. Feed magical fuel and collect its residue. Use an MV line.";
            case MAGIC_CONVERTER_HV:
                return "HV. Separate the high-voltage output from lower tiers.";
            case LOCKER:
                return "Keeps and charges your suit. Click its front with an empty hand to swap.";
            case TESSERACT_GENERATOR:
                return "Lets mirrors of the same name use the block behind it, from anywhere. Name it in Tags.";
            case TESSERACT_TERMINAL:
                return "Pipes, hoppers and ME buses here use the block behind the anchor of the same name.";
            case BEAM:
                return "Sends EU to one far block, at the voltage that block wants. Set its place in Tags.";
            case BIO_LAB:
                return "HV core or higher. Standard Bio Laboratory recipes only. No circuit or special module.";
            case RTG:
                return "EU from radioactive pellets. The pellet sets the voltage; no core needed.";
            case NAQUADAH_REACTOR:
                return "EU from naquadria bolts and tiberium sticks, always at ZPM. No core needed.";
            case GEOTHERMAL:
                return "EU from lava and other hot fluids, and from pyrotheum or cryotheum dust. EV core or better.";
            case ACID_GENERATOR:
                return "EU from sulfuric and other acids. MV core or better.";
            case ROCKET_ENGINE:
                return "EU from liquid rocket fuels. EV core or better.";
            case PLASMA_GENERATOR:
                return "EU from plasmas, all of it. EV core or better.";
            case ITEM_ROUTER:
                return "Keeps up to nine kinds of items in stock in the Valier machine right behind it.";
            case RECIPE_FILTER:
                return "Lets through only what a GregTech machine's recipes use, or everything else.";
            case SEED_GENERATOR:
                return "Copies an analyzed CropsNH seed with liquid fertilizer. The seed stays.";
            case CROP_BREEDER:
                return "Crosses two to four analyzed CropsNH seeds. A better core succeeds more often.";
            case GENE_EXTRACTOR:
                return "EV core. Reads a seed onto a data orb: circuit 1 species, 2 growth, 3 gain, 4 resistance.";
            case CROP_SYNTH:
                return "EV core, 3 amps. Makes a seed from four different orbs and UU-Matter. The orbs stay.";
            case RAY_OVEN:
                return "GregTech's microwave recipes. What would burn or blow up it leaves alone.";
            case FROST_PARLOUR:
                return "Ice cream for two gold credits. It may ask for a repair part first, and sells one to eight a day.";
            case AMPLIFAB:
                return "Turns scrap into UU-Amplifier for the Mass Fabricator.";
            case MASSFAB:
                return "Makes UU-Matter from power, faster with UU-Amplifier. Circuit 1 makes it wait for that.";
            case PROSPECTOR:
                return "Mines the natural ore under and around it. No pipes, no drilling fluid.";
            case DEHYDRATOR:
                return "Needs an MV core. Keep its nine output slots free.";
            case STEAM_TURBINE:
                return "Steam to EU. Needs a way out for its water.";
            case COMBUSTION:
                return "Diesel fuels to EU, out of its front.";
            case GAS_TURBINE:
                return "Gas fuels to EU, out of its front.";
            case SEMIFLUID:
                return "Semifluid fuels to EU, out of its front.";
            case TRANSFORMER:
                return "Step down or up at 4:16 A or 2:8 A. Front in puts the high input on its front.";
            case ACCUMULATOR:
                return "Stores EU, more with cells: Auto, Store or Supply.";
            case POLLUTION_DETECTOR:
                return "Reads pollution. A comparator shows how much.";
            case SCRUBBER:
                return "Filters take pollution out of this chunk.";
            case SIPHON:
                return "Pumps source blocks below. Mining pipes in it reach deeper.";
            case ROCK_BREAKER:
                return "Makes rock from water and lava at its sides, without using them.";
            case SIFTER:
                return "Sifts gems from ores. Needs room for every possible gem.";
            case ORE_WASHER:
                return "Washes ores, or does simple washing.";
            case CANNER:
                return "Fills and empties fluid containers.";
            case SKYWELL:
                return "Distils water, splits off oxygen, and liquefies it at HV.";
            case STATION:
                return "Repairs tools and armour: put in it, or on players near it.";
            case BENDER:
                return "Bends ingots into plates, foil, cells and dense plates. The circuit number says which.";
            case EXTRUDER:
                return "Presses metal through a shape into rods, bolts, rings, wire and pipes. The shape stays.";
            case LATHE:
                return "Turns ingots into rods, bolts into screws and gem plates into lenses.";
            case WIREMILL:
                return "Draws an ingot into two wires, or into eight fine ones. Circuit 1 is single wire, 3 is fine.";
            case CUTTER:
                return "Cuts logs to planks, rods to bolts and boules to wafers. It needs water or lubricant.";
            case PRESS:
                return "Presses parts with a mold that stays, and copies molds and extruder shapes.";
            case THERMAL:
                return "Spins washed ore red hot for a new byproduct: centrifuged ore. From MV.";
            case MAGNET:
                return "Pulls iron, gold and neodymium out of purified dusts, by chance. Best on magic.";
            case POLARIZER:
                return "Makes magnetic rods for motors: iron and steel at LV, neodymium and samarium later.";
            case REACTOR:
                return "Plastics, acids, rubber and circuit boards. One fluid by pipe, a second one in cells.";
            case ARC:
                return "Melts old machines, pipes and tools back to metal, and makes annealed copper with oxygen.";
            case RECYCLER:
                return "Turns about one item in eight into scrap, whatever the item is.";
            case ASSEMBLER:
                return "Puts parts together: casings, hulls, motors, pumps. The circuit number picks between twins.";
            case CIRCUIT:
                return "Boards, chips and solder into circuits. The better ones want a cleanroom.";
            case ENGRAVER:
                return "Burns chips into wafers through a gem lens. The lens decides which chip, and stays.";
            case PACKAGER:
                return "Packs small piles into dusts by schematic, and crafts four or nine of a kind into one.";
            case AUTOCLAVE:
                return "Grows crystals out of dust or seeds and a fluid. Distilled water does it best.";
            case UNPACKAGER:
                return "Takes cables out of their rubber and packs apart again.";
            case FURNACE:
                return "Smelts what a furnace smelts, and leaves everything else in the barrel alone.";
            case MACERATOR:
                return "Two crushed ores from each ore, with every byproduct from LV on. Grinds nearly anything.";
            case COMPRESSOR:
                return "Nine ingots to a block, dusts to plates, and air into empty cells.";
            case EXTRACTOR:
                return "Resin to three rubber dusts. Its other mode melts glass, metal and plastic to fluid.";
            case MIXER:
                return "Stirs dusts and fluids into alloys, solder and concrete. The circuit tells twins apart.";
            case ALLOY:
                return "Two metals into an alloy: bronze, red alloy, solder. With a mold it casts plates.";
            case BATH:
                return "Paper, dyes and ore baths: mercury brings gold and silver, persulfate copper and nickel.";
            case DISTILLERY:
                return "One part out of a fluid: distilled water with no number, oils by circuit number.";
            case ELECTROLYZER:
                return "Water to hydrogen and oxygen, salt to chlorine, bauxite to aluminium.";
            case CENTRIFUGE:
                return "Spins a dust into up to six others, and air into nitrogen and oxygen.";
            case HEATER:
                return "Heats a fluid: circuit 1 makes steam of water, 20 hot spring water. Frying oil too.";
            case COOLER:
                return "Pours molten metal, plastic or rubber into a mold. The mold stays.";
            case HAMMER:
                return "Cobblestone to gravel to sand, and three ingots to two plates, before you own better.";
            case PRINTER:
                return "Prints books, maps and pages from paper and squid ink.";
            case FERMENTER:
                return "Turns biomass, mash and honey into something stronger. Fluids only, and slow: overclock it.";
            case BREWER:
                return "Lubricant from oil and redstone, biomass from plants and water, and potions.";
            case FREEZER:
                return "Cools hot ingots and gases: a vacuum freezer in one block.";
            case IMPLOSION:
                return "Gem dust and TNT into gems, iridium into plates. Nothing around it blows up.";
            case CROP_MANAGER:
                return "Waters, feeds, weeds and harvests every crop stick around it, and never uproots one.";
            default:
                return "GregTech's " + does + " recipes.";
        }
    }

    /** It does its work a few at a time, more with each core; the rest work in their own way. */
    public boolean batches() {
        return this != LECTERN && this != FORESTER && this != SPLICER && this != SOUL_VESSEL && this != PAINTER && this != WARD && this != TESSERACT_GENERATOR && this != TESSERACT_TERMINAL && this != BEAM && this != LOCKER && this != OWNER_DETECTOR && this != SIGNAL_LAMP && this != BIO_LAB && this != SEISMIC && this != NAME_REMOVER && this != MODIFICATION_TABLE && this != AUTO_CHISEL && this != DRAWER_FRAMER && this != ITEM_ROUTER && this != RECIPE_FILTER && !genetics(this) && this != RAY_OVEN && this != FROST_PARLOUR && this != AMPLIFAB && this != MASSFAB && this != CROP_MANAGER && this != PROSPECTOR && !PowerRules.managed(this) && this != SIPHON && this != REGULATOR && this != CHARGER && this != STATION && this != APIARY;
    }

    /** Null when there is none of that number. */
    public static SoloKind at(int page, int meta) {
        int n = page * PAGE + (meta & PAGE - 1);
        return n < ALL.length ? ALL[n] : null;
    }
}
