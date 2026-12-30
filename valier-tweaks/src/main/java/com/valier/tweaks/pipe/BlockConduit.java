package com.valier.tweaks.pipe;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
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
 * 2.16.0: Valier Conduits, metadata = tier as pipes ({@link PipeTier}; no creative one). The Wireless tier is the
 * <b>Universal Pipe</b>. Same shape, clicks and wrench as pipes ({@link BlockPipe}); the tile is a {@link TileConduit}
 * with three lanes. A click on an arm means the first lane touching a block there; its menu has tabs for the others.
 */
public class BlockConduit extends BlockPipe {

    /** The tiers conduits come in, in the creative tab's order. */
    public static final int[] TIERS = { PipeTier.BASIC, PipeTier.ADVANCED, PipeTier.ELITE, PipeTier.SUPERIOR, PipeTier.ULTIMATE,
        PipeTier.ASTRAL, PipeTier.CELESTIAL, PipeTier.COSMIC, PipeTier.ETERNAL, PipeTier.WIRELESS, PipeTier.WIRELESS_ASTRAL, PipeTier.WIRELESS_CELESTIAL,
        PipeTier.WIRELESS_COSMIC, PipeTier.WIRELESS_ETERNAL };

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;
    /**
     * Client: a lane's tube, its glow strip (pulsing: an animated texture; steady), and the plate's lane icons (items,
     * fluid, gas, essentia).
     */
    public IIcon tube, glow, glowStill, ring;
    public final IIcon[] laneIcons = new IIcon[4];

    public BlockConduit() {
        super(PipeKind.ITEM);
        setBlockName(ValierTweaks.MODID + ".conduit");
    }

    /** "Basic Valier Conduit", ..., "Universal Pipe". */
    public static String name(int tier) {
        return tier == PipeTier.WIRELESS ? "Universal Pipe" : tier >= PipeTier.WIRELESS_ASTRAL ? PipeTier.NAMES[PipeTier.clamp(tier)].replace("Wireless", "Universal Pipe")
            : PipeTier.NAMES[PipeTier.clamp(tier)] + " Valier Conduit";
    }

    public static int tierOf(int meta) {
        int t = PipeTier.clamp(meta);
        return t == PipeTier.CREATIVE ? PipeTier.ULTIMATE : t;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileConduit();
    }

    @Override
    public int damageDropped(int meta) {
        return tierOf(meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int t : TIERS) list.add(new ItemStack(item, 1, t));
    }

    @Override
    public float getBlockHardness(World world, int x, int y, int z) {
        return blockHardness;
    }

    @Override
    public float getExplosionResistance(net.minecraft.entity.Entity e, World world, int x, int y, int z, double ex, double ey,
        double ez) {
        return getExplosionResistance(e);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        icons = new IIcon[PipeTier.COUNT];
        for (int t = 0; t < PipeTier.COUNT; t++) icons[t] = reg.registerIcon(ValierTweaks.MODID + ":conduit_" + tierOf(t));
        plate = reg.registerIcon(ValierTweaks.MODID + ":conduit_plate");
        tube = reg.registerIcon(ValierTweaks.MODID + ":conduit_tube");
        glow = reg.registerIcon(ValierTweaks.MODID + ":conduit_glow");
        glowStill = reg.registerIcon(ValierTweaks.MODID + ":conduit_glow_still");
        ring = reg.registerIcon(ValierTweaks.MODID + ":conduit_ring");
        for (int k = 0; k < laneIcons.length; k++) laneIcons[k] = reg.registerIcon(ValierTweaks.MODID + ":conduit_icon_" + k);
        blockIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return icons[PipeTier.clamp(meta)];
    }

    // ---- placing, neighbours, breaking ------------------------------------------------------------------------------

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (world.isRemote || !(te instanceof TileConduit)) return;
        TileConduit c = (TileConduit) te;
        if (placer instanceof EntityPlayer) c.setOwner(((EntityPlayer) placer).getGameProfile()
            .getId(), placer.getCommandSenderName());
        c.updateConnections();
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS)
            TilePipe.refresh(world.getTileEntity(x + d.offsetX, y + d.offsetY, z + d.offsetZ));
        // GT6-style GregTech item pipes don't connect to a block placed beside them: connect those facing it (items lane).
        if (placer instanceof EntityPlayer) GtPipes.connect(c.lane(PipeKind.ITEM), (EntityPlayer) placer);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!world.isRemote && te instanceof TileConduit) ((TileConduit) te).updateConnections();
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block block) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!world.isRemote && te instanceof TileConduit) ((TileConduit) te).updateConnections();
    }

    @Override
    public void onNeighborChange(IBlockAccess access, int x, int y, int z, int tx, int ty, int tz) {
        if (!(access instanceof World) || ((World) access).isRemote) return;
        World world = (World) access;
        if (!(world.getTileEntity(x, y, z) instanceof TileConduit)) return;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            if (x + d.offsetX == tx && y + d.offsetY == ty && z + d.offsetZ == tz) {
                PipeNetworks.wake(world, x, y, z, d.ordinal()); // every lane's face on that side
                return;
            }
        }
    }

    /** What its lanes' faces held back drops. */
    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!world.isRemote && te instanceof TileConduit) {
            for (TilePipe l : ((TileConduit) te).lanes()) for (FaceConfig f : l.faces) {
                if (f == null) continue;
                for (ItemStack s : f.heldItems) com.valier.tweaks.LootSpawners.dropAt(world, x, y, z, s);
                f.heldItems.clear();
            }
        }
        world.removeTileEntity(x, y, z);
        if (!world.isRemote) PipeNetworks.dirty(world, x, y, z);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hx, float hy,
        float hz) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileConduit)) return false;
        if (world.isRemote) return true;
        TileConduit c = (TileConduit) te;
        int arm = armLookedAt(world, x, y, z, player);
        if (arm == 6) { // the centre: only the wrench does something there (pick it up)
            ItemStack held = player.getHeldItem();
            if (player.isSneaking() && com.valier.tweaks.LootSpawners.isWrench(held, player, x, y, z)) {
                PipeClicks.pickUp(c.laneOn(-1), player, held);
                return true;
            }
            arm = side;
        }
        if (arm < 0 || arm > 5) arm = side;
        return PipeClicks.activated(c.laneOn(arm), arm, player);
    }
}
