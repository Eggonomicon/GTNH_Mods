package com.valier.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.storage.BarrelSkin;
import com.valier.tweaks.storage.BarrelTier;
import com.valier.tweaks.storage.TileBarrel;
import com.valier.tweaks.storage.TileBarrelController;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code gradlew runClient -PvalierDevClient=skins} (2.4.4): the barrel skins ({@link BarrelSkin}) in a fresh flat
 * creative world, then screenshots in run/client/screenshots and quit.
 * <ol>
 * <li>A wall: a row per skin (Classic at the bottom, then Dark oak, Machine hull, Gilded), a barrel of every tier
 * holding something (the labels on them) and the skin's Barrel Controller at the end.</li>
 * <li>Each skin from above and to one side (tops and sides): a Basic, an EV and a Creative barrel and the
 * controller.</li>
 * <li>Skinned items: in the hand, in the hotbar and on the ground.</li>
 * <li>A Gilded barrel's menu (then the mouse on its Look button: the tooltip) and a Machine hull controller's menu
 * (the mouse on its Look button).</li>
 * </ol>
 */
public final class DevSkins {

    public static final boolean ENABLED = "skins".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    /** The skins shown, one row each: every one there is. */
    static final int[] SKINS = new int[BarrelSkin.COUNT];
    static {
        for (int k = 0; k < SKINS.length; k++) SKINS[k] = k;
    }
    static final String PREFIX = "valier-skins-";
    private static final String WORLD = "valier-devskins";
    /** The wall's columns: the 8 tiers, a gap, the controller; the side groups stand from x + GROUPS_X. */
    static final int CONTROLLER_X = 9, GROUPS_X = 24, GROUP_DZ = 16;

    static volatile boolean built;
    static volatile int baseX, baseY, baseZ;
    /** What the client asks the server's thread to do next: 1 the items, 2 the barrel's menu, 3 the controller's menu. */
    static volatile int ask, done;

    private DevSkins() {}

