package com.valier.tweaks.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;

import com.valier.tweaks.machine.SoloMenu;
import com.valier.tweaks.machine.Star;

/** 2.32.0: the Sky page of an Auric Observatory's menu: its stars, what one is, and what two would become. */
final class SkyPage {

    private static final String[] SHORT = { "Aer", "Ignis", "Aqua", "Terra", "Ordo", "Perditio" };
    private static final int CELL = 28, X = 8, Y = 21, BX = 128, BY = 122;
    private static final String W = EnumChatFormatting.WHITE.toString(), G = EnumChatFormatting.GRAY.toString(), P = EnumChatFormatting.LIGHT_PURPLE.toString();

    private final GuiSoloMachine g;
    private NBTTagCompound seen;
    private List<Star> stars = new ArrayList<>();
    private int first, other;

    SkyPage(GuiSoloMachine g) {
        this.g = g;
    }

    private NBTTagCompound sky() {
        return g.c.s.getCompoundTag("Sky");
    }

    private List<Star> stars() {
        if (seen == g.c.s) return stars;
        seen = g.c.s;
        stars = new ArrayList<>();
        NBTTagList l = sky().getTagList("Stars", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            Star s = Star.read(l.getCompoundTagAt(i));
            if (s != null) stars.add(s);
        }
        if (get(first) == null) first = stars.isEmpty() ? 0 : stars.get(0).id;
        if (get(other) == null || other == first) other = 0;
        if (GuiMachine.devPage == 3 && stars.size() > 1 && other == 0) other = stars.get(1).id;
        return stars;
    }

    private Star get(int id) {
        for (Star s : stars) if (s.id == id) return s;
        return null;
    }

    private boolean leaving(int id) {
        for (int n : sky().getIntArray("Leave")) if (n == id) return true;
        return false;
    }

    private boolean joining() {
        return sky().getInteger("B") != 0;
    }

    void init() {
        for (int n = 0; n < 12; n++) {
            int k = n;
            ValierScreen.Widget w = g.add(X + CELL * (k % 4), Y + CELL * (k / 4), CELL, CELL, b -> {
                if (k >= stars().size()) return;
                int id = stars().get(k).id;
                if (b == 1 || ValierScreen.shift()) other = id == other || id == first ? 0 : id;
                else {
                    first = id;
                    if (other == id) other = 0;
                }
            });
            w.flat = true;
            w.visible = g::third;
            w.tip = () -> tip(k);
        }
        button(0, "Feed", b -> g.send(SoloMenu.STAR_FEED, sky().getInteger("Feed") == first ? 0 : first, 0), () -> sky().getInteger("Feed") == first && first != 0,
            () -> ValierScreen.lines(W + "Feed this star", "It alone eats the shards and the essentia.", G + "Click again: the smallest star eats, as", G + "without a choice."));
        button(1, "Join", b -> {
            if (other != 0) g.send(SoloMenu.STAR_JOIN, first, other);
        }, this::joining, () -> other == 0 ? ValierScreen.lines(W + "Join two stars", "Click one star and right-click another.", "You see here what they become before", "you join them.", G + "The pair is always the same: no luck in it.")
            : ValierScreen.lines(W + "Join these two", "They become the star shown here.", "Each aspect: the larger, and half of the", "smaller. The brighter of the two stays.", G + "Both stay whole until it is done."));
        button(2, "Take out", b -> g.send(SoloMenu.STAR_TAKE, first, 0), () -> leaving(first), () -> ValierScreen.lines(W + "Take it out", "Back into its jar, in a slot for what it makes.", "From there a pipe or a tag may take it."));
    }

    private void button(int n, String text, java.util.function.IntConsumer click, java.util.function.BooleanSupplier on, java.util.function.Supplier<List<String>> tip) {
        int[] x = { 0, 36, 72 }, wide = { 34, 34, 52 };
        ValierScreen.Widget w = g.add(BX + x[n], BY, wide[n], 15, click);
        w.visible = () -> g.third() && get(first) != null;
        w.text = () -> text;
        w.on = on;
        w.colour = () -> n == 1 && other == 0 ? 0xFF909090 : 0xFFFFFFFF;
        w.tip = tip;
    }

    private List<String> tip(int k) {
        if (k >= stars().size()) return k < sky().getInteger("Room") ? ValierScreen.lines(W + "Room for a star", "Put an aura node in a jar into its slots.")
            : ValierScreen.lines(W + "No room yet", "A better core makes room for two more.");
        Star s = stars().get(k);
        List<String> l = ValierScreen.lines(W + s.title());
        for (int i = 0; i < 6; i++) if (s.primal[i] > 0) l.add(G + SHORT[i] + " " + s.primal[i]);
        for (Map.Entry<String, Integer> e : s.other.entrySet()) if (l.size() < 12) l.add(G + Character.toUpperCase(e.getKey().charAt(0)) + e.getKey().substring(1) + " " + e.getValue());
        l.add(trait(s.type));
        if (s.id == sky().getInteger("Feed")) l.add(P + "It eats first.");
        if (leaving(s.id)) l.add(P + "On its way out.");
        l.add(G + "Click: this one. Right-click: join it with that one.");
        return l;
    }

