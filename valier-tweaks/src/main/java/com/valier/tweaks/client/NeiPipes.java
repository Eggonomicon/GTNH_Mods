package com.valier.tweaks.client;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.item.ItemStack;

import codechicken.nei.api.API;
import codechicken.nei.guihook.GuiContainerManager;
import codechicken.nei.guihook.IContainerObjectHandler;
import codechicken.nei.api.INEIGuiHandler;

/**
 * NEI and Valier's menus (only loaded with NEI): an item dragged from NEI's panel onto a filter slot sets it, so a
 * player doesn't need to own the item; NEI's panel keeps clear of the pipe menu's face tabs.
 */
public final class NeiPipes implements INEIGuiHandler {

    public static void register() {
        API.registerNEIGuiHandler(new NeiPipes());
        NeiGlass.register(); // 2.25.0
        GuiContainerManager.addObjectHandler(new IContainerObjectHandler() { // recipes and uses of what lies in a network's screen

            @Override
            public void guiTick(GuiContainer gui) {}

            @Override
            public void refresh(GuiContainer gui) {}

            @Override
            public void load(GuiContainer gui) {}

            @Override
            public ItemStack getStackUnderMouse(GuiContainer gui, int x, int y) {
                return gui instanceof GuiGlass ? ((GuiGlass) gui).under(x, y) : gui instanceof GuiEnvoy ? ((GuiEnvoy) gui).under(x, y)
                    : gui instanceof GuiArcaneChest ? ((GuiArcaneChest) gui).under(x, y) : null;
            }

            @Override
            public boolean objectUnderMouse(GuiContainer gui, int x, int y) {
                return false;
            }

            @Override
            public boolean shouldShowTooltip(GuiContainer gui) {
                return true;
            }
        });
    }

    @Override
    public boolean handleDragNDrop(GuiContainer gui, int mx, int my, ItemStack stack, int button) {
        return gui instanceof ValierScreen && ((ValierScreen) gui).dropped(mx, my, stack);
    }

    @Override
    public boolean hideItemPanelSlot(GuiContainer gui, int x, int y, int w, int h) {
        return gui instanceof ValierScreen && ((ValierScreen) gui).overTabs(x, y, w, h);
    }
}
