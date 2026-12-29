package com.valier.tweaks.pipe;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import cpw.mods.fml.common.Optional;

/**
 * A pipe. It never ticks and holds nothing in transit: {@link PipeNetworks} finds which pipes join up and runs only the
 * Extract and Request faces, each on its own timer, moving straight from block to block. The pipe keeps which of its
 * sides join (other pipes of its kind, or a block with an inventory or tank), which sides a player shut with a wrench,
 * and the settings of each face touching a block ({@link FaceConfig}).
 * <p>
 * Players' computers get one number per pipe: its joins and the face modes ({@link #renderState}), all the renderer
 * reads.
 */
@Optional.InterfaceList({ @Optional.Interface(iface = "cofh.api.transport.IItemDuct", modid = "CoFHAPI|transport"),
    @Optional.Interface(iface = "thaumcraft.api.aspects.IEssentiaTransport", modid = "Thaumcraft"),
    @Optional.Interface(iface = "thaumcraft.api.aspects.IAspectSource", modid = "Thaumcraft") })
public class TilePipe extends TileEntity
    implements cofh.api.transport.IItemDuct, thaumcraft.api.aspects.IEssentiaTransport, thaumcraft.api.aspects.IAspectSource, IFluidHandler {

    /** Sides shut with a wrench (bit per ForgeDirection ordinal). */
    int blocked;
    /** Bits 0-5: joined to a pipe on that side; bits 6-11: touching a block with an inventory (or tank) there. */
    int conn;
    final FaceConfig[] faces = new FaceConfig[6];
    /** A creative pipe's centre: what it makes, endlessly ({@link CreativeSource}); null on other tiers. */
    FaceConfig source;
    /** The "side" of a creative pipe's source settings (menus, the network). */
    public static final int SOURCE = 6;
    UUID owner;
    String ownerName = "";
    /** 2.8.0, Essentia Tubes: what its network offers Thaumcraft through it, worked out at most once a tick. */
    long offerTick = -1;
    int offerSide;
    Object offer;
    /** 2.18.0, fluid pipes: what its network offers a block that drains it, once a tick; when it last looked at its joins. */
    long portTick = -1, joinedAt = -100;
    int portSide;
    java.util.List<FluidStack> portOffer;
    /** Players' computers: {@link #conn} plus three bits per side for the face modes, from bit 12. */
    public volatile int renderState;

    @Override
    public boolean canUpdate() {
        return false;
    }

    public PipeKind kind() {
        Block b = getBlockType();
        return b instanceof BlockPipe ? ((BlockPipe) b).kind : PipeKind.ITEM;
    }

    public int tier() {
        return PipeTier.clamp(getBlockMetadata());
    }

    public boolean pipeOn(int side) {
        return (conn >> side & 1) != 0;
    }

    public boolean blockOn(int side) {
        return (conn >> (6 + side) & 1) != 0;
    }

    public boolean creative() {
        return tier() == PipeTier.CREATIVE;
    }

    /**
     * The face settings of a side touching a block (made with the defaults the first time), or null. Side
     * {@link #SOURCE}: a creative pipe's source settings.
     * <p>
     * 2.4.5: a creative pipe supplies what it touches out of the box. Its new source starts on Pull and its new faces on
     * Push, so setting the source's Allow list is all it takes. Before, both started on Provide, which only answers
     * Request faces, so a fresh creative pipe beside a chest moved nothing. Saved settings keep their modes.
     */
    public FaceConfig face(int side) {
        if (side == SOURCE) {
            if (!creative()) return null;
            if (source == null) {
                source = new FaceConfig();
                source.mode = FaceMode.EXTRACT;
            }
            return source;
        }
        if (side < 0 || side > 5 || !blockOn(side)) return null;
        if (faces[side] == null) {
            faces[side] = new FaceConfig();
            if (creative()) faces[side].mode = FaceMode.INSERT;
        }
        return faces[side];
    }

    /** An item pipe whose face on that side takes things out of the block there (Extract, or Provide for Requests). */
    public boolean pullsFrom(int side) {
        if (kind() != PipeKind.ITEM || !blockOn(side)) return false;
        FaceConfig f = faces[side];
        FaceMode m = f == null ? creative() ? FaceMode.INSERT : FaceMode.PROVIDE : f.mode;
        return m == FaceMode.EXTRACT || m == FaceMode.PROVIDE || m == FaceMode.PUSH_PULL;
    }

    /**
     * 2.4.3: as a CoFH item duct, GregTech item pipes (GT6-style) connect to an item pipe and deliver into it
     * ({@link GtPipes}). Only a GregTech item pipe on that side pushes in this way, through a Provide or Push/Pull face,
     * on to the network's Push faces (as a loot spawner does). Machines that push their output into ducts are refused,
     * so a face on Provide doesn't start taking every neighbour's output. Returns what's left.
     */
    @Override
    @Optional.Method(modid = "CoFHAPI|transport")
    public ItemStack insertItem(ForgeDirection from, ItemStack item) {
        if (item == null || worldObj == null || worldObj.isRemote || from == null || from == ForgeDirection.UNKNOWN
            || kind() != PipeKind.ITEM) return item;
        int x = xCoord + from.offsetX, y = yCoord + from.offsetY, z = zCoord + from.offsetZ;
        if (y < 0 || y >= worldObj.getHeight() || !worldObj.blockExists(x, y, z) || !GtPipes.isItemPipe(worldObj.getTileEntity(x, y, z)))
            return item;
        return PipeNetworks.pushInto(worldObj, xCoord, yCoord, zCoord, from.ordinal(), item);
    }

    // ---- 2.18.0: blocks that push fluid into a fluid pipe, or pull it out, themselves ({@link FluidPort}) ----------------

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        return FluidPort.fill(this, from, resource, doFill);
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        return resource == null ? null : FluidPort.drain(this, from, resource, resource.amount, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        return FluidPort.drain(this, from, null, maxDrain, doDrain);
    }

    @Override
    public boolean canFill(ForgeDirection from, net.minecraftforge.fluids.Fluid fluid) {
        return FluidPort.canFill(this, from, fluid);
    }

    @Override
    public boolean canDrain(ForgeDirection from, net.minecraftforge.fluids.Fluid fluid) {
        return FluidPort.canDrain(this, from, fluid);
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return FluidPort.info(this, from);
    }

    // ---- 2.8.0: Thaumcraft blocks pulling from an Essentia Tube ------------------------------------------------------

    private boolean essentia() {
        return kind() == PipeKind.ESSENTIA && worldObj != null && !worldObj.isRemote;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean isConnectable(ForgeDirection face) {
        return kind() == PipeKind.ESSENTIA && face != null && face != ForgeDirection.UNKNOWN && blockOn(face.ordinal())
            && (faces[face.ordinal()] == null || faces[face.ordinal()].mode != FaceMode.OFF);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean canInputFrom(ForgeDirection face) {
        return false; // essentia comes in through Pull faces, on their timer
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean canOutputTo(ForgeDirection face) {
        return essentia() && face != null && face != ForgeDirection.UNKNOWN && EssentiaMover.letsPull(this, face.ordinal());
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public void setSuction(thaumcraft.api.aspects.Aspect aspect, int amount) {}

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public thaumcraft.api.aspects.Aspect getSuctionType(ForgeDirection face) {
        // 2.8.1: the aspect a face lets TC pull, though it sucks for nothing (amount 0): the Thaumic Restorer and Automagy's
        // blocks take only when their source's suction type is the aspect they want
        if (!essentia() || face == null || face == ForgeDirection.UNKNOWN) return null;
        return EssentiaMover.typeFor(this, face.ordinal());
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int getSuctionAmount(ForgeDirection face) {
        return 0;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int takeEssentia(thaumcraft.api.aspects.Aspect aspect, int amount, ForgeDirection face) {
        if (!essentia() || face == null || face == ForgeDirection.UNKNOWN) return 0;
        return EssentiaMover.takeFor(this, face.ordinal(), aspect, amount);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int addEssentia(thaumcraft.api.aspects.Aspect aspect, int amount, ForgeDirection face) {
        return 0;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public thaumcraft.api.aspects.Aspect getEssentiaType(ForgeDirection face) {
        if (!essentia() || face == null || face == ForgeDirection.UNKNOWN) return null;
        return EssentiaMover.typeFor(this, face.ordinal());
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int getEssentiaAmount(ForgeDirection face) {
        if (!essentia() || face == null || face == ForgeDirection.UNKNOWN) return 0;
        return EssentiaMover.amountFor(this, face.ordinal());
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

    // As an IAspectSource (the infusion matrix and other users of TC's EssentiaHandler): the network's Provide faces.

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public thaumcraft.api.aspects.AspectList getAspects() {
        return essentia() ? EssentiaMover.offer(this, -1).copy() : new thaumcraft.api.aspects.AspectList();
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
        if (!essentia() || tag == null || amount <= 0 || EssentiaMover.offer(this, -1).getAmount(tag) < amount) return false;
        return EssentiaMover.takeFor(this, -1, tag, amount) >= amount;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean takeFromContainer(thaumcraft.api.aspects.AspectList ot) {
        if (!essentia() || ot == null || !doesContainerContain(ot)) return false;
        boolean all = true;
        for (thaumcraft.api.aspects.Aspect a : ot.getAspects()) all &= EssentiaMover.takeFor(this, -1, a, ot.getAmount(a)) >= ot.getAmount(a);
        return all;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean doesContainerContainAmount(thaumcraft.api.aspects.Aspect tag, int amount) {
        return essentia() && tag != null && EssentiaMover.offer(this, -1).getAmount(tag) >= amount;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean doesContainerContain(thaumcraft.api.aspects.AspectList ot) {
        if (!essentia() || ot == null) return false;
        thaumcraft.api.aspects.AspectList have = EssentiaMover.offer(this, -1);
        for (thaumcraft.api.aspects.Aspect a : ot.getAspects()) if (have.getAmount(a) < ot.getAmount(a)) return false;
        return true;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int containerContains(thaumcraft.api.aspects.Aspect tag) {
        return essentia() && tag != null ? EssentiaMover.offer(this, -1).getAmount(tag) : 0;
    }

    public UUID owner() {
        return owner;
    }

    // ---- 2.16.0: Valier Conduits -------------------------------------------------------------------------------------

    /** The tile entity in the world: the pipe itself, or the conduit a lane belongs to. */
    public TileEntity host() {
        return this;
    }

    /** The conduit this is a lane of, or null for a pipe. */
    public TileConduit conduit() {
        return null;
    }

    /** Whether te is a Valier pipe or conduit (never a block a pipe works with). */
    public static boolean isPipe(TileEntity te) {
        return te instanceof TilePipe || te instanceof TileConduit;
    }

    /** The pipe of that kind at te: a pipe of that kind, or that lane of a conduit; else null. */
    public static TilePipe of(TileEntity te, PipeKind kind) {
        if (te instanceof TilePipe) return ((TilePipe) te).kind() == kind ? (TilePipe) te : null;
        return te instanceof TileConduit ? ((TileConduit) te).lane(kind) : null;
    }

    /** A pipe or conduit at te works out its joins again (server). */
    public static void refresh(TileEntity te) {
        if (te instanceof TilePipe) ((TilePipe) te).updateConnections();
        else if (te instanceof TileConduit) ((TileConduit) te).updateConnections();
    }

    public String ownerName() {
        return ownerName;
    }

    // ---- joins ------------------------------------------------------------------------------------------------------

    /** Works out its joins again (server); tells players and the network when they changed. */
    public void updateConnections() {
        if (worldObj == null || worldObj.isRemote) return;
        int c = 0;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            int s = d.ordinal();
            if ((blocked >> s & 1) != 0) continue;
            int x = xCoord + d.offsetX, y = yCoord + d.offsetY, z = zCoord + d.offsetZ;
            if (y < 0 || y >= worldObj.getHeight() || !worldObj.blockExists(x, y, z)) continue; // never load a chunk
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (isPipe(te)) { // 2.16.0: a pipe of its kind, or a conduit's lane of its kind
                TilePipe p = of(te, kind());
                if (p != null && (p.blocked >> d.getOpposite()
                    .ordinal() & 1) == 0) c |= 1 << s;
            } else if (isTarget(kind(), te, d.getOpposite()) && TeamScope.mayUse(owner, worldObj, x, z)) c |= 1 << (6 + s);
        }
        if (c != conn) {
            conn = c;
            for (int s = 0; s < 6; s++) if (!blockOn(s) && faces[s] != null && faces[s].heldItems.isEmpty() && faces[s].heldFluid == null
                && faces[s].heldEssentia <= 0)
                faces[s] = null; // forget the settings of a side that no longer touches anything (unless it holds something)
            markDirty();
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
            PipeNetworks.dirty(worldObj, xCoord, yCoord, zCoord);
        }
    }

    /** A block a pipe of this kind works with: an inventory with slots (items), a tank (fluids); never another pipe. */
    public static boolean isTarget(PipeKind kind, TileEntity te, ForgeDirection from) {
        if (te == null || te.isInvalid() || isPipe(te)) return false;
        if (kind == PipeKind.ITEM) return te instanceof IInventory && ((IInventory) te).getSizeInventory() > 0;
        if (kind == PipeKind.ESSENTIA) return EssentiaMover.isTarget(te, from); // 2.8.0
        if (!(te instanceof IFluidHandler)) return false;
        try {
            FluidTankInfo[] info = ((IFluidHandler) te).getTankInfo(from);
            // 2.18.0: a GregTech machine shows no tank through a side with a regulator or pump, which moves the fluid itself
            return info != null && info.length > 0 || GtPipes.fluidCover(te, from);
        } catch (Throwable e) {
            return false;
        }
    }

    /** A wrench on a side: shut it (or open it again); the pipe on the other side follows. */
    public void toggleSide(int side) {
        blocked ^= 1 << side;
        updateConnections();
        ForgeDirection d = ForgeDirection.getOrientation(side);
        refresh(worldObj.getTileEntity(xCoord + d.offsetX, yCoord + d.offsetY, zCoord + d.offsetZ));
        markDirty();
    }

    /** Settings changed (mode, filter, tag...): players see the new mode, and the network takes it in. */
    public void faceChanged() {
        markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        PipeNetworks.dirty(worldObj, xCoord, yCoord, zCoord);
    }

    int renderBits() {
        int s = conn & 0xFFF;
        for (int i = 0; i < 6; i++) {
            FaceConfig f = blockOn(i) ? faces[i] : null;
            int m = (f == null ? creative() ? FaceMode.INSERT : FaceMode.PROVIDE : f.mode).ordinal();
            s |= (m & 7) << (12 + 3 * i);
        }
        return s;
    }

    // ---- the network --------------------------------------------------------------------------------------------

    @Override
    public void validate() {
        super.validate();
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
        t.setInteger("S", renderBits());
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, t);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        NBTTagCompound t = pkt.func_148857_g();
        if (t == null) return;
        renderState = t.getInteger("S");
        conn = renderState & 0xFFF;
        if (worldObj != null) worldObj.markBlockRangeForRenderUpdate(xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);
    }

    // ---- saving -----------------------------------------------------------------------------------------------------

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        writePipe(nbt);
    }

    /** Its own settings (2.16.0: apart from TileEntity's, so a conduit's lanes save the same way). */
    void writePipe(NBTTagCompound nbt) {
        nbt.setByte("Blocked", (byte) blocked);
        nbt.setShort("Conn", (short) conn);
        NBTTagList list = new NBTTagList();
        for (int s = 0; s < 6; s++) {
            if (faces[s] == null) continue;
            NBTTagCompound f = faces[s].write();
            f.setByte("Side", (byte) s);
            list.appendTag(f);
        }
        if (list.tagCount() > 0) nbt.setTag("Faces", list);
        if (source != null) nbt.setTag("Source", source.settings());
        if (owner != null) {
            nbt.setLong("OwnerMost", owner.getMostSignificantBits());
            nbt.setLong("OwnerLeast", owner.getLeastSignificantBits());
            nbt.setString("OwnerName", ownerName);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        readPipe(nbt);
    }

    void readPipe(NBTTagCompound nbt) {
        blocked = nbt.getByte("Blocked") & 63;
        conn = nbt.getShort("Conn") & 0xFFF;
        for (int s = 0; s < 6; s++) faces[s] = null;
        NBTTagList list = nbt.getTagList("Faces", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound f = list.getCompoundTagAt(i);
            int s = f.getByte("Side");
            if (s >= 0 && s < 6) faces[s] = FaceConfig.read(f);
        }
        source = nbt.hasKey("Source", 10) ? FaceConfig.read(nbt.getCompoundTag("Source")) : null;
        owner = nbt.hasKey("OwnerMost") ? new UUID(nbt.getLong("OwnerMost"), nbt.getLong("OwnerLeast")) : null;
        ownerName = nbt.getString("OwnerName");
    }
}
