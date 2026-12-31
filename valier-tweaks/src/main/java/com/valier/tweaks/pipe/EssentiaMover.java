package com.valier.tweaks.pipe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.aspects.IEssentiaTransport;

/**
 * 2.8.0: moves Thaumcraft essentia for Essentia Tube faces, straight from block to block, by the rules
 * {@link FluidMover} uses for fluids (an aspect in place of a fluid). See docs/essentia-tube-design.md.
 * <ul>
 * <li>Jars (labelled and void ones too) work from any side; a labelled jar only takes its label's aspect.</li>
 * <li>Other blocks that join TC tubes on that side work through TC's tube calls, so their sides still count
 * (centrifuge in below, out above; Thaumatorium; alembics; TC tubes and buffers at the edge; addons).</li>
 * <li>Other essentia containers (essentia mirrors, addons) through the container calls. Never the infusion matrix.</li>
 * </ul>
 * What a destination refuses goes back; what even the source refuses the face holds and hands on first next time.
 * Only loaded with Thaumcraft (only Essentia Tubes call it, and they only join blocks when Thaumcraft is there).
 */
public final class EssentiaMover {

    public static final boolean TC = cpw.mods.fml.common.Loader.isModLoaded("Thaumcraft");
    /** What a creative tube's source "holds" of each aspect its Allow list names. */
    static final int ENDLESS = 1 << 24;

    private EssentiaMover() {}

    // ---- blocks -------------------------------------------------------------------------------------------------------

    /** A block an Essentia Tube works with, seen from {@code from} (its side facing the tube). */
    public static boolean isTarget(TileEntity te, ForgeDirection from) {
        if (!TC || te == null || te.isInvalid() || TilePipe.isPipe(te)) return false;
        try {
            return Tank.of(te, from) != null;
        } catch (Throwable e) {
            return false;
        }
    }

    /** 2.25.0: puts essentia into a block by hand; returns how much it took (or may take: TC's tubes can't be asked). */
    public static int put(TileEntity te, ForgeDirection side, String tag, int n, boolean real) {
        Tank t = isTarget(te, side) ? Tank.of(te, side) : null;
        Aspect a = t == null ? null : Aspect.getAspect(tag);
        return a == null ? 0 : real ? t.add(a, n) : t.room(a, n);
    }

    /** A block that keeps essentia: a jar, say, and no tube. */
    public static boolean isJar(TileEntity te, ForgeDirection side) {
        return isTarget(te, side) && te instanceof IAspectContainer;
    }

    /** One block's side, as an essentia tank. */
    static final class Tank {

        static final int JAR = 0, TRANSPORT = 1, CONTAINER = 2, SOURCE = 3;
        final int how;
        final TileEntity te;
        final ForgeDirection side;
        final IAspectContainer box;
        final IEssentiaTransport tr;
        final FaceConfig sourceCfg;

        private Tank(int how, TileEntity te, ForgeDirection side, FaceConfig sourceCfg) {
            this.how = how;
            this.te = te;
            this.side = side;
            this.box = te instanceof IAspectContainer ? (IAspectContainer) te : null;
            this.tr = te instanceof IEssentiaTransport ? (IEssentiaTransport) te : null;
            this.sourceCfg = sourceCfg;
        }

        static Tank of(TileEntity te, ForgeDirection side) {
            if (te == null || te.isInvalid() || TilePipe.isPipe(te)) return null;
            if (te instanceof thaumcraft.common.tiles.TileInfusionMatrix) return null; // it pulls by itself
            if (te instanceof thaumcraft.common.tiles.TileJarFillable) return new Tank(JAR, te, side, null);
            if (te instanceof IEssentiaTransport && ((IEssentiaTransport) te).isConnectable(side)) return new Tank(TRANSPORT, te, side, null);
            if (te instanceof IAspectContainer && !(te instanceof IEssentiaTransport)) return new Tank(CONTAINER, te, side, null);
            return null;
        }

        static Tank source(FaceConfig cfg) {
            return new Tank(SOURCE, null, ForgeDirection.UNKNOWN, cfg);
        }

