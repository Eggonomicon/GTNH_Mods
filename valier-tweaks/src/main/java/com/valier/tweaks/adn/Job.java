package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/**
 * Something a network is making. It holds what it took out of the network, hands it to the Envoys' machines, and catches what
 * comes back on its way into the network. It is looked at when something came back, and now and then while a machine is full.
 */
final class Job {

    static final class Task {

        final Rite rite;
        long left;
        String why = "";

        Task(Rite rite, long left) {
            this.rite = rite;
            this.left = left;
        }
    }

    /** Something this job needs that a joined network makes. */
    static final class Order {

        static final int WAITS = 0, DONE = 1, LACKS = 2, STOPPED = 3;

        final AdnKey key;
        final long n;
        /** The Astral Bridge it goes through. */
        final AdnNet.Place at;
        /** AE2's own part of it: what is being worked out, or what runs; and that as saved. */
        Object ae;
        NBTTagCompound saved;
        /** Not asked again before this tick. */
        long next;
        String why = "";

        Order(AdnKey key, long n, AdnNet.Place at) {
            this.key = key;
            this.n = n;
            this.at = at;
        }
    }

    final int id;
    final AdnKey what;
    long count;
    UUID player;
    /** Of {@link #what}, come so far. */
    long done;
    boolean cancelled;
    final List<Task> tasks = new ArrayList<>();
    /** What it holds, and what the machines still owe it. */
    final Map<AdnKey, Long> hand = new HashMap<>(), due = new HashMap<>();
    final List<Order> orders = new ArrayList<>(0);
    /** The Astral Bridge whose ME network ordered it, or null; and what is ready to go back there. */
    AdnNet.Place home;
    final Map<AdnKey, Long> ready = new HashMap<>();
    /** Why it was given up, for what is kept in stock. */
    String gaveUp = "";
    /** The tick it is looked at next. */
    long next;
    private AdnNet net;

    Job(int id, AdnKey what, long count, UUID player) {
        this.id = id;
        this.what = what;
        this.count = count;
        this.player = player;
    }

    /** Takes what the plan uses out of the network; null when it is not all there any more. */
    static Job start(AdnNet n, Plan p, UUID player) {
        if (!p.possible() || !n.on()) return null;
        for (Map.Entry<AdnKey, Long> e : p.used.entrySet()) if (n.amount(e.getKey()) < e.getValue()) return null;
        Job j = new Job(++n.lastJob, p.what.kept(), p.count, player);
        boolean all = true;
        for (Map.Entry<AdnKey, Long> e : p.used.entrySet()) {
            long k = n.take(e.getKey(), e.getValue(), false);
            j.hand.put(e.getKey()
                .kept(), k);
            all &= k == e.getValue();
        }
        for (Map.Entry<Rite, Long> e : p.crafts.entrySet()) j.tasks.add(new Task(e.getKey(), e.getValue()));
        j.join(n);
        if (all) for (Map.Entry<AdnKey, Long> e : p.orders.entrySet()) {
            AdnNet.Joined f = n.farMakers.get(e.getKey());
            if (f == null) {
                all = false;
                break;
            }
            AdnKey k = e.getKey()
                .kept();
            j.orders.add(new Order(k, e.getValue(), f.at()));
            j.owe(k, e.getValue());
        }
        if (!all) { // a barrel kept some back
            j.cancel();
            return null;
        }
        return j;
    }

    /** One that fills up what is kept in stock. */
    static boolean start(Level l, Plan p) {
        Job j = start(l.net, p, null);
        l.job = j;
        return j != null;
    }

