package com.valier.tweaks.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.ContainerPipeFace;
import com.valier.tweaks.pipe.FaceConfig;
import com.valier.tweaks.pipe.FilterList;
import com.valier.tweaks.pipe.Pages;
import com.valier.tweaks.pipe.PipeActionMessage;

/**
 * What Valier's menus share (the pipe face menu, the loot spawner menu): vanilla-style panels and slots drawn as
 * rectangles, icon buttons with tooltips ({@link Widget}, icons from {@code textures/gui/pipe_icons.png}), and the
 * filter lists: tabs (Allow, Deny, Void), the toolbar for the list shown (items / mods / existing, damage, NBT, ore
 * dictionary, snapshot, clear) and its ghost slots ({@link ContainerPipeFace.Ghost}). Clicks go to the server as
 * {@link PipeActionMessage}s, whose codes every Valier menu reads the same way.
 * <p>
 * 2.5.0: a list has pages ({@link Pages}). The ghost slots show one; arrows and a "2/3" label under them turn it, and
 * so does the mouse wheel over the slots. Ghost slots are told apart by their entry over all pages ({@link #ghostAt},
 * {@link #selected}), and a click on one goes to the server naming that entry ({@link PipeActionMessage#GHOST}).
 */
public abstract class ValierScreen extends GuiContainer {

    static final ResourceLocation ICONS = new ResourceLocation(ValierTweaks.MODID, "textures/gui/pipe_icons.png");
    // Icon strip positions (tools/gui_icons.py).
    static final int ICON_OFF = 0, ICON_ALLOW = 6, ICON_DENY = 7, ICON_CLEAR = 8, ICON_CHECK = 9, ICON_CROSS = 10,
        ICON_ITEMS = 11, ICON_MODS = 12, ICON_EXISTING = 13, ICON_SNAPSHOT = 14, ICON_TAG = 15, ICON_VOID = 16,
        ICON_SPREAD = 17; // + Spread ordinal
    static final int[] LIST_ICONS = { ICON_ALLOW, ICON_DENY, ICON_VOID };
    static final int[] LIST_COLOURS = { 0x7CFF7C, 0xFF7C7C, 0xE6A0FF };
    static final int[] AMOUNT_COLOURS = { 0xFFFF60, 0xFFFF60, 0xE6A0FF };
    static final int TEXT = 0x404040;

    final List<Widget> widgets = new ArrayList<>();
    /** The ghost slot picked last (for its amount): its entry over all pages, or -1. */
    int selected = -1;

    ValierScreen(Container c) {
        super(c);
    }

    /** One action to the server for this menu. */
    abstract void send(int action, int a, int b);

    /** The list the ghost slots show, and its number ({@link FaceConfig#ALLOW}, DENY or VOID); screens with lists say. */
    FilterList fl() {
        return null;
    }

    int listShown() {
        return FaceConfig.ALLOW;
    }

    FilterList listAt(int list) {
        return null;
    }

    /** Shows another list (the screen's own copy at once, then the server's say). */
    void pickList(int list) {}

    /** Whether a list does anything now (greyed when not). */
    boolean listUsed(int list) {
        return true;
    }

    /** What a list does, for its tab's tooltip. */
    List<String> listExplain(int list) {
        return lines(EnumChatFormatting.WHITE + FaceConfig.LIST_NAMES[list] + " list (" + listAt(list).entries() + ")");
    }

    boolean kindShown(FaceConfig.Kind k) {
        return true;
    }

    /** Whether the list toolbar and the ghost slots are on screen. */
    boolean toolbarShown() {
        return true;
    }

    boolean snapshotShown() {
        return true;
    }

    /** 2.5.0: the page of the list shown (from 0), how many it has, and showing another (the screen's copy at once). */
    int page() {
        return 0;
    }

    int pages() {
        return 1;
    }

    void showPage(int page) {}

    /** Turns to a page: the screen's copy at once, then the server's say. */
    void turnPage(int to) {
        int p = Pages.turn(0, pages(), to);
        if (p == page()) return;
        selected = -1;
        showPage(p);
        send(PipeActionMessage.PAGE, p, 0);
    }

    /** The mouse wheel over the ghost slots turns the page (true: it did something there). */
    boolean wheelPages(int mx, int my, int dir) {
        if (!toolbarShown() || pages() <= 1 || !overGhosts(mx, my)) return false;
        turnPage(Pages.wheel(page(), pages(), dir));
        return true;
    }

