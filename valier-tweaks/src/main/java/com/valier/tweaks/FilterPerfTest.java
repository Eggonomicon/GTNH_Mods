package com.valier.tweaks;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.pipe.BlockPipe;
import com.valier.tweaks.pipe.FaceConfig;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.FilterList;
import com.valier.tweaks.pipe.PipeNetworks;
import com.valier.tweaks.pipe.PipeTier;
import com.valier.tweaks.pipe.TilePipe;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code valiertweaks selftest filterperf} (2.5.0): what full filter lists cost, against 2.4.5's way.
 * <ul>
 * <li><b>Matching</b>, one look-up, in nanoseconds: lists of 18 and of 54, matched the 2.4.5 way (every entry in turn)
 * and through the index; plain items, NBT (enchanted books), the ore dictionary, and a loot spawner's filter
 * ({@link LootSpawnerTile#lets}).</li>
 * <li><b>Pipes</b>, server time a tick: 256 Pull faces (Basic) each looking past 18 other items in their chest every
 * transfer (Allow, Deny and Void lists checked for each) to move the cobblestone their Allow list names last, into a
 * Push face with full lists of its own; and 64 Request faces, stocked, naming their item last. Four runs on the same
 * pipes: 18 entries the 2.4.5 way (the baseline), 18 through the index, 54 the 2.4.5 way, 54 through the index (2.5.0).
 * Each settles 40 ticks and is measured over 100; the four go round three times and each counts its best run (one run can
 * take a world save, a collection or another server's burst).</li>
 * </ul>
 * Checks: a full list costs about what a page did (the index stays flat), and 54 entries through the index cost no more
 * a tick than 2.4.5's 18 did. A busy machine can trip them: run the step again on its own before calling it real.
 */
public final class FilterPerfTest { // public: Forge calls its tick handler from another class loader

    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 34) << 4, bz = (SelfTest.CZ + 8) << 4;
    int y, ticks, phase;
    final List<FaceConfig> pulls = new ArrayList<>(), pushes = new ArrayList<>(), requests = new ArrayList<>();
    final List<TilePipe> pipes = new ArrayList<>();
    /** The pulling rigs' chests: refilled (and emptied) for every run, so each moves as much as the first. */
    final List<IInventory> sources = new ArrayList<>(), sinks = new ArrayList<>();
    final double[] perTick = { Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE };
    static final int RUNS = 12;
    static final String[] PHASES = { "18 entries, the 2.4.5 way", "18 entries, indexed", "54 entries, the 2.4.5 way",
        "54 entries, indexed (2.5.0)" };
    static final int SETTLE = 40, MEASURE = 100;

    void start() {
        try {
            matching();
        } finally {
            FilterList.linearForTest = false;
        }
        for (int cx = -1; cx < 6; cx++) for (int cz = -1; cz < 4; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz);
        y = world.getHeightValue(bx + 8, bz + 8) + 1;
        clear();
        int built = 0;
        // 5 apart: chests of rigs side by side would join into double chests
        for (int row = 0; row < 16; row++) for (int col = 0; col < 16; col++) built += moving(bx + col * 5, bz + row * 2) ? 1 : 0;
        int stocked = 0;
        for (int row = 16; row < 20; row++) for (int col = 0; col < 16; col++) stocked += request(bx + col * 5, bz + row * 2) ? 1 : 0;
        SelfTest.log("filterperf: built " + built + " pulling rigs and " + stocked + " Request rigs; the 4 runs three times, " + SETTLE + " + "
            + MEASURE + " ticks each");
        lists(0);
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    // ---- matching, one look-up -----------------------------------------------------------------------------------------

    static final Item[] JUNK = { Items.apple, Items.arrow, Items.bowl, Items.bread, Items.brick, Items.clay_ball, Items.coal, Items.diamond,
        Items.egg, Items.emerald, Items.feather, Items.flint, Items.gold_nugget, Items.leather, Items.paper, Items.quartz, Items.slime_ball,
        Items.sugar };

    void matching() {
        List<ItemStack> probes = new ArrayList<>();
        for (int i = 0; i < 48; i++) probes.add(FilterPagesSelfTest.filler(i * 5 % 80)); // half named, half not
        for (Item j : JUNK) probes.add(new ItemStack(j));
        // Plain items: the probe named by the last entry.
        double[] plain = bench(probes, n -> {
            FilterList l = FilterPagesSelfTest.fill(new FilterList(), n);
            l.set(n - 1, new ItemStack(Items.iron_ingot));
            return l;
        }, new ItemStack(Items.iron_ingot));
        // NBT: enchanted books, the probe's book last.
        Enchantment[] kinds = { Enchantment.sharpness, Enchantment.smite, Enchantment.baneOfArthropods, Enchantment.efficiency,
            Enchantment.protection, Enchantment.unbreaking };
        List<ItemStack> bookProbes = new ArrayList<>();
        for (int i = 0; i < 30; i++) bookProbes.add(LootFilterSelfTest.book(kinds[i % kinds.length], 1 + i / kinds.length));
        bookProbes.addAll(probes.subList(0, 30));
        double[] nbt = bench(bookProbes, n -> {
            FilterList l = new FilterList();
            for (int i = 0; i < n; i++) l.set(i, LootFilterSelfTest.book(kinds[i % kinds.length], 1 + (i / kinds.length) % 5));
            l.matchNbt = true;
            return l;
        }, LootFilterSelfTest.book(Enchantment.fortune, 3));
        // The ore dictionary: logs, the probe an acacia log matching an oak entry last.
        double[] ore = bench(probes, n -> {
            FilterList l = FilterPagesSelfTest.fill(new FilterList(), n);
            l.set(n - 1, new ItemStack(Blocks.log, 1, 0));
            l.oreDict = true;
            return l;
        }, new ItemStack(Blocks.log2, 1, 0));
        report("plain items", plain);
        report("NBT (books)", nbt);
        report("ore dictionary", ore);
        // A loot spawner's filter: lets() checks the Void list, then the Allow list.
        LootSpawnerTile t = new LootSpawnerTile();
        double[] loot = new double[4];
        for (int k = 0; k < 4; k++) {
            int n = k < 2 ? 18 : 54;
            FilterPagesSelfTest.fill(t.voids, n);
            FilterPagesSelfTest.fill(t.allow, n);
            t.allow.set(n - 1, new ItemStack(Items.rotten_flesh));
            FilterList.linearForTest = k % 2 == 0;
            loot[k] = time(() -> {
                int hits = 0;
                for (ItemStack s : probes) if (t.lets(s)) hits++;
                if (t.lets(ROTTEN)) hits++;
                return hits;
            }, probes.size() + 1);
        }
        FilterList.linearForTest = false;
        report("a loot spawner's lets()", loot);
        for (double[] r : new double[][] { plain, nbt, ore, loot }) {
            flat &= r[3] <= r[1] * 1.5 + 15;
            faster &= r[3] <= r[2];
        }
        SelfTest.check(flat, "matching stays flat: 54 entries through the index cost at most 1.5x 18 (+15 ns) for every kind");
        SelfTest.check(faster, "54 entries through the index cost no more than 54 the 2.4.5 way, for every kind");
    }

    static final ItemStack ROTTEN = new ItemStack(Items.rotten_flesh);
    boolean flat = true, faster = true;

    interface ListMaker {

        FilterList make(int n);
    }

    interface Work {

        int run();
    }

    /** ns a look-up, for: 18 the 2.4.5 way, 18 indexed, 54 the 2.4.5 way, 54 indexed. */
    double[] bench(List<ItemStack> probes, ListMaker maker, ItemStack extra) {
        double[] out = new double[4];
        for (int k = 0; k < 4; k++) {
            FilterList l = maker.make(k < 2 ? 18 : 54);
            boolean linear = k % 2 == 0;
            out[k] = time(() -> {
                int hits = 0;
                for (ItemStack s : probes) if ((linear ? l.indexOfLinear(s) : l.indexOf(s)) >= 0) hits++;
                if ((linear ? l.indexOfLinear(extra) : l.indexOf(extra)) >= 0) hits++;
                return hits;
            }, probes.size() + 1);
        }
        return out;
    }

    static int sink;

    /** The best of 7 timed runs of 400 rounds (after 2,000 to warm up), in ns a look-up. */
    static double time(Work w, int perRound) {
        for (int i = 0; i < 2000; i++) sink += w.run();
        double best = Double.MAX_VALUE;
        for (int rep = 0; rep < 7; rep++) {
            long t0 = System.nanoTime();
            for (int i = 0; i < 400; i++) sink += w.run();
            best = Math.min(best, (System.nanoTime() - t0) / (400.0 * perRound));
        }
        return best;
    }

    static void report(String what, double[] r) {
        SelfTest.log(String.format(java.util.Locale.ROOT,
            "filterperf: %s, ns a look-up: 18 the 2.4.5 way %.0f, 18 indexed %.0f, 54 the 2.4.5 way %.0f, 54 indexed %.0f", what, r[0], r[1],
            r[2], r[3]));
    }

    // ---- pipes ---------------------------------------------------------------------------------------------------------

    /** Chest (18 other items, then cobblestone), Pull, Push, chest. */
    boolean moving(int x, int z) {
        IInventory a = chest(x, z), b = chest(x + 3, z);
        TilePipe p1 = place(x + 1, z), p2 = place(x + 2, z);
        if (a == null || b == null || p1 == null || p2 == null) return false;
        for (int i = 0; i < JUNK.length; i++) a.setInventorySlotContents(i, new ItemStack(JUNK[i], 64));
        sources.add(a);
        sinks.add(b);
        FaceConfig pull = set(p1, ForgeDirection.WEST, FaceMode.EXTRACT), push = set(p2, ForgeDirection.EAST, FaceMode.INSERT);
        if (pull == null || push == null) return false;
        pulls.add(pull);
        pushes.add(push);
        return true;
    }

    /** Chest (stocked), Request, Provide, chest. */
    boolean request(int x, int z) {
        IInventory a = chest(x, z), b = chest(x + 3, z);
        TilePipe p1 = place(x + 1, z), p2 = place(x + 2, z);
        if (a == null || b == null || p1 == null || p2 == null) return false;
        a.setInventorySlotContents(0, new ItemStack(Blocks.dirt, 16));
        b.setInventorySlotContents(0, new ItemStack(Blocks.dirt, 64));
        FaceConfig req = set(p1, ForgeDirection.WEST, FaceMode.REQUEST);
        if (req == null || set(p2, ForgeDirection.EAST, FaceMode.PROVIDE) == null) return false;
        requests.add(req);
        return true;
    }

    /** Every face's lists for a run (of the four, three times round): 18 or 54 entries, what moves named last. */
    void lists(int run) {
        run %= 4;
        int n = run < 2 ? 18 : 54;
        FilterList.linearForTest = run % 2 == 0;
        for (FaceConfig f : pulls) {
            named(f.allow, n, new ItemStack(Blocks.cobblestone), 0);
            FilterPagesSelfTest.fill(f.deny, n);
            FilterPagesSelfTest.fill(f.voids, n);
        }
        for (FaceConfig f : pushes) {
            named(f.allow, n, new ItemStack(Blocks.cobblestone), 0);
            FilterPagesSelfTest.fill(f.deny, n);
        }
        for (FaceConfig f : requests) named(f.allow, n, new ItemStack(Blocks.dirt), 16);
        for (IInventory a : sources)
            for (int i = JUNK.length; i < a.getSizeInventory(); i++) a.setInventorySlotContents(i, new ItemStack(Blocks.cobblestone, 64));
        for (IInventory b : sinks) for (int i = 0; i < b.getSizeInventory(); i++) b.setInventorySlotContents(i, null);
        for (TilePipe p : pipes) p.faceChanged();
    }

    static void named(FilterList l, int n, ItemStack last, int keep) {
        l.clear();
        FilterPagesSelfTest.fill(l, n - 1);
        l.set(n - 1, last);
        l.setCount(n - 1, keep);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ticks++;
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 5, (bz >> 4) + 3);
        if (ticks == SETTLE) {
            PipeNetworks.resetStats();
            return;
        }
        if (ticks < SETTLE + MEASURE) return;
        try {
            List<String> stats = PipeNetworks.stats();
            double ms = Double.parseDouble(stats.get(2)
                .replaceAll("[^0-9.]", ""));
            perTick[phase % 4] = Math.min(perTick[phase % 4], ms / MEASURE);
            SelfTest.log(String.format(java.util.Locale.ROOT, "filterperf: %s: %.3f ms a tick on pipes (%s; %s)", PHASES[phase % 4],
                ms / MEASURE, stats.get(0), stats.get(1)));
        } catch (Throwable t) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] filterperf threw", t);
            SelfTest.check(false, "filterperf measured run " + (phase + 1) + " (" + t + ")");
            finish();
            return;
        }
        if (++phase < RUNS) {
            ticks = 0;
            lists(phase);
            return;
        }
        finish();
        double base = perTick[0], now = perTick[3];
        SelfTest.log(String.format(java.util.Locale.ROOT,
            "filterperf: pipes, ms a tick: 2.4.5's 18 entries %.3f -> 2.5.0's 54 entries %.3f (54 the 2.4.5 way: %.3f)", base, now, perTick[2]));
        SelfTest.check(now <= base * 1.25 + 0.02, String.format(java.util.Locale.ROOT,
            "full 54-entry lists through the index cost no more a tick than 2.4.5's 18 (%.3f ms against %.3f)", now, base));
        SelfTest.check(now <= perTick[1] * 1.3 + 0.05, String.format(java.util.Locale.ROOT,
            "through the index, 54 entries cost about what 18 do (%.3f ms against %.3f)", now, perTick[1]));
        SelfTest.check(now < 1.0, String.format(java.util.Locale.ROOT, "the pipes stay under 1 ms a tick with full lists (%.3f ms)", now));
        SelfTest.summary();
    }

    void finish() {
        FilterList.linearForTest = false;
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        clear();
        if (phase < RUNS) SelfTest.summary();
    }

    IInventory chest(int x, int z) {
        world.setBlock(x, y, z, Blocks.chest);
        TileEntity te = world.getTileEntity(x, y, z);
        return te instanceof IInventory ? (IInventory) te : null;
    }

    TilePipe place(int x, int z) {
        world.setBlock(x, y, z, ModBlocks.itemPipe, PipeTier.BASIC, 2);
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TilePipe)) return null;
        BlockPipe.setOwner((TilePipe) te, PipeSelfTest.OWNER, "PipeTester");
        ((TilePipe) te).updateConnections();
        pipes.add((TilePipe) te);
        return (TilePipe) te;
    }

    FaceConfig set(TilePipe p, ForgeDirection side, FaceMode m) {
        p.updateConnections();
        FaceConfig f = p.face(side.ordinal());
        if (f == null) return null;
        f.mode = m;
        p.faceChanged();
        return f;
    }

    void clear() {
        for (int x = bx; x < bx + 80; x++) for (int z = bz; z < bz + 40; z++) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof IInventory) {
                IInventory i = (IInventory) te;
                for (int s = 0; s < i.getSizeInventory(); s++) i.setInventorySlotContents(s, null);
            }
            if (!world.isAirBlock(x, y, z)) world.setBlock(x, y, z, Blocks.air, 0, 2);
        }
    }
}
