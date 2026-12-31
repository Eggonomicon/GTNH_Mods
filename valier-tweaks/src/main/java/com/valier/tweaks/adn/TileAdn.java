package com.valier.tweaks.adn;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

import com.valier.tweaks.pipe.TeamScope;

/** A block of an Arcane Dimensional Network: whose it is, its network's name and the way it faces. It never ticks. */
public abstract class TileAdn extends TileEntity {

    public static final String DEFAULT = "Main";

    UUID owner;
    /** Its team, and its network's name there. */
    String scope = "", net = DEFAULT;
    public int facing = 3;
    /** For players' computers: its network has its Loom. */
    public boolean on;

    @Override
    public boolean canUpdate() {
        return false;
    }

    /** {@link BlockAdn#LOOM}, VAULT or GLASS. */
    public abstract int kind();

    boolean server() {
        return worldObj != null && !worldObj.isRemote;
    }

    AdnNet network() {
        return !server() || scope.isEmpty() ? null : AdnNets.of(this);
    }

    public void setOwner(UUID id) {
        owner = id;
        scope = String.valueOf(TeamScope.of(id));
        AdnNets.join(this);
        saveSoon();
    }

    static String clean(String to) {
        to = to == null ? "" : to.replaceAll("[^\\p{L}\\p{N} _.-]", "")
            .trim();
        return to.length() > 24 ? to.substring(0, 24)
            .trim() : to;
    }

    /** Joins the network of another name (in its team). */
    public void rename(String to) {
        to = clean(to);
        if (to.isEmpty() || to.equals(net)) return;
        AdnNets.leave(this);
        net = to;
        AdnNets.join(this);
        saveSoon();
    }

    void saveSoon() {
        if (server()) worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
    }

    /** Players near it see how it is now, if that changed. */
    public void shown() {
        if (!server()) return;
        AdnNet n = network();
        boolean now = n != null && n.on() && (kind() != BlockAdn.LOOM || AdnNets.place(this)
            .equals(n.loom));
        if (now != on) {
            on = now;
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    /** Its block is gone for good. */
    void broken() {
        AdnNets.leave(this);
    }

    @Override
    public void validate() {
        super.validate();
        if (server()) AdnNets.loaded(this);
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        if (owner != null) t.setString("Owner", owner.toString());
        t.setString("Scope", scope);
        t.setString("Net", net);
        t.setByte("Facing", (byte) facing);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        try {
            owner = t.hasKey("Owner") ? UUID.fromString(t.getString("Owner")) : null;
        } catch (IllegalArgumentException e) {
            owner = null;
        }
        scope = t.getString("Scope");
        net = t.hasKey("Net") ? t.getString("Net") : DEFAULT;
        facing = Math.max(2, Math.min(5, t.getByte("Facing")));
    }

    void describe(NBTTagCompound t) {}

    void described(NBTTagCompound t) {}

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound t = new NBTTagCompound();
        t.setByte("F", (byte) facing);
        t.setBoolean("On", on);
        t.setString("Net", net);
        describe(t);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, t);
    }

    @Override
    public void onDataPacket(NetworkManager m, S35PacketUpdateTileEntity p) {
        NBTTagCompound t = p.func_148857_g();
        facing = Math.max(2, Math.min(5, t.getByte("F")));
        on = t.getBoolean("On");
        net = t.getString("Net");
        described(t);
        if (worldObj != null) worldObj.markBlockRangeForRenderUpdate(xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);
    }
}
