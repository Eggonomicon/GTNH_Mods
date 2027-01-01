package com.valier.tweaks.machine;

import java.util.Map;
import java.util.TreeMap;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/**
 * 2.32.0: an aura node as a star of the Auric Observatory: what it is, what it gives, and what two of them become. Nothing
 * here is left to luck. It knows aspects by their names alone, so the menu works it out as the server does.
 */
public final class Star {

    public static final int NORMAL = 0, UNSTABLE = 1, DARK = 2, TAINTED = 3, HUNGRY = 4, PURE = 5;
    public static final int BRIGHT = 0, PALE = 1, FADING = 2, PLAIN = -1;
    public static final String[] TYPE = { "Normal", "Unstable", "Sinister", "Tainted", "Hungry", "Pure" };
    public static final String[] MOD = { "Bright", "Pale", "Fading" };
    /** Thaumcraft's order, as its shards have it. */
    public static final String[] PRIMAL = { "aer", "ignis", "aqua", "terra", "ordo", "perditio" };
    public static final int[] COLOUR = { 0xFFF070, 0xFF6A18, 0x30C0FF, 0x58D030, 0xE4E8FF, 0x9A58F0 };
    /** What it must be fed to step up from fading, from pale, and to bright. */
    static final int[] STEPS = { 200, 100, 50 };

    public int id, type, mod = PLAIN, fed;
    public final int[] primal = new int[6];
    public final Map<String, Integer> other = new TreeMap<>();
    /** Its light in each primal: what is in its other aspects counted too. */
    public int[] light = primal;
    String node = "";

    static int at(String aspect) {
        for (int i = 0; i < 6; i++) if (PRIMAL[i].equals(aspect)) return i;
        return -1;
    }

    /** From the tag of a node in a jar; null: that holds none. */
    public static Star read(NBTTagCompound t) {
        if (t == null || !t.hasKey("Aspects", 9) || !t.hasKey("nodetype")) return null;
        Star s = new Star();
        NBTTagList l = t.getTagList("Aspects", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound a = l.getCompoundTagAt(i);
            int n = a.getInteger("amount"), p = at(a.getString("key"));
            if (n <= 0 || a.getString("key").isEmpty()) continue;
            if (p >= 0) s.primal[p] += n;
            else s.other.merge(a.getString("key"), n, Integer::sum);
        }
        if (s.size() <= 0) return null;
        s.type = Math.max(0, Math.min(TYPE.length - 1, t.getInteger("nodetype")));
        s.mod = t.hasKey("nodemod") ? Math.max(PLAIN, Math.min(FADING, t.getInteger("nodemod"))) : PLAIN;
        s.node = t.getString("nodeid");
        s.fed = t.getInteger("ValierFed");
        s.id = t.getInteger("ValierStar");
        if (t.hasKey("ValierLight")) s.light = java.util.Arrays.copyOf(t.getIntArray("ValierLight"), 6);
        return s;
    }

