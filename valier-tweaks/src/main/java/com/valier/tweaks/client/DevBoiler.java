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

    /** 2.19.0: {@code -PvalierDevClient=steam} shows the steam machines instead. */
    static final boolean STEAM = "steam".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    /** 2.20.0: {@code -PvalierDevClient=solo}: the single block machines. */
    static final boolean SOLO = "solo".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    /** 2.22.0: {@code -PvalierDevClient=grand}: the large machines. */
    static final boolean GRAND = "grand".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    public static final boolean ENABLED = STEAM || SOLO || GRAND || "boiler".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    private static final String PREFIX = GRAND ? "valier-grand-" : SOLO ? "valier-solo-" : STEAM ? "valier-steam-" : "valier-boiler-", WORLD = "valier-devboiler";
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
            if (GRAND) {
                grand(w, p);
                return;
            }
            if (SOLO) {
                solo(w, p);
                return;
            }
            if (STEAM) {
                steam(w, p);
                return;
            }
            MachineShots.keep(w, PLAIN[0], y0, PLAIN[1], 0);
            MachineShots.keep(w, MAGIC[0], y0, MAGIC[1], 15_000);
            MachineShots.keep(w, SMALL[0], y0, SMALL[1], 0);
            MachineShots.keep(w, LARGE[0], y0, LARGE[1], 9000);
            MachineShots.full(w, LARGE[0], y0, LARGE[1]);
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

        private boolean magic;

        /** The large machines at work, 6 to a row, 14 blocks apart; on magic from the 25th picture on. */
        void grand(WorldServer w, EntityPlayerMP p) {
            int a = ask;
            if (a >= 20) magic = a == 20;
            for (com.valier.tweaks.machine.GrandKind k : com.valier.tweaks.machine.GrandKind.ALL)
                MachineShots.keepSolo(w, k.ordinal() % 6 * 14, y0, k.ordinal() / 6 * 14, magic ? 5 : 1, magic ? 3 : 0);
            if (a == done) return;
            if (a >= 1 && a <= 4) {
                int k = new int[] { 7, 22, 9, 24 }[a - 1];
                p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, k % 6 * 14, y0, k / 6 * 14);
            }
            done = a;
        }

        void buildGrand(WorldServer w) {
            for (int cx = -2; cx <= 6; cx++) for (int cz = -2; cz <= 5; cz++) w.theChunkProviderServer.loadChunk(cx, cz);
            for (int x = -16; x < 86; x++) for (int z = -14; z < 74; z++) if ((x * 7 + z * 13 & 3) != 0) w.setBlock(x, y0 - 1, z, Blocks.stonebrick, (x * 3 + z * 5 & 7) == 0 ? 2 : 0, 2);
            for (com.valier.tweaks.machine.GrandKind k : com.valier.tweaks.machine.GrandKind.ALL) MachineShots.grand(w, k.ordinal() % 6 * 14, y0, k.ordinal() / 6 * 14, k, 2, true);
            MachineShots.grand(w, 0, y0, 56, com.valier.tweaks.machine.GrandKind.SIFTER, 2, false);
            for (int i = 0; i < 5; i++) w.setBlock(12 + i * 2, y0, 56, ModBlocks.grandPart, i, 3);
            for (int i = 0; i < 7; i++) w.setBlock(12 + i * 2, y0, 59, ModBlocks.grandHatch, i, 3);
        }

        /** Every single block at work, 4 to a row, 6 blocks between rows; the first row again on magic behind them. */
        void solo(WorldServer w, EntityPlayerMP p) {
            for (com.valier.tweaks.machine.SoloKind k : com.valier.tweaks.machine.SoloKind.ALL)
                MachineShots.keepSolo(w, k.ordinal() % 4 * 2, y0 + 1, k.ordinal() / 4 * 6, 1, 0);
            for (int i = 0; i < 4; i++) MachineShots.keepSolo(w, 12 + 2 * i, y0 + 1, 0, 3 + i, i);
            int a = ask;
            if (a == done) return;
            if (a == 1) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, 18, y0 + 1, 0);
            else if (a >= 5 && a <= 7) { // 2.21.0: told what to make, and essentia
                int k = a == 5 ? com.valier.tweaks.machine.SoloKind.INFUSER.ordinal() : a == 6 ? com.valier.tweaks.machine.SoloKind.WORKTABLE.ordinal() : com.valier.tweaks.machine.SoloKind.TRANSPOSER.ordinal();
                p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, k % 4 * 2, y0 + 1, k / 4 * 6);
            } else if (a == 2) p.displayGUIChest((net.minecraft.inventory.IInventory) w.getTileEntity(12, y0, 10));
            done = a;
        }

        void buildSolo(WorldServer w) {
            for (int cx = -1; cx <= 2; cx++) for (int cz = -1; cz <= 6; cz++) w.theChunkProviderServer.loadChunk(cx, cz);
            for (com.valier.tweaks.machine.SoloKind k : com.valier.tweaks.machine.SoloKind.ALL) {
                int x = k.ordinal() % 4 * 2, z = k.ordinal() / 4 * 6;
                for (int h = -1; h < 2; h++) {
                    w.setBlock(x + h, y0, z, Blocks.stonebrick);
                    w.setBlock(x + h, y0, z + 1, Blocks.stonebrick);
                }
                MachineShots.solo(w, x, y0 + 1, z, k, 2);
            }
            for (int i = 0; i < 4; i++) {
                w.setBlock(12 + 2 * i, y0, 0, Blocks.stonebrick);
                MachineShots.solo(w, 12 + 2 * i, y0 + 1, 0, com.valier.tweaks.machine.SoloKind.ALL[new int[] { 5, 12, 14, 6 }[i]], i == 1 ? 4 : i == 2 ? 5 : 2);
            }
            w.setBlock(12, y0, 10, Blocks.chest);
            w.setBlock(13, y0, 10, Blocks.chest);
            for (int c = 0, n = 0; c < 2; c++) {
                net.minecraft.inventory.IInventory v = (net.minecraft.inventory.IInventory) w.getTileEntity(12 + c, y0, 10);
                for (int i = 0; i < 27 && n < com.valier.tweaks.machine.SoloKind.ALL.length + 11; i++, n++) {
                    int k = n - com.valier.tweaks.machine.SoloKind.ALL.length;
                    v.setInventorySlotContents(i, k < 0 ? com.valier.tweaks.machine.BlockSoloMachine.item(com.valier.tweaks.machine.SoloKind.ALL[n], 1)
                        : new ItemStack(ModBlocks.voltageCore, 1, 2 + k));
                }
            }
        }

        /** The steam machines: 5 long at work along z 0, on magic along z 16, then a 3 and a 7 long, idle and unfinished ones. */
        void steam(WorldServer w, EntityPlayerMP p) {
            for (int i = 0; i < 8; i++) {
                MachineShots.keepSteam(w, i * 7, y0, 0, true, 0);
                MachineShots.keepSteam(w, i * 7, y0, 16, true, 15_000);
            }
            MachineShots.keepSteam(w, 0, y0, 30, true, 0);
            MachineShots.keepSteam(w, 7, y0, 30, false, 0);
            int a = ask;
            if (a == done) return;
            if (a == 1) p.openGui(ValierTweaks.instance, ValierGui.STEAM_MACHINE, w, 14, y0 + 1, 16);
            else if (a == 2) p.openGui(ValierTweaks.instance, ValierGui.STEAM_MACHINE, w, 21, y0 + 1, 30);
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
            if (GRAND) {
                buildGrand(w);
                return;
            }
            if (SOLO) {
                buildSolo(w);
                return;
            }
            if (STEAM) {
                for (int cx = 0; cx <= 5; cx++) for (int cz = -2; cz <= 4; cz++) w.theChunkProviderServer.loadChunk(cx, cz);
                for (int x = 40; x < 70; x++) for (int z = -14; z < 44; z++) if ((x * 7 + z * 13 & 3) != 0) w.setBlock(x, y0 - 1, z, Blocks.stonebrick, 0, 2);
                for (com.valier.tweaks.machine.SteamKind k : com.valier.tweaks.machine.SteamKind.ALL) {
                    MachineShots.steam(w, k.ordinal() * 7, y0, 0, k, 5, true, 0);
                    MachineShots.steam(w, k.ordinal() * 7, y0, 16, k, 5, true, 3);
                    w.setBlock(-12 + k.ordinal(), y0 + 1, -4, ModBlocks.steamMachine, k.ordinal(), 3);
                    w.setBlock(-12 + k.ordinal(), y0, -4, ModBlocks.machinePart, k.ordinal() % 5, 3);
                }
                MachineShots.steam(w, 0, y0, 30, com.valier.tweaks.machine.SteamKind.HAMMER, 7, true, 0);
                MachineShots.steam(w, 7, y0, 30, com.valier.tweaks.machine.SteamKind.MACERATOR, 3, true, 0);
                MachineShots.steam(w, 21, y0, 30, com.valier.tweaks.machine.SteamKind.WASHER, 5, false, 0);
                return;
            }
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
        static final double[][] VIEW = GRAND ? grandViews() : SOLO ? soloViews() : STEAM ? steamViews() : new double[][] { { -4.9, 3.3, -2.7, -50, 9, 5000, 0 }, // front and side, day
            { 9.1, 3.3, -2.7, -50, 9, 13000, 0 }, // overclocked, dusk
            { 19.4, 4.4, 7.2, 126, 18, 13000, 0 }, // its back and tanks
            { .5, 2.6, -4.4, 0, 2, 5000, 0 }, // the front
            { 8.0, 6.0, 15.0, 0, 20, 5000, 0 }, // the shortest and the longest
            { -10.0, 2.0, -7.4, 0, 12, 5000, 0 }, // the blocks
            { 23.6, 4.6, -2.6, -48, 18, 5000, 4 }, // outlines of what is missing
            { 8.0, 3.2, -5.2, -40, 10, 14500, 1 }, // menus
            { 8.0, 3.2, -5.2, -40, 10, 14500, 11 }, { 22.5, 5.0, -5.0, -40, 24, 5000, 2 }, { -10.5, 1.9, -8.3, 0, 8, 5000, 3 } };
        static final String[] NAME = GRAND ? grandNames() : SOLO ? soloNames() : STEAM ? steamNames() : new String[] { "1-running", "2-overclocked", "3-overclocked-back", "4-front", "5-sizes", "6-blocks", "7-outlines", "8-menu", "9-menu-tags",
            "10-menu-build", "11-menu-well" };
        static final int EACH = 34;

        static double[][] grandViews() {
            double[][] v = new double[60][];
            for (int i = 0; i < 24; i++) {
                double x = i % 6 * 14, z = i / 6 * 14;
                v[i] = new double[] { x - 6.2, 5.6, z - 5.8, -41, 19, 5000, i == 0 ? 21 : 0 };
                v[24 + i] = new double[] { x - 6.2, 5.6, z - 5.8, -41, 19, 13400, i == 0 ? 20 : 0 };
            }
            for (int i = 0; i < 4; i++) v[48 + i] = new double[] { i * 28 / 2 + 6.6, 5.6, 10.8, 139, 19, 5000, 0 }; // backs
            v[52] = new double[] { -5.0, 5.0, 51, -41, 19, 5000, 0 }; // unfinished
            v[53] = new double[] { 18.5, 3.6, 51.5, 0, 18, 5000, 0 }; // blocks and hatches
            for (int i = 0; i < 4; i++) { // by machines 7, 22 and 9, near enough for their menus
                int k = new int[] { 7, 22, 9, 9 }[i];
                v[54 + i] = new double[] { k % 6 * 14, 5, k / 6 * 14 - 7, 0, 25, 5000, i < 3 ? i + 1 : 11 };
            }
            v[58] = new double[] { 35, 30, -22, 0, 38, 5000, 0 }; // all of them
            v[59] = new double[] { 35, 26, -20, 0, 34, 14500, 0 };
            return v;
        }

        static String[] grandNames() {
            String[] n = new String[60];
            for (com.valier.tweaks.machine.GrandKind k : com.valier.tweaks.machine.GrandKind.ALL) {
                n[k.ordinal()] = String.format("a%02d-%s", k.ordinal(), k.id);
                n[24 + k.ordinal()] = String.format("b%02d-%s-magic", k.ordinal(), k.id);
            }
            for (int i = 0; i < 4; i++) n[48 + i] = "c-back" + i;
            n[52] = "d-unfinished";
            n[53] = "e-blocks";
            n[54] = "f-menu-cryo";
            n[55] = "f-menu-purifier";
            n[56] = "f-menu-crafter";
            n[57] = "f-menu-crafter-tags";
            n[58] = "g-all";
            n[59] = "g-all-night";
            return n;
        }

        static double[][] soloViews() {
            double[][] v = new double[22][];
            for (int i = 0; i < 13; i++) v[i] = new double[] { 1.9, 3.35, i * 6 - 3.6, -20, 18, 5000, 0 };
            v[13] = new double[] { 14, 3.5, -4.2, -16, 18, 13500, 0 }; // tiers and overclocks, at dusk
            v[14] = new double[] { 5.5, 3.6, 5.0, 160, 20, 5000, 0 }; // their backs
            v[15] = new double[] { 16, 3.5, -4.2, 0, 18, 14500, 1 };
            v[16] = new double[] { 16, 3.5, -4.2, 0, 18, 14500, 11 };
            v[17] = new double[] { 12, 3.5, 7, 0, 18, 5000, 2 };
            v[18] = new double[] { 2, 3.5, 63, 0, 18, 5000, 5 };
            v[19] = new double[] { 2, 3.5, 63, 0, 18, 5000, 11 };
            v[20] = new double[] { 2, 3.5, 57, 0, 18, 5000, 6 };
            v[21] = new double[] { 2, 3.5, 63, 0, 18, 5000, 7 };
            return v;
        }

        static String[] soloNames() {
            String[] n = new String[22];
            for (int i = 0; i < 13; i++) n[i] = "row" + i;
            n[13] = "overclocked";
            n[14] = "backs";
            n[15] = "menu";
            n[16] = "menu-tags";
            n[17] = "items";
            n[18] = "menu-infuser";
            n[19] = "menu-infuser-tags";
            n[20] = "menu-worktable";
            n[21] = "menu-transposer";
            return n;
        }

        static double[][] steamViews() {
            double[][] v = new double[17][];
            for (int i = 0; i < 8; i++) {
                v[i] = new double[] { i * 7 - 3.4, 3.7, -3.3, -42, 16, 5000, 0 };
                v[8 + i] = v[i];
            }
            for (int i = 0; i < 4; i++) v[8 + i] = new double[] { i * 14 + 2.5, 5.2, 9.0, 0, 18, 13200, 0 }; // on magic, two at once
            v[12] = new double[] { 3.5, 6.0, 23.5, 0, 26, 5000, 0 }; // sizes
            v[13] = new double[] { -8.0, 2.4, -8.6, 0, 9, 5000, 0 }; // the blocks
            v[14] = new double[] { 14.5, 3.2, 10, 0, 10, 14500, 1 };
            v[15] = new double[] { 14.5, 3.2, 10, 0, 10, 14500, 11 };
            v[16] = new double[] { 18, 4, 25, -30, 20, 5000, 2 };
            return v;
        }

        static String[] steamNames() {
            String[] n = new String[17];
            for (com.valier.tweaks.machine.SteamKind k : com.valier.tweaks.machine.SteamKind.ALL) n[k.ordinal()] = "1" + k.ordinal() + "-" + k.id;
            for (int i = 0; i < 4; i++) n[8 + i] = "2" + i + "-overclocked";
            n[12] = "3-sizes";
            n[13] = "4-blocks";
            n[14] = "5-menu";
            n[15] = "6-menu-tags";
            n[16] = "7-menu-build";
            return n;
        }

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
                boolean menu = want > 0 && want != 4 && want < 20;
                mc.gameSettings.hideGUI = !menu;
                if (!menu && mc.currentScreen != null) mc.displayGuiScreen(null);
                if (in < 0) return;
                if (in == 2 && want > 0 && want != 11) ask = want;
                if (in == 6 && want == 11 && mc.currentScreen instanceof GuiMachine) ((GuiMachine) mc.currentScreen).tagPage = true;
                if (menu && in > 4) org.lwjgl.input.Mouse.setCursorPosition(mc.displayWidth - 20, 20);
                if (in == EACH - 4) {
                    ScreenShotHelper.saveScreenshot(mc.mcDataDir, PREFIX + NAME[shot] + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
                    ValierTweaks.LOG.info("[DevBoiler] screenshot " + NAME[shot]);
                    if (menu && want != 1 && want != 5 && !(GRAND && want == 3) && mc.currentScreen != null) mc.thePlayer.closeScreen();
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
