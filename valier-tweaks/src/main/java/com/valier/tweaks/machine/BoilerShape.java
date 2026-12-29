package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.ModBlocks;

/**
 * 2.18.0: the Arcane Boiler's blocks. Three wide, three high and {@value #MIN} to {@value #MAX} long, the controller in
 * the middle of the front; two chimney blocks on top of the front, three glass tanks on top of the back:
 *
 * <pre>
 * front (depth 0): casing all round the controller
 * the rest:        a row of casing at the bottom, two rows of boiler shell above it
 * </pre>
 *
 * A position is (across -1..1, height 0..4, depth 0..length-1); the controller is (0, 1, 0).
 */
public final class BoilerShape {

    public static final int MIN = 3, MAX = 7;

    private BoilerShape() {}

    /** The {@link BlockMachinePart} kind wanted at a position; -1: the controller; -2: nothing. */
    public static int part(int a, int h, int d, int length) {
        if (h == 3 || h == 4) {
            if (d == 0 && a == 0) return BlockMachinePart.CHIMNEY;
            return h == 3 && d == length - 1 ? BlockMachinePart.TANK : -2;
        }
        if (h < 0 || h > 4) return -2;
        if (d == 0) return a == 0 && h == 1 ? -1 : BlockMachinePart.CASING;
        return h == 0 ? BlockMachinePart.CASING : BlockMachinePart.SHELL;
    }

    /** World offset of a position from the controller, for the way its front faces. */
    public static int[] offset(int facing, int a, int h, int d) {
        ForgeDirection f = ForgeDirection.getOrientation(facing);
        // depth goes away from the front; across is the front turned a quarter
        return new int[] { -f.offsetX * d - f.offsetZ * a, h - 1, -f.offsetZ * d + f.offsetX * a };
    }

    public static boolean is(IBlockAccess w, int x, int y, int z, int kind) {
        Block b = w.getBlock(x, y, z);
        return b == ModBlocks.machinePart && (w.getBlockMetadata(x, y, z) & 7) == kind;
    }

    /** How many blocks are missing for this length; the first {@code into.length} go into {a, h, d, kind}. */
    public static int missing(IBlockAccess w, int x, int y, int z, int facing, int length, int[][] into) {
        int n = 0;
        for (int h = 0; h <= 4; h++) for (int d = 0; d < length; d++) for (int a = -1; a <= 1; a++) {
            int k = part(a, h, d, length);
            if (k < 0) continue;
            int[] o = offset(facing, a, h, d);
            if (is(w, x + o[0], y + o[1], z + o[2], k)) continue;
            if (into != null && n < into.length) into[n] = new int[] { a, h, d, k };
            n++;
        }
        return n;
    }

    /** The longest complete boiler here, or 0. */
    public static int find(IBlockAccess w, int x, int y, int z, int facing) {
        for (int l = MAX; l >= MIN; l--) if (missing(w, x, y, z, facing, l, null) == 0) return l;
        return 0;
    }

    /** Blocks of each part kind a length needs. */
    public static int[] count(int length) {
        int[] n = new int[BlockMachinePart.NAMES.length];
        for (int h = 0; h <= 4; h++) for (int d = 0; d < length; d++) for (int a = -1; a <= 1; a++) {
            int k = part(a, h, d, length);
            if (k >= 0) n[k]++;
        }
        return n;
    }
}
