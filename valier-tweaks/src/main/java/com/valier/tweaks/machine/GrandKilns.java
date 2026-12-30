package com.valier.tweaks.machine;

/** Bottom first. W and R are lined masonry, V is an interchangeable tap. */
final class GrandKilns {
    private GrandKilns() {}

    static String layout(String id) {
        if ("ember_cokery".equals(id)) return "WCW/WWW/WVW|WWW/W.W/WVW|WWW/WWW/WWW";
        if ("firebrick_bloomery".equals(id)) return "RCR/RRR/RVR|RRR/R.R/RVR|RRR/R.R/RRR|RRR/R.R/RRR";
        return GrandLayouts.of(id);
    }

    static void plan(TileRecipeMachine.Job job, int duration) {
        job.eut = 0;
        job.power = 0;
        job.total = Math.max(1, duration * .9);
    }

    static int boost(int requested, double available, double cost) {
        return requested > 0 && available >= cost ? requested : 0;
    }
}
