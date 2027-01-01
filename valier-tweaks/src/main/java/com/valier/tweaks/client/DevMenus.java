package com.valier.tweaks.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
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
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.machine.GrandKind;
import com.valier.tweaks.machine.MachineShots;
import com.valier.tweaks.machine.SoloKind;
import com.valier.tweaks.machine.SteamKind;
import com.valier.tweaks.pipe.PipeGui;
import com.valier.tweaks.pipe.TileConduit;
import com.valier.tweaks.pipe.TilePipe;
import com.valier.tweaks.storage.TileFluidBarrel;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code gradlew runClient -PvalierDevClient=menus} (2.29.0): every menu of ours in the light and in the arcane look, a picture
 * of each; the look is turned by its own button. Then the time a menu takes to draw in both looks, and it quits.
 */
public final class DevMenus {

    public static final boolean ENABLED = "menus".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    private static final String WORLD = "valier-devmenus", PREFIX = "progress-menu-";
    private static final int Z = 40, FAR = 60, LONG = 40, HAND = -1;
    static volatile boolean built;
    static volatile int y0, ask = -1;
    /** What is asked to open: its name, the menu's id (below 0: a pipe's face), and where. */
    static final List<Object[]> ALL = new ArrayList<>();

    private DevMenus() {}

    static void menu(String name, int id, int x, int y, int z) {
        ALL.add(new Object[] { name, id, x, y, z });
    }

    static {
        menu("pipe", -2, 0, 0, Z);
        menu("conduit", -2, 3, 0, Z);
        menu("spawner", ValierGui.LOOT, 6, 0, Z);
        menu("barrel", ValierGui.BARREL, 8, 0, Z);
        menu("barrel-named", ValierGui.BARREL, 8, 1, Z);
        menu("barrel-long", ValierGui.BARREL, 8, 2, Z);
        menu("barrel-controller", ValierGui.BARREL_CONTROLLER, 9, 0, Z);
        menu("fluid-barrel", ValierGui.TANK_BARREL, 11, 0, Z);
        menu("fluid-controller", ValierGui.TANK_CONTROLLER, 12, 0, Z);
        menu("grid-cell", ValierGui.GRID, 14, 0, Z);
        menu("grid-controller", ValierGui.GRID, 15, 0, Z);
        menu("magic-source", ValierGui.MAGIC_SOURCE, 17, 0, Z);
        menu("bender", ValierGui.SOLO_MACHINE, 19, 0, Z);
        menu("reactor", ValierGui.SOLO_MACHINE, 21, 0, Z);
        menu("bender-tags", ValierGui.SOLO_MACHINE, 19, 0, Z);
        menu("bender-sides", ValierGui.SOLO_MACHINE, 19, 0, Z);
        menu("turbine", ValierGui.SOLO_MACHINE, 25, 0, Z);
        menu("turbine-tags", ValierGui.SOLO_MACHINE, 25, 0, Z);
        menu("chest", ValierGui.CHEST, 23, 0, Z);
        menu("satchel", ValierGui.SATCHEL, 1, HAND, 0);
        menu("flask", ValierGui.SATCHEL, 2, HAND, 0);
        menu("boiler", ValierGui.BOILER, 0, 1, FAR);
        menu("steam", ValierGui.STEAM_MACHINE, 14, 1, FAR);
        menu("steam-tags", ValierGui.STEAM_MACHINE, 14, 1, FAR);
        menu("steam-unfinished", ValierGui.STEAM_MACHINE, 28, 1, FAR);
        menu("hall", ValierGui.SOLO_MACHINE, 42, 0, FAR);
        menu("hall-tags", ValierGui.SOLO_MACHINE, 42, 0, FAR);
        menu("vault", ValierGui.ADN, 0, 0, 0);
        menu("loom", ValierGui.ADN, 4, 0, 0);
        menu("glass", ValierGui.ADN, 6, 0, 0);
        menu("glass-stock", ValierGui.ADN, 6, 0, 0);
        menu("envoy", ValierGui.ADN, 10, 0, 0);
        menu("bridge", ValierGui.ADN, 20, 0, 0);
        menu("sentinel", ValierGui.ADN, 40, 0, 0);
        menu("gate", ValierGui.ADN, 45, 0, 0);
        menu("larder", ValierGui.ADN, 51, 0, 0);
        menu("far", ValierGui.FAR, 15, HAND, 0);
    }

    private static void link(TileEntity barrel, String name) {
        com.valier.tweaks.storage.OuterStore.link(barrel, ((com.valier.tweaks.storage.TileBarrel) barrel).scopeOf(null), name);
    }

