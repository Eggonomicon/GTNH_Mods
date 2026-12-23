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
 * {@code gradlew runClient -PvalierDevClient=conduits} (2.16.1): Valier Conduits and a Universal Pipe pair working, in
 * a fresh flat creative world. A line of conduits (every tier) carries items, water and a gas (a dev-only test gas:
 * plain Forge has none) at once; a line carries only items, another only lava (one strand each); two Universal Pipes 6
 * blocks apart, nothing between, carry water by tag.
 * Shots: the scene before anything moves and after; line A, the Universal pair and lines B and C close up; then
 * two conduit face menus (the lane tabs down the right); a 16-block 4-lane run with a corner, close, by day
 * and by night; the client perf check (4,096 conduits in view). Saved in run/client/screenshots; then it quits. Plain Forge: no essentia, no GregTech.
 */
public final class DevConduits {

    public static final boolean ENABLED = "conduits".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    static final String PREFIX = "valier-conduits-";
    private static final String WORLD = "valier-devconduits";
    static final int[] LINE = { PipeTier.ULTIMATE, PipeTier.BASIC, PipeTier.ADVANCED, PipeTier.ELITE, PipeTier.SUPERIOR, PipeTier.ULTIMATE,
        PipeTier.ULTIMATE };

    static volatile boolean built, started, fieldBuilt;
    static final int FIELD_Z = 20, SHOW_Z = -5;
    static volatile int baseX, baseY, baseZ;
    /** 1: start moving; 2..: menus (fluids lane east, items lane north, of the last conduit). */
    static volatile int ask, done;

    private DevConduits() {}

    static final Client CLIENT = new Client();

    /** Plain Forge has no gas: a dev-only one, so the gas strand shows (only registered in this mode). */
    static Fluid testGas;

    public static void register() {
        testGas = new Fluid("valier_dev_test_gas") {

            @Override
            public net.minecraft.util.IIcon getStillIcon() {
                return net.minecraft.init.Blocks.snow.getIcon(0, 0); // pale, tinted below
            }

            @Override
            public int getColor() {
                return 0xD8F07A;
            }
        }.setGaseous(true)
            .setDensity(-100);
        FluidRegistry.registerFluid(testGas);
        FMLCommonHandler.instance()
            .bus()
            .register(CLIENT);
        FMLCommonHandler.instance()
            .bus()
            .register(CLIENT.frames);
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
            if (a == 1) {
                start(w);
                show(w);
            }
            int lx = baseX + 7, ly = baseY, lz = baseZ;
            if (a == 2) PipeGui.open(p, ((TileConduit) w.getTileEntity(lx, ly, lz)).lane(PipeKind.FLUID), ForgeDirection.EAST.ordinal());
            if (a == 3) PipeGui.open(p, ((TileConduit) w.getTileEntity(lx, ly, lz)).lane(PipeKind.ITEM), ForgeDirection.NORTH.ordinal());
            if (a == 4) w.setWorldTime(18000); // night: the strips' glow
            if (a == 5) w.setWorldTime(6000);
            if (a == 6) field(w);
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
            // Line A: items, water and a gas at once: water barrel and gas barrel | conduits (every tier) | the same.
            barrel(w, x, y, z, FluidRegistry.WATER, 0.9);
            barrel(w, x, y + 1, z, testGas, 0.9);
            chest(w, x + 1, y, z - 1, true);
            for (int i = 0; i < LINE.length; i++) conduit(w, x + 1 + i, y, z, LINE[i]);
            conduit(w, x + 1, y + 1, z, PipeTier.ULTIMATE); // over the first: the gas comes in here
            barrel(w, x + 8, y, z, FluidRegistry.WATER, 0);
            barrel(w, x + 7, y + 1, z, testGas, 0);
            chest(w, x + 7, y, z - 1, false);
            // Line B: items only (only the items strand). Line C: lava only (only the liquid strand, lava-coloured).
            chest(w, x, y, z + 4, true);
            for (int i = 1; i <= 5; i++) conduit(w, x + i, y, z + 4, PipeTier.ADVANCED);
            chest(w, x + 6, y, z + 4, false);
            barrel(w, x, y, z + 7, FluidRegistry.LAVA, 0.9);
            for (int i = 1; i <= 5; i++) conduit(w, x + i, y, z + 7, PipeTier.SUPERIOR);
            barrel(w, x + 6, y, z + 7, FluidRegistry.LAVA, 0);
            // Two Universal Pipes, nothing between: water on the left goes to the barrel on the right.
            barrel(w, x + 11, y, z, FluidRegistry.WATER, 0.9);
            conduit(w, x + 12, y, z, PipeTier.WIRELESS);
            conduit(w, x + 18, y, z, PipeTier.WIRELESS);
            barrel(w, x + 19, y, z, FluidRegistry.WATER, 0);
            // On show, behind line A: a 16-block run of conduits with a corner at its end (no machines: the dev client has
            // no Thaumcraft, so all four lanes are switched on by hand below, as a conduit carrying all four would be).
            for (int i = 0; i < 16; i++) conduit(w, x + i, y, z + SHOW_Z, PipeTier.ELITE);
            for (int i = 1; i <= 2; i++) conduit(w, x + 15, y, z + SHOW_Z - i, PipeTier.ELITE);
            for (int i = 0; i <= 19; i++) for (int dz = SHOW_Z - 2; dz <= 7; dz++) for (int dy = 0; dy <= 1; dy++)
                TilePipe.refresh(w.getTileEntity(x + i, y + dy, z + dz));
            show(w);
            ValierTweaks.LOG.info("[DevConduits] scene built at {} {} {}", baseX, baseY, baseZ);
        }

