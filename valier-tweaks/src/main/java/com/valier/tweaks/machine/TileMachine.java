package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.pipe.FaceConfig;
import com.valier.tweaks.pipe.TeamScope;
import com.valier.tweaks.storage.ChannelAccess;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 2.19.0: a Valier multiblock's controller, which is the whole machine (its other blocks only point here). What every one
 * of them has: finding and building its blocks, tags, magical charge and overclock, a filter, redstone, its owner, saving
 * and what players see. A machine adds its {@link #work}, slots and tanks. Taken out of 2.18.0's Arcane Boiler; saved data
 * is the same.
 * <p>
 * Its blocks are looked at when one changes, its neighbours when one of them does (and every 5 seconds), its tags twice a
 * second.
 */
public abstract class TileMachine extends TileMachineIO {

    public static final int LEVELS = 4;

    int facing = 2;
    /** 0: not finished. */
    int length;
    ItemStack[] slots; // grown once by a Lumen line, with all previous positions preserved
    final ItemStack[] filter;
    /** Every slot, for pipes. */
    int[] all;
    final String[] tags;
    double charge, saving;
    String lastAspect = "";
    /** 0 always, 1 with a redstone signal, 2 without. */
    int redstone;
    int overclock;
    UUID owner;
    /** What it did last tick (0: not finished), and the overclock level it ran at. */
    int status, level;
    int clock, checkIn = 10, scanIn = 1;
    final List<Object[]> around = new ArrayList<>();
    private NBTTagCompound sent;
    private int sentComparator = -1;
    // The player's side, from the server.
    public int shownCharge, shownLevel, shownStatus;
    public boolean shownFire;
    /** 2.30.0: what each side is for ({@link Sides}); null: all of them for everything. */
    byte[] sides;
    java.util.List<Sides.Door> doors;
    int doorsAt;
    @SideOnly(Side.CLIENT)
    public Object look;

    TileMachine(int slots, int filters, int tags) {
        this.slots = new ItemStack[slots];
        filter = new ItemStack[filters];
        this.tags = new String[tags];
        java.util.Arrays.fill(this.tags, "");
    }

    // ---- what a machine is ----------------------------------------------------------------------------------------------

    public abstract Shape shape();

    public abstract String title();

    abstract int chargeCap();

    /** Its first slot for magical fuel; the rest after it are too. */
    abstract int magicSlot();

    /** Whether a slot takes that item (pipes, hoppers, its menu). */
    abstract boolean valid(int slot, ItemStack s);

    /** Whether pipes and hoppers may take that item out of a slot. */
    abstract boolean gives(int slot, ItemStack s);

    abstract boolean pours(Fluid f);

    /** Puts a fluid in; returns how much went. */
    abstract int pour(FluidStack f, boolean real);

    abstract boolean drains(Fluid f);

    /** Takes f, or whichever it can give first (null), out. */
    abstract FluidStack drain(FluidStack f, int max, boolean real);

    abstract FluidTankInfo[] tanks();

    /** A tick of a finished one. */
    abstract void work();

    /** A tick of an unfinished one. */
    void idle() {}

    abstract void pullTags();

    /** Its blocks were found, or its length changed. */
    void formed() {}

    abstract int comparator();

    /** Adds what players near it see; and reads that back there. */
    abstract void show(NBTTagCompound t);

    abstract void see(NBTTagCompound t);

    /** Whether it runs: its front is lit then. */
    public abstract boolean working();

    /** A right-click on any block of it. */
    abstract boolean click(EntityPlayer p);

    // ---- loaded or not --------------------------------------------------------------------------------------------------

    /** Its chunk is gone while other chunks of it may still be there: nothing may go into it any more. */
    boolean unloaded;

    @Override
    public void onChunkUnload() {
        unloaded = true;
        super.onChunkUnload();
    }

    @Override
    public void validate() {
        unloaded = false;
        super.validate();
    }

    /** A neighbour found by {@link #scan} is still the one in the world (not from a chunk that was unloaded since). */
    boolean there(TileEntity te) {
        if (!te.isInvalid() && worldObj.blockExists(te.xCoord, te.yCoord, te.zCoord)
            && worldObj.getTileEntity(te.xCoord, te.yCoord, te.zCoord) == te) return true;
        scanIn = 1;
        return false;
    }

    // ---- its blocks -------------------------------------------------------------------------------------------------

    @Override
    TileMachine machine() {
        return length > 0 ? this : null;
    }

    /** A machine block was placed at x, y, z: unfinished machines near it look again. */
    static void changedNear(World w, int x, int y, int z) {
        if (w.isRemote) return;
        int r = Shape.REACH, range = Math.max(r, 10);
        for (int cx = x - range >> 4; cx <= x + range >> 4; cx++) for (int cz = z - range >> 4; cz <= z + range >> 4; cz++) {
            if (!w.blockExists(cx << 4, 0, cz << 4)) continue;
            for (Object o : w.getChunkFromChunkCoords(cx, cz).chunkTileEntityMap.values()) {
                if (!(o instanceof TileMachine)) continue;
                TileMachine b = (TileMachine) o;
                // The back row and crown of G81 alone are beyond the old neighbour radius.
                if (b instanceof TileGrandMachine && Math.abs(b.xCoord - x) <= 10 && Math.abs(b.zCoord - z) <= 10
                    && y >= b.yCoord && y - b.yCoord <= 11 && ((TileGrandMachine)b).kind() == GrandKind.THORIUM)
                    b.checkIn = 2;
                if (Math.abs(b.xCoord - x) <= r && Math.abs(b.zCoord - z) <= r && (Math.abs(b.yCoord - y) <= r
                    || y - b.yCoord == 10 && b instanceof TileGrandMachine
                        && ((TileGrandMachine)b).kind() == GrandKind.LARGE_REACTOR)) b.checkIn = 2;
            }
        }
    }

    void partGone() {
        if (length > 0) {
            unform();
            checkIn = 2;
        }
    }

    void lookAround() {
        if (scanIn > 3) scanIn = 3;
    }

    void check() {
        find();
    }

    /** Looks at its blocks. */
    final void find() {
        Shape s = shape();
        int inspect = s instanceof GrandShape ? Math.max(s.min(), Math.min(length, s.max())) : s.max();
        int[] c = s.corners(facing, inspect);
        if (!worldObj.checkChunksExist(xCoord + c[0], yCoord, zCoord + c[2], xCoord + c[3], yCoord, zCoord + c[5])) {
            checkIn = 40;
            return;
        }
        int l = shape().find(worldObj, xCoord, yCoord, zCoord, facing);
        if (l != length && length > 0) unform();
        if (l > 0) form(l);
    }

    private void form(int l) {
        boolean fresh = length != l;
        length = l;
        each((x, y, z) -> {
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (te instanceof TileMachinePart) ((TileMachinePart) te).owner = this;
            int m = worldObj.getBlockMetadata(x, y, z);
            if (!BlockMachinePart.formed(m)) worldObj.setBlockMetadataWithNotify(x, y, z, m | BlockMachinePart.FORMED, 3);
        });
        formed();
        scanIn = 1;
        if (fresh) {
            sent = null;
            saveSoon();
        }
    }

    void unform() {
        each((x, y, z) -> {
            if (!(worldObj.getBlock(x, y, z) instanceof BlockMachinePart)) return;
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (te instanceof TileMachinePart) ((TileMachinePart) te).owner = null;
            worldObj.setBlockMetadataWithNotify(x, y, z, worldObj.getBlockMetadata(x, y, z) & 7, 3);
        });
        length = 0;
        status = 0;
        around.clear();
        sync();
        saveSoon();
    }

    interface At {

        void go(int x, int y, int z);
    }

    void each(At f) {
        int l = length;
        Shape shape = shape();
        for (int h = shape.bottom(); h <= shape.top(); h++) for (int d = 0; d < l; d++) for (int a = shape.low(); a <= shape.high(); a++) {
            if (shape.part(a, h, d, l) < 0) continue;
            int[] o = Shape.offset(facing, a, h, d);
            f.go(xCoord + o[0], yCoord + o[1], zCoord + o[2]);
        }
    }

    /**
     * Places missing blocks of a length from the player's inventory (creative: for nothing), as if by hand; returns how
     * many are still missing. 2.30.0: a wrong part of ours that stands in a place is swapped for the right one and goes back
     * to the player, and {@link #blocked} says what else is in the way.
     */
    int build(EntityPlayer p, int l) {
        Shape shape = shape();
        blocked = null;
        for (int h = shape.bottom(); h <= shape.top(); h++) for (int d = 0; d < l; d++) for (int a = shape.low(); a <= shape.high(); a++) {
            int k = shape.part(a, h, d, l);
            if (k < 0) continue;
            int[] o = Shape.offset(facing, a, h, d);
            int x = xCoord + o[0], y = yCoord + o[1], z = zCoord + o[2];
            if (shape.fits(worldObj, x, y, z, k) || y < 1 || y > 254 || !worldObj.blockExists(x, y, z)) continue;
            net.minecraft.block.Block at = worldObj.getBlock(x, y, z);
            int meta = worldObj.getBlockMetadata(x, y, z);
            boolean swap = at == net.minecraft.block.Block.getBlockFromItem(shape.item(k).getItem()) && !BlockMachinePart.formed(meta);
            if (!swap && !at.isReplaceable(worldObj, x, y, z)) {
                block(at.getLocalizedName() + " is in the way", shape, k, x, y, z);
                continue;
            }
            if (!LootSpawners.mayChange(p, worldObj, x, y, z)) {
                block("That land is protected", shape, k, x, y, z);
                continue;
            }
            if (!swap && !worldObj.checkNoEntityCollision(AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1))) {
                block("Someone is standing in the way", shape, k, x, y, z);
                continue;
            }
            ItemStack s = p.capabilities.isCreativeMode ? shape.item(k) : takeFrom(p, shape, k);
            if (s == null) {
                if (swap) block(new ItemStack(at, 1, meta & 7).getDisplayName() + " is in the way", shape, k, x, y, z);
                continue;
            }
            worldObj.setBlock(x, y, z, net.minecraft.block.Block.getBlockFromItem(s.getItem()), s.getItemDamage(), 3);
            if (swap && !p.capabilities.isCreativeMode) LootSpawners.give(p, new ItemStack(at, 1, meta & 7));
        }
        p.inventoryContainer.detectAndSendChanges();
        checkIn = 1;
        return shape.missing(worldObj, xCoord, yCoord, zCoord, facing, l, null);
    }

    /** What kept the last {@link #build} from finishing; null: nothing did. */
    String blocked;

    private void block(String why, Shape shape, int kind, int x, int y, int z) {
        if (blocked == null) blocked = why + " at " + x + " " + y + " " + z + ". " + shape.item(kind)
            .getDisplayName() + " goes there.";
    }

    /**
     * 2.24.3: makes a finished one longer, to l: what stood at its old end moves along, the rest comes from the player's
     * inventory. All of it or nothing. Returns why not, or null.
     */
    String extend(EntityPlayer p, int l) {
        Shape s = shape();
        int old = length;
        if (old <= 0 || l <= old || l > s.max() || s instanceof GrandShape) return "It can't be made longer.";
        int[] need = new int[s.kinds()];
        java.util.List<int[]> gone = new java.util.ArrayList<>(), put = new java.util.ArrayList<>();
        for (int h = s.bottom(); h <= s.top(); h++) for (int d = 0; d < l; d++) for (int a = s.low(); a <= s.high(); a++) {
            int now = d < old ? s.part(a, h, d, old) : -2, then = s.part(a, h, d, l);
            if (now == then) continue;
            int[] o = Shape.offset(facing, a, h, d);
            int x = xCoord + o[0], y = yCoord + o[1], z = zCoord + o[2];
            if (!worldObj.blockExists(x, y, z) || y < 1 || y > 254) return "There is no room for it.";
            if (now < 0 && s.fits(worldObj, x, y, z, then)) continue;
            if (!LootSpawners.mayChange(p, worldObj, x, y, z)) return "The land behind it is protected.";
            if (now >= 0) {
                gone.add(new int[] { x, y, z });
                need[now]--;
            } else if (!worldObj.getBlock(x, y, z)
                .isReplaceable(worldObj, x, y, z)) return worldObj.getBlock(x, y, z)
                    .getLocalizedName() + " is in the way at " + x + " " + y + " " + z + ".";
            else if (!worldObj.checkNoEntityCollision(AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1)))
                return "Someone is standing in the way.";
            if (then >= 0) {
                put.add(new int[] { x, y, z, then });
                need[then]++;
            }
        }
        if (!p.capabilities.isCreativeMode) {
            StringBuilder lacks = new StringBuilder();
            for (int k = 0; k < need.length; k++) {
                int have = 0;
                for (ItemStack i : p.inventory.mainInventory) if (s.fits(i, k)) have += i.stackSize;
                if (have < need[k]) lacks.append(lacks.length() > 0 ? ", " : "")
                    .append(need[k] - have)
                    .append(" x ")
                    .append(s.item(k)
                        .getDisplayName());
            }
            if (lacks.length() > 0) return "You need " + lacks + " more.";
            for (int k = 0; k < need.length; k++) {
                for (int i = 0; i < need[k]; i++) takeFrom(p, s, k);
                for (int i = need[k]; i < 0; i++) LootSpawners.give(p, s.item(k));
            }
        }
        unform();
        for (int[] g : gone) worldObj.setBlockToAir(g[0], g[1], g[2]);
        for (int[] g : put) {
            ItemStack i = s.item(g[3]);
            worldObj.setBlock(g[0], g[1], g[2], net.minecraft.block.Block.getBlockFromItem(i.getItem()), i.getItemDamage(), 3);
        }
        p.inventoryContainer.detectAndSendChanges();
        find();
        sync();
        return null;
    }

    private static ItemStack takeFrom(EntityPlayer p, Shape shape, int kind) {
        for (int i = 0; i < p.inventory.mainInventory.length; i++) {
            ItemStack s = p.inventory.mainInventory[i];
            if (shape.fits(s, kind)) return p.inventory.decrStackSize(i, 1);
        }
        return null;
    }

    // ---- items --------------------------------------------------------------------------------------------------------

    /** Whether its filter lets an item in. */
    boolean passes(ItemStack s) {
        boolean any = false;
        for (ItemStack f : filter) {
            if (f == null) continue;
            any = true;
            if (f.getItem() == s.getItem() && f.getItemDamage() == s.getItemDamage()) return true;
        }
        return !any;
    }

    ItemStack take(int i, int n) {
        if (i < 0 || i >= slots.length || slots[i] == null) return null;
        ItemStack out = slots[i].splitStack(Math.min(n, slots[i].stackSize));
        if (slots[i].stackSize <= 0) slots[i] = null;
        saveSoon();
        return out;
    }

    void put(int i, ItemStack s) {
        if (i < 0 || i >= slots.length) return;
        slots[i] = s;
        saveSoon();
    }

    // ---- magic in -----------------------------------------------------------------------------------------------------

    boolean wantsCharge(double n) {
        return charge + n <= chargeCap();
    }

    /** 2.32.0: whether "Magic from" may name an Auric Observatory's vis. Its own may not. */
    boolean takesVis() {
        return true;
    }

    /** Charge of a saving: the saving of the whole is the mean of what is in it. */
    void addCharge(double n, double save) {
        double total = charge + n;
        if (total <= 0) return;
        saving = (saving * charge + save * n) / total;
        charge = Math.min(chargeCap(), total);
    }

    /** 2.21.0: essentia brought by tubes is magical fuel to it. */
    boolean burnsEssentia() {
        return true;
    }

    /** Essentia tubes may take from it, or null; and taking it. */
    String givesEssentia() {
        return null;
    }

    int takeEssentia(String tag, int n) {
        return 0;
    }

    /** 2.26.0: it takes essentia of any kind, for its own work; how much more. */
    int thirst() {
        return 0;
    }

    /** 2.27.0: how much more of this one. */
    int thirst(String aspect) {
        return thirst();
    }

    int addEssentia(String tag, int n) {
        MagicFuels.Fuel f = MagicFuels.ofAspect(tag);
        if (f == null) return 0;
        int k = (int) Math.min(n, (chargeCap() - charge) / f.charge);
        if (k <= 0) return 0;
        addCharge(k * f.charge, f.saving);
        lastAspect = tag;
        return k;
    }

    void eatMagicNow() {
        int end = this instanceof TileGrandMachine && (slots.length == ComponentSlots.SIZE || slots.length == ComponentSlots.FIRST + 1) ? TileSoloMachine.CORE : slots.length;
        for (int i = magicSlot(); i < end; i++) {
            MagicFuels.Fuel f = MagicFuels.of(slots[i]);
            while (f != null && slots[i] != null && wantsCharge(f.charge)) {
                addCharge(f.charge, f.saving);
                take(i, 1);
            }
        }
    }

    void pullMagic(int tag, String sc) {
        if (!tags[tag].isEmpty() && takesVis() && thirst() > 0) for (String n : names(tags[tag])) {
            if (sc == null) sc = scope();
            String a = ChannelAccess.peekEssentia(sc, n);
            if (a != null && thirst(a) > 0) addEssentia(a, ChannelAccess.takeEssentia(sc, n, thirst(a)));
        }
        if (!tags[tag].isEmpty() && charge < chargeCap() * 3 / 4) {
            if (sc == null) sc = scope();
            for (String n : names(tags[tag])) {
                double vis = takesVis() ? VisTag.charge(sc, n, chargeCap() - charge) : 0; // 2.32.0: the vis of an Auric Observatory
                if (vis > 0) {
                    addCharge(vis, VisTag.SAVING);
                    continue;
                }
                MagicFuels.Fuel f = MagicFuels.of(ChannelAccess.peekItem(sc, n));
                if (f != null) {
                    ItemStack got = ChannelAccess.takeItem(sc, n, (int) ((chargeCap() - charge) / f.charge));
                    if (got != null) addCharge((double) got.stackSize * f.charge, f.saving);
                    continue;
                }
                String a = ChannelAccess.peekEssentia(sc, n);
                MagicFuels.Fuel e = MagicFuels.ofAspect(a);
                if (e != null) addEssentia(a, ChannelAccess.takeEssentia(sc, n, (int) ((chargeCap() - charge) / e.charge)));
            }
        }
    }

    // ---- its tags -----------------------------------------------------------------------------------------------------

    String scope() {
        return String.valueOf(TeamScope.of(owner));
    }

    /** A tag may name several channels: "charcoal, coal". */
    static String[] names(String tag) {
        return tag.isEmpty() ? new String[0] : tag.split("\\s*,\\s*");
    }

    static boolean same(ItemStack a, ItemStack b) {
        return a.getItem() == b.getItem() && a.getItemDamage() == b.getItemDamage() && ItemStack.areItemStackTagsEqual(a, b);
    }

    // ---- what touches it ------------------------------------------------------------------------------------------------

    /** 2.24.0: the faces that look out of a machine, by shape, length and facing: x, y, z, side, layer. */
    private static final java.util.Map<Shape, java.util.Map<Integer, int[]>> FACES = new java.util.IdentityHashMap<>();

    static int[] faces(Shape shape, int l, int facing) {
        return FACES.computeIfAbsent(shape, k -> new java.util.HashMap<>()).computeIfAbsent(l * 8 + facing, k -> {
            java.util.Set<Long> own = new java.util.HashSet<>();
            for (int pass = 0;; pass++) {
                int[] f = new int[64];
                int n = 0;
                for (int h = shape.bottom(); h <= shape.top(); h++) for (int d = 0; d < l; d++) for (int a = shape.low(); a <= shape.high(); a++) {
                    int part = shape.part(a, h, d, l);
                    if (part == -2) continue;
                    int[] o = Shape.offset(facing, a, h, d);
                    if (pass == 0) {
                        if (part >= 0) own.add(cell(o[0], o[1], o[2]));
                        continue;
                    }
                    for (ForgeDirection s : ForgeDirection.VALID_DIRECTIONS) {
                        int x = o[0] + s.offsetX, y = o[1] + s.offsetY, z = o[2] + s.offsetZ;
                        if (own.contains(cell(x, y, z))) continue; // a part of its own
                        if (n + 5 > f.length) f = java.util.Arrays.copyOf(f, f.length * 2);
                        f[n++] = x;
                        f[n++] = y;
                        f[n++] = z;
                        f[n++] = s.ordinal();
                        f[n++] = h;
                    }
                }
                if (pass == 1) return java.util.Arrays.copyOf(f, n);
            }
        });
    }

    private static long cell(int x, int y, int z) {
        return (x + 512L) << 40 | (y + 512L) << 20 | z + 512L;
    }

    /** What touches it: {tile, its side towards us, steam may go there}. True if it looked. */
    private boolean scan() {
        around.clear();
        if (this instanceof TileGrandMachine && ((TileGrandMachine) this).kind() == GrandKind.SOLAR_TOWER
            && (overclock == 0 || charge >= chargeCap() || !MachineProfile.gregTech()
                || !SolarTowerWork.enabled((TileGrandMachine) this) || worldObj.provider == null
                || worldObj.provider.hasNoSky || !worldObj.isDaytime())) return false;
        if (this instanceof TileGrandMachine && ((TileGrandMachine) this).kind() == GrandKind.MANUAL
            && (((TileGrandMachine) this).eu <= 0 || overclock == 0 || charge >= chargeCap() || !allowed())) return false;
        boolean tc = Loader.isModLoaded("Thaumcraft");
        int[] f = faces(shape(), length, facing);
        for (int i = 0; i < f.length; i += 5) {
            int x = xCoord + f[i], y = yCoord + f[i + 1], z = zCoord + f[i + 2];
            if (!worldObj.blockExists(x, y, z)) continue;
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (te == null || te instanceof TileMachineIO) continue;
            boolean essentia = tc && Tc.is(te);
            if (te instanceof IFluidHandler || essentia) around.add(new Object[] { te, ForgeDirection.getOrientation(f[i + 3]).getOpposite(), f[i + 4] >= 1, essentia });
        }
        return true;
    }

    /** Thaumcraft's tubes don't push: like a jar, it draws. */
    private static final class Tc {

        static boolean is(TileEntity te) {
            return te instanceof thaumcraft.api.aspects.IEssentiaTransport;
        }

        static void draw(TileMachine b) {
            for (Object[] o : b.around) {
                if (!(Boolean) o[3] || !b.there((TileEntity) o[0])) continue;
                thaumcraft.api.aspects.IEssentiaTransport t = (thaumcraft.api.aspects.IEssentiaTransport) o[0];
                ForgeDirection s = (ForgeDirection) o[1];
                if (!t.canOutputTo(s) || t.getEssentiaAmount(s) <= 0 || t.getSuctionAmount(s) >= 64 || t.getMinimumSuction() > 64) continue;
                thaumcraft.api.aspects.Aspect a = t.getEssentiaType(s);
                MagicFuels.Fuel f = a == null ? null : MagicFuels.ofAspect(a.getTag());
                if (a == null || b.thirst(a.getTag()) <= 0 && (f == null || !b.wantsCharge(f.charge))) continue;
                int got = t.takeEssentia(a, b.thirst(a.getTag()) > 0 ? Math.min(b.thirst(a.getTag()), Math.max(1, t.getEssentiaAmount(s))) : 1, s);
                if (got > 0) b.addEssentia(a.getTag(), got);
            }
        }
    }

    // ---- a tick -------------------------------------------------------------------------------------------------------

    @Override
    public void updateEntity() {
        if (worldObj.isRemote) {
            com.valier.tweaks.ValierTweaks.proxy.machineTick(this);
            return;
        }
        clock++;
        if (checkIn > 0 && --checkIn == 0) check();
        if (length > 0) {
            if (--scanIn <= 0) {
                scanIn = scan() ? 300 : 100; // a neighbour that changes brings it forward
            }
            if (sides != null) Sides.move(this);
            if (clock % 10 == 0) {
                pullTags();
                eatMagicNow();
                if (burnsEssentia() && (wantsCharge(50) || thirst() > 0) && Loader.isModLoaded("Thaumcraft")) Tc.draw(this);
            }
            else if (clock % 5 == 0 && gulps()) pullTags();
            if (!dozes()) work();
        } else idle();
        if (clock % 20 == 0) {
            sync();
            if (length > 0) worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
            int c = comparator();
            if (c != sentComparator) {
                sentComparator = c;
                worldObj.func_147453_f(xCoord, yCoord, zCoord, getBlockType());
            }
        }
    }

    /** It looks at its tags twice as often. */
    boolean gulps() {
        return false;
    }

    /** 2.24.0: nothing to do and nothing new since the last look: this tick is let go. */
    boolean dozes() {
        return false;
    }

    boolean allowed() {
        if (redstone == 0) return true;
        return worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord) == (redstone == 1);
    }

    // ---- players see it ------------------------------------------------------------------------------------------------

    void setTag(int i, String text) {
        if (i < 0 || i >= tags.length) return;
        tags[i] = cleanTags(text);
        saveSoon();
    }

    public static final int MAX_TAGS_TEXT = 240;

    /** Several names with commas between, each cleaned as any tag. */
    static String cleanTags(String text) {
        StringBuilder out = new StringBuilder();
        for (String n : text == null ? new String[0] : text.split(",")) {
            n = FaceConfig.cleanTag(n);
            if (n.isEmpty() || out.length() + n.length() + 2 > MAX_TAGS_TEXT) continue;
            if (out.length() > 0) out.append(", ");
            out.append(n);
        }
        return out.toString();
    }

    void saveSoon() {
        if (worldObj != null) worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
    }

    private NBTTagCompound shown() {
        NBTTagCompound t = new NBTTagCompound();
        t.setByte("F", (byte) facing);
        t.setByte("L", (byte) length);
        t.setByte("S", (byte) status);
        t.setByte("C", (byte) (charge * 50 / chargeCap()));
        show(t);
        return t;
    }

    void sync() {
        NBTTagCompound s = shown();
        if (s.equals(sent)) return;
        sent = s;
        tell();
    }

    /** What players see of it changed. */
    void tell() {
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    public Packet getDescriptionPacket() {
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, shown());
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        NBTTagCompound t = pkt.func_148857_g();
        int looked = facing;
        facing = t.getByte("F");
        int was = length;
        length = t.getByte("L");
        // 2.24.3: its own block is part of the chunk's mesh until it is finished; nothing else redraws that
        if ((was != length || looked != facing) && worldObj != null) worldObj.func_147479_m(xCoord, yCoord, zCoord);
        shownStatus = t.getByte("S");
        shownLevel = t.getByte("O");
        shownFire = t.getBoolean("B");
        shownCharge = t.getByte("C") * 2;
        see(t);
    }

    public int facing() {
        return facing;
    }

    /** 2.30.0: its front to that side, or a quarter round (-1). A finished multiblock stays as it is built. */
    public boolean turn(int to) {
        if (length > 0 && !single()) return false;
        if (to < 2 || to > 5) to = new int[] { 0, 0, 5, 4, 2, 3 }[facing];
        if (to == facing) return false;
        facing = to;
        doors = null;
        turned();
        lookAround();
        worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord, zCoord, getBlockType());
        saveSoon();
        sync();
        return true;
    }

    /** One block. */
    boolean single() {
        return false;
    }

    /** Its front is another side now. */
    void turned() {}

    public int length() {
        return length;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return bounds();
    }

    /** All of it, and a block around. */
    final AxisAlignedBB bounds() {
        int[] c = shape().corners(facing, shape().max());
        return AxisAlignedBB.getBoundingBox(xCoord + c[0] - 1, yCoord + c[1] - 1, zCoord + c[2] - 1, xCoord + c[3] + 2, yCoord + c[4] + 2, zCoord + c[5] + 2);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return 160 * 160;
    }

    void dropAll() {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] != null) worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, slots[i]));
            slots[i] = null;
        }
    }

    // ---- saving ---------------------------------------------------------------------------------------------------------

    static NBTTagList stacks(ItemStack[] a) {
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < a.length; i++) if (a[i] != null) {
            NBTTagCompound t = a[i].writeToNBT(new NBTTagCompound());
            t.setByte("Slot", (byte) i);
            l.appendTag(t);
        }
        return l;
    }

    static void stacks(NBTTagList l, ItemStack[] a) {
        java.util.Arrays.fill(a, null);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound t = l.getCompoundTagAt(i);
            int s = t.getByte("Slot");
            if (s >= 0 && s < a.length) a[s] = ItemStack.loadItemStackFromNBT(t);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        t.setByte("Facing", (byte) facing);
        t.setByte("Length", (byte) length);
        t.setTag("Items", stacks(slots));
        t.setTag("Filter", stacks(filter));
        for (int i = 0; i < tags.length; i++) if (!tags[i].isEmpty()) t.setString("Tag" + i, tags[i]);
        if (sides != null) t.setByteArray("Sides", sides);
        t.setDouble("Charge", charge);
        t.setDouble("Saving", saving);
        t.setByte("Redstone", (byte) redstone);
        t.setByte("Overclock", (byte) overclock);
        if (owner != null) t.setString("Owner", owner.toString());
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        facing = t.getByte("Facing");
        if (facing < 2 || facing > 5) facing = 2;
        length = Math.max(0, Math.min(Shape.REACH, t.getByte("Length")));
        stacks(t.getTagList("Items", 10), slots);
        stacks(t.getTagList("Filter", 10), filter);
        for (int i = 0; i < tags.length; i++) tags[i] = t.getString("Tag" + i);
        sides = Sides.read(t.getByteArray("Sides"));
        doors = null;
        charge = Math.max(0, Math.min(chargeCap(), t.getDouble("Charge")));
        saving = Math.max(0, Math.min(0.5, t.getDouble("Saving")));
        redstone = t.getByte("Redstone");
        overclock = Math.max(0, Math.min(LEVELS - 1, t.getByte("Overclock")));
        try {
            owner = t.hasKey("Owner") ? UUID.fromString(t.getString("Owner")) : null;
        } catch (IllegalArgumentException e) {
            owner = null;
        }
    }
}