        /** What it holds (that may come out), by aspect tag, in its own order. */
        Map<String, Integer> contents() {
            Map<String, Integer> out = new LinkedHashMap<>();
            switch (how) {
                case JAR: {
                    thaumcraft.common.tiles.TileJarFillable j = (thaumcraft.common.tiles.TileJarFillable) te;
                    if (j.aspect != null && j.amount > 0) out.put(j.aspect.getTag(), j.amount);
                    break;
                }
                case TRANSPORT: {
                    if (!tr.canOutputTo(side)) {
                        if (box != null) addAll(out, box.getAspects()); // what it holds, for "existing" lists
                        break;
                    }
                    if (box != null && box.getAspects() != null && box.getAspects().size() > 1) addAll(out, box.getAspects());
                    else {
                        Aspect a = tr.getEssentiaType(side);
                        int n = tr.getEssentiaAmount(side);
                        if (a != null && n > 0) out.put(a.getTag(), n);
                    }
                    break;
                }
                case CONTAINER:
                    addAll(out, box.getAspects());
                    break;
                default:
                    for (String a : sourceCfg.allow.aspectList()) out.put(a, ENDLESS);
            }
            return out;
        }

        boolean canGive() {
            return how != TRANSPORT || tr.canOutputTo(side);
        }

        private static void addAll(Map<String, Integer> out, AspectList l) {
            if (l == null) return;
            for (Aspect a : l.getAspects()) if (a != null && l.getAmount(a) > 0) out.put(a.getTag(), l.getAmount(a));
        }

        /** Takes up to n essentia of a out (for real); returns what came out. */
        int take(Aspect a, int n) {
            if (a == null || n <= 0) return 0;
            switch (how) {
                case JAR: {
                    thaumcraft.common.tiles.TileJarFillable j = (thaumcraft.common.tiles.TileJarFillable) te;
                    int k = j.aspect == a ? Math.min(n, j.amount) : 0;
                    return k > 0 && j.takeFromContainer(a, k) ? k : 0;
                }
                case TRANSPORT:
                    if (!tr.canOutputTo(side)) return 0;
                    int got = 0;
                    // TC blocks hand out a little at a time (tubes 1); ask until it stops giving
                    for (int i = 0; i < 64 && got < n; i++) {
                        int k = tr.takeEssentia(a, n - got, side);
                        if (k <= 0) break;
                        got += k;
                    }
                    return got;
                case CONTAINER: {
                    int k = Math.min(n, box.containerContains(a));
                    return k > 0 && box.takeFromContainer(a, k) ? k : 0;
                }
                default:
                    return sourceCfg.allow.matchesAspect(a.getTag(), null) ? n : 0;
            }
        }

        /** How much of n essentia of a it would take now (what fits; TC's tube calls can't ask, so: n if it may). */
        int room(Aspect a, int n) {
            if (a == null || n <= 0) return 0;
            switch (how) {
                case JAR: {
                    thaumcraft.common.tiles.TileJarFillable j = (thaumcraft.common.tiles.TileJarFillable) te;
                    if (!j.doesContainerAccept(a)) return 0;
                    if (j.amount > 0 && j.aspect != a) return 0;
                    if (te instanceof thaumcraft.common.tiles.TileJarFillableVoid) return n;
                    return Math.max(0, Math.min(n, j.maxAmount - j.amount));
                }
                case TRANSPORT:
                    if (!tr.canInputFrom(side)) return 0;
                    return box != null && !box.doesContainerAccept(a) ? 0 : n;
                case CONTAINER:
                    return box.doesContainerAccept(a) ? n : 0;
                default:
                    return 0;
            }
        }

        /** Puts up to n essentia of a in (for real); returns what went in (a void jar: all of it). */
        int add(Aspect a, int n) {
            if (a == null || n <= 0) return 0;
            switch (how) {
                case JAR: {
                    thaumcraft.common.tiles.TileJarFillable j = (thaumcraft.common.tiles.TileJarFillable) te;
                    if (!j.doesContainerAccept(a) || (j.amount > 0 && j.aspect != a)) return 0;
                    int left = j.addToContainer(a, n);
                    j.markDirty();
                    j.getWorldObj().markBlockForUpdate(j.xCoord, j.yCoord, j.zCoord);
                    return n - Math.max(0, left);
                }
                case TRANSPORT:
                    if (!tr.canInputFrom(side) || (box != null && !box.doesContainerAccept(a))) return 0;
                    return Math.max(0, Math.min(n, tr.addEssentia(a, n, side)));
                case CONTAINER:
                    if (!box.doesContainerAccept(a)) return 0;
                    return n - Math.max(0, box.addToContainer(a, n));
                default:
                    return 0;
            }
        }

