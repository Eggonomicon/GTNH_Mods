package com.valier.tweaks.client;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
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
import com.valier.tweaks.grid.GridNets;
import com.valier.tweaks.grid.TileGrid;
import com.valier.tweaks.grid.TileGridCell;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.PipeKind;
import com.valier.tweaks.pipe.PipeTier;
import com.valier.tweaks.pipe.TileConduit;
import com.valier.tweaks.pipe.TilePipe;
import com.valier.tweaks.storage.BarrelSkin;
import com.valier.tweaks.storage.TileBarrel;
import com.valier.tweaks.storage.TileBarrelController;
import com.valier.tweaks.storage.TileFluidBarrel;
import com.valier.tweaks.storage.TileTankBarrel;
import com.valier.tweaks.storage.TileTankController;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code gradlew runClient -PvalierDevClient=arcane} (2.28.0): pictures of the arcane pipes, conduits, Grid, Loot Spawner, XP
 * Crafter and barrels in a fresh flat creative world, by day and by night, then it quits. With {@code -PvalierAngelica} in the
 * user's shader pack.
 */
public final class DevArcane {

    public static final boolean ENABLED = "arcane".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    static final String PREFIX = "progress-arcane-look-";
    private static final String WORLD = "valier-devarcane";
    static volatile boolean built;
    static volatile int time = 6000, baseY;

    /** {x, y, z, yaw, pitch, night}, looking from there; the names. */
    static final double[][] VIEWS = { { 3, 3.2, 6.5, 215, 20, 0 }, { 2.4, 2.0, 2.9, 165, 27, 0 }, { 9.6, 2.0, 2.8, 170, 32, 0 }, { 16.5, 2.3, 3.4, 180, 24, 0 }, { 21.6, 1.7, 2.3, 150, 24, 0 },
        { 27.5, 2.4, 3.6, 180, 14, 0 }, { 24.8, 1.6, 1.7, 200, 8, 0 }, { 2.4, 2.0, 2.9, 165, 27, 1 }, { 16.5, 2.3, 3.4, 180, 24, 1 }, { 27.5, 2.4, 3.6, 180, 14, 1 }, { 21.6, 1.7, 2.3, 150, 24, 1 },
        { 34.2, 2.2, 3.2, 180, 28, 0 }, { 33.2, 1.7, 1.9, 170, 30, 0 }, { 35.2, 2.6, 2.0, 180, 45, 0 }, { 34.2, 2.2, 3.2, 180, 28, 1 }, { 40, 2.0, 2.7, 180, 24, 0 }, { 40, 2.0, 2.7, 180, 24, 1 } };
    static final String[] NAMES = { "all", "pipes", "conduits", "grid", "spawner", "barrels", "barrels-near", "pipes-night", "grid-night", "barrels-night", "spawner-night", "chest", "chest-near", "chest-open", "chest-night", "dock", "dock-night" };

    private DevArcane() {}

