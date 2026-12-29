package com.valier.tweaks.client;

import java.util.List;

import net.minecraft.client.gui.GuiTextField;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.machine.BlockMachinePart;
import com.valier.tweaks.machine.BoilerMenu;
import com.valier.tweaks.machine.BoilerShape;
import com.valier.tweaks.machine.MachineMenu;
import com.valier.tweaks.machine.TileArcaneBoiler;
import com.valier.tweaks.pipe.PipeActionMessage;

/** 2.18.0: the Arcane Boiler's menu: gauges, fuel, overclock and filter; its tags; and before it is finished, its blocks. */
public class GuiArcaneBoiler extends ValierScreen {

    static final String[] STATUS = { "Not finished", "Making steam", "Heating up", "Needs fuel", "Needs water", "Steam tank full", "Off (redstone)" };
    static final int[] STATUS_COLOUR = { 0x9A1A1A, 0x1E7A1E, 0xA05A00, 0x9A1A1A, 0x9A1A1A, 0x2A5AA0, 0x606060 };
    static final String[] LEVEL = { "Steady", "Stoked", "Kindled", "Ascendant" };
    static final String[] TAG = { "Fuel from", "Water from", "Steam to", "Magic from" };
    static final String[][] TAG_TIP = {
        { "Item barrels with charcoal, coal...", "or fluid barrels with a boiler fuel." }, { "Fluid barrels holding water." },
        { "Fluid barrels, and Wireless fluid pipe", "faces on Push with this tag." },
        { "Item barrels with ember, shards or wisp", "essence, or essentia barrels." } };
    static final int GAUGE_Y = 20, GAUGE_H = 58;

    final BoilerMenu c;
    private final GuiTextField[] fields = new GuiTextField[TileArcaneBoiler.TAGS];
    private final String[] known = new String[TileArcaneBoiler.TAGS];
    boolean tagPage;
    private int size = 5;

    public GuiArcaneBoiler(BoilerMenu c) {
        super(c);
        this.c = c;
        xSize = 212;
        ySize = 236;
    }

    int i(String key) {
        return c.s.getInteger(key);
    }

    boolean formed() {
        return i("Length") > 0;
    }

    boolean main() {
        return formed() && !tagPage;
    }

