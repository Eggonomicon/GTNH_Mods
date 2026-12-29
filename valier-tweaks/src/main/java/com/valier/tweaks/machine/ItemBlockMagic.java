package com.valier.tweaks.machine;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

import com.valier.tweaks.ValierTweaks;

/** 2.18.0: the Arcane Boiler's, Ember Well's and Aetheric Condenser's items, with what they do. */
public class ItemBlockMagic extends ItemBlock {

    public ItemBlockMagic(Block b) {
        super(b);
        setHasSubtypes(b instanceof BlockMagicSource);
    }

    private boolean source() {
        return field_150939_a instanceof BlockMagicSource;
    }

    @Override
    public int getMetadata(int damage) {
        return source() ? damage & 1 : 0;
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return source() ? "tile." + ValierTweaks.MODID + "." + BlockMagicSource.NAMES[s.getItemDamage() & 1] : super.getUnlocalizedName(s);
    }

    @Override
    public void addInformation(ItemStack s, EntityPlayer p, List tip, boolean adv) {
        String g = EnumChatFormatting.GRAY.toString();
        if (!source()) {
            tip.add(g + "Multiblock, 3 wide, 3 high and 3 to 7 long.");
            tip.add(g + "Place it, then right-click it: its menu lists");
            tip.add(g + "the blocks it needs and can build it for you.");
            tip.add(EnumChatFormatting.LIGHT_PURPLE + "Overclocks on ember, shards and essentia.");
        } else {
            int k = s.getItemDamage() & 1;
            tip.add(g + (k == 0 ? "Makes Ember Shards, at any height, without fuel." : "Makes the Thaumcraft shard you choose, without fuel."));
            tip.add(g + "One every " + TileMagicSource.PERIOD[k] / 20 + " seconds; every " + TileMagicSource.PERIOD[k] / 20.0 / TileMagicSource.BOOST
                + " on steam (" + TileMagicSource.STEAM_USE + " mB a tick).");
        }
    }
}
