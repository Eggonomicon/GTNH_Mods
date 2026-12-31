package com.valier.tweaks.adn;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * So many of one kind are kept in stock: when there are fewer, what is missing is made. It hangs on the kind's own entry and is
 * looked at only after that amount fell below it, so one that is satisfied costs nothing at all. One that can't be made is
 * planned again after ten seconds or more, and only when something in the network changed since.
 */
final class Level {

    /** The most a network has, how many jobs may run before levels wait their turn, and ticks from falling short to making. */
    static final int MOST = 256, JOBS = 192, REST = 20, AGAIN = 200;

    /** Those below their amount, and the tick the first of them is due. */
    private static final Set<Level> LOW = new LinkedHashSet<>();
    static long due = Long.MAX_VALUE;

    final AdnNet net;
    final AdnKey key;
    long keep;
    /** What makes it now. */
    Job job;
    /** A player stopped its job. */
    boolean paused;
    String why = "";
    private long next, seen = -1;
    /** What an ME network that makes it could not do at once is tried with less. */
    private long share = Long.MAX_VALUE;

    Level(AdnNet net, AdnKey key, long keep) {
        this.net = net;
        this.key = key;
        this.keep = keep;
    }

    /** There are fewer than it keeps. What else is taken within the next second is made in the same job. */
    void low() {
        if (job != null || paused || !net.on() || !LOW.add(this)) return;
        again(REST);
    }

    private void again(long ticks) {
        LOW.add(this);
        next = AdnNets.now() + ticks;
        due = Math.min(due, next);
    }

    /** Looks whether there are enough: it is new, or its network came back. */
    void check() {
        seen = -1;
        LOW.remove(this);
        if (net.amount(key) < keep) low();
        else why = "";
    }

    /** Its job is over, whether it went well or not. */
    void over(String gaveUp, long tried) {
        job = null;
        if (net.amount(key) >= keep) {
            why = "";
            share = Long.MAX_VALUE;
        } else if (gaveUp.isEmpty()) {
            share = Long.MAX_VALUE;
            low();
        } else if (!paused && net.on()) {
            why = gaveUp;
            if (tried <= 1) seen = net.version(); // not again before something changes
            share = tried <= 1 ? Long.MAX_VALUE : tried / 2;
            again(tried <= 1 ? AGAIN : REST);
        }
    }

    void gone() {
        LOW.remove(this);
    }

    static void clear() {
        LOW.clear();
        due = Long.MAX_VALUE;
    }

    /** Those that are due, for a millisecond at most. */
    static void run(long tick) {
        long until = System.nanoTime() + 1_000_000;
        due = Long.MAX_VALUE;
        for (Level l : LOW.toArray(new Level[0])) {
            if (l.next <= tick && System.nanoTime() < until) {
                LOW.remove(l);
                l.look();
            }
            if (LOW.contains(l)) due = Math.min(due, Math.max(tick + 1, l.next));
        }
    }

    private void look() {
        if (net.levels.get(key) != this || job != null || paused || !net.on()) return;
        long want = keep - net.amount(key);
        if (want <= 0) {
            why = "";
            return;
        }
        if (net.awaits()) {
            why = "waiting for the ME network at its Astral Bridge";
            again(AGAIN);
            return;
        }
        if (net.jobs.size() >= JOBS) {
            why = "many jobs are running";
            again(AGAIN);
            return;
        }
        long now = net.version();
        if (now == seen) {
            again(AGAIN);
            return;
        }
        want = Math.min(share, Math.min(want, net.space(key, want)));
        if (want <= 0) {
            seen = now;
            why = "the network has no room for more";
            again(AGAIN);
            return;
        }
        long t0 = System.nanoTime();
        Plan p = plan(want);
        if (p != null && Job.start(this, p)) {
            why = "";
            return;
        }
        if (p != null) why = "something it needs is kept back by a barrel";
        seen = net.version();
        // However long it takes to find out, it is less than a thousandth of the server's time
        again(Math.max(AGAIN, (System.nanoTime() - t0) / 50_000));
    }

    /** For all that is missing, or at least half of what there is enough for; null when not even one can be made. */
    private Plan plan(long want) {
        Plan p = new Plan(net, key, want, true);
        if (p.possible()) return p;
        Plan one = want == 1 ? p : new Plan(net, key, 1, true);
        if (!one.possible()) {
            why = one.tooLong ? "too long a chain to work out" : net.makers.get(key) == null && !net.farMakers.containsKey(key) ? "no Envoy with this recipe is loaded" : lacks(one);
            return null;
        }
        for (long n = want / 2; n > 1; n /= 2) if ((p = new Plan(net, key, n, true)).possible()) return p;
        return one;
    }

    private static String lacks(Plan p) {
        for (Map.Entry<AdnKey, Long> e : p.missing.entrySet())
            return "missing: " + String.format("%,d", e.getValue()) + (e.getKey().kind == AdnKey.FLUID ? " mB " : " x ") + e.getKey()
                .title() + (p.net.levels.containsKey(e.getKey()) && p.net.amount(e.getKey()) > 0 ? " beyond those kept" : "");
        return "";
    }

    /** In a few words, for the Glass. */
    String state() {
        if (paused) return "stopped; click to go on";
        if (job != null) {
            String at = job.why(), own = key.title() + ": "; // its name stands above already
            return "making " + String.format("%,d", job.count) + ": " + (at.startsWith(own) ? at.substring(own.length()) : at);
        }
        return net.amount(key) >= keep ? "enough" : !net.on() ? "the network has no Astral Loom" : why.isEmpty() ? "next in turn" : why;
    }
}
