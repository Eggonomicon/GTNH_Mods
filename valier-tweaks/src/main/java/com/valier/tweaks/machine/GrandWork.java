package com.valier.tweaks.machine;

import com.valier.tweaks.ValierTweaks;

/** 2.22.0: {@link SoloWork} for the large machines. */
abstract class GrandWork extends SoloWork {

    private static final SoloWork[] OF = new SoloWork[GrandKind.ALL.length];
    private static final boolean[] ASKED = new boolean[OF.length];

    /** Null: it runs a recipe map. */
    static SoloWork of(GrandKind k) {
        int i = k.ordinal();
        if (!ASKED[i]) {
            ASKED[i] = true;
            try {
                OF[i] = make(k);
            } catch (Throwable e) {
                ValierTweaks.LOG.error("The {} can't work", k.title, e);
            }
        }
        return OF[i];
    }

    private static SoloWork make(GrandKind k) {
        switch (k) {
            case CRAFTER:
                return new SoloCrafts(false);
            case SCANNER:
                return new SoloGreg.Analyzer();
            default:
                return null;
        }
    }
}
