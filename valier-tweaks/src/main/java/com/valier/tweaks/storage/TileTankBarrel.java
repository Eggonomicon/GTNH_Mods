package com.valier.tweaks.storage;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

/**
 * 2.14.0: what Valier fluid barrels ({@link TileFluidBarrel}) and essentia barrels ({@link TileEssentiaBarrel})
 * share: one fluid or one aspect, lots of it, in a barrel of the item barrels' tiers ({@link BarrelTier}, the same
 * Barrel Upgrades) and skins ({@link BarrelSkin}). Like the item barrels it never ticks: it only does something when
 * something fills or drains it. Players' computers get what it holds and how much for its face, at most every 10 ticks
 * ({@link BarrelSync}); comparators read how full it is.
 */
public abstract class TileTankBarrel extends TileEntity {

    public int tier;
    /** The side its label faces (2 to 5). */
    public int facing = 3;
    public int skin;
    UUID owner;
    /** How much it holds (mB or essentia). */
    long amount;
    /** Locked: it keeps its fluid or aspect when empty. Void: full, it still takes its fluid or aspect and destroys it. */
    boolean locked, voidOverflow;
    /** Set when a wrench took it, so breaking it drops nothing more. */
    public boolean pickedUp; // public: 2.16.0 conduit tests clear barrels without drops
    private int lastComparator = -1;
    private boolean syncQueued;

    // On players' computers: what the face shows.
    public long shownAmount, shownCapacity;
    public boolean shownLocked, shownVoid;
    /** The face's text and the amount it was made for (client only). */
    public String label;
    public long labelFor = -1;
    /** Client only: the name over the window and what it was made for; an aspect's icon and its tag. */
    public String nameKey, name, iconFor;
    public Object[] icon;

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    public void validate() {
        super.validate();
        if (worldObj != null && !worldObj.isRemote) BarrelSync.tankLoaded(this); // a tick later: its neighbours are there
        TileTankController.changed(this); // 2.15.0: controllers near it find their barrels again
    }

    @Override
    public void invalidate() {
        super.invalidate();
        BarrelSync.tankGone(this);
        TileTankController.changed(this);
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        BarrelSync.tankGone(this);
        TileTankController.changed(this);
    }

    /** A tick after it loaded or was placed (server). */
    void loaded() {}

    /** A block beside it changed (server). */
    void neighbourChanged() {}

    /** Every 5 ticks while listed as pulling ({@link BarrelSync#essentiaPulls}). */
    void pullTick() {}

    /** The aspect's tag it holds (essentia barrels), else null. */
    public String aspectTag() {
        return null;
    }

    /** An item in the hand of a player right-clicking it (server; not upgrades): true when it was used. */
    boolean use(net.minecraft.entity.player.EntityPlayer p, net.minecraft.item.ItemStack held) {
        return false;
    }

    /** {@link BlockTankBarrel#FLUID} or {@link BlockTankBarrel#ESSENTIA}. */
    public abstract int kind();

    /** What one of a tier's "stacks" holds: 1,000 mB of fluid (a bucket), 8 essentia (a phial). */
    abstract long perStack();

    /** Whether it holds (or is locked to) a fluid or aspect. */
    public abstract boolean holdsKind();

    /** Forgets its fluid or aspect (it is empty and not locked). */
    abstract void forgetKind();

    abstract void writeKind(NBTTagCompound t);

    abstract void readKind(NBTTagCompound t);

    /** The fluid's or aspect's name (server: for logs and the item's tooltip). */
    public abstract String kindName();

    public long amount() {
        return amount;
    }

    public long capacity() {
        long s = BarrelTier.stacks(BarrelTier.clamp(Math.min(tier, BarrelTier.COUNT - 1)));
        return s >= Long.MAX_VALUE / perStack() ? Long.MAX_VALUE : s * perStack();
    }

    public boolean locked() {
        return locked;
    }

    public boolean voids() {
        return voidOverflow;
    }

    /** How much more fits. */
    long room() {
        return Math.max(0, capacity() - amount);
    }

