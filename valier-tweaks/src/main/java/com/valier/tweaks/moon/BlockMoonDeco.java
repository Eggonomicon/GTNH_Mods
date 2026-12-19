package com.valier.tweaks.moon;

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

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Moon biomes' blocks (2.6.0), all surface: ground (dark mare soil, lunar moss, alien grass), crystal (impact glass,
 * glowing starglass), Silverwood planks and leaves, the glowcap's stem and glowing cap, and plants (starbloom, alien
 * fern, frost fern, moon reeds, glow-vine, Silverwood sapling). The Silverwood log and the floating pad have their own
 * classes.
 * <p>
 * None of them ticks except the sapling: the grass doesn't spread, the leaves don't decay, the plants don't grow. The
 * sapling grows a Silverwood tree on random ticks or with bone meal, with or without air (Galacticraft has no air rule
 * for plants; only torches and fire need air).
 */
public class BlockMoonDeco extends Block implements IGrowable {

    public static final int MARE = 0, MOSS = 1, IMPACT_GLASS = 2, STARGLASS = 3, GRASS = 4, PLANKS = 5, LEAVES = 6,
        STEM = 7, CAP = 8, STARBLOOM = 9, FERN = 10, FROST_FERN = 11, REEDS = 12, GLOWVINE = 13, SAPLING = 14;
    public static final String[] NAMES = { "mare_soil", "lunar_moss", "impact_glass", "starglass", "alien_grass",
        "silverwood_planks", "silverwood_leaves", "glowcap_stem", "glowcap_cap", "starbloom", "alien_fern", "frost_fern",
        "moon_reeds", "glow_vine", "silverwood_sapling" };
    private static final Material[] MATERIALS = { Material.ground, Material.grass, Material.glass, Material.glass,
        Material.grass, Material.wood, Material.leaves, Material.wood, Material.wood, Material.plants, Material.plants,
        Material.plants, Material.plants, Material.vine, Material.plants };

    public final int kind;
    @SideOnly(Side.CLIENT)
    private IIcon top, bottom;

    public BlockMoonDeco(int kind) {
        super(MATERIALS[kind]);
        this.kind = kind;
        setBlockName(ValierTweaks.MODID + "." + NAMES[kind]);
        setBlockTextureName(ValierTweaks.MODID + ":moon/" + NAMES[kind]);
        // 2.8.0 fix: Block's constructor sets light opacity and "opaque" from isOpaqueCube() before kind is set, so every
        // kind counted as a solid cube: plants and glass blocked the light (unlit ferns and reeds drew black).
        opaque = isOpaqueCube();
        setLightOpacity(isOpaqueCube() ? 255 : 0);
        switch (kind) {
            case MARE:
                setHardness(0.5F).setStepSound(soundTypeGravel);
                setHarvestLevel("shovel", 0);
                break;
            case MOSS:
            case GRASS:
                setHardness(0.6F).setStepSound(soundTypeGrass);
                setHarvestLevel("shovel", 0);
                break;
            case IMPACT_GLASS:
                setHardness(0.4F).setResistance(2F).setStepSound(soundTypeGlass);
                break;
            case STARGLASS:
                setHardness(0.4F).setResistance(2F).setStepSound(soundTypeGlass).setLightLevel(0.75F);
                break;
            case PLANKS:
                setHardness(2F).setResistance(5F).setStepSound(soundTypeWood);
                setHarvestLevel("axe", 0);
                break;
            case LEAVES:
                setHardness(0.2F).setLightOpacity(1).setStepSound(soundTypeGrass).setLightLevel(0.3F);
                break;
            case STEM:
                setHardness(0.4F).setStepSound(soundTypeWood);
                setHarvestLevel("axe", 0);
                break;
            case CAP:
                setHardness(0.3F).setStepSound(soundTypeWood).setLightLevel(1F);
                break;
            case STARBLOOM:
                setHardness(0F).setStepSound(soundTypeGrass).setLightLevel(0.6F);
                setBlockBounds(0.25F, 0F, 0.25F, 0.75F, 0.75F, 0.75F);
                break;
            case GLOWVINE:
                setHardness(0.2F).setStepSound(soundTypeGrass).setLightLevel(0.5F);
                setBlockBounds(0.15F, 0F, 0.15F, 0.85F, 1F, 0.85F);
                break;
            case SAPLING:
                setHardness(0F).setStepSound(soundTypeGrass).setTickRandomly(true);
                setBlockBounds(0.1F, 0F, 0.1F, 0.9F, 0.8F, 0.9F);
                break;
            default: // ferns and reeds
                setHardness(0F).setStepSound(soundTypeGrass);
                setBlockBounds(0.1F, 0F, 0.1F, 0.9F, kind == REEDS ? 1F : 0.8F, 0.9F);
        }
    }

