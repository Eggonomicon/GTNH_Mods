package com.valier.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

import com.valier.tweaks.ValierTweaks;

/**
 * 2.18.0: boxes, many-sided tubes and quads for the big machines' models, in blocks. Every material is its own
 * repeating texture (one repeat a block), and each side is shaded as Minecraft shades blocks. Draw between
 * {@link #start} and {@link #end}, once, into a display list.
 * 2.24.3: never keep {@link Tessellator#instance}: with Angelica it is another one while a display list is recorded, and what
 * was kept from then drew nothing afterwards (no fire, runes, glass or circles until the game was restarted).
 */
final class MachineMesh {

    static final int BRICK = 0, BRASS = 1, STAVES = 2, PANEL = 3, GLASS = 4, GLOW = 5, FIRE = 6, FIRE_VIOLET = 7, RUNE_FLAME = 8, RUNE_A = 9,
        RUNE_B = 10, CIRCLE = 11, SWIRL = 12, RUNES = 13; // + SteamKind ordinal
    private static final ResourceLocation[] TEX = new ResourceLocation[RUNES + com.valier.tweaks.machine.SteamKind.ALL.length];

    static {
        String[] n = { "blocks/arcane_casing", "models/boiler_brass", "models/boiler_staves", "models/boiler_panel", "models/boiler_glass",
            "models/boiler_glow", "models/boiler_fire", "models/boiler_fire_violet", "models/boiler_rune_flame", "models/boiler_rune_a",
            "models/boiler_rune_b", "models/boiler_circle", "models/boiler_swirl" };
        for (int i = 0; i < n.length; i++) TEX[i] = new ResourceLocation(ValierTweaks.MODID, "textures/" + n[i] + ".png");
        for (com.valier.tweaks.machine.SteamKind k : com.valier.tweaks.machine.SteamKind.ALL)
            TEX[RUNES + k.ordinal()] = new ResourceLocation(ValierTweaks.MODID, "textures/models/rune_" + k.id + ".png");
    }

    /** Colour of what comes next, under the shading. */
    static float r = 1, g = 1, b = 1;

    private MachineMesh() {}

