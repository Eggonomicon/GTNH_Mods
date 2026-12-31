package com.valier.tweaks.machine;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** 2.25.0: our machines, whole and with a voltage core, for the network's crafting self-test. */
public final class AdnBench {

    private AdnBench() {}

    public static TileEntity solo(World w, int x, int y, int z, String kind, int tier) {
        MachineShots.solo(w, x, y, z, SoloKind.valueOf(kind), 2);
        return ready(w, x, y, z, tier);
    }

    /** Its controller at x, y, z looks north; it lies behind that. */
    public static TileEntity grand(World w, int x, int y, int z, String kind, int tier) {
        MachineShots.grand(w, x, y, z, GrandKind.valueOf(kind), 2, true);
        return ready(w, x, y, z, tier);
    }

    public static int[] size(String kind) {
        return MachineShots.size(GrandKind.valueOf(kind));
    }

    private static TileEntity ready(World w, int x, int y, int z, int tier) {
        TileSoloMachine b = (TileSoloMachine) w.getTileEntity(x, y, z);
        SoloSelfTest.fresh(b);
        SoloSelfTest.tier(b, tier);
        b.check();
        return b;
    }

    public static void feed(TileEntity te) {
        if (te instanceof TileSoloMachine) ((TileSoloMachine) te).eu = ((TileSoloMachine) te).euCap();
    }

    /** Its Infuser asks that player's research. */
    public static void infuserFor(String who) {
        SoloThaum.Infuser.tester = who;
    }

    public static int essentia(TileEntity te) {
        return ((TileSoloMachine) te).essentiaHeld();
    }

    public static String state(TileEntity te) {
        TileSoloMachine b = (TileSoloMachine) te;
        return "circuit " + b.circuit + ", status " + b.status + ", job " + (b.job != null) + ", finished " + b.finished;
    }
}