    public static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new Server());
        FMLCommonHandler.instance()
            .bus()
            .register(new Client());
    }

    static final class DevServer {

        static volatile boolean open;
    }

    public static final class Server {

        private int wait;

        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            WorldServer w = DimensionManager.getWorld(0);
            if (w == null || w.playerEntities.isEmpty()) return;
            if (w.getWorldTime() != time) w.setWorldTime(time);
            if (DevServer.open) {
                DevServer.open = false;
                com.valier.tweaks.storage.TileArcaneChest.pictureMenu((EntityPlayerMP) w.playerEntities.get(0), 34, baseY, 0);
            }
            if (built || ++wait < 30) return;
            build(w, (EntityPlayerMP) w.playerEntities.get(0));
            built = true;
        }

        void build(WorldServer w, EntityPlayerMP p) {
            for (int cx = -1; cx <= 3; cx++) for (int cz = -1; cz <= 1; cz++) w.theChunkProviderServer.loadChunk(cx, cz);
            w.getGameRules()
                .setOrCreateGameRule("doDaylightCycle", "false");
            w.getGameRules()
                .setOrCreateGameRule("doMobSpawning", "false");
            int y = baseY = w.getHeightValue(0, 0);
            for (int x = -3; x < 40; x++) for (int z = -6; z < 9; z++) w.setBlock(x, y - 1, z, Blocks.stonebrick, 0, 2);
            // pipes: a run with a chest at both ends, a way up and a branch; the same with fluid; one of each tier behind
            Block[] kinds = { ModBlocks.itemPipe, ModBlocks.fluidPipe, ModBlocks.essentiaPipe == null ? ModBlocks.itemPipe : ModBlocks.essentiaPipe };
            for (int k = 0; k < 3; k++) {
                int z = -k * 2 + 1;
                for (int x = 0; x < 5; x++) put(w, x, y, z, kinds[k], k + x / 3, p);
                put(w, 2, y + 1, z, kinds[k], k, p);
                if (k < 2) end(w, -1, y, z, k == 1);
                if (k < 2) end(w, 5, y, z, k == 1);
            }
            for (int t = 0; t < 15; t++) put(w, -1 + t % 8, y, -5 - t / 8 * 2 + (t / 8) * 1, kinds[t % 3], PipeTier.ORDER[t], p);
            // conduits
            end(w, 7, y, 0, true);
            for (int x = 8; x < 12; x++) put(w, x, y, 0, ModBlocks.conduit, new int[] { 0, 2, 4, 9 }[x - 8], p);
            put(w, 10, y, 1, ModBlocks.conduit, 3, p);
            put(w, 10, y, 2, ModBlocks.conduit, 3, p);
            put(w, 9, y + 1, 0, ModBlocks.conduit, 2, p);
            end(w, 12, y, 0, false);
            for (int x = -2; x < 13; x++) for (int z = -6; z < 4; z++) for (int d = 0; d < 2; d++) TilePipe.refresh(w.getTileEntity(x, y + d, z));
            for (int[] c : new int[][] { { 8, 0, 0 }, { 9, 0, 0 }, { 10, 0, 0 }, { 11, 0, 0 }, { 10, 0, 1 }, { 10, 0, 2 }, { 9, 1, 0 } }) {
                TileEntity te = w.getTileEntity(c[0], y + c[1], c[2]);
                if (!(te instanceof TileConduit)) continue;
                TileConduit t = (TileConduit) te;
                t.used = 7;
                t.liquid = c[0] < 10 ? FluidRegistry.WATER.getID() : FluidRegistry.LAVA.getID();
                w.markBlockForUpdate(c[0], y + c[1], c[2]);
            }
            mode(w, -1 + 1, y, 1, PipeKind.ITEM, ForgeDirection.WEST, FaceMode.EXTRACT);
            mode(w, 4, y, 1, PipeKind.ITEM, ForgeDirection.EAST, FaceMode.INSERT);
            // the Grid
            for (int i = 0; i < 5; i++) {
                TileGridCell c = (TileGridCell) grid(w, 14 + i, y, -1, ModBlocks.gridCell, new int[] { 0, 2, 5, 9, 12 }[i], i < 4 ? "Home" : "Forge", p);
                c.stored = c.capacity() / 4 * i;
                w.markBlockForUpdate(14 + i, y, -1);
            }
            grid(w, 14, y, 1, ModBlocks.gridPlug, 1, "Home", p);
            grid(w, 15, y, 1, ModBlocks.gridPoint, 4, "Home", p);
            grid(w, 16, y, 1, ModBlocks.gridController, 0, "Home", p);
            grid(w, 17, y, 1, ModBlocks.gridPlug, 10, "Forge", p);
            grid(w, 18, y, 1, ModBlocks.gridPoint, 7, "", p);
            // the spawner and the crafter
            w.setBlock(20, y, 0, ModBlocks.lootSpawner);
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString("EntityId", "Zombie");
            TileEntity te = w.getTileEntity(20, y, 0);
            NBTTagCompound all = new NBTTagCompound();
            te.writeToNBT(all);
            all.setString("EntityId", "Zombie");
            te.readFromNBT(all);
            w.markBlockForUpdate(20, y, 0);
            w.setBlock(22, y, 0, ModBlocks.xpCrafter);
            // barrels
            ItemStack[] in = { new ItemStack(Items.iron_ingot), new ItemStack(Blocks.redstone_block), new ItemStack(Items.diamond), new ItemStack(Items.ender_pearl), new ItemStack(Blocks.glowstone) };
            for (int i = 0; i < 5; i++) {
                w.setBlock(24 + i, y, 0, ModBlocks.barrel, new int[] { 0, 2, 4, 9, 14 }[i], 3);
                TileBarrel b = (TileBarrel) w.getTileEntity(24 + i, y, 0);
                NBTTagCompound n = new NBTTagCompound();
                b.skin = BarrelSkin.ARCANE;
                b.facing = 3;
                ItemStack s = in[i].copy();
                s.stackSize = 64;
                ((IInventory) b).setInventorySlotContents(0, s);
                w.markBlockForUpdate(24 + i, y, 0);
                w.setBlock(24 + i, y + 1, 0, ModBlocks.fluidBarrel, new int[] { 0, 2, 4, 9, 14 }[i], 3);
                TileFluidBarrel f = (TileFluidBarrel) w.getTileEntity(24 + i, y + 1, 0);
                f.skin = BarrelSkin.ARCANE;
                f.facing = 3;
                Fluid fl = i % 2 == 0 ? FluidRegistry.WATER : FluidRegistry.LAVA;
                f.fill(ForgeDirection.UNKNOWN, new FluidStack(fl, (int) Math.min(Integer.MAX_VALUE, f.capacity() / 5 * (i + 1))), true);
                w.markBlockForUpdate(24 + i, y + 1, 0);
            }
            w.setBlock(29, y, 0, ModBlocks.barrelController);
            ((TileBarrelController) w.getTileEntity(29, y, 0)).skin = BarrelSkin.ARCANE;
            w.markBlockForUpdate(29, y, 0);
            w.setBlock(29, y + 1, 0, ModBlocks.fluidController);
            ((TileTankController) w.getTileEntity(29, y + 1, 0)).skin = BarrelSkin.ARCANE;
            w.markBlockForUpdate(29, y + 1, 0);
            w.setBlock(31, y, 0, ModBlocks.barrel, 5, 3);
            TileBarrel turned = (TileBarrel) w.getTileEntity(31, y, 0);
            turned.skin = BarrelSkin.ARCANE;
            turned.facing = 5;
            w.markBlockForUpdate(31, y, 0);
            if (ModBlocks.essentiaBarrel != null) {
                w.setBlock(30, y + 1, 0, ModBlocks.essentiaBarrel, 5, 3);
                ((TileTankBarrel) w.getTileEntity(30, y + 1, 0)).skin = BarrelSkin.ARCANE;
                w.markBlockForUpdate(30, y + 1, 0);
            }
            // the Satchel Dock: empty, with a Satchel, with a Flask (2.30.0)
            for (int i = 0; i < 3; i++) {
                w.setBlock(39 + i, y, 0, ModBlocks.satchelDock, i, 3);
                if (i == 0) continue;
                NBTTagCompound n = new NBTTagCompound();
                TileEntity d = w.getTileEntity(39 + i, y, 0);
                d.writeToNBT(n);
                n.setTag("Docked", new ItemStack(i == 1 ? ModBlocks.satchel : ModBlocks.flask, 1, 2 + 2 * i).writeToNBT(new NBTTagCompound()));
                d.readFromNBT(n);
                w.markBlockForUpdate(39 + i, y, 0);
            }
            // chests: shut, open and turned
            for (int i = 0; i < 3; i++) {
                w.setBlock(33 + i, y, i == 2 ? 1 : 0, ModBlocks.arcaneChest);
                com.valier.tweaks.storage.TileArcaneChest.picture(w, 33 + i, y, i == 2 ? 1 : 0, i == 2 ? 4 : 3, i == 1);
            }
            ItemStack[] bar = { new ItemStack(ModBlocks.itemPipe, 1, 3), new ItemStack(ModBlocks.fluidPipe, 1, 1), new ItemStack(ModBlocks.conduit, 1, 4), new ItemStack(ModBlocks.gridPlug, 1, 2),
                new ItemStack(ModBlocks.gridPoint, 1, 5), new ItemStack(ModBlocks.gridCell, 1, 9), new ItemStack(ModBlocks.gridController), new ItemStack(ModBlocks.lootSpawner), new ItemStack(ModBlocks.xpCrafter) };
            for (int i = 0; i < 6; i++) p.inventory.setInventorySlotContents(i, bar[i + 3]);
            for (int i = 0; i < 3; i++) p.inventory.setInventorySlotContents(6 + i, BarrelSkin.set(new ItemStack(i == 2 ? ModBlocks.barrelController : i == 0 ? ModBlocks.barrel : ModBlocks.fluidBarrel, 1, i * 2 % 4), BarrelSkin.ARCANE));
            p.inventory.currentItem = 0;
            p.inventoryContainer.detectAndSendChanges();
            ValierTweaks.LOG.info("[DevProgress] built");
        }

        static void end(WorldServer w, int x, int y, int z, boolean fluid) {
            w.setBlock(x, y, z, fluid ? ModBlocks.fluidBarrel : ModBlocks.barrel, 2, 3);
            TileEntity te = w.getTileEntity(x, y, z);
            if (te instanceof TileTankBarrel) ((TileTankBarrel) te).skin = BarrelSkin.ARCANE;
            if (te instanceof TileBarrel) ((TileBarrel) te).skin = BarrelSkin.ARCANE;
        }

        static void put(WorldServer w, int x, int y, int z, Block b, int tier, EntityPlayerMP p) {
            w.setBlock(x, y, z, b, tier, 3);
            b.onBlockPlacedBy(w, x, y, z, p, new ItemStack(b, 1, tier));
        }

        static void mode(WorldServer w, int x, int y, int z, PipeKind k, ForgeDirection side, FaceMode m) {
            TileEntity te = w.getTileEntity(x, y, z);
            if (!(te instanceof TilePipe) || ((TilePipe) te).face(side.ordinal()) == null) return;
            ((TilePipe) te).face(side.ordinal()).mode = m;
            ((TilePipe) te).faceChanged();
        }

        static TileGrid grid(WorldServer w, int x, int y, int z, Block b, int tier, String net, EntityPlayerMP p) {
            w.setBlock(x, y, z, b, tier, 3);
            TileGrid t = (TileGrid) w.getTileEntity(x, y, z);
            t.setOwner(p.getUniqueID());
            if (!net.isEmpty()) GridNets.link(t, "dev:" + new UUID(1, 2), net);
            w.markBlockForUpdate(x, y, z);
            return t;
        }
    }

    public static final class Client {

        private boolean launched, quitting;
        private int ticks, t = -1, shots;

        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getMinecraft();
            if (quitting) return;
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
                ValierTweaks.LOG.error("[DevProgress] timed out");
                mc.shutdown();
                return;
            }
            if (mc.thePlayer == null || mc.theWorld == null || !built) return;
            t++;
            mc.thePlayer.capabilities.isFlying = true;
            int at = Math.max(0, t - 60) / 30, n = VIEWS.length;
            if (at < n) {
                double[] v = VIEWS[at];
                time = v[5] == 0 ? 5000 : 18000;
                mc.gameSettings.hideGUI = true;
                if (mc.currentScreen != null) mc.displayGuiScreen(null);
                DevClient.camera(mc, v[0], baseY + v[1] - 1.62 + 1.0, v[2], (float) v[3], (float) v[4]);
                if (shots == at && t - 60 - at * 30 >= 26) shot(mc, NAMES[at]);
                return;
            }
            mc.gameSettings.hideGUI = false;
            time = 5000;
            if (shots == n + 1) {
                if (t == 100 + n * 30 + 20) DevServer.open = true;
                if (t > 100 + n * 30 + 80) shot(mc, "chest-menu");
            }
            if (shots == n && t > 80 + n * 30) shot(mc, "items");
            if (shots > n + 1) {
                quitting = true;
                ValierTweaks.LOG.info("[DevProgress] done");
                mc.shutdown();
            }
        }

        void shot(Minecraft mc, String name) {
            shots++;
            ScreenShotHelper.saveScreenshot(mc.mcDataDir, PREFIX + name + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
        }
    }
}
