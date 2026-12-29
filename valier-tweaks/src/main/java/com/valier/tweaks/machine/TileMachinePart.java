package com.valier.tweaks.machine;

/** A casing, shell, chimney or tank of a Valier machine: no ticks and nothing saved, it only points at its controller. */
public class TileMachinePart extends TileMachineIO {

    TileArcaneBoiler owner;

    @Override
    public boolean canUpdate() {
        return false;
    }

    private long asked = -100;

    @Override
    TileArcaneBoiler machine() {
        if (owner != null && owner.length > 0 && !owner.isInvalid() && !owner.unloaded) return owner;
        owner = null;
        // Loaded again without its controller's chunk (or the other way round): the controller finds its blocks again
        if (worldObj != null && !worldObj.isRemote && worldObj.getTotalWorldTime() - asked >= 20
            && BlockMachinePart.formed(worldObj.getBlockMetadata(xCoord, yCoord, zCoord))) {
            asked = worldObj.getTotalWorldTime();
            TileArcaneBoiler.changedNear(worldObj, xCoord, yCoord, zCoord);
        }
        return null;
    }
}