    /** A joined ME network handed over the ingredients of one craft: they are in it now. */
    static Job order(AdnNet n, AdnNet.Place home, Rite r) {
        Job j = null;
        for (Job o : n.jobs) if (home.equals(o.home) && !o.cancelled && o.what.equals(r.makes()) && (o.tasks.isEmpty() || o.tasks.get(0).rite.equals(r))) j = o;
        if (j == null) {
            j = new Job(++n.lastJob, r.makes(), 0, null);
            j.home = home;
            j.join(n);
        }
        if (j.tasks.isEmpty()) j.tasks.add(new Task(r, 0));
        j.tasks.get(0).left++;
        j.count += r.make[0];
        for (int i = 0; i < r.in.length; i++) j.hand.merge(r.in[i], r.need[i], Long::sum);
        j.next = 0;
        AdnNets.CRAFTING.add(n);
        AdnNets.changed();
        return j;
    }

    /** What an order of this job brought; returns how much it took. */
    long brought(AdnKey k, long n, boolean simulate) {
        long q = Math.min(n, due.getOrDefault(k, 0L));
        if (q <= 0) return 0;
        if (k.equals(what) && home == null) {
            q = net.store(k, q, simulate);
            if (!simulate) arrived(q);
            return q;
        }
        if (simulate) return q;
        paid(k, q);
        hand.merge(k, q, Long::sum);
        next = 0;
        return q;
    }

    void join(AdnNet n) {
        net = n;
        n.jobs.add(this);
        for (AdnKey k : due.keySet()) n.due.computeIfAbsent(k, q -> new ArrayList<>(1))
            .add(this);
        AdnNets.CRAFTING.add(n);
        AdnNets.changed();
        n.busy();
    }

    // ---- what comes back ---------------------------------------------------------------------------------------------------

    private void owe(AdnKey k, long n) {
        if (due.merge(k, n, Long::sum) == n) net.due.computeIfAbsent(k, q -> new ArrayList<>(1))
            .add(this);
    }

    private long paid(AdnKey k, long n) {
        Long d = due.get(k);
        if (d == null) return 0;
        long q = Math.min(d, n);
        if (q == d) {
            due.remove(k);
            List<Job> l = net.due.get(k);
            if (l != null && l.remove(this) && l.isEmpty()) net.due.remove(k);
        } else due.put(k, d - q);
        return q;
    }

    /** Something comes into the network: what of it stays with this job. */
    long hear(AdnKey k, long n, boolean simulate) {
        if (k.equals(what) && home == null) return 0; // that goes on into the network
        Long d = due.get(k);
        long q = d == null ? 0 : Math.min(d, n);
        if (simulate || q <= 0) return q;
        paid(k, q);
        (home != null ? ready : hand).merge(k, q, Long::sum);
        next = 0;
        return q;
    }

    /** That much of what it is for went into the network. */
    long arrived(long n) {
        long q = paid(what, n);
        done += q;
        if (q > 0) next = Math.min(next, AdnNets.now() + 1);
        return q;
    }

    // ---- work --------------------------------------------------------------------------------------------------------------

    /** Hands out what it can; true when it is over. */
    boolean step() {
        AdnNets.changed();
        boolean moved = false, wants = false;
        if (!ready.isEmpty()) bring();
        for (Order o : orders.toArray(new Order[0])) if (!cancelled) order(o);
        if (cancelled && !orders.isEmpty()) {
            for (Order o : orders) {
                AdnNet.Joined f = net.joined(o.at);
                if (f != null) f.drop(o);
            }
            orders.clear();
        }
        for (Iterator<Task> it = tasks.iterator(); it.hasNext();) {
            Task t = it.next();
            long able = cancelled ? 0 : able(t);
            if (able > 0) {
                long k = t.rite.grid != null ? craft(t, able) : push(t, able);
                moved |= k > 0;
                t.left -= k;
                if (k < able) wants = true;
                else t.why = "";
            } else t.why = "";
            if (t.left <= 0 || cancelled) it.remove();
        }
        if (tasks.isEmpty() && due.isEmpty() && orders.isEmpty()) return empty() && ready.isEmpty();
        next = AdnNets.now() + (moved ? 2 : wants ? 5 : !orders.isEmpty() ? 10 : !ready.isEmpty() ? 40 : 200);
        return false;
    }

