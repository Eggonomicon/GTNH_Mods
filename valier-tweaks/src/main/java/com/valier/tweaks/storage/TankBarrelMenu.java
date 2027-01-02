package com.valier.tweaks.storage;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeFaceMessage;
import com.valier.tweaks.pipe.ValierMenu;

/**
 * 2.14.0: a fluid or essentia barrel's menu (sneak + right-click with an empty hand), laid out as an item barrel's:
 * what it holds and how much, a fill gauge, lock, void overflow, its look ({@link BarrelSkin}) and its channel (2.17.0,
 * {@link TankChannels}). The server sends its
 * state as one compound; buttons come back with {@link BarrelMenu}'s codes.
 */
public class TankBarrelMenu extends Container implements ValierMenu, SideMenu {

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
    /** Its channel ("": not linked), how many barrels share it, and its team's channels: {name, what, barrels}. */
    public String channel = "";
    public int barrels = 1;
    public final java.util.List<String[]> channels = new java.util.ArrayList<>();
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
        return kind == BlockTankBarrel.FLUID ? StoreSides.FLUIDS : 0;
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
        TankStore st = tile.store();
        note = "";
        switch (action) {
            case BarrelMenu.LOCK:
                if (!st.locked && st.what == null) {
                    note = tile.kind() == BlockTankBarrel.FLUID ? "Put a fluid in first: a lock keeps its fluid."
                        : "Put essentia in first: a lock keeps its aspect.";
                    break;
                }
                st.setLocked(!st.locked);
                break;
            case BarrelMenu.VOID:
                st.voidOverflow = !st.voidOverflow;
                st.changed();
                break;
            case BarrelMenu.LINK: {
                TankChannels d = TankChannels.get();
                if (d == null) return;
                String why = d.join(tile, tile.channel()
                    .isEmpty() ? tile.scopeOf(player.getUniqueID()) : tile.scope, text);
                if (why != null) note = why;
                break;
            }
            case BarrelMenu.UNLINK: {
                TankChannels d = TankChannels.get();
                if (d != null && !tile.channel()
                    .isEmpty()) d.leave(tile);
                break;
            }
            case BarrelMenu.DROP: { // 2.32.4: a bucket, cell or phial on the mouse, as by a right-click on the barrel
                ItemStack held = player.inventory.getItemStack();
                if (held == null) return;
                if (tile instanceof TileFluidBarrel) TankBarrelClicks.useFluidItem(player, (TileFluidBarrel) tile, held);
                else tile.use(player, held);
                player.inventory.markDirty();
                BarrelMenu.mouse(player);
                break;
            }
            case StoreSides.SET:
                if (tile.sides() != null) tile.sides()
                    .set(a, b);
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
        NBTTagCompound t = state(null);
        String s = t.toString();
        if (s.equals(lastSent)) return;
        lastSent = s;
        for (Object o : crafters) if (o instanceof EntityPlayerMP) ValierTweaks.NET.sendTo(
            new PipeFaceMessage(windowId, state((EntityPlayerMP) o)), (EntityPlayerMP) o);
    }

    @Override
    public void addCraftingToCrafters(ICrafting c) {
        super.addCraftingToCrafters(c);
        lastSent = null;
        detectAndSendChanges();
    }

    /** What the screen is sent (the channel list is the viewer's team's, or the barrel's when linked). */
    NBTTagCompound state(EntityPlayer viewer) {
        TankStore st = tile.store();
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("Kind", tile.kind());
        t.setInteger("Tier", tile.tier);
        t.setInteger("Skin", tile.skin);
        if (tile.sides() != null) t.setIntArray("Sides", tile.sides()
            .shown());
        t.setLong("Amount", st.amount);
        t.setLong("Capacity", st.capacity());
        t.setBoolean("Locked", st.locked);
        t.setBoolean("Void", st.voidOverflow);
        st.writeWhat(t);
        t.setString("Note", note);
        TankChannels.Channel c = tile.linked();
        t.setString("Channel", c == null ? "" : c.name);
        t.setInteger("Barrels", c == null ? 1 : c.barrels());
        NBTTagList list = new NBTTagList();
        TankChannels d = TankChannels.get();
        if (d != null) {
            String scope = c != null ? c.scope : tile.scopeOf(viewer == null ? null : viewer.getUniqueID());
            int n = 0;
            for (TankChannels.Channel ch : d.of(tile.kind(), scope)) {
                if (n++ >= 12) break;
                NBTTagCompound e = new NBTTagCompound();
                e.setString("Name", ch.name);
                e.setString("What", ch.store.what == null ? "empty" : TankBarrelClicks.amountText(ch.kind, ch.store.amount) + " " + ch.store.name());
                e.setInteger("Barrels", ch.barrels());
                list.appendTag(e);
            }
        }
        t.setTag("Channels", list);
        return t;
    }

    @Override
    public void receive(NBTTagCompound t) {
        sides = t.getIntArray("Sides");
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
        channel = t.getString("Channel");
        barrels = t.getInteger("Barrels");
        channels.clear();
        NBTTagList list = t.getTagList("Channels", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound e = list.getCompoundTagAt(i);
            channels.add(new String[] { e.getString("Name"), e.getString("What"), String.valueOf(e.getInteger("Barrels")) });
        }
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
