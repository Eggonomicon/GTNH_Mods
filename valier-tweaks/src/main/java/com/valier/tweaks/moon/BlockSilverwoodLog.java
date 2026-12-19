package com.valier.tweaks.moon;

import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The Silverwood log (2.6.0): pale bark, placed like any log in three directions. Ore-dictionary logWood. */
public class BlockSilverwoodLog extends BlockRotatedPillar {

    public BlockSilverwoodLog() {
        super(Material.wood);
        setBlockName(ValierTweaks.MODID + ".silverwood_log");
        setBlockTextureName(ValierTweaks.MODID + ":moon/silverwood_log");
        setHardness(2F);
        setStepSound(soundTypeWood);
        setHarvestLevel("axe", 0);
    }

    @Override
    @SideOnly(Side.CLIENT)
    protected IIcon getSideIcon(int meta) {
        return blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon(getTextureName());
        field_150164_N = reg.registerIcon(getTextureName() + "_top");
    }

    @Override
    public boolean isWood(IBlockAccess w, int x, int y, int z) {
        return true;
    }

    @Override
    public boolean canSustainLeaves(IBlockAccess w, int x, int y, int z) {
        return true;
    }
}
