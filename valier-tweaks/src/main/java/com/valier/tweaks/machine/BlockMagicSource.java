package com.valier.tweaks.machine;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 2.18.0: Ember Well (metadata 0) and Aetheric Condenser (1), see {@link TileMagicSource}. */
public class BlockMagicSource extends BlockContainer {

    public static final String[] NAMES = { "ember_well", "aetheric_condenser" }, TITLES = { "Ember Well", "Aetheric Condenser" };

    @SideOnly(Side.CLIENT)
    private IIcon[] side, top;

    public BlockMagicSource() {
        super(Material.rock);
        setHardness(3.0F);
        setResistance(15.0F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 0);
        setLightOpacity(0);
        setLightLevel(0.7F);
        setBlockName(ValierTweaks.MODID + ".magic_source");
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return new TileMagicSource();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        side = new IIcon[2];
        top = new IIcon[2];
        for (int i = 0; i < 2; i++) {
            side[i] = r.registerIcon(ValierTweaks.MODID + ":" + NAMES[i]);
            top[i] = r.registerIcon(ValierTweaks.MODID + ":" + NAMES[i] + "_top");
        }
        blockIcon = side[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int s, int meta) {
        return s <= 1 ? top[meta & 1] : side[meta & 1];
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public int damageDropped(int meta) {
        return meta & 1;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        if (MachineProfile.gregTech() || MagicFuels.emberShard() != null) list.add(new ItemStack(item, 1, 0));
        if (MachineProfile.gregTech() || cpw.mods.fml.common.Loader.isModLoaded("Thaumcraft")) list.add(new ItemStack(item, 1, 1));
    }

    @Override
    public boolean isSideSolid(IBlockAccess w, int x, int y, int z, net.minecraftforge.common.util.ForgeDirection s) {
        return true;
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileMagicSource && placer instanceof EntityPlayer) ((TileMagicSource) te).owner = placer.getUniqueID();
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileMagicSource && !w.isRemote) ((TileMagicSource) te).dropAll();
        super.breakBlock(w, x, y, z, b, meta);
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int s, float hx, float hy, float hz) {
        if (w.isRemote) return true;
        if (LootSpawners.mayChange(p, w, x, y, z)) p.openGui(ValierTweaks.instance, ValierGui.MAGIC_SOURCE, w, x, y, z);
        else p.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "You can't change this: it's protected."));
        return true;
    }
}