        /** Gives back what nobody took (into its own source); returns what went back. */
        int giveBack(Aspect a, int n) {
            if (how == SOURCE) return n; // a creative source: what nobody took just goes
            if (how == JAR) { // a jar takes its own aspect back whatever its label
                thaumcraft.common.tiles.TileJarFillable j = (thaumcraft.common.tiles.TileJarFillable) te;
                if (j.amount > 0 && j.aspect != a) return 0;
                int left = j.addToContainer(a, n);
                j.markDirty();
                return n - Math.max(0, left);
            }
            if (box != null) return n - Math.max(0, box.addToContainer(a, n));
            return add(a, n);
        }

        boolean same(Tank o) {
            return o != null && te != null && o.te == te;
        }
    }

    /** The tank a face works on: the block it touches, or a creative tube's endless source. */
    static Tank own(PipeNetwork.Face f) {
        if (f.source != null) return Tank.source(f.cfg);
        return tank(f.pipe.getWorldObj(), f.tx, f.ty, f.tz, ForgeDirection.getOrientation(f.access));
    }

    static Tank tank(World w, int x, int y, int z, ForgeDirection side) {
        if (y < 0 || y >= w.getHeight() || !w.blockExists(x, y, z)) return null;
        return Tank.of(w.getTileEntity(x, y, z), side);
    }

    static Aspect aspect(String tag) {
        return tag == null ? null : Aspect.getAspect(tag);
    }

    // ---- the flow samples (WAILA) ---------------------------------------------------------------------------------

    private static final Map<String, ItemStack> SAMPLES = new HashMap<>();

    /** A crystal of the aspect, for the face's flow lines (WAILA names it "Crystallized Essence (Ignis)"). */
    static ItemStack sample(String tag) {
        ItemStack s = SAMPLES.get(tag);
        if (s == null) {
            s = new ItemStack(thaumcraft.common.config.ConfigItems.itemCrystalEssence);
            Aspect a = aspect(tag);
            if (a != null) ((thaumcraft.common.items.ItemCrystalEssence) s.getItem()).setAspects(s, new AspectList().add(a, 1));
            SAMPLES.put(tag, s);
        }
        return s;
    }

    static void flow(FaceConfig cfg, String tag, int n, boolean voids, long tick) {
        if (n > 0) cfg.flow.add(sample(tag), n, voids, tick);
    }

    // ---- a face's turn ----------------------------------------------------------------------------------------------

    static int work(PipeNetwork.Face f) {
        Tank own = own(f);
        if (own == null) return 0;
        int budget = f.cfg.perTransfer(PipeKind.ESSENTIA, f.tier);
        int moved = handHeld(f, own, budget);
        if (moved >= budget) return moved;
        if (f.cfg.mode.pulls()) moved += extract(f, own, budget - moved);
        else if (f.cfg.mode == FaceMode.REQUEST) moved += request(f, own, budget - moved);
        return moved;
    }

    /** Up to budget essentia out of the block: what its Void list names is destroyed; the rest goes to Push faces, Request faces short of it, then overflow Provide faces. */
    static int extract(PipeNetwork.Face f, Tank src, int budget) {
        if (!src.canGive()) return 0;
        List<PipeNetwork.Face> inserts = PipeNetworks.partners(f, FaceMode.INSERT, false);
        List<PipeNetwork.Face> requests = PipeNetworks.partners(f, FaceMode.REQUEST, false);
        List<PipeNetwork.Face> overflow = PipeNetworks.partners(f, FaceMode.PROVIDE, true);
        boolean anywhere = !(inserts.isEmpty() && requests.isEmpty() && overflow.isEmpty());
        boolean voiding = f.cfg.voids.namesAspects() || f.cfg.voids.kind == FaceConfig.Kind.EXISTING;
        if (!anywhere && !voiding) return 0;
        long tick = f.pipe.getWorldObj()
            .getTotalWorldTime();
        Map<String, Integer> holds = src.contents();
        int moved = 0;
        for (Map.Entry<String, Integer> e : holds.entrySet()) {
            if (moved >= budget) break;
            String tag = e.getKey();
            Aspect a = aspect(tag);
            if (a == null) continue;
            if (voiding && f.cfg.voidsAspect(tag, holds.keySet())) {
                int n = Math.min(budget - moved, over(f.cfg.voids.stockOfAspect(tag), holds, tag));
                int gone = n > 0 ? src.take(a, n) : 0;
                flow(f.cfg, tag, gone, true, tick);
                moved += gone;
                continue;
            }
            if (!anywhere || !f.cfg.passesAspect(tag, holds.keySet())) continue;
            int spare = Math.min(Math.min(e.getValue(), over(f.cfg.stockOfAspect(tag), holds, tag)), budget - moved);
            if (spare <= 0) continue;
            int room = room(src, a, spare, inserts, requests, overflow);
            int n = Math.min(spare, room);
            if (n <= 0) continue;
            int got = src.take(a, n);
            if (got <= 0) continue;
            int left = deliver(f, src, a, got, inserts, requests, overflow);
            flow(f.cfg, tag, got - left, false, tick);
            if (left > 0) {
                left -= src.giveBack(a, left);
                if (left > 0) hold(f, tag, left);
            }
            moved += got - Math.max(0, left);
        }
        return moved;
    }

