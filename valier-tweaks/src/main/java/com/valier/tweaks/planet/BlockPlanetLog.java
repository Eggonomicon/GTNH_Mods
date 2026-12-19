package com.valier.tweaks.planet;

import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 2.9.0: the planets' logs (Emberwood, Marsglow, Duskwillow), as the Moon's Silverwood log. */
public class BlockPlanetLog extends BlockRotatedPillar {

    public final String name;

    public BlockPlanetLog(String name) {
        super(Material.wood);
        this.name = name;
        setBlockName(ValierTweaks.MODID + "." + name);
        setBlockTextureName(ValierTweaks.MODID + ":planet/" + name);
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
