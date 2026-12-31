package com.valier.tweaks.grid;

import net.minecraft.nbt.NBTTagCompound;

/**
 * A Grid Cell: the network's storage (EU). Points draw on cells when plugs don't give enough; what plugs give that no
 * point takes charges cells. It moves at most 4 times its tier's per-tick amount (or its own limit) a tick; broken or
 * picked up, it keeps its energy.
 */
public class TileGridCell extends TileGrid {

    public long stored;
    /** 2.28.0: the quarters it shows lit, 0 to 4: told to players' computers when it changes, looked at once a second. */
    public int shownLevel;

    /** The quarters it holds, begun ones too; near where one ends it stays what it was. */
    int level() {
        double q = 4.0 * stored / Math.max(1, capacity());
        if (stored > 0 && q > shownLevel - 1.08 && q < shownLevel + .08) return shownLevel;
        return (int) Math.min(4, Math.ceil(q));
    }

    void look() {
        int l = level();
        if (l == shownLevel) return;
        shownLevel = l;
        if (worldObj != null) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    NBTTagCompound description() {
        NBTTagCompound t = super.description();
        t.setByte("Level", (byte) (shownLevel = level()));
        return t;
    }

    @Override
    public void onDataPacket(net.minecraft.network.NetworkManager nm, net.minecraft.network.play.server.S35PacketUpdateTileEntity pkt) {
        int was = shownLevel;
        shownLevel = pkt.func_148857_g()
            .getByte("Level");
        super.onDataPacket(nm, pkt);
        if (was != shownLevel && worldObj != null) worldObj.markBlockRangeForRenderUpdate(xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);
    }

    @Override
    public int kind() {
        return CELL;
    }

    public long capacity() {
        return GridTier.cellEu(tier);
    }

    @Override
    public long maxPerTick() {
        long m = GridTier.perTick(tier) * 4;
        return limit > 0 ? Math.min(limit, m) : m;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        if (stored > 0) nbt.setLong("Stored", stored);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        stored = Math.max(0, Math.min(capacity(), nbt.getLong("Stored")));
    }
}
