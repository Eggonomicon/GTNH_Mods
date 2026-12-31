package com.valier.tweaks.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;

import com.valier.tweaks.machine.BlockSoloMachine;
import com.valier.tweaks.machine.SoloKind;

/**
 * 2.20.0: the single block machines' models, from the user's drawings, in sixteenths of a block with their front to the
 * north. A model is a list of quads, made once: its body goes into the chunk's mesh ({@link RenderSoloMachine.InChunk}),
 * so a standing machine costs nothing a frame; what moves, and what is hot while it works, are display lists.
 */
final class SoloMesh {

    static final int BODY = 0, MOVER = 1, MOVER2 = 2, HOT = 3, BOOST = 4, PARTS = 5;
    private static final int X = 0, Y = 1, Z = 2, LIT = 0xFFFFFF;
    private static final int VIOLET = 0xB45CFF, ORANGE = 0xFF9A28, BLUE = 0x3A98FF, CYAN = 0x60E0FF, GREEN = 0x78E838;

    static final class Quad {

        final float[] p = new float[12], t = new float[8];
        float nx, ny, nz;
        int colour;
        boolean glow;
    }

    private static SoloMesh[] made;
    private static IIcon[] from;

    @SuppressWarnings("unchecked")
    final List<Quad>[] parts = new List[PARTS];
    final SoloKind kind;
    private int part, colour = LIT;
    private boolean glow;
    // A turn of what comes next, about an axis through a point
    private int axis = -1;
    private double px, py, pz, cos, sin;

    static synchronized SoloMesh of(SoloKind k) {
        if (made == null || from != BlockSoloMachine.skin) { // new textures: every place on them may have moved
            made = new SoloMesh[SoloKind.ALL.length];
            from = BlockSoloMachine.skin;
        }
        SoloMesh m = made[k.ordinal()];
        return m != null ? m : (made[k.ordinal()] = new SoloMesh(k));
    }

    private SoloMesh(SoloKind k) {
        kind = k;
        for (int i = 0; i < PARTS; i++) parts[i] = new ArrayList<>();
        build();
    }

    // ---- brushes --------------------------------------------------------------------------------------------------------

    private void in(int p) {
        part = p;
    }

    private void lit(int c) {
        glow = true;
        colour = c;
    }

    private void solid() {
        glow = false;
        colour = LIT;
    }

    private void turn(int a, double x, double y, double z, double degrees) {
        axis = a;
        px = x;
        py = y;
        pz = z;
        cos = Math.cos(Math.toRadians(degrees));
        sin = Math.sin(Math.toRadians(degrees));
    }

    private void still() {
        axis = -1;
    }

    private static IIcon icon(String name) {
        for (int i = 0; i < BlockSoloMachine.SKIN.length; i++) if (BlockSoloMachine.SKIN[i].equals(name)) return BlockSoloMachine.skin[i];
        throw new IllegalArgumentException(name);
    }

    private IIcon glyph() {
        return BlockSoloMachine.glyph[kind.ordinal()];
    }

