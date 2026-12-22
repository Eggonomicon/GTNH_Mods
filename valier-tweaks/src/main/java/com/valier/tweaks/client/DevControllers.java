package com.valier.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.storage.BarrelSkin;
import com.valier.tweaks.storage.TileFluidBarrel;
import com.valier.tweaks.storage.TileTankController;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code gradlew runClient -PvalierDevClient=tankcontroller} (2.15.0): a Valier Fluid Controller in every skin, each
 * with three LV fluid barrels behind and on it, in a fresh flat creative world; a shot of them, then of three of their
 * menus, saved in run/client/screenshots; then it quits. Plain Forge: water and lava are its only fluids.
 */
public final class DevControllers {

    public static final boolean ENABLED = "tankcontroller".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    static final String PREFIX = "valier-fluid-controller-";
    private static final String WORLD = "valier-devcontrollers";
    static final int TIER = 1; // LV: 512,000 mB
    /** Per skin: the barrels behind it (low, high) and on top of it: water (W) or lava (L) and how full, or empty. */
    static final Object[][][] FILL = { { { "W", 1.0 }, { "L", 0.5 }, { "W", 0.4 } }, { { "W", 0.1 }, null, null },
        { { "L", 1.0 }, { "L", 0.75 }, { "W", 0.05 } }, { { "W", 0.6 }, { "W", 0.6 }, { "L", 0.3 } },
        { { "W", 0.9 }, { "L", 0.1 }, null } };
    /** The controllers whose menus are shot: Classic, Gilded, Sci-fi. */
    static final int[] MENUS = { 0, 3, 4 };
    static final String[] NAMES = { "2-menu-classic.png", "3-menu-gilded.png", "4-menu-scifi.png" };

    static volatile boolean built;
    static volatile int baseX, baseY, baseZ;
    static volatile int ask, done;

    private DevControllers() {}

