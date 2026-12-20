package com.valier.tweaks.thaum;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.BlockPipe;
import com.valier.tweaks.pipe.FaceConfig;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.ItemPipeConfigurator;
import com.valier.tweaks.pipe.PipeNetworks;
import com.valier.tweaks.pipe.PipeTier;
import com.valier.tweaks.pipe.TilePipe;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.tiles.TileAlembic;
import thaumcraft.common.tiles.TileCentrifuge;
import thaumcraft.common.tiles.TileJarFillable;
import thaumcraft.common.tiles.TileThaumatorium;

/**
 * 2.8.0, {@code valiertweaks selftest essentia}: Essentia Tubes with Thaumcraft's own blocks. Jars (plain, labelled,
 * void), an alembic, a centrifuge (in below, out above), a TC tube at the edge, the Thaumatorium and TC's
 * EssentiaHandler (what the infusion matrix draws with) pulling through tubes, Allow/Void/Request lists, priority, a
 * creative source, Wireless across dimensions (and not to another team), and the Pipe Configurator copying tube faces,
 * wired and wireless. Runs 200 ticks, then checks.
 */
public final class EssentiaSelfTest { // public: Forge calls its tick handler from another class loader

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-0000000000a1");
    static final UUID STRANGER = UUID.fromString("00000000-0000-4000-8000-0000000000b2");
    final WorldServer world = DimensionManager.getWorld(0);
    WorldServer nether;
    final int bx = (SelfTest.CX + 24) << 4, bz = (SelfTest.CZ + 2) << 4;
    int y, ny = 100, ticks;
    final List<Object[]> placed = new ArrayList<>(); // {world, x, y, z}
    FakePlayer tester;

    // rigs, checked later
    int[] jA, jB, lSrcI, lSrcA, lLab, lPlain, vSrc, vVoid, xSrc, xDst, aSrc, aDst, rSrc, rDst, alDst, cIn, cOut, tSrc, tJar,
        thSrc, mSrc, crJar, wSrc, wDst, wStr, reTool, reFire, reAt;
    TileAlembic alembic;
    TileThaumatorium thaum;
    TileEntity drainAt;
    TilePipe h2, t2d;

