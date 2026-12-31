package com.valier.tweaks.adn;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.storage.OuterStore;

import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code valiertweaks selftest adnstock} (2.25.0): amounts kept in stock. Filled up to the last one and no further, what is
 * taken made again in one job, too few ingredients, a player who stops it, the Loom gone and back, a barrel that destroys what
 * doesn't fit, the Scrying Glass's side of it, and what 256 of them cost the server.
 */
public final class AdnStockSelfTest {

    private static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-00000000ad05");
    private static final String SCOPE = "p:" + OWNER;
    private static final AdnNets NETS = new AdnNets();
    private static final TickEvent.ServerTickEvent TICK = new TickEvent.ServerTickEvent(TickEvent.Phase.END);
    private final WorldServer world = DimensionManager.getWorld(0);
    private final int bx = (SelfTest.CX + 72) << 4, bz = (SelfTest.CZ + 30) << 4;
    private int y;
    private FakePlayer player;
    private TileLoom loom;
    private TileVault vault;
    private TileEnvoy hall;
    private AdnNet net;
    private AdnKey log, plank, stick;
    private long planksEach, sticksEach;

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    private TileAdn put(int x, int kind) {
        world.setBlock(bx + x, y, bz, ModBlocks.adn, kind, 3);
        TileAdn t = (TileAdn) world.getTileEntity(bx + x, y, bz);
        t.setOwner(OWNER);
        AdnNets.join(t);
        return t;
    }

    static void run(int n) {
        for (int i = 0; i < n; i++) NETS.onServerTick(TICK);
    }

