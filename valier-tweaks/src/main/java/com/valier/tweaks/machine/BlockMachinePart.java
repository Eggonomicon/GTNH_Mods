package com.valier.tweaks.machine;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 2.18.0: what Valier multiblock machines are built of (metadata 0 to 7: the kind; +8: part of a finished machine, drawn
 * by its controller, so the block itself draws nothing). Pipes, hoppers and ember receptors may use any of them: its
 * tile ({@link TileMachinePart}) hands everything to the controller.
 */
public class BlockMachinePart extends BlockContainer {

    public static final int CASING = 0, SHELL = 1, CHIMNEY = 2, TANK = 3, CORE = 4, FORMED = 8;
    public static final String[] NAMES = { "arcane_casing", "boiler_shell", "arcane_chimney", "arcane_tank", "arcane_core" };

    @SideOnly(Side.CLIENT)
    private IIcon[] side, top;

    public BlockMachinePart() {
        this("machine_part");
    }

    BlockMachinePart(String name) {
        super(Material.rock);
        setHardness(3.0F);
        setResistance(15.0F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 0);
        setLightOpacity(0);
        setBlockName(ValierTweaks.MODID + "." + name);
    }

    public static boolean formed(int meta) {
        return (meta & FORMED) != 0;
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return new TileMachinePart();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        side = new IIcon[NAMES.length];
        top = new IIcon[NAMES.length];
        for (int i = 0; i < NAMES.length; i++) {
            side[i] = r.registerIcon(ValierTweaks.MODID + ":" + NAMES[i]);
            top[i] = r.registerIcon(ValierTweaks.MODID + ":" + NAMES[i] + (i == CASING ? "" : "_top"));
        }
        blockIcon = side[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int s, int meta) {
        int k = Math.min(NAMES.length - 1, meta & 7);
        return s <= 1 ? top[k] : side[k];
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
    public int getRenderBlockPass() {
        return 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockAccess w, int x, int y, int z, int s) {
        ForgeDirection d = ForgeDirection.getOrientation(s);
        int meta = w.getBlockMetadata(x - d.offsetX, y - d.offsetY, z - d.offsetZ);
        if (formed(meta)) return false;
        Block n = w.getBlock(x, y, z);
        if (n == this && !formed(w.getBlockMetadata(x, y, z)) && (meta & 7) != TANK && (w.getBlockMetadata(x, y, z) & 7) != TANK) return false;
        return !n.isOpaqueCube();
    }

    @Override
    public boolean isSideSolid(IBlockAccess w, int x, int y, int z, ForgeDirection side) {
        return true;
    }

    @Override
    public int damageDropped(int meta) {
        return meta & 7;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < NAMES.length; i++) list.add(new ItemStack(item, 1, i));
    }

    static TileMachine machine(IBlockAccess w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(x, y, z);
        return te instanceof TileMachinePart ? ((TileMachinePart) te).machine() : null;
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int s, float hx, float hy, float hz) {
        if (!formed(w.getBlockMetadata(x, y, z))) return false;
        if (w.isRemote) return true;
        TileMachine b = machine(w, x, y, z);
        return b != null && b.click(p);
    }

    @Override
    public void onBlockAdded(World w, int x, int y, int z) {
        super.onBlockAdded(w, x, y, z);
        TileMachine.changedNear(w, x, y, z);
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        TileMachine m = machine(w, x, y, z);
        super.breakBlock(w, x, y, z, b, meta);
        if (m != null) m.partGone();
    }

    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, Block b) {
        if (w.isRemote || !formed(w.getBlockMetadata(x, y, z))) return;
        TileMachine m = machine(w, x, y, z);
        if (m != null) m.lookAround();
    }
}
