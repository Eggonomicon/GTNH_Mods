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
import com.valier.tweaks.pipe.Fluids;
import com.valier.tweaks.pipe.PipeActionMessage;
import com.valier.tweaks.storage.Essence;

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
    /** The tab: everything, one kind only, or what can be made. */
    private static int view;
    private static final int ALL = 0, ITEMS = 1, FLUIDS = 2, ESSENTIA = 3, MAKE = 4, TAB = 22;
    private static final String[] VIEWS = { "Everything", "Items", "Fluids", "Essentia", "Crafting" };
    private static final String[] TIPS = { "Items, fluids and essentia together.", "Only items.", "Only fluids. Click with a full bucket, cell or tank to empty it, with an empty one to fill it.",
        "Only essentia. Click with a full phial to empty it, with an empty one to fill it.", "Only what an Envoy can make. Click one to have some made." };
    private final java.util.Map<String, Object[]> icons = new java.util.HashMap<>();

    final GlassMenu c;
    private GuiTextField search, name;
    private String shownNet = "";
    private int rows = 6, first;
    private List<GlassMenu.Shown> list = new ArrayList<>();
    private int sortedNews = -1;
    private long sortedAt;
    private boolean sortAgain = true, dragging;
    /** What lies over the list: nothing, how many to make, the plan for it, the jobs under way. */
    private static final int LIST = 0, ASK = 1, PLAN = 2, JOBS = 3, STOCK = 4;
    private int mode, line;
    private boolean watched;
    private GlassMenu.Shown asked;
    private GuiTextField many;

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
        for (int k = 0; k < VIEWS.length; k++) {
            int to = k;
            Widget tab = add(-TAB, 4 + k * 23, TAB, 22, b -> show(to));
            tab.visible = () -> to != ESSENTIA || com.valier.tweaks.ModBlocks.essentiaBarrel != null; // there with Thaumcraft
            tab.on = () -> view == to && mode < JOBS;
            tab.item = () -> tabIcon(to);
            tab.tip = () -> lines(EnumChatFormatting.WHITE + VIEWS[to], TIPS[to]);
        }
        Widget stock = add(-TAB, 4 + VIEWS.length * 23, TAB, 22, b -> over(STOCK));
        stock.on = () -> mode == STOCK;
        stock.item = () -> new ItemStack(Blocks.hopper);
        stock.overlay = () -> c.levels.tagCount() > 0 ? String.valueOf(c.levels.tagCount()) : "";
        stock.tip = () -> lines(EnumChatFormatting.WHITE + "Stock", "What is kept in stock: when there is less, it is made by itself.");
        Widget list = add(-TAB, 4 + (VIEWS.length + 1) * 23, TAB, 22, b -> over(JOBS));
        list.on = () -> mode == JOBS;
        list.item = () -> new ItemStack(net.minecraft.init.Items.clock);
        list.overlay = () -> s().getInteger("Jobs") > 0 ? String.valueOf(s().getInteger("Jobs")) : "";
        list.tip = () -> lines(EnumChatFormatting.WHITE + "Jobs", "What is being made now, and what it waits for.");
        Widget own = add(-TAB, 4 + (VIEWS.length + 2) * 23, TAB, 22, b -> ValierTweaks.NET.sendToServer(new com.valier.tweaks.adn.AdnMessage.Open(com.valier.tweaks.adn.AdnMessage.Open.SETTINGS)));
        own.visible = c::far;
        own.item = () -> new ItemStack(com.valier.tweaks.ModBlocks.farGlass);
        own.tip = () -> lines(EnumChatFormatting.WHITE + "This Far Glass", "Its magnet, and filling up the stack in your hand.");
        many = new GuiTextField(fontRendererObj, guiLeft + 32, guiTop + GlassMenu.TOP + 19, 60, 12);
        many.setMaxStringLength(10);
        Widget go = add(138, top - 1, 48, 16, b -> go());
        go.visible = () -> mode == ASK || mode == PLAN && c.plan != null && c.plan.getBoolean("Possible");
        go.text = () -> mode == ASK ? "Plan" : "Start";
        go.colour = () -> 0x90FFB0;
        go.tip = () -> mode == ASK ? lines(EnumChatFormatting.WHITE + "Work out what it takes", "Nothing is made or taken yet.") : lines(EnumChatFormatting.WHITE + "Make it");
        Widget keep = add(138, top + 35, 48, 16, b -> {
            if (asked == null || many.getText().trim().isEmpty()) return;
            send(GlassMenu.KEEP, asked.id, amount());
            over(STOCK);
        });
        keep.visible = () -> mode == ASK;
        keep.text = () -> "Keep";
        keep.colour = () -> 0xFFE090;
        keep.tip = () -> lines(EnumChatFormatting.WHITE + "Keep this many in stock", "When there are fewer, the missing ones are made by themselves.", "0: no longer.");
        Widget back = add(138, top + 17, 48, 16, b -> show(view));
        back.visible = () -> mode != LIST;
        back.text = () -> "Back";
        back.tip = () -> lines(EnumChatFormatting.WHITE + "Back to what the network holds");
    }

    private void over(int what) {
        c.plan = null;
        mode = what;
        line = 0;
    }

    /** One tab: what the list shows. The one shown last is shown again next time. */
    private void show(int to) {
        c.plan = null;
        mode = LIST;
        if (view != to) first = 0;
        view = to;
        sortAgain = true;
    }

    private static ItemStack tabIcon(int k) {
        switch (k) {
            case ALL:
                return new ItemStack(com.valier.tweaks.ModBlocks.adn, 1, com.valier.tweaks.adn.BlockAdn.LOOM);
            case ITEMS:
                return new ItemStack(Blocks.chest);
            case FLUIDS:
                return new ItemStack(net.minecraft.init.Items.water_bucket);
            case ESSENTIA:
                return new ItemStack(com.valier.tweaks.ModBlocks.essentiaBarrel);
            default:
                return new ItemStack(Blocks.crafting_table);
        }
    }

    /** NEI keeps clear of the tabs. */
    @Override
    public boolean overTabs(int x, int y, int w, int h) {
        return x + w > guiLeft - TAB && x < guiLeft && y + h > guiTop && y < guiTop + 4 + (VIEWS.length + 2) * 23;
    }

    /** For the dev client's pictures: one of the tabs. */
    void pictureTab(int to) {
        if (to == VIEWS.length) over(STOCK);
        else show(to);
    }

    /** For the dev client's pictures: 1 asks for that thing, 2 goes on from what is shown. */
    void picture(int step, net.minecraft.item.Item what) {
        if (step == 2) go();
        else for (GlassMenu.Shown e : c.shown.values()) if (e.made && e.item != null && e.item.getItem() == what) asked = e;
        if (step == 1 && asked != null) {
            ask(asked);
            many.setText("640");
        }
    }

    // ---- making things -----------------------------------------------------------------------------------------------------

    private void ask(GlassMenu.Shown e) {
        asked = e;
        mode = ASK;
        c.plan = null;
        NBTTagCompound kept = kept(e);
        many.setText(kept != null ? String.valueOf(kept.getLong("N")) : e.fluid != null ? "1000" : "1");
        many.setFocused(true);
        many.setCursorPositionEnd();
        many.setSelectionPos(0);
        search.setFocused(false);
        name.setFocused(false);
    }

    /** How it is kept in stock, or null. */
    private NBTTagCompound kept(GlassMenu.Shown e) {
        for (int i = 0; i < c.levels.tagCount(); i++) if (c.levels.getCompoundTagAt(i).getInteger("Id") == e.id) return c.levels.getCompoundTagAt(i);
        return null;
    }

    private void go() {
        if (mode == PLAN) {
            send(GlassMenu.START, 0, 0);
            c.plan = null;
            mode = JOBS;
            line = 0;
            return;
        }
        int n = amount();
        if (n > 0 && asked != null) send(GlassMenu.CRAFT, asked.id, n);
    }

    /** What is typed: 64, 5k, 2m. */
    private int amount() {
        String t = many.getText()
            .trim()
            .toLowerCase(Locale.ROOT);
        long by = t.endsWith("k") ? 1000 : t.endsWith("m") ? 1_000_000 : 1;
        try {
            return (int) Math.min(Integer.MAX_VALUE, Math.max(0, Long.parseLong(by > 1 ? t.substring(0, t.length() - 1) : t)) * by);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private net.minecraft.nbt.NBTTagList cells() {
        return mode == PLAN ? c.plan == null ? new net.minecraft.nbt.NBTTagList() : c.plan.getTagList("Lines", 10) : mode == STOCK ? c.levels : s().getTagList("JobList", 10);
    }

    private int columns() {
        return mode == PLAN ? 2 : 1;
    }

    private NBTTagCompound cellAt(int mx, int my) {
        int x = mx - guiLeft - 7, y = my - guiTop - GlassMenu.TOP;
        if (mode < PLAN || x < 0 || y < 0 || x >= 162 || y >= rows * 18) return null;
        int i = (line + y / 18) * columns() + (mode == PLAN ? x / 81 : 0);
        return i < cells().tagCount() ? cells().getCompoundTagAt(i) : null;
    }

    private static final String[] PARTS = { "Missing", "Taken from the network", "Made on the way", "Ordered from the ME network" };
    private static final int[] PART_COLOURS = { 0xFF8080, 0xFFFFFF, 0x90FFB0, 0xD0A0FF };

    private static String unit(NBTTagCompound t) {
        return t.hasKey("Fluid") ? " mB" : "";
    }

    private void drawOver(int mx, int my) {
        int x0 = guiLeft + 7, y0 = guiTop + GlassMenu.TOP;
        drawRect(x0, y0, x0 + 162, y0 + rows * 18, 0xFF2B2B33);
        if (mode == ASK) {
            if (asked == null) return;
            fontRendererObj.drawStringWithShadow(fontRendererObj.trimStringToWidth(asked.title(), 98) + ": how many?", x0 + 4, y0 + 5, 0xFFFFFF);
            GuiEnvoy.draw(this, asked.item != null ? asked.item : asked.fluid != null ? asked.fluid : asked.aspect, x0 + 4, y0 + 17);
            GL11.glDisable(GL11.GL_LIGHTING);
            many.drawTextBox();
            fontRendererObj.drawString(asked.fluid != null ? "mB (k, m)" : "(k, m)", x0 + 90, y0 + 21, 0xA0A0A0);
            return;
        }
        net.minecraft.nbt.NBTTagList l = cells();
        line = Math.max(0, Math.min(line, (l.tagCount() + columns() - 1) / columns() - rows));
        for (int i = 0; i < rows * columns(); i++) {
            int k = line * columns() + i;
            if (k >= l.tagCount()) break;
            NBTTagCompound t = l.getCompoundTagAt(k);
            int x = x0 + 1 + i % columns() * 81, y = y0 + i / columns() * 18 + 1;
            GuiEnvoy.draw(this, com.valier.tweaks.adn.EnvoyMenu.thing(t), x, y);
            GL11.glDisable(GL11.GL_LIGHTING);
            if (mode == PLAN) {
                fontRendererObj.drawStringWithShadow(number(t.getLong("N")) + unit(t), x + 20, y + 4, PART_COLOURS[t.getByte("Part")]);
                continue;
            }
            long have = t.getLong(mode == STOCK ? "Have" : "Done");
            fontRendererObj.drawStringWithShadow(fontRendererObj.trimStringToWidth(number(have) + "/" + number(t.getLong("N")) + unit(t) + " " + com.valier.tweaks.adn.EnvoyMenu.title(t), 126), x + 20, y, mode == STOCK && have < t.getLong("N") ? 0xFFE090 : 0xFFFFFF);
            GL11.glPushMatrix();
            GL11.glScalef(.5F, .5F, 1);
            fontRendererObj.drawString(fontRendererObj.trimStringToWidth(t.getString("Why"), 250), (x + 20) * 2, (y + 10) * 2, 0xC0C0C0);
            GL11.glPopMatrix();
            fontRendererObj.drawStringWithShadow("x", x + 151, y + 3, mx >= x + 146 && cellAt(mx, my) != null && my >= y && my < y + 17 ? 0xFF6060 : 0xC06060);
        }
        if (l.tagCount() == 0) fontRendererObj.drawStringWithShadow(mode == JOBS ? "Nothing is being made." : mode == STOCK ? "Nothing is kept in stock." : "", x0 + 4, y0 + 5, 0xC0C0C0);
    }

    private String said() {
        if (mode == ASK) return "Enter: work out the plan";
        if (mode == STOCK) return c.levels.tagCount() == 0 ? "Crafting tab: click one, then Keep." : "Click: change it. x: no longer";
        if (mode == JOBS) return s().getInteger("Jobs") + " under way. x: stop one";
        String t = c.plan == null ? "" : c.plan.getString("Said");
        if (!t.isEmpty() || c.plan == null) return t;
        return (c.plan.getBoolean("Possible") ? "Ready: " : "Can't: what is in red is missing.") + (c.plan.getBoolean("Possible") ? number(c.plan.getLong("N")) + unit(c.plan) + " " + com.valier.tweaks.adn.EnvoyMenu.title(c.plan) : "");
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
        for (GlassMenu.Shown e : c.shown.values()) if ((view == ALL || (view == MAKE ? e.made : e.kind() == view - 1)) && matches(e, words)) out.add(e);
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
        GlassMenu.Shown e = mode == LIST ? at(cell(mx, my)) : null;
        return e == null ? null : e.item != null ? e.item : Fluids.show(e.fluid);
    }

    // ---- drawing -----------------------------------------------------------------------------------------------------------

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mx, int my) {
        refresh();
        GL11.glColor4f(1, 1, 1, 1);
        panel(guiLeft, guiTop, xSize, ySize);
        int x0 = guiLeft + 8, y0 = guiTop + GlassMenu.TOP + 1;
        if (mode == LIST) drawList(x0, y0, cell(mx, my));
        else drawOver(mx, my);
        // The bar on the right
        int count = mode == LIST ? lines() : mode == ASK ? 0 : (cells().tagCount() + columns() - 1) / columns(), from = mode == LIST ? first : line;
        int h = rows * 18, all = Math.max(rows, count), size = Math.max(10, h * rows / all), at = all == rows ? 0 : (h - size) * from / (all - rows);
        drawRect(guiLeft + 173, y0 - 1, guiLeft + 185, y0 - 1 + h, 0xFF373737);
        drawRect(guiLeft + 174, y0 + at, guiLeft + 184, y0 - 2 + at + size, all == rows ? 0xFF6A6A6A : 0xFFC6C6C6);
        drawSlots();
        drawWidgets(mx, my);
        search.drawTextBox();
        if (search.getText()
            .isEmpty() && !search.isFocused()) fontRendererObj.drawString("Search, @mod", guiLeft + 12, guiTop + 8, 0x707070);
        if (!s().getBoolean("Folio")) name.drawTextBox();
        int ax = guiLeft + 88, ay = guiTop + GlassMenu.craftY(rows) + 22; // the arrow to what the grid makes
        drawRect(ax, ay + 2, ax + 14, ay + 6, 0xFF6A6A6A);
        for (int i = 0; i < 6; i++) drawRect(ax + 14 + i, ay - 2 + i, ax + 15 + i, ay + 10 - i, 0xFF6A6A6A);
    }

    private void drawList(int x0, int y0, int hover) {
        for (int i = 0; i < rows * 9; i++) slot(x0 + i % 9 * 18, y0 + i / 9 * 18, first * 9 + i == hover, false);
        for (int i = 0; i < rows * 9; i++) {
            GlassMenu.Shown e = at(first * 9 + i);
            if (e == null) continue;
            int x = x0 + i % 9 * 18, y = y0 + i / 9 * 18;
            if (e.item != null) item(e.item, x, y);
            else {
                GL11.glDisable(GL11.GL_LIGHTING);
                if (e.fluid != null) TankArt.fluid(e.fluid, x, y, x + 16, y + 16, 16, false, zLevel);
                else TankArt.aspect(icons.computeIfAbsent(e.aspect, Essence::aspectIcon), x, y, x + 16, y + 16, false, zLevel);
            }
        }
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glPushMatrix();
        GL11.glScalef(.5F, .5F, 1);
        for (int i = 0; i < rows * 9; i++) {
            GlassMenu.Shown e = at(first * 9 + i);
            if (e == null) continue;
            String n = e.count == 0 ? "Make" : number(e.count);
            fontRendererObj.drawStringWithShadow(n, (x0 + i % 9 * 18 + 16) * 2 - fontRendererObj.getStringWidth(n), (y0 + i / 9 * 18 + 11) * 2, e.item != null ? 0xFFFFFF : e.fluid != null ? 0x9FE0FF : 0xF0B0FF);
        }
        GL11.glPopMatrix();
        GL11.glEnable(GL11.GL_DEPTH_TEST);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        int y = GlassMenu.craftY(rows) + 58;
        if (mode != LIST) fontRendererObj.drawString(fit(said(), 176), 8, y, 0x505050);
        else if (!s().getBoolean("On")) fontRendererObj.drawString("No Astral Loom on this network yet.", 8, y, 0x9A4A1A);
        else if (view == FLUIDS || view == ESSENTIA) {
            long all = 0;
            for (GlassMenu.Shown e : list) all += e.count;
            fontRendererObj.drawString(view == FLUIDS ? String.format("%,d fluids, %s buckets", list.size(), number(all / 1000)) : String.format("%,d aspects, %s essentia", list.size(), number(all)), 8, y, 0x505050);
        } else if (view == MAKE) fontRendererObj.drawString(list.isEmpty() ? "Nothing yet: teach an Envoy recipes." : fit(String.format("%,d things can be made. Click one.", list.size()), 176), 8, y, 0x505050);
        else fontRendererObj.drawString(String.format("%s of %s items, %,d kinds", number(s().getLong("Items")), number(s().getLong("Most")), s().getInteger("Kinds")), 8,
            y, 0x505050);
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        if (dragging) {
            if (Mouse.isButtonDown(0)) {
                int h = rows * 18;
                double part = (my - guiTop - GlassMenu.TOP - 6) / (double) Math.max(1, h - 10);
                if (mode == LIST) scrollTo((int) Math.round(part * (lines() - rows)));
                else line = (int) Math.round(part * ((cells().tagCount() + columns() - 1) / columns() - rows)); // kept in range where it is drawn
            } else dragging = false;
        }
        super.drawScreen(mx, my, partial);
        if (widgetTip(mx, my) || mc.thePlayer.inventory.getItemStack() != null) return;
        NBTTagCompound k = cellAt(mx, my);
        if (k != null) {
            List<String> tip = lines(com.valier.tweaks.adn.EnvoyMenu.title(k));
            if (mode == PLAN) tip.add(EnumChatFormatting.GRAY + String.format("%s: %,d%s", PARTS[k.getByte("Part")], k.getLong("N"), unit(k)));
            else if (mode == STOCK) {
                tip.add(EnumChatFormatting.GRAY + String.format("%,d of %,d%s in stock", k.getLong("Have"), k.getLong("N"), unit(k)));
                tip.add(EnumChatFormatting.GRAY + k.getString("Why"));
                tip.add(EnumChatFormatting.DARK_GRAY + "Click: another amount. The x: no longer keep it.");
            } else {
                tip.add(EnumChatFormatting.GRAY + String.format("%,d of %,d%s made, %,d crafts to hand out", k.getLong("Done"), k.getLong("N"), unit(k), k.getLong("Left")));
                if (!k.getString("Why")
                    .isEmpty()) tip.add(EnumChatFormatting.GRAY + k.getString("Why"));
                tip.add(EnumChatFormatting.DARK_GRAY + "Click the x: stop it. What it holds goes back.");
            }
            drawHoveringText(tip, mx, my, fontRendererObj);
            return;
        }
        GlassMenu.Shown e = mode == LIST ? at(cell(mx, my)) : null;
        if (e != null) {
            @SuppressWarnings("unchecked")
            List<String> tip = e.item != null ? e.item.getTooltip(mc.thePlayer, mc.gameSettings.advancedItemTooltips) : new ArrayList<>();
            if (e.item == null) tip.add(e.title());
            tip.add(EnumChatFormatting.GRAY + String.format(e.item != null ? "%,d in the network" : e.fluid != null ? "%,d mB in the network" : "%,d essentia in the network", e.count));
            if (e.item == null) tip.add(EnumChatFormatting.GRAY + (e.fluid != null ? "Click with a bucket, cell or tank to fill it." : "Click with a phial to fill it."));
            NBTTagCompound kept = kept(e);
            if (kept != null) tip.add(EnumChatFormatting.GOLD + String.format("%,d%s are kept in stock", kept.getLong("N"), unit(kept)));
            if (e.made) tip.add(EnumChatFormatting.GRAY + (e.count == 0 || view == MAKE ? "Click" : "Middle-click") + ": have some made.");
            drawHoveringText(tip, mx, my, fontRendererObj);
        } else if (!s().getBoolean("Folio") && mx >= guiLeft + 126 && mx < guiLeft + 184 && my >= guiTop + 5 && my < guiTop + 19)
            drawHoveringText(lines(EnumChatFormatting.WHITE + "The network this Glass looks into", "Type another of your team's names and press Enter."), mx, my, fontRendererObj);
    }

    // ---- input -------------------------------------------------------------------------------------------------------------

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        if (!s().getBoolean("Folio")) name.mouseClicked(mx, my, button);
        search.mouseClicked(mx, my, button);
        if (button == 1 && mx >= search.xPosition && mx < search.xPosition + search.width && my >= search.yPosition && my < search.yPosition + search.height) {
            search.setText("");
            typed();
        }
        int at = cell(mx, my);
        if (at >= 0 && mode != LIST) {
            if (mode == ASK) many.mouseClicked(mx, my, button);
            NBTTagCompound k = cellAt(mx, my);
            boolean x = mx >= guiLeft + 154;
            if (mode == JOBS && k != null && x) send(GlassMenu.STOP, k.getInteger("Id"), 0);
            if (mode == STOCK && k != null) {
                GlassMenu.Shown e = c.shown.get(k.getInteger("Id"));
                if (x) send(GlassMenu.KEEP, k.getInteger("Id"), 0);
                else if (e != null || (e = GlassMenu.Shown.of(k)) != null) ask(e);
            }
            return;
        }
        if (at >= 0 && at(at) != null && at(at).made && (button == 2 || (at(at).count == 0 || view == MAKE) && mc.thePlayer.inventory.getItemStack() == null)) {
            ask(at(at));
            return;
        }
        if (at >= 0) {
            GlassMenu.Shown e = at(at);
            if (mc.thePlayer.inventory.getItemStack() != null) {
                if (view == FLUIDS || view == ESSENTIA || e != null && e.item == null) send(GlassMenu.POUR, e == null ? 0 : e.id, button == 1 ? 1 : 0);
                else send(GlassMenu.PUT, 0, button == 1 ? 1 : 0);
            }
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
        if (mode != LIST) {
            if (cell(mx, my) >= 0) line -= dir;
            return;
        }
        GlassMenu.Shown e = at(cell(mx, my));
        if (shift() && e != null && dir < 0) send(GlassMenu.TAKE, e.id, 3); // one more onto the hand
        else if (shift() && dir > 0 && cell(mx, my) >= 0) send(GlassMenu.PUT, 0, 1);
        else if (my < guiTop + GlassMenu.TOP + rows * 18) scrollTo(first - dir);
    }

    @Override
    protected void keyTyped(char ch, int key) {
        if (mode != LIST && key == Keyboard.KEY_ESCAPE) {
            mode = LIST;
            c.plan = null;
            return;
        }
        if (mode == ASK && many.isFocused()) {
            if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) go();
            else if (key == Keyboard.KEY_BACK || key == Keyboard.KEY_DELETE || key == Keyboard.KEY_LEFT || key == Keyboard.KEY_RIGHT || "0123456789kmKM".indexOf(ch) >= 0) many.textboxKeyTyped(ch, key);
            return;
        }
        if (mode == PLAN && key == Keyboard.KEY_RETURN && c.plan != null && c.plan.getBoolean("Possible")) {
            go();
            return;
        }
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
        many.updateCursorCounter();
        if (c.plan != null && mode != PLAN) {
            mode = PLAN;
            line = 0;
        }
        if (watched != (mode == STOCK)) send(GlassMenu.WATCH, (watched = !watched) ? 1 : 0, 0);
        String net = s().getString("Net");
        if (!net.equals(shownNet) && !name.isFocused()) name.setText(shownNet = net);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        super.onGuiClosed();
    }
}
