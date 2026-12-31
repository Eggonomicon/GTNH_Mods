package com.valier.tweaks.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.gui.GuiTextField;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.adn.EnvoyMenu;
import com.valier.tweaks.adn.GlassMenu;
import com.valier.tweaks.pipe.Fluids;
import com.valier.tweaks.pipe.PipeActionMessage;
import com.valier.tweaks.storage.Essence;

import cpw.mods.fml.common.Loader;

/** 2.25.0: an Arcane Envoy's menu ({@link EnvoyMenu}): its network, its machines, and a page of the recipes it knows. */
public class GuiEnvoy extends ValierScreen {

    private static final int COLS = 9, ROWS = 4, TOP = 60;
    private static final Map<String, Object[]> ICONS_OF = new HashMap<>();
    final EnvoyMenu c;
    private GuiTextField name;
    private String shownNet = "";
    private int first;

    public GuiEnvoy(EnvoyMenu c) {
        super(c);
        this.c = c;
        xSize = 176;
        ySize = 234;
        if (Loader.isModLoaded("NotEnoughItems")) NeiEnvoy.register();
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
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        widgets.clear();
        name = new GuiTextField(fontRendererObj, guiLeft + 54, guiTop + 18, 74, 12);
        name.setMaxStringLength(24);
        name.setText(shownNet = s().getString("Net"));
        Widget go = add(132, 16, 36, 16, b -> join());
        go.text = () -> "Join";
        go.tip = () -> lines(EnumChatFormatting.WHITE + "Join \"" + name.getText() + "\"", "Its recipes are for this network.");
        Widget at = add(8, 34, 160, 12, null);
        at.flat = true;
        at.text = () -> machines().tagCount() == 0 ? "No machine yet" : machines().tagCount() + (machines().tagCount() == 1 ? " machine" : " machines") + (s().getInteger("Far") > 0 ? ", " + s().getInteger("Far") + " by Thread" : "");
        at.colour = () -> machines().tagCount() == 0 ? 0xFFD080 : 0xFFFFFF;
        at.tip = () -> {
            List<String> l = lines(EnumChatFormatting.WHITE + "The machines it hands ingredients to");
            for (int i = 0; i < machines().tagCount(); i++) l.add(" " + machines().getStringTagAt(i));
            l.add(EnumChatFormatting.GRAY + "Those that touch it, and those an Astral Thread ties to it.");
            l.add(EnumChatFormatting.GRAY + "A multiblock: at its controller.");
            return l;
        };
    }

    private NBTTagList machines() {
        return s().getTagList("Machines", 8);
    }

