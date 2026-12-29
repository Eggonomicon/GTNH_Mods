package com.valier.tweaks.pipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

/**
 * 2.18.0: a fluid pipe (or a conduit's fluids lane) as other mods' tank code sees it, so blocks that push or pull fluid
 * themselves work on it: GregTech's fluid regulators, pumps, auto-output and connected fluid pipes, AE2's fluid buses,
 * EnderIO conduits. Before, only the pipe's own faces moved fluid.
 * <ul>
 * <li><b>In:</b> through a Provide, Pull or Push/Pull face, on at once to the network's Push faces, Request faces short
 * of it and overflow Provide faces, as if the face had pulled it (its lists, its tag, its tier's speed). A Push or Request
 * face gives to its block and takes nothing from it; Off is off.</li>
 * <li><b>Out:</b> through a Provide, Push or Request face, from the network's Provide faces.</li>
 * </ul>
 * The pipe holds nothing. It costs nothing until something calls it.
 */
final class FluidPort {

    private FluidPort() {}

    static final FluidTankInfo[] NONE = {};
    private static final FluidTankInfo[] OPEN = { new FluidTankInfo(null, 1000) };
    /** Set while a push or pull runs, so a tank that passes fluid on at once can't come back round into a pipe. */
    private static boolean busy;

    static boolean open(TilePipe p, ForgeDirection from) {
        return p.kind() == PipeKind.FLUID && from != null && from != ForgeDirection.UNKNOWN && (p.blocked >> from.ordinal() & 1) == 0;
    }

    private static boolean server(TilePipe p) {
        return p.getWorldObj() != null && !p.getWorldObj().isRemote;
    }

    /** The face on that side. A block there that shows no tank (some only push) goes by the default settings. */
    private static PipeNetwork.Face port(TilePipe p, ForgeDirection from) {
        PipeNetwork net = PipeNetworks.networkAt(p.getWorldObj(), p.xCoord, p.yCoord, p.zCoord, PipeKind.FLUID);
        if (net == null || net.tooBig) return null;
        int side = from.ordinal();
        for (PipeNetwork.Face f : net.all) if (f.pipe == p && f.side == side && !f.dead) return f;
        World w = p.getWorldObj();
        int x = p.xCoord + from.offsetX, y = p.yCoord + from.offsetY, z = p.zCoord + from.offsetZ;
        if (y < 0 || y >= w.getHeight() || !w.blockExists(x, y, z) || !TeamScope.mayUse(p.owner, w, x, z)) return null;
        TileEntity te = w.getTileEntity(x, y, z);
        if (TilePipe.isPipe(te)) return null;
        long now = w.getTotalWorldTime();
        if (now - p.joinedAt >= 20 || now < p.joinedAt) { // a cover put on since: join it properly
            p.joinedAt = now;
            TilePipe.refresh(p.host());
            if (p.blockOn(side)) return null; // its network is made again within a tick
        }
        return new PipeNetwork.Face(net, p, side, new FaceConfig());
    }

    private static boolean letsIn(FaceMode m) {
        return m == FaceMode.PROVIDE || m.pulls();
    }

    private static boolean letsOut(FaceMode m) {
        return m == FaceMode.PROVIDE || m == FaceMode.INSERT || m == FaceMode.REQUEST;
    }

    // ---- in ---------------------------------------------------------------------------------------------------------

    static int fill(TilePipe p, ForgeDirection from, FluidStack s, boolean doFill) {
        if (busy || s == null || s.amount <= 0 || s.getFluid() == null || !server(p) || !open(p, from)) return 0;
        busy = true;
        try {
            PipeNetwork.Face f = port(p, from);
            if (f == null || !letsIn(f.cfg.mode) || !f.powered()) return 0;
            long tick = p.getWorldObj()
                .getTotalWorldTime();
            IFluidHandler src = FluidMover.tank(f);
            List<PipeNetwork.Face> inserts = PipeNetworks.partners(f, FaceMode.INSERT, false);
            List<PipeNetwork.Face> requests = PipeNetworks.partners(f, FaceMode.REQUEST, false);
            List<PipeNetwork.Face> overflow = PipeNetworks.partners(f, FaceMode.PROVIDE, true);
            if (f.cfg.heldFluid != null) { // what nothing took last time goes first
                f.cfg.heldFluid = FluidMover.deliver(f, src, f.cfg.heldFluid, inserts, requests, overflow);
                p.markDirty();
                if (f.cfg.heldFluid != null) return 0;
            }
            FaceConfig c = f.cfg;
            if (c.inAt > tick || tick - c.inAt >= c.interval(f.tier)) {
                c.inAt = tick;
                c.inUsed = 0;
            }
            int max = Math.min(s.amount, c.perTransfer(PipeKind.FLUID, f.tier) - c.inUsed);
            if (max <= 0) return 0;
            FluidStack go = Fluids.copy(s, max);
            List<FluidStack> holds = Collections.singletonList(go);
            if (c.voids(go, holds)) {
                if (doFill) {
                    c.inUsed += max;
                    c.flow.add(go, max, true, tick);
                }
                return max;
            }
            if (!c.passes(go, holds)) return 0;
            int n = Math.min(max, FluidMover.room(src, go, inserts, requests, overflow));
            if (n <= 0 || !doFill) return Math.max(0, n);
            go.amount = n;
            FluidStack kind = go.copy();
            FluidStack left = FluidMover.deliver(f, src, go, inserts, requests, overflow);
            c.inUsed += n;
            int moved = n - (left == null ? 0 : left.amount);
            c.flow.add(kind, moved, false, tick);
            if (moved > 0) FluidLook.moved(f.net, kind, tick);
            if (left != null) { // two faces on one full tank: it said there was room, and its giver has let go of it
                if (p.blockOn(f.side)) FluidMover.hold(f, left);
                else n = moved;
            }
            return n;
        } finally {
            busy = false;
        }
    }

