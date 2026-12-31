package com.valier.tweaks.client;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.pipe.BlockConduit;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.TileConduit;

/**
 * 2.16.1, arcane since 2.28.0: how a conduit is drawn: each lane in use a slim casing (3 px) with a slit that shows the
 * light in it, the lanes side by side in the block with 1 px between (stacked upward on a level run, side by side on an
 * upright one); a gold collar with the tier's gem in a straight run, a core of brick and gold where arms meet; at a machine
 * face a plate with a lit icon per lane. Lanes: items (cyan-teal), fluid (blue, or the colour of the liquid it carried),
 * gas (pale yellow-white, or the gas's colour), essentia (purple). All of it goes into the chunk's mesh ({@link
 * ArcaneMesh}): nothing is drawn or worked out per frame. The colours come from what the server sends when the contents
 * change; a fluid's glow colour is worked out once per fluid and kept.
 */
public final class ConduitRender {

    static final double T = 3 / 16D, GAP = 1 / 16D, MID = 6.5 / 16D, PX = 1 / 16D, EPS = 0.003;
    /** Strands, top to bottom: items, liquid, gas, essentia; the lane (PipeKind) each belongs to. */
    static final int[] LANE = { 0, 1, 1, 2 };
    static final int ITEMS = 0x34E6D2, LIQUID = 0x3C8CFF, GAS = 0xF2EEB4, ESSENTIA = 0xB45CFF;
    static final int FULL_BRIGHT = 0xF000F0;
    /** Each side's four corners: bit 0 x high, bit 1 y high, bit 2 z high (vanilla's winding). */
    static final int[][] CORNERS = { { 4, 0, 1, 5 }, { 7, 3, 2, 6 }, { 2, 3, 1, 0 }, { 6, 4, 5, 7 }, { 6, 2, 0, 4 }, { 5, 1, 3, 7 } };
    static final Map<Integer, Integer> FLUID_GLOW = new HashMap<>();

    private ConduitRender() {}

    /** Whether a lane goes out of that side: to a pipe or to a block. */
    private static boolean runs(int lane, int side) {
        return (lane >> side & 1) != 0 || (lane >> (6 + side) & 1) != 0;
    }

    /** Which strands show: a lane's only while its network touches some block; the gas strand once a gas went through. */
    static boolean[] visible(int used, int liquid, int gas) {
        boolean[] v = new boolean[4];
        if (used <= 0) { // not known yet, or touching nothing anywhere: the three plain lanes
            v[0] = v[1] = v[3] = true;
            v[2] = gas >= 0;
            return v;
        }
        boolean fluids = (used & 2) != 0;
        v[0] = (used & 1) != 0;
        v[3] = (used & 4) != 0;
        v[2] = fluids && gas >= 0;
        v[1] = fluids && (liquid >= 0 || gas < 0);
        return v;
    }

    static int[] colours(TileConduit c) {
        return new int[] { ITEMS, c.liquid >= 0 ? fluidGlow(c.liquid, LIQUID) : LIQUID, c.gas >= 0 ? fluidGlow(c.gas, GAS) : GAS, ESSENTIA };
    }

    /** A fluid's glow colour: its own colour, or its texture's average when it has none; brightened; worked out once. */
    static int fluidGlow(int id, int fallback) {
        Integer known = FLUID_GLOW.get(id);
        if (known != null) return known;
        Fluid f = FluidRegistry.getFluid(id);
        int col = fallback;
        if (f != null) {
            int own = f.getColor() & 0xFFFFFF;
            if (own != 0xFFFFFF) col = own;
            else {
                int avg = average(f.getIcon());
                if (avg >= 0) col = avg;
            }
        }
        int r = col >> 16 & 255, g = col >> 8 & 255, b = col & 255, max = Math.max(1, Math.max(r, Math.max(g, b)));
        double k = 255.0 / max;
        col = (int) Math.min(255, r * k) << 16 | (int) Math.min(255, g * k) << 8 | (int) Math.min(255, b * k);
        FLUID_GLOW.put(id, col);
        return col;
    }

