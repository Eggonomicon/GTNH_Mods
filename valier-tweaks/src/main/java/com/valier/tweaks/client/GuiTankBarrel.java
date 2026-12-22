package com.valier.tweaks.client;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeActionMessage;
import com.valier.tweaks.storage.BarrelMenu;
import com.valier.tweaks.storage.BarrelSkin;
import com.valier.tweaks.storage.BarrelTier;
import com.valier.tweaks.storage.BlockTankBarrel;
import com.valier.tweaks.storage.Essence;
import com.valier.tweaks.storage.TankBarrelClicks;
import com.valier.tweaks.storage.TankBarrelMenu;

/**
 * 2.14.0: a fluid or essentia barrel's menu ({@link TankBarrelMenu}), laid out as an item barrel's: what it holds in
 * the slot at the top left with its name and amount, the thin fill bar, then Lock, Void overflow and Look; where an
 * item barrel has its channel, a big gauge filled with the fluid (or the aspect's colour) as far as the barrel is full.
 */
public class GuiTankBarrel extends ValierScreen {

    static final int GAUGE_X0 = 8, GAUGE_Y0 = 76, GAUGE_X1 = 168, GAUGE_Y1 = 128;
    final TankBarrelMenu c;
    private String iconFor;
    private Object[] aspectIcon;

    public GuiTankBarrel(TankBarrelMenu c) {
        super(c);
        this.c = c;
        xSize = 176;
        ySize = 222;
    }

