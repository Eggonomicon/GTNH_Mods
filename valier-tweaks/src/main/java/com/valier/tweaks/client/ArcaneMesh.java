package com.valier.tweaks.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import com.valier.tweaks.TweaksConfig;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeKind;
import com.valier.tweaks.pipe.PipeTier;

/**
 * 2.28.0: the arcane look of pipes and conduits, in boxes: a rod of light in a casing with runes cut out of it, and gold
 * where they join. It only puts quads into the tessellator, so it goes into the chunk's mesh and costs nothing a frame;
 * the light that drifts along is one texture's own animation, the same for every pipe ({@code conduitGlowPulse = false}
 * holds it still). A straight pipe takes 13 quads, 5 fewer than the plain one before it.
 * <p>
 * Textures: {@code tools/arcane_look.py}. Boxes are {x, y, z} low and high in blocks; axes 0 x, 1 y, 2 z.
 */
public final class ArcaneMesh {

    static final int FULL_BRIGHT = 0xF000F0;
    /** Coordinate each side's normal lies along. */
    static final int[] AXIS = { 1, 1, 2, 2, 0, 0 };
    /** Each side's four corners: bit 0 x high, bit 1 y high, bit 2 z high (vanilla's winding). */
    private static final int[][] CORNERS = { { 4, 0, 1, 5 }, { 7, 3, 2, 6 }, { 2, 3, 1, 0 }, { 6, 4, 5, 7 }, { 6, 2, 0, 4 }, { 5, 1, 3, 7 } };
    private static final float[] SHADE = { 0.55F, 1F, 0.8F, 0.8F, 0.65F, 0.65F };

    private static IIcon light, lightStill, lane;
    static IIcon plate;
    private static final IIcon[] CAGES = new IIcon[PipeKind.values().length], JOINTS = new IIcon[PipeTier.COUNT], PANELS = new IIcon[PipeTier.COUNT];

    /** Called by the pipes' blocks, whichever comes first or again. */
    public static void register(IIconRegister r) {
        String m = ValierTweaks.MODID + ":";
        light = r.registerIcon(m + "arcane_light");
        lightStill = r.registerIcon(m + "arcane_light_still");
        lane = r.registerIcon(m + "arcane_cage_lane");
        plate = r.registerIcon(m + "pipe_plate");
        for (PipeKind k : PipeKind.values()) CAGES[k.ordinal()] = r.registerIcon(m + "arcane_cage_" + k.word);
        for (int t = 0; t < PipeTier.COUNT; t++) {
            JOINTS[t] = r.registerIcon(m + "arcane_joint_" + t);
            PANELS[t] = r.registerIcon(m + "arcane_panel_" + t);
        }
    }

    static IIcon glow() {
        return TweaksConfig.conduitGlowPulse ? light : lightStill;
    }

    static IIcon cage(PipeKind k) {
        return CAGES[k.ordinal()];
    }

    static IIcon lane() {
        return lane;
    }

    static IIcon joint(int tier) {
        return JOINTS[PipeTier.clamp(tier)];
    }

    public static IIcon panel(int tier) {
        return PANELS[PipeTier.clamp(tier)];
    }

    static int colour(PipeKind k) {
        return k == PipeKind.ITEM ? ConduitRender.ITEMS : k == PipeKind.FLUID ? ConduitRender.LIQUID : ConduitRender.ESSENTIA;
    }

    private final Tessellator t = Tessellator.instance; // for this one block only
    private final double x, y, z;
    /** The light the block stands in, or -1 for an item: normals instead. */
    private final int light0;

    ArcaneMesh(double x, double y, double z, int light) {
        this.x = x;
        this.y = y;
        this.z = z;
        light0 = light;
    }

    static ArcaneMesh in(IBlockAccess w, Block b, int x, int y, int z) {
        return new ArcaneMesh(x, y, z, b.getMixedBrightnessForBlock(w, x, y, z));
    }

    // ---- one side of a box -------------------------------------------------------------------------------------------

