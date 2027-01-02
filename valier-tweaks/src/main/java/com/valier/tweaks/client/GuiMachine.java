package com.valier.tweaks.client;

import java.util.List;

import net.minecraft.client.gui.GuiTextField;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.machine.MachineMenu;
import com.valier.tweaks.machine.Shape;
import com.valier.tweaks.machine.Sides;
import com.valier.tweaks.machine.TileMachine;
import com.valier.tweaks.pipe.PipeActionMessage;

/**
 * 2.19.0: what the multiblocks' menus share: before it is finished, the blocks it needs; then its own page, with the
 * overclock buttons, filter and redstone button, and a page of tags. Taken out of 2.18.0's Arcane Boiler menu.
 */
abstract class GuiMachine extends ValierScreen {

    static final String[] LEVEL = { "Steady", "Stoked", "Kindled", "Ascendant" };
    static final int GAUGE_Y = 20, GAUGE_H = 58, MULT[] = { 1, 2, 3, 4 };

    final MachineMenu c;
    private final String title, back;
    private final String[] tag;
    private final String[][] tagTip;
    private final Shape shape;
    private final int own, filterX, filterY;
    private final GuiTextField[] fields;
    private final String[] known;
    boolean tagPage, sidePage, thirdPage;
    /** For its pictures (DevProgress): 1 the sides, 2 the tags, 3 its own third. */
    static volatile int devPage;
    /** And what the line over its inventory says, as there is no GregTech behind them. */
    static volatile String devNote;
    int size = 5;

    /** own: its slots; back: the page button's name for its own page; the filter's 6 places start at filterX, filterY. */
    GuiMachine(MachineMenu c, String title, String back, String[] tag, String[][] tagTip, Shape shape, int own, int filterX, int filterY) {
        super(c);
        this.c = c;
        this.title = title;
        this.back = back;
        this.tag = tag;
        this.tagTip = tagTip;
        this.shape = shape;
        size = Math.max(shape.min(), Math.min(shape.max(), size));
        this.own = own;
        this.filterX = filterX;
        this.filterY = filterY;
        fields = new GuiTextField[tag.length];
        known = new String[tag.length];
    }

    static final int FILTERS = 6;
    int visibleFilters() { return FILTERS; }

    /** Where one of its slots is, x or y. */
    abstract int slotAt(int slot, int xy);

    abstract boolean magicSlot(int slot);

    /** Gauges and the like on its own page. */
    abstract void drawMain(int mx, int my);

    abstract void drawMainText();

    abstract List<String> mainTip(int gx, int gy);

    abstract List<String> levelTip(int k);

    /** A line about what it would do, on the page before it is finished. */
    abstract String promise(int length);

    abstract List<String> filterTip(ItemStack f);

    /** What else may go where a kind of block does. */
    String also(int kind) {
        return "";
    }

    abstract List<String> pageTip();

    int i(String key) {
        return c.s.getInteger(key);
    }

    boolean formed() {
        return i("Length") > 0;
    }

    boolean main() {
        return formed() && !tagPage && !sidePage && !thirdPage;
    }

    /** 2.32.0: a page more that it has, by the name of its button, or null. */
    String thirdName() {
        return null;
    }

    List<String> thirdNameTip() {
        return lines(thirdName());
    }

    boolean third() {
        return formed() && thirdPage;
    }

    void drawThird(int mx, int my) {}

    void drawThirdText() {}

    List<String> thirdTip(int gx, int gy) {
        return null;
    }

    int left() {
        return guiLeft;
    }

    int top() {
        return guiTop;
    }

    void frame(int x0, int y0, int x1, int y1, int c) {
        drawRect(x0, y0, x1, y0 + 1, c);
        drawRect(x0, y1 - 1, x1, y1, c);
        drawRect(x0, y0 + 1, x0 + 1, y1 - 1, c);
        drawRect(x1 - 1, y0 + 1, x1, y1 - 1, c);
    }

