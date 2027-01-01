package com.valier.tweaks.machine;

/**
 * 2.22.0: the large machines, multiblocks on EU or magic, sixteen to a block ({@link BlockGrandMachine}), in the order of
 * their metadata: only ever add at the end. Their names are their models' too.
 */
public enum GrandKind implements MachineKind {

    // name, what it does, its light, slots one item may fill (0: all), fluids, recipes at once for each tier, time, EU a tick
    SIFTER("arcane_vacuum_sifter", "Arcane Vacuum Sifter", 0xD289FF, 0, true, 8, .16, .7),
    DISSECTOR("alchemical_dissection_apparatus", "Alchemical Dissection Apparatus", 0xC275FF, 0, false, 16, .3, .8, "Extract", "Unpack"),
    BREWERY("enchanted_brewery", "Enchanted Brewery", 0xFFB030, 2, true, 16, .4, .7, "Brew", "Ferment", "Heat"),
    SHAPER("magical_fluid_shaper", "Magical Fluid Shaper", 0x50D0FF, 2, true, 8, .3, .8, "Extrude", "Melt"),
    POLARIZER("runic_polarizer", "Runic Polarizer", 0xB070FF, 0, false, 24, .4, .6, "Polarize", "Separate", "Field Polarize", "Field Separate"),
    ENGRAVER("runic_laser_engraver", "Runic Laser Engraver", 0xE060FF, 2, true, 8, .28, .75, "Standard", "Focus"),
    FRACTIONATOR("prismatic_fractionator", "Prismatic Fractionator", 0xC860FF, 2, true, 20, .33, .8, "Tower", "Distillery"),
    CRYO("runic_cryogenic_condenser", "Runic Cryogenic Condenser", 0x60D8FF, 2, true, 20, .4, .8),
    SOLIDIFIER("thaumic_solidification_chamber", "Thaumic Solidification Chamber", 0xFFA040, 2, true, 20, .3, .75),
    CRAFTER("arcane_molecular_assembler", "Arcane Molecular Assembler", 0xD289FF, 2, false, 32, .5, .8),
    SCANNER("astral_material_scanner", "Astral Material Scanner", 0xF9A2E7, 4, true, 8, .3, .8),
    DISSOLVER("alchemical_dissolution_tank", "Alchemical Dissolution Tank", 0x80E040, 2, true, 8, .4, .8),
    BASIN("arcane_neutralization_basin", "Arcane Neutralization Basin", 0x70E0A0, 2, true, 8, .4, .8, "React", "Balance pH"),
    CYCLOTRON("arcane_particle_cyclotron", "Arcane Particle Cyclotron", 0xC860FF, 2, true, 4, .4, .8),
    ACTIVATOR("stellar_neutron_activator", "Stellar Neutron Activator", 0xFFC567, 2, true, 4, .5, .8),
    CONDENSER("void_matter_condenser", "Void Matter Condenser", 0xA040FF, 0, true, 8, .18, .7, "Condense", "Compress"),
    // The rest have work of their own (GrandWork)
    CLEANROOM("arcane_cleanroom", "Arcane Cleanroom", 0xA0F0FF, 0, false, 0, 1, 1),
    ORE_RIG("thaumic_ore_drilling_rig", "Thaumic Ore Drilling Rig", 0xFFB030, 0, true, 0, 1, 1),
    FLUID_RIG("arcane_fluid_drilling_station", "Arcane Fluid Drilling Station", 0x40A0FF, 0, false, 0, 1, 1),
    COLLECTOR("enchanted_gas_collector", "Enchanted Gas Collector", 0x70E8D0, 0, false, 0, 1, 1),
    EXCHANGER("thaumic_heat_exchanger", "Thaumic Heat Exchanger", 0xFF8040, 0, true, 0, 1, 1, "Steam", "Superheated"),
    DATA_BANK("crystal_data_bank", "Crystal Data Bank", 0xB060FF, 0, false, 0, 1, 1, "Store", "Forget"),
    PURIFIER("magical_purification_array", "Magical Purification Array", 0x60C0FF, 0, true, 0, .5, .8, "Grade 1", "Grade 2", "Grade 3", "Grade 4", "Grade 5", "Grade 6", "Grade 7", "Grade 8"),
    BEAM("celestial_beam_line", "Celestial Beam Line", 0xE0A0FF, 2, false, 4, .5, .8),
    COKERY("ember_cokery", "Ember Cokery", 0xF79840, 1, true, 2, .5, 0),
    BLOOM("firebrick_bloomery", "Firebrick Bloomery", 0xFF5B3D, 2, false, 2, .5, 0),
    INFERNAL("infernal_furnace", "Infernal Furnace", 0xFF8951, 0, true, 4, .4, .8),
    RETORT("arcane_coke_retort", "Arcane Coke Retort", 0xE39A49, 0, true, 16, .4, .75),
    ALLOY_CRUCIBLE("crucible_of_alloys", "Crucible of Alloys", 0xA683FF, 0, true, 4, .4, .8),
    TEMPEST("tempest_steam_turbine", "Tempest Steam Turbine", 0x65DEFF, 1, true, 0, 1, 0),
    STARFIRE("starfire_gas_turbine", "Starfire Gas Turbine", 0xCC84FF, 1, true, 0, 1, 0),
    PYRO("duskwood_pyrolyser", "Duskwood Pyrolyser", 0xFFAB58, 0, true, 4, .4, .8),
    OIL("aether_oil_cracker", "Aether Oil Cracker", 0xA788FF, 0, true, 4, .4, .8),
    RAIN("rainspire_coolant_tower", "Rainspire Coolant Tower", 0x75CEFF, 1, true, 0, 1, 0),
    LAPIDARY("lapidary_works", "Lapidary Works", 0xFFBD55, 0, true, 64, .2, .8,
        "Wash + heat", "Wash + spin", "Dry spin", "Wash + sift", "Bath + spin", "Bath + heat", "Hammer wash"),
    MILL("moonfall_mill", "Moonfall Mill", 0xA28BFF, 0, false, 1, .4, .8),
    FROTH("foamglass_cell", "Foamglass Cell", 0x67EBCD, 0, true, 1, .4, .8),
    FARM("arcane_farm", "Arcane Farm", 0x80D773, 0, true, 1, .4, .8, "Crop sticks", "Seed bed"),
    GREENHOUSE("arcane_greenhouse", "Arcane Greenhouse", 0x66FFDD, 0, true, 1, .3, .8, "Crop sticks", "Seed bed", "Garden", "Mixed garden"),
    ARBOR("verdant_arboretum", "Verdant Arboretum", 0xF9C460, 0, true, 1, .4, .8, "Timber", "With saplings"),
    COPIER("arcane_copier", "Arcane Copier", 0x81F2EF, 0, true, 4, .4, .7, "Element replication", "Carving"),
    PCB("runic_pcb_factory", "Runic PCB Factory", 0x86DFBA, 0, true, 1, .4, .8, "Normal traces", "Fine traces"),
    CIRCUIT_LINE("arcane_circuit_line", "Arcane Circuit Line", 0xA59AFF, 0, true, 1, .4, .8),
    RESEARCH("astral_research_station", "Astral Research Station", 0xAC9CFF, 0, false, 1, 1, .8),
    ASSEMBLY("arcane_assembly_line", "Arcane Assembly Line", 0x6CDFEB, 0, true, 4, .4, .8),
    COMPONENT("lumen_component_line", "Lumen Component Line", 0xFFB958, 0, true, 1, .4, .8),
    MOLECULAR("astral_pattern_loom", "Astral Pattern Loom", 0x74CFEF, 0, false, 1, .4, .8),
    SIPHON("astral_gas_siphon", "Astral Gas Siphon", 0x67EEFA, 0, true, 1, 1, 1),
    ELEVATOR("aether_elevator_relay", "Aether Elevator Relay", 0x84EFBF, 0, false, 1, 1, 1),
    FUSION("aether_fusion_ring", "Aether Fusion Ring", 0x7EE6FC, 1, true, 1, 1, 1),
    STAR_FORGE("stellar_fuel_chalice", "Stellar Fuel Chalice", 0xFF9642, 0, true, 1, 1, 1),
    HARMONY("aether_harmony_feeder", "Aether Harmony Feeder", 0x829FFF, 0, true, 1, 1, 1),
    COOLING("rime_condenser", "Rime Condenser", 0x86EDFF, 0, true, 1, 1, 1),
    EXTREME("emberfall_exchanger", "Emberfall Exchanger", 0xFF8345, 0, true, 1, 1, 1),
    THERMAL_BOILER("brimstone_boiler", "Brimstone Boiler", 0xFFC156, 1, true, 1, 1, 1),
    AIR_FILTER("zephyr_sanctum", "Zephyr Sanctum", 0x74E9D4, 1, false, 0, 1, 1),
    HP_TURBINE("gale_turbine", "Gale Turbine", 0x6BE8EF, 1, true, 0, 1, 0, "Tight", "Loose"),
    SC_TURBINE("sunspire_turbine", "Sunspire Turbine", 0xFF934C, 1, true, 0, 1, 0, "Tight", "Loose"),
    PLASMA_TURBINE("astral_turbine", "Astral Turbine", 0xC5ABFF, 1, true, 0, 1, 0, "Tight", "Loose"),
    LARGE_ENGINE("cinderheart_engine", "Cinderheart Engine", 0xFFA75B, 0, true, 0, 1, 0),
    EXTREME_ENGINE("wyrmheart_engine", "Wyrmheart Engine", 0xFF6D48, 0, true, 0, 1, 0),
    SEMI_BURNER("pitchfire_burner", "Pitchfire Burner", 0x83D8BB, 0, true, 0, 1, 0),
    LARGE_REACTOR("celestial_crucible", "Celestial Crucible", 0x67EAC8, 0, true, 0, 1, 0),
    NAQUADAH_REFINERY("astral_fractionator", "Astral Fractionator", 0xEFB563, 0, true, 2, .5, 1.0),
    BIO_CHAMBER("bloom_chamber", "Bloom Chamber", 0xE991C0, 0, false, 0, 1, 0),
    WINDMILL("gale_mill", "Gale Mill", 0x9BE7D0, 1, false, 0, 1, 0),
    PRECISE("prismatic_assembler", "Prismatic Assembler", 0x94D5FD, 0, true, 1, .4, .8, "Precision", "Assembler"),
    PILE("earthfire_retort", "Earthfire Retort", 0xF5A343, 0, false, 0, 1, 0),
    TRANSFORM("prism_inverter", "Prism Inverter", 0x88DBE1, 0, false, 1, .4, .8),
    FISHING("tideglass_fishery", "Tideglass Fishery", 0x53DFBD, 0, false, 1, .4, .8),
    DIGESTER("solstice_digester", "Solstice Digester", 0xFFBB6A, 0, true, 1, .4, .8),
    CHEMICAL("alembic_court", "Alembic Court", 0x71E7B5, 0, true, 1, .4, .8),
    BACKFILL("grout_spire", "Grout Spire", 0xFFC678, 0, true, 1, .4, .8, "Pit", "Dry pit", "Caves"),
    THERMAL_WELL("mantle_well", "Mantle Well", 0xE28751, 0, true, 1, .4, .8, "Steam", "Coolant"),
    MANUAL("runic_step_tower", "Runic Step Tower", 0xA77CFF, 0, false, 0, 1, 0, "Direct up", "Direct down"),
    OXIDE("aether_oxide_cell", "Aether Oxide Cell", 0x70E2C0, 0, true, 0, 1, 0),
    SOLAR_TOWER("heliostat_spire", "Heliostat Spire", 0xFFBD56, 0, true, 0, 1, 0),
    SPARGE("aether_sparge_tower", "Aether Sparge Tower", 0x7CDDE3, 0, true, 1, .4, .8),
    NUCLEAR_SALT("prismatic_salt_works", "Prismatic Salt Works", 0x8BD9F2, 0, true, 2, .2, .8),
    FUEL_PROCESSING("aether_fuel_refinery", "Aether Fuel Refinery", 0xB2E88E, 0, true, 1, .4, .8),
    LFTR("aether_salt_reactor", "Aether Salt Reactor", 0x7FEBD5, 0, true, 1, .4, .8),
    THORIUM("aether_thorium_reactor", "Aether Thorium Reactor", 0xED9D4E, 0, true, 1, .95, .95, "Heat", "Drain"),
    HTGR("aether_gas_reactor", "Aether Gas Reactor", 0x71DEF0, 0, true, 1, .95, .95, "Heat", "Drain"),
    XL_EXCHANGER("aether_cascade", "Aether Cascade", 0xF6B85E, 0, true, 1, 1, 1),
    XL_STEAM("tempest_choir", "Tempest Choir", 0x66D9FF, 1, true, 0, 1, 0, "Tight", "Loose"),
    XL_HP("gale_choir", "Gale Choir", 0x84E7E2, 1, true, 0, 1, 0, "Tight", "Loose"),
    XL_SC("sunspire_choir", "Sunspire Choir", 0xFFB44B, 1, true, 0, 1, 0, "Tight", "Loose"),
    XL_GAS("starfire_choir", "Starfire Choir", 0xCA92F4, 1, true, 0, 1, 0, "Tight", "Loose"),
    XL_PLASMA("astral_choir", "Astral Choir", 0xACAAFF, 1, true, 0, 1, 0, "Tight", "Loose"),
    LAPOTRONIC("aether_lapotronic_bank", "Aether Lapotronic Bank", 0x67C9F0, 0, false, 1, 1, 0, "Auto", "Store", "Supply"),
    ACTIVE_TRANSFORMER("aether_switchyard", "Aether Switchyard", 0xA6E2FF, 0, false, 1, 1, 0, "Both", "Left", "Right"),
    UNIVERSAL_ENGINE("trifold_engine", "Trifold Engine", 0xFFB653, 1, true, 0, 1, 0),
    ROCKETDYNE("comet_drive", "Comet Drive", 0x76E2F7, 1, true, 0, 1, 0),
    NEUTRAL_ENGINE("aether_caustic_engine", "Aether Caustic Engine", 0x8BE588, 1, true, 0, 1, 0, "50 mB", "200 mB", "800 mB", "3200 mB"),
    EXOTHERMIC_HEARTH("aether_ember_hearth", "Aether Ember Hearth", 0xFF8A42, 0, true, 1, .5, .9, "Dry", "Pyrotheum"),
    MICROWAVE_GRINDER("aether_ray_vault", "Aether Ray Vault", 0xFFB346, 0, false, 1, .4, .8),
    IMPLOSION("aether_implosion_press", "Aether Implosion Press", 0xC483FA, 2, false, 1, .5, .9),
    ELECTRIC_IMPLOSION("aether_containment_press", "Aether Containment Press", 0x57DEEF, 2, true, 1, .5, .9),
    ALGAE_POND("bloom_basin", "Bloom Basin", 0x71DE94, 0, false, 1, .4, .8),
    CULTURE_VAT("lumen_cistern", "Lumen Cistern", 0xFF7597, 0, true, 1, .4, .8),
    QUENCH("quench_foundry", "Quench Foundry", 0x68DFFA, 0, false, 1, .16666666666666666, .675),
    WAREHOUSE("parcel_loom", "Arcane Parcel Loom", 0xEEB758, 0, false, 1, .4, .8, "Pack", "Unpack"),
    ZYNGEN("aether_alloy_spire", "Aether Alloy Spire", 0xF58C38, 2, false, 1, .5, .9),
    VOID_MINER("astral_vein_loom", "Astral Vein Loom", 0x8BEAFF, 0, true, 1, .4, .8, "Allow", "Block", "Batch allow", "Batch block"),
    DEEP_RIG("aether_eternal_well", "Aether Eternal Well", 0x3ADFE7, 0, false, 1, .5, .9, "8x8", "4x4", "2x2", "1x1"),
    VACUUM("aether_retort", "Aether Retort", 0xFF8A39, 0, true, 1, .2, .9, "Vacuum furnace", "Dehydrate"),
    MASS_ARRAY("aether_matter_array", "Aether Matter Array", 0xDF76DE, 0, true, 1, .5, .72, "Fabricate", "Recycle"),
    ORRERY("aether_orrery", "Aether Orrery", 0x60EADB, 0, true, 8, .3, .85),
    NANO_FORGE("astral_nanoforge", "Astral Nanoforge", 0x68BBFF, 0, true, 1, .4, .8),
    MEGA_CRACKER("aether_cracking_cathedral", "Aether Cracking Cathedral", 0xFFB235, 0, true, 1, .5, .9),
    MEGA_ALLOY("skyfire_foundry", "Skyfire Foundry", 0xFFB649, 0, true, 1, .4, .8, "Pooled", "Rows", "Batch", "Row batch"),
    PROCESSION("astral_procession", "Astral Procession", 0x4CEDD6, 0, true, 16, .4, .8),
    PRISM("astral_prism", "Astral Prism", 0xAA8DFF, 0, true, 1, .5, .9, "Matter", "Liquefy"),
    SOLAR_FACTORY("aurora_atelier", "Aurora Atelier", 0xFFC971, 0, true, 1, .4, .8, "Pooled", "Banks", "Batch", "Bank batch"),
    WYRM("aether_wyrm_spire", "Aether Wyrm Spire", 0xDA98FF, 0, true, 1, .5, .9),
    SCRIPTORIUM("sable_scriptorium", "Sable Scriptorium", 0x5EEAD1, 0, false, 1, .4, .8),
    QUANTUM("astral_mnemonic_engine", "Astral Mnemonic Engine", 0x57EEE2, 0, false, 1, 1, .9),
    // 2.25.0: three halls, each in place of six or seven of GregTech's industrial machines
    METALWORKS("runic_metalworks", "Runic Metalworks", 0xFF9A3C, 2, true, 32, .16, .8, "Bend", "Lathe", "Draw wire", "Cut", "Press", "Hammer", "Macerate"),
    SEPARATORIUM("astral_separatorium", "Astral Separatorium", 0x5CE0FF, 2, true, 24, .12, .8, "Centrifuge", "Electrolyze", "Mix", "Bathe", "Wash", "Simple wash", "Autoclave",
        "Thermal spin"),
    MANUFACTORY("cinder_manufactory", "Cinder Manufactory", 0xFF7A3C, 2, true, 32, .16, .8, "Assemble", "Can", "Arc smelt", "Smelt", "Alloy", "Insulate"),
    ARENA("duskbell_arena", "Duskbell Arena", 0xC79BFF, 0, true, 1, .4, .8, "All drops", "No gear", "Infernal", "Altar"),
    DECAY("waning_vault", "Waning Vault", 0x9CF05A, 0, true, 1, 1, 1),
    PLASMA("astral_worldheart", "Astral Worldheart", 0xFF6AD5, 2, true, 1, .4, .8, "Mix plasma", "Forge", "Converge"),
    SMELTERY("thaumic_essentia_smeltery", "Thaumic Essentia Smeltery", 0xC58CFF, 0, true, 1, 1, 1),
    COLLIDER("celestial_collider", "Celestial Collider", 0x7CB8FF, 0, true, 1, 1, 1),
    CHIPWORKS("runelight_chipworks", "Runelight Chipworks", 0x8CFFC0, 1, true, 1, 1, 1),
    STILLPOINT("stillpoint_forge", "Stillpoint Forge", 0x9FDCFF, 1, true, 1, 1, 1),
    STARDOCK("starward_dock", "Starward Dock", 0x7FA8FF, 1, true, 1, 1, 1),
    DAYSTAR("daystar_array", "Daystar Array", 0xFFB347, 1, true, 0, 1, 0, "Front", "Wireless", "Recall"),
    ECLIPSE("eclipse_matrix", "Eclipse Matrix", 0xB06CFF, 1, true, 1, 1, 1, "Grow", "Power", "Empty"),
    // 2.26.0
    CROWN("empyrean_crown", "Empyrean Crown", 0xFFD36B, 1, true, 1, 1, 1),
    LEYHEART("leyheart", "Leyheart", 0xC58CFF, 1, false, 0, 1, 0, "Front", "Wireless"),
    STARWELL("starwell", "Starwell", 0x8FC4FF, 1, false, 0, 1, 0, "Front", "Wireless"),
    MAELSTROM("ember_maelstrom", "Ember Maelstrom", 0xFF7A28, 1, false, 0, 1, 0, "Front", "Wireless"),
    PILLAR("ascendant_pillar", "Ascendant Pillar", 0x7CF0E0, 1, false, 0, 1, 1),
    STARFALL("starfall_altar", "Starfall Altar", 0xFF9A3C, 1, true, 1, 1, 1),
    // 2.27.0
    EVERBLOOM("everbloom_conservatory", "Everbloom Conservatory", 0xFF8FC8, 1, true, 1, 1, 1),
    MOONSHADE("moonshade_distillery", "Moonshade Distillery", 0x9CF0B4, 1, true, 1, 1, 1),
    // 2.30.0
    LIBRARIUM("arcane_librarium", "Arcane Librarium", 0x4C7CFF, 1, true, 1, 1, 1, "Bind", "Exalt", "Write", "Unbind", "Enchant"),
    CHALICE("crimson_chalice", "Crimson Chalice", 0xFF3048, 1, true, 1, 1, 1, "Make", "Fill network"),
    // 2.31.0
    GROVE("manaspring_grove", "Manaspring Grove", 0x58E0FF, 1, true, 1, 1, 1, "Make", "Fill pools"),
    // 2.32.0
    OBSERVATORY("auric_observatory", "Auric Observatory", 0xFFC95A, 1, false, 1, 1, 1);

