package com.valier.tweaks.storage;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

import com.valier.tweaks.LootSpawners;

/**
 * What a Tinkers' crafting station beside one of our storages gets (2.32.2 for the Arcane Compressed Chest, 2.32.3 for barrels
 * and their controllers): slots of its own, {@link #FIRST} and up, one for each kind. Each shows all there is of its kind, so
 * what the station writes is a difference to what it was shown, and exact. A kind has one place.
 * <p>
 * On players' computers it only keeps what the server said, and what the player's clicks would make of it.
 */
public abstract class StationHand {

    /** A storage a station may use. */
    public interface Host {

        StationHand station();
    }

    /** The first of its slots: place k is slot FIRST + k. */
    public static final int FIRST = 100_000;
    /** The most one slot says it has. */
    static final int MOST = 1_000_000_000;

    final TileEntity tile;
    private ItemStack[] hand = new ItemStack[0];
    private int[] handed = new int[0], ids = new int[0];
    /** The last click did what a player's computer can't have known: the screen is to be told everything. */
    private boolean surprised;
    /** Who may use it, and until when (in world time) that needn't be asked again. */
    private final Map<UUID, Long> may = new HashMap<>();

    StationHand(TileEntity tile) {
        this.tile = tile;
    }

    /** Whose slot that is in a station, or null. */
    public static StationHand of(Slot s) {
        return s != null && s.getSlotIndex() >= FIRST && s.inventory instanceof Host ? ((Host) s.inventory).station() : null;
    }

    // ---- the storage (server) ---------------------------------------------------------------------------------------------

    /** How many places it has now. */
    abstract int size();

    /** The number of the kind in place k (another kind, another number), or 0. */
    abstract int id(int k);

    /** That kind: not to be handed out itself. */
    abstract ItemStack one(int k);

    /** How many the slot shows. */
    abstract int count(int k);

    abstract int take(int k, int n);

    /** More of the kind in place k; returns how many went in. */
    abstract int add(int k, ItemStack s, int n);

    /** A kind into the empty place k. */
    abstract int start(int k, ItemStack s, int n);

    abstract boolean starts(ItemStack s);

    /** The most that place k may show with s in it. */
    abstract int limit(int k, ItemStack s);

    /** The same on players' computers, which know no more. */
    abstract int guess();

    /** The slots for a station that opens now. */
    public abstract int[] slots();

    /** Another number after every change. */
    public abstract int version();

    /** Whether its slots can show nothing else while the version stays. */
    public boolean settled() {
        return true;
    }

    /** In the order of the kinds in that list, then the rest: nothing is taken out for it. */
    public abstract void arrange(List<ItemStack> order);

    /** Puts a stack in wherever it goes, seen in a slot or not; returns how many went, or -1 to have the station do it. */
    public int putAll(ItemStack s, boolean startNew) {
        return -1;
    }

    // ---- who ----------------------------------------------------------------------------------------------------------------

    /** Asked by an open station every tick. */
    public boolean usable(EntityPlayer p) {
        if (remote()) return true;
        if (gone() || tile.getWorldObj()
            .getTileEntity(tile.xCoord, tile.yCoord, tile.zCoord) != tile) return false;
        long now = tile.getWorldObj()
            .getTotalWorldTime();
        open(now);
        Long until = may.get(p.getUniqueID());
        if (until != null && until >= now && until <= now + 100) return true;
        may.values()
            .removeIf(t -> t < now || t > now + 100);
        if (!LootSpawners.mayChange(p, tile.getWorldObj(), tile.xCoord, tile.yCoord, tile.zCoord)) return false;
        may.put(p.getUniqueID(), now + 100);
        return true;
    }

    void open(long now) {}

    final void surprise() {
        surprised = true;
    }

    /** Whether the last click did what the screen can't show by itself (asked once). */
    public final boolean surprised() {
        boolean was = surprised;
        surprised = false;
        return was;
    }

    // ---- its slots --------------------------------------------------------------------------------------------------------------

    final boolean remote() {
        return tile.getWorldObj() != null && tile.getWorldObj().isRemote;
    }

    public final boolean server() {
        return tile.getWorldObj() != null && !tile.getWorldObj().isRemote;
    }

    final boolean gone() {
        return tile.isInvalid() || tile.getWorldObj() == null;
    }

