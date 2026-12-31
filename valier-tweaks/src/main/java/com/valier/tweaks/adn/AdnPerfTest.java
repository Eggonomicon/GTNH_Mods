package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code valiertweaks selftest adnperf} (2.25.0): the same 5,040 kinds of item in an ME network of 8 drives with 80 cells,
 * and in an Arcane Dimensional Network of one Vault. What each takes of the server's time standing idle, for things going
 * in and out, with somebody looking, and to be saved. Then ours alone with 100,000 kinds.
 */
public final class AdnPerfTest {

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-00000000ad02");
    static final int DRIVES = 8, CELLS = 10, KINDS = DRIVES * CELLS * 63, OPS = 40_000;
    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 66) << 4, bz = (SelfTest.CZ + 30) << 4;
    int y, ticks;
    FakePlayer player;
    TileLoom loom;
    TileVault vault;
    List<ItemStack> kinds;
    /** Nanoseconds: [AE2, ours]. */
    final double[] idle = new double[2], op = new double[2], watched = new double[2], save = new double[2];

    public void start() {
        for (int cx = -1; cx <= 2; cx++) for (int cz = -1; cz <= 2; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz);
        y = world.getHeightValue(bx + 8, bz + 8) + 6;
        player = new FakePlayer(world, new GameProfile(OWNER, "LoomTimer"));
        player.setPosition(bx + 8.5, y, bz + 8.5);
        kinds = kinds(KINDS);
        try {
            world.setBlock(bx + 2, y, bz + 8, ModBlocks.adn, BlockAdn.VAULT, 3);
            vault = (TileVault) world.getTileEntity(bx + 2, y, bz + 8);
            vault.setOwner(OWNER);
            world.setBlock(bx + 4, y, bz + 8, ModBlocks.adn, BlockAdn.LOOM, 3);
            loom = (TileLoom) world.getTileEntity(bx + 4, y, bz + 8);
            loom.setOwner(OWNER);
            vault.inventory.setInventorySlotContents(0, new ItemStack(ModBlocks.folio, 1, 4));
            Ae.build(this);
        } catch (Throwable t) {
            fail(t);
            return;
        }
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    void fail(Throwable t) {
        com.valier.tweaks.ValierTweaks.LOG.error("adnperf self-test", t);
        SelfTest.check(false, "it ran: " + t);
        finish();
    }

    /** Real items by damage; every tenth with NBT, as tools and drops have. */
    static List<ItemStack> kinds(int n) {
        List<ItemStack> out = new ArrayList<>();
        List<Item> items = new ArrayList<>();
        for (Object o : Item.itemRegistry) if (o instanceof Item && !((Item) o).isDamageable() && !(o instanceof appeng.api.storage.ICellWorkbenchItem)
            && !Item.itemRegistry.getNameForObject(o)
                .startsWith("appliedenergistics2") && !Item.itemRegistry.getNameForObject(o)
                    .startsWith("ae2")) items.add((Item) o);
        for (int i = 0; out.size() < n; i++) {
            ItemStack s = new ItemStack(items.get(i % 2000), 1, i / 2000);
            if (i % 10 == 9) {
                s.setTagCompound(new NBTTagCompound());
                s.getTagCompound()
                    .setInteger("n", i);
                s.getTagCompound()
                    .setString("from", "a mob's pocket");
            }
            out.add(s);
        }
        return out;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 2, (bz >> 4) + 2);
        if (++ticks < 100) return;
        try {
            FMLCommonHandler.instance()
                .bus()
                .unregister(this);
            compare();
            fluids();
            large();
            finish();
        } catch (Throwable t) {
            fail(t);
        }
    }

    interface Run {

        void go() throws Exception;
    }

    /** The median of 7 rounds, a warm-up before them: nanoseconds for one of n. */
    static double time(int n, Run r) throws Exception {
        r.go();
        r.go();
        double[] t = new double[7];
        for (int i = 0; i < t.length; i++) {
            long t0 = System.nanoTime();
            r.go();
            t[i] = (System.nanoTime() - t0) / (double) n;
        }
        java.util.Arrays.sort(t);
        return t[3];
    }

    void compare() throws Exception {
        AdnNet net = loom.net();
        long missing = 0;
        for (ItemStack s : kinds) missing += 10_000 - net.insert(s, 10_000, false) + Ae.insert(this, s, 10_000);
        SelfTest.check(missing == 0 && net.kinds() == KINDS && Ae.kinds(this) == KINDS, String.format("both hold the same: %,d kinds, 10,000 of each (AE2: %d drives, %d cells)",
            KINDS, DRIVES, DRIVES * CELLS));
        int[] pick = new Random(5).ints(OPS, 0, KINDS)
            .toArray();
        AdnNets nets = new AdnNets();
        TickEvent.ServerTickEvent end = new TickEvent.ServerTickEvent(TickEvent.Phase.END);
        for (int i = 0; i < 40; i++) {
            Ae.tick(this);
            nets.onServerTick(end);
        }
        idle[0] = time(2000, () -> {
            for (int i = 0; i < 2000; i++) Ae.tick(this);
        });
        idle[1] = time(2000, () -> {
            for (int i = 0; i < 2000; i++) nets.onServerTick(end);
        });
        op[0] = time(OPS * 2, () -> {
            for (int k : pick) {
                Ae.insert(this, kinds.get(k), 64);
                Ae.take(this, kinds.get(k), 64);
            }
        });
        op[1] = time(OPS * 2, () -> {
            for (int k : pick) {
                net.insert(kinds.get(k), 64, false);
                net.take(kinds.get(k), 64, false);
            }
        });
        // A player looks at everything while 64 stacks a tick go in or out
        AdnGlassEar ear = new AdnGlassEar();
        Object aeEar = Ae.listen(this);
        net.viewers.add(ear);
        int[] at = new int[2];
        watched[0] = time(400, () -> {
            for (int t = 0; t < 400; t++) {
                for (int k = 0; k < 64; k++) {
                    ItemStack s = kinds.get(pick[at[0]++ % OPS]);
                    if ((t & 1) == 0) Ae.insert(this, s, 64);
                    else Ae.take(this, s, 64);
                }
                Ae.tick(this);
            }
        });
        watched[1] = time(400, () -> {
            for (int t = 0; t < 400; t++) {
                for (int k = 0; k < 64; k++) {
                    ItemStack s = kinds.get(pick[at[1]++ % OPS]);
                    if ((t & 1) == 0) net.insert(s, 64, false);
                    else net.take(s, 64, false);
                }
                nets.onServerTick(end);
            }
        });
        net.viewers.remove(ear);
        Ae.deaf(this, aeEar);
        // Saving after everything changed: AE2 writes its cells' NBT in the tick, ours is copied and written elsewhere
        save[0] = time(1, () -> Ae.save(this));
        save[1] = time(1, () -> {
            for (Folio f : net.folios) f.changed();
            Folios.save();
        });
        Folios.drain();
        SelfTest.log(String.format("adnperf: idle: AE2 %,.0f ns a tick, ours %,.0f ns", idle[0], idle[1]));
        SelfTest.log(String.format("adnperf: one stack in or out: AE2 %,.0f ns, ours %,.0f ns (%.1fx)", op[0], op[1], op[0] / op[1]));
        SelfTest.log(String.format("adnperf: 64 stacks a tick, one player looking: AE2 %.1f µs a tick, ours %.1f µs (%.1fx); told of %,d changes", watched[0] / 1000, watched[1] / 1000,
            watched[0] / watched[1], ear.n));
        SelfTest.log(String.format("adnperf: saving all of it: AE2 %.2f ms in the tick, ours %.2f ms", save[0] / 1e6, save[1] / 1e6));
        SelfTest.check(idle[1] < 1000 && idle[1] * 10 < idle[0], String.format("idle it costs %,.0f ns a tick, less than a tenth of the ME network's %,.0f ns", idle[1], idle[0]));
        SelfTest.check(op[1] * 2 < op[0], String.format("a stack in or out costs %,.0f ns, less than half of the ME network's %,.0f ns", op[1], op[0]));
        SelfTest.check(watched[1] * 2 < watched[0], String.format("64 stacks a tick with a player looking cost %.1f µs a tick, less than half of the ME network's %.1f µs",
            watched[1] / 1000, watched[0] / 1000));
        SelfTest.check(save[1] * 2 < save[0], String.format("saving everything holds the server up %.2f ms, less than half of the ME network's %.2f ms", save[1] / 1e6, save[0] / 1e6));
    }

    /** Every fluid there is, 300 at least: in and out by name, and as a pipe does it that looks at the tanks each time. */
    void fluids() throws Exception {
        AdnNet net = loom.net();
        List<FluidStack> all = new ArrayList<>();
        for (Fluid f : FluidRegistry.getRegisteredFluids()
            .values()) all.add(new FluidStack(f, 1000));
        for (FluidStack f : all) net.insert(f, 1_000_000, false);
        int[] pick = new Random(7).ints(OPS, 0, all.size())
            .toArray();
        double one = time(OPS * 2, () -> {
            for (int k : pick) {
                net.insert(all.get(k), 1000, false);
                net.take(all.get(k), 1000, false);
            }
        });
        ForgeDirection up = ForgeDirection.UP;
        double pipe = time(2000, () -> {
            for (int i = 0; i < 2000; i++) {
                loom.getTankInfo(up);
                loom.fill(up, all.get(pick[i]), true);
            }
        });
        SelfTest.log(String.format("adnperf: %,d fluids: %,.0f ns in or out; a pipe that lists every tank before each push %.1f µs", all.size(), one, pipe / 1000));
        SelfTest.check(net.fluids.size() == all.size() && one < 1000 && pipe < 150_000,
            String.format("%,d fluids: %,.0f ns in or out, %.1f µs a push for a pipe that lists them all each time", all.size(), one, pipe / 1000));
        for (AdnNet.Entry e : net.fluids.toArray(new AdnNet.Entry[0])) net.take(e, Long.MAX_VALUE, false);
    }

    /** 100,000 kinds: over 1,580 ME cells. */
    void large() throws Exception {
        AdnNet net = loom.net();
        vault.inventory.setInventorySlotContents(1, new ItemStack(ModBlocks.folio, 1, 8));
        List<ItemStack> many = kinds(100_000);
        long t0 = System.nanoTime();
        for (ItemStack s : many) net.insert(s, 1_000_000_000L, false);
        double fill = (System.nanoTime() - t0) / 1e6;
        int[] pick = new Random(6).ints(OPS, 0, many.size())
            .toArray();
        double one = time(OPS * 2, () -> {
            for (int k : pick) {
                net.insert(many.get(k), 64, false);
                net.take(many.get(k), 64, false);
            }
        });
        double pipe = time(200, () -> {
            for (int i = 0; i < 200; i++) net.manyPeekSome(9, s -> false);
        });
        for (Folio f : net.folios) f.changed();
        Folios.save();
        double saved = Folios.lastSaveNanos / 1e6;
        t0 = System.nanoTime();
        Folios.drain();
        SelfTest.log(String.format("adnperf: 100,000 kinds: filled in %.0f ms; %,.0f ns a stack; a pipe that finds nothing %.1f µs a look; saving %.1f ms in the tick, %.0f ms beside it",
            fill, one, pipe / 1000, saved, (System.nanoTime() - t0) / 1e6));
        SelfTest.check(net.kinds() == 100_000 && one < 3000 && pipe < 200_000 && saved < 50, String.format(
            "with 100,000 kinds, 1,000,000,000 of each, a stack costs %,.0f ns, a pipe finding nothing %.0f µs a look, and a save holds the server up %.1f ms", one, pipe / 1000, saved));
    }

    /** What a Glass does with changes, without a player. */
    static final class AdnGlassEar implements AdnNet.Viewer {

        long n;

        @Override
        public void changed(List<AdnNet.Entry> now) {
            AdnMessage m = new AdnMessage(1, false, now.size());
            for (AdnNet.Entry e : now) m.add(e.id, e.total, null);
            io.netty.buffer.ByteBuf b = io.netty.buffer.Unpooled.buffer();
            m.toBytes(b);
            n += now.size();
        }

        @Override
        public void reset() {}
    }

    void finish() {
        for (AdnNet n : AdnNets.all()
            .toArray(new AdnNet[0])) if (n.scope.contains(OWNER.toString())) AdnTankSelfTest.emptyAll(n);
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 12; z++) for (int yy = y; yy < y + 2; yy++) {
            TileEntity te = world.getTileEntity(x, yy, z);
            if (te instanceof IInventory) for (int i = 0; i < ((IInventory) te).getSizeInventory(); i++) ((IInventory) te).setInventorySlotContents(i, null);
            if (te instanceof TileVault) for (int i = 0; i < TileVault.SIZE; i++) ((TileVault) te).inventory.setInventorySlotContents(i, null);
            if (!world.isAirBlock(x, yy, z)) world.setBlockToAir(x, yy, z);
        }
        SelfTest.summary();
    }

    /** The ME network. */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static final class Ae {

        static final appeng.api.networking.security.BaseActionSource SRC = new appeng.api.networking.security.BaseActionSource();
        static java.lang.reflect.Method update;
        static appeng.api.networking.IGrid grid;
        static appeng.api.storage.IMEMonitor<appeng.api.storage.data.IAEItemStack> monitor;

        static void build(AdnPerfTest t) throws Exception {
            appeng.api.definitions.IDefinitions d = appeng.api.AEApi.instance()
                .definitions();
            for (int i = 0; i < DRIVES; i++) {
                t.world.setBlock(t.bx + 2 + i, t.y, t.bz + 2, d.blocks()
                    .drive()
                    .maybeBlock()
                    .get(), 0, 3);
                IInventory drive = (IInventory) t.world.getTileEntity(t.bx + 2 + i, t.y, t.bz + 2);
                for (int k = 0; k < CELLS; k++) drive.setInventorySlotContents(k, d.items()
                    .cell16384k()
                    .maybeStack(1)
                    .get());
            }
            t.world.setBlock(t.bx + 1, t.y, t.bz + 2, d.blocks()
                .energyCellCreative()
                .maybeBlock()
                .get(), 0, 3);
            update = Class.forName("appeng.me.Grid")
                .getMethod("update");
            update.setAccessible(true);
            grid = null;
        }

        static void find(AdnPerfTest t) {
            if (grid != null) return;
            grid = ((appeng.api.networking.IGridHost) t.world.getTileEntity(t.bx + 2, t.y, t.bz + 2)).getGridNode(ForgeDirection.UP)
                .getGrid();
            monitor = ((appeng.api.networking.storage.IStorageGrid) grid.getCache(appeng.api.networking.storage.IStorageGrid.class)).getItemInventory();
        }

        static appeng.api.storage.data.IAEItemStack stack(ItemStack s, long n) {
            appeng.api.storage.data.IAEItemStack a = appeng.api.AEApi.instance()
                .storage()
                .createItemStack(s);
            a.setStackSize(n);
            return a;
        }

        /** What didn't fit. */
        static long insert(AdnPerfTest t, ItemStack s, long n) {
            find(t);
            appeng.api.storage.data.IAEItemStack left = monitor.injectItems(stack(s, n), appeng.api.config.Actionable.MODULATE, SRC);
            return left == null ? 0 : left.getStackSize();
        }

        static void take(AdnPerfTest t, ItemStack s, long n) {
            monitor.extractItems(stack(s, n), appeng.api.config.Actionable.MODULATE, SRC);
        }

        static int kinds(AdnPerfTest t) {
            int n = 0;
            for (Object o : monitor.getStorageList()) n++;
            return n;
        }

        static void tick(AdnPerfTest t) throws Exception {
            update.invoke(grid);
        }

        static Object listen(AdnPerfTest t) {
            appeng.api.storage.IMEMonitorHandlerReceiver r = new appeng.api.storage.IMEMonitorHandlerReceiver() {

                private final appeng.api.storage.data.IItemList list = appeng.api.AEApi.instance()
                    .storage()
                    .createItemList();

                @Override
                public boolean isValid(Object token) {
                    return true;
                }

                /** As AE2's own terminal does: notes the kinds for its next message. */
                @Override
                public void postChange(appeng.api.networking.storage.IBaseMonitor m, Iterable change, appeng.api.networking.security.BaseActionSource s) {
                    for (Object o : change) list.add((appeng.api.storage.data.IAEStack) o);
                }

                @Override
                public void onListUpdate() {}
            };
            monitor.addListener(r, t);
            return r;
        }

        static void deaf(AdnPerfTest t, Object r) {
            monitor.removeListener((appeng.api.storage.IMEMonitorHandlerReceiver) r);
        }

        /** Every cell changed once, then the drives are written as a chunk's save does. */
        static void save(AdnPerfTest t) {
            for (int i = 0; i < KINDS; i += 20) {
                insert(t, t.kinds.get(i), 1);
                take(t, t.kinds.get(i), 1);
            }
            for (int i = 0; i < DRIVES; i++) t.world.getTileEntity(t.bx + 2 + i, t.y, t.bz + 2)
                .writeToNBT(new NBTTagCompound());
        }
    }
}
