package com.valier.tweaks.pipe;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 2.16.0: Valier Conduit items, damage = tier ({@link BlockConduit}). The tooltip says what each lane moves. */
public class ItemBlockConduit extends ItemBlock {

    public ItemBlockConduit(Block block) {
        super(block);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public int getMetadata(int damage) {
        return BlockConduit.tierOf(damage);
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return super.getUnlocalizedName() + "." + BlockConduit.tierOf(stack.getItemDamage());
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        int tier = BlockConduit.tierOf(stack.getItemDamage());
        String grey = EnumChatFormatting.GRAY.toString();
        lines.add(grey + "Items, fluids and gases, and essentia in one pipe");
        lines.add(grey + "Up to " + PipeTier.maxItems(tier) + " items, " + PipeTier.maxFluid(tier) + " mB, " + PipeTier.maxEssentia(tier)
            + " essentia every " + PipeTier.interval(tier) + " ticks per face");
        lines.add(grey + "Each kind has its own faces, modes and lists (menu tabs)");
        lines.add(grey + "Joins Valier pipes, tubes and conduits of each kind");
        if (PipeTier.wireless(tier)) {
            lines.add(EnumChatFormatting.LIGHT_PURPLE + "Wireless: tagged faces link to your team's");
            lines.add(EnumChatFormatting.LIGHT_PURPLE + "Universal and Wireless pipes with the same tag");
        }
        lines.add(grey + "Right-click where it touches a block: its menu");
    }
}
