package com.valier.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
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
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.FaceConfig;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.PipeGui;
import com.valier.tweaks.pipe.PipeKind;
import com.valier.tweaks.pipe.PipeTier;
import com.valier.tweaks.pipe.TileConduit;
import com.valier.tweaks.pipe.TilePipe;
import com.valier.tweaks.storage.TileFluidBarrel;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code gradlew runClient -PvalierDevClient=conduits} (2.16.0): Valier Conduits and a Universal Pipe pair working, in
 * a fresh flat creative world. A line of conduits (every tier) carries items, water and lava at once from two source
 * barrels and a chest to their destinations; two Universal Pipes 6 blocks apart, nothing between, carry water by tag.
 * Shots: the scene before anything moves; after, the Universal pair and the line close up (the barrels' gauges); then
 * two conduit face menus (the lane tabs down the right). Saved in run/client/screenshots; then it quits. Plain Forge: no essentia, no GregTech.
 */
public final class DevConduits {

    public static final boolean ENABLED = "conduits".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    static final String PREFIX = "valier-conduits-";
    private static final String WORLD = "valier-devconduits";
    static final int[] LINE = { PipeTier.ULTIMATE, PipeTier.BASIC, PipeTier.ADVANCED, PipeTier.ELITE, PipeTier.SUPERIOR, PipeTier.ULTIMATE,
        PipeTier.ULTIMATE };

    static volatile boolean built, started;
    static volatile int baseX, baseY, baseZ;
    /** 1: start moving; 2..: menus (fluids lane east, items lane north, of the last conduit). */
    static volatile int ask, done;

    private DevConduits() {}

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
            if (a == 1) start(w);
            int lx = baseX + 7, ly = baseY, lz = baseZ;
            if (a == 2) PipeGui.open(p, ((TileConduit) w.getTileEntity(lx, ly, lz)).lane(PipeKind.FLUID), ForgeDirection.EAST.ordinal());
            if (a == 3) PipeGui.open(p, ((TileConduit) w.getTileEntity(lx, ly, lz)).lane(PipeKind.ITEM), ForgeDirection.NORTH.ordinal());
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
            baseY = w.getHeightValue(0, 0) + 1;
            int x = baseX, y = baseY, z = baseZ;
            // The line: water barrel | conduits (every tier) | water barrel; lava on top of both ends; chests behind them.
            barrel(w, x, y, z, FluidRegistry.WATER, 0.9);
            barrel(w, x, y + 1, z, FluidRegistry.LAVA, 0.9);
            chest(w, x + 1, y, z - 1, true);
            for (int i = 0; i < LINE.length; i++) conduit(w, x + 1 + i, y, z, LINE[i]);
            conduit(w, x + 1, y + 1, z, PipeTier.ULTIMATE); // over the first: the lava comes in here
            barrel(w, x + 8, y, z, FluidRegistry.WATER, 0);
            barrel(w, x + 7, y + 1, z, FluidRegistry.LAVA, 0);
            chest(w, x + 7, y, z - 1, false);
            // Two Universal Pipes, nothing between: water on the left goes to the barrel on the right.
            barrel(w, x + 11, y, z, FluidRegistry.WATER, 0.9);
            conduit(w, x + 12, y, z, PipeTier.WIRELESS);
            conduit(w, x + 18, y, z, PipeTier.WIRELESS);
            barrel(w, x + 19, y, z, FluidRegistry.WATER, 0);
            for (int i = 0; i <= 19; i++) for (int dy = 0; dy <= 1; dy++) TilePipe.refresh(w.getTileEntity(x + i, y + dy, z));
            ValierTweaks.LOG.info("[DevConduits] scene built at {} {} {}", baseX, baseY, baseZ);
        }

        /** The faces start working (after the "before" shot). */
        void start(WorldServer w) {
            int x = baseX, y = baseY, z = baseZ;
            set(w, x + 1, y, z, PipeKind.FLUID, ForgeDirection.WEST, FaceMode.EXTRACT, "");
            set(w, x + 1, y, z, PipeKind.ITEM, ForgeDirection.NORTH, FaceMode.EXTRACT, "");
            set(w, x + 1, y + 1, z, PipeKind.FLUID, ForgeDirection.WEST, FaceMode.EXTRACT, "");
            set(w, x + 7, y, z, PipeKind.FLUID, ForgeDirection.EAST, FaceMode.INSERT, "");
            set(w, x + 7, y, z, PipeKind.FLUID, ForgeDirection.UP, FaceMode.INSERT, "");
            set(w, x + 7, y, z, PipeKind.ITEM, ForgeDirection.NORTH, FaceMode.INSERT, "");
            set(w, x + 12, y, z, PipeKind.FLUID, ForgeDirection.WEST, FaceMode.EXTRACT, "Pair");
            set(w, x + 18, y, z, PipeKind.FLUID, ForgeDirection.EAST, FaceMode.INSERT, "Pair");
            started = true;
        }

        static void set(WorldServer w, int x, int y, int z, PipeKind k, ForgeDirection side, FaceMode m, String tag) {
            TileEntity te = w.getTileEntity(x, y, z);
            if (!(te instanceof TileConduit)) return;
            TilePipe l = ((TileConduit) te).lane(k);
            FaceConfig f = l.face(side.ordinal());
            if (f == null) {
                ValierTweaks.LOG.warn("[DevConduits] no {} face on the {} side of {} {} {}", k.word, side, x, y, z);
                return;
            }
            f.mode = m;
            f.tag = tag;
            l.faceChanged();
        }

        static void conduit(WorldServer w, int x, int y, int z, int tier) {
            w.setBlock(x, y, z, ModBlocks.conduit, tier, 3);
            ModBlocks.conduit.onBlockPlacedBy(w, x, y, z, (EntityPlayerMP) w.playerEntities.get(0), new ItemStack(ModBlocks.conduit, 1, tier));
        }

        static void chest(WorldServer w, int x, int y, int z, boolean full) {
            w.setBlock(x, y, z, Blocks.chest, 0, 3);
            TileEntity te = w.getTileEntity(x, y, z);
            if (full && te instanceof IInventory) for (int i = 0; i < 9; i++)
                ((IInventory) te).setInventorySlotContents(i, new ItemStack(Items.iron_ingot, 64));
        }

        static void barrel(WorldServer w, int x, int y, int z, Fluid f, double full) {
            w.setBlock(x, y, z, ModBlocks.fluidBarrel, 0, 3);
            TileEntity te = w.getTileEntity(x, y, z);
            if (!(te instanceof TileFluidBarrel)) return;
            TileFluidBarrel b = (TileFluidBarrel) te;
            b.facing = ForgeDirection.SOUTH.ordinal();
            int n = full > 0 ? (int) Math.round(b.capacity() * full) : 1; // 1 mB: it holds that fluid, so only that one comes in
            b.fill(ForgeDirection.UNKNOWN, new FluidStack(f, n), true);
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
                ValierTweaks.LOG.error("[DevConduits] timed out");
                mc.shutdown();
                return;
            }
            if (mc.thePlayer == null || mc.theWorld == null || !built) return;
            t++;
            mc.thePlayer.capabilities.isFlying = true;
            boolean menus = t >= 200;
            mc.gameSettings.hideGUI = !menus;
            if (!menus && mc.currentScreen != null) mc.displayGuiScreen(null);
            if (t < 120) DevClient.camera(mc, baseX + 9.5, baseY + 3.6, baseZ + 10.0, 180F, 16F); // the whole scene
            else if (t < 160) DevClient.camera(mc, baseX + 15.5, baseY + 2.4, baseZ + 5.2, 180F, 16F); // the Universal pair
            else if (!menus) DevClient.camera(mc, baseX + 4.2, baseY + 2.4, baseZ + 4.6, 180F, 16F); // the line, closer
            else DevClient.camera(mc, baseX + 7.5, baseY + 1.6, baseZ + 4.5, 180F, 12F); // in reach of the last conduit
            if (shots == 0 && t >= 80) shot(mc, PREFIX + "1-before.png");
            if (t == 90) ask = 1; // the faces start working
            if (shots == 1 && t >= 150 && started) shot(mc, PREFIX + "2-universal-after.png");
            if (shots == 2 && t >= 190) shot(mc, PREFIX + "3-line-after.png");
            for (int n = 1; n <= 2; n++) {
                int at = 200 + (n - 1) * 30;
                if (t == at + 2) ask = 1 + n;
                if (t >= at + 4 && t < at + 24) org.lwjgl.input.Mouse.setCursorPosition(mc.displayWidth - 20, 20);
                if (shots == 2 + n && t >= at + 20 && done == 1 + n) {
                    if (!(mc.currentScreen instanceof GuiPipeFace))
                        ValierTweaks.LOG.warn("[DevConduits] the menu isn't open ({}); shot anyway", mc.currentScreen);
                    shot(mc, PREFIX + (n == 1 ? "4-menu-fluids.png" : "5-menu-items.png"));
                }
                if (t == at + 28 && mc.currentScreen != null) mc.thePlayer.closeScreen();
            }
            if (shots == 5 || t > 320) {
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
            ValierTweaks.LOG.info("[DevConduits] screenshot " + name);
        }
    }
}