    @Override
    void send(int action, int a, int b) {
        ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, action, a, b, null, null));
    }

    void sendTag(int n) {
        known[n] = fields[n].getText()
            .trim();
        ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, MachineMenu.TAG, n, 0, null, known[n]));
    }

    ItemStack filter(int n) {
        NBTTagCompound t = c.s;
        return t.hasKey("Filter" + n) ? ItemStack.loadItemStackFromNBT(t.getCompoundTag("Filter" + n)) : null;
    }

    @Override
    public void initGui() {
        super.initGui();
        widgets.clear();
        Keyboard.enableRepeatEvents(true);
        for (int n = 0; n < fields.length; n++) {
            String was = fields[n] == null ? null : fields[n].getText();
            fields[n] = new GuiTextField(fontRendererObj, guiLeft + 72, guiTop + 25 + 24 * n, 128, 12);
            fields[n].setMaxStringLength(TileArcaneBoiler.MAX_TAGS_TEXT);
            fields[n].setText(was != null ? was : c.s.getString("Tag" + n));
        }
        Widget page = add(170, 4, 36, 13, b -> {
            leaveFields();
            tagPage = !tagPage;
        });
        page.visible = this::formed;
        page.text = () -> tagPage ? "Boiler" : "Tags";
        page.tip = () -> tagPage ? lines("Back to the boiler") : lines(EnumChatFormatting.WHITE + "Tags", "Feed it from Valier barrels, and send",
            "its steam to them, with no pipes.");
        for (int n = 0; n < TileArcaneBoiler.LEVELS; n++) {
            int k = n;
            Widget w = add(62 + 36 * n, 86, 34, 14, b -> send(MachineMenu.OVERCLOCK, k, 0));
            w.visible = this::main;
            w.text = () -> "x" + TileArcaneBoiler.MULT[k];
            w.on = () -> i("Overclock") == k;
            w.colour = () -> i("Overclock") == k ? 0xFFE08CFF : 0xFFFFFFFF;
            w.tip = () -> levelTip(k);
        }
        for (int n = 0; n < TileArcaneBoiler.FILTERS; n++) {
            int k = n;
            Widget w = add(62 + 19 * n, 106, 18, 18, b -> send(MachineMenu.FILTER, k, b));
            w.flat = true;
            w.visible = this::main;
            w.tip = () -> {
                ItemStack f = filter(k);
                return f == null ? lines(EnumChatFormatting.WHITE + "Fuel filter", "Click with a fuel, or drag one from NEI.", "With any set, it burns only those.")
                    : lines(EnumChatFormatting.WHITE + f.getDisplayName(), EnumChatFormatting.GRAY + "Right-click to clear.");
            };
        }
        Widget red = add(184, 106, 18, 18, b -> send(MachineMenu.REDSTONE, 0, 0));
        red.visible = this::main;
        red.item = () -> new ItemStack(i("Redstone") == 0 ? net.minecraft.init.Items.gunpowder
            : i("Redstone") == 1 ? net.minecraft.init.Items.redstone : net.minecraft.init.Items.glowstone_dust);
        red.tip = () -> lines(EnumChatFormatting.WHITE + (i("Redstone") == 0 ? "Always on" : i("Redstone") == 1 ? "On with a redstone signal"
            : "Off with a redstone signal"), EnumChatFormatting.GRAY + "Click to change.");
        // Before it is finished
        Widget less = add(120, 24, 14, 14, b -> size = Math.max(BoilerShape.MIN, size - 1));
        Widget more = add(162, 24, 14, 14, b -> size = Math.min(BoilerShape.MAX, size + 1));
        less.text = () -> "-";
        more.text = () -> "+";
        less.visible = more.visible = () -> !formed();
        Widget build = add(120, 122, 84, 16, b -> send(MachineMenu.BUILD, size, 0));
        build.visible = () -> !formed();
        build.text = () -> "Build it";
        build.tip = () -> lines(EnumChatFormatting.WHITE + "Build it", "Places the blocks you carry", "where they belong.");
    }

    List<String> levelTip(int k) {
        String w = EnumChatFormatting.WHITE.toString(), p = EnumChatFormatting.LIGHT_PURPLE.toString(), g = EnumChatFormatting.GRAY.toString();
        String head = w + LEVEL[k] + ": " + TileArcaneBoiler.MULT[k] + "x steam";
        if (k == 0) return lines(head, "Ordinary fuel only.");
        double d = TileArcaneBoiler.DRAIN[k] * (i("Length") - 1) / 4;
        String magic = p + "On magic: " + String.format("%.1f", d) + " charge a tick,", saves = p + "and it saves up to 40% of the fuel.";
        if (k == 1) return lines(head, "Without magic: 2.5x the fuel.", magic, saves);
        return lines(head, magic, saves, g + "Out of magic, it falls back to x2.");
    }

    void leaveFields() {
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
        int x0 = guiLeft + x, y0 = guiTop + GAUGE_Y, y1 = y0 + GAUGE_H;
        drawRect(x0 - 1, y0 - 1, x0 + 15, y1 + 1, 0xFF373737);
        drawRect(x0, y0, x0 + 15, y1 + 1, 0xFFFFFFFF);
        drawRect(x0, y0, x0 + 14, y1, 0xFF1E1A26);
        int h = (int) Math.round(GAUGE_H * Math.max(0, Math.min(1, full)));
        if (h > 0) {
            if (f != null && f.getStillIcon() != null) TankArt.fluid(new FluidStack(f, 1000), x0, y1 - h, x0 + 14, y1, 16, false, zLevel);
            else drawGradientRect(x0, y1 - h, x0 + 14, y1, colour, 0xFF000000 | (colour & 0xFEFEFE) >> 1);
        }
        for (int q = 1; q < 4; q++) drawRect(x0, y1 - GAUGE_H * q / 4, x0 + 4, y1 - GAUGE_H * q / 4 + 1, 0x90FFFFFF);
        GL11.glColor4f(1, 1, 1, 1);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mx, int my) {
        GL11.glColor4f(1, 1, 1, 1);
        panel(guiLeft, guiTop, xSize, ySize);
        boolean m = main();
        for (Object o : inventorySlots.inventorySlots) {
            net.minecraft.inventory.Slot sl = (net.minecraft.inventory.Slot) o;
            boolean own = sl.slotNumber < TileArcaneBoiler.SLOTS;
            if (own) { // hidden on the other pages
                sl.xDisplayPosition = m ? AT(sl.slotNumber, 0) : -1000;
                if (!m) continue;
            }
            slot(guiLeft + sl.xDisplayPosition, guiTop + sl.yDisplayPosition, sl.slotNumber == 4 || sl.slotNumber == 5, false);
        }
        if (m) {
            gauge(8, i("Water") / (double) TileArcaneBoiler.WATER_CAP, FluidRegistry.WATER, 0xFF3A6AE0);
            gauge(27, i("Steam") / (double) Math.max(1, i("SteamCap")), FluidRegistry.getFluid("steam"), 0xFFD8D8E4);
            gauge(46, i("Heat") / TileArcaneBoiler.MAX_HEAT, null, 0xFFFF8A20);
            gauge(65, i("Charge") / (double) TileArcaneBoiler.CHARGE_CAP, null, 0xFFC860FF);
            gauge(84, i("Liquid") / (double) TileArcaneBoiler.LIQUID_CAP, FluidRegistry.getFluid(c.s.getString("LiquidName")), 0xFF6A4A20);
            for (int n = 0; n < TileArcaneBoiler.FILTERS; n++) {
                slot(guiLeft + 63 + 19 * n, guiTop + 107, false, true);
                item(filter(n), guiLeft + 63 + 19 * n, guiTop + 107);
            }
        }
        drawWidgets(mx, my);
        if (formed() && tagPage) for (GuiTextField f : fields) f.drawTextBox();
        if (!formed()) {
            int[] miss = c.s.getIntArray("Missing" + size);
            for (int k = 0; k < miss.length; k++) item(new ItemStack(ModBlocks.machinePart, 1, k), guiLeft + 10, guiTop + 46 + 18 * k);
        }
    }

    static int AT(int n, int xy) {
        return new int[][] { { 116, 22 }, { 134, 22 }, { 116, 40 }, { 134, 40 }, { 160, 22 }, { 160, 40 } }[n][xy];
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        fontRendererObj.drawString("Arcane Boiler", 8, 7, TEXT);
        fontRendererObj.drawString("Inventory", 26, 143, TEXT);
        if (!formed()) {
            fontRendererObj.drawString("Length to build", 10, 28, 0x303030);
            fontRendererObj.drawString(String.valueOf(size), 145, 28, TEXT);
            int[] miss = c.s.getIntArray("Missing" + size), all = BoilerShape.count(size);
            boolean none = true;
            for (int k = 0; k < miss.length; k++) {
                none &= miss[k] == 0;
                fontRendererObj.drawString(miss[k] == 0 ? all[k] + ", all there" : miss[k] + " of " + all[k] + " missing", 32, 50 + 18 * k,
                    miss[k] == 0 ? 0x1E7A1E : 0x9A1A1A);
            }
            fontRendererObj.drawString(String.format("Makes %,d mB/t", (int) TileArcaneBoiler.STEAM_RATE * (size - 1)), 10, 127, 0x505050);
            return;
        }
        if (tagPage) {
            for (int n = 0; n < TAG.length; n++) {
                fontRendererObj.drawString(TAG[n], 8, 27 + 24 * n, TEXT);
            }
            fontRendererObj.drawString("Names of your team's barrel channels;", 8, 121, 0x606060);
            fontRendererObj.drawString("commas between several.", 8, 131, 0x606060);
            return;
        }
        int st = Math.max(0, Math.min(STATUS.length - 1, i("Status")));
        fontRendererObj.drawString("Fuel", 116, 10, 0x505050);
        fontRendererObj.drawString("Magic", 139, 10, 0x7A2AA0);
        fontRendererObj.drawString(STATUS[st], 106, 62, STATUS_COLOUR[st]);
        fontRendererObj.drawString(String.format("%,d mB/t", (int) c.s.getDouble("Made")), 106, 73, 0x303030);
        fontRendererObj.drawString("Overclock", 8, 89, TEXT);
        fontRendererObj.drawString("Burn only", 8, 111, TEXT);
        if (i("Overclock") > i("Level")) fontRendererObj.drawString("No magic left: running at x" + TileArcaneBoiler.MULT[i("Level")], 8, 130, 0x9A1A1A);
        else fontRendererObj.drawString(String.format("Up to %,d mB/t for %.1f burn ticks/t", i("Rate"), i("Fuel") / 100.0), 8, 130, 0x606060);
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        super.drawScreen(mx, my, partial);
        int gx = mx - guiLeft, gy = my - guiTop;
        String w = EnumChatFormatting.WHITE.toString();
        List<String> tip = null;
        if (main() && gy >= GAUGE_Y && gy < GAUGE_Y + GAUGE_H) {
            if (gx >= 8 && gx < 22) tip = lines(w + "Water", mb(i("Water"), TileArcaneBoiler.WATER_CAP));
            else if (gx >= 27 && gx < 41) tip = lines(w + "Steam", mb(i("Steam"), i("SteamCap")));
            else if (gx >= 46 && gx < 60) tip = lines(w + "Heat", i("Heat") + " of 1,000", EnumChatFormatting.GRAY + "Hotter makes more steam.");
            else if (gx >= 65 && gx < 79) tip = lines(w + "Magical charge", String.format("%,d of %,d", i("Charge"), TileArcaneBoiler.CHARGE_CAP),
                EnumChatFormatting.LIGHT_PURPLE + "Saves " + i("Saving") + "% of the fuel when overclocked", EnumChatFormatting.GRAY + "Ember, shards, wisp essence, blaze powder,",
                EnumChatFormatting.GRAY + "essentia tubes, or an ember receptor on it.");
            else if (gx >= 84 && gx < 98) {
                Fluid f = FluidRegistry.getFluid(c.s.getString("LiquidName"));
                tip = lines(w + "Liquid fuel" + (f != null && i("Liquid") > 0 ? ": " + new FluidStack(f, 1).getLocalizedName() : ""), mb(i("Liquid"), TileArcaneBoiler.LIQUID_CAP));
            }
        } else if (formed() && tagPage) for (int n = 0; n < TAG.length; n++)
            if (gx >= 6 && gx < 204 && gy >= 23 + 24 * n && gy < 41 + 24 * n) {
                tip = new java.util.ArrayList<>(java.util.Arrays.asList(TAG_TIP[n]));
                tip.add(0, w + TAG[n] + "...");
            }
        if (tip != null) drawHoveringText(tip, mx, my, fontRendererObj);
        else widgetTip(mx, my);
    }

    static String mb(int n, int of) {
        return String.format("%,d of %,d mB", n, of);
    }

    // ---- input ------------------------------------------------------------------------------------------------------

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

    /** A fuel dragged from NEI onto the filter. */
    @Override
    public boolean dropped(int mx, int my, ItemStack stack) {
        if (!main() || stack == null) return false;
        for (int n = 0; n < TileArcaneBoiler.FILTERS; n++) {
            int x = guiLeft + 62 + 19 * n, y = guiTop + 106;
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
