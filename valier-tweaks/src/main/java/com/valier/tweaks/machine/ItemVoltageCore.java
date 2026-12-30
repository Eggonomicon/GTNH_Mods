package com.valier.tweaks.machine;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 2.20.0: raises a single block machine to a voltage, MV to UMV; its damage is GregTech's number for the tier (2 to 12). A
 * machine is LV without one. It can be taken out again and moved to another machine.
 */
public class ItemVoltageCore extends Item {

    public static final String[] NAME = { "ULV", "LV", "MV", "HV", "EV", "IV", "LuV", "ZPM", "UV", "UHV", "UEV", "UIV", "UMV" };
    public static final int MIN = 2, MAX = 12;

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemVoltageCore() {
        setHasSubtypes(true);
        setMaxStackSize(1);
        setUnlocalizedName(ValierTweaks.MODID + ".voltage_core");
    }

    /** GregTech's voltage of a tier: 8, 32, 128, ... */
    public static long volts(int tier) {
        return 8L << 2 * tier;
    }

    public static boolean is(ItemStack s) {
        return s != null && s.getItem() instanceof ItemVoltageCore;
    }

    /** The tier a machine with this in it has. */
    public static int tier(ItemStack s) {
        return is(s) ? Math.max(MIN, Math.min(MAX, s.getItemDamage())) : 1;
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return super.getUnlocalizedName() + "." + tier(s);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        icons = new IIcon[MAX + 1];
        for (int t = MIN; t <= MAX; t++) icons[t] = r.registerIcon(ValierTweaks.MODID + ":voltage_core_" + t);
        itemIcon = icons[MIN];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        return icons[Math.max(MIN, Math.min(MAX, damage))];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        if (MachineProfile.gregTech()) for (int t = MIN; t <= MAX; t++) list.add(new ItemStack(item, 1, t));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack s, EntityPlayer p, List tip, boolean adv) {
        int t = tier(s);
        String g = EnumChatFormatting.GRAY.toString();
        tip.add(EnumChatFormatting.WHITE + String.format("Makes an Arcane single block machine %s (%,d V):", NAME[t], volts(t)));
        tip.add(g + "recipes up to " + NAME[t] + ", " + (t + 1) + " at once,");
        tip.add(g + "and cheaper ones faster.");
        tip.add(g + "Right-click a machine with it, or put it in its menu.");
        tip.add(g + "It comes out again whole.");
    }
}
