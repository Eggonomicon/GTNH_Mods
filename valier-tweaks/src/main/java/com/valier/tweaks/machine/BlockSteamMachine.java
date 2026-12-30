package com.valier.tweaks.machine;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 2.19.0: the steam machines' controllers; metadata is the {@link SteamKind}. */
public class BlockSteamMachine extends BlockArcaneBoiler {

    @SideOnly(Side.CLIENT)
    private IIcon[] fronts;

    public BlockSteamMachine() {
        super("steam_machine");
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return new TileSteamMachine();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        super.registerBlockIcons(r);
        fronts = new IIcon[SteamKind.ALL.length];
        for (SteamKind k : SteamKind.ALL) fronts[k.ordinal()] = r.registerIcon(ValierTweaks.MODID + ":" + k.id + "_front");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int s, int meta) {
        return s == 3 ? fronts[SteamKind.of(meta)
            .ordinal()] : blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess w, int x, int y, int z, int s) {
        TileMachine b = at(w, x, y, z);
        return b != null && s == b.facing ? getIcon(3, w.getBlockMetadata(x, y, z)) : blockIcon;
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (SteamKind k : SteamKind.ALL) if (MachineProfile.supported(k)) list.add(new ItemStack(item, 1, k.ordinal()));
    }
}
