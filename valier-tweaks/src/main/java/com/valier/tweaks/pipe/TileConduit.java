package com.valier.tweaks.pipe;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.common.Optional;

/**
 * 2.16.0: a Valier Conduit (or, at the Wireless tier, a Universal Pipe). One block carrying three pipes, its
 * <b>lanes</b>: items, fluids (GregTech's gases are fluids, so gases too) and essentia. Each lane is a whole Valier pipe
 * of its kind ({@link Lane}, a {@link TilePipe} that lives in this block): it joins pipes of its kind and the same lane
 * of other conduits, touches the blocks of its kind, and has its own faces, modes, lists and tags. The pipe networks
 * ({@link PipeNetworks}) run lanes exactly as pipes, so a conduit costs what three pipes cost, and nothing while idle.
 * <p>
 * Shared by the lanes: the sides shut with a wrench, the owner, the tier. To the world the conduit is an item duct
 * (GregTech item pipes deliver into its item lane) and a Thaumcraft essentia transport and source (TC tubes, jars and
 * the infusion matrix draw from its essentia lane's Provide faces), as the pipes of those kinds are.
 */
@Optional.InterfaceList({ @Optional.Interface(iface = "cofh.api.transport.IItemDuct", modid = "CoFHAPI|transport"),
    @Optional.Interface(iface = "thaumcraft.api.aspects.IEssentiaTransport", modid = "Thaumcraft"),
    @Optional.Interface(iface = "thaumcraft.api.aspects.IAspectSource", modid = "Thaumcraft") })
