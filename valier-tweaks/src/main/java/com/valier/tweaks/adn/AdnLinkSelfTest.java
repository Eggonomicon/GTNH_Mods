package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Future;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.storage.OuterStore;

import appeng.api.AEApi;
import appeng.api.config.Actionable;
import appeng.api.definitions.IDefinitions;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridHost;
import appeng.api.networking.crafting.ICraftingGrid;
import appeng.api.networking.crafting.ICraftingJob;
import appeng.api.networking.crafting.ICraftingLink;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.networking.storage.IStorageGrid;
import appeng.api.parts.IPartHost;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.data.AEStackTypeRegistry;
import appeng.api.storage.data.IAEStack;
import appeng.api.storage.data.IAEStackType;
import appeng.api.util.AEColor;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code valiertweaks selftest adnlink} (2.25.0): an ME network and an Arcane Dimensional Network joined by an Astral Bridge.
 * Everything seen, taken and stored from both sides and counted once, crafts ordered both ways, kept amounts, storage buses
 * and barrels that both reach, two networks and two bridges on one ME network, power lost, a bridge broken in mid-job.
 * {@code adnlinksave}, a real restart, {@code adnlinkload}: jobs under way both ways go on. {@code adnlinkperf}: what it costs.
 */
@SuppressWarnings({ "rawtypes", "unchecked" })
public final class AdnLinkSelfTest {

    private static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-00000000ad06");
    private static final BaseActionSource SRC = new BaseActionSource();
    private static final AdnNets NETS = new AdnNets();
    private static final TickEvent.ServerTickEvent TICK = new TickEvent.ServerTickEvent(TickEvent.Phase.END);

    interface Step {

        void run() throws Exception;
    }

    interface Ready {

        boolean yet() throws Exception;
    }

    private static final class Stage {

        final String name;
        final int most;
        final Step go, check;
        final Ready ready;

        Stage(String name, int most, Step go, Ready ready, Step check) {
            this.name = name;
            this.most = most;
            this.go = go;
            this.ready = ready;
            this.check = check;
        }
    }

    private final WorldServer world = DimensionManager.getWorld(0);
    private final int bx = (SelfTest.CX + 78) << 4, bz = (SelfTest.CZ + 30) << 4;
    private int y;
    private FakePlayer player;
    private final List<Stage> stages = new ArrayList<>();
    private int stage, since, ticks;
    private TileLoom loom;
    private TileVault vault;
    private TileEnvoy hall;
    private TileBridge bridge;
    private AdnNet net;
    /** iron → nugget by the Envoy; gold → lapis by the ME interface. */
    private final ItemStack iron = new ItemStack(Items.iron_ingot), nugget = new ItemStack(Items.gold_nugget), gold = new ItemStack(Items.gold_ingot),
        lapis = new ItemStack(Items.dye, 1, 4), emerald = new ItemStack(Items.emerald), diamond = new ItemStack(Items.diamond), book = new ItemStack(Items.book);
    private boolean slowMe, slowOurs, stays;

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    private TileAdn put(int x, int z, int kind, String name) {
        world.setBlock(bx + x, y, bz + z, ModBlocks.adn, kind, 3);
        TileAdn t = (TileAdn) world.getTileEntity(bx + x, y, bz + z);
        if (name != null) t.net = name;
        t.setOwner(OWNER);
        AdnNets.join(t);
        return t;
    }

