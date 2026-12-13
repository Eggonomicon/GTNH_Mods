package com.valier.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.storage.BarrelSkin;
import com.valier.tweaks.storage.BarrelTier;
import com.valier.tweaks.storage.TileBarrel;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code gradlew runClient -PvalierDevClient=essence} (2.5.1, needs Thaumcraft in the dev run): barrels holding Ethereal
 * and Crystallized Essence of several aspects, in Classic and Sci-fi, so their labels show the aspect's name and icon;
 * then a barrel's menu. Screenshots in run/client/screenshots, then quit.
 */
public final class DevEssence {

    public static final boolean ENABLED = "essence".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    private static final String WORLD = "valier-devessence", PREFIX = "valier-essence-";
    static final String[] ASPECTS = { "ignis", "aqua", "perditio", "ordo", "terra", "aer", "vitreus", "lux" };

    static volatile boolean built;
    static volatile int baseX, baseY, baseZ, ask, done;

    private DevEssence() {}

    public static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new Client());
        FMLCommonHandler.instance()
            .bus()
            .register(new Server());
    }

    static ItemStack essence(String item, String aspect, int n) {
        Item i = cpw.mods.fml.common.registry.GameRegistry.findItem("Thaumcraft", item);
        if (i == null) return null;
        ItemStack s = new ItemStack(i, n);
        thaumcraft.api.aspects.Aspect a = thaumcraft.api.aspects.Aspect.getAspect(aspect);
        ((thaumcraft.api.aspects.IEssentiaContainerItem) i).setAspects(s, new thaumcraft.api.aspects.AspectList().add(a, 2));
        return s;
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
                build(w, p);
                built = true;
                return;
            }
            if (ask != done) {
                if (ask == 1) p.openGui(ValierTweaks.instance, ValierGui.BARREL, w, baseX, baseY, baseZ);
                done = ask;
            }
        }

        void build(WorldServer w, EntityPlayerMP p) {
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
            // Row 1 Classic, row 2 Sci-fi (Ethereal Essence); row 3 Dark oak (Crystallized Essence).
            int[] skins = { BarrelSkin.CLASSIC, BarrelSkin.SCIFI, BarrelSkin.DARK };
            for (int r = 0; r < skins.length; r++) {
                for (int k = 0; k < ASPECTS.length; k++) {
                    TileBarrel b = DevSkins.Server.barrel(w, baseX + k, baseY + r, baseZ, BarrelTier.BASIC, skins[r], ForgeDirection.SOUTH);
                    ItemStack s = essence(r == 2 ? "ItemCrystalEssence" : "ItemWispEssence", ASPECTS[k], 1);
                    if (b == null || s == null) continue;
                    b.store()
                        .insert(s, 64L * (k + 1) + 3 * r, false);
                    if (r == 0 && k == 2) DevSkins.Server.menu(w, p, b, com.valier.tweaks.storage.BarrelMenu.LOCK);
                }
            }
            ValierTweaks.LOG.info("[DevEssence] scene built at {} {} {}", baseX, baseY, baseZ);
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
                ValierTweaks.LOG.error("[DevEssence] timed out");
                mc.shutdown();
                return;
            }
            if (mc.thePlayer == null || mc.theWorld == null || !built) return;
            t++;
            mc.thePlayer.capabilities.isFlying = true;
            double x = baseX, y = baseY, z = baseZ;
            mc.gameSettings.hideGUI = t < 130;
            if (t < 130 && mc.currentScreen != null) mc.displayGuiScreen(null);
            if (t < 61) DevClient.camera(mc, x + 4.0, y + 1.6, z + 5.2, 180F, 4F); // the whole wall
            else if (t < 100) DevClient.camera(mc, x + 1.5, y + 1.0, z + 2.2, 180F, 6F); // close: Ignis, Aqua, Perditio
            else DevClient.camera(mc, x + 5.5, y + 1.6, z + 2.2, 180F, 2F); // close: Ordo..Lux
            if (shots == 0 && t >= 60) shot(mc, PREFIX + "1-wall.png");
            if (shots == 1 && t >= 98) shot(mc, PREFIX + "2-close-left.png");
            if (shots == 2 && t >= 128) shot(mc, PREFIX + "3-close-right.png");
            if (t == 132) ask = 1;
            if (t >= 136 && t < 150) org.lwjgl.input.Mouse.setCursorPosition(mc.displayWidth - 20, 20);
            if (shots == 3 && t >= 148) shot(mc, PREFIX + "4-barrel-menu.png");
            if (shots == 4 || t > 200) {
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
            ValierTweaks.LOG.info("[DevEssence] screenshot " + name);
        }
    }
}
