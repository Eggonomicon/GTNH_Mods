package com.valier.tweaks.moon;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Moon biomes' five blocks (2.6.0), all surface decoration: dark mare regolith and lunar moss (top layer only),
 * impact glass, glowing starglass crystal, and moonbloom fungus (a glowing plant). Each drops itself.
 */
public class BlockMoonDeco extends Block {

    public static final int MARE = 0, MOSS = 1, IMPACT_GLASS = 2, STARGLASS = 3, MOONBLOOM = 4;
    public static final String[] NAMES = { "mare_regolith", "lunar_moss", "impact_glass", "starglass", "moonbloom" };
    private static final Material[] MATERIALS = { Material.ground, Material.grass, Material.glass, Material.glass,
        Material.plants };

    public final int kind;
    @SideOnly(Side.CLIENT)
    private IIcon top, bottom;

    public BlockMoonDeco(int kind) {
        super(MATERIALS[kind]);
        this.kind = kind;
        setBlockName(ValierTweaks.MODID + "." + NAMES[kind]);
        setBlockTextureName(ValierTweaks.MODID + ":moon/" + NAMES[kind]);
        switch (kind) {
            case MARE:
                setHardness(0.5F).setStepSound(soundTypeGravel);
                setHarvestLevel("shovel", 0);
                break;
            case MOSS:
                setHardness(0.6F).setStepSound(soundTypeGrass);
                setHarvestLevel("shovel", 0);
                break;
            case IMPACT_GLASS:
                setHardness(0.4F).setResistance(2F).setStepSound(soundTypeGlass);
                break;
            case STARGLASS:
                setHardness(0.4F).setResistance(2F).setStepSound(soundTypeGlass).setLightLevel(0.75F);
                break;
            default: // moonbloom
                setHardness(0F).setStepSound(soundTypeGrass).setLightLevel(0.6F);
                setBlockBounds(0.2F, 0F, 0.2F, 0.8F, 0.7F, 0.8F);
        }
    }

    private boolean glass() {
        return kind == IMPACT_GLASS || kind == STARGLASS;
    }

    @Override
    public boolean isOpaqueCube() {
        return !glass() && kind != MOONBLOOM;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return kind != MOONBLOOM && !glass();
    }

    @Override
    public int getRenderType() {
        return kind == MOONBLOOM ? 1 : 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderBlockPass() {
        return glass() ? 1 : 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockAccess w, int x, int y, int z, int side) {
        if (glass() && w.getBlock(x, y, z) == this) return false; // no faces between two of the same glass
        return super.shouldSideBeRendered(w, x, y, z, side);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) {
        return kind == MOONBLOOM ? null : super.getCollisionBoundingBoxFromPool(w, x, y, z);
    }

    @Override
    public Item getItemDropped(int meta, Random rand, int fortune) {
        return Item.getItemFromBlock(this);
    }

    @Override
    public boolean canPlaceBlockAt(World w, int x, int y, int z) {
        return super.canPlaceBlockAt(w, x, y, z) && (kind != MOONBLOOM || canBlockStay(w, x, y, z));
    }

    @Override
    public boolean canBlockStay(World w, int x, int y, int z) {
        return kind != MOONBLOOM || w.isSideSolid(x, y - 1, z, ForgeDirection.UP);
    }

    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, Block neighbour) {
        if (kind == MOONBLOOM && !canBlockStay(w, x, y, z)) {
            dropBlockAsItem(w, x, y, z, w.getBlockMetadata(x, y, z), 0);
            w.setBlockToAir(x, y, z);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon(getTextureName() + (kind == MOSS ? "_side" : ""));
        top = kind == MOSS ? reg.registerIcon(getTextureName() + "_top") : blockIcon;
        bottom = kind == MOSS ? reg.registerIcon(ValierTweaks.MODID + ":moon/" + NAMES[MARE] + "_light") : blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == 1 ? top : side == 0 ? bottom : blockIcon;
    }
}
