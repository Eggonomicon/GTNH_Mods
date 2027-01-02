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
 * something fills or drains it. What it holds is its own {@link TankStore}, or its channel's when linked (2.17.0,
 * {@link TankChannels}). Players' computers get what it holds and how much for its face, at most every 10 ticks
 * ({@link BarrelSync}); comparators read how full it is.
 */
public abstract class TileTankBarrel extends TileEntity implements StoreSides.Host {

    public int tier;
    /** The side its label faces (2 to 5). */
    public int facing = 3;
    public int skin;
    UUID owner;
    /** The scope and name of its channel ("" when not linked). */
    String scope = "", channel = "";
    /** Its own store (used when not linked; what it keeps when it leaves a channel). On players' computers: what its face shows. */
    final TankStore own = new TankStore(kind());
    private TankChannels.Channel linked;
    /** The store that lists this barrel among those showing it (server). */
    private TankStore watching;
    /** Broken or unloaded: it shows nothing any more. */
    private boolean gone;
    /** Set when a wrench took it, so breaking it drops nothing more. */
    public boolean pickedUp; // public: 2.16.0 conduit tests clear barrels without drops
    private int lastComparator = -1;

    // On players' computers: what the face shows.
    public long shownAmount, shownCapacity;
    public boolean shownLocked, shownVoid;
    /** Its channel ("": not linked) and how many barrels share it. */
    public String shownChannel = "";
    public int shownBarrels;
    /** The face's text and the amount it was made for (client only). */
    public String label;
    public long labelFor = -1;
    /** Client only: the name over the window and what it was made for; an aspect's icon and its tag. */
    public String nameKey, name, iconFor;
    public Object[] icon;

    protected TileTankBarrel() {
        own.onChange = this::markChunk;
    }

    /** 2.33.0: what it pumps by itself; null for essentia. */
    private final StoreSides sides = kind() == BlockTankBarrel.FLUID ? new StoreSides(this, StoreSides.FLUIDS) : null;

    @Override
    public StoreSides sides() {
        return sides;
    }

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    public void validate() {
        super.validate();
        if (sides != null) sides.loaded();
        gone = false;
        if (worldObj != null && !worldObj.isRemote) BarrelSync.tankLoaded(this); // a tick later: its neighbours are there
        TileTankController.changed(this); // 2.15.0: controllers near it find their barrels again
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (sides != null) sides.gone();
        unwatch();
        BarrelSync.tankGone(this);
        TileTankController.changed(this);
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (sides != null) sides.gone();
        unwatch();
        BarrelSync.tankGone(this);
        TileTankController.changed(this);
    }

    /** A tick after it loaded or was placed (server). */
    void loaded() {
        store(); // linked, its store lists it and its face shows the channel
    }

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

    // ---- its store ----------------------------------------------------------------------------------------------------

    /** The store it uses now (server). On players' computers: its own, holding what its face shows. */
    public TankStore store() {
        own.stacks = BarrelTier.stacks(BlockTankBarrel.tier(tier));
        if (worldObj == null || worldObj.isRemote) return own;
        if (!channel.isEmpty()) {
            if (linked == null || linked.removed) {
                TankChannels data = TankChannels.get();
                linked = data == null ? null : data.resolve(this);
                if (linked == null) channel = ""; // its channel is gone
            }
            if (linked != null) {
                watch(linked.store);
                return linked.store;
            }
        }
        watch(own);
        return own;
    }

    TankChannels.Channel linked() {
        return linked;
    }

    void linkTo(TankChannels.Channel c) {
        linked = c;
        TileTankController.changed(this); // controllers near it find their barrels' stores again
        store();
        markChunk();
        // Storage buses and the like look again (they see the channel's store now, or its own).
        if (worldObj != null && !worldObj.isRemote) worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord, zCoord, getBlockType());
    }

    private void watch(TankStore s) {
        if (watching == s || gone) return;
        if (watching != null) watching.viewers.remove(this);
        watching = s;
        s.viewers.add(this);
        s.show();
    }

    private void unwatch() {
        gone = true;
        if (watching != null) watching.viewers.remove(this);
        watching = null;
    }

    /** Whether it holds (or is locked to) a fluid or aspect. */
    public boolean holdsKind() {
        return store().what != null;
    }

    public long amount() {
        return store().amount;
    }

    public long capacity() {
        return store().capacity();
    }

    public boolean locked() {
        return store().locked;
    }

    public boolean voids() {
        return store().voidOverflow;
    }

    /** How much more fits. */
    long room() {
        return store().room();
    }

    /** From {@link BarrelSync}, at most every 10 ticks after its store changed: the face and comparators. */
    void sync() {
        if (worldObj == null || worldObj.isRemote || isInvalid()) return;
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        int c = comparator();
        if (c != lastComparator) {
            lastComparator = c;
            worldObj.func_147453_f(xCoord, yCoord, zCoord, getBlockType());
        }
    }

    int comparator() {
        return store().comparator();
    }

    void markChunk() {
        if (worldObj != null && !worldObj.isRemote) worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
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

    public String channel() {
        return channel;
    }

    // ---- saving ----------------------------------------------------------------------------------------------------

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        if (sides != null) sides.write(nbt);
        nbt.setByte("Tier", (byte) tier);
        nbt.setByte("Facing", (byte) facing);
        BarrelSkin.write(nbt, skin);
        if (owner != null) nbt.setString("Owner", owner.toString());
        if (!channel.isEmpty()) {
            nbt.setString("Scope", scope);
            nbt.setString("Channel", channel);
        }
        nbt.setTag("Store", own.write(new NBTTagCompound()));
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        if (sides != null) sides.read(nbt);
        tier = BlockTankBarrel.tier(nbt.getByte("Tier"));
        facing = TileBarrel.facingOf(nbt.getByte("Facing"));
        skin = BarrelSkin.read(nbt);
        try {
            owner = nbt.hasKey("Owner") ? UUID.fromString(nbt.getString("Owner")) : null;
        } catch (IllegalArgumentException e) {
            owner = null;
        }
        scope = nbt.getString("Scope");
        channel = nbt.getString("Channel");
        own.read(nbt.getCompoundTag("Store"));
        linked = null;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound t = new NBTTagCompound();
        TankStore st = store();
        t.setByte("Tier", (byte) tier);
        t.setByte("Facing", (byte) facing);
        BarrelSkin.write(t, skin);
        st.writeWhat(t);
        t.setLong("Amount", st.amount);
        t.setLong("Capacity", st.capacity());
        if (st.locked) t.setBoolean("Locked", true);
        if (st.voidOverflow) t.setBoolean("Void", true);
        if (linked != null) {
            t.setString("Channel", linked.name);
            t.setInteger("Barrels", linked.barrels());
        }
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, t);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        NBTTagCompound t = pkt.func_148857_g();
        int oldFacing = facing, oldSkin = skin;
        tier = BlockTankBarrel.tier(t.getByte("Tier"));
        facing = TileBarrel.facingOf(t.getByte("Facing"));
        skin = BarrelSkin.read(t);
        own.readWhat(t);
        shownAmount = t.getLong("Amount");
        shownCapacity = t.getLong("Capacity");
        shownLocked = t.getBoolean("Locked");
        shownVoid = t.getBoolean("Void");
        shownChannel = t.getString("Channel");
        shownBarrels = t.getInteger("Barrels");
        if ((oldFacing != facing || oldSkin != skin) && worldObj != null)
            worldObj.markBlockRangeForRenderUpdate(xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);
    }
}
