package com.valier.tweaks.machine;

/**
 * 2.19.0: how the steam machines are built: 3 wide, 3 high and 3 to 7 long. Front and back are walls of casings, the
 * controller in the front's middle and a shell in the back's. Between them: casings above and below, shells along the
 * sides and a brass core through the middle. Glass tanks stand on top, on every second row.
 */
public final class LongShape extends Shape {

    public static final Shape SHAPE = new LongShape();

    private LongShape() {}

    @Override
    public int part(int a, int h, int d, int length) {
        if (h == 3) return a == 0 && d % 2 == 1 ? BlockMachinePart.TANK : -2;
        if (h < 0 || h > 3) return -2;
        if (d == 0) return a == 0 && h == 1 ? -1 : BlockMachinePart.CASING;
        if (d == length - 1) return a == 0 && h == 1 ? BlockMachinePart.SHELL : BlockMachinePart.CASING;
        return h != 1 ? BlockMachinePart.CASING : a == 0 ? BlockMachinePart.CORE : BlockMachinePart.SHELL;
    }
}
