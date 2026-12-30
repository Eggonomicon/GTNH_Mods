package com.valier.tweaks.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.machine.BlockGrandMachine;
import com.valier.tweaks.machine.BlockSoloMachine;
import com.valier.tweaks.machine.GrandKind;
import com.valier.tweaks.machine.MachineShots;
import com.valier.tweaks.machine.SoloKind;
import com.valier.tweaks.machine.SteamKind;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** 2.23.0: {@code -PvalierDevClient=progress}: pictures of the water pump, the Skywell and both machines' sections. */
public final class DevProgress {

    static final boolean ENABLED = "progress".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    private static final int PUMP = 0, WELL = 20, EU = 34, MAGIC = 54, TURN = 74;
    private static final GrandKind[] KINDS = { GrandKind.BASIN, GrandKind.FRACTIONATOR };
    static volatile boolean built;
    static volatile int y0, ask, done;
    static volatile long clock = 5000;
    private static final List<Object[]> VIEWS = new ArrayList<>();

    /** Name, x, height, z, yaw, pitch, time of day, what to ask of the server (from 10: a page of items). */
    private static void view(String name, double x, double h, double z, double yaw, double pitch, long time, int ask) {
        VIEWS.add(new Object[] { name, x, h, z, yaw, pitch, time, ask });
    }

    static {
        view("pump-1-idle", -3.6, 3.7, -3.4, -42, 16, 5000, 0);
        view("pump-2-working", 3.4, 3.7, -3.4, -42, 16, 5000, 0);
        view("pump-3-five-long", 10.4, 3.7, -3.4, -42, 16, 5000, 0);
        view("pump-4-magic", 17.4, 3.7, -3.4, -42, 16, 13400, 0);
        view("pump-5-seven-long-back", 33.4, 4.6, 11.5, 135, 18, 5000, 0);
        view("pump-6-from-above", 14.5, 9.5, -5, 0, 50, 5000, 0);
        view("well-1-all", 5.5, 3.2, WELL - 4.2, 0, 14, 5000, 0);
        view("well-2-near", 3.9, 2.9, WELL - 1.6, -20, 22, 5000, 0);
        view("well-3-magic", 9.7, 2.9, WELL - 1.6, -10, 22, 13400, 0);
        view("well-4-side", 12.6, 2.9, WELL - 1.2, 50, 20, 13400, 0);
        for (int k = 0; k < 2; k++) for (int n = 0; n < 3; n++) for (int m = 0; m < 2; m++) {
            double x = k * 48 + n * 15, z = m == 0 ? EU : MAGIC;
            view((k == 0 ? "basin-" : "tower-") + n + (m == 0 ? "-eu" : "-magic"), x - 7.5, k == 0 ? 6 : 7.5, z - 6, -44, k == 0 ? 20 : 12, m == 0 ? 5000 : 13400, 0);
        }
        for (int k = 0; k < 2; k++) for (int f = 0; f < 4; f++)
            view((k == 0 ? "basin-" : "tower-") + "turned-" + f, k * 72 + f * 18 - 8.5, k == 0 ? 7 : 9.5, TURN - 8.5, -45, k == 0 ? 22 : 18, 5000, 0);
        view("basin-2-back", 30 + 7.5, 6, EU + 12.5, 135, 20, 5000, 0);
        view("tower-2-top", 48 + 30 - 7, 15, EU - 6, -45, 36, 5000, 0);
        view("menu-pump", 14, 3.2, -4, 0, 10, 5000, 1);
        view("menu-pump-dry", 0, 3.2, -4, 0, 10, 5000, 2);
        view("menu-well", 3, 3, WELL - 3, 0, 10, 5000, 3);
        view("menu-basin", 30, 4, EU - 5, 0, 10, 5000, 4);
        view("menu-tower", 78, 4, EU - 5, 0, 10, 5000, 5);
        for (int i = 0; i < 4; i++) view("item-" + i, 3, 3, WELL - 3, 0, -60, 5000, 10 + i);
        view("items", 3, 3, WELL - 3, 0, -60, 5000, 14);
    }

