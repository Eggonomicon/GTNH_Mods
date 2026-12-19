package com.valier.tweaks.thaum;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Aspect Prism (2.8.0): an admin item with no recipe (creative tab and /give only) that holds 1 of every
 * Thaumcraft aspect, addons' included ({@link AspectPrism#registerTags}). Smelt it in an Alchemical Furnace for one of
 * each essentia.
 */
public class ItemAspectPrism extends Item {

    public ItemAspectPrism() {
        setUnlocalizedName(ValierTweaks.MODID + ".aspect_prism");
        setTextureName(ValierTweaks.MODID + ":aspect_prism");
        setMaxStackSize(64);
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.epic;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack stack, int pass) {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        lines.add(EnumChatFormatting.LIGHT_PURPLE + "Holds 1 of every aspect (" + AspectPrism.count + ")");
        lines.add(EnumChatFormatting.GRAY + "Smelt in an Alchemical Furnace for one of each essentia");
        lines.add(EnumChatFormatting.DARK_GRAY + "Admin item: no recipe");
    }
}