        /** The show run: all four lanes lit, water and the test gas in its fluid lanes. */
        void show(WorldServer w) {
            for (int i = 0; i < 18; i++) {
                int sx = baseX + Math.min(i, 15), sz = baseZ + SHOW_Z - Math.max(0, i - 15);
                if (!(w.getTileEntity(sx, baseY, sz) instanceof TileConduit)) continue;
                TileConduit c = (TileConduit) w.getTileEntity(sx, baseY, sz);
                c.used = 7;
                c.liquid = FluidRegistry.WATER.getID();
                c.gas = testGas.getID();
                w.markBlockForUpdate(sx, baseY, sz);
            }
        }

        /** The perf check's field: 4,096 conduits in 64 straight runs of 64 (two layers), clear of the scene. */
        void field(WorldServer w) {
            for (int cx = -1; cx <= 5; cx++) for (int cz = 0; cz <= 6; cz++) w.theChunkProviderServer.loadChunk(cx, cz);
            for (int layer = 0; layer < 2; layer++) for (int row = 0; row < 32; row++) for (int i = 0; i < 64; i++)
                conduit(w, baseX + i, baseY + 1 + 2 * layer, baseZ + FIELD_Z + 2 * row, LINE[(i / 8) % LINE.length]);
            fieldBuilt = true;
            ValierTweaks.LOG.info("[DevConduits] perf field built: 4096 conduits");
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
            set(w, x + 1, y, z + 4, PipeKind.ITEM, ForgeDirection.WEST, FaceMode.EXTRACT, "");
            set(w, x + 5, y, z + 4, PipeKind.ITEM, ForgeDirection.EAST, FaceMode.INSERT, "");
            set(w, x + 1, y, z + 7, PipeKind.FLUID, ForgeDirection.WEST, FaceMode.EXTRACT, "");
            set(w, x + 5, y, z + 7, PipeKind.FLUID, ForgeDirection.EAST, FaceMode.INSERT, "");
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

    /** Frame times (a frame: one render tick's end to the next), averaged over the frames asked for. */
    public static final class Frames {

        long last, total;
        int left, counted;

        void measure(int n) {
            left = n;
            counted = 0;
            total = 0;
            last = 0;
        }

        double ms() {
            return counted == 0 ? -1 : total / 1e6 / counted;
        }

        @SubscribeEvent
        public void onRender(TickEvent.RenderTickEvent event) {
            if (event.phase != TickEvent.Phase.END || left <= 0) return;
            long now = System.nanoTime();
            if (last != 0) {
                total += now - last;
                counted++;
                left--;
            }
            last = now;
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
            boolean menus = t >= 300 && t < 360;
            mc.gameSettings.hideGUI = !menus;
            if (!menus && mc.currentScreen != null) mc.displayGuiScreen(null);
            if (t < 160) DevClient.camera(mc, baseX + 9.5, baseY + 5.5, baseZ + 14.5, 180F, 26F); // the whole scene
            else if (t < 200) DevClient.camera(mc, baseX + 4.2, baseY + 2.2, baseZ + 3.4, 180F, 22F); // line A, close
            else if (t < 240) DevClient.camera(mc, baseX + 15.5, baseY + 2.4, baseZ + 5.2, 180F, 16F); // the Universal pair
            else if (t < 300) DevClient.camera(mc, baseX + 3.5, baseY + 3.2, baseZ + 11.6, 180F, 28F); // lines B and C
            else if (menus) DevClient.camera(mc, baseX + 7.5, baseY + 1.6, baseZ + 3.4, 180F, 12F); // in reach of line A's end
            else if (t < 384) DevClient.camera(mc, baseX + 3.5, baseY + 0.75, baseZ + SHOW_Z + 1.6, 180F, 10F); // 4 lanes, close
            else if (t < 460) DevClient.camera(mc, baseX + 8.5, baseY + 4.2, baseZ + SHOW_Z - 8.5, 0F, 28F); // the 16 run
            else DevClient.camera(mc, baseX + 32.5, baseY + 16, baseZ + FIELD_Z + 86, 180F, 30F); // the perf field's view
            if (shots == 0 && t >= 80) shot(mc, PREFIX + "1-before.png");
            if (t == 90) ask = 1; // the faces start working
            if (shots == 1 && t >= 150 && started) shot(mc, PREFIX + "2-after.png");
            if (shots == 2 && t >= 190) shot(mc, PREFIX + "3-mixed-items-water-gas.png");
            if (shots == 3 && t >= 230) shot(mc, PREFIX + "4-universal-pipes.png");
            if (shots == 4 && t >= 290) shot(mc, PREFIX + "5-single-lane-runs-items-lava.png");
            for (int n = 1; n <= 2; n++) {
                int at = 300 + (n - 1) * 30;
                if (t == at + 2) ask = 1 + n;
                if (t >= at + 4 && t < at + 24) org.lwjgl.input.Mouse.setCursorPosition(mc.displayWidth - 20, 20);
                if (shots == 4 + n && t >= at + 20 && done == 1 + n) {
                    if (!(mc.currentScreen instanceof GuiPipeFace))
                        ValierTweaks.LOG.warn("[DevConduits] the menu isn't open ({}); shot anyway", mc.currentScreen);
                    shot(mc, PREFIX + (n == 1 ? "6-menu-fluids.png" : "7-menu-items.png"));
                }
                if (t == at + 28 && mc.currentScreen != null) mc.thePlayer.closeScreen();
            }
            if (shots == 7 && t >= 380) shot(mc, PREFIX + "8-closeup-4-lane-bundle-day.png");
            if (shots == 8 && t >= 388) shot(mc, PREFIX + "9-16-block-bundle-run-corner-day.png");
            if (t == 390) ask = 4; // night
            if (shots == 9 && t >= 440 && done == 4) shot(mc, PREFIX + "10-16-block-bundle-run-corner-night.png");
            if (t == 450) ask = 5;
            // the client perf check: frame time looking at an empty field, then at 4,096 conduits there
            if (t == 470) {
                mc.gameSettings.limitFramerate = 260;
                mc.gameSettings.enableVsync = false;
                org.lwjgl.opengl.Display.setVSyncEnabled(false);
            }
            if (t == 540) frames.measure(300); // settled: the empty field
            if (t == 620) {
                baseline = frames.ms();
                ask = 6;
            }
            if (t == 720 && fieldBuilt) frames.measure(300);
            if (t == 800) {
                double with = frames.ms();
                ValierTweaks.LOG.info(String.format("[DevConduits] PERF frame time: %.2f ms (%.0f fps) without, %.2f ms (%.0f fps) "
                    + "with 4,096 conduits in view (%+.2f ms); tile ticks: %s; a special renderer: %s", baseline, 1000 / baseline, with,
                    1000 / with, with - baseline, new TileConduit().canUpdate(), net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher.instance
                        .getSpecialRendererByClass(TileConduit.class) != null));
                shot(mc, PREFIX + "11-perf-field.png");
            }
            if (shots == 11 || t > 1000) {
                if (mc.currentScreen != null) mc.thePlayer.closeScreen();
                mc.theWorld.sendQuittingDisconnectingPacket();
                mc.loadWorld((WorldClient) null);
                mc.displayGuiScreen(new GuiMainMenu());
                quitting = true;
            }
        }

        double baseline;
        final Frames frames = new Frames();

        void shot(Minecraft mc, String name) {
            shots++;
            ScreenShotHelper.saveScreenshot(mc.mcDataDir, name, mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
            ValierTweaks.LOG.info("[DevConduits] screenshot " + name);
        }
    }
}
