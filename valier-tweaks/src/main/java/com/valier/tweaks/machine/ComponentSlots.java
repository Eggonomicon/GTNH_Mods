package com.valier.tweaks.machine;

import java.util.Arrays;

/** Stable slot IDs. The second component tray follows the voltage core, never the output tray. */
final class ComponentSlots {
    static final int COUNT = TileRecipeMachine.IN * 2;
    static final int FIRST = TileSoloMachine.SLOTS;
    static final int SIZE = FIRST + TileRecipeMachine.IN;
    static final int TANKS = 8;
    static final String MARKER = "CoALWide60";

    private ComponentSlots() {}

    static int index(int n) {
        if (n < 0 || n >= COUNT) throw new IllegalArgumentException("component input " + n);
        return n < TileRecipeMachine.IN ? n : n - TileRecipeMachine.IN + FIRST;
    }

    static boolean extra(int i) {
        return i >= FIRST && i < SIZE;
    }

    /** Called only by a known component block, or before reading its previously marked NBT. */
    static void procession(TileGrandMachine m) {
        if (m.slots.length == FIRST) {
            m.slots = Arrays.copyOf(m.slots, FIRST + 1);
            m.all = null;
        }
    }

    static void prepare(TileGrandMachine m) {
        if (m.slots.length == FIRST) {
            m.slots = Arrays.copyOf(m.slots, SIZE);
            m.all = null;
        }
        if (m.fluidIn.length == TileGrandMachine.TANKS_IN)
            m.fluidIn = Arrays.copyOf(m.fluidIn, TANKS);
    }

    static int[][] grid(int[][] base) {
        int[][] at = Arrays.copyOf(base, SIZE);
        for (int i = 0; i < 9; i++) {
            int x = 60 + i % 3 * 18, y = 21 + i / 3 * 18;
            at[i] = new int[] { x, y };
            at[FIRST + i] = new int[] { x + 54, y };
            at[TileRecipeMachine.IN + i] = new int[] { x + 108, y };
        }
        return at;
    }
}