    public static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new Client());
        FMLCommonHandler.instance()
            .bus()
            .register(new Server());
    }

    /** The barrel whose menu is shot: the LV one in the top row. */
    static int[] menuBarrel() {
        return new int[] { baseX + BarrelTier.LV, baseY + SKINS.length - 1, baseZ };
    }

    /** The controller whose menu is shot: the third row's. */
    static int[] menuController() {
        return new int[] { baseX + CONTROLLER_X, baseY + Math.min(2, SKINS.length - 1), baseZ };
    }

    // ---- the server's side ------------------------------------------------------------------------------------------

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
            if (a == 1) items(w, p);
            if (a == 2) {
                int[] b = menuBarrel();
                p.openGui(ValierTweaks.instance, ValierGui.BARREL, w, b[0], b[1], b[2]);
            }
            if (a == 3) {
                int[] c = menuController();
                p.openGui(ValierTweaks.instance, ValierGui.BARREL_CONTROLLER, w, c[0], c[1], c[2]);
            }
            done = a;
        }

        void build(WorldServer w) {
            for (int cx = -1; cx <= 3; cx++) for (int cz = -1; cz <= 6; cz++) w.theChunkProviderServer.loadChunk(cx, cz);
            w.getGameRules()
                .setOrCreateGameRule("doDaylightCycle", "false");
            w.getGameRules()
                .setOrCreateGameRule("doMobSpawning", "false");
            net.minecraft.server.MinecraftServer.getServer()
                .func_147139_a(net.minecraft.world.EnumDifficulty.PEACEFUL); // no slimes in the shots
            w.setWorldTime(6000);
            baseX = 0;
            baseZ = 0;
            baseY = w.getHeightValue(0, 0);
            EntityPlayerMP player = (EntityPlayerMP) w.playerEntities.get(0);
            ItemStack[] fill = { new ItemStack(Blocks.cobblestone), new ItemStack(Items.iron_ingot), new ItemStack(Items.redstone),
                new ItemStack(Blocks.log, 1, 1), new ItemStack(Items.diamond), new ItemStack(Blocks.glass), new ItemStack(Items.gold_ingot) };
            for (int k = 0; k < SKINS.length; k++) {
                int y = baseY + k, skin = SKINS[k];
                for (int t = 0; t < BarrelTier.METAS; t++) {
                    TileBarrel b = barrel(w, baseX + t, y, baseZ, t, skin, ForgeDirection.SOUTH);
                    if (b == null) continue;
                    if (t == BarrelTier.CREATIVE) b.store()
                        .set(new ItemStack(Items.ender_pearl));
                    else b.store()
                        .insert(fill[t], b.store()
                            .capacity() * (t + 1 + k) / 12, false);
                    if (t == BarrelTier.HV) menu(w, player, b, com.valier.tweaks.storage.BarrelMenu.LOCK); // its mark
                    if (t == BarrelTier.MV) menu(w, player, b, com.valier.tweaks.storage.BarrelMenu.VOID); // its mark
                }
                controller(w, baseX + CONTROLLER_X, y, baseZ, skin, ForgeDirection.SOUTH);
                // Seen from above and to one side: Basic, EV and Creative barrels and the controller.
                int gx = baseX + GROUPS_X, gz = baseZ + k * GROUP_DZ;
                barrel(w, gx, baseY, gz, BarrelTier.BASIC, skin, ForgeDirection.NORTH);
                barrel(w, gx + 2, baseY, gz, BarrelTier.EV, skin, ForgeDirection.NORTH);
                barrel(w, gx + 4, baseY, gz, BarrelTier.CREATIVE, skin, ForgeDirection.NORTH);
                controller(w, gx + 6, baseY, gz, skin, ForgeDirection.NORTH);
            }
            ValierTweaks.LOG.info("[DevSkins] scene built at {} {} {}", baseX, baseY, baseZ);
        }

        /** A menu button pressed as its player would (Lock, Void). */
        static void menu(WorldServer w, EntityPlayerMP p, TileBarrel b, int action) {
            Object m = com.valier.tweaks.storage.BarrelMenu.server(p, w, b.xCoord, b.yCoord, b.zCoord);
            if (m instanceof com.valier.tweaks.storage.BarrelMenu) ((com.valier.tweaks.storage.BarrelMenu) m).apply(p, action, 0, 0, null, null);
        }

        static TileBarrel barrel(WorldServer w, int x, int y, int z, int tier, int skin, ForgeDirection front) {
            w.setBlock(x, y, z, ModBlocks.barrel, tier, 3);
            TileEntity te = w.getTileEntity(x, y, z);
            if (!(te instanceof TileBarrel)) return null;
            TileBarrel b = (TileBarrel) te;
            b.facing = front.ordinal(); // its front toward the camera
            b.skin = skin;
            b.store();
            w.markBlockForUpdate(x, y, z);
            return b;
        }

        static void controller(WorldServer w, int x, int y, int z, int skin, ForgeDirection front) {
            w.setBlock(x, y, z, ModBlocks.barrelController, 0, 3);
            TileEntity te = w.getTileEntity(x, y, z);
            if (!(te instanceof TileBarrelController)) return;
            ((TileBarrelController) te).facing = front.ordinal();
            ((TileBarrelController) te).skin = skin;
            w.markBlockForUpdate(x, y, z);
        }

        /** The hotbar: a barrel and a controller of each skin; a Machine hull LV barrel in the hand; two on the ground. */
        static void items(WorldServer w, EntityPlayerMP p) {
            int last = SKINS[SKINS.length - 1];
            for (int k = 0; k < Math.min(4, SKINS.length); k++) {
                p.inventory.setInventorySlotContents(k * 2, BarrelSkin.set(new ItemStack(ModBlocks.barrel, 1, BarrelTier.LV), SKINS[k]));
                p.inventory.setInventorySlotContents(k * 2 + 1, BarrelSkin.set(new ItemStack(ModBlocks.barrelController), SKINS[k]));
            }
            p.inventory.setInventorySlotContents(8, BarrelSkin.set(new ItemStack(ModBlocks.barrel, 16, BarrelTier.IV), last));
            p.inventory.currentItem = Math.min(2, SKINS.length - 1) * 2;
            p.inventoryContainer.detectAndSendChanges();
            drop(w, baseX + 3.5, baseY, baseZ + 3.0, BarrelSkin.set(new ItemStack(ModBlocks.barrel, 1, BarrelTier.HV), last));
            drop(w, baseX + 5.5, baseY, baseZ + 3.0, BarrelSkin.set(new ItemStack(ModBlocks.barrelController), SKINS[1 % SKINS.length]));
        }

        static void drop(WorldServer w, double x, double y, double z, ItemStack s) {
            EntityItem e = new EntityItem(w, x, y + 0.1, z, s);
            e.motionX = e.motionY = e.motionZ = 0;
            e.delayBeforeCanPickup = 32767; // stays put for the shot
            e.lifespan = 20 * 60 * 10;
            w.spawnEntityInWorld(e);
        }
    }

    // ---- the client's side ------------------------------------------------------------------------------------------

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
                ValierTweaks.LOG.error("[DevSkins] timed out");
                mc.shutdown();
                return;
            }
            if (mc.thePlayer == null || mc.theWorld == null || !built) return;
            t++;
            mc.thePlayer.capabilities.isFlying = true;
            double x = baseX, y = baseY, z = baseZ;
            int u = t - 20 * (SKINS.length - 4); // the later steps, after one group shot per skin
            boolean menus = u >= 176;
            mc.gameSettings.hideGUI = u < 150;
            if (!menus && mc.currentScreen != null) mc.displayGuiScreen(null);
            // The wall faces south: looking north at it, the tiers run left to right, the controllers on the right.
            if (t < 61) DevClient.camera(mc, x + 5.0, y + 2.2, z + 7.5, 180F, 4F);
            else if (u < 141) { // each skin's group, from above and to the north-west
                int k = (t - 61) / 20;
                DevClient.camera(mc, x + GROUPS_X + 0.5, y + 3.0, z + k * GROUP_DZ - 3.4, -36F, 30F);
            } else if (u < 176) DevClient.camera(mc, x + 5.0, y + 1.8, z + 6.0, 180F, 14F); // the items
            else if (u < 208) DevClient.camera(mc, x + 1.5, y + 3.6, z + 4.0, 180F, 8F); // by the Gilded LV barrel
            else DevClient.camera(mc, x + CONTROLLER_X + 0.5, y + 2.6, z + 4.0, 180F, 8F); // by the Machine hull controller

            if (shots == 0 && t >= 60) shot(mc, PREFIX + "1-wall.png");
            for (int k = 0; k < SKINS.length; k++) {
                if (shots == 1 + k && t >= 80 + 20 * k)
                    shot(mc, PREFIX + (2 + k) + "-" + BarrelSkin.NAMES[SKINS[k]].toLowerCase()
                        .replace(' ', '-') + ".png");
            }
            if (u == 145) ask = 1;
            if (u == 160) { // sneak + wheel once with the Machine hull barrel in hand: Gilded, "Look: Gilded" by the hotbar
                ValierTweaks.NET.sendToServer(new BarrelSkin.Scroll(1));
                SkinHud.shownAt = System.currentTimeMillis();
            }
            if (u >= 150 && u < 176) mc.thePlayer.inventory.currentItem = Math.min(2, SKINS.length - 1) * 2; // the third skin in hand
            if (shots == 1 + SKINS.length && (u >= 172 && done == 1 || u >= 175)) shot(mc, PREFIX + (2 + SKINS.length) + "-items.png");
            if (u == 180) ask = 2;
            if (u >= 184 && u < 194) org.lwjgl.input.Mouse.setCursorPosition(mc.displayWidth - 20, 20); // no tooltip
            int n = 2 + SKINS.length; // the shots so far
            if (shots == n && u >= 192) menuShot(mc, GuiBarrel.class, PREFIX + (n + 1) + "-barrel-menu.png");
            if (u >= 194 && u < 208) hover(mc, 176, 222, 68 + 9, 48 + 9);
            if (shots == n + 1 && u >= 204) menuShot(mc, GuiBarrel.class, PREFIX + (n + 2) + "-look-tooltip.png");
            if (u == 208 && mc.currentScreen != null) mc.thePlayer.closeScreen();
            if (u == 212) ask = 3;
            if (u >= 220 && u < 232) hover(mc, 176, 128, 150 + 9, 44 + 9);
            if (shots == n + 2 && u >= 228) menuShot(mc, GuiBarrelController.class, PREFIX + (n + 3) + "-controller-menu.png");
            if (shots == n + 3 || u > 270) {
                if (mc.currentScreen != null) mc.thePlayer.closeScreen();
                mc.theWorld.sendQuittingDisconnectingPacket();
                mc.loadWorld((WorldClient) null);
                mc.displayGuiScreen(new GuiMainMenu());
                quitting = true;
            }
        }

        /** The mouse on a menu's widget: (wx, wy) in a menu of w x h, centred on the screen (its tooltip shows). */
        static void hover(Minecraft mc, int w, int h, int wx, int wy) {
            if (mc.currentScreen == null) return;
            ScaledResolution sr = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
            int f = sr.getScaleFactor();
            int sx = (sr.getScaledWidth() - w) / 2 + wx, sy = (sr.getScaledHeight() - h) / 2 + wy;
            org.lwjgl.input.Mouse.setCursorPosition(sx * f, mc.displayHeight - sy * f - 1);
        }

        void menuShot(Minecraft mc, Class<?> menu, String name) {
            if (!menu.isInstance(mc.currentScreen)) ValierTweaks.LOG.warn("[DevSkins] {} isn't open ({}); shot anyway", menu.getSimpleName(),
                mc.currentScreen);
            shot(mc, name);
        }

        void shot(Minecraft mc, String name) {
            shots++;
            ScreenShotHelper.saveScreenshot(mc.mcDataDir, name, mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
            ValierTweaks.LOG.info("[DevSkins] screenshot " + name);
        }
    }
}