    public void start() {
        for (int cx = -1; cx < 3; cx++) for (int cz = -1; cz < 3; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz);
        y = world.getHeightValue(bx + 8, bz + 8) + 1;
        nether = DimensionManager.getWorld(-1);
        if (nether == null) {
            DimensionManager.initDimension(-1);
            nether = DimensionManager.getWorld(-1);
        }
        if (nether != null) nether.theChunkProviderServer.loadChunk(bx >> 4, bz >> 4);
        tester = new FakePlayer(world, new GameProfile(OWNER, "EssentiaTester")) {

            @Override
            public void addChatMessage(net.minecraft.util.IChatComponent message) {}
        };
        clearArea();
        try {
            build();
            configurator();
        } catch (Throwable t) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] essentia build threw", t);
            SelfTest.check(false, "the essentia rigs were built without an exception (" + t + ")");
        }
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        SelfTest.log("essentia: rigs built; waiting 200 ticks");
    }

    // ---- building -----------------------------------------------------------------------------------------------

    int[] at(int dx, int dz) {
        return new int[] { bx + dx, y, bz + dz };
    }

    int[] up(int[] p, int dy) {
        return new int[] { p[0], p[1] + dy, p[2] };
    }

    void put(World w, int[] p, Block b, int meta) {
        w.setBlock(p[0], p[1], p[2], b, meta, 3);
        placed.add(new Object[] { w, p[0], p[1], p[2] });
    }

    TileJarFillable jar(World w, int[] p, Aspect a, int n, int meta) {
        put(w, p, ConfigBlocks.blockJar, meta);
        TileEntity te = w.getTileEntity(p[0], p[1], p[2]);
        if (!(te instanceof TileJarFillable)) return null;
        TileJarFillable j = (TileJarFillable) te;
        if (a != null && n > 0) {
            j.aspect = a;
            j.amount = n;
        }
        return j;
    }

    TileJarFillable jar(int[] p, Aspect a, int n) {
        return jar(world, p, a, n, 0);
    }

    TilePipe tube(World w, int[] p, int tier, UUID owner) {
        put(w, p, ModBlocks.essentiaPipe, tier);
        TileEntity te = w.getTileEntity(p[0], p[1], p[2]);
        if (!(te instanceof TilePipe)) return null;
        BlockPipe.setOwner((TilePipe) te, owner, "EssentiaTester");
        ((TilePipe) te).updateConnections();
        return (TilePipe) te;
    }

    TilePipe tube(int[] p, int tier) {
        return tube(world, p, tier, OWNER);
    }

    FaceConfig face(TilePipe p, ForgeDirection side, FaceMode m) {
        if (p == null) return null;
        p.updateConnections();
        FaceConfig f = p.face(side.ordinal());
        if (f == null) {
            SelfTest.check(false, "the tube at " + p.xCoord + " " + p.yCoord + " " + p.zCoord + " touches a block on " + side);
            return new FaceConfig();
        }
        f.mode = m;
        p.faceChanged();
        return f;
    }

    static ItemStack crystal(Aspect a) {
        ItemStack s = new ItemStack(ConfigItems.itemCrystalEssence);
        ((thaumcraft.common.items.ItemCrystalEssence) s.getItem()).setAspects(s, new AspectList().add(a, 1));
        return s;
    }

    static final ForgeDirection E = ForgeDirection.EAST, W = ForgeDirection.WEST;

    /** A jar, two Elite tubes and a jar along x: the first tube's face on the first jar is returned's [0], the other's [1]. */
    FaceConfig[] line(int[] a, int[] b, int tier, FaceMode ma, FaceMode mb) {
        TilePipe p1 = tube(new int[] { a[0] + 1, a[1], a[2] }, tier), p2 = tube(new int[] { a[0] + 2, a[1], a[2] }, tier);
        return new FaceConfig[] { face(p1, W, ma), face(p2, E, mb) };
    }

    void build() {
        int el = PipeTier.ELITE;
        // 1. jar to jar
        jA = at(0, 0);
        jB = at(3, 0);
        jar(jA, Aspect.FIRE, 40);
        jar(jB, null, 0);
        line(jA, jB, el, FaceMode.EXTRACT, FaceMode.INSERT);
        // 2. a labelled jar (aqua, priority 10) and a plain one: aqua to the labelled, ignis to the plain
        lSrcI = at(0, 3);
        lSrcA = at(0, 5);
        jar(lSrcI, Aspect.FIRE, 20);
        jar(lSrcA, Aspect.WATER, 20);
        TilePipe l1 = tube(at(1, 3), el), l2 = tube(at(1, 4), el), l3 = tube(at(1, 5), el), l4 = tube(at(2, 4), el),
            l5 = tube(at(3, 4), el);
        lLab = at(4, 4);
        lPlain = at(3, 3);
        TileJarFillable lab = jar(lLab, null, 0);
        if (lab != null) lab.aspectFilter = Aspect.WATER;
        jar(lPlain, null, 0);
        face(l1, W, FaceMode.EXTRACT);
        face(l3, W, FaceMode.EXTRACT);
        face(l5, E, FaceMode.INSERT).priority = 10;
        face(l5, ForgeDirection.NORTH, FaceMode.INSERT);
        // 3. a void jar takes everything
        vSrc = at(0, 8);
        vVoid = at(3, 8);
        jar(vSrc, Aspect.ORDER, 60);
        jar(world, vVoid, null, 0, 3);
        line(vSrc, vVoid, el, FaceMode.EXTRACT, FaceMode.INSERT);
        // 4. a Void list destroys perditio; an Allow list of terra moves no ignis
        xSrc = at(0, 11);
        xDst = at(3, 11);
        jar(xSrc, Aspect.ENTROPY, 30);
        jar(xDst, null, 0);
        line(xSrc, xDst, el, FaceMode.EXTRACT, FaceMode.INSERT)[0].voids.set(0, crystal(Aspect.ENTROPY));
        aSrc = at(0, 14);
        aDst = at(3, 14);
        jar(aSrc, Aspect.FIRE, 30);
        jar(aDst, null, 0);
        line(aSrc, aDst, el, FaceMode.EXTRACT, FaceMode.INSERT)[0].allow.set(0, crystal(Aspect.EARTH));
        // 5. Request 16 aer from a Provide face
        rSrc = at(0, 17);
        rDst = at(3, 17);
        jar(rSrc, Aspect.AIR, 50);
        jar(rDst, null, 0);
        FaceConfig rq = line(rSrc, rDst, el, FaceMode.PROVIDE, FaceMode.REQUEST)[1];
        rq.allow.set(0, crystal(Aspect.AIR));
        rq.allow.setCount(0, 16);
        // 6. an alembic (facing north; a tube on its east side)
        int[] al = at(8, 0);
        put(world, al, ConfigBlocks.blockMetalDevice, 1);
        TileEntity ate = world.getTileEntity(al[0], al[1], al[2]);
        if (ate instanceof TileAlembic) {
            alembic = (TileAlembic) ate;
            alembic.facing = 2;
            alembic.aspect = Aspect.PLANT;
            alembic.amount = 20;
        }
        alDst = at(11, 0);
        jar(alDst, null, 0);
        line(al, alDst, el, FaceMode.EXTRACT, FaceMode.INSERT);
        // 7. a centrifuge: lux in below, aer or ignis out above
        cIn = at(8, 4);
        jar(cIn, Aspect.LIGHT, 10);
        TilePipe c1 = tube(at(9, 4), el), c2 = tube(at(10, 4), el);
        int[] cen = up(at(10, 4), 1);
        put(world, cen, ConfigBlocks.blockTube, 2);
        TilePipe c3 = tube(up(at(10, 4), 2), el), c4 = tube(up(at(11, 4), 2), el);
        cOut = up(at(12, 4), 2);
        jar(cOut, null, 0);
        c2.updateConnections();
        face(c1, W, FaceMode.EXTRACT);
        face(c2, ForgeDirection.UP, FaceMode.INSERT);
        face(c3, ForgeDirection.DOWN, FaceMode.EXTRACT);
        face(c4, E, FaceMode.INSERT);
        // 8. a TC tube at the edge, over a TC jar that draws from it (jars draw from a tube above them)
        tSrc = at(8, 8);
        jar(tSrc, Aspect.FIRE, 20);
        TilePipe t1 = tube(at(9, 8), el), t2 = tube(at(10, 8), el);
        t2d = t2;
        put(world, at(11, 8), ConfigBlocks.blockTube, 0);
        tJar = up(at(11, 8), -1);
        jar(tJar, null, 0);
        t2.updateConnections();
        face(t1, W, FaceMode.EXTRACT);
        face(t2, E, FaceMode.INSERT);
        // 9. the Thaumatorium pulls ignis through a tube from a jar on a Provide face (fill() is called at check time)
        thSrc = up(at(8, 12), 1);
        jar(thSrc, Aspect.FIRE, 20);
        int[] th = up(at(11, 12), 1);
        put(world, up(th, -1), ConfigBlocks.blockMetalDevice, 0); // the crucible it stands on
        put(world, th, ConfigBlocks.blockMetalDevice, 10);
        put(world, up(th, 1), ConfigBlocks.blockMetalDevice, 11); // its top
        TileEntity tte = world.getTileEntity(th[0], th[1], th[2]);
        if (tte instanceof TileThaumatorium) {
            thaum = (TileThaumatorium) tte;
            thaum.facing = ForgeDirection.NORTH;
        }
        TilePipe h1 = tube(up(at(9, 12), 1), el);
        h2 = tube(up(at(10, 12), 1), el);
        face(h1, W, FaceMode.PROVIDE);
        if (h2 != null) h2.updateConnections();
        // 10. EssentiaHandler (the infusion matrix's draw) at the end of 20 tubes, 21 blocks from the jar (out of its reach)
        mSrc = at(0, 24);
        jar(mSrc, Aspect.WATER, 20);
        TilePipe last = null;
        for (int i = 1; i <= 20; i++) last = tube(at(i, 24), PipeTier.BASIC);
        put(world, at(21, 24), Blocks.chest, 0);
        drainAt = world.getTileEntity(bx + 21, y, bz + 24);
        if (last != null) last.updateConnections();
        // 13. 2.8.1: a Thaumic Restorer (it pulls only when its source's suction type is the aspect it wants) on a tube
        // whose network offers instrumentum and ignis
        net.minecraft.block.Block rep = cpw.mods.fml.common.registry.GameRegistry.findBlock("ThaumicTinkerer", "repairer");
        if (rep != null) {
            reTool = at(8, 16);
            reFire = at(8, 18);
            jar(reTool, Aspect.TOOL, 20);
            jar(reFire, Aspect.FIRE, 20);
            TilePipe r1 = tube(at(9, 16), el), r2 = tube(at(9, 17), el), r3 = tube(at(9, 18), el);
            reAt = at(11, 17);
            put(world, reAt, rep, ForgeDirection.WEST.ordinal()); // it faces the tube to its west
            TileEntity rt = world.getTileEntity(reAt[0], reAt[1], reAt[2]);
            if (rt instanceof net.minecraft.inventory.IInventory) ((net.minecraft.inventory.IInventory) rt).setInventorySlotContents(0,
                new ItemStack(net.minecraft.init.Items.iron_pickaxe, 1, 200));
            TilePipe r4 = tube(at(10, 17), el);
            face(r1, W, FaceMode.PROVIDE);
            face(r3, W, FaceMode.PROVIDE);
            face(r4, E, FaceMode.INSERT);
            if (r2 != null) r2.updateConnections();
        }
        // 11. a creative tube's source (Allow: ordo) fills a jar
        crJar = at(15, 0);
        jar(crJar, null, 0);
        TilePipe cr = tube(at(14, 0), PipeTier.CREATIVE);
        if (cr != null) {
            cr.face(TilePipe.SOURCE).allow.set(0, crystal(Aspect.ORDER));
            cr.faceChanged();
        }
        // 12. Wireless (tag e1): overworld terra to the Nether, not to another team's tube that would come first
        wSrc = at(15, 4);
        jar(wSrc, Aspect.EARTH, 30);
        TilePipe wa = tube(at(16, 4), PipeTier.WIRELESS);
        if (wa != null) wa.face(W.ordinal()).tag = "e1";
        face(wa, W, FaceMode.EXTRACT);
        if (nether != null) {
            wDst = new int[] { bx + 3, ny, bz + 3 };
            wStr = new int[] { bx + 3, ny, bz + 6 };
            jar(nether, wDst, null, 0, 0);
            jar(nether, wStr, null, 0, 0);
            TilePipe wb = tube(nether, new int[] { bx + 4, ny, bz + 3 }, PipeTier.WIRELESS, OWNER);
            TilePipe wc = tube(nether, new int[] { bx + 4, ny, bz + 6 }, PipeTier.WIRELESS, STRANGER);
            if (wb != null) wb.face(W.ordinal()).tag = "e1";
            if (wc != null) {
                wc.face(W.ordinal()).tag = "e1";
                wc.face(W.ordinal()).priority = 50;
            }
            face(wb, W, FaceMode.INSERT);
            face(wc, W, FaceMode.INSERT);
        }
    }

    /** The Pipe Configurator on tube faces: wired (Elite to Ultimate) and wireless, and not onto an item pipe. */
    void configurator() {
        jar(at(20, 8), null, 0);
        jar(at(22, 8), null, 0);
        jar(at(20, 10), null, 0);
        jar(at(22, 10), null, 0);
        TilePipe k1 = tube(at(21, 8), PipeTier.ELITE), k2 = tube(at(21, 10), PipeTier.ULTIMATE);
        FaceConfig a = face(k1, W, FaceMode.EXTRACT);
        a.priority = 4;
        a.tag = "cf";
        a.allow.set(0, crystal(Aspect.FIRE));
        a.deny.set(0, crystal(Aspect.WATER));
        a.voids.set(0, crystal(Aspect.ENTROPY));
        a.voids.setCount(0, 5);
        k1.faceChanged();
        FaceConfig b = face(k2, W, FaceMode.PROVIDE);
        b.heldAspect = "ignis";
        b.heldEssentia = 3;
        ItemStack tool = new ItemStack(ModBlocks.pipeConfigurator);
        tester.inventory.setInventorySlotContents(tester.inventory.currentItem, tool);
        ItemPipeConfigurator.use(tool, tester, k1, W.ordinal(), true);
        ItemPipeConfigurator.use(tool, tester, k2, W.ordinal(), false);
        b = k2.face(W.ordinal());
        boolean same = b.mode == FaceMode.EXTRACT && b.priority == 4 && "cf".equals(b.tag)
            && b.allow.aspectList()
                .equals(java.util.Arrays.asList("ignis"))
            && b.deny.aspectList()
                .equals(java.util.Arrays.asList("aqua"))
            && b.voids.aspectList()
                .equals(java.util.Arrays.asList("perditio"))
            && b.voids.count(0) == 5 && "ignis".equals(b.heldAspect) && b.heldEssentia == 3;
        SelfTest.check(same, "the Pipe Configurator copies a tube face (mode, priority, tag, aspect Allow/Deny/Void lists and "
            + "amounts) onto another tube of another tier; that one keeps the essentia it holds");
        b.heldAspect = null;
        b.heldEssentia = 0;
        // wireless
        jar(at(20, 13), null, 0);
        jar(at(22, 13), null, 0);
        TilePipe w1 = tube(at(21, 13), PipeTier.WIRELESS), w2 = tube(at(23, 13), PipeTier.WIRELESS);
        jar(at(24, 13), null, 0);
        FaceConfig c = face(w1, W, FaceMode.INSERT);
        c.tag = "wcf";
        c.priority = 7;
        c.allow.set(0, crystal(Aspect.EARTH));
        c.allow.setCount(0, 12);
        w1.faceChanged();
        face(w2, E, FaceMode.OFF);
        ItemPipeConfigurator.use(tool, tester, w1, W.ordinal(), true);
        ItemPipeConfigurator.use(tool, tester, w2, E.ordinal(), false);
        FaceConfig d = w2.face(E.ordinal());
        SelfTest.check(d.mode == FaceMode.INSERT && "wcf".equals(d.tag) && d.priority == 7 && d.allow.aspectList()
            .equals(java.util.Arrays.asList("terra")) && d.allow.count(0) == 12,
            "the Pipe Configurator copies a Wireless tube's face (its tag, mode, priority, lists) onto another Wireless tube");
        // not onto an item pipe
        put(world, at(20, 16), Blocks.chest, 0);
        put(world, at(21, 16), ModBlocks.itemPipe, PipeTier.BASIC);
        TileEntity ipt = world.getTileEntity(bx + 21, y, bz + 16);
        if (ipt instanceof TilePipe) {
            TilePipe ip = (TilePipe) ipt;
            BlockPipe.setOwner(ip, OWNER, "EssentiaTester");
            ip.updateConnections();
            FaceConfig before = ip.face(W.ordinal());
            FaceMode was = before == null ? null : before.mode;
            ItemPipeConfigurator.use(tool, tester, ip, W.ordinal(), false);
            FaceConfig after = ip.face(W.ordinal());
            SelfTest.check(after != null && after.mode == was && !"wcf".equals(after.tag),
                "tube settings don't paste onto an item pipe");
        }
    }

    // ---- later --------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 2, (bz >> 4) + 2);
        if (nether != null) SelfTest.keepLoaded(nether, bx >> 4, bz >> 4, bx >> 4, bz >> 4);
        if (++ticks < 200) return;
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        try {
            check();
        } catch (Throwable t) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] essentia threw", t);
            SelfTest.check(false, "the essentia checks ran without an exception (" + t + ")");
        } finally {
            clearPlaced();
            SelfTest.summary();
        }
    }

    TileJarFillable j(World w, int[] p) {
        if (p == null) return null;
        TileEntity te = w.getTileEntity(p[0], p[1], p[2]);
        return te instanceof TileJarFillable ? (TileJarFillable) te : null;
    }

    int n(World w, int[] p, Aspect a) {
        TileJarFillable t = j(w, p);
        return t != null && t.aspect == a ? t.amount : 0;
    }

    int n(int[] p, Aspect a) {
        return n(world, p, a);
    }

    void check() throws Exception {
        SelfTest.check(n(jA, Aspect.FIRE) == 0 && n(jB, Aspect.FIRE) == 40,
            "Pull to Push: all 40 ignis went from jar to jar, none lost or made (" + n(jA, Aspect.FIRE) + " / " + n(jB, Aspect.FIRE) + ")");
        SelfTest.check(n(lLab, Aspect.WATER) == 20 && n(lPlain, Aspect.FIRE) == 20 && n(lSrcI, Aspect.FIRE) == 0 && n(lSrcA, Aspect.WATER) == 0,
            "a labelled aqua jar (priority 10) gets only the aqua; the ignis goes to the plain jar (" + n(lLab, Aspect.WATER) + " aqua, "
                + n(lPlain, Aspect.FIRE) + " ignis)");
        TileJarFillable vj = j(world, vVoid);
        SelfTest.check(n(vSrc, Aspect.ORDER) == 0 && vj != null && vj.amount > 0,
            "a void jar takes all 60 ordo (" + n(vSrc, Aspect.ORDER) + " left, " + (vj == null ? -1 : vj.amount) + " in it)");
        SelfTest.check(n(xSrc, Aspect.ENTROPY) == 0 && n(xDst, Aspect.ENTROPY) == 0,
            "a Pull face's Void list destroys the perditio it names (" + n(xSrc, Aspect.ENTROPY) + " left, " + n(xDst, Aspect.ENTROPY) + " moved)");
        SelfTest.check(n(aSrc, Aspect.FIRE) == 30 && j(world, aDst) != null && j(world, aDst).amount == 0,
            "a Pull face whose Allow list names terra moves no ignis (" + n(aSrc, Aspect.FIRE) + " left)");
        SelfTest.check(n(rDst, Aspect.AIR) == 16 && n(rSrc, Aspect.AIR) == 34,
            "a Request face keeps 16 aer in its jar from a Provide face, no more (" + n(rDst, Aspect.AIR) + " there, " + n(rSrc, Aspect.AIR) + " left)");
        SelfTest.check(alembic != null && alembic.amount == 0 && n(alDst, Aspect.PLANT) == 20,
            "a tube pulls an alembic's herba into a jar (" + (alembic == null ? "no alembic" : alembic.amount + " left") + ", "
                + n(alDst, Aspect.PLANT) + " in the jar)");
        int out = n(cOut, Aspect.AIR) + n(cOut, Aspect.FIRE);
        SelfTest.check(n(cIn, Aspect.LIGHT) < 10 && out > 0, "a centrifuge takes lux from a tube below and a tube above pulls "
            + "what it splits it into (" + n(cIn, Aspect.LIGHT) + " lux left, " + out + " aer/ignis out)");
        TileEntity tct = world.getTileEntity(bx + 11, y, bz + 8);
        if (tct instanceof thaumcraft.common.tiles.TileTube) {
            thaumcraft.common.tiles.TileTube tt = (thaumcraft.common.tiles.TileTube) tct;
            FaceConfig tf = t2d == null ? null : t2d.face(E.ordinal());
            SelfTest.log("essentia: TC tube holds " + tt.getEssentiaAmount(ForgeDirection.UNKNOWN) + " " + tt.getEssentiaType(ForgeDirection.UNKNOWN)
                + ", suction " + tt.getSuctionAmount(ForgeDirection.WEST) + "; source jar " + n(tSrc, Aspect.FIRE) + "; our face "
                + (tf == null ? "none" : tf.mode + ", held " + tf.heldEssentia));
        } else SelfTest.log("essentia: no TC tube at the edge: " + tct);
        SelfTest.check(n(tJar, Aspect.FIRE) > 0 && n(tSrc, Aspect.FIRE) + n(tJar, Aspect.FIRE) <= 20,
            "a Push face hands ignis to a TC tube at the edge, and the TC jar it feeds fills (" + n(tJar, Aspect.FIRE) + " there)");
        // the Thaumatorium
        int thGot = -1;
        TileEntity tnow = world.getTileEntity(bx + 11, y + 1, bz + 12);
        SelfTest.log("essentia: Thaumatorium " + tnow + (tnow == thaum ? " (same)" : " (another)") + ", block meta "
            + world.getBlockMetadata(bx + 11, y + 1, bz + 12) + ", facing " + (thaum == null ? null : thaum.facing) + "; tube offers "
            + (h2 == null ? -1 : h2.getEssentiaAmount(E)) + " " + (h2 == null ? null : h2.getEssentiaType(E)) + ", connectable "
            + (h2 != null && h2.isConnectable(E)) + ", face " + (h2 == null || h2.face(E.ordinal()) == null ? "none" : h2.face(E.ordinal()).mode));
        if (tnow instanceof TileThaumatorium) thaum = (TileThaumatorium) tnow;
        if (thaum != null) { // as when it works on a crucible recipe that needs ignis
            thaumcraft.api.crafting.CrucibleRecipe needs = null;
            for (Object o : thaumcraft.api.ThaumcraftApi.getCraftingRecipes())
                if (o instanceof thaumcraft.api.crafting.CrucibleRecipe && ((thaumcraft.api.crafting.CrucibleRecipe) o).aspects.getAmount(Aspect.FIRE) >= 5) {
                    needs = (thaumcraft.api.crafting.CrucibleRecipe) o;
                    break;
                }
            java.lang.reflect.Field cr = TileThaumatorium.class.getDeclaredField("currentRecipe");
            cr.setAccessible(true);
            cr.set(thaum, needs);
            thaum.currentSuction = Aspect.FIRE;
            java.lang.reflect.Method fill = TileThaumatorium.class.getDeclaredMethod("fill");
            fill.setAccessible(true);
            for (int i = 0; i < 3; i++) fill.invoke(thaum);
            thGot = thaum.essentia.getAmount(Aspect.FIRE);
        }
        SelfTest.check(thGot > 0 && n(thSrc, Aspect.FIRE) == 20 - thGot, "the Thaumatorium draws ignis through a tube from a "
            + "jar on a Provide face (" + thGot + " drawn, " + n(thSrc, Aspect.FIRE) + " left)");
        // what the infusion matrix draws with
        int drawn = 0;
        if (drainAt != null) for (int i = 0; i < 5; i++) if (thaumcraft.common.lib.events.EssentiaHandler.drainEssentia(drainAt, Aspect.WATER,
            ForgeDirection.UNKNOWN, 12)) drawn++;
        SelfTest.check(drawn == 5 && n(mSrc, Aspect.WATER) == 15, "TC's EssentiaHandler (the infusion matrix's draw) takes aqua "
            + "from a jar 21 blocks off through 20 tubes (" + drawn + " drawn, " + n(mSrc, Aspect.WATER) + " left)");
        SelfTest.check(n(crJar, Aspect.ORDER) == 64, "a creative tube's source fills a jar with the ordo its Allow list names ("
            + n(crJar, Aspect.ORDER) + ")");
        if (nether != null) {
            int got = n(nether, wDst, Aspect.EARTH), str = n(nether, wStr, Aspect.EARTH);
            SelfTest.check(got == 30 && str == 0 && n(wSrc, Aspect.EARTH) == 0, "Wireless tubes tagged e1 link overworld to "
                + "Nether (same team); another team's e1 gets nothing, though it is first in line (" + got + " / " + str + ")");
        } else SelfTest.check(false, "the Nether loaded for the wireless check");
        if (reAt != null) {
            TileEntity rt = world.getTileEntity(reAt[0], reAt[1], reAt[2]);
            ItemStack tool = rt instanceof net.minecraft.inventory.IInventory ? ((net.minecraft.inventory.IInventory) rt).getStackInSlot(0) : null;
            int dmg = tool == null ? -1 : tool.getItemDamage();
            SelfTest.check(dmg >= 0 && dmg < 200 && n(reTool, Aspect.TOOL) < 20 && n(reFire, Aspect.FIRE) == 20, "a Thaumic Restorer draws "
                + "instrumentum through a tube and mends a pickaxe; the ignis also on the network stays put (damage 200 -> " + dmg + ", "
                + n(reTool, Aspect.TOOL) + " instrumentum, " + n(reFire, Aspect.FIRE) + " ignis left)");
        } else SelfTest.log("essentia: Thaumic Tinkerer's Restorer isn't in the pack; its check skipped");
        List<String> stats = PipeNetworks.stats();
        for (String s : stats) SelfTest.log("essentia: " + s);
    }

    void clearPlaced() {
        for (int i = placed.size() - 1; i >= 0; i--) {
            Object[] o = placed.get(i);
            World w = (World) o[0];
            int x = (Integer) o[1], yy = (Integer) o[2], z = (Integer) o[3];
            TileEntity te = w.getTileEntity(x, yy, z);
            if (te instanceof net.minecraft.inventory.IInventory) {
                net.minecraft.inventory.IInventory inv = (net.minecraft.inventory.IInventory) te;
                for (int s = 0; s < inv.getSizeInventory(); s++) inv.setInventorySlotContents(s, null);
            }
            w.setBlockToAir(x, yy, z);
        }
        placed.clear();
    }

    /** Leftovers of an earlier run: anything above the ground in the test's 32 by 32 blocks. */
    void clearArea() {
        for (int x = bx; x < bx + 32; x++) for (int z = bz; z < bz + 32; z++) for (int yy = y; yy < y + 4; yy++) {
            TileEntity te = world.getTileEntity(x, yy, z);
            if (te instanceof net.minecraft.inventory.IInventory) {
                net.minecraft.inventory.IInventory inv = (net.minecraft.inventory.IInventory) te;
                for (int s = 0; s < inv.getSizeInventory(); s++) inv.setInventorySlotContents(s, null);
            }
            if (!world.isAirBlock(x, yy, z)) world.setBlockToAir(x, yy, z);
        }
    }
}
