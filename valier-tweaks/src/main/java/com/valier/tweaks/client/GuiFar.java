package com.valier.tweaks.client;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.adn.AdnMessage;
import com.valier.tweaks.adn.FarMenu;
import com.valier.tweaks.pipe.PipeActionMessage;

/** 2.26.0: a Far Glass's magnet and refill ({@link FarMenu}). */
public class GuiFar extends ValierScreen {

    private static final String[][] MAGNET = { { "Magnet: off", "Nothing is picked up from afar.", "" }, { "Magnet: network, then bag", "What lies within 16 blocks goes into the network,", "and into your bag when it has no room there." },
        { "Magnet: network only", "What lies within 16 blocks goes into the network.", "What has no room there stays where it is." }, { "Magnet: bag only", "What lies within 16 blocks goes into your bag.", "" } };

    private final FarMenu c;

    public GuiFar(FarMenu c) {
        super(c);
        this.c = c;
        xSize = 176;
        ySize = 204;
    }

    @Override
    void send(int action, int a, int b) {
        ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, action, a, b, null, null));
    }

    private int magnet() {
        return c.state.getInteger("Magnet") & 3;
    }

    private void set(int magnet, boolean except, boolean refill) {
        send(FarMenu.SET, magnet & 3, (except ? 1 : 0) | (refill ? 2 : 0));
    }

    @Override
    public void initGui() {
        super.initGui();
        widgets.clear();
        Widget look = add(118, 4, 50, 14, b -> ValierTweaks.NET.sendToServer(new AdnMessage.Open(AdnMessage.Open.GLASS)));
        look.text = () -> "Network";
        look.tip = () -> lines(EnumChatFormatting.WHITE + "Look into the network");
        Widget how = add(8, 34, 160, 16, b -> set(magnet() + (b == 1 ? 3 : 1), c.state.getBoolean("Except"), c.state.getBoolean("Refill")));
        how.text = () -> MAGNET[magnet()][0];
        how.colour = () -> magnet() == 0 ? 0xFF9090 : 0x90FFB0;
        how.tip = () -> lines(EnumChatFormatting.WHITE + MAGNET[magnet()][0], MAGNET[magnet()][1], magnet() == 0 ? "" : MAGNET[magnet()][2] + " Experience comes to you too.", EnumChatFormatting.GRAY + "Sneak, and it rests.",
            EnumChatFormatting.GRAY + "Click: the next. Right-click: the one before.");
        Widget but = add(90, 54, 78, 14, b -> set(magnet(), !c.state.getBoolean("Except"), c.state.getBoolean("Refill")));
        but.text = () -> c.state.getBoolean("Except") ? "All but these" : "Only these";
        but.tip = () -> lines(EnumChatFormatting.WHITE + (c.state.getBoolean("Except") ? "Everything but what is shown below" : "Only what is shown below"), EnumChatFormatting.GRAY + "Nothing shown: everything.");
        for (int i = 0; i < 9; i++) {
            int k = i;
            Widget w = add(8 + 18 * i, 71, 18, 18, b -> send(FarMenu.FILTER, k, 0));
            w.flat = true;
            w.tip = () -> {
                ItemStack s = shown(k);
                return lines(EnumChatFormatting.WHITE + (s == null ? "Empty" : s.getDisplayName()), EnumChatFormatting.GRAY + "Click with an item to show it; it is not used up.", EnumChatFormatting.GRAY + "An empty hand clears the place.");
            };
        }
        Widget fill = add(8, 94, 160, 16, b -> set(magnet(), c.state.getBoolean("Except"), !c.state.getBoolean("Refill")));
        fill.text = () -> "Fill up my hand: " + (c.state.getBoolean("Refill") ? "on" : "off");
        fill.colour = () -> c.state.getBoolean("Refill") ? 0x90FFB0 : 0xFF9090;
        fill.tip = () -> lines(EnumChatFormatting.WHITE + "Fill up the stack in my hand", "When you set a block or eat, the stack in your hand", "is made full again from the network.");
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        super.drawScreen(mx, my, partial);
        widgetTip(mx, my);
    }

    private ItemStack shown(int i) {
        NBTTagCompound t = c.state.getTagList("Filter", 10)
            .getCompoundTagAt(i);
        return t.hasNoTags() ? null : ItemStack.loadItemStackFromNBT(t);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mx, int my) {
        GL11.glColor4f(1, 1, 1, 1);
        panel(guiLeft, guiTop, xSize, ySize);
        drawSlots();
        drawWidgets(mx, my);
        for (int i = 0; i < 9; i++) {
            slot(guiLeft + 9 + 18 * i, guiTop + 72, false, true);
            ItemStack s = shown(i);
            if (s != null) item(s, guiLeft + 9 + 18 * i, guiTop + 72);
        }
        GL11.glDisable(GL11.GL_LIGHTING);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        fontRendererObj.drawString("Far Glass", 8, 7, TEXT);
        boolean on = c.state.getBoolean("On");
        fontRendererObj.drawString(on ? "Network: " + c.state.getString("Net") : "No Astral Loom on network " + c.state.getString("Net"), 8, 22, on ? 0x2E5D8A : 0x9A4A1A);
        fontRendererObj.drawString("Magnet takes", 8, 58, TEXT);
        fontRendererObj.drawString("Inventory", 8, 112, TEXT);
    }
}