    /** What a pulling or providing face may give of an aspect: all, or what is over its keep amount. */
    static int over(int keep, Map<String, Integer> holds, String tag) {
        if (keep <= 0) return Integer.MAX_VALUE;
        Integer h = holds.get(tag);
        return (h == null ? 0 : h) - keep;
    }

    @SuppressWarnings("unchecked")
    static int room(Tank src, Aspect a, int n, List<PipeNetwork.Face> inserts, List<PipeNetwork.Face> requests,
        List<PipeNetwork.Face> overflow) {
        int room = 0;
        for (List<PipeNetwork.Face> g : new List[] { inserts, requests, overflow })
            for (PipeNetwork.Face d : g) if (room < n) room += accepts(d, src, a, n - room);
        return room;
    }

    /** How much of n essentia of a a destination face takes now (a Request face: its shortfall; a Void list naming it: all). */
    static int accepts(PipeNetwork.Face d, Tank src, Aspect a, int n) {
        if (n <= 0) return 0;
        Tank t = own(d);
        if (t == null || t.how == Tank.SOURCE || t.same(src)) return 0;
        Map<String, Integer> holds = t.contents();
        String tag = a.getTag();
        if (d.cfg.mode == FaceMode.REQUEST) {
            if (d.cfg.deny.matchesAspect(tag, holds.keySet())) return 0;
            int short_ = shortOf(d, holds, tag);
            return short_ <= 0 ? 0 : t.room(a, Math.min(n, short_));
        }
        if (d.cfg.in().voidsAspect(tag, holds.keySet())) return n;
        return fits(d, t, holds, a, n);
    }

    /** What a pushing face's block takes of a by the face's In lists and amounts (up to max). */
    static int fits(PipeNetwork.Face d, Tank t, Map<String, Integer> holds, Aspect a, int max) {
        FaceConfig.Lists in = d.cfg.in();
        String tag = a.getTag();
        if (!in.passesAspect(tag, holds.keySet())) return 0;
        int keep = in.stockOfAspect(tag);
        if (keep > 0) {
            Integer h = holds.get(tag);
            max = Math.min(max, keep - (h == null ? 0 : h));
        }
        return max <= 0 ? 0 : t.room(a, max);
    }

    /** As {@link FluidMover#deliver}: groups in order, priorities high to low, the spread setting within one. Returns what is left. */
    static int deliver(PipeNetwork.Face f, Tank src, Aspect a, int n, List<PipeNetwork.Face> inserts, List<PipeNetwork.Face> requests,
        List<PipeNetwork.Face> overflow) {
        long tick = f.pipe.getWorldObj()
            .getTotalWorldTime();
        int[] left = { n };
        group(f, src, a, left, inserts, tick);
        group(f, src, a, left, requests, tick);
        group(f, src, a, left, overflow, tick);
        f.cfg.turn++;
        return left[0];
    }

    private static void group(PipeNetwork.Face f, Tank src, Aspect a, int[] left, List<PipeNetwork.Face> g, long tick) {
        int n = g.size();
        for (int i = 0; i < n && left[0] > 0;) {
            int j = i + 1;
            int p = g.get(i).cfg.priority;
            while (j < n && g.get(j).cfg.priority == p) j++;
            int k = j - i;
            if (f.cfg.spread == FaceConfig.Spread.EVEN && k > 1) even(f, src, a, left, g, i, k, tick);
            else {
                int start = f.cfg.spread == FaceConfig.Spread.ROUND_ROBIN ? Math.floorMod(f.cfg.turn, k) : 0;
                for (int x = 0; x < k && left[0] > 0; x++) give(g.get(i + (start + x) % k), src, a, left, left[0], tick);
            }
            i = j;
        }
    }