    public void start() {
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 2, (bz >> 4) + 1);
        y = world.getHeightValue(bx + 8, bz + 8) + 6;
        player = new FakePlayer(world, new GameProfile(OWNER, "StockTester"));
        player.setPosition(bx + 3.5, y, bz + 1.5);
        try {
            vault = (TileVault) put(0, BlockAdn.VAULT);
            loom = (TileLoom) put(1, BlockAdn.LOOM);
            hall = (TileEnvoy) put(2, BlockAdn.ENVOY);
            vault.inventory.setInventorySlotContents(0, new ItemStack(ModBlocks.folio, 1, 4));
            net = loom.net();
            ItemStack l = new ItemStack(Blocks.log), p = Rite.result(new ItemStack[] { l, null, null, null, null, null, null, null, null }, world);
            planksEach = p.stackSize;
            hall.add(Rite.table(new ItemStack[] { l, null, null, null, null, null, null, null, null }, world));
            p = p.copy();
            p.stackSize = 1;
            Rite b = Rite.table(new ItemStack[] { p, null, null, p, null, null, null, null, null }, world);
            hall.add(b);
            log = AdnKey.of(l);
            plank = AdnKey.of(p);
            stick = b.makes();
            sticksEach = b.make[0];
            filling();
            short_();
            round();
            stopping();
            dark();
            voids();
            glass();
            cost();
        } catch (Throwable t) {
            ValierTweaks.LOG.error("adnstock self-test", t);
            check(false, "it ran: " + t);
        }
        for (AdnKey k : net.levels.keySet()
            .toArray(new AdnKey[0])) net.keep(k, 0);
        AdnTankSelfTest.emptyAll(net);
        for (int i = 0; i < 6; i++) world.setBlockToAir(bx + i, y, bz);
        SelfTest.summary();
    }

    private long has(AdnKey k) {
        return net.amount(k);
    }

    private String state(AdnKey k) {
        return net.levels.get(k)
            .state();
    }

    private void filling() {
        net.insert(log, 10_000, false);
        net.keep(plank, planksEach * 100);
        run(Level.REST - 2);
        boolean waits = net.jobs.isEmpty() && has(plank) == 0;
        run(60);
        check(waits && net.jobs.isEmpty() && has(plank) == planksEach * 100 && has(log) == 9_900 && state(plank).equals("enough"), String.format(
            "planks kept at %,d: made from 100 logs, not one more (%,d planks, %,d logs)", planksEach * 100, has(plank), has(log)));
        long version = net.version();
        run(2000);
        check(net.version() == version && net.lastJob == 1 && Level.due == Long.MAX_VALUE, "with enough of it nothing is looked at, for 2,000 ticks");
        for (int i = 0; i < 10; i++) {
            net.take(plank, planksEach, false);
            run(1);
        }
        run(80);
        check(net.lastJob == 2 && has(plank) == planksEach * 100 && has(log) == 9_890, "taken in ten goes, it is made again in one job (" + (net.lastJob - 1) + ")");
        net.insert(plank, 5, false);
        net.take(plank, 5, false);
        run(40);
        check(net.lastJob == 2, "as long as there are enough, coming and going makes nothing");
        net.keep(stick, sticksEach * 25);
        run(120);
        check(has(stick) == sticksEach * 25 && has(plank) == planksEach * 100 + planksEach * ((50 + planksEach - 1) / planksEach) - 50 && has(log) == 9_890 - (50 + planksEach - 1) / planksEach, String.format(
            "sticks are made from logs, for the planks are kept as well (%,d sticks, %,d planks, %,d logs)", has(stick), has(plank), has(log)));
        net.keep(plank, planksEach * 10);
        run(40);
        check(has(plank) == planksEach * 100 && net.jobs.isEmpty(), "a lower amount takes nothing away");
        net.keep(plank, 0);
        net.keep(stick, 0);
        net.take(plank, Long.MAX_VALUE, false);
        run(60);
        check(has(plank) == 0 && net.levels.isEmpty() && net.jobs.isEmpty(), "no longer kept, none are made");
        net.take(stick, Long.MAX_VALUE, false);
    }

    private void short_() {
        net.take(log, Long.MAX_VALUE, false);
        net.insert(log, 30, false);
        net.keep(plank, planksEach * 100);
        run(400);
        long some = has(plank);
        check(some == planksEach * 30 && has(log) == 0 && state(plank).startsWith("missing: 1 x "), String.format("logs for 30 of 100: all 30 are made, then it says what is missing (%,d planks; %s)", some, state(plank)));
        int jobs = net.lastJob;
        run(2000);
        check(net.lastJob == jobs, "and tries nothing while nothing changes");
        net.insert(log, 500, false);
        run(Level.AGAIN + 60);
        check(has(plank) == planksEach * 100 && has(log) == 430, String.format("logs come: within ten seconds it goes on (%,d planks, %,d logs)", has(plank), has(log)));
        net.keep(plank, 0);
        AdnTankSelfTest.emptyAll(net);
        Rite r = hall.rites.get(0);
        net.insert(log, 100, false);
        hall.remove(0);
        net.keep(plank, 40);
        run(60);
        String no = state(plank);
        hall.add(r);
        run(Level.AGAIN + 60);
        check(no.contains("no Envoy") && has(plank) >= 40, "without a recipe it says so, and begins when an Envoy learns it (" + no + ")");
        net.keep(plank, 0);
        AdnTankSelfTest.emptyAll(net);
    }

    /** Two kept amounts, each made of the other. */
    private void round() {
        ItemStack ingot = new ItemStack(Items.gold_ingot), block = new ItemStack(Blocks.gold_block), nine = ingot.copy();
        nine.stackSize = 9;
        AdnKey i = AdnKey.of(ingot), b = AdnKey.of(block);
        Map<AdnKey, Long> many = new HashMap<>(), one = new HashMap<>();
        many.put(i, 9L);
        one.put(b, 1L);
        // As a machine's: GTNH has no such recipes for the table. The chest stands for it, but none should get there
        Rite press = Rite.machine(many, one, 0, new java.util.ArrayList<>()), cut = Rite.machine(one, many, 0, new java.util.ArrayList<>());
        hall.add(press);
        hall.add(cut);
        net.insert(ingot, 500, false);
        net.keep(i, 500);
        net.keep(b, 100);
        run(1000);
        String why = state(b);
        check(net.jobs.isEmpty() && has(i) == 500 && has(b) == 0 && why.contains("beyond those kept"), "ingots and blocks both kept, each made of the other: neither is taken for the other (" + why + ")");
        net.keep(b, 0);
        net.keep(i, 600);
        run(1000);
        check(net.jobs.isEmpty() && has(i) == 500 && !new Plan(net, i, 9).possible(), "and ingots aren't pressed into blocks to be cut into ingots (" + state(i) + ")");
        net.keep(i, 0);
        AdnTankSelfTest.emptyAll(net);
        hall.remove(3);
        hall.remove(2);
    }

    private AdnKey raw, done;

    /** A chest stands for a slow machine. */
    private IInventory chest() {
        if (raw == null) {
            world.setBlock(bx + 3, y, bz, Blocks.chest, 0, 3);
            raw = AdnKey.of(AdnSelfTest.nbt(-1));
            done = AdnKey.of(AdnSelfTest.nbt(-2));
            Map<AdnKey, Long> in = new HashMap<>(), out = new HashMap<>();
            in.put(raw, 1L);
            out.put(done, 1L);
            hall.add(Rite.machine(in, out, 0, new java.util.ArrayList<>()));
        }
        return (IInventory) world.getTileEntity(bx + 3, y, bz);
    }

    private int turn() {
        IInventory c = chest();
        int n = 0;
        for (int i = 0; i < c.getSizeInventory(); i++) {
            ItemStack s = c.getStackInSlot(i);
            if (s == null || !AdnKey.of(s)
                .equals(raw)) continue;
            n += s.stackSize;
            c.setInventorySlotContents(i, done.stack(s.stackSize));
        }
        return n;
    }

    private GlassMenu menu;

    private void stopping() {
        chest();
        TileGlass g = (TileGlass) put(4, BlockAdn.GLASS);
        menu = new GlassMenu(g, player, world, g.xCoord, g.yCoord, g.zCoord);
        net.insert(raw, 5000, false);
        AdnNet.Entry e = net.entry(done);
        menu.apply(player, GlassMenu.KEEP, e.id, 3000, null, null);
        run(60);
        Level l = net.levels.get(done);
        boolean busy = l != null && l.job != null && net.jobs.size() == 1 && state(done).startsWith("making 3,000");
        int given = 5000 - 3000;
        check(busy && has(raw) == given, "set in the Glass, a machine is given the work: " + (l == null ? "no level" : state(done)));
        NBTTagCompound saved = new NBTTagCompound();
        new AdnNets.Data("test").writeToNBT(saved);
        check(saved.toString()
            .contains("Levels") && saved.toString()
                .contains("Job:" + l.job.id), "it is saved with its job");
        menu.apply(player, GlassMenu.STOP, l.job.id, 0, null, null);
        run(5);
        int inside = turn();
        run(400);
        check(net.jobs.isEmpty() && l.job == null && l.paused && has(raw) + inside == 5000 && has(done) == inside, String.format(
            "stopped in the list of jobs it stays stopped, and all is back but for what the machine had (%,d + %,d; %s)", has(raw), has(done), l.state()));
        menu.apply(player, GlassMenu.KEEP, e.id, 3000, null, null);
        for (int i = 0; i < 200 && has(done) < 3000; i++) {
            run(5);
            turn();
        }
        run(20);
        check(!l.paused && has(done) == 3000 && has(raw) == 2000 && net.jobs.isEmpty(), String.format("set again it goes on to 3,000 (%,d, %,d left)", has(done), has(raw)));
        net.take(done, 1000, false);
        run(60);
        menu.apply(player, GlassMenu.KEEP, e.id, 0, null, null);
        inside = turn();
        run(400);
        check(net.levels.isEmpty() && net.jobs.isEmpty() && has(raw) + has(done) == 4000, "taken off the list, its job ends too and nothing is lost (" + has(raw) + " + " + has(done) + ")");
    }

    private void dark() {
        net.keep(done, 0);
        net.take(done, Long.MAX_VALUE, false);
        net.take(raw, Long.MAX_VALUE, false);
        net.insert(log, 100, false);
        net.keep(plank, 40);
        run(60);
        world.setBlockToAir(loom.xCoord, loom.yCoord, loom.zCoord);
        run(100);
        boolean off = !net.on() && net.jobs.isEmpty() && has(plank) == 0 && state(plank).contains("no Astral Loom") && Level.due == Long.MAX_VALUE;
        loom = (TileLoom) put(1, BlockAdn.LOOM);
        run(60);
        boolean same = has(plank) == 40;
        ItemStack folio = vault.slots[0];
        vault.inventory.setInventorySlotContents(0, null);
        run(60);
        boolean none = has(plank) == 0;
        vault.inventory.setInventorySlotContents(0, folio);
        run(Level.AGAIN + 60);
        check(off && same && none && has(plank) == 40 && has(log) == 100 - (40 + planksEach - 1) / planksEach, "without its Loom or its folios it rests; when they are back it has made nothing twice (" + off + same + none + " " + has(plank) + ", "
            + has(log) + ")");
        net.keep(plank, 0);
        AdnTankSelfTest.emptyAll(net);
    }

    private void voids() {
        world.setBlock(bx + 5, y, bz, ModBlocks.barrel, 0, 3);
        TileEntity te = world.getTileEntity(bx + 5, y, bz);
        String why = OuterStore.link(te, SCOPE, "Stock");
        net.channels.add(OuterStore.id(OuterStore.ITEM, "Stock"));
        OuterStore s = OuterStore.at(te);
        net.insert(log, 100_000, false);
        ((com.valier.tweaks.storage.TileBarrel) te).store()
            .insert(plank.stack(1), 1, false);
        AdnNets.barrels(net);
        long cap = 1 + s.space();
        s.rules(true, true, 0);
        net.keep(plank, cap + 1000);
        run(3000);
        long logs = has(log);
        check(why == null && s.voids() && has(plank) == cap && 100_000 - logs <= (cap - 1 + planksEach - 1) / planksEach + 1 && net.jobs.isEmpty() && state(plank).contains("no room"), String.format(
            "a barrel that destroys what doesn't fit is filled and no more: %,d planks of %,d wanted, %,d logs used (%s, %s)", has(plank), cap + 1000, 100_000 - logs, why, state(plank)));
        net.keep(plank, 0);
        net.channels.clear();
        AdnNets.barrels(net);
        world.setBlockToAir(bx + 5, y, bz);
        AdnTankSelfTest.emptyAll(net);
    }

    private void glass() {
        int most = 0;
        for (int i = 0; i < Level.MOST + 1; i++) if (net.keep(AdnKey.of(AdnSelfTest.nbt(1000 + i)), 10)) most++;
        check(most == Level.MOST && net.levels.size() == Level.MOST && net.kinds() == 0, "256 kinds at most, and those there are none of don't count as stored");
        for (AdnKey k : net.levels.keySet()
            .toArray(new AdnKey[0])) net.keep(k, 0);
        check(net.listed() == net.makers.size(), "taken off, nothing of them is left behind");
        AdnNet.Entry e = net.entry(plank);
        menu.apply(player, GlassMenu.KEEP, 999_999, 5, null, null);
        net.insert(new ItemStack(Items.apple), 3, false);
        menu.apply(player, GlassMenu.KEEP, net.entry(new ItemStack(Items.apple)).id, 5, null, null);
        check(net.levels.isEmpty() && e.level == null, "what no Envoy can make can't be set from a Glass, nor what isn't there");
        AdnTankSelfTest.emptyAll(net);
    }

    /** What it costs: with 256 that are satisfied, and 256 that can't be made while the network is busy. */
    private void cost() throws Exception {
        run(100);
        double none = idle(), plain = moves();
        for (int i = 0; i < Level.MOST; i++) {
            AdnKey k = AdnKey.of(AdnSelfTest.nbt(1000 + i));
            net.insert(k, 1000, false);
            net.keep(k, 100);
        }
        run(100);
        double all = idle(), kept = moves();
        SelfTest.log(String.format("adnstock: idle %.0f ns a tick with none kept, %.0f with 256 satisfied; one stack in or out %.0f and %.0f ns", none, all, plain, kept));
        check(all < none + 100 && kept < plain * 2 + 100, String.format("256 amounts that are satisfied cost nothing: %.0f ns a tick, %.0f without; a stack in or out %.0f and %.0f ns", all, none, kept, plain));
        for (int i = 0; i < Level.MOST; i++) net.take(AdnKey.of(AdnSelfTest.nbt(1000 + i)), 1000, false);
        run(100);
        // They can't be made, and something changes every tick: each is planned again every ten seconds
        long t0 = System.nanoTime(), worst = 0;
        int ticks = 4000;
        for (int i = 0; i < ticks; i++) {
            net.insert(log, 1, false);
            long t = System.nanoTime();
            run(1);
            worst = Math.max(worst, System.nanoTime() - t);
        }
        double each = (System.nanoTime() - t0) / (double) ticks;
        SelfTest.log(String.format("adnstock: 256 that lack something, in a busy network: %.0f ns a tick, the longest %.2f ms", each, worst / 1e6));
        check(each < 20_000 && Level.due < Long.MAX_VALUE, String.format("256 that can't be made cost %.1f microseconds a tick in a busy network", each / 1000));
    }

    private double idle() throws Exception {
        return AdnPerfTest.time(5000, () -> run(5000));
    }

    private double moves() throws Exception {
        AdnKey k = AdnKey.of(AdnSelfTest.nbt(1000));
        net.insert(k, 1000, false);
        double t = AdnPerfTest.time(20_000, () -> {
            for (int i = 0; i < 10_000; i++) {
                net.insert(k, 64, false);
                net.take(k, 64, false);
            }
        });
        net.take(k, 1000, false);
        return t;
    }
}
