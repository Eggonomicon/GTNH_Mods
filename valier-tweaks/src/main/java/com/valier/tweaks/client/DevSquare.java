package com.valier.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.common.DimensionManager;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.storage.BarrelMenu;
import com.valier.tweaks.storage.TankBarrelMenu;
import com.valier.tweaks.storage.TileBarrel;
import com.valier.tweaks.storage.TileFluidBarrel;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * 2.32.4: {@code -PvalierDevClient=square}: a survival player drops things on the square of a barrel's menu, by the mouse and from
 * NEI's panel; the channel's name, the barrel and the mouse are looked at after each, on the screen and on the server.
 */
public final class DevSquare {

    static final boolean ENABLED = "square".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    private static final String WORLD = "valier-devsquare";
    private static volatile int y = -1, ask = -1;
    private static volatile ItemStack give;

    private boolean launched;
    private int wait, t, at, passed, failed;

    static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new DevSquare());
    }

    private void check(boolean ok, String what) {
        if (ok) passed++;
        else failed++;
        ValierTweaks.LOG.info("[DevStation] " + (ok ? "PASS " : "FAIL ") + what);
    }

    @SubscribeEvent
    public void onServer(TickEvent.ServerTickEvent event) {
        WorldServer w = DimensionManager.getWorld(0);
        if (event.phase != TickEvent.Phase.END || w == null || w.playerEntities.isEmpty()) return;
        EntityPlayerMP p = (EntityPlayerMP) w.playerEntities.get(0);
        if (y < 0) {
            if (++wait < 40) return;
            int h = w.getHeightValue(0, 0);
            w.setBlock(2, h, 0, ModBlocks.barrel, 0, 3);
            w.setBlock(4, h, 0, ModBlocks.fluidBarrel, 0, 3);
            w.setBlock(6, h, 0, ModBlocks.barrel, 0, 3);
            p.playerNetServerHandler.setPlayerLocation(4.5, h, 2.5, 180, 30);
            y = h;
        }
        if (ask >= 0) {
            p.openGui(ValierTweaks.instance, ask == 4 ? ValierGui.TANK_BARREL : ValierGui.BARREL, w, ask, y, 0);
            ask = -1;
        }
        if (give != null) {
            p.inventory.setItemStack(give);
            give = null;
            p.updateHeldItem();
        }
    }

    private static TileBarrel barrel(int x) {
        return (TileBarrel) DimensionManager.getWorld(0)
            .getTileEntity(x, y, 0);
    }

    private static ItemStack mouse(Minecraft mc, boolean server) {
        return (server ? ((EntityPlayerMP) DimensionManager.getWorld(0).playerEntities.get(0)).inventory : mc.thePlayer.inventory).getItemStack();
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
        if (++t < 40 || t % 10 != 0) return; // half a second for each step
        try {
            step(mc, at++, mc.currentScreen instanceof GuiLinkedBarrel ? (GuiLinkedBarrel) mc.currentScreen : null);
        } catch (Throwable e) {
            ValierTweaks.LOG.error("[DevStation]", e);
            check(false, "it ran to its end (" + e + ")");
            at = 99;
        }
        if (at > 20) {
            ValierTweaks.LOG.info("[DevStation] DONE: " + passed + " passed, " + failed + " failed");
            mc.shutdown();
        }
    }

    private static void press(GuiLinkedBarrel g, int button) {
        g.mouseClicked(g.left() + 16, g.top() + 26, button);
    }

    private static void link(GuiLinkedBarrel g) {
        g.mouseClicked(g.left() + 140, g.top() + 90, 0);
    }

    private void step(Minecraft mc, int n, GuiLinkedBarrel g) {
        switch (n) {
            case 0:
                ask = 2;
                break;
            case 1:
                give = new ItemStack(Blocks.iron_block, 40);
                break;
            case 2:
                press(g, 1);
                break;
            case 3:
                check(g.name.getText()
                    .equals("Block_of_Iron") && barrel(2).store()
                        .count() == 1 && mouse(mc, true).stackSize == 39 && mouse(mc, false).stackSize == 39,
                    "a right-click on the square puts one in and names the channel (" + g.name.getText() + ", " + mouse(mc, false) + ")");
                press(g, 0);
                break;
            case 4:
                check(barrel(2).store()
                    .count() == 40 && mouse(mc, true) == null && mouse(mc, false) == null && ((BarrelMenu) mc.thePlayer.openContainer).count == 40,
                    "a click puts the rest in, and the mouse is empty on both sides");
                ScreenShotHelper.saveScreenshot(mc.mcDataDir, "progress-station-square.png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
                link(g);
                break;
            case 5:
                check(barrel(2).channel()
                    .equals("Block_of_Iron") && g.linkedToTyped(), "Link then links it (" + barrel(2).channel() + ")");
                give = new ItemStack(Items.diamond, 5);
                break;
            case 6:
                press(g, 0);
                break;
            case 7:
                check(mouse(mc, false) != null && mouse(mc, false).stackSize == 5 && barrel(2).store()
                    .count() == 40 && g.name.getText()
                        .equals("Block_of_Iron") && g.note()
                            .startsWith("It holds"), "a diamond stays on the mouse, the name as it was (" + g.note() + ")");
                give = new ItemStack(Blocks.iron_block, 1);
                break;
            case 8:
                press(g, 0);
                break;
            case 9:
                check(barrel(2).store()
                    .count() == 41, "one more goes in");
                ask = 6;
                break;
            case 10:
                Nei.drop(g, new ItemStack(Items.glowstone_dust));
                break;
            case 11:
                check(g.name.getText()
                    .equals("Glowstone_Dust") && barrel(6).store()
                        .count() == 0 && mouse(mc, false) == null, "dragged from NEI it only names the channel (" + g.name.getText() + ")");
                Nei.drop(g, new ItemStack(Items.redstone));
                break;
            case 12:
                check(g.name.getText()
                    .equals("Redstone"), "another from NEI takes its place (" + g.name.getText() + ")");
                g.name.setText("mine");
                give = new ItemStack(Items.coal, 3);
                break;
            case 13:
                press(g, 0);
                break;
            case 14:
                check(g.name.getText()
                    .equals("mine") && barrel(6).store()
                        .count() == 3, "a name typed by hand stays when something is put in (" + g.name.getText() + ")");
                press(g, 0);
                check(g.name.getText()
                    .equals("Coal"), "an empty hand on the square names it after what the barrel holds (" + g.name.getText() + ")");
                ask = 4;
                break;
            case 15:
                Nei.drop(g, new ItemStack(Items.lava_bucket));
                check(g.name.getText()
                    .equals("Lava"), "a lava bucket from NEI names a fluid barrel's channel (" + g.name.getText() + ")");
                g.name.setText("");
                give = new ItemStack(Items.water_bucket);
                break;
            case 16:
                press(g, 0);
                break;
            case 17:
                TileFluidBarrel f = (TileFluidBarrel) DimensionManager.getWorld(0)
                    .getTileEntity(4, y, 0);
                check(f.amount() == 1000 && g.name.getText()
                    .equals("Water") && mouse(mc, true).getItem() == Items.bucket && mouse(mc, false).getItem() == Items.bucket
                    && ((TankBarrelMenu) mc.thePlayer.openContainer).amount == 1000, "a water bucket empties into it and comes back empty (" + g.name.getText() + ")");
                break;
            case 18:
                at = 99;
                break;
            default:
        }
    }

    /** NEI lets go of what it drags by the next click, which the menu passes on to it. */
    private static final class Nei {

        static void drop(GuiLinkedBarrel g, ItemStack s) {
            codechicken.nei.ItemPanels.itemPanel.draggedStack = s;
            press(g, 0);
            if (codechicken.nei.ItemPanels.itemPanel.draggedStack != null) throw new IllegalStateException("NEI still drags it");
        }
    }
}