    private static String trait(int type) {
        switch (type) {
            case Star.UNSTABLE:
                return "A fifth more of every vis. Growing costs double.";
            case Star.DARK:
                return "Half as much again of terra and perditio.";
            case Star.TAINTED:
                return "Half as much again of ignis and aqua.";
            case Star.HUNGRY:
                return "Growing costs half.";
            case Star.PURE:
                return "Half as much again of aer and ordo.";
            default:
                return "Nothing special. Joined with any other kind, it becomes that kind.";
        }
    }

    // ---- drawing ------------------------------------------------------------------------------------------------------

    void draw(int mx, int my) {
        List<Star> l = stars();
        int room = sky().getInteger("Room"), x0 = g.left() + X, y0 = g.top() + Y, feed = sky().getInteger("Feed"), a = sky().getInteger("A"), b = sky().getInteger("B");
        for (int k = 0; k < 12; k++) {
            int x = x0 + CELL * (k % 4), y = y0 + CELL * (k / 4), id = k < l.size() ? l.get(k).id : 0;
            int edge = id != 0 && id == first ? 0xFFF1BC4D : id != 0 && id == other ? 0xFFB070FF : 0xFF2A2440;
            g.rect(x + 1, y + 1, x + CELL - 1, y + CELL - 1, 0xFF0A0814);
            g.frame(x + 1, y + 1, x + CELL - 1, y + CELL - 1, k < room ? edge : 0xFF1A1624);
            if (k >= room && id == 0) g.rect(x + 3, y + 3, x + CELL - 3, y + CELL - 3, 0xFF15121E);
            if (id != 0 && id == feed) g.rect(x + CELL - 6, y + 3, x + CELL - 3, y + 6, 0xFFFFC040);
            if (id != 0 && leaving(id)) g.rect(x + 3, y + 3, x + 6, y + 6, 0xFFE04040);
        }
        double t = System.currentTimeMillis() % 3_600_000 / 50.0;
        HallFx.begin();
        for (int k = 0; k < l.size() && k < 12; k++) {
            Star s = l.get(k);
            star(s, x0 + CELL * (k % 4 + .5), y0 + CELL * (k / 4 + .5), 12.5, t + 31 * s.id, s.id == a || s.id == b);
        }
        Star one = get(first), two = get(other);
        if (one != null && two != null) star(Star.join(one, two, sky().getInteger("Cap")), g.left() + 243, g.top() + 29, 13, t, true);
        else if (one != null) star(one, g.left() + 243, g.top() + 29, 13, t, false);
        HallFx.end();
        // what it has of each vis
        int[] vis = sky().getIntArray("Vis");
        int full = Math.max(1, sky().getInteger("Store"));
        for (int p = 0; p < 6 && vis.length == 6; p++) g.gauge(X + 2 + 19 * p, 109, 15, 27, vis[p] / (double) full, null, 0xFF000000 | Star.COLOUR[p]);
    }

    /** Its aspects one within the other, larger the more there is, and what its kind shows. */
    private static void star(Star s, double x, double y, double r, double t, boolean work) {
        double bright = s.mod == Star.BRIGHT ? 1.15 : s.mod == Star.PALE ? .7 : s.mod == Star.FADING ? .45 : .95, big = Math.min(1, .45 + Math.sqrt(s.size()) / 45);
        for (int i = 0; i < 6; i++) if (s.light[i] > 0) {
            double q = r * big * Math.min(1, .35 + Math.sqrt(s.light[i]) / 16), w = t * .03 * (i % 2 == 0 ? 1 : -1) + i;
            HallFx.sprite(HallFx.GLOW, x + 1.5 * Math.cos(w), y + 1.5 * Math.sin(w), q * (1.05 + .08 * Math.sin(t * .11 + i)), 0, Star.COLOUR[i], .5 * bright);
        }
        HallFx.sprite(HallFx.STAR, x, y, r * big * (.62 + .06 * Math.sin(t * .17)), t * .8, 0xFFFFFF, bright);
        int c = Star.COLOUR[s.main()];
        if (s.type == Star.PURE) HallFx.sprite(HallFx.RING, x, y, r * .98, 0, 0xFFFFFF, .55 * bright);
        if (s.type == Star.HUNGRY) HallFx.sprite(HallFx.SPLASH, x, y, r * .95, -t * 4, 0xFF5020, .8 * bright);
        if (s.type == Star.UNSTABLE) HallFx.sprite(HallFx.STAR, x, y, r * (.7 + .35 * Math.abs(Math.sin(t * .9) * Math.sin(t * .37))), -t * 3, c, .9 * bright);
        if (s.type == Star.DARK) HallFx.sprite(HallFx.RING, x, y, r * .8, 0, 0x7A20E0, .9 * bright);
        if (s.type == Star.TAINTED) for (int i = 0; i < 3; i++) HallFx.sprite(HallFx.GLOW, x + r * .55 * Math.cos(t * .05 + i * 2.09), y + r * .55 * Math.sin(t * .05 + i * 2.09), r * .35, 0, 0xB030C0, .9 * bright);
        if (work) HallFx.sprite(HallFx.SHOCK, x, y, r * (t * .04 % 1), 0, c, .8 * (1 - t * .04 % 1));
    }

