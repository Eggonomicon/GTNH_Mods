package com.valier.tweaks.client;

import java.util.List;

import net.minecraft.client.gui.GuiTextField;
import net.minecraft.inventory.Container;
import net.minecraft.util.EnumChatFormatting;

import org.lwjgl.input.Keyboard;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeActionMessage;
import com.valier.tweaks.storage.BarrelChannels;
import com.valier.tweaks.storage.BarrelMenu;

/**
 * 2.17.0: what an item barrel's menu ({@link GuiBarrel}) and a fluid or essentia barrel's ({@link GuiTankBarrel}) share:
 * the channel (type a name or click one of your team's, then Link; Unlink takes it off).
 */
abstract class GuiLinkedBarrel extends ValierScreen {

    GuiTextField name;
    private String filled = "";
    /** 2.32.4: the name the square put in the field ("": none, or the player typed since). */
    private String made = "";
    private int drops;

    GuiLinkedBarrel(Container c) {
        super(c);
        xSize = 176;
        ySize = 222;
    }

    /** From the menu: its channel ("": not linked), how many barrels share it, its team's {name, what, barrels}, a note. */
    abstract String channel();

    abstract int barrels();

    abstract List<String[]> channels();

    abstract String note();

    /** The name field, Link and the team's channels (a widget each); the screen's initGui calls it. */
    void addChannel() {
        String typed = name == null ? null : name.getText(); // the window was resized: keep what was typed
        name = new GuiTextField(fontRendererObj, guiLeft + 9, guiTop + 85, 108, 12);
        name.setMaxStringLength(BarrelChannels.MAX_NAME);
        if (typed != null) name.setText(typed);
        else name.setText(channel());
        Widget link = add(122, 83, 46, 16, b -> {
            if (linkedToTyped()) send(BarrelMenu.UNLINK, 0, 0);
            else sendText(BarrelMenu.LINK, name.getText());
        });
        link.text = () -> linkedToTyped() ? "Unlink" : "Link";
        link.tip = () -> linkedToTyped()
            ? lines(EnumChatFormatting.WHITE + "Unlink", "It keeps what the channel's other", "barrels can't hold.")
            : lines(EnumChatFormatting.WHITE + "Link to \"" + name.getText() + "\"", "Every barrel on a channel shares one",
                "store: take some out anywhere, it's gone", "from all. Only your team's barrels.");
        for (int i = 0; i < 3; i++) {
            int k = i;
            Widget row = add(8, 102 + 10 * i, 160, 10, b -> {
                if (k < channels().size()) name.setText(channels().get(k)[0]);
            });
            row.flat = true;
            row.visible = () -> k < channels().size();
            row.text = () -> k < channels().size() ? trim(channels().get(k)[0] + ": " + channels().get(k)[1]) : "";
            row.colour = () -> k < channels().size() && channels().get(k)[0].equalsIgnoreCase(channel()) ? 0xE6A0FF : 0xFFFFFF;
            row.tip = () -> k < channels().size() ? lines(EnumChatFormatting.WHITE + channels().get(k)[0], channels().get(k)[1],
                channels().get(k)[2] + (channels().get(k)[2].equals("1") ? " barrel" : " barrels"), EnumChatFormatting.GRAY + "Click to pick it.") : null;
        }
        Keyboard.enableRepeatEvents(true);
    }

    /** What the barrel holds ("": nothing), and what that item would put in it. */
    abstract String held();

    abstract String held(net.minecraft.item.ItemStack s);

    boolean overSquare(int mx, int my) {
        return mx >= guiLeft + 7 && mx < guiLeft + 25 && my >= guiTop + 17 && my < guiTop + 35;
    }

    /** The field gets that thing's name as a channel name. By a drop only if nobody typed there and it isn't linked yet. */
    void nameAfter(String what, boolean always) {
        String tag = BarrelChannels.tag(what), now = name.getText()
            .trim();
        if (tag.isEmpty() || !always && (!channel().isEmpty() || !now.isEmpty() && !now.equals(made))) return;
        name.setText(made = tag);
    }