    /** After every change (server): saved, and players and comparators told (at most every 10 ticks). */
    void changed() {
        if (amount <= 0) {
            amount = 0;
            if (!locked) forgetKind();
        }
        markChunk();
        if (worldObj != null && !worldObj.isRemote && !syncQueued) {
            syncQueued = true;
            BarrelSync.tankChanged(this);
        }
    }

    /** From {@link BarrelSync}: the face and comparators. */
    void sync() {
        syncQueued = false;
        if (worldObj == null || worldObj.isRemote || isInvalid()) return;
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        int c = comparator();
        if (c != lastComparator) {
            lastComparator = c;
            worldObj.func_147453_f(xCoord, yCoord, zCoord, getBlockType());
        }
    }

    int comparator() {
        long cap = capacity();
        if (amount <= 0 || cap <= 0) return 0;
        return 1 + (int) Math.min(14, (double) amount / cap * 14);
    }

    void markChunk() {
        if (worldObj != null && !worldObj.isRemote) worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
    }

    void setLocked(boolean on) {
        if (on && !holdsKind()) return; // a lock keeps what it holds
        locked = on;
        changed();
    }

    /** A new look (server): saved, and players near it see it at once. */
    void setSkin(int s) {
        s = BarrelSkin.clamp(s);
        if (s == skin) return;
        skin = s;
        markChunk();
        if (worldObj != null && !worldObj.isRemote) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    public String scopeOf(UUID player) {
        return String.valueOf(com.valier.tweaks.pipe.TeamScope.of(owner != null ? owner : player));
    }

    // ---- saving ----------------------------------------------------------------------------------------------------

    /** What it holds, as its item carries it (and the block saves it). */
    NBTTagCompound writeStore(NBTTagCompound t) {
        writeKind(t);
        if (amount > 0) t.setLong("Amount", amount);
        if (locked) t.setBoolean("Locked", true);
        if (voidOverflow) t.setBoolean("Void", true);
        return t;
    }

    void readStore(NBTTagCompound t) {
        forgetKind();
        readKind(t);
        amount = holdsKind() ? Math.max(0, t.getLong("Amount")) : 0;
        locked = t.getBoolean("Locked") && holdsKind();
        voidOverflow = t.getBoolean("Void");
    }

    boolean storeEmpty() {
        return amount <= 0 && !locked && !voidOverflow;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setByte("Tier", (byte) tier);
        nbt.setByte("Facing", (byte) facing);
        BarrelSkin.write(nbt, skin);
        if (owner != null) nbt.setString("Owner", owner.toString());
        nbt.setTag("Store", writeStore(new NBTTagCompound()));
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        tier = BarrelTier.clamp(Math.min(nbt.getByte("Tier"), BarrelTier.COUNT - 1));
        facing = TileBarrel.facingOf(nbt.getByte("Facing"));
        skin = BarrelSkin.read(nbt);
        try {
            owner = nbt.hasKey("Owner") ? UUID.fromString(nbt.getString("Owner")) : null;
        } catch (IllegalArgumentException e) {
            owner = null;
        }
        readStore(nbt.getCompoundTag("Store"));
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound t = new NBTTagCompound();
        t.setByte("Tier", (byte) tier);
        t.setByte("Facing", (byte) facing);
        BarrelSkin.write(t, skin);
        writeKind(t);
        t.setLong("Amount", amount);
        t.setLong("Capacity", capacity());
        if (locked) t.setBoolean("Locked", true);
        if (voidOverflow) t.setBoolean("Void", true);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, t);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        NBTTagCompound t = pkt.func_148857_g();
        int oldFacing = facing, oldSkin = skin;
        tier = BarrelTier.clamp(Math.min(t.getByte("Tier"), BarrelTier.COUNT - 1));
        facing = TileBarrel.facingOf(t.getByte("Facing"));
        skin = BarrelSkin.read(t);
        forgetKind();
        readKind(t);
        shownAmount = t.getLong("Amount");
        shownCapacity = t.getLong("Capacity");
        shownLocked = t.getBoolean("Locked");
        shownVoid = t.getBoolean("Void");
        if ((oldFacing != facing || oldSkin != skin) && worldObj != null)
            worldObj.markBlockRangeForRenderUpdate(xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);
    }
}
