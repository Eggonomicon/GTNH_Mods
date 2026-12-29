package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 2.18.0: the Arcane Boiler's controller block ({@link TileArcaneBoiler}); right-click for its menu, or with water. Since 2.19.0 the
 * steam machines' ({@link BlockSteamMachine}) builds on it. */
public class BlockArcaneBoiler extends BlockContainer {

    @SideOnly(Side.CLIENT)
    private IIcon front, side;

    public BlockArcaneBoiler() {
        this("arcane_boiler");
    }

    BlockArcaneBoiler(String name) {
        super(Material.rock);
        setHardness(3.0F);
        setResistance(15.0F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 0);
        setLightOpacity(0);
        setBlockName(ValierTweaks.MODID + "." + name);
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return new TileArcaneBoiler();
    }

    static TileMachine at(IBlockAccess w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(x, y, z);
        return te instanceof TileMachine ? (TileMachine) te : null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        front = r.registerIcon(ValierTweaks.MODID + ":arcane_boiler_front");
        side = blockIcon = r.registerIcon(ValierTweaks.MODID + ":arcane_casing");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int s, int meta) {
        return s == 3 ? front : side;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess w, int x, int y, int z, int s) {
        TileMachine b = at(w, x, y, z);
        return b != null && s == b.facing ? front : side;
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
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockAccess w, int x, int y, int z, int s) {
        ForgeDirection d = ForgeDirection.getOrientation(s);
        TileMachine b = at(w, x - d.offsetX, y - d.offsetY, z - d.offsetZ);
        return (b == null || b.length <= 0) && !w.getBlock(x, y, z)
            .isOpaqueCube();
    }

    @Override
    public boolean isSideSolid(IBlockAccess w, int x, int y, int z, ForgeDirection side) {
        return true;
    }

    @Override
    public int getLightValue(IBlockAccess w, int x, int y, int z) {
        TileMachine b = at(w, x, y, z);
        return b != null && b.working() ? 14 : 0;
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        TileMachine b = at(w, x, y, z);
        if (b == null) return;
        b.facing = new int[] { 2, 5, 3, 4 }[MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3];
        if (placer instanceof EntityPlayer) b.owner = placer.getUniqueID();
        w.markBlockForUpdate(x, y, z);
    }

    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, Block n) {
        TileMachine b = w.isRemote ? null : at(w, x, y, z);
        if (b != null) b.lookAround();
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        TileMachine b = at(w, x, y, z);
        if (b != null && !w.isRemote) {
            if (b.length > 0) b.unform();
            b.dropAll();
        }
        super.breakBlock(w, x, y, z, block, meta);
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int s, float hx, float hy, float hz) {
        if (w.isRemote) return true;
        TileMachine b = at(w, x, y, z);
        return b != null && b.click(p);
    }

    /** A water bucket empties into it; anything else opens the menu. */
    static boolean click(TileArcaneBoiler b, EntityPlayer p) {
        World w = b.getWorldObj();
        if (!LootSpawners.mayChange(p, w, b.xCoord, b.yCoord, b.zCoord)) {
            p.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "You can't change this boiler: it's protected."));
            return true;
        }
        if (!bucket(b, p)) p.openGui(ValierTweaks.instance, ValierGui.BOILER, w, b.xCoord, b.yCoord, b.zCoord);
        return true;
    }

    /** Empties a held water bucket (or cell) into a finished machine that takes water; false when it isn't one. */
    static boolean bucket(TileMachine b, EntityPlayer p) {
        ItemStack held = p.getHeldItem();
        FluidStack f = held == null ? null : FluidContainerRegistry.getFluidForFilledItem(held);
        if (f == null || f.getFluid() != FluidRegistry.WATER || b.machine() == null || !b.pours(f.getFluid())) return false;
        if (b.pour(f, false) < f.amount) return true;
        b.pour(f, true);
        if (p.capabilities.isCreativeMode) return true;
        ItemStack one = held.copy();
        one.stackSize = 1;
        ItemStack empty = FluidContainerRegistry.drainFluidContainer(one);
        p.inventory.decrStackSize(p.inventory.currentItem, 1);
        if (empty != null) LootSpawners.give(p, empty);
        p.inventoryContainer.detectAndSendChanges();
        return true;
    }

    @Override
    public boolean hasComparatorInputOverride() {
        return true;
    }

    @Override
    public int getComparatorInputOverride(World w, int x, int y, int z, int s) {
        TileMachine b = at(w, x, y, z);
        return b == null ? 0 : b.comparator();
    }
}
