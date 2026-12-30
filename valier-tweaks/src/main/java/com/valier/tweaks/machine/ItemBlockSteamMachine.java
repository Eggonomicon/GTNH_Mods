package com.valier.tweaks.machine;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import com.valier.tweaks.ValierTweaks;

/** 2.19.0: the steam machines' items, with what they do. */
public class ItemBlockSteamMachine extends ItemBlock {

    public ItemBlockSteamMachine(Block b) {
        super(b);
        setHasSubtypes(true);
    }

    @Override
    public int getMetadata(int damage) {
        return SteamKind.of(damage)
            .ordinal();
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return "tile." + ValierTweaks.MODID + "." + SteamKind.of(s.getItemDamage()).id;
    }

    @Override
    public void addInformation(ItemStack s, EntityPlayer p, List tip, boolean adv) {
        String g = EnumChatFormatting.GRAY.toString(), l = EnumChatFormatting.LIGHT_PURPLE.toString();
        SteamKind k = SteamKind.of(s.getItemDamage());
        if (k == SteamKind.WATER_PUMP) {
            tip.add(EnumChatFormatting.WHITE + "Steam and a spring make fresh water.");
            tip.add(g + "Put a 2x2 pool under the last two floor rows.");
            tip.add(g + "Feed steam. Extract water or set Fluid to.");
            tip.add(l + "Magic powers faster pumping.");
            return;
        }
        tip.add(EnumChatFormatting.WHITE + "GregTech's " + k.does + " recipes, up to LV, on steam.");
        tip.add(g + "Multiblock, 3 wide, 3 high and 3 to 7 long: 8 to 24 recipes");
        tip.add(g + "at once, with all of their outputs.");
        tip.add(g + "Place it, then right-click it: its menu lists");
        tip.add(g + "the blocks it needs and can build it for you.");
        tip.add(l + "Overclocks on ember, shards and essentia, which");
        tip.add(l + "also makes byproducts more likely.");
    }
}
