package com.valier.tweaks.client;

import java.util.List;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.item.ItemStack;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.adn.AdnMessage;

import codechicken.nei.PositionedStack;
import codechicken.nei.api.API;
import codechicken.nei.api.IOverlayHandler;
import codechicken.nei.recipe.IRecipeHandler;

/** 2.25.0: NEI's "+" on a crafting recipe lays it in a Scrying Glass's grid, from the network and the player's inventory. */
final class NeiGlass implements IOverlayHandler {

    static void register() {
        API.registerGuiOverlay(GuiGlass.class, "crafting");
        API.registerGuiOverlayHandler(GuiGlass.class, new NeiGlass(), "crafting");
    }

    @Override
    public void overlayRecipe(GuiContainer gui, IRecipeHandler recipe, int index, boolean shift) {
        if (!(gui instanceof GuiGlass)) return;
        ItemStack[][] slots = new ItemStack[9][];
        List<PositionedStack> in = recipe.getIngredientStacks(index);
        for (PositionedStack p : in) {
            int col = (p.relx - 25) / 18, row = (p.rely - 6) / 18;
            if (p.items == null || col < 0 || col > 2 || row < 0 || row > 2) continue;
            slots[row * 3 + col] = p.items;
        }
        ValierTweaks.NET.sendToServer(new AdnMessage.Recipe(((GuiGlass) gui).c.windowId, slots));
    }
}