    /** To the ME network that ordered it; what that has no room for waits here. */
    private void bring() {
        AdnNet.Joined f = home == null ? null : net.joined(home);
        for (AdnKey k : ready.keySet()
            .toArray(new AdnKey[0])) {
            long n = ready.remove(k), left = f == null ? n : n - f.bring(k, n);
            if (k.equals(what)) done += n - left;
            if (left > 0) ready.merge(k, left, Long::sum);
        }
    }

    /** The bridge it was ordered through is gone for good: what it still makes stays in this network. */
    void homeless() {
        home = null;
        for (Map.Entry<AdnKey, Long> e : ready.entrySet()) hand.merge(e.getKey(), e.getValue(), Long::sum);
        ready.clear();
        next = 0;
    }

    private void order(Order o) {
        if (AdnNets.now() < o.next) return;
        AdnNet.Joined f = net.joined(o.at);
        int is = f == null ? Order.WAITS : f.order(this, o);
        if (f == null) {
            o.why = "its Astral Bridge is not loaded or has no ME network";
            o.next = AdnNets.now() + 40;
        } else if (is == Order.DONE) {
            orders.remove(o);
            return;
        }
        if (is == Order.STOPPED || is == Order.LACKS && level() != null) {
            gaveUp = o.why;
            cancelled = true;
            for (AdnKey k : due.keySet()
                .toArray(new AdnKey[0])) paid(k, Long.MAX_VALUE);
        }
    }

    /** How many crafts what it holds is enough for. */
    private long able(Task t) {
        long k = t.left;
        for (int i = 0; i < t.rite.in.length && k > 0; i++) k = Math.min(k, hand.getOrDefault(t.rite.in[i], 0L) / t.rite.need[i]);
        return k;
    }

    private void spend(Rite r, long k) {
        for (int i = 0; i < r.in.length; i++) {
            long left = hand.get(r.in[i]) - r.need[i] * k;
            if (left > 0) hand.put(r.in[i], left);
            else hand.remove(r.in[i]);
        }
    }

    private long push(Task t, long able) {
        List<TileEnvoy> at = net.envoys(t.rite.root());
        if (at.isEmpty()) {
            t.why = "no Envoy with this recipe is loaded";
            return 0;
        }
        long pushed = 0;
        String[] why = { "" };
        int all = 0;
        for (TileEnvoy e : at) all += e.reach();
        for (int round = 0; round < 2 && pushed < able; round++) for (TileEnvoy e : at) {
            // An even share for each machine first, then what is left for those with room
            long k = Math.min(able - pushed, round == 0 ? Math.max(1, (able + all - 1) / Math.max(1, all)) : able);
            pushed += e.push(t.rite, k, able - pushed, why);
            if (pushed >= able) break;
        }
        if (pushed < able) t.why = why[0];
        if (pushed == 0) return 0;
        spend(t.rite, pushed);
        for (int i = 0; i < t.rite.out.length; i++) owe(t.rite.out[i], t.rite.make[i] * pushed);
        return pushed;
    }

