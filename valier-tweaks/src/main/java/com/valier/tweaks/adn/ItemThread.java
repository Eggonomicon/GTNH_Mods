package com.valier.tweaks.adn;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** An Astral Thread: from an Arcane Envoy to a machine anywhere, instead of a tunnel. It is not used up. */
public class ItemThread extends Item {

    public ItemThread() {
        setMaxStackSize(1);
        setUnlocalizedName(ValierTweaks.MODID + ".astral_thread");
        setTextureName(ValierTweaks.MODID + ":astral_thread");
    }

    @Override
    public boolean onItemUseFirst(ItemStack s, EntityPlayer p, World w, int x, int y, int z, int side, float hx, float hy, float hz) {
        if (w.isRemote) return false; // the server does it
        if (!LootSpawners.mayChange(p, w, x, y, z)) {
            BlockAdn.tell(p, EnumChatFormatting.RED, "You can't use this: it's protected.");
            return true;
        }
        AdnNet.Place here = new AdnNet.Place(w.provider.dimensionId, x, y, z);
        if (w.getTileEntity(x, y, z) instanceof TileEnvoy) {
            NBTTagCompound t = new NBTTagCompound();
            t.setIntArray("Envoy", new int[] { here.dim, x, y, z });
            s.setTagCompound(t);
            BlockAdn.tell(p, EnumChatFormatting.GREEN, "This Envoy holds the Thread's end. Now right-click its machines.");
            return true;
        }
        int[] a = s.hasTagCompound() ? s.getTagCompound()
            .getIntArray("Envoy") : new int[0];
        if (a.length != 4) {
            BlockAdn.tell(p, EnumChatFormatting.YELLOW, "Right-click an Arcane Envoy first, then its machines.");
            return true;
        }
        TileAdn e = AdnNets.at(new AdnNet.Place(a[0], a[1], a[2], a[3]));
        if (!(e instanceof TileEnvoy) || !LootSpawners.mayChange(p, e.getWorldObj(), a[1], a[2], a[3])) {
            BlockAdn.tell(p, EnumChatFormatting.RED, "The Thread's Envoy is gone or its chunk isn't loaded.");
            return true;
        }
        BlockAdn.tell(p, EnumChatFormatting.GREEN, ((TileEnvoy) e).tie(here, side));
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List tip, boolean more) {
        int[] a = s.hasTagCompound() ? s.getTagCompound()
            .getIntArray("Envoy") : new int[0];
        String g = EnumChatFormatting.GRAY.toString();
        if (a.length == 4) tip.add("From the Envoy at " + new AdnNet.Place(a[0], a[1], a[2], a[3]));
        tip.add(g + "Right-click an Arcane Envoy, then up to " + TileEnvoy.FAR + " machines,");
        tip.add(g + "however far away, in any dimension. Again: lets go.");
    }
}