    /** 2.32.4: a click on the square: what is on the mouse goes in and names the channel; an empty hand only names it. */
    private void square(int button) {
        net.minecraft.item.ItemStack s = mc.thePlayer.inventory.getItemStack();
        String in = held();
        if (s == null) {
            nameAfter(in, true);
            return;
        }
        nameAfter(in.isEmpty() ? held(s) : in, false);
        send(BarrelMenu.DROP, button == 1 ? 1 : 0, 0);
    }

    /** Dragged from NEI: only the name. */
    @Override
    public boolean dropped(int mx, int my, net.minecraft.item.ItemStack stack) {
        if (stack == null || !overSquare(mx, my)) return super.dropped(mx, my, stack);
        if (mc.thePlayer.inventory.getItemStack() != null) return false; // NEI asks for what is on the mouse too: that is the square's
        drops++;
        nameAfter(held(stack), true);
        stack.stackSize = 0; // so NEI lets go of it
        return true;
    }

    /** What the square says under the mouse. */
    List<String> squareTip(String first, String second, String with) {
        return lines(EnumChatFormatting.WHITE + first, second, EnumChatFormatting.GRAY + "Click with " + with + ": it goes in, and its",
            EnumChatFormatting.GRAY + "name becomes the channel's, like Iron_Dust.", EnumChatFormatting.GRAY + "Empty hand, or dragged from NEI: only the name.",
            EnumChatFormatting.GRAY + "Then press Link.");
    }

    boolean linkedToTyped() {
        return !channel().isEmpty() && channel().equalsIgnoreCase(name.getText()
            .trim());
    }

    String trim(String s) {
        return fit(s, 156);
    }

    String trimTo(String s, int w) {
        return fit(s, w);
    }

    @Override
    void send(int action, int a, int b) {
        ValierTweaks.NET.sendToServer(new PipeActionMessage(inventorySlots.windowId, action, a, b, null, null));
    }

    void sendText(int action, String text) {
        ValierTweaks.NET.sendToServer(new PipeActionMessage(inventorySlots.windowId, action, 0, 0, null, text));
    }

    /** The channel's line, and under the list the note, or that there are no channels yet. */
    void drawChannel() {
        // 2.32.3: a long name ran out of the menu. "Channel" goes first (the field below shows what it is), then the name's end;
        // how many barrels share it always shows
        String many = " (" + barrels() + (barrels() == 1 ? " barrel)" : " barrels)"), all = "Channel: " + channel() + many;
        write(channel().isEmpty() ? "Channel: not linked"
            : fontRendererObj.getStringWidth(all) <= 160 ? all : fit(channel(), 160 - fontRendererObj.getStringWidth(many)) + many, 8, 73, TEXT);
        if (!note().isEmpty()) write(trimTo(note(), 160), 8, 132, 0x9A1A1A);
        else if (channels().isEmpty()) write("Your team has no channels yet.", 8, 104, 0x707070);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        name.mouseClicked(mx, my, button);
        int was = drops;
        super.mouseClicked(mx, my, button); // NEI first: it lets go of what it drags by this same click
        if (was == drops && overSquare(mx, my) && button < 2) square(button);
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int dir = wheel();
        if (dir != 0) wheelWidgets(mouseX(), mouseY(), dir);
    }

    @Override
    protected void keyTyped(char ch, int key) {
        if (name.isFocused()) {
            if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
                if (!linkedToTyped()) sendText(BarrelMenu.LINK, name.getText());
                name.setFocused(false);
                return;
            }
            if (key == Keyboard.KEY_ESCAPE) {
                name.setFocused(false);
                return;
            }
            name.textboxKeyTyped(ch, key);
            return;
        }
        super.keyTyped(ch, key);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        name.updateCursorCounter();
        if (!channel().equals(filled)) { // the server says what it is on after the menu opened
            filled = channel();
            if (!filled.isEmpty() && !name.isFocused()) name.setText(filled);
        }
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        super.onGuiClosed();
    }
}