    List<String> snapshotTip() {
        return lines(EnumChatFormatting.WHITE + "Snapshot", "The " + FaceConfig.LIST_NAMES[listShown()] + " list becomes what the block",
            "on this face holds now (each item once).");
    }

    static boolean shift() {
        return GuiScreen.isShiftKeyDown();
    }

    // ---- building ---------------------------------------------------------------------------------------------------

    Widget add(int x, int y, int w, int h, IntConsumer click) {
        Widget wd = new Widget(x, y, w, h, click);
        widgets.add(wd);
        return wd;
    }

    /** A number with a minus button on its left and a plus on its right (shift: the big step). */
    void stepper(int x, int y, int h, int boxW, int action, int small, int big, Supplier<String> value,
        Supplier<List<String>> tip) {
        Widget minus = add(x, y, 12, h, b -> send(action, -(shift() ? big : small), 0));
        minus.text = () -> "-";
        Widget box = add(x + 12, y, boxW, h, null);
        box.text = value;
        box.flat = true;
        box.wheel = d -> send(action, d * (shift() ? big : small), 0);
        Widget plus = add(x + 12 + boxW, y, 12, h, b -> send(action, shift() ? big : small, 0));
        plus.text = () -> "+";
        minus.tip = tip;
        box.tip = tip;
        plus.tip = tip;
    }

    /** Tabs of 52 × 11, one per list, from x. */
    /** What this screen calls a list. */
    String listName(int list) {
        return FaceConfig.LIST_NAMES[list];
    }

    void addListTabs(int x, int y, int... lists) {
        for (int k = 0; k < lists.length; k++) {
            int list = lists[k];
            Widget t = add(x + 53 * k, y, 52, 11, b -> {
                selected = -1;
                pickList(list);
            });
            t.text = () -> listName(list) + " " + listAt(list).entries();
            t.on = () -> listShown() == list;
            t.colour = () -> listUsed(list) ? LIST_COLOURS[list] : 0x909090;
            t.tip = () -> listExplain(list);
        }
    }

    /** The list toolbar: 9 buttons of 18 from x 8, all for the list shown. */
    void addToolbar(int y) {
        for (FaceConfig.Kind k : FaceConfig.Kind.values()) {
            Widget w = add(8 + 18 * k.ordinal(), y, 18, 18, b -> send(PipeActionMessage.KIND, k.ordinal(), 0));
            w.icon = () -> k == FaceConfig.Kind.ITEMS ? ICON_ITEMS : k == FaceConfig.Kind.MODS ? ICON_MODS : ICON_EXISTING;
            w.on = () -> fl().kind == k;
            w.visible = () -> toolbarShown() && kindShown(k);
            w.tip = () -> lines(EnumChatFormatting.WHITE + k.words + (fl().kind == k ? " (on)" : ""), k.explain);
        }
        Widget info = add(62, y, 18, 18, null);
        info.icon = () -> LIST_ICONS[FaceConfig.base(listShown())];
        info.flat = true;
        info.visible = this::toolbarShown;
        info.tip = () -> listExplain(listShown());
        Widget damage = add(80, y, 18, 18, b -> send(PipeActionMessage.DAMAGE, b == 1 ? -1 : 1, 0));
        damage.item = () -> new ItemStack(Items.iron_sword, 1, damageShown());
        damage.overlay = this::damageMark;
        damage.visible = this::toolbarShown;
        damage.tip = () -> lines(EnumChatFormatting.WHITE + fl().damage.words, fl().damage.explain,
            EnumChatFormatting.GRAY + "Click: next. Right-click: back.");
        Widget nbt = add(98, y, 18, 18, b -> send(PipeActionMessage.NBT, 0, 0));
        nbt.item = () -> new ItemStack(Items.name_tag);
        nbt.badge = () -> fl().matchNbt ? ICON_CHECK : ICON_CROSS;
        nbt.visible = this::toolbarShown;
        nbt.tip = () -> lines(EnumChatFormatting.WHITE + (fl().matchNbt ? "Match NBT" : "Ignore NBT"),
            fl().matchNbt ? "Enchantments, names and the like must be the same." : "Enchantments, names and the like don't matter.");
        Widget ore = add(116, y, 18, 18, b -> send(PipeActionMessage.ORE, 0, 0));
        ore.item = () -> new ItemStack(Blocks.iron_ore);
        ore.badge = () -> fl().oreDict ? ICON_CHECK : ICON_CROSS;
        ore.visible = this::toolbarShown;
        ore.tip = () -> lines(EnumChatFormatting.WHITE + "Ore dictionary " + (fl().oreDict ? "on" : "off"),
            "On: items sharing an ore dictionary name", "match (any copper ingot for a copper ingot).");
        Widget snap = add(134, y, 18, 18, b -> send(PipeActionMessage.SNAPSHOT, 0, 0));
        snap.icon = () -> ICON_SNAPSHOT;
        snap.visible = () -> toolbarShown() && snapshotShown();
        snap.tip = this::snapshotTip;
        Widget clear = add(152, y, 18, 18, b -> send(PipeActionMessage.CLEAR, 0, 0));
        clear.icon = () -> ICON_CLEAR;
        clear.visible = this::toolbarShown;
        clear.tip = () -> lines(EnumChatFormatting.WHITE + "Clear the " + FaceConfig.LIST_NAMES[listShown()] + " list");
    }