    private static void even(PipeNetwork.Face f, Tank src, Aspect a, int[] left, List<PipeNetwork.Face> g, int from, int k, long tick) {
        int[] room = new int[k];
        int live = 0;
        for (int x = 0; x < k; x++) if ((room[x] = accepts(g.get(from + x), src, a, left[0])) > 0) live++;
        int start = Math.floorMod(f.cfg.turn, k);
        while (left[0] > 0 && live > 0) {
            int share = Math.max(1, left[0] / live);
            int gave = 0;
            for (int x = 0; x < k && left[0] > 0; x++) {
                int i = (start + x) % k;
                if (room[i] <= 0) continue;
                int offer = Math.min(share, room[i]);
                int took = give(g.get(from + i), src, a, left, offer, tick);
                room[i] = took < offer ? 0 : room[i] - took;
                if (room[i] <= 0) live--;
                gave += took;
            }
            if (gave == 0) break;
        }
    }

    /** Gives up to max of what is left to one destination: into its block what fits, the rest destroyed if its Void list names it. */
    static int give(PipeNetwork.Face d, Tank src, Aspect a, int[] left, int max, long tick) {
        int offer = Math.min(max, left[0]);
        int take = Math.min(offer, accepts(d, src, a, offer));
        if (take <= 0) return 0;
        Tank t = own(d);
        Map<String, Integer> holds = t.contents();
        String tag = a.getTag();
        boolean voids = d.cfg.mode != FaceMode.REQUEST && d.cfg.in().voidsAspect(tag, holds.keySet());
        int fit = voids ? fits(d, t, holds, a, take) : take;
        int added = fit > 0 ? Math.max(0, Math.min(fit, t.add(a, fit))) : 0;
        if (added > 0 && !d.cfg.mode.active()) flow(d.cfg, tag, added, false, tick);
        int gone = voids ? take : added;
        if (voids && take > added) flow(d.cfg, tag, take - added, true, tick);
        left[0] -= gone;
        return gone;
    }

    /** Request: each aspect its Allow list names, topped up to its amount from Provide faces (what they have spare). */
    static int request(PipeNetwork.Face f, Tank dst, int budget) {
        List<PipeNetwork.Face> providers = PipeNetworks.partners(f, FaceMode.PROVIDE, false);
        if (providers.isEmpty()) return 0;
        long tick = f.pipe.getWorldObj()
            .getTotalWorldTime();
        int moved = 0;
        List<String> want = f.cfg.allow.aspectList();
        int entries = want.size(), start = entries <= ItemMover.REQUEST_LOOK ? 0 : Math.floorMod(f.cfg.requestAt, entries), last = start - 1;
        for (int step = 0; step < entries && moved < budget; step++) {
            if (step >= ItemMover.REQUEST_LOOK && moved > 0) break;
            last = start + step;
            String tag = want.get((start + step) % entries);
            Aspect a = aspect(tag);
            if (a == null) continue;
            Map<String, Integer> have = dst.contents();
            if (f.cfg.deny.matchesAspect(tag, have.keySet())) continue;
            int need = Math.min(shortOf(f, have, tag), budget - moved);
            int got = pull(f, providers, dst, a, need, tick, true);
            moved += got;
        }
        if (entries > ItemMover.REQUEST_LOOK) f.cfg.requestAt = (moved >= budget ? last : last + 1) % entries;
        return moved;
    }

    /**
     * Takes up to need essentia of a from the providers (what they may spare, by their lists): into dst when given
     * (what dst refuses goes back), else just out (a TC block pulling through a tube). Returns what was moved.
     */
    static int pull(PipeNetwork.Face f, List<PipeNetwork.Face> providers, Tank dst, Aspect a, int need, long tick, boolean flowHere) {
        String tag = a.getTag();
        int moved = 0;
        for (PipeNetwork.Face p : providers) {
            if (need <= 0) break;
            Tank src = own(p);
            if (src == null || src.same(dst) || !src.canGive()) continue;
            Map<String, Integer> holds = src.contents();
            Integer h = holds.get(tag);
            if (h == null || h <= 0 || !p.cfg.passesAspect(tag, holds.keySet())) continue;
            int spare = Math.min(Math.min(need, h), over(p.cfg.stockOfAspect(tag), holds, tag));
            if (dst != null) spare = Math.min(spare, dst.room(a, spare));
            if (spare <= 0) continue;
            int got = src.take(a, spare);
            if (got <= 0) continue;
            int in = dst == null ? got : dst.add(a, got);
            int left = got - in;
            if (left > 0) {
                left -= src.giveBack(a, left);
                if (left > 0) hold(f, tag, left);
            }
            if (flowHere) flow(f.cfg, tag, in, false, tick);
            moved += in;
            need -= in;
        }
        return moved;
    }