    private static ItemStack[] items() {
        return new ItemStack[] { new ItemStack(ModBlocks.steamMachine, 1, SteamKind.WATER_PUMP.ordinal()), BlockSoloMachine.item(SoloKind.SKYWELL, 1), BlockGrandMachine.item(GrandKind.BASIN, 1),
            BlockGrandMachine.item(GrandKind.FRACTIONATOR, 1) };
    }

    static void register() {
        if (FluidRegistry.getFluid("steam") == null) FluidRegistry.registerFluid(new Fluid("steam"));
        FMLCommonHandler.instance()
            .bus()
            .register(new DevProgress());
    }

    // ---- the scene ----------------------------------------------------------------------------------------------------------

    private int wait;

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        WorldServer w = DimensionManager.getWorld(0);
        if (w == null || w.playerEntities.isEmpty()) return;
        EntityPlayerMP p = (EntityPlayerMP) w.playerEntities.get(0);
        if (!built) {
            if (++wait < 40) return;
            build(w);
            built = true;
            return;
        }
        w.setWorldTime(clock);
        for (int i = 0; i < 5; i++) MachineShots.keepPump(w, i * 7, y0, PUMP, i > 2 ? 15_000 : 0);
        for (int i = 0; i < 4; i++) if (i > 0) MachineShots.keepSolo(w, i * 3, y0 + 1, WELL, i == 3 ? 5 : 3, i == 3 ? 3 : i == 2 ? 1 : 0);
        for (int k = 0; k < 2; k++) {
            for (int n = 0; n < 3; n++) for (int m = 0; m < 2; m++) MachineShots.keepSolo(w, k * 48 + n * 15, y0, m == 0 ? EU : MAGIC, 3, m * 3);
            for (int f = 0; f < 4; f++) MachineShots.keepSolo(w, k * 72 + f * 18, y0, TURN, 3, 0);
        }
        int a = ask;
        if (a == done) return;
        if (a == 1) p.openGui(ValierTweaks.instance, ValierGui.STEAM_MACHINE, w, 14, y0 + 1, PUMP);
        if (a == 2) p.openGui(ValierTweaks.instance, ValierGui.STEAM_MACHINE, w, 0, y0 + 1, PUMP);
        if (a == 3) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, 3, y0 + 1, WELL);
        if (a == 4) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, 30, y0, EU);
        if (a == 5) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, 78, y0, EU);
        done = a;
    }

    private static void build(WorldServer w) {
        w.getGameRules()
            .setOrCreateGameRule("doDaylightCycle", "false");
        w.getGameRules()
            .setOrCreateGameRule("doMobSpawning", "false");
        y0 = w.getHeightValue(0, 0);
        for (int x = -16; x < 145; x++) for (int z = -14; z < 94; z++) if ((x * 7 + z * 13 & 3) != 0) w.setBlock(x, y0 - 1, z, Blocks.stonebrick, (x * 3 + z * 5 & 7) == 0 ? 2 : 0, 2);
        int[] length = { 3, 3, 5, 5, 7 };
        for (int i = 0; i < 5; i++) {
            MachineShots.steam(w, i * 7, y0, PUMP, SteamKind.WATER_PUMP, length[i], true, i > 2 ? 3 : 0);
            for (int a = 0; a < 2; a++) for (int d = 1; d <= 2; d++) w.setBlock(i * 7 + (i > 2 ? a : -a), y0 - 1, PUMP + length[i] - d, i == 0 ? Blocks.stonebrick : Blocks.water, 0, 2);
        }
        for (int i = 0; i < 4; i++) {
            w.setBlock(i * 3, y0, WELL, Blocks.stonebrick);
            MachineShots.solo(w, i * 3, y0 + 1, WELL, SoloKind.SKYWELL, 2);
        }
        for (int k = 0; k < 2; k++) {
            for (int n = 0; n < 3; n++) for (int m = 0; m < 2; m++) MachineShots.grand(w, k * 48 + n * 15, y0, m == 0 ? EU : MAGIC, KINDS[k], 2, n);
            for (int f = 0; f < 4; f++) MachineShots.grand(w, k * 72 + f * 18, y0, TURN, KINDS[k], 2 + f, 2);
        }
        ValierTweaks.LOG.info("[DevProgress] built at {}", y0);
    }

    // ---- the pictures -------------------------------------------------------------------------------------------------------

    private boolean launched, closing;
    private int ticks, t = -1, shot;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || closing) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!launched) {
            if (!DevClient.titleScreen(mc)) return;
            launched = true;
            mc.gameSettings.pauseOnLostFocus = false;
            mc.gameSettings.showInventoryAchievementHint = false;
            mc.getSaveLoader()
                .deleteWorldDirectory("valier-devprogress");
            WorldSettings s = new WorldSettings(0L, WorldSettings.GameType.CREATIVE, false, false, WorldType.FLAT);
            s.enableCommands();
            mc.launchIntegratedServer("valier-devprogress", "valier-devprogress", s);
            return;
        }
        if (++ticks > 20 * 60 * 4 || shot >= VIEWS.size()) {
            ValierTweaks.LOG.info("[DevProgress] DONE {} of {}", shot, VIEWS.size());
            closing = true;
            mc.shutdown();
            return;
        }
        if (mc.thePlayer == null || mc.theWorld == null || !built) return;
        t++;
        mc.thePlayer.capabilities.isFlying = true;
        Object[] v = VIEWS.get(shot);
        int in = t - 80 - shot * 34, want = (Integer) v[7];
        clock = (Long) v[6];
        DevClient.camera(mc, (Double) v[1] + .5, y0 + (Double) v[2], (Double) v[3] + .5, ((Double) v[4]).floatValue(), ((Double) v[5]).floatValue());
        mc.gameSettings.hideGUI = want == 0;
        if (want == 0 && mc.currentScreen != null) mc.displayGuiScreen(null);
        if (in < 0) return;
        if (in == 2 && want > 0 && want < 10) ask = want;
        if (in == 2 && want >= 10) mc.displayGuiScreen(new Items(want - 10));
        if (want > 0 && in > 4) org.lwjgl.input.Mouse.setCursorPosition(mc.displayWidth - 20, 20);
        if (in < 30) return;
        ScreenShotHelper.saveScreenshot(mc.mcDataDir, "progress-" + v[0] + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
        ValierTweaks.LOG.info("[DevProgress] screenshot " + v[0]);
        if (want > 0 && mc.currentScreen != null) mc.thePlayer.closeScreen();
        shot++;
    }

    /** An item large with its tooltip, or all of them small and large. */
    private static final class Items extends GuiScreen {

        private final int which;

        Items(int which) {
            this.which = which;
        }

        private void item(ItemStack s, int x, int y, float size) {
            org.lwjgl.opengl.GL11.glPushMatrix();
            org.lwjgl.opengl.GL11.glTranslatef(x, y, 0);
            org.lwjgl.opengl.GL11.glScalef(size, size, 1);
            RenderHelper.enableGUIStandardItemLighting();
            RenderItem.getInstance()
                .renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), s, 0, 0);
            RenderHelper.disableStandardItemLighting();
            org.lwjgl.opengl.GL11.glPopMatrix();
        }

        @Override
        @SuppressWarnings("unchecked")
        public void drawScreen(int mx, int my, float partial) {
            drawRect(0, 0, width, height, 0xFF8B8B8B);
            ItemStack[] all = items();
            if (which >= all.length) {
                for (int i = 0; i < all.length; i++) {
                    item(all[i], 30 + i * 90, 40, 4);
                    item(all[i], 54 + i * 90, 130, 1);
                }
                return;
            }
            item(all[which], 16, 10, 5);
            drawHoveringText(all[which].getTooltip(mc.thePlayer, false), 0, 120, fontRendererObj);
        }
    }
}
