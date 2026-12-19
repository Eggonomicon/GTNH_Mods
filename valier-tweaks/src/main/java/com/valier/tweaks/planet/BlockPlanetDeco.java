package com.valier.tweaks.planet;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.moon.BiomeTints;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 2.9.0: the surface blocks of Mars, Phobos and Deimos, one class for them all (as the Moon's {@link
 * com.valier.tweaks.moon.BlockMoonDeco}), each made from a {@link Shape}: turf, soil, stone, a pillar, glass, glowing
 * glass, planks, leaves, a stem, a glowing cap, a plant, a wall plant, a hanging vine or a sapling. Turf, leaves and
 * plants can take their biome's tint ({@link BiomeTints}).
 * <p>
 * None of them ticks except the saplings: turf doesn't spread, leaves don't decay, plants don't grow. Plants grow with
 * or without air, as on the Moon.
 */
public class BlockPlanetDeco extends Block implements IGrowable {

    public enum Shape {
        TURF,
        SOIL,
        STONE,
        PILLAR,
        GLASS,
        PLANKS,
        LEAVES,
        STEM,
        CAP,
        PLANT,
        WALL_PLANT,
        VINE,
        SAPLING
    }

    public final Shape shape;
    public final String name;
    /** 0: its own colours; 1: the biome's grass tint; 2: its foliage tint. */
    final int tint;
    /** The colour its item shows (a tinted block's usual tint). */
    final int itemColour;
    /** The soil texture under turf; the tree a sapling grows; the leaves' sapling. */
    String soil;
    PlanetFeatures.Tree tree;
    Block sapling;
    /** Reeds stack: a plant that may stand on itself. */
    boolean stacks;
    @SideOnly(Side.CLIENT)
    private IIcon top, bottom;

    private static Material material(Shape s) {
        switch (s) {
            case TURF:
                return Material.grass;
            case SOIL:
                return Material.ground;
            case GLASS:
                return Material.glass;
            case PLANKS:
            case STEM:
            case CAP:
                return Material.wood;
            case LEAVES:
                return Material.leaves;
            case VINE:
            case WALL_PLANT:
                return Material.vine;
            case PLANT:
            case SAPLING:
                return Material.plants;
            default:
                return Material.rock;
        }
    }

    public BlockPlanetDeco(String name, Shape shape, int tint, int itemColour, float light) {
        super(material(shape));
        this.name = name;
        this.shape = shape;
        this.tint = tint;
        this.itemColour = itemColour;
        setBlockName(ValierTweaks.MODID + "." + name);
        setBlockTextureName(ValierTweaks.MODID + ":planet/" + name);
        opaque = isOpaqueCube(); // Block's constructor read isOpaqueCube() before shape was set
        setLightOpacity(isOpaqueCube() ? 255 : 0);
        if (light > 0) setLightLevel(light);
        switch (shape) {
            case TURF:
                setHardness(0.6F).setStepSound(soundTypeGrass);
                setHarvestLevel("shovel", 0);
                break;
            case SOIL:
                setHardness(0.5F).setStepSound(soundTypeGravel);
                setHarvestLevel("shovel", 0);
                break;
            case STONE:
            case PILLAR:
                setHardness(1.5F).setResistance(10F).setStepSound(soundTypeStone);
                setHarvestLevel("pickaxe", 0);
                break;
            case GLASS:
                setHardness(0.4F).setResistance(2F).setStepSound(soundTypeGlass);
                break;
            case PLANKS:
                setHardness(2F).setResistance(5F).setStepSound(soundTypeWood);
                setHarvestLevel("axe", 0);
                break;
            case LEAVES:
                setHardness(0.2F).setLightOpacity(1).setStepSound(soundTypeGrass);
                break;
            case STEM:
            case CAP:
                setHardness(0.4F).setStepSound(soundTypeWood);
                setHarvestLevel("axe", 0);
                break;
            case VINE:
            case WALL_PLANT:
                setHardness(0.2F).setStepSound(soundTypeGrass);
                setBlockBounds(0.15F, 0F, 0.15F, 0.85F, 1F, 0.85F);
                break;
            case SAPLING:
                setHardness(0F).setStepSound(soundTypeGrass).setTickRandomly(true);
                setBlockBounds(0.1F, 0F, 0.1F, 0.9F, 0.8F, 0.9F);
                break;
            default: // plants
                setHardness(0F).setStepSound(soundTypeGrass);
                setBlockBounds(0.1F, 0F, 0.1F, 0.9F, 0.8F, 0.9F);
        }
    }

    BlockPlanetDeco soil(String texture) {
        soil = texture;
        return this;
    }

    BlockPlanetDeco slippery() {
        slipperiness = 0.98F;
        return this;
    }

    public boolean plant() {
        return shape == Shape.PLANT || shape == Shape.WALL_PLANT || shape == Shape.VINE || shape == Shape.SAPLING;
    }

