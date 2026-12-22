package com.valier.tweaks.storage;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.pipe.TilePipe;

import cpw.mods.fml.common.Optional;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectSource;
import thaumcraft.api.aspects.IEssentiaContainerItem;
import thaumcraft.api.aspects.IEssentiaTransport;

/**
 * 2.14.0: a Valier Essentia Barrel: one Thaumcraft aspect, lots of it (a tier's stacks are phials of 8: a Basic one
 * holds 512, eight warded jars). Only loaded with Thaumcraft. It is what a jar is to Thaumcraft, on every side:
 * <ul>
 * <li>An essentia transport: TC tubes, alembics, the Thaumatorium and Valier Essentia Tubes fill and drain it. Its
 * suction is a jar's: 32, or 64 when locked (a labelled jar); 0 when full. Like a jar it draws from the TC transport
 * blocks beside it (tubes, alembics), every 5 ticks, only while one is there ({@link BarrelSync}).</li>
 * <li>An aspect source: the infusion matrix (and every other user of TC's EssentiaHandler) draws from it, as from the
 * jars round an altar.</li>
 * <li>An aspect storage for Thaumic Energistics: its essentia storage buses and interfaces see and use the whole
 * barrel.</li>
 * </ul>
 */
@Optional.Interface(iface = "thaumicenergistics.api.storage.IAspectStorage", modid = "thaumicenergistics")
public class TileEssentiaBarrel extends TileTankBarrel
    implements IAspectSource, IEssentiaTransport, thaumicenergistics.api.storage.IAspectStorage {

    /** The aspect it holds or is locked to; null when empty. */
    Aspect aspect;
    /** Whether a Thaumcraft transport block (not a Valier tube, which pushes by itself) is beside it. */
    boolean pulls;

    @Override
    public int kind() {
        return BlockTankBarrel.ESSENTIA;
    }

    @Override
    long perStack() {
        return 8;
    }

    @Override
    public boolean holdsKind() {
        return aspect != null;
    }

    @Override
    void forgetKind() {
        aspect = null;
    }

    public Aspect aspect() {
        return aspect;
    }

    @Override
    public String aspectTag() {
        return aspect == null ? null : aspect.getTag();
    }

    @Override
    boolean use(EntityPlayer p, ItemStack held) {
        return usePhial(p, held);
    }

    @Override
    void writeKind(NBTTagCompound t) {
        if (aspect != null) t.setString("Aspect", aspect.getTag());
    }

    @Override
    void readKind(NBTTagCompound t) {
        aspect = t.hasKey("Aspect") ? Aspect.getAspect(t.getString("Aspect")) : null;
    }

    @Override
    public String kindName() {
        return aspect == null ? "nothing" : aspect.getName();
    }

    /** What it holds, as an int (Thaumcraft's numbers are ints). */
    int held() {
        return (int) Math.min(amount, Integer.MAX_VALUE);
    }

    boolean takes(Aspect a) {
        return a != null && (aspect == null ? !locked : aspect == a);
    }

    /** Puts up to n of an aspect in; returns what it took (void overflow: all of it). */
    int insert(Aspect a, int n, boolean simulate) {
        if (n <= 0 || !takes(a)) return 0;
        int put = (int) Math.min(n, room());
        if (!simulate && put > 0) {
            aspect = a;
            amount += put;
            changed();
        }
        return voidOverflow ? n : put;
    }

    /** Takes up to n of an aspect out; returns what came out. */
    int extract(Aspect a, int n, boolean simulate) {
        if (a == null || a != aspect || n <= 0 || amount <= 0) return 0;
        int out = (int) Math.min(n, amount);
        if (!simulate) {
            amount -= out;
            changed();
        }
        return out;
    }

    // ---- IAspectContainer / IAspectSource (the infusion matrix, Thaumic Energistics, wands' readouts) ------------

    @Override
    public AspectList getAspects() {
        AspectList l = new AspectList();
        if (aspect != null && amount > 0) l.add(aspect, held());
        return l;
    }

    @Override
    public void setAspects(AspectList aspects) {}

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return takes(tag);
    }

    /** What doesn't fit comes back. */
    @Override
    public int addToContainer(Aspect tag, int n) {
        if (worldObj != null && worldObj.isRemote) return n;
        return n - insert(tag, n, false);
    }

    @Override
    public boolean takeFromContainer(Aspect tag, int n) {
        if (worldObj != null && worldObj.isRemote || tag == null || tag != aspect || amount < n) return false;
        extract(tag, n, false);
        return true;
    }

    @Override
    @Deprecated
    public boolean takeFromContainer(AspectList ot) {
        if (ot == null || !doesContainerContain(ot)) return false;
        for (Aspect a : ot.getAspects()) if (a != null) extract(a, ot.getAmount(a), false);
        return true;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int n) {
        return tag != null && tag == aspect && amount >= n;
    }

    @Override
    @Deprecated
    public boolean doesContainerContain(AspectList ot) {
        if (ot == null) return false;
        for (Aspect a : ot.getAspects()) if (a != null && ot.getAmount(a) > 0 && !doesContainerContainAmount(a, ot.getAmount(a))) return false;
        return true;
    }

    @Override
    public int containerContains(Aspect tag) {
        return tag != null && tag == aspect ? held() : 0;
    }

    // ---- IEssentiaTransport (tubes, alembics, the Thaumatorium; Valier Essentia Tubes) -------------------------

    @Override
    public boolean isConnectable(ForgeDirection face) {
        return true;
    }

    @Override
    public boolean canInputFrom(ForgeDirection face) {
        return true;
    }

    @Override
    public boolean canOutputTo(ForgeDirection face) {
        return true;
    }

    @Override
    public void setSuction(Aspect a, int n) {}

    @Override
    public Aspect getSuctionType(ForgeDirection face) {
        return aspect;
    }

    /** A jar's: 32, or 64 locked (a labelled jar); 0 full (unless it voids). */
    @Override
    public int getSuctionAmount(ForgeDirection face) {
        if (room() <= 0 && !voidOverflow) return 0;
        return locked ? 64 : 32;
    }

    @Override
    public int takeEssentia(Aspect a, int n, ForgeDirection face) {
        if (worldObj != null && worldObj.isRemote) return 0;
        return extract(a, n, false);
    }

    @Override
    public int addEssentia(Aspect a, int n, ForgeDirection face) {
        if (worldObj != null && worldObj.isRemote) return 0;
        return insert(a, n, false);
    }

    @Override
    public Aspect getEssentiaType(ForgeDirection face) {
        return amount > 0 ? aspect : null;
    }

    @Override
    public int getEssentiaAmount(ForgeDirection face) {
        return held();
    }

    @Override
    public int getMinimumSuction() {
        return locked ? 64 : 32;
    }

    @Override
    public boolean renderExtendedTube() {
        return false;
    }

    // ---- Thaumic Energistics -------------------------------------------------------------------------------------

    @Override
    @Optional.Method(modid = "thaumicenergistics")
    public int getContainerCapacity() {
        return (int) Math.min(capacity(), Integer.MAX_VALUE);
    }

    @Override
    @Optional.Method(modid = "thaumicenergistics")
    public boolean doesShareCapacity() {
        return false;
    }

    // ---- drawing from the blocks beside it (as a jar does from the tube over it) --------------------------------

    @Override
    void neighbourChanged() {
        lookAround();
    }

    @Override
    void loaded() {
        pulls = false;
        lookAround();
    }

    /** Looks again whether a TC transport block is beside it; pulling barrels are listed in {@link BarrelSync}. */
    void lookAround() {
        if (worldObj == null || worldObj.isRemote || isInvalid()) return;
        boolean any = false;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            int x = xCoord + d.offsetX, y = yCoord + d.offsetY, z = zCoord + d.offsetZ;
            if (y < 0 || y >= worldObj.getHeight() || !worldObj.blockExists(x, y, z)) continue; // never load a chunk
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (te instanceof IEssentiaTransport && !(te instanceof TilePipe) && !(te instanceof TileEssentiaBarrel)
                && !(te instanceof TileTankController)) {
                any = true;
                break;
            }
        }
        if (any != pulls) {
            pulls = any;
            BarrelSync.essentiaPulls(this, any);
        }
    }

    /** Every 5 ticks while {@link #pulls}: takes from each TC block beside it with less suction (a jar's rule). */
    @Override
    void pullTick() {
        if (worldObj == null || worldObj.isRemote || isInvalid()) return;
        int suction = getSuctionAmount(ForgeDirection.UNKNOWN);
        if (suction <= 0) return;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            int x = xCoord + d.offsetX, y = yCoord + d.offsetY, z = zCoord + d.offsetZ;
            if (y < 0 || y >= worldObj.getHeight() || !worldObj.blockExists(x, y, z)) continue;
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (!(te instanceof IEssentiaTransport) || te instanceof TilePipe || te instanceof TileEssentiaBarrel
                || te instanceof TileTankController) continue;
            IEssentiaTransport ic = (IEssentiaTransport) te;
            ForgeDirection o = d.getOpposite();
            if (!ic.isConnectable(o) || !ic.canOutputTo(o) || ic.getEssentiaAmount(o) <= 0) continue;
            if (ic.getSuctionAmount(o) >= suction || suction < ic.getMinimumSuction()) continue;
            Aspect a = aspect != null ? aspect : ic.getEssentiaType(o);
            if (!takes(a)) continue;
            int want = (int) Math.min(8, room());
            if (want <= 0 && !voidOverflow) return;
            int got = ic.takeEssentia(a, Math.max(1, want), o);
            if (got > 0) insert(a, got, false);
        }
    }

    // ---- by hand: phials --------------------------------------------------------------------------------------

    /**
     * A phial in the hand (server): a filled one empties into it, an empty one fills from it (8 essentia). True when
     * the click was a phial's.
     */
    boolean usePhial(EntityPlayer p, ItemStack held) {
        if (held == null || held.getItem() != thaumcraft.common.config.ConfigItems.itemEssence) return false;
        IEssentiaContainerItem it = (IEssentiaContainerItem) held.getItem();
        if (held.getItemDamage() == 0) { // empty
            if (aspect == null || amount < 8) return true;
            ItemStack full = new ItemStack(held.getItem(), 1, 1);
            it.setAspects(full, new AspectList().add(aspect, 8));
            extract(aspect, 8, false);
            TankBarrelClicks.swapOne(p, held, full);
            return true;
        }
        AspectList in = it.getAspects(held);
        if (in == null || in.size() != 1) return true;
        Aspect a = in.getAspects()[0];
        int n = in.getAmount(a);
        if (n <= 0 || !takes(a) || room() < n && !voidOverflow) return true;
        insert(a, n, false);
        TankBarrelClicks.swapOne(p, held, new ItemStack(held.getItem(), 1, 0));
        return true;
    }
}
