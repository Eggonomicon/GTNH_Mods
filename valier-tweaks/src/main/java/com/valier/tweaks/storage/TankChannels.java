package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.DimensionManager;

import com.valier.tweaks.ValierTweaks;

/**
 * 2.17.0: linked fluid and essentia barrels, by the item barrels' rules ({@link BarrelChannels}): a channel is a name in
 * a team (or one player's own), and every barrel on it uses the channel's one {@link TankStore}, wherever it is, in any
 * dimension, loaded or not. It holds the sum of its barrels' capacities. Fluid, essentia and item barrels each have
 * their own channels: the same name on two kinds is two channels. Saved with the overworld ({@value #NAME}.dat).
 * <p>
 * A barrel joining brings what it holds (only into an empty channel or one holding the same fluid or aspect). A barrel
 * leaving (unlinked, broken, picked up) takes away what the rest can't hold: nothing is ever lost.
 */
public final class TankChannels extends WorldSavedData {

    public static final String NAME = "valiertweaks_tanks";

    private static TankChannels instance;
    private static World instanceWorld;

    final Map<String, Channel> channels = new HashMap<>();

    public TankChannels(String name) {
        super(name);
    }

    /** One channel: its store and its barrels (place key to tier). */
    public static final class Channel {

        public final int kind;
        public final String scope, name;
        final TankStore store;
        final Map<String, Integer> members = new HashMap<>();
        boolean removed;

        Channel(int kind, String scope, String name) {
            this.kind = kind;
            this.scope = scope;
            this.name = name;
            store = new TankStore(kind);
        }

        public int barrels() {
            return members.size();
        }

        void recount() {
            long s = 0;
            for (int tier : members.values()) s += BarrelTier.stacks(tier);
            store.stacks = Math.max(1, s);
        }
    }

    /** The overworld's channels (server only), loaded once. */
    public static TankChannels get() {
        World w = DimensionManager.getWorld(0);
        if (w == null) return null;
        if (instance != null && instanceWorld == w) return instance;
        TankChannels d = (TankChannels) w.mapStorage.loadData(TankChannels.class, NAME);
        if (d == null) {
            d = new TankChannels(NAME);
            w.mapStorage.setData(NAME, d);
        }
        instance = d;
        instanceWorld = w;
        return d;
    }

    /** How many channels there are (/valier cost; 0 before the overworld loads). */
    public static int count() {
        TankChannels d = get();
        return d == null ? 0 : d.channels.size();
    }

    /** Forgets the loaded channels (the overworld unloaded: the server is stopping). */
    static void forget() {
        instance = null;
        instanceWorld = null;
    }

    private static String key(int kind, String scope, String name) {
        return kind + "|" + BarrelChannels.key(scope, name);
    }

    static String place(TileTankBarrel t) {
        return t.getWorldObj().provider.dimensionId + ":" + t.xCoord + ":" + t.yCoord + ":" + t.zCoord;
    }

    public Channel find(int kind, String scope, String name) {
        return channels.get(key(kind, scope, name));
    }

    /** A scope's channels of a kind, by name. */
    public List<Channel> of(int kind, String scope) {
        List<Channel> out = new ArrayList<>();
        for (Channel c : channels.values()) if (c.kind == kind && c.scope.equals(scope)) out.add(c);
        out.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
        return out;
    }

    /**
     * The channel a loaded barrel names (it is put back on it if its place is missing, say after a crash between
     * saves), or null when the channel is gone: then the barrel is unlinked.
     */
    Channel resolve(TileTankBarrel t) {
        Channel c = find(t.kind(), t.scope, t.channel);
        if (c == null) return null;
        String p = place(t);
        Integer tier = c.members.get(p);
        if (tier == null || tier != t.tier) {
            c.members.put(p, t.tier);
            c.recount();
            markDirty();
        }
        return c;
    }

