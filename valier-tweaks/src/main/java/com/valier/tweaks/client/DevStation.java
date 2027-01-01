package com.valier.tweaks.client;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.common.DimensionManager;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.storage.BarrelStore;
import com.valier.tweaks.storage.TileArcaneChest;
import com.valier.tweaks.storage.TileBarrel;
import com.valier.tweaks.storage.TileBarrelController;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * 2.32.2: {@code -PvalierDevClient=station}: a survival player opens a Tinkers' crafting station beside an Arcane Compressed
 * Chest, lets NEI fill in a recipe from it, and clicks thousands of times; what the screen shows is compared with the server.
 */
public final class DevStation {

    /** {@code stationbarrels} (2.32.3): the same beside a Barrel Controller with 60 barrels, some locked, some full, some empty. */
    private static final boolean BARRELS = "stationbarrels".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    static final boolean ENABLED = BARRELS || "station".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    private static final String WORLD = "valier-devstation";
    private static final int ROUNDS = 400, EACH = 8;
    private static volatile int y = -1, phase;

    private boolean launched;
    private int wait, t, passed, failed, round, seen;
    private String last = "";
    private final Random r = new Random(7);
    private long ingots;

    static void register() {
        DevStation d = new DevStation();
        FMLCommonHandler.instance()
            .bus()
            .register(d);
    }

    private void check(boolean ok, String what) {
        if (ok) passed++;
        else failed++;
        ValierTweaks.LOG.info("[DevStation] " + (ok ? "PASS " : "FAIL ") + what);
    }

    private static long items() {
        if (!BARRELS) return chest().items();
        long n = 0;
        for (int i = 0; i < 60; i++) n += ((TileBarrel) DimensionManager.getWorld(0)
            .getTileEntity(2 + i % 10, y + i / 10, 0)).store()
                .count();
        return n;
    }

    /** A controller, and barrels on it. */
    private static void barrels(WorldServer w, int h) {
        w.setBlock(1, h, 0, ModBlocks.barrelController, 0, 3);
        int i = 0, n = 0;
        java.util.Iterator<?> items = net.minecraft.item.Item.itemRegistry.iterator();
        for (; i < 60; i++) {
            w.setBlock(2 + i % 10, h + i / 10, 0, ModBlocks.barrel, i == 0 ? 2 : 0, 3);
            BarrelStore st = ((TileBarrel) w.getTileEntity(2 + i % 10, h + i / 10, 0)).store();
            if (i == 0) st.insert(new ItemStack(Items.iron_ingot), 12_345, false);
            else if (i == 1) st.insert(new ItemStack(Items.gold_ingot), 640, false);
            else if (i == 2) st.insert(new ItemStack(Items.diamond), 4090, false); // all but full
            else if (i == 3) st.insert(new ItemStack(Items.iron_sword), 3, false);
            else if (i < 45) {
                ItemStack s = null;
                while (s == null && items.hasNext()) {
                    Object o = items.next();
                    if (++n > 256 && n % 9 == 0) s = new ItemStack((net.minecraft.item.Item) o);
                }
                st.insert(s, n * 31 % 700 + 1, false);
            }
        }
        ((TileBarrelController) w.getTileEntity(1, h, 0)).fillEmpty = true;
    }

    private static TileArcaneChest chest() {
        return (TileArcaneChest) DimensionManager.getWorld(0)
            .getTileEntity(1, y, 0);
    }

