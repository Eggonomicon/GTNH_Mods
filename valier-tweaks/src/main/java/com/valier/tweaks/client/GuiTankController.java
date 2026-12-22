package com.valier.tweaks.client;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeActionMessage;
import com.valier.tweaks.storage.BarrelControllerMenu;
import com.valier.tweaks.storage.BarrelSkin;
import com.valier.tweaks.storage.BlockTankBarrel;
import com.valier.tweaks.storage.Essence;
import com.valier.tweaks.storage.TankBarrelClicks;
import com.valier.tweaks.storage.TankControllerMenu;
import com.valier.tweaks.storage.TileTankController;

/**
 * 2.15.0: a fluid or essentia controller's menu ({@link TankControllerMenu}), laid out as a Barrel Controller's: the
 * barrels it reaches, how full they are in all (a bar filled with the fluid it holds most of), "fill empty barrels", its
 * look, and the fluids or aspects they hold most of.
 */
public class GuiTankController extends ValierScreen {

    static final int TOP_Y = 106, BAR_Y = 52;
    final TankControllerMenu c;
    private final Map<String, Object[]> aspectIcons = new HashMap<>();

    public GuiTankController(TankControllerMenu c) {
        super(c);
        this.c = c;
        xSize = 176;
        ySize = 146;
    }

    boolean fluid() {
        return c.kind == BlockTankBarrel.FLUID;
    }