    /** One quad: its corners {x, y, z, u, v}, u and v in sixteenths of the texture. */
    private void quad(IIcon i, double... c) {
        Quad q = new Quad();
        for (int n = 0; n < 4; n++) {
            double x = c[n * 5], y = c[n * 5 + 1], z = c[n * 5 + 2];
            if (axis >= 0) {
                double a = x - px, b = y - py, d = z - pz;
                if (axis == X) {
                    y = py + b * cos - d * sin;
                    z = pz + b * sin + d * cos;
                } else if (axis == Y) {
                    x = px + a * cos + d * sin;
                    z = pz - a * sin + d * cos;
                } else {
                    x = px + a * cos - b * sin;
                    y = py + a * sin + b * cos;
                }
            }
            q.p[n * 3] = (float) (x / 16);
            q.p[n * 3 + 1] = (float) (y / 16);
            q.p[n * 3 + 2] = (float) (z / 16);
            q.t[n * 2] = i.getInterpolatedU(Math.max(0.02, Math.min(15.98, c[n * 5 + 3])));
            q.t[n * 2 + 1] = i.getInterpolatedV(Math.max(0.02, Math.min(15.98, c[n * 5 + 4])));
        }
        // Its normal: across its diagonals
        double ax = q.p[6] - q.p[0], ay = q.p[7] - q.p[1], az = q.p[8] - q.p[2], bx = q.p[9] - q.p[3], by = q.p[10] - q.p[4], bz = q.p[11] - q.p[5];
        double nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, l = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-9) return;
        q.nx = (float) (nx / l);
        q.ny = (float) (ny / l);
        q.nz = (float) (nz / l);
        q.colour = colour;
        q.glow = glow;
        parts[part].add(q);
    }

    /** A box. Stone and light run on over its sides by where they are; metal shows its whole texture on each. */
    private void box(String skin, double x0, double y0, double z0, double x1, double y1, double z1) {
        IIcon i = icon(skin);
        boolean fit = !skin.startsWith("hull") && !skin.equals("glow");
        double a0 = fit ? 0 : 16 - x1, a1 = fit ? 16 : 16 - x0, b0 = fit ? 0 : x0, b1 = fit ? 16 : x1, t0 = fit ? 0 : 16 - y1, t1 = fit ? 16 : 16 - y0,
            c0 = fit ? 0 : z0, c1 = fit ? 16 : z1, d0 = fit ? 0 : 16 - z1, d1 = fit ? 16 : 16 - z0;
        quad(i, x1, y1, z0, a0, t0, x1, y0, z0, a0, t1, x0, y0, z0, a1, t1, x0, y1, z0, a1, t0); // north
        quad(i, x0, y1, z1, b0, t0, x0, y0, z1, b0, t1, x1, y0, z1, b1, t1, x1, y1, z1, b1, t0); // south
        quad(i, x0, y1, z0, c0, t0, x0, y0, z0, c0, t1, x0, y0, z1, c1, t1, x0, y1, z1, c1, t0); // west
        quad(i, x1, y1, z1, d0, t0, x1, y0, z1, d0, t1, x1, y0, z0, d1, t1, x1, y1, z0, d1, t0); // east
        quad(i, x0, y1, z0, b0, c0, x0, y1, z1, b0, c1, x1, y1, z1, b1, c1, x1, y1, z0, b1, c0); // top
        quad(i, x0, y0, z1, b0, c1, x0, y0, z0, b0, c0, x1, y0, z0, b1, c0, x1, y0, z1, b1, c1); // bottom
    }

    /** The same on both sides of the middle. */
    private void both(String skin, double x0, double y0, double z0, double x1, double y1, double z1) {
        box(skin, x0, y0, z0, x1, y1, z1);
        box(skin, 16 - x1, y0, z0, 16 - x0, y1, z1);
    }

    private static double[] at(int axis, double cx, double cy, double cz, double along, double r, double t) {
        double c = r * Math.cos(t), s = r * Math.sin(t);
        return axis == X ? new double[] { along, cy + c, cz + s } : axis == Y ? new double[] { cx + s, along, cz + c } : new double[] { cx + c, cy + s, along };
    }

    private void quad(IIcon i, double[] a, double au, double av, double[] b, double bu, double bv, double[] c, double cu, double cv, double[] d, double du, double dv) {
        quad(i, a[0], a[1], a[2], au, av, b[0], b[1], b[2], bu, bv, c[0], c[1], c[2], cu, cv, d[0], d[1], d[2], du, dv);
    }

    /** A tube of n flat sides along an axis, its ends closed; r0 and r1 its corners' distance at each end. */
    private void tube(String skin, int axis, double cx, double cy, double cz, double from, double to, double r0, double r1, int n) {
        ring(skin, axis, cx, cy, cz, from, to, 0, 0, r0, r1, n);
    }

    /** A tube with a hole of radius h0 to h1. */
    private void ring(String skin, int axis, double cx, double cy, double cz, double from, double to, double h0, double h1, double r0, double r1, int n) {
        IIcon i = icon(skin);
        double step = 2 * Math.PI / n;
        for (int k = 0; k < n; k++) {
            double t0 = step * (k - .5), t1 = step * (k + .5), u0 = 16.0 * k / n, u1 = 16.0 * (k + 1) / n;
            double[] a = at(axis, cx, cy, cz, from, r0, t0), b = at(axis, cx, cy, cz, from, r0, t1), c = at(axis, cx, cy, cz, to, r1, t1), d = at(axis, cx, cy, cz, to, r1, t0);
            quad(i, a, u0, 16, b, u1, 16, c, u1, 0, d, u0, 0);
            double[] e = at(axis, cx, cy, cz, from, h0, t0), f = at(axis, cx, cy, cz, from, h0, t1), g = at(axis, cx, cy, cz, to, h1, t1), h = at(axis, cx, cy, cz, to, h1, t0);
            if (h0 > 0) quad(i, h, u0, 0, g, u1, 0, f, u1, 16, e, u0, 16);
            end(i, d, c, g, h, t0, t1, r1, h1);
            end(i, b, a, e, f, t1, t0, r0, h0);
        }
    }

    private void end(IIcon i, double[] a, double[] b, double[] c, double[] d, double t0, double t1, double r, double h) {
        double k = 7.8, q = r <= 0 ? 0 : k * h / r;
        quad(i, a, 8 + k * Math.cos(t0), 8 + k * Math.sin(t0), b, 8 + k * Math.cos(t1), 8 + k * Math.sin(t1), c, 8 + q * Math.cos(t1), 8 + q * Math.sin(t1), d,
            8 + q * Math.cos(t0), 8 + q * Math.sin(t0));
    }

    /** A crystal: two points on a square belt. */
    private void crystal(double x, double y0, double y1, double z, double r) {
        IIcon i = icon("glow");
        int was = colour;
        double m = y0 + (y1 - y0) * .4;
        for (int k = 0; k < 4; k++) {
            double a = Math.PI / 2 * k, b = a + Math.PI / 2;
            colour = k % 2 == 0 ? was : dim(was, .78);
            double[] p = { x + r * Math.sin(a), m, z + r * Math.cos(a) }, q = { x + r * Math.sin(b), m, z + r * Math.cos(b) }, top = { x, y1, z }, low = { x, y0, z };
            quad(i, p, 2, 12, q, 12, 12, top, 7, 1, top, 7, 1);
            colour = dim(colour, .7);
            quad(i, q, 12, 2, p, 2, 2, low, 7, 14, low, 7, 14);
        }
        colour = was;
    }

    private static int dim(int c, double k) {
        return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k);
    }

    /** A picture facing the front, x from x0 (left as you look at it is higher x). */
    private void front(IIcon i, double x0, double y0, double x1, double y1, double z) {
        quad(i, x1, y1, z, 0, 0, x1, y0, z, 0, 16, x0, y0, z, 16, 16, x0, y1, z, 16, 0);
    }

    /** On both its sides, that far in from the block's. */
    private void sides(IIcon i, double z0, double y0, double z1, double y1, double in) {
        quad(i, in, y1, z0, 0, 0, in, y0, z0, 0, 16, in, y0, z1, 16, 16, in, y1, z1, 16, 0);
        quad(i, 16 - in, y1, z1, 0, 0, 16 - in, y0, z1, 0, 16, 16 - in, y0, z0, 16, 16, 16 - in, y1, z0, 16, 0);
    }

    private void gear(String skin, int axis, double cx, double cy, double cz, double from, double to, double r, int teeth, double tooth) {
        tube(skin, axis, cx, cy, cz, from, to, r, r, Math.max(8, teeth));
        double w = r * .3;
        for (int k = 0; k < teeth; k++) {
            turn(axis, cx, cy, cz, 360.0 / teeth * k);
            if (axis == X) box(skin, from, cy + r * .8, cz - w, to, cy + r + tooth, cz + w);
            else if (axis == Y) box(skin, cx - w, from, cz + r * .8, cx + w, to, cz + r + tooth);
            else box(skin, cx - w, cy + r * .8, from, cx + w, cy + r + tooth, to);
        }
        still();
    }

    private void flask(double x, double z, double r, double h, int c) {
        lit(c);
        tube("glow", Y, x, 0, z, 5.4, 5.4 + h * .55, r, r * .95, 8);
        solid();
        tube("steel", Y, x, 0, z, 5.4 + h * .55, 5.4 + h * .75, r * .95, r * .4, 8);
        tube("gold", Y, x, 0, z, 5.4 + h * .75, 5.4 + h, r * .5, r * .5, 8);
        tube("gold", Y, x, 0, z, 5, 5.4, r * 1.1, r * 1.1, 8);
    }

    private void bubbles(int p, int c, double x0, double y, double x1, double z0, double z1) {
        in(p);
        lit(c);
        for (int k = 0; k < 6; k++) {
            double x = x0 + (x1 - x0) * ((k * .37 + .1) % 1), z = z0 + (z1 - z0) * ((k * .61 + .2) % 1), r = .25 + .12 * (k % 3), h = y + (k * .43 % 1) * 1.6;
            box("glow", x - r, h - r, z - r, x + r, h + r, z + r);
        }
        in(BODY);
        solid();
    }

    // ---- frames ---------------------------------------------------------------------------------------------------------

    private void corners(double size, boolean top) {
        double s = size, h = 15.2;
        for (int k = 0; k < (top ? 2 : 1); k++) {
            double y0 = k == 0 ? 0 : h - s, y1 = k == 0 ? s : h;
            both("stud", 0, y0, 0, s, y1, s);
            both("stud", 0, y0, 16 - s, s, y1, 16);
        }
    }

    /** Its sign: what it is, on a brass plate at the bottom of the front, between two vents. */
    private void sign(int vents) {
        solid();
        box("gold", 5, .5, .2, 11, 5.3, 1);
        lit(LIT);
        front(glyph(), 5.7, 1, 10.3, 4.8, .15);
        colour = vents;
        front(icon("vent"), 3.35, 1.3, 4.85, 4.3, .72);
        front(icon("vent"), 11.15, 1.3, 12.65, 4.3, .72);
        solid();
    }

    /** What every one has. open: seen into from the sides too, with rune posts; else a cabinet with a porthole on each side. */
    private void powerFrame(int hue) {
        frame(true, true);
        in(HOT);
        lit(hue);
        tube("glow", Y, 8, 0, 8, 15.7, 15.95, 1.7, 1.4, 8);
        // Cut-in running lights below the door and beside the mechanism.
        both("glow", 3.52, 3.91, .57, 4.67, 4.21, .68);
        both("glow", .53, 6.1, 3.6, .87, 6.65, 11.71);
        in(BOOST);
        lit(0xB66BFF);
        ring("glow", Y, 8, 0, 8, 15.05, 15.53, 4.74, 4.74, 5.05, 5.05, 12);
        for (int i = 0; i < 5; i++) {
            double a = i * 2 * Math.PI / 5;
            lit(i == 0 ? 0xF3D3FF : 0xCA8CFF);
            crystal(8 + Math.cos(a) * 4.94, 14.81, 15.99, 8 + Math.sin(a) * 4.94, .57);
        }
        lit(0xB66BFF);
        both("glow", 3.34, 13.04, .51, 6.5, 13.55, .72);
        both("glow", 4.29, 13.65, .51, 6.5, 14.07, .72);
        in(BODY);
        solid();
    }

    private void frame(boolean open) {
        frame(open, false);
    }

    private void frame(boolean open, boolean power) {
        box("hull", .8, .6, .8, 15.2, 5, 15.2);
        box("hull", .8, 12.6, .8, 15.2, 14.7, 15.2);
        box("hull", .8, 5, 12, 15.2, 12.6, 15.2);
        box("hull_dark", 3, 5, 11.8, 13, 12.6, 12);
        corners(3.3, true);
        sign(LIT);
        both("gold", 6.8, 12.4, .4, 8, 14.95, 2.6); // the middle of the front's lintel
        if (open) {
            both("hull", .8, 5, .8, 3, 12.6, 3);
            both("gold", .3, 4.2, .3, 3.2, 5.7, 3.2);
            both("gold", .3, 4.2, 12.8, 3.2, 5.7, 15.7);
            lit(LIT);
            for (int s = 0; s < 2; s++) front(icon("rune"), s == 0 ? 1.2 : 13.4, 5.8, s == 0 ? 2.6 : 14.8, 11.8, .75);
            sides(icon("rune"), 1.2, 5.8, 2.6, 11.8, .75);
            sides(icon("rune"), 13.1, 5.8, 14.5, 11.8, .75);
            sides(icon("side"), 5, 1, 11, 4.4, .75);
            solid();
            tube("gold", Y, 8, 0, 8, 14.7, 15.7, 3, 2.7, 8);
            if (power) {
                solid();
                tube("hull_dark", Y, 8, 0, 8, 15.7, 15.82, 1.54, 1.3, 8);
            } else {
                lit(VIOLET);
                tube("glow", Y, 8, 0, 8, 15.7, 15.95, 1.7, 1.4, 8);
            }
        } else {
            both("hull", .8, 5, .8, 3, 12.6, 12);
            both("gold", .4, 7.6, .4, 2, 9.6, 1.4);
            for (int s = 0; s < 2; s++) {
                ring("gold", X, 0, 8.4, 8, s == 0 ? 0 : 15.2, s == 0 ? .8 : 16, 2.2, 2.2, 3.5, 3.5, 8);
                lit(LIT);
                tube("swirl", X, 0, 8.4, 8, s == 0 ? .4 : 15.2, s == 0 ? .8 : 15.6, 2.2, 2.2, 8);
                solid();
            }
            lit(LIT);
            sides(icon("rune"), 3.7, 5.2, 4.7, 11.8, .75);
            sides(icon("rune"), 11.3, 5.2, 12.3, 11.8, .75);
            quad(glyph(), 3.4, 14.75, 3.4, 16, 16, 3.4, 14.75, 12.6, 16, 0, 12.6, 14.75, 12.6, 0, 0, 12.6, 14.75, 3.4, 0, 16);
            solid();
            // The window's frame, cut at the corners
            both("steel", 3, 5, .6, 3.5, 12.6, 1);
            box("steel", 3.5, 12.1, .6, 12.5, 12.6, 1);
        }
        // The back: its glyph again
        solid();
        box("gold", 4.6, 4.8, 15.2, 11.4, 11.6, 15.5);
        lit(LIT);
        quad(glyph(), 5.2, 11, 15.55, 0, 0, 5.2, 5.4, 15.55, 0, 16, 10.8, 5.4, 15.55, 16, 16, 10.8, 11, 15.55, 16, 0);
        solid();
    }

    private void rollers(double y, double z0, double z1) {
        for (double z = z0; z <= z1; z += 1.7) tube("steel", X, 0, y, z, 3.4, 12.6, .75, .75, 6);
    }

    /** A roll across the machine at a height, ridged so that it is seen to turn. */
    private void roll(double y, double z) {
        solid();
        tube("steel", X, 0, y, z, 4.1, 11.9, 1.8, 1.8, 10);
        for (int s = 0; s < 2; s++) ring("gold", X, 0, y, z, s == 0 ? 4.1 : 10.9, s == 0 ? 5.1 : 11.9, 1.7, 1.7, 2.1, 2.1, 10);
        for (int k = 0; k < 5; k++) {
            turn(X, 0, y, z, 72 * k);
            box("copper", 5.4, y + 1.6, z - .25, 10.6, y + 2, z + .25);
        }
        still();
    }

    private void culture(double x, double y, double r) {
        lit(0x8CE048);
        tube("glow", Z, x, y, 0, 1.9, 2.4, r, r * .8, 8);
        lit(0xD8FF98);
        tube("glow", Z, x - r * .2, y + r * .2, 0, 1.7, 1.9, r * .45, r * .45, 6);
    }

    private void stalk(int p, double x, double z, double top) {
        in(p);
        lit(0x58B830);
        tube("glow", Y, x, 0, z, 6.2, top, .4, .3, 6);
        for (int k = 0; 7 + 1.5 * k < top; k++) {
            double y = 7 + 1.5 * k;
            int s = k % 2 == 0 ? 1 : -1;
            lit(k % 2 == 0 ? 0xA0F050 : 0x78D038);
            turn(Z, x, y, 0, s * 32);
            box("glow", s > 0 ? x : x - 1.5, y - .22, z - .5, s > 0 ? x + 1.5 : x, y + .22, z + .5);
            still();
        }
        solid();
    }

    /** One cell of honeycomb, its honey glowing hotter while it works. */
    private void comb(double x, double y) {
        in(BODY);
        solid();
        ring("gold", Z, x, y, 0, 2.2, 4.4, 1.5, 1.5, 2.05, 2.05, 6);
        lit(0xD88420);
        tube("glow", Z, x, y, 0, 3, 3.6, 1.55, 1.55, 6);
        in(HOT);
        lit(0xFFD060);
        tube("glow", Z, x, y, 0, 2.6, 3, 1.1, 1.1, 6);
        in(BODY);
        solid();
    }

    private void bee(double x, double y, double z) {
        lit(0xFFD040);
        box("glow", x - .55, y - .3, z - .3, x + .55, y + .3, z + .3);
        lit(0x402010);
        box("glow", x - .12, y - .34, z - .34, x + .16, y + .34, z + .34);
        lit(0xE0F0FF);
        box("glow", x - .3, y + .3, z - .6, x + .2, y + .42, z + .6);
        solid();
    }

    private void panel(double x, double y, double z) {
        solid();
        box("gold", x, y, z, x + 4.1, y + 3.8, z + 1);
        lit(0x5020A0);
        box("glow", x + .5, y + .5, z - .15, x + 3.6, y + 3.3, z);
        lit(0xD8A0FF);
        box("glow", x + 1.2, y + 1.1, z - .3, x + 2.9, y + 2.7, z - .15);
        solid();
    }

    private void wrench(int p, double x) {
        in(p);
        solid();
        box("steel", x - .35, 7.6, 4.6, x + .35, 11.4, 5.2);
        ring("gold", Z, x, 11.5, 0, 4.5, 5.3, .35, .35, .8, .8, 8);
        for (int s = -1; s <= 1; s += 2) {
            turn(Z, x, 7.4, 0, s * 28);
            box("steel", x - .35 + s * .55, 6.2, 4.5, x + .35 + s * .55, 7.8, 5.3);
        }
        still();
    }

    // ---- the machines ---------------------------------------------------------------------------------------------------

    private void build() {
        switch (kind) {
            case EXTRUDER:
                box("hull", .8, .6, .8, 15.2, 5, 15.2);
                box("hull", .8, 5, 12.4, 15.2, 13.4, 15.2);
                both("hull", .8, 5, 9, 3, 11, 12.4);
                corners(3.3, false);
                both("stud", 0, 10.6, 12.7, 3.3, 13.9, 16);
                both("gold", .3, 4.2, .3, 3.2, 5.6, 3.2);
                sign(ORANGE);
                lit(LIT);
                sides(icon("side"), 5, 1, 11, 4.4, .75);
                sides(icon("rune"), 13, 5, 14.4, 10.4, .75);
                quad(glyph(), 5, 12, 15.25, 0, 0, 5, 6, 15.25, 0, 16, 11, 6, 15.25, 16, 16, 11, 12, 15.25, 16, 0);
                lit(VIOLET);
                tube("glow", Z, 8, 8.6, 0, 4.6, 12.4, 2.6, 2.6, 8);
                solid();
                both("gold", 4.6, 5, 5, 6, 6.6, 11.5);
                tube("gold", Z, 8, 8.6, 0, 4, 5.4, 3.5, 3.5, 8);
                tube("gold", Z, 8, 8.6, 0, 11, 12.4, 3.5, 3.5, 8);
                tube("steel", Z, 8, 8.6, 0, 2.2, 4, 3.9, 3.9, 8);
                box("hull_dark", 6.6, 7.2, 2.1, 9.4, 10, 2.3);
                tube("gold", Y, 8, 0, 8.4, 11, 13, 1.6, 2, 4);
                ring("gold", Y, 8, 0, 8.4, 13, 15.9, 1.6, 4, 2.4, 4.8, 4);
                for (int k = 0; k < 5; k++) box("steel", 6 + k * .9 % 3, 13.6 + k % 2 * .5, 6.6 + k * 1.3 % 3, 7.4 + k * .9 % 3, 15 + k % 2 * .5, 8 + k * 1.3 % 3);
                in(MOVER);
                gear("gold", Z, 8, 8.6, 0, 7.6, 8.8, 3.1, 8, .3);
                in(HOT);
                lit(ORANGE);
                box("glow", 7, 7.6, .05, 9, 9.6, 2.4);
                break;
            case REACTOR:
                box("hull", .8, .6, .8, 15.2, 5, 15.2);
                corners(3.3, false);
                sign(VIOLET);
                lit(LIT);
                sides(icon("side"), 5, 1, 11, 4.4, .75);
                quad(glyph(), 5, 5, 15.25, 0, 0, 5, .6, 15.25, 0, 16, 11, .6, 15.25, 16, 16, 11, 5, 15.25, 16, 0);
                solid();
                tube("steel", Y, 8, 0, 8, 5, 5.7, 5.9, 5.9, 8);
                lit(0x8A30D8);
                tube("glow", Y, 8, 0, 8, 5.7, 8.8, 5.1, 5.1, 8);
                lit(0xD890FF);
                tube("glow", Y, 8, 0, 8, 8.8, 9, 5.1, 5.1, 8);
                solid();
                for (int k = 0; k < 4; k++) {
                    turn(Y, 8, 0, 8, 90 * k + 45);
                    box("gold", 7.2, 5.4, 2.1, 8.8, 13, 3.1);
                }
                still();
                tube("steel", Y, 8, 0, 8, 12, 13.6, 5.9, 4.8, 8);
                tube("gold", Y, 8, 0, 8, 13.6, 15.4, 2.6, 2.6, 8);
                lit(VIOLET);
                tube("glow", Y, 8, 0, 8, 15.4, 15.9, 1.7, 1.4, 8);
                for (int s = 0; s < 2; s++) tube("glow", Y, s == 0 ? 1.4 : 14.6, 0, 8, 5, 13.4, .9, .9, 6);
                both("glow", 1.4, 13.2, 7.3, 5, 14.6, 8.7);
                solid();
                for (int s = 0; s < 2; s++) for (int e = 0; e < 3; e++)
                    tube("gold", Y, s == 0 ? 1.4 : 14.6, 0, 8, 5 + 4 * e, 6 + 4 * e, 1.35, 1.35, 6);
                bubbles(MOVER, 0xE4A8FF, 5, 9.4, 11, 4.6, 11);
                break;
            case BENDER:
                frame(true);
                for (int s = 0; s < 2; s++) tube("steel", Z, s == 0 ? 4.9 : 11.1, 5.6, 0, 3.4, 9.6, 1.7, 1.7, 8);
                box("steel", 6.4, 5, 3.8, 9.6, 5.9, 9.2);
                in(MOVER);
                box("steel", 4.9, 10.4, 3.6, 11.1, 12.4, 9.4);
                box("steel", 6.4, 9.4, 4, 9.6, 10.4, 9);
                both("gold", 5.4, 10.8, 3.4, 6.4, 13.2, 9.6);
                in(HOT);
                lit(ORANGE);
                for (int k = -2; k <= 2; k++) {
                    turn(Z, 8 + k * 1.75, 6.9 + k * k * .42, 0, k * 22);
                    box("glow", 7 + k * 1.75, 6.5 + k * k * .42, 4.2, 9 + k * 1.75, 7.3 + k * k * .42, 8.8);
                }
                break;
            case LATHE:
                frame(true);
                tube("gold", X, 0, 8.8, 6.4, 10.8, 13, 1.9, 1.9, 8);
                box("steel", 7.4, 5, 2.8, 10.4, 6.4, 5.4);
                box("gold", 8.2, 6.4, 3.4, 9.6, 7.6, 5);
                ring("gold", X, 0, 6.6, 6, 0, .7, 2, 2, 2.9, 2.9, 10);
                box("gold", 0, 6.2, 3.4, .6, 7, 8.6);
                box("gold", 0, 4, 5.6, .6, 9.2, 6.4);
                in(MOVER);
                tube("steel", X, 0, 8.8, 6.4, 3, 5, 2.9, 2.9, 10);
                tube("steel", X, 0, 8.8, 6.4, 5, 6.2, 2, 2, 8);
                box("gold", 4.8, 10, 5.8, 5.6, 11.8, 7);
                box("gold", 4.8, 5.8, 5.8, 5.6, 7.6, 7);
                tube("steel", X, 0, 8.8, 6.4, 6.2, 10.8, .9, .9, 6);
                in(HOT);
                lit(ORANGE);
                for (int k = 0; k < 6; k++) box("glow", 8 + k * .5, 7.6 + k * .7 % 1.9, 3.2 + k * .8 % 2, 8.25 + k * .5, 7.9 + k * .7 % 1.9, 3.5 + k * .8 % 2);
                break;
            case WIREMILL:
                frame(true);
                both("gold", 3.2, 6, 5.6, 4.4, 12.4, 7.4);
                tube("steel", Y, 8, 0, 3, 5, 5.5, 2.5, 2.5, 8);
                tube("copper", Y, 8, 0, 3, 5.5, 7, 1.8, 1.8, 8);
                tube("steel", Y, 8, 0, 3, 7, 7.5, 2.5, 2.5, 8);
                in(MOVER);
                tube("steel", Z, 5.6, 10, 0, 4.4, 9, 2.3, 2.3, 10);
                box("gold", 5, 9.4, 4, 6.2, 10.6, 9.4);
                in(MOVER2);
                tube("steel", Z, 10.4, 10, 0, 4.4, 9, 2.3, 2.3, 10);
                box("gold", 9.8, 9.4, 4, 11, 10.6, 9.4);
                in(HOT);
                lit(0xFFC040);
                box("glow", 7.8, 9.6, 3.2, 8.2, 10, 9);
                box("glow", 7.8, 7.4, 3, 8.2, 10, 3.4);
                break;
            case CUTTER:
                frame(true);
                box("hull", 4.4, 5, 2.4, 11.6, 5.7, 11);
                both("steel", 4.2, 5, 2.2, 5, 6.4, 11);
                colour = 0xE8E0F0;
                box("steel", 5.4, 5.7, 2.6, 10.6, 6.9, 5.6);
                solid();
                in(MOVER);
                lit(CYAN);
                gear("glow", Z, 8, 9, 0, 6.8, 7.2, 2.7, 12, .7);
                solid();
                tube("gold", Z, 8, 9, 0, 6.3, 7.7, 1, 1, 8);
                in(HOT);
                lit(0xB8F4FF);
                for (int k = 0; k < 7; k++) box("glow", 4.4 + k * 1.1, 7.2 + k * 1.7 % 3.6, 4.4 + k % 3 * .7, 4.8 + k * 1.1, 7.6 + k * 1.7 % 3.6, 4.8 + k % 3 * .7);
                break;
            case PRESS:
                frame(true);
                for (int s = 0; s < 4; s++) {
                    double x = s % 2 == 0 ? 4.2 : 11.8, z = s < 2 ? 3.8 : 10;
                    tube("steel", Y, x, 0, z, 5, 12.6, .7, .7, 6);
                    tube("gold", Y, x, 0, z, 5, 6, 1.1, 1.1, 6);
                    tube("gold", Y, x, 0, z, 11.4, 12.6, 1.1, 1.1, 6);
                }
                box("steel", 5.2, 5, 4, 10.8, 6.2, 9.8);
                in(MOVER);
                tube("steel", Y, 8, 0, 7, 11, 13.6, 1.2, 1.2, 8);
                box("steel", 4.9, 9.8, 3.8, 11.1, 11.1, 10);
                in(HOT);
                lit(ORANGE);
                box("glow", 6.2, 6.2, 5, 9.8, 7.4, 8.8);
                break;
            case THERMAL:
                frame(true);
                tube("steel", Y, 8, 0, 7, 5, 6, 2.4, 1.8, 8);
                tube("steel", Y, 8, 0, 7, 11.6, 12.6, 1.4, 1.8, 8);
                lit(0xFF6818);
                box("glow", 3.2, 5, 11.4, 12.8, 5.6, 11.8);
                solid();
                in(MOVER);
                tube("steel", Y, 8, 0, 7, 6, 11.6, .8, .8, 6);
                lit(0xFF7418);
                tube("glow", Y, 8, 0, 7, 8, 9.3, 4.2, 4.2, 12);
                lit(0xFFC050);
                for (int k = 0; k < 4; k++) {
                    turn(Y, 8, 0, 7, 90 * k);
                    box("glow", 7.6, 9.3, 7.8, 8.4, 9.6, 10.9);
                }
                still();
                solid();
                tube("gold", Y, 8, 0, 7, 9.3, 10, 1.4, 1.2, 8);
                break;
            case MAGNET:
                frame(true);
                for (int s = 0; s < 2; s++) {
                    double x = s == 0 ? 5.4 : 10.6;
                    tube("steel", Y, x, 0, 5.8, 5, 6.2, 2.4, 2.4, 8);
                    tube("steel", Y, x, 0, 5.8, 11.2, 12.6, 2.4, 2.4, 8);
                    lit(s == 0 ? 0x1C4C90 : 0x502088);
                    tube("glow", Y, x, 0, 5.8, 6.2, 11.2, 1.5, 1.5, 8);
                    solid();
                }
                box("gold", 7.6, 5, 2.8, 8.4, 12.6, 3.6);
                for (int s = 0; s < 2; s++) {
                    in(s == 0 ? MOVER : MOVER2);
                    lit(s == 0 ? CYAN : 0xD48CFF);
                    for (int k = 0; k < 3; k++) tube("glow", Y, s == 0 ? 5.4 : 10.6, 0, 5.8, 6.9 + 1.4 * k, 7.6 + 1.4 * k, 1.95, 1.95, 8);
                }
                break;
            case POLARIZER:
                frame(true);
                lit(VIOLET);
                ring("glow", Z, 8, 8.8, 0, 3.2, 4.4, 2.7, 2.7, 3.5, 3.5, 12);
                solid();
                box("gold", 7.2, 11.6, 2.9, 8.8, 12.8, 4.7);
                box("gold", 7.2, 5, 2.9, 8.8, 6.2, 4.7);
                both("gold", 3.2, 8, 2.9, 5.2, 9.6, 4.7);
                in(MOVER);
                lit(0xC890FF);
                crystal(8, 6.8, 10.9, 4.6, 1.2);
                break;
            case ARC:
                frame(true);
                rollers(5.3, 2.6, 10.6);
                both("gold", 3, 9, 4, 5, 12.6, 9);
                in(MOVER);
                lit(0xD078FF);
                box("glow", 7.6, 6.4, 4.4, 8.4, 12.6, 8);
                for (int k = 0; k < 5; k++) box("glow", 7.7, 6.6 + k * 1.2, 3.7, 8.3, 7.2 + k * 1.2, 4.4);
                solid();
                box("gold", 6.8, 11.4, 3.8, 9.2, 12.8, 8.6);
                in(HOT);
                lit(0xF0C8FF);
                for (int k = 0; k < 8; k++) box("glow", 5 + k * .8, 6.2 + k * 1.3 % 2.4, 3 + k * 1.9 % 5, 5.3 + k * .8, 6.5 + k * 1.3 % 2.4, 3.3 + k * 1.9 % 5);
                break;
            case RECYCLER:
                frame(false);
                lit(0x2C6E14);
                box("glow", 3.2, 5, 9.6, 12.8, 12.4, 11.8);
                lit(0x9CF050);
                ring("glow", Z, 8, 8.7, 0, 8.8, 9.6, 3, 3, 3.6, 3.6, 12);
                in(MOVER);
                lit(LIT);
                front(glyph(), 5.4, 6.1, 10.6, 11.3, 6.6);
                quad(glyph(), 5.4, 11.3, 6.7, 0, 0, 5.4, 6.1, 6.7, 0, 16, 10.6, 6.1, 6.7, 16, 16, 10.6, 11.3, 6.7, 16, 0);
                break;
            case ASSEMBLER:
                frame(false);
                box("gold", 5, 5, 3.4, 11, 5.6, 9.4);
                tube("gold", Y, 8, 0, 6.4, 11.2, 12.6, 1.8, 2.4, 8);
                in(MOVER);
                gear("gold", Y, 8, 0, 6.4, 8.2, 9.3, 1.9, 8, .7);
                in(HOT);
                lit(0xD890FF);
                ring("glow", Y, 8, 0, 6.4, 6.2, 6.5, 2.5, 2.5, 3.1, 3.1, 12);
                box("glow", 7.8, 9.3, 6.2, 8.2, 11.2, 6.6);
                break;
            case CIRCUIT:
                frame(false);
                both("gold", 6, 5, 2.4, 7, 6, 9);
                turn(X, 0, 6.4, 6, -12);
                box("board", 3.7, 6, 2.2, 12.3, 6.6, 9.8);
                still();
                in(MOVER);
                for (int k = 0; k < 3; k++) {
                    box("gold", 4.6 + 2.7 * k, 9.8, 5.2, 6 + 2.7 * k, 11, 6.8);
                    box("steel", 5 + 2.7 * k, 11, 5.6, 5.6 + 2.7 * k, 12.6, 6.4);
                }
                in(HOT);
                lit(0xE0A0FF);
                for (int k = 0; k < 3; k++) box("glow", 5.15 + 2.7 * k, 6.6, 5.8, 5.45 + 2.7 * k, 9.8, 6.2);
                break;
            case ENGRAVER:
                frame(false);
                box("steel", 4.6, 5, 2.6, 11.4, 5.8, 9.6);
                lit(LIT);
                quad(glyph(), 5.2, 5.85, 3.2, 0, 0, 5.2, 5.85, 9, 0, 16, 10.8, 5.85, 9, 16, 16, 10.8, 5.85, 3.2, 16, 0);
                solid();
                both("steel", 3.6, 5, 5.4, 4.4, 12.4, 6.6);
                in(MOVER);
                tube("gold", Y, 8, 0, 6, 10.8, 12.5, 1.9, 1.9, 8);
                tube("steel", Y, 8, 0, 6, 9.4, 10.8, 1, 1.2, 8);
                in(HOT);
                lit(0xF4C0FF);
                box("glow", 7.75, 5.9, 5.75, 8.25, 9.4, 6.25);
                box("glow", 7.2, 5.9, 5.2, 8.8, 6.1, 6.8);
                break;
            case CANNER:
                frame(false);
                for (int s = 0; s < 2; s++) {
                    double x = s == 0 ? 4.2 : 11.8;
                    lit(VIOLET);
                    tube("glow", Y, x, 0, 4, 6, 11.6, .7, .7, 6);
                    solid();
                    tube("gold", Y, x, 0, 4, 5, 6, 1, 1, 6);
                    tube("gold", Y, x, 0, 4, 11.6, 12.6, 1, 1, 6);
                }
                box("steel", 5.6, 5, 3.6, 10.4, 5.5, 8.4);
                lit(0xC060FF);
                tube("glow", Y, 8, 0, 6, 5.5, 7.4, 1.9, 1.9, 8);
                solid();
                tube("steel", Y, 8, 0, 6, 7.4, 8.4, 1.9, .9, 8);
                tube("gold", Y, 8, 0, 6, 8.4, 9.2, .9, .9, 8);
                in(MOVER);
                tube("steel", Y, 8, 0, 6, 10.8, 12.5, 2.4, 2.4, 8);
                tube("gold", Y, 8, 0, 6, 10, 10.8, .8, .8, 6);
                break;
            case PACKAGER:
            case UNPACKAGER:
                frame(false);
                rollers(5.4, 2.4, 10.4);
                if (kind == SoloKind.PACKAGER) {
                    box("parcel", 5.4, 6.2, 3.4, 10.6, 9.4, 8.8);
                    for (int s = 0; s < 2; s++) {
                        in(s == 0 ? MOVER : MOVER2);
                        double x = s == 0 ? 3.4 : 11.2;
                        box("steel", x, 8, 5.2, x + 1.4, 11.4, 7);
                        box("gold", x - (s == 0 ? 0 : 1), 11.2, 5, x + (s == 0 ? 2.4 : 1.4), 12.4, 7.2);
                    }
                } else {
                    box("parcel", 5, 6.2, 3.2, 11, 6.7, 9);
                    both("parcel", 5, 6.7, 3.2, 5.5, 8.8, 9);
                    box("parcel", 5.5, 6.7, 8.5, 10.5, 8.8, 9);
                    box("parcel", 5.5, 6.7, 3.2, 10.5, 8.8, 3.7);
                    turn(X, 0, 8.8, 9, 62);
                    box("parcel", 5, 8.8, 3.6, 11, 9.2, 9);
                    still();
                    in(MOVER);
                    lit(0xC890FF);
                    crystal(8, 7.6, 11.4, 6, 1.1);
                }
                break;
            case AUTOCLAVE:
                frame(false);
                box("steel", 4.6, 5, 3, 11.4, 5.7, 9.4);
                lit(CYAN);
                crystal(8, 5.4, 11.4, 6.2, 1.3);
                crystal(6.3, 5.4, 9, 5.4, .8);
                crystal(9.7, 5.4, 9.4, 5.6, .9);
                crystal(8.8, 5.4, 8, 4.2, .7);
                in(MOVER);
                lit(0xA8F4FF);
                ring("glow", Y, 8, 0, 6.2, 7, 7.25, 3, 3, 3.4, 3.4, 12);
                in(MOVER2);
                ring("glow", Y, 8, 0, 6.2, 10.4, 10.65, 2.6, 2.6, 3, 3, 12);
                break;
            case FURNACE:
                frame(false);
                box("hull", 3, 10.6, 1.2, 13, 12.6, 4);
                both("gold", 3.4, 5, .5, 4.4, 10.8, 1.4);
                box("gold", 4.4, 9.8, .5, 11.6, 10.8, 1.4);
                for (int k = 0; k < 4; k++) box("steel", 5 + k * 1.75, 5, 1.8, 5.6 + k * 1.75, 6.4, 2.4);
                box("steel", 4.4, 6, 1.7, 11.6, 6.5, 2.5);
                lit(0x702008);
                box("glow", 4.4, 5, 4, 11.6, 5.6, 11);
                in(HOT);
                lit(LIT);
                front(icon("fire"), 3.6, 5.2, 12.4, 12.2, 4.6);
                front(icon("fire"), 4.4, 5.2, 11.6, 10, 3);
                break;
            case MACERATOR:
                frame(false);
                box("steel", 4, 5, 4, 12, 5.6, 9);
                in(MOVER);
                gear("steel", Z, 5.9, 8.8, 0, 3.4, 8.6, 1.6, 8, .7);
                box("gold", 5.4, 8.3, 3, 6.4, 9.3, 9);
                in(MOVER2);
                gear("steel", Z, 10.1, 8.8, 0, 3.4, 8.6, 1.6, 8, .7);
                box("gold", 9.6, 8.3, 3, 10.6, 9.3, 9);
                in(HOT);
                lit(VIOLET);
                for (int k = 0; k < 5; k++) box("glow", 6.4 + k * .7, 5.6 + k * .9 % 1.6, 4.2 + k * 1.1 % 3, 6.8 + k * .7, 6 + k * .9 % 1.6, 4.6 + k * 1.1 % 3);
                break;
            case COMPRESSOR:
                frame(false);
                in(MOVER);
                tube("gold", Y, 8, 0, 6, 11.6, 13, 1.6, 1.6, 8);
                box("steel", 5, 10, 3.2, 11, 11.6, 8.8);
                in(MOVER2);
                tube("gold", Y, 8, 0, 6, 4.8, 6, 1.6, 1.6, 8);
                box("steel", 5, 6, 3.2, 11, 7.4, 8.8);
                in(HOT);
                lit(0xD898FF);
                box("glow", 6.8, 7.6, 4.8, 9.2, 9.8, 7.2);
                break;
            case EXTRACTOR:
                frame(false);
                lit(0xA050F0);
                box("glow", 3.6, 5.6, 3.6, 7, 10.6, 8.4);
                solid();
                box("gold", 3.4, 5, 3.4, 7.2, 5.6, 8.6);
                box("gold", 3.4, 10.6, 3.4, 7.2, 11.4, 8.6);
                box("steel", 7.2, 10.8, 5.4, 10.8, 11.4, 6.6);
                tube("steel", Y, 10.2, 0, 6, 10, 11.4, .9, .9, 6);
                lit(0x2070D0);
                tube("glow", Y, 10.2, 0, 6, 5, 5.5, 2.4, 2.4, 8);
                in(MOVER);
                lit(0x58C8FF);
                tube("glow", Y, 10.2, 0, 6, 6.8, 8, .9, 1.3, 6);
                tube("glow", Y, 10.2, 0, 6, 8, 9.8, 1.3, .1, 6);
                break;
            case MIXER:
                frame(false);
                ring("steel", Y, 8, 0, 6.4, 5, 8, 3.6, 3.9, 4.3, 4.5, 10);
                lit(0xA848F0);
                tube("glow", Y, 8, 0, 6.4, 5.2, 7.3, 3.7, 3.7, 10);
                in(MOVER);
                solid();
                tube("gold", Y, 8, 0, 6.4, 7, 12.5, .5, .5, 6);
                box("steel", 5, 7.2, 6, 11, 8.6, 6.8);
                box("steel", 7.6, 7.2, 3.4, 8.4, 8.6, 9.4);
                break;
            case ALLOY:
                frame(false);
                box("steel", 4.4, 5, 3, 11.6, 5.6, 9);
                box("gold", 5.4, 5.6, 4, 10.6, 7, 8);
                in(MOVER);
                tube("steel", Y, 8, 0, 6.4, 9.6, 11.8, 1.5, 2.4, 8);
                tube("gold", Y, 8, 0, 6.4, 11.4, 11.9, 2.6, 2.6, 8);
                in(HOT);
                lit(ORANGE);
                box("glow", 7.6, 7, 5.6, 8.4, 9.6, 6.4);
                box("glow", 5.8, 7, 4.4, 10.2, 7.2, 7.6);
                break;
            case BATH:
                frame(false);
                lit(0x2C88E8);
                box("glow", 3.1, 5, 1.6, 12.9, 8, 11.7);
                lit(0x98DCFF);
                box("glow", 3.1, 8, 1.6, 12.9, 8.2, 11.7);
                in(MOVER);
                solid();
                box("steel", 5.4, 7.6, 4, 10.6, 9.4, 8.6);
                both("gold", 5.6, 9.4, 6, 6.2, 12.4, 6.6);
                break;
            case DISTILLERY:
                frame(false);
                flask(5.6, 5.4, 1.9, 5.4, 0xB850FF);
                flask(10.4, 5.4, 1.5, 4.2, 0xE090FF);
                box("gold", 5.1, 10.6, 4.9, 10.9, 11.6, 5.9);
                box("gold", 9.9, 9.6, 4.9, 10.9, 10.6, 5.9);
                bubbles(MOVER, 0xF0C0FF, 4.6, 6, 6.6, 3.4, 3.6);
                break;
            case STEAM_TURBINE: {
                powerFrame(0x85EAF4);
                tube("hull_dark", Z, 8, 8.8, 0, 3.2, 11.9, 3.4, 3.6, 12);
                for (double z : new double[] { 3.4, 6.6, 10.2 }) ring("copper", Z, 8, 8.8, 0, z, z + .74, 3.31, 3.31, 3.72, 3.72, 12);
                ring("gold", Z, 8, 8.8, 0, 1.45, 3.2, 3.05, 3.05, 3.68, 3.68, 16);
                in(MOVER);
                for (int i = 0; i < 5; i++) for (int b = 0; b < 3; b++) {
                    double a = i * 2 * Math.PI / 5 + .23 * b;
                    double r = 1.11 + .65 * b;
                    tube(b == 2 ? "gold" : "steel", Z, 8 + r * Math.cos(a), 8.8 + r * Math.sin(a), 0, 1.33 + .14 * b, 2.66 - .09 * b, .46 + .06 * b, .62, 6);
                }
                tube("gold", Z, 8, 8.8, 0, .62, 3.2, .86, 1.16, 8);
                in(HOT);
                lit(0x69EAFB);
                ring("glow", Z, 8, 8.8, 0, 2.8, 3.1, 1.23, 1.23, 2.95, 2.95, 16);
                tube("glow", Z, 8, 8.8, 0, .36, .62, .54, .62, 8);
                break;
            }
            case COMBUSTION: {
                powerFrame(0xFFA344);
                for (int i = 0; i < 2; i++) {
                    double x = 5.6 + i * 4.8;
                    tube("copper", Y, x, 0, 6, 5, 6.4, 2.18, 1.83, 8);
                    tube("steel", Y, x, 0, 6, 10.4, 12.6, 1.81, 2.03, 8);
                    in(i == 0 ? MOVER : MOVER2);
                    tube("gold", Y, x, 0, 6, 7.5, 8.45, 1.52, 1.8, 8);
                    tube("steel", Y, x, 0, 6, 8.45, 11.6, .71, .71, 8);
                    in(HOT);
                    lit(0xFF822D);
                    tube("glow", Y, x, 0, 6, 6.42, 7.84, 1.87, 1.29, 8);
                    in(BODY);
                    solid();
                }
                tube("hull_dark", X, 0, 8.8, 9.8, 2.3, 13.7, 1.82, 1.82, 10);
                break;
            }
            case GAS_TURBINE: {
                powerFrame(0x88FFD1);
                tube("steel", Y, 8, 0, 7.4, 5, 12.6, 1.06, 1.06, 12);
                for (int i = 0; i < 3; i++) {
                    double a = 5.6 + i * 2.62;
                    in(i == 1 ? MOVER2 : MOVER);
                    tube("copper", Y, 8, 0, 7.4, a, a + 1.03, 2.72, 3.29, 8);
                    for (int n = 0; n < 5; n++) {
                        double b = n * 2 * Math.PI / 5;
                        tube("gold", Y, 8 + Math.cos(b) * 3.45, 0, 7.4 + Math.sin(b) * 3.45, a, a + 1.1, .47, .64, 6);
                    }
                    in(HOT);
                    lit(0x71FFD6);
                    tube("glow", Y, 8, 0, 7.4, a + 1.13, a + 1.51, 2.25, 1.78, 10);
                    solid();
                }
                break;
            }
            case SEMIFLUID: {
                powerFrame(0xF3976A);
                tube("copper", Y, 8, 0, 7.3, 5, 7.3, 3.36, 2.66, 10);
                tube("hull_dark", Y, 8, 0, 7.3, 7.3, 9.4, 2.74, 2.74, 10);
                tube("gold", Y, 8, 0, 7.3, 9.4, 10, 3, 3.46, 10);
                tube("copper", Y, 8, 0, 7.3, 11.48, 12.61, 1.1, 2.5, 8);
                both("gold", 3.62, 5, 6.92, 4.33, 12.6, 7.75);
                in(MOVER);
                tube("gold", Z, 8, 8.22, 0, 1.4, 5, 1.26, .78, 8);
                box("steel", 7.68, 7.95, 1.01, 8.32, 9.21, 1.36);
                in(HOT);
                lit(0xFF853D);
                tube("glow", Y, 8, 0, 7.3, 10, 11.48, .47, .21, 8);
                ring("glow", Y, 8, 0, 7.3, 8, 8.58, 2.75, 2.75, 2.85, 2.85, 10);
                break;
            }
            case TRANSFORMER: {
                powerFrame(0xD094FF);
                for (int i = 0; i < 2; i++) {
                    double x = 5.33 + i * 5.34;
                    tube("steel", Y, x, 0, 7, 5, 12.6, 1.06, 1.06, 8);
                    for (int b = 0; b < 3 + i * 2; b++) {
                        double y = 5.53 + b * (i == 0 ? 2.54 : 1.44);
                        ring(i == 0 ? "copper" : "gold", Y, x, 0, 7, y, y + .87, 1, 1, 2.15, 2.15, 10);
                    }
                }
                in(MOVER);
                crystal(8, 7, 10.4, 3.2, 1.16);
                in(HOT);
                lit(0xB389FF);
                both("glow", 4.85, 6.2, 4.44, 5.64, 11.25, 4.8);
                break;
            }
            case ACCUMULATOR: {
                powerFrame(0x69CAFF);
                for (int n = 0; n < 3; n++) {
                    double x = 4.63 + n * 3.37;
                    tube("gold", Y, x, 0, 7, 5, 6.55, 1.63, 1.34, 8);
                    tube("gold", Y, x, 0, 7, 11, 12.6, 1.34, 1.63, 8);
                    tube("hull_dark", Y, x, 0, 7, 6.55, 11, 1.17, 1.17, 8);
                    in(n == 1 ? MOVER2 : MOVER);
                    ring("steel", Y, x, 0, 7, 8.26, 9.1, 1.2, 1.2, 1.53, 1.53, 10);
                    in(HOT);
                    lit(n == 1 ? 0xC59AFF : 0x60DAFF);
                    box("glow", x - .39, 6.75, 5.79, x + .39, 10.85, 5.91);
                    solid();
                    in(BODY);
                }
                break;
            }
            case POLLUTION_DETECTOR: {
                powerFrame(0x92E397);
                tube("steel", Y, 8, 0, 7.8, 5, 8.5, 2.75, 1.02, 10);
                tube("gold", Z, 8, 8.8, 0, 2.15, 8.2, 3.45, 2.22, 16);
                tube("hull_dark", Z, 8, 8.8, 0, 1.97, 2.15, 2.89, 2.89, 16);
                for (int i = -2; i <= 2; i++) {
                    double x = 8 + Math.sin(.66 * i) * 2.38, y = 8.8 + Math.cos(.66 * i) * 2.38;
                    tube("stud", Z, x, y, 0, 1.65, 1.97, .29, .29, 6);
                }
                in(MOVER);
                box("copper", 7.81, 8.48, 1.27, 8.19, 10.78, 1.67);
                in(HOT);
                lit(0x7FF599);
                tube("glow", Z, 8, 8.8, 0, .77, 1.23, .61, .54, 8);
                break;
            }
            case SCRUBBER: {
                powerFrame(0xB9F985);
                box("hull_dark", 3.6, 5, 6, 12.4, 12.6, 10.9);
                for (int n = 0; n < 5; n++) {
                    double y = 5.3 + n * 1.48;
                    box("copper", 3.85, y, 3.22, 12.15, y + .62, 6);
                    in(HOT);
                    lit(0x94ED92);
                    box("glow", 4.18, y + .67, 4.12, 11.82, y + 1.04, 4.54);
                    solid();
                    in(BODY);
                }
                in(MOVER);
                box("gold", 3.45, 8.45, 1.91, 12.55, 9.15, 3.11);
                in(MOVER2);
                tube("steel", Z, 8, 8.8, 0, 1.32, 1.89, 1.44, 1.24, 8);
                crystal(8, 7.73, 9.87, 1.05, .68);
                break;
            }
            case DEHYDRATOR: {
                powerFrame(0xFFAC64);
                tube("copper", Y, 8, 0, 7, 5, 6.1, 3.92, 3.47, 12);
                tube("steel", Y, 8, 0, 7, 6.1, 12.6, .67, .67, 8);
                for (int i = 0; i < 3; i++) {
                    double y = 6.5 + i * 1.82;
                    in(i == 1 ? MOVER2 : MOVER);
                    tube("gold", Y, 8, 0, 7, y, y + .49, 3.36, 3.84, 8);
                    for (int j = 0; j < 4; j++) {
                        double a = j * Math.PI * .5;
                        tube("copper", Y, 8 + Math.cos(a) * 2.31, 0, 7 + Math.sin(a) * 2.31, y + .49, y + 1.22, .7, .41, 6);
                    }
                    in(HOT);
                    lit(0xFF9D35);
                    ring("glow", Y, 8, 0, 7, y - .32, y - .05, 1.82, 1.82, 3.17, 3.17, 12);
                    solid();
                }
                in(BODY);
                tube("hull_dark", Y, 8, 0, 7, 11.5, 12.59, 2.11, 3.4, 12);
                both("copper", 3.46, 5.1, 5.33, 4.03, 12.58, 6.18);
                in(HOT);
                lit(0x8FEFFF);
                both("glow", 3.57, 6.32, 5.03, 3.98, 11.38, 5.32);
                break;
            }
            case PROSPECTOR: {
                powerFrame(0x79DDFF);
                tube("hull_dark", Y, 8, 0, 7, 5, 5.28, 3.8, 3.48, 12);
                ring("gold", Y, 8, 0, 7, 5.28, 5.64, 1.52, 1.52, 3.52, 3.25, 12);
                tube("copper", Y, 8, 0, 7, 11.46, 12.6, 2.6, 3.46, 12);
                both("steel", 3.42, 5.1, 5.22, 4.24, 12.54, 6.72);
                in(MOVER);
                tube("steel", Y, 8, 0, 7, 5.38, 9.44, .14, 1.66, 8);
                tube("gold", Y, 8, 0, 7, 9.44, 10.2, 1.68, 2.81, 8);
                tube("steel", Y, 8, 0, 7, 10.2, 11.45, 2.53, 2.53, 8);
                for (int i=0; i<24; i++) {
                    double a = i * Math.PI / 6;
                    double y = 5.81 + .165 * i, r = .22 + .087 * i;
                    tube(i < 11 ? "gold" : "copper", Y, 8 + r*Math.cos(a), 0, 7 + r*Math.sin(a), y, y+.43, .22+.017*i, .27+.019*i, 6);
                }
                in(MOVER2);
                for (int j=0; j<4; j++) {
                    double a = j * Math.PI * .5;
                    tube("gold", Y, 8+Math.cos(a)*2.57, 0, 7+Math.sin(a)*2.57, 10.27, 11.36, .53, .53, 6);
                }
                in(HOT);
                lit(0x74DBFF);
                both("glow", 3.48, 6.12, 5.07, 4.18, 11.57, 5.22);
                ring("glow", Y, 8, 0, 7, 5.66, 6, 1.43, 1.43, 2.58, 2.84, 12);
                ring("glow", Y, 8, 0, 7, 10.19, 10.46, 2.55, 2.55, 2.87, 2.87, 12);
                break;
            }
            case CROP_MANAGER: {
                powerFrame(0x70F8AB);
                tube("copper", Y, 8, 0, 7, 5, 5.54, 3.88, 3.32, 12);
                tube("timber", Y, 8, 0, 7, 5.54, 7.68, 2.74, 3.59, 10);
                ring("gold", Y, 8, 0, 7, 7.56, 8.02, 2.71, 2.71, 3.72, 3.72, 10);
                tube("hull_dark", Y, 8, 0, 7, 7.68, 7.87, 2.73, 2.71, 10);
                tube("gold", Y, 8, 0, 7, 7.88, 10.63, .42, .31, 8);
                for (int i = 0; i < 4; i++) {
                    double a = i * Math.PI * .5 + .37;
                    for (int j = 0; j < 3; j++) {
                        double r = .62 + .83 * j, y = 8.18 + i * .37 + .36 * j;
                        double x = 8 + Math.cos(a) * r, z = 7 + Math.sin(a) * r;
                        tube("copper", Y, x, 0, z, y, y + .57, .61, .74, 6);
                        in(HOT);
                        lit(0x7ADF66);
                        tube("glow", Y, x, 0, z, y + .58, y + .82, .76, .54, 6);
                        solid();
                        in(BODY);
                    }
                }
                tube("lens", Y, 8, 0, 7, 10.63, 11.54, .49, .82, 8);
                tube("lens", Y, 8, 0, 7, 11.54, 12.4, .82, .06, 8);
                in(MOVER);
                ring("gold", Y, 8, 0, 7, 11.76, 12.23, 2.92, 2.92, 3.43, 3.43, 12);
                for (int j = 0; j < 3; j++) {
                    double a = j * Math.PI * 2 / 3;
                    double x = 8 + 3.21 * Math.cos(a), z = 7 + 3.21 * Math.sin(a);
                    tube("steel", Y, x, 0, z, 10.83, 11.75, .22, .52, 6);
                    tube("lens", Y, x, 0, z, 10.20, 10.82, .08, .26, 6);
                }
                in(HOT);
                lit(0x69F391);
                ring("glow", Y, 8, 0, 7, 5.99, 6.32, 3.08, 3.19, 3.19, 3.33, 10);
                break;
            }
            case SOLAR_BOILER: {
                powerFrame(0xFFC15C);
                tube("copper", Y, 8,0,7, 5,5.71, 3.38,2.6,12);
                tube("gold", Y, 8,0,7, 5.71,6.1, 2.73,2.73,12);
                tube("lens", Y, 8,0,7, 6.1,10.13, 1.87,1.87,12);
                tube("gold", Y, 8,0,7, 10.13,10.6, 2.7,2.7,12);
                tube("copper", Y, 8,0,7, 10.6,12.6, 2.6,1.23,12);
                in(MOVER);
                for (int i=0; i<6; i++) {
                    double a=i*Math.PI/3, x=8+3.19*Math.cos(a), z=7+3.19*Math.sin(a);
                    tube("gold",Y,x,0,z,6.37,9.87,.22,.22,6);
                    tube("copper",Y,x,0,z,7.4,8.85,.52,.52,8);
                }
                in(HOT);
                lit(0xFFB333);
                ring("glow", Y, 8,0,7, 6.23,6.56, 1.89,1.89,2.11,2.11,12);
                ring("glow", Y, 8,0,7, 9.65,10, 1.89,1.89,2.11,2.11,12);
                in(BOOST);
                lit(0xD988FF);
                ring("glow", Y, 8,0,7, 7.95,8.25, 2.14,2.14,2.47,2.47,12);
                solid();
                break;
            }
            case SOLAR_ADVANCED: {
                powerFrame(0x76E6FF);
                for(int i=0;i<2;i++) {
                    double x=i==0?5.65:10.35;
                    tube("steel",Y,x,0,7.35,5,6.4,2.15,1.45,10);
                    tube("copper",Y,x,0,7.35,6.4,10.9,1.45,1.45,10);
                    tube("gold",Y,x,0,7.35,10.9,11.33,1.74,1.74,10);
                    tube("steel",Y,x,0,7.35,11.33,12.6,1.6,1.1,10);
                    in(i==0?MOVER:MOVER2);
                    ring("gold",Y,x,0,7.35,8.01,8.7,1.51,1.51,1.97,1.97,10);
                    in(HOT);
                    lit(0x69DEFF);
                    for (int j=0;j<2;j++) {
                        double y=6.65+j*3.61;
                        ring("glow",Y,x,0,7.35,y,y+.31,1.48,1.48,1.73,1.73,10);
                    }
                    in(BOOST);
                    lit(0xE288FF);
                    crystal(x,7.76,10.04,3.52,.74);
                    solid();
                    in(BODY);
                }
                box("gold",3.45,11.61,3.38,12.55,12.13,4.06);
                break;
            }
            case SOLAR_PANEL: {
                powerFrame(0xCCAAFF);
                for (int side=0; side<2; side++) {
                    double x=side==0?1.9:11.42;
                    box("gold",x,14.7,3.8,x+2.68,15.05,12.2);
                    for (int c=0;c<4;c++) {
                        double z=4.02+2*c;
                        box("lens",x+.16,15.05,z,x+2.51,15.34,z+1.8);
                    }
                }
                tube("gold", Z, 8,8.8,0, 8.45,11.8,1.1,2.84,10);
                tube("copper", Z, 8,8.8,0, 6.96,8.45,1.57,1.1,10);
                tube("lens", Z, 8,8.8,0, 4.12,6.96,.42,1.7,8);
                ring("gold", Z, 8,8.8,0, 5.05,5.53,1.9,1.9,2.28,2.28,12);
                in(MOVER);
                for(int i=0;i<8;i++) {
                    double a=i*Math.PI/4, x=8+2.92*Math.cos(a), y=8.8+2.92*Math.sin(a);
                    tube("gold",Z,x,y,0,4.3,6.4,.65,.47,6);
                    tube("lens",Z,x,y,0,3.98,4.3,.28,.5,6);
                }
                in(HOT);
                lit(0xFFD573);
                ring("glow",Z,8,8.8,0,4.11,4.54,1.11,1.11,1.51,1.51,12);
                crystal(8,7.96,9.64,3.19,.54);
                in(BOOST);
                lit(0xDF96FF);
                ring("glow",Z,8,8.8,0,3.41,3.82,2.91,2.91,3.17,3.17,16);
                solid();
                break;
            }
            case RAY_OVEN: {
                powerFrame(0xFF903C);
                tube("copper",Y,8,0,7,5,5.59,1.4,1.75,10);
                tube("gold",Y,8,0,7,11.7,12.6,1.07,3.12,12);
                for(int s=0;s<2;s++){
                    double x=s==0?4.12:11.88;
                    tube("steel",Y,x,0,7,5,12.6,.43,.43,8);
                    tube("copper",Y,x,0,7,7.18,10.37,.69,.69,8);
                }
                in(MOVER);
                tube("gold",Y,8,0,7,5.59,6.19,2.89,3.18,10);
                tube("steel",Y,8,0,7,6.19,6.42,2.87,2.87,10);
                box("copper",6.17,6.42,6,9.83,7.16,8);
                box("gold",6.64,7.16,6.16,9.36,7.5,7.84);
                in(HOT);
                lit(0xFFA341);
                for (int i=0;i<3;i++) {
                    double y=8.23+i*1.09;
                    ring("glow",Y,8,0,7,y,y+.27,2.27-i*.61,2.05-i*.61,2.5-i*.61,2.28-i*.61,12);
                }
                in(BOOST);
                lit(0xC692FF);
                both("glow",3.75,7.64,6.28,4.49,9.96,6.43);
                crystal(8,8.03,10.51,7,.63);
                solid();
                break;
            }
            case FROST_PARLOUR: {
                powerFrame(0x8AFBFF);
                tube("steel",Y,8,0,7,5,5.71,2.44,2.16,8);
                tube("copper",Y,8,0,7,5.71,8.17,.56,1.86,8);
                ring("gold",Y,8,0,7,7.66,8.02,1.78,1.93,1.94,2.15,8);
                tube("lens",Y,8,0,7,8.17,8.73,1.81,1.14,8);
                tube("lens",Y,8,0,7,8.73,9.24,1.2,.37,8);
                tube("gold",Y,8,0,7,11.78,12.6,1.5,2.74,10);
                in(MOVER);
                tube("steel",Y,8,0,7,10.08,11.39,.47,1.15,10);
                in(MOVER2);
                for(int i=0;i<4;i++){
                    double x=8+Math.cos(i*Math.PI/2)*3.47, z=7+Math.sin(i*Math.PI/2)*3.47;
                    crystal(x,6.78,9.56,z,.57);
                }
                in(HOT);
                lit(0xA4ECFF);
                ring("glow",Y,8,0,7,8.36,8.65,1.69,1.69,1.96,1.96,12);
                tube("glow",Y,8,0,7,9.24,10.02,.16,.21,6);
                in(BOOST);
                lit(0xDC8DFF);
                ring("glow",Y,8,0,7,6.19,6.61,2.36,2.36,2.71,2.71,12);
                solid();
                break;
            }
            case SEED_GENERATOR: {
                powerFrame(0xA1FF78);
                tube("copper",Y,8,0,7,5,6.2,1.9,3.4,10);
                tube("lens",Y,8,0,7,6.2,6.63,3.27,3.14,10);
                tube("gold",Y,8,0,7,11.65,12.6,1.66,2.25,8);
                in(MOVER);
                tube("steel",Y,8,0,7,10.51,11.28,.75,.75,8);
                tube("gold",Y,8,0,7,9.93,10.51,2.75,2.52,8);
                in(MOVER2);
                for(int i=0;i<2;i++) {
                    double x=i==0?6.75:9.25;
                    tube("copper",Y,x,0,7,6.65,7.47,.41,1.17,8);
                    tube("gold",Y,x,0,7,7.47,8.95,1.16,.13,8);
                }
                in(HOT);
                lit(0x86F687);
                ring("glow",Y,8,0,7,6.29,6.77,3.31,3.31,3.55,3.55,10);
                in(BOOST);
                lit(0xDE97FF);
                both("glow",4.41,7.25,6.79,4.88,9.39,7.21);
                solid();
                break;
            }
            case CROP_BREEDER: {
                powerFrame(0x62EBB7);
                tube("gold",Y,8,0,7,5,5.76,2.74,3.68,12);
                tube("lens",Y,8,0,7,5.76,6.01,3.49,3.42,12);
                tube("copper",Y,8,0,7,11.83,12.6,2.68,2.22,10);
                for (int side=0;side<2;side++) {
                    in(side==0?MOVER:MOVER2);
                    for(int i=0;i<7;i++) {
                        double a=i*.65+side*Math.PI;
                        double x=8+Math.cos(a)*2.42, z=7+Math.sin(a)*2.42, y=6.13+i*.79;
                        tube(side==0?"lens":"gold",Y,x,0,z,y,y+.72,.54,.31,6);
                    }
                }
                in(HOT);
                lit(0x6AEB99);
                crystal(8,6.6,11.45,7,1.06);
                in(BOOST);
                lit(0xE396FF);
                ring("glow",Y,8,0,7,8.45,8.79,3.21,3.21,3.59,3.59,12);
                solid();
                break;
            }
            case GENE_EXTRACTOR: {
                powerFrame(0x7CCFFF);
                tube("steel",Y,8,0,7,5,6.1,3.1,2.12,10);
                tube("gold",Y,8,0,7,6.1,6.62,1.71,2.27,10);
                tube("lens",Y,8,0,7,6.62,7.57,1.35,1.9,10);
                tube("lens",Y,8,0,7,7.57,8.67,1.9,.84,10);
                tube("gold",Y,8,0,7,11.75,12.6,1.3,1.94,10);
                in(MOVER);
                tube("steel",Y,8,0,7,9.27,10.56,.13,.48,8);
                tube("copper",Y,8,0,7,10.56,11.26,1.03,.95,8);
                in(MOVER2);
                for(int j=0;j<2;j++){
                    double x=j==0?4.9:11.1;
                    tube("gold",Y,x,0,7,6.68,9.14,.29,.29,6);
                    tube("copper",Y,x,0,7,9.14,9.65,.48,.48,6);
                }
                in(HOT);
                lit(0x72DDFF);
                ring("glow",Y,8,0,7,7.41,7.75,1.92,1.92,2.13,2.13,12);
                in(BOOST);
                lit(0xDD8CFF);
                ring("glow",Y,8,0,7,9.68,9.94,1.14,1.14,1.47,1.47,12);
                solid();
                break;
            }
            case CROP_SYNTH: {
                powerFrame(0xD794FF);
                tube("copper",Y,8,0,7,5,6.44,2.82,1.81,12);
                tube("gold",Y,8,0,7,6.44,6.87,2.24,2.24,12);
                tube("steel",Y,8,0,7,11.44,12.6,1.23,2.04,10);
                crystal(8,7.01,11.23,7,1.31);
                in(MOVER);
                for(int i=0;i<4;i++){
                    double a=i*Math.PI*.5;
                    double x=8+3.52*Math.cos(a),z=7+3.52*Math.sin(a);
                    tube("gold",Y,x,0,z,7.69,8.61,.42,1.07,8);
                    tube("lens",Y,x,0,z,8.61,9.79,1.07,.36,8);
                }
                in(MOVER2);
                ring("gold",Y,8,0,7,10.22,10.53,2.56,2.56,2.95,2.95,10);
                in(HOT);
                lit(0xAFEF7D);
                ring("glow",Y,8,0,7,7.41,7.74,1.58,1.58,1.96,1.96,10);
                in(BOOST);
                lit(0xE88EFF);
                ring("glow",Y,8,0,7,8.48,8.84,1.87,1.87,2.15,2.15,12);
                solid();
                break;
            }
            case BUCK: {
                powerFrame(0xAD94FF);
                tube("steel",Y,8,0,7,5,6.11,3.52,2.47,8);
                tube("gold",Y,8,0,7,11.41,12.6,1.63,2.84,8);
                tube("lens",Y,8,0,7,6.11,8.4,.41,1.97,4);
                tube("lens",Y,8,0,7,8.4,11.41,1.97,.28,4);
                for(int j=0;j<2;j++){
                    in(j==0?MOVER:MOVER2);
                    double y=j==0?6.79:9.68;
                    for(int x=-1;x<=1;x+=2) for(int z=-1;z<=1;z+=2)
                        tube("gold",Y,8+2.31*x,0,7+2.31*z,y,y+1.12,.72,.54,6);
                }
                in(HOT);
                lit(0x95E7FF);
                ring("glow",Y,8,0,7,8.31,8.62,2.07,2.07,2.47,2.47,8);
                in(BOOST);
                lit(0xEBA8FF);
                ring("glow",Y,8,0,7,8.24,8.7,3.67,3.67,4.12,4.12,8);
                solid();
                break;
            }
            case DIODE: {
                powerFrame(0x54E7CF);
                tube("steel",Z,8,8.7,0,8.72,11.8,1.46,3.06,10);
                tube("copper",Z,8,8.7,0,6.47,8.72,2.88,1.46,10);
                tube("gold",Z,8,8.7,0,6.08,6.47,3.1,3.1,10);
                tube("lens",Z,8,8.7,0,4.02,6.08,.32,2.79,10);
                in(MOVER);
                ring("gold",Z,8,8.7,0,2.8,3.25,1.21,1.21,1.66,1.66,8);
                in(HOT);
                lit(0x62FFDA);
                tube("glow",Z,8,8.7,0,1.87,4.02,.31,.21,8);
                ring("glow",Z,8,8.7,0,5.46,5.71,2.48,2.48,2.73,2.73,10);
                in(BOOST);
                lit(0xE391FF);
                ring("glow",Z,8,8.7,0,2.84,3.2,2.3,2.3,2.67,2.67,10);
                solid();
                break;
            }
            case WET_TRANSFORMER: {
                powerFrame(0x6BE3FF);
                tube("lens",X,0,8.72,7.61,4.16,11.84,1.73,1.73,12);
                for(int i=0;i<2;i++){
                    double x=i==0?4.84:11.16;
                    tube("steel",Y,x,0,7.61,5,7.37,.92,.69,10);
                    tube("gold",X,0,8.72,7.61,x-.69,x+.69,2.54,2.54,10);
                    in(i==0?MOVER:MOVER2);
                    for(int j=0;j<6;j++){
                        double a=j*Math.PI/3;
                        tube("copper",X,0,8.72+2.81*Math.cos(a),7.61+2.81*Math.sin(a),x-.61,x+.61,.27,.27,6);
                    }
                    in(BODY);
                }
                in(HOT);
                lit(0x69D5FF);
                for(int i=0;i<4;i++)ring("glow",X,0,8.72,7.61,6.22+1.08*i,6.52+1.08*i,1.78,1.78,2.11,2.11,12);
                in(BOOST);
                lit(0xCE89FF);
                ring("glow",X,0,8.72,7.61,7.86,8.14,2.44,2.44,3.17,3.17,12);
                solid();
                break;
            }
            case ITEM_ROUTER: {
                powerFrame(0x88EABC);
                box("steel",3.7,5,8.96,12.3,12.6,11.76);
                for (int row=0;row<3;row++) {
                    for (int col=0;col<3;col++) {
                        double x=4.04+col*2.79,y=5.35+row*2.35;
                        box("gold",x,y,8.55,x+2.29,y+2.01,8.96);
                        box("hull_dark",x+.23,y+.24,8.19,x+2.06,y+1.77,8.55);
                        in(HOT);
                        lit(col==row?0xA5FD94:0xFFCD73);
                        box("glow",x+.65,y+.68,8.05,x+1.65,y+1.27,8.19);
                        solid();in(BODY);
                    }
                }
                tube("steel",X,0,5.74,4.77,3.3,12.7,.45,.45,8);
                in(MOVER);
                box("copper",7.22,5.1,4.06,8.78,6.55,5.55);
                tube("gold",Y,8,0,4.77,6.55,8.72,.38,.51,8);
                crystal(8,8.72,10.56,4.77,.69);
                in(BOOST);lit(0xCC9AFF);
                both("glow",3.67,6.45,6.5,4.02,11.48,6.93);
                solid();
                break;
            }
            case RECIPE_FILTER: {
                powerFrame(0xB785FF);
                tube("copper",Y,8,0,7,5,6.5,1.13,2.79,10);
                ring("gold",Y,8,0,7,6.5,6.9,2.56,2.56,3,3,10);
                tube("steel",Y,8,0,7,11.71,12.6,1.54,3.23,10);
                in(MOVER);
                ring("gold",Y,8,0,7,8.37,8.92,3.14,3.14,3.63,3.63,12);
                for (int j=-2;j<=2;j++) {
                    double half=Math.sqrt(10.4-j*j*1.44);
                    box("steel",8+j*1.2-.16,8.53,7-half,8+j*1.2+.16,8.77,7+half);
                }
                in(MOVER2);
                for(int i=0;i<3;i++){
                    double a=i*Math.PI*2/3;
                    crystal(8+Math.cos(a)*2.15,9.63,11.42,7+Math.sin(a)*2.15,.65);
                }
                in(HOT);lit(0x67FACC);
                for(int i=-1;i<=1;i++)crystal(8+i*1.28,6.83,7.98,7,.31);
                in(BOOST);lit(0xDD9CFF);
                ring("glow",Y,8,0,7,9.74,10.07,3.12,3.12,3.53,3.53,12);
                solid();
                break;
            }
            case GEOTHERMAL: {
                powerFrame(0xFF8035);
                tube("hull_dark",Y,8,0,7,4.5,5.6,2.2,2.6,12);
                tube("copper",Y,8,0,7,5.6,7.32,2.5,3.17,12);
                ring("gold",Y,8,0,7,7.32,7.74,2.41,2.41,3.39,3.39,12);
                for (int i=0;i<6;++i) {
                    double a=i*Math.PI/3;
                    tube("stud",Y,8+2.94*Math.cos(a),0,7+2.94*Math.sin(a),7.74,8.1,.22,.23,6);
                }
                tube("gold",Y,8,0,7,11.75,12.52,.89,2.25,10);
                in(MOVER);
                for (int i=0;i<4;++i) {
                    double a=i*Math.PI/2;
                    double x=8+1.63*Math.cos(a),z=7+1.63*Math.sin(a);
                    crystal(x,7.98,10.33,z,.6);
                    tube("gold",Y,x,0,z,8.85,9.3,.67,.62,6);
                }
                in(HOT);
                lit(0xFF902E);
                tube("glow",Y,8,0,7,7.345,7.69,2.4,2.39,12);
                tube("glow",Y,8,0,7,7.69,11.78,.94,.24,8);
                in(BOOST);
                lit(0xDD98FF);
                ring("glow",Y,8,0,7,10.49,10.76,2.2,2.2,2.53,2.53,12);
                ring("glow",Y,8,0,7,11,11.23,1.4,1.4,1.58,1.58,12);
                solid();
                break;
            }
            case ACID_GENERATOR: {
                powerFrame(0xBEDE62);
                for(int i=0;i<2;i++) {
                    double x=5.92+4.16*i;
                    tube("copper",Y,x,0,7.3,4.72,5.68,1.81,1.36,8);
                    tube("gold",Y,x,0,7.3,5.68,6.24,1.62,1.62,8);
                    tube("hull_dark",Y,x,0,7.3,6.24,11.2,.93,.93,10);
                    tube("gold",Y,x,0,7.3,11.2,12.04,1.07,1.62,10);
                    in(MOVER);
                    crystal(x,7.1,9.59,5.99,.66);
                    in(HOT);
                    lit(i==0 ? 0xB6FF56 : 0x47F5A2);
                    for(int r=0;r<3;r++) {
                        double a=6.42+1.48*r;
                        ring("glow",Y,x,0,7.3,a,a+1,.96,.96,1.12,1.12,10);
                    }
                    in(BOOST);
                    lit(0xEA90FF);
                    ring("glow",Y,x,0,7.3,10.25,10.71,1.42,1.42,1.71,1.71,10);
                    solid();
                    in(BODY);
                }
                break;
            }
            case ROCKET_ENGINE: {
                powerFrame(0xFF854C);
                tube("steel",Y,8,0,7,10,12.05,2.25,2.91,12);
                tube("gold",Y,8,0,7,9.45,10,2.52,2.6,12);
                tube("copper",Y,8,0,7,7.93,9.45,1.4,1.99,10);
                tube("hull_dark",Y,8,0,7,6.86,7.93,2.2,1.38,12);
                ring("gold",Y,8,0,7,6.54,6.86,1.55,1.55,2.38,2.38,12);
                in(MOVER);
                for (int i=0;i<6;i++) {
                    double a=i*Math.PI/3;
                    tube("gold",Y,8+2.6*Math.cos(a),0,7+2.6*Math.sin(a),8.19,9.28,.22,.42,6);
                }
                in(HOT);
                lit(0xFF7521);
                tube("glow",Y,8,0,7,5.12,6.76,.42,1.45,10);
                lit(0xFFDE6F);
                ring("glow",Y,8,0,7,8.82,9.13,1.91,1.91,2.16,2.16,10);
                in(BOOST);
                lit(0xD579FF);
                ring("glow",Y,8,0,7,5.51,5.84,1.67,1.67,2.02,2.02,12);
                ring("glow",Y,8,0,7,7.52,7.87,2.51,2.51,2.91,2.91,12);
                solid();
                break;
            }
            case PLASMA_GENERATOR: {
                powerFrame(0xBC86FF);
                tube("gold",Y,8,0,7,4.62,5.82,2.36,.67,10);
                tube("gold",Y,8,0,7,11.34,12.41,.67,2.36,10);
                crystal(8,6.28,10.78,7,1.94);
                in(MOVER);
                ring("copper",X,0,8.56,7,7.71,8.29,2.58,2.58,2.98,2.98,14);
                in(MOVER2);
                ring("gold",Y,8,0,7,8.32,8.8,3.05,3.05,3.41,3.41,14);
                tube("stud",Y,11.23,0,7,8.07,9.02,.35,.35,8);
                in(HOT);
                lit(0x94E9FF);
                crystal(8,6.1,10.98,7,2.06);
                in(BOOST);
                lit(0xD993FF);
                for(int i=0;i<2;i++) {
                    double y=6.24+4.16*i;
                    ring("glow",Y,8,0,7,y,y+.39,1.25,1.25,1.64,1.64,12);
                }
                solid();
                break;
            }
            case AUTO_CHISEL: {
                powerFrame(0xDDB06B);
                box("gold",4.9,4.9,4.25,11.1,5.49,9.57);
                box("steel",5.33,5.49,4.58,10.67,6.45,9.18);
                tube("gold",Y,8,0,7,11.12,12.13,1.26,2.06,8);
                in(MOVER);
                tube("steel",Y,8,0,7,8.31,11.61,.65,.68,8);
                tube("copper",Y,8,0,7,8.57,9.81,.98,.97,8);
                tube("gold",Y,8,0,7,8.17,8.53,1.21,1.22,8);
                tube("steel",Y,8,0,7,7.22,8.17,.15,.91,6);
                in(HOT);
                lit(0xFFBB59);
                for(int i=-1;i<=1;i++) {
                    box("glow",7.82+i*1.32,5.54,4.52,8.18+i*1.32,6.5,7.51);
                }
                in(BOOST);
                lit(0xD189FF);
                ring("glow",Y,8,0,7,8.47,8.8,1.75,1.75,2.01,2.01,12);
                ring("glow",Y,8,0,7,9.72,10.01,1.31,1.31,1.58,1.58,12);
                solid();
                break;
            }
            case DRAWER_FRAMER: {
                powerFrame(0x88DEBD);
                box("hull_dark",4.86,5.42,4.21,11.14,9.52,9.57);
                box("copper",5.3,5.89,4.06,10.7,9.03,4.21);
                box("hull",5.7,6.23,3.94,10.3,8.69,4.06);
                box("gold",7.14,7.08,3.67,8.86,7.84,3.94);
                for (int i=0;i<2;i++) {
                    double x=4.72+i*6.56;
                    tube("steel",Y,x,0,7,5.1,11.91,.41,.42,8);
                    tube("gold",Y,x,0,7,5.01,5.94,.81,.81,8);
                }
                in(MOVER);
                box("copper",4.11,10.1,5.1,11.89,10.85,8.93);
                box("gold",5.14,9.94,4.72,10.86,10.83,5.1);
                in(HOT);
                lit(0x5BFFCF);
                for(int i=0;i<2;i++){
                    double y=6.41+i*2.02;
                    box("glow",5.89,y,3.87,10.11,y+.19,3.94);
                }
                in(BOOST);
                lit(0xDB8BFF);
                for(int i=0;i<2;i++) {
                    double x=4.72+i*6.56;
                    ring("glow",Y,x,0,7,9.04,9.42,.43,.43,.81,.81,8);
                }
                solid();
                break;
            }
            case NAQUADAH_REACTOR_I: {
                powerFrame(0x73D5C5);
                tube("copper",Y,8,0,7,4.87,6.31,2.75,1.52,12);
                tube("steel",Y,8,0,7,11.12,12.66,1.08,2.62,8);
                crystal(8,6.22,11.35,7,1.48);
                in(MOVER);
                ring("gold",Y,8,0,7,8.2,8.73,1.94,1.94,2.63,2.64,10);
                for(int i=-1;i<=1;i+=2){
                    tube("stud",Y,8+i*2.3,0,7,7.52,9.43,.42,.52,6);
                }
                in(HOT);
                lit(0x77E7D2);
                crystal(8,6.12,11.44,7,1.6);
                in(BOOST);
                lit(0xD698FF);
                for(double h:new double[]{6.98,10.1})
                    ring("glow",Y,8,0,7,h,h+.31,1.2,1.35,2.06,1.86,12);
                solid();
                break;
            }
            case NAQUADAH_REACTOR_II: {
                powerFrame(0xE2B868);
                for(int i=-1;i<=1;i+=2){
                    double x=8+i*1.94;
                    tube("gold",Y,x,0,7,4.85,6.7,1.52,.88,8);
                    tube("hull_dark",Y,x,0,7,6.67,10.7,.63,.63,8);
                    tube("steel",Y,x,0,7,10.55,12.7,.74,1.45,8);
                    for(int n=0;n<3;n++){
                        double y=6.99+1.28*n;
                        tube("copper",Y,x,0,7,y,y+.47,1.28,1.11,8);
                        in(HOT);
                        lit(0xFFBA5B);
                        tube("glow",Y,x,0,7,y+.48,y+1.1,.72,.72,8);
                        solid();
                        in(BODY);
                    }
                }
                in(MOVER);
                tube("gold",Y,8,0,7,5.34,12.5,.29,.31,6);
                crystal(8,7.04,10.43,7,.61);
                in(BOOST);
                lit(0xEEABFF);
                for(int i=-1;i<=1;i+=2)
                    ring("glow",Y,8+i*1.94,0,7,10.86,11.27,1.15,1.15,1.59,1.58,10);
                solid();
                break;
            }
            case NAQUADAH_REACTOR_III: {
                powerFrame(0x70B6F2);
                for(int i=-1;i<=1;i+=2){
                    box("steel",7.42+i*3.68,5.32,6.2,8.58+i*3.68,12.26,7.81);
                    tube("gold",X,0,8.67,7,7.5+i*3.06,8.5+i*3.06,1.65,1.65,10);
                }
                tube("copper",X,0,8.67,7,5.36,10.64,.67,.67,12);
                in(MOVER);
                ring("gold",X,0,8.67,7,7.53,8.47,1.63,1.63,2.38,2.38,12);
                for(int i=0;i<6;i++){
                    double a=i*Math.PI/3;
                    double y=8.67+Math.cos(a)*2.54,z=7+Math.sin(a)*2.54;
                    tube("stud",X,0,y,z,7.33,8.67,.49,.49,6);
                }
                in(HOT);
                lit(0x78CAFF);
                tube("glow",X,0,8.67,7,5.45,10.55,.85,.85,8);
                in(BOOST);
                lit(0xD07EFF);
                for(double x:new double[]{6.0,9.52})
                    ring("glow",X,0,8.67,7,x,x+.48,1.53,1.53,2.25,2.25,12);
                solid();
                break;
            }
            case NAQUADAH_REACTOR_V: {
                powerFrame(0xFE859E);
                tube("steel",Y,8,0,7,4.87,6.37,3.15,1.21,10);
                tube("gold",Y,8,0,7,11.03,12.68,1.34,3.32,10);
                crystal(8,6.25,11.23,7,1.42);
                in(MOVER);
                for(int i=0;i<5;i++){
                    double a=Math.PI*2*i/5;
                    double x=8+Math.sin(a)*2.78,z=7+Math.cos(a)*2.78;
                    tube("gold",Y,x,0,z,6.05,7.27,.24,.68,6);
                    crystal(x,7.14,10.3,z,.75);
                    tube("copper",Y,x,0,z,10.23,11.38,.63,.29,6);
                }
                in(HOT);
                lit(0xFF829C);
                crystal(8,6.12,11.37,7,1.57);
                in(BOOST);
                lit(0xD682FF);
                for(int i=0;i<3;i++){
                    double h=6.11+i*2.45;
                    ring("glow",Y,8,0,7,h,h+.2,3.62,3.62,3.91,3.91,16);
                }
                solid();
                break;
            }
            case SALT_PROCESSOR: {
                in(BODY);
                solid();
                box("hull_dark", 0.28, 0.14, 0.38, 15.72, 1.37, 15.62);
                box("hull", 0.52, 1.3, 0.59, 15.48, 4.73, 15.41);
                box("copper", 0.46, 4.55, 0.48, 15.54, 4.94, 15.52);
                box("gold", 0.21, 0.27, 0.31, 2.85, 4.89, 2.89);
                box("stud", 0.86, 1.42, 0.17, 2.2, 3.65, 3.03);
                box("gold", 0.21, 0.27, 13.11, 2.85, 4.89, 15.69);
                box("stud", 0.86, 1.42, 12.97, 2.2, 3.65, 15.83);
                box("hull_dark", 0.27, 1.64, 3.29, 2.79, 4.21, 4.71);
                box("hull_dark", 0.27, 1.64, 5.29, 2.79, 4.21, 6.71);
                box("hull_dark", 0.27, 1.64, 7.29, 2.79, 4.21, 8.71);
                box("hull_dark", 0.27, 1.64, 9.29, 2.79, 4.21, 10.71);
                box("hull_dark", 0.27, 1.64, 11.29, 2.79, 4.21, 12.71);
                box("gold", 13.15, 0.27, 0.31, 15.79, 4.89, 2.89);
                box("stud", 13.8, 1.42, 0.17, 15.14, 3.65, 3.03);
                box("gold", 13.15, 0.27, 13.11, 15.79, 4.89, 15.69);
                box("stud", 13.8, 1.42, 12.97, 15.14, 3.65, 15.83);
                box("hull_dark", 13.21, 1.64, 3.29, 15.73, 4.21, 4.71);
                box("hull_dark", 13.21, 1.64, 5.29, 15.73, 4.21, 6.71);
                box("hull_dark", 13.21, 1.64, 7.29, 15.73, 4.21, 8.71);
                box("hull_dark", 13.21, 1.64, 9.29, 15.73, 4.21, 10.71);
                box("hull_dark", 13.21, 1.64, 11.29, 15.73, 4.21, 12.71);
                ring("steel", 2, 5, 2.78, 0, 15.12, 15.87, 0.8, 0.8, 1.72, 1.72, 8);
                ring("steel", 2, 11, 2.78, 0, 15.12, 15.87, 0.8, 0.8, 1.72, 1.72, 8);
                box("hull_dark", 5.33, 0.28, 0.15, 10.67, 4.98, 1.77);
                ring("gold", 2, 8, 2.69, 0, 0.09, 0.32, 2.33, 2.33, 2.67, 2.67, 8);
                front(glyph(), 5.75, 0.5, 10.25, 5.0, 0.03);
                ring("hull_dark", 1, 8, 0, 6.5, 4.72, 7.52, 2.88, 2.88, 5.77, 5.77, 10);
                ring("gold", 1, 8, 0, 6.5, 6.75, 7.37, 5.57, 5.57, 6.26, 6.26, 10);
                ring("copper", 1, 8, 0, 6.5, 7.41, 8.13, 4.48, 4.48, 5.93, 5.93, 10);
                ring("lens", 1, 8, 0, 6.5, 7.16, 7.55, 0.12, 0.12, 4.47, 4.47, 12);
                ring("steel", 1, 3.58, 0, 13, 4.75, 11.55, 0.21, 0.21, 2.09, 2.09, 12);
                ring("copper", 1, 3.58, 0, 13, 6.23, 7.36, 1.82, 1.82, 2.52, 2.52, 12);
                ring("copper", 1, 3.58, 0, 13, 8.2, 9.33, 1.82, 1.82, 2.52, 2.52, 12);
                ring("copper", 1, 3.58, 0, 13, 10.17, 11.3, 1.82, 1.82, 2.52, 2.52, 12);
                ring("gold", 1, 3.58, 0, 13, 11.29, 12.99, 0.43, 0.43, 1.93, 1.93, 12);
                ring("steel", 1, 12.42, 0, 13, 4.75, 11.55, 0.21, 0.21, 2.09, 2.09, 12);
                ring("copper", 1, 12.42, 0, 13, 6.23, 7.36, 1.82, 1.82, 2.52, 2.52, 12);
                ring("copper", 1, 12.42, 0, 13, 8.2, 9.33, 1.82, 1.82, 2.52, 2.52, 12);
                ring("copper", 1, 12.42, 0, 13, 10.17, 11.3, 1.82, 1.82, 2.52, 2.52, 12);
                ring("gold", 1, 12.42, 0, 13, 11.29, 12.99, 0.43, 0.43, 1.93, 1.93, 12);
                box("hull_dark", 3.48, 11.83, 12.03, 12.52, 13.96, 13.97);
                box("copper", 6.72, 12.13, 6.39, 9.28, 13.88, 13.17);
                ring("gold", 1, 8, 0, 6.5, 11.91, 14.2, 0.38, 0.38, 2.14, 2.14, 12);
                in(MOVER);
                solid();
                ring("steel", 1, 8, 0, 6.5, 7.23, 12.23, 0.09, 0.09, 0.72, 0.72, 12);
                box("gold", 4.29, 9.46, 6.02, 11.71, 10.18, 6.98);
                box("steel", 4.44, 7.57, 6.17, 5.18, 9.78, 6.83);
                box("steel", 10.82, 7.57, 6.17, 11.56, 9.78, 6.83);
                in(MOVER2);
                lit(0xA961EE);
                crystal(4.81, 7.79, 9.89, 6.5, 0.64);
                crystal(11.19, 7.79, 9.89, 6.5, 0.64);
                in(HOT);
                lit(0xFF8828);
                box("glow", 0.1, 1.97, 3.51, 2.96, 3.89, 4.49);
                box("glow", 0.1, 1.97, 5.51, 2.96, 3.89, 6.49);
                box("glow", 0.1, 1.97, 7.51, 2.96, 3.89, 8.49);
                box("glow", 0.1, 1.97, 9.51, 2.96, 3.89, 10.49);
                box("glow", 0.1, 1.97, 11.51, 2.96, 3.89, 12.49);
                box("glow", 13.04, 1.97, 3.51, 15.9, 3.89, 4.49);
                box("glow", 13.04, 1.97, 5.51, 15.9, 3.89, 6.49);
                box("glow", 13.04, 1.97, 7.51, 15.9, 3.89, 8.49);
                box("glow", 13.04, 1.97, 9.51, 15.9, 3.89, 10.49);
                box("glow", 13.04, 1.97, 11.51, 15.9, 3.89, 12.49);
                lit(0xFF963D);
                ring("glow", 2, 5, 2.78, 0, 15.89, 15.98, 0.76, 0.76, 1.04, 1.04, 8);
                ring("glow", 2, 11, 2.78, 0, 15.89, 15.98, 0.76, 0.76, 1.04, 1.04, 8);
                ring("glow", 1, 8, 0, 6.5, 7.6, 7.88, 0.18, 0.18, 4.38, 4.38, 12);
                lit(0xF76247);
                ring("glow", 1, 3.58, 0, 13, 9.45, 9.9, 1.93, 1.93, 2.13, 2.13, 12);
                ring("glow", 1, 12.42, 0, 13, 9.45, 9.9, 1.93, 1.93, 2.13, 2.13, 12);
                in(BOOST);
                lit(0xB86CFF);
                ring("glow", 1, 8, 0, 6.5, 13.7, 14.32, 3.68, 3.68, 4.26, 4.26, 16);
                lit(0xC477FF);
                crystal(12.01, 12.18, 15.91, 6.5, 1.03);
                crystal(10.005, 12.18, 15.91, 9.9728, 1.03);
                crystal(5.995, 12.18, 15.91, 9.9728, 1.03);
                crystal(3.99, 12.18, 15.91, 6.5, 1.03);
                crystal(5.995, 12.18, 15.91, 3.0272, 1.03);
                crystal(10.005, 12.18, 15.91, 3.0272, 1.03);
                solid();
                break;
            }
            case COLD_TRAP: {
                in(BODY);
                solid();
                box("hull_dark", 0.28, 0.14, 0.38, 15.72, 1.37, 15.62);
                box("hull", 0.52, 1.3, 0.59, 15.48, 4.73, 15.41);
                box("copper", 0.46, 4.55, 0.48, 15.54, 4.94, 15.52);
                box("gold", 0.21, 0.27, 0.31, 2.85, 4.89, 2.89);
                box("stud", 0.86, 1.42, 0.17, 2.2, 3.65, 3.03);
                box("gold", 0.21, 0.27, 13.11, 2.85, 4.89, 15.69);
                box("stud", 0.86, 1.42, 12.97, 2.2, 3.65, 15.83);
                box("hull_dark", 0.27, 1.64, 3.29, 2.79, 4.21, 4.71);
                box("hull_dark", 0.27, 1.64, 5.29, 2.79, 4.21, 6.71);
                box("hull_dark", 0.27, 1.64, 7.29, 2.79, 4.21, 8.71);
                box("hull_dark", 0.27, 1.64, 9.29, 2.79, 4.21, 10.71);
                box("hull_dark", 0.27, 1.64, 11.29, 2.79, 4.21, 12.71);
                box("gold", 13.15, 0.27, 0.31, 15.79, 4.89, 2.89);
                box("stud", 13.8, 1.42, 0.17, 15.14, 3.65, 3.03);
                box("gold", 13.15, 0.27, 13.11, 15.79, 4.89, 15.69);
                box("stud", 13.8, 1.42, 12.97, 15.14, 3.65, 15.83);
                box("hull_dark", 13.21, 1.64, 3.29, 15.73, 4.21, 4.71);
                box("hull_dark", 13.21, 1.64, 5.29, 15.73, 4.21, 6.71);
                box("hull_dark", 13.21, 1.64, 7.29, 15.73, 4.21, 8.71);
                box("hull_dark", 13.21, 1.64, 9.29, 15.73, 4.21, 10.71);
                box("hull_dark", 13.21, 1.64, 11.29, 15.73, 4.21, 12.71);
                ring("steel", 2, 5, 2.78, 0, 15.12, 15.87, 0.8, 0.8, 1.72, 1.72, 8);
                ring("steel", 2, 11, 2.78, 0, 15.12, 15.87, 0.8, 0.8, 1.72, 1.72, 8);
                box("hull_dark", 5.33, 0.28, 0.15, 10.67, 4.98, 1.77);
                ring("gold", 2, 8, 2.69, 0, 0.09, 0.32, 2.33, 2.33, 2.67, 2.67, 8);
                front(glyph(), 5.75, 0.5, 10.25, 5.0, 0.03);
                ring("steel", 1, 8, 0, 8, 4.9, 5.68, 0.1, 0.1, 4.21, 4.21, 12);
                ring("copper", 1, 8, 0, 8, 5.55, 6.33, 3.45, 3.45, 4.76, 4.76, 12);
                ring("lens", 1, 8, 0, 8, 5.58, 5.97, 0.08, 0.08, 3.47, 3.47, 12);
                box("hull_dark", 0.87, 4.8, 4.63, 3.53, 13.78, 11.37);
                box("steel", 0.99, 5, 4.21, 3.41, 14.02, 11.79);
                box("gold", 0.56, 5.15, 3.96, 3.84, 6.75, 12.04);
                box("hull", 0.52, 7.32, 3.93, 3.88, 8.23, 12.07);
                box("hull", 0.52, 8.75, 3.93, 3.88, 9.66, 12.07);
                box("hull", 0.52, 10.18, 3.93, 3.88, 11.09, 12.07);
                box("hull", 0.52, 11.61, 3.93, 3.88, 12.52, 12.07);
                box("hull_dark", 12.47, 4.8, 4.63, 15.13, 13.78, 11.37);
                box("steel", 12.59, 5, 4.21, 15.01, 14.02, 11.79);
                box("gold", 12.16, 5.15, 3.96, 15.44, 6.75, 12.04);
                box("hull", 12.12, 7.32, 3.93, 15.48, 8.23, 12.07);
                box("hull", 12.12, 8.75, 3.93, 15.48, 9.66, 12.07);
                box("hull", 12.12, 10.18, 3.93, 15.48, 11.09, 12.07);
                box("hull", 12.12, 11.61, 3.93, 15.48, 12.52, 12.07);
                box("hull", 0.56, 12.91, 4.12, 15.44, 14.03, 11.88);
                box("gold", 0.42, 13.77, 3.93, 15.58, 14.47, 12.07);
                ring("hull_dark", 1, 8, 0, 8, 14.05, 14.96, 0.08, 0.08, 3.91, 3.91, 12);
                ring("stud", 1, 8, 0, 8, 14.63, 15.18, 2.05, 2.05, 3.4, 3.4, 12);
                in(MOVER);
                lit(0x4271A3);
                crystal(8, 7.76, 13.5, 8, 3.1);
                solid();
                ring("gold", 1, 8, 0, 8, 10.01, 10.57, 3.03, 3.03, 3.63, 3.63, 8);
                in(MOVER2);
                lit(0x65DAFF);
                crystal(8, 6.52, 7.71, 8, 0.57);
                in(HOT);
                lit(0xFF8828);
                box("glow", 0.1, 1.97, 3.51, 2.96, 3.89, 4.49);
                box("glow", 0.1, 1.97, 5.51, 2.96, 3.89, 6.49);
                box("glow", 0.1, 1.97, 7.51, 2.96, 3.89, 8.49);
                box("glow", 0.1, 1.97, 9.51, 2.96, 3.89, 10.49);
                box("glow", 0.1, 1.97, 11.51, 2.96, 3.89, 12.49);
                box("glow", 13.04, 1.97, 3.51, 15.9, 3.89, 4.49);
                box("glow", 13.04, 1.97, 5.51, 15.9, 3.89, 6.49);
                box("glow", 13.04, 1.97, 7.51, 15.9, 3.89, 8.49);
                box("glow", 13.04, 1.97, 9.51, 15.9, 3.89, 10.49);
                box("glow", 13.04, 1.97, 11.51, 15.9, 3.89, 12.49);
                lit(0x65DAFF);
                ring("glow", 2, 5, 2.78, 0, 15.89, 15.98, 0.76, 0.76, 1.04, 1.04, 8);
                ring("glow", 2, 11, 2.78, 0, 15.89, 15.98, 0.76, 0.76, 1.04, 1.04, 8);
                ring("glow", 1, 8, 0, 8, 5.98, 6.07, 0.27, 0.27, 3.31, 3.31, 12);
                box("glow", 0.41, 7.04, 4.36, 3.99, 7.3, 11.64);
                box("glow", 0.41, 8.47, 4.36, 3.99, 8.73, 11.64);
                box("glow", 0.41, 9.9, 4.36, 3.99, 10.16, 11.64);
                box("glow", 0.41, 11.33, 4.36, 3.99, 11.59, 11.64);
                box("glow", 12.01, 7.04, 4.36, 15.59, 7.3, 11.64);
                box("glow", 12.01, 8.47, 4.36, 15.59, 8.73, 11.64);
                box("glow", 12.01, 9.9, 4.36, 15.59, 10.16, 11.64);
                box("glow", 12.01, 11.33, 4.36, 15.59, 11.59, 11.64);
                ring("glow", 1, 8, 0, 8, 14.98, 15.22, 0.29, 0.29, 1.88, 1.88, 12);
                in(BOOST);
                lit(0xC579FF);
                ring("glow", 1, 3.08, 0, 8, 14.62, 14.94, 0.82, 0.82, 1.55, 1.55, 8);
                lit(0xFFCE76);
                crystal(3.08, 14.33, 15.98, 8, 0.65);
                lit(0xC579FF);
                ring("glow", 1, 12.92, 0, 8, 14.62, 14.94, 0.82, 0.82, 1.55, 1.55, 8);
                lit(0xFFCE76);
                crystal(12.92, 14.33, 15.98, 8, 0.65);
                lit(0xE083FF);
                ring("glow", 1, 8, 0, 8, 15.41, 15.68, 3.41, 3.41, 3.73, 3.73, 12);
                solid();
                break;
            }
            case SEISMIC: {
                powerFrame(0x48DCD1);
                tube("hull_dark",Y,8,0,7,4.86,5.68,3.57,3.43,16);
                for(int i=0;i<3;i++){
                    double r=1.38+.91*i;
                    ring("gold",Y,8,0,7,5.67,5.94,r-.36,r-.36,r,r,16);
                    in(HOT);
                    lit(0x4ADFC6);
                    ring("glow",Y,8,0,7,5.96,6.11,r-.31,r-.31,r-.06,r-.06,16);
                    solid();
                    in(BODY);
                }
                for(int i=-1;i<=1;i+=2){
                    double x=8+3.56*i;
                    tube("copper",Y,x,0,7,5.18,12.54,.38,.38,8);
                    for(int j=0;j<4;j++){
                        double y=6.55+j*1.23;
                        tube("stud",Y,x,0,7,y,y+.31,.63,.58,8);
                    }
                }
                tube("steel",Y,8,0,7,11.61,12.68,1.32,2.71,12);
                in(MOVER);
                tube("gold",Y,8,0,7,8.3,11.38,.43,.48,8);
                tube("hull_dark",Y,8,0,7,8.04,9.33,1.69,1.37,10);
                tube("copper",Y,8,0,7,7.68,8.12,1.82,1.91,10);
                crystal(8,6.63,7.82,7,.81);
                in(BOOST);
                lit(0xD394FF);
                for(int i=-1;i<=1;i+=2){
                    double x=8+3.56*i;
                    tube("glow",Y,x,0,7,6.44,11.65,.47,.47,8);
                    crystal(x,9.51,11.21,7,.78);
                }
                solid();
                break;
            }
            case ABSORBER: {
                powerFrame(0xCA8AFF);
                tube("steel",Y,8,0,7,4.9,5.6,2.5,1.72,10);
                tube("gold",Y,8,0,7,5.6,6,1.74,1.94,10);
                tube("gold",Y,8,0,7,11.66,12.58,1.2,2,10);
                crystal(8,6.12,11.42,7,1.6);
                in(MOVER);
                ring("copper",Z,8,8.66,0,6.3,7.67,2.45,2.45,3.17,3.17,12);
                for(int j=0;j<6;j++){
                    double a=j*Math.PI/3;
                    tube("gold",Z,8+Math.cos(a)*2.85,8.66+Math.sin(a)*2.85,0,5.84,6.35,.52,.49,6);
                }
                in(HOT);lit(0xEDB0FF);
                crystal(8,6.08,11.46,7,1.65);
                in(BOOST);lit(0xCA8AFF);
                ring("glow",Z,8,8.66,0,5.66,5.93,2.12,2.12,2.36,2.36,10);
                solid();
                break;
            }
            case OWNER_DETECTOR: {
                frame(true);
                tube("steel",Y,8,0,7,5,5.6,3.21,2.44,10);
                tube("gold",Y,8,0,7,5.6,6,2.5,2.2,10);
                tube("copper",Y,8,0,7,11.48,12.6,1.66,2.67,10);
                in(MOVER);
                crystal(8,6.08,11.22,7,1.82);
                in(MOVER2);
                lit(0xF6BA68);
                ring("glow",Y,8,0,7,6.33,6.65,2.14,2.1,2.83,2.87,10);
                in(HOT);
                lit(0x8BFFE3);
                crystal(8,6.04,11.28,7,1.9);
                tube("glow",Y,8,0,7,11.28,11.45,1.38,1.66,10);
                solid();
                break;
            }
            case SIGNAL_LAMP: {
                frame(true);
                for(int j=0;j<2;j++){
                    double y=j==0?5.13:11.49;
                    tube("gold",Y,8,0,7,y,y+.77,2.7,2.72,8);
                }
                for(int i=-1;i<=1;i+=2)
                    tube("copper",Y,8+i*2.47,0,7,5.88,11.49,.24,.28,8);
                tube("hull_dark",Y,8,0,7,5.91,11.47,1.87,1.87,8);
                in(MOVER);
                ring("gold",Y,8,0,7,8.43,8.98,2,2,2.58,2.58,10);
                in(MOVER2);
                lit(0xFFF1AC);
                ring("glow",Y,8,0,7,11.69,12.08,2.8,2.8,3.43,3.43,10);
                in(HOT);
                lit(0xFFB353);
                tube("glow",Y,8,0,7,6.24,11.07,1.94,1.94,8);
                solid();
                break;
            }
            case LIGHTNING: {
                powerFrame(0x7EDDFF);
                tube("steel",Y,8,0,7,5.1,12.5,.85,.54,8);
                for(int i=0;i<3;i++){
                    double a=5.6+2.67*i;
                    tube("copper",Y,8,0,7,a,a+.76,2.37,1.52,8);
                    tube("gold",Y,8,0,7,a+.76,a+1,1.52,1.7,8);
                }
                in(MOVER);
                for(int i=-1;i<=1;i+=2){
                    double x=8+i*2.84;
                    tube("gold",Y,x,0,7,6.39,11.07,.35,.35,6);
                    crystal(x,5.66,7.2,7,.6);
                    crystal(x,10.12,11.76,7,.6);
                }
                in(HOT);lit(0x8EF5FF);
                for(int i=0;i<2;i++){
                    double a=6.6+2.67*i;
                    tube("glow",Y,8,0,7,a,a+1.67,.87,.8,8);
                }
                in(BOOST);lit(0xBD98FF);
                for(int i=0;i<2;i++){
                    double a=7.13+2.67*i;
                    ring("glow",Y,8,0,7,a,a+.33,1.38,1.38,1.82,1.82,10);
                }
                solid();
                break;
            }
            case MAGIC_CONVERTER: {
                powerFrame(0x60E5BC);
                tube("steel",Y,8,0,7.2,5,5.47,3.44,2.59,12);
                tube("gold",Y,8,0,7.2,5.47,5.85,2.59,1.51,12);
                tube("copper",Y,8,0,7.2,5.85,6.59,1.51,2.88,12);
                ring("gold",Y,8,0,7.2,6.59,7.08,2.56,2.88,3.21,3.58,12);
                tube("hull_dark",Y,8,0,7.2,6.59,6.74,2.56,2.64,12);
                tube("steel",Y,8,0,7.2,11.97,12.6,1.16,1.9,8);
                in(MOVER);
                crystal(8,7.7,11.23,7.2,1.44);
                in(HOT);lit(0x61EAB8);
                tube("glow",Y,8,0,7.2,6.75,6.9,2.6,2.68,12);
                for(int s=-1;s<=1;s+=2) crystal(8+2.32*s,7.6,8.59,7.2,.33);
                in(BOOST);lit(0xE1A8FF);
                ring("glow",Y,8,0,7.2,9.12,9.47,2.46,2.64,2.82,2.98,12);
                for(int s=-1;s<=1;s+=2) crystal(8+3.05*s,9.87,11.51,7.2,.45);
                solid();
                break;
            }
            case MAGIC_CONVERTER_MV: {
                powerFrame(0x70C3FF);
                for(int s=-1;s<=1;s+=2){
                    double x=8+3.8*s;
                    tube("steel",Y,x,0,7.1,5,12.6,.55,.55,8);
                    for(int j=0;j<2;j++){
                        double y=5.63+j*5.54;
                        tube("gold",Y,x,0,7.1,y,y+.55,.81,.81,8);
                    }
                }
                crystal(8,6.76,10.84,7.1,1.53);
                in(MOVER);
                ring("gold",Z,8,8.8,0,6.29,7.83,2.53,2.6,3.11,3.09,6);
                for(int j=0;j<6;j++){
                    double a=j*Math.PI/3;
                    tube("copper",Z,8+Math.cos(a)*2.75,8.8+Math.sin(a)*2.75,0,5.93,6.29,.32,.39,8);
                }
                in(HOT);lit(0x6FE4FF);
                ring("glow",Z,8,8.8,0,6.02,6.48,2.18,2.22,2.36,2.36,12);
                in(BOOST);lit(0xD096FF);
                for(int s=-1;s<=1;s+=2)
                    for(int j=0;j<3;j++){
                        double y=7.11+j*1.23;
                        ring("glow",Y,8+3.8*s,0,7.1,y,y+.43,.58,.58,.84,.84,8);
                    }
                solid();
                break;
            }
            case MAGIC_CONVERTER_HV: {
                powerFrame(0xFFB261);
                tube("steel",Y,8,0,7,5,6.03,3.13,2.34,10);
                tube("gold",Y,8,0,7,6.03,6.39,2.34,2.49,10);
                tube("copper",Y,8,0,7,6.39,7.06,2.49,1.18,10);
                crystal(8,7.06,11.91,7,1.49);
                in(MOVER);
                ring("gold",Y,8,0,7,7.61,8.06,2.45,2.57,3.07,3.25,10);
                for(int j=0;j<5;j++){
                    double a=j*Math.PI*.4, x=8+2.92*Math.cos(a),z=7+2.92*Math.sin(a);
                    tube("copper",Y,x,0,z,8.06,9.6,.38,.24,8);
                    tube("gold",Y,x,0,z,9.6,9.91,.33,.53,8);
                    crystal(x,9.91,11.67,z,.55);
                }
                in(HOT);lit(0xFFB261);
                ring("glow",Y,8,0,7,7.13,7.46,2.49,2.55,2.9,3.03,12);
                in(BOOST);lit(0xD78BFF);
                for(int j=0;j<2;j++){
                    double y=8.7+1.44*j;
                    ring("glow",Y,8,0,7,y,y+.29,3.69,3.69,3.97,3.97,12);
                }
                solid();
                break;
            }
            case LOCKER: {
                frame(true,true);
                // Raised gorget and split pauldrons on an enclosed stand.
                box("hull_dark", 3.3,5.01,7.7,12.7,12.58,10.6);
                box("gold", 4.03,5.1,7.36,4.46,12.52,7.7);
                box("gold",11.54,5.1,7.36,11.97,12.52,7.7);
                box("steel",6.21,6.06,4.1,9.79,8.84,7.08);
                box("copper",6.4,5.64,4.46,9.6,6.06,6.76);
                box("steel",5.68,8.84,3.89,10.32,10.27,7.08);
                box("gold",6.35,10.27,4.25,9.65,10.38,6.89);
                box("gold",7.85,10.39,2.14,8.15,11.62,2.31);
                box("hull_dark",7.07,10.38,5.16,8.93,10.97,6.48);
                box("steel",6.69,10.38,2.51,9.31,11.96,5.16);
                box("gold",6.64,11.38,2.31,9.36,11.61,2.51);
                box("hull_dark",6.92,10.84,2.31,9.08,11.38,2.51);
                for(int i=0;i<2;i++){
                    double x=i==0 ? 4.34 : 10.46;
                    box("gold",x,9.33,4.34,x+1.2,10.49,6.91);
                    box("steel",x,8.74,4.57,x+1.2,9.33,6.88);
                    box("copper",x,7.89,4.78,x+1.2,8.74,6.77);
                }
                crystal(8,8.33,9.92,3.63,.56);
                in(MOVER);
                ring("gold",Y,8,0,5.8,6.91,7.16,2.97,2.97,3.25,3.25,12);
                in(HOT);lit(0x82D8FF);
                tube("glow",Y,8,0,8,15.82,15.94,1.3,1.29,8);
                crystal(8,8.26,9.98,3.58,.61);
                for(int i=0;i<3;i++) {
                    double y=6.14+i*.88;
                    box("glow",4.53,y,7.15,5.33,y+.47,7.61);
                    box("glow",10.67,y,7.15,11.47,y+.47,7.61);
                }
                solid();
                break;
            }
            case TESSERACT_GENERATOR: {
                powerFrame(0xFFAF54);
                // Suspended hourglass on a paired brass fork. The rear bearings hold the rotor.
                for(int s=-1;s<=1;s+=2){
                    double x=8+3.99*s;
                    tube("gold",Y,x,0,7.4,5,5.91,1.04,.75,8);
                    tube("steel",Y,x,0,7.4,5.91,11.75,.49,.49,8);
                    tube("gold",Y,x,0,7.4,11.75,12.6,.75,1.04,8);
                    tube("copper",Z,x,8.8,0,3.5,11.77,.9,1.08,8);
                    tube("gold",Z,x,8.8,0,3.22,3.5,.63,.92,8);
                    tube("steel",Z,x,8.8,0,2.94,3.22,.27,.43,8);
                }
                tube("gold",Y,8,0,6.9,5,5.66,2.5,2.31,8);
                tube("gold",Y,8,0,6.9,11.94,12.6,2.31,2.5,8);
                tube("copper",Y,8,0,6.9,5.66,6.96,2.12,.96,8);
                tube("copper",Y,8,0,6.9,10.64,11.94,.96,2.12,8);
                crystal(8,7,10.6,6.9,1.5);
                in(MOVER);
                ring("gold",Y,8,0,6.9,8.53,9.07,1.82,1.82,2.36,2.36,12);
                for(int i=0;i<3;i++){
                    double a=i*2*Math.PI/3;
                    tube("gold",Y,8+2.37*Math.cos(a),0,6.9+2.37*Math.sin(a),8.18,9.42,.37,.37,8);
                }
                in(HOT);lit(0xFFBD58);
                tube("glow",Y,8,0,6.9,6.96,10.64,.54,.54,8);
                lit(0xFFA13F);
                ring("glow",Z,8,8.8,0,3.36,3.72,1.35,1.58,1.69,1.97,8);
                tube("glow",Z,8,8.8,0,2.71,4.06,.46,.24,8);
                for(int s=-1;s<=1;s+=2){
                    tube("glow",Z,8+3.99*s,8.8,0,2.77,2.94,.21,.26,8);
                    tube("glow",Z,8+2*s,8.8,0,1.21,2,.28,.46,8);
                }
                in(BOOST);lit(0xDB8BFF);
                ring("glow",Z,8,8.8,0,1.35,1.68,2.76,2.88,3.05,3.21,8);
                for(int i=0;i<3;i++)crystal(6.77+i*1.23,8.31,9.29,1.04,.38);
                solid();
                break;
            }
            case TESSERACT_TERMINAL: {
                powerFrame(0x57FFE4);
                // Recessed lens and a three-leaf iris seen edge-on from the side.
                tube("steel",Z,8,8.8,0,9.32,11.78,2.95,2.05,12);
                tube("hull_dark",Z,8,8.8,0,8.91,9.32,3.36,2.95,12);
                ring("copper",Z,8,8.8,0,6.37,8.91,2.87,1.78,3.73,3.24,12);
                ring("gold",Z,8,8.8,0,5.91,6.37,2.91,2.87,3.65,3.73,12);
                for(int s=-1;s<=1;s+=2){
                    double x=8+4.33*s;
                    tube("gold",Y,x,0,6.05,5,7.38,1,.62,8);
                    tube("gold",Y,x,0,6.05,10.22,12.6,.62,1,8);
                    crystal(x,7.39,10.21,6.05,.85);
                }
                crystal(8,6.95,10.65,6.85,1.25);
                in(MOVER);
                ring("steel",Z,8,8.8,0,4.78,5.29,2.2,2.54,2.77,3.08,12);
                for(int i=0;i<3;i++){
                    double a=i*2*Math.PI/3;
                    double x=8+2.44*Math.cos(a), y=8.8+2.44*Math.sin(a);
                    tube("gold",Z,x,y,0,3.96,4.78,.47,.75,8);
                    tube("copper",Z,x,y,0,3.73,3.96,.27,.4,8);
                }
                in(HOT);lit(0x5AFFD0);
                ring("glow",Z,8,8.8,0,5.38,5.67,1.84,2,2.08,2.25,12);
                tube("glow",Z,8,8.8,0,2.4,5.91,.44,.27,8);
                in(BOOST);lit(0xC290FF);
                for(int i=0;i<3;i++){
                    double a=i*2*Math.PI/3;
                    ring("glow",Z,8+1.91*Math.cos(a),8.8+1.91*Math.sin(a),0,.97,1.38,.44,.59,.78,1.03,8);
                }
                crystal(8,7.78,9.82,1.04,.74);
                solid();
                break;
            }
            case BEAM: {
                powerFrame(0x7FEAFF);
                tube("steel",Z,8,8.8,0,9.81,11.79,1.45,2.74,10);
                ring("copper",Z,8,8.8,0,8.15,9.82,2.45,1.24,3.15,1.65,12);
                ring("gold",Z,8,8.8,0,7.81,8.15,2.82,2.45,3.48,3.15,12);
                ring("steel",Z,8,8.8,0,6.48,7.77,1.84,2.45,2.28,2.82,12);
                crystal(8,7.16,10.44,6.18,1.21);
                for(int s=-1;s<=1;s+=2){
                    double x=8+4.26*s;
                    tube("gold",Y,x,0,7,5,6.22,.9,.66,8);
                    tube("copper",Y,x,0,7,6.22,11.6,.39,.39,8);
                    tube("gold",Y,x,0,7,11.6,12.6,.66,.9,8);
                    crystal(x,7.82,9.78,7,.74);
                }
                in(MOVER);
                ring("gold",Z,8,8.8,0,3.82,4.38,1.98,2.12,2.39,2.58,12);
                for(int i=0;i<3;i++) {
                    double a=i*Math.PI*2/3;
                    tube("gold",Z,8+2.69*Math.cos(a),8.8+2.69*Math.sin(a),0,3.39,4.67,.42,.53,6);
                }
                in(HOT);lit(0x77EEFF);
                tube("glow",Z,8,8.8,0,1.18,5.04,.29,.45,8);
                ring("glow",Z,8,8.8,0,2.21,2.55,1,1.12,1.22,1.33,12);
                in(BOOST);lit(0xD99CFF);
                ring("glow",Z,8,8.8,0,.52,.85,2.51,2.66,2.83,2.96,12);
                ring("glow",Z,8,8.8,0,1.29,1.67,1.6,1.78,1.86,2.02,12);
                for(int s=-1;s<=1;s+=2) crystal(8+4.26*s,7.73,9.86,7,.78);
                solid();
                break;
            }
            case BIO_LAB: {
                powerFrame(0x89E8AC);
                for(int i=-1;i<=1;i+=2){
                    double x=8+2.66*i;
                    double h=i<0?9.4:10.7;
                    tube("steel",Y,x,0,7,4.98,5.58,1.35,1.07,10);
                    tube("hull_dark",Y,x,0,7,5.57,h,.85,.85,10);
                    tube("gold",Y,x,0,7,h,h+.57,1.13,1.13,10);
                    tube("copper",Y,x,0,7,h+.57,12.62,.44,.44,8);
                    in(HOT);
                    lit(i>0 ? 0x74E8A9:0xEB9ABA);
                    tube("glow",Y,x,0,7,5.68,h-.52,.92,.92,10);
                    solid();
                    in(BODY);
                }
                tube("gold",Y,8,0,7,5.05,6.08,1.42,.64,8);
                crystal(8,5.9,9.53,7,1.21);
                in(MOVER);
                tube("copper",Y,8,0,7,9.58,12.3,.46,.46,8);
                ring("gold",Y,8,0,7,9.3,9.75,.31,.31,1.24,1.42,8);
                for(int i=-1;i<=1;i+=2) crystal(8+1.26*i,8.95,10.13,7,.37);
                in(HOT);
                lit(0x86F8AA);
                crystal(8,5.87,9.57,7,1.32);
                in(BOOST);
                lit(0xD798FF);
                ring("glow",Y,8,0,7,7.46,7.75,1.36,1.36,1.63,1.61,10);
                solid();
                break;
            }
            case RTG: {
                powerFrame(0x84EECC);
                tube("steel",Y,8,0,7,4.84,5.72,2.13,1.6,12);
                tube("hull_dark",Y,8,0,7,5.72,11.42,1.22,1.22,12);
                tube("gold",Y,8,0,7,11.42,12.2,1.62,2.44,12);
                for(int i=0;i<5;i++) {
                    double y=5.9+i*1.16;
                    tube("copper",Y,8,0,7,y,y+.35,1.86,1.98,12);
                }
                in(MOVER);
                for(int i=0;i<5;i++) {
                    double a=2*Math.PI*i/5;
                    double x=8+2.29*Math.cos(a),z=7+2.29*Math.sin(a);
                    tube("gold",Y,x,0,z,6.47,10.33,.18,.26,6);
                    tube("stud",Y,x,0,z,6.1,6.66,.31,.33,6);
                }
                in(HOT);
                lit(0x72F6B8);
                for(int i=0;i<4;i++) {
                    double y=6.28+i*1.16;
                    ring("glow",Y,8,0,7,y,y+.76,1.24,1.24,1.37,1.37,12);
                }
                in(BOOST);
                lit(0xE29DFF);
                ring("glow",Y,8,0,7,10.57,10.92,2.16,2.16,2.58,2.58,12);
                solid();
                break;
            }
            case NAQUADAH_REACTOR: {
                powerFrame(0xBC86FF);
                for (int i=0;i<3;i++) {
                    double x=5.36+2.64*i;
                    double y=i==1?7.1:6.3;
                    tube("gold",Y,x,0,7,5.05,y,.95,.63,8);
                    crystal(x,y,y+3.45,7,1.03);
                    in(HOT);
                    lit(i==1?0xFFBB6B:0xC08BFF);
                    crystal(x,y-.08,y+3.56,7,1.13);
                    solid();
                    in(BODY);
                }
                tube("copper",Y,8,0,7,11.46,12.1,2.24,2.73,12);
                in(MOVER);
                ring("gold",Y,8,0,7,10.78,11.04,1.71,1.71,2.04,2.04,12);
                for(int i=0;i<3;i++) {
                    double a=2*Math.PI*i/3;
                    tube("stud",Y,8+1.87*Math.cos(a),0,7+1.87*Math.sin(a),10.6,11.31,.33,.29,6);
                }
                in(BOOST);
                lit(0xDD95FF);
                ring("glow",Y,8,0,7,6.48,6.8,.77,.77,1.27,1.27,12);
                for(int i=0;i<2;i++){
                    double x=5.36+i*5.28;
                    ring("glow",Y,x,0,7,9.76,10.06,.47,.47,.86,.86,10);
                }
                solid();
                break;
            }
            case NAME_REMOVER: {
                frame(true);
                box("copper",4.4,5,5.15,11.6,5.9,9.85);
                box("gold",4.91,5.9,5.62,11.09,6.34,9.38);
                box("steel",5.45,6.34,6.07,10.55,6.84,8.93);
                tube("gold",Y,8,0,7.4,10.97,12.18,1.63,2.44,10);
                in(MOVER);
                tube("steel",Y,8,0,7.4,9.04,11.77,.64,.64,8);
                box("gold",5.87,8.54,6.22,10.13,9.41,8.58);
                box("hull_dark",6.29,7.86,6.5,9.71,8.54,8.3);
                in(HOT);
                lit(0xC695FF);
                ring("glow",Y,8,0,7.4,6.89,7.12,1.53,1.53,1.94,1.94,12);
                both("glow",3.52,3.91,.57,4.67,4.21,.68);
                solid();
                break;
            }
            case MODIFICATION_TABLE: {
                frame(true);
                box("gold",4.73,9.13,6.49,11.27,10.53,8.27);
                box("steel",5.59,6.16,6.39,10.41,9.74,8.24);
                box("copper",6.29,5.42,6.33,9.71,6.16,8.3);
                box("hull_dark",6.6,7.03,6.16,9.4,9.51,6.39);
                in(MOVER);
                crystal(8,7.17,9.35,5.96,1.02);
                in(HOT);
                lit(0x61FFE1);
                ring("glow",Z,8,8.22,0,5.31,5.62,1.31,1.31,1.5,1.5,12);
                both("glow",3.52,3.91,.57,4.67,4.21,.68);
                lit(0xFFC563);
                box("glow",5.02,9.46,6.31,5.55,10.07,6.49);
                box("glow",10.45,9.46,6.31,10.98,10.07,6.49);
                solid();
                break;
            }
            case AMPLIFAB: {
                powerFrame(0xFFAA41);
                tube("copper", Y, 8, 0, 7, 5, 6.6, 3.6, 3.83, 10);
                ring("gold", Y, 8, 0, 7, 6.6, 7.44, 2.36, 2.74, 3.86, 4, 10);
                tube("hull_dark", Y, 8, 0, 7, 6.61, 6.84, 2.32, 2.41, 10);
                both("gold", 3.56, 5.13, 4.89, 4.36, 12.56, 5.93);
                tube("steel", Y, 8, 0, 7, 11.68, 12.5, 1.53, 2.92, 8);
                in(MOVER);
                tube("steel", Y, 8, 0, 7, 9.38, 12.05, .87, .87, 8);
                tube("copper", Y, 8, 0, 7, 8.57, 9.44, 2.66, 2.15, 8);
                tube("gold", Y, 8, 0, 7, 8.03, 8.57, 2.29, 2.67, 8);
                in(HOT);
                lit(0xFFAA35);
                tube("glow", Y, 8, 0, 7, 6.9, 7.33, 2.27, 2.45, 10);
                both("glow", 3.72, 6.06, 4.75, 4.23, 11.32, 4.88);
                break;
            }
            case MASSFAB: {
                powerFrame(0xC078FF);
                for (int i = 0; i < 2; i++) {
                    double y = i == 0 ? 5.05 : 11.7;
                    tube("gold", Y, 8, 0, 7, y, y+.86, i == 0 ? 3.61 : 2.04, i == 0 ? 2.04 : 3.61, 10);
                }
                tube("lens", Y, 8, 0, 7, 6.54, 8.67, .08, 1.28, 6);
                tube("lens", Y, 8, 0, 7, 8.67, 11.07, 1.28, .08, 6);
                for (int i=0; i<6; i++) {
                    double a = i * Math.PI / 3;
                    double x=8+3.05*Math.cos(a), z=7+3.05*Math.sin(a);
                    in(i%2==0 ? MOVER : MOVER2);
                    double y=i%2==0?6.19:9.15;
                    tube("copper", Y, x, 0, z, y, y+1.55, .41, .63, 6);
                    tube("gold", Y, x, 0, z, y+1.55, y+2.13, .74, .25, 6);
                }
                in(HOT);
                lit(0xCE86FF);
                crystal(8, 6.43, 11.18, 7, 1.59);
                ring("glow", Y, 8, 0, 7, 8.58, 8.92, 2.08, 2.08, 3.89, 3.89, 12);
                break;
            }
            case SIPHON:
                frame(true);
                tube("gold", Y, 8, 0, 6.5, 5, 5.9, 3.1, 2.7, 10);
                tube("steel", Y, 8, 0, 6.5, 5.9, 6.5, 2.7, 2.1, 10);
                lit(0x255A8A);
                tube("glow", Y, 8, 0, 6.5, 6.5, 11, 2, 2, 10);
                solid();
                tube("gold", Y, 8, 0, 6.5, 11, 11.8, 2.4, 2.8, 10);
                tube("steel", Y, 8, 0, 6.5, 11.8, 12.6, 1.6, 1.6, 10);
                for (int side = -1; side <= 1; side += 2) {
                    tube("copper", Y, 8 + side * 3.7, 0, 7.5, 5, 11.4, .46, .46, 6);
                    tube("gold", X, 0, 11.4, 7.5, side < 0 ? 3.9 : 10.65, side < 0 ? 5.35 : 12.1, .6, .6, 6);
                }
                in(MOVER);
                ring("gold", Y, 8, 0, 6.5, 8.3, 8.93, 2.05, 2.05, 2.68, 2.68, 10);
                in(MOVER2);
                lit(0x83ECFF);
                box("glow", 7.0, 7.64, 4.19, 7.42, 8.06, 4.55);
                box("glow", 8.5, 8.43, 4.17, 8.94, 8.87, 4.57);
                box("glow", 7.64, 9.32, 4.15, 7.96, 9.64, 4.52);
                in(HOT);
                lit(0x53DFFF);
                ring("glow", Y, 8, 0, 6.5, 10.46, 10.81, 2.03, 2.03, 2.32, 2.32, 10);
                break;
            case ROCK_BREAKER:
                frame(false);
                tube("steel", Y, 8, 0, 6.1, 5, 6, 3.4, 3.1, 8);
                box("hull_dark", 6.6, 6, 4.6, 9.4, 7.2, 7.6);
                for (int side = 0; side < 2; side++) {
                    double x = side == 0 ? 4.52 : 11.48;
                    lit(side == 0 ? 0x247DC4 : 0xBA411B);
                    tube("glow", Y, x, 0, 7.5, 6.2, 11, .89, .89, 6);
                    solid();
                    tube("gold", Y, x, 0, 7.5, 5, 6.2, 1.1, 1, 6);
                    tube("gold", Y, x, 0, 7.5, 11, 12.6, 1, 1.2, 6);
                }
                in(MOVER);
                box("steel", 7.42, 10.1, 5.55, 8.58, 13.9, 6.65);
                box("gold", 5.75, 9, 4, 10.25, 10.1, 8.2);
                box("steel", 6, 8.58, 4.3, 10, 9, 7.9);
                in(HOT);
                lit(0xFFAE39);
                for (int j = 0; j < 5; j++) {
                    double x = 5 + 1.42 * j, h = 6.28 + (j % 2) * .53;
                    box("glow", x, h, 3.76, x + .35, h + .36, 4.13);
                }
                break;
            case SIFTER:
                frame(true);
                tube("copper", Y, 8, 0, 6.7, 5, 7.12, 1.5, 3.5, 8);
                ring("gold", Y, 8, 0, 6.7, 7.12, 7.49, 2.6, 2.6, 3.68, 3.68, 8);
                for (int i = 0; i < 2; i++) {
                    double h = 8.15 + 2.06 * i;
                    in(i == 0 ? MOVER : MOVER2);
                    box("gold", 4.1, h, 3.2, 11.9, h + .62, 3.91);
                    box("gold", 4.1, h, 9.6, 11.9, h + .62, 10.3);
                    for (int j = 0; j < 7; j++) {
                        double x = 4.2 + j * 1.21;
                        box("steel", x, h + .15, 3.91, x + .36, h + .52, 9.6);
                    }
                    lit(i == 0 ? 0x9473C7 : 0x5396AD);
                    for (int j = 0; j < 3; j++) crystal(5.4 + 2.5 * j, h + .55, h + 1.54, 5.0 + j, .55);
                    solid();
                }
                in(HOT);
                lit(0xD6A0FF);
                for (int j = 0; j < 4; j++) crystal(5.4 + j * 1.7, 7.5, 8.09, 5.1, .25);
                for (int j = 0; j < 3; j++) crystal(6.1 + 1.92 * j, 8.85, 10, 3.67, .4);
                ring("glow", Y, 8, 0, 6.7, 6.43, 6.68, 3.18, 3.38, 3.28, 3.48, 8);
                break;
            case ORE_WASHER:
                frame(false);
                tube("copper", Z, 8, 8.85, 0, 9, 11.7, 2.9, 2.9, 12);
                ring("gold", Z, 8, 8.85, 0, 3, 3.6, 2.61, 2.61, 3.41, 3.41, 12);
                tube("steel", Z, 8, 8.85, 0, 2.69, 3.6, .86, .86, 8);
                in(MOVER);
                lit(0x218582);
                tube("glow", Z, 8, 8.85, 0, 3.72, 9, 2.95, 2.95, 12);
                solid();
                box("gold", 5.62, 8.53, 3.21, 10.38, 9.17, 3.68);
                box("steel", 7.68, 6.5, 3.15, 8.32, 11.2, 3.18);
                in(MOVER2);
                lit(0x80EFD9);
                box("glow", 6.58, 7.54, 2.15, 6.96, 7.92, 2.49);
                box("glow", 9.31, 8.03, 2.15, 9.67, 8.39, 2.50);
                box("glow", 6.18, 9.37, 2.23, 6.41, 9.60, 2.46);
                in(HOT);
                lit(0x8BFFEB);
                tube("glow", Z, 8, 8.85, 0, 2.4, 2.69, .48, .53, 8);
                break;
            case SKYWELL:
                frame(false);
                // Twin glass columns, a high compression bridge, and a levitating drop.
                for (int side = 0; side < 2; side++) {
                    double x = side == 0 ? 5.05 : 10.95;
                    tube("gold", Y, x, 0, 6.1, 5, 5.75, 1.8, 1.55, 8);
                    tube("steel", Y, x, 0, 6.1, 5.75, 6.05, 1.55, 1.4, 8);
                    lit(side == 0 ? 0x248FB0 : 0x7554C0);
                    tube("glow", Y, x, 0, 6.1, 6.05, 10.65, 1.25, 1.25, 8);
                    solid();
                    tube("gold", Y, x, 0, 6.1, 10.65, 11.35, 1.65, 1.1, 8);
                    tube("copper", Y, x, 0, 6.1, 11.35, 12.25, .65, .65, 8);
                    for (int j = 0; j < 3; j++) {
                        ring("steel", Y, x, 0, 6.1, 6.7 + 1.4 * j, 6.96 + 1.4 * j, 1.26, 1.26, 1.42, 1.42, 8);
                    }
                }
                tube("copper", X, 0, 11.9, 6.1, 5.62, 10.38, .54, .54, 8);
                box("gold", 7.25, 11.15, 5.3, 8.75, 12.55, 6.9);
                bubbles(MOVER, 0xA0F1FF, 4.55, 7.1, 5.55, 4.05, 4.25);
                bubbles(MOVER2, 0xD1A0FF, 10.45, 7.1, 11.45, 4.05, 4.25);
                in(HOT);
                lit(0x9DF6FF);
                crystal(8, 6.65, 10.3, 3.65, .98);
                break;
            case ELECTROLYZER:
                frame(false);
                lit(0x2C50A0);
                box("glow", 3.1, 5, 1.6, 12.9, 7, 11.7);
                solid();
                tube("copper", Y, 5.2, 0, 5.6, 6, 12.6, .9, .9, 6);
                tube("steel", Y, 10.8, 0, 5.6, 6, 12.6, .9, .9, 6);
                bubbles(MOVER, 0xB8D8FF, 4.4, 7.4, 11.6, 3, 9);
                in(HOT);
                lit(0xE0B0FF);
                for (int k = 0; k < 6; k++) {
                    turn(Z, 6.4 + k * .65, 9.2 + (k % 2) * 1, 0, k % 2 == 0 ? 50 : -50);
                    box("glow", 5.8 + k * .65, 9 + (k % 2), 5.4, 7 + k * .65, 9.4 + (k % 2), 5.8);
                }
                break;
            case CENTRIFUGE:
                frame(false);
                tube("steel", Y, 8, 0, 6.4, 5, 5.8, 3.2, 3, 10);
                in(MOVER);
                tube("steel", Y, 8, 0, 6.4, 6, 11, 2.7, 2.7, 10);
                tube("gold", Y, 8, 0, 6.4, 6.3, 7.1, 3, 3, 10);
                tube("gold", Y, 8, 0, 6.4, 9.9, 10.7, 3, 3, 10);
                tube("gold", Y, 8, 0, 6.4, 11, 12.4, .8, .8, 6);
                lit(VIOLET);
                for (int k = 0; k < 4; k++) {
                    turn(Y, 8, 0, 6.4, 90 * k);
                    box("glow", 7.3, 7.4, 8.8, 8.7, 9.6, 9.2);
                }
                break;
            case HEATER:
            case COOLER: {
                boolean hot = kind == SoloKind.HEATER;
                frame(false);
                if (hot) {
                    lit(0x7A2408);
                    box("glow", 3.1, 5, 1.8, 12.9, 6, 11.7);
                    for (int p = 0; p < 2; p++) {
                        in(p == 0 ? BODY : HOT);
                        if (p == 0) solid();
                        else lit(ORANGE);
                        double g = p == 0 ? 0 : .06;
                        for (int k = 0; k < 4; k++) {
                            box(p == 0 ? "copper" : "glow", 4.2 - g, 6.6 + 1.4 * k - g, 4.4 - g, 11.8 + g, 7.3 + 1.4 * k + g, 5.2 + g);
                            if (k < 3) box(p == 0 ? "copper" : "glow", (k % 2 == 0 ? 11 : 4.2) - g, 7.3 + 1.4 * k, 4.4 - g, (k % 2 == 0 ? 11.8 : 5) + g, 8 + 1.4 * k, 5.2 + g);
                        }
                    }
                    break;
                }
                box("steel", 4.4, 5, 3, 11.6, 6, 9.4);
                lit(CYAN);
                box("glow", 5.2, 6, 3.8, 10.8, 6.8, 8.6);
                crystal(4.2, 9.6, 13.4, 3.4, .7);
                crystal(11.8, 9.6, 13.4, 3.4, .7);
                in(MOVER);
                lit(LIT);
                front(glyph(), 6, 7.5, 10, 11.5, 6);
                quad(glyph(), 6, 11.5, 6.1, 0, 0, 6, 7.5, 6.1, 0, 16, 10, 7.5, 6.1, 16, 16, 10, 11.5, 6.1, 16, 0);
                break;
            }
            case HAMMER:
                frame(false);
                box("steel", 6.4, 5, 4.4, 9.6, 6, 8.2);
                box("steel", 4.8, 6, 3.8, 11.2, 7.2, 8.8);
                in(MOVER);
                box("steel", 5.4, 9.4, 4.2, 10.6, 11.6, 8.4);
                both("gold", 4.8, 9.2, 4, 5.8, 11.8, 8.6);
                box("gold", 7.4, 11.6, 5.6, 8.6, 13, 7);
                in(HOT);
                lit(ORANGE);
                box("glow", 6.6, 7.2, 5.2, 9.4, 7.8, 7.4);
                break;
            case PRINTER:
                frame(false);
                for (int k = 0; k < 4; k++) {
                    double x = k % 2 == 0 ? 4.2 : 11.2, z = k < 2 ? 2.6 : 9.4;
                    box("gold", x, 5, z, x + .6, 12.5, z + .6);
                }
                box("steel", 4.6, 5, 3, 11.4, 5.5, 9.6);
                lit(0x9040E0);
                box("glow", 6.4, 5.5, 4.6, 9.6, 7.2, 7.8);
                in(MOVER);
                solid();
                box("gold", 7, 9.4, 5.2, 9, 11, 7.2);
                box("steel", 7.7, 8.4, 5.9, 8.3, 9.4, 6.5);
                in(BODY);
                box("steel", 4.4, 11, 5.8, 11.6, 11.6, 6.6);
                in(HOT);
                lit(0xE8B0FF);
                box("glow", 6.4, 7.2, 4.6, 9.6, 7.5, 7.8);
                break;
            case FERMENTER:
                frame(false);
                lit(0x3C8418);
                box("glow", 3.1, 5, 1.6, 12.9, 7.2, 11.7);
                lit(0x8CE048);
                box("glow", 7.7, 7.2, 5.6, 8.3, 9.6, 6.2);
                for (int s = -1; s <= 1; s += 2) {
                    turn(Z, 8, 9.4, 0, s * 32);
                    box("glow", s < 0 ? 5.2 : 8, 9.2, 5.1, s < 0 ? 8 : 10.8, 9.8, 6.7);
                }
                still();
                bubbles(MOVER, 0xC8FF90, 3.8, 7.4, 12.2, 2.6, 10);
                break;
            case BREWER:
                frame(false);
                flask(5.4, 5.6, 1.9, 5.8, 0xB050FF);
                flask(10.6, 5.6, 1.9, 5.8, 0x50C8F0);
                lit(0x7A2408);
                box("glow", 3.4, 5, 9.4, 12.6, 5.8, 11.6);
                bubbles(MOVER, 0xF0C8FF, 4.4, 9.4, 11.6, 5, 6.2);
                break;
            case FREEZER:
                frame(false);
                lit(0x58C4F4);
                crystal(8, 4.6, 11.2, 8.4, 2);
                crystal(5.4, 4.6, 9, 8.6, 1.2);
                crystal(10.8, 4.6, 9.6, 8.8, 1.3);
                solid();
                box("steel", 4.4, 5, 2.4, 11.6, 5.6, 10.6);
                in(MOVER);
                lit(LIT);
                front(glyph(), 5.6, 6.4, 10.4, 11.2, 4.4);
                quad(glyph(), 5.6, 11.2, 4.5, 0, 0, 5.6, 6.4, 4.5, 0, 16, 10.4, 6.4, 4.5, 16, 16, 10.4, 11.2, 4.5, 16, 0);
                break;
            case IMPLOSION:
                frame(false);
                both("gold", 3.2, 8, 5.2, 4.8, 9.6, 6.8);
                box("gold", 7.2, 5, 5.2, 8.8, 6, 6.8);
                box("gold", 7.2, 11.6, 5.2, 8.8, 12.6, 6.8);
                in(MOVER);
                lit(0x7020C8);
                crystal(8, 6.9, 10.9, 6, 1.3);
                in(MOVER2);
                lit(0xD080FF);
                ring("glow", Z, 8, 8.8, 0, 5.8, 6.2, 2.5, 2.5, 2.9, 2.9, 12);
                break;
            case ROLLER:
                frame(false);
                both("gold", 3.1, 5, 3, 4.1, 12.4, 8);
                box("belt", 4.1, 5, 2, 11.9, 5.8, 9.4);
                in(HOT);
                lit(VIOLET);
                box("glow", 4.4, 8.35, 1.9, 11.6, 8.95, 8.6);
                in(MOVER);
                roll(11, 5.4);
                in(MOVER2);
                roll(6.35, 5.4);
                break;
            case PLATER:
                frame(false);
                lit(0xD860C0);
                box("glow", 3.1, 5, 1.5, 12.9, 6.1, 11.7);
                solid();
                for (int s = 0; s < 2; s++) {
                    tube("copper", Y, s == 0 ? 4 : 12, 0, 8.9, 5, 12.6, .7, .7, 8);
                    ring("gold", Y, s == 0 ? 4 : 12, 0, 8.9, 11, 11.7, .6, .6, 1.1, 1.1, 8);
                }
                in(MOVER);
                for (int k = 0; k < 3; k++) {
                    solid();
                    box("steel", 3.9, 7 + 1.75 * k, 2.4, 12.1, 7.6 + 1.75 * k, 8);
                    lit(0xF9A2E7);
                    box("glow", 4.2, 7.12 + 1.75 * k, 2.1, 11.8, 7.48 + 1.75 * k, 2.4);
                }
                in(HOT);
                for (int k = 0; k < 4; k++) box("glow", 4.9 + 1.9 * k, 6.1, 1.8, 5.2 + 1.9 * k, 7.2 + .9 * (k % 2), 2.05);
                break;
            case MOLDER:
                frame(false);
                for (int k = 0; k < 3; k++) {
                    double r = 3.3 - .6 * k, y = 5 + 1.05 * k;
                    box("gold", 8 - r, y, 5.4 - r, 8 + r, y + .6, 5.4 + r);
                    lit(VIOLET);
                    box("glow", 8 - r + .25, y + .6, 5.4 - r + .25, 8 + r - .25, y + 1.05, 5.4 + r - .25);
                    solid();
                }
                in(MOVER);
                tube("steel", Y, 8, 0, 5.4, 11.2, 14.4, 1.2, 1.2, 8);
                box("gold", 5.7, 10.2, 3.1, 10.3, 11.3, 7.7);
                box("steel", 6.1, 9.9, 3.5, 9.9, 10.2, 7.3);
                in(HOT);
                lit(ORANGE);
                box("glow", 6.4, 8.15, 3.8, 9.6, 8.5, 7);
                break;
            case WORKTABLE:
                frame(false);
                box("timber", 3.1, 5, 1.6, 12.9, 12.6, 11.8);
                for (int k = 0; k < 3; k++) {
                    box("timber", 3.7, 5.3 + 2.4 * k, .9, 12.3, 7.3 + 2.4 * k, 1.6);
                    box("gold", 7, 6.1 + 2.4 * k, .5, 9, 6.6 + 2.4 * k, .9);
                }
                both("timber", .5, 5.2, 3.6, .8, 11.9, 4.8);
                both("timber", .5, 5.2, 11.2, .8, 11.9, 12.4);
                in(MOVER);
                for (int k = 0; k < 9; k++) {
                    double x = 4.2 + 2.6 * (k % 3), z = 4.2 + 2.6 * (k / 3);
                    lit(k % 2 == 0 ? 0xD890FF : 0x9040D0);
                    box("glow", x, 14.75, z, x + 2.3, 15.1, z + 2.3);
                }
                break;
            case VAT:
                frame(false);
                lit(0x2C6018);
                box("glow", 3.1, 5, 2.4, 12.9, 11.2, 11.7);
                solid();
                box("steel", 3.1, 11.2, 2, 12.9, 11.7, 11.8);
                in(MOVER);
                culture(5, 6.6, 1);
                culture(10.6, 8.3, 1.25);
                culture(7.4, 10, .6);
                in(MOVER2);
                culture(7.9, 7.1, 1);
                culture(6.1, 8.9, 1.4);
                culture(11.5, 6, .5);
                culture(9, 9.8, .5);
                in(HOT);
                lit(0xE0FFA0);
                for (int k = 0; k < 5; k++) box("glow", 4 + 1.9 * k, 5.6 + 1.7 * (k * 2 % 3), 1.7, 4.35 + 1.9 * k, 5.95 + 1.7 * (k * 2 % 3), 2);
                break;
            case ALGAE:
                frame(false);
                lit(0x1C5A50);
                box("glow", 3.1, 5, 1.7, 12.9, 6.2, 11.7);
                solid();
                both("steel", 3.1, 6.2, 9.8, 3.7, 12.6, 10.4);
                box("hull_dark", 3.1, 6.2, 10.6, 12.9, 12.6, 11.8);
                stalk(MOVER, 4.9, 3.6, 9.6);
                stalk(MOVER, 11.1, 3.6, 9.2);
                stalk(MOVER2, 8, 4.4, 11.6);
                stalk(MOVER2, 6.4, 7.4, 10.6);
                stalk(MOVER, 9.7, 7.6, 11.2);
                in(HOT);
                lit(0xFFF0A0);
                box("glow", 3.6, 12.1, 2.4, 12.4, 12.45, 3.2);
                break;
            case APIARY:
                frame(false);
                box("timber", 3.1, 5, 4.4, 12.9, 12.6, 11.8);
                comb(8, 10.5);
                comb(5.75, 6.95);
                comb(10.25, 6.95);
                in(MOVER);
                bee(4.6, 10.6, 1.7);
                bee(11, 9.4, 1.3);
                in(MOVER2);
                bee(8, 8.6, 1.5);
                break;
            case REGULATOR:
                frame(false);
                box("hull_dark", 5.7, 5, 5.2, 10.3, 12.6, 6.4);
                for (int s = 0; s < 2; s++) {
                    double x = s == 0 ? 11.6 : 4.4;
                    solid();
                    tube("steel", Y, x, 0, 5.4, 5, 12.6, .9, .9, 8);
                    lit(s == 0 ? CYAN : ORANGE);
                    for (int k = 0; k < 4; k++) ring("glow", Y, x, 0, 5.4, 5.7 + 1.65 * k, 6.7 + 1.65 * k, .8, .8, 1.25, 1.25, 8);
                }
                solid();
                box("gold", 6.6, 5, 3.6, 9.4, 12.2, 5.2);
                box("hull_dark", 7, 5.4, 3.4, 9, 11.8, 3.6);
                lit(0xFF6068);
                tube("glow", Z, 8, 6.5, 0, 2.9, 3.4, .95, .95, 8);
                box("glow", 7.65, 6.5, 3.1, 8.35, 8.6, 3.4);
                in(MOVER);
                box("glow", 7.65, 8, 3, 8.35, 10, 3.35);
                lit(LIT);
                solid();
                box("gold", 6.9, 9.8, 2.8, 9.1, 10.2, 3.1);
                break;
            case TRANSPOSER:
                frame(false);
                ring("gold", Z, 8, 8.8, 0, 2, 4.2, 2.9, 2.9, 3.8, 3.6, 12);
                lit(VIOLET);
                ring("glow", Z, 8, 8.8, 0, 2.5, 3.8, 2.6, 2.6, 2.95, 2.95, 12);
                solid();
                box("hull_dark", 4.6, 5.4, 6.6, 11.4, 12.2, 7);
                in(MOVER);
                for (int k = 0; k < 3; k++) {
                    turn(Z, 8, 8.8, 0, 60 * k);
                    box("steel", 5.3, 8.5, 2.9, 10.7, 9.1, 3.4);
                }
                still();
                tube("gold", Z, 8, 8.8, 0, 2.5, 3.5, .9, .9, 8);
                in(MOVER2);
                lit(0xE0A0FF);
                ring("glow", Z, 8, 8.8, 0, 5, 5.4, 1.5, 1.5, 1.9, 1.9, 6);
                in(HOT);
                crystal(8, 6.6, 11, 5.6, 1);
                break;
            case INFUSER:
                frame(false);
                tube("hull", Y, 8, 0, 6, 5, 5.8, 3.6, 3.4, 8);
                ring("gold", Y, 8, 0, 6, 5.7, 6.2, 2.3, 2.3, 3.1, 3.1, 8);
                lit(VIOLET);
                tube("glow", Y, 8, 0, 6, 5.8, 6, 2.3, 2.3, 8);
                solid();
                for (int k = 0; k < 4; k++) {
                    turn(Y, 8, 0, 6, 90 * k + 45);
                    box("gold", 7.6, 5.8, 9, 8.4, 7.6, 9.6);
                    lit(0xE0A0FF);
                    box("glow", 7.7, 7.6, 9.1, 8.3, 8.1, 9.5);
                    solid();
                }
                still();
                in(MOVER);
                lit(0xC860FF);
                crystal(8, 6.8, 11.6, 6, 1.5);
                in(MOVER2);
                for (int k = 0; k < 4; k++) {
                    turn(Y, 8, 0, 6, 90 * k);
                    lit(k % 2 == 0 ? 0x60E0FF : 0xFFB040);
                    box("glow", 7.75, 9.6, 8.3, 8.25, 10.1, 8.8);
                }
                still();
                in(HOT);
                lit(0xF0C8FF);
                tube("glow", Y, 8, 0, 6, 6, 12.6, .3, .3, 6);
                break;
            case ANALYZER:
                frame(false);
                ring("steel", Z, 8, 8.8, 0, 3.4, 8.6, 1.6, 1.6, 3, 2.2, 10);
                ring("gold", Z, 8, 8.8, 0, 1.6, 3.6, 2.6, 2.6, 3.6, 3.4, 10);
                lit(LIT);
                tube("lens", Z, 8, 8.8, 0, 2.4, 2.8, 2.65, 2.65, 10);
                solid();
                box("gold", 10.6, 5, 2, 12, 7, 3.4);
                box("gold", 4, 5, 2, 5.4, 7, 3.4);
                in(MOVER);
                lit(0xFFC0F4);
                box("glow", 5.9, 8.6, 2.1, 10.1, 9, 2.35);
                in(HOT);
                lit(0xFFE0FF);
                box("glow", 7.8, 6.7, 2, 8.2, 10.9, 2.05);
                break;
            case REPLICATOR:
                frame(false);
                tube("steel", X, 0, 8.8, 8.6, 3.1, 12.9, .8, .8, 8);
                lit(0x7030C0);
                box("glow", 3.2, 5, 9.6, 12.8, 12.4, 10.2);
                in(MOVER);
                panel(8.1, 8.6, 3.2);
                in(MOVER2);
                panel(3.8, 5.6, 5);
                in(HOT);
                lit(0xF0C8FF);
                crystal(8, 6.6, 11, 7.4, 1.1);
                break;
            case FORESTER: {
                frame(false);
                // a saw over a bench, with a pot of glass and a jar of sap beside it
                box("timber", 3.1, 5, 2.2, 12.9, 6, 11.8);
                for (int i = 0; i < 4; i++) box("hull_dark", 3.1 + 2.5 * i, 6, 2.2, 3.25 + 2.5 * i, 6.05, 11.8);
                lit(0x2E5A1C);
                box("glow", 3.2, 6, 11.4, 12.8, 12.5, 11.8);
                lit(0x9FD66B);
                for (int i = 0; i < 3; i++) box("glow", 4.6 + 2.9 * i, 8.4 + (i == 1 ? 1.4 : 0), 11.2, 5.4 + 2.9 * i, 11.6, 11.4);
                solid();
                box("hull_dark", 5.6, 6, 7, 10.4, 7, 11);
                for (int i = 0; i < 3; i++) tube("timber", X, 0, 6.7 + (i == 1 ? 1.1 : 0), 4.2 + .75 * i, 5.4, 10.6, .55, .55, 8);
                tube("copper", Y, 4.4, 0, 8.8, 6, 8.6, 1.1, 1.25, 10);
                lit(ORANGE);
                tube("glow", Y, 4.4, 0, 8.8, 8.6, 8.7, 1, 1, 10);
                solid();
                flask(11.6, 8.8, 1.1, 3.4, 0x9FD66B);
                in(MOVER);
                gear("steel", Z, 8, 8.6, 0, 7.4, 7.8, 2.5, 14, .45);
                tube("gold", Z, 8, 8.6, 0, 7.2, 8, .7, .7, 8);
                in(MOVER2);
                box("timber", 3.6, 11.4, 5, 5.6, 12.6, 7);
                box("timber", 10.4, 11.2, 5, 12.4, 12.6, 7);
                in(HOT);
                lit(0xC8F090);
                ring("glow", Z, 8, 8.6, 0, 7.9, 8.1, 1, 1, 1.35, 1.35, 12);
                in(BOOST);
                lit(0xB66BFF);
                ring("glow", Z, 8, 8.6, 0, 8.1, 8.3, 2.8, 2.8, 3.1, 3.1, 16);
                solid();
                break;
            }
            case SPLICER: {
                frame(false);
                // two blades that cross over a bed, with a seam of light
                lit(0x5A1C28);
                box("glow", 4.4, 6.8, 11.4, 11.6, 11.4, 11.8);
                solid();
                box("steel", 4, 5, 3, 12, 6.2, 11);
                box("gold", 4.4, 6.2, 3.4, 11.6, 6.6, 10.6);
                lit(0xFF7A8C);
                box("glow", 7.7, 6.6, 3.6, 8.3, 6.75, 10.4);
                solid();
                for (int s = 0; s < 2; s++) box("hull_dark", s == 0 ? 3.1 : 11.7, 5, 6, s == 0 ? 4.3 : 12.9, 12.6, 8);
                tube("gold", X, 0, 12, 7, 3.1, 12.9, .6, .6, 8);
                in(MOVER);
                gear("steel", Z, 8, 9, 0, 8.4, 8.7, 2.3, 10, .7);
                in(MOVER2);
                tube("steel", Y, 5.6, 0, 7, 9, 12, .5, .5, 8);
                tube("steel", Y, 10.4, 0, 7, 9, 12, .5, .5, 8);
                tube("gold", Y, 5.6, 0, 7, 8, 9, .1, .9, 8);
                tube("gold", Y, 10.4, 0, 7, 8, 9, .1, .9, 8);
                in(HOT);
                lit(0xFFC0C8);
                crystal(8, 6.8, 9.6, 6.2, .8);
                in(BOOST);
                lit(0xB66BFF);
                ring("glow", Z, 8, 9, 0, 8.8, 9, 1.2, 1.2, 1.6, 1.6, 12);
                solid();
                break;
            }
            case SOUL_VESSEL: {
                frame(true);
                // a wisp held in a cage of bone and brass
                tube("hull_dark", Y, 8, 0, 6.4, 4.9, 5.8, 3.4, 2.8, 12);
                tube("gold", Y, 8, 0, 6.4, 5.8, 6.2, 2.9, 2.5, 12);
                tube("gold", Y, 8, 0, 6.4, 11.8, 12.2, 1.6, 2, 12);
                tube("hull_dark", Y, 8, 0, 6.4, 12.2, 12.7, 1.4, .5, 12);
                in(MOVER);
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3;
                    for (int k = 0; k < 5; k++) {
                        double h = 6.2 + 1.12 * k, r0 = 2.4 + .7 * Math.sin((k + .5) * Math.PI / 5.4);
                        tube("steel", Y, 8 + r0 * Math.cos(a), 0, 6.4 + r0 * Math.sin(a), h, h + 1.2, .22, .22, 6);
                    }
                }
                in(MOVER2);
                lit(0x74E0E8);
                crystal(8, 7.2, 10.6, 6.4, 1.05);
                box("glow", 7.3, 9.2, 5.35, 7.7, 9.6, 5.6);
                box("glow", 8.3, 9.2, 5.35, 8.7, 9.6, 5.6);
                in(HOT);
                lit(0xD0FFFF);
                ring("glow", Y, 8, 0, 6.4, 6.2, 6.4, 1.5, 1.5, 2, 2, 12);
                in(BOOST);
                lit(0xB66BFF);
                ring("glow", Y, 8, 0, 6.4, 8.8, 9, 3.3, 3.3, 3.6, 3.6, 16);
                solid();
                break;
            }
            case LECTERN: {
                frame(false);
                // a book that lies open on a stand, a quill over it and a candle on either side
                tube("hull_dark", Y, 8, 0, 8, 5, 5.8, 2.6, 2, 12);
                tube("gold", Y, 8, 0, 8, 5.8, 6.2, 2.1, 1.7, 12);
                tube("hull_dark", Y, 8, 0, 8, 6.2, 7.4, 1, 1, 10);
                turn(X, 0, 8, 7.4, -30);
                box("timber", 3.9, 7.4, 4.4, 12.1, 7.9, 10.4);
                both("gold", 3.7, 7.3, 4.2, 4.4, 8.05, 5);
                both("gold", 3.7, 7.3, 9.8, 4.4, 8.05, 10.6);
                box("hull_dark", 4.4, 7.9, 4.8, 11.6, 8.15, 10);
                lit(0xF4E2BC);
                box("glow", 4.7, 8.15, 5, 7.9, 8.7, 9.8);
                box("glow", 8.1, 8.15, 5, 11.3, 8.7, 9.8);
                lit(0x6A4A68);
                for (int s = 0; s < 2; s++) for (int i = 0; i < 5; i++) box("glow", 5.1 + 3.4 * s, 8.7, 5.5 + .85 * i, 7.5 + 3.4 * s - (i % 3 == 2 ? 1 : 0), 8.74, 5.8 + .85 * i);
                solid();
                box("gold", 7.8, 8.1, 4.9, 8.2, 8.8, 9.9);
                still();
                for (int s = 0; s < 2; s++) {
                    double x = s == 0 ? 3.9 : 12.1;
                    tube("gold", Y, x, 0, 4, 5, 5.4, .8, .6, 8);
                    lit(0xFFF2DC);
                    tube("glow", Y, x, 0, 4, 5.4, 7 + s * .6, .42, .4, 8);
                    solid();
                }
                in(HOT);
                lit(0xFFB040);
                crystal(3.9, 7, 8.3, 4, .34);
                crystal(12.1, 7.6, 8.9, 4, .34);
                in(MOVER);
                lit(0x8FB8FF);
                box("glow", 5.6, 9.8, 7, 6.2, 10.4, 7.15);
                box("glow", 7.8, 10.6, 7.4, 8.4, 11.2, 7.55);
                lit(0xFFD98A);
                box("glow", 9.7, 9.6, 7.2, 10.3, 10.2, 7.35);
                box("glow", 6.8, 11, 7.8, 7.2, 11.4, 7.95);
                in(MOVER2);
                solid();
                turn(Z, 8.4, 9.4, 0, -28);
                tube("gold", Y, 8.4, 0, 6.6, 9, 9.8, .08, .16, 6);
                lit(0xE8F0FF);
                box("glow", 8.2, 9.8, 6.5, 8.95, 12, 6.7);
                still();
                in(BOOST);
                lit(0xB66BFF);
                ring("glow", Y, 8, 0, 7.4, 9.2, 9.4, 3.3, 3.3, 3.6, 3.6, 16);
                solid();
                break;
            }
            case PAINTER: {
                frame(false);
                // a framed picture, half drawn, and the brush that draws it
                box("timber", 4.2, 5.6, 8.4, 11.8, 12.4, 9);
                both("gold", 3.8, 5.2, 8, 4.4, 12.6, 9.2);
                box("gold", 3.8, 5.2, 8, 12.2, 5.8, 9.2);
                box("gold", 3.8, 12, 8, 12.2, 12.6, 9.2);
                lit(0x3A2450);
                box("glow", 3.2, 5.2, 11.4, 12.8, 12.5, 11.8);
                lit(0xE79CFF);
                box("glow", 4.6, 9.6, 8.25, 7.4, 11.8, 8.4);
                lit(0x7FD8FF);
                box("glow", 7.4, 9.6, 8.25, 11.4, 11.8, 8.4);
                lit(0xFFC860);
                box("glow", 4.6, 7.6, 8.25, 9, 9.6, 8.4);
                solid();
                int[] pots = { 0xE79CFF, 0x7FD8FF, 0xFFC860, 0x9CF05A };
                for (int i = 0; i < 4; i++) {
                    tube("hull_dark", Y, 4.6 + 2.27 * i, 0, 3.6, 5, 6.2, .8, .9, 8);
                    lit(pots[i]);
                    tube("glow", Y, 4.6 + 2.27 * i, 0, 3.6, 6.2, 6.3, .7, .7, 8);
                    solid();
                }
                in(MOVER);
                turn(X, 0, 8.4, 7, -32);
                tube("timber", Z, 8, 8.4, 0, 3.4, 6.4, .28, .28, 6);
                tube("gold", Z, 8, 8.4, 0, 6.4, 7, .38, .38, 6);
                lit(0xE79CFF);
                tube("glow", Z, 8, 8.4, 0, 7, 8, .42, .08, 6);
                still();
                in(HOT);
                lit(0xFFE8FF);
                box("glow", 4.4, 5.8, 8.2, 11.6, 6, 8.35);
                in(BOOST);
                lit(0xB66BFF);
                box("glow", 4.4, 11.8, 8.2, 11.6, 12, 8.35);
                solid();
                break;
            }
            case WARD: {
                frame(true);
                tube("steel", Y, 8, 0, 7, 4.9, 5.7, 3.3, 2.7, 12);
                tube("gold", Y, 8, 0, 7, 5.7, 6.1, 2.8, 2.4, 12);
                // a watching eye between four thorns
                for (int i = 0; i < 4; i++) {
                    double a = Math.PI * (i * .5 + .25), x = 8 + 2.9 * Math.cos(a), z = 7 + 2.9 * Math.sin(a);
                    tube("hull_dark", Y, x, 0, z, 5.4, 9, .5, .34, 6);
                    tube("gold", Y, x, 0, z, 8.7, 9.2, .55, .55, 6);
                    tube("steel", Y, x, 0, z, 9.2, 12.4, .42, .06, 6);
                }
                in(MOVER);
                ring("gold", Z, 8, 9, 0, 6.6, 7.4, 1.9, 1.9, 2.45, 2.45, 16);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    tube("steel", Z, 8 + 2.7 * Math.cos(a), 9 + 2.7 * Math.sin(a), 0, 6.75, 7.25, .3, .3, 6);
                }
                in(MOVER2);
                tube("hull_dark", Y, 8, 0, 7, 8, 10, .5, .5, 8);
                in(HOT);
                lit(0xA8B4FF);
                crystal(8, 7.2, 10.8, 7, 1.15);
                ring("glow", Y, 8, 0, 7, 6.1, 6.35, 1.5, 1.5, 1.95, 1.95, 12);
                in(BOOST);
                lit(0xB66BFF);
                ring("glow", Y, 8, 0, 7, 11.6, 11.85, 2.7, 2.7, 3.05, 3.05, 16);
                solid();
                break;
            }
            case CHARGER:
                frame(false);
                for (int s = 0; s < 2; s++) {
                    double x = s == 0 ? 4.7 : 11.3;
                    tube("copper", Y, x, 0, 5.4, 5, 12.6, .9, .9, 8);
                    for (int k = 0; k < 4; k++) ring("gold", Y, x, 0, 5.4, 5.5 + 1.75 * k, 6.2 + 1.75 * k, .8, .8, 1.4, 1.4, 8);
                }
                box("steel", 6.6, 5, 4, 9.4, 5.6, 6.8);
                in(MOVER);
                lit(0xD289FF);
                crystal(8, 5.9, 12, 5.4, 1.4);
                in(HOT);
                lit(0xF4D8FF);
                for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 3; k++) {
                    turn(Z, 8 + s * (1.3 + .7 * k), 9 + (k == 1 ? .5 : 0), 0, k % 2 == 0 ? 40 * s : -40 * s);
                    box("glow", 7.5 + s * (1.3 + .7 * k), 8.88 + (k == 1 ? .5 : 0), 5.2, 8.5 + s * (1.3 + .7 * k), 9.12 + (k == 1 ? .5 : 0), 5.5);
                }
                still();
                break;
            case STATION:
                frame(false);
                box("timber", 3.1, 5, 7.6, 12.9, 12.6, 8.4);
                box("gold", 3.5, 11.6, 4.6, 12.5, 12.1, 5.2);
                box("steel", 3.4, 5, 2, 12.6, 5.8, 7.4);
                wrench(MOVER, 5);
                wrench(MOVER2, 8);
                wrench(MOVER, 11);
                in(HOT);
                lit(0xF9A2E7);
                box("glow", 3.8, 5.8, 2.6, 12.2, 6, 3);
                break;
            default:
                frame(false);
        }
        still();
    }

    // ---- drawing --------------------------------------------------------------------------------------------------------

    /** As Minecraft shades blocks' sides. */
    static float shade(float nx, float ny, float nz) {
        double s = ny > 0 ? .80 + .20 * ny : .80 + .32 * ny;
        return (float) (s - .16 * Math.abs(nx) * (1 - Math.abs(ny)));
    }

    /**
     * Puts a part's quads into the tessellator, turned to a facing (2 to 5) at x, y, z. which: 0 those lit by the world, 1
     * those with their own light, 2 both, with their brightness set.
     */
    void draw(int p, int facing, double x, double y, double z, int which, int brightness) {
        Tessellator t = Tessellator.instance;
        for (Quad q : parts[p]) {
            if (which < 2 && q.glow != (which == 1)) continue;
            float nx = facing == 4 ? q.nz : facing == 5 ? -q.nz : facing == 3 ? -q.nx : q.nx, nz = facing == 4 ? -q.nx : facing == 5 ? q.nx : facing == 3 ? -q.nz : q.nz;
            float s = q.glow ? 1 : shade(nx, q.ny, nz);
            if (which == 2) t.setBrightness(q.glow ? 0xF000F0 : brightness);
            t.setColorOpaque_F((q.colour >> 16 & 255) / 255F * s, (q.colour >> 8 & 255) / 255F * s, (q.colour & 255) / 255F * s);
            t.setNormal(nx, q.ny, nz);
            for (int n = 0; n < 4; n++) {
                float a = q.p[n * 3] - .5F, b = q.p[n * 3 + 2] - .5F;
                float vx = facing == 4 ? b : facing == 5 ? -b : facing == 3 ? -a : a, vz = facing == 4 ? -a : facing == 5 ? a : facing == 3 ? -b : b;
                t.addVertexWithUV(x + .5 + vx, y + q.p[n * 3 + 1], z + .5 + vz, q.t[n * 2], q.t[n * 2 + 1]);
            }
        }
    }
}
