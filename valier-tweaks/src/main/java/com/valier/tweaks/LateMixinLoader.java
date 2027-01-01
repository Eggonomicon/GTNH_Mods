package com.valier.tweaks;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

/**
 * The boiler ash mixins and the XP crafter tank mixin ({@code mixins.valiertweaks.json}), only when GregTech is there
 * to change, and the real-terrain hook in Personal Space's world provider (2.3.7), only with Personal Space and RWG2.
 */
@LateMixin
public class LateMixinLoader implements ILateMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins.valiertweaks.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedMods) {
        List<String> mixins = new java.util.ArrayList<>();
        if (loadedMods.contains("gregtech")) mixins.addAll(Arrays.asList("MixinBoilerBronze", "MixinAdvancedBoiler", "MixinBasicTank"));
        if (loadedMods.contains("personalspace") && loadedMods.contains("rwg2")) mixins.add("MixinPersonalWorldProvider");
        if (loadedMods.contains("Thaumcraft")) mixins.addAll(Arrays.asList("MixinTileAlchemyFurnace", "MixinThaumcraftCraftingManager")); // 2.8.0: the Aspect Prism
        if (loadedMods.contains("Thaumcraft")) mixins.add("MixinTileArcaneLamp"); // 2.13.2: lamps don't load chunks
        if (loadedMods.contains("GalacticraftCore")) mixins.add("MixinWorldProviderMoon"); // 2.6.0: Moon biomes
        if (loadedMods.contains("GalacticraftMars")) mixins.add("MixinWorldProviderMars"); // 2.9.0: Mars, Phobos and Deimos biomes
        if (loadedMods.contains("GalacticraftMars") && loadedMods.contains("GalaxySpace")) mixins.addAll(Arrays.asList("MixinWorldProviderPhobos", "MixinWorldProviderDeimos",
            "MixinWorldProviderCeres", "MixinWorldProviderEuropa", "MixinWorldProviderGanymede", "MixinWorldProviderCallisto")); // 2.10.0: band I
        if (loadedMods.contains("GalacticraftMars") && loadedMods.contains("gregtech")) mixins.add("MixinWorldProviderRoss128b"); // 2.10.0, BartWorks' (in GT)
        if (loadedMods.contains("GalacticraftMars")) mixins.add("MixinWorldProviderAsteroids"); // 2.10.0: asteroid kinds
        if (loadedMods.contains("GalacticraftMars") && loadedMods.contains("GalaxySpace")) mixins.addAll(Arrays.asList("MixinWorldProviderIo", "MixinWorldProviderMercury",
            "MixinWorldProviderVenus", "MixinWorldProviderEnceladus", "MixinWorldProviderTitan", "MixinWorldProviderOberon", "MixinWorldProviderMiranda",
            "MixinWorldProviderProteus", "MixinWorldProviderTriton")); // 2.11.0: band II
        if (loadedMods.contains("GalacticraftMars") && loadedMods.contains("gregtech")) mixins.add("MixinWorldProviderRoss128ba"); // 2.11.0, BartWorks' (in GT)
        if (loadedMods.contains("GalacticraftMars") && loadedMods.contains("GalaxySpace")) mixins.addAll(Arrays.asList("MixinWorldProviderMakemake", "MixinWorldProviderPluto",
            "MixinWorldProviderHaumea", "MixinWorldProviderACentauri", "MixinWorldProviderBarnardaE", "MixinWorldProviderBarnardaF", "MixinWorldProviderVegaB",
            "MixinWorldProviderTCetiE")); // 2.12.0: band III
        if (loadedMods.contains("GalacticraftAmunRa")) mixins.addAll(Arrays.asList("MixinWorldProviderNeper", "MixinWorldProviderMaahes",
            "MixinWorldProviderAnubis", "MixinWorldProviderHorus", "MixinWorldProviderSeth")); // 2.13.0: Amun-Ra
        if (loadedMods.contains("ThaumicHorizons") && loadedMods.contains("GalacticraftCore")) { // 2.7.0: space infusions
            mixins.add("MixinGCPlayerHandlerThermal");
            if (loadedMods.contains("GalaxySpace")) mixins.add("MixinGSEventHandler");
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side().isClient()) mixins.add("MixinGuiVat");
        }
        if (loadedMods.contains("hodgepodge") && cpw.mods.fml.relauncher.FMLLaunchHandler.side().isServer()) mixins.add("MixinPlayerManager"); // 2.25.0: land comes in without a hitch
        if (loadedMods.contains("TConstruct")) { // 2.32.2: crafting stations see the Arcane Compressed Chest
            mixins.addAll(Arrays.asList("MixinCraftingStationLogic", "MixinCraftingStationContainer"));
            if (loadedMods.contains("bogosorter")) mixins.addAll(Arrays.asList("MixinSortHandler", "MixinShortcutHandler"));
        }
        return mixins;
    }
}