    /** 2.5.0: how wide the page arrows and label are ({@link #addPager}). */
    static final int PAGER_W = 72;

    /**
     * 2.5.0, the page arrows and label, from x: an 11-wide arrow, the "Page 2/3" label (50 wide), an arrow. Shown when
     * the list has more than one page. The wheel over any of them turns the page too.
     */
    void addPager(int x, int y, int h) {
        Widget prev = add(x, y, 11, h, b -> turnPage(page() - 1));
        prev.text = () -> "<";
        Widget label = add(x + 11, y, 50, h, null);
        label.text = () -> Pages.label(page(), pages());
        label.flat = true;
        Widget next = add(x + 61, y, 11, h, b -> turnPage(page() + 1));
        next.text = () -> ">";
        for (Widget w : new Widget[] { prev, label, next }) {
            w.visible = () -> toolbarShown() && pages() > 1;
            w.wheel = d -> turnPage(Pages.wheel(page(), pages(), d));
            w.tip = () -> lines(EnumChatFormatting.WHITE + "Page " + (page() + 1) + " of " + pages(),
                FaceConfig.LIST_NAMES[listShown()] + " list: " + listAt(listShown()).entries() + " entries, "
                    + FilterList.PAGE + " a page.", EnumChatFormatting.GRAY + "Arrows, or the mouse wheel over the slots.");
        }
        prev.colour = () -> page() > 0 ? 0xFFFFFF : 0x707070;
        next.colour = () -> page() < pages() - 1 ? 0xFFFFFF : 0x707070;
    }

    int damageShown() {
        switch (fl().damage) {
            case D25:
                return 80;
            case D50:
                return 140;
            case D75:
            case DAMAGED:
                return 200;
            default:
                return 0;
        }
    }

    String damageMark() {
        switch (fl().damage) {
            case EXACT:
                return "=";
            case ANY:
                return "*";
            case UNDAMAGED:
                return "0";
            case DAMAGED:
                return "!";
            case D25:
                return "25";
            case D50:
                return "50";
            default:
                return "75";
        }
    }

    /** A line cut to a width at a word, with ".." when cut (2.5.0: the line beside the page arrows). */
    String fit(String s, int w) {
        if (fontRendererObj.getStringWidth(s) <= w) return s;
        String cut = fontRendererObj.trimStringToWidth(s, w - fontRendererObj.getStringWidth(".."));
        int space = cut.lastIndexOf(' ');
        if (space > cut.length() / 2) cut = cut.substring(0, space);
        while (cut.endsWith(",") || cut.endsWith(":") || cut.endsWith(" ")) cut = cut.substring(0, cut.length() - 1);
        return cut + "..";
    }

    static List<String> lines(String... l) {
        return new ArrayList<>(Arrays.asList(l));
    }

    static String number(long n) {
        if (n >= 1_000_000_000_000_000L) return String.format("%.1fP", n / 1e15)
            .replace(".0P", "P");
        if (n >= 1_000_000_000_000L) return String.format("%.1fT", n / 1e12)
            .replace(".0T", "T");
        if (n >= 1_000_000_000L) return String.format("%.1fG", n / 1e9)
            .replace(".0G", "G");
        if (n >= 1_000_000L) return String.format("%.1fM", n / 1e6)
            .replace(".0M", "M");
        if (n >= 100_000) return (n / 1000) + "k";
        if (n >= 10_000) return String.format("%.1fk", n / 1000.0)
            .replace(".0k", "k");
        return String.valueOf(n);
    }