    private void keep() {
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 2, (bz >> 4) + 2);
    }

    // ---- the ME network ----------------------------------------------------------------------------------------------------

    private static IDefinitions defs() {
        return AEApi.instance()
            .definitions();
    }

    private void ae(int x, int z, ItemStack s) {
        world.setBlock(bx + x, y, bz + z, Block.getBlockFromItem(s.getItem()), s.getItemDamage(), 3);
    }

    /** Power, a drive, an interface with a chest that stands for a machine, and a crafting CPU, in a row at z = 4. */
    private void me() {
        ae(0, 4, defs().blocks()
            .energyCellCreative()
            .maybeStack(1)
            .get());
        ae(1, 4, defs().blocks()
            .drive()
            .maybeStack(1)
            .get());
        IInventory drive = (IInventory) world.getTileEntity(bx + 1, y, bz + 4);
        drive.setInventorySlotContents(0, defs().items()
            .cell16384k()
            .maybeStack(1)
            .get());
        for (int k = 1; k < 3; k++) {
            ItemStack c = cell(k);
            if (c != null) drive.setInventorySlotContents(k, c);
        }
        ae(2, 4, defs().blocks()
            .iface()
            .maybeStack(1)
            .get());
        world.setBlock(bx + 2, y, bz + 5, Blocks.chest, 0, 3);
        IInventory p = ((appeng.helpers.IInterfaceHost) world.getTileEntity(bx + 2, y, bz + 4)).getInterfaceDuality()
            .getPatterns();
        p.setInventorySlotContents(0, pattern(gold, lapis));
        ae(3, 4, defs().blocks()
            .craftingStorage64k()
            .maybeStack(1)
            .get());
        for (int i = 0; i < 4; i++) ae(4 + i, 4, defs().blocks()
            .craftingAccelerator()
            .maybeStack(1)
            .get());
        // A second CPU, for a job each way at once
        for (int i = 0; i < 3; i++) ae(0, 5 + i, (i == 0 ? defs().blocks()
            .craftingStorage64k()
            : defs().blocks()
                .craftingAccelerator()).maybeStack(1)
                    .get());
    }

    /** A cell that holds fluids or essentia, whatever its mod calls it. */
    private static ItemStack cell(int kind) {
        IAEStackType t = type(kind);
        if (t == null) return null;
        for (Object o : Item.itemRegistry) {
            String name = String.valueOf(Item.itemRegistry.getNameForObject(o));
            if (!name.startsWith("ae2fc:") && !name.startsWith("thaumicenergistics:")) continue;
            for (int d = 0; d < 4; d++) try {
                ItemStack s = new ItemStack((Item) o, 1, d);
                if (AEApi.instance()
                    .registries()
                    .cell()
                    .getCellInventory(s, null, t) != null) return s;
            } catch (RuntimeException e) {}
        }
        return null;
    }

    private static ItemStack pattern(ItemStack from, ItemStack to) {
        ItemStack p = defs().items()
            .encodedPattern()
            .maybeStack(1)
            .get();
        NBTTagCompound n = new NBTTagCompound();
        NBTTagList in = new NBTTagList(), out = new NBTTagList();
        in.appendTag(from.writeToNBT(new NBTTagCompound()));
        out.appendTag(to.writeToNBT(new NBTTagCompound()));
        n.setTag("in", in);
        n.setTag("out", out);
        n.setBoolean("crafting", false);
        p.setTagCompound(n);
        return p;
    }

    private static IAEStackType type(int kind) {
        return kind == AdnKey.ESSENTIA ? AeEssentia.type() : AEStackTypeRegistry.getType(kind == AdnKey.ITEM ? IAEStack.ST_ITEM : IAEStack.ST_FLUID);
    }

    private IGrid grid() {
        return ((IGridHost) world.getTileEntity(bx + 1, y, bz + 4)).getGridNode(ForgeDirection.UP)
            .getGrid();
    }

    private IMEMonitor monitor(int kind) {
        return ((IStorageGrid) grid().getCache(IStorageGrid.class)).getMEMonitor(type(kind));
    }

    private static IAEStack stack(AdnKey k, long n) {
        return AdnAe.stack(new AdnNet.Entry(k, 0), n);
    }

    /** What the ME network says it holds of k. */
    private long me(AdnKey k) {
        IAEStack s = monitor(k.kind).getStorageList()
            .findPrecise(stack(k, 1));
        return s == null ? 0 : s.getStackSize();
    }

    private long me(ItemStack s) {
        return me(AdnKey.of(s));
    }

    private long mePut(AdnKey k, long n) {
        IAEStack left = monitor(k.kind).injectItems(stack(k, n), Actionable.MODULATE, SRC);
        return n - (left == null ? 0 : left.getStackSize());
    }

    private long meTake(AdnKey k, long n) {
        IAEStack got = monitor(k.kind).extractItems(stack(k, n), Actionable.MODULATE, SRC);
        return got == null ? 0 : got.getStackSize();
    }

    private long has(ItemStack s) {
        return net.amount(s);
    }

    private Future<ICraftingJob> plan;
    private ICraftingLink link;

    private void meOrder(ItemStack what, long n) {
        link = null;
        ICraftingGrid c = grid().getCache(ICraftingGrid.class);
        plan = c.beginCraftingJob(world, grid(), SRC, stack(AdnKey.of(what), n), null);
    }

    /** Submits what was ordered once it is worked out; true when all of it is made. */
    private boolean meDone() throws Exception {
        if (link != null) return link.isDone() || cpus() == 0;
        if (!plan.isDone()) return false;
        ICraftingJob j = plan.get();
        if (j.isSimulation()) throw new IllegalStateException("the ME network can't: " + j.getErrorMessage());
        ICraftingGrid c = grid().getCache(ICraftingGrid.class);
        link = c.submitJob(j, null, null, false, SRC);
        return false;
    }

    private int cpus() {
        int n = 0;
        for (appeng.api.networking.crafting.ICraftingCPU c : ((ICraftingGrid) grid().getCache(ICraftingGrid.class)).getCpus()) if (c.isBusy()) n++;
        return n;
    }

    // ---- the test's own clockwork ------------------------------------------------------------------------------------------

    private void stage(String name, int most, Step go, Ready ready, Step check) {
        stages.add(new Stage(name, most, go, ready, check));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        keep();
        if (++ticks < 20) return;
        Stage s = stage < stages.size() ? stages.get(stage) : null;
        try {
            if (s == null) {
                FMLCommonHandler.instance()
                    .bus()
                    .unregister(this);
                finish();
                return;
            }
            if (since == 0) s.go.run();
            since++;
            machines();
            boolean yet = s.ready.yet();
            if (!yet && since < s.most) return;
            if (!yet) check(false, s.name + ": not done after " + since + " ticks: " + jobs());
            else SelfTest.log("adnlink: " + s.name + " took " + since + " ticks");
            s.check.run();
        } catch (Throwable t) {
            ValierTweaks.LOG.error("adnlink self-test", t);
            check(false, (s == null ? "end" : s.name) + ": " + t);
        }
        stage++;
        since = 0;
    }

    private String jobs() {
        StringBuilder b = new StringBuilder();
        if (net != null) for (Job j : net.jobs) b.append(j.done)
            .append(" of ")
            .append(j.count)
            .append(' ')
            .append(j.what.title())
            .append(" (")
            .append(j.why())
            .append("; owed ")
            .append(j.due.values())
            .append(", ready ")
            .append(j.ready.values())
            .append(", in hand ")
            .append(j.hand.values())
            .append(", orders ")
            .append(j.orders.stream()
                .map(o -> o.n + " " + (o.ae instanceof ICraftingLink ? ((ICraftingLink) o.ae).getCraftingID() + " done " + ((ICraftingLink) o.ae).isDone() + " stopped " + ((ICraftingLink) o.ae).isCanceled() : String.valueOf(o.ae)) + " saved " + o.saved)
                .collect(java.util.stream.Collectors.toList()))
            .append(") ");
        if (hall != null) b.append("chest ")
            .append(count(bx + 3, bz, iron))
            .append(" iron, ")
            .append(count(bx + 3, bz, nugget))
            .append(" nuggets; fetching ")
            .append(AdnNets.FETCHING.contains(hall))
            .append(", reach ")
            .append(hall.reach())
            .append(", over ")
            .append(hall.over.values())
            .append("; gold ")
            .append(count(bx + 2, bz + 5, gold))
            .append(" + ")
            .append(faces())
            .append(", lapis ")
            .append(count(bx + 2, bz + 5, lapis))
            .append("; has ")
            .append(has(iron) + " " + has(nugget) + " " + has(gold) + " " + has(lapis))
            .append(", CPUs ")
            .append(cpus())
            .append(' ');
        return b.append(bridge == null || bridge.link == null ? "" : ((AeLink) bridge.link).describe())
            .toString();
    }

    /** Two chests stand for quick machines, one at the Envoy and one at the ME interface. */
    private void machines() {
        turn(world.getTileEntity(bx + 3, y, bz), iron, nugget, slowOurs ? 1 : 64);
        TileEntity c = world.getTileEntity(bx + 2, y, bz + 5);
        turn(c, gold, lapis, slowMe ? 1 : 64);
        if (c instanceof IInventory && world.getTileEntity(bx + 1, y, bz + 4) != null) for (int i = 0; i < ((IInventory) c).getSizeInventory(); i++) {
            ItemStack s = ((IInventory) c).getStackInSlot(i);
            if (s == null || s.getItem() != lapis.getItem()) continue;
            long k = mePut(AdnKey.of(s), s.stackSize);
            if (k >= s.stackSize) ((IInventory) c).setInventorySlotContents(i, null);
            else s.stackSize -= k;
        }
    }

    private void turn(TileEntity t, ItemStack from, ItemStack to, int most) {
        if (!(t instanceof IInventory)) return;
        IInventory c = (IInventory) t;
        for (int i = 0; i < c.getSizeInventory() && most > 0; i++) {
            ItemStack s = c.getStackInSlot(i);
            if (s == null || s.getItem() != from.getItem()) continue;
            int k = Math.min(most, s.stackSize), left = s.stackSize - k;
            ItemStack made = to.copy();
            made.stackSize = k;
            most -= k;
            int slot = i;
            if (left > 0) {
                s.stackSize = left;
                for (slot = c.getSizeInventory() - 1; slot >= 0; slot--) {
                    ItemStack o = c.getStackInSlot(slot);
                    if (o == null) break;
                    if (o.getItem() == made.getItem() && o.stackSize + k <= 64) {
                        made.stackSize += o.stackSize;
                        break;
                    }
                }
            }
            c.setInventorySlotContents(slot, made);
        }
    }

    // ---- set up ------------------------------------------------------------------------------------------------------------

    private void ours() {
        loom = (TileLoom) put(0, 0, BlockAdn.LOOM, null);
        vault = (TileVault) put(1, 0, BlockAdn.VAULT, null);
        hall = (TileEnvoy) put(2, 0, BlockAdn.ENVOY, null);
        world.setBlock(bx + 3, y, bz, Blocks.chest, 0, 3);
        vault.inventory.setInventorySlotContents(0, new ItemStack(ModBlocks.folio, 1, 4));
        net = loom.net();
        hall.add(rite(iron, 1, nugget, 1));
    }

    private static Rite rite(ItemStack from, long n, ItemStack to, long m) {
        Map<AdnKey, Long> in = new HashMap<>(), out = new HashMap<>();
        in.put(AdnKey.of(from), n);
        out.put(AdnKey.of(to), m);
        return Rite.machine(in, out, 0, new ArrayList<>());
    }

    private boolean begin() {
        keep();
        y = world.getHeightValue(bx + 8, bz + 8) + 6;
        player = new FakePlayer(world, new GameProfile(OWNER, "BridgeTester"));
        player.setPosition(bx + 3.5, y, bz + 2.5);
        return true;
    }

    private void go() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    private boolean quiet() {
        return net.jobs.isEmpty() && cpus() == 0 && since > 20;
    }

    public void start() {
        begin();
        stage("the two networks are joined", 300, () -> {
            ours();
            me();
        }, () -> {
            if (since == 60) {
                mePut(AdnKey.of(emerald), 1000);
                net.insert(emerald, 300, false);
                net.insert(diamond, 500, false);
                bridge = (TileBridge) put(0, 3, BlockAdn.BRIDGE, null);
            }
            return since > 100 && has(emerald) == 1300 && me(emerald) == 1300;
        }, () -> {
            check(has(emerald) == 1300 && me(emerald) == 1300 && me(diamond) == 500 && net.own(AdnKey.of(emerald)) == 300,
                String.format("1,000 emeralds in ME and 300 here are 1,300 on both sides, and each counts once (%,d here, %,d in ME)", has(emerald), me(emerald)));
            check(((AeLink) bridge.link).describe()
                .getString("State")
                .isEmpty(), "the bridge says so");
        });
        stage("taking from both sides", 100, () -> {
            long k = net.take(emerald, 1200, false), k2 = has(emerald), own = net.own(AdnKey.of(emerald));
            check(k == 1200 && k2 == 100 && own == 0, String.format("taken here: the own 300 first, then 900 out of ME (%,d; %,d left)", k, k2));
            check(net.take(emerald, 1000, true) == 100 && net.take(emerald, 1000, false) == 100 && has(emerald) == 0 && me(emerald) == 0, "and the last 100: no more than there are");
            check(meTake(AdnKey.of(diamond), 400) == 400 && has(diamond) == 100 && me(diamond) == 100, "taken from ME: 400 of the diamonds that lie here");
            mePut(AdnKey.of(book), 77);
        }, () -> since > 20, () -> {
            check(has(book) == 77 && me(book) == 77 && has(emerald) == 0 && me(diamond) == 100, "what comes into ME is seen here within a second (" + has(book) + ")");
            // Without a folio everything goes on into ME
            ItemStack f = vault.slots[0];
            vault.inventory.setInventorySlotContents(0, null);
            long sim = net.insert(emerald, 640, true), in = net.insert(emerald, 640, false);
            check(sim == 640 && in == 640 && has(emerald) == 640 && me(emerald) == 640 && net.own(AdnKey.of(emerald)) == 0, "with no room here it goes into ME (" + in + ")");
            vault.inventory.setInventorySlotContents(0, f);
            check(has(diamond) == 100 && net.take(emerald, 640, false) == 640, "and comes back out");
            meTake(AdnKey.of(book), 77);
        });
        stage("fluids and essentia", 100, () -> {
            AdnKey water = AdnKey.of(new FluidStack(FluidRegistry.WATER, 1)), lava = AdnKey.of(new FluidStack(FluidRegistry.LAVA, 1)), air = AdnKey.aspect("aer");
            check(cell(1) != null && cell(2) != null, "the pack has ME cells for both");
            check(mePut(water, 50_000) == 50_000 && mePut(air, 200) == 200, "50 buckets of water and 200 aer into ME");
            net.insert(lava, 7_000, false);
            net.insert(water, 1_000, false);
            net.insert(air, 50, false);
        }, () -> since > 30, () -> {
            AdnKey water = AdnKey.of(new FluidStack(FluidRegistry.WATER, 1)), lava = AdnKey.of(new FluidStack(FluidRegistry.LAVA, 1)), air = AdnKey.aspect("aer");
            check(net.amount(water) == 51_000 && me(water) == 51_000 && me(lava) == 7_000, "fluids count once on both sides (" + net.amount(water) + ", " + me(water) + ", " + me(lava) + ")");
            check(net.amount(air) == 250 && me(air) == 250, "essentia too (" + net.amount(air) + ", " + me(air) + ")");
            check(net.take(water, 60_000, false) == 51_000 && meTake(lava, 9_000) == 7_000 && net.take(air, 240, false) == 240 && meTake(air, 100) == 10, "and each side takes all there is");
        });
        stage("ME orders from an Envoy", 600, () -> {
            net.insert(iron, 500, false);
        }, () -> {
            if (since == 60) meOrder(nugget, 300);
            return since > 60 && meDone() && net.jobs.isEmpty();
        }, () -> {
            check(has(nugget) == 300 && me(nugget) == 300 && has(iron) == 200, String.format("300 nuggets ordered in ME, made of the iron here by the Envoy's machine (%,d nuggets, %,d iron)", me(nugget), has(iron)));
            check(cpus() == 0, "and ME's crafting CPU is free again");
            net.take(nugget, 1000, false);
        });
        stage("ordering from ME", 600, () -> {
            net.insert(gold, 100, false);
            mePut(AdnKey.of(gold), 100);
        }, () -> {
            if (since == 30) {
                AdnNet.Entry e = net.entry(AdnKey.of(lapis));
                Plan p = new Plan(net, AdnKey.of(lapis), 150);
                check(e != null && e.made && p.possible() && p.orders.size() == 1 && p.crafts.isEmpty(), "what only ME can make can be ordered here");
                check(Job.start(net, p, null) != null, "150 lapis are ordered");
            }
            return since > 30 && quiet();
        }, () -> {
            check(has(lapis) == 150 && has(gold) == 50 && net.own(AdnKey.of(lapis)) == 150, String.format("150 lapis made by the ME network of gold from both (%,d lapis, %,d gold)", has(lapis), has(gold)));
            net.take(lapis, 1000, false);
        });
        stage("a chain through both", 900, () -> {
            // gold ← 1 nugget (Envoy, table of its own chest: no); emerald ← 2 lapis (the Envoy's), lapis ← gold (ME's)
            hall.add(rite(lapis, 2, emerald, 1));
            net.take(gold, 1000, false);
            net.insert(gold, 40, false);
        }, () -> {
            turn(world.getTileEntity(bx + 3, y, bz), lapis, emerald, 0);
            if (since == 30) {
                Plan p = new Plan(net, AdnKey.of(emerald), 20);
                check(p.possible() && p.orders.getOrDefault(AdnKey.of(lapis), 0L) == 40, "20 emeralds need 40 lapis from ME");
                Job.start(net, p, null);
            }
            IInventory c = (IInventory) world.getTileEntity(bx + 3, y, bz);
            for (int i = 0; i < c.getSizeInventory(); i++) {
                ItemStack s = c.getStackInSlot(i);
                if (s == null || s.getItem() != lapis.getItem() || s.stackSize < 2) continue;
                int k = s.stackSize / 2;
                s.stackSize -= k * 2;
                c.setInventorySlotContents(i, new ItemStack(Items.emerald, k));
            }
            return since > 30 && quiet();
        }, () -> {
            check(has(emerald) == 20 && has(gold) == 0 && has(lapis) == 0, String.format("20 emeralds: gold, ME's machine, the Envoy's machine (%,d emeralds, %,d gold, %,d lapis left)", has(emerald), has(gold), has(lapis)));
            hall.remove(1);
            net.take(emerald, 1000, false);
        });
        stage("kept in stock through ME", 1500, () -> {
            net.insert(gold, 30, false);
            net.keep(AdnKey.of(lapis), 100);
        }, () -> {
            if (since == 900) net.insert(gold, 500, false);
            return since > 900 && has(lapis) == 100 && quiet() || since > 1400;
        }, () -> {
            check(has(lapis) == 100 && has(gold) == 430, String.format("100 lapis kept: 30 when there was gold for 30, the rest when gold came (%,d lapis, %,d gold; %s)", has(lapis), has(gold), net.levels.get(AdnKey.of(lapis))
                .state()));
            net.keep(AdnKey.of(lapis), 0);
            // Gold is kept too: ME must not use it up for lapis
            net.keep(AdnKey.of(gold), 430);
            net.keep(AdnKey.of(lapis), 150);
        });
        stage("two kept amounts", 400, () -> {}, () -> since > 300, () -> {
            check(has(gold) == 430 && has(lapis) == 100, "kept gold is not used up for kept lapis (" + net.levels.get(AdnKey.of(lapis))
                .state() + ")");
            net.keep(AdnKey.of(gold), 0);
            net.keep(AdnKey.of(lapis), 0);
            net.take(gold, 1000, false);
            net.take(lapis, 1000, false);
        });
        stage("a storage bus on the Loom as well", 200, () -> {
            net.insert(book, 100, false);
            mePut(AdnKey.of(book), 10);
            // A cable from the energy cell to the Loom: (−1, 4) … (−1, 0), the bus looks at the Loom
            for (int z = 4; z >= 0; z--) {
                world.setBlock(bx - 1, y, bz + z, Block.getBlockFromItem(defs().blocks()
                    .multiPart()
                    .maybeStack(1)
                    .get()
                    .getItem()), 0, 3);
                IPartHost h = (IPartHost) world.getTileEntity(bx - 1, y, bz + z);
                h.addPart(defs().parts()
                    .cableGlass()
                    .stack(AEColor.Transparent, 1), ForgeDirection.UNKNOWN, player);
                if (z == 0) h.addPart(defs().parts()
                    .storageBus()
                    .maybeStack(1)
                    .get(), ForgeDirection.EAST, player);
            }
        }, () -> since > 150, () -> {
            check(((AeLink) bridge.link).describe()
                .getBoolean("Bus") && has(book) == 110 && me(book) == 110, "with an ME Storage Bus on the Loom too, nothing counts twice (" + has(book) + " here, " + me(book) + " in ME)");
            world.setBlockToAir(bx - 1, y, bz);
        });
        stage("the bus is gone again", 200, () -> {}, () -> since > 100, () -> {
            check(has(book) == 110 && me(book) == 110, "and without it (" + has(book) + ", " + me(book) + ")");
            // A barrel that both reach
            world.setBlock(bx - 2, y, bz + 2, ModBlocks.barrel, 4, 3);
            TileEntity b = world.getTileEntity(bx - 2, y, bz + 2);
            check(OuterStore.link(b, net.scope, "Both") == null, "a barrel joins a channel");
            net.everyChannel = true;
            ((com.valier.tweaks.storage.TileBarrel) b).store()
                .insert(new ItemStack(Items.apple), 64, false);
            AdnNets.barrels(net);
            ((IPartHost) world.getTileEntity(bx - 1, y, bz + 2)).addPart(defs().parts()
                .storageBus()
                .maybeStack(1)
                .get(), ForgeDirection.WEST, player);
        });
        stage("a barrel both networks reach", 200, () -> {}, () -> since > 100, () -> {
            check(has(new ItemStack(Items.apple)) == 64, "a barrel that both reach counts once here (" + has(new ItemStack(Items.apple)) + "; ME says " + me(new ItemStack(Items.apple)) + ")");
            check(net.take(new ItemStack(Items.apple), 100, false) == 64 && has(new ItemStack(Items.apple)) == 0, "and gives what is in it, once");
            net.everyChannel = false;
            for (int z = 0; z <= 4; z++) world.setBlockToAir(bx - 1, y, bz + z);
            world.setBlockToAir(bx - 2, y, bz + 2);
            AdnNets.barrels(net);
        });
        AdnNet[] other = new AdnNet[1];
        TileBridge[] more = new TileBridge[2];
        stage("two networks on one ME network", 300, () -> {
            net.take(book, 1000, false);
            put(10, 0, BlockAdn.LOOM, "Second");
            TileVault v = (TileVault) put(11, 0, BlockAdn.VAULT, "Second");
            v.inventory.setInventorySlotContents(0, new ItemStack(ModBlocks.folio, 1, 2));
            other[0] = v.network();
            more[0] = (TileBridge) put(1, 3, BlockAdn.BRIDGE, "Second");
            bridge.set(15, -1); // so that the ME network fills its own drive first
            more[0].set(15, -1);
            net.insert(book, 10, false);
            other[0].insert(book, 20, false);
        }, () -> {
            if (since == 100) mePut(AdnKey.of(emerald), 5);
            return since > 160;
        }, () -> {
            check(net.own(AdnKey.of(emerald)) + other[0].own(AdnKey.of(emerald)) == 0, "with a lower priority ME fills its own drive first");
            check(has(book) == 30 && other[0].amount(book) == 30 && me(book) == 30 && has(emerald) == 5 && other[0].amount(emerald) == 5,
                "two of our networks and ME all see 30 books, once (" + has(book) + ", " + other[0].amount(book) + ", " + me(book) + ")");
            check(net.take(book, 25, false) == 25 && has(book) == 5 && me(book) == 5, "and one takes the other's through ME");
        });
        stage("a second bridge", 200, () -> {
            more[1] = (TileBridge) put(2, 3, BlockAdn.BRIDGE, null);
            more[1].set(15, -1);
        }, () -> since > 60, () -> {
            check(has(book) == 5 && me(book) == 5 && other[0].amount(book) == 5 && ((AeLink) more[1].link).describe()
                .getString("State")
                .startsWith("The bridge at"), "a second bridge between the same two stays idle: nothing counts twice (" + has(book) + ", " + me(book) + ")");
            world.setBlockToAir(bx, y, bz + 3);
            bridge = more[1];
        });
        stage("the first is broken", 200, () -> {}, () -> since > 60, () -> {
            check(has(book) == 5 && me(book) == 5 && has(emerald) == 5, "the first is broken: the second takes over (" + has(book) + ", " + me(book) + ", " + has(emerald) + ")");
            world.setBlockToAir(bx + 1, y, bz + 3);
            for (int i = 0; i < TileVault.SIZE; i++) ((TileVault) world.getTileEntity(bx + 11, y, bz)).inventory.setInventorySlotContents(i, null);
            world.setBlockToAir(bx + 11, y, bz);
            world.setBlockToAir(bx + 10, y, bz);
        });
        stage("power is lost", 200, () -> {
            net.insert(book, 3, false);
            world.setBlockToAir(bx, y, bz + 4);
        }, () -> since > 60, () -> {
            check(has(emerald) == 0 && has(book) >= 3 && has(book) == net.own(AdnKey.of(book)), "without power ME's things are not here (" + ((AeLink) bridge.link).describe()
                .getString("State") + ")");
            ae(0, 4, defs().blocks()
                .energyCellCreative()
                .maybeStack(1)
                .get());
        });
        stage("power is back", 200, () -> {}, () -> since > 100, () -> check(has(emerald) == 5 && me(book) == has(book), "and are back with it"));
        stage("its switches", 200, () -> bridge.set(TileBridge.OFFER | TileBridge.ORDER, 0), () -> {
            if (since == 40) {
                check(has(emerald) == 0 && me(book) == 0 && has(book) >= 3, "storage switched off both ways: each has its own only (" + has(emerald) + ", " + me(book) + ")");
                bridge.set(TileBridge.GIVE | TileBridge.USE, 7);
            }
            return since > 100;
        }, () -> {
            ICraftingGrid c = grid().getCache(ICraftingGrid.class);
            AdnNet.Entry e = net.entry(AdnKey.of(lapis));
            check(has(emerald) == 5 && me(book) == has(book) && (e == null || !e.made) && !c.getCraftingMultiPatterns()
                .containsKey(stack(AdnKey.of(nugget), 1)), "crafting switched off both ways: neither can order from the other");
            bridge.set(15, 0);
        });
        stage("a bridge broken in mid-job", 400, () -> {
            net.take(iron, 1000, false);
            net.take(nugget, 1000, false);
            net.insert(iron, 2000, false);
            net.insert(gold, 2000, false);
            slowMe = slowOurs = true;
        }, () -> {
            if (since == 60) {
                meOrder(nugget, 1000);
                Job.start(net, new Plan(net, AdnKey.of(lapis), 500), null);
            }
            if (since > 60 && since < 200) meDone();
            if (since == 200) {
                world.setBlockToAir(bx + 2, y, bz + 3);
                slowMe = slowOurs = false;
            }
            return since > 360;
        }, () -> {
            long i = net.own(AdnKey.of(iron)) + net.own(AdnKey.of(nugget)), m = 0;
            i += count(bx + 3, bz, iron, nugget);
            i += me(iron) + me(nugget);
            m = net.own(AdnKey.of(gold)) + net.own(AdnKey.of(lapis)) + me(gold) + me(lapis) + count(bx + 2, bz + 5, gold, lapis) + faces();
            for (Job j : net.jobs) for (Map.Entry<AdnKey, Long> h : j.hand.entrySet()) i += h.getKey()
                .equals(AdnKey.of(iron)) ? h.getValue() : 0;
            long cpu = inCpus(AdnKey.of(iron)), cpuGold = inCpus(AdnKey.of(gold));
            check(i + cpu == 2000 && m + cpuGold == 2000, String.format("nothing is lost and nothing made twice (%,d + %,d of 2,000 iron, %,d + %,d of 2,000 gold)", i, cpu, m, cpuGold));
        });
        go();
    }

    private long faces() {
        long n = 0;
        TileEntity t = world.getTileEntity(bx + 2, y, bz + 4);
        if (t instanceof IInventory) for (int i = 0; i < ((IInventory) t).getSizeInventory(); i++) {
            ItemStack s = ((IInventory) t).getStackInSlot(i);
            if (s != null && s.getItem() == gold.getItem()) n += s.stackSize;
        }
        return n;
    }

    private long inCpus(AdnKey k) {
        long n = 0;
        for (appeng.api.networking.crafting.ICraftingCPU c : ((ICraftingGrid) grid().getCache(ICraftingGrid.class)).getCpus()) {
            Object inv = ((appeng.me.cluster.implementations.CraftingCPUCluster) c).getInventory();
            IAEStack s = ((appeng.api.storage.IMEInventory) inv).extractItems(stack(k, Long.MAX_VALUE / 4), Actionable.SIMULATE, SRC);
            if (s != null) n += s.getStackSize();
        }
        return n;
    }

    private long count(int x, int z, ItemStack... what) {
        long n = 0;
        TileEntity t = world.getTileEntity(x, y, z);
        if (t instanceof IInventory) for (int i = 0; i < ((IInventory) t).getSizeInventory(); i++) {
            ItemStack s = ((IInventory) t).getStackInSlot(i);
            if (s != null) for (ItemStack w : what) if (s.getItem() == w.getItem()) n += s.stackSize;
        }
        return n;
    }

    // ---- over a restart ----------------------------------------------------------------------------------------------------

    /** Jobs both ways stand half done when the world is saved. */
    public void save() {
        begin();
        stays = true;
        // Valier Loot takes a filled chest where no player ever was for a generated one, and locks away what is in it
        world.getChunkFromBlockCoords(bx, bz).inhabitedTime = 1_000_000;
        stage("jobs under way both ways", 400, () -> {
            clear();
            ours();
            me();
            slowMe = slowOurs = true;
        }, () -> {
            if (since == 60) {
                bridge = (TileBridge) put(0, 3, BlockAdn.BRIDGE, null);
                bridge.set(15, 3);
                net.insert(iron, 1000, false);
                net.insert(gold, 1000, false);
                mePut(AdnKey.of(emerald), 640);
                net.keep(AdnKey.of(emerald), 600);
            }
            if (since == 120) {
                meOrder(nugget, 200);
                Job.start(net, new Plan(net, AdnKey.of(lapis), 200), null);
            }
            return since > 120 && (meDone() || since > 200);
        }, () -> {
            check(net.jobs.size() == 2 && cpus() == 2, "two jobs are under way: " + jobs());
            slowMe = slowOurs = false;
        });
        go();
    }

    public void load() {
        begin();
        net = null;
        for (AdnNet n : AdnNets.all()) if (n.scope.equals("p:" + OWNER)) net = n;
        if (net == null) {
            check(false, "the network is there");
            SelfTest.summary();
            return;
        }
        check(net.bridges.size() == 1 && net.awaits() && net.jobs.size() == 2 && net.levels.size() == 1, "after a real restart: " + net.jobs.size() + " jobs, and it waits for its bridge");
        stage("it goes on", 1500, () -> {
            loom = (TileLoom) world.getTileEntity(bx, y, bz);
            hall = (TileEnvoy) world.getTileEntity(bx + 2, y, bz);
            bridge = (TileBridge) world.getTileEntity(bx, y, bz + 3);
        }, () -> since > 200 && quiet(), () -> {
            check(has(nugget) == 200 && has(iron) == 800, String.format("ME's order from the Envoy is done: 200 nuggets, 800 iron left (%,d, %,d)", has(nugget), has(iron)));
            check(has(lapis) == 200 && has(gold) == 800, String.format("and ours from ME: 200 lapis, 800 gold left (%,d, %,d)", has(lapis), has(gold)));
            check(has(emerald) == 640 && net.levels.get(AdnKey.of(emerald))
                .state()
                .equals("enough") && bridge.priority == 3, "ME's 640 emeralds are here, and none were made for the 600 kept");
            for (AdnKey k : net.levels.keySet()
                .toArray(new AdnKey[0])) net.keep(k, 0);
        });
        go();
    }

    // ---- what it costs -----------------------------------------------------------------------------------------------------

    public void perf() {
        begin();
        List<ItemStack> kinds = AdnPerfTest.kinds(5000);
        java.lang.reflect.Method update;
        try {
            update = Class.forName("appeng.me.Grid")
                .getMethod("update");
            update.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        double[] was = new double[6];
        stage("without a bridge", 400, () -> {
            clear();
            ours();
            me();
            vault.inventory.setInventorySlotContents(0, new ItemStack(ModBlocks.folio, 1, 8));
        }, () -> {
            if (since == 60) {
                IInventory drive = (IInventory) world.getTileEntity(bx + 1, y, bz + 4);
                for (int i = 0; i < drive.getSizeInventory(); i++) drive.setInventorySlotContents(i, defs().items()
                    .cell16384k()
                    .maybeStack(1)
                    .get());
                for (int i = 0; i < 2500; i++) net.insert(kinds.get(2500 + i), 1000, false);
            }
            if (since == 80) for (int i = 0; i < 600; i++) mePut(AdnKey.of(kinds.get(i)), 1000);
            return since > 200;
        }, () -> {
            was[0] = idle();
            was[1] = tick(update);
            was[2] = moves(kinds);
            was[3] = meMoves(kinds, update);
            was[4] = me(kinds.get(3));
            bridge = (TileBridge) put(0, 3, BlockAdn.BRIDGE, null);
        });
        stage("with one", 400, () -> AeLink.spent = 0, () -> since > 200, () -> {
            int away = 0;
            for (AdnNet.Entry e : net.entries) if (e.away > 0) away++;
            check(away > 500 && me(kinds.get(3000)) == 1000, away + " kinds from ME are counted here, 2,500 of ours there; read in " + AeLink.spent / 1000 + " microseconds in all");
            double idle = idle(), tick = tick(update), moves = moves(kinds), me = meMoves(kinds, update);
            SelfTest.log(String.format("adnlink: idle tick ours %.0f ns (%.0f without a bridge), ME's %.0f ns (%.0f)", idle, was[0], tick, was[1]));
            SelfTest.log(String.format("adnlink: a stack in and out here %.0f ns (%.0f), in ME with its ticks %.0f ns (%.0f)", moves, was[2], me, was[3]));
            check(idle < was[0] + 60, String.format("joined and idle it costs nothing here: %.0f ns a tick, %.0f without", idle, was[0]));
            check(tick < was[1] * 1.3 + 300, String.format("nor in ME: %.0f ns a tick, %.0f without", tick, was[1]));
            check(moves < was[2] * 1.6 + 150, String.format("a stack in and out here: %.0f ns, %.0f without", moves, was[2]));
            check(me < was[3] * 1.6 + 1000, String.format("and in ME: %.0f ns, %.0f without", me, was[3]));
            // A busy ME network: 200 kinds change every tick
            AeLink.spent = 0;
            long t0 = System.nanoTime(), worst = 0, ours = 0;
            for (int i = 0; i < 2000; i++) {
                for (int k = 0; k < 200; k++) mePut(AdnKey.of(kinds.get(k)), 1);
                long t = System.nanoTime();
                NETS.onServerTick(TICK);
                t = System.nanoTime() - t;
                ours += t;
                worst = Math.max(worst, t);
            }
            SelfTest.log(String.format("adnlink: busy, %.0f ns a tick for reading, %.0f in all, longest %.2f ms", AeLink.spent / 2000.0, ours / 2000.0, worst / 1e6));
            check(AeLink.spent / 2000.0 < 60_000 && worst < 5_000_000, String.format("200 kinds changing in ME every tick: %.1f microseconds a tick to follow them, the longest tick %.2f ms", AeLink.spent / 2e6, worst / 1e6));
            for (int i = 0; i < 200; i++) NETS.onServerTick(TICK);
            check(net.amount(kinds.get(5)) == me(kinds.get(5)), "and in the end the amounts are right (" + net.amount(kinds.get(5)) + ")");
        });
        go();
    }

    private double idle() throws Exception {
        for (int i = 0; i < 400; i++) NETS.onServerTick(TICK);
        return AdnPerfTest.time(5000, () -> {
            for (int i = 0; i < 5000; i++) NETS.onServerTick(TICK);
        });
    }

    private double tick(java.lang.reflect.Method update) throws Exception {
        IGrid g = grid();
        for (int i = 0; i < 100; i++) update.invoke(g);
        return AdnPerfTest.time(500, () -> {
            for (int i = 0; i < 500; i++) update.invoke(g);
        });
    }

    private double moves(List<ItemStack> kinds) throws Exception {
        return AdnPerfTest.time(20_000, () -> {
            for (int i = 0; i < 20_000; i++) {
                ItemStack s = kinds.get(2500 + i % 2000);
                net.insert(s, 64, false);
                net.take(s, 64, false);
                if (i % 100 == 0) NETS.onServerTick(TICK);
            }
        });
    }

    private double meMoves(List<ItemStack> kinds, java.lang.reflect.Method update) throws Exception {
        IGrid g = grid();
        return AdnPerfTest.time(4000, () -> {
            for (int i = 0; i < 4000; i++) {
                AdnKey k = AdnKey.of(kinds.get(i % 500));
                mePut(k, 64);
                meTake(k, 64);
                if (i % 100 == 0) {
                    update.invoke(g);
                    NETS.onServerTick(TICK);
                }
            }
        });
    }

    // ---- away with it ------------------------------------------------------------------------------------------------------

    private void clear() {
        for (int x = bx - 3; x < bx + 16; x++) for (int z = bz - 1; z < bz + 8; z++) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileVault) for (int i = 0; i < TileVault.SIZE; i++) ((TileVault) te).inventory.setInventorySlotContents(i, null);
            else if (te instanceof IInventory) for (int i = 0; i < ((IInventory) te).getSizeInventory(); i++) ((IInventory) te).setInventorySlotContents(i, null);
            if (!world.isAirBlock(x, y, z)) world.setBlock(x, y, z, Blocks.air, 0, 2);
        }
    }

    private void finish() {
        if (!stays) try {
            if (net != null) {
                for (Job j : net.jobs.toArray(new Job[0])) j.cancel();
                AdnTankSelfTest.emptyAll(net);
            }
            clear();
        } catch (Throwable t) {
            ValierTweaks.LOG.error("adnlink clean-up", t);
        }
        SelfTest.summary();
    }
}
