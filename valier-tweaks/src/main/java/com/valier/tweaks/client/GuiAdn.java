package com.valier.tweaks.client;

import net.minecraft.client.gui.GuiTextField;
import net.minecraft.item.ItemStack;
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
    /** A Sentinel's amount and signal, else null. */
    private GuiTextField level, signal;
    private long shownLevel = -1;
    private String shownSignal;
    private String shownNet = "";

    public GuiAdn(AdnMenu c) {
        super(c);
        this.c = c;
        xSize = 176;
        ySize = c.kind == BlockAdn.VAULT || c.kind == BlockAdn.SENTINEL || c.kind == BlockAdn.GATE || c.kind == BlockAdn.LARDER ? 224 : c.kind == BlockAdn.BRIDGE ? 212 : 210;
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
        if (c.kind == BlockAdn.SENTINEL) {
            sentinel();
            return;
        }
        if (c.kind == BlockAdn.GATE) {
            gate();
            return;
        }
        if (c.kind == BlockAdn.LARDER) {
            larder();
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
        for (int i = 0; i < 2; i++) {
            int by = i == 0 ? -1 : 1;
            Widget w = add(i == 0 ? 118 : 156, 3, 12, 12, b -> send(AdnMenu.PRIORITY, shift() ? by * 10 : by, 0));
            w.text = () -> by < 0 ? "-" : "+";
            w.tip = () -> lines(EnumChatFormatting.WHITE + "This Vault's priority: " + s().getInteger("Priority"), "What comes in goes to the Vaults with the highest", "first; things are taken from the lowest first.", EnumChatFormatting.GRAY + "Shift: by 10.");
        }
        for (int i = 0; i < TileVault.SIZE; i++) {
            int k = i;
            Widget full = add(28 + i % 2 * 84, 48 + i / 2 * 22, 52, 18, b -> {
                if (shift()) send(AdnMenu.EMPTY, k, 0);
                else if (socket(k).hasKey("Most")) send(AdnMenu.SEAL, k, 0);
            });
            full.flat = true;
            full.visible = () -> socket(k).hasKey("Most") || socket(k).getBoolean("Shut");
            full.text = () -> socket(k).getBoolean("Shut") ? "Shut" : number(socket(k).getLong("Items"));
            full.colour = () -> socket(k).getBoolean("Shut") ? 0xFF7070 : socket(k).getBoolean("Sealed") ? 0x80F0FF : socket(k).getLong("Items") >= socket(k).getLong("Most") ? 0xFFB040 : 0xFFFFFF;
            full.tip = () -> socket(k).getBoolean("Shut")
                ? lines(EnumChatFormatting.RED + "This folio is shut here", "It is open in another Vault, or its", "contents can't be read (see the server log).")
                : lines(EnumChatFormatting.WHITE + String.format("%,d items", socket(k).getLong("Items")), String.format("of %,d", socket(k).getLong("Most")),
                    String.format("%,d mB of fluid, %,d essentia", socket(k).getLong("Fluid"), socket(k).getLong("Essentia")),
                    String.format("%,d of %,d kinds", socket(k).getInteger("Kinds"), socket(k).getInteger("KindsMost")),
                    socket(k).getBoolean("Sealed") ? EnumChatFormatting.AQUA + "Sealed: takes only the kinds it holds, and keeps their places." : EnumChatFormatting.GRAY + "Takes anything.",
                    EnumChatFormatting.GRAY + (socket(k).getBoolean("Sealed") ? "Click: let it take anything again." : "Click: seal it, so it takes only the kinds it holds now."), EnumChatFormatting.GRAY + "Shift-click: empty it into the others.");
        }
    }

    // ---- the Sentinel ------------------------------------------------------------------------------------------------------

    private static final String[][] MODES = { { "Signal at so many or more", "Redstone while the network has the amount", "above, or more." },
        { "Signal below so many", "Redstone while the network has fewer", "than the amount above." }, { "Signal while it is made", "Redstone while a job makes it.", "With no thing chosen: while anything is made." },
        { "Order on a signal", "Each time redstone comes on, so many", "are made by the network's Envoys." }, { "Send a signal", "Redstone here comes out of every Sentinel of the", "network that listens to the same name, anywhere." },
        { "Listen for a signal", "Gives redstone while a Sentinel sends", "a signal of this name." } };

    private NBTTagCompound sentinelState() {
        return s().getCompoundTag("Sentinel");
    }

    private int mode() {
        return Math.max(0, Math.min(MODES.length - 1, sentinelState().getInteger("Mode")));
    }

    private Object thing;
    private NBTTagCompound thingFrom;

    private Object thing() {
        NBTTagCompound k = sentinelState().getCompoundTag("Key");
        if (thingFrom != k && !k.equals(thingFrom)) thing = com.valier.tweaks.adn.EnvoyMenu.thing(k);
        thingFrom = k;
        return thing;
    }

    private void sentinel() {
        Widget what = add(8, 36, 18, 18, b -> send(AdnMenu.THING, 0, shift() ? 1 : 0));
        what.flat = true;
        what.tip = () -> lines(EnumChatFormatting.WHITE + (thing() == null ? "What it watches" : com.valier.tweaks.adn.EnvoyMenu.title(sentinelState().getCompoundTag("Key"))),
            EnumChatFormatting.GRAY + "Click with the thing in the hand.", EnumChatFormatting.GRAY + "A full bucket, cell or phial: the fluid or essentia in it", EnumChatFormatting.GRAY + "(Shift: the bucket itself). An empty hand: nothing.");
        level = new GuiTextField(fontRendererObj, guiLeft + 56, guiTop + 61, 70, 12);
        level.setMaxStringLength(14);
        shownLevel = -1;
        signal = new GuiTextField(fontRendererObj, guiLeft + 56, guiTop + 61, 70, 12);
        signal.setMaxStringLength(24);
        shownSignal = null;
        Widget set = add(132, 59, 36, 16, b -> set());
        set.text = () -> "Set";
        set.visible = () -> mode() != 2;
        set.tip = () -> mode() >= 4 ? lines(EnumChatFormatting.WHITE + "The signal's name", "One name for all Sentinels that belong together.") : lines(EnumChatFormatting.WHITE + "How many", "64, 5k, 2m or 1g. Fluids in mB.");
        Widget how = add(8, 80, 160, 16, b -> send(AdnMenu.MODE, b == 1 ? -1 : 1, 0));
        how.text = () -> MODES[mode()][0];
        how.colour = () -> mode() < 3 || mode() == 5 ? 0xFFB0A0 : 0xA0D8FF;
        how.tip = () -> lines(EnumChatFormatting.WHITE + MODES[mode()][0], MODES[mode()][1], MODES[mode()][2], EnumChatFormatting.GRAY + "Click: the next. Right-click: the one before.");
    }

    private void set() {
        if (c.kind == BlockAdn.LARDER) {
            ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, AdnMenu.KEEP, shelf, 0, null, level.getText()));
            level.setFocused(false);
            return;
        }
        boolean named = mode() >= 4;
        GuiTextField f = named ? signal : level;
        ValierTweaks.NET.sendToServer(new PipeActionMessage(c.windowId, named ? AdnMenu.SIGNAL : AdnMenu.LEVEL, 0, 0, null, f.getText()));
        f.setFocused(false);
    }

    private GuiTextField typing() {
        return c.kind == BlockAdn.LARDER ? shelf(shelf).hasKey("Keep") ? level : null : level == null || mode() == 2 ? null : mode() >= 4 ? signal : level;
    }

    private void drawSentinel() {
        NBTTagCompound t = sentinelState();
        slot(guiLeft + 9, guiTop + 37, false, true);
        if (thing() != null) GuiEnvoy.draw(this, thing(), guiLeft + 9, guiTop + 37);
        GL11.glDisable(GL11.GL_LIGHTING);
        if (typing() != null) typing().drawTextBox();
    }

    private void writeSentinel() {
        NBTTagCompound t = sentinelState(), k = t.getCompoundTag("Key");
        boolean fluid = k.hasKey("Fluid");
        if (!s().getBoolean("On")) fontRendererObj.drawString("No Astral Loom on this network yet.", 30, 37, 0x9A4A1A);
        else if (thing() == null) fontRendererObj.drawString("Click with a thing in the hand.", 30, 41, 0x707070);
        else {
            fontRendererObj.drawString(fontRendererObj.trimStringToWidth(com.valier.tweaks.adn.EnvoyMenu.title(k), 140), 30, 37, 0x303030);
            long r = t.getLong("Rate");
            fontRendererObj.drawString(fontRendererObj.trimStringToWidth(number(k.getLong("N")) + (fluid ? " mB" : "") + (r == 0 ? "" : " (" + (r > 0 ? "+" : "-") + number(Math.abs(r)) + " a minute)"), 140), 30, 47, 0x2E5D8A);
        }
        if (typing() != null) fontRendererObj.drawString(mode() >= 4 ? "Name" : "Amount", 8, 63, TEXT);
        boolean on = t.getBoolean("Power");
        fontRendererObj.drawString(mode() == 3 ? "Give it redstone to order." : mode() == 4 ? on ? "Sending." : "Not sending: no redstone comes in." : on ? "Redstone: on" : "Redstone: off", 8, 102, on ? 0xA02020 : 0x505050);
        if (!t.getString("Why")
            .isEmpty()) fontRendererObj.drawSplitString(t.getString("Why"), 8, 113, 160, 0x9A4A1A);
    }

    // ---- the Gate ----------------------------------------------------------------------------------------------------------

    private static final String[][] GATES = { { "Break blocks", "Breaks the block before it, or takes a", "whole block of fluid there." }, { "Pick up items", "Takes in what lies in the space of 5 x 5 x 5", "blocks before it." },
        { "Set down blocks", "Sets blocks from the network", "before it." }, { "Drop items", "Lets items from the network fall", "before it, up to eight stacks." } };
    private static final String[] REDSTONE = { "Always", "With signal", "Without" };

    private NBTTagCompound gateState() {
        return s().getCompoundTag("Gate");
    }

    private void gate(int mode, int redstone, boolean except) {
        send(AdnMenu.GATE, mode, redstone % 3 | (except ? 4 : 0));
    }

    private void gate() {
        Widget how = add(8, 36, 160, 16, b -> gate((gateState().getInteger("Mode") + (b == 1 ? 3 : 1)) % 4, gateState().getInteger("Redstone"), gateState().getBoolean("Except")));
        how.text = () -> GATES[gateState().getInteger("Mode") & 3][0];
        how.colour = () -> 0x90FFB0;
        how.tip = () -> lines(EnumChatFormatting.WHITE + GATES[gateState().getInteger("Mode") & 3][0], GATES[gateState().getInteger("Mode") & 3][1], GATES[gateState().getInteger("Mode") & 3][2], EnumChatFormatting.GRAY + "Click: the next. Right-click: the one before.");
        Widget red = add(8, 56, 78, 16, b -> gate(gateState().getInteger("Mode"), gateState().getInteger("Redstone") + 1, gateState().getBoolean("Except")));
        red.text = () -> REDSTONE[Math.min(2, gateState().getInteger("Redstone"))];
        red.tip = () -> lines(EnumChatFormatting.WHITE + "Redstone", "It works always, only with a signal,", "or only without one.");
        Widget but = add(90, 56, 78, 16, b -> gate(gateState().getInteger("Mode"), gateState().getInteger("Redstone"), !gateState().getBoolean("Except")));
        but.visible = () -> gateState().getInteger("Mode") < 2;
        but.text = () -> gateState().getBoolean("Except") ? "All but these" : "Only these";
        but.tip = () -> lines(EnumChatFormatting.WHITE + (gateState().getBoolean("Except") ? "Everything but what is shown below" : "Only what is shown below"), EnumChatFormatting.GRAY + "Nothing shown: everything.");
        for (int i = 0; i < 9; i++) {
            int k = i;
            Widget w = add(8 + 18 * i, 90, 18, 18, b -> send(AdnMenu.FILTER, k, 0));
            w.flat = true;
            w.tip = () -> {
                ItemStack s = filter(k);
                return lines(EnumChatFormatting.WHITE + (s == null ? "Empty" : s.getDisplayName()), EnumChatFormatting.GRAY + "Click with an item to show it; it is not used up.", EnumChatFormatting.GRAY + "An empty hand clears the place.");
            };
        }
    }

    private ItemStack filter(int i) {
        NBTTagCompound t = gateState().getTagList("Filter", 10)
            .getCompoundTagAt(i);
        return t.hasNoTags() ? null : ItemStack.loadItemStackFromNBT(t);
    }

    private void drawGate() {
        for (int i = 0; i < 9; i++) {
            slot(guiLeft + 9 + 18 * i, guiTop + 91, false, true);
            ItemStack s = filter(i);
            if (s != null) item(s, guiLeft + 9 + 18 * i, guiTop + 91);
        }
        GL11.glDisable(GL11.GL_LIGHTING);
    }

    private void writeGate() {
        int m = gateState().getInteger("Mode");
        fontRendererObj.drawString(m == 2 ? "Blocks to set down, first to last" : m == 3 ? "Items to drop, first to last" : "Filter", 8, 79, TEXT);
        String no = s().getBoolean("On") ? gateState().getString("Why") : "No Astral Loom on this network yet.";
        fontRendererObj.drawSplitString(no.isEmpty() ? "It works on the block its front looks at." : no, 8, 113, 160, no.isEmpty() ? 0x707070 : 0x9A4A1A);
    }

    // ---- the Larder (2.26.0) ------------------------------------------------------------------------------------------------

    private int shelf, shownShelf = -1;
    private final Object[] things = new Object[9];
    private final NBTTagCompound[] thingsFrom = new NBTTagCompound[9];

    private NBTTagCompound shelf(int i) {
        return s().getCompoundTag("Larder")
            .getTagList("Shelves", 10)
            .getCompoundTagAt(i);
    }

    private Object thing(int i) {
        NBTTagCompound k = shelf(i).getCompoundTag("Key");
        if (thingsFrom[i] != k && !k.equals(thingsFrom[i])) things[i] = com.valier.tweaks.adn.EnvoyMenu.thing(k);
        thingsFrom[i] = k;
        return things[i];
    }

    private void larder() {
        for (int i = 0; i < 9; i++) {
            int k = i;
            Widget w = add(8 + 18 * i, 48, 18, 18, b -> {
                shelf = k;
                shownShelf = -1;
                if (b == 1) send(AdnMenu.SHELF, k, 2);
                else if (mc.thePlayer.inventory.getItemStack() != null) send(AdnMenu.SHELF, k, shift() ? 1 : 0);
            });
            w.flat = true;
            w.tip = () -> thing(k) == null
                ? lines(EnumChatFormatting.WHITE + "An empty shelf", EnumChatFormatting.GRAY + "Click with the thing it should hold; it is not used up.", EnumChatFormatting.GRAY + "A full bucket or cell: the fluid in it (Shift: the bucket itself).")
                : lines(EnumChatFormatting.WHITE + com.valier.tweaks.adn.EnvoyMenu.title(shelf(k).getCompoundTag("Key")), String.format("%,d of %,d here", shelf(k).getCompoundTag("Key")
                    .getLong("N"), shelf(k).getInteger("Keep")), String.format("%,d in the network", shelf(k).getLong("Net")), EnumChatFormatting.GRAY + "Click: how many it keeps. Right-click: clear it.");
        }
        level = new GuiTextField(fontRendererObj, guiLeft + 56, guiTop + 85, 70, 12);
        level.setMaxStringLength(14);
        shownShelf = -1;
        Widget set = add(132, 83, 36, 16, b -> set());
        set.text = () -> "Set";
        set.visible = () -> shelf(shelf).hasKey("Keep");
        set.tip = () -> lines(EnumChatFormatting.WHITE + "How many this shelf keeps", String.format("Up to %,d. The same thing may stand on more shelves.", shelf(shelf).getInteger("Most")));
    }

    private void drawLarder() {
        for (int i = 0; i < 9; i++) {
            int x = guiLeft + 9 + 18 * i, y = guiTop + 49;
            slot(x, y, i == shelf, true);
            if (thing(i) == null) continue;
            GuiEnvoy.draw(this, thing(i), x, y);
            long n = shelf(i).getCompoundTag("Key")
                .getLong("N");
            String t = thing(i) instanceof net.minecraftforge.fluids.FluidStack && n >= 1000 ? n / 1000 + "B" : Long.toString(n);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glPushMatrix();
            float f = fontRendererObj.getStringWidth(t) > 16 ? .5F : .75F;
            GL11.glTranslatef(x + 17, y + 17, 0);
            GL11.glScalef(f, f, 1);
            fontRendererObj.drawStringWithShadow(t, -fontRendererObj.getStringWidth(t), -8, n < shelf(i).getInteger("Keep") ? 0xFFB040 : 0xFFFFFF);
            GL11.glPopMatrix();
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glColor4f(1, 1, 1, 1);
        }
        GL11.glDisable(GL11.GL_LIGHTING);
        if (typing() == null) return;
        int now = shelf * 100_000 + shelf(shelf).getInteger("Keep");
        if (now != shownShelf && !level.isFocused()) {
            shownShelf = now;
            level.setText(Integer.toString(shelf(shelf).getInteger("Keep")));
        }
        level.drawTextBox();
    }

    private void writeLarder() {
        if (!s().getBoolean("On")) fontRendererObj.drawString("No Astral Loom on this network yet.", 8, 37, 0x9A4A1A);
        else fontRendererObj.drawString("Shelves, filled from the network", 8, 37, TEXT);
        if (typing() == null) fontRendererObj.drawSplitString("Click a shelf with the thing it should hold. Hoppers, pipes and machines take it from here.", 8, 74, 160, 0x505050);
        else {
            boolean fluid = shelf(shelf).getCompoundTag("Key")
                .hasKey("Fluid");
            fontRendererObj.drawString(fit(com.valier.tweaks.adn.EnvoyMenu.title(shelf(shelf).getCompoundTag("Key")), 160), 8, 72, 0x303030);
            fontRendererObj.drawString(fluid ? "Keep mB" : "Keep", 8, 87, TEXT);
            fontRendererObj.drawString(String.format("In the network: %s%s", number(shelf(shelf).getLong("Net")), fluid ? " mB" : ""), 8, 104, 0x2E5D8A);
            fontRendererObj.drawSplitString("What is put into the Larder goes to the network.", 8, 116, 160, 0x707070);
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
        if (c.kind == BlockAdn.SENTINEL) drawSentinel();
        if (c.kind == BlockAdn.GATE) drawGate();
        if (c.kind == BlockAdn.LARDER) drawLarder();
        name.drawTextBox();
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        NBTTagCompound s = s();
        fontRendererObj.drawString(c.kind == BlockAdn.VAULT ? "Folio Vault" : c.kind == BlockAdn.BRIDGE ? "Astral Bridge" : c.kind == BlockAdn.SENTINEL ? "Astral Sentinel" : c.kind == BlockAdn.GATE ? "Astral Gate" : c.kind == BlockAdn.LARDER ? "Astral Larder" : "Astral Loom", 8, 6, TEXT);
        fontRendererObj.drawString("Network", 8, 20, TEXT);
        boolean on = s.getBoolean("On");
        if (c.kind == BlockAdn.SENTINEL) {
            writeSentinel();
            return;
        }
        if (c.kind == BlockAdn.GATE) {
            writeGate();
            return;
        }
        if (c.kind == BlockAdn.LARDER) {
            writeLarder();
            return;
        }
        if (c.kind == BlockAdn.VAULT) {
            String p = Integer.toString(s.getInteger("Priority"));
            fontRendererObj.drawString("Priority", 74, 6, TEXT);
            fontRendererObj.drawString(p, 143 - fontRendererObj.getStringWidth(p) / 2, 6, 0x303030);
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
        if (level != null) level.updateCursorCounter();
        if (signal != null) { // a Sentinel's; a Larder has only the amount
            signal.updateCursorCounter();
            NBTTagCompound t = sentinelState();
            if (t.hasKey("Level") && t.getLong("Level") != shownLevel && !level.isFocused()) level.setText(String.valueOf(shownLevel = t.getLong("Level")));
            if (t.hasKey("Signal") && !t.getString("Signal")
                .equals(shownSignal) && !signal.isFocused()) signal.setText(shownSignal = t.getString("Signal"));
        }
        String net = s().getString("Net");
        if (!net.equals(shownNet) && !name.isFocused()) name.setText(shownNet = net);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        name.mouseClicked(mx, my, button);
        if (typing() != null) typing().mouseClicked(mx, my, button);
        super.mouseClicked(mx, my, button);
    }

    @Override
    protected void keyTyped(char ch, int key) {
        GuiTextField f = typing();
        if (f != null && f.isFocused()) {
            if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) set();
            else if (key == Keyboard.KEY_ESCAPE) f.setFocused(false);
            else f.textboxKeyTyped(ch, key);
            return;
        }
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