    /** How much more of an aspect a Request face wants in its block (its amount, 64 when not set). */
    static int shortOf(PipeNetwork.Face f, Map<String, Integer> holds, String tag) {
        int keep = f.cfg.allow.requestOfAspect(tag);
        if (keep <= 0) return 0;
        Integer h = holds.get(tag);
        return keep - (h == null ? 0 : h);
    }

    static int handHeld(PipeNetwork.Face f, Tank own, int budget) {
        String tag = f.cfg.heldAspect;
        int n = f.cfg.heldEssentia;
        if (tag == null || n <= 0) return 0;
        Aspect a = aspect(tag);
        if (a == null) {
            f.cfg.heldAspect = null;
            f.cfg.heldEssentia = 0;
            return 0;
        }
        int left = n;
        if (f.cfg.mode.pulls()) left = deliver(f, own, a, left, PipeNetworks.partners(f, FaceMode.INSERT, false),
            PipeNetworks.partners(f, FaceMode.REQUEST, false), PipeNetworks.partners(f, FaceMode.PROVIDE, true));
        if (left > 0) left -= own.giveBack(a, left);
        f.cfg.heldEssentia = Math.max(0, left);
        if (f.cfg.heldEssentia == 0) f.cfg.heldAspect = null;
        f.pipe.markDirty();
        return n - f.cfg.heldEssentia;
    }

    static void hold(PipeNetwork.Face f, String tag, int n) {
        if (f.cfg.heldAspect == null || f.cfg.heldEssentia <= 0) {
            f.cfg.heldAspect = tag;
            f.cfg.heldEssentia = n;
        } else if (f.cfg.heldAspect.equals(tag)) f.cfg.heldEssentia += n;
        // another aspect than it already holds: lost (only a block that gives back less than it took can do this)
        f.pipe.markDirty();
    }

    // ---- Thaumcraft pulling from a tube -------------------------------------------------------------------------

    /** The face of the tube's network on that side of that tube, or null. */
    static PipeNetwork.Face faceAt(TilePipe p, int side) {
        PipeNetwork net = PipeNetworks.networkAt(p.getWorldObj(), p.xCoord, p.yCoord, p.zCoord, PipeKind.ESSENTIA);
        if (net == null || net.tooBig) return null;
        for (PipeNetwork.Face f : net.all) if (f.pipe == p && f.side == side && !f.dead) return f;
        return null;
    }

    /**
     * Whether a TC block on that side may pull through it: a Provide, Push or Request face (not Off, and not a face that
     * pulls from that block, which would hand essentia back and forth), and not a jar's (our faces fill jars; two jars
     * pulling from each other through the network would never stop).
     */
    static boolean letsPull(TilePipe p, int side) {
        if (p.kind() != PipeKind.ESSENTIA || !p.blockOn(side)) return false;
        FaceConfig c = p.face(side);
        if (c == null || c.mode == FaceMode.OFF || c.mode.pulls()) return false;
        ForgeDirection d = ForgeDirection.getOrientation(side);
        World w = p.getWorldObj();
        int x = p.xCoord + d.offsetX, y = p.yCoord + d.offsetY, z = p.zCoord + d.offsetZ;
        return !(w.blockExists(x, y, z) && w.getTileEntity(x, y, z) instanceof thaumcraft.common.tiles.TileJarFillable);
    }

