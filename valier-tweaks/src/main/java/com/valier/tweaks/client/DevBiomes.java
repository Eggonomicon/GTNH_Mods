package com.valier.tweaks.client;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.init.Blocks;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.DimensionManager;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.moon.MoonBiomes;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code gradlew runClient -PvalierDevClient=biomes} (2.8.0): the planets' biome colours. Three strips of our grass,
 * moss, leaves, plants and water, each across the edge of two biomes (the left half one, the right half the other), so
 * the screenshots show each biome's tints and how they blend over the edge. Screenshots in run/client/screenshots.
 */
public final class DevBiomes {

    public static final boolean ENABLED = "biomes".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    private static final String WORLD = "valier-devbiomes", PREFIX = "valier-biomes-";
    static volatile boolean built;
    static volatile int baseY;

    private DevBiomes() {}

    public static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new Client());
        FMLCommonHandler.instance()
            .bus()
            .register(new Server());
    }

    /** The strips: {left biome, right biome}, Moon first (Mars, Phobos and Deimos join in 2.9.0). */
    static BiomeGenBase[][] pairs() {
        return new BiomeGenBase[][] { { MoonBiomes.forest, MoonBiomes.glowcap }, { MoonBiomes.meadows, MoonBiomes.lakes },
            { MoonBiomes.frost, MoonBiomes.mossCraters } };
    }

    static final int STRIP = 14, WIDTH = 32;

    static BiomeGenBase biomeAt(int x, int z) {
        BiomeGenBase[][] p = pairs();
        int s = Math.max(0, Math.min(p.length - 1, z / STRIP));
        return p[s][x < WIDTH / 2 ? 0 : 1];
    }

    /** Sets the biome of every column of the scene in a world's chunks. */
    static void biomes(net.minecraft.world.World w) {
        int strips = pairs().length;
        for (int x = 0; x < WIDTH; x++) for (int z = 0; z < strips * STRIP; z++) {
            Chunk c = w.getChunkFromBlockCoords(x, z);
            byte[] b = c.getBiomeArray();
            BiomeGenBase bio = biomeAt(x, z);
            if (bio != null) b[(z & 15) << 4 | (x & 15)] = (byte) bio.biomeID;
        }
    }

    public static final class Server {

        private int wait;

        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || built) return;
            WorldServer w = DimensionManager.getWorld(0);
            if (w == null || w.playerEntities.isEmpty() || ++wait < 40) return;
            if (!MoonBiomes.made()) {
                ValierTweaks.LOG.error("[DevBiomes] the Moon biomes weren't made");
                built = true;
                return;
            }
            for (int cx = -1; cx <= 3; cx++) for (int cz = -1; cz <= 3; cz++) w.theChunkProviderServer.loadChunk(cx, cz);
            w.getGameRules()
                .setOrCreateGameRule("doDaylightCycle", "false");
            w.getGameRules()
                .setOrCreateGameRule("doMobSpawning", "false");
            w.setWorldTime(6000);
            baseY = w.getHeightValue(0, 0);
            int g = baseY - 1;
            biomes(w);
            for (int s = 0; s < pairs().length; s++) {
                int z0 = s * STRIP;
                for (int x = 0; x < WIDTH; x++) {
                    for (int dz = 0; dz < 3; dz++) put(w, x, g, z0 + dz, ModBlocks.alienGrass); // alien grass
                    for (int dz = 3; dz < 6; dz++) put(w, x, g, z0 + dz, ModBlocks.lunarMoss); // lunar moss
                    put(w, x, baseY, z0 + 4, ModBlocks.silverLeaves); // a hedge of Silverwood leaves
                    for (int dz = 6; dz < 9; dz++) put(w, x, g, z0 + dz, ModBlocks.alienGrass);
                    Block plant = x % 4 == 0 ? ModBlocks.alienFern : x % 4 == 1 ? ModBlocks.moonReeds : x % 4 == 2 ? ModBlocks.frostFern : ModBlocks.glowVine;
                    put(w, x, baseY, z0 + 7, plant); // plants on grass
                    if (s == 0 && x % 8 == 4) w.setBlock(x, baseY, z0 + 8, Blocks.tallgrass, 1, 2); // vanilla, to compare
                    for (int dz = 9; dz < 12; dz++) put(w, x, g, z0 + dz, Blocks.water); // a pool across the edge
                    put(w, x, g - 1, z0 + 10, Blocks.stone);
                }
            }
            built = true;
            ValierTweaks.LOG.info("[DevBiomes] scene built at y {}", baseY);
        }

        static void put(WorldServer w, int x, int y, int z, Block b) {
            if (b != null) w.setBlock(x, y, z, b, 0, 2);
        }
    }

    public static final class Client {

        private boolean launched, quitting, closing, tinted;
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
            if (++ticks > 20 * 60 * 4) {
                ValierTweaks.LOG.error("[DevBiomes] timed out");
                mc.shutdown();
                return;
            }
            if (mc.thePlayer == null || mc.theWorld == null || !built) return;
            t++;
            if (!tinted && t > 20) { // the client's chunks get the same biomes, then redraw
                biomes(mc.theWorld);
                mc.renderGlobal.markBlockRangeForRenderUpdate(-2, 0, -2, WIDTH + 2, 16, pairs().length * STRIP + 2);
                tinted = true;
                for (int x = 0; x < 4; x++) ValierTweaks.LOG.info("[DevBiomes] client at {} {} {}: {} tint {} light {} sky {} brightness {}", x, baseY, 7,
                    mc.theWorld.getBlock(x, baseY, 7).getUnlocalizedName(), Integer.toHexString(mc.theWorld.getBlock(x, baseY, 7)
                        .colorMultiplier(mc.theWorld, x, baseY, 7)), mc.theWorld.getBlockLightValue(x, baseY, 7),
                    mc.theWorld.getSavedLightValue(net.minecraft.world.EnumSkyBlock.Sky, x, baseY, 7), Integer.toHexString(mc.theWorld.getBlock(x, baseY, 7)
                        .getMixedBrightnessForBlock(mc.theWorld, x, baseY, 7)));
            }
            mc.thePlayer.capabilities.isFlying = true;
            mc.gameSettings.hideGUI = true;
            if (mc.currentScreen != null) mc.displayGuiScreen(null);
            double y = baseY;
            if (t < 80) DevClient.camera(mc, WIDTH / 2.0, y + 34, pairs().length * STRIP / 2.0, 0F, 90F); // from above
            else if (t < 110) DevClient.camera(mc, WIDTH / 2.0, y + 7, -5, 0F, 38F); // Silverwood | Glowcap
            else if (t < 140) DevClient.camera(mc, WIDTH / 2.0, y + 7, STRIP - 5, 0F, 38F); // Starbloom | Mare Lakes
            else DevClient.camera(mc, WIDTH / 2.0, y + 7, 2 * STRIP - 5, 0F, 38F); // Frost Hollows | Moss Craters
            if (shots == 0 && t >= 78) shot(mc, PREFIX + "moon-1-above.png");
            if (shots == 1 && t >= 108) shot(mc, PREFIX + "moon-2-silverwood-glowcap.png");
            if (shots == 2 && t >= 138) shot(mc, PREFIX + "moon-3-meadows-lakes.png");
            if (shots == 3 && t >= 168) shot(mc, PREFIX + "moon-4-frost-moss.png");
            if (shots == 4 || t > 220) {
                mc.theWorld.sendQuittingDisconnectingPacket();
                mc.loadWorld((WorldClient) null);
                mc.displayGuiScreen(new GuiMainMenu());
                quitting = true;
            }
        }

        void shot(Minecraft mc, String name) {
            shots++;
            ScreenShotHelper.saveScreenshot(mc.mcDataDir, name, mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
            ValierTweaks.LOG.info("[DevBiomes] screenshot " + name);
        }
    }
}
