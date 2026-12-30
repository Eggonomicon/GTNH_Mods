package com.valier.tweaks.machine;

import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.common.Optional;

/** A casing, shell, chimney or tank of a Valier machine: no ticks and nothing saved, it only points at its controller. */
@Optional.Interface(iface = "gregtech.api.interfaces.tileentity.IEnergyConnected", modid = "gregtech")
public class TileMachinePart extends TileMachineIO implements gregtech.api.interfaces.tileentity.IEnergyConnected {

    // ---- EU (2.22.0: for a machine that runs on it) -----------------------------------------------------------------------

    private TileSoloMachine powered() {
        return lets(POWER) ? TileSoloMachine.of(this) : null;
    }

    @Override
    public long injectEnergyUnits(ForgeDirection side, long volts, long amps) {
        TileSoloMachine m = powered();
        return m == null ? 0 : m.injectEnergyUnits(side, volts, amps);
    }

    @Override
    public boolean inputEnergyFrom(ForgeDirection side) {
        TileSoloMachine source = powered();
        return source != null && source.inputEnergyFrom(side);
    }

    @Override
    public boolean outputsEnergyTo(ForgeDirection side) {
        return false;
    }

    @Override
    public byte getColorization() {
        return -1;
    }

    @Override
    public byte setColorization(byte c) {
        return -1;
    }

    // ---- its machine ------------------------------------------------------------------------------------------------------

    TileMachine owner;

    @Override
    public boolean canUpdate() {
        return false;
    }

    private long asked = -100;

    @Override
    TileMachine machine() {
        if (owner != null && owner.length > 0 && !owner.isInvalid() && !owner.unloaded) return owner;
        owner = null;
        // Loaded again without its controller's chunk (or the other way round): the controller finds its blocks again
        if (worldObj != null && !worldObj.isRemote && worldObj.getTotalWorldTime() - asked >= 20
            && BlockMachinePart.formed(worldObj.getBlockMetadata(xCoord, yCoord, zCoord))) {
            asked = worldObj.getTotalWorldTime();
            TileMachine.changedNear(worldObj, xCoord, yCoord, zCoord);
        }
        return null;
    }
}