    /** A crafting table's recipe: up to 1,024 at once in each Envoy that knows it, five times a second. */
    private long craft(Task t, long able) {
        List<TileEnvoy> at = net.envoys(t.rite.root());
        if (at.isEmpty()) {
            t.why = "no Envoy with this recipe is loaded";
            return 0;
        }
        TileEnvoy e = at.get(0);
        long k = 0, most = Math.min(able, 1024L * at.size());
        Rite r = t.rite;
        if (r.tools.length == 0) {
            ItemStack now = r.now(slots(r), e.getWorldObj(), e.owner);
            if (now == null || !AdnKey.of(now)
                .equals(r.out[0]) || now.stackSize != r.make[0]) {
                t.why = "the game no longer has this recipe";
                return 0;
            }
            k = most;
        } else {
            // Tools wear: one craft at a time, with the tools of the network
            ItemStack[] slots = new ItemStack[9];
            Map<Integer, ItemStack> tools = new HashMap<>();
            for (int i = 0; i < 9; i++) if (r.grid[i] != null) slots[i] = r.grid[i].stack(1);
            while (k < Math.min(64, most)) {
                boolean ready = true;
                for (int i = 0; i < 9 && ready; i++) if (r.grid[i] != null && tool(r, r.grid[i]) && tools.get(i) == null) {
                    ItemStack s = net.takeAny(r.grid[i]);
                    if (s == null) {
                        t.why = "no " + r.grid[i].title() + " in the network";
                        ready = false;
                    } else tools.put(i, s);
                }
                if (!ready) break;
                for (Map.Entry<Integer, ItemStack> s : tools.entrySet()) slots[s.getKey()] = s.getValue()
                    .copy();
                ItemStack now = r.now(slots, e.getWorldObj(), e.owner);
                if (now == null || !AdnKey.of(now)
                    .equals(r.out[0]) || now.stackSize != r.make[0]) {
                    t.why = "the game no longer has this recipe";
                    break;
                }
                for (int i : tools.keySet()
                    .toArray(new Integer[0])) {
                    ItemStack left = Rite.left(tools.get(i));
                    if (left == null) tools.remove(i);
                    else tools.put(i, left);
                }
                k++;
            }
            for (ItemStack s : tools.values()) keep(AdnKey.of(s)
                .kept(), s.stackSize);
        }
        if (k == 0) return 0;
        spend(r, k);
        for (int i = 0; i < r.out.length; i++) {
            owe(r.out[i], r.make[i] * k);
            long n = r.make[i] * k, in = net.insert(r.out[i], n, false);
            if (in < n) {
                paid(r.out[i], n - in);
                keep(r.out[i], n - in);
            }
        }
        return k;
    }

    private static ItemStack[] slots(Rite r) {
        ItemStack[] s = new ItemStack[9];
        for (int i = 0; i < 9; i++) if (r.grid[i] != null) s[i] = r.grid[i].stack(1);
        return s;
    }

    private static boolean tool(Rite r, AdnKey k) {
        for (AdnKey t : r.tools) if (t.equals(k)) return true;
        return false;
    }

    /** Back into the network, or into the hand until there is room. */
    private void keep(AdnKey k, long n) {
        long left = n - net.insert(k, n, false);
        if (left > 0) hand.merge(k, left, Long::sum);
    }

    /** What it still holds goes back into the network; true when all of it did. */
    private boolean empty() {
        next = AdnNets.now() + 40;
        if (cancelled && home != null) homeless();
        for (AdnKey k : hand.keySet()
            .toArray(new AdnKey[0])) {
            long n = hand.remove(k), left = n - net.insert(k, n, false);
            if (left > 0) hand.put(k, left);
        }
        return hand.isEmpty();
    }

    /** Nothing more is handed out; what it holds goes back. What machines still make goes into the network as anything does. */
    void cancel() {
        cancelled = true;
        for (AdnKey k : due.keySet()
            .toArray(new AdnKey[0])) paid(k, Long.MAX_VALUE);
        if (step()) over();
    }

    void over() {
        net.jobs.remove(this);
        net.busy();
        if (net.jobs.isEmpty()) AdnNets.CRAFTING.remove(net);
        AdnNets.changed();
        Level l = level();
        if (l != null) l.over(gaveUp, count);
    }

    /** What is kept in stock by it, or null: a player asked for it. */
    Level level() {
        Level l = net.levels.get(what);
        return l != null && l.job == this ? l : null;
    }

    /** What it waits for, in a few words. */
    String why() {
        if (!ready.isEmpty()) return "the ME network has no room for it, or its Astral Bridge is not loaded";
        if (tasks.isEmpty() && due.isEmpty()) return "the network has no room for what is left";
        for (Task t : tasks) if (!t.why.isEmpty()) return t.rite.makes()
            .title() + ": " + t.why;
        for (Order o : orders) return o.key.title() + ": " + (o.why.isEmpty() ? "the ME network is making it" : o.why);
        for (AdnKey k : due.keySet()) return "machines are making " + k.title();
        return "";
    }