    static void bind(int material) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TEX[material]);
    }

    static void start() {
        colour(0xFFFFFF);
        Tessellator.instance.startDrawingQuads();
    }

    static void end() {
        Tessellator.instance.draw();
    }

    static void colour(int c) {
        r = (c >> 16 & 255) / 255F;
        g = (c >> 8 & 255) / 255F;
        b = (c & 255) / 255F;
    }

    static void shade(double nx, double ny, double nz) {
        double s = ny > 0 ? 0.80 + 0.20 * ny : 0.80 + 0.32 * ny;
        s -= 0.12 * Math.abs(nx) * (1 - Math.abs(ny));
        float f = (float) s;
        Tessellator.instance.setColorOpaque_F(r * f, g * f, b * f);
        faces(nx, ny, nz);
    }

    /** 2.24.3: which way what comes next faces. Only shader packs use it: without it a whole machine is lit as one flat side. */
    static void faces(double nx, double ny, double nz) {
        double l = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l > 0) Tessellator.instance.setNormal((float) (nx / l), (float) (ny / l), (float) (nz / l));
    }

    /** Starts drawing things of light: they all face up, so a shader pack lights them alike. */
    static void startLight() {
        Tessellator.instance.startDrawingQuads();
        Tessellator.instance.setNormal(0, 1, 0);
    }

    /** A box, its texture laid in world units, so neighbouring boxes line up. */
    static void box(double x0, double y0, double z0, double x1, double y1, double z1) {
        shade(0, 0, -1);
        q(x1, y0, z0, -x1, -y0, x0, y0, z0, -x0, -y0, x0, y1, z0, -x0, -y1, x1, y1, z0, -x1, -y1);
        shade(0, 0, 1);
        q(x0, y0, z1, x0, -y0, x1, y0, z1, x1, -y0, x1, y1, z1, x1, -y1, x0, y1, z1, x0, -y1);
        shade(-1, 0, 0);
        q(x0, y0, z0, z0, -y0, x0, y0, z1, z1, -y0, x0, y1, z1, z1, -y1, x0, y1, z0, z0, -y1);
        shade(1, 0, 0);
        q(x1, y0, z1, -z1, -y0, x1, y0, z0, -z0, -y0, x1, y1, z0, -z0, -y1, x1, y1, z1, -z1, -y1);
        shade(0, 1, 0);
        q(x0, y1, z1, x0, z1, x1, y1, z1, x1, z1, x1, y1, z0, x1, z0, x0, y1, z0, x0, z0);
        shade(0, -1, 0);
        q(x0, y0, z0, x0, z0, x1, y0, z0, x1, z0, x1, y0, z1, x1, z1, x0, y0, z1, x0, z1);
    }

    /** A brass (or other) bar: a box whose every side shows the whole height of the texture, so each has its own shine. */
    static void bar(double x0, double y0, double z0, double x1, double y1, double z1) {
        shade(0, 0, -1);
        q(x1, y0, z0, x1, 1, x0, y0, z0, x0, 1, x0, y1, z0, x0, 0, x1, y1, z0, x1, 0);
        shade(0, 0, 1);
        q(x0, y0, z1, x0, 1, x1, y0, z1, x1, 1, x1, y1, z1, x1, 0, x0, y1, z1, x0, 0);
        shade(-1, 0, 0);
        q(x0, y0, z0, z0, 1, x0, y0, z1, z1, 1, x0, y1, z1, z1, 0, x0, y1, z0, z0, 0);
        shade(1, 0, 0);
        q(x1, y0, z1, z1, 1, x1, y0, z0, z0, 1, x1, y1, z0, z0, 0, x1, y1, z1, z1, 0);
        shade(0, 1, 0);
        q(x0, y1, z1, x0, .45, x1, y1, z1, x1, .45, x1, y1, z0, x1, .1, x0, y1, z0, x0, .1);
        shade(0, -1, 0);
        q(x0, y0, z0, x0, .9, x1, y0, z0, x1, .9, x1, y0, z1, x1, .7, x0, y0, z1, x0, .7);
    }

    static void q(double ax, double ay, double az, double au, double av, double bx, double by, double bz, double bu, double bv, double cx,
        double cy, double cz, double cu, double cv, double dx, double dy, double dz, double du, double dv) {
        Tessellator.instance.addVertexWithUV(ax, ay, az, au, av);
        Tessellator.instance.addVertexWithUV(bx, by, bz, bu, bv);
        Tessellator.instance.addVertexWithUV(cx, cy, cz, cu, cv);
        Tessellator.instance.addVertexWithUV(dx, dy, dz, du, dv);
    }

    /**
     * A tube of n flat sides from one end of an axis (0 x, 1 y, 2 z) to the other; {@code a} is the distance of its
     * sides from the middle, which may differ at its ends (a cone). {@code around}: the texture goes round it (hoops),
     * else along it (staves, pipes).
     */
    static void tube(int axis, double cx, double cy, double cz, double from, double to, double a0, double a1, int n, boolean around, boolean caps) {
        double k = 1 / Math.cos(Math.PI / n), step = 2 * Math.PI / n, wide = 2 * a0 * Math.tan(Math.PI / n);
        for (int i = 0; i < n; i++) {
            double t0 = step * (i - 0.5), t1 = step * (i + 0.5), tm = step * i;
            normal(axis, Math.cos(tm), Math.sin(tm));
            double u0 = i * wide, u1 = u0 + wide, len = to - from;
            if (around) {
                at(axis, cx, cy, cz, from, a0 * k, t0, u0, 0);
                at(axis, cx, cy, cz, from, a0 * k, t1, u1, 0);
                at(axis, cx, cy, cz, to, a1 * k, t1, u1, 1);
                at(axis, cx, cy, cz, to, a1 * k, t0, u0, 1);
            } else {
                at(axis, cx, cy, cz, from, a0 * k, t0, u0, from);
                at(axis, cx, cy, cz, from, a0 * k, t1, u1, from);
                at(axis, cx, cy, cz, to, a1 * k, t1, u1, from + len);
                at(axis, cx, cy, cz, to, a1 * k, t0, u0, from + len);
            }
            if (!caps) continue;
            for (int e = 0; e < 2; e++) {
                double p = e == 0 ? from : to, a = (e == 0 ? a0 : a1) * k;
                if (a <= 0.001) continue;
                if (axis == 1) shade(0, e == 0 ? -1 : 1, 0);
                else shade(0, 0, 1);
                if (axis != 1) faces(axis == 0 ? e * 2 - 1 : 0, 0, axis == 2 ? e * 2 - 1 : 0);
                at(axis, cx, cy, cz, p, 0, 0, .5, .3);
                at(axis, cx, cy, cz, p, a, t0, .5 + a * Math.cos(t0), .3 + a * Math.sin(t0) * .3);
                at(axis, cx, cy, cz, p, a, t1, .5 + a * Math.cos(t1), .3 + a * Math.sin(t1) * .3);
                at(axis, cx, cy, cz, p, 0, 0, .5, .3);
            }
        }
    }

    private static void normal(int axis, double c, double s) {
        if (axis == 1) shade(c, 0, s);
        else if (axis == 2) shade(c, s, 0);
        else shade(0, s, c);
    }

    private static void at(int axis, double cx, double cy, double cz, double along, double rad, double t, double u, double v) {
        double c = Math.cos(t) * rad, s = Math.sin(t) * rad;
        if (axis == 1) Tessellator.instance.addVertexWithUV(cx + c, along, cz + s, u, v);
        else if (axis == 2) Tessellator.instance.addVertexWithUV(cx + c, cy + s, along, u, v);
        else Tessellator.instance.addVertexWithUV(along, cy + s, cz + c, u, v);
    }

    /** A flat ring (a hoop's side) round the z axis, between two distances. */
    static void ring(double cx, double cy, double z, double in, double out, int n, int way) {
        double k = 1 / Math.cos(Math.PI / n), step = 2 * Math.PI / n, wide = 2 * out * Math.tan(Math.PI / n);
        shade(0, 0, 1);
        faces(0, 0, way);
        for (int i = 0; i < n; i++) {
            double t0 = step * (i - 0.5), t1 = step * (i + 0.5);
            at(2, cx, cy, 0, z, out * k, t0, i * wide, .1);
            at(2, cx, cy, 0, z, out * k, t1, (i + 1) * wide, .1);
            at(2, cx, cy, 0, z, in * k, t1, (i + 1) * wide, .6);
            at(2, cx, cy, 0, z, in * k, t0, i * wide, .6);
        }
    }

    /** An upright picture facing the front (-z), its whole texture on it. */
    static void front(double x0, double y0, double x1, double y1, double z) {
        shade(0, 0, -1);
        q(x1, y0, z, 0, 1, x0, y0, z, 1, 1, x0, y1, z, 1, 0, x1, y1, z, 0, 0);
    }

    /** An upright picture facing a side ({@code x} below 0: left), from z0 to z1. */
    static void side(double x, double y0, double z0, double y1, double z1) {
        boolean left = x < 0;
        shade(left ? -1 : 1, 0, 0);
        q(x, y0, z0, left ? 0 : 1, 1, x, y0, z1, left ? 1 : 0, 1, x, y1, z1, left ? 1 : 0, 0, x, y1, z0, left ? 0 : 1, 0);
    }
}
