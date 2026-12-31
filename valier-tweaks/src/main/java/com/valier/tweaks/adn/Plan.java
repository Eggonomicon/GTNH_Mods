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
    /** Made beyond what was asked for. */
    private Map<AdnKey, Long> spare = new LinkedHashMap<>();
    private final Set<Rite> open = new HashSet<>();
    /** It gave up: more than 20,000 recipes looked at. */
    boolean tooLong;
    int steps;

    Plan(AdnNet net, AdnKey what, long count) {
        this.net = net;
        this.what = what;
        this.count = Math.max(1, Math.min(MOST, count));
        make(what, this.count);
    }

    boolean possible() {
        return missing.isEmpty() && !tooLong && !crafts.isEmpty();
    }

    private static long times(long a, long b) {
        return a > 0 && b > MOST / a ? MOST : a * b;
    }

    /** n of k from what is over, then from the network, then made. */
    private boolean need(AdnKey k, long n) {
        Long over = spare.get(k);
        if (over != null) {
            long s = Math.min(over, n);
            n -= s;
            if (s == over) spare.remove(k);
            else spare.put(k, over - s);
            if (n == 0) return true;
        }
        long had = used.getOrDefault(k, 0L), stock = Math.min(n, net.amount(k) - had);
        if (stock > 0) {
            used.put(k, had + stock);
            n -= stock;
        }
        return n <= 0 || make(k, n);
    }

    private boolean make(AdnKey k, long n) {
        if (++steps > STEPS || open.size() > DEPTH) tooLong = true;
        List<Rite> how = tooLong ? null : net.makers.get(k);
        Rite only = null;
        int able = 0;
        if (how != null) for (Rite r : how) if (!open.contains(r)) {
            if (only == null) only = r;
            able++;
        }
        if (able == 0) {
            missing.merge(k, n, Long::sum);
            return false;
        }
        if (able == 1) return run(only, k, n);
        // The first that lacks nothing; when all do, the first one's gaps are shown
        Map<AdnKey, Long> u = used, m = missing, s = spare;
        Map<Rite, Long> c = crafts;
        for (Rite r : how) {
            if (open.contains(r)) continue;
            used = new LinkedHashMap<>(u);
            missing = new LinkedHashMap<>(m);
            spare = new LinkedHashMap<>(s);
            crafts = new LinkedHashMap<>(c);
            if (run(r, k, n)) return true;
            if (tooLong) return false;
        }
        used = u;
        missing = m;
        spare = s;
        crafts = c;
        return run(only, k, n);
    }

    private boolean run(Rite r, AdnKey k, long n) {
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
            ok &= need(r.in[i], all);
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