    @SubscribeEvent
    public void onServer(TickEvent.ServerTickEvent event) {
        WorldServer w = DimensionManager.getWorld(0);
        if (event.phase != TickEvent.Phase.END || w == null || w.playerEntities.isEmpty()) return;
        if (y < 0 && ++wait > 40) {
            w.getGameRules()
                .setOrCreateGameRule("doMobSpawning", "false");
            int h = w.getHeightValue(0, 0);
            Block station = GameRegistry.findBlock("TConstruct", "CraftingStation");
            w.setBlock(0, h, 0, station, 0, 3);
            if (BARRELS) barrels(w, h);
            else {
                w.setBlock(1, h, 0, ModBlocks.arcaneChest, 0, 3);
                TileArcaneChest c = (TileArcaneChest) w.getTileEntity(1, h, 0);
                c.put(new ItemStack(Items.iron_ingot), 12_345, false);
                c.put(new ItemStack(Items.gold_ingot), 640, false);
                c.put(new ItemStack(Blocks.log), 99, false);
                c.put(new ItemStack(Items.iron_sword), 3, false);
                int n = 0;
                for (Object o : net.minecraft.item.Item.itemRegistry) if (++n > 256 && n % 9 == 0 && c.kinds() < 40) c.put(new ItemStack((net.minecraft.item.Item) o), n * 31 % 700 + 1, false);
            }
            EntityPlayerMP p = (EntityPlayerMP) w.playerEntities.get(0);
            p.playerNetServerHandler.setPlayerLocation(.5, h, 2.5, 180, 30);
            p.inventory.addItemStackToInventory(new ItemStack(Items.diamond, 12));
            p.inventory.addItemStackToInventory(new ItemStack(Items.iron_sword));
            y = h;
        }
        if (y >= 0 && round > ROUNDS / 2 && phase < 5 && w.getTotalWorldTime() % 3 == 0 && round < ROUNDS) { // others use it meanwhile
            if (BARRELS) {
                TileBarrelController c = (TileBarrelController) w.getTileEntity(1, y, 0);
                ItemStack o = c.decrStackSize(1 + r.nextInt(50), 1 + r.nextInt(5));
                if (o != null && r.nextBoolean()) c.setInventorySlotContents(0, o);
            } else {
                TileArcaneChest c = chest();
                ItemStack o = c.decrStackSize(r.nextInt(30), 1 + r.nextInt(5));
                if (o != null && r.nextBoolean()) c.put(o, o.stackSize, false);
            }
        }
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return a == null || a.stackSize <= 0 ? b == null || b.stackSize <= 0 : ItemStack.areItemStacksEqual(a, b);
    }

    /** The first slot that the screen shows otherwise than it is, or null. */
    private static String differs(Minecraft mc) {
        EntityPlayerMP p = (EntityPlayerMP) DimensionManager.getWorld(0).playerEntities.get(0);
        Container a = mc.thePlayer.openContainer, b = p.openContainer;
        if (a.inventorySlots.size() != b.inventorySlots.size()) return a.inventorySlots.size() + " slots for " + b.inventorySlots.size();
        for (int i = 0; i < a.inventorySlots.size(); i++) {
            ItemStack x = ((Slot) a.inventorySlots.get(i)).getStack(), z = ((Slot) b.inventorySlots.get(i)).getStack();
            if (!same(x, z)) return "slot " + i + " shows " + x + " for " + z;
        }
        ItemStack x = mc.thePlayer.inventory.getItemStack(), z = p.inventory.getItemStack();
        return same(x, z) ? null : "the hand shows " + x + " for " + z;
    }

