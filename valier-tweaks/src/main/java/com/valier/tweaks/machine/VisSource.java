package com.valier.tweaks.machine;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.visnet.TileVisNode;

/** 2.32.0: an Auric Observatory as Thaumcraft's vis relays see it: an energized node at its controller, in no world itself. */
final class VisSource extends TileVisNode {

    private final TileGrandMachine of;

    VisSource(TileGrandMachine of) {
        this.of = of;
        setWorldObj(of.getWorldObj());
        xCoord = of.xCoord;
        yCoord = of.yCoord;
        zCoord = of.zCoord;
    }

    /** As an energized node does for itself every two seconds: it joins, and sees whether its relays still see it. */
    void look() {
        nodeCounter = 0;
        updateEntity();
    }

    void drop() {
        invalidate();
    }

    @Override
    public int getRange() {
        return 8;
    }

    @Override
    public boolean isSource() {
        return true;
    }

    @Override
    public int consumeVis(Aspect aspect, int amount) {
        ObservatoryWork.Sky s = ObservatoryWork.sky(of);
        int p = aspect == null ? -1 : Star.at(aspect.getTag()), n = p < 0 ? 0 : Math.min(amount, s.vis[p]);
        if (n <= 0) return 0;
        s.vis[p] -= n;
        s.spent();
        return n;
    }
}