    /** As the jar has it. */
    public NBTTagCompound write() {
        NBTTagCompound t = new NBTTagCompound();
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < 6; i++) if (primal[i] > 0) l.appendTag(aspect(PRIMAL[i], primal[i]));
        for (Map.Entry<String, Integer> e : other.entrySet()) l.appendTag(aspect(e.getKey(), e.getValue()));
        t.setTag("Aspects", l);
        t.setInteger("nodetype", type);
        if (mod != PLAIN) t.setInteger("nodemod", mod);
        t.setString("nodeid", node);
        if (fed > 0) t.setInteger("ValierFed", fed);
        return t;
    }

    private static NBTTagCompound aspect(String key, int n) {
        NBTTagCompound a = new NBTTagCompound();
        a.setString("key", key);
        a.setInteger("amount", n);
        return a;
    }

    public int size() {
        int n = 0;
        for (int p : primal) n += p;
        for (int o : other.values()) n += o;
        return n;
    }

    public String title() {
        return (mod == PLAIN ? "" : MOD[mod] + " ") + TYPE[type] + " star";
    }

    /** The one it shines in most. */
    public int main() {
        int m = 0;
        for (int i = 1; i < 6; i++) if (light[i] > light[m]) m = i;
        return m;
    }

    /** The one after it; the same when it has but one. */
    public int second() {
        int a = main(), m = a;
        for (int i = 0; i < 6; i++) if (i != a && light[i] > 0 && (m == a || light[i] > light[m])) m = i;
        return m;
    }

    // ---- its rules ----------------------------------------------------------------------------------------------------

    /** What the two kinds make: written out in the guide as it stands here. */
    private static final int[][] JOIN = {
        { NORMAL, UNSTABLE, DARK, TAINTED, HUNGRY, PURE },
        { UNSTABLE, UNSTABLE, HUNGRY, DARK, PURE, PURE },
        { DARK, HUNGRY, DARK, UNSTABLE, TAINTED, NORMAL },
        { TAINTED, DARK, UNSTABLE, TAINTED, DARK, NORMAL },
        { HUNGRY, PURE, TAINTED, DARK, HUNGRY, NORMAL },
        { PURE, PURE, NORMAL, NORMAL, NORMAL, PURE } };

    public static int join(int a, int b) {
        return JOIN[a][b];
    }

    /** Dull to bright: 0 fading, 1 pale, 2 as it is, 3 bright. */
    static int grade(int mod) {
        return mod == FADING ? 0 : mod == PALE ? 1 : mod == BRIGHT ? 3 : 2;
    }

    /** The larger and half of the smaller, as far as the hall can hold one; never less than the larger. */
    public static int sum(int a, int b, int cap) {
        int more = Math.max(a, b);
        return Math.max(more, Math.min(cap, more + (Math.min(a, b) + 1) / 2));
    }

    /** What two of them become, whichever is named first. */
    public static Star join(Star a, Star b, int cap) {
        Star s = new Star();
        s.type = join(a.type, b.type);
        s.mod = grade(a.mod) >= grade(b.mod) ? a.mod : b.mod;
        s.fed = a.mod == b.mod ? Math.max(a.fed, b.fed) : grade(a.mod) > grade(b.mod) ? a.fed : b.fed;
        s.id = Math.min(a.id, b.id);
        s.node = a.id <= b.id ? a.node : b.node;
        for (int i = 0; i < 6; i++) s.primal[i] = sum(a.primal[i], b.primal[i], cap);
        for (Map.Entry<String, Integer> e : a.other.entrySet()) s.other.put(e.getKey(), sum(e.getValue(), b.other.getOrDefault(e.getKey(), 0), cap));
        for (Map.Entry<String, Integer> e : b.other.entrySet()) s.other.putIfAbsent(e.getKey(), Math.max(e.getValue(), 0));
        return s;
    }

    /** Hundredths of a vis a tick in one primal, without the other stars. */
    public double gives(int p) {
        double n = Math.sqrt(light[p]) * 1.25 * (mod == BRIGHT ? 1.2 : mod == PALE ? .8 : mod == FADING ? .5 : 1);
        switch (type) {
            case UNSTABLE:
                return n * 1.2;
            case DARK: // earth and entropy
                return p == 3 || p == 5 ? n * 1.5 : n;
            case TAINTED: // fire and water
                return p == 1 || p == 2 ? n * 1.5 : n;
            case PURE: // air and order
                return p == 0 || p == 4 ? n * 1.5 : n;
            default:
                return n;
        }
    }

    /** The more kinds among them, the more each gives: 6% for every one after the first. */
    public static double sky(int kinds) {
        return 1 + .06 * Math.max(0, kinds - 1);
    }

    /** Half essentia for one point more in an aspect it has this much of. */
    public int costs(int has) {
        return (1 + has / 20) * (type == HUNGRY ? 1 : type == UNSTABLE ? 4 : 2);
    }

    /** It has eaten that much; true: it shines brighter for it. */
    boolean eats(int essentia) {
        if (mod == BRIGHT) return false;
        fed += essentia;
        int need = STEPS[mod == PLAIN ? 0 : mod];
        if (fed < need) return false;
        fed -= need;
        mod = mod == FADING ? PALE : mod == PALE ? PLAIN : BRIGHT;
        if (mod == BRIGHT) fed = 0;
        return true;
    }

    /** Essentia still to eat until it shines brighter; 0: it is as bright as they get. */
    public int until() {
        return mod == BRIGHT ? 0 : STEPS[mod == PLAIN ? 0 : mod] - fed;
    }
}
