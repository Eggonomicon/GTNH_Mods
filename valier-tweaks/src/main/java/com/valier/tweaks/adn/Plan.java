package com.valier.tweaks.adn;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * How a network would make something: what it takes out, how often each recipe runs, what is missing. Counts are worked out
 * whole, not one craft at a time, so 1,000,000 of a thing take as long to plan as one.
 */
final class Plan {

    static final int STEPS = 20_000, DEPTH = 200;
    static final long MOST = 1L << 50;

    final AdnNet net;
    final AdnKey what;
    final long count;
    Map<AdnKey, Long> used = new LinkedHashMap<>(), missing = new LinkedHashMap<>();
    Map<Rite, Long> crafts = new LinkedHashMap<>();
    /** What is ordered from a joined network that knows how to make it. */
    Map<AdnKey, Long> orders = new LinkedHashMap<>();
    /** Made beyond what was asked for. */
    private Map<AdnKey, Long> spare = new LinkedHashMap<>();
    /** For what is kept in stock: it leaves alone what other kept amounts need, or two of them made of each other never end. */
    private final boolean stock;
    private final Set<Rite> open = new HashSet<>();
    /** It gave up: more than 20,000 recipes looked at. */
    boolean tooLong;
    int steps;

    Plan(AdnNet net, AdnKey what, long count) {
        this(net, what, count, false);
    }

    Plan(AdnNet net, AdnKey what, long count, boolean stock) {
        this.net = net;
        this.stock = stock;
        this.what = what;
        this.count = Math.max(1, Math.min(MOST, count));
        make(what, this.count);
    }

    boolean possible() {
        return missing.isEmpty() && !tooLong && !(crafts.isEmpty() && orders.isEmpty());
    }

    private static long times(long a, long b) {
        return a > 0 && b > MOST / a ? MOST : a * b;
    }

    /** How many of k it may take. None of what it is to make: ingots pressed into blocks to get ingots are a round trip. */
    private long there(AdnKey k, boolean back) {
        if (back) return net.amount(k);
        if (k.equals(what)) return 0;
        Level l = stock ? net.levels.get(k) : null;
        return l == null ? net.amount(k) : Math.max(0, net.amount(k) - l.keep);
    }

    /** n of k from what is over, then from the network, then made; back: it gets it back. */
    private boolean need(AdnKey k, long n, boolean back) {
        Long over = spare.get(k);
        if (over != null) {
            long s = Math.min(over, n);
            n -= s;
            if (s == over) spare.remove(k);
            else spare.put(k, over - s);
            if (n == 0) return true;
        }
        long had = used.getOrDefault(k, 0L), stock = Math.min(n, there(k, back) - had);
        if (stock > 0) {
            used.put(k, had + stock);
            n -= stock;
        }
        return n <= 0 || make(k, n);
    }

    /** In use further up, or it uses up the very thing that is to be made. */
    private boolean shut(Rite r) {
        if (open.contains(r)) return true;
        for (AdnKey i : r.in) if (i.equals(what) && r.back(i) == 0) return true;
        return false;
    }

    private boolean make(AdnKey k, long n) {
        if (++steps > STEPS || open.size() > DEPTH) tooLong = true;
        List<Rite> how = tooLong ? null : net.makers.get(k);
        Rite only = null;
        int able = 0;
        if (how != null) for (Rite r : how) if (!shut(r)) {
            if (only == null) only = r;
            able++;
        }
        boolean far = !tooLong && net.farMakers.containsKey(k);
        if (able == 0 && far) return order(k, n);
        if (able == 0) {
            missing.merge(k, n, Long::sum);
            return false;
        }
        if (able == 1 && !far) return run(only, k, n);
        // The first that lacks nothing; when all do, the first one's gaps are shown
        Map<AdnKey, Long> u = used, m = missing, s = spare, o = orders;
        Map<Rite, Long> c = crafts;
        for (Rite r : how) {
            if (shut(r)) continue;
            used = new LinkedHashMap<>(u);
            missing = new LinkedHashMap<>(m);
            spare = new LinkedHashMap<>(s);
            crafts = new LinkedHashMap<>(c);
            orders = new LinkedHashMap<>(o);
            if (run(r, k, n)) return true;
            if (tooLong) return false;
        }
        used = u;
        missing = m;
        spare = s;
        crafts = c;
        orders = o;
        return far ? order(k, n) : run(only, k, n);
    }

    private boolean order(AdnKey k, long n) {
        orders.merge(k, n, Long::sum);
        return true;
    }

    private long left(AdnKey k) {
        return Math.max(0, there(k, false) - used.getOrDefault(k, 0L)) + spare.getOrDefault(k, 0L);
    }

    /** What is named first while it lasts, then others of its ore that are there, then the first one made. */
    private boolean run(Rite r, AdnKey k, long n) {
        List<TileEnvoy> at = r.any && r.ores != null ? net.envoys(r) : null;
        if (at == null || at.isEmpty()) return once(r, k, n);
        long each = r.back(k);
        boolean ok = true;
        open.add(r);
        for (int round = 0; n > 0; round++) {
            long times = (n + each - 1) / each;
            AdnKey[] now = r.in.clone();
            Map<AdnKey, Long> from = new java.util.HashMap<>();
            boolean other = false;
            if (round < 64) for (int i = 0; i < now.length; i++) {
                if (r.ores[i] == null || r.back(now[i]) > 0) continue;
                AdnKey best = left(now[i]) >= r.need[i] ? now[i] : null;
                if (best == null) for (AdnKey o : r.others(i)) if (!o.equals(r.in[i]) && left(o) >= r.need[i] && (best == null || left(o) > left(best))) best = o;
                if (best == null) continue;
                other |= best != now[i];
                now[i] = best;
                from.merge(best, r.need[i], Long::sum);
            }
            for (Map.Entry<AdnKey, Long> e : from.entrySet()) times = Math.min(times, Math.max(1, left(e.getKey()) / e.getValue()));
            Rite v = other ? r.of(now, at.get(0)
                .getWorldObj(), at.get(0).owner) : r;
            if (v == null) {
                v = r;
                times = (n + each - 1) / each;
            }
            long q = Math.min(n, times(times, each));
            ok &= once(v, k, q);
            open.add(r);
            n -= q;
        }
        open.remove(r);
        return ok;
    }

    private boolean once(Rite r, AdnKey k, long n) {
        long each = r.back(k), times = (n + each - 1) / each;
        boolean ok = true;
        open.add(r);
        for (AdnKey t : r.tools) if (r.grid != null && !net.hasAny(t)) {
            missing.merge(t, 1L, Math::max);
            ok = false;
        }
        for (int i = 0; i < r.in.length; i++) {
            long back = r.back(r.in[i]), all = times(r.need[i], times);
            // What comes back (a mould, a catalyst) is only needed once
            if (back > 0) all = Math.min(MOST, r.need[i] + times(Math.max(0, r.need[i] - back), times - 1));
            ok &= need(r.in[i], all, back > 0);
        }
        open.remove(r);
        for (int i = 0; i < r.out.length; i++) {
            long over = times(r.make[i], times);
            if (r.out[i].equals(k)) over -= n;
            for (int j = 0; j < r.in.length; j++) if (r.in[j].equals(r.out[i])) // it went round in the job
                over = r.need[j] + times(Math.max(0, r.need[j] - r.make[i]), times - 1) - times(r.need[j], times) + times(r.make[i], times) - (r.out[i].equals(k) ? n : 0);
            if (over > 0) spare.merge(r.out[i], over, Long::sum);
        }
        crafts.merge(r, times, Long::sum);
        return ok;
    }
}
