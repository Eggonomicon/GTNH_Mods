package com.valier.tweaks.grid;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.machine.PowerRules;
import com.valier.tweaks.machine.TileSoloMachine;

/**
 * 2.30.0: a machine's power tag: the name of a Grid network of its team. A generator gives its power to it as if a plug
 * stood at its front, a machine takes what it needs as if a point stood beside it, with nothing placed. Behind it is a plug
 * or point that is in no world: the network treats it as any other, with its loss, its shares and its figures.
 */
public final class PowerTag {

    /** What a machine's tag does: nothing, bring power to it, or take its power away. */
    public static final int NONE = 0, TAKES = 1, GIVES = 2;

    private final TileSoloMachine of;
    private TileGrid node;
    /** What a plug held as its chunk went. */
    private long kept;

    public PowerTag(TileSoloMachine of) {
        this.of = of;
    }

    private static final class In extends TileGridPlug {

        long most;

        @Override
        long euCap() {
            return 2 * most;
        }

        @Override
        public long maxPerTick() {
            return Long.MAX_VALUE / 8;
        }

        /** All the machine offers: its own amps are the limit. */
        @Override
        public long injectEnergyUnits(ForgeDirection side, long voltage, long amperage) {
            if (voltage <= 0 || amperage <= 0 || network == null || network == GridNet.delivering) return 0;
            most = Math.max(most, voltage * amperage);
            long a = Math.min(amperage, (euCap() - eu) / voltage);
            if (a <= 0) return 0;
            eu += a * voltage;
            inThisTick += a * voltage;
            return a;
        }

        @Override
        void refreshNear() {}

        @Override
        void joinIc2(boolean join) {}
    }

    private static final class Out extends TileGridPoint {

        final TileSoloMachine of;
        /** As of the last look: a full machine is asked nothing more than its room. */
        int amps = 1;

        Out(TileSoloMachine of) {
            this.of = of;
        }

        @Override
        boolean active() {
            return of.ready();
        }

        @Override
        int amps() {
            return amps;
        }

        @Override
        long demand() {
            return of.room() < 1 ? 0 : super.demand();
        }

        @Override
        public long maxPerTick() {
            return Math.max(1, of.volts()) * amps();
        }

        @Override
        void refreshNear() {}
    }

    /** Once a second, and when the tag or the machine changes: joins the network named, or leaves. */
    public void look() {
        int want = of.powerTag()
            .isEmpty() ? NONE : PowerRules.tagged(of.kind(), of.mode());
        String name = want == NONE ? "" : GridNets.clean(of.powerTag()), scope = want == NONE ? "" : of.team();
        if (name.isEmpty()) want = NONE;
        if (node != null && (want == NONE || want == GIVES != node instanceof TileGridPlug || !node.net.equals(name) || !node.scope.equals(scope))) drop();
        if (want == NONE) {
            kept = of.takeBack(kept);
            return;
        }
        if (node == null) {
            node = want == GIVES ? new In() : new Out(of);
            node.setWorldObj(of.getWorldObj());
            node.net = name;
            node.scope = scope;
            node.setOwner(of.owner());
            if (node instanceof In) {
                In in = (In) node;
                in.eu = kept;
                in.most = kept;
                kept = 0;
            }
        }
        node.xCoord = of.xCoord;
        node.yCoord = of.yCoord;
        node.zCoord = of.zCoord;
        node.tier = GridTier.clamp(of.tier() - 1);
        if (node instanceof Out) {
            ((Out) node).amps = (int) Math.min(1 << 20, of.wantedAmps());
            java.util.Arrays.fill(node.nearKind, 0);
            java.util.Arrays.fill(node.near, null);
            if (GridEnergy.GT) for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) if (of.inputEnergyFrom(d.getOpposite())) {
                node.near[d.ordinal()] = of;
                node.nearKind[d.ordinal()] = 1;
                break;
            }
        }
        if (node.network == null) GridNets.join(node);
    }

    /** Its chunk goes, it is broken, or its tag is another one now. */
    public void drop() {
        if (node == null) return;
        GridNets.leave(node);
        kept = kept();
        node = null;
    }

    /** EU on its way that is still the machine's. */
    public long kept() {
        return node instanceof In ? ((In) node).eu : kept;
    }

    public void keep(long eu) {
        kept = Math.max(0, eu);
    }

    public boolean gives() {
        return node instanceof In;
    }

    /** What a generator hands its power to: the network when it has a tag, else what stands there. */
    public static TileEntity front(TileSoloMachine m, net.minecraft.world.World w, int x, int y, int z) {
        PowerTag t = m.link();
        if (t == null || !(t.node instanceof In)) return w.getTileEntity(x, y, z);
        t.node.xCoord = x;
        t.node.yCoord = y;
        t.node.zCoord = z;
        return t.node;
    }

    /** Whether a Grid plug there would take a packet that high. */
    public static boolean plug(TileEntity te, long volts) {
        return te instanceof In || te instanceof TileGridPlug && ((TileGridPlug) te).network != null && GridTier.volts(((TileGridPlug) te).tier) >= volts;
    }

    // ---- for the tests ---------------------------------------------------------------------------------------------------

    /** A tick of a network; false when there is none. */
    public static boolean run(String scope, String name) {
        GridNet n = GridNets.find(scope, GridNets.clean(name));
        if (n != null) n.tick(1);
        return n != null;
    }

    /** EU in a plug put on that network. */
    public static long plugged(TileEntity te, String scope, String name) {
        TileGridPlug p = (TileGridPlug) te;
        if (p.network == null) GridNets.link(p, scope, name);
        return p.eu;
    }
}