    public static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new Server());
        FMLCommonHandler.instance()
            .bus()
            .register(new Client());
    }

    public static final class Server {

        private int wait, done = -1, gone;

        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            WorldServer w = DimensionManager.getWorld(0);
            if (w == null || w.playerEntities.isEmpty()) return;
            EntityPlayerMP p = (EntityPlayerMP) w.playerEntities.get(0);
            if (!built) {
                if (++wait < 30) return;
                build(w, p);
                built = true;
                return;
            }
            MachineShots.keep(w, 0, y0, FAR, 15_000);
            MachineShots.keepSteam(w, 14, y0, FAR, true, 9_000);
            MachineShots.keepSolo(w, 42, y0, FAR, 5, 2);
            MachineShots.keepSolo(w, 19, y0, Z, 3, 1);
            MachineShots.keepSolo(w, 21, y0, Z, 2, 0);
            MachineShots.keepFull(w, 25, y0, Z);
            int a = ask;
            if (a == done || a < 0) return;
            Object[] m = ALL.get(a);
            int id = (Integer) m[1], x = (Integer) m[2], y = (Integer) m[3], z = (Integer) m[4];
            if (y != HAND) y += y0;
            if (gone++ == 0 && y != HAND) p.setPositionAndUpdate(x + .5, y0 + 3, z - 2.5);
            if (gone < (a == 0 ? 30 : 10)) return; // the client has the place by then
            gone = 0;
            done = a;
            if (id != -2) {
                p.openGui(ValierTweaks.instance, id, w, x, y, z);
                return;
            }
            TileEntity te = w.getTileEntity(x, y, z);
            PipeGui.open(p, te instanceof TileConduit ? ((TileConduit) te).lane(TileConduit.LANES[0]) : (TilePipe) te, ForgeDirection.WEST.ordinal());
        }

        void build(WorldServer w, EntityPlayerMP p) {
            for (int cx = -2; cx <= 4; cx++) for (int cz = -1; cz <= 5; cz++) w.theChunkProviderServer.loadChunk(cx, cz);
            w.getGameRules()
                .setOrCreateGameRule("doMobSpawning", "false");
            int y = y0 = DevProgress.y0 = w.getHeightValue(0, 0);
            for (int x = -8; x < 60; x++) for (int z = -8; z < 76; z++) w.setBlock(x, y - 1, z, Blocks.stonebrick, 0, 2);
            DevProgress.network(w, p);
            DevArcane.Server.end(w, -1, y, Z, false);
            DevArcane.Server.put(w, 0, y, Z, ModBlocks.itemPipe, 3, p);
            DevArcane.Server.end(w, 2, y, Z, false);
            DevArcane.Server.put(w, 3, y, Z, ModBlocks.conduit, 4, p);
            for (int x = 0; x < 4; x += 3) TilePipe.refresh(w.getTileEntity(x, y, Z));
            w.setBlock(6, y, Z, ModBlocks.lootSpawner);
            w.setBlock(8, y, Z, ModBlocks.barrel, 4, 3);
            ((IInventory) w.getTileEntity(8, y, Z)).setInventorySlotContents(0, new ItemStack(Items.diamond, 64));
            w.setBlock(9, y, Z, ModBlocks.barrelController);
            // 2.32.3: long names, which ran out of the menus
            w.setBlock(8, y + 1, Z, ModBlocks.barrel, 0, 3);
            ((IInventory) w.getTileEntity(8, y + 1, Z)).setInventorySlotContents(0, new ItemStack(Items.golden_apple, 64));
            DevMenus.link(w.getTileEntity(8, y + 1, Z), "Uranium_235_Dust");
            w.setBlock(8, y + 2, Z, ModBlocks.barrel, 0, 3);
            DevMenus.link(w.getTileEntity(8, y + 2, Z), "Enriched_Naquadah_Dust_Impure_12");
            w.setBlock(11, y, Z, ModBlocks.fluidBarrel, 4, 3);
            TileFluidBarrel f = (TileFluidBarrel) w.getTileEntity(11, y, Z);
            f.fill(ForgeDirection.UNKNOWN, new FluidStack(FluidRegistry.WATER, (int) Math.min(Integer.MAX_VALUE, f.capacity() / 2)), true);
            w.setBlock(12, y, Z, ModBlocks.fluidController);
            DevArcane.Server.grid(w, 14, y, Z, ModBlocks.gridCell, 5, "Home", p);
            DevArcane.Server.grid(w, 15, y, Z, ModBlocks.gridController, 0, "Home", p);
            MachineShots.source(w, 17, y, Z, 1);
            MachineShots.solo(w, 19, y, Z, SoloKind.BENDER, 2);
            MachineShots.solo(w, 21, y, Z, SoloKind.REACTOR, 2);
            MachineShots.solo(w, 25, y, Z, SoloKind.STEAM_TURBINE, 2);
            w.setBlock(23, y, Z, ModBlocks.arcaneChest);
            com.valier.tweaks.storage.TileArcaneChest.picture(w, 23, y, Z, 2, false);
            MachineShots.boiler(w, 0, y, FAR, 2, 5, true, 3, 15_000);
            MachineShots.steam(w, 14, y, FAR, SteamKind.HAMMER, 5, true, 2);
            MachineShots.steam(w, 28, y, FAR, SteamKind.WASHER, 5, false, 0);
            MachineShots.grand(w, 42, y, FAR, GrandKind.ALL[9], 2, true);
            p.inventory.setInventorySlotContents(1, new ItemStack(ModBlocks.satchel, 1, 3));
            p.inventory.setInventorySlotContents(2, new ItemStack(ModBlocks.flask, 1, 3));
            p.inventory.currentItem = 0;
            p.inventoryContainer.detectAndSendChanges();
            ValierTweaks.LOG.info("[DevProgress] built");
        }
    }

    public static final class Client {

        private boolean launched, quitting;
        private int ticks, t = -1;
        private boolean caught;

        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || quitting) return;
            Minecraft mc = Minecraft.getMinecraft();
            if (!launched) {
                if (DevClient.titleScreen(mc)) {
                    launched = true;
                    if (MenuLook.arcane()) MenuLook.turn();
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
                ValierTweaks.LOG.error("[DevProgress] timed out");
                mc.shutdown();
                return;
            }
            if (mc.thePlayer == null || mc.theWorld == null || !built) return;
            mc.thePlayer.capabilities.isFlying = true;
            t++;
            int at = (t - 60) / LONG, in = (t - 60) % LONG - 12;
            if (t < 60) return;
            if (at >= ALL.size()) {
                quitting = true;
                ValierTweaks.LOG.info("[DevProgress] done; " + ValierScreen.LINES + " lines looked at, a long one is caught: " + caught);
                mc.shutdown();
                return;
            }
            String name = (String) ALL.get(at)[0];
            if (in == -12) {
                if (mc.currentScreen != null) mc.displayGuiScreen(null);
                ask = at;
            }
            ValierScreen g = mc.currentScreen instanceof ValierScreen ? (ValierScreen) mc.currentScreen : null;
            if (in == 16 && g == null) ValierTweaks.LOG.error("[DevProgress] FAIL no menu for " + name);
            if (g == null) return;
            if (in == 14 && name.endsWith("-tags")) ((GuiMachine) g).tagPage = true;
            if (in == 14 && name.endsWith("-sides")) ((GuiMachine) g).sidePage = true;
            if (in == 14 && name.equals("glass-stock")) ((GuiGlass) g).pictureTab(5);
            if (in == 18) {
                shot(mc, name + "-light");
                time(mc, g, name);
                turn(g, name);
            }
            if (in == 23) {
                shot(mc, name + "-arcane");
                time(mc, g, name);
            }
            if (in == 20 && name.equals("barrel-named")) { // the old line must fail the check, or the check is worth nothing
                org.lwjgl.opengl.GL11.glPushMatrix();
                org.lwjgl.opengl.GL11.glTranslatef(g.left(), g.top(), 0);
                caught = !g.inside("Channel: Uranium_235_Dust (1 barrel)", 8) && g.inside("Uranium_235_Dust (1 barrel)", 8);
                org.lwjgl.opengl.GL11.glPopMatrix();
            }
            if (in == 25) turn(g, name);
        }

        /** By a click on the button, as a player does it. */
        private static void turn(ValierScreen g, String name) {
            ValierScreen.Widget w = g.lookButton();
            if (w == null) return;
            boolean was = MenuLook.arcane();
            g.widgetClick(g.left() + w.x + 3, g.top() + w.y + 3, 0);
            if (was == MenuLook.arcane()) ValierTweaks.LOG.error("[DevProgress] FAIL the button did nothing in " + name);
        }

        private static void time(Minecraft mc, ValierScreen g, String name) {
            long best = Long.MAX_VALUE;
            for (int i = 0; i < 8; i++) {
                org.lwjgl.opengl.GL11.glFinish();
                long a = System.nanoTime();
                for (int k = 0; k < 10; k++) g.drawScreen(-50, -50, 0);
                org.lwjgl.opengl.GL11.glFinish();
                best = Math.min(best, System.nanoTime() - a);
            }
            ValierTweaks.LOG.info(String.format("[DevMenus] PERF %s %s: %.3f ms", name, g.arcane() ? "arcane" : "light", best / 1e7));
        }

        private static void shot(Minecraft mc, String name) {
            ScreenShotHelper.saveScreenshot(mc.mcDataDir, PREFIX + name + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
        }
    }
}
