package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 2.25.0: the Arcane Dimensional Network's blocks, one to a damage: Astral Loom, Folio Vault, Scrying Glass, Arcane Envoy, Astral Bridge, Astral Sentinel, Astral Gate; 2.26.0: Astral Larder. */
public class BlockAdn extends BlockContainer {

    public static final int LOOM = 0, VAULT = 1, GLASS = 2, ENVOY = 3, BRIDGE = 4, SENTINEL = 5, GATE = 6, LARDER = 7, KINDS = 8;
    /** Their models' names (client/art) and their names' ends. */
    public static final String[] IDS = { "astral_loom", "folio_vault", "scrying_glass", "arcane_envoy", "astral_bridge", "astral_sentinel", "astral_gate", "astral_larder" };
    /** Set by the client proxy. */
    public static int renderId = -1;

    public BlockAdn() {
        super(Material.iron);
        setHardness(4.0F);
        setResistance(20.0F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 1);
        setBlockName(ValierTweaks.MODID + ".adn");
        setLightLevel(8 / 15F);
        lightOpacity = 0;
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return meta == LOOM ? new TileLoom() : meta == VAULT ? new TileVault() : meta == ENVOY ? new TileEnvoy() : meta == BRIDGE ? new TileBridge() : meta == SENTINEL ? new TileSentinel() : meta == GATE ? new TileGate() : meta == LARDER ? new TileLarder() : new TileGlass();
    }

    static TileAdn at(IBlockAccess w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(x, y, z);
        return te instanceof TileAdn ? (TileAdn) te : null;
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
        return renderId;
    }

