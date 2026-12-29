package com.valier.tweaks.machine;

/**
 * 2.22.0: one tile class for each large machine, for {@link StructurePreview} only (the guide and NEI look a machine up by its
 * tile's class): never placed in a world.
 */
public final class GrandPreview {

    private GrandPreview() {}

    public static final class P0 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[0];
        }
    }

    public static final class P1 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[1];
        }
    }

    public static final class P2 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[2];
        }
    }

    public static final class P3 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[3];
        }
    }

    public static final class P4 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[4];
        }
    }

    public static final class P5 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[5];
        }
    }

    public static final class P6 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[6];
        }
    }

    public static final class P7 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[7];
        }
    }

    public static final class P8 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[8];
        }
    }

    public static final class P9 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[9];
        }
    }

    public static final class P10 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[10];
        }
    }

    public static final class P11 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[11];
        }
    }

    public static final class P12 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[12];
        }
    }

    public static final class P13 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[13];
        }
    }

    public static final class P14 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[14];
        }
    }

    public static final class P15 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[15];
        }
    }

    public static final class P16 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[16];
        }
    }

    public static final class P17 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[17];
        }
    }

    public static final class P18 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[18];
        }
    }

    public static final class P19 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[19];
        }
    }

    public static final class P20 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[20];
        }
    }

    public static final class P21 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[21];
        }
    }

    public static final class P22 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[22];
        }
    }

    public static final class P23 extends TileGrandMachine {

        @Override
        public GrandKind kind() {
            return GrandKind.ALL[23];
        }
    }

    @SuppressWarnings("unchecked")
    static final Class<? extends TileGrandMachine>[] ALL = new Class[] { P0.class, P1.class, P2.class, P3.class, P4.class, P5.class, P6.class, P7.class, P8.class, P9.class, P10.class, P11.class, P12.class, P13.class, P14.class, P15.class, P16.class, P17.class, P18.class, P19.class, P20.class, P21.class, P22.class, P23.class };
}