public class TileConduit extends TileEntity
    implements cofh.api.transport.IItemDuct, thaumcraft.api.aspects.IEssentiaTransport, thaumcraft.api.aspects.IAspectSource, net.minecraftforge.fluids.IFluidHandler {

    public static final PipeKind[] LANES = PipeKind.values();
    /** Menu and WAILA words for each lane. */
    public static final String[] LANE_WORDS = { "Items", "Fluids & gases", "Essentia" };

    final Lane[] lanes = new Lane[LANES.length];
    int blocked;
    /**
     * The look (2.16.0): bit k set while lane k's network touches some block (only those strands are drawn), and the
     * last liquid and gas its fluids lane carried (Forge fluid ids; -1: none yet), which tint the fluid and gas strands.
     */
    public int used = -1, liquid = -1, gas = -1;
    UUID owner;
    String ownerName = "";

    public TileConduit() {
        for (PipeKind k : LANES) lanes[k.ordinal()] = new Lane(this, k);
    }

    @Override
    public boolean canUpdate() {
        return false;
    }

    /** One lane: a pipe of that kind living in the conduit. */
    public TilePipe lane(PipeKind kind) {
        Lane l = lanes[kind.ordinal()];
        if (l.xCoord != xCoord || l.yCoord != yCoord || l.zCoord != zCoord || l.getWorldObj() != worldObj) sync();
        return l;
    }

    /** The lanes, in order (items, fluids, essentia). */
    public TilePipe[] lanes() {
        sync();
        return lanes;
    }

    // ---- 2.18.0: its fluids lane, for blocks that push or pull fluid themselves --------------------------------------

    @Override
    public int fill(ForgeDirection from, net.minecraftforge.fluids.FluidStack resource, boolean doFill) {
        return lane(PipeKind.FLUID).fill(from, resource, doFill);
    }

    @Override
    public net.minecraftforge.fluids.FluidStack drain(ForgeDirection from, net.minecraftforge.fluids.FluidStack resource, boolean doDrain) {
        return lane(PipeKind.FLUID).drain(from, resource, doDrain);
    }

    @Override
    public net.minecraftforge.fluids.FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        return lane(PipeKind.FLUID).drain(from, maxDrain, doDrain);
    }

    @Override
    public boolean canFill(ForgeDirection from, net.minecraftforge.fluids.Fluid fluid) {
        return lane(PipeKind.FLUID).canFill(from, fluid);
    }

    @Override
    public boolean canDrain(ForgeDirection from, net.minecraftforge.fluids.Fluid fluid) {
        return lane(PipeKind.FLUID).canDrain(from, fluid);
    }

    @Override
    public net.minecraftforge.fluids.FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return lane(PipeKind.FLUID).getTankInfo(from);
    }

    /** The lane a click on that side means: the first touching a block there (items, fluids, essentia), else items. */
    public TilePipe laneOn(int side) {
        sync();
        if (side >= 0 && side < 6) for (Lane l : lanes) if (l.blockOn(side)) return l;
        return lanes[0];
    }

    public int tier() {
        return PipeTier.clamp(getBlockMetadata());
    }

    /** Joins of all the lanes together (for the shape): bits 0-5 a pipe on that side, bits 6-11 a block. */
    public int conn() {
        int c = 0;
        for (Lane l : lanes) c |= l.conn;
        return c;
    }

    public UUID owner() {
        return owner;
    }

    public void setOwner(UUID id, String name) {
        owner = id;
        ownerName = name == null ? "" : name;
        sync();
    }

    /** The lanes take the conduit's place, world, owner and shut sides. */
    void sync() {
        for (Lane l : lanes) {
            l.setWorldObj(worldObj);
            l.xCoord = xCoord;
            l.yCoord = yCoord;
            l.zCoord = zCoord;
            l.owner = owner;
            l.ownerName = ownerName;
            l.blocked = blocked;
        }
    }

    /** Works out every lane's joins again (server). */
    public void updateConnections() {
        if (worldObj == null || worldObj.isRemote) return;
        sync();
        for (Lane l : lanes) l.updateConnections();
    }

    /** A wrench on a side: shut it for every lane (or open it again); the pipe or conduit on the other side follows. */
    public void toggleSide(int side) {
        blocked ^= 1 << side;
        updateConnections();
        ForgeDirection d = ForgeDirection.getOrientation(side);
        TilePipe.refresh(worldObj.getTileEntity(xCoord + d.offsetX, yCoord + d.offsetY, zCoord + d.offsetZ));
        markDirty();
    }

    public boolean shut(int side) {
        return (blocked >> side & 1) != 0;
    }

    // ---- the network --------------------------------------------------------------------------------------------

    @Override
    public void setWorldObj(World w) {
        super.setWorldObj(w);
        sync();
    }

    @Override
    public void validate() {
        super.validate();
        sync();
        if (worldObj != null && !worldObj.isRemote) PipeNetworks.dirty(worldObj, xCoord, yCoord, zCoord);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (worldObj != null && !worldObj.isRemote) PipeNetworks.dirty(worldObj, xCoord, yCoord, zCoord);
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (worldObj != null && !worldObj.isRemote) PipeNetworks.dirty(worldObj, xCoord, yCoord, zCoord);
    }

    // ---- players' computers --------------------------------------------------------------------------------------

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound t = new NBTTagCompound();
        sync();
        int[] s = new int[lanes.length];
        for (int i = 0; i < s.length; i++) s[i] = lanes[i].renderBits();
        t.setIntArray("S", s);
        t.setIntArray("V", new int[] { used, liquid, gas });
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, t);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        NBTTagCompound t = pkt.func_148857_g();
        if (t == null) return;
        sync();
        int[] s = t.getIntArray("S");
        for (int i = 0; i < lanes.length && i < s.length; i++) {
            lanes[i].renderState = s[i];
            lanes[i].conn = s[i] & 0xFFF;
        }
        int[] v = t.getIntArray("V");
        if (v.length == 3) {
            used = v[0];
            liquid = v[1];
            gas = v[2];
        }
        if (worldObj != null) worldObj.markBlockRangeForRenderUpdate(xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);
    }

    /** Each lane's render number (players' computers; the renderer reads these). */
    public int renderState(PipeKind kind) {
        return lanes[kind.ordinal()].renderState;
    }

    // ---- saving -----------------------------------------------------------------------------------------------------

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setByte("Blocked", (byte) blocked);
        net.minecraftforge.fluids.Fluid lf = FluidLook.fluid(liquid), gf = FluidLook.fluid(gas);
        if (lf != null) nbt.setString("Liquid", lf.getName());
        if (gf != null) nbt.setString("Gas", gf.getName());
        if (owner != null) {
            nbt.setLong("OwnerMost", owner.getMostSignificantBits());
            nbt.setLong("OwnerLeast", owner.getLeastSignificantBits());
            nbt.setString("OwnerName", ownerName);
        }
        for (Lane l : lanes) {
            NBTTagCompound c = new NBTTagCompound();
            l.writePipe(c);
            c.removeTag("OwnerMost");
            c.removeTag("OwnerLeast");
            c.removeTag("OwnerName");
            c.removeTag("Blocked");
            nbt.setTag("Lane" + l.k.word, c);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        blocked = nbt.getByte("Blocked") & 63;
        owner = nbt.hasKey("OwnerMost") ? new UUID(nbt.getLong("OwnerMost"), nbt.getLong("OwnerLeast")) : null;
        ownerName = nbt.getString("OwnerName");
        liquid = FluidLook.id(nbt.getString("Liquid"));
        gas = FluidLook.id(nbt.getString("Gas"));
        for (Lane l : lanes) l.readPipe(nbt.getCompoundTag("Lane" + l.k.word));
        sync();
    }

    // ---- to the world: an item duct (items lane), a Thaumcraft transport and source (essentia lane) -----------------

    @Override
    @Optional.Method(modid = "CoFHAPI|transport")
    public ItemStack insertItem(ForgeDirection from, ItemStack item) {
        return lane(PipeKind.ITEM).insertItem(from, item);
    }

    private TilePipe ess() {
        return lane(PipeKind.ESSENTIA);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean isConnectable(ForgeDirection face) {
        return ess().isConnectable(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean canInputFrom(ForgeDirection face) {
        return false;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean canOutputTo(ForgeDirection face) {
        return ess().canOutputTo(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public void setSuction(thaumcraft.api.aspects.Aspect aspect, int amount) {}

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public thaumcraft.api.aspects.Aspect getSuctionType(ForgeDirection face) {
        return ess().getSuctionType(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int getSuctionAmount(ForgeDirection face) {
        return 0;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int takeEssentia(thaumcraft.api.aspects.Aspect aspect, int amount, ForgeDirection face) {
        return ess().takeEssentia(aspect, amount, face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int addEssentia(thaumcraft.api.aspects.Aspect aspect, int amount, ForgeDirection face) {
        return 0;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public thaumcraft.api.aspects.Aspect getEssentiaType(ForgeDirection face) {
        return ess().getEssentiaType(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int getEssentiaAmount(ForgeDirection face) {
        return ess().getEssentiaAmount(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int getMinimumSuction() {
        return 0;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean renderExtendedTube() {
        return false;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public thaumcraft.api.aspects.AspectList getAspects() {
        return ess().getAspects();
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public void setAspects(thaumcraft.api.aspects.AspectList aspects) {}

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean doesContainerAccept(thaumcraft.api.aspects.Aspect tag) {
        return false;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int addToContainer(thaumcraft.api.aspects.Aspect tag, int amount) {
        return amount;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean takeFromContainer(thaumcraft.api.aspects.Aspect tag, int amount) {
        return ess().takeFromContainer(tag, amount);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean takeFromContainer(thaumcraft.api.aspects.AspectList ot) {
        return ess().takeFromContainer(ot);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean doesContainerContainAmount(thaumcraft.api.aspects.Aspect tag, int amount) {
        return ess().doesContainerContainAmount(tag, amount);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean doesContainerContain(thaumcraft.api.aspects.AspectList ot) {
        return ess().doesContainerContain(ot);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int containerContains(thaumcraft.api.aspects.Aspect tag) {
        return ess().containerContains(tag);
    }

    /**
     * One lane: a pipe of one kind living in a conduit. It is never in the world's tile entity list: the conduit gives it
     * its place and world, saves it, and tells the networks when it comes or goes. Anything a pipe does to itself (mark
     * dirty, check it's still there, its tier) goes to the conduit.
     */
    public static final class Lane extends TilePipe {

        final TileConduit host;
        final PipeKind k;

        Lane(TileConduit host, PipeKind k) {
            this.host = host;
            this.k = k;
        }

        @Override
        public PipeKind kind() {
            return k;
        }

        @Override
        public int tier() {
            return host.tier();
        }

        @Override
        public boolean isInvalid() {
            return host.isInvalid();
        }

        @Override
        public void markDirty() {
            host.markDirty();
        }

        @Override
        public Block getBlockType() {
            return host.getBlockType();
        }

        @Override
        public int getBlockMetadata() {
            return host.getBlockMetadata();
        }

        @Override
        public TileEntity host() {
            return host;
        }

        @Override
        public TileConduit conduit() {
            return host;
        }

        @Override
        public void toggleSide(int side) {
            host.toggleSide(side);
        }

        // The conduit tells the networks; a lane is never validated or unloaded on its own.
        @Override
        public void validate() {}

        @Override
        public void invalidate() {}

        @Override
        public void onChunkUnload() {}

        @Override
        public Packet getDescriptionPacket() {
            return null;
        }
    }
}
