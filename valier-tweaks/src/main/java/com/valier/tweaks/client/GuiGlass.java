package com.valier.tweaks.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiTextField;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.adn.GlassMenu;
import com.valier.tweaks.pipe.PipeActionMessage;

/**
 * 2.25.0: a Scrying Glass ({@link GlassMenu}): everything in the network, searched and sorted here, with as many rows as
 * the window has room for; the crafting grid; the player's inventory.
 */
public class GuiGlass extends ValierScreen {

    private static final String[] SORTS = { "#", "A", "M" }, SORT_NAMES = { "amount", "name", "mod" };
    /** Kept between openings. */
    private static int sort;
    private static boolean backwards;
    private static String kept = "";

    final GlassMenu c;
    private GuiTextField search, name;
    private String shownNet = "";
    private int rows = 6, first;
    private List<GlassMenu.Shown> list = new ArrayList<>();
    private int sortedNews = -1;
    private long sortedAt;
    private boolean sortAgain = true, dragging;

    public GuiGlass(GlassMenu c) {
        super(c);
        this.c = c;
        xSize = 192;
    }

    private NBTTagCompound s() {
        return c.state;
    }

    @Override
    void send(int action, int a, int b) {
        ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, action, a, b, null, null));
    }

    @Override
    public void initGui() {
        rows = Math.max(2, Math.min(14, (height - GlassMenu.craftY(0) - 150 - 8) / 18));
        c.layout(rows);
        ySize = GlassMenu.craftY(rows) + 152;
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        widgets.clear();
        search = new GuiTextField(fontRendererObj, guiLeft + 9, guiTop + 6, 78, 12);
        search.setMaxStringLength(60);
        search.setText(kept);
        name = new GuiTextField(fontRendererObj, guiLeft + 127, guiTop + 6, 56, 12);
        name.setMaxStringLength(24);
        name.setText(shownNet = s().getString("Net"));
        Widget by = add(90, 4, 16, 16, b -> {
            sort = (sort + 1) % 3;
            sortAgain = true;
        });
        by.text = () -> SORTS[sort];
        by.tip = () -> lines(EnumChatFormatting.WHITE + "Sorted by " + SORT_NAMES[sort], EnumChatFormatting.GRAY + "Click: by " + SORT_NAMES[(sort + 1) % 3] + ".");
        Widget way = add(107, 4, 16, 16, b -> {
            backwards = !backwards;
            sortAgain = true;
        });
        way.text = () -> backwards ? "^" : "v";
        way.tip = () -> lines(EnumChatFormatting.WHITE + (backwards ? "Backwards" : "Forwards"), EnumChatFormatting.GRAY + "Click to turn it round.");
        int top = GlassMenu.craftY(rows);
        Widget clear = add(6, top - 1, 16, 18, b -> send(GlassMenu.CLEAR, 0, 0));
        clear.icon = () -> ICON_CLEAR;
        clear.tip = () -> lines(EnumChatFormatting.WHITE + "Empty the grid", "What lies in it goes into the network.");
    }

    // ---- the list ----------------------------------------------------------------------------------------------------------

    /** Sorts and filters again when something changed: at most twice a second, and not while shift is held. */
    private void refresh() {
        long now = System.currentTimeMillis();
        if (!sortAgain && (sortedNews == c.news || now - sortedAt < 500 || shift())) return;
        sortAgain = false;
        sortedNews = c.news;
        sortedAt = now;
        String[] words = search.getText()
            .toLowerCase(Locale.ROOT)
            .trim()
            .split("\\s+");
        List<GlassMenu.Shown> out = new ArrayList<>();
        for (GlassMenu.Shown e : c.shown.values()) if (matches(e, words)) out.add(e);
        Comparator<GlassMenu.Shown> by = sort == 0 ? (a, b) -> Long.compare(b.count, a.count)
            : sort == 1 ? Comparator.comparing(GlassMenu.Shown::name) : Comparator.comparing(GlassMenu.Shown::mod)
                .thenComparing(GlassMenu.Shown::name);
        if (backwards) by = by.reversed();
        out.sort(by.thenComparingInt(e -> e.id));
        list = out;
        scrollTo(first);
    }

    private static boolean matches(GlassMenu.Shown e, String[] words) {
        for (String w : words) {
            if (w.isEmpty()) continue;
            if (w.startsWith("@") ? !e.mod()
                .contains(w.substring(1)) : !e.name()
                    .contains(w)) return false;
        }
        return true;
    }

    private int lines() {
        return (list.size() + 8) / 9;
    }

    private void scrollTo(int line) {
        first = Math.max(0, Math.min(line, lines() - rows));
    }

    /** The kind under the mouse, or null; -1 in {@code at} when the mouse isn't over the list. */
    private int cell(int mx, int my) {
        int x = mx - guiLeft - 7, y = my - guiTop - GlassMenu.TOP;
        return x < 0 || y < 0 || x >= 162 || y >= rows * 18 ? -1 : first * 9 + y / 18 * 9 + x / 18;
    }

    private GlassMenu.Shown at(int cell) {
        if (cell < 0 || cell >= list.size()) return null;
        GlassMenu.Shown e = list.get(cell);
        return c.shown.get(e.id) == e ? e : null;
    }

    /** For NEI: the item under the mouse. */
    public ItemStack under(int mx, int my) {
        GlassMenu.Shown e = at(cell(mx, my));
        return e == null ? null : e.item;
    }

    // ---- drawing -----------------------------------------------------------------------------------------------------------

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mx, int my) {
        refresh();
        GL11.glColor4f(1, 1, 1, 1);
        panel(guiLeft, guiTop, xSize, ySize);
        int x0 = guiLeft + 8, y0 = guiTop + GlassMenu.TOP + 1, hover = cell(mx, my);
        for (int i = 0; i < rows * 9; i++) slot(x0 + i % 9 * 18, y0 + i / 9 * 18, first * 9 + i == hover, false);
        for (int i = 0; i < rows * 9; i++) {
            GlassMenu.Shown e = at(first * 9 + i);
            if (e != null) item(e.item, x0 + i % 9 * 18, y0 + i / 9 * 18);
        }
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glPushMatrix();
        GL11.glScalef(.5F, .5F, 1);
        for (int i = 0; i < rows * 9; i++) {
            GlassMenu.Shown e = at(first * 9 + i);
            if (e == null) continue;
            String n = number(e.count);
            fontRendererObj.drawStringWithShadow(n, (x0 + i % 9 * 18 + 16) * 2 - fontRendererObj.getStringWidth(n), (y0 + i / 9 * 18 + 11) * 2, 0xFFFFFF);
        }
        GL11.glPopMatrix();
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        // The bar on the right
        int h = rows * 18, all = Math.max(rows, lines()), size = Math.max(10, h * rows / all), at = all == rows ? 0 : (h - size) * first / (all - rows);
        drawRect(guiLeft + 173, y0 - 1, guiLeft + 185, y0 - 1 + h, 0xFF373737);
        drawRect(guiLeft + 174, y0 + at, guiLeft + 184, y0 - 2 + at + size, all == rows ? 0xFF6A6A6A : 0xFFC6C6C6);
        drawSlots();
        drawWidgets(mx, my);
        search.drawTextBox();
        if (search.getText()
            .isEmpty() && !search.isFocused()) fontRendererObj.drawString("Search, @mod", guiLeft + 12, guiTop + 8, 0x707070);
        name.drawTextBox();
        int ax = guiLeft + 88, ay = guiTop + GlassMenu.craftY(rows) + 22; // the arrow to what the grid makes
        drawRect(ax, ay + 2, ax + 14, ay + 6, 0xFF6A6A6A);
        for (int i = 0; i < 6; i++) drawRect(ax + 14 + i, ay - 2 + i, ax + 15 + i, ay + 10 - i, 0xFF6A6A6A);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        int y = GlassMenu.craftY(rows) + 58;
        if (!s().getBoolean("On")) fontRendererObj.drawString("No Astral Loom on this network yet.", 8, y, 0x9A4A1A);
        else fontRendererObj.drawString(String.format("%s of %s items, %,d kinds", number(s().getLong("Items")), number(s().getLong("Most")), s().getInteger("Kinds")), 8,
            y, 0x505050);
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        if (dragging) {
            if (Mouse.isButtonDown(0)) {
                int h = rows * 18;
                scrollTo((int) Math.round((my - guiTop - GlassMenu.TOP - 6) / (double) Math.max(1, h - 10) * (lines() - rows)));
            } else dragging = false;
        }
        super.drawScreen(mx, my, partial);
        if (widgetTip(mx, my) || mc.thePlayer.inventory.getItemStack() != null) return;
        GlassMenu.Shown e = at(cell(mx, my));
        if (e != null) {
            @SuppressWarnings("unchecked")
            List<String> tip = e.item.getTooltip(mc.thePlayer, mc.gameSettings.advancedItemTooltips);
            tip.add(EnumChatFormatting.GRAY + String.format("%,d in the network", e.count));
            drawHoveringText(tip, mx, my, fontRendererObj);
        } else if (mx >= guiLeft + 126 && mx < guiLeft + 184 && my >= guiTop + 5 && my < guiTop + 19)
            drawHoveringText(lines(EnumChatFormatting.WHITE + "The network this Glass looks into", "Type another of your team's names and press Enter."), mx, my, fontRendererObj);
    }

    // ---- input -------------------------------------------------------------------------------------------------------------

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        name.mouseClicked(mx, my, button);
        search.mouseClicked(mx, my, button);
        if (button == 1 && mx >= search.xPosition && mx < search.xPosition + search.width && my >= search.yPosition && my < search.yPosition + search.height) {
            search.setText("");
            typed();
        }
        int at = cell(mx, my);
        if (at >= 0) {
            GlassMenu.Shown e = at(at);
            if (mc.thePlayer.inventory.getItemStack() != null) send(GlassMenu.PUT, 0, button == 1 ? 1 : 0);
            else if (e != null) send(GlassMenu.TAKE, e.id, shift() ? 2 : button == 1 ? 1 : 0);
            return;
        }
        if (button == 0 && mx >= guiLeft + 173 && mx < guiLeft + 185 && my >= guiTop + GlassMenu.TOP && my < guiTop + GlassMenu.TOP + rows * 18) {
            dragging = true;
            return;
        }
        super.mouseClicked(mx, my, button);
    }

    private void typed() {
        kept = search.getText();
        first = 0;
        sortAgain = true;
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int dir = wheel(), mx = mouseX(), my = mouseY();
        if (dir == 0) return;
        GlassMenu.Shown e = at(cell(mx, my));
        if (shift() && e != null && dir < 0) send(GlassMenu.TAKE, e.id, 3); // one more onto the hand
        else if (shift() && dir > 0 && cell(mx, my) >= 0) send(GlassMenu.PUT, 0, 1);
        else if (my < guiTop + GlassMenu.TOP + rows * 18) scrollTo(first - dir);
    }

    @Override
    protected void keyTyped(char ch, int key) {
        GuiTextField f = search.isFocused() ? search : name.isFocused() ? name : null;
        if (f == null) {
            super.keyTyped(ch, key);
            return;
        }
        if (key == Keyboard.KEY_ESCAPE) f.setFocused(false);
        else if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
            if (f == name) ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, GlassMenu.NAME, 0, 0, null, name.getText()));
            f.setFocused(false);
        } else if (f.textboxKeyTyped(ch, key) && f == search) typed();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        search.updateCursorCounter();
        name.updateCursorCounter();
        String net = s().getString("Net");
        if (!net.equals(shownNet) && !name.isFocused()) name.setText(shownNet = net);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        super.onGuiClosed();
    }
}
