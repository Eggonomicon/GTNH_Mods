package com.valier.tweaks.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Blocks;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.common.DimensionManager;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.planet.BossSpec;
import com.valier.tweaks.planet.EntityValierBoss;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code gradlew runClient -PvalierDevClient=bosses} (2.10.0): band I's fourteen bosses in a row on a flat world, each
 * held in place, a screenshot of each (the first with the boss bar), then quits. Needs Galacticraft and what it needs
 * (dependencies.gradle adds them for this mode). Screenshots in run/client/screenshots.
 */
public final class DevBosses {

    public static final boolean ENABLED = "bosses".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    private static final String WORLD = "valier-devbosses", PREFIX = "valier-boss-";
    static final int GAP = Integer.getInteger("valiertweaks.devbosses.gap", 12), Z = 12; // 2.11.0: -Dvaliertweaks.devbosses.gap=40 frames one boss at a time
    /** 2.11.0: -Dvaliertweaks.devbosses.band=2 shoots only band II's bosses (all of them without it). */
    static final BossSpec[] SPECS = specs();
    static BossSpec[] specs() {
        String band = System.getProperty("valiertweaks.devbosses.band", "");
        List<BossSpec> l = new ArrayList<>();
        for (BossSpec s : BossSpec.values()) if (band.isEmpty() || String.valueOf(s.band()).equals(band)) l.add(s);
        return l.toArray(new BossSpec[0]);
    }
    static volatile boolean built;
    static volatile int baseY;

    private DevBosses() {}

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
        private final List<EntityLiving> held = new ArrayList<>();

        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            WorldServer w = DimensionManager.getWorld(0);
            if (w == null) return;
            if (built) { // each stays where it stands, facing the camera
                for (int i = 0; i < held.size(); i++) {
                    EntityLiving e = held.get(i);
                    e.setPositionAndRotation(i * GAP + 0.5, baseY + (((EntityValierBoss) e).flies() ? 2 : 0), Z + 0.5, 180F, 0F);
                    e.rotationYawHead = e.renderYawOffset = 180F;
                    e.motionX = e.motionY = e.motionZ = 0;
                    e.setAttackTarget(null);
                    e.setHealth(e.getMaxHealth() * 0.8F);
                }
                return;
            }
            if (w.playerEntities.isEmpty() || ++wait < 40) return;
            w.getGameRules()
                .setOrCreateGameRule("doDaylightCycle", "false");
            w.getGameRules()
                .setOrCreateGameRule("doMobSpawning", "false");
            w.setWorldTime(6000);
            int n = SPECS.length;
            for (int cx = -1; cx <= n * GAP / 16 + 1; cx++) for (int cz = -1; cz <= 2; cz++) w.theChunkProviderServer.loadChunk(cx, cz);
            baseY = w.getHeightValue(0, Z);
            for (int x = -4; x < n * GAP; x++) for (int z = Z - 6; z <= Z + 4; z++) w.setBlock(x, baseY - 1, z, Blocks.grass, 0, 2);
            for (int k = 0; k < SPECS.length; k++) {
                BossSpec s = SPECS[k];
                EntityValierBoss b = EntityValierBoss.make(s, w);
                b.setLocationAndAngles(k * GAP + 0.5, baseY, Z + 0.5, 180F, 0F);
                b.func_110163_bv(); // persistent
                w.spawnEntityInWorld(b);
                held.add(b);
            }
            built = true;
            ValierTweaks.LOG.info("[DevBosses] {} bosses at y {}", held.size(), baseY);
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
                    mc.gameSettings.fancyGraphics = true;
                    mc.getSaveLoader()
                        .deleteWorldDirectory(WORLD);
                    WorldSettings s = new WorldSettings(0L, WorldSettings.GameType.CREATIVE, false, false, WorldType.FLAT);
                    s.enableCommands();
                    mc.launchIntegratedServer(WORLD, WORLD, s);
                }
                return;
            }
            if (++ticks > 20 * 60 * 5) {
                ValierTweaks.LOG.error("[DevBosses] timed out");
                mc.shutdown();
                return;
            }
            if (mc.thePlayer == null || mc.theWorld == null || !built) return;
            t++;
            mc.thePlayer.capabilities.isFlying = true;
            if (mc.currentScreen != null) mc.displayGuiScreen(null);
            int n = SPECS.length, i = (t - 60) / 30;
            double y = baseY;
            if (t < 60) DevClient.camera(mc, (n - 1) * GAP / 2.0, y + 30, Z - 30, 0F, 35F); // the row
            else if (i < n) {
                BossSpec s = SPECS[i];
                double back = (GAP > 12 ? 3 : 5) + s.width * s.scale * (GAP > 12 ? 1.6 : 2.2);
                DevClient.camera(mc, i * GAP + 0.5, y + 1.6 + s.height * s.scale * 0.5, Z + 0.5 - back, 0F, 8F);
            }
            mc.gameSettings.hideGUI = !(t >= 60 && i == 0); // the first close-up shows the boss bar
            if (shots == 0 && t >= 58) shot(mc, PREFIX + "0-row.png");
            if (shots >= 1 && shots <= n && t >= 58 + shots * 30) shot(mc, PREFIX + (SPECS[shots - 1].ordinal() + 1) + "-" + SPECS[shots - 1].key + ".png");
            if (shots == n + 1 || t > 60 + n * 30 + 60) {
                mc.theWorld.sendQuittingDisconnectingPacket();
                mc.loadWorld((WorldClient) null);
                mc.displayGuiScreen(new GuiMainMenu());
                quitting = true;
            }
        }

        void shot(Minecraft mc, String name) {
            shots++;
            ScreenShotHelper.saveScreenshot(mc.mcDataDir, name, mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
            ValierTweaks.LOG.info("[DevBosses] screenshot " + name);
        }
    }
}