    public static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new Client());
        FMLCommonHandler.instance()
            .bus()
            .register(new Server());
    }

    public static final class Server {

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
            int a = ask;
            if (a == done) return;
            if (a >= 1 && a <= MENUS.length)
                p.openGui(ValierTweaks.instance, ValierGui.TANK_CONTROLLER, w, baseX + MENUS[a - 1] * 3, baseY, baseZ);
            done = a;
        }

        void build(WorldServer w) {
            for (int cx = -1; cx <= 2; cx++) for (int cz = -1; cz <= 2; cz++) w.theChunkProviderServer.loadChunk(cx, cz);
            w.getGameRules()
                .setOrCreateGameRule("doDaylightCycle", "false");
            w.getGameRules()
                .setOrCreateGameRule("doMobSpawning", "false");
            net.minecraft.server.MinecraftServer.getServer()
                .func_147139_a(net.minecraft.world.EnumDifficulty.PEACEFUL);
            w.setWorldTime(6000);
            baseX = 0;
            baseZ = 0;
            baseY = w.getHeightValue(0, 0);
            for (int k = 0; k < BarrelSkin.COUNT; k++) {
                int x = baseX + k * 3;
                w.setBlock(x, baseY, baseZ, ModBlocks.fluidController, 0, 3);
                TileEntity te = w.getTileEntity(x, baseY, baseZ);
                if (te instanceof TileTankController) {
                    ((TileTankController) te).facing = ForgeDirection.SOUTH.ordinal();
                    ((TileTankController) te).skin = k;
                    ((TileTankController) te).fillEmpty = k == 1;
                }
                w.markBlockForUpdate(x, baseY, baseZ);
                barrel(w, x, baseY, baseZ - 1, k, FILL[k][0]);
                barrel(w, x, baseY + 1, baseZ - 1, k, FILL[k][1]);
                barrel(w, x, baseY + 1, baseZ, k, FILL[k][2]);
            }
            ValierTweaks.LOG.info("[DevControllers] scene built at {} {} {}", baseX, baseY, baseZ);
        }

        static void barrel(WorldServer w, int x, int y, int z, int skin, Object[] fill) {
            w.setBlock(x, y, z, ModBlocks.fluidBarrel, TIER, 3);
            TileEntity te = w.getTileEntity(x, y, z);
            if (!(te instanceof TileFluidBarrel)) return;
            TileFluidBarrel b = (TileFluidBarrel) te;
            b.facing = ForgeDirection.SOUTH.ordinal();
            b.skin = skin;
            if (fill != null) {
                Fluid f = "W".equals(fill[0]) ? FluidRegistry.WATER : FluidRegistry.LAVA;
                b.fill(ForgeDirection.UNKNOWN, new FluidStack(f, (int) Math.round(b.capacity() * (Double) fill[1])), true);
            }
            w.markBlockForUpdate(x, y, z);
        }
    }

    public static final class Client {

        private boolean launched, quitting, closing;
        private int ticks, t = -1, shots;

        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getMinecraft();
            if (quitting) {
                if (!closing && mc.theWorld == null && !mc.isIntegratedServerRunning()) {
                    closing = true;
                    mc.shutdown();
                }
                return;
            }
            if (!launched) {
                if (DevClient.titleScreen(mc)) {
                    launched = true;
                    mc.gameSettings.pauseOnLostFocus = false;
                    mc.gameSettings.showInventoryAchievementHint = false;
                    mc.getSaveLoader()
                        .deleteWorldDirectory(WORLD);
                    WorldSettings s = new WorldSettings(0L, WorldSettings.GameType.CREATIVE, false, false, WorldType.FLAT);
                    s.enableCommands();
                    mc.launchIntegratedServer(WORLD, WORLD, s);
                }
                return;
            }
            if (++ticks > 20 * 60 * 4) {
                ValierTweaks.LOG.error("[DevControllers] timed out");
                mc.shutdown();
                return;
            }
            if (mc.thePlayer == null || mc.theWorld == null || !built) return;
            t++;
            mc.thePlayer.capabilities.isFlying = true;
            boolean menus = t >= 90;
            mc.gameSettings.hideGUI = !menus;
            if (!menus && mc.currentScreen != null) mc.displayGuiScreen(null);
            if (!menus) DevClient.camera(mc, baseX + 6.5, baseY + 2.2, baseZ + 6.4, 180F, 12F);
            else { // a menu closes past 8 blocks: in front of the controller shown
                int n = Math.min(MENUS.length, 1 + (t - 90) / 30);
                DevClient.camera(mc, baseX + MENUS[n - 1] * 3 + 0.5, baseY + 1.6, baseZ + 4.5, 180F, 12F);
            }
            if (shots == 0 && t >= 80) shot(mc, PREFIX + "1-row.png");
            for (int n = 1; n <= MENUS.length; n++) {
                int at = 90 + (n - 1) * 30;
                if (t == at + 2) ask = n;
                if (t >= at + 4 && t < at + 24) org.lwjgl.input.Mouse.setCursorPosition(mc.displayWidth - 20, 20);
                if (shots == n && t >= at + 20 && done == n) {
                    if (!(mc.currentScreen instanceof GuiTankController))
                        ValierTweaks.LOG.warn("[DevControllers] the menu isn't open ({}); shot anyway", mc.currentScreen);
                    shot(mc, PREFIX + NAMES[n - 1]);
                }
                if (t == at + 28 && mc.currentScreen != null) mc.thePlayer.closeScreen();
            }
            if (shots == 1 + MENUS.length || t > 260) {
                if (mc.currentScreen != null) mc.thePlayer.closeScreen();
                mc.theWorld.sendQuittingDisconnectingPacket();
                mc.loadWorld((WorldClient) null);
                mc.displayGuiScreen(new GuiMainMenu());
                quitting = true;
            }
        }

        void shot(Minecraft mc, String name) {
            shots++;
            ScreenShotHelper.saveScreenshot(mc.mcDataDir, name, mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
            ValierTweaks.LOG.info("[DevControllers] screenshot " + name);
        }
    }
}
