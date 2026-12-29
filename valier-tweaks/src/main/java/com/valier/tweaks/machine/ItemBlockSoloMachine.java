package com.valier.tweaks.machine;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import com.valier.tweaks.ValierTweaks;

/** 2.20.0: the single block machines' items, with what they do. */
public class ItemBlockSoloMachine extends ItemBlock {

    private final int page;

    public ItemBlockSoloMachine(Block b) {
        super(b);
        page = ((BlockSoloMachine) b).page;
        setHasSubtypes(true);
    }

    public SoloKind kind(int damage) {
        SoloKind k = SoloKind.at(page, damage);
        return k == null ? SoloKind.ALL[page * SoloKind.PAGE] : k;
    }

    @Override
    public int getMetadata(int damage) {
        return kind(damage).ordinal() % SoloKind.PAGE;
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return "tile." + ValierTweaks.MODID + "." + kind(s.getItemDamage()).id;
    }

    @Override
    public void addInformation(ItemStack s, EntityPlayer p, List tip, boolean adv) {
        String g = EnumChatFormatting.GRAY.toString(), l = EnumChatFormatting.LIGHT_PURPLE.toString();
        SoloKind k = kind(s.getItemDamage());
        tip.add(EnumChatFormatting.WHITE + "GregTech's " + k.does + " recipes.");
        tip.add(g + "LV: 2 recipes at once, each faster and on less EU.");
        tip.add(g + "A Voltage Core raises it, up to UMV.");
        tip.add(g + "Takes EU, items and fluids through any side, or by tag.");
        tip.add(l + "Runs on magic alone too: ember, shards, essentia.");
        tip.add(l + "Overclocks on it, up to x4, with likelier byproducts.");
    }
}
