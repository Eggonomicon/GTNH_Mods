package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 2.32.0: vis by tag. An Auric Observatory gives the name its vis goes by; what names it under "Magic from" runs on that vis,
 * wherever it stands. Nothing is looked for in the world: who gives tells this list, who takes asks it.
 */
public final class VisTag {

    /** Charge in one vis, and the saving of it as magical fuel. */
    static final double CHARGE = 10, SAVING = .3;

    interface Giver {

        /** Hundredths of a vis, by Thaumcraft's order. */
        int[] vis();

        void spent();
    }

    private static final Map<String, List<Giver>> ALL = new HashMap<>();

    private VisTag() {}

    /** The server has stopped: what the next world names is its own. */
    public static void clear() {
        ALL.clear();
    }

    private static String key(String scope, String name) {
        return scope + '\n' + name.trim().toLowerCase(java.util.Locale.ROOT);
    }

    static void add(String scope, String name, Giver g) {
        List<Giver> l = ALL.computeIfAbsent(key(scope, name), k -> new ArrayList<>(2));
        if (!l.contains(g)) l.add(g);
    }

    static void remove(Giver g) {
        ALL.values().removeIf(l -> {
            l.remove(g);
            return l.isEmpty();
        });
    }

    static List<Giver> of(String scope, String name) {
        return ALL.isEmpty() ? Collections.emptyList() : ALL.getOrDefault(key(scope, name), Collections.emptyList());
    }

    /** That much charge, or what there is: from all six alike, so none runs out before the others. */
    static double charge(String scope, String name, double want) {
        double got = 0;
        for (Giver g : of(scope, name)) {
            if (want - got < 1) break;
            got += burn(g.vis(), want - got);
            g.spent();
        }
        return got;
    }

    /** Takes what that much charge needs out of these six; returns what it came to. */
    static double burn(int[] vis, double want) {
        long left = (long) Math.ceil(want * 100 / CHARGE), took = 0;
        int[] order = { 0, 1, 2, 3, 4, 5 };
        for (int i = 1; i < 6; i++) for (int k = i; k > 0 && vis[order[k]] < vis[order[k - 1]]; k--) { // the least first: it gives all, the others make up for it
            int q = order[k];
            order[k] = order[k - 1];
            order[k - 1] = q;
        }
        for (int i = 0; i < 6 && left > 0; i++) {
            int n = (int) Math.min(vis[order[i]], (left + 5 - i) / (6 - i));
            vis[order[i]] -= n;
            left -= n;
            took += n;
        }
        return Math.min(want, took * CHARGE / 100);
    }

    /** All of these, hundredths of a vis, or nothing. */
    static boolean pay(String scope, String name, int[] need, boolean real) {
        List<Giver> l = of(scope, name);
        for (int i = 0; i < 6; i++) {
            long n = 0;
            for (Giver g : l) n += g.vis()[i];
            if (n < need[i]) return false;
        }
        if (real) for (int i = 0; i < 6; i++) {
            int left = need[i];
            for (Giver g : l) {
                int go = Math.min(left, g.vis()[i]);
                g.vis()[i] -= go;
                left -= go;
                if (go > 0) g.spent();
            }
        }
        return true;
    }
}
