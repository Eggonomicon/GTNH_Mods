package com.valier.tweaks.storage;

import java.util.ArrayList;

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
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 2.15.0: the Valier Fluid Controller and Valier Essentia Controller blocks ({@link TileFluidController},
 * {@link TileEssentiaController}), as the Barrel Controller ({@link BlockBarrelController}) is for item barrels.
 * Right-click with an empty hand: its menu (only for players who may change it). Right-click with a bucket, cell or tank
 * (fluid controller): a full one empties into the barrels, an empty one fills from them. It holds nothing itself, so it
 * breaks like any block; its item keeps its skin, broken or picked up with a wrench (sneaking).
 */
public class BlockTankController extends BlockContainer {

    public final int kind;
    @SideOnly(Side.CLIENT)
    private IIcon[] side, top, front;

    public BlockTankController(int kind) {
        super(Material.rock);
        this.kind = kind;
        setHardness(3.0F);
        setResistance(15.0F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 0);
        setBlockName(ValierTweaks.MODID + "." + BlockTankBarrel.KINDS[kind] + "_controller");
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        if (kind == BlockTankBarrel.FLUID) return new TileFluidController();
        return Tc.essentia();
    }

    /** Only loaded with Thaumcraft (see {@link BlockTankBarrel}). */
    private static final class Tc {

        static TileTankController essentia() {
            return new TileEssentiaController();
        }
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
        side = new IIcon[BarrelSkin.COUNT];
        top = new IIcon[BarrelSkin.COUNT];
        front = new IIcon[BarrelSkin.COUNT];
        for (int k = 0; k < BarrelSkin.COUNT; k++) {
            String key = BarrelSkin.KEYS[k];
            side[k] = r.registerIcon(ValierTweaks.MODID + ":barrel_controller_" + key + "side");
            top[k] = r.registerIcon(ValierTweaks.MODID + ":barrel_controller_" + key + "top");
            front[k] = r.registerIcon(ValierTweaks.MODID + ":" + BlockTankBarrel.KINDS[kind] + "_controller_" + key + "front");
        }
        blockIcon = side[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int s, int meta) {
        return icon(s, 3, BlockBarrelController.itemSkin);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess w, int x, int y, int z, int s) {
        TileEntity te = w.getTileEntity(x, y, z);
        TileTankController c = te instanceof TileTankController ? (TileTankController) te : null;
        return icon(s, c != null ? c.facing : 3, c != null ? c.skin : 0);
    }

