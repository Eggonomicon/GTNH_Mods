package com.valier.tweaks.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.storage.BarrelSkin;
import com.valier.tweaks.storage.BlockBarrel;
import com.valier.tweaks.storage.BlockBarrelController;

/**
 * Barrel and Barrel Controller items in a skin ({@link BarrelSkin}, 2.4.4): drawn exactly as Minecraft draws any block
 * item, with the skin's faces. Items without a skin aren't touched (Minecraft draws them as before), so the only cost
 * is reading one byte of a skinned item's tag when it is drawn.
 */
public class RenderSkinnedItem implements IItemRenderer {

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return BarrelSkin.of(item) != BarrelSkin.CLASSIC;
    }

    /** Forge sets up the same turns and sizes as for a plain block item. */
    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return true;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        if (!(data.length > 0 && data[0] instanceof RenderBlocks)) return;
        RenderBlocks rb = (RenderBlocks) data[0];
        Block block = Block.getBlockFromItem(item.getItem());
        int skin = BarrelSkin.of(item);
        // Held, Forge has already moved it half a block back for a block drawn from its corner; renderBlockAsItem draws
        // from its middle (as Minecraft's own held blocks), so undo that.
        boolean held = type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON;
        if (held) GL11.glTranslatef(0.5F, 0.5F, 0.5F);
        BlockBarrel.itemSkin = skin;
        BlockBarrelController.itemSkin = skin;
        try {
            rb.renderBlockAsItem(block, item.getItemDamage(), 1.0F);
            if (skin == BarrelSkin.ARCANE) RenderBarrelBlock.item(block); // 2.28.0
        } finally {
            BlockBarrel.itemSkin = 0;
            BlockBarrelController.itemSkin = 0;
        }
        if (held) GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
    }
}
