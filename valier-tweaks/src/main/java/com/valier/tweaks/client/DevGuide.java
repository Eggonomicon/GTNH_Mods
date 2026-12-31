package com.valier.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * 2.20.0: {@code -PvalierDevClient=guide}: opens the guide's pages about our machines (GuideNH, which dependencies.gradle
 * adds), a screenshot of each in run/client/screenshots, then quits.
 */
public final class DevGuide {

    static final boolean ENABLED = "guide".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    /** Pages, some scrolled down so far. */
    private static final String[] PAGE = System.getenv("VALIER_PAGES") != null ? System.getenv("VALIER_PAGES").split(";") : new String[] { "arcane_boiler", "arcane_boiler#60", "arcane_boiler#250", "arcane_boiler#440", "arcane_boiler#700", "arcane_macerator", "arcane_macerator#1000",
        "blocks#120", "single_blocks#160", "single_blocks#420", "voltage_cores", "voltage_cores#250", "index", "grand", "grand#400", "grand_blocks", "grand_hatches",
        "runic_cryogenic_condenser", "runic_cryogenic_condenser#300", "runic_cryogenic_condenser#700", "celestial_beam_line", "thaumic_ore_drilling_rig", "arcane_cleanroom", "early_processing", "early_processing#300", "kilns", "kilns#300", "high_heat", "high_heat#300", "ember_cokery",
        "firebrick_bloomery", "infernal_furnace", "infernal_furnace#300", "arcane_coke_retort", "crucible_of_alloys", "arcane_water_pump", "arcane_skywell",
        "tempest_steam_turbine", "arcane_farm", "arcane_farm#500", "runic_pcb_factory#300", "arcane_assembly_line", "arcane_assembly_line#500", "lumen_component_line#350", "astral_gas_siphon", "aether_fusion_ring", "aether_fusion_ring#300", "aether_fusion_ring#750", "aether_harmony_feeder", "farms", "circuits", "research", "solar",
        "thermal", "routing", "emberfall_exchanger", "geothermal", "fuels", "finishing", "isotopes", "brimstone_boiler", "brimstone_boiler#300", "air", "engraving", "turbines", "engines", "reactor_grades", "survey", "large_reactor", "zephyr_sanctum", "gale_turbine", "cinderheart_engine",
        "tesseract", "tesseract#300", "runic_laser_engraver#500", "runic_polarizer#500", "circuits", "circuits#300", "circuits#600",
        "locker", "transfer", "transfer#300", "backfill", "backfill#300", "spending_coins",
        "spending_coins#300", "conversion", "chemical", "aether_elevator_relay", "aether_oil_cracker", "alchemical_dissection_apparatus",
        "alchemical_dissolution_tank", "alchemical_washer", "alembic_court", "alembic_court#300", "alloy_fuser", "arcane_circuit_line",
        "arcane_copier", "arcane_fluid_drilling_station", "arcane_furnace", "arcane_greenhouse", "arcane_mixer", "arcane_molecular_assembler",
        "arcane_neutralization_basin", "arcane_particle_cyclotron", "arcane_separator", "arcane_vacuum_sifter", "astral_fractionator", "astral_material_scanner",
        "astral_pattern_loom", "astral_research_station", "astral_turbine", "bio", "bloom_chamber", "celestial_crucible",
        "charcoal", "components", "crystal_data_bank", "culinary", "digester", "duskwood_pyrolyser",
        "earthfire_retort", "elevator", "enchanted_brewery", "enchanted_gas_collector", "fishing", "foamglass_cell",
        "fusion", "gale_mill", "genetics", "grid", "grout_spire", "grout_spire#300",
        "harmony", "lapidary_works", "magic", "magical_fluid_shaper", "magical_purification_array", "mass",
        "moonfall_mill", "oil", "orbit", "ore", "pitchfire_burner", "power",
        "precision", "prism_inverter", "prismatic_assembler", "prismatic_fractionator", "rainspire_coolant_tower", "refinery",
        "rime_condenser", "runic_hammer", "runic_laser_engraver", "runic_polarizer", "runic_squasher", "signals",
        "solstice_digester", "starfire_gas_turbine", "starforge", "stellar_fuel_chalice", "stellar_neutron_activator",
        "storm", "sunspire_turbine", "thaumic_heat_exchanger", "thaumic_solidification_chamber", "tideglass_fishery", "transform",
        "verdant_arboretum", "void_matter_condenser", "void_matter_condenser#300", "wind", "wyrmheart_engine",
        "runic_step_tower", "aether_oxide_cell", "salt_processing", "heliostat_spire", "heliostat_spire#400", "aether_sparge_tower", "prismatic_salt_works", "prismatic_salt_works#400", "aether_fuel_refinery", "aether_salt_reactor", "aether_thorium_reactor", "aether_thorium_reactor#400", "aether_gas_reactor", "aether_gas_reactor#300", "aether_cascade", "tempest_choir", "gale_choir", "sunspire_choir", "starfire_choir", "starfire_choir#300", "astral_choir", "aether_lapotronic_bank", "aether_switchyard", "aether_switchyard#300", "trifold_engine", "comet_drive", "aether_caustic_engine", "aether_caustic_engine#300", "aether_ember_hearth", "aether_ember_hearth#300", "aether_ray_vault", "aether_implosion_press", "aether_containment_press", "aether_containment_press#300", "bloom_basin", "lumen_cistern", "quench_foundry", "parcel_loom", "aether_alloy_spire", "astral_vein_loom", "aether_eternal_well", "aether_eternal_well#300", "aether_retort", "aether_matter_array", "aether_orrery", "astral_nanoforge", "astral_nanoforge#300", "aether_cracking_cathedral", "skyfire_foundry", "astral_procession", "astral_prism", "aurora_atelier", "aether_wyrm_spire", "aether_wyrm_spire#300", "aether_retort#520", "aether_switchyard#520",
        "sable_scriptorium", "sable_scriptorium#300", "sable_scriptorium#620", "astral_mnemonic_engine", "astral_mnemonic_engine#300", "astral_mnemonic_engine#620", "runic_metalworks", "runic_metalworks#300", "runic_metalworks#620", "astral_separatorium", "astral_separatorium#300", "astral_separatorium#620", "cinder_manufactory", "cinder_manufactory#300", "cinder_manufactory#620", "duskbell_arena", "duskbell_arena#300", "duskbell_arena#620", "waning_vault", "waning_vault#300", "waning_vault#620", "astral_worldheart", "astral_worldheart#300", "astral_worldheart#620", "aether_fusion_ring#300", "grand_hatches", "celestial_collider", "celestial_collider#300", "celestial_collider#620", "runelight_chipworks", "runelight_chipworks#300", "runelight_chipworks#620", "starward_dock", "starward_dock#300", "starward_dock#620", "daystar_array", "daystar_array#300", "daystar_array#620", "eclipse_matrix", "eclipse_matrix#300", "eclipse_matrix#620", "empyrean_crown", "empyrean_crown#300", "empyrean_crown#620", "leyheart", "leyheart#300", "leyheart#620", "starwell", "starwell#300", "starwell#620", "ember_maelstrom", "ember_maelstrom#300", "ember_maelstrom#620", "ascendant_pillar", "ascendant_pillar#300", "ascendant_pillar#620", "starfall_altar", "starfall_altar#300", "starfall_altar#620", "everbloom_conservatory", "everbloom_conservatory#300", "everbloom_conservatory#620", "moonshade_distillery", "moonshade_distillery#300", "moonshade_distillery#620", "stillpoint_forge", "stillpoint_forge#300", "stillpoint_forge#620", "thaumic_essentia_smeltery", "thaumic_essentia_smeltery#300", "thaumic_essentia_smeltery#620", "nightward", "nightward#300", "loot_spawner", "loot_spawner#300", "arcane_boiler", "waning_vault", "arcane_water_pump",
        "arcane_bender", "arcane_bender#300", "arcane_chemical_reactor", "arcane_chemical_reactor#300", "arcane_transformer", "arcane_rock_breaker", "arcane_infuser", "arcane_packaging_unit#300", "single_blocks#300", "single_blocks#600", "arcane_chest", "loot_spawner#300", "menus" };
    /** VALIER_GUIDE_FROM: a page to begin with, to look at the newest ones only. */
    private static final int FROM = Math.max(0, java.util.Arrays.asList(PAGE)
        .indexOf(System.getenv("VALIER_GUIDE_FROM")));

