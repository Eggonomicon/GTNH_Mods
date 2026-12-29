package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.ModBlocks;

/**
 * 2.19.0: how a Valier multiblock is built: 3 wide, 3 to 7 long, up to 5 high. Positions are {a, h, d}: across (-1 to 1),
 * height (its controller is at 1) and depth behind the front.
 */
public abstract class Shape {

    public static final int MIN = 3, MAX = 7;

    /** The {@link BlockMachinePart} kind wanted at a position; -1: the controller; -2: nothing. */
    public abstract int part(int a, int h, int d, int length);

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
    public int missing(IBlockAccess w, int x, int y, int z, int facing, int length, int[][] into) {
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

    /** The longest complete one here, or 0. */
    public int find(IBlockAccess w, int x, int y, int z, int facing) {
        for (int l = MAX; l >= MIN; l--) if (missing(w, x, y, z, facing, l, null) == 0) return l;
        return 0;
    }

    /** Blocks of each part kind a length needs. */
    public int[] count(int length) {
        int[] n = new int[BlockMachinePart.NAMES.length];
        for (int h = 0; h <= 4; h++) for (int d = 0; d < length; d++) for (int a = -1; a <= 1; a++) {
            int k = part(a, h, d, length);
            if (k >= 0) n[k]++;
        }
        return n;
    }
}
