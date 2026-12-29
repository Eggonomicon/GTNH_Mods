package com.valier.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.WorldClient;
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
import com.valier.tweaks.machine.MachineShots;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code gradlew runClient -PvalierDevClient=boiler} (2.18.0): Arcane Boilers and the fuel makers in a fresh flat world,
 * then screenshots in run/client/screenshots and quit. Plain Forge, with a stand-in "steam" fluid.
 */
public final class DevBoiler {

    public static final boolean ENABLED = "boiler".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    private static final String PREFIX = "valier-boiler-", WORLD = "valier-devboiler";
    static volatile boolean built;
    static volatile int y0, ask, done;
    static volatile long clock = 6000;
    /** The boilers: a plain one, an overclocked one, an unfinished one ({x, z}). */
    static final int[] PLAIN = { 0, 0 }, MAGIC = { 14, 0 }, HALF = { 28, 0 }, SMALL = { 5, 22 }, LARGE = { 12, 22 };

    private DevBoiler() {}

    public static void register() {
        if (FluidRegistry.getFluid("steam") == null) FluidRegistry.registerFluid(new Fluid("steam"));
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
            w.setWorldTime(clock);
            MachineShots.keep(w, PLAIN[0], y0, PLAIN[1], 0);
            MachineShots.keep(w, MAGIC[0], y0, MAGIC[1], 15_000);
            MachineShots.keep(w, SMALL[0], y0, SMALL[1], 0);
            MachineShots.keep(w, LARGE[0], y0, LARGE[1], 9000);
            MachineShots.work(w, -9, y0, -4);
            MachineShots.work(w, -7, y0, -4);
            int a = ask;
            if (a == done) return;
            if (a == 1) p.openGui(ValierTweaks.instance, ValierGui.BOILER, w, MAGIC[0], y0 + 1, MAGIC[1]);
            else if (a == 2) p.openGui(ValierTweaks.instance, ValierGui.BOILER, w, HALF[0], y0 + 1, HALF[1]);
            else if (a == 3) p.openGui(ValierTweaks.instance, ValierGui.MAGIC_SOURCE, w, -9, y0, -4);
            else if (a == 4) p.inventory.setInventorySlotContents(p.inventory.currentItem, new ItemStack(ModBlocks.machinePart, 64, 1));
            done = a;
        }

