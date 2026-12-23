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

import com.valier.tweaks.TweaksConfig;
import com.valier.tweaks.pipe.BlockConduit;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.TileConduit;

/**
 * 2.16.1: how a conduit is drawn, after the user's reference picture: each lane in use a slim dark gunmetal tube (3 px)
 * with a glowing strip along it (a dashed line and one lamp a block, at full brightness), the lanes side by side in the
 * block with 1 px between (stacked upward on a level run, side by side on an upright one); a dark collar at joins and
 * a dark core where arms meet; a dark plate at a machine face with a lit icon per lane. Lanes: items (cyan-teal),
 * fluid (blue, or the colour of the liquid it carried), gas (pale yellow-white, or the gas's colour), essentia
 * (purple). All of it goes into the chunk's mesh: nothing is drawn or worked out per frame. The colours come from what
 * the server sends when the contents change; a fluid's glow colour is worked out once per fluid and kept. The pulse is
 * the glow texture's own animation, one clock for every conduit ({@code conduitGlowPulse = false}: a steady texture).
 */
public final class ConduitRender {

    static final double T = 3 / 16D, GAP = 1 / 16D, MID = 6.5 / 16D, PX = 1 / 16D, EPS = 0.003;
    /** Strands, top to bottom: items, liquid, gas, essentia; the lane (PipeKind) each belongs to. */
    static final int[] LANE = { 0, 1, 1, 2 };
    static final int ITEMS = 0x34E6D2, LIQUID = 0x3C8CFF, GAS = 0xF2EEB4, ESSENTIA = 0xB45CFF;
    static final int FULL_BRIGHT = 0xF000F0;
    /** Coordinate (0 x, 1 y, 2 z) each side's normal lies along. */
    static final int[] AXIS = { 1, 1, 2, 2, 0, 0 };
    /** Each side's four corners: bit 0 x high, bit 1 y high, bit 2 z high (vanilla's winding). */
    static final int[][] CORNERS = { { 4, 0, 1, 5 }, { 7, 3, 2, 6 }, { 2, 3, 1, 0 }, { 6, 4, 5, 7 }, { 6, 2, 0, 4 }, { 5, 1, 3, 7 } };
    static final float[] SHADE = { 0.5F, 1F, 0.8F, 0.8F, 0.6F, 0.6F };
    static final Map<Integer, Integer> FLUID_GLOW = new HashMap<>();

