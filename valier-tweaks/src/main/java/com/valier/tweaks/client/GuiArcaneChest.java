package com.valier.tweaks.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiTextField;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeActionMessage;
import com.valier.tweaks.storage.ChestMenu;
import com.valier.tweaks.storage.TileArcaneChest;

/**
 * 2.28.0: the inside of an Arcane Compressed Chest ({@link ChestMenu}): every kind once with how many there are, searched and
 * sorted here, with as many rows as the window has room for; in violet and gold, as the chest is.
 */
public class GuiArcaneChest extends ValierScreen {

    private static final int HULL = 0xFF2A2338, LINE = 0xFF15101E, GOLD = 0xFFD08E29, BRIGHT = 0xFFF1BC4D, DARK = 0xFF8E5518, PIT = 0xFF1A1426, CELL = 0xFF3A314C,
        LIGHT = 0xFF34E6D2, INK = 0xE8DCF8, FAINT = 0xA79ABF;
    private static final String[] SORTS = { "#", "A", "M" }, SORT_NAMES = { "amount", "name", "mod" };
    /** Kept between openings. */
    private static int sort;
    private static boolean backwards;
    private static String kept = "";

    final ChestMenu c;
    private GuiTextField search;
    private int rows = 6, first;
    private List<ChestMenu.Shown> list = new ArrayList<>();
    private int sortedNews = -1;
    private long sortedAt;
    private boolean sortAgain = true, dragging;

    public GuiArcaneChest(ChestMenu c) {
        super(c);
        this.c = c;
        xSize = 192;
    }

