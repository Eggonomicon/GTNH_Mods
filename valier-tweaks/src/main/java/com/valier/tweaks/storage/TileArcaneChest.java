package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * 2.28.0: the Arcane Compressed Chest: {@value #KINDS} kinds of item, up to {@value #EACH} of each. It never ticks: what it
 * holds is counted by kind, found by a lookup, and players' computers are only told while someone has it open.
 * <ul>
 * <li>Hoppers and machines see a slot for each kind (up to a stack of it) and one more, always empty, that takes
 * everything.</li>
 * <li>A Tinkers' crafting station beside it gets slots of its own, {@link #STATION} and up (2.32.2): one for each kind, with all
 * there is of it, and empty ones.</li>
 * <li>Valier pipes ask for a kind and get whole amounts ({@link ManyStorage}); AE2 sees all of it ({@link ChestAe}).</li>
 * </ul>
 */
@cpw.mods.fml.common.Optional.InterfaceList({
    @cpw.mods.fml.common.Optional.Interface(iface = "appeng.api.implementations.tiles.ITileStorageMonitorable", modid = "appliedenergistics2"),
    @cpw.mods.fml.common.Optional.Interface(iface = "tconstruct.api.IExtendedStackLimitProvider", modid = "TConstruct") })
public class TileArcaneChest extends TileEntity
    implements ISidedInventory, ManyStorage, appeng.api.implementations.tiles.ITileStorageMonitorable, tconstruct.api.IExtendedStackLimitProvider {

    public static final int KINDS = 243, EACH = 16_384, IN = KINDS;
    /** The first of a crafting station's slots: place k is slot STATION + k. */
    public static final int STATION = 1000;

    /** One kind it holds. */
    static final class Cell {

        final int id;
        final TileBarrelController.Key key;
        /** One of it: never handed out itself. */
        final ItemStack one;
        int count;

        Cell(int id, ItemStack s, int count) {
            this.id = id;
            one = s.copy();
            one.stackSize = 1;
            key = new TileBarrelController.Key(one);
            this.count = count;
        }

        ItemStack stack(int n) {
            ItemStack s = one.copy();
            s.stackSize = n;
            return s;
        }
    }

    final Cell[] cells = new Cell[KINDS];
    private final Map<TileBarrelController.Key, Integer> where = new HashMap<>();
    /** Items of a mod that isn't there now: kept, and back with it. */
    private final List<NBTTagCompound> lost = new ArrayList<>();
    /** What the item it was placed from held, still in {@link ChestVault}: taken when first needed. */
    private UUID claim;
    /** Moves with every change: who watches compares it. */
    int version;
    long items;
    int kinds, facing = 2;
    private int ids, top, comparator, peekFrom, peekVersion = -1;
    private List<ItemStack> peek = Collections.emptyList();
    private final ItemStack[] views = new ItemStack[KINDS];
    private final int[] given = new int[KINDS], viewed = new int[KINDS];
    private int[] slots = new int[0];
    /** Broken by someone who took it along. */
    boolean pickedUp;

    @Override
    public boolean canUpdate() {
        return false;
    }

    // ---- what it holds --------------------------------------------------------------------------------------------------

    /** What its item held comes in, once the placing can't be undone any more. */
    private void ready() {
        if (claim == null || worldObj == null || worldObj.isRemote || worldObj.captureBlockSnapshots) return;
        ChestVault v = ChestVault.get();
        if (v == null) return;
        NBTTagCompound t = v.take(claim);
        claim = null;
        if (t != null) read(t);
        changed();
    }

    private void changed() {
        version++;
        if (worldObj == null || worldObj.isRemote) return;
        worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
        int c = level();
        if (c != comparator) {
            comparator = c;
            worldObj.func_147453_f(xCoord, yCoord, zCoord, getBlockType());
        }
    }

    /** For a comparator: 0 empty, 15 with every kind's place taken. */
    int level() {
        return used() == 0 ? 0 : 1 + 14 * used() / KINDS;
    }

    private int used() {
        return kinds + lost.size();
    }

    public int kinds() {
        ready();
        return used();
    }

    public long items() {
        ready();
        return items;
    }

    public boolean isEmpty() {
        return kinds() == 0;
    }

    /** Puts up to n of s in; returns how many went. */
    public int put(ItemStack s, int n, boolean simulate) {
        ready();
        if (s == null || s.getItem() == null || n <= 0) return 0;
        Integer at = where.get(new TileBarrelController.Key(s));
        if (at == null) {
            if (used() >= KINDS) return 0;
            int fits = Math.min(n, EACH);
            if (simulate) return fits;
            int k = 0;
            while (cells[k] != null) k++;
            begin(k, s, fits);
            return fits;
        }
        Cell c = cells[at];
        int fits = Math.min(n, EACH - c.count);
        if (fits <= 0 || simulate) return Math.max(0, fits);
        c.count += fits;
        items += fits;
        views[at] = null;
        given[at] = -1;
        changed();
        return fits;
    }

    /** A new kind, in the empty place k. */
    private void begin(int k, ItemStack s, int n) {
        Cell c = cells[k] = new Cell(++ids, s, n);
        where.put(c.key, k);
        views[k] = null;
        given[k] = -1;
        top = Math.max(top, k + 1);
        kinds++;
        items += n;
        changed();
    }

    /** Takes up to n of the kind in place k; returns how many. */
    int take(int k, int n) {
        ready();
        Cell c = k < 0 || k >= KINDS ? null : cells[k];
        if (c == null || n <= 0) return 0;
        int out = Math.min(n, c.count);
        c.count -= out;
        items -= out;
        views[k] = null;
        given[k] = -1;
        if (c.count <= 0) {
            cells[k] = null;
            where.remove(c.key);
            kinds--;
            while (top > 0 && cells[top - 1] == null) top--;
        }
        changed();
        return out;
    }

    /** Where that item lies, or -1. */
    int find(ItemStack s) {
        ready();
        Integer at = s == null || s.getItem() == null ? null : where.get(new TileBarrelController.Key(s));
        return at == null ? -1 : at;
    }

    int byId(int id) {
        for (int k = 0; k < top; k++) if (cells[k] != null && cells[k].id == id) return k;
        return -1;
    }

    // ---- saving, and as an item -----------------------------------------------------------------------------------------

    private NBTTagCompound write() {
        NBTTagCompound t = new NBTTagCompound();
        NBTTagList l = new NBTTagList();
        for (int k = 0; k < top; k++) if (cells[k] != null) {
            NBTTagCompound s = new NBTTagCompound();
            cells[k].one.writeToNBT(s);
            s.setInteger("N", cells[k].count);
            l.appendTag(s);
        }
        for (NBTTagCompound s : lost) l.appendTag(s.copy());
        t.setTag("Kinds", l);
        return t;
    }

    private void read(NBTTagCompound t) {
        java.util.Arrays.fill(cells, null);
        java.util.Arrays.fill(views, null);
        where.clear();
        lost.clear();
        items = 0;
        kinds = top = 0;
        NBTTagList l = t.getTagList("Kinds", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound s = l.getCompoundTagAt(i);
            int n = s.getInteger("N");
            ItemStack one = ItemStack.loadItemStackFromNBT(s);
            if (n <= 0) continue;
            if (one == null || one.getItem() == null || top >= KINDS) {
                lost.add((NBTTagCompound) s.copy());
                continue;
            }
            Cell c = new Cell(++ids, one, n);
            Integer was = where.get(c.key);
            if (was != null) cells[was].count += n; // two items became one: nothing is lost
            else {
                cells[top] = c;
                where.put(c.key, top++);
                kinds++;
            }
            items += n;
        }
        version++;
        comparator = level();
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        t.setByte("Facing", (byte) facing);
        if (claim != null) t.setString("Claim", claim.toString());
        t.setTag("Chest", write());
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        facing = t.getByte("Facing") < 2 ? 2 : t.getByte("Facing");
        claim = ItemBlockArcaneChest.id(t.getString("Claim"));
        read(t.getCompoundTag("Chest"));
    }

    void placedFrom(ItemStack s) {
        claim = ItemBlockArcaneChest.id(s);
    }

    /** As an item: what it holds goes into {@link ChestVault}, and the item knows where it lies. The chest is empty then. */
    ItemStack toItem() {
        ItemStack s = new ItemStack(com.valier.tweaks.ModBlocks.arcaneChest);
        if (claim != null) ready();
        if (claim != null) return ItemBlockArcaneChest.sum(s, claim, null);
        if (used() == 0) return s;
        ChestVault v = ChestVault.get();
        UUID id = UUID.randomUUID();
        if (v == null) return s;
        v.keep(id, write());
        ItemBlockArcaneChest.sum(s, id, this);
        read(new NBTTagCompound());
        return s;
    }

    // ---- open and shut ----------------------------------------------------------------------------------------------------

    private int users;
    /** On players' computers: whether it stands open, and since when (in world time). */
    public boolean open;
    public long turned = -1000;

    void users(int by) {
        int was = users;
        users = Math.max(0, users + by);
        if (worldObj == null || was > 0 == users > 0) return;
        worldObj.addBlockEvent(xCoord, yCoord, zCoord, getBlockType(), 1, users > 0 ? 1 : 0);
        worldObj.playSoundEffect(xCoord + .5, yCoord + .5, zCoord + .5, users > 0 ? "random.chestopen" : "random.chestclosed", .4F, 1.25F);
    }

    @Override
    public boolean receiveClientEvent(int id, int v) {
        if (id != 1) return false;
        if (worldObj != null && worldObj.isRemote && open != v > 0) {
            open = v > 0;
            turned = worldObj.getTotalWorldTime();
        }
        return true;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound t = new NBTTagCompound();
        t.setByte("Facing", (byte) facing);
        t.setBoolean("Open", users > 0);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, t);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity packet) {
        NBTTagCompound t = packet.func_148857_g();
        facing = t.getByte("Facing");
        open = t.getBoolean("Open");
        if (worldObj != null) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    public int facing() {
        return facing;
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord, yCoord, zCoord, xCoord + 1, yCoord + 2, zCoord + 1);
    }

    /** Its lid is drawn as far as its chest. */
    @Override
    public double getMaxRenderDistanceSquared() {
        return 160 * 160;
    }

    /** For the dev client's pictures: turned, open or not, with things in it. */
    public static void picture(net.minecraft.world.World w, int x, int y, int z, int facing, boolean open) {
        TileArcaneChest t = (TileArcaneChest) w.getTileEntity(x, y, z);
        t.facing = facing;
        t.users = open ? 1 : 0;
        int n = 0;
        for (Object o : net.minecraft.item.Item.itemRegistry) if (++n > 256 && n % 3 == 0 && n < 256 + 3 * 120) t.put(new ItemStack((net.minecraft.item.Item) o), n * 7919 % 16_384 + 1, false);
        w.markBlockForUpdate(x, y, z);
    }

    public static void pictureMenu(net.minecraft.entity.player.EntityPlayerMP p, int x, int y, int z) {
        p.setPositionAndUpdate(x + .5, y + 1, z + 2.5);
        p.openGui(com.valier.tweaks.ValierTweaks.instance, com.valier.tweaks.ValierGui.CHEST, p.worldObj, x, y, z);
    }

    // ---- slots --------------------------------------------------------------------------------------------------------------

    @Override
    public int getSizeInventory() {
        return KINDS + 1;
    }

    /** Another mod changed a stack it was given in place: the chest follows. */
    private void reconcile(int k) {
        ItemStack v = views[k];
        if (v == null || v.stackSize == given[k]) return;
        int delta = v.stackSize - given[k];
        views[k] = null;
        if (cells[k] == null || cells[k].id != viewed[k]) return;
        if (delta < 0) take(k, -delta);
        else put(v, delta, false);
    }

    @Override
    public ItemStack getStackInSlot(int k) {
        if (k >= STATION) return handGet(k - STATION);
        ready();
        if (k < 0 || k >= KINDS) return null;
        reconcile(k);
        Cell c = cells[k];
        if (c == null) return null;
        int n = Math.min(c.count, Math.max(1, c.one.getMaxStackSize()));
        if (views[k] == null) views[k] = c.stack(n);
        views[k].stackSize = given[k] = n;
        viewed[k] = c.id;
        return views[k];
    }

    @Override
    public ItemStack decrStackSize(int k, int n) {
        if (k >= STATION) return handTake(k - STATION, n);
        ItemStack v = getStackInSlot(k);
        if (v == null || n <= 0) return null;
        int shown = v.stackSize;
        ItemStack out = v.copy();
        out.stackSize = take(k, Math.min(n, shown));
        given[k] = shown - out.stackSize; // what the slot shows now, for who writes it back
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int k) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int k, ItemStack s) {
        if (k >= STATION) {
            handSet(k - STATION, s);
            return;
        }
        ready();
        if (k < 0 || k > KINDS) return;
        int now = s == null ? 0 : s.stackSize, had = 0;
        if (k < KINDS && cells[k] != null) {
            Cell c = cells[k];
            had = given[k] >= 0 ? given[k] : Math.min(c.count, Math.max(1, c.one.getMaxStackSize()));
            if (now > 0 && !new TileBarrelController.Key(s).equals(c.key)) { // another item in its place
                take(k, had);
                had = 0;
            }
        }
        if (k < KINDS) {
            views[k] = null;
            given[k] = -1;
        }
        if (now < had) take(k, had - now);
        else if (now > had) {
            int more = now - had, in = put(s, more, false);
            // Who writes without asking first: what doesn't fit lies before it, not nowhere
            spill(s, more - in);
        }
    }

    private void spill(ItemStack s, int n) {
        if (worldObj == null || worldObj.isRemote) return;
        while (n > 0) {
            ItemStack rest = s.copy();
            n -= rest.stackSize = Math.min(n, Math.max(1, s.getMaxStackSize())); // a bigger one on the ground isn't saved whole
            com.valier.tweaks.LootSpawners.dropAt(worldObj, xCoord, yCoord + 1, zCoord, rest);
        }
    }

    // ---- a crafting station's slots (2.32.2) ---------------------------------------------------------------------------------
    // Each shows all there is of its kind, so writing one is exact: what is written is what there is. A kind has one place.

    /** What the station was handed; on players' computers, all the station knows. */
    private ItemStack[] hand;
    private int[] handed, handId;

    private boolean remote() {
        return worldObj != null && worldObj.isRemote;
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return a != null && b != null && a.stackSize > 0 && a.getItem() == b.getItem() && a.getItemDamage() == b.getItemDamage() && ItemStack.areItemStackTagsEqual(a, b);
    }

    /** The slots for a station that opens now: every kind, and empty ones while another kind fits. */
    public int[] stationSlots() {
        ready();
        int most = Math.min(KINDS, Math.max(54, top + 27)), free = KINDS - used(), n = 0;
        int[] out = new int[most];
        for (int k = 0; k < most; k++) if (cells[k] != null || free-- > 0) out[n++] = STATION + k;
        return java.util.Arrays.copyOf(out, n);
    }

    private ItemStack handGet(int k) {
        if (k >= KINDS) return null;
        if (hand == null) {
            hand = new ItemStack[KINDS];
            handed = new int[KINDS];
            handId = new int[KINDS];
        }
        if (remote()) return hand[k];
        if (isInvalid()) return null;
        ready();
        handChanged(k);
        Cell c = cells[k];
        if (c == null) return hand[k] = null;
        if (hand[k] == null || handId[k] != c.id) hand[k] = c.stack(c.count);
        handId[k] = c.id;
        hand[k].stackSize = handed[k] = c.count;
        return hand[k];
    }

    /** The station changed a stack in place: the chest follows. */
    private void handChanged(int k) {
        ItemStack v = hand[k];
        if (v == null || v.stackSize == handed[k]) return;
        int delta = v.stackSize - handed[k];
        handed[k] = v.stackSize;
        if (cells[k] == null || cells[k].id != handId[k]) hand[k] = null;
        else if (delta < 0) take(k, -delta);
        else spill(v, delta - put(v, delta, false));
    }

    private ItemStack handTake(int k, int n) {
        ItemStack v = handGet(k);
        if (v == null || n <= 0) return null;
        ItemStack out = v.copy();
        out.stackSize = remote() ? Math.min(n, v.stackSize) : take(k, n);
        handed[k] = v.stackSize -= out.stackSize;
        if (v.stackSize <= 0) hand[k] = null;
        return out;
    }

    private void handSet(int k, ItemStack s) {
        ItemStack was = handGet(k);
        int n = s == null || s.getItem() == null ? 0 : Math.max(0, s.stackSize);
        if (remote()) {
            if (k < KINDS) hand[k] = s;
            return;
        }
        if (isInvalid() || k >= KINDS) {
            if (n > 0) spill(s, n);
            return;
        }
        // was may be s itself, changed by the station: handGet has followed it already, and s says the same still
        hand[k] = null;
        if (was != null && n > 0 && new TileBarrelController.Key(s).equals(cells[k].key)) {
            int more = n - cells[k].count;
            if (more < 0) take(k, -more);
            else if (more > 0) spill(s, more - put(s, more, false));
            return;
        }
        if (was != null) take(k, cells[k].count);
        if (n == 0) return;
        int in = Math.min(n, EACH);
        if (find(s) >= 0 || used() >= KINDS) in = put(s, n, false);
        else begin(k, s, in);
        spill(s, n - in);
    }

    private boolean handTakes(int k, ItemStack s) {
        if (k >= KINDS || s == null || s.getItem() == null || isInvalid()) return false;
        ItemStack v = handGet(k);
        if (v != null && v.stackSize > 0) return same(v, s) && v.stackSize < EACH;
        if (!remote()) return used() < KINDS && find(s) < 0;
        for (ItemStack o : hand) if (same(o, s)) return false;
        return true;
    }

    /** In the order of the kinds in that list, then the rest: nothing is taken out for it. */
    public void arrange(List<ItemStack> order) {
        ready();
        java.util.LinkedHashSet<Cell> all = new java.util.LinkedHashSet<>();
        for (ItemStack s : order) if (find(s) >= 0) all.add(cells[find(s)]);
        for (int k = 0; k < top; k++) if (cells[k] != null) all.add(cells[k]);
        java.util.Arrays.fill(cells, null);
        java.util.Arrays.fill(views, null);
        hand = null;
        where.clear();
        top = 0;
        for (Cell c : all) { // new numbers: an open menu knows a kind by its number, not its place
            cells[top] = new Cell(++ids, c.one, c.count);
            where.put(cells[top].key, top++);
        }
        changed();
    }

    /** Another number after every change. */
    public int version() {
        return version;
    }

    /** One of a station's slots on this chest. */
    public static boolean isStation(net.minecraft.inventory.Slot s) {
        return s != null && s.inventory instanceof TileArcaneChest && s.getSlotIndex() >= STATION;
    }

    @Override
    @cpw.mods.fml.common.Optional.Method(modid = "TConstruct")
    public int getExtendedStackLimit(int k, ItemStack s) {
        return k >= STATION ? EACH : Math.min(64, s.getMaxStackSize());
    }

    @Override
    public void markDirty() {
        for (int k = 0; k < KINDS; k++) if (views[k] != null) reconcile(k);
        if (hand != null && !remote() && !isInvalid()) for (int k = 0; k < KINDS; k++) if (hand[k] != null) handChanged(k);
        if (worldObj != null && !worldObj.isRemote) worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
    }

    @Override
    public String getInventoryName() {
        return "Arcane Chest"; // all that fits over it in a crafting station
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    /** Who may open it, and until when (in world time) that needn't be asked again. */
    private final Map<UUID, Long> may = new HashMap<>();

    /** Asked by a crafting station beside it, every tick while it is open. */
    @Override
    public boolean isUseableByPlayer(EntityPlayer p) {
        if (remote()) return true;
        if (worldObj == null || isInvalid() || worldObj.getTileEntity(xCoord, yCoord, zCoord) != this) return false;
        long now = worldObj.getTotalWorldTime();
        Long until = may.get(p.getUniqueID());
        if (until != null && until >= now && until <= now + 100) return true;
        may.values()
            .removeIf(t -> t < now || t > now + 100);
        if (!com.valier.tweaks.LootSpawners.mayChange(p, worldObj, xCoord, yCoord, zCoord)) return false;
        may.put(p.getUniqueID(), now + 100);
        return true;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int k, ItemStack s) {
        if (k >= STATION) return handTakes(k - STATION, s);
        return k == IN && s != null && put(s, s.stackSize, true) >= s.stackSize;
    }

    /** Only the places in use, and the one that takes: a hopper looks at no more than there is. */
    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        ready();
        if (slots.length != top + 1) {
            slots = new int[top + 1];
            for (int k = 0; k < top; k++) slots[k] = k;
            slots[top] = IN;
        }
        return slots;
    }

    @Override
    public boolean canInsertItem(int k, ItemStack s, int side) {
        return isItemValidForSlot(k, s);
    }

    @Override
    public boolean canExtractItem(int k, ItemStack s, int side) {
        return k != IN;
    }

    // ---- Valier pipes ------------------------------------------------------------------------------------------------------

    @Override
    public List<ItemStack> manyPeek() {
        ready();
        if (peekVersion == version) return peek;
        List<ItemStack> l = new ArrayList<>(kinds);
        for (int k = 0; k < top; k++) if (cells[k] != null) l.add(cells[k].stack(cells[k].count));
        peekVersion = version;
        return peek = Collections.unmodifiableList(l);
    }

    @Override
    public List<ItemStack> manyPeekSome(int max, Predicate<ItemStack> test) {
        ready();
        List<ItemStack> out = new ArrayList<>(Math.min(Math.max(0, max), kinds));
        if (top == 0 || max <= 0) return out;
        int start = Math.floorMod(peekFrom, top);
        for (int i = 0; i < top; i++) {
            Cell c = cells[(start + i) % top];
            if (c == null || test != null && !test.test(c.one)) continue;
            out.add(c.stack(c.count));
            if (out.size() < max) continue;
            peekFrom = start + i + 1;
            return out;
        }
        peekFrom = start + 1;
        return out;
    }

    @Override
    public List<ItemStack> manyPeek(ItemStack like, boolean anyNbt) {
        List<ItemStack> out = new ArrayList<>(1);
        if (like == null || like.getItem() == null) return out;
        if (!anyNbt) {
            int k = find(like);
            if (k >= 0) out.add(cells[k].stack(cells[k].count));
            return out;
        }
        ready();
        for (int k = 0; k < top; k++) if (cells[k] != null && cells[k].key.item == like.getItem() && cells[k].key.damage == like.getItemDamage())
            out.add(cells[k].stack(cells[k].count));
        return out;
    }

    @Override
    public ItemStack manyExtract(ItemStack s, int n) {
        int k = find(s);
        if (k < 0 || n <= 0) return null;
        ItemStack out = cells[k].stack(1);
        out.stackSize = take(k, n);
        return out;
    }

    @Override
    public int manyRoom(ItemStack s, int max) {
        return put(s, max, true);
    }

    @Override
    public int manyInsert(ItemStack s, int max) {
        return s == null ? 0 : put(s, Math.min(max, s.stackSize), false);
    }

    // ---- AE2 ---------------------------------------------------------------------------------------------------------------

    @Override
    @cpw.mods.fml.common.Optional.Method(modid = "appliedenergistics2")
    public appeng.api.storage.IStorageMonitorable getMonitorable(ForgeDirection side, appeng.api.networking.security.BaseActionSource src) {
        return worldObj == null || worldObj.isRemote ? null : new ChestAe(this);
    }
}
