package com.valier.tweaks.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.ContainerPipeFace;
import com.valier.tweaks.pipe.FaceConfig;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.FilterList;
import com.valier.tweaks.pipe.Pages;
import com.valier.tweaks.pipe.PipeActionMessage;
import com.valier.tweaks.pipe.PipeTier;
import com.valier.tweaks.pipe.TileConduit;
import com.valier.tweaks.pipe.TilePipe;

/**
 * A pipe face's menu, laid out after EnderIO's conduit screens (vanilla-style panel, icon buttons with tooltips, the
 * pipe's other faces as tabs down the left) but drawn by this mod ({@link ValierScreen}). Everything clicked goes to
 * the server, which sends the settings back.
 * <ul>
 * <li>Top: mode (left-click next, right-click back), redstone, overflow (Provide), priority; per transfer and every N
 * ticks (steppers; the mouse wheel works on them too); the tag.</li>
 * <li>Filter: three lists at once, picked by the tabs (Allow, Deny, Void). Each: item list, mod list or existing items;
 * damage, NBT, ore dictionary; snapshot (fill the list from the block), clear. 18 ghost slots: left-click with an item
 * sets (a stack sets the amount too), right-click clears, the mouse wheel changes the amount (Allow: keep that many in
 * the block; Void: destroy only what is over it); items dragged from NEI set a slot too, so nobody needs to own the
 * item.</li>
 * <li>Pulling faces: the spread (in order, round robin, even split) where the overflow button sits on Provide faces.</li>
 * <li>2.5.0: each list has pages of 18 (54 entries by default): arrows and "2/3" right under the slots, and the mouse
 * wheel over the slots, turn them. The wheel changes an amount only over the slot picked (clicked) last, so scrolling a
 * list never changes one by accident.</li>
 * </ul>
 */
public class GuiPipeFace extends ValierScreen {

    static final String[] SIDES = { "Below", "Above", "North", "South", "West", "East", "Source" };

    final ContainerPipeFace c;
    GuiTextField tag;
    private String typed;

    public GuiPipeFace(ContainerPipeFace c) {
        super(c);
        this.c = c;
        xSize = 176;
        ySize = 240;
    }

    FaceConfig cfg() {
        return c.cfg;
    }

    @Override
    FilterList fl() {
        return c.fl();
    }

    @Override
    int listShown() {
        return c.list;
    }

    @Override
    FilterList listAt(int list) {
        return cfg().list(list);
    }

    @Override
    void pickList(int list) {
        if (list != c.list) c.page = 0;
        c.list = list;
        send(PipeActionMessage.LIST, list, 0);
    }

    @Override
    int page() {
        return c.page;
    }

    @Override
    int pages() {
        return c.pages;
    }

    @Override
    void showPage(int page) {
        c.page = page;
    }

    @Override
    boolean kindShown(FaceConfig.Kind k) {
        return k == FaceConfig.Kind.ITEMS || !c.source() && (k == FaceConfig.Kind.MODS || FaceConfig.base(c.list) != FaceConfig.VOID);
    }

    @Override
    boolean snapshotShown() {
        return !c.source();
    }

    /** Whether a list does anything in the face's mode (Void: only on faces that pull or are pushed into). */
    @Override
    boolean listUsed(int list) {
        FaceMode m = cfg().mode;
        if (m == FaceMode.OFF) return false;
        if (c.source()) return list == FaceConfig.ALLOW;
        boolean in = list >= FaceConfig.IN, split = cfg().splitNow();
        if (in && !split) return false;
        if (FaceConfig.base(list) == FaceConfig.VOID) return split ? in ? m.takesPushes() : m.pulls() : m.pulls() || m.takesPushes();
        return true;
    }

