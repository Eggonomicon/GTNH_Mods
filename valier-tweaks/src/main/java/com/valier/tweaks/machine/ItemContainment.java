package com.valier.tweaks.machine;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Stackable assembly intermediates. Append subtypes only. No GT classes on the common registration path. */
public final class ItemContainment extends Item {
    private static final ItemContainment INSTANCE = new ItemContainment();
    private static final int TYPES = 12;
    @SideOnly(Side.CLIENT) private IIcon[] icons;
    private ItemContainment() {
        setHasSubtypes(true);
        setUnlocalizedName("valiertweaks.containment");
    }
    public static void register(CreativeTabs tab) {
        INSTANCE.setCreativeTab(tab);
        GameRegistry.registerItem(INSTANCE,"containment");
    }
    static ItemStack pack(int id, int count) { return new ItemStack(INSTANCE,count,id); }
    @Override public String getUnlocalizedName(ItemStack s) {
        return super.getUnlocalizedName()+"."+s.getItemDamage();
    }
    @Override @SideOnly(Side.CLIENT) public void registerIcons(IIconRegister r) {
        icons=new IIcon[TYPES];
        for(int i=0;i<TYPES;i++) icons[i]=r.registerIcon("valiertweaks:containment_"+i);
    }
    @Override @SideOnly(Side.CLIENT) public IIcon getIconFromDamage(int n) {
        return icons[n<0 || n>=TYPES ? 0 : n];
    }
    @Override @SideOnly(Side.CLIENT) @SuppressWarnings({"rawtypes","unchecked"})
    public void getSubItems(Item item,CreativeTabs tab,List list) {
        for(int i=0;i<TYPES;i++) if (i < 11 || MachineProfile.gregTech()) list.add(pack(i,1));
    }
}