    // ---- saving ------------------------------------------------------------------------------------------------------------

    private static NBTTagList write(Map<AdnKey, Long> m) {
        NBTTagList l = new NBTTagList();
        for (Map.Entry<AdnKey, Long> e : m.entrySet()) l.appendTag(e.getKey()
            .write(e.getValue()));
        return l;
    }

    private static void read(NBTTagList l, Map<AdnKey, Long> to) {
        for (int i = 0; i < l.tagCount(); i++) {
            AdnKey k = AdnKey.read(l.getCompoundTagAt(i));
            if (k != null) to.merge(k, l.getCompoundTagAt(i)
                .getLong("N"), Long::sum);
        }
    }

    NBTTagCompound write() {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("Id", id);
        t.setTag("What", what.write(count));
        t.setLong("Done", done);
        t.setBoolean("Cancelled", cancelled);
        if (player != null) t.setString("Player", player.toString());
        t.setTag("Hand", write(hand));
        t.setTag("Due", write(due));
        if (home != null) t.setIntArray("Home", new int[] { home.dim, home.x, home.y, home.z });
        if (!ready.isEmpty()) t.setTag("Ready", write(ready));
        if (!orders.isEmpty()) {
            NBTTagList os = new NBTTagList();
            for (Order o : orders) {
                NBTTagCompound q = o.key.write(o.n);
                q.setIntArray("At", new int[] { o.at.dim, o.at.x, o.at.y, o.at.z });
                AdnNet.Joined f = net == null ? null : net.joined(o.at);
                NBTTagCompound ae = f == null ? o.saved : f.save(o);
                if (ae != null) q.setTag("Ae", ae);
                os.appendTag(q);
            }
            t.setTag("Orders", os);
        }
        NBTTagList l = new NBTTagList();
        for (Task k : tasks) {
            NBTTagCompound q = k.rite.write();
            q.setLong("Left", k.left);
            l.appendTag(q);
        }
        t.setTag("Tasks", l);
        return t;
    }

    static Job read(NBTTagCompound t) {
        AdnKey what = AdnKey.read(t.getCompoundTag("What"));
        Job j = new Job(t.getInteger("Id"), what == null ? AdnKey.aspect("gone") : what, t.getCompoundTag("What")
            .getLong("N"), t.hasKey("Player") ? UUID.fromString(t.getString("Player")) : null);
        j.done = t.getLong("Done");
        read(t.getTagList("Hand", 10), j.hand);
        NBTTagList l = t.getTagList("Tasks", 10);
        boolean whole = what != null;
        for (int i = 0; i < l.tagCount(); i++) {
            Rite r = Rite.read(l.getCompoundTagAt(i));
            if (r == null) whole = false;
            else j.tasks.add(new Task(r, l.getCompoundTagAt(i)
                .getLong("Left")));
        }
        j.cancelled = t.getBoolean("Cancelled") || !whole; // a mod is gone: what it holds goes back
        if (!j.cancelled) read(t.getTagList("Due", 10), j.due);
        int[] h = t.getIntArray("Home");
        if (h.length == 4) j.home = new AdnNet.Place(h[0], h[1], h[2], h[3]);
        read(t.getTagList("Ready", 10), j.ready);
        l = t.getTagList("Orders", 10);
        for (int i = 0; i < l.tagCount() && !j.cancelled; i++) {
            NBTTagCompound q = l.getCompoundTagAt(i);
            AdnKey k = AdnKey.read(q);
            int[] a = q.getIntArray("At");
            if (k == null || a.length != 4) {
                j.cancelled = true;
                j.due.clear();
                break;
            }
            Order o = new Order(k, q.getLong("N"), new AdnNet.Place(a[0], a[1], a[2], a[3]));
            if (q.hasKey("Ae")) o.saved = q.getCompoundTag("Ae");
            j.orders.add(o);
        }
        return j;
    }
}