    /** What a list does in the face's mode, for the tooltips. */
    @Override
    List<String> listExplain(int list) {
        FaceMode m = cfg().mode;
        String what = c.fluid() ? "fluids" : c.essentia() ? "aspects (phials, crystals, jars)" : "items";
        List<String> out = new ArrayList<>();
        out.add(EnumChatFormatting.WHITE + FaceConfig.LIST_NAMES[list] + " list (" + cfg().list(list).entries() + ")");
        if (m == FaceMode.OFF) {
            out.add("This face is off.");
            return out;
        }
        if (c.source()) {
            out.add(list == FaceConfig.ALLOW ? "What this creative pipe makes, endlessly." : "Not used by a creative source.");
            return out;
        }
        boolean split = cfg().splitNow(), in = list >= FaceConfig.IN;
        if (split) out.add(EnumChatFormatting.AQUA + (in ? "In: only what other faces send into this block."
            : "Out: only what this face pulls out of the block."));
        switch (FaceConfig.base(list)) {
            case FaceConfig.ALLOW:
                if (m == FaceMode.REQUEST) {
                    out.add("What to keep stocked in this block:");
                    out.add("each entry's amount (none: a stack, 1,000 mB).");
                } else {
                    out.add("Only the " + what + " it names pass (empty: all).");
                    out.add(m == FaceMode.INSERT || split && in ? "An amount: fill the block up to it."
                        : "An amount: leave that many in the block.");
                }
                break;
            case FaceConfig.DENY:
                out.add("The " + what + " it names are never moved or");
                out.add("destroyed by this face. Wins over both other lists.");
                break;
            default:
                if (!listUsed(list)) {
                    out.add("Not used in " + m.words + " mode.");
                    break;
                }
                if (m.pulls() && !(split && in)) {
                    out.add(EnumChatFormatting.LIGHT_PURPLE + "Destroys the " + what + " it names in this block,");
                    out.add(EnumChatFormatting.LIGHT_PURPLE + "within each transfer. An amount: leave that many.");
                }
                if (m.takesPushes() && !(split && !in)) {
                    out.add(EnumChatFormatting.LIGHT_PURPLE + "Destroys the " + what + " it names that are sent");
                    out.add(EnumChatFormatting.LIGHT_PURPLE + "here and don't fit (overflow trash).");
                }
        }
        return out;
    }

