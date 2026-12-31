package com.valier.tweaks.storage;

import java.util.ArrayList;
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
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 2.14.0: the Valier Fluid Barrel and the Valier Essentia Barrel (metadata: the tier, Basic to LuV, {@link BarrelTier};
 * the look, {@link BarrelSkin}, in the tile). The item barrels' sides and lid in every skin, and their own front: the
 * label panel tinted blue (fluid) or violet (essentia), where the fluid or aspect and how full it is are drawn.
 * Right-click with a bucket, cell or tank item (fluid) or a phial (essentia) fills or empties it; sneak + right-click
 * with an empty hand opens its menu; a Barrel Upgrade makes it the next tier; a wrench (sneaking) picks it up with
 * what it holds. Broken any way, it drops as an item holding what it held.
 */
public class BlockTankBarrel extends BlockContainer {

    public static final int FLUID = 0, ESSENTIA = 1;
    public static final String[] KINDS = { "fluid", "essentia" };

    public final int kind;
    @SideOnly(Side.CLIENT)
    private IIcon[][] side, top, front;

    public BlockTankBarrel(int kind) {
        super(Material.wood);
        this.kind = kind;
        setHardness(2.5F);
        setResistance(15.0F);
        setStepSound(soundTypeWood);
        setHarvestLevel("axe", 0);
        setBlockName(ValierTweaks.MODID + "." + KINDS[kind] + "_barrel");
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        TileTankBarrel t = kind == FLUID ? new TileFluidBarrel() : Tc.essentia();
        t.tier = tier(meta);
        return t;
    }

    public static int tier(int meta) {
        return meta == BarrelTier.CREATIVE ? BarrelTier.LUV : BarrelTier.clamp(meta);
    }

    @Override
    public int damageDropped(int meta) {
        return tier(meta);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int t : BarrelTier.ALL) list.add(new ItemStack(item, 1, t));
    }

    // ---- looks ------------------------------------------------------------------------------------------------------

    /** 2.28.0: a plain cube, with the Arcane look's seals over it. */
    @Override
    public int getRenderType() {
        return com.valier.tweaks.ModBlocks.barrelRender;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        com.valier.tweaks.client.RenderBarrelBlock.register(r);
        side = new IIcon[BarrelSkin.COUNT][BarrelTier.METAS];
        top = new IIcon[BarrelSkin.COUNT][BarrelTier.METAS];
        front = new IIcon[BarrelSkin.COUNT][BarrelTier.METAS];
        for (int k = 0; k < BarrelSkin.COUNT; k++) {
            String name = ValierTweaks.MODID + ":barrel_" + BarrelSkin.KEYS[k];
            String own = ValierTweaks.MODID + ":" + KINDS[kind] + "_barrel_" + BarrelSkin.KEYS[k];
            for (int t : BarrelTier.ALL) {
                side[k][t] = r.registerIcon(name + "side_" + t);
                top[k][t] = r.registerIcon(name + "top_" + t);
                front[k][t] = r.registerIcon(own + "front_" + t);
            }
        }
        blockIcon = side[0][0];
    }

    /** As an item: its label faces south. The skin is {@link BlockBarrel#itemSkin} (set by the item renderer). */
    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int s, int meta) {
        return icon(s, tier(meta), 3, BlockBarrel.itemSkin);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess w, int x, int y, int z, int s) {
        TileEntity te = w.getTileEntity(x, y, z);
        TileTankBarrel b = te instanceof TileTankBarrel ? (TileTankBarrel) te : null;
        return icon(s, tier(w.getBlockMetadata(x, y, z)), b != null ? b.facing : 3, b != null ? b.skin : 0);
    }

    @SideOnly(Side.CLIENT)
    private IIcon icon(int s, int t, int facing, int skin) {
        int k = BarrelSkin.clamp(skin);
        if (s == 0 || s == 1) return top[k][t];
        return s == facing ? front[k][t] : side[k][t];
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileTankBarrel)) return;
        int dir = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        ((TileTankBarrel) te).facing = new int[] { 2, 5, 3, 4 }[dir];
    }

    /** An essentia barrel looks again whether a Thaumcraft tube or alembic is beside it. */
    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, Block b) {
        if (w.isRemote || kind != ESSENTIA) return;
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileTankBarrel) ((TileTankBarrel) te).neighbourChanged();
    }

    /**
     * Only loaded with Thaumcraft: naming the essentia barrel's tile in this block's own methods made the JVM load it
     * (and Thaumcraft's interfaces) to check them, so the mod didn't start without Thaumcraft.
     */
    private static final class Tc {

        static TileTankBarrel essentia() {
            return new TileEssentiaBarrel();
        }
    }

    // ---- clicks -----------------------------------------------------------------------------------------------------

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer player, int s, float hx, float hy, float hz) {
        if (w.isRemote) return true;
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileTankBarrel) TankBarrelClicks.rightClick(player, (TileTankBarrel) te);
        return true;
    }

    /** However it goes: it drops as an item holding what it held. */
    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        TileEntity te = w.getTileEntity(x, y, z);
        // restoringBlockSnapshots: Forge is undoing a placement another mod cancelled, and the player kept the item.
        if (!w.isRemote && !w.restoringBlockSnapshots && te instanceof TileTankBarrel && !((TileTankBarrel) te).pickedUp)
            LootSpawners.dropAt(w, x, y, z, TankBarrelClicks.toItem((TileTankBarrel) te));
        if (te instanceof TileTankBarrel) BarrelSync.essentiaPulls((TileTankBarrel) te, false);
        super.breakBlock(w, x, y, z, block, meta);
    }

    @Override
    public ArrayList<ItemStack> getDrops(World w, int x, int y, int z, int meta, int fortune) {
        return new ArrayList<>(); // breakBlock dropped it, with what it held
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(x, y, z);
        return BarrelSkin.set(new ItemStack(this, 1, tier(w.getBlockMetadata(x, y, z))),
            te instanceof TileTankBarrel ? ((TileTankBarrel) te).skin : BarrelSkin.CLASSIC);
    }

    @Override
    public boolean hasComparatorInputOverride() {
        return true;
    }

    @Override
    public int getComparatorInputOverride(World w, int x, int y, int z, int s) {
        TileEntity te = w.getTileEntity(x, y, z);
        return te instanceof TileTankBarrel && !w.isRemote ? ((TileTankBarrel) te).comparator() : 0;
    }
}