    @Override
    void send(int action, int a, int b) {
        ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, action, a, b, null, null));
    }

    @Override
    public void initGui() {
        rows = Math.max(3, Math.min(14, (height - ChestMenu.own(0) - 84 - 8) / 18));
        c.layout(rows);
        ySize = ChestMenu.own(rows) + 82;
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        widgets.clear();
        search = new GuiTextField(fontRendererObj, guiLeft + 9, guiTop + 7, 96, 12);
        search.setMaxStringLength(60);
        search.setText(kept);
        Widget by = add(109, 5, 16, 16, b -> {
            sort = (sort + 1) % 3;
            sortAgain = true;
        });
        by.text = () -> SORTS[sort];
        by.tip = () -> lines(EnumChatFormatting.WHITE + "Sorted by " + SORT_NAMES[sort], EnumChatFormatting.GRAY + "Click: by " + SORT_NAMES[(sort + 1) % 3] + ".");
        Widget way = add(127, 5, 16, 16, b -> {
            backwards = !backwards;
            sortAgain = true;
        });
        way.text = () -> backwards ? "^" : "v";
        way.tip = () -> lines(EnumChatFormatting.WHITE + (backwards ? "Backwards" : "Forwards"), EnumChatFormatting.GRAY + "Click to turn it round.");
        Widget match = add(145, 5, 40, 16, b -> send(ChestMenu.MATCH, 0, 0));
        match.text = () -> "Fill";
        match.tip = () -> lines(EnumChatFormatting.WHITE + "Put in what it already holds", "From your inventory, not from the hotbar.");
    }

    // ---- the list ------------------------------------------------------------------------------------------------------------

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
        List<ChestMenu.Shown> out = new ArrayList<>();
        for (ChestMenu.Shown e : c.shown.values()) if (matches(e, words)) out.add(e);
        Comparator<ChestMenu.Shown> by = sort == 0 ? (a, b) -> Integer.compare(b.count, a.count)
            : sort == 1 ? Comparator.comparing(ChestMenu.Shown::name) : Comparator.comparing(ChestMenu.Shown::mod)
                .thenComparing(ChestMenu.Shown::name);
        if (backwards) by = by.reversed();
        out.sort(by.thenComparingInt(e -> e.id));
        list = out;
        scrollTo(first);
    }

    private static boolean matches(ChestMenu.Shown e, String[] words) {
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

    /** The place under the mouse, -1 when it isn't over the list. */
    private int cell(int mx, int my) {
        int x = mx - guiLeft - 7, y = my - guiTop - ChestMenu.TOP;
        return x < 0 || y < 0 || x >= 162 || y >= rows * 18 ? -1 : first * 9 + y / 18 * 9 + x / 18;
    }

    private ChestMenu.Shown at(int cell) {
        if (cell < 0 || cell >= list.size()) return null;
        ChestMenu.Shown e = list.get(cell);
        return c.shown.get(e.id) == e ? e : null;
    }

    /** For NEI: the item under the mouse. */
    public ItemStack under(int mx, int my) {
        ChestMenu.Shown e = at(cell(mx, my));
        return e == null ? null : e.item;
    }

    // ---- drawing -------------------------------------------------------------------------------------------------------------

    private static void cell(int x, int y, boolean on) {
        drawRect(x - 1, y - 1, x + 17, y + 17, LINE);
        drawRect(x, y, x + 16, y + 16, on ? 0xFF5C4F78 : CELL);
        drawRect(x, y + 15, x + 16, y + 16, on ? LIGHT : 0xFF4A3F60);
    }

    private void frame(int x, int y, int w, int h) {
        drawRect(x + 1, y, x + w - 1, y + h, LINE);
        drawRect(x, y + 1, x + w, y + h - 1, LINE);
        drawRect(x + 1, y + 1, x + w - 1, y + h - 1, GOLD);
        drawRect(x + 1, y + 1, x + w - 2, y + 2, BRIGHT);
        drawRect(x + 1, y + 1, x + 2, y + h - 2, BRIGHT);
        drawRect(x + 2, y + h - 2, x + w - 1, y + h - 1, DARK);
        drawRect(x + w - 2, y + 2, x + w - 1, y + h - 1, DARK);
        drawRect(x + 3, y + 3, x + w - 3, y + h - 3, LINE);
        drawGradientRect(x + 4, y + 4, x + w - 4, y + h - 4, 0xFF3A3050, HULL);
        for (int i = 0; i < 4; i++) { // gold corners with a spark of light
            int cx = i % 2 == 0 ? x : x + w - 6, cy = i < 2 ? y : y + h - 6;
            drawRect(cx, cy, cx + 6, cy + 6, LINE);
            drawRect(cx + 1, cy + 1, cx + 5, cy + 5, BRIGHT);
            drawRect(cx + 2, cy + 2, cx + 4, cy + 4, LIGHT);
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mx, int my) {
        refresh();
        GL11.glColor4f(1, 1, 1, 1);
        frame(guiLeft, guiTop, xSize, ySize);
        int x0 = guiLeft + 8, y0 = guiTop + ChestMenu.TOP + 1, hover = cell(mx, my);
        drawRect(x0 - 3, y0 - 3, guiLeft + 187, y0 + rows * 18 + 1, DARK);
        drawRect(x0 - 2, y0 - 2, guiLeft + 186, y0 + rows * 18, PIT);
        for (int i = 0; i < rows * 9; i++) cell(x0 + i % 9 * 18, y0 + i / 9 * 18, first * 9 + i == hover);
        for (int i = 0; i < rows * 9; i++) {
            ChestMenu.Shown e = at(first * 9 + i);
            if (e != null) item(e.item, x0 + i % 9 * 18, y0 + i / 9 * 18);
        }
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glPushMatrix();
        GL11.glScalef(.5F, .5F, 1);
        for (int i = 0; i < rows * 9; i++) {
            ChestMenu.Shown e = at(first * 9 + i);
            if (e == null) continue;
            String n = number(e.count);
            fontRendererObj.drawStringWithShadow(n, (x0 + i % 9 * 18 + 16) * 2 - fontRendererObj.getStringWidth(n), (y0 + i / 9 * 18 + 11) * 2,
                e.count >= TileArcaneChest.EACH ? 0xFFC050 : 0xFFFFFF);
        }
        GL11.glPopMatrix();
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        int count = lines(), h = rows * 18, all = Math.max(rows, count), size = Math.max(10, h * rows / all), at = all == rows ? 0 : (h - size) * first / (all - rows);
        drawRect(guiLeft + 173, y0 - 1, guiLeft + 185, y0 - 1 + h, LINE);
        drawRect(guiLeft + 174, y0 + at, guiLeft + 184, y0 - 2 + at + size, all == rows ? 0xFF4A3F60 : GOLD);
        for (Object o : inventorySlots.inventorySlots) {
            Slot s = (Slot) o;
            cell(guiLeft + s.xDisplayPosition, guiTop + s.yDisplayPosition, false);
        }
        drawWidgets(mx, my);
        search.drawTextBox();
        if (search.getText()
            .isEmpty() && !search.isFocused()) fontRendererObj.drawString("Search, @mod", guiLeft + 12, guiTop + 9, 0x707070);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        int y = ChestMenu.own(rows) - 13;
        fontRendererObj.drawString(String.format("%s items", number(c.items)), 8, y, INK);
        String k = c.kinds + " of " + TileArcaneChest.KINDS + " kinds";
        fontRendererObj.drawString(k, 184 - fontRendererObj.getStringWidth(k), y, c.kinds >= TileArcaneChest.KINDS ? 0xFFC050 : FAINT);
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        if (dragging) {
            if (Mouse.isButtonDown(0)) scrollTo((int) Math.round((my - guiTop - ChestMenu.TOP - 6) / (double) Math.max(1, rows * 18 - 10) * (lines() - rows)));
            else dragging = false;
        }
        super.drawScreen(mx, my, partial);
        if (widgetTip(mx, my) || mc.thePlayer.inventory.getItemStack() != null) return;
        ChestMenu.Shown e = at(cell(mx, my));
        if (e == null) return;
        @SuppressWarnings("unchecked")
        List<String> tip = e.item.getTooltip(mc.thePlayer, mc.gameSettings.advancedItemTooltips);
        tip.add(EnumChatFormatting.GRAY + String.format("%,d of %,d here", e.count, TileArcaneChest.EACH));
        drawHoveringText(tip, mx, my, fontRendererObj);
    }

    // ---- input ---------------------------------------------------------------------------------------------------------------

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        search.mouseClicked(mx, my, button);
        if (button == 1 && mx >= search.xPosition && mx < search.xPosition + search.width && my >= search.yPosition && my < search.yPosition + search.height) {
            search.setText("");
            typed();
        }
        int at = cell(mx, my);
        if (at >= 0) {
            ChestMenu.Shown e = at(at);
            if (mc.thePlayer.inventory.getItemStack() != null) send(ChestMenu.PUT, 0, button == 1 ? 1 : 0);
            else if (e != null) send(ChestMenu.TAKE, e.id, shift() ? 2 : button == 1 ? 1 : 0);
            return;
        }
        if (button == 0 && mx >= guiLeft + 173 && mx < guiLeft + 185 && my >= guiTop + ChestMenu.TOP && my < guiTop + ChestMenu.TOP + rows * 18) {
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
        ChestMenu.Shown e = at(cell(mx, my));
        if (shift() && e != null && dir < 0) send(ChestMenu.TAKE, e.id, 3); // one more onto the hand
        else if (shift() && dir > 0 && cell(mx, my) >= 0) send(ChestMenu.PUT, 0, 1);
        else if (my < guiTop + ChestMenu.TOP + rows * 18) scrollTo(first - dir);
    }

    @Override
    protected void keyTyped(char ch, int key) {
        if (!search.isFocused()) super.keyTyped(ch, key);
        else if (key == Keyboard.KEY_ESCAPE || key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) search.setFocused(false);
        else if (search.textboxKeyTyped(ch, key)) typed();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        search.updateCursorCounter();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        super.onGuiClosed();
    }
}
