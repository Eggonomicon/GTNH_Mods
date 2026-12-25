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
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.storage.BarrelSkin;
import com.valier.tweaks.storage.TileFluidBarrel;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code gradlew runClient -PvalierDevClient=tanks} (2.14.0): Valier Fluid Barrels in a fresh flat creative world,
 * then screenshots in run/client/screenshots and quit. Plain Forge: water and lava are its only fluids.
 * <ol>
 * <li>A wall: a row per skin (Classic at the bottom), LV barrels of water at 10%, 50% and 100%, a gap, lava at 10%,
 * 50% and 100%, and an empty one.</li>
 * <li>Close up: the Classic and Sci-fi rows.</li>
 * <li>The menus of three barrels: water at 10% and 50%, lava at 100%. 2.17.0: the 50% water ones are linked on "water",
 * the full lava ones on "lava"; linked barrels' amounts are violet.</li>
 * </ol>
 */
public final class DevTanks {

    public static final boolean ENABLED = "tanks".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    static final String PREFIX = "valier-tanks-";
    private static final String WORLD = "valier-devtanks";
    static final double[] LEVELS = { 0.10, 0.50, 1.00 };
    static final int TIER = 1; // LV: 512,000 mB

    static volatile boolean built;
    static volatile int baseX, baseY, baseZ;
    /** The menu the server opens next (1 to 3: the menus below), and the one it opened. */
    static volatile int ask, done;

    private DevTanks() {}

    public static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new Client());
        FMLCommonHandler.instance()
            .bus()
            .register(new Server());
    }

    /** The barrels whose menus are shot: Classic water 10%, Dark oak water 50%, Gilded lava 100%. */
    static int[] menuBarrel(int n) {
        switch (n) {
            case 1:
                return new int[] { baseX, baseY, baseZ };
            case 2:
                return new int[] { baseX + 1, baseY + 1, baseZ };
            default:
                return new int[] { baseX + 6, baseY + 3, baseZ };
        }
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
            if (a >= 1 && a <= 3) {
                int[] b = menuBarrel(a);
                p.openGui(ValierTweaks.instance, ValierGui.TANK_BARREL, w, b[0], b[1], b[2]);
            }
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
                int y = baseY + k;
                for (int i = 0; i < LEVELS.length; i++) {
                    barrel(w, baseX + i, y, k, FluidRegistry.WATER, LEVELS[i]);
                    barrel(w, baseX + 4 + i, y, k, FluidRegistry.LAVA, LEVELS[i]);
                }
                barrel(w, baseX + 8, y, k, null, 0);
            }
            for (int k = 0; k < BarrelSkin.COUNT; k++) {
                com.valier.tweaks.storage.TankBarrelSelfTest.linkForShots(w, baseX + 1, baseY + k, baseZ, "water");
                if (k > 1) com.valier.tweaks.storage.TankBarrelSelfTest.linkForShots(w, baseX + 6, baseY + k, baseZ, "lava");
            }
            ValierTweaks.LOG.info("[DevTanks] scene built at {} {} {}", baseX, baseY, baseZ);
        }

        static void barrel(WorldServer w, int x, int y, int skin, net.minecraftforge.fluids.Fluid f, double level) {
            w.setBlock(x, y, baseZ, ModBlocks.fluidBarrel, TIER, 3);
            TileEntity te = w.getTileEntity(x, y, baseZ);
            if (!(te instanceof TileFluidBarrel)) return;
            TileFluidBarrel b = (TileFluidBarrel) te;
            b.facing = ForgeDirection.SOUTH.ordinal();
            b.skin = skin;
            if (f != null) b.fill(ForgeDirection.UNKNOWN, new FluidStack(f, (int) Math.round(b.capacity() * level)), true);
            w.markBlockForUpdate(x, y, baseZ);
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
                ValierTweaks.LOG.error("[DevTanks] timed out");
                mc.shutdown();
                return;
            }
            if (mc.thePlayer == null || mc.theWorld == null || !built) return;
            t++;
            mc.thePlayer.capabilities.isFlying = true;
            double x = baseX, y = baseY, z = baseZ;
            boolean menus = t >= 140;
            mc.gameSettings.hideGUI = !menus;
            if (!menus && mc.currentScreen != null) mc.displayGuiScreen(null);
            // The wall faces south: looking north at it.
            if (t < 81) DevClient.camera(mc, x + 4.5, y + 2.6, z + 7.2, 180F, 4F); // the whole wall
            else if (t < 111) DevClient.camera(mc, x + 4.5, y + 1.0, z + 3.2, 180F, 10F); // Classic, close
            else DevClient.camera(mc, x + 4.5, y + 4.7, z + 3.2, 180F, 8F); // Sci-fi (top row), close
            if (shots == 0 && t >= 80) shot(mc, PREFIX + "1-wall.png");
            if (shots == 1 && t >= 110) shot(mc, PREFIX + "2-classic-close.png");
            if (shots == 2 && t >= 138) shot(mc, PREFIX + "3-scifi-close.png");
            // The menus: open one, park the mouse off it, shoot, close.
            String[] names = { "4-menu-water-10.png", "5-menu-water-50.png", "6-menu-lava-100.png" };
            for (int n = 1; n <= 3; n++) {
                int at = 140 + (n - 1) * 30;
                if (t == at + 2) ask = n;
                if (t >= at + 4 && t < at + 24) org.lwjgl.input.Mouse.setCursorPosition(mc.displayWidth - 20, 20);
                if (shots == 2 + n && t >= at + 20 && done == n) {
                    if (!(mc.currentScreen instanceof GuiTankBarrel))
                        ValierTweaks.LOG.warn("[DevTanks] the menu isn't open ({}); shot anyway", mc.currentScreen);
                    shot(mc, PREFIX + names[n - 1]);
                }
                if (t == at + 28 && mc.currentScreen != null) mc.thePlayer.closeScreen();
            }
            if (shots == 6 || t > 300) {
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
            ValierTweaks.LOG.info("[DevTanks] screenshot " + name);
        }
    }
}