    static int average(IIcon icon) {
        try {
            if (!(icon instanceof TextureAtlasSprite) || ((TextureAtlasSprite) icon).getFrameCount() <= 0) return -1;
            int[][] frame = ((TextureAtlasSprite) icon).getFrameTextureData(0);
            if (frame == null || frame.length == 0 || frame[0] == null) return -1;
            long r = 0, g = 0, b = 0, n = 0;
            for (int p : frame[0]) {
                if ((p >>> 24) < 128) continue;
                r += p >> 16 & 255;
                g += p >> 8 & 255;
                b += p & 255;
                n++;
            }
            return n == 0 ? -1 : (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
        } catch (RuntimeException e) {
            return -1;
        }
    }

    // ---- in the world ---------------------------------------------------------------------------------------------

    public static boolean world(TileConduit c, IBlockAccess w, int x, int y, int z, BlockConduit b, RenderBlocks rb) {
        int[] s = new int[TileConduit.LANES.length];
        int conn = 0;
        for (int i = 0; i < s.length; i++) {
            s[i] = c.renderState(TileConduit.LANES[i]);
            conn |= s[i] & 0xFFF;
        }
        boolean[] vis = visible(c.used, c.liquid, c.gas);
        double[] pos = new double[4];
        int n = 0;
        for (boolean v : vis) if (v) n++;
        double total = n * T + Math.max(0, n - 1) * GAP, start = (1 - total) / 2;
        for (int i = 0, k = 0; i < 4; i++) if (vis[i]) pos[i] = start + (k++) * (T + GAP);
        int[] col = colours(c);
        int arms = (conn | conn >> 6) & 63, blocks = conn >> 6 & 63;
        boolean straight = blocks == 0 && (arms == 3 || arms == 12 || arms == 48);
        Tessellator t = Tessellator.instance;
        ArcaneMesh m = ArcaneMesh.in(w, b, x, y, z);
        int tier = BlockConduit.tierOf(w.getBlockMetadata(x, y, z));
        double[] lo = new double[3], hi = new double[3];
        for (int side = 0; side < 6; side++) {
            if ((arms >> side & 1) == 0) continue;
            boolean toBlock = (blocks >> side & 1) != 0, high = (side & 1) == 1;
            int a = ArcaneMesh.AXIS[side], stack = a == 1 ? 0 : 1, other = 3 - a - stack;
            double to = toBlock ? 13 / 16D : 1;
            double p = high ? .5 : 1 - to, q = high ? to : .5;
            for (int i = 0; i < 4; i++) {
                if (!vis[i] || !runs(s[LANE[i]], side)) continue;
                boolean through = straight && runs(s[LANE[i]], side ^ 1); // in one piece, drawn once
                if (through && high) continue;
                lane(m, a, stack, other, through ? 0 : p, through ? 1 : q, pos[i], col[i]);
            }
            if (!toBlock) continue;
            // the plate, a thin ring of light in the colour of the faces' mode, and a lit icon for each lane touching the block
            lo[a] = high ? 13 / 16D : 0;
            hi[a] = high ? 1 : 3 / 16D;
            lo[stack] = Math.max(0, start - 1.5 * PX);
            hi[stack] = Math.min(1, start + total + 1.5 * PX);
            lo[other] = 4 * PX;
            hi[other] = 12 * PX;
            double[] rl = lo.clone(), rh = hi.clone();
            rl[a] = high ? 12.25 / 16D : 3 / 16D;
            rh[a] = rl[a] + .75 * PX;
            rl[stack] = Math.max(0, start - .5 * PX);
            rh[stack] = Math.min(1, start + total + .5 * PX);
            rl[other] = MID - PX;
            rh[other] = MID + T + PX;
            m.plate(side, lo, hi, rl, rh, ringColour(s, side));
            for (int i = 0; i < 4; i++) {
                if (!vis[i] || (s[LANE[i]] >> (6 + side) & 1) == 0) continue;
                lo[a] = high ? 13 / 16D : 0;
                hi[a] = lo[a] + T;
                lo[stack] = pos[i];
                hi[stack] = pos[i] + T;
                lo[other] = 4 * PX - EPS;
                hi[other] = 12 * PX + EPS;
                for (int dir = 0; dir < 6; dir++) if (ArcaneMesh.AXIS[dir] == other) icon(t, x, y, z, dir, lo, hi, b.laneIcons[i]);
            }
        }
        // a collar in a straight run's middle; elsewhere a core where the arms meet
        if (straight) {
            int a = arms == 3 ? 1 : arms == 12 ? 2 : 0, stack = a == 1 ? 0 : 1;
            collar(m, a, stack, start, total, tier);
        } else {
            boolean upright = (arms & 3) != 0, level = (arms & 60) != 0 || arms == 0;
            double l0 = Math.max(0, start - PX), l1 = Math.min(1, start + total + PX), m0 = MID - PX, m1 = MID + T + PX;
            lo[0] = upright ? Math.min(l0, m0) : m0;
            hi[0] = upright ? Math.max(l1, m1) : m1;
            lo[1] = level ? Math.min(l0, m0) : m0;
            hi[1] = level ? Math.max(l1, m1) : m1;
            lo[2] = m0;
            hi[2] = m1;
            for (int dir = 0; dir < 6; dir++) m.framed(dir, lo, hi, ArcaneMesh.panel(tier));
        }
        return true;
    }

    /** One lane from p to q along an axis: its light, and the casing with a slit that shows it. */
    private static void lane(ArcaneMesh m, int a, int stack, int other, double p, double q, double at, int col) {
        double[] lo = new double[3], hi = new double[3];
        double in = .3 * PX;
        lo[a] = p;
        hi[a] = q;
        lo[stack] = at + in;
        hi[stack] = at + T - in;
        lo[other] = MID + in;
        hi[other] = MID + T - in;
        m.along(a, lo, hi, ArcaneMesh.glow(), col, true);
        lo[stack] = at;
        hi[stack] = at + T;
        lo[other] = MID;
        hi[other] = MID + T;
        m.along(a, lo, hi, ArcaneMesh.lane(), 0xFFFFFF, false);
    }

    /** Gold round all the lanes, with the tier's gem on its two broad sides. */
    private static void collar(ArcaneMesh m, int a, int stack, double start, double total, int tier) {
        double[] lo = new double[3], hi = new double[3];
        int other = 3 - a - stack;
        lo[a] = 7 * PX;
        hi[a] = 9 * PX;
        lo[stack] = Math.max(0, start - .6 * PX);
        hi[stack] = Math.min(1, start + total + .6 * PX);
        lo[other] = MID - .6 * PX;
        hi[other] = MID + T + .6 * PX;
        net.minecraft.util.IIcon i = ArcaneMesh.joint(tier);
        for (int dir = 0; dir < 6; dir++) {
            int n = ArcaneMesh.AXIS[dir];
            if (n == a) m.patch(dir, lo, hi, i, 7, 14, 0, 7, 0xFFFFFF, false);
            else m.side(dir, lo, hi, i, 3 - a - n, n == other ? 0 : 2, n == other ? 7 : 5, 7, 9, 0xFFFFFF, false);
        }
    }

    /** The mode ring where a conduit meets a block: its faces' mode colour, white when its lanes there differ. */
    static int ringColour(int[] s, int side) {
        FaceMode mode = null;
        for (int st : s) {
            if ((st >> (6 + side) & 1) == 0) continue;
            FaceMode m = FaceMode.of(st >> (12 + 3 * side) & 7);
            if (mode == null) mode = m;
            else if (mode != m) return 0xF0F0F0;
        }
        return mode == null || mode == FaceMode.OFF ? 0 : mode.colour;
    }

    /** One face showing the whole icon, upright, at full brightness (the plate's lane icons). */
    static void icon(Tessellator t, double x, double y, double z, int dir, double[] lo, double[] hi, IIcon icon) {
        int n = ArcaneMesh.AXIS[dir], up = n == 1 ? 2 : 1, uAxis = 3 - n - up;
        t.setBrightness(FULL_BRIGHT);
        t.setColorOpaque_F(1, 1, 1);
        double[] v = new double[3];
        for (int corner : CORNERS[dir]) {
            for (int k = 0; k < 3; k++) v[k] = (corner >> k & 1) != 0 ? hi[k] : lo[k];
            double u = (v[uAxis] - lo[uAxis]) / (hi[uAxis] - lo[uAxis]) * 16, w = (hi[up] - v[up]) / (hi[up] - lo[up]) * 16;
            t.addVertexWithUV(x + v[0], y + v[1], z + v[2], icon.getInterpolatedU(u), icon.getInterpolatedV(w));
        }
    }

    // ---- in a hand or a slot --------------------------------------------------------------------------------------

    /** Three lanes (items, fluid, essentia) running east-west between two collars, a little larger than in the world. */
    public static void item(BlockConduit b, int meta, RenderBlocks rb) {
        Tessellator t = Tessellator.instance;
        GL11.glPushMatrix();
        GL11.glScalef(1F, 1.25F, 1.25F);
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        int[] col = { ITEMS, LIQUID, ESSENTIA };
        double total = 3 * T + 2 * GAP, start = (1 - total) / 2;
        t.startDrawingQuads();
        ArcaneMesh m = new ArcaneMesh(0, 0, 0, -1);
        for (int k = 0; k < 3; k++) lane(m, 0, 1, 2, 0, 1, start + k * (T + GAP), col[k]);
        collar(m, 0, 1, start, total, BlockConduit.tierOf(meta));
        t.draw();
        GL11.glPopMatrix();
    }
}