    @Override
    void send(int action, int a, int b) {
        ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, action, a, b, null, null));
    }

    // ---- layout -------------------------------------------------------------------------------------------------------

    @Override
    public void initGui() {
        super.initGui();
        widgets.clear();
        boolean fluid = c.fluid();
        // Row 1: mode, redstone, overflow, priority.
        Widget mode = add(8, 16, 70, 18, b -> send(PipeActionMessage.MODE, b == 1 ? -1 : 1, 0));
        mode.icon = () -> cfg().mode.ordinal();
        mode.text = () -> cfg().mode.words;
        mode.tip = () -> lines(EnumChatFormatting.WHITE + "Mode: " + cfg().mode.words, cfg().mode.explain,
            EnumChatFormatting.GRAY + "Click: next. Right-click: back.");
        Widget redstone = add(80, 16, 18, 18, b -> send(PipeActionMessage.REDSTONE, b == 1 ? -1 : 1, 0));
        redstone.item = () -> new ItemStack(cfg().redstone == FaceConfig.ALWAYS ? Items.redstone
            : Item.getItemFromBlock(cfg().redstone == FaceConfig.WITH_SIGNAL ? Blocks.redstone_torch : Blocks.unlit_redstone_torch));
        redstone.tip = () -> lines(EnumChatFormatting.WHITE + "Redstone: " + (cfg().redstone == FaceConfig.ALWAYS ? "ignored"
            : cfg().redstone == FaceConfig.WITH_SIGNAL ? "works only with a signal" : "works only without a signal"),
            "A signal on the pipe itself.");
        Widget overflow = add(100, 16, 18, 18, b -> send(PipeActionMessage.OVERFLOW, 0, 0));
        overflow.item = () -> new ItemStack(Blocks.hopper);
        overflow.badge = () -> cfg().acceptOverflow ? ICON_CHECK : ICON_CROSS;
        overflow.visible = () -> cfg().mode == FaceMode.PROVIDE && !c.source();
        overflow.tip = () -> lines(EnumChatFormatting.WHITE + "Overflow: " + (cfg().acceptOverflow ? "on" : "off"),
            "On: this block also takes what pulling faces", "can't put anywhere else (a buffer).");
        Widget spread = add(100, 16, 18, 18, b -> send(PipeActionMessage.SPREAD, b == 1 ? -1 : 1, 0));
        spread.icon = () -> ICON_SPREAD + cfg().spread.ordinal();
        spread.visible = () -> cfg().mode.pulls();
        spread.tip = () -> lines(EnumChatFormatting.WHITE + "Spread: " + cfg().spread.words, cfg().spread.explain + ".",
            EnumChatFormatting.GRAY + "Click: next. Right-click: back.");
        stepper(120, 16, 18, 24, PipeActionMessage.PRIORITY, 1, 10, () -> String.valueOf(cfg().priority),
            () -> lines(EnumChatFormatting.WHITE + "Priority: " + cfg().priority, "Higher fills first; equal ones share",
                "by the pulling face's spread setting.",
                EnumChatFormatting.GRAY + "Shift: by 10. Mouse wheel works too."));
        // Row 2: per transfer, every N ticks.
        int most = PipeTier.max(fluid ? com.valier.tweaks.pipe.PipeKind.FLUID : com.valier.tweaks.pipe.PipeKind.ITEM, c.pipe.tier()); // big tiers go by bigger steps
        int one = Math.max(fluid ? 100 : 1, most / 1280), many = Math.max(fluid ? 1000 : 16, most / 80);
        stepper(33, 38, 16, 26, PipeActionMessage.AMOUNT, one, many, () -> number(perMove()),
            () -> lines(EnumChatFormatting.WHITE + "Per transfer: " + perMove() + (fluid ? " mB" : " items"),
                "At most " + c.max + (fluid ? " mB" : "") + " on this tier.", EnumChatFormatting.GRAY + "Shift: by "
                    + String.format("%,d", many) + ". Mouse wheel works too."));
        stepper(118, 38, 16, 26, PipeActionMessage.TICKS, 1, 20, () -> cfg().interval(c.pipe.tier()) + "t",
            () -> lines(EnumChatFormatting.WHITE + "Every " + cfg().interval(c.pipe.tier()) + " ticks", "Fastest on this tier: every "
                + c.minTicks + ". Slower costs the server less.", EnumChatFormatting.GRAY + "Shift: by 20 (a second)."));
        // Row 3: the tag.
        tag = new GuiTextField(fontRendererObj, guiLeft + 27, guiTop + 58, 141, 12);
        tag.setMaxStringLength(FaceConfig.MAX_TAG);
        tag.setText(cfg().tag);
        typed = cfg().tag;
        Widget tagIcon = add(8, 56, 16, 16, null);
        tagIcon.icon = () -> ICON_TAG;
        tagIcon.flat = true;
        tagIcon.tip = () -> lines(EnumChatFormatting.WHITE + "Tag" + (cfg().tag.isEmpty() ? " (none)" : ": " + cfg().tag),
            "Faces only trade with faces of the same tag.", PipeTier.wireless(c.pipe.tier())
                ? "Wireless: links to your team's Wireless pipes" : "Within the pipes joined together; with a",
            PipeTier.wireless(c.pipe.tier()) ? "with the same tag, anywhere." : "Wireless pipe joined in, it links like one.");
        // The three lists, as tabs over the filter, and the toolbar for the one shown.
        int from = widgets.size();
        addListTabs(8, 73, FaceConfig.ALLOW, FaceConfig.DENY, FaceConfig.VOID);
        for (int i = from; i < widgets.size(); i++) widgets.get(i).visible = () -> cfg().mode != FaceMode.PUSH_PULL || c.source();
        // 2.4.2, Push/Pull faces: narrower tabs and the In/Out button (an advanced option: separate In and Out lists).
        for (int k = 0; k < 3; k++) {
            int base = k;
            Widget t = add(8 + 45 * k, 73, 44, 11, b -> {
                selected = -1;
                pickList(base + (c.list >= FaceConfig.IN ? FaceConfig.IN : 0));
            });
            t.text = () -> FaceConfig.LIST_NAMES[base] + " " + listAt(base + (c.list >= FaceConfig.IN ? FaceConfig.IN : 0)).entries();
            t.on = () -> FaceConfig.base(c.list) == base;
            t.colour = () -> listUsed(base + (c.list >= FaceConfig.IN ? FaceConfig.IN : 0)) ? LIST_COLOURS[base] : 0x909090;
            t.tip = () -> listExplain(base + (c.list >= FaceConfig.IN ? FaceConfig.IN : 0));
            t.visible = () -> cfg().mode == FaceMode.PUSH_PULL && !c.source();
        }
        Widget way = add(143, 73, 25, 11, b -> {
            selected = -1;
            if (b == 1) { // right-click: back to one set of lists for both ways
                if (cfg().split) {
                    c.list = FaceConfig.base(c.list);
                    send(PipeActionMessage.SPLIT, 0, 0);
                }
            } else if (!cfg().split) send(PipeActionMessage.SPLIT, 1, 0);
            else pickList(c.list >= FaceConfig.IN ? c.list - FaceConfig.IN : c.list + FaceConfig.IN);
        });
        way.text = () -> !cfg().split ? "Both" : c.list >= FaceConfig.IN ? "In" : "Out";
        way.on = () -> cfg().split;
        way.colour = () -> cfg().split ? 0x55DDEE : 0x909090;
        way.visible = () -> cfg().mode == FaceMode.PUSH_PULL && !c.source();
        way.tip = () -> cfg().split
            ? lines(EnumChatFormatting.WHITE + "Lists: separate In and Out (advanced)",
                "Showing the " + (c.list >= FaceConfig.IN ? "In lists: what other faces send" : "Out lists: what this face pulls"),
                (c.list >= FaceConfig.IN ? "into this block." : "out of this block."),
                "Example: pull a machine's output out, and deny", "that same fluid or item on the In lists.",
                EnumChatFormatting.GRAY + "Click: show the " + (c.list >= FaceConfig.IN ? "Out" : "In") + " lists.",
                EnumChatFormatting.GRAY + "Right-click: one set of lists for both ways again.")
            : lines(EnumChatFormatting.WHITE + "Lists: the same both ways",
                "Allow, Deny and Void filter both what this face", "pulls out and what other faces send in.",
                EnumChatFormatting.GRAY + "Click: separate In and Out lists (advanced),",
                EnumChatFormatting.GRAY + "to keep what you pull out from being sent back in.");
        addToolbar(85);
        // 2.5.0: the page arrows and "Page 2/3", right under the slots on the right.
        addPager(xSize - 6 - PAGER_W, 144, 13);
        // The selected slot's amount: a stepper as the others (2.5.0; it was four buttons, which the page arrows need room
        // for). Click: the small step, shift: the big one; the wheel on the number works too.
        int small = fluid ? 100 : 1, big = fluid ? 1000 : 16;
        Widget minus = add(38, 144, 12, 13, b -> {
            if (selected >= 0) send(PipeActionMessage.COUNT, selected, -(shift() ? big : small));
        });
        minus.text = () -> "-";
        Widget box = add(50, 144, 32, 13, null);
        box.flat = true;
        box.text = () -> {
            int k = selected >= 0 ? fl().count(selected) : 0;
            return k > 0 ? brief(k) : FaceConfig.base(c.list) == FaceConfig.VOID ? "all" : "-";
        };
        box.wheel = d -> {
            if (selected >= 0) send(PipeActionMessage.COUNT, selected, d * (shift() ? big : small));
        };
        Widget plus = add(82, 144, 12, 13, b -> {
            if (selected >= 0) send(PipeActionMessage.COUNT, selected, shift() ? big : small);
        });
        plus.text = () -> "+";
        for (Widget w : new Widget[] { minus, box, plus }) {
            w.visible = this::amountRow;
            w.tip = () -> amountTip(small, big);
        }
        Keyboard.enableRepeatEvents(true);
    }

    int perMove() {
        return cfg().amount <= 0 ? c.max : Math.min(cfg().amount, c.max);
    }

    /** Whether the list shown takes amounts (Allow and Void item lists). */
    boolean amounts() {
        return FaceConfig.base(c.list) != FaceConfig.DENY && fl().kind == FaceConfig.Kind.ITEMS && !c.source();
    }

    boolean amountRow() {
        return amounts() && selected >= 0 && fl().get(selected) != null;
    }

    /** An amount in at most 4 characters (the row under the slots is short since 2.5.0). */
    static String brief(int n) {
        if (n >= 1000 && n < 10_000) return String.format(java.util.Locale.ROOT, "%.1fk", n / 1000.0)
            .replace(".0k", "k");
        return number(n);
    }

    List<String> amountTip(int small, int big) {
        int k = selected >= 0 ? fl().count(selected) : 0;
        String unit = c.fluid() ? " mB" : "";
        boolean v = FaceConfig.base(c.list) == FaceConfig.VOID;
        return lines(EnumChatFormatting.WHITE + (v ? k > 0 ? "Destroys what is over " + k + unit : "Destroys all of it"
            : k > 0 ? "Keep " + k + unit + " in the block" : "No amount") + " (entry " + (selected + 1) + ")",
            EnumChatFormatting.GRAY + "Click: by " + small + ". Shift: by " + big + ". Mouse wheel works too.");
    }

    /** The line under the slots: the amount of the slot picked, or how the list or network is doing. */
    String statusLine() {
        if (!listUsed(c.list)) return FaceConfig.LIST_NAMES[c.list] + ": not used in " + cfg().mode.words + " mode";
        if (fl().kind == FaceConfig.Kind.EXISTING) return "Matches what the block holds";
        return c.netState.isEmpty() ? "Inventory" : c.netState;
    }

    /** The same, without "on this network" when it doesn't fit beside the page arrows (2.5.0). */
    String shortStatus() {
        String s = statusLine();
        return fontRendererObj.getStringWidth(s) > statusWidth() && s.endsWith(" on this network")
            ? s.substring(0, s.length() - " on this network".length()) : s;
    }

    /** Room for the line under the slots: up to the page arrows when they show. */
    int statusWidth() {
        return (c.pages > 1 ? xSize - 6 - PAGER_W : xSize - 8) - 8 - 2;
    }

    // ---- the pipe's other faces, as tabs ----------------------------------------------------------------------------

    List<Integer> faces() {
        List<Integer> out = new ArrayList<>();
        TilePipe p = c.pipe;
        int conn = p.renderState & 0xFFF;
        if (p.conduit() != null) for (TilePipe l : p.conduit()
            .lanes()) conn |= l.renderState & 0xFFF; // 2.16.0: every side any lane touches
        for (int s = 0; s < 6; s++) if ((conn >> (6 + s) & 1) != 0) out.add(s);
        if (!out.contains(c.side) && !c.source()) out.add(0, c.side);
        return out;
    }

    int tabY(int k) {
        return guiTop + 6 + k * 24;
    }

    ItemStack blockIcon(int s) {
        ForgeDirection d = ForgeDirection.getOrientation(s);
        int x = c.pipe.xCoord + d.offsetX, y = c.pipe.yCoord + d.offsetY, z = c.pipe.zCoord + d.offsetZ;
        Block b = mc.theWorld.getBlock(x, y, z);
        Item item = b == null ? null : Item.getItemFromBlock(b);
        if (item == null) return new ItemStack(Blocks.chest);
        return new ItemStack(item, 1, b.getDamageValue(mc.theWorld, x, y, z));
    }

    FaceMode modeOf(int s) {
        TilePipe p = c.pipe.conduit() != null && !c.pipe.blockOn(s) ? c.pipe.conduit()
            .laneOn(s) : c.pipe;
        return FaceMode.of(p.renderState >> (12 + 3 * s) & 7);
    }

    // ---- 2.16.0: a conduit's lanes, as tabs down the right ------------------------------------------------------------

    boolean conduit() {
        return c.pipe.conduit() != null;
    }

    int laneY(int k) {
        return guiTop + 6 + 24 * k;
    }

    int laneAt(int mx, int my) {
        int x = guiLeft + xSize - 2;
        if (!conduit() || mx < x || mx >= x + 24) return -1;
        for (int k = 0; k < TileConduit.LANES.length; k++) if (my >= laneY(k) && my < laneY(k) + 22) return k;
        return -1;
    }

    TilePipe lane(int k) {
        return c.pipe.conduit()
            .lane(TileConduit.LANES[k]);
    }

    /** A lane's tab: its pipe's item, and a bar in its mode's colour on this side (grey: it touches nothing here). */
    void laneTab(int k, boolean on) {
        int x = guiLeft + xSize - 2, y = laneY(k);
        TilePipe l = lane(k);
        drawRect(x, y, x + 24, y + 22, 0xFF000000);
        drawRect(x, y + 1, x + 23, y + 21, on ? 0xFFC6C6C6 : 0xFFA4A4A4);
        drawRect(x, y + 1, x + 23, y + 2, 0xFFFFFFFF);
        if (on) drawRect(x - 1, y + 1, x + 2, y + 21, 0xFFC6C6C6); // joins the panel
        int bar = 0x505050;
        if (l.blockOn(c.side)) {
            FaceMode m = FaceMode.of(l.renderState >> (12 + 3 * c.side) & 7);
            bar = m == FaceMode.OFF ? 0x707070 : m.colour;
        }
        drawRect(x + 2, y + 18, x + 21, y + 20, 0xFF000000 | bar);
        item(laneItem(k), x + 3, y + 2);
    }

    ItemStack laneItem(int k) {
        net.minecraft.block.Block b = k == 0 ? com.valier.tweaks.ModBlocks.itemPipe : k == 1 ? com.valier.tweaks.ModBlocks.fluidPipe
            : com.valier.tweaks.ModBlocks.essentiaPipe;
        return new ItemStack(b, 1, c.pipe.tier());
    }

    /** NEI's item panel stays clear of the tabs. */
    @Override
    public boolean overTabs(int x, int y, int w, int h) {
        int tx = guiLeft - 24, ty = guiTop + 6, th = faces().size() * 24;
        if (conduit() && x < guiLeft + xSize + 22 && x + w > guiLeft + xSize - 2 && y < laneY(TileConduit.LANES.length) && y + h > guiTop + 6)
            return true; // 2.16.0: the lane tabs
        return x < tx + 24 && x + w > tx && y < ty + th && y + h > ty;
    }

    // ---- drawing ------------------------------------------------------------------------------------------------------

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mx, int my) {
        GL11.glColor4f(1, 1, 1, 1);
        List<Integer> faces = faces();
        for (int k = 0; k < faces.size(); k++) if (faces.get(k) != c.side) tab(k, faces.get(k), false);
        int lane = c.pipe.kind()
            .ordinal();
        if (conduit()) for (int k = 0; k < TileConduit.LANES.length; k++) if (k != lane) laneTab(k, false);
        panel(guiLeft, guiTop, xSize, ySize);
        if (conduit()) laneTab(lane, true);
        for (int k = 0; k < faces.size(); k++) if (faces.get(k) == c.side) tab(k, faces.get(k), true);
        filterArea(guiLeft + 5, guiTop + 84, guiLeft + xSize - 5, guiTop + 143);
        drawSlots();
        drawWidgets(mx, my);
        tag.drawTextBox();
    }

    void tab(int k, int s, boolean on) {
        int x = guiLeft - 22, y = tabY(k);
        drawRect(x, y, x + 24, y + 22, 0xFF000000);
        drawRect(x + 1, y + 1, x + 24, y + 21, on ? 0xFFC6C6C6 : 0xFFA4A4A4);
        drawRect(x + 1, y + 1, x + 24, y + 2, 0xFFFFFFFF);
        drawRect(x + 1, y + 1, x + 2, y + 21, 0xFFFFFFFF);
        if (on) drawRect(x + 22, y + 1, x + 25, y + 21, 0xFFC6C6C6); // joins the panel
        FaceMode m = modeOf(s);
        drawRect(x + 2, y + 18, x + 21, y + 20, 0xFF000000 | (m == FaceMode.OFF ? 0x707070 : m.colour));
        item(blockIcon(s), x + 4, y + 2);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        String title = conduit() ? (PipeTier.wireless(c.pipe.tier()) ? com.valier.tweaks.pipe.BlockConduit.name(c.pipe.tier()) : PipeTier.NAMES[c.pipe.tier()] + " Conduit")
            : PipeTier.NAMES[c.pipe.tier()] + (c.fluid() ? " Fluid Pipe" : c.essentia() ? " Essentia Tube" : " Item Pipe");
        fontRendererObj.drawString(title, 8, 5, TEXT);
        String face = c.source() ? "Source (endless)" : SIDES[c.side] + " face";
        fontRendererObj.drawString(face, xSize - 8 - fontRendererObj.getStringWidth(face), 5, 0x707070);
        fontRendererObj.drawString(c.fluid() ? "mB" : "Move", 8, 42, TEXT);
        fontRendererObj.drawString("Every", 87, 42, TEXT);
        if (amountRow()) { // the stepper says the number (its tooltip says it in full)
            fontRendererObj.drawString(FaceConfig.base(c.list) == FaceConfig.VOID ? "Void >" : "Keep", 8, 147, TEXT);
        } else {
            fontRendererObj.drawString(fit(shortStatus(), statusWidth()), 8, 147,
                !listUsed(c.list) ? 0x806060 : 0x606060);
        }
        // Amounts on the filter slots (the page shown), as stack sizes are drawn.
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        int first = Pages.first(c.page);
        for (int i = 0; i < FaceConfig.FILTER; i++) {
            if (!amounts() || fl().get(first + i) == null || fl().count(first + i) <= 0) continue;
            String n = number(fl().count(first + i));
            int x = ContainerPipeFace.FILTER_X + (i % 9) * 18, y = ContainerPipeFace.FILTER_Y + (i / 9) * 18;
            GL11.glPushMatrix();
            GL11.glTranslatef(0, 0, 300);
            fontRendererObj.drawStringWithShadow(n, x + 17 - fontRendererObj.getStringWidth(n), y + 9, AMOUNT_COLOURS[c.list]);
            GL11.glPopMatrix();
        }
        GL11.glEnable(GL11.GL_DEPTH_TEST);
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        super.drawScreen(mx, my, partial);
        if (widgetTip(mx, my)) return;
        int ln = laneAt(mx, my);
        if (ln >= 0) {
            TilePipe l = lane(ln);
            boolean here = l.blockOn(c.side), open = ln == c.pipe.kind()
                .ordinal();
            String state = here ? "Mode here: " + FaceMode.of(l.renderState >> (12 + 3 * c.side) & 7).words
                : (l.renderState & 0xFC0) != 0 ? "Touches nothing on this side" : "Touches no block";
            drawHoveringText(lines(EnumChatFormatting.WHITE + TileConduit.LANE_WORDS[ln] + (open ? " (open)" : ""), state,
                EnumChatFormatting.GRAY + (open ? "Each kind has its own settings." : "Click to set up this kind.")), mx, my,
                fontRendererObj);
            return;
        }
        List<Integer> faces = faces();
        for (int k = 0; k < faces.size(); k++) {
            int x = guiLeft - 22, y = tabY(k);
            if (mx >= x && mx < x + 22 && my >= y && my < y + 22) {
                int s = faces.get(k);
                ItemStack b = blockIcon(s);
                drawHoveringText(lines(EnumChatFormatting.WHITE + SIDES[s] + ": " + b.getDisplayName(), "Mode: " + modeOf(s).words
                    + (s == c.side ? " (open)" : ""), EnumChatFormatting.GRAY + (s == c.side ? "" : "Click to set up this face.")), mx, my,
                    fontRendererObj);
                return;
            }
        }
        int slot = ghostAt(mx, my);
        if (slot >= 0 && fl().get(slot) == null && mc.thePlayer.inventory.getItemStack() == null) {
            drawHoveringText(lines(EnumChatFormatting.WHITE + FaceConfig.LIST_NAMES[c.list] + " slot " + (slot + 1)
                + (c.pages > 1 ? " (page " + (c.page + 1) + ")" : ""), "Click with an item (or drag one from NEI)",
                "to set it; a stack sets the amount too.", EnumChatFormatting.GRAY + (c.pages > 1 ? "Right-click clears. Wheel: page."
                    : "Right-click clears.")), mx, my, fontRendererObj);
            return;
        }
        // The line under the slots, cut short beside the page arrows: in full when hovered.
        if (!amountRow() && mx >= guiLeft + 8 && mx < guiLeft + 8 + statusWidth() && my >= guiTop + 145 && my < guiTop + 157
            && !statusLine().equals(fit(shortStatus(), statusWidth()))) {
            drawHoveringText(lines(statusLine()), mx, my, fontRendererObj);
        }
    }

    /** Vanilla's item tooltip, plus what a filter slot does. */
    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    protected void renderToolTip(ItemStack stack, int x, int y) {
        int slot = ghostAt(x, y);
        if (slot < 0) {
            super.renderToolTip(stack, x, y);
            return;
        }
        List list = stack.getTooltip(mc.thePlayer, mc.gameSettings.advancedItemTooltips);
        int k = fl().count(slot);
        String unit = c.fluid() ? " mB" : "";
        if (FaceConfig.base(c.list) == FaceConfig.DENY) list.add(EnumChatFormatting.RED + "Denied: never moved or destroyed here");
        else if (amounts()) list.add(FaceConfig.base(c.list) == FaceConfig.VOID
            ? EnumChatFormatting.LIGHT_PURPLE + (k > 0 ? "Destroys what is over " + k + unit : "Destroys all of it")
            : EnumChatFormatting.YELLOW + (k > 0 ? "Keep " + k + unit + " in the block" : "No amount"));
        list.add(EnumChatFormatting.GRAY + (!amounts() ? "Right-click: clear." : slot == selected || c.pages <= 1
            ? "Right-click: clear. Wheel: amount (shift: more)." : "Right-click: clear. Click, then wheel: amount."));
        drawHoveringText(list, x, y, fontRendererObj);
    }

    // ---- input -----------------------------------------------------------------------------------------------------

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        int ln = laneAt(mx, my);
        if (ln >= 0) {
            if (ln != c.pipe.kind()
                .ordinal()) {
                sendTag();
                send(PipeActionMessage.LANE, ln, 0);
            }
            return;
        }
        List<Integer> faces = faces();
        for (int k = 0; k < faces.size(); k++) {
            int x = guiLeft - 22, y = tabY(k);
            if (mx >= x && mx < x + 22 && my >= y && my < y + 22) {
                if (faces.get(k) != c.side) {
                    sendTag();
                    send(PipeActionMessage.FACE, faces.get(k), 0);
                }
                return;
            }
        }
        if (widgetClick(mx, my, button)) return;
        int g = ghostAt(mx, my);
        if (g >= 0) selected = g;
        tag.mouseClicked(mx, my, button);
        super.mouseClicked(mx, my, button);
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int dir = wheel();
        if (dir == 0) return;
        int mx = mouseX(), my = mouseY();
        int g = ghostAt(mx, my);
        // 2.5.0: with pages, an amount only on the slot picked last; anywhere else over the slots the wheel turns the page
        if (g >= 0 && (g == selected || c.pages <= 1) && fl().get(g) != null && amounts()) {
            selected = g;
            int step = c.fluid() ? (shift() ? 1000 : 100) : (shift() ? 16 : 1);
            send(PipeActionMessage.COUNT, g, dir * step);
            return;
        }
        if (wheelPages(mx, my, dir)) return;
        wheelWidgets(mx, my, dir);
    }

    @Override
    protected void keyTyped(char ch, int key) {
        if (tag.isFocused()) {
            if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
                sendTag();
                tag.setFocused(false);
                return;
            }
            if (key == Keyboard.KEY_ESCAPE) { // 2.4.5: Esc keeps what was typed, as Enter does
                sendTag();
                tag.setFocused(false);
                return;
            }
            tag.textboxKeyTyped(ch, key);
            return;
        }
        if (key == Keyboard.KEY_ESCAPE || key == mc.gameSettings.keyBindInventory.getKeyCode()) sendTag(); // before the close
        super.keyTyped(ch, key);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        tag.updateCursorCounter();
        if (!tag.isFocused() && !tag.getText()
            .equals(cfg().tag) && typed.equals(tag.getText())) {
            tag.setText(cfg().tag);
            typed = cfg().tag;
        }
    }

    void sendTag() {
        String t = FaceConfig.cleanTag(tag.getText());
        if (!t.equals(cfg().tag)) ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, PipeActionMessage.TAG, 0, 0, null, t));
        typed = tag.getText();
    }

    @Override
    public void onGuiClosed() {
        sendTag();
        Keyboard.enableRepeatEvents(false);
        super.onGuiClosed();
    }
}