    private ConduitRender() {}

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
        int light = b.getMixedBrightnessForBlock(w, x, y, z);
        IIcon glow = TweaksConfig.conduitGlowPulse ? b.glow : b.glowStill;
        IIcon core = b.getIcon(0, c.getWorldObj() == null ? 0 : c.getBlockMetadata());
        double[] lo = new double[3], hi = new double[3];
        for (int side = 0; side < 6; side++) {
            if ((arms >> side & 1) == 0) continue;
            boolean toBlock = (blocks >> side & 1) != 0;
            int a = AXIS[side], stack = a == 1 ? 0 : 1, other = 3 - a - stack;
            double from = 0.5, to = toBlock ? 12 / 16D : 1;
            double p = (side & 1) == 1 ? from : 1 - to, q = (side & 1) == 1 ? to : 1 - from;
            for (int i = 0; i < 4; i++) {
                if (!vis[i] || (s[LANE[i]] >> side & 1) == 0 && (s[LANE[i]] >> (6 + side) & 1) == 0) continue;
                lo[a] = p;
                hi[a] = q;
                lo[stack] = pos[i];
                hi[stack] = pos[i] + T;
                lo[other] = MID;
                hi[other] = MID + T;
                tube(t, x, y, z, lo, hi, a, b.tube, light, tint(col[i]), true);
                for (int k : new int[] { stack, other }) {
                    lo[k] -= EPS;
                    hi[k] += EPS;
                }
                tube(t, x, y, z, lo, hi, a, glow, FULL_BRIGHT, col[i], false);
            }
            if (!toBlock) continue;
            // the plate, and on its two upright sides an icon for each lane touching the block
            lo[a] = (side & 1) == 1 ? 12 / 16D : 0;
            hi[a] = (side & 1) == 1 ? 1 : 4 / 16D;
            lo[stack] = Math.max(0, start - 1.5 * PX);
            hi[stack] = Math.min(1, start + total + 1.5 * PX);
            lo[other] = 4.5 * PX;
            hi[other] = 11.5 * PX;
            standard(rb, b, x, y, z, b.plate, lo, hi);
            // a thin ring in the colour of the faces' mode, where the tubes go into the plate
            lo[a] = (side & 1) == 1 ? 11.5 / 16D : 4 / 16D;
            hi[a] = lo[a] + 0.5 * PX;
            lo[stack] = start - 0.5 * PX;
            hi[stack] = start + total + 0.5 * PX;
            lo[other] = MID - 0.5 * PX;
            hi[other] = MID + T + 0.5 * PX;
            int ring = ringColour(s, side);
            rb.setOverrideBlockTexture(b.ring);
            rb.setRenderBounds(lo[0], lo[1], lo[2], hi[0], hi[1], hi[2]);
            rb.renderStandardBlockWithColorMultiplier(b, x, y, z, (ring >> 16 & 255) / 255F, (ring >> 8 & 255) / 255F, (ring & 255) / 255F);
            for (int i = 0; i < 4; i++) {
                if (!vis[i] || (s[LANE[i]] >> (6 + side) & 1) == 0) continue;
                lo[a] = (side & 1) == 1 ? 12.5 / 16D : 0.5 / 16D;
                hi[a] = lo[a] + T;
                lo[stack] = pos[i];
                hi[stack] = pos[i] + T;
                lo[other] = 4.5 * PX - EPS;
                hi[other] = 11.5 * PX + EPS;
                for (int dir = 0; dir < 6; dir++) if (AXIS[dir] == other) icon(t, x, y, z, dir, lo, hi, b.laneIcons[i]);
            }
        }
        // collars at a straight run's joins; elsewhere a core where the arms meet
        double l0 = start - PX, l1 = start + total + PX, m0 = MID - PX, m1 = MID + T + PX;
        if (straight) { // a slim collar: half a pixel proud of the tubes
            l0 += 0.5 * PX;
            l1 -= 0.5 * PX;
            m0 += 0.5 * PX;
            m1 -= 0.5 * PX;
            int a = arms == 3 ? 1 : arms == 12 ? 2 : 0, stack = a == 1 ? 0 : 1, other = 3 - a - stack;
            lo[stack] = l0;
            hi[stack] = l1;
            lo[other] = m0;
            hi[other] = m1;
            lo[a] = 0;
            hi[a] = 0.5 * PX;
            standard(rb, b, x, y, z, core, lo, hi);
            lo[a] = 1 - 0.5 * PX;
            hi[a] = 1;
            standard(rb, b, x, y, z, core, lo, hi);
        } else {
            boolean upright = (arms & 3) != 0, level = (arms & 60) != 0 || arms == 0;
            lo[0] = upright ? l0 : m0;
            hi[0] = upright ? l1 : m1;
            lo[1] = level ? l0 : m0;
            hi[1] = level ? l1 : m1;
            lo[2] = m0;
            hi[2] = m1;
            standard(rb, b, x, y, z, core, lo, hi);
        }
        rb.clearOverrideBlockTexture();
        rb.setRenderBounds(0, 0, 0, 1, 1, 1);
        return true;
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
        return mode == null || mode == FaceMode.OFF ? 0x505050 : mode.colour;
    }

    /** The tube's body: a touch of its lane's colour in the metal. */
    static int tint(int col) {
        int r = 255 - ((255 - (col >> 16 & 255)) * 3 >> 3), g = 255 - ((255 - (col >> 8 & 255)) * 3 >> 3), b = 255 - ((255 - (col & 255)) * 3 >> 3);
        return r << 16 | g << 8 | b;
    }

    static void standard(RenderBlocks rb, BlockConduit b, int x, int y, int z, IIcon icon, double[] lo, double[] hi) {
        rb.setOverrideBlockTexture(icon);
        rb.setRenderBounds(lo[0], lo[1], lo[2], hi[0], hi[1], hi[2]);
        rb.renderStandardBlock(b, x, y, z);
    }

    /**
     * The four long faces of a box along coordinate {@code a}: the texture runs along it (16 px a block, so the strip
     * lines up from block to block), its top three rows across the face (row 0 at the top edge of an upright face).
     */
    static void tube(Tessellator t, double x, double y, double z, double[] lo, double[] hi, int a, IIcon icon, int light, int col,
        boolean shaded) {
        double[] v = new double[3];
        for (int dir = 0; dir < 6; dir++) {
            int n = AXIS[dir];
            if (n == a) continue;
            int across = 3 - a - n;
            if (light >= 0) t.setBrightness(light);
            else t.setNormal(dir == 4 ? -1 : dir == 5 ? 1 : 0, dir == 0 ? -1 : dir == 1 ? 1 : 0, dir == 2 ? -1 : dir == 3 ? 1 : 0);
            float f = shaded ? SHADE[dir] : 1;
            t.setColorOpaque_F((col >> 16 & 255) / 255F * f, (col >> 8 & 255) / 255F * f, (col & 255) / 255F * f);
            for (int corner : CORNERS[dir]) {
                for (int k = 0; k < 3; k++) v[k] = (corner >> k & 1) != 0 ? hi[k] : lo[k];
                double along = v[a] * 16;
                double off = (v[across] - lo[across]) * 16;
                if (across == 1) off = (hi[1] - v[1]) * 16; // upright faces: row 0 on top
                t.addVertexWithUV(x + v[0], y + v[1], z + v[2], icon.getInterpolatedU(along), icon.getInterpolatedV(Math.min(3, off)));
            }
        }
    }

    /** One face showing the whole icon, upright, at full brightness (the plate's lane icons). */
    static void icon(Tessellator t, double x, double y, double z, int dir, double[] lo, double[] hi, IIcon icon) {
        int n = AXIS[dir], up = n == 1 ? 2 : 1, uAxis = 3 - n - up;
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
        int[] strands = { 0, 1, 3 }, col = { ITEMS, LIQUID, GAS, ESSENTIA };
        double total = 3 * T + 2 * GAP, start = (1 - total) / 2;
        double[] lo = new double[3], hi = new double[3];
        t.startDrawingQuads();
        for (int k = 0; k < 3; k++) {
            lo[0] = 0;
            hi[0] = 1;
            lo[1] = start + k * (T + GAP);
            hi[1] = lo[1] + T;
            lo[2] = MID;
            hi[2] = MID + T;
            tube(t, 0, 0, 0, lo, hi, 0, b.tube, -1, tint(col[strands[k]]), false);
            lo[1] -= EPS;
            hi[1] += EPS;
            lo[2] -= EPS;
            hi[2] += EPS;
            tube(t, 0, 0, 0, lo, hi, 0, b.glowStill, -1, col[strands[k]], false);
        }
        t.draw();
        IIcon core = b.getIcon(0, meta);
        for (double at : new double[] { 0, 14 / 16D }) {
            rb.setRenderBounds(at, start - PX, MID - PX, at + 2 / 16D, start + total + PX, MID + T + PX);
            RenderPipe.itemBox(b, rb, core, 0xFFFFFF);
        }
        GL11.glPopMatrix();
        rb.setRenderBounds(0, 0, 0, 1, 1, 1);
    }
}
