package com.valier.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import com.valier.tweaks.storage.TileArcaneChest;
import com.valier.tweaks.storage.SideMenu;
import com.valier.tweaks.machine.Sides;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.inventory.IInventory;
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
 * 2.33.0: {@code -PvalierDevClient=sidetabs}: a survival player sets what a barrel, a tank, a machine, a compressed chest and a
 * controller pull in and push out with their side tabs; the blocks and the screen are looked at after each.
 */
public final class DevTabs {

    static final boolean ENABLED = "sidetabs".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    private static final String WORLD = "valier-devtabs";
    private static volatile int y = -1, ask = -1;

    private boolean launched;
    private int wait, t, at, passed, failed;

    static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new DevTabs());
    }

    private void check(boolean ok, String what) {
        if (ok) passed++;
        else failed++;
        ValierTweaks.LOG.info("[DevStation] " + (ok ? "PASS " : "FAIL ") + what);
    }

    private static final int[] GUI = { ValierGui.BARREL, ValierGui.TANK_BARREL, ValierGui.SOLO_MACHINE, ValierGui.CHEST, ValierGui.BARREL_CONTROLLER };

    @SubscribeEvent
    public void onServer(TickEvent.ServerTickEvent event) {
        WorldServer w = DimensionManager.getWorld(0);
        if (event.phase != TickEvent.Phase.END || w == null || w.playerEntities.isEmpty()) return;
        EntityPlayerMP p = (EntityPlayerMP) w.playerEntities.get(0);
        if (y < 0) {
            if (++wait < 40) return;
            int h = w.getHeightValue(0, 0) + 1;
            w.setBlock(0, h, 0, ModBlocks.barrel, 2, 3);
            w.setBlock(2, h, 0, ModBlocks.fluidBarrel, 2, 3);
            com.valier.tweaks.machine.MachineShots.solo(w, 4, h, 0, com.valier.tweaks.machine.SoloKind.BENDER, 3);
            w.setBlock(6, h, 0, ModBlocks.arcaneChest, 0, 3);
            w.setBlock(8, h, 0, ModBlocks.barrelController, 0, 3);
            w.setBlock(8, h - 1, 0, ModBlocks.barrel, 0, 3);
            for (int i = 0; i < 4; i++) {
                w.setBlock(2 * i, h + 1, 0, i == 1 ? ModBlocks.fluidBarrel : Blocks.chest, i == 1 ? 2 : 2, 2);
                w.setBlock(2 * i, h - 1, 0, i == 1 ? ModBlocks.fluidBarrel : Blocks.chest, i == 1 ? 2 : 2, 2);
            }
            chest(1).setInventorySlotContents(0, new ItemStack(Items.iron_ingot, 64));
            chest(1).setInventorySlotContents(1, new ItemStack(Items.iron_ingot, 36));
            p.playerNetServerHandler.setPlayerLocation(4.5, h, 2.5, 180, 30);
            y = h;
        }
        if (ask >= 0) {
            p.openGui(ValierTweaks.instance, GUI[ask], w, 2 * ask, y, 0);
            ask = -1;
        }
    }

    /** The chest over or under the barrel. */
    private static IInventory chest(int up) {
        return (IInventory) DimensionManager.getWorld(0)
            .getTileEntity(0, (y < 0 ? DimensionManager.getWorld(0)
                .getHeightValue(0, 0) - 1 : y) + up, 0);
    }

    private static int iron(IInventory i) {
        int n = 0;
        for (int k = 0; k < 27; k++) n += i.getStackInSlot(k) == null ? 0 : i.getStackInSlot(k).stackSize;
        return n;
    }

    private static TileEntity at(int x) {
        return DimensionManager.getWorld(0)
            .getTileEntity(x, y, 0);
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
            step(mc, at++, mc.currentScreen instanceof ValierScreen ? (ValierScreen) mc.currentScreen : null);
        } catch (Throwable e) {
            ValierTweaks.LOG.error("[DevStation]", e);
            check(false, "it ran to its end (" + e + ")");
            at = 99;
        }
        if (at > 21) {
            ValierTweaks.LOG.info("[DevStation] DONE: " + passed + " passed, " + failed + " failed");
            mc.shutdown();
        }
    }

    /** As the mouse: down and up. Whether the tabs took both. */
    private static boolean click(ValierScreen g, int mx, int my, int b) {
        boolean took = g.pressTabs(mx, my, b, true), up = g.pressTabs(mx, my, b, false);
        if (!took) g.mouseClicked(mx, my, b);
        return took && up;
    }

    private static boolean tab(ValierScreen g, int side) {
        int[] p = g.sideTabs.middle(side);
        return click(g, p[0], p[1], 0);
    }

    private static boolean button(ValierScreen g, int k, int b) {
        int[] p = g.sideTabs.button(k);
        return click(g, p[0], p[1], b);
    }

    /** Whether the lock or the void button, which lie under the panel, were hit. */
    private static boolean under(Minecraft mc) {
        BarrelMenu m = (BarrelMenu) mc.thePlayer.openContainer;
        return m.locked || m.voidOverflow || m.ore;
    }

    private static void shot(Minecraft mc, String name) {
        ScreenShotHelper.saveScreenshot(mc.mcDataDir, "progress-tabs-" + name + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
    }

    private void step(Minecraft mc, int n, ValierScreen g) {
        switch (n) {
            case 0:
                ask = 0;
                break;
            case 1:
                check(g.sideTabs != null && g.sideTabs.shown() && g.left() >= SideTabs.W, "a barrel's menu has the tabs, on the screen (" + g.left() + ")");
                check(tab(g, 1) && g.sideTabs.open == 1, "a click on the top one opens it");
                break;
            case 2:
                shot(mc, "barrel-open");
                check(button(g, 0, 0), "Pull in is pressed");
                break;
            case 3:
            case 4:
                break;
            case 5:
                check(((TileBarrel) at(0)).store()
                    .count() == 100 && iron(chest(1)) == 0 && ((BarrelMenu) mc.thePlayer.openContainer).sides()[1] == Sides.PULL,
                    "the 100 iron from the chest on top are in the barrel, and the menu knows (" + ((TileBarrel) at(0)).store()
                        .count() + ")");
                int[] p = g.sideTabs.button(0);
                check(click(g, p[0] - 30, p[1], 0) && g.sideTabs.open == 1 && !under(mc), "a click on the panel beside its buttons does nothing to what lies under it");
                check(tab(g, 0) && g.sideTabs.open == 0 && button(g, 1, 0), "the bottom tab takes its place, and Push out is pressed");
                break;
            case 6:
            case 7:
                break;
            case 8:
                check(!under(mc), "nor a second later");
                shot(mc, "barrel");
                check(iron(chest(-1)) == 100 && ((TileBarrel) at(0)).store()
                    .count() == 0, "they are in the chest below (" + iron(chest(-1)) + ")");
                check(button(g, 1, 0), "pressed again it is off");
                break;
            case 9:
                check(((TileBarrel) at(0)).sides()
                    .mode(0) == Sides.BOTH && ((TileBarrel) at(0)).sides()
                        .mode(1) == Sides.PULL, "off at the bottom, still on at the top");
                check(new NeiPipes().hideItemPanelSlot(g, g.left() - 12, g.top() + 20, 18, 18) && !new NeiPipes().hideItemPanelSlot(g, 0, g.top() + 200, 10, 10), "NEI keeps clear of them");
                check(!click(g, g.left() + 90, g.top() + 112, 0) && g.sideTabs.open == -1, "a click beside the panel shuts it");
                ask = 1;
                break;
            case 10:
                tab(g, 4);
                break;
            case 11:
                shot(mc, "fluid");
                button(g, 1, 0);
                break;
            case 12:
                ask = 2;
                check(((TileFluidBarrel) at(2)).sides()
                    .mode(6 + 4) == Sides.PUSH, "a fluid barrel's left side pumps out");
                break;
            case 13:
                check(g.sideTabs != null && g.sideTabs.shown() && g.left() >= SideTabs.W, "a machine's menu has them (" + g.left() + ")");
                tab(g, 1);
                button(g, 0, 0);
                button(g, 5, 0);
                break;
            case 14:
                shot(mc, "machine");
                check(((GuiMachine) g).c.s.getByteArray("Sides").length == 12 && ((GuiMachine) g).c.s.getByteArray("Sides")[1] == Sides.PULL && ((GuiMachine) g).c.s.getByteArray("Sides")[7] == Sides.IN,
                    "the machine pulls items in at the top, and fluids there only go in (" + java.util.Arrays.toString(((GuiMachine) g).c.s.getByteArray("Sides")) + ")");
                MenuLook.turn();
                break;
            case 15:
                shot(mc, "machine-other");
                MenuLook.turn();
                ask = 3;
                break;
            case 16:
                check(g.sideTabs != null && g.sideTabs.shown(), "a compressed chest's has them");
                tab(g, 5);
                button(g, 0, 0);
                break;
            case 17:
                shot(mc, "chest");
                check(Minecraft.getMinecraft().fontRenderer.getStringWidth(g.sideTabs.hint) <= 154 && g.sideTabs.hint.startsWith("Nothing"), "it says that nothing stands there, inside the panel (" + g.sideTabs.hint + ")");
                check(((TileArcaneChest) at(6)).sides()
                    .mode(5) == Sides.PULL && ((SideMenu) mc.thePlayer.openContainer).sides()[5] == Sides.PULL, "its right side pulls in");
                ask = 4;
                break;
            case 18:
                check(g.sideTabs != null && g.sideTabs.shown() && g.sideTabs.middle(5)[1] + 9 <= g.top() + g.high() - 20, "a barrel controller's has them, above the look button");
                tab(g, 3);
                break;
            case 19:
                shot(mc, "controller");
                at = 99;
                break;
            default:
        }
    }
}
