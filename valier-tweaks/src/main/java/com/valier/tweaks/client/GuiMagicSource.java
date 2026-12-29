package com.valier.tweaks.client;

import java.util.List;

import net.minecraft.client.gui.GuiTextField;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.machine.BlockMagicSource;
import com.valier.tweaks.machine.MachineMenu;
import com.valier.tweaks.machine.MagicFuels;
import com.valier.tweaks.machine.SourceMenu;
import com.valier.tweaks.machine.TileMagicSource;
import com.valier.tweaks.pipe.PipeActionMessage;

/** 2.18.0: the Ember Well's and Aetheric Condenser's menu. */
public class GuiMagicSource extends ValierScreen {

    static final String[] TAG = { "Steam from", "Send to" };
    final SourceMenu c;
    private final GuiTextField[] fields = new GuiTextField[TileMagicSource.TAGS];
    private final String[] known = new String[TileMagicSource.TAGS];

    public GuiMagicSource(SourceMenu c) {
        super(c);
        this.c = c;
        xSize = 176;
        ySize = 198;
    }

    int kind() {
        return c.s.getInteger("Kind") & 1;
    }

    ItemStack makes() {
        return kind() == 0 ? MagicFuels.emberShard() : MagicFuels.aspectShard(c.s.getInteger("Aspect"));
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

    @Override
    public void initGui() {
        super.initGui();
        widgets.clear();
        Keyboard.enableRepeatEvents(true);
        for (int n = 0; n < fields.length; n++) {
            fields[n] = new GuiTextField(fontRendererObj, guiLeft + 66, guiTop + 68 + 18 * n, 102, 12);
            fields[n].setMaxStringLength(com.valier.tweaks.machine.TileArcaneBoiler.MAX_TAGS_TEXT);
            fields[n].setText(c.s.getString("Tag" + n));
        }
        Widget what = add(28, 21, 18, 18, b -> send(MachineMenu.ASPECT, b == 1 ? -1 : 1, 0));
        what.item = this::makes;
        what.tip = () -> kind() == 0 ? lines(EnumChatFormatting.WHITE + "Ember Shard")
            : lines(EnumChatFormatting.WHITE + MagicFuels.SHARDS[Math.max(0, Math.min(5, c.s.getInteger("Aspect")))] + " Shard",
                EnumChatFormatting.GRAY + "Click for the next one, right-click: back.");
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        for (int n = 0; n < fields.length; n++) {
            fields[n].updateCursorCounter();
            String now = c.s.getString("Tag" + n);
            if (!fields[n].isFocused() && !now.equals(known[n])) {
                known[n] = now;
                fields[n].setText(now);
            }
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mx, int my) {
        GL11.glColor4f(1, 1, 1, 1);
        panel(guiLeft, guiTop, xSize, ySize);
        drawSlots();
        int x0 = guiLeft + 8, y0 = guiTop + 20, y1 = y0 + 40;
        drawRect(x0 - 1, y0 - 1, x0 + 15, y1 + 1, 0xFF373737);
        drawRect(x0, y0, x0 + 14, y1, 0xFF1E1A26);
        int h = 40 * c.s.getInteger("Steam") / TileMagicSource.STEAM_CAP;
        Fluid f = FluidRegistry.getFluid("steam");
        if (h > 0 && f != null && f.getStillIcon() != null) TankArt.fluid(new FluidStack(f, 1000), x0, y1 - h, x0 + 14, y1, 16, false, zLevel);
        else if (h > 0) drawRect(x0, y1 - h, x0 + 14, y1, 0xFFD8D8E4);
        GL11.glColor4f(1, 1, 1, 1);
        int bx = guiLeft + 51, by = guiTop + 27, w = 40 * Math.min(100, c.s.getInteger("Progress")) / 100;
        drawRect(bx - 1, by - 1, bx + 41, by + 7, 0xFF373737);
        drawRect(bx, by, bx + 40, by + 6, 0xFF1E1A26);
        if (w > 0) drawGradientRect(bx, by, bx + w, by + 6, kind() == 0 ? 0xFFFFB040 : 0xFFD890FF, kind() == 0 ? 0xFFE05A10 : 0xFF8030C0);
        drawWidgets(mx, my);
        for (GuiTextField t : fields) t.drawTextBox();
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        fontRendererObj.drawString(BlockMagicSource.TITLES[kind()], 8, 7, TEXT);
        boolean fast = c.s.getBoolean("Fast");
        double sec = TileMagicSource.PERIOD[kind()] / 20.0 / (fast ? TileMagicSource.BOOST : 1);
        fontRendererObj.drawString(c.s.getBoolean("Blocked") ? "No room for more" : String.format("One every %.1f s%s", sec, fast ? " (on steam)" : ""),
            28, 46, c.s.getBoolean("Blocked") ? 0x9A1A1A : fast ? 0x1E7A1E : 0x505050);
        for (int n = 0; n < TAG.length; n++) fontRendererObj.drawString(TAG[n], 8, 70 + 18 * n, TEXT);
        fontRendererObj.drawString("Inventory", 8, 105, TEXT);
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        super.drawScreen(mx, my, partial);
        int gx = mx - guiLeft, gy = my - guiTop;
        List<String> tip = null;
        if (gx >= 8 && gx < 22 && gy >= 20 && gy < 60) tip = lines(EnumChatFormatting.WHITE + "Steam",
            GuiArcaneBoiler.mb(c.s.getInteger("Steam"), TileMagicSource.STEAM_CAP), EnumChatFormatting.GRAY + "Four times as fast on "
                + TileMagicSource.STEAM_USE + " mB a tick.");
        else if (gx >= 6 && gx < 64 && gy >= 66 && gy < 84) tip = lines(EnumChatFormatting.WHITE + "Steam from...", "a fluid barrel channel of your team.");
        else if (gx >= 6 && gx < 64 && gy >= 84 && gy < 102) tip = lines(EnumChatFormatting.WHITE + "Send to...", "an item barrel channel of your team.");
        if (tip != null) drawHoveringText(tip, mx, my, fontRendererObj);
        else widgetTip(mx, my);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        for (int n = 0; n < fields.length; n++) {
            boolean had = fields[n].isFocused();
            fields[n].mouseClicked(mx, my, button);
            if (had && !fields[n].isFocused()) sendTag(n);
        }
        super.mouseClicked(mx, my, button);
    }

    @Override
    protected void keyTyped(char ch, int key) {
        for (int n = 0; n < fields.length; n++) if (fields[n].isFocused()) {
            if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER || key == Keyboard.KEY_ESCAPE) {
                fields[n].setFocused(false);
                sendTag(n);
            } else fields[n].textboxKeyTyped(ch, key);
            return;
        }
        super.keyTyped(ch, key);
    }

    @Override
    public void onGuiClosed() {
        for (int n = 0; n < fields.length; n++) if (fields[n].isFocused()) sendTag(n);
        Keyboard.enableRepeatEvents(false);
        super.onGuiClosed();
    }
}