    void text() {
        stars();
        Star one = get(first), two = get(other);
        int x = BX, y = 22;
        if (one == null) {
            g.writeSplit("No stars yet. Put an aura node in a jar into one of its slots, or name a barrel of them under Items from.", x, y, 124, 0x404040);
            return;
        }
        int cap = sky().getInteger("Cap");
        Star s = two == null ? one : Star.join(one, two, cap);
        g.write(g.fit(two == null ? s.title() : "Together:", 96), x, y, 0x404040);
        g.write(g.fit(two == null ? "" : s.title().replace(" star", ""), 96), x, y + 10, 0x7A2AA0);
        int row = y + (two == null ? 12 : 22);
        for (int i = 0; i < 6; i++) {
            int had = Math.max(one.primal[i], two == null ? 0 : two.primal[i]);
            g.write(SHORT[i], x, row + 10 * i, 0x404040);
            String n = s.primal[i] + (two != null && s.primal[i] > had ? " (+" + (s.primal[i] - had) + ")" : "");
            g.write(n, x + 46, row + 10 * i, two != null && s.primal[i] > had ? 0x1E7A1E : 0x606060);
        }
        if (!s.other.isEmpty()) g.write("+" + s.other.size() + " more", x + 84, row + 50, 0x606060);
        if (two == null) {
            g.write(s.until() == 0 ? "As bright as they get" : s.until() + " more food: brighter", x, row + 64, 0x606060);
            double v = 0;
            int kinds = 0;
            for (Star q : stars) kinds |= 1 << q.type;
            for (int i = 0; i < 6; i++) v += s.gives(i) * Star.sky(Integer.bitCount(kinds));
            g.write(String.format("Gives %.1f vis a second", v * 20 / 100), x, row + 74, 0x606060);
        }
    }

    List<String> tip(int gx, int gy) {
        if (gy < 107 || gy >= 138 || gx < X || gx >= X + 114) return null;
        int p = (gx - X) / 19;
        int[] vis = sky().getIntArray("Vis"), gives = sky().getIntArray("Gives");
        if (vis.length != 6 || gives.length != 6) return null;
        return ValierScreen.lines(W + SHORT[p] + " vis", String.format("%,d of %,d", vis[p] / 100, sky().getInteger("Store") / 100), String.format("+%.1f a second", gives[p] / 100.0), G + "For wands, vis relays within 8 blocks that",
            G + "see its controller, and its tag Vis to.");
    }

    /** On its own page too: its food and its vis, in place of tanks. */
    void gauges() {
        NBTTagCompound e = g.c.s.getCompoundTag("Essentia");
        int[] vis = sky().getIntArray("Vis");
        int full = Math.max(1, sky().getInteger("Store"));
        for (int p = 0; p < 6; p++) {
            g.gauge(46 + 5 * p, GuiMachine.GAUGE_Y, 3, GuiMachine.GAUGE_H, e.getInteger(Star.PRIMAL[p]) / 1024.0, null, 0xFF000000 | Star.COLOUR[p]);
            g.gauge(222 + 5 * p, GuiMachine.GAUGE_Y, 3, GuiMachine.GAUGE_H - 5, vis.length != 6 ? 0 : vis[p] / (double) full, null, 0xFF000000 | Star.COLOUR[p]);
        }
    }

    List<String> gaugeTip(int gx, int gy) {
        if (gy < GuiMachine.GAUGE_Y || gy >= GuiMachine.GAUGE_Y + GuiMachine.GAUGE_H) return null;
        boolean in = gx >= 45 && gx < 76, out = gx >= 221 && gx < 252;
        if (!in && !out) return null;
        List<String> l = ValierScreen.lines(W + (in ? "Food for its stars" : "Vis"));
        NBTTagCompound e = g.c.s.getCompoundTag("Essentia");
        int[] vis = sky().getIntArray("Vis");
        for (int p = 0; p < 6; p++) l.add(G + SHORT[p] + " " + (in ? String.format("%,d of 1,024", e.getInteger(Star.PRIMAL[p])) : vis.length != 6 ? "0" : String.format("%,d of %,d", vis[p] / 100, sky().getInteger("Store") / 100)));
        l.add(in ? "A shard is 4, a balanced shard 2 of each." : "Put a wand in a slot and it fills.");
        return l;
    }
}