    @SubscribeEvent
    public void onClient(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!launched) {
            if (!DevClient.titleScreen(mc)) return;
            launched = true;
            mc.gameSettings.pauseOnLostFocus = false;
            mc.getSaveLoader()
                .deleteWorldDirectory(WORLD);
            mc.launchIntegratedServer(WORLD, WORLD, new WorldSettings(0L, WorldSettings.GameType.SURVIVAL, false, false, WorldType.FLAT));
            return;
        }
        if (mc.thePlayer == null || mc.theWorld == null || y < 0) return;
        mc.gameSettings.pauseOnLostFocus = false;
        try {
            step(mc, t++);
        } catch (Throwable e) {
            ValierTweaks.LOG.error("[DevStation]", e);
            check(false, "it ran to its end (" + e + ")");
            round = ROUNDS + 1;
        }
        if (round > ROUNDS || t > 20 * 60 * 8) {
            ValierTweaks.LOG.info("[DevStation] DONE: " + passed + " passed, " + failed + " failed");
            mc.shutdown();
        }
    }

    private static void shot(Minecraft mc, String name) {
        ScreenShotHelper.saveScreenshot(mc.mcDataDir, "progress-station-" + (BARRELS ? "barrels-" : "") + name + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
    }

    private void open(Minecraft mc) {
        mc.playerController.onPlayerRightClick(mc.thePlayer, mc.theWorld, mc.thePlayer.getHeldItem(), 0, y, 0, 3, Vec3.createVectorHelper(.5, y + .5, 1));
    }

    private void step(Minecraft mc, int now) {
        if (now == 40) {
            while (mc.thePlayer.inventory.getStackInSlot(mc.thePlayer.inventory.currentItem) != null && mc.thePlayer.inventory.currentItem < 8) mc.thePlayer.inventory.currentItem++;
            open(mc);
        }
        if (now == 60) {
            String d = differs(mc);
            check(mc.currentScreen != null && mc.currentScreen.getClass()
                .getSimpleName()
                .equals("CraftingStationGui") && mc.thePlayer.openContainer.inventorySlots.size() > 46 + 40 && d == null, "the crafting station opens and shows what is in the chest ("
                    + mc.currentScreen + ", " + d + ")");
            shot(mc, "1-open");
            ingots = items();
        }
        if (now == 65) Nei.fill((GuiContainer) mc.currentScreen);
        if (now == 85) {
            int grid = 0;
            for (int i = 1; i < 10; i++) {
                ItemStack s = mc.thePlayer.openContainer.getSlot(i)
                    .getStack();
                grid += s != null && s.getItem() == Items.iron_ingot ? s.stackSize : 0;
            }
            ItemStack out = mc.thePlayer.openContainer.getSlot(0)
                .getStack();
            String d = differs(mc);
            check(grid == 9 && out != null && d == null && items() == ingots - 9, "NEI fills in the recipe of an iron block from the chest (" + grid + " ingots, result " + out + ", the chest " + (items() - ingots) + ", " + d + ")");
            shot(mc, "2-nei");
        }
        if (now >= 90 && round < ROUNDS) {
            phase = now % 10; // the others stop before the screen is looked at
            if (phase == 0) clicks(mc);
            if (phase == 9) {
                String d = differs(mc);
                if (d != null) {
                    if (seen++ < 8) ValierTweaks.LOG.info("[DevStation] round " + round + ": " + d + " after" + last);
                }
                round++;
                if (round % 50 == 49) { // closed and opened again
                    mc.thePlayer.closeScreen();
                    open(mc);
                }
                if (round % 50 == 0) check(d == null, "opened again at round " + round + " it shows what is there (" + d + ")");
                if (round == ROUNDS / 2) {
                    check(seen == 0, round * EACH + " clicks: what the screen showed was wrong " + seen + " times");
                    seen = 0;
                }
                if (round == ROUNDS) {
                    check(seen == 0, "with others taking from it all the while: wrong in " + seen + " of " + ROUNDS / 2 + " rounds");
                    shot(mc, "3-after");
                    round++;
                }
            }
        }
    }

    private void clicks(Minecraft mc) {
        Container c = mc.thePlayer.openContainer;
        last = "";
        if (c.inventorySlots.size() <= 46) return;
        for (int i = 0; i < EACH; i++) {
            int slot = r.nextInt(3) == 0 ? 1 + r.nextInt(45) : 46 + r.nextInt(Math.min(48, c.inventorySlots.size() - 46)), what = r.nextInt(20);
            last += " " + what + "@" + slot;
            if (what < 9) click(mc, slot, r.nextInt(2), 0);
            else if (what < 13) click(mc, slot, 0, 1);
            else if (what < 15) click(mc, slot, r.nextInt(9), 2);
            else if (what < 18) {
                int b = r.nextInt(2) * 4;
                click(mc, -999, b, 5);
                for (int k = 0; k < 6; k++) {
                    int to = 1 + r.nextInt(90);
                    Slot s = c.getSlot(to);
                    ItemStack h = mc.thePlayer.inventory.getItemStack();
                    if (h != null && Container.func_94527_a(s, h, true) && s.isItemValid(h) && c.canDragIntoSlot(s)) click(mc, to, b + 1, 5);
                }
                click(mc, -999, b + 2, 5);
            } else click(mc, slot, r.nextInt(2), 6);
        }
    }

    private static void click(Minecraft mc, int slot, int button, int mode) {
        mc.playerController.windowClick(mc.thePlayer.openContainer.windowId, slot, button, mode, mc.thePlayer);
    }

    private static final class Nei {

        static void fill(GuiContainer gui) {
            codechicken.nei.recipe.ShapedRecipeHandler h = new codechicken.nei.recipe.ShapedRecipeHandler();
            h.loadCraftingRecipes(new ItemStack(Blocks.iron_block));
            new tconstruct.plugins.nei.CraftingStationOverlayHandler().overlayRecipe(gui, h, 0, false);
        }
    }
}
