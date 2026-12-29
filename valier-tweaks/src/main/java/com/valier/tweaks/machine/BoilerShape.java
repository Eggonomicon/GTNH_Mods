package com.valier.tweaks.machine;

import net.minecraft.world.IBlockAccess;

/**
 * 2.18.0: how an Arcane Boiler is built, 3 wide and 3 to 7 long. Its front is a wall of casings with the controller in the
 * middle; behind it a row of casings along the ground and two rows of shells on them; a two-high chimney stands on the
 * front, and three glass tanks on the back.
 */
public final class BoilerShape {

    public static final int MIN = Shape.MIN, MAX = Shape.MAX;
    public static final Shape SHAPE = new Shape() {

        @Override
        public int part(int a, int h, int d, int length) {
            return BoilerShape.part(a, h, d, length);
        }
    };

    private BoilerShape() {}

    public static int part(int a, int h, int d, int length) {
        if (h == 3 || h == 4) {
            if (d == 0 && a == 0) return BlockMachinePart.CHIMNEY;
            return h == 3 && d == length - 1 ? BlockMachinePart.TANK : -2;
        }
        if (h < 0 || h > 4) return -2;
        if (d == 0) return a == 0 && h == 1 ? -1 : BlockMachinePart.CASING;
        return h == 0 ? BlockMachinePart.CASING : BlockMachinePart.SHELL;
    }

    public static int[] offset(int facing, int a, int h, int d) {
        return Shape.offset(facing, a, h, d);
    }

    public static boolean is(IBlockAccess w, int x, int y, int z, int kind) {
        return Shape.is(w, x, y, z, kind);
    }

    public static int missing(IBlockAccess w, int x, int y, int z, int facing, int length, int[][] into) {
        return SHAPE.missing(w, x, y, z, facing, length, into);
    }

    public static int find(IBlockAccess w, int x, int y, int z, int facing) {
        return SHAPE.find(w, x, y, z, facing);
    }

    public static int[] count(int length) {
        return SHAPE.count(length);
    }
}
