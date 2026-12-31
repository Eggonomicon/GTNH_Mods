package com.valier.tweaks.adn;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The Far Glass: a Scrying Glass for the hand. It looks into a network of its holder's team, from any place and dimension, without power. */
public class ItemFarGlass extends Item {

    public ItemFarGlass() {
        setMaxStackSize(1);
        setUnlocalizedName(ValierTweaks.MODID + ".far_glass");
        setTextureName(ValierTweaks.MODID + ":far_glass");
    }

    static String net(ItemStack s) {
        NBTTagCompound t = s.getTagCompound();
        return t != null && t.hasKey("Net") ? t.getString("Net") : TileAdn.DEFAULT;
    }

    static void net(ItemStack s, String to) {
        if (s.getTagCompound() == null) s.setTagCompound(new NBTTagCompound());
        s.getTagCompound()
            .setString("Net", to);
    }

    /** The first one the player has, in the hand before the rest, or -1. */
    static int find(EntityPlayer p) {
        ItemStack held = p.getHeldItem();
        if (held != null && held.getItem() instanceof ItemFarGlass) return p.inventory.currentItem;
        for (int i = 0; i < 36; i++) {
            ItemStack s = p.inventory.mainInventory[i];
            if (s != null && s.getItem() instanceof ItemFarGlass) return i;
        }
        return -1;
    }

    /** On a network's block: it looks into that one's network from now on. */
    @Override
    public boolean onItemUseFirst(ItemStack s, EntityPlayer p, World w, int x, int y, int z, int side, float hx, float hy, float hz) {
        if (w.isRemote || !(w.getTileEntity(x, y, z) instanceof TileAdn)) return false;
        String net = ((TileAdn) w.getTileEntity(x, y, z)).net;
        if (net.equals(net(s)) && s.hasTagCompound()) return false; // it does already: the block opens
        net(s, net);
        BlockAdn.tell(p, EnumChatFormatting.GREEN, "The Far Glass looks into your team's network \"" + net + "\" now.");
        return true;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (!w.isRemote) p.openGui(ValierTweaks.instance, ValierGui.HAND, w, p.inventory.currentItem, 0, 0);
        return s;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List tip, boolean more) {
        String g = EnumChatFormatting.GRAY.toString();
        tip.add("Network: " + net(s));
        tip.add(g + "Right-click: your team's network, from anywhere,");
        tip.add(g + "in any dimension. It needs no power.");
        tip.add(g + "Right-click a block of another network of yours: that one.");
        tip.add(g + "Options, Controls has a key that opens it from the bag.");
        if (s.hasTagCompound() && s.getTagCompound()
            .hasKey("Matrix")) tip.add(EnumChatFormatting.YELLOW + "Something lies in its crafting grid.");
    }
}