    /** What the network's Provide faces (same tag as the face on that side) can give TC through it, once a tick. */
    static AspectList offer(TilePipe p, int side) {
        long now = p.getWorldObj()
            .getTotalWorldTime();
        if (p.offerTick == now && p.offerSide == side && p.offer != null) return (AspectList) p.offer;
        AspectList out = new AspectList();
        PipeNetwork.Face f = side < 0 ? null : faceAt(p, side);
        List<PipeNetwork.Face> providers = f != null ? PipeNetworks.partners(f, FaceMode.PROVIDE, false) : side < 0 ? allProviders(p) : null;
        if (providers != null) {
            for (PipeNetwork.Face q : providers) {
                Tank t = own(q);
                if (t == null || !t.canGive()) continue;
                Map<String, Integer> holds = t.contents();
                for (Map.Entry<String, Integer> e : holds.entrySet()) {
                    if (f != null && !f.cfg.in().passesAspect(e.getKey(), null)) continue;
                    if (!q.cfg.passesAspect(e.getKey(), holds.keySet())) continue;
                    int spare = Math.min(e.getValue(), over(q.cfg.stockOfAspect(e.getKey()), holds, e.getKey()));
                    Aspect a = aspect(e.getKey());
                    if (a != null && spare > 0) out.add(a, Math.min(spare, ENDLESS));
                }
            }
        }
        p.offerTick = now;
        p.offerSide = side;
        p.offer = out;
        return out;
    }

    /** Every Provide face of the tube's network, any tag (what the infusion matrix sees through a tube). */
    static List<PipeNetwork.Face> allProviders(TilePipe p) {
        PipeNetwork net = PipeNetworks.networkAt(p.getWorldObj(), p.xCoord, p.yCoord, p.zCoord, PipeKind.ESSENTIA);
        if (net == null || net.tooBig) return java.util.Collections.emptyList();
        List<PipeNetwork.Face> out = new ArrayList<>();
        for (PipeNetwork.Face f : net.provides) if (!f.dead) out.add(f);
        return out;
    }

    /** A TC block on that side takes up to n of a through the tube (side -1: the infusion matrix, any face). */
    static int takeFor(TilePipe p, int side, Aspect a, int n) {
        if (a == null || n <= 0 || p.getWorldObj() == null || p.getWorldObj().isRemote) return 0;
        PipeNetwork.Face f = side < 0 ? null : faceAt(p, side);
        if (side >= 0 && (f == null || !letsPull(p, side) || !f.cfg.in().passesAspect(a.getTag(), null))) return 0;
        List<PipeNetwork.Face> providers = f != null ? PipeNetworks.partners(f, FaceMode.PROVIDE, false) : allProviders(p);
        if (providers.isEmpty()) return 0;
        long tick = p.getWorldObj()
            .getTotalWorldTime();
        PipeNetwork.Face holder = f != null ? f : providers.get(0);
        int got = pull(holder, providers, null, a, n, tick, false);
        if (got > 0) {
            if (f != null) flow(f.cfg, a.getTag(), got, false, tick);
            p.offerTick = -1; // what it can give changed
            PipeNetworks.tcPulled += got;
        }
        return got;
    }

    /**
     * The aspect it shows TC on that side: the one the block there asks for, if the network can give it (2.8.1: so a
     * block that pulls only its own aspect, as the Thaumic Restorer and Automagy's blocks do, gets it every tick), else
     * the ones it can give, in turn, a tick each (TC tubes ask for one).
     */
    static Aspect typeFor(TilePipe p, int side) {
        if (!letsPull(p, side)) return null;
        AspectList l = offer(p, side);
        Aspect[] all = l.getAspects();
        if (all == null || all.length == 0) return null;
        Aspect want = wantedOn(p, side);
        if (want != null && l.getAmount(want) > 0) return want;
        return all[(int) Math.floorMod(p.getWorldObj()
            .getTotalWorldTime(), all.length)];
    }

    /** What the (non-tube) TC block on that side sucks for on its face toward the tube, or null. */
    static Aspect wantedOn(TilePipe p, int side) {
        ForgeDirection d = ForgeDirection.getOrientation(side);
        World w = p.getWorldObj();
        int x = p.xCoord + d.offsetX, y = p.yCoord + d.offsetY, z = p.zCoord + d.offsetZ;
        if (y < 0 || y >= w.getHeight() || !w.blockExists(x, y, z)) return null;
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof IEssentiaTransport) || TilePipe.isPipe(te)) return null;
        try {
            return ((IEssentiaTransport) te).getSuctionType(d.getOpposite());
        } catch (Throwable e) {
            return null;
        }
    }

    static int amountFor(TilePipe p, int side) {
        if (!letsPull(p, side)) return 0;
        return Math.min(64, offer(p, side).visSize());
    }
}
