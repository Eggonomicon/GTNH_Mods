package com.valier.tweaks.moon;

import net.minecraft.block.BlockLilyPad;
import net.minecraft.world.IBlockAccess;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The floating pad (2.6.0): a pale, faintly glowing pad on the Mare Lakes' water, placed like a lily pad. */
public class BlockFloatingPad extends BlockLilyPad {

    public BlockFloatingPad() {
        setBlockName(ValierTweaks.MODID + ".floating_pad");
        setBlockTextureName(ValierTweaks.MODID + ":moon/floating_pad");
        setHardness(0F);
        setStepSound(soundTypeGrass);
        setLightLevel(0.3F);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getBlockColor() {
        return 0xFFFFFF;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderColor(int meta) {
        return 0xFFFFFF;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int colorMultiplier(IBlockAccess w, int x, int y, int z) {
        return 0xFFFFFF; // the texture's own colours, not tinted by the biome
    }
}