    // ---- drawing ------------------------------------------------------------------------------------------------------

    /** 2.29.0: whether this menu is in the arcane look now ({@link MenuLook}). */
    boolean arcane() {
        return MenuLook.arcane();
    }

    /** Text on the panel, its colour given for the grey one. */
    void write(String s, int x, int y, int rgb) {
        if (DevMenus.ENABLED) inside(s, x);
        fontRendererObj.drawString(s, x, y, arcane() ? MenuLook.ink(rgb) : rgb);
    }

    static int LINES;
    private static final java.util.Set<String> OUT = new java.util.HashSet<>();

    /** The menu test: no line may run over the panel's edge, wherever the matrix puts it. */
    boolean inside(String s, int x) {
        LINES++;
        java.nio.FloatBuffer b = org.lwjgl.BufferUtils.createFloatBuffer(16);
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, b);
        float x0 = b.get(12) + x * b.get(0), x1 = x0 + fontRendererObj.getStringWidth(s) * b.get(0), out = Math.max(x1 - (guiLeft + xSize - 4), guiLeft + 4 - x0);
        if (out > 0 && OUT.add(getClass().getSimpleName() + s)) ValierTweaks.LOG.error(String.format("[DevProgress] FAIL %s: \"%s\" runs %.0f px out", getClass().getSimpleName(), s, out));
        return out <= 0;
    }

    /** 2.32.3: a line that must end inside the panel: a little smaller when it is too long, and cut only when that isn't enough. */
    void writeIn(String s, int x, int y, int rgb) {
        writeIn(s, x, y, xSize - 8 - x, rgb);
    }

    void writeIn(String s, int x, int y, int w, int rgb) {
        int have = fontRendererObj.getStringWidth(s);
        if (have <= w) {
            write(s, x, y, rgb);
            return;
        }
        float f = Math.max(0.8F, (float) w / have);
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y + 4 * (1 - f), 0);
        GL11.glScalef(f, f, 1);
        write(fit(s, (int) Math.ceil(w / f)), 0, 0, rgb);
        GL11.glPopMatrix();
    }

    void writeSplit(String s, int x, int y, int w, int rgb) {
        fontRendererObj.drawSplitString(s, x, y, w, arcane() ? MenuLook.ink(rgb) : rgb);
    }

    /** A part of the panel: the greys it is made of follow the look, other colours stay. */
    void rect(int x0, int y0, int x1, int y1, int argb) {
        drawRect(x0, y0, x1, y1, arcane() ? MenuLook.fill(argb) : argb);
    }

    /** A text field, in a gold rim in the arcane look. */
    void field(GuiTextField f) {
        f.drawTextBox();
        if (!arcane() || !f.getVisible()) return;
        int x0 = f.xPosition - 1, y0 = f.yPosition - 1, x1 = f.xPosition + f.width + 1, y1 = f.yPosition + f.height + 1, c = f.isFocused() ? MenuLook.BRIGHT : MenuLook.DARK;
        drawRect(x0, y0, x1, y0 + 1, c);
        drawRect(x0, y1 - 1, x1, y1, c);
        drawRect(x0, y0 + 1, x0 + 1, y1 - 1, c);
        drawRect(x1 - 1, y0 + 1, x1, y1 - 1, c);
    }

    void panel(int x, int y, int w, int h) {
        if (arcane()) {
            MenuLook.panel(x, y, w, h);
            return;
        }
        drawRect(x + 1, y, x + w - 1, y + h, 0xFF000000);
        drawRect(x, y + 1, x + w, y + h - 1, 0xFF000000);
        drawRect(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        drawRect(x + 1, y + 1, x + w - 3, y + 3, 0xFFFFFFFF);
        drawRect(x + 1, y + 1, x + 3, y + h - 3, 0xFFFFFFFF);
        drawRect(x + 3, y + h - 3, x + w - 1, y + h - 1, 0xFF555555);
        drawRect(x + w - 3, y + 3, x + w - 1, y + h - 1, 0xFF555555);
    }

    /** A vanilla slot; filter (ghost) slots are a cooler grey, so they don't read as inventory. */
    void slot(int x, int y, boolean on, boolean ghost) {
        if (arcane()) {
            drawRect(x - 1, y - 1, x + 17, y + 17, MenuLook.LINE);
            drawRect(x, y, x + 16, y + 16, on ? MenuLook.LIT : ghost ? 0xFF2C3654 : MenuLook.CELL);
            drawRect(x, y + 15, x + 16, y + 16, on ? MenuLook.LIGHT : ghost ? 0xFF43548A : MenuLook.EDGE);
            return;
        }
        drawRect(x - 1, y - 1, x + 17, y + 17, 0xFF373737);
        drawRect(x, y, x + 17, y + 17, 0xFFFFFFFF);
        drawRect(x, y, x + 16, y + 16, on ? 0xFF9DA8CC : ghost ? 0xFF7C8698 : 0xFF8B8B8B);
    }

    /** The filter's own area: a sunk, blue-grey tinted frame round its buttons and slots. */
    void filterArea(int x0, int y0, int x1, int y1) {
        if (arcane()) {
            drawRect(x0, y0, x1, y1, MenuLook.DARK);
            drawRect(x0 + 1, y0 + 1, x1 - 1, y1 - 1, MenuLook.PIT);
            return;
        }
        drawRect(x0, y0, x1, y1, 0xFF505A6E);
        drawRect(x0 + 1, y0 + 1, x1, y1, 0xFFFFFFFF);
        drawRect(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xFFAEB7C8);
    }

    /** Every slot on screen (ghosts and hidden slots, moved off screen, told apart). */
    void drawSlots() {
        int first = Pages.first(page());
        for (Object o : inventorySlots.inventorySlots) {
            Slot s = (Slot) o;
            if (s.xDisplayPosition < -500) continue;
            boolean ghost = s instanceof ContainerPipeFace.Ghost;
            slot(guiLeft + s.xDisplayPosition, guiTop + s.yDisplayPosition, ghost && first + s.getSlotIndex() == selected, ghost);
        }
    }

    void item(ItemStack s, int x, int y) {
        if (s == null || s.getItem() == null) return;
        GL11.glPushMatrix();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), s, x, y);
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glPopMatrix();
        GL11.glColor4f(1, 1, 1, 1);
    }

    void icon(int n, int x, int y) {
        mc.getTextureManager()
            .bindTexture(ICONS);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glEnable(GL11.GL_BLEND);
        func_146110_a(x, y, n * 16, 0, 16, 16, 512, 16);
    }

    int left() {
        return guiLeft;
    }

    int top() {
        return guiTop;
    }

    // ---- 2.33.0: the side tabs ---------------------------------------------------------------------------------------------

    SideTabs sideTabs;
    /** The click was for the tabs: letting go is too. */
    private boolean tabHeld;

    /** Its block's sides as tabs, or null. */
    SideTabs makeTabs() {
        return SideTabs.of(this);
    }

    int high() {
        return ySize;
    }

    /** Text outside the panel or over it, which the menu test's edges don't count for. */
    void small(String s, int x, int y, int rgb) {
        fontRendererObj.drawString(s, x, y, arcane() ? MenuLook.ink(rgb) : rgb);
    }

    void letter(String s, int x, int y) {
        small(s, x - fontRendererObj.getStringWidth(s) / 2, y, 0x707070);
    }

    void tip(List<String> l, int mx, int my) {
        drawHoveringText(l, mx, my, fontRendererObj);
    }

    void clickSound() {
        mc.getSoundHandler()
            .playSound(net.minecraft.client.audio.PositionedSoundRecord.func_147674_a(new ResourceLocation("gui.button.press"), 1.0F));
    }

    /** Nothing under the open side's panel says what it is. */
    @Override
    @SuppressWarnings("rawtypes")
    protected void drawHoveringText(List l, int mx, int my, net.minecraft.client.gui.FontRenderer f) {
        if (sideTabs == null || !sideTabs.quiet(mx, my)) super.drawHoveringText(l, mx, my, f);
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        boolean under = sideTabs != null && sideTabs.over(mx, my) && mc.thePlayer.inventory.getItemStack() == null;
        super.drawScreen(under ? -1000 : mx, under ? -1000 : my, partial);
        if (sideTabs != null) sideTabs.last(mx, my);
    }

    @Override
    public void handleMouseInput() {
        if (Mouse.getEventButton() >= 0 && pressTabs(mouseX(), mouseY(), Mouse.getEventButton(), Mouse.getEventButtonState())) return;
        super.handleMouseInput();
    }

    /** A button down or up: whether it was for the tabs. */
    boolean pressTabs(int mx, int my, int button, boolean down) {
        if (!down) {
            boolean was = tabHeld;
            tabHeld = false;
            return was;
        }
        return tabHeld = sideTabs != null && sideTabs.shown() && sideTabs.press(mx, my, button);
    }

    // ---- 2.29.0: the look button -------------------------------------------------------------------------------------------

    private Widget lookButton;
    /** The button goes up over what it was pressed on, which is no slot: the container must not hear of it. */
    boolean lookPressed;

    /** The tab at the panel's lower left corner that turns the look, or null for a menu with one look only. */
    Widget lookButton() {
        if (lookButton == null || lookButton.y != ySize - 20) {
            lookButton = new Widget(-13, ySize - 20, 14, 14, b -> MenuLook.turn());
            lookButton.tip = () -> lines(EnumChatFormatting.WHITE + "Menu look: " + (arcane() ? "Arcane" : "Light"),
                "Click for the " + (arcane() ? "light" : "arcane") + " one.", EnumChatFormatting.GRAY + "For all Valier menus, on your own screen only.");
        }
        return lookButton;
    }

    private void drawLook(int mx, int my) {
        Widget w = lookButton();
        if (w == null) return;
        w.draw(mx, my);
        int x = guiLeft + w.x + 7, y = guiTop + w.y + 7, c = arcane() ? MenuLook.glow(MenuLook.breath()) : 0xFF5A3E86; // a four-pointed star
        for (int i = 0; i < 5; i++) {
            int r = i < 2 ? 0 : i < 4 ? 1 : 4;
            drawRect(x - r, y - 4 + i, x + r + 1, y - 3 + i, c);
            if (i < 4) drawRect(x - r, y + 4 - i, x + r + 1, y + 5 - i, c);
        }
    }

    @Override
    public void initGui() {
        MenuLook.refresh();
        super.initGui();
        if (sideTabs == null) sideTabs = makeTabs();
        if (sideTabs != null) sideTabs.resized();
    }

    /** The button came up over the tab it was pressed on: not a click beside the panel, which would throw what the mouse holds. */
    @Override
    protected void mouseMovedOrUp(int mx, int my, int button) {
        if (lookPressed && button >= 0) {
            lookPressed = false;
            return;
        }
        super.mouseMovedOrUp(mx, my, button);
    }

    void drawWidgets(int mx, int my) {
        if (sideTabs != null) sideTabs.draw(mx, my);
        drawLook(mx, my);
        for (Widget w : widgets) if (w.shown()) w.draw(mx, my);
    }

    /** The tooltip of the widget under the mouse, if any (true: drawn). */
    boolean widgetTip(int mx, int my) {
        Widget look = lookButton();
        if (look != null && look.over(mx, my)) {
            drawHoveringText(look.tip.get(), mx, my, fontRendererObj);
            return true;
        }
        for (Widget w : widgets) {
            if (w.shown() && w.over(mx, my) && w.tip != null) {
                drawHoveringText(w.tip.get(), mx, my, fontRendererObj);
                return true;
            }
        }
        return false;
    }

    // ---- input -----------------------------------------------------------------------------------------------------

    /** The ghost slot under the mouse: its entry in the list (2.5.0: over all pages), or -1. */
    int ghostAt(int mx, int my) {
        if (!toolbarShown()) return -1;
        for (Object o : inventorySlots.inventorySlots) {
            if (!(o instanceof ContainerPipeFace.Ghost)) continue;
            Slot s = (Slot) o;
            int x = guiLeft + s.xDisplayPosition, y = guiTop + s.yDisplayPosition;
            if (s.xDisplayPosition > -500 && mx >= x - 1 && mx < x + 17 && my >= y - 1 && my < y + 17)
                return Pages.first(page()) + s.getSlotIndex();
        }
        return -1;
    }

    /** Whether the mouse is over the block of ghost slots (gaps included). */
    boolean overGhosts(int mx, int my) {
        if (!toolbarShown()) return false;
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE;
        for (Object o : inventorySlots.inventorySlots) {
            if (!(o instanceof ContainerPipeFace.Ghost)) continue;
            Slot s = (Slot) o;
            if (s.xDisplayPosition < -500) continue;
            x0 = Math.min(x0, s.xDisplayPosition - 1);
            y0 = Math.min(y0, s.yDisplayPosition - 1);
            x1 = Math.max(x1, s.xDisplayPosition + 17);
            y1 = Math.max(y1, s.yDisplayPosition + 17);
        }
        return x0 <= x1 && mx >= guiLeft + x0 && mx < guiLeft + x1 && my >= guiTop + y0 && my < guiTop + y1;
    }

    /**
     * 2.5.0: a click on a ghost slot goes to the server as the entry it shows ({@link PipeActionMessage#GHOST}), so it
     * lands on the page the player sees even right after turning it. Other clicks on a ghost (shift, double) do nothing.
     */
    @Override
    protected void handleMouseClick(Slot slot, int slotId, int button, int type) {
        if (slot instanceof ContainerPipeFace.Ghost) {
            if (type == 0 && (button == 0 || button == 1)) {
                int at = Pages.first(page()) + slot.getSlotIndex();
                selected = at;
                send(PipeActionMessage.GHOST, at, button);
            }
            return;
        }
        super.handleMouseClick(slot, slotId, button, type);
    }

    /** A click on a widget (true: taken). */
    boolean widgetClick(int mx, int my, int button) {
        Widget look = lookButton();
        if (look != null && look.over(mx, my)) {
            mc.getSoundHandler()
                .playSound(net.minecraft.client.audio.PositionedSoundRecord.func_147674_a(new ResourceLocation("gui.button.press"), 1.0F));
            look.click.accept(button);
            lookPressed = true;
            return true;
        }
        for (Widget w : widgets) {
            if (w.shown() && w.over(mx, my) && w.click != null) {
                mc.getSoundHandler()
                    .playSound(net.minecraft.client.audio.PositionedSoundRecord.func_147674_a(new ResourceLocation("gui.button.press"), 1.0F));
                w.click.accept(button);
                return true;
            }
        }
        return false;
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        if (widgetClick(mx, my, button)) return;
        int g = ghostAt(mx, my);
        if (g >= 0) selected = g;
        super.mouseClicked(mx, my, button);
    }

    /** The mouse wheel: on a widget that takes it. Returns the direction (0: none) for the screen's own use. */
    int wheel() {
        int d = Mouse.getEventDWheel();
        if (d == 0) return 0;
        return d > 0 ? 1 : -1;
    }

    int mouseX() {
        return Mouse.getEventX() * width / mc.displayWidth;
    }

    int mouseY() {
        return height - Mouse.getEventY() * height / mc.displayHeight - 1;
    }

    void wheelWidgets(int mx, int my, int dir) {
        if (sideTabs != null && sideTabs.over(mx, my)) return;
        for (Widget w : widgets) if (w.shown() && w.wheel != null && w.over(mx, my)) w.wheel.accept(dir);
    }

    /** An item dropped from NEI's panel: sets the ghost slot under the mouse (no need to own the item). */
    public boolean dropped(int mx, int my, ItemStack stack) {
        int g = ghostAt(mx, my);
        if (g < 0 || stack == null) return false;
        ItemStack one = stack.copy();
        one.stackSize = 1;
        selected = g;
        ValierTweaks.NET.sendToServer(new PipeActionMessage(inventorySlots.windowId, PipeActionMessage.SET_SLOT, g, 0, one, null));
        return true;
    }

    /** Whether NEI's item panel should keep clear of this area (tabs outside the panel). */
    public boolean overTabs(int x, int y, int w, int h) {
        if (sideTabs != null && sideTabs.covers(x, y, w, h)) return true; // 2.33.0
        Widget l = lookButton(); // 2.29.0
        return l != null && x < guiLeft + l.x + l.w && x + w > guiLeft + l.x && y < guiTop + l.y + l.h && y + h > guiTop + l.y;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    // ---- widgets ---------------------------------------------------------------------------------------------------

    /** A button (or a flat label) in vanilla style: an icon, an item or text, a tooltip. */
    final class Widget {

        final int x, y, w, h;
        final IntConsumer click;
        Supplier<Integer> icon;
        Supplier<ItemStack> item;
        Supplier<String> text, overlay;
        Supplier<Integer> badge;
        Supplier<List<String>> tip;
        Supplier<Integer> colour;
        BooleanSupplier visible, on;
        IntConsumer wheel;
        boolean flat;
        /** 2.32.1: drawn in place of a picture. */
        Runnable art;

        Widget(int x, int y, int w, int h, IntConsumer click) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.click = click;
        }

        boolean shown() {
            return visible == null || visible.getAsBoolean();
        }

        boolean over(int mx, int my) {
            return mx >= guiLeft + x && mx < guiLeft + x + w && my >= guiTop + y && my < guiTop + y + h;
        }

        void draw(int mx, int my) {
            int ax = guiLeft + x, ay = guiTop + y;
            boolean hover = over(mx, my) && click != null, pressed = on != null && on.getAsBoolean();
            if (arcane()) {
                if (!flat) {
                    int edge = pressed ? MenuLook.LIGHT : hover ? MenuLook.BRIGHT : 0xFF6E5E94;
                    drawRect(ax, ay, ax + w, ay + h, MenuLook.LINE);
                    drawRect(ax + 1, ay + 1, ax + w - 1, ay + h - 1, edge);
                    drawRect(ax + 2, ay + 2, ax + w - 1, ay + h - 1, pressed ? 0xFF1E8C88 : hover ? MenuLook.GOLD : 0xFF2C2440);
                    drawRect(ax + 2, ay + 2, ax + w - 2, ay + h - 2, pressed ? 0xFF1B4652 : hover ? 0xFF64548A : 0xFF4A3E66);
                } else if (text != null) {
                    drawRect(ax, ay, ax + w, ay + h, MenuLook.LINE);
                    drawRect(ax + 1, ay + h - 1, ax + w, ay + h, MenuLook.EDGE);
                    drawRect(ax + 1, ay + 1, ax + w - 1, ay + h - 1, MenuLook.PIT);
                }
            } else if (flat) {
                if (text != null) { // a number box, sunk like a slot
                    drawRect(ax, ay, ax + w, ay + h, 0xFF8B8B8B);
                    drawRect(ax, ay, ax + w, ay + 1, 0xFF373737);
                    drawRect(ax, ay, ax + 1, ay + h, 0xFF373737);
                    drawRect(ax, ay + h - 1, ax + w, ay + h, 0xFFFFFFFF);
                    drawRect(ax + w - 1, ay, ax + w, ay + h, 0xFFFFFFFF);
                }
            } else {
                drawRect(ax, ay, ax + w, ay + h, 0xFF000000);
                int fill = pressed ? 0xFF7E8FC2 : hover ? 0xFFBCC5E6 : 0xFFAAAAAA;
                drawRect(ax + 1, ay + 1, ax + w - 1, ay + h - 1, fill);
                drawRect(ax + 1, ay + 1, ax + w - 1, ay + 2, pressed ? 0xFF55618A : 0xFFE8E8E8);
                drawRect(ax + 1, ay + 1, ax + 2, ay + h - 1, pressed ? 0xFF55618A : 0xFFE8E8E8);
                drawRect(ax + 1, ay + h - 2, ax + w - 1, ay + h - 1, pressed ? 0xFFAFC0F0 : 0xFF6A6A6A);
                drawRect(ax + w - 2, ay + 1, ax + w - 1, ay + h - 1, pressed ? 0xFFAFC0F0 : 0xFF6A6A6A);
            }
            int ix = ax + (w >= 18 ? 1 : 0), iy = ay + (h - 16) / 2;
            boolean hasPicture = icon != null || item != null;
            if (icon != null) icon(icon.get(), ix, iy);
            if (item != null) item(item.get(), ix, iy);
            if (art != null) art.run();
            if (badge != null) {
                GL11.glPushMatrix();
                GL11.glTranslatef(0, 0, 300);
                icon(badge.get(), ix, iy);
                GL11.glPopMatrix();
            }
            if (overlay != null) {
                GL11.glPushMatrix();
                GL11.glTranslatef(0, 0, 300);
                String o = overlay.get();
                fontRendererObj.drawStringWithShadow(o, ax + w - 1 - fontRendererObj.getStringWidth(o), ay + h - 9, 0xFFFFFF);
                GL11.glPopMatrix();
            }
            if (text != null) {
                String t = text.get();
                int tx = hasPicture ? ax + 20 : ax + (w - fontRendererObj.getStringWidth(t) + 1) / 2;
                int colour = hover ? 0xFFFFA0 : this.colour != null ? this.colour.get() : 0xFFFFFF;
                fontRendererObj.drawStringWithShadow(t, tx, ay + (h - 7) / 2, colour);
            }
        }
    }
}
