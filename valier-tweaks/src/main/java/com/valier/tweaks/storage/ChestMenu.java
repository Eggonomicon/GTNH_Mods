package com.valier.tweaks.storage;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeFaceMessage;
import com.valier.tweaks.pipe.ValierMenu;

/** The menu of an Arcane Compressed Chest: its kinds are told once, then only what changed; clicks ask the server for a kind by its number. */
public class ChestMenu extends Container implements ValierMenu, SideMenu {

    /** a = the kind's number, b = 0 a stack, 1 half, 2 a stack into the inventory, 3 one more onto the hand. */
    public static final int TAKE = 50;
    /** What is on the hand goes in, b = 1: one of it. */
    public static final int PUT = 51;
    /** Everything in the inventory (not the hotbar) that it already holds goes in. */
    public static final int MATCH = 52;
    public static final int TOP = 24;

    /** A kind, as the screen knows it. */
    public static final class Shown {

        public final int id;
        public final ItemStack item;
        public int count;
        private String name, mod;

        Shown(int id, ItemStack item) {
            this.id = id;
            this.item = item;
        }

        public String name() {
            if (name == null) name = item.getDisplayName()
                .toLowerCase(Locale.ROOT);
            return name;
        }

        public String mod() {
            if (mod == null) {
                String s = Item.itemRegistry.getNameForObject(item.getItem());
                mod = s == null ? "" : s.toLowerCase(Locale.ROOT);
                if (mod.indexOf(':') >= 0) mod = mod.substring(0, mod.indexOf(':'));
            }
            return mod;
        }
    }

    final TileArcaneChest tile;
    private final World world;
    public final int x, y, z;
    /** The client's: by number. */
    public final Map<Integer, Shown> shown = new HashMap<>();
    public int news, kinds;
    public long items;
    private final int[] seen = new int[TileArcaneChest.KINDS], counts = new int[TileArcaneChest.KINDS];
    private int version;
    private boolean told, counted;

    ChestMenu(TileArcaneChest tile, EntityPlayer p, World world, int x, int y, int z) {
        this.tile = tile;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        for (int i = 0; i < 27; i++) addSlotToContainer(new Slot(p.inventory, 9 + i, 0, 0));
        for (int i = 0; i < 9; i++) addSlotToContainer(new Slot(p.inventory, i, 0, 0));
        layout(6);
        if (server()) {
            counted = true;
            tile.users(1);
        }
    }

    /** Where the player's own slots are, under so many rows. */
    public void layout(int rows) {
        for (int i = 0; i < 36; i++) {
            Slot s = (Slot) inventorySlots.get(i);
            s.xDisplayPosition = 8 + i % 9 * 18;
            s.yDisplayPosition = own(rows) + (i < 27 ? i / 9 * 18 : 58);
        }
    }

    public static int own(int rows) {
        return TOP + rows * 18 + 17;
    }

    public static Object server(EntityPlayer p, World w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(x, y, z);
        return te instanceof TileArcaneChest && LootSpawners.mayChange(p, w, x, y, z) ? new ChestMenu((TileArcaneChest) te, p, w, x, y, z) : null;
    }

    public static ChestMenu client(EntityPlayer p, World w, int x, int y, int z) {
        return new ChestMenu(null, p, w, x, y, z);
    }

    private boolean server() {
        return tile != null && !world.isRemote;
    }

    private int[] sides = new int[0];

    @Override
    public int[] sides() {
        return sides;
    }

    @Override
    public int[] at() {
        return new int[] { x, y, z };
    }

    @Override
    public int sideKinds() {
        return StoreSides.ITEMS;
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        if (p.getDistanceSq(x + .5, y + .5, z + .5) > 64) return false;
        return tile == null || !tile.isInvalid() && world.getTileEntity(x, y, z) == tile;
    }

    @Override
    public void onContainerClosed(EntityPlayer p) {
        super.onContainerClosed(p);
        if (counted) tile.users(-1);
        counted = false;
    }

    // ---- clicks --------------------------------------------------------------------------------------------------------------

    @Override
    public void apply(EntityPlayer p, int action, int a, int b, ItemStack stack, String text) {
        if (!server() || !canInteractWith(p) || !LootSpawners.mayChange(p, world, x, y, z)) return;
        ItemStack held = p.inventory.getItemStack();
        if (action == StoreSides.SET) {
            tile.sides()
                .set(a, b);
            told = false;
        } else if (action == TAKE) take(p, tile.byId(a), b, held);
        else if (action == PUT && held != null) {
            held.stackSize -= tile.put(held, b == 1 ? 1 : held.stackSize, false);
            if (held.stackSize <= 0) p.inventory.setItemStack(null);
        } else if (action == MATCH) for (int i = 9; i < 36; i++) {
            ItemStack s = p.inventory.mainInventory[i];
            if (s == null || tile.find(s) < 0) continue;
            s.stackSize -= tile.put(s, s.stackSize, false);
            if (s.stackSize <= 0) p.inventory.mainInventory[i] = null;
        }
        p.inventory.markDirty();
        if (p instanceof EntityPlayerMP && ((EntityPlayerMP) p).playerNetServerHandler != null) ((EntityPlayerMP) p).updateHeldItem();
        detectAndSendChanges();
    }

