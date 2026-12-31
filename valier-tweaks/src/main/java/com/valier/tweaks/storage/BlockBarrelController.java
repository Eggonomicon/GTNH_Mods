package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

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

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Valier Barrel Controller block (2.4.0, {@link TileBarrelController}). Right-click with an item: it goes to its
 * barrel (a quick second right-click: everything you carry that the barrels hold). Right-click with an empty hand: its
 * menu (only for players who may change it). It holds nothing itself, so it breaks like any block; its item keeps its
 * skin ({@link BarrelSkin}, 2.4.4), broken or picked up with a wrench (sneaking).
 */
public class BlockBarrelController extends BlockContainer {

    private static final Map<UUID, long[]> lastClick = new HashMap<>();

    /** By skin ({@link BarrelSkin}). */
    @SideOnly(Side.CLIENT)
    private IIcon[] side, top, front;
    /** The skin an item is being drawn in ({@link BlockBarrel#itemSkin}). */
    public static int itemSkin;

    public BlockBarrelController() {
        super(Material.rock);
        setHardness(3.0F);
        setResistance(15.0F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 0);
        setBlockName(ValierTweaks.MODID + ".barrel_controller");
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileBarrelController();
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
            String name = ValierTweaks.MODID + ":barrel_controller_" + BarrelSkin.KEYS[k];
            side[k] = r.registerIcon(name + "side");
            top[k] = r.registerIcon(name + "top");
            front[k] = r.registerIcon(name + "front");
        }
        blockIcon = side[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int s, int meta) {
        return icon(s, 3, itemSkin);
    }

    /** In the world: drawn once when its chunk is (not per frame), with the facing and skin its tile already holds. */
    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess w, int x, int y, int z, int s) {
        TileEntity te = w.getTileEntity(x, y, z);
        TileBarrelController c = te instanceof TileBarrelController ? (TileBarrelController) te : null;
        return icon(s, c != null ? c.facing : 3, c != null ? c.skin : 0);
    }

    @SideOnly(Side.CLIENT)
    private IIcon icon(int s, int facing, int skin) {
        int k = BarrelSkin.clamp(skin);
        if (s == 0 || s == 1) return top[k];
        return s == facing ? front[k] : side[k];
    }

    /** The front faces the player who placed it; it takes its item's skin. */
    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileBarrelController)) return;
        int dir = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        ((TileBarrelController) te).facing = new int[] { 2, 5, 3, 4 }[dir];
        ((TileBarrelController) te).skin = BarrelSkin.of(stack);
        w.markBlockForUpdate(x, y, z);
    }

    // ---- its item: in its skin ----------------------------------------------------------------------------------------

    /** A player breaking it: the block stays until harvestBlock has asked for its drops (its skin is in the tile). */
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
        if (!(te instanceof TileBarrelController)) return super.getDrops(w, x, y, z, meta, fortune);
        ArrayList<ItemStack> out = new ArrayList<>();
        out.add(((TileBarrelController) te).toItem());
        return out;
    }

    /** Middle-click (creative): the controller in its skin. */
    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(x, y, z);
        return te instanceof TileBarrelController ? ((TileBarrelController) te).toItem() : new ItemStack(this);
    }

    /** Sneak + right-click with a wrench (BarrelClicks.Events): it comes off as its item, in its skin. */
    static void pickUp(EntityPlayer p, TileBarrelController t, ItemStack wrench) {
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
        if (te instanceof TileBarrelController) rightClick(p, (TileBarrelController) te);
        return true;
    }

    static void rightClick(EntityPlayer p, TileBarrelController t) {
        ItemStack held = p.getHeldItem();
        if (held != null && held.getItem() instanceof ItemSatchel) return; // a Satchel moves its items its own way
        boolean twice = twice(p, t);
        if (held == null && !twice) {
            if (LootSpawners.mayChange(p, t.getWorldObj(), t.xCoord, t.yCoord, t.zCoord)) {
                p.openGui(ValierTweaks.instance, ValierGui.BARREL_CONTROLLER, t.getWorldObj(), t.xCoord, t.yCoord, t.zCoord);
            } else BarrelClicks.tell(p, EnumChatFormatting.RED, "You can't change this controller: it's protected.");
            return;
        }
        if (held != null) {
            long n = t.insert(held, held.stackSize, false, false);
            held.stackSize -= (int) n;
            if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
            else if (n <= 0 && !twice) BarrelClicks.tell(p, EnumChatFormatting.GRAY, "No barrel here takes that"
                + (t.fillEmpty ? " (and no empty barrel is left)." : ". (\"Fill empty barrels\" is off in its menu.)"));
        }
        if (twice) insertAll(p, t);
        p.inventoryContainer.detectAndSendChanges();
    }

    /** Everything the player carries that a barrel already holds goes in (never into empty barrels). */
    static int insertAll(EntityPlayer p, TileBarrelController t) {
        int moved = 0;
        for (int i = 0; i < p.inventory.mainInventory.length; i++) {
            ItemStack s = p.inventory.mainInventory[i];
            if (s == null || s.getItem() instanceof ItemSatchel) continue;
            long n = t.insert(s, s.stackSize, false, false, false);
            if (n <= 0) continue;
            s.stackSize -= (int) n;
            moved += (int) n;
            if (s.stackSize <= 0) p.inventory.mainInventory[i] = null;
        }
        return moved;
    }

    private static boolean twice(EntityPlayer p, TileBarrelController t) {
        long now = t.getWorldObj()
            .getTotalWorldTime();
        long at = ((long) t.xCoord & 0x3FFFFFF) << 38 | ((long) t.zCoord & 0x3FFFFFF) << 12 | (t.yCoord & 0xFFF);
        long[] last = lastClick.get(p.getUniqueID());
        lastClick.put(p.getUniqueID(), new long[] { at, now });
        return last != null && last[0] == at && now - last[1] <= 10;
    }
}
