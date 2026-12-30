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
        if (m instanceof TileGrandMachine && m.kind() == GrandKind.ACTIVE_TRANSFORMER)
            return MachineProfile.gregTech() ? ActiveWork.accept((TileGrandMachine)m, this, side, volts, amps) : 0;
        if (m instanceof TileGrandMachine && m.kind() == GrandKind.MANUAL)
            return MachineProfile.gregTech() ? ManualWork.accept((TileGrandMachine) m, this, side, volts, amps) : 0;
        return m == null ? 0 : m.injectEnergyUnits(side, volts, amps);
    }

    @Override
    public boolean inputEnergyFrom(ForgeDirection side) {
        TileSoloMachine source = powered();
        if (source instanceof TileGrandMachine && source.kind() == GrandKind.ACTIVE_TRANSFORMER)
            return MachineProfile.gregTech() && ActiveWork.port((TileGrandMachine)source, this, side, true);
        if (source instanceof TileGrandMachine && source.kind() == GrandKind.MANUAL)
            return MachineProfile.gregTech() && ManualWork.port((TileGrandMachine) source, this, side, true);
        return source != null && source.inputEnergyFrom(side);
    }

    @Override
    public boolean outputsEnergyTo(ForgeDirection side) {
        if (owner instanceof TileGrandMachine && !owner.isInvalid() && !owner.unloaded && owner.length > 0
            && ((TileGrandMachine)owner).kind() == GrandKind.ACTIVE_TRANSFORMER)
            return MachineProfile.gregTech() && ActiveWork.port((TileGrandMachine)owner, this, side, false);
        return owner instanceof TileGrandMachine && !owner.isInvalid() && !owner.unloaded && owner.length > 0
            && ((TileGrandMachine) owner).kind() == GrandKind.MANUAL && MachineProfile.gregTech()
            && ManualWork.port((TileGrandMachine) owner, this, side, false);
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