    private void take(EntityPlayer p, int k, int how, ItemStack held) {
        if (k < 0) return;
        TileArcaneChest.Cell c = tile.cells[k];
        int most = Math.max(1, c.one.getMaxStackSize()), n = Math.min(most, c.count);
        if (how == 2) {
            ItemStack s = c.stack(Math.min(n, room(p.inventory, c.one)));
            if (s.stackSize <= 0) return;
            s.stackSize = tile.take(k, s.stackSize);
            mergeItemStack(s, 0, 36, true);
            if (s.stackSize > 0) s.stackSize -= tile.put(s, s.stackSize, false);
            if (s.stackSize > 0) p.dropPlayerItemWithRandomChoice(s, false);
            return;
        }
        if (how == 3) {
            if (held != null && (!new TileBarrelController.Key(held).equals(c.key) || held.stackSize >= most)) return;
            n = 1;
        } else if (held != null) return;
        else if (how == 1) n = (n + 1) / 2;
        ItemStack one = c.one;
        int got = tile.take(k, n);
        if (held != null) held.stackSize += got;
        else if (got > 0) {
            ItemStack s = one.copy();
            s.stackSize = got;
            p.inventory.setItemStack(s);
        }
    }

    /** How many of s fit into a player's inventory. */
    private static int room(InventoryPlayer inv, ItemStack s) {
        int n = 0, most = Math.min(s.getMaxStackSize(), inv.getInventoryStackLimit());
        for (ItemStack o : inv.mainInventory) {
            if (o == null) n += most;
            else if (o.isStackable() && o.isItemEqual(s) && ItemStack.areItemStackTagsEqual(o, s)) n += Math.max(0, most - o.stackSize);
        }
        return n;
    }

    /** Shift-click in the player's own slots: into the chest. */
    @Override
    public ItemStack transferStackInSlot(EntityPlayer p, int index) {
        Slot slot = (Slot) inventorySlots.get(index);
        if (!server() || slot == null || !slot.getHasStack()) return null;
        ItemStack s = slot.getStack();
        s.stackSize -= tile.put(s, s.stackSize, false);
        if (s.stackSize <= 0) slot.putStack(null);
        else slot.onSlotChanged();
        return null;
    }

    // ---- telling the screen ----------------------------------------------------------------------------------------------------

    @Override
    public void addCraftingToCrafters(ICrafting c) {
        super.addCraftingToCrafters(c);
        told = false;
        Arrays.fill(seen, 0);
        detectAndSendChanges();
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (!server()) return;
        tile.kinds(); // what it was placed with is in it now
        if (told && version == tile.version) return;
        told = true;
        version = tile.version;
        NBTTagList l = new NBTTagList();
        for (int k = 0; k < TileArcaneChest.KINDS; k++) {
            TileArcaneChest.Cell c = tile.cells[k];
            int id = c == null ? 0 : c.id, n = c == null ? 0 : c.count;
            if (id == seen[k] && n == counts[k]) continue;
            if (seen[k] != 0 && seen[k] != id) l.appendTag(row(seen[k], 0, null));
            if (c != null) l.appendTag(row(id, n, seen[k] == id ? null : c.one));
            seen[k] = id;
            counts[k] = n;
            if (l.tagCount() >= 80) {
                send(l);
                l = new NBTTagList();
            }
        }
        send(l);
    }

    private static NBTTagCompound row(int id, int n, ItemStack one) {
        NBTTagCompound t = new NBTTagCompound();
        if (one != null) one.writeToNBT(t);
        t.setInteger("K", id);
        t.setInteger("N", n);
        return t;
    }

    private void send(NBTTagList l) {
        NBTTagCompound t = new NBTTagCompound();
        t.setTag("L", l);
        t.setInteger("Kinds", tile.kinds());
        t.setIntArray("Sides", tile.sides()
            .shown());
        t.setLong("Items", tile.items());
        for (Object o : crafters)
            if (o instanceof EntityPlayerMP && ((EntityPlayerMP) o).playerNetServerHandler != null) ValierTweaks.NET.sendTo(new PipeFaceMessage(windowId, t), (EntityPlayerMP) o);
    }

    @Override
    public void receive(NBTTagCompound t) {
        sides = t.getIntArray("Sides");
        NBTTagList l = t.getTagList("L", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound r = l.getCompoundTagAt(i);
            int id = r.getInteger("K"), n = r.getInteger("N");
            if (n <= 0) {
                shown.remove(id);
                continue;
            }
            Shown s = shown.get(id);
            if (r.hasKey("id")) {
                ItemStack one = ItemStack.loadItemStackFromNBT(r);
                if (one == null || one.getItem() == null) continue;
                shown.put(id, s = new Shown(id, one));
            }
            if (s != null) s.count = n;
        }
        kinds = t.getInteger("Kinds");
        items = t.getLong("Items");
        news++;
    }
}