    /**
     * A side, its texture's u running from u0 to u1 along the axis ua, its v from v0 to v1 along the other one. lit: at full
     * brightness and unshaded.
     */
    void side(int dir, double[] lo, double[] hi, IIcon icon, int ua, double u0, double u1, double v0, double v1, int col, boolean lit) {
        int va = 3 - AXIS[dir] - ua;
        if (light0 >= 0) t.setBrightness(lit ? FULL_BRIGHT : light0);
        else t.setNormal(dir == 4 ? -1 : dir == 5 ? 1 : 0, dir == 0 ? -1 : dir == 1 ? 1 : 0, dir == 2 ? -1 : dir == 3 ? 1 : 0);
        float f = lit || light0 < 0 ? 1 : SHADE[dir];
        t.setColorOpaque_F((col >> 16 & 255) / 255F * f, (col >> 8 & 255) / 255F * f, (col & 255) / 255F * f);
        for (int c : CORNERS[dir]) {
            boolean u = (c >> ua & 1) != 0, v = (c >> va & 1) != 0;
            t.addVertexWithUV(x + ((c & 1) != 0 ? hi[0] : lo[0]), y + ((c & 2) != 0 ? hi[1] : lo[1]), z + ((c & 4) != 0 ? hi[2] : lo[2]),
                icon.getInterpolatedU(u ? u1 : u0), icon.getInterpolatedV(v ? v1 : v0));
        }
    }

    /** The texture's part u to U, v to V (sixteenths) on a side, upright on upright ones. */
    void patch(int dir, double[] lo, double[] hi, IIcon icon, double u, double U, double v, double V, int col, boolean lit) {
        int ua = AXIS[dir] == 0 ? 2 : 0;
        boolean up = AXIS[dir] != 1;
        side(dir, lo, hi, icon, ua, u, U, up ? V : v, up ? v : V, col, lit);
    }

    /** The four long sides of a box along an axis: the texture runs along it, 16 to a block, its top rows across it. */
    void along(int axis, double[] lo, double[] hi, IIcon icon, int col, boolean lit) {
        for (int dir = 0; dir < 6; dir++) {
            int n = AXIS[dir];
            if (n == axis) continue;
            int across = 3 - axis - n;
            double w = (hi[across] - lo[across]) * 16;
            side(dir, lo, hi, icon, axis, lo[axis] * 16, hi[axis] * 16, across == 1 ? w : 0, across == 1 ? 0 : w, col, lit);
        }
    }

    /** A side read from each corner inwards, so a frame fits it whatever its size. */
    void framed(int dir, double[] lo, double[] hi, IIcon icon) {
        int n = AXIS[dir], ua = n == 0 ? 2 : 0, va = 3 - n - ua;
        double[] a = lo.clone(), b = hi.clone();
        for (int q = 0; q < 4; q++) {
            double um = (lo[ua] + hi[ua]) / 2, vm = (lo[va] + hi[va]) / 2;
            a[ua] = (q & 1) == 0 ? lo[ua] : um;
            b[ua] = (q & 1) == 0 ? um : hi[ua];
            a[va] = (q & 2) == 0 ? lo[va] : vm;
            b[va] = (q & 2) == 0 ? vm : hi[va];
            double u = (um - lo[ua]) * 16, v = (vm - lo[va]) * 16;
            side(dir, a, b, icon, ua, (q & 1) == 0 ? 0 : u, (q & 1) == 0 ? u : 0, (q & 2) == 0 ? 0 : v, (q & 2) == 0 ? v : 0, 0xFFFFFF, false);
        }
    }

    // ---- a pipe ------------------------------------------------------------------------------------------------------

    private static final double PX = 1 / 16D, LO = 5 * PX, HI = 11 * PX, IN = .5 * PX;

    /** From a to b along an axis: the light, and the casing round it. */
    void run(PipeKind k, int axis, double a, double b) {
        double[] lo = { LO + IN, LO + IN, LO + IN }, hi = { HI - IN, HI - IN, HI - IN };
        lo[axis] = a;
        hi[axis] = b;
        along(axis, lo, hi, glow(), colour(k), true);
        for (int i = 0; i < 3; i++) if (i != axis) {
            lo[i] = LO;
            hi[i] = HI;
        }
        along(axis, lo, hi, cage(k), 0xFFFFFF, false);
    }