    private void join() {
        ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, GlassMenu.NAME, 0, 0, null, name.getText()));
        name.setFocused(false);
    }

    /** The recipe under the mouse; -1 off the grid. */
    private int cell(int mx, int my) {
        int x = mx - guiLeft - 7, y = my - guiTop - TOP + 1;
        return x < 0 || y < 0 || x >= COLS * 18 || y >= ROWS * 18 ? -1 : first * COLS + y / 18 * COLS + x / 18;
    }

    private NBTTagCompound at(int i) {
        return i < 0 || i >= c.rites.tagCount() ? null : c.rites.getCompoundTagAt(i);
    }

    private static NBTTagCompound makes(NBTTagCompound r) {
        return r.getTagList("Out", 10)
            .getCompoundTagAt(0);
    }

    /** For NEI: what the recipe under the mouse makes. */
    public ItemStack under(int mx, int my) {
        NBTTagCompound r = at(cell(mx, my));
        Object o = r == null ? null : EnvoyMenu.thing(makes(r));
        return o instanceof ItemStack ? (ItemStack) o : o instanceof FluidStack ? Fluids.show((FluidStack) o) : null;
    }

    /** An item, a fluid or an aspect in a 16 x 16 square. */
    static void draw(ValierScreen g, Object o, int x, int y) {
        if (o instanceof ItemStack) {
            g.item((ItemStack) o, x, y);
            return;
        }
        GL11.glDisable(GL11.GL_LIGHTING);
        if (o instanceof FluidStack) TankArt.fluid((FluidStack) o, x, y, x + 16, y + 16, 16, false, 0);
        else if (o instanceof String) TankArt.aspect(ICONS_OF.computeIfAbsent((String) o, Essence::aspectIcon), x, y, x + 16, y + 16, false, 0);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mx, int my) {
        first = Math.max(0, Math.min(first, (c.rites.tagCount() + COLS - 1) / COLS - ROWS));
        GL11.glColor4f(1, 1, 1, 1);
        panel(guiLeft, guiTop, xSize, ySize);
        int hover = cell(mx, my), x0 = guiLeft + 8, y0 = guiTop + TOP;
        for (int i = 0; i < ROWS * COLS; i++) slot(x0 + i % COLS * 18, y0 + i / COLS * 18, first * COLS + i == hover, false);
        for (int i = 0; i < ROWS * COLS; i++) {
            NBTTagCompound r = at(first * COLS + i);
            if (r != null) draw(this, EnvoyMenu.thing(makes(r)), x0 + i % COLS * 18, y0 + i / COLS * 18);
        }
        drawSlots();
        drawWidgets(mx, my);
        name.drawTextBox();
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        fontRendererObj.drawString("Arcane Envoy", 8, 6, TEXT);
        fontRendererObj.drawString("Network", 8, 20, TEXT);
        int n = c.rites.tagCount();
        fontRendererObj.drawString(n == 0 ? "No recipe yet: use NEI's + button" : n + (n == 1 ? " recipe" : " recipes")
            + (n > ROWS * COLS ? " (wheel: more)" : ""), 8, 48, TEXT);
        String said = s().getString("Said");
        boolean on = s().getBoolean("On");
        fontRendererObj.drawString(fit(!said.isEmpty() ? said : on ? "Shift + right-click: forget" : "No Astral Loom on this network yet.", 160), 8, 138, !said.isEmpty() || !on ? 0x9A4A1A : 0x505050);
    }

    private static void list(List<String> tip, String head, NBTTagList l) {
        if (l.tagCount() == 0) return;
        tip.add(EnumChatFormatting.WHITE + head);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound k = l.getCompoundTagAt(i);
            tip.add(EnumChatFormatting.GRAY + String.format(" %,d%s %s", k.getLong("N"), k.hasKey("Fluid") ? " mB" : "", EnvoyMenu.title(k)));
        }
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        super.drawScreen(mx, my, partial);
        if (widgetTip(mx, my)) return;
        ItemStack held = mc.thePlayer.inventory.getItemStack();
        int at = cell(mx, my);
        NBTTagCompound r = at(at);
        if (held != null || r == null) {
            if (at >= 0 && EnvoyMenu.pattern(held)) drawHoveringText(lines(EnumChatFormatting.WHITE + "Click: learn the recipe of this ME pattern", EnumChatFormatting.GRAY + "The pattern stays yours."), mx, my, fontRendererObj);
            return;
        }
        List<String> tip = new ArrayList<>();
        list(tip, "Makes", r.getTagList("Out", 10));
        list(tip, "Of", r.getTagList("In", 10));
        if (r.hasKey("Ores")) tip.add((r.getBoolean("Any") ? EnumChatFormatting.AQUA + "Others of the same kind are taken when these run out." : EnumChatFormatting.GRAY + "Takes only these.") + EnumChatFormatting.DARK_GRAY + " Click: " + (r.getBoolean("Any") ? "only these." : "others of the same kind too."));
        if (r.getByte("Circuit") > 0) tip.add(EnumChatFormatting.WHITE + "Circuit " + r.getByte("Circuit") + EnumChatFormatting.GRAY + " (it sets the machine to it)");
        NBTTagList tools = r.getTagList("Tools", 10);
        for (int i = 0; i < tools.tagCount(); i++) tip.add(EnumChatFormatting.GOLD + (r.hasKey("Grid") ? "Tool, from the network: " : "Put into the machine yourself: ") + EnvoyMenu.title(tools.getCompoundTagAt(i)));
        tip.add(EnumChatFormatting.DARK_GRAY + (r.getBoolean("Arcane") ? "Made by the Envoy itself; essentia stands in for vis" : r.hasKey("Grid") ? "Made by the Envoy itself, as in a crafting table" : "Made by its machines") + ". Shift + right-click: forget.");
        drawHoveringText(tip, mx, my, fontRendererObj);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        name.mouseClicked(mx, my, button);
        int at = cell(mx, my);
        if (at >= 0) {
            if (mc.thePlayer.inventory.getItemStack() != null) send(EnvoyMenu.READ, 0, 0);
            else if (button == 0 && at(at) != null && at(at).hasKey("Ores")) send(EnvoyMenu.ANY, at, c.shown);
            else if (button == 1 && shift() && at(at) != null) send(EnvoyMenu.FORGET, at, c.shown);
            return;
        }
        super.mouseClicked(mx, my, button);
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int d = wheel();
        if (d != 0 && cell(mouseX(), mouseY()) >= 0) first -= d;
    }

    @Override
    protected void keyTyped(char ch, int key) {
        if (!name.isFocused()) {
            super.keyTyped(ch, key);
            return;
        }
        if (key == Keyboard.KEY_ESCAPE) name.setFocused(false);
        else if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) join();
        else name.textboxKeyTyped(ch, key);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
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
