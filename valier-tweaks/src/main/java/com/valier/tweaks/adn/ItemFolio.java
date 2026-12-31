package com.valier.tweaks.adn;

import java.util.List;
import java.util.UUID;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;

import net.minecraft.world.World;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** A folio: a drive for a Folio Vault. The item carries its number and, for its tooltip, how full it was when it was taken out. */
public class ItemFolio extends Item {

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemFolio() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(1);
        setUnlocalizedName(ValierTweaks.MODID + ".folio");
    }

    /** Its number; {@code make}: a new folio gets one now. */
    static UUID id(ItemStack s, boolean make) {
        if (s == null || !(s.getItem() instanceof ItemFolio)) return null;
        NBTTagCompound t = s.getTagCompound();
        if (t != null && t.hasKey("Folio", 8)) try {
            return UUID.fromString(t.getString("Folio"));
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (!make) return null;
        UUID id = UUID.randomUUID();
        if (t == null) s.setTagCompound(t = new NBTTagCompound());
        t.setString("Folio", id.toString());
        return id;
    }

    /** In the hand: this folio alone, without a network. */
    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (!w.isRemote) p.openGui(ValierTweaks.instance, com.valier.tweaks.ValierGui.HAND, w, p.inventory.currentItem, 0, 0);
        return s;
    }

    static ItemStack stack(int tier, UUID id) {
        ItemStack s = new ItemStack(com.valier.tweaks.ModBlocks.folio, 1, tier);
        s.setTagCompound(new NBTTagCompound());
        s.getTagCompound()
            .setString("Folio", id.toString());
        return s;
    }

    /** Writes how full it is on the item. */
    static void sum(ItemStack s) {
        UUID id = id(s, false);
        Folio f = id == null ? null : Folios.ALL.get(id);
        if (f == null || f.broken) return;
        NBTTagCompound t = s.getTagCompound();
        t.setLong("Items", f.used[AdnKey.ITEM]);
        for (int k = 1; k < AdnKey.KINDS; k++) if (f.used[k] > 0) t.setLong(k == AdnKey.FLUID ? "Fluid" : "Essentia", f.used[k]);
        else t.removeTag(k == AdnKey.FLUID ? "Fluid" : "Essentia");
        t.setInteger("Kinds", f.kinds());
        if (f.sealed) t.setBoolean("Sealed", true);
        else t.removeTag("Sealed");
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return super.getUnlocalizedName() + "." + FolioTier.KEYS[FolioTier.clamp(s.getItemDamage())];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        icons = new IIcon[FolioTier.COUNT];
        for (int i = 0; i < icons.length; i++) icons[i] = r.registerIcon(ValierTweaks.MODID + ":folio_" + FolioTier.KEYS[i]);
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int d) {
        return icons[FolioTier.clamp(d)];
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < FolioTier.COUNT; i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List tip, boolean more) {
        int d = FolioTier.clamp(s.getItemDamage());
        NBTTagCompound t = s.getTagCompound();
        if (t != null && t.hasKey("Items")) {
            tip.add(String.format("%,d kinds: %,d items", t.getInteger("Kinds"), t.getLong("Items")));
            if (t.hasKey("Fluid")) tip.add(String.format("%,d mB of fluid", t.getLong("Fluid")));
            if (t.hasKey("Essentia")) tip.add(String.format("%,d essentia", t.getLong("Essentia")));
        }
        else tip.add("Empty");
        if (t != null && t.hasKey("Sealed")) tip.add(EnumChatFormatting.AQUA + "Sealed: takes only the kinds it holds");
        tip.add(EnumChatFormatting.GRAY + String.format("Room for %,d items,", FolioTier.items(d)));
        tip.add(EnumChatFormatting.GRAY + String.format("%s buckets of fluid and %s essentia,", big(FolioTier.most(AdnKey.FLUID, d) / 1000), big(FolioTier.most(AdnKey.ESSENTIA, d))));
        tip.add(EnumChatFormatting.GRAY + String.format("of %,d kinds together", FolioTier.kinds(d)));
        tip.add(EnumChatFormatting.GRAY + "Goes into a Folio Vault. Keeps everything in it when moved.");
        tip.add(EnumChatFormatting.GRAY + "Right-click in the air: look into it from the hand.");
    }

    private static String big(long n) {
        return String.format("%,d", n);
    }
}
