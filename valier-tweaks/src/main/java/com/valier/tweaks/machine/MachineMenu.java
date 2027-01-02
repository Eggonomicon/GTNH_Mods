package com.valier.tweaks.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeFaceMessage;
import com.valier.tweaks.pipe.ValierMenu;

/** 2.18.0: a Valier machine's menu: its slots, the player's, and its state sent twice a second while it is open. */
public abstract class MachineMenu extends Container implements ValierMenu {

    public static final int OVERCLOCK = 40, REDSTONE = 41, FILTER = 42, TAG = 43, BUILD = 44, ASPECT = 45, CIRCUIT = 46, MODE = 47, SIDE = 48, TURN = 49;

    final World world;
    public final int x, y, z;
    final TileEntity te;
    final IInventory inv;
    private final int own;
    private String lastSent;
    private int ticks;
    /** The state, on the player's side. */
    public NBTTagCompound s = new NBTTagCompound();

    MachineMenu(EntityPlayer player, TileEntity te, World world, int x, int y, int z, int[][] at, int invX, int invY) {
        this.te = te;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        inv = te instanceof TileFold ? ((TileFold) te).inside() : te != null ? (IInventory) te : new InventoryBasic("", false, at.length);
        own = at.length;
        for (int i = 0; i < own; i++) {
            int n = i;
            addSlotToContainer(new Slot(inv, i, at[i][0], at[i][1]) {

                @Override
                public boolean isItemValid(ItemStack st) {
                    return te != null ? fits(n, st) : mayGo(n, st);
                }
            });
        }
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++)
            addSlotToContainer(new Slot(player.inventory, 9 + r * 9 + c, invX + c * 18, invY + r * 18));
        for (int c = 0; c < 9; c++) addSlotToContainer(new Slot(player.inventory, c, invX + c * 18, invY + 58));
    }

    /** The player's side's guess of what a slot takes (the server decides). */
    abstract boolean mayGo(int slot, ItemStack st);

    /** Whether a slot takes it: as pipes may, unless a menu says otherwise. */
    boolean fits(int slot, ItemStack st) {
        return inv.isItemValidForSlot(slot, st);
    }

    abstract NBTTagCompound state();

    abstract boolean act(EntityPlayer p, int action, int a, int b, ItemStack stack, String text);

    /** The state every multiblock has (2.19.0). */
    void common(NBTTagCompound t, TileMachine b) {
        t.setInteger("Length", b.length);
        t.setInteger("Status", b.status);
        t.setInteger("Charge", (int) b.charge);
        t.setInteger("Saving", (int) Math.round(b.saving * 100));
        t.setInteger("Overclock", b.overclock);
        t.setInteger("Level", b.level);
        t.setInteger("Redstone", b.redstone);
        for (int i = 0; i < b.tags.length; i++) t.setString("Tag" + i, b.tags[i]);
        if (b.sides != null) t.setByteArray("Sides", b.sides);
        for (int i = 0; i < b.filter.length; i++) if (b.filter[i] != null) t.setTag("Filter" + i, b.filter[i].writeToNBT(new NBTTagCompound()));
        if (b.length <= 0) for (int l = b.shape().min(); l <= b.shape().max(); l++) {
            int[][] m = new int[320][];
            int n = b.shape()
                .missing(world, x, y, z, b.facing, l, m);
            int[] by = new int[b.shape().kinds()];
            for (int i = 0; i < n && i < m.length; i++) by[m[i][3]]++;
            t.setIntArray("Missing" + l, by);
        }
    }

    /** The actions every multiblock has; {@code fits}: what its filter may hold. */
    boolean common(TileMachine b, EntityPlayer p, int action, int a, int button, ItemStack stack, String text,
        java.util.function.Predicate<ItemStack> fits) {
        switch (action) {
            case OVERCLOCK:
                b.overclock = Math.max(0, Math.min(TileMachine.LEVELS - 1, a));
                ValierTweaks.LOG.info("{} set the {} at {} {} {} to overclock {}", p.getCommandSenderName(), b.title(), x, y, z, b.overclock);
                return true;
            case REDSTONE:
                b.redstone = (b.redstone + 1) % 3;
                return true;
            case FILTER:
            case com.valier.tweaks.pipe.PipeActionMessage.SET_SLOT: {
                if (a < 0 || a >= b.filter.length) return false;
                ItemStack st = action == FILTER ? button == 1 ? null : p.inventory.getItemStack() : stack;
                if (st != null) {
                    if (!fits.test(st)) return false;
                    st = st.copy();
                    st.stackSize = 1;
                }
                b.filter[a] = st;
                return true;
            }
            case TAG:
                b.setTag(a, text);
                return true;
            case SIDE: // 2.30.0
                if (a < 0 || a >= Sides.ALL) return false;
                Sides.set(b, a, button == 2 ? 0 : (b.sides == null ? 0 : b.sides[a]) + (button == 1 ? -1 : 1));
                return true;
            case com.valier.tweaks.storage.StoreSides.SET: // 2.33.0: from the side tabs
                if (a < 0 || a >= Sides.ALL || button < 0 || button >= Sides.MODES) return false;
                Sides.set(b, a, button);
                return true;
            case TURN:
                return b.turn(-1);
            case BUILD:
                if (b.length > 0 && a == b.length + 1) { // 2.24.3: the button on a finished one
                    String no = b.extend(p, a);
                    if (no != null) p.addChatMessage(new net.minecraft.util.ChatComponentText(net.minecraft.util.EnumChatFormatting.RED + no));
                    return no == null;
                }
                if (b.length > 0 || a < b.shape().min() || a > b.shape().max()) return false;
                b.build(p, a);
                if (b.blocked != null) p.addChatMessage(new net.minecraft.util.ChatComponentText(net.minecraft.util.EnumChatFormatting.RED + b.blocked));
                return true;
            default:
                return false;
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        if (p.getDistanceSq(x + 0.5, y + 0.5, z + 0.5) > 144) return false;
        return te == null || !te.isInvalid() && world.getTileEntity(x, y, z) == te;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer p, int i) {
        Slot sl = (Slot) inventorySlots.get(i);
        if (sl == null || !sl.getHasStack()) return null;
        ItemStack st = sl.getStack(), was = st.copy();
        if (i < own) {
            if (!mergeItemStack(st, own, own + 36, true)) return null;
        } else {
            boolean moved = false;
            for (int n = 0; n < own && st.stackSize > 0; n++)
                if (((Slot) inventorySlots.get(n)).isItemValid(st)) moved |= mergeItemStack(st, n, n + 1, false);
            if (!moved) return null;
        }
        if (st.stackSize <= 0) sl.putStack(null);
        else sl.onSlotChanged();
        if (st.stackSize == was.stackSize) return null;
        sl.onPickupFromSlot(p, st);
        return was;
    }

    @Override
    public void apply(EntityPlayer p, int action, int a, int b, ItemStack stack, String text) {
        if (te == null || world.isRemote || !LootSpawners.mayChange(p, world, x, y, z)) return;
        if (!act(p, action, a, b, stack, text)) return;
        te.markDirty();
        lastSent = null;
        ticks = 0;
        detectAndSendChanges();
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (te == null || world.isRemote || ticks++ % 10 != 0) return;
        NBTTagCompound t = state();
        String now = t.toString();
        if (now.equals(lastSent)) return;
        lastSent = now;
        for (Object o : crafters) if (o instanceof EntityPlayerMP) ValierTweaks.NET.sendTo(new PipeFaceMessage(windowId, t), (EntityPlayerMP) o);
    }

    @Override
    public void addCraftingToCrafters(ICrafting c) {
        super.addCraftingToCrafters(c);
        lastSent = null;
        ticks = 0;
        detectAndSendChanges();
    }

    @Override
    public void receive(NBTTagCompound t) {
        s = t;
    }
}