    @Override
    void send(int action, int a, int b) {
        ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, action, a, b, null, null));
    }

    boolean targetAddress() { return false; }

    private void sendTag(int n) {
        known[n] = fields[n].getText()
            .trim();
        ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, MachineMenu.TAG, n, 0, null, known[n]));
    }

    ItemStack filter(int n) {
        NBTTagCompound t = c.s;
        return t.hasKey("Filter" + n) ? ItemStack.loadItemStackFromNBT(t.getCompoundTag("Filter" + n)) : null;
    }

    /** Whether a finished one can get longer. */
    boolean grows() {
        return true;
    }

    /** 2.30.0: whether its sides can be set. */
    boolean hasSides() {
        return false;
    }

    private int side(int i) {
        byte[] l = c.s.getByteArray("Sides");
        return i < l.length ? l[i] : 0;
    }

    private static final int[] SIDE_COLOUR = { 0xFFFFFFFF, 0xFF8FD0FF, 0xFFFFC070, 0xFF6CF0FF, 0xFFFFA040, 0xFFA8A0A8 };
    private static final String[] SIDE_TIP = { "Pipes and hoppers may bring and take.", "Pipes and hoppers may only bring.", "Pipes and hoppers may only take.",
        "It fetches what it can use from the block there.", "It hands what it made to the block there.", "Nothing goes through." };

    /** A row for each side: what stands there, and what goes through it. */
    /** Between two tags; six of them, and the hint below, take less. */
    private int gap() {
        return tag.length > 5 ? 16 : tag.length > 4 ? 19 : 24;
    }

    private static List<String> turnTip() {
        return lines(EnumChatFormatting.WHITE + "Turn", "Its front a quarter round.", EnumChatFormatting.GRAY + "Or right-click a side with a wrench:", EnumChatFormatting.GRAY + "that one is the front then.");
    }

    private void sides() {
        Widget turn = add(8, 22, 40, 13, b -> send(MachineMenu.TURN, 0, b)); // 2.30.0
        turn.visible = () -> formed() && sidePage && !grows();
        turn.text = () -> "Turn";
        turn.tip = GuiMachine::turnTip;
        Widget page = add(xSize - 82, 4, 38, 13, b -> {
            leaveFields();
            sidePage = !sidePage;
            tagPage = thirdPage = false;
        });
        page.visible = this::formed;
        page.text = () -> sidePage ? back : "Sides";
        page.tip = () -> sidePage ? lines("Back to the machine")
            : lines(EnumChatFormatting.WHITE + "Sides", "Which side takes and which gives, for items", "and for fluids. It can also fetch from a chest,", "barrel, tank or machine beside it, or fill it.");
        for (int n = 0; n < Sides.ALL; n++) {
            int k = n;
            Widget w = add(n < 6 ? 86 : 170, 36 + 17 * (n % 6), 80, 15, b -> send(MachineMenu.SIDE, k, b));
            w.visible = () -> formed() && sidePage;
            w.text = () -> Sides.MODE[side(k)];
            w.colour = () -> SIDE_COLOUR[side(k)];
            w.wheel = d -> send(MachineMenu.SIDE, k, d > 0 ? 0 : 1);
            w.tip = () -> lines(EnumChatFormatting.WHITE + Sides.SIDE[k % 6] + ", " + (k < 6 ? "items: " : "fluids: ") + Sides.MODE[side(k)], SIDE_TIP[side(k)],
                EnumChatFormatting.GRAY + "Click or wheel: next. Right-click: back.");
        }
    }

    /** What stands before one of its sides; for a multiblock that is its hatches' own business. */
    private ItemStack beside(int side) {
        net.minecraft.tileentity.TileEntity te = mc.theWorld == null ? null : mc.theWorld.getTileEntity(c.x, c.y, c.z);
        return grows() || !(te instanceof TileMachine) ? null : SideTabs.beside(mc.theWorld, c.x, c.y, c.z, Sides.way(((TileMachine) te).facing(), side));
    }

    /** 2.33.0: its sides as tabs, on every page. */
    @Override
    SideTabs makeTabs() {
        return !hasSides() ? null : new SideTabs(this, new SideTabs.Of() {

            @Override
            public boolean shown() {
                return formed();
            }

            @Override
            public int mode(int i) {
                return side(i);
            }

            @Override
            public int kinds() {
                return 3;
            }

            @Override
            public boolean machine() {
                return true;
            }

            @Override
            public boolean hall() {
                return grows();
            }

            @Override
            public int facing() {
                net.minecraft.tileentity.TileEntity te = mc.theWorld.getTileEntity(c.x, c.y, c.z);
                return te instanceof TileMachine ? ((TileMachine) te).facing() : 3;
            }

            @Override
            public int[] at() {
                return new int[] { c.x, c.y, c.z };
            }
        });
    }

    /** It comes in one size. */
    private boolean fixed() {
        return shape.min() == shape.max();
    }

    /** Where the first of the blocks it needs is listed. */
    private int listY() {
        return fixed() ? 26 : 46;
    }

    /** The overclock buttons, from x. */
    void levels(int x, int y) {
        for (int n = 0; n < TileMachine.LEVELS; n++) {
            int k = n;
            Widget w = add(x + 36 * n, y, 34, 14, b -> send(MachineMenu.OVERCLOCK, k, 0));
            w.visible = this::main;
            w.text = () -> "x" + MULT[k];
            w.on = () -> i("Overclock") == k;
            w.colour = () -> i("Overclock") == k ? 0xFFE08CFF : 0xFFFFFFFF;
            w.tip = () -> levelTip(k);
        }
    }

    void redstone(int x, int y) {
        Widget red = add(x, y, 18, 18, b -> send(MachineMenu.REDSTONE, 0, 0));
        red.visible = this::main;
        red.item = () -> new ItemStack(i("Redstone") == 0 ? net.minecraft.init.Items.gunpowder
            : i("Redstone") == 1 ? net.minecraft.init.Items.redstone : net.minecraft.init.Items.glowstone_dust);
        red.tip = () -> lines(EnumChatFormatting.WHITE + (i("Redstone") == 0 ? "Always on" : i("Redstone") == 1 ? "On with a redstone signal"
            : "Off with a redstone signal"), EnumChatFormatting.GRAY + "Click to change.");
    }

    @Override
    public void initGui() {
        super.initGui();
        widgets.clear();
        if (devPage > 0) {
            sidePage = devPage == 1;
            tagPage = devPage == 2;
            thirdPage = devPage == 3 && thirdName() != null;
        }
        Keyboard.enableRepeatEvents(true);
        int gap = gap();
        int from = 72; // beside the longest name
        for (String t : tag) from = Math.max(from, 8 + fontRendererObj.getStringWidth(t) + 4);
        for (int n = 0; n < fields.length; n++) {
            String was = fields[n] == null ? null : fields[n].getText();
            fields[n] = new GuiTextField(fontRendererObj, guiLeft + from, guiTop + 25 + gap * n, xSize - 12 - from, 12);
            fields[n].setMaxStringLength(TileMachine.MAX_TAGS_TEXT);
            fields[n].setText(was != null ? was : c.s.getString("Tag" + n));
        }
        Widget page = add(xSize - 42, 4, 36, 13, b -> {
            leaveFields();
            tagPage = !tagPage;
            sidePage = thirdPage = false;
        });
        page.visible = this::formed;
        page.text = () -> tagPage ? back : "Tags";
        page.tip = () -> tagPage ? lines("Back to the machine") : pageTip();
        if (hasSides()) sides();
        if (thirdName() != null) {
            Widget own = add(xSize - 122, 4, 38, 13, b -> {
                leaveFields();
                thirdPage = !thirdPage;
                tagPage = sidePage = false;
            });
            own.visible = this::formed;
            own.text = () -> thirdPage ? back : thirdName();
            own.tip = () -> thirdPage ? lines("Back to the machine") : thirdNameTip();
        }
        for (int n = 0; n < visibleFilters(); n++) {
            int k = n;
            Widget w = add(filterX + 19 * n, filterY, 18, 18, b -> send(MachineMenu.FILTER, k, b));
            w.flat = true;
            w.visible = this::main;
            w.tip = () -> filterTip(filter(k));
        }
        // Before it is finished
        Widget less = add(120, 24, 14, 14, b -> size = Math.max(shape.min(), size - 1));
        Widget more = add(162, 24, 14, 14, b -> size = Math.min(shape.max(), size + 1));
        less.text = () -> "-";
        more.text = () -> "+";
        less.visible = more.visible = () -> !formed() && !fixed();
        Widget longer = add(xSize - 92, 140, 84, 12, b -> send(MachineMenu.BUILD, i("Length") + 1, 0)); // 2.24.3
        longer.visible = () -> main() && grows() && !fixed() && !(shape instanceof com.valier.tweaks.machine.GrandShape) && i("Length") < shape.max();
        longer.text = () -> "Make it longer";
        longer.tip = this::longerTip;
        Widget turn = add(xSize - 42, 4, 36, 13, b -> send(MachineMenu.TURN, 0, b)); // 2.30.0
        turn.visible = () -> !formed();
        turn.text = () -> "Turn";
        turn.tip = GuiMachine::turnTip;
        Widget build = add(xSize - 92, 122, 84, 16, b -> send(MachineMenu.BUILD, size, 0));
        build.visible = () -> !formed();
        build.text = () -> "Build it";
        build.tip = () -> lines(EnumChatFormatting.WHITE + "Build it", "Places the blocks you carry", "where they belong.");
    }

    /** What one block more takes. */
    private List<String> longerTip() {
        int l = i("Length");
        List<String> out = lines(EnumChatFormatting.WHITE + "Make it longer: " + l + " to " + (l + 1) + " (at most " + shape.max() + ")",
            "Takes from your inventory:");
        int[] now = shape.count(l), then = shape.count(l + 1);
        for (int k = 0; k < now.length; k++) if (then[k] > now[k]) out.add((then[k] - now[k]) + " x " + shape.item(k)
            .getDisplayName());
        out.add(EnumChatFormatting.GRAY + "Its back moves along by itself. It keeps what it holds.");
        return out;
    }

    private void leaveFields() {
        for (int n = 0; n < fields.length; n++) {
            fields[n].setFocused(false);
            if (!fields[n].getText()
                .trim()
                .equals(c.s.getString("Tag" + n))) sendTag(n);
        }
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (c.s.hasKey("Length") && !formed()) RenderArcaneBoiler.plan(c.x, c.y, c.z, size); // its outlines in the world
        for (int n = 0; n < fields.length; n++) {
            fields[n].updateCursorCounter();
            String now = c.s.getString("Tag" + n);
            if (!fields[n].isFocused() && !now.equals(known[n])) {
                known[n] = now;
                fields[n].setText(now);
            }
        }
    }

    // ---- drawing ----------------------------------------------------------------------------------------------------

    void gauge(int x, double full, Fluid f, int colour) {
        gauge(x, GAUGE_Y, 14, GAUGE_H, full, f, colour);
    }

    void gauge(int x, int y, int wide, int high, double full, Fluid f, int colour) {
        int x0 = guiLeft + x, y0 = guiTop + y, y1 = y0 + high;
        rect(x0 - 1, y0 - 1, x0 + wide + 1, y1 + 1, 0xFF373737);
        rect(x0, y0, x0 + wide + 1, y1 + 1, 0xFFFFFFFF);
        rect(x0, y0, x0 + wide, y1, 0xFF1E1A26);
        int h = (int) Math.round(high * Math.max(0, Math.min(1, full)));
        if (h > 0) {
            if (f != null && f.getStillIcon() != null) TankArt.fluid(new FluidStack(f, 1000), x0, y1 - h, x0 + wide, y1, 16, false, zLevel);
            else drawGradientRect(x0, y1 - h, x0 + wide, y1, colour, 0xFF000000 | (colour & 0xFEFEFE) >> 1);
        }
        if (high >= 40) for (int q = 1; q < 4; q++) rect(x0, y1 - high * q / 4, x0 + Math.min(4, wide / 2), y1 - high * q / 4 + 1, 0x90FFFFFF);
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** The part kinds this machine needs at the size chosen. */
    private int[] needs() {
        return shape.count(size);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mx, int my) {
        GL11.glColor4f(1, 1, 1, 1);
        panel(guiLeft, guiTop, xSize, ySize);
        boolean m = main();
        for (Object o : inventorySlots.inventorySlots) {
            net.minecraft.inventory.Slot sl = (net.minecraft.inventory.Slot) o;
            if (sl.slotNumber < own) { // hidden on the other pages
                sl.xDisplayPosition = m ? slotAt(sl.slotNumber, 0) : -1000;
                if (!m) continue;
            }
            slot(guiLeft + sl.xDisplayPosition, guiTop + sl.yDisplayPosition, sl.slotNumber < own && magicSlot(sl.slotNumber), false);
        }
        if (m) {
            drawMain(mx, my);
            for (int n = 0; n < visibleFilters(); n++) {
                slot(guiLeft + filterX + 1 + 19 * n, guiTop + filterY + 1, false, true);
                item(filter(n), guiLeft + filterX + 1 + 19 * n, guiTop + filterY + 1);
            }
        }
        if (third()) drawThird(mx, my);
        if (formed() && sidePage) for (int n = 0; n < 6; n++) item(beside(n), guiLeft + 56, guiTop + 35 + 17 * n);
        drawWidgets(mx, my);
        if (formed() && tagPage) for (GuiTextField f : fields) field(f);
        if (!formed()) {
            int[] miss = c.s.getIntArray("Missing" + size), all = needs();
            for (int k = 0, row = 0; k < miss.length; k++) if (all[k] > 0) item(shape.item(k), guiLeft + 10, guiTop + listY() + 18 * row++);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        int most = xSize - 12 - (formed() ? (hasSides() ? 84 : 44) + (thirdName() != null ? 40 : 0) : 0); // up to its first button
        write(fontRendererObj.getStringWidth(title) <= most ? title : fontRendererObj.trimStringToWidth(title, most - 6) + "...", 8, 7, TEXT);
        write("Inventory", (xSize - 160) / 2, 143, TEXT);
        if (!formed()) {
            if (!fixed()) {
                write("Length, " + shape.min() + " to " + shape.max(), 10, 28, 0x303030);
                write(String.valueOf(size), 145, 28, TEXT);
            }
            int[] miss = c.s.getIntArray("Missing" + size), all = needs();
            for (int k = 0, row = 0; k < miss.length; k++) if (all[k] > 0)
                write((miss[k] == 0 ? all[k] + ", all there" : miss[k] + " of " + all[k] + " missing") + also(k), 32, listY() + 4 + 18 * row++,
                    miss[k] == 0 ? 0x1E7A1E : 0x9A1A1A);
            write(promise(size), 10, 127, 0x505050);
        } else if (tagPage) {
            int gap = gap();
            for (int n = 0; n < tag.length; n++) write(tag[n], 8, 27 + gap * n, TEXT);
            if (targetAddress()) {
                write("Use x,y,z or x,y,z,dimension.", 8, 121, 0x606060);
                write("The machine works out the voltage.", 8, 131, 0x606060);
            } else {
                write("Several barrels: commas between, like", 8, 121, 0x606060);
                write("oxygen, hydrogen", 8, 131, 0x606060);
            }
        } else if (third()) drawThirdText();
        else if (sidePage) {
            write("Items", 126 - fontRendererObj.getStringWidth("Items") / 2, 25, TEXT);
            write("Fluids", 210 - fontRendererObj.getStringWidth("Fluids") / 2, 25, TEXT);
            for (int n = 0; n < 6; n++) write(Sides.SIDE[n], 8, 40 + 17 * n, TEXT);
        } else drawMainText();
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        super.drawScreen(mx, my, partial);
        int gx = mx - guiLeft, gy = my - guiTop, gap = gap();
        List<String> tip = null;
        if (main()) tip = mainTip(gx, gy);
        else if (third()) tip = thirdTip(gx, gy);
        else if (formed() && tagPage) for (int n = 0; n < tag.length; n++) if (gx >= 6 && gx < xSize - 8 && gy >= 23 + gap * n && gy < 23 + gap * n + 17) {
            tip = new java.util.ArrayList<>(java.util.Arrays.asList(tagTip[n]));
            tip.add(0, EnumChatFormatting.WHITE + tag[n] + "...");
            if (tag[n].startsWith("Power")) tip.add(EnumChatFormatting.GRAY + "One name. A Grid network of your team.");
            else if (!targetAddress() || n != 0) tip.add(EnumChatFormatting.GRAY + "Names of your team's barrel channels, with commas between.");
        }
        if (tip != null) drawHoveringText(tip, mx, my, fontRendererObj);
        else widgetTip(mx, my);
    }

    static String mb(int n, int of) {
        return String.format("%,d of %,d mB", n, of);
    }

    // ---- input ------------------------------------------------------------------------------------------------------

    /** 2.32.1: the wheel over a button that turns. */
    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int dir = wheel();
        if (dir != 0) wheelWidgets(mouseX(), mouseY(), dir);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        if (formed() && tagPage) for (int n = 0; n < fields.length; n++) {
            boolean had = fields[n].isFocused();
            fields[n].mouseClicked(mx, my, button);
            if (had && !fields[n].isFocused()) sendTag(n);
        }
        super.mouseClicked(mx, my, button);
    }

    @Override
    protected void keyTyped(char ch, int key) {
        if (formed() && tagPage) for (int n = 0; n < fields.length; n++) if (fields[n].isFocused()) {
            if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER || key == Keyboard.KEY_ESCAPE) {
                fields[n].setFocused(false);
                sendTag(n);
            } else if (key == Keyboard.KEY_TAB) {
                fields[n].setFocused(false);
                sendTag(n);
                fields[(n + 1) % fields.length].setFocused(true);
            } else fields[n].textboxKeyTyped(ch, key);
            return;
        }
        super.keyTyped(ch, key);
    }

    /** An item dragged from NEI onto the filter. */
    @Override
    public boolean dropped(int mx, int my, ItemStack stack) {
        if (!main() || stack == null) return false;
        for (int n = 0; n < visibleFilters(); n++) {
            int x = guiLeft + filterX + 19 * n, y = guiTop + filterY;
            if (mx < x || mx >= x + 18 || my < y || my >= y + 18) continue;
            ItemStack one = stack.copy();
            one.stackSize = 1;
            ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, PipeActionMessage.SET_SLOT, n, 0, one, null));
            return true;
        }
        return false;
    }

    @Override
    public void onGuiClosed() {
        if (formed() && tagPage) leaveFields();
        Keyboard.enableRepeatEvents(false);
        super.onGuiClosed();
    }
}
