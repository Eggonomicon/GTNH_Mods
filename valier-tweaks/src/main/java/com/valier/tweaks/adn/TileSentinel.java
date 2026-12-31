package com.valier.tweaks.adn;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import net.minecraftforge.common.util.ForgeDirection;

/**
 * The Astral Sentinel: it watches how many of one thing the network has, shows that on its front, and gives or heeds redstone.
 * The network tells it when that amount moved: one that watches something quiet costs nothing.
 */
public class TileSentinel extends TileAdn implements AdnNet.Watch, AdnNet.Works {

    /** A signal while there are so many or more; while there are fewer; while it is being made. A signal in: so many are made. Signals by name. */
    public static final int AT_LEAST = 0, BELOW = 1, MAKING = 2, ORDER = 3, SEND = 4, HEAR = 5, MODES = 6;

    AdnKey key;
    long level = 1;
    int mode;
    String signal = "";
    boolean power;
    /** Redstone comes in. */
    private boolean input;
    String why = "";
    private int job;
    /** The network it watches now. */
    private AdnNet in;
    private AdnKey watched;
    private long lookedAt = -100, sentAt = -100, rateAt = -1, rateBase, sentAmount = -1, sentRate;
    /** More or fewer a minute. */
    public long rate;
    /** For players' computers: an ItemStack, a FluidStack or an aspect's tag; how many; its text. */
    public Object shows;
    public long amount;
    public Object[] icon;
    public String text = "", rateText = "";
    private int shownLevel = -1;

    @Override
    public int kind() {
        return BlockAdn.SENTINEL;
    }

    /** It watches in that network from now on, or in none. */
    void enter(AdnNet net) {
        if (in == net && watched == key) return;
        if (in != null) {
            if (watched != null) in.watch(watched, this, false);
            in.sentinels.remove(this);
            if (!signal.isEmpty()) in.signal(signal, AdnNets.place(this), false);
        }
        in = net;
        watched = net == null ? null : key;
        rateAt = -1;
        if (net == null) {
            AdnNets.asleep(this);
            return;
        }
        net.sentinels.add(this);
        if (watched != null) net.watch(watched, this, true);
        moved();
    }

    private void again() {
        AdnNet n = in;
        enter(null);
        why = "";
        enter(n);
        saveSoon();
        sentAt = -100;
    }

    void pick(AdnKey k) {
        key = k == null ? null : k.kept();
        again();
    }

    void level(long n) {
        level = n;
        again();
    }

    /** For its menu. */
    NBTTagCompound state() {
        NBTTagCompound t = new NBTTagCompound();
        if (key != null) t.setTag("Key", key.write(in == null ? 0 : in.amount(key)));
        t.setLong("Level", level);
        t.setInteger("Mode", mode);
        t.setString("Signal", signal);
        t.setBoolean("Power", mode == SEND ? input : power);
        t.setLong("Rate", rate);
        t.setString("Why", why);
        return t;
    }

    void mode(int m) {
        AdnNet n = in;
        enter(null); // its signal ends
        mode = Math.floorMod(m, MODES);
        input = powered();
        enter(n);
        again();
    }

    void signal(String s) {
        s = s == null ? "" : s.replaceAll("[^\\p{L}\\p{N} _.-]", "")
            .trim();
        AdnNet n = in;
        enter(null);
        signal = s.length() > 24 ? s.substring(0, 24) : s;
        enter(n);
        again();
    }

    @Override
    public void moved() {
        if (in != null) AdnNets.wake(this, Math.max(AdnNets.now() + 1, lookedAt + 4));
    }

    @Override
    public void shown() {
        super.shown();
        moved();
    }