    @SideOnly(Side.CLIENT)
    private IIcon icon(int s, int facing, int skin) {
        int k = BarrelSkin.clamp(skin);
        if (s == 0 || s == 1) return top[k];
        return s == facing ? front[k] : side[k];
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileTankController)) return;
        int dir = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        ((TileTankController) te).facing = new int[] { 2, 5, 3, 4 }[dir];
        ((TileTankController) te).skin = BarrelSkin.of(stack);
        w.markBlockForUpdate(x, y, z);
    }

    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, net.minecraft.block.Block b) {
        if (w.isRemote) return;
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileTankController) ((TileTankController) te).lookAround();
    }

    // ---- its item: in its skin ----------------------------------------------------------------------------------------

    @Override
    public boolean removedByPlayer(World w, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        return willHarvest || super.removedByPlayer(w, player, x, y, z, willHarvest);
    }

    @Override
    public void harvestBlock(World w, EntityPlayer player, int x, int y, int z, int meta) {
        super.harvestBlock(w, player, x, y, z, meta);
        w.setBlockToAir(x, y, z);
    }

    @Override
    public ArrayList<ItemStack> getDrops(World w, int x, int y, int z, int meta, int fortune) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileTankController)) return super.getDrops(w, x, y, z, meta, fortune);
        ArrayList<ItemStack> out = new ArrayList<>();
        out.add(((TileTankController) te).toItem());
        return out;
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(x, y, z);
        return te instanceof TileTankController ? ((TileTankController) te).toItem() : new ItemStack(this);
    }

    /** Sneak + right-click with a wrench (BarrelClicks.Events): it comes off as its item, in its skin. */
    static void pickUp(EntityPlayer p, TileTankController t, ItemStack wrench) {
        World w = t.getWorldObj();
        int x = t.xCoord, y = t.yCoord, z = t.zCoord;
        if (!LootSpawners.mayChange(p, w, x, y, z)) {
            BarrelClicks.tell(p, EnumChatFormatting.RED, "You can't change this controller: it's protected.");
            return;
        }
        ItemStack item = t.toItem();
        w.playAuxSFX(2001, x, y, z, net.minecraft.block.Block.getIdFromBlock(t.getBlockType()));
        w.setBlockToAir(x, y, z);
        LootSpawners.give(p, item);
        LootSpawners.wrenchUsed(wrench, p, x, y, z);
    }

    // ---- clicks -----------------------------------------------------------------------------------------------------

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int s, float hx, float hy, float hz) {
        if (w.isRemote) return true;
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileTankController)) return true;
        TileTankController t = (TileTankController) te;
        ItemStack held = p.getHeldItem();
        if (held == null) {
            if (LootSpawners.mayChange(p, w, x, y, z)) p.openGui(ValierTweaks.instance, ValierGui.TANK_CONTROLLER, w, x, y, z);
            else BarrelClicks.tell(p, EnumChatFormatting.RED, "You can't change this controller: it's protected.");
            return true;
        }
        if (t instanceof TileFluidController) {
            if (!useFluidItem(p, (TileFluidController) t, held)) BarrelClicks.tell(p, EnumChatFormatting.GRAY,
                "No barrel here takes that" + (t.fillEmpty ? "." : ". (\"Fill empty barrels\" is off in its menu.)"));
        } else useEssentiaItem(p, t, held);
        p.inventoryContainer.detectAndSendChanges();
        return true;
    }

    /** As a fluid barrel's ({@link TankBarrelClicks#useFluidItem}), into or out of the whole network. */
    static boolean useFluidItem(EntityPlayer p, TileFluidController t, ItemStack held) {
        ItemStack one = held.copy();
        one.stackSize = 1;
        ForgeDirection u = ForgeDirection.UNKNOWN;
        if (one.getItem() instanceof IFluidContainerItem) {
            IFluidContainerItem c = (IFluidContainerItem) one.getItem();
            FluidStack in = c.getFluid(one);
            if (in != null && in.amount > 0) {
                int n = t.fill(u, in, false);
                if (n <= 0) { // the barrels don't take it: maybe the tank item has room for more from them
                    if (t.holds(in) <= 0) return false;
                    return fillItem(p, t, held, one, c);
                }
                FluidStack out = c.drain(one, n, true);
                if (out != null && out.amount > 0) t.fill(u, out, true);
                TankBarrelClicks.swapOne(p, held, one);
                return true;
            }
            return fillItem(p, t, held, one, c);
        }
        FluidStack in = FluidContainerRegistry.getFluidForFilledItem(one);
        if (in != null) {
            if (t.fill(u, in, false) < in.amount) return false;
            ItemStack empty = FluidContainerRegistry.drainFluidContainer(one);
            t.fill(u, in, true);
            if (!p.capabilities.isCreativeMode) TankBarrelClicks.swapOne(p, held, empty);
            return true;
        }
        if (FluidContainerRegistry.isEmptyContainer(one)) {
            FluidStack f = t.first();
            if (f == null) return true;
            FluidStack offer = f.copy();
            offer.amount = (int) Math.min(Integer.MAX_VALUE, t.holds(f));
            ItemStack full = FluidContainerRegistry.fillFluidContainer(offer, one);
            FluidStack got = full == null ? null : FluidContainerRegistry.getFluidForFilledItem(full);
            if (got == null || got.amount > offer.amount) return true;
            t.drain(u, got, true);
            TankBarrelClicks.swapOne(p, held, full);
        }
        return true;
    }

    /** A tank item with room: it fills with what it holds, or the network's first fluid. */
    private static boolean fillItem(EntityPlayer p, TileFluidController t, ItemStack held, ItemStack one, IFluidContainerItem c) {
        FluidStack have = c.getFluid(one);
        FluidStack f = have != null && have.amount > 0 ? have : t.first();
        if (f == null) return true;
        FluidStack offer = f.copy();
        offer.amount = (int) Math.min(Integer.MAX_VALUE, t.holds(f));
        if (offer.amount <= 0) return true;
        int took = c.fill(one, offer, true);
        if (took > 0) {
            FluidStack out = offer.copy();
            out.amount = took;
            t.drain(ForgeDirection.UNKNOWN, out, true);
            TankBarrelClicks.swapOne(p, held, one);
        }
        return true;
    }

    /** Phials (essentia controller): a full one empties into the network, an empty one takes 8 of what it holds most. */
    private static void useEssentiaItem(EntityPlayer p, TileTankController t, ItemStack held) {
        EssentiaHand.use(p, t, held);
    }

    /** Only loaded with Thaumcraft. */
    private static final class EssentiaHand {

        static void use(EntityPlayer p, TileTankController tc, ItemStack held) {
            if (!(tc instanceof TileEssentiaController)
                || held.getItem() != thaumcraft.common.config.ConfigItems.itemEssence) return;
            TileEssentiaController t = (TileEssentiaController) tc;
            thaumcraft.api.aspects.IEssentiaContainerItem it = (thaumcraft.api.aspects.IEssentiaContainerItem) held.getItem();
            if (held.getItemDamage() == 0) {
                thaumcraft.api.aspects.Aspect a = t.getEssentiaType(ForgeDirection.UNKNOWN);
                if (a == null || t.extract(a, 8, true) < 8) return;
                ItemStack full = new ItemStack(held.getItem(), 1, 1);
                it.setAspects(full, new thaumcraft.api.aspects.AspectList().add(a, 8));
                t.extract(a, 8, false);
                TankBarrelClicks.swapOne(p, held, full);
                return;
            }
            thaumcraft.api.aspects.AspectList in = it.getAspects(held);
            if (in == null || in.size() != 1) return;
            thaumcraft.api.aspects.Aspect a = in.getAspects()[0];
            int n = in.getAmount(a);
            if (t.insert(a, n, true) < n) {
                BarrelClicks.tell(p, EnumChatFormatting.GRAY, "No barrel here takes that.");
                return;
            }
            t.insert(a, n, false);
            TankBarrelClicks.swapOne(p, held, new ItemStack(held.getItem(), 1, 0));
        }
    }
}