    @Override
    void send(int action, int a, int b) {
        ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, action, a, b, null, null));
    }

    String what() {
        return fluid() ? "fluid" : "aspect";
    }

    String name(Object o) {
        if (o instanceof FluidStack) return ((FluidStack) o).getLocalizedName();
        return Essence.aspectName((String) o);
    }

    Object[] aspectIcon(String tag) {
        return aspectIcons.computeIfAbsent(tag, Essence::aspectIcon);
    }

    @Override
    public void initGui() {
        super.initGui();
        widgets.clear();
        Widget fill = add(8, 62, 18, 18, b -> send(BarrelControllerMenu.FILL, 0, 0));
        fill.item = () -> new ItemStack(fluid() ? ModBlocks.fluidBarrel : ModBlocks.essentiaBarrel != null ? ModBlocks.essentiaBarrel
            : ModBlocks.fluidBarrel);
        fill.badge = () -> c.fillEmpty ? ICON_CHECK : ICON_CROSS;
        fill.tip = () -> c.fillEmpty
            ? lines(EnumChatFormatting.WHITE + "Fill empty barrels: on", "A " + what() + " no barrel holds yet goes into",
                "an empty, unlocked barrel.", EnumChatFormatting.GRAY + "Click to turn it off.")
            : lines(EnumChatFormatting.WHITE + "Fill empty barrels: off", "Only " + what() + "s a barrel already holds (or",
                "is locked to) go in; anything else", "stays where it came from.", EnumChatFormatting.GRAY + "Click to turn it on.");
        Widget look = add(150, 62, 18, 18, b -> send(BarrelControllerMenu.SKIN, b == 1 ? -1 : 1, 0));
        look.item = () -> {
            net.minecraft.block.Block blk = fluid() ? ModBlocks.fluidController : ModBlocks.essentiaController;
            return BarrelSkin.set(new ItemStack(blk != null ? blk : Blocks.stone), c.skin);
        };
        look.wheel = dir -> send(BarrelControllerMenu.SKIN, dir > 0 ? -1 : 1, 0);
        look.tip = () -> lines(EnumChatFormatting.WHITE + "Look: " + BarrelSkin.NAMES[c.skin], "Only how it looks; it keeps its look",
            "when broken or picked up with a wrench.", EnumChatFormatting.GRAY + "Click: next look. Right-click: back.");
        for (int i = 0; i < TileTankController.SHOWN; i++) {
            int k = i;
            Widget w = add(8 + 20 * i, TOP_Y, 18, 18, null);
            w.flat = true;
            w.visible = () -> k < c.top.size();
            w.overlay = () -> k < c.topCount.size() ? number(c.topCount.get(k) / (fluid() ? 1000 : 1)) : "";
            w.tip = () -> k < c.top.size()
                ? lines(EnumChatFormatting.WHITE + name(c.top.get(k)), TankBarrelClicks.amountText(c.kind, c.topCount.get(k)))
                : null;
        }
    }

    /** The fluid or aspect at (x, y), 16 square. */
    void drawKind(Object o, int x, int y, int w) {
        if (o instanceof FluidStack) TankArt.fluid((FluidStack) o, x, y, x + w, y + 16, 16, false, zLevel);
        else if (o instanceof String) {
            if (w == 16) TankArt.aspect(aspectIcon((String) o), x, y, x + 16, y + 16, false, zLevel);
            else {
                Object[] icon = aspectIcon((String) o);
                drawRect(x, y, x + w, y + 16, 0xFF000000 | (icon == null ? 0x9060C0 : (Integer) icon[1]));
            }
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mx, int my) {
        GL11.glColor4f(1, 1, 1, 1);
        panel(guiLeft, guiTop, xSize, ySize);
        // How full in all: a sunk bar filled with what it holds most of.
        int x0 = guiLeft + 8, x1 = guiLeft + xSize - 8, y0 = guiTop + BAR_Y;
        drawRect(x0 - 1, y0 - 1, x1 + 1, y0 + 7, 0xFF373737);
        drawRect(x0, y0, x1 + 1, y0 + 7, 0xFFFFFFFF);
        drawRect(x0, y0, x1, y0 + 6, 0xFF1E1E24);
        if (c.capacity > 0 && c.amount > 0) {
            int w = (int) Math.max(1, Math.min(x1 - x0, Math.round((x1 - x0) * ((double) c.amount / c.capacity))));
            if (!c.top.isEmpty() && c.top.get(0) instanceof FluidStack)
                TankArt.fluid((FluidStack) c.top.get(0), x0, y0, x0 + w, y0 + 6, 16, false, zLevel);
            else drawRect(x0, y0, x0 + w, y0 + 6, fluid() ? 0xFF5A9AE6 : 0xFFB070E0);
            GL11.glColor4f(1, 1, 1, 1);
        }
        for (int i = 0; i < TileTankController.SHOWN; i++) {
            int sx = guiLeft + 8 + 20 * i, sy = guiTop + TOP_Y;
            slot(sx, sy, false, false);
            if (i < c.top.size()) drawKind(c.top.get(i), sx, sy, 16);
        }
        drawWidgets(mx, my);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        fontRendererObj.drawString(fluid() ? "Valier Fluid Controller" : "Valier Essentia Controller", 8, 5, TEXT);
        fontRendererObj.drawString(String.format("%,d barrel%s", c.barrels, c.barrels == 1 ? "" : "s"), 8, 18, 0x303030);
        fontRendererObj.drawString(String.format("%,d %s%s, %,d empty", c.kinds, fluid() ? "fluid" : "aspect", c.kinds == 1 ? "" : "s",
            c.empties), 8, 29, 0x505050);
        String unit = fluid() ? " mB" : "";
        fontRendererObj.drawString(fontRendererObj.trimStringToWidth(String.format("%,d / %,d%s in all", c.amount, c.capacity, unit), 160),
            8, 41, 0x303030);
        fontRendererObj.drawString("Fill empty barrels: " + (c.fillEmpty ? "on" : "off"), 30, 67, TEXT);
        if (c.capped) fontRendererObj.drawString(fontRendererObj.trimStringToWidth(String.format("At its most: %,d barrels.", c.max), 160),
            8, 85, 0x9A1A1A);
        else if (c.barrels == 0) fontRendererObj.drawString(fluid() ? "Place Valier Fluid Barrels against it."
            : "Place Valier Essentia Barrels against it.", 8, 85, 0x707070);
        else fontRendererObj.drawString(fontRendererObj.trimStringToWidth(String.format("Reaches %d blocks, chained.", c.range),
            160), 8, 85, 0x707070);
        fontRendererObj.drawString(c.top.isEmpty() ? "Holds nothing yet." : fluid() ? "Holds most of (buckets):" : "Holds most of:", 8, 96,
            TEXT);
        fontRendererObj.drawString(fluid() ? "Right-click with a bucket or cell." : "Right-click with a phial.", 8, 131, 0x707070);
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        super.drawScreen(mx, my, partial);
        if (mx >= guiLeft + 8 && mx < guiLeft + xSize - 8 && my >= guiTop + BAR_Y - 1 && my < guiTop + BAR_Y + 7) {
            double pct = c.capacity <= 0 ? 0 : 100.0 * c.amount / c.capacity;
            drawHoveringText(lines(EnumChatFormatting.WHITE + String.format("%.1f%% full", pct),
                TankBarrelClicks.amountText(c.kind, c.amount) + " of " + TankBarrelClicks.amountText(c.kind, c.capacity)), mx, my,
                fontRendererObj);
        } else widgetTip(mx, my);
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int dir = wheel();
        if (dir != 0) wheelWidgets(mouseX(), mouseY(), dir);
    }
}