    static boolean canFill(TilePipe p, ForgeDirection from, Fluid fluid) {
        if (!open(p, from)) return false;
        if (!server(p)) return true;
        PipeNetwork.Face f = port(p, from);
        return f != null && letsIn(f.cfg.mode);
    }

    // ---- out --------------------------------------------------------------------------------------------------------

    /** What the network's Provide faces can give through that side (worked out at most once a tick). */
    private static List<FluidStack> offers(TilePipe p, PipeNetwork.Face f) {
        long now = p.getWorldObj()
            .getTotalWorldTime();
        if (p.portTick == now && p.portSide == f.side && p.portOffer != null) return p.portOffer;
        List<FluidStack> out = new ArrayList<>();
        IFluidHandler dst = FluidMover.tank(f);
        List<FluidStack> has = dst == null ? Collections.<FluidStack>emptyList() : FluidMover.contents(dst, ForgeDirection.getOrientation(f.access));
        for (PipeNetwork.Face q : PipeNetworks.partners(f, FaceMode.PROVIDE, false)) {
            IFluidHandler src = FluidMover.own(q);
            if (src == null || FluidMover.same(src, dst)) continue;
            List<FluidStack> holds = FluidMover.contents(src, ForgeDirection.getOrientation(q.access));
            for (FluidStack h : holds) {
                if (!q.cfg.passes(h, holds) || !f.cfg.in().passes(h, has)) continue;
                int n = Math.min(h.amount, FluidMover.spare(q.cfg, holds, h));
                if (n <= 0) continue;
                FluidStack same = null;
                for (FluidStack o : out) if (o.isFluidEqual(h)) same = o;
                if (same == null) out.add(Fluids.copy(h, n));
                else same.amount = (int) Math.min(Integer.MAX_VALUE, (long) same.amount + n);
            }
        }
        p.portTick = now;
        p.portSide = f.side;
        p.portOffer = out;
        return out;
    }

    /** Up to max mB of {@code want} (null: whichever it can give first). */
    static FluidStack drain(TilePipe p, ForgeDirection from, FluidStack want, int max, boolean doDrain) {
        if (busy || max <= 0 || !server(p) || !open(p, from)) return null;
        busy = true;
        try {
            PipeNetwork.Face f = port(p, from);
            if (f == null || !letsOut(f.cfg.mode) || !f.powered()) return null;
            long tick = p.getWorldObj()
                .getTotalWorldTime();
            FaceConfig c = f.cfg;
            if (c.outAt > tick || tick - c.outAt >= c.interval(f.tier)) {
                c.outAt = tick;
                c.outUsed = 0;
            }
            int budget = Math.min(max, c.perTransfer(PipeKind.FLUID, f.tier) - c.outUsed);
            if (budget <= 0) return null;
            for (FluidStack o : offers(p, f)) {
                if (want != null && !o.isFluidEqual(want)) continue;
                FluidStack got = take(f, o, budget, doDrain, tick);
                if (got == null) continue;
                if (doDrain) {
                    c.outUsed += got.amount;
                    c.flow.add(got, got.amount, false, tick);
                    FluidLook.moved(f.net, got, tick);
                    p.portOffer = null; // what it can give changed
                }
                return got;
            }
            return null;
        } finally {
            busy = false;
        }
    }

    private static FluidStack take(PipeNetwork.Face f, FluidStack kind, int max, boolean doDrain, long tick) {
        IFluidHandler dst = FluidMover.tank(f);
        int got = 0;
        for (PipeNetwork.Face q : PipeNetworks.partners(f, FaceMode.PROVIDE, false)) {
            if (got >= max) break;
            IFluidHandler src = FluidMover.own(q);
            if (src == null || FluidMover.same(src, dst)) continue;
            ForgeDirection side = ForgeDirection.getOrientation(q.access);
            List<FluidStack> holds = FluidMover.contents(src, side);
            if (!q.cfg.passes(kind, holds)) continue;
            int n = Math.min(max - got, FluidMover.spare(q.cfg, holds, kind));
            if (n <= 0) continue;
            FluidStack s = src.drain(side, Fluids.copy(kind, n), doDrain);
            if (s == null || s.amount <= 0 || !s.isFluidEqual(kind)) continue;
            got += s.amount;
            if (doDrain) q.cfg.flow.add(s, s.amount, false, tick);
        }
        return Fluids.copy(kind, got);
    }

    static boolean canDrain(TilePipe p, ForgeDirection from, Fluid fluid) {
        if (!open(p, from)) return false;
        if (!server(p)) return true;
        PipeNetwork.Face f = port(p, from);
        if (f == null || !letsOut(f.cfg.mode)) return false;
        for (FluidStack o : offers(p, f)) if (fluid == null || o.getFluid() == fluid) return true;
        return false;
    }

    /** One tank for each fluid its Provide faces can give, else an empty one (GregTech pipes connect only to a tank). */
    static FluidTankInfo[] info(TilePipe p, ForgeDirection from) {
        if (!open(p, from)) return NONE;
        if (busy || !server(p)) return OPEN;
        PipeNetwork.Face f = port(p, from);
        if (f == null || f.cfg.mode == FaceMode.OFF) return f == null ? OPEN : NONE;
        List<FluidStack> l = letsOut(f.cfg.mode) ? offers(p, f) : Collections.<FluidStack>emptyList();
        if (l.isEmpty()) return OPEN;
        FluidTankInfo[] out = new FluidTankInfo[l.size()];
        for (int i = 0; i < out.length; i++) out[i] = new FluidTankInfo(l.get(i).copy(), Integer.MAX_VALUE);
        return out;
    }
}