    /** The gold collar in a straight pipe's middle, with its tier's gem on four sides. */
    void collar(int axis, int tier) {
        double[] lo = { LO - IN, LO - IN, LO - IN }, hi = { HI + IN, HI + IN, HI + IN };
        lo[axis] = 7 * PX;
        hi[axis] = 9 * PX;
        IIcon i = joint(tier);
        for (int dir = 0; dir < 6; dir++) {
            if (AXIS[dir] == axis) patch(dir, lo, hi, i, 7, 14, 0, 7, 0xFFFFFF, false);
            else side(dir, lo, hi, i, 3 - axis - AXIS[dir], 0, 7, 7, 9, 0xFFFFFF, false);
        }
    }

    /** Where pipes meet: a cube with a lit gem in each side that no pipe leaves by. */
    void hub(PipeKind k, int tier, int arms) {
        double[] lo = { LO - IN, LO - IN, LO - IN }, hi = { HI + IN, HI + IN, HI + IN }, a = { LO + .2 * PX, LO + .2 * PX, LO + .2 * PX }, b = { HI - .2 * PX, HI - .2 * PX, HI - .2 * PX };
        for (int dir = 0; dir < 6; dir++) {
            patch(dir, lo, hi, joint(tier), 0, 7, 0, 7, 0xFFFFFF, false);
            if ((arms >> dir & 1) == 0) patch(dir, a, b, glow(), 5, 11, 5, 11, colour(k), true);
        }
    }

    /** The plate where a pipe touches a block, and before it a ring of light in the colour of what that side does (0: off). */
    void plate(int side, double[] lo, double[] hi, double[] ringLo, double[] ringHi, int mode) {
        int a = AXIS[side];
        boolean high = (side & 1) == 1;
        for (int dir = 0; dir < 6; dir++) {
            if (dir == side) continue; // against the block
            if (AXIS[dir] != a) {
                double w = Math.min(14, (hi[3 - a - AXIS[dir]] - lo[3 - a - AXIS[dir]]) * 16);
                side(dir, lo, hi, joint(0), 3 - a - AXIS[dir], 7.5, 7.5 + Math.min(6, w), .5, 1.5, 0xFFFFFF, false);
            } else framed(dir, lo, hi, plate);
        }
        int back = high ? side - 1 : side + 1;
        for (int dir = 0; dir < 6; dir++) {
            if (dir == side) continue;
            if (dir == back) patch(dir, ringLo, ringHi, lightStill, 2, 12, 2, 12, mode == 0 ? 0x3A3346 : mode, mode != 0);
            else side(dir, ringLo, ringHi, lightStill, 3 - a - AXIS[dir], 2, 12, 5, 6, mode == 0 ? 0x4A4258 : mode, mode != 0);
        }
    }

    /** A box sticking out from the middle towards a side: from there to there along it, so wide across. */
    static double[][] arm(int side, double lo, double hi, double from, double to) {
        double[] a = { lo, lo, lo }, b = { hi, hi, hi };
        int n = AXIS[side];
        a[n] = (side & 1) == 1 ? from : 1 - to;
        b[n] = (side & 1) == 1 ? to : 1 - from;
        return new double[][] { a, b };
    }

    // ---- a barrel in the Arcane look -----------------------------------------------------------------------------------

    /** The seals that glow on a block's faces. */
    void seals(Block b, IBlockAccess w, int bx, int by, int bz, int facing, IIcon side, IIcon top, IIcon front, int col) {
        double e = .002;
        double[] lo = { -e, -e, -e }, hi = { 1 + e, 1 + e, 1 + e };
        for (int d = 0; d < 6; d++) {
            net.minecraftforge.common.util.ForgeDirection f = net.minecraftforge.common.util.ForgeDirection.getOrientation(d);
            if (w != null && !b.shouldSideBeRendered(w, bx + f.offsetX, by + f.offsetY, bz + f.offsetZ, d)) continue;
            patch(d, lo, hi, d < 2 ? top : d == facing ? front : side, 0, 16, 0, 16, col, true);
        }
    }
}
