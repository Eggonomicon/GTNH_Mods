package com.valier.tweaks.storage;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeFaceMessage;
import com.valier.tweaks.pipe.ValierMenu;

/**
 * 2.14.0: a fluid or essentia barrel's menu (sneak + right-click with an empty hand), laid out as an item barrel's:
 * what it holds and how much, a fill gauge, lock, void overflow and its look ({@link BarrelSkin}). The server sends its
 * state as one compound; buttons come back with {@link BarrelMenu}'s codes.
 */
public class TankBarrelMenu extends Container implements ValierMenu {

    final TileTankBarrel tile;
    final World world;
    public final int x, y, z;
    // What the screen shows (from the server).
    public int kind, tier, skin;
    public long amount, capacity;
    public boolean locked, voidOverflow;
    /** The fluid (fluid barrels) or the aspect's tag (essentia barrels); null / "" when empty. */
    public FluidStack fluid;
    public String aspect = "", note = "";
    private String lastSent;

    public TankBarrelMenu(InventoryPlayer inv, TileTankBarrel tile, World world, int x, int y, int z) {
        this.tile = tile;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++) addSlotToContainer(new Slot(inv, 9 + r * 9 + c, 8 + c * 18, BarrelMenu.INV_Y + r * 18));
        for (int c = 0; c < 9; c++) addSlotToContainer(new Slot(inv, c, 8 + c * 18, BarrelMenu.HOTBAR_Y));
    }

    boolean server() {
        return tile != null && !world.isRemote;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        if (player.getDistanceSq(x + 0.5, y + 0.5, z + 0.5) > 64.0) return false;
        return tile == null || !tile.isInvalid() && world.getTileEntity(x, y, z) == tile;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        return null;
    }

    @Override
    public void apply(EntityPlayer player, int action, int a, int b, ItemStack stack, String text) {
        if (!server() || !BarrelClicks.may(player, world, x, y, z)) return;
        note = "";
        switch (action) {
            case BarrelMenu.LOCK:
                if (!tile.locked && !tile.holdsKind()) {
                    note = tile.kind() == BlockTankBarrel.FLUID ? "Put a fluid in first: a lock keeps its fluid."
                        : "Put essentia in first: a lock keeps its aspect.";
                    break;
                }
                tile.setLocked(!tile.locked);
                break;
            case BarrelMenu.VOID:
                tile.voidOverflow = !tile.voidOverflow;
                tile.changed();
                break;
            case BarrelMenu.SKIN:
                tile.setSkin(BarrelSkin.step(tile.skin, a < 0 ? -1 : 1));
                break;
            default:
                return;
        }
        detectAndSendChanges();
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (!server()) return;
        NBTTagCompound t = state();
        String s = t.toString();
        if (s.equals(lastSent)) return;
        lastSent = s;
        for (Object o : crafters) if (o instanceof EntityPlayerMP) ValierTweaks.NET.sendTo(new PipeFaceMessage(windowId, t), (EntityPlayerMP) o);
    }

    @Override
    public void addCraftingToCrafters(ICrafting c) {
        super.addCraftingToCrafters(c);
        lastSent = null;
        detectAndSendChanges();
    }

    NBTTagCompound state() {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("Kind", tile.kind());
        t.setInteger("Tier", tile.tier);
        t.setInteger("Skin", tile.skin);
        t.setLong("Amount", tile.amount);
        t.setLong("Capacity", tile.capacity());
        t.setBoolean("Locked", tile.locked);
        t.setBoolean("Void", tile.voidOverflow);
        tile.writeKind(t);
        t.setString("Note", note);
        return t;
    }

    @Override
    public void receive(NBTTagCompound t) {
        kind = t.getInteger("Kind");
        tier = t.getInteger("Tier");
        skin = BarrelSkin.clamp(t.getInteger("Skin"));
        amount = t.getLong("Amount");
        capacity = t.getLong("Capacity");
        locked = t.getBoolean("Locked");
        voidOverflow = t.getBoolean("Void");
        fluid = t.hasKey("Fluid", 10) ? FluidStack.loadFluidStackFromNBT(t.getCompoundTag("Fluid")) : null;
        aspect = t.getString("Aspect");
        note = t.getString("Note");
    }

    public static Object server(EntityPlayer player, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileTankBarrel) || !LootSpawners.mayChange(player, world, x, y, z)) return null;
        return new TankBarrelMenu(player.inventory, (TileTankBarrel) te, world, x, y, z);
    }

    public static TankBarrelMenu client(EntityPlayer player, World world, int x, int y, int z) {
        return new TankBarrelMenu(player.inventory, null, world, x, y, z);
    }
}
