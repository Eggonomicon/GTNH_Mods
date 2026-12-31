package com.valier.tweaks.client;

import net.minecraft.client.gui.GuiTextField;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.adn.AdnMenu;
import com.valier.tweaks.adn.BlockAdn;
import com.valier.tweaks.adn.GlassMenu;
import com.valier.tweaks.adn.TileVault;
import com.valier.tweaks.pipe.PipeActionMessage;

/** 2.25.0: the menu of an Astral Loom or a Folio Vault ({@link AdnMenu}). */
public class GuiAdn extends ValierScreen {

    final AdnMenu c;
    GuiTextField name;
    private String shownNet = "";

    public GuiAdn(AdnMenu c) {
        super(c);
        this.c = c;
        xSize = 176;
        ySize = c.kind == BlockAdn.VAULT ? 224 : c.kind == BlockAdn.BRIDGE ? 212 : 210;
    }

    private NBTTagCompound s() {
        return c.state;
    }

    @Override
    void send(int action, int a, int b) {
        ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, action, a, b, null, null));
    }

    private void join() {
        ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, GlassMenu.NAME, 0, 0, null, name.getText()));
        name.setFocused(false);
    }

    @Override
    public void initGui() {
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        widgets.clear();
        name = new GuiTextField(fontRendererObj, guiLeft + 54, guiTop + 18, 74, 12);
        name.setMaxStringLength(24);
        name.setText(s().getString("Net"));
        shownNet = s().getString("Net");
        Widget go = add(132, 16, 36, 16, b -> join());
        go.text = () -> "Join";
        go.tip = () -> lines(EnumChatFormatting.WHITE + "Join \"" + name.getText() + "\"", "Your team's blocks with one network name", "share their folios, in any dimension.");
        if (c.kind == BlockAdn.BRIDGE) {
            for (int i = 0; i < SWITCHES.length; i++) {
                int k = i;
                Widget w = add(8, 70 + 18 * i, 160, 16, b -> send(AdnMenu.SWITCH, 1 << k, 0));
                w.text = () -> SWITCHES[k][0] + ": " + (does(k) ? "on" : "off");
                w.colour = () -> does(k) ? 0x90FFB0 : 0xFF9090;
                w.tip = () -> lines(EnumChatFormatting.WHITE + SWITCHES[k][0], SWITCHES[k][1], SWITCHES[k][2], EnumChatFormatting.GRAY + (does(k) ? "Click: switch it off." : "Click: switch it on."));
            }
            for (int i = 0; i < 2; i++) {
                int by = i == 0 ? -1 : 1;
                Widget w = add(i == 0 ? 100 : 152, 146, 16, 16, b -> send(AdnMenu.PRIORITY, shift() ? by * 10 : by, 0));
                w.text = () -> by < 0 ? "-" : "+";
                w.tip = () -> lines(EnumChatFormatting.WHITE + "Priority among the ME network's storages", "Higher: the ME network fills this network first", "and takes from it last.", EnumChatFormatting.GRAY + "Shift: by 10.");
            }
            return;
        }
        if (c.kind != BlockAdn.VAULT) {
            Widget every = add(120, 104, 48, 16, b -> send(AdnMenu.EVERY, 0, 0));
            every.visible = () -> s().getBoolean("Mine");
            every.text = () -> s().getBoolean("Every") ? "All in" : "Chosen";
            every.colour = () -> s().getBoolean("Every") ? 0x90FFB0 : 0xFFFFFF;
            every.tip = () -> s().getBoolean("Every") ? lines(EnumChatFormatting.WHITE + "All your team's channels are in", "New ones join by themselves.", EnumChatFormatting.GRAY + "Click: only those you choose.")
                : lines(EnumChatFormatting.WHITE + "Only the channels you choose are in", EnumChatFormatting.GRAY + "Click: all of your team's.");
            for (int i = 0; i < ROWS; i++) {
                int k = i;
                Widget row = add(8, 122 + 11 * i, 160, 11, b -> {
                    if (!s().getBoolean("Every") && channel(k) != null)
                        ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, AdnMenu.CHANNEL, 0, 0, null, channel(k).getString("Id")));
                });
                row.flat = true;
                row.visible = () -> channel(k) != null;
                row.text = () -> channel(k) == null ? "" : fontRendererObj.trimStringToWidth((channel(k).getBoolean("In") ? "\u00bb " : "") + channel(k).getString("Name") + ": " + channel(k).getString("Holds"), 154);
                row.colour = () -> channel(k) != null && channel(k).getBoolean("In") ? 0x90FFB0 : 0xFFFFFF;
                row.tip = () -> {
                    NBTTagCompound r = channel(k);
                    if (r == null) return null;
                    char kind = r.getString("Id")
                        .charAt(0);
                    return lines(EnumChatFormatting.WHITE + r.getString("Name"), (kind == '0' ? "Barrels" : kind == '1' ? "Fluid barrels" : "Essentia barrels") + ": " + r.getInteger("Barrels"), "Holds: " + r.getString("Holds"),
                        EnumChatFormatting.GRAY + (r.getBoolean("In") ? "In the network." + (s().getBoolean("Every") ? "" : " Click to take it out.") : "Click to bring it into the network."));
                };
            }
            return;
        }
        for (int i = 0; i < TileVault.SIZE; i++) {
            int k = i;
            Widget full = add(28 + i % 2 * 84, 48 + i / 2 * 22, 52, 18, b -> {
                if (shift()) send(AdnMenu.EMPTY, k, 0);
            });
            full.flat = true;
            full.visible = () -> socket(k).hasKey("Most") || socket(k).getBoolean("Shut");
            full.text = () -> socket(k).getBoolean("Shut") ? "Shut" : number(socket(k).getLong("Items"));
            full.colour = () -> socket(k).getBoolean("Shut") ? 0xFF7070 : socket(k).getLong("Items") >= socket(k).getLong("Most") ? 0xFFB040 : 0xFFFFFF;
            full.tip = () -> socket(k).getBoolean("Shut")
                ? lines(EnumChatFormatting.RED + "This folio is shut here", "It is open in another Vault, or its", "contents can't be read (see the server log).")
                : lines(EnumChatFormatting.WHITE + String.format("%,d items", socket(k).getLong("Items")), String.format("of %,d", socket(k).getLong("Most")),
                    String.format("%,d mB of fluid, %,d essentia", socket(k).getLong("Fluid"), socket(k).getLong("Essentia")),
                    String.format("%,d of %,d kinds", socket(k).getInteger("Kinds"), socket(k).getInteger("KindsMost")),
                    EnumChatFormatting.GRAY + "Shift-click: empty it into the others.");
        }
    }

    private static final String[][] SWITCHES = { { "ME sees this network", "The ME network counts, takes and fills", "what this network holds itself." },
        { "This network sees ME", "What the ME network holds counts here", "and is taken last. It gets what no folio has room for." },
        { "ME orders from Envoys", "Your Envoys' recipes stand in the ME", "network as if they were ME patterns." },
        { "Orders from ME patterns", "What only the ME network can make can be", "ordered in the Scrying Glass and kept in stock." } };

    private boolean does(int i) {
        return (bridge().getInteger("Does") & 1 << i) != 0;
    }

    private NBTTagCompound bridge() {
        return s().getCompoundTag("Bridge");
    }

    private static final int ROWS = 7;
    private int first;

    private NBTTagCompound channel(int row) {
        net.minecraft.nbt.NBTTagList l = s().getTagList("Channels", 10);
        return first + row < l.tagCount() ? l.getCompoundTagAt(first + row) : null;
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int dir = wheel();
        if (dir != 0 && c.kind == BlockAdn.LOOM) first = Math.max(0, Math.min(first - dir, s().getTagList("Channels", 10)
            .tagCount() - ROWS));
    }

    private NBTTagCompound socket(int i) {
        return s().getTagList("Sockets", 10)
            .getCompoundTagAt(i);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mx, int my) {
        GL11.glColor4f(1, 1, 1, 1);
        panel(guiLeft, guiTop, xSize, ySize);
        drawSlots();
        drawWidgets(mx, my);
        name.drawTextBox();
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        NBTTagCompound s = s();
        fontRendererObj.drawString(c.kind == BlockAdn.VAULT ? "Folio Vault" : c.kind == BlockAdn.BRIDGE ? "Astral Bridge" : "Astral Loom", 8, 6, TEXT);
        fontRendererObj.drawString("Network", 8, 20, TEXT);
        boolean on = s.getBoolean("On");
        if (c.kind == BlockAdn.VAULT) {
            fontRendererObj.drawString(on ? String.format("%s items, %,d kinds in all", number(s.getLong("Items")), s.getInteger("Kinds"))
                : "No Astral Loom on this network yet.", 8, 36, on ? 0x2E5D8A : 0x9A4A1A);
            return;
        }
        if (c.kind == BlockAdn.BRIDGE) {
            NBTTagCompound b = bridge();
            String no = on ? b.getString("State") : "No Astral Loom on this network yet.";
            if (!no.isEmpty()) fontRendererObj.drawSplitString(no, 8, 38, 160, 0x9A4A1A);
            else {
                fontRendererObj.drawString(String.format("From ME: %,d items, %,d fluids", b.getInteger("Kinds0"), b.getInteger("Kinds1")), 8, 37, 0x2E5D8A);
                fontRendererObj.drawString(String.format("%,d aspects, %,d things it can make", b.getInteger("Kinds2"), b.getInteger("Can")), 8, 47, 0x303030);
                fontRendererObj.drawString(String.format("To ME: %,d recipes", b.getInteger("Offers")), 8, 57, 0x303030);
            }
            fontRendererObj.drawString("ME priority", 8, 150, TEXT);
            String p = Integer.toString(b.getInteger("Priority"));
            fontRendererObj.drawString(p, 134 - fontRendererObj.getStringWidth(p) / 2, 150, 0x303030);
            fontRendererObj.drawSplitString(b.getBoolean("Bus") ? "An ME Storage Bus on the Loom shows ME this network already: it is not counted twice." : "No channel needed. A barrel in both networks counts twice in ME.", 8, 168, 160, b.getBoolean("Bus") ? 0x9A4A1A : 0x707070);
            return;
        }
        if (on && !s.getBoolean("Mine")) {
            fontRendererObj.drawString("This network has its Loom already, at", 8, 38, 0x9A4A1A);
            fontRendererObj.drawString(fontRendererObj.trimStringToWidth(s.getString("Loom"), 160), 8, 48, 0x9A4A1A);
            fontRendererObj.drawString("Give this one another name.", 8, 58, 0x9A4A1A);
            return;
        }
        if (!on) {
            fontRendererObj.drawString("Joining its network..", 8, 38, 0x2E5D8A);
            return;
        }
        fontRendererObj.drawString(String.format("Items: %s of %s", number(s.getLong("Items")), number(s.getLong("Most"))), 8, 37, 0x303030);
        fontRendererObj.drawString(String.format("Fluids: %s of %s mB", number(s.getLong("Fluid")), number(s.getLong("FluidMost"))), 8, 48, 0x303030);
        fontRendererObj.drawString(String.format("Essentia: %s of %s", number(s.getLong("Essentia")), number(s.getLong("EssentiaMost"))), 8, 59, 0x303030);
        fontRendererObj.drawString(String.format("Kinds: %,d of %,d", s.getInteger("Kinds"), s.getInteger("KindsMost")), 8, 70, 0x303030);
        fontRendererObj.drawString(String.format("%,d folios in %,d Vaults", s.getInteger("Folios"), s.getInteger("Vaults")), 8, 81, 0x303030);
        fontRendererObj.drawString("Barrel channels", 8, 100, TEXT);
        fontRendererObj.drawString(String.format("%,d barrel stores in it", s.getInteger("Barrels")), 8, 110, 0x505050);
        if (s.getTagList("Channels", 10)
            .tagCount() == 0) fontRendererObj.drawSplitString("Link barrels to a channel in their own menu, or put a Barrel Controller against the Loom.", 8, 126, 160, 0x707070);
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        super.drawScreen(mx, my, partial);
        widgetTip(mx, my);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        name.updateCursorCounter();
        String net = s().getString("Net");
        if (!net.equals(shownNet) && !name.isFocused()) name.setText(shownNet = net);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        name.mouseClicked(mx, my, button);
        super.mouseClicked(mx, my, button);
    }

    @Override
    protected void keyTyped(char ch, int key) {
        if (!name.isFocused()) {
            super.keyTyped(ch, key);
            return;
        }
        if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) join();
        else if (key == Keyboard.KEY_ESCAPE) name.setFocused(false);
        else name.textboxKeyTyped(ch, key);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        super.onGuiClosed();
    }
}