        void build(WorldServer w) {
            for (int cx = -3; cx <= 4; cx++) for (int cz = -3; cz <= 4; cz++) w.theChunkProviderServer.loadChunk(cx, cz);
            w.getGameRules()
                .setOrCreateGameRule("doDaylightCycle", "false");
            w.getGameRules()
                .setOrCreateGameRule("doMobSpawning", "false");
            net.minecraft.server.MinecraftServer.getServer()
                .func_147139_a(net.minecraft.world.EnumDifficulty.PEACEFUL);
            y0 = w.getHeightValue(0, 0);
            for (int x = -16; x < 40; x++) for (int z = -14; z < 36; z++) if ((x * 7 + z * 13 & 3) != 0) w.setBlock(x, y0 - 1, z, Blocks.stonebrick, (x * 3 + z * 5 & 7) == 0 ? 2 : 0, 2);
            MachineShots.boiler(w, PLAIN[0], y0, PLAIN[1], 2, 5, true, 0, 0);
            MachineShots.boiler(w, MAGIC[0], y0, MAGIC[1], 2, 5, true, 3, 15_000);
            MachineShots.boiler(w, HALF[0], y0, HALF[1], 2, 5, false, 0, 0);
            MachineShots.boiler(w, SMALL[0], y0, SMALL[1], 2, 3, true, 0, 0);
            MachineShots.boiler(w, LARGE[0], y0, LARGE[1], 2, 7, true, 2, 9000);
            // The blocks, in a row
            for (int i = 0; i < 4; i++) w.setBlock(-14 + i, y0, -4, ModBlocks.machinePart, i, 3);
            MachineShots.source(w, -9, y0, -4, 0);
            MachineShots.source(w, -7, y0, -4, 1);
            w.setBlock(-10, y0 + 0, -7, Blocks.air);
            w.setBlock(-13, y0 + 1, -4, ModBlocks.machinePart, 1, 3);
            w.setBlock(-14, y0 + 1, -4, ModBlocks.arcaneBoiler, 0, 3);
            w.setBlock(-12, y0 + 1, -4, ModBlocks.machinePart, 2, 3);
            w.setBlock(-11, y0 + 1, -4, ModBlocks.machinePart, 3, 3);
            ValierTweaks.LOG.info("[DevBoiler] scene built at {}", y0);
        }
    }

    public static final class Client {

        private boolean launched, quitting, closing;
        private int ticks, t = -1, shot;

        /** {x, eye height, z, yaw, pitch, time of day, what to ask of the server (0 nothing)}; one a picture. */
        static final double[][] VIEW = { { -4.9, 3.3, -2.7, -50, 9, 5000, 0 }, // front and side, day
            { 9.1, 3.3, -2.7, -50, 9, 13000, 0 }, // overclocked, dusk
            { 19.4, 4.4, 7.2, 126, 18, 13000, 0 }, // its back and tanks
            { .5, 2.6, -4.4, 0, 2, 5000, 0 }, // the front
            { 8.0, 6.0, 15.0, 0, 20, 5000, 0 }, // the shortest and the longest
            { -10.0, 2.0, -7.4, 0, 12, 5000, 0 }, // the blocks
            { 23.6, 4.6, -2.6, -48, 18, 5000, 4 }, // outlines of what is missing
            { 8.0, 3.2, -5.2, -40, 10, 14500, 1 }, // menus
            { 8.0, 3.2, -5.2, -40, 10, 14500, 11 }, { 22.5, 5.0, -5.0, -40, 24, 5000, 2 }, { -10.5, 1.9, -8.3, 0, 8, 5000, 3 } };
        static final String[] NAME = { "1-running", "2-overclocked", "3-overclocked-back", "4-front", "5-sizes", "6-blocks", "7-outlines", "8-menu", "9-menu-tags",
            "10-menu-build", "11-menu-well" };
        static final int EACH = 34;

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
            if (++ticks > 20 * 60 * 3) {
                ValierTweaks.LOG.error("[DevBoiler] timed out");
                mc.shutdown();
                return;
            }
            if (mc.thePlayer == null || mc.theWorld == null || !built) return;
            t++;
            mc.thePlayer.capabilities.isFlying = true;
            if (shot < VIEW.length) {
                double[] v = VIEW[shot];
                int start = 60 + shot * EACH, in = t - start, want = (int) v[6];
                clock = (long) v[5];
                DevClient.camera(mc, v[0], y0 + v[1], v[2], (float) v[3], (float) v[4]);
                boolean menu = want > 0 && want != 4;
                mc.gameSettings.hideGUI = !menu;
                if (!menu && mc.currentScreen != null) mc.displayGuiScreen(null);
                if (in < 0) return;
                if (in == 2 && want > 0 && want != 11) ask = want;
                if (in == 6 && want == 11 && mc.currentScreen instanceof GuiArcaneBoiler) ((GuiArcaneBoiler) mc.currentScreen).tagPage = true;
                if (menu && in > 4) org.lwjgl.input.Mouse.setCursorPosition(mc.displayWidth - 20, 20);
                if (in == EACH - 4) {
                    ScreenShotHelper.saveScreenshot(mc.mcDataDir, PREFIX + NAME[shot] + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
                    ValierTweaks.LOG.info("[DevBoiler] screenshot " + NAME[shot]);
                    if (menu && want != 1 && mc.currentScreen != null) mc.thePlayer.closeScreen();
                    shot++;
                }
                return;
            }
            if (mc.currentScreen != null) mc.thePlayer.closeScreen();
            mc.theWorld.sendQuittingDisconnectingPacket();
            mc.loadWorld((WorldClient) null);
            mc.displayGuiScreen(new GuiMainMenu());
            quitting = true;
        }
    }
}
