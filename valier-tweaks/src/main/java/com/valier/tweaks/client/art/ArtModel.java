package com.valier.tweaks.client.art;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.opengl.GL11;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * A machine's model from {@code assets/<mod>/art/<id>.json}, which {@code tools/pack_art.py} packs from the art. Boxes, tubes,
 * rings, crystals and pictures in sixteenths of a block, front to the north, in five parts: what stands still, two that
 * move, what is hot while it works, and what shows only while it is overclocked.
 * <p>
 * All models are read once, when the game starts. A model's quads are made the first time it is drawn, its display lists
 * then too; new textures (a resource pack) throw both away. What stands still belongs in the chunk's mesh
 * ({@link #inChunk}), so an idle machine costs nothing a frame.
 * <p>
 * The same file is in Valier Tweaks and Valier Magic, so neither needs the other: change it in Valier Tweaks and run
 * {@code tools/sync_art.py}.
 */
public final class ArtModel {

    /** The mod whose art this is. */
    public static final String MOD = "valiertweaks";
    public static final int BODY = 0, MOVER = 1, MOVER2 = 2, HOT = 3, BOOST = 4, PARTS = 5;
    /** Blocks away: what moves is drawn within the first while it works, within the second while it doesn't. */
    public static final double FAR = 64, FAR_IDLE = 40;

    private static final int NUMBERS = 23; // a quad: 4 corners {x, y, z}, 4 {u, v}, its normal
    private static final Map<String, ArtModel> ALL = new HashMap<>();
    private static String[] skinNames = {};
    private static final Map<String, IIcon> ICONS = new HashMap<>();
    /** Counts new textures. */
    private static int stitched;

    // ---- turned ways ------------------------------------------------------------------------------------------------------

    /** A way a model stands, in quarter turns. */
    public static final class Pose {

        final int[] m;
        private final FloatBuffer gl = GLAllocation.createDirectFloatBuffer(16);

        private Pose(int... m) {
            this.m = m;
            for (int c = 0; c < 4; c++) for (int r = 0; r < 4; r++) gl.put(r < 3 && c < 3 ? m[r * 3 + c] : r == c ? 1 : 0);
            gl.flip();
        }

        /** Turned by a then b. */
        private static int[] then(int[] a, int[] b) {
            int[] o = new int[9];
            for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) for (int k = 0; k < 3; k++) o[r * 3 + c] += b[r * 3 + k] * a[k * 3 + c];
            return o;
        }
    }

    private static final int[] SAME = { 1, 0, 0, 0, 1, 0, 0, 0, 1 }, X90 = { 1, 0, 0, 0, 0, 1, 0, -1, 0 }, Y90 = { 0, 0, -1, 0, 1, 0, 1, 0, 0 };
    private static final Pose[] POSES = new Pose[16];

    /** Turned about X, then Y, in degrees, as 1.12 block states (and Valier Magic's JSON models) are. */
    public static Pose pose(int rotX, int rotY) {
        int qx = Math.floorMod(rotX / 90, 4), qy = Math.floorMod(rotY / 90, 4);
        Pose p = POSES[qx * 4 + qy];
        if (p != null) return p;
        int[] m = SAME;
        for (int i = 0; i < qx; i++) m = Pose.then(m, X90);
        for (int i = 0; i < qy; i++) m = Pose.then(m, Y90);
        return POSES[qx * 4 + qy] = new Pose(m);
    }

    /** With its front to a side: 2 north, 3 south, 4 west, 5 east. */
    public static Pose facing(int side) {
        return pose(0, side == 3 ? 180 : side == 4 ? 270 : side == 5 ? 90 : 0);
    }

    // ---- reading them -----------------------------------------------------------------------------------------------------

    /** Reads every model. Call once, on the client, before textures are stitched (preInit). */
    public static synchronized void load() {
        if (!ALL.isEmpty()) return;
        JsonObject index = read("index");
        if (index == null) return;
        JsonArray s = index.getAsJsonArray("skins");
        skinNames = new String[s.size()];
        for (int i = 0; i < skinNames.length; i++) skinNames[i] = s.get(i)
            .getAsString();
        for (JsonElement e : index.getAsJsonArray("models")) {
            String id = e.getAsString();
            JsonObject o = read(id);
            if (o != null) ALL.put(id, new ArtModel(id, o));
        }
        MinecraftForge.EVENT_BUS.register(new Stitcher());
    }

    private static JsonObject read(String id) {
        try (InputStream in = ArtModel.class.getResourceAsStream("/assets/" + MOD + "/art/" + id + ".json")) {
            if (in == null) return null;
            return new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8))
                .getAsJsonObject();
        } catch (Exception e) {
            cpw.mods.fml.common.FMLLog.warning("[%s] the model %s can't be read: %s", MOD, id, e);
            return null;
        }
    }

    /** Public for Forge's event bus. */
    public static final class Stitcher {

        @SubscribeEvent
        public void before(TextureStitchEvent.Pre e) {
            if (e.map.getTextureType() != 0) return;
            ICONS.clear();
            for (String n : skinNames) ICONS.put(n, e.map.registerIcon(MOD + ":art/" + n));
            for (String id : ALL.keySet()) ICONS.put("glyph/" + id, e.map.registerIcon(MOD + ":art/glyph/" + id));
            stitched++;
        }
    }

    /** The model of that name, or null. */
    public static ArtModel of(String id) {
        return ALL.get(id);
    }

    public static int count() {
        return ALL.size();
    }

    /** Its glyph, for a front or a menu. */
    public static IIcon glyph(String id) {
        return ICONS.get("glyph/" + id);
    }

    public static IIcon skin(String name) {
        return ICONS.get(name);
    }

    // ---- a model ----------------------------------------------------------------------------------------------------------

    public final String id;
    /** Blocks it takes, and which of them (from its low north west corner) is the one it belongs to. */
    public final int[] size = { 1, 1, 1 }, at = { 0, 0, 0 };
    private final String[] skins;
    private final float[][][] shapes = new float[PARTS][][];
    /** {0 spin 1 slide, axis, x, y, z, how much}, or null. */
    private final float[][] motion = new float[PARTS][];
    private final Map<String, Baked> baked = new HashMap<>(2);

    private ArtModel(String id, JsonObject o) {
        this.id = id;
        JsonArray n = o.getAsJsonArray("n"), p = o.getAsJsonArray("p"), m = o.getAsJsonArray("m");
        skins = new String[n.size()];
        for (int i = 0; i < skins.length; i++) skins[i] = n.get(i)
            .getAsString();
        for (int k = 0; k < PARTS; k++) {
            JsonArray l = p.get(k)
                .getAsJsonArray();
            shapes[k] = new float[l.size()][];
            for (int i = 0; i < shapes[k].length; i++) shapes[k][i] = numbers(l.get(i));
            float[] v = numbers(m.get(k));
            motion[k] = v.length == 0 ? null : v;
        }
        for (int i = 0; i < 3 && o.has("size"); i++) {
            size[i] = o.getAsJsonArray("size")
                .get(i)
                .getAsInt();
            at[i] = o.getAsJsonArray("at")
                .get(i)
                .getAsInt();
        }
    }

    private static float[] numbers(JsonElement e) {
        JsonArray a = e.getAsJsonArray();
        float[] f = new float[a.size()];
        for (int i = 0; i < f.length; i++) f[i] = a.get(i)
            .getAsFloat();
        return f;
    }

    public boolean has(int part) {
        return shapes[part].length > 0;
    }

    /** Its quads with one set of textures and one glyph, and the display lists made of them. */
    private static final class Baked {

        int made;
        /** {part}: NUMBERS for each quad; and each one's colour, with GLOW when it has a light of its own. */
        final float[][] q = new float[PARTS][];
        final int[][] c = new int[PARTS][];
        /** {part}{0 lit by the world, 1 its own light}: a list, 0 not made yet, -1 nothing to draw. */
        final int[][] lists = new int[PARTS][2];
        int item;
    }

    private static final int GLOW = 1 << 24;
    /** 2.28.0: lights the block gives the colour of: its tier's, its network's ({@code tools/pack_art.py LIGHTS}). */
    private static final int TIER = 1 << 25, NET = 1 << 26;
    private final Map<Long, Baked> tinted = new HashMap<>(2);

    private Baked baked(String glyph) {
        return baked(baked, glyph, glyph, 0xFFFFFF, 0xFFFFFF);
    }

    private Baked baked(int tier, int net) {
        return baked(tinted, (long) tier << 32 | net & 0xFFFFFFFFL, id, tier, net);
    }

    private <K> Baked baked(Map<K, Baked> of, K key, String glyph, int tier, int net) {
        synchronized (of) {
            Baked b = of.get(key);
            if (b != null && b.made == stitched) return b;
            if (b != null) old.add(b);
            b = new Baked();
            b.made = stitched;
            for (int k = 0; k < PARTS; k++) {
                Maker m = new Maker(glyph, tier, net);
                for (float[] s : shapes[k]) m.shape(s);
                b.q[k] = m.q == null ? new float[0] : java.util.Arrays.copyOf(m.q, m.n * NUMBERS);
                b.c[k] = java.util.Arrays.copyOf(m.c, m.n);
            }
            of.put(key, b);
            return b;
        }
    }

    /** Lists of old textures, thrown away by the next frame (chunks may be made in other threads). */
    private static final List<Baked> old = java.util.Collections.synchronizedList(new ArrayList<Baked>());

    private static void sweep() {
        if (old.isEmpty()) return;
        synchronized (old) {
            for (Baked b : old) {
                for (int[] l : b.lists) for (int i : l) if (i > 0) GLAllocation.deleteDisplayLists(i);
                if (b.item > 0) GLAllocation.deleteDisplayLists(b.item);
            }
            old.clear();
        }
    }

    // ---- shapes to quads --------------------------------------------------------------------------------------------------

    private final class Maker {

        final String glyph;
        final int tier, net;
        float[] q = new float[64 * NUMBERS];
        int[] c = new int[64];
        int n;
        private IIcon icon;
        private int colour;
        private float[] turn;
        private double cos, sin;

        Maker(String glyph, int tier, int net) {
            this.glyph = glyph;
            this.tier = tier;
            this.net = net;
        }

        void shape(float[] s) {
            String skin = skins[(int) s[1]];
            boolean lit = s[2] >= 0;
            icon = skin.equals("glyph") ? ICONS.get("glyph/" + glyph) : ICONS.get(lit ? skin + "_lit" : skin);
            if (icon == null) return;
            colour = lit ? GLOW | (s[2] == TIER ? tier : s[2] == NET ? net : (int) s[2]) : 0xFFFFFF;
            int type = (int) s[0], end = type == 0 ? 9 : type == 1 ? 8 : type == 2 ? 9 : 14;
            turn = s.length > end ? java.util.Arrays.copyOfRange(s, end, end + 5) : null;
            if (turn != null) {
                cos = Math.cos(Math.toRadians(turn[4]));
                sin = Math.sin(Math.toRadians(turn[4]));
            }
            switch (type) {
                case 0:
                    box(skin.startsWith("hull") || skin.equals("glow") && s[6] - s[3] <= 16 && s[7] - s[4] <= 16 && s[8] - s[5] <= 16, s[3], s[4], s[5], s[6], s[7],
                        s[8]);
                    break;
                case 1:
                    crystal(s[3], s[4], s[5], s[6], s[7]);
                    break;
                case 2:
                    picture((int) s[3], s[4], s[5], s[6], s[7], s[8]);
                    break;
                default:
                    ring((int) s[3], s[4], s[5], s[6], s[7], s[8], s[9], s[10], s[11], s[12], (int) s[13]);
            }
        }

        /** Corners {x, y, z, u, v}, u and v in sixteenths of the texture. */
        void quad(double... v) {
            if (n == c.length) {
                c = java.util.Arrays.copyOf(c, n * 2);
                q = java.util.Arrays.copyOf(q, n * 2 * NUMBERS);
            }
            int o = n * NUMBERS;
            for (int k = 0; k < 4; k++) {
                double x = v[k * 5], y = v[k * 5 + 1], z = v[k * 5 + 2];
                if (turn != null) {
                    double a = x - turn[1], b = y - turn[2], d = z - turn[3];
                    if (turn[0] == 0) {
                        y = turn[2] + b * cos - d * sin;
                        z = turn[3] + b * sin + d * cos;
                    } else if (turn[0] == 1) {
                        x = turn[1] + a * cos + d * sin;
                        z = turn[3] - a * sin + d * cos;
                    } else {
                        x = turn[1] + a * cos - b * sin;
                        y = turn[2] + a * sin + b * cos;
                    }
                }
                q[o + k * 3] = (float) (x / 16);
                q[o + k * 3 + 1] = (float) (y / 16);
                q[o + k * 3 + 2] = (float) (z / 16);
                q[o + 12 + k * 2] = icon.getInterpolatedU(Math.max(.02, Math.min(15.98, v[k * 5 + 3])));
                q[o + 13 + k * 2] = icon.getInterpolatedV(Math.max(.02, Math.min(15.98, v[k * 5 + 4])));
            }
            double ax = q[o + 6] - q[o], ay = q[o + 7] - q[o + 1], az = q[o + 8] - q[o + 2], bx = q[o + 9] - q[o + 3], by = q[o + 10] - q[o + 4],
                bz = q[o + 11] - q[o + 5];
            double nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, l = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (l < 1e-9) return;
            q[o + 20] = (float) (nx / l);
            q[o + 21] = (float) (ny / l);
            q[o + 22] = (float) (nz / l);
            c[n++] = colour;
        }

        /** tiled: its texture runs on over the sides by where they are; else each side shows the whole of it. */
        void box(boolean tiled, double x0, double y0, double z0, double x1, double y1, double z1) {
            side(tiled, 2, z0, x1, x0, y1, y0, -1);
            side(tiled, 2, z1, x0, x1, y1, y0, 1);
            side(tiled, 0, x0, z0, z1, y1, y0, 1);
            side(tiled, 0, x1, z1, z0, y1, y0, -1);
            side(tiled, 1, y1, x0, x1, z0, z1, 1);
            side(tiled, 1, y0, x0, x1, z1, z0, 1);
        }

        /**
         * One side of a box, at that place along its axis: a0 to a1 is left to right as you look at it, b0 to b1 top to
         * bottom. A tiled one is cut where its texture starts again. way: whether the texture's left is where a is low.
         */
        private void side(boolean tiled, int axis, double at, double a0, double a1, double b0, double b1, int way) {
            if (!tiled) {
                face(axis, at, a0, a1, b0, b1, 0, 16, 0, 16);
                return;
            }
            boolean down = axis != 1;
            // Along the texture: u grows from a0 to a1, v from b0 to b1
            double u0 = way * a0, u1 = way * a1, v0 = down ? -b0 : b0, v1 = down ? -b1 : b1;
            boolean flip = v1 < v0; // the bottom: its texture is seen from below
            if (flip) {
                double t = v0;
                v0 = v1;
                v1 = t;
            }
            for (double u = u0; u < u1 - 1e-6;) {
                double base = Math.floor(u / 16 + 1e-6) * 16, un = Math.min(u1, base + 16);
                for (double v = v0; v < v1 - 1e-6;) {
                    double low = Math.floor(v / 16 + 1e-6) * 16, vn = Math.min(v1, low + 16);
                    double p = flip ? vn : v, r = flip ? v : vn;
                    face(axis, at, way * u, way * un, down ? -p : p, down ? -r : r, u - base, un - base, p - low, r - low);
                    v = vn;
                }
                u = un;
            }
        }

        private void face(int axis, double at, double a0, double a1, double b0, double b1, double u0, double u1, double v0, double v1) {
            if (axis == 2) quad(a0, b0, at, u0, v0, a0, b1, at, u0, v1, a1, b1, at, u1, v1, a1, b0, at, u1, v0);
            else if (axis == 0) quad(at, b0, a0, u0, v0, at, b1, a0, u0, v1, at, b1, a1, u1, v1, at, b0, a1, u1, v0);
            else quad(a0, at, b0, u0, v0, a0, at, b1, u0, v1, a1, at, b1, u1, v1, a1, at, b0, u1, v0);
        }

        void picture(int side, double a, double b, double c, double d, double h) {
            switch (side) {
                case 0:
                    quad(c, d, h, 0, 0, c, b, h, 0, 16, a, b, h, 16, 16, a, d, h, 16, 0);
                    break;
                case 1:
                    quad(a, d, h, 0, 0, a, b, h, 0, 16, c, b, h, 16, 16, c, d, h, 16, 0);
                    break;
                case 2:
                    quad(h, d, a, 0, 0, h, b, a, 0, 16, h, b, c, 16, 16, h, d, c, 16, 0);
                    break;
                case 3:
                    quad(h, d, c, 0, 0, h, b, c, 0, 16, h, b, a, 16, 16, h, d, a, 16, 0);
                    break;
                default:
                    quad(a, h, b, 0, 0, a, h, d, 0, 16, c, h, d, 16, 16, c, h, b, 16, 0);
            }
        }

        void crystal(double x, double y0, double y1, double z, double r) {
            int was = colour;
            double m = y0 + (y1 - y0) * .4;
            for (int k = 0; k < 4; k++) {
                double a = Math.PI / 2 * k, b = a + Math.PI / 2, px = x + r * Math.sin(a), pz = z + r * Math.cos(a), qx = x + r * Math.sin(b), qz = z + r * Math.cos(b);
                colour = k % 2 == 0 ? was : dim(was, .8);
                quad(px, m, pz, 2, 12, qx, m, qz, 12, 12, x, y1, z, 7, 1, x, y1, z, 7, 1);
                colour = dim(colour, .72);
                quad(qx, m, qz, 12, 2, px, m, pz, 2, 2, x, y0, z, 7, 14, x, y0, z, 7, 14);
            }
            colour = was;
        }

        private double[] on(int axis, double cx, double cy, double cz, double along, double r, double t) {
            double c = r * Math.cos(t), s = r * Math.sin(t);
            return axis == 0 ? new double[] { along, cy + c, cz + s } : axis == 1 ? new double[] { cx + s, along, cz + c } : new double[] { cx + c, cy + s, along };
        }

        private void quad(double[] a, double au, double av, double[] b, double bu, double bv, double[] c, double cu, double cv, double[] d, double du, double dv) {
            quad(a[0], a[1], a[2], au, av, b[0], b[1], b[2], bu, bv, c[0], c[1], c[2], cu, cv, d[0], d[1], d[2], du, dv);
        }

        void ring(int axis, double x, double y, double z, double from, double to, double h0, double h1, double r0, double r1, int sides) {
            double step = 2 * Math.PI / sides;
            for (int k = 0; k < sides; k++) {
                double t0 = step * (k - .5), t1 = step * (k + .5), u0 = 16.0 * k / sides, u1 = 16.0 * (k + 1) / sides;
                double[] a = on(axis, x, y, z, from, r0, t0), b = on(axis, x, y, z, from, r0, t1), c = on(axis, x, y, z, to, r1, t1), d = on(axis, x, y, z, to, r1, t0);
                quad(a, u0, 16, b, u1, 16, c, u1, 0, d, u0, 0);
                double[] e = on(axis, x, y, z, from, h0, t0), f = on(axis, x, y, z, from, h0, t1), g = on(axis, x, y, z, to, h1, t1), h = on(axis, x, y, z, to, h1, t0);
                if (h0 > 0 || h1 > 0) quad(h, u0, 0, g, u1, 0, f, u1, 16, e, u0, 16);
                cap(d, c, g, h, t0, t1, r1, h1);
                cap(b, a, e, f, t1, t0, r0, h0);
            }
        }

        private void cap(double[] a, double[] b, double[] c, double[] d, double t0, double t1, double r, double h) {
            if (r <= 0) return;
            double k = 7.8, q = k * h / r;
            quad(a, 8 + k * Math.cos(t0), 8 + k * Math.sin(t0), b, 8 + k * Math.cos(t1), 8 + k * Math.sin(t1), c, 8 + q * Math.cos(t1), 8 + q * Math.sin(t1), d,
                8 + q * Math.cos(t0), 8 + q * Math.sin(t0));
        }
    }

    private static int dim(int c, double k) {
        return c & GLOW | (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k);
    }

    // ---- drawing them -----------------------------------------------------------------------------------------------------

    /** About as Minecraft shades blocks' sides. */
    private static float shade(float nx, float ny) {
        double s = ny > 0 ? .80 + .20 * ny : .80 + .32 * ny;
        return (float) (s - .16 * Math.abs(nx) * (1 - Math.abs(ny)));
    }

    /**
     * Puts a part's quads into the tessellator (drawing quads already), its own block at x, y, z. which: 0 those lit by the
     * world, 1 those with a light of their own, 2 both, with their brightness set.
     */
    private void draw(Baked b, int part, Pose pose, double x, double y, double z, int which, int brightness) {
        Tessellator t = Tessellator.instance;
        int[] m = pose.m, colours = b.c[part];
        float[] q = b.q[part];
        double px = at[0] + .5, py = at[1] + .5, pz = at[2] + .5;
        for (int i = 0, o = 0; i < colours.length; i++, o += NUMBERS) {
            int c = colours[i];
            boolean glow = (c & GLOW) != 0;
            if (which < 2 && glow != (which == 1)) continue;
            float ax = q[o + 20], ay = q[o + 21], az = q[o + 22];
            float nx = m[0] * ax + m[1] * ay + m[2] * az, ny = m[3] * ax + m[4] * ay + m[5] * az, nz = m[6] * ax + m[7] * ay + m[8] * az;
            float s = glow ? 1 : shade(nx, ny);
            if (which == 2) t.setBrightness(glow ? 0xF000F0 : brightness);
            t.setColorOpaque_F((c >> 16 & 255) / 255F * s, (c >> 8 & 255) / 255F * s, (c & 255) / 255F * s);
            t.setNormal(nx, ny, nz);
            for (int k = 0; k < 4; k++) {
                double vx = q[o + k * 3] - px, vy = q[o + k * 3 + 1] - py, vz = q[o + k * 3 + 2] - pz;
                t.addVertexWithUV(x + .5 + m[0] * vx + m[1] * vy + m[2] * vz, y + .5 + m[3] * vx + m[4] * vy + m[5] * vz, z + .5 + m[6] * vx + m[7] * vy + m[8] * vz,
                    q[o + 12 + k * 2], q[o + 13 + k * 2]);
            }
        }
    }

    /** What stands still, into the chunk's mesh. */
    public void inChunk(Pose pose, int x, int y, int z, int brightness) {
        inChunk(id, pose, x, y, z, brightness);
    }

    /** The same with another machine's glyph on it. */
    public void inChunk(String glyph, Pose pose, int x, int y, int z, int brightness) {
        draw(baked(glyph), BODY, pose, x, y, z, 2, brightness);
    }

    /** The same in a tier's and a network's colours. */
    public void inChunk(int tier, int net, Pose pose, int x, int y, int z, int brightness) {
        draw(baked(tier, net), BODY, pose, x, y, z, 2, brightness);
    }

    /** What moves, at rest, into the chunk's mesh too: for blocks no tile renderer draws. */
    public void resting(Pose pose, int x, int y, int z, int brightness) {
        Baked b = baked(id);
        draw(b, MOVER, pose, x, y, z, 2, brightness);
        draw(b, MOVER2, pose, x, y, z, 2, brightness);
    }

    /** As an item: the whole thing resting, its low corner at the origin of what is drawn now. */
    public void item(String glyph) {
        item(baked(glyph));
    }

    public void item(int tier, int net) {
        item(baked(tier, net));
    }

    private void item(Baked b) {
        sweep();
        if (b.item == 0) {
            b.item = GLAllocation.generateDisplayLists(1);
            GL11.glNewList(b.item, GL11.GL_COMPILE);
            Tessellator.instance.startDrawingQuads();
            for (int p = BODY; p <= MOVER2; p++) for (int g = 0; g < 2; g++) draw(b, p, pose(0, 180), 0, 0, 0, g, 0);
            Tessellator.instance.draw();
            GL11.glEndList();
        }
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_LIGHTING); // shaded already
        Minecraft.getMinecraft().renderEngine.bindTexture(atlas());
        GL11.glCallList(b.item);
        GL11.glPopAttrib();
    }

    private static ResourceLocation atlas() {
        return TextureMap.locationBlocksTexture;
    }

    private static void part(Baked b, ArtModel m, int p, int g) {
        int l = b.lists[p][g];
        if (l == 0) {
            boolean any = false;
            for (int c : b.c[p]) any |= (c & GLOW) != 0 == (g == 1);
            if (any) {
                l = GLAllocation.generateDisplayLists(1);
                GL11.glNewList(l, GL11.GL_COMPILE);
                Tessellator.instance.startDrawingQuads();
                m.draw(b, p, pose(0, 0), m.at[0], m.at[1], m.at[2], g, 0);
                Tessellator.instance.draw();
                GL11.glEndList();
            } else l = -1;
            b.lists[p][g] = l;
        }
        if (l > 0) GL11.glCallList(l);
    }

    /** Where a part is after t ticks at work. */
    private void place(int p, double t) {
        float[] m = motion[p];
        if (m == null) return;
        if (m[0] == 1) {
            double d = m[5] / 16 * Math.sin(t * .12);
            GL11.glTranslated(m[1] == 0 ? d : 0, m[1] == 1 ? d : 0, m[1] == 2 ? d : 0);
            return;
        }
        GL11.glTranslated(m[2] / 16, m[3] / 16, m[4] / 16);
        GL11.glRotated(t * m[5] * 2.5 % 360, m[1] == 0 ? 1 : 0, m[1] == 1 ? 1 : 0, m[1] == 2 ? 1 : 0);
        GL11.glTranslated(-m[2] / 16, -m[3] / 16, -m[4] / 16);
    }

    /**
     * What a machine's tile renderer draws: what moves, what is hot while it works, what shows while it is overclocked.
     *
     * @param dx    where its own block is from the eye, as the tile renderer is told
     * @param body  also what stands still: for a finished multiblock, whose blocks draw nothing then
     * @param on    it is at work now
     * @param boost how much it is overclocked, 0 not
     */
    public void live(World w, int x, int y, int z, double dx, double dy, double dz, float partial, Pose pose, boolean body, boolean on, int boost) {
        live(w, x, y, z, dx, dy, dz, partial, pose, body, on, boost, x, y, z);
    }

    /** What moves of a block with a tier's and a network's colours. */
    public void live(int tier, int net, World w, int x, int y, int z, double dx, double dy, double dz, float partial, boolean on) {
        live(baked(tier, net), w, x, y, z, dx, dy, dz, partial, pose(0, 0), false, on, 0, x, y, z);
    }

    /** As a part of a larger machine, in the light of its controller at lx, ly, lz. */
    public void live(World w, int x, int y, int z, double dx, double dy, double dz, float partial, Pose pose, boolean body, boolean on, int boost, int lx, int ly, int lz) {
        live(null, w, x, y, z, dx, dy, dz, partial, pose, body, on, boost, lx, ly, lz);
    }

    private void live(Baked b, World w, int x, int y, int z, double dx, double dy, double dz, float partial, Pose pose, boolean body, boolean on, int boost, int lx, int ly, int lz) {
        double cx = dx + .5, cy = dy + .5, cz = dz + .5, d2 = cx * cx + cy * cy + cz * cz;
        boolean parts = d2 < (on ? FAR * FAR : FAR_IDLE * FAR_IDLE);
        if (w == null || !body && !(parts && (has(MOVER) || has(MOVER2) || on && (has(HOT) || boost > 0 && has(BOOST))))) return;
        sweep();
        if (b == null) b = baked(id);
        // The mean of the light at its own block and over its top: a finished one's inner blocks are dark
        int light = w.getLightBrightnessForSkyBlocks(x, y + size[1] - at[1], z, 0), own = w.getLightBrightnessForSkyBlocks(lx, ly, lz, 0);
        int sky = Math.max(light >> 16, own >> 16), block = Math.max(light & 0xFFFF, own & 0xFFFF);
        double t = on ? (w.getTotalWorldTime() % 24_000 + partial + (x * 7 + z * 13 & 63)) * (1 + .4 * boost) : 0;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(cx, cy, cz);
        GL11.glMultMatrix(pose.gl);
        GL11.glTranslated(-at[0] - .5, -at[1] - .5, -at[2] - .5);
        Minecraft.getMinecraft().renderEngine.bindTexture(atlas());
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glShadeModel(GL11.GL_FLAT);
        for (int g = 0; g < 2; g++) {
            if (g == 0) OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
            else OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            if (body) part(b, this, BODY, g);
            if (!parts) continue;
            for (int p = MOVER; p < PARTS; p++) {
                if (!has(p) || p >= HOT && !on || p == BOOST && boost <= 0) continue;
                if (motion[p] == null) {
                    part(b, this, p, g);
                    continue;
                }
                GL11.glPushMatrix();
                place(p, t);
                part(b, this, p, g);
                GL11.glPopMatrix();
            }
        }
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** Quads in a part, for the tests. */
    public int quads(int part) {
        return baked(id).c[part].length;
    }
}
