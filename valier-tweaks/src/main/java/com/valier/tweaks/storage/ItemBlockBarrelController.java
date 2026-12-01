package com.valier.tweaks.storage;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

/** The Barrel Controller as an item (2.4.4): it shows its skin ({@link BarrelSkin}) when it has one. */
public class ItemBlockBarrelController extends ItemBlock {

    public ItemBlockBarrelController(Block block) {
        super(block);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean advanced) {
        int skin = BarrelSkin.of(stack);
        if (skin != BarrelSkin.CLASSIC) list.add(EnumChatFormatting.GRAY + "Look: " + BarrelSkin.NAMES[skin]);
        list.add(EnumChatFormatting.DARK_GRAY + "Sneak + mouse wheel in the hand: its look.");
    }
}
