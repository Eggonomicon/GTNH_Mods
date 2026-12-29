package com.valier.tweaks.machine;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import com.valier.tweaks.ValierTweaks;

public class ItemBlockMachinePart extends ItemBlock {

    static final String[] TIPS = { "The Arcane Boiler's front and bottom row.", "The Arcane Boiler's two upper rows, behind the front.",
        "Two, one on the other, on top of the Arcane Boiler's front.", "Three, side by side, on top of the Arcane Boiler's back." };

    public ItemBlockMachinePart(Block b) {
        super(b);
        setHasSubtypes(true);
    }

    @Override
    public int getMetadata(int damage) {
        return damage & 7;
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return "tile." + ValierTweaks.MODID + "." + BlockMachinePart.NAMES[Math.min(BlockMachinePart.NAMES.length - 1, s.getItemDamage() & 7)];
    }

    @Override
    public void addInformation(ItemStack s, EntityPlayer p, List tip, boolean adv) {
        tip.add(EnumChatFormatting.GRAY + TIPS[Math.min(TIPS.length - 1, s.getItemDamage() & 7)]);
        tip.add(EnumChatFormatting.DARK_GRAY + "Pipes and hoppers can use any block of the finished machine.");
    }
}