    /** 2.8.0: grass (1) or foliage (2) takes the biome's tint; 0: its own colours. */
    private int tint() {
        switch (kind) {
            case MOSS:
            case GRASS:
                return 1;
            case LEAVES:
            case FERN:
            case FROST_FERN:
            case REEDS:
            case GLOWVINE:
            case SAPLING:
                return 2;
            default:
                return 0;
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int colorMultiplier(IBlockAccess w, int x, int y, int z) {
        int t = tint();
        return t == 0 ? 0xFFFFFF : BiomeTints.at(w, x, z, t == 1);
    }

    public boolean plant() {
        return kind >= STARBLOOM;
    }

    private boolean glass() {
        return kind == IMPACT_GLASS || kind == STARGLASS;
    }

    @Override
    public boolean isOpaqueCube() {
        return !glass() && !plant() && kind != LEAVES;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return !plant() && !glass();
    }

    @Override
    public int getRenderType() {
        return plant() ? 1 : 0;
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
        return plant() ? null : super.getCollisionBoundingBoxFromPool(w, x, y, z);
    }

    @Override
    public boolean isLadder(IBlockAccess w, int x, int y, int z, EntityLivingBase entity) {
        return kind == GLOWVINE;
    }

    @Override
    public boolean isLeaves(IBlockAccess w, int x, int y, int z) {
        return kind == LEAVES;
    }

    @Override
    public boolean isWood(IBlockAccess w, int x, int y, int z) {
        return kind == STEM;
    }

    @Override
    public Item getItemDropped(int meta, Random rand, int fortune) {
        if (kind == LEAVES) return rand.nextInt(20) == 0 ? Item.getItemFromBlock(ModBlocks.silverSapling) : null;
        return Item.getItemFromBlock(this);
    }

    @Override
    protected boolean canSilkHarvest() {
        return kind == LEAVES || super.canSilkHarvest();
    }

    // ---- plants: where they stand ----

    @Override
    public boolean canPlaceBlockAt(World w, int x, int y, int z) {
        return super.canPlaceBlockAt(w, x, y, z) && canBlockStay(w, x, y, z);
    }

    @Override
    public boolean canBlockStay(World w, int x, int y, int z) {
        if (!plant()) return true;
        if (kind == GLOWVINE) { // hangs from a block or vine above, or clings to a wall beside it
            if (w.getBlock(x, y + 1, z) == this || w.isSideSolid(x, y + 1, z, ForgeDirection.DOWN)) return true;
            return w.isSideSolid(x + 1, y, z, ForgeDirection.WEST) || w.isSideSolid(x - 1, y, z, ForgeDirection.EAST)
                || w.isSideSolid(x, y, z + 1, ForgeDirection.NORTH) || w.isSideSolid(x, y, z - 1, ForgeDirection.SOUTH);
        }
        if (kind == REEDS && w.getBlock(x, y - 1, z) == this) return true;
        return w.isSideSolid(x, y - 1, z, ForgeDirection.UP);
    }

    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, Block neighbour) {
        if (plant() && !canBlockStay(w, x, y, z)) {
            dropBlockAsItem(w, x, y, z, w.getBlockMetadata(x, y, z), 0);
            w.setBlockToAir(x, y, z);
        }
    }

    // ---- the sapling ----

    @Override
    public void updateTick(World w, int x, int y, int z, Random rand) {
        if (kind == SAPLING && !w.isRemote && rand.nextInt(7) == 0) grow(w, x, y, z, rand);
    }

    private void grow(World w, int x, int y, int z, Random rand) {
        w.setBlockToAir(x, y, z);
        if (!MoonFeatures.silverwood(w, rand, x, y, z, false)) w.setBlock(x, y, z, this, 0, 4);
    }

    @Override
    public boolean func_149851_a(World w, int x, int y, int z, boolean client) { // can grow
        return kind == SAPLING;
    }

    @Override
    public boolean func_149852_a(World w, Random rand, int x, int y, int z) { // bone meal takes
        return kind == SAPLING && rand.nextFloat() < 0.45F;
    }

    @Override
    public void func_149853_b(World w, Random rand, int x, int y, int z) { // bone meal grows it
        if (kind == SAPLING) grow(w, x, y, z, rand);
    }

    // ---- textures ----

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        boolean sided = kind == MOSS || kind == GRASS || kind == STEM || kind == CAP;
        blockIcon = reg.registerIcon(getTextureName() + (kind == MOSS || kind == GRASS ? "_side" : ""));
        top = sided ? reg.registerIcon(getTextureName() + "_top") : blockIcon;
        bottom = kind == MOSS || kind == GRASS ? reg.registerIcon(ValierTweaks.MODID + ":moon/moon_dirt")
            : kind == CAP ? reg.registerIcon(getTextureName() + "_gills") : kind == STEM ? top : blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == 1 ? top : side == 0 ? bottom : blockIcon;
    }
}
