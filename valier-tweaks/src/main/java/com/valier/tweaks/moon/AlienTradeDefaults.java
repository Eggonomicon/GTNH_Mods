package com.valier.tweaks.moon;

/** 2.8.0: the default {@code moonTrades} lines (see {@link AlienTrades}); about what making each would cost. */
public final class AlienTradeDefaults {

    private AlienTradeDefaults() {}

    public static final String[] LINES = {
        // Outfitter: space gear (nothing above the Moon's tier, no schematics)
        "outfitter|GalacticraftCore:item.oxygenMask|1|8|raw",
        "outfitter|GalacticraftCore:item.oxygenGear|1|12|raw",
        "outfitter|GalacticraftCore:item.oxygenTankLightFull|1|8|raw",
        "outfitter|GalacticraftCore:item.oxygenTankMedFull|1|16|raw",
        "outfitter|GalacticraftMars:item.thermalPadding:0|1|12|raw",
        "outfitter|GalacticraftMars:item.thermalPadding:1|1|16|raw",
        "outfitter|GalacticraftMars:item.thermalPadding:2|1|14|raw",
        "outfitter|GalacticraftMars:item.thermalPadding:3|1|10|raw",
        "outfitter|GalacticraftCore:item.parachute|1|6|raw",
        "outfitter|GalacticraftCore:item.sensorGlasses|1|4|ingot",
        "outfitter|GalacticraftCore:item.basicItem:19|1|6|ingot",
        "outfitter|GalacticraftCore:item.fuelCanisterPartial:1001|2|4|raw",
        // Prospector: Moon resources (ores only as crushed ore or dust)
        "prospector|GalacticraftCore:tile.moonBlock:4|16|2|raw",
        "prospector|GalacticraftCore:tile.moonBlock:5|16|2|raw",
        "prospector|GalacticraftCore:tile.moonBlock:3|16|2|raw",
        "prospector|GalacticraftCore:item.cheeseCurd|4|2|raw",
        "prospector|ore:gemSapphire|1|4|raw",
        "prospector|ore:crushedIlmenite|4|6|raw",
        "prospector|ore:crushedBauxite|4|5|raw",
        "prospector|ore:crushedCassiterite|4|4|raw",
        "prospector|ore:dustIlmenite|2|4|raw",
        "prospector|ore:dustBauxite|2|3|raw",
        "prospector|ore:cellHelium_3|1|8|raw",
        // Gardener: the living Moon's flora
        "gardener|valiertweaks:silverwood_sapling|1|4|raw",
        "gardener|valiertweaks:silverwood_log|4|3|raw",
        "gardener|valiertweaks:glowcap_cap|2|3|raw",
        "gardener|valiertweaks:starbloom|2|2|raw",
        "gardener|valiertweaks:lunar_moss|8|2|raw",
        "gardener|valiertweaks:alien_fern|4|1|raw",
        "gardener|valiertweaks:glow_vine|4|2|raw",
        "gardener|valiertweaks:starglass|4|4|raw",
        "gardener|valiertweaks:impact_glass|8|3|raw" };
}
