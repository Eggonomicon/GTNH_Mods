package com.valier.tweaks.adn;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Optional;

/**
 * The Astral Bridge: an ME network whose cable touches it and the Arcane Dimensional Network of its name use each other. Each
 * holds what it holds; both see, take and make all of it. The work is done by {@link AeLink}; without AE2 this is a block and
 * no more. It never ticks.
 */
@Optional.Interface(iface = "appeng.api.networking.IGridHost", modid = "appliedenergistics2")
public class TileBridge extends TileAdn implements appeng.api.networking.IGridHost {

    static final boolean AE = Loader.isModLoaded("appliedenergistics2");
    /** The four things it does, each to be switched off in its menu. */
    static final int GIVE = 1, USE = 2, OFFER = 4, ORDER = 8;

    int does = GIVE | USE | OFFER | ORDER;
    /** This network's priority as a storage of the ME network. */
    int priority;
    /** With AE2: its {@link AeLink}. */
    AdnNet.Joined link;
    /** What AE2 keeps for its node. */
    NBTTagCompound node = new NBTTagCompound();

    @Override
    public int kind() {
        return BlockAdn.BRIDGE;
    }

    boolean does(int what) {
        return (does & what) != 0;
    }

    /** It stands in that network from now on. */
    void link(AdnNet n) {
        if (AE && link == null && n != null) link = new AeLink(this, n);
    }

    /** It is broken or goes to another network; or only its chunk unloads. */
    void unlink(boolean forGood) {
        if (link != null) ((AeLink) link).leave(forGood);
        link = null;
    }

    void set(int what, int priority) {
        boolean moved = priority != this.priority;
        does = what;
        this.priority = priority;
        if (link != null) ((AeLink) link).switched(moved);
        saveSoon();
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (!server()) return;
        unlink(false);
        AdnNets.HERE.remove(this);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (server()) unlink(false);
    }

    @Override
    @Optional.Method(modid = "appliedenergistics2")
    public appeng.api.networking.IGridNode getGridNode(ForgeDirection side) {
        return link == null ? null : ((AeLink) link).getActionableNode();
    }

    @Override
    @Optional.Method(modid = "appliedenergistics2")
    public appeng.api.util.AECableType getCableConnectionType(ForgeDirection side) {
        return appeng.api.util.AECableType.SMART;
    }

    @Override
    @Optional.Method(modid = "appliedenergistics2")
    public void securityBreak() {
        worldObj.func_147480_a(xCoord, yCoord, zCoord, true);
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        t.setByte("Does", (byte) does);
        t.setInteger("Priority", priority);
        if (link != null) node = ((AeLink) link).node();
        t.setTag("Node", node);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        if (t.hasKey("Does")) does = t.getByte("Does");
        priority = t.getInteger("Priority");
        node = t.getCompoundTag("Node");
    }
}