    @Override
    public boolean isOpaqueCube() {
        return shape != null && !plant() && shape != Shape.GLASS && shape != Shape.LEAVES;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return !plant() && shape != Shape.GLASS;
    }

    @Override
    public int getRenderType() {
        return plant() ? 1 : 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderBlockPass() {
        return shape == Shape.GLASS ? 1 : 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockAccess w, int x, int y, int z, int side) {
        if (shape == Shape.GLASS && w.getBlock(x, y, z) == this) return false;
        return super.shouldSideBeRendered(w, x, y, z, side);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int colorMultiplier(IBlockAccess w, int x, int y, int z) {
        return tint == 0 ? 0xFFFFFF : BiomeTints.at(w, x, z, tint == 1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderColor(int meta) {
        return itemColour;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getBlockColor() {
        return itemColour;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) {
        return plant() ? null : super.getCollisionBoundingBoxFromPool(w, x, y, z);
    }

    @Override
    public boolean isLadder(IBlockAccess w, int x, int y, int z, EntityLivingBase entity) {
        return shape == Shape.VINE;
    }

    @Override
    public boolean isLeaves(IBlockAccess w, int x, int y, int z) {
        return shape == Shape.LEAVES;
    }

    @Override
    public boolean isWood(IBlockAccess w, int x, int y, int z) {
        return shape == Shape.STEM;
    }

    @Override
    public Item getItemDropped(int meta, Random rand, int fortune) {
        if (shape == Shape.LEAVES) return sapling != null && rand.nextInt(20) == 0 ? Item.getItemFromBlock(sapling) : null;
        return Item.getItemFromBlock(this);
    }

    @Override
    protected boolean canSilkHarvest() {
        return shape == Shape.LEAVES || super.canSilkHarvest();
    }

    // ---- plants: where they stand ----

    @Override
    public boolean canPlaceBlockAt(World w, int x, int y, int z) {
        return super.canPlaceBlockAt(w, x, y, z) && canBlockStay(w, x, y, z);
    }

    @Override
    public boolean canBlockStay(World w, int x, int y, int z) {
        if (!plant()) return true;
        if (shape == Shape.VINE) { // hangs from a block or vine above, or clings to a wall beside it
            if (w.getBlock(x, y + 1, z) == this || w.isSideSolid(x, y + 1, z, ForgeDirection.DOWN)) return true;
            return clings(w, x, y, z);
        }
        if (shape == Shape.WALL_PLANT) return clings(w, x, y, z) || w.isSideSolid(x, y - 1, z, ForgeDirection.UP);
        if (stacks && w.getBlock(x, y - 1, z) == this) return true;
        return w.isSideSolid(x, y - 1, z, ForgeDirection.UP);
    }

    private static boolean clings(World w, int x, int y, int z) {
        return w.isSideSolid(x + 1, y, z, ForgeDirection.WEST) || w.isSideSolid(x - 1, y, z, ForgeDirection.EAST)
            || w.isSideSolid(x, y, z + 1, ForgeDirection.NORTH) || w.isSideSolid(x, y, z - 1, ForgeDirection.SOUTH);
    }

    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, Block neighbour) {
        if (plant() && !canBlockStay(w, x, y, z)) {
            dropBlockAsItem(w, x, y, z, w.getBlockMetadata(x, y, z), 0);
            w.setBlockToAir(x, y, z);
        }
    }

    // ---- saplings ----

    @Override
    public void updateTick(World w, int x, int y, int z, Random rand) {
        if (shape == Shape.SAPLING && !w.isRemote && rand.nextInt(7) == 0) grow(w, x, y, z, rand);
    }

    private void grow(World w, int x, int y, int z, Random rand) {
        if (tree == null) return;
        w.setBlockToAir(x, y, z);
        if (!PlanetFeatures.grow(tree, w, rand, x, y, z)) w.setBlock(x, y, z, this, 0, 4);
    }

    @Override
    public boolean func_149851_a(World w, int x, int y, int z, boolean client) { // can grow
        return shape == Shape.SAPLING;
    }

    @Override
    public boolean func_149852_a(World w, Random rand, int x, int y, int z) { // bone meal takes
        return shape == Shape.SAPLING && rand.nextFloat() < 0.45F;
    }

    @Override
    public void func_149853_b(World w, Random rand, int x, int y, int z) { // bone meal grows it
        if (shape == Shape.SAPLING) grow(w, x, y, z, rand);
    }

    // ---- textures ----

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        String t = getTextureName();
        boolean sided = shape == Shape.TURF || shape == Shape.STEM || shape == Shape.PILLAR || shape == Shape.CAP;
        blockIcon = reg.registerIcon(t + (shape == Shape.TURF ? "_side" : ""));
        top = sided ? reg.registerIcon(t + "_top") : blockIcon;
        bottom = shape == Shape.TURF ? reg.registerIcon(ValierTweaks.MODID + ":planet/" + soil) : sided && shape != Shape.CAP ? top : blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == 1 ? top : side == 0 ? bottom : blockIcon;
    }
}
