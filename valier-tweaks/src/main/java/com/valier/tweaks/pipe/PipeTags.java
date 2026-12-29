package com.valier.tweaks.pipe;

import java.util.List;

import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.TweaksConfig;

/** 2.18.0: a Valier machine sends a fluid straight to its team's Wireless fluid pipe faces with a tag. Server only. */
public final class PipeTags {

    private PipeTags() {}

    static final int MAX_FACES = 64;

    public static boolean any(String scope, String tag) {
        return PipeNetworks.WIRELESS.containsKey(PipeNetworks.wirelessKey(scope, PipeKind.FLUID, tag));
    }

    /** Gives s to the Push faces with that tag, highest priority first; returns how many mB they took. */
    public static int push(World from, String scope, String tag, FluidStack s) {
        List<PipeNetwork.Face> l = PipeNetworks.WIRELESS.get(PipeNetworks.wirelessKey(scope, PipeKind.FLUID, tag));
        if (l == null || s == null || s.amount <= 0) return 0;
        PipeNetwork.Face[] faces = l.toArray(new PipeNetwork.Face[0]);
        java.util.Arrays.sort(faces, PipeNetwork.BY_PRIORITY);
        FluidStack left = s.copy();
        long tick = from.getTotalWorldTime();
        for (int i = 0; i < faces.length && i < MAX_FACES && left.amount > 0; i++) {
            PipeNetwork.Face f = faces[i];
            if (f.dead || !f.cfg.mode.takesPushes()) continue;
            if (!TweaksConfig.pipeWirelessCrossDimension && f.pipe.getWorldObj() != from) continue;
            FluidMover.give(f, null, left, left.amount, tick);
        }
        return s.amount - Math.max(0, left.amount);
    }
}