    /** The Cinder Manufactory's furnace. */
    static final int SMELT = 3;

    public static final GrandKind[] ALL = values();
    public static final int PAGE = 16, PAGES = (ALL.length + PAGE - 1) / PAGE;

    public final String id, title;
    public final int colour;
    public final GrandShape shape;
    private final int most;
    private final boolean wet;
    /** Recipes at once for each tier, LV being 2 of them; how long one takes and the EU a tick it uses, beside GregTech's. */
    final int each;
    final double time, power;
    private final String[] modes;

    GrandKind(String id, String title, int colour, int most, boolean wet, int each, double time, double power, String... modes) {
        this.id = id;
        this.title = title;
        this.colour = colour;
        this.most = most;
        this.wet = wet;
        this.each = each;
        this.time = time;
        this.power = power;
        this.modes = modes;
        shape = new GrandShape(GrandKilns.layout(id), id);
    }

    /** Null when there is none of that number. */
    public static GrandKind at(int page, int meta) {
        int n = page * PAGE + (meta & PAGE - 1);
        return n < ALL.length ? ALL[n] : null;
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
    public boolean wet() {
        return wet;
    }

    @Override
    public boolean makes() {
        return this == CRAFTER || this == COPIER || this == CHIPWORKS || this == STILLPOINT || this == STARDOCK || this == CROWN || this == MOONSHADE || this == LIBRARIUM || this == CHALICE || this == GROVE;
    }

    @Override
    public String[] modes() {
        return modes;
    }

    /** Opt-in settings only. Stored mode numbers of all base machines stay fixed. */
    boolean focus58(int mode) {
        return this == ENGRAVER && mode == 1 || this == POLARIZER && (mode == 2 || mode == 3);
    }

    int stock58(int mode) {
        return !focus58(mode) ? mode : this == ENGRAVER ? 0 : mode - 2;
    }

    public boolean thermal() {
        return this == PYRO || this == OIL || this == INFERNAL || this == RETORT || this == ALLOY_CRUCIBLE;
    }

    public boolean kiln() {
        return this == COKERY || this == BLOOM;
    }

    /** 2.26.0: the three that make EU of magic. */
    public boolean ley() {
        return this == LEYHEART || this == STARWELL || this == MAELSTROM;
    }

    /** What it does, for its tooltip and the guide. */
    public String tip() {
        switch (this) {
            case TEMPEST:
                return "Steam, one GT turbine rotor and an outlet for distilled water. HV core or better.";
            case STARFIRE:
                return "Feed GT gas fuel and a turbine rotor. HV core or better.";
            case COOLING:
                return "UV. Face a same-owner PCB controller eight blocks ahead. Cool with distilled water or Super Coolant.";
            case EXTREME:
                return "UV. Pipe in a supported hot fluid and distilled water. Separate the products and leave steam space.";
            case LARGE_ENGINE:
                return "EU from the diesel generator's fuels, with lubricant. Oxygen gives three times the EU for twice the fuel.";
            case EXTREME_ENGINE:
                return "EU from the best diesel fuels, with lubricant. Liquid oxygen gives three times the EU for twice the fuel.";
            case SEMI_BURNER:
                return "EU from creosote, biomass and other thick fuels, with lubricant. Oxygen gives three times the EU for twice the fuel.";
            case HP_TURBINE:
                return "EU from superheated steam, which leaves it as ordinary steam for a Tempest.";
            case SC_TURBINE:
                return "EU from supercritical steam, which leaves it as superheated steam for a Gale.";
            case PLASMA_TURBINE:
                return "EU from plasma, which leaves it as the cooled fluid.";
            case THERMAL_BOILER:
                return "EV+. Hot fluid and water to steam. A lava filter can recover metals. Keep all products clear.";
            case AIR_FILTER:
                return "Cleans the pollution out of 3 x 3 chunks and more. It needs a turbine rotor and muffler hatches in its slots.";
            case LARGE_REACTOR:
                return "EU from liquid naquadah fuels and liquid air.";
            case NAQUADAH_REFINERY:
                return "Refines the liquid naquadah fuels, Mk III to Mk VI.";
            case BIO_CHAMBER:
                return "Supports BIO recipes on a linked Runic PCB Factory. Same owner, height and facing.";
            case WINDMILL:
                return "Kinetic mill. Fit a wind rotor seven blocks up. Primary LV grinding result only.";
            case PRECISE:
                return "IV or higher. Match floor casings, precision units and tiered glass. Keep the trench clear.";
            case PILE:
                return "Use logs of any wood with no circuit. Reserve output space for every brittle charcoal block.";
            case TRANSFORM:
                return "LuV or higher. Fit thirty glass panels by hand. Clear the rear muffler.";
            case FISHING:
                return "40 water sources. Set 14 for fish, 15 for junk or 16 for treasure.";
            case DIGESTER:
                return "IV or higher. Fit 16 matching coils. Keep the centre clear and drain both products.";
            case CHEMICAL:
                return "MV or higher. Feed eight slots and load the catalyst in slot nine. Set the circuit dial.";
            case BACKFILL:
                return "MV or higher. Pipe in molten concrete: it fills what is open below, 16 blocks each way.";
            case MANUAL:
                return "Two to eight winding floors. Match the rear inlet and roof outlet to the tier gap.";
            case SOLAR_TOWER:
                return "Convert cold solar salt under open sky. Form complete reflector rings around the tower.";
            case SPARGE:
                return "Bubble gas through reactor salt. Leave six central spaces open and drain seven fluids.";
            case NUCLEAR_SALT:
                return "Separate reactor salts in bulk without filled cells. Keep both top flues clear.";
            case FUEL_PROCESSING:
                return "Blend two to four fluid feeds into reactor fuel. Keep the exhaust clear.";
            case LFTR:
                return "Heat liquid fuel and dispatch EU out the front. Leave all four flues clear.";
            case THORIUM:
                return "Transfer heat into coolant and recover spent pellets. Use Drain to empty the reservoir.";
            case HTGR:
                return "Hold fuel and helium in a gas reactor. Keep coolant and water lines separate.";
            case XL_EXCHANGER:
                return "Recover coolant and choose steam automatically with the circuit threshold.";
            case XL_STEAM:
                return "Match twelve genuine rotors. Keep the return path and rated output clear.";
            case XL_HP:
                return "Match twelve genuine rotors. Keep the return path and rated output clear.";
            case XL_SC:
                return "Match twelve genuine rotors. Keep the return path and rated output clear.";
            case XL_GAS:
                return "Match twelve genuine rotors. Leave air above the four roof outlets.";
            case XL_PLASMA:
                return "Match twelve genuine rotors. Keep the return path and rated output clear.";
            case LAPOTRONIC:
                return "Stores EU on one to five cell layers. Output is at the front.";
            case ACTIVE_TRANSFORMER:
                return "One rear feed, two independent voltages. Fill above half first.";
            case UNIVERSAL_ENGINE:
                return "Feed fuel and combustion promoter separately. Clear the rear flue.";
            case ROCKETDYNE:
                return "Clear all twelve side intakes and the rear exhaust before ignition.";
            case NEUTRAL_ENGINE:
                return "Feed acid, clear residue and match the dynamo grade. Watch the dose.";
            case EXOTHERMIC_HEARTH:
                return "Use matching coils, heat-rated glass and an open top flue. Dry works without Pyrotheum.";
            case MICROWAVE_GRINDER:
                return "Leave the centre clear. Use slots 1 to 7 for safe loads, 8 and 9 for the casings.";
            case IMPLOSION:
                return "Keep the centre hollow and the flue clear. Retain the steel casing stack in slot 9.";
            case ELECTRIC_IMPLOSION:
                return "Use a UEV or higher core and 24 matching containment blocks. Check the barrel and service stack.";
            case ALGAE_POND:
                return "Fill both inner layers with source water. Keep fittings in slots 5 to 9.";
            case CULTURE_VAT:
                return "Slot 5 holds the exact special item. Aim for a half-full outlet. Keep fittings in slots 6 to 9.";
            case QUENCH:
                return "Set program 1 for cobble or 2 for stone. Check slots 7 to 9 and the roof vent.";
            case WAREHOUSE:
                return "Clear the top vent. Feed slots 1 to 4. Keep depot fittings in 5 to 9.";
            case ZYNGEN:
                return "Keep one recipe in each bank. Slot 9 holds 16 matching heating coils.";
            case VOID_MINER:
                return "Start in Block with slots 1 to 4 empty. Check local ores and LuV hardware in 5 to 9.";
            case DEEP_RIG:
                return "Survey beneath the controller. Keep the drilling stock in slots 1 to 5.";
            case VACUUM:
                return "Clear the flue. Fit ten Vacuum Casings, 24 coils and a matching energy hatch in tray 2.";
            case MASS_ARRAY:
                return "Fit 41 casings, 24 containment and nine generation coils in 7-9. Recycle consumes items.";
            case ORRERY:
                return "UV+. Circuit 1-8 left, 9-16 right. Keep 60 confinement shells in each last square.";
            case NANO_FORGE:
                return "UEV+. Keep seven shaft cells clear. Tray 2 takes two barrels, gearboxes, socket and two matched energy hatches.";
            case MEGA_CRACKER:
                return "LuV+. Keep the catalyst apart from the feed. Use matching glass and all 80 coils.";
            case MEGA_ALLOY:
                return "UV+. Two matched hatches, three packed barrels and 56 loose coils in tray 2. Clear vent.";
            case PROCESSION:
                return "LuV+. Load the research socket, eight matched hatches and sixteen ordered inputs.";
            case PRISM:
                return "UV+. Five hardware barrels, a retained catalyst and optional focus plasma. Allow room for every result.";
            case SOLAR_FACTORY:
                return "HV+. Match three stock barrels to the factory mark. Fit two energy hatches. No daylight required.";
            case WYRM:
                return "UV+. Retain the recipe schematic and the two tiers of fusion hardware. Keep liquids separate.";
            case QUANTUM:
                return "ZPM+. The circuits of a computer rack, in stacks. Its computation goes to your team.";
            case DECAY:
                return "EV+. Dusts that decay, whole loads in seconds. Alpha decay leaves helium.";
            case SMELTERY:
                return "HV+. Whole loads of items and fluids into essentia, whatever they are. No aura node.";
            case CROWN:
                return "UMV+. Put a metal or a cell of a fluid under Make. Offer it what a Forge of the Gods asks for, and it ascends.";
            case LEYHEART:
                return "HV+. Drinks essentia of any kind and makes EU. Power to the front, from LuV to your wireless network.";
            case STARWELL:
                return "HV+. Makes EU from starlight under an open sky, for nothing. Half as much by day, half as much in rain.";
            case MAELSTROM:
                return "HV+. Burns embers, shards, wisp essence and magic fuels. After five minutes it gets twice the EU from each.";
            case PILLAR:
                return "UV+. Step into the light: it carries you up and opens the map of worlds.";
            case EVERBLOOM:
                return "MV+. Six beds. A stack of 64 analyzed seeds fills them; up to six strains share them. Water, and any fertilizer.";
            case LIBRARIUM:
                return "HV+. Read an enchanted book into it once. Then put it under Make, and it writes that on whatever you put in.";
            case CHALICE:
                return "MV+. Every blood altar tier and the Ritual of Binding. Put the item under Make.";
            case OBSERVATORY:
                return "HV+. Put in aura nodes in jars. Their vis goes to wands, vis relays and, by tag, to your machines. Sky: feed and join them.";
            case GROVE:
                return "MV+. Feed it food and fuel: it makes mana. Put what you want from Botania under Make.";
            case MOONSHADE:
                return "MV+. All the pack's alchemy: put the brew under Make. It warms while it keeps making the same thing, and a full moon doubles that.";
            case STARFALL:
                return "IV+. Put in the focus of a meteor. It takes life essence and gives all of the meteor as ore.";
            case ECLIPSE:
                return "UIV+. Grows antimatter from protomatter and turns it into EU for your wireless network.";
            case DAYSTAR:
                return "UEV+. Dyson Swarm Modules and Gelid Cryotheum. Power to the front or to your wireless network.";
            case STARDOCK:
                return "UV+. Put a space part, a fluid cell or an ore under Make: it builds, pumps or sends drones.";
            case STILLPOINT:
                return "UMV+. Put the item under Make. Its nanites are its speed and are not used up.";
            case CHIPWORKS:
                return "UHV+. Put the circuit under Make. Parts wait in drawers inside.";
            case COLLIDER:
                return "UV+. Crafts with particles it makes itself. A stack of each detector casing opens more kinds.";
            case PLASMA:
                return "UIV+. Mixes plasma and forges with it. 16 heating coils in the middle tray to forge.";
            case ARENA:
                return "EV+. Powered Spawners and a weapon. Whole rounds of kills, and no mob in the world.";
            case SCRIPTORIUM:
                return "MV+. Unfinished research notes, and nodes in jars. The nodes are used up.";
            case OXIDE:
                return "Fit an electrolyte and maintenance hatch. Feed oxygen and fuel gas for EU, then steam.";
            case THERMAL_WELL:
                return "Superheated steam from distilled water, with the heat of the bedrock. Needs mining pipes once.";
            case HARMONY:
                return "Face the idle Eye. Supply plain hydrogen and helium through separate tanks.";
            case STAR_FORGE:
                return "Align with your formed Forge. Feed its selected stellar fuel into the Chalice.";
            case FUSION:
                return "Match the rings, controller and core grade. Fit powered hatches and charge ignition first.";
            case ELEVATOR:
                return "Face your elevator controller 24 blocks away, level with the relay. Use an IV or better core.";
            case SIPHON:
                return "Use in orbit around a gas giant. Set depth 1-4 and supply 64 mining pipes per level.";
            case COMPONENT:
                return "Install the inner stack. Check casing grade and the numbered program.";
            case MOLECULAR:
                return "Connect an owned ME Interface. Order the crafting pattern from your network.";
            case RESEARCH:
                return "One research sample in 1, blank data stick in 2. Keep team computation online.";
            case ASSEMBLY:
                return "Feed ordered parts with a recorded stick in 9 or use your team's data bank.";
            case PCB:
                return "Fit the photolithography tray and rated glass. Select a valid board circuit.";
            case CIRCUIT_LINE:
                return "Fit the assembly tray and EV or better glass. Imprint in input 9. Supply parts in order.";
            case COPIER:
                return "EV+. Elemental scan orb and UU-Matter, or a carving input with a ghost target or circuit.";
            case FARM:
                return "MV+. Plant the 5x5 court or select Seed bed with an analyzed CropsNH seed and its support.";
            case GREENHOUSE:
                return "EV+ sticks, Seed bed or Garden. IV+ Mixed garden for two or more plain crops.";
            case ARBOR:
                return "EV+. Keep one registered sapling. Supply bone meal and 1000 mB water per cycle.";
            case LAPIDARY:
                return "EV+. One ore stack and process fluids. Select a route. Keep the byproduct slots clear.";
            case MILL:
                return "EV+. Install one grinding ball and choose its milling circuit.";
            case FROTH:
                return "EV+. The first paid batch binds this cell to a milled material.";
            case PYRO:
                return "MV+. 12 heating coils. Set the circuit and collect charcoal and wood gases.";
            case OIL:
                return "HV+. 16 coils. Feed oil fractions and the gas required by the cracking recipe.";
            case RAIN:
                return "Condense 160 ordinary steam to one distilled water. No EU. HV+.";
            case INFERNAL:
                return "Electric blast recipes. Keep 16 identical heating coils in one input slot.";
            case RETORT:
                return "Industrial coke recipes. Keep 8 identical heating coils in one input slot.";
            case ALLOY_CRUCIBLE:
                return "Molten alloy recipes. Containment coils are built into the controller.";
            case COKERY:
                return "Bakes coal and wood. Keep a creosote outlet free.";
            case BLOOM:
                return "Makes steel with the bricked blast furnace recipes. Keep its centre shaft clear.";
            case METALWORKS:
                return "GregTech's bender, lathe, wiremill, cutter, forming press, hammer and macerator recipes.";
            case SEPARATORIUM:
                return "GregTech's centrifuge, electrolyzer, mixer, chemical bath, washer, autoclave and thermal centrifuge recipes.";
            case MANUFACTORY:
                return "GregTech's assembler, canner, arc furnace, furnace, alloy smelter and cable recipes.";
            case SIFTER:
                return "GregTech's sifter recipes, by the stack.";
            case DISSECTOR:
                return "GregTech's extractor recipes; and its unpackager's: takes crates and packs apart.";
            case BREWERY:
                return "GregTech's brewing, fermenting and fluid heating recipes.";
            case SHAPER:
                return "GregTech's extruder and fluid extractor recipes.";
            case POLARIZER:
                return "Polarize or Separate. Field modes reserve inputs 6–9 for glass, housing, magnet and Exhibitor.";
            case ENGRAVER:
                return "Engrave normally. Focus reserves inputs 6–9 for plate, glass, laser source and Engraver.";
            case FRACTIONATOR:
                return "GregTech's distillation tower and distillery recipes.";
            case CRYO:
                return "GregTech's vacuum freezer recipes.";
            case SOLIDIFIER:
                return "GregTech's fluid solidifier recipes: casts molten metal.";
            case CRAFTER:
                return "Crafts what you set, up to hundreds at a time.";
            case SCANNER:
                return "GregTech's scanner: elements, data orbs, bees, plants and maps.";
            case DISSOLVER:
                return "GregTech's dissolution tank recipes.";
            case CYCLOTRON:
                return "GregTech's cyclotron recipes.";
            case ACTIVATOR:
                return "GregTech's neutron activator recipes.";
            case CONDENSER:
                return "GregTech's neutronium compressor recipes, singularities among them; and its compressor's.";
            case BASIN:
                return "GregTech's large chemical reactor recipes; and grade 4 purified water.";
            case CLEANROOM:
                return "Machines near it work as if in a cleanroom: no walls, no filters, no waiting.";
            case ORE_RIG:
                return "Mines every ore below it, chunk by chunk, crushed three times.";
            case FLUID_RIG:
                return "Pumps the oil and gas under the chunks around it.";
            case COLLECTOR:
                return "Takes air in: Nether and toxic air too, where there is some.";
            case EXCHANGER:
                return "Lava and hot coolants to steam, on no EU. It never explodes.";
            case DATA_BANK:
                return "Keeps assembly line data and sends it to all your wireless data hatches.";
            case PURIFIER:
                return "Purified water, grades 1 to 8, without the riddles: a batch never fails.";
            default:
                return "GregTech's target chamber recipes: makes the beam itself.";
        }
    }

    /** It runs recipes, more at once with each core; the rest work in their own way. */
    public boolean batches() {
        return each > 0;
    }
}
