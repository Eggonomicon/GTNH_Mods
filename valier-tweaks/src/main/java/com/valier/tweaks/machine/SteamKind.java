package com.valier.tweaks.machine;

/** 2.19.0: the steam machines, in the order of their block's metadata (never change it). */
public enum SteamKind {

    SQUASHER("runic_squasher", "Runic Squasher", "Compressor", 0xB050FF),
    MACERATOR("arcane_macerator", "Arcane Macerator", "Macerator", 0xD060FF),
    WASHER("alchemical_washer", "Alchemical Washer", "Ore Washing Plant", 0x40A8FF, "Ore washing", "Simple washing"),
    SEPARATOR("arcane_separator", "Arcane Separator", "Centrifuge", 0x9A60FF),
    HAMMER("runic_hammer", "Runic Forge Hammer", "Forge Hammer", 0xC070FF),
    FUSER("alloy_fuser", "Arcane Alloy Fuser", "Alloy Smelter", 0xFF9A30),
    FURNACE("arcane_furnace", "Arcane Furnace", "Furnace", 0xFF7020, "Smelt", "Smoke", "Blast"),
    MIXER("arcane_mixer", "Arcane Mixer", "Mixer", 0xE050E0),
    WATER_PUMP("arcane_water_pump", "Arcane Water Pump", "Water Pump", 0x52D9FB);

    public static final SteamKind[] ALL = values();

    public final String id, title, does;
    public final int colour;
    /** Sets of recipes it can be switched between; none: it has one. */
    public final String[] modes;

    SteamKind(String id, String title, String does, int colour, String... modes) {
        this.id = id;
        this.title = title;
        this.does = does;
        this.colour = colour;
        this.modes = modes;
    }

    /** Its recipes take several different items, so one item may not fill every slot. */
    public boolean mixes() {
        return this == FUSER || this == MIXER;
    }

    /** Fluids are part of its recipes. */
    public boolean wet() {
        return this == WASHER || this == SEPARATOR || this == MIXER;
    }

    public static SteamKind of(int meta) {
        return ALL[Math.max(0, Math.min(ALL.length - 1, meta))];
    }
}