    static boolean same(ItemStack a, ItemStack b) {
        return a != null && b != null && a.stackSize > 0 && a.getItem() == b.getItem() && a.getItemDamage() == b.getItemDamage() && ItemStack.areItemStackTagsEqual(a, b);
    }

    private boolean room(int k) {
        if (k < 0) return false;
        if (k >= hand.length) {
            if (!remote() && k >= size()) return false;
            int n = Math.max(k + 1, hand.length * 2);
            hand = Arrays.copyOf(hand, n);
            handed = Arrays.copyOf(handed, n);
            ids = Arrays.copyOf(ids, n);
        }
        return true;
    }

    /** The places were given other kinds. */
    final void forget() {
        Arrays.fill(hand, null);
    }

    final ItemStack get(int slot) {
        int k = slot - FIRST;
        if (!room(k)) return null;
        if (remote()) return hand[k];
        if (gone() || k >= size()) return null;
        follow(k);
        int n = id(k) == 0 ? 0 : count(k);
        if (n <= 0) return hand[k] = null;
        if (hand[k] == null || ids[k] != id(k)) hand[k] = one(k).copy();
        ids[k] = id(k);
        hand[k].stackSize = handed[k] = n;
        return hand[k];
    }

    /** The station changed a stack in place: the storage follows. */
    private void follow(int k) {
        ItemStack v = hand[k];
        if (v == null || v.stackSize == handed[k]) return;
        int delta = v.stackSize - handed[k];
        handed[k] = v.stackSize;
        if (k >= size() || id(k) != ids[k]) {
            hand[k] = null;
            if (delta > 0) spill(v, delta); // put onto a kind that went in the same moment
        } else if (delta < 0) take(k, -delta);
        else spill(v, delta - add(k, v, delta));
    }

    /** All of them (the station says something changed). */
    final void followAll() {
        if (remote() || gone()) return;
        for (int k = 0; k < hand.length; k++) if (hand[k] != null) follow(k);
    }

    final ItemStack decr(int slot, int n) {
        int k = slot - FIRST;
        ItemStack v = get(slot);
        if (v == null || n <= 0) return null;
        ItemStack out = v.copy();
        out.stackSize = remote() ? Math.min(n, v.stackSize) : take(k, Math.min(n, v.stackSize));
        handed[k] = v.stackSize -= out.stackSize;
        if (v.stackSize <= 0) hand[k] = null;
        return out.stackSize > 0 ? out : null;
    }

    final void set(int slot, ItemStack s) {
        int k = slot - FIRST;
        ItemStack was = get(slot);
        int n = s == null || s.getItem() == null ? 0 : Math.max(0, s.stackSize);
        if (remote()) {
            if (room(k)) hand[k] = s;
            return;
        }
        if (gone() || k < 0 || k >= size()) {
            if (n > 0) spill(s, n);
            return;
        }
        // was may be s itself, changed by the station: get has followed it already, and s says the same still
        int had = was == null ? 0 : handed[k];
        hand[k] = null;
        if (was != null && n > 0 && new TileBarrelController.Key(s).equals(new TileBarrelController.Key(was))) {
            int more = n - had;
            if (more < 0) take(k, -more);
            else if (more > 0) spill(s, more - add(k, s, more));
            return;
        }
        if (was != null) take(k, had);
        if (n > 0) spill(s, n - start(k, s, n));
    }

    final boolean takes(int slot, ItemStack s) {
        int k = slot - FIRST;
        if (s == null || s.getItem() == null || gone() || !room(k)) return false;
        ItemStack v = get(slot);
        if (v != null && v.stackSize > 0) return same(v, s) && v.stackSize < most(slot, s);
        if (!remote()) {
            if (k < size() && starts(s)) return true;
            surprise(); // the screen sees an empty slot
            return false;
        }
        for (ItemStack o : hand) if (same(o, s)) return false;
        return true;
    }

    public final int most(int slot, ItemStack s) {
        int k = slot - FIRST;
        return remote() ? guess() : k < 0 || k >= size() ? 0 : limit(k, s);
    }

    final void spill(ItemStack s, int n) {
        if (tile.getWorldObj() == null || tile.getWorldObj().isRemote) return;
        while (n > 0) {
            ItemStack rest = s.copy();
            n -= rest.stackSize = Math.min(n, Math.max(1, s.getMaxStackSize())); // a bigger one on the ground isn't saved whole
            LootSpawners.dropAt(tile.getWorldObj(), tile.xCoord, tile.yCoord + 1, tile.zCoord, rest);
        }
    }
}