    @Override
    public boolean isSideSolid(IBlockAccess w, int x, int y, int z, ForgeDirection side) {
        return true; // AE2's cables and pipes hold to it
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        blockIcon = r.registerIcon(ValierTweaks.MODID + ":solo/hull");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int s, int meta) {
        return blockIcon;
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < KINDS; i++) list.add(new ItemStack(item, 1, i));
    }

    // ---- life --------------------------------------------------------------------------------------------------------------

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase who, ItemStack stack) {
        TileAdn t = at(w, x, y, z);
        if (t == null) return;
        int dir = MathHelper.floor_double(who.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        t.facing = new int[] { 2, 5, 3, 4 }[dir];
        if (!w.isRemote && t instanceof TileEnvoy && stack.hasTagCompound()) ((TileEnvoy) t).recipes(stack.getTagCompound()
            .getTagList("Rites", 10));
        if (!w.isRemote && t instanceof TileLarder && stack.hasTagCompound()) ((TileLarder) t).shelves(stack.getTagCompound()
            .getTagList("Shelves", 10));
        if (!w.isRemote && who instanceof EntityPlayer) {
            t.setOwner(who.getUniqueID());
            if (t instanceof TileLoom && ((TileLoom) t).net() == null) tell((EntityPlayer) who, EnumChatFormatting.YELLOW, "Your team's network \"" + t.net
                + "\" has its Astral Loom already. Give this one another network name in its menu.");
        }
        w.markBlockForUpdate(x, y, z);
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        TileAdn t = at(w, x, y, z);
        if (t != null && !w.isRemote) {
            List<ItemStack> out = new ArrayList<>();
            if (t instanceof TileVault) for (ItemStack s : ((TileVault) t).takeAll()) out.add(s);
            if (t instanceof TileDoor) out.add(((TileDoor) t).takeWaiting());
            if (t instanceof TileEnvoy) out.add(item((TileEnvoy) t));
            if (t instanceof TileLarder) {
                out.addAll(((TileLarder) t).clear());
                out.add(item((TileLarder) t));
            }
            if (t instanceof TileGlass) for (int i = 0; i < 9; i++) {
                out.add(((TileGlass) t).matrix[i]);
                ((TileGlass) t).matrix[i] = null;
            }
            t.broken();
            for (ItemStack s : out) if (s != null) {
                EntityItem e = new EntityItem(w, x + .5, y + .5, z + .5, s);
                e.motionX = e.motionZ = 0;
                w.spawnEntityInWorld(e);
            }
        }
        super.breakBlock(w, x, y, z, b, meta);
    }

    /** An Envoy's item keeps its recipes. */
    static ItemStack item(TileEnvoy t) {
        ItemStack s = new ItemStack(com.valier.tweaks.ModBlocks.adn, 1, ENVOY);
        if (t.rites.isEmpty()) return s;
        s.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
        s.getTagCompound()
            .setTag("Rites", t.recipes());
        return s;
    }

    /** A Larder's item keeps what its shelves are for, and a fluid that had no room in the network. */
    static ItemStack item(TileLarder t) {
        ItemStack s = new ItemStack(com.valier.tweaks.ModBlocks.adn, 1, LARDER);
        net.minecraft.nbt.NBTTagList l = t.shelves();
        if (l.tagCount() == 0) return s;
        s.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
        s.getTagCompound()
            .setTag("Shelves", l);
        return s;
    }

    @Override
    public java.util.ArrayList<ItemStack> getDrops(World w, int x, int y, int z, int meta, int fortune) {
        return meta == ENVOY || meta == LARDER ? new java.util.ArrayList<>() : super.getDrops(w, x, y, z, meta, fortune); // breakBlock dropped it
    }

    /** A Barrel Controller put against a Loom, or taken away. */
    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, Block b) {
        if (w.isRemote) return;
        TileAdn t = at(w, x, y, z);
        if (t instanceof TileSentinel) ((TileSentinel) t).redstone();
        if (t instanceof TileGate) ((TileGate) t).moved();
        if (t instanceof TileLoom) AdnNets.later(() -> {
            AdnNet n = t.isInvalid() ? null : ((TileLoom) t).net();
            if (n != null) AdnNets.barrels(n);
        });
    }

    // ---- the Sentinel's redstone ---------------------------------------------------------------------------------------------

    @Override
    public int isProvidingWeakPower(IBlockAccess w, int x, int y, int z, int side) {
        TileAdn t = w.getBlockMetadata(x, y, z) == SENTINEL ? at(w, x, y, z) : null;
        return t instanceof TileSentinel && ((TileSentinel) t).power ? 15 : 0;
    }

    @Override
    public boolean canConnectRedstone(IBlockAccess w, int x, int y, int z, int side) {
        return side >= 0 && (w.getBlockMetadata(x, y, z) == SENTINEL || w.getBlockMetadata(x, y, z) == GATE);
    }

    @Override
    public boolean hasComparatorInputOverride() {
        return true;
    }

    @Override
    public int getComparatorInputOverride(World w, int x, int y, int z, int side) {
        TileAdn t = at(w, x, y, z);
        return t instanceof TileSentinel ? ((TileSentinel) t).comparator() : 0;
    }

    /** A click on a Sentinel's front takes a stack of its thing out; sneaking, one. */
    @Override
    public void onBlockClicked(World w, int x, int y, int z, EntityPlayer p) {
        TileAdn t = w.isRemote ? null : at(w, x, y, z);
        if (!(t instanceof TileSentinel) || !front(t, p) || !LootSpawners.mayChange(p, w, x, y, z)) return;
        ((TileSentinel) t).take(p, p.isSneaking());
    }

    private static boolean front(TileAdn t, EntityPlayer p) {
        ForgeDirection d = ForgeDirection.getOrientation(t.facing);
        return (p.posX - t.xCoord - .5) * d.offsetX + (p.posZ - t.zCoord - .5) * d.offsetZ > .5;
    }

    /** Wrenches turn it. */
    @Override
    public boolean rotateBlock(World w, int x, int y, int z, ForgeDirection axis) {
        TileAdn t = at(w, x, y, z);
        if (t == null || w.isRemote) return false;
        t.facing = axis.offsetY == 0 && axis != ForgeDirection.UNKNOWN && axis.ordinal() != t.facing ? axis.ordinal() : new int[] { 0, 0, 5, 4, 2, 3 }[t.facing];
        t.saveSoon();
        w.markBlockForUpdate(x, y, z);
        return true;
    }

    @Override
    public ForgeDirection[] getValidRotations(World w, int x, int y, int z) {
        return new ForgeDirection[] { ForgeDirection.NORTH, ForgeDirection.SOUTH, ForgeDirection.WEST, ForgeDirection.EAST };
    }

    static void tell(EntityPlayer p, EnumChatFormatting c, String s) {
        p.addChatMessage(new ChatComponentText(c + s));
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy, float hz) {
        ItemStack held = p.getHeldItem();
        if (p.isSneaking() || held != null && LootSpawners.isWrench(held, p, x, y, z)) return false;
        if (w.isRemote) return true;
        TileAdn t = at(w, x, y, z);
        if (t == null) return true;
        if (!LootSpawners.mayChange(p, w, x, y, z)) {
            tell(p, EnumChatFormatting.RED, "You can't use this: it's protected.");
            return true;
        }
        if (t instanceof TileVault && held != null && held.getItem() instanceof ItemFolio) { // a folio in the hand goes in
            TileVault v = (TileVault) t;
            for (int i = 0; i < TileVault.SIZE; i++) if (v.slots[i] == null) {
                ItemStack one = held.splitStack(1);
                if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
                v.inventory.setInventorySlotContents(i, one);
                if (v.shut[i]) tell(p, EnumChatFormatting.RED, "That folio is open elsewhere already, so it stays shut here.");
                return true;
            }
        }
        if (t instanceof TileSentinel && side == t.facing && ((TileSentinel) t).put(p, held)) return true;
        p.openGui(ValierTweaks.instance, ValierGui.ADN, w, x, y, z);
        return true;
    }

    /** Its item: which of them. */
    public static class Items extends ItemBlock {

        public Items(Block b) {
            super(b);
            setHasSubtypes(true);
            setMaxDamage(0);
        }

        @Override
        public int getMetadata(int d) {
            return d;
        }

        @Override
        public String getUnlocalizedName(ItemStack s) {
            return "tile." + ValierTweaks.MODID + "." + IDS[Math.max(0, Math.min(KINDS - 1, s.getItemDamage()))];
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public void addInformation(ItemStack s, EntityPlayer p, List tip, boolean more) {
            String g = EnumChatFormatting.GRAY.toString();
            switch (s.getItemDamage()) {
                case LOOM:
                    tip.add(g + "Holds an Arcane Dimensional Network together: one to a network.");
                    tip.add(g + "Valier pipes, hoppers and an ME Storage Bus reach everything in it here.");
                    break;
                case VAULT:
                    tip.add(g + "Eight folios for your network, from any dimension. No cables.");
                    break;
                case ENVOY:
                    if (s.hasTagCompound()) tip.add(s.getTagCompound()
                        .getTagList("Rites", 10)
                        .tagCount() + " recipes");
                    tip.add(g + "Knows recipes, and hands their ingredients to the machines against it");
                    tip.add(g + "or tied to it with an Astral Thread. What they make comes back by itself.");
                    tip.add(g + "Crafting table recipes need no machine.");
                    break;
                case SENTINEL:
                    tip.add(g + "Shows how many of one thing your network has, and how fast that changes.");
                    tip.add(g + "Gives redstone by it, orders things on a signal, and carries signals any distance.");
                    tip.add(g + "Its front takes the thing in and gives it out, like a barrel's.");
                    break;
                case GATE:
                    tip.add(g + "Breaks the block before it, picks up what lies there,");
                    tip.add(g + "sets blocks down or drops items: from and to your network.");
                    break;
                case LARDER:
                    if (s.hasTagCompound()) tip.add(s.getTagCompound()
                        .getTagList("Shelves", 10)
                        .tagCount() + " shelves set");
                    tip.add(g + "Nine shelves your network keeps full, of items or fluids,");
                    tip.add(g + "for hoppers, pipes and machines of any mod to take from.");
                    tip.add(g + "What they put into it goes to the network.");
                    break;
                case BRIDGE:
                    tip.add(g + "Joins your network and an ME network: lead an ME cable to it.");
                    tip.add(g + "Each sees, takes and orders what the other has. No channel needed.");
                    break;
                default:
                    tip.add(g + "Look into your network, take things out and craft from it.");
            }
        }
    }
}