    /** Links t to the channel called name in scope. Returns null when done, else why not. */
    String join(TileTankBarrel t, String scope, String name) {
        name = BarrelChannels.clean(name);
        if (name.isEmpty()) return "Type a channel name first.";
        Channel c = find(t.kind(), scope, name);
        TankStore own = t.own;
        if (!t.channel.isEmpty()) {
            if (c != null && t.linked() == c) return null; // already on it
            leave(t); // it may keep some of the old channel's contents now
            c = find(t.kind(), scope, name);
        }
        if (c != null && !own.isEmpty() && c.store.what != null && !TankStore.same(c.store.what, own.what))
            return "\"" + c.name + "\" holds " + c.store.name() + "; this barrel holds " + own.name() + ". Empty it first.";
        if (c == null) {
            c = new Channel(t.kind(), scope, name);
            c.store.onChange = this::markDirty;
            c.store.what = TankStore.copy(own.what);
            c.store.amount = own.amount;
            c.store.copySettings(own);
            channels.put(key(c.kind, scope, name), c);
            OuterStore.channels++;
        } else if (!own.isEmpty()) {
            if (c.store.what == null) c.store.what = TankStore.copy(own.what);
            c.store.amount += own.amount;
        }
        c.members.put(place(t), t.tier);
        c.recount();
        own.clear();
        t.scope = scope;
        t.channel = c.name;
        t.linkTo(c);
        c.store.changed();
        markDirty();
        ValierTweaks.LOG.info("{} barrel at {} joined channel {} ({} barrels)", BlockTankBarrel.KINDS[c.kind], place(t), c.name,
            c.members.size());
        return null;
    }

    /** Unlinks t: it keeps what the channel's other barrels can't hold (all of it when it was the last). */
    void leave(TileTankBarrel t) {
        Channel c = find(t.kind(), t.scope, t.channel);
        TankStore own = t.own;
        if (c != null) {
            c.members.remove(place(t));
            c.recount();
            own.copySettings(c.store);
            if (c.members.isEmpty()) {
                own.what = TankStore.copy(c.store.what);
                own.amount = c.store.amount;
                channels.remove(key(c.kind, c.scope, c.name));
                OuterStore.channels++;
                c.removed = true;
                c.store.clear();
            } else {
                long cap = c.store.capacity();
                if (c.store.amount > cap) {
                    own.what = TankStore.copy(c.store.what);
                    own.amount = c.store.amount - cap;
                    c.store.amount = cap;
                } else if (own.locked) own.what = TankStore.copy(c.store.what); // locked, it keeps the channel's kind at 0
            }
            if (own.what == null) own.locked = false; // a lock without a fluid or aspect would refuse everything
            c.store.changed();
            markDirty();
            ValierTweaks.LOG.info("{} barrel at {} left channel {}", BlockTankBarrel.KINDS[c.kind], place(t), c.name);
        }
        t.channel = "";
        t.linkTo(null);
        own.changed();
    }

    /** A linked barrel's tier changed (an upgrade): the channel holds more. */
    void retier(TileTankBarrel t) {
        Channel c = find(t.kind(), t.scope, t.channel);
        if (c == null) return;
        c.members.put(place(t), t.tier);
        c.recount();
        c.store.changed();
        markDirty();
    }

    // ---- saving -----------------------------------------------------------------------------------------------------

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        channels.clear();
        NBTTagList list = nbt.getTagList("Channels", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound t = list.getCompoundTagAt(i);
            Channel c = new Channel(t.getInteger("Kind"), t.getString("Scope"), t.getString("Name"));
            c.store.read(t.getCompoundTag("Store"));
            c.store.onChange = this::markDirty;
            NBTTagList m = t.getTagList("Barrels", 10);
            for (int j = 0; j < m.tagCount(); j++) {
                NBTTagCompound b = m.getCompoundTagAt(j);
                c.members.put(b.getString("At"), b.getInteger("Tier"));
            }
            c.recount();
            if (!c.members.isEmpty()) channels.put(key(c.kind, c.scope, c.name), c);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        NBTTagList list = new NBTTagList();
        for (Channel c : channels.values()) {
            NBTTagCompound t = new NBTTagCompound();
            t.setInteger("Kind", c.kind);
            t.setString("Scope", c.scope);
            t.setString("Name", c.name);
            t.setTag("Store", c.store.write(new NBTTagCompound()));
            NBTTagList m = new NBTTagList();
            for (Map.Entry<String, Integer> e : c.members.entrySet()) {
                NBTTagCompound b = new NBTTagCompound();
                b.setString("At", e.getKey());
                b.setInteger("Tier", e.getValue());
                m.appendTag(b);
            }
            t.setTag("Barrels", m);
            list.appendTag(t);
        }
        nbt.setTag("Channels", list);
    }
}
