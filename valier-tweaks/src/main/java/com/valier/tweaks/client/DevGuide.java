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
    private static final String[] PAGE = { "arcane_boiler", "arcane_boiler#60", "arcane_boiler#250", "arcane_boiler#440", "arcane_boiler#700", "arcane_macerator", "arcane_macerator#1000",
        "blocks#120", "single_blocks#160", "single_blocks#420", "voltage_cores", "voltage_cores#250", "index", "grand", "grand#400", "grand_blocks", "grand_hatches",
        "runic_cryogenic_condenser", "runic_cryogenic_condenser#300", "runic_cryogenic_condenser#700", "celestial_beam_line", "thaumic_ore_drilling_rig", "arcane_cleanroom", "early_processing", "early_processing#300", "kilns", "kilns#300", "high_heat", "high_heat#300", "ember_cokery",
        "firebrick_bloomery", "infernal_furnace", "infernal_furnace#300", "arcane_coke_retort", "crucible_of_alloys", "arcane_water_pump", "arcane_skywell",
        "tempest_steam_turbine", "arcane_farm", "arcane_farm#500", "runic_pcb_factory#300", "arcane_assembly_line", "arcane_assembly_line#500", "lumen_component_line#350", "astral_gas_siphon", "aether_fusion_ring", "aether_fusion_ring#300", "aether_fusion_ring#750", "aether_harmony_feeder", "farms", "circuits", "research", "solar",
        "thermal", "routing", "emberfall_exchanger", "geothermal", "fuels", "finishing", "isotopes", "brimstone_boiler", "brimstone_boiler#300", "air", "engraving", "turbines", "engines", "reactor_grades", "survey", "large_reactor", "zephyr_sanctum", "gale_turbine", "cinderheart_engine" };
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
