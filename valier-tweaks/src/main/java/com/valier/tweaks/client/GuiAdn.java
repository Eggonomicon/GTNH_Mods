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
        ySize = c.kind == BlockAdn.VAULT ? 224 : 124;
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
        if (c.kind != BlockAdn.VAULT) return;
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
                    String.format("%,d of %,d kinds", socket(k).getInteger("Kinds"), socket(k).getInteger("KindsMost")),
                    EnumChatFormatting.GRAY + "Shift-click: empty it into the others.");
        }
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
        fontRendererObj.drawString(c.kind == BlockAdn.VAULT ? "Folio Vault" : "Astral Loom", 8, 6, TEXT);
        fontRendererObj.drawString("Network", 8, 20, TEXT);
        boolean on = s.getBoolean("On");
        if (c.kind == BlockAdn.VAULT) {
            fontRendererObj.drawString(on ? String.format("%s items, %,d kinds in all", number(s.getLong("Items")), s.getInteger("Kinds"))
                : "No Astral Loom on this network yet.", 8, 36, on ? 0x2E5D8A : 0x9A4A1A);
            return;
        }
        if (on && !s.getBoolean("Mine")) {
            fontRendererObj.drawString("This network has its Loom already, at", 8, 38, 0x9A4A1A);
            fontRendererObj.drawString(fontRendererObj.trimStringToWidth(s.getString("Loom"), 160), 8, 48, 0x9A4A1A);
            fontRendererObj.drawString("Give this one another name.", 8, 58, 0x9A4A1A);
            return;
        }
        fontRendererObj.drawString(on ? "It holds this network together." : "Joining its network..", 8, 38, 0x2E5D8A);
        fontRendererObj.drawString(String.format("Items: %s of %s", number(s.getLong("Items")), number(s.getLong("Most"))), 8, 52, 0x303030);
        fontRendererObj.drawString(String.format("Kinds: %,d of %,d", s.getInteger("Kinds"), s.getInteger("KindsMost")), 8, 63, 0x303030);
        fontRendererObj.drawString(String.format("%,d folios in %,d Vaults", s.getInteger("Folios"), s.getInteger("Vaults")), 8, 74, 0x303030);
        fontRendererObj.drawString("Pipes, hoppers and an ME", 8, 90, 0x707070);
        fontRendererObj.drawString("Storage Bus reach everything.", 8, 100, 0x707070);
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