    private int wait, shot = FROM - 1;
    private boolean open;

    static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new DevGuide());
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            if (mc.currentScreen instanceof GuiMainMenu && ++wait == 20) {
                WorldSettings s = new WorldSettings(1, WorldSettings.GameType.CREATIVE, false, false, WorldType.FLAT);
                s.enableCommands();
                mc.launchIntegratedServer("valier-devguide", "valier-devguide", s);
                wait = 0;
            }
            return;
        }
        wait++;
        if (!open && wait < 160) return; // the guide reads the structures in the background first
        if (open && wait == 30 && PAGE[shot].indexOf('#') > 0) for (String f : new String[] { "scrollY", "visualScrollY" }) try {
            java.lang.reflect.Field at = mc.currentScreen.getClass()
                .getDeclaredField(f);
            at.setAccessible(true);
            int to = Integer.parseInt(PAGE[shot].substring(PAGE[shot].indexOf('#') + 1));
            if (at.getType() == int.class) at.setInt(mc.currentScreen, to);
            else at.setFloat(mc.currentScreen, to);
        } catch (ReflectiveOperationException e) {
            ValierTweaks.LOG.error("[DevGuide] can't scroll", e);
        }
        if (open && wait == 50) {
            ScreenShotHelper.saveScreenshot(mc.mcDataDir, "valier-guide-" + PAGE[shot].replace('#', '-') + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
            ValierTweaks.LOG.info("[DevGuide] screenshot {}", PAGE[shot]);
        }
        if (open && wait < 55) return;
        wait = 0;
        open = true;
        if (++shot >= PAGE.length) {
            mc.shutdown();
            return;
        }
        try {
            Class<?> anchor = Class.forName("com.hfstudio.guidenh.guide.PageAnchor");
            String[] at = PAGE[shot].split("#");
            Object page = anchor.getConstructor(ResourceLocation.class, String.class)
                .newInstance(new ResourceLocation(ValierTweaks.MODID, at[0] + ".md"), null);
            Class.forName("com.hfstudio.guidenh.guide.internal.GuideScreen")
                .getMethod("open", ResourceLocation.class, anchor)
                .invoke(null, new ResourceLocation(ValierTweaks.MODID, "guidenh"), page);
        } catch (ReflectiveOperationException e) {
            ValierTweaks.LOG.error("[DevGuide] no guide", e);
            mc.shutdown();
        }
    }
}
