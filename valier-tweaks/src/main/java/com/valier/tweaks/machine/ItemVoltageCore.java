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
 * 2.20.0: raises a single block machine to a voltage, MV to UXV; its damage is GregTech's number for the tier (2 to 13). A
 * machine is LV without one. It can be taken out again and moved to another machine.
 */
public class ItemVoltageCore extends Item {

    public static final String[] NAME = { "ULV", "LV", "MV", "HV", "EV", "IV", "LuV", "ZPM", "UV", "UHV", "UEV", "UIV", "UMV", "UXV" };
    public static final int MIN = 2, MAX = 13;

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemVoltageCore() {
        setHasSubtypes(true);
        setMaxStackSize(1);
        setUnlocalizedName(ValierTweaks.MODID + ".voltage_core");
    }

    /** GregTech's voltage of a tier: 8, 32, 128, ... */
    public static long volts(int tier) {
        // The GT MAX voltage is a comparison threshold only. No tier-14 item.
        if (tier == 14) return 2_147_483_640L;
        return tier < 0 || tier > MAX ? 0L : 8L << (2 * tier);
    }

    /** MAX+1 is an unsupported result, never an index or a craftable core. */
    static int requiredTier(long eut) {
        if (eut > volts(MAX)) return MAX + 1;
        int t = 1;
        while (t < MAX && volts(t) < eut) t++;
        return t;
    }

    public static boolean is(ItemStack s) {
        return tier(s) > 1;
    }

    /** The tier a machine with this in it has. */
    public static int tier(ItemStack s) {
        if (s == null || !(s.getItem() instanceof ItemVoltageCore)) return 1;
        int t = s.getItemDamage();
        return t >= MIN && t <= MAX ? t : 1;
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
        return icons[damage >= MIN && damage <= MAX ? damage : MIN];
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
        tip.add(EnumChatFormatting.WHITE + String.format("Sets a compatible Arcane machine to %s (%,d V):", NAME[t], volts(t)));
        tip.add(g + "recipes up to " + NAME[t] + " on ordinary machines,");
        tip.add(g + "with each machine's own lane and hardware limits.");
        tip.add(g + "Right-click a machine with it, or put it in its menu.");
        tip.add(g + "It comes out again whole.");
    }
}
