package com.valier.tweaks.client;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.storage.BarrelMenu;
import com.valier.tweaks.storage.BarrelSkin;
import com.valier.tweaks.storage.BarrelTier;

/**
 * A barrel's menu ({@link BarrelMenu}): what it holds and how full it is; lock, void overflow, ore dictionary (2.3.3),
 * its look (2.4.4) and keep; its channel
 * (type a name or click one of your team's, then Link; Unlink takes it off).
 */
public class GuiBarrel extends GuiLinkedBarrel {

    final BarrelMenu c;

    public GuiBarrel(BarrelMenu c) {
        super(c);
        this.c = c;
    }

    @Override
    public void initGui() {
        super.initGui();
        widgets.clear();
        Widget lock = add(8, 48, 18, 18, b -> send(BarrelMenu.LOCK, 0, 0));
        lock.item = () -> new ItemStack(Items.iron_door);
        lock.badge = () -> c.locked ? ICON_CHECK : ICON_CROSS;
        lock.tip = () -> lines(EnumChatFormatting.WHITE + (c.locked ? "Locked" : "Not locked"),
            c.locked ? "It keeps its item when empty: nothing else goes in." : "Empty, it takes any item.");
        Widget voids = add(28, 48, 18, 18, b -> send(BarrelMenu.VOID, 0, 0));
        voids.item = () -> new ItemStack(Blocks.obsidian);
        voids.badge = () -> c.voidOverflow ? ICON_CHECK : ICON_CROSS;
        voids.tip = () -> lines(EnumChatFormatting.WHITE + "Void overflow " + (c.voidOverflow ? "on" : "off"),
            c.voidOverflow ? "Full, it still takes its item and destroys it" : "Full, it takes no more",
            c.voidOverflow ? "(a sink for cobblestone and the like)." : "(on: a sink for cobblestone and the like).");
        Widget ore = add(48, 48, 18, 18, b -> send(BarrelMenu.ORE, 0, 0));
        ore.item = () -> new ItemStack(Blocks.iron_ore);
        ore.badge = () -> c.ore ? ICON_CHECK : ICON_CROSS;
        ore.tip = () -> lines(EnumChatFormatting.WHITE + "Ore dictionary " + (c.ore ? "on" : "off"), "On: items sharing an ore name with",
            "its item go in as its item (every mod's", "copper ingots into one barrel).", EnumChatFormatting.GRAY + "AE2 still sees each item apart.");
        Widget look = add(68, 48, 18, 18, b -> send(BarrelMenu.SKIN, b == 1 ? -1 : 1, 0)); // 2.4.4
        look.item = () -> BarrelSkin.set(new ItemStack(com.valier.tweaks.ModBlocks.barrel, 1, BarrelTier.clamp(c.tier)), c.skin);
        look.wheel = dir -> send(BarrelMenu.SKIN, dir > 0 ? -1 : 1, 0);
        look.tip = () -> lines(EnumChatFormatting.WHITE + "Look: " + BarrelSkin.NAMES[c.skin], "Only how it looks: it holds and",
            "links as before, and keeps its look", "when picked up with a wrench.", EnumChatFormatting.GRAY + "Click: next look. Right-click: back.");
        stepper(114, 48, 18, 30, BarrelMenu.KEEP, 1, 64, () -> number(c.keep),
            () -> lines(EnumChatFormatting.WHITE + "Keep " + String.format("%,d", c.keep), "Hoppers, pipes and other automation",
                "leave this many in it.", EnumChatFormatting.GRAY + "Shift: by 64. Mouse wheel works too."));
        addChannel();
    }

    @Override
    String channel() {
        return c.channel;
    }

    @Override
    int barrels() {
        return c.barrels;
    }

    @Override
    java.util.List<String[]> channels() {
        return c.channels;
    }

    @Override
    String held() {
        return c.item == null ? "" : com.valier.tweaks.storage.Essence.name(c.item);
    }

    @Override
    String held(ItemStack s) {
        return com.valier.tweaks.storage.Essence.name(s);
    }

    @Override
    String note() {
        return c.note;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mx, int my) {
        GL11.glColor4f(1, 1, 1, 1);
        panel(guiLeft, guiTop, xSize, ySize);
        slot(guiLeft + 8, guiTop + 18, false, false);
        // How full: a bar under the count.
        int x0 = guiLeft + 8, x1 = guiLeft + xSize - 8, y0 = guiTop + 38;
        rect(x0, y0, x1, y0 + 5, 0xFF373737);
        if (c.capacity > 0) {
            int w = (int) Math.min(x1 - x0 - 2, (x1 - x0 - 2) * c.count / c.capacity);
            rect(x0 + 1, y0 + 1, x0 + 1 + w, y0 + 4, c.voidOverflow ? 0xFFB070E0 : 0xFF6AC46A);
        }
        for (Object o : inventorySlots.inventorySlots) {
            net.minecraft.inventory.Slot s = (net.minecraft.inventory.Slot) o;
            slot(guiLeft + s.xDisplayPosition, guiTop + s.yDisplayPosition, false, false);
        }
        drawWidgets(mx, my);
        field(name);
        item(c.item, guiLeft + 8, guiTop + 18);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        write("Valier Barrel (" + BarrelTier.NAMES[BarrelTier.clamp(c.tier)] + ")", 8, 5, TEXT);
        String what = c.item == null ? (c.locked ? "Locked, empty" : "Empty") : com.valier.tweaks.storage.Essence.name(c.item);
        write(trimTo(what, 140), 28, 18, 0x303030);
        write(c.tier == BarrelTier.CREATIVE ? (c.item == null ? "Right-click it with an item" : "Endless")
            : String.format("%,d / %,d", c.count, c.capacity), 28, 28, 0x505050);
        write("Keep", 89, 53, TEXT);
        drawChannel();
    }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        super.drawScreen(mx, my, partial);
        if (!widgetTip(mx, my) && overSquare(mx, my)) drawHoveringText(squareTip(c.item == null ? "Empty" : held(),
            String.format("%,d of %,d", c.count, c.capacity), "an item"), mx, my, fontRendererObj);
    }
}
