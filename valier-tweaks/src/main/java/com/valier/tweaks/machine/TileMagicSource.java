package com.valier.tweaks.machine;

import java.util.UUID;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.tweaks.pipe.TeamScope;
import com.valier.tweaks.storage.ChannelAccess;

/**
 * 2.18.0: the Ember Well (Ember Shards) and the Aetheric Condenser (a chosen primal shard): magical fuel made from
 * nothing, slowly and at a steady pace, or four times as fast on a little steam. No fuel, no height limit, no dice.
 * What it makes goes to its output tag's item barrels, else into its four slots for pipes and hoppers. It works every
 * 5th tick.
 */
public class TileMagicSource extends TileEntity implements ISidedInventory, IFluidHandler {

    public static final int WELL = 0, CONDENSER = 1, SLOTS = 4, STEAM_CAP = 1_024_000, PULL = 64_000, STEAM_USE = 32, BOOST = 4, EVERY = 5;
    /** Ticks an item takes without steam. */
    public static final int[] PERIOD = { 400, 600 };
    public static final int TAG_STEAM = 0, TAG_OUT = 1, TAGS = 2;
    private static final int[] ALL = { 0, 1, 2, 3 };

    final ItemStack[] slots = new ItemStack[SLOTS];
    final String[] tags = { "", "" };
    int steam, aspect;
    double progress;
    long total;
    UUID owner;
    boolean fast, blocked;
    private int clock;
    private String sent = "";
    public boolean shownFast, shownBlocked;
    public int shownAspect;

    public int kind() {
        return getBlockMetadata() & 1;
    }

    /** What it makes, or null when the mod that has it is missing. */
    ItemStack product() {
        return kind() == WELL ? MagicFuels.emberShard() : MagicFuels.aspectShard(aspect);
    }

    @Override
    public void updateEntity() {
        if (worldObj.isRemote) {
            com.valier.tweaks.ValierTweaks.proxy.sourceTick(this);
            return;
        }
        if ((++clock + xCoord + zCoord) % EVERY != 0) return;
        if (!tags[TAG_STEAM].isEmpty() && steam < PULL / 2) for (String n : TileArcaneBoiler.names(tags[TAG_STEAM])) {
            FluidStack f = ChannelAccess.takeFluid(scope(), n, x -> x.getFluid() == TileArcaneBoiler.steam(), PULL - steam);
            if (f != null) steam += f.amount;
        }
        work();
        String s = shown().toString();
        if (!s.equals(sent)) {
            sent = s;
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    void work() {
        int period = PERIOD[kind()];
        blocked = progress >= period && !finish();
        if (blocked) {
            fast = false;
            return;
        }
        fast = steam >= STEAM_USE * EVERY;
        if (fast) steam -= STEAM_USE * EVERY;
        progress += EVERY * (fast ? BOOST : 1);
        if (progress >= period) finish();
        worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
    }

    /** Puts one out; false when there is no room. */
    private boolean finish() {
        ItemStack p = product();
        if (p == null) return false;
        boolean gone = false;
        for (String n : TileArcaneBoiler.names(tags[TAG_OUT])) if (!gone) gone = ChannelAccess.putItem(scope(), n, p) > 0;
        for (int i = 0; i < SLOTS && !gone; i++) {
            if (slots[i] == null) slots[i] = p.copy();
            else if (TileArcaneBoiler.same(slots[i], p) && slots[i].stackSize < slots[i].getMaxStackSize()) slots[i].stackSize++;
            else continue;
            gone = true;
        }
        if (!gone) return false;
        progress -= PERIOD[kind()];
        total++;
        return true;
    }

    private String scope() {
        return String.valueOf(TeamScope.of(owner));
    }

    void setTag(int i, String text) {
        if (i < 0 || i >= TAGS) return;
        tags[i] = TileArcaneBoiler.cleanTags(text);
        markDirty();
    }

    void dropAll() {
        for (int i = 0; i < SLOTS; i++) {
            if (slots[i] != null) worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, slots[i]));
            slots[i] = null;
        }
    }

    private NBTTagCompound shown() {
        NBTTagCompound t = new NBTTagCompound();
        t.setBoolean("Fast", fast);
        t.setBoolean("Blocked", blocked);
        t.setByte("Aspect", (byte) aspect);
        return t;
    }

    @Override
    public Packet getDescriptionPacket() {
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, shown());
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        NBTTagCompound t = pkt.func_148857_g();
        shownFast = t.getBoolean("Fast");
        shownBlocked = t.getBoolean("Blocked");
        shownAspect = t.getByte("Aspect");
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        for (int i = 0; i < SLOTS; i++) if (slots[i] != null) t.setTag("Slot" + i, slots[i].writeToNBT(new NBTTagCompound()));
        for (int i = 0; i < TAGS; i++) if (!tags[i].isEmpty()) t.setString("Tag" + i, tags[i]);
        t.setInteger("Steam", steam);
        t.setByte("Aspect", (byte) aspect);
        t.setDouble("Progress", progress);
        t.setLong("Total", total);
        if (owner != null) t.setString("Owner", owner.toString());
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        for (int i = 0; i < SLOTS; i++) slots[i] = t.hasKey("Slot" + i) ? ItemStack.loadItemStackFromNBT(t.getCompoundTag("Slot" + i)) : null;
        for (int i = 0; i < TAGS; i++) tags[i] = t.getString("Tag" + i);
        steam = t.getInteger("Steam");
        aspect = Math.max(0, Math.min(5, t.getByte("Aspect")));
        progress = t.getDouble("Progress");
        total = t.getLong("Total");
        try {
            owner = t.hasKey("Owner") ? UUID.fromString(t.getString("Owner")) : null;
        } catch (IllegalArgumentException e) {
            owner = null;
        }
    }

    // ---- items out, steam in -------------------------------------------------------------------------------------------

    @Override
    public int getSizeInventory() {
        return SLOTS;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        return i < 0 || i >= SLOTS ? null : slots[i];
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        if (i < 0 || i >= SLOTS || slots[i] == null) return null;
        ItemStack out = slots[i].splitStack(Math.min(n, slots[i].stackSize));
        if (slots[i].stackSize <= 0) slots[i] = null;
        markDirty();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        if (i >= 0 && i < SLOTS) slots[i] = s;
        markDirty();
    }

    @Override
    public String getInventoryName() {
        return BlockMagicSource.TITLES[kind()];
    }

    @Override
    public boolean hasCustomInventoryName() {
        return true;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer p) {
        return false;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int i, ItemStack s) {
        return false;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return ALL;
    }

    @Override
    public boolean canInsertItem(int i, ItemStack s, int side) {
        return false;
    }

    @Override
    public boolean canExtractItem(int i, ItemStack s, int side) {
        return true;
    }

    @Override
    public int fill(ForgeDirection from, FluidStack f, boolean real) {
        if (f == null || f.getFluid() == null || f.getFluid() != TileArcaneBoiler.steam()) return 0;
        int n = Math.max(0, Math.min(f.amount, STEAM_CAP - steam));
        if (real) steam += n;
        return n;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack f, boolean real) {
        return null;
    }

    @Override
    public FluidStack drain(ForgeDirection from, int max, boolean real) {
        return null;
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid f) {
        return f != null && f == TileArcaneBoiler.steam();
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid f) {
        return false;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        Fluid s = TileArcaneBoiler.steam();
        return new FluidTankInfo[] { new FluidTankInfo(s == null || steam <= 0 ? null : new FluidStack(s, steam), STEAM_CAP) };
    }
}