    @Override
    void send(int action, int a, int b) {
        ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, action, a, b, null, null));
    }

    boolean fluid() {
        return c.kind == BlockTankBarrel.FLUID;
    }

    String what() {
        return fluid() ? "fluid" : "aspect";
    }

    @Override
    public void initGui() {
        super.initGui();
        widgets.clear();
        Widget lock = add(8, 48, 18, 18, b -> send(BarrelMenu.LOCK, 0, 0));
        lock.item = () -> new ItemStack(Items.iron_door);
        lock.badge = () -> c.locked ? ICON_CHECK : ICON_CROSS;
        lock.tip = () -> lines(EnumChatFormatting.WHITE + (c.locked ? "Locked" : "Not locked"),
            c.locked ? "It keeps its " + what() + " when empty: nothing else goes in." : "Empty, it takes any " + what() + ".");
        Widget voids = add(28, 48, 18, 18, b -> send(BarrelMenu.VOID, 0, 0));
        voids.item = () -> new ItemStack(Blocks.obsidian);
        voids.badge = () -> c.voidOverflow ? ICON_CHECK : ICON_CROSS;
        voids.tip = () -> lines(EnumChatFormatting.WHITE + "Void overflow " + (c.voidOverflow ? "on" : "off"),
            c.voidOverflow ? "Full, it still takes its " + what() + " and destroys it" : "Full, it takes no more",
            fluid() ? "(a sink for a machine's spare output)." : "(a sink for spare essentia).");
        Widget look = add(48, 48, 18, 18, b -> send(BarrelMenu.SKIN, b == 1 ? -1 : 1, 0));
        look.item = () -> BarrelSkin.set(new ItemStack(block(), 1, Math.max(0, Math.min(BarrelTier.COUNT - 1, c.tier))), c.skin);
        look.wheel = dir -> send(BarrelMenu.SKIN, dir > 0 ? -1 : 1, 0);
        look.tip = () -> lines(EnumChatFormatting.WHITE + "Look: " + BarrelSkin.NAMES[c.skin], "Only how it looks: it holds as",
            "before, and keeps its look when", "picked up with a wrench.", EnumChatFormatting.GRAY + "Click: next look. Right-click: back.");
    }

    Block block() {
        return fluid() ? ModBlocks.fluidBarrel : ModBlocks.essentiaBarrel;
    }

    String name() {
        if (fluid()) return c.fluid == null ? "" : c.fluid.getLocalizedName();
        return Essence.aspectName(c.aspect);
    }

    Object[] aspectIcon() {
        if (!c.aspect.equals(iconFor)) {
            iconFor = c.aspect;
            aspectIcon = Essence.aspectIcon(c.aspect);
        }
        return aspectIcon;
    }

    double full() {
        return c.capacity <= 0 ? 0 : Math.min(1.0, (double) c.amount / c.capacity);
    }

    /** The fluid (or the aspect's colour) filling a rectangle from its left, as full as the barrel. */
    void fill(int x0, int y0, int x1, int y1) {
        int w = (int) Math.round((x1 - x0) * full());
        if (w <= 0) return;
        if (fluid()) TankArt.fluid(c.fluid, x0, y0, x0 + w, y1, 16, false, zLevel);
        else {
            Object[] icon = aspectIcon();
            int col = icon == null ? 0x9060C0 : (Integer) icon[1];
            drawRect(x0, y0, x0 + w, y1, 0xFF000000 | col);
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mx, int my) {
        GL11.glColor4f(1, 1, 1, 1);
        panel(guiLeft, guiTop, xSize, ySize);
        int sx = guiLeft + 8, sy = guiTop + 18;
        slot(sx, sy, false, false);
        if (fluid() && c.fluid != null) TankArt.fluid(c.fluid, sx, sy, sx + 16, sy + 16, 16, false, zLevel);
        else if (!fluid() && !c.aspect.isEmpty()) TankArt.aspect(aspectIcon(), sx, sy, sx + 16, sy + 16, false, zLevel);
        // How full: the thin bar under the count, as an item barrel's.
        int x0 = guiLeft + 8, x1 = guiLeft + xSize - 8, y0 = guiTop + 38;
        drawRect(x0, y0, x1, y0 + 5, 0xFF373737);
        if (c.capacity > 0) {
            int w = (int) Math.min(x1 - x0 - 2, (x1 - x0 - 2) * full());
            drawRect(x0 + 1, y0 + 1, x0 + 1 + w, y0 + 4, c.voidOverflow ? 0xFFB070E0 : fluid() ? 0xFF5A9AE6 : 0xFFB070E0);
        }
        // The gauge: a sunk window, filled as far as the barrel is full, with tick marks every tenth.
        int gx0 = guiLeft + GAUGE_X0, gy0 = guiTop + GAUGE_Y0, gx1 = guiLeft + GAUGE_X1, gy1 = guiTop + GAUGE_Y1;
        drawRect(gx0 - 1, gy0 - 1, gx1 + 1, gy1 + 1, 0xFF373737);
        drawRect(gx0, gy0, gx1 + 1, gy1 + 1, 0xFFFFFFFF);
        drawRect(gx0, gy0, gx1, gy1, 0xFF1E1E24);
        fill(gx0, gy0, gx1, gy1);
        for (int i = 1; i < 10; i++) {
            int tx = gx0 + (gx1 - gx0) * i / 10;
            drawRect(tx, gy1 - (i == 5 ? 8 : 4), tx + 1, gy1, 0x80FFFFFF);
        }
        for (Object o : inventorySlots.inventorySlots) {
            net.minecraft.inventory.Slot s = (net.minecraft.inventory.Slot) o;
            slot(guiLeft + s.xDisplayPosition, guiTop + s.yDisplayPosition, false, false);
        }
        drawWidgets(mx, my);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        String title = "Valier " + (fluid() ? "Fluid" : "Essentia") + " Barrel (" + BarrelTier.NAMES[Math.max(0, Math.min(BarrelTier.COUNT - 1, c.tier))]
            + ")";
        fontRendererObj.drawString(title, 8, 5, TEXT);
        String n = name();
        String what = n.isEmpty() ? (c.locked ? "Locked, empty" : "Empty") : n;
        fontRendererObj.drawString(trimTo(what, 140), 28, 18, 0x303030);
        fontRendererObj.drawString(String.format("%,d / ", c.amount) + TankBarrelClicks.amountText(c.kind, c.capacity), 28, 28, 0x505050);
        String pct = c.capacity <= 0 ? "" : String.format("%.1f%% full", 100 * full());
        fontRendererObj.drawString(fluid() ? "Fluid gauge" : "Essentia gauge", 8, 67, TEXT);
        int w = fontRendererObj.getStringWidth(pct);
        int gy = (GAUGE_Y0 + GAUGE_Y1) / 2 - 4;
        fontRendererObj.drawStringWithShadow(pct, (GAUGE_X0 + GAUGE_X1 - w) / 2, gy, 0xFFFFFF);
        if (!c.note.isEmpty()) fontRendererObj.drawString(trimTo(c.note, 160), 8, 131, 0x9A1A1A);
    }

    String trimTo(String s, int w) {
        return fontRendererObj.trimStringToWidth(s, w);
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        super.drawScreen(mx, my, partial);
        if (widgetTip(mx, my)) return;
        int gx = mx - guiLeft, gy = my - guiTop;
        if (gx >= GAUGE_X0 && gx < GAUGE_X1 && gy >= GAUGE_Y0 && gy < GAUGE_Y1 || gx >= 8 && gx < 24 && gy >= 18 && gy < 34) {
            String n = name();
            drawHoveringText(lines(EnumChatFormatting.WHITE + (n.isEmpty() ? "Empty" : n),
                String.format("%,d", c.amount) + " of " + TankBarrelClicks.amountText(c.kind, c.capacity),
                EnumChatFormatting.GRAY + (fluid() ? "Buckets and cells: right-click the barrel." : "Phials: right-click the barrel.")), mx, my,
                fontRendererObj);
        }
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int dir = wheel();
        if (dir != 0) wheelWidgets(mouseX(), mouseY(), dir);
    }
}