    private boolean powered() {
        return worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord);
    }

    /** Something beside it changed. */
    void redstone() {
        if (mode != ORDER && mode != SEND) return;
        boolean now = powered();
        if (now == input) return;
        input = now;
        saveSoon();
        if (mode == SEND) moved();
        else if (now) AdnNets.later(this::order);
    }

    private void order() {
        AdnNet n = isInvalid() ? null : in;
        if (n == null || !n.on() || key == null || level <= 0 || mode != ORDER) return;
        for (Job j : n.jobs) if (j.id == job) {
            why = "The last order is still under way.";
            return;
        }
        Plan p = new Plan(n, key, level);
        Job j = n.jobs.size() >= 256 || !p.possible() ? null : Job.start(n, p, null);
        if (j != null) {
            job = j.id;
            why = "";
        } else if (n.jobs.size() >= 256) why = "256 jobs are running.";
        else if (p.missing.isEmpty()) why = "It can't be made now.";
        else for (java.util.Map.Entry<AdnKey, Long> e : p.missing.entrySet()) {
            why = "Missing: " + String.format("%,d ", e.getValue()) + e.getKey()
                .title();
            break;
        }
    }

    private boolean gives(AdnNet n, long amount) {
        if (!n.on()) return false;
        switch (mode) {
            case AT_LEAST:
                return key != null && amount >= level;
            case BELOW:
                return key != null && amount < level;
            case MAKING:
                if (key == null) return !n.jobs.isEmpty();
                if (n.due.containsKey(key)) return true;
                for (Job j : n.jobs) if (j.what.equals(key)) return true;
                return false;
            case HEAR:
                return n.signals.containsKey(signal);
            default:
                return false;
        }
    }

    @Override
    public long work(long tick) {
        AdnNet n = in;
        if (n == null || isInvalid() || worldObj == null) return Long.MAX_VALUE;
        lookedAt = tick;
        long have = key == null ? 0 : n.amount(key);
        if (mode == SEND && !signal.isEmpty()) n.signal(signal, AdnNets.place(this), input && n.on());
        boolean now = gives(n, have);
        if (now != power) {
            power = now;
            sentAt = Math.min(sentAt, tick - 20);
            sentAmount = -1;
            saveSoon();
            worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord, zCoord, getBlockType());
        }
        int c = comparator();
        if (c != shownLevel) {
            shownLevel = c;
            worldObj.func_147453_f(xCoord, yCoord, zCoord, getBlockType());
        }
        if (rateAt < 0) {
            rateAt = tick;
            rateBase = have;
            rate = 0;
        } else if (tick - rateAt >= 100) {
            rate = (have - rateBase) * 1200 / (tick - rateAt);
            rateAt = tick;
            rateBase = have;
        }
        long next = rate != 0 || have != rateBase ? rateAt + 100 : Long.MAX_VALUE;
        if (have != sentAmount || rate != sentRate) {
            if (tick - sentAt < 20) return Math.min(next, sentAt + 20);
            sentAt = tick;
            sentAmount = have;
            sentRate = rate;
            amount = have;
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
        return next;
    }

    /** What the player holds of its thing goes into the network; false when it isn't that. */
    boolean put(EntityPlayer p, ItemStack held) {
        AdnNet n = network();
        if (key == null || held == null || n == null || key.kind != AdnKey.ITEM || !AdnKey.of(held)
            .equals(key)) return false;
        held.stackSize -= (int) n.insert(held, held.stackSize, false);
        if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
        p.inventoryContainer.detectAndSendChanges();
        return true;
    }

    void take(EntityPlayer p, boolean one) {
        AdnNet n = network();
        if (key == null || n == null || key.kind != AdnKey.ITEM) return;
        ItemStack s = key.stack(1);
        s.stackSize = (int) n.take(key, one ? 1 : s.getMaxStackSize(), false);
        if (s.stackSize <= 0) return;
        if (p.inventory.addItemStackToInventory(s) && s.stackSize <= 0) {
            p.inventoryContainer.detectAndSendChanges();
            return;
        }
        ForgeDirection d = ForgeDirection.getOrientation(facing);
        EntityItem e = new EntityItem(worldObj, xCoord + .5 + d.offsetX * .8, yCoord + .4, zCoord + .5 + d.offsetZ * .8, s);
        e.motionX = e.motionY = e.motionZ = 0;
        worldObj.spawnEntityInWorld(e);
        p.inventoryContainer.detectAndSendChanges();
    }

    /** For a comparator: how near it is to the amount it watches for. */
    int comparator() {
        if (key == null || in == null || !in.on()) return 0;
        long have = in.amount(key);
        return have <= 0 ? 0 : level <= 1 || have >= level ? 15 : 1 + (int) (14.0 * have / level);
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (!server()) return;
        enter(null);
        AdnNets.HERE.remove(this);
    }

    @Override
    void describe(NBTTagCompound t) {
        if (key != null) t.setTag("Key", key.write(amount));
        t.setLong("Rate", rate);
    }

    @Override
    void described(NBTTagCompound t) {
        Object was = shows;
        AdnKey k = t.hasKey("Key") ? AdnKey.read(t.getCompoundTag("Key")) : null;
        shows = k == null ? null : k.one();
        if (shows == null || was == null || shows.getClass() != was.getClass() || shows instanceof String && !shows.equals(was)) icon = null;
        amount = t.getCompoundTag("Key")
            .getLong("N");
        rate = t.getLong("Rate");
        text = rateText = null;
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        if (key != null) t.setTag("Key", key.write(1));
        t.setLong("Level", level);
        t.setByte("Mode", (byte) mode);
        t.setString("Signal", signal);
        t.setBoolean("Input", input);
        t.setBoolean("Power", power);
        t.setInteger("Job", job);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        key = t.hasKey("Key") ? AdnKey.read(t.getCompoundTag("Key")) : null;
        level = Math.max(0, t.getLong("Level"));
        mode = Math.max(0, Math.min(MODES - 1, t.getByte("Mode")));
        signal = t.getString("Signal");
        input = t.getBoolean("Input");
        power = t.getBoolean("Power");
        job = t.getInteger("Job");
    }
}
