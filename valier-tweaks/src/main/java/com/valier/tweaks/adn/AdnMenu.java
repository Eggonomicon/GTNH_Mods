package com.valier.tweaks.adn;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeFaceMessage;
import com.valier.tweaks.pipe.ValierMenu;

/** The menu of an Astral Loom (how its network is) or a Folio Vault (its eight folios). */
public class AdnMenu extends Container implements ValierMenu {

    /** a = a socket: that folio's contents go into the network's others. */
    public static final int EMPTY = 54;

    final TileAdn tile;
    final World world;
    public final int x, y, z, kind;
    public NBTTagCompound state = new NBTTagCompound();
    private String last;
    private int ticks;

    AdnMenu(TileAdn tile, int kind, EntityPlayer p, World world, int x, int y, int z) {
        this.tile = tile;
        this.kind = kind;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        if (kind != BlockAdn.VAULT) return;
        IInventory v = tile != null ? ((TileVault) tile).inventory : new InventoryBasic("", false, TileVault.SIZE);
        for (int i = 0; i < TileVault.SIZE; i++) addSlotToContainer(new Slot(v, i, 8 + i % 2 * 84, 48 + i / 2 * 22) {

            @Override
            public boolean isItemValid(ItemStack s) {
                return s != null && s.getItem() instanceof ItemFolio;
            }

            @Override
            public int getSlotStackLimit() {
                return 1;
            }
        });
        for (int i = 0; i < 27; i++) addSlotToContainer(new Slot(p.inventory, 9 + i, 8 + i % 9 * 18, 142 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlotToContainer(new Slot(p.inventory, i, 8 + i * 18, 200));
    }

    public static Object server(EntityPlayer p, World w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileAdn) || !LootSpawners.mayChange(p, w, x, y, z)) return null;
        if (te instanceof TileGlass) return new GlassMenu((TileGlass) te, p, w, x, y, z);
        return new AdnMenu((TileAdn) te, ((TileAdn) te).kind(), p, w, x, y, z);
    }

    public static Container client(EntityPlayer p, World w, int x, int y, int z) {
        int kind = w.getBlockMetadata(x, y, z);
        return kind == BlockAdn.GLASS ? new GlassMenu(null, p, w, x, y, z) : new AdnMenu(null, kind, p, w, x, y, z);
    }

    private boolean server() {
        return tile != null && !world.isRemote;
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        if (p.getDistanceSq(x + .5, y + .5, z + .5) > 64) return false;
        return tile == null || !tile.isInvalid() && world.getTileEntity(x, y, z) == tile;
    }

    @Override
    public void apply(EntityPlayer p, int action, int a, int b, ItemStack stack, String text) {
        if (!server() || !canInteractWith(p) || !LootSpawners.mayChange(p, world, x, y, z)) return;
        if (action == GlassMenu.NAME) tile.rename(text);
        else if (action == EMPTY && tile instanceof TileVault && a >= 0 && a < TileVault.SIZE) {
            Folio f = ((TileVault) tile).folio(a);
            AdnNet n = tile.network();
            if (f != null && n != null) n.empty(f);
        } else return;
        ticks = 0;
        detectAndSendChanges();
    }

    /** What every menu of a network shows of it. */
    static NBTTagCompound describe(TileAdn tile, AdnNet n) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("Net", tile.net);
        if (n == null) return t;
        t.setBoolean("On", n.on());
        if (n.loom != null) {
            t.setString("Loom", n.loom.toString());
            t.setBoolean("Mine", n.loom.equals(AdnNets.place(tile)));
        }
        long[] a = n.amounts();
        t.setLong("Items", a[0]);
        t.setLong("Most", a[1]);
        t.setInteger("Kinds", n.kinds());
        t.setInteger("KindsMost", n.kindsMost());
        t.setInteger("Vaults", n.vaults.size());
        t.setInteger("Folios", n.folios.size());
        return t;
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (!server() || ticks++ % 10 != 0) return;
        NBTTagCompound t = describe(tile, tile.network());
        if (tile instanceof TileVault) {
            NBTTagList l = new NBTTagList();
            for (int i = 0; i < TileVault.SIZE; i++) {
                NBTTagCompound s = new NBTTagCompound();
                Folio f = ((TileVault) tile).folio(i);
                if (((TileVault) tile).shut[i]) s.setBoolean("Shut", true);
                else if (f != null) {
                    s.setLong("Items", f.used);
                    s.setLong("Most", FolioTier.items(f.tier));
                    s.setInteger("Kinds", f.kinds());
                    s.setInteger("KindsMost", FolioTier.kinds(f.tier));
                }
                l.appendTag(s);
            }
            t.setTag("Sockets", l);
        }
        String now = t.toString();
        if (now.equals(last)) return;
        last = now;
        for (Object o : crafters) if (o instanceof EntityPlayerMP) ValierTweaks.NET.sendTo(new PipeFaceMessage(windowId, t), (EntityPlayerMP) o);
    }

    @Override
    public void addCraftingToCrafters(ICrafting c) {
        super.addCraftingToCrafters(c);
        last = null;
        ticks = 0;
        detectAndSendChanges();
    }

    @Override
    public void receive(NBTTagCompound t) {
        state = t;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer p, int index) {
        Slot slot = (Slot) inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return null;
        ItemStack s = slot.getStack();
        if (index < TileVault.SIZE) {
            if (p.inventory.getFirstEmptyStack() < 0) return null;
            slot.putStack(null); // out first, so how full it is stands on it
            p.inventory.addItemStackToInventory(s);
            return null;
        }
        if (!(s.getItem() instanceof ItemFolio)) return null;
        for (int i = 0; i < TileVault.SIZE; i++) {
            Slot to = (Slot) inventorySlots.get(i);
            if (to.getHasStack()) continue;
            to.putStack(s.splitStack(1));
            if (s.stackSize <= 0) slot.putStack(null);
            else slot.onSlotChanged();
            break;
        }
        return null;
    }
}
