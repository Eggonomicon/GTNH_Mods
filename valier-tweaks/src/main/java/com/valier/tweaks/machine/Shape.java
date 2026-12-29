package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.ModBlocks;

/**
 * 2.19.0: how a Valier multiblock is built: 3 wide, 3 to 7 long, up to 5 high. Positions are {a, h, d}: across (-1 to 1),
 * height (its controller is at 1) and depth behind the front. 2.22.0: the larger ones ({@link GrandShape}) say their own size and blocks.
 */
public abstract class Shape {

    public static final int MIN = 3, MAX = 7;
    /** How far from a controller its own blocks may be. */
    static final int REACH = 9;

    /** Its shortest and longest; the first and last place across; its lowest and highest layer. */
    public int min() {
        return MIN;
    }

    public int max() {
        return MAX;
    }

    public int low() {
        return -1;
    }

    public int high() {
        return 1;
    }

    public int bottom() {
        return 0;
    }

    public int top() {
        return 4;
    }

    /** How many kinds of block it is built of, and one of each. */
    public int kinds() {
        return BlockMachinePart.NAMES.length;
    }

    public ItemStack item(int kind) {
        return new ItemStack(ModBlocks.machinePart, 1, kind);
    }

    /** Whether the block at x, y, z will do for a kind. */
    public boolean fits(IBlockAccess w, int x, int y, int z, int kind) {
        return is(w, x, y, z, kind);
    }

    /** Whether an item will do for a kind. */
    public boolean fits(ItemStack s, int kind) {
        return s != null && s.getItem() == net.minecraft.item.Item.getItemFromBlock(ModBlocks.machinePart) && s.getItemDamage() == kind;
    }

    /** The lowest and highest corner in the world, from a controller at 0, 0, 0. */
    public int[] corners(int facing, int length) {
        int[] p = offset(facing, low(), bottom(), 0), q = offset(facing, high(), top(), Math.max(1, length) - 1);
        return new int[] { Math.min(p[0], q[0]), p[1], Math.min(p[2], q[2]), Math.max(p[0], q[0]), q[1], Math.max(p[2], q[2]) };
    }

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
        for (int h = bottom(); h <= top(); h++) for (int d = 0; d < length; d++) for (int a = low(); a <= high(); a++) {
            int k = part(a, h, d, length);
            if (k < 0) continue;
            int[] o = offset(facing, a, h, d);
            if (fits(w, x + o[0], y + o[1], z + o[2], k)) continue;
            if (into != null && n < into.length) into[n] = new int[] { a, h, d, k };
            n++;
        }
        return n;
    }

    /** The longest complete one here, or 0. */
    public int find(IBlockAccess w, int x, int y, int z, int facing) {
        for (int l = max(); l >= min(); l--) if (missing(w, x, y, z, facing, l, null) == 0) return l;
        return 0;
    }

    /** Blocks of each part kind a length needs. */
    public int[] count(int length) {
        int[] n = new int[kinds()];
        for (int h = bottom(); h <= top(); h++) for (int d = 0; d < length; d++) for (int a = low(); a <= high(); a++) {
            int k = part(a, h, d, length);
            if (k >= 0) n[k]++;
        }
        return n;
    }
}
