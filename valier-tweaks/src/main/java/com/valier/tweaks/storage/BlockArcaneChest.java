package com.valier.tweaks.storage;

import java.util.ArrayList;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 2.28.0: the Arcane Compressed Chest ({@link TileArcaneChest}). Its body is in the chunk's mesh, its lid and light are drawn
 * by {@code client.RenderArcaneBlock}. Broken, blown up or taken off with a wrench (sneaking), it keeps what it holds.
 */
public class BlockArcaneChest extends BlockContainer {

    public BlockArcaneChest() {
        super(Material.iron);
        setHardness(3.0F);
        setResistance(15.0F);
        setStepSound(soundTypeMetal);
        setLightLevel(.45F);
        setBlockName(ValierTweaks.MODID + ".arcane_chest");
        setBlockBounds(.04F, 0, .04F, .96F, .95F, .96F);
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return new TileArcaneChest();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        blockIcon = r.registerIcon(ValierTweaks.MODID + ":pipe_plate"); // as it breaks
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return blockIcon;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return ModBlocks.arcaneRender;
    }

    /** Its front looks at who placed it. */
    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileArcaneChest)) return;
        ((TileArcaneChest) te).facing = new int[] { 2, 5, 3, 4 }[MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3];
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy, float hz) {
        if (w.isRemote) return true;
        if (!LootSpawners.mayChange(p, w, x, y, z)) BarrelClicks.tell(p, EnumChatFormatting.RED, "You can't open this chest: it's protected.");
        else p.openGui(ValierTweaks.instance, ValierGui.CHEST, w, x, y, z);
        return true;
    }

    /** Sneak + right-click with a wrench: it comes off with what it holds. */
    static void pickUp(EntityPlayer p, TileArcaneChest t, ItemStack wrench) {
        World w = t.getWorldObj();
        int x = t.xCoord, y = t.yCoord, z = t.zCoord;
        if (!LootSpawners.mayChange(p, w, x, y, z)) {
            BarrelClicks.tell(p, EnumChatFormatting.RED, "You can't change this chest: it's protected.");
            return;
        }
        ItemStack s = t.toItem();
        t.pickedUp = true;
        w.playAuxSFX(2001, x, y, z, Block.getIdFromBlock(ModBlocks.arcaneChest));
        w.setBlockToAir(x, y, z);
        LootSpawners.give(p, s);
        LootSpawners.wrenchUsed(wrench, p, x, y, z);
    }

    /** However it goes, it drops as an item that knows what it holds. */
    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        TileEntity te = w.getTileEntity(x, y, z);
        // restoringBlockSnapshots: Forge is undoing a placement another mod cancelled, and the player kept the item
        if (!w.isRemote && !w.restoringBlockSnapshots && te instanceof TileArcaneChest && !((TileArcaneChest) te).pickedUp)
            LootSpawners.dropAt(w, x, y, z, ((TileArcaneChest) te).toItem());
        super.breakBlock(w, x, y, z, block, meta);
    }

    @Override
    public ArrayList<ItemStack> getDrops(World w, int x, int y, int z, int meta, int fortune) {
        return new ArrayList<>(); // breakBlock dropped it
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World w, int x, int y, int z) {
        return new ItemStack(this);
    }

    /** The lid opens. */
    @Override
    public boolean onBlockEventReceived(World w, int x, int y, int z, int id, int v) {
        TileEntity te = w.getTileEntity(x, y, z);
        return te != null && te.receiveClientEvent(id, v);
    }

    @Override
    public boolean hasComparatorInputOverride() {
        return true;
    }

    @Override
    public int getComparatorInputOverride(World w, int x, int y, int z, int side) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileArcaneChest) || w.isRemote) return 0;
        ((TileArcaneChest) te).kinds();
        return ((TileArcaneChest) te).level();
    }
}
