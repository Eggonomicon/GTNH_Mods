package com.valier.tweaks.machine;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;

/** 2.22.0: a hatch of a large machine: only what it is for goes through it. The energy hatch takes ember too. */
public class TileMachineHatch extends TileMachinePart {

    private int facing = 2;

    private int kind() {
        return worldObj == null ? -1 : getBlockMetadata() & 7;
    }

    @Override
    boolean lets(int what) {
        return what == kind();
    }

    public int facing() {
        return facing;
    }

    void face(int side) {
        facing = side;
        markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound t = new NBTTagCompound();
        t.setByte("F", (byte) facing);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, t);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        facing = pkt.func_148857_g()
            .getByte("F");
        worldObj.func_147479_m(xCoord, yCoord, zCoord);
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        t.setByte("Facing", (byte) facing);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        facing = t.getByte("Facing");
        if (facing < 2 || facing > 5) facing = 2;
    }
}
