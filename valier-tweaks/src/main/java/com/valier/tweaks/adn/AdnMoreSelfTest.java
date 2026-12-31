package com.valier.tweaks.adn;

import static com.valier.tweaks.adn.AdnCraftSelfTest.message;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.machine.AdnBench;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code valiertweaks selftest adnmore} (2.25.0): the Far Glass and a folio looked into from the hand, priorities, sealed
 * folios, the Sentinel's modes and signals, the Gate's four works, other things of the same ore, and Thaumcraft: essentia
 * into machines, the arcane worktable, infusions, and an altar that draws from the network.
 */
public final class AdnMoreSelfTest {

    static final UUID OWNER = AdnCraftSelfTest.OWNER;
    private final WorldServer world = DimensionManager.getWorld(0);
    private final int bx = (SelfTest.CX + 74) << 4, bz = (SelfTest.CZ + 30) << 4;
    private int y, ticks, stage, since;
    private FakePlayer player;
    private TileLoom loom;
    private TileVault vault;
    private AdnNet net;
    private final List<AdnCraftSelfTest.Stage> stages = new ArrayList<>();
    private final List<TileEntity> powered = new ArrayList<>();

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    private static ItemStack st(Block b, int n) {
        return new ItemStack(b, n);
    }

    private long has(ItemStack s) {
        return net.amount(s);
    }

    private TileAdn adn(int x, int yy, int z, int kind, int facing) {
        TileAdn t = AdnCraftSelfTest.adn(world, x, yy, z, kind);
        t.facing = facing;
        AdnNets.join(t);
        return t;
    }

    private void stage(String name, int most, AdnCraftSelfTest.Step go, AdnCraftSelfTest.Ready ready, AdnCraftSelfTest.Step check) {
        stages.add(new AdnCraftSelfTest.Stage(name, most, go, ready, check));
    }

    public void start() {
        keep();
        y = world.getHeightValue(bx + 8, bz + 8) + 6;
        player = new FakePlayer(world, new GameProfile(OWNER, "EnvoyTester"));
        player.setPosition(bx + 8.5, y, bz + 8.5);
        try {
            vault = (TileVault) AdnCraftSelfTest.adn(world, bx, y, bz, BlockAdn.VAULT);
            loom = (TileLoom) AdnCraftSelfTest.adn(world, bx + 1, y, bz, BlockAdn.LOOM);
            vault.inventory.setInventorySlotContents(0, AdnSelfTest.folio(4));
            net = loom.net();
            hand();
            folio();
            ranks();
            seals();
            ores();
            sentinel();
            gate();
            cost();
            if (Loader.isModLoaded("Thaumcraft")) new Magic().stages();
            else SelfTest.log("NOTE no Thaumcraft: essentia not tested");
        } catch (Throwable t) {
            ValierTweaks.LOG.error("adnmore self-test", t);
            check(false, "it ran: " + t);
            finish();
            return;
        }
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    private void keep() {
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 3, (bz >> 4) + 3);
    }

    @SubscribeEvent(priority = cpw.mods.fml.common.eventhandler.EventPriority.LOWEST)
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        keep();
        for (TileEntity t : powered) AdnBench.feed(t);
        if (++ticks < 20) return;
        if (stage >= stages.size()) {
            FMLCommonHandler.instance()
                .bus()
                .unregister(this);
            finish();
            return;
        }
        AdnCraftSelfTest.Stage s = stages.get(stage);
        try {
            if (since == 0) s.go.run();
            since++;
            boolean yet = s.ready.yet();
            if (!yet && since < s.most) return;
            if (!yet) {
                StringBuilder b = new StringBuilder();
                for (Job j : net.jobs) b.append(j.done).append(" of ").append(j.count).append(' ').append(j.what.title()).append(" (").append(j.why()).append(") ");
                SelfTest.log("adnmore: " + s.name + " not ready after " + since + " ticks " + b);
            } else SelfTest.log("adnmore: " + s.name + " took " + since + " ticks");
            s.check.run();
        } catch (Throwable t) {
            ValierTweaks.LOG.error("adnmore self-test: " + s.name, t);
            check(false, s.name + ": " + t);
        }
        for (Job j : net.jobs.toArray(new Job[0])) j.cancel();
        stage++;
        since = 0;
    }

    // ---- from the hand -----------------------------------------------------------------------------------------------------------

    private void hand() {
        net.insert(st(Blocks.stone, 1), 1000, false);
        ItemStack glass = new ItemStack(ModBlocks.farGlass);
        player.inventory.mainInventory[2] = glass;
        player.inventory.currentItem = 2;
        GlassMenu m = GlassMenu.open(player, 2);
        check(m != null && m.tile.network() == net && m.canInteractWith(player), "a Far Glass opens its holder's network from the hand");
        int id = net.entry(st(Blocks.stone, 1)).id;
        m.apply(player, GlassMenu.TAKE, id, 0, null, null);
        ItemStack got = ItemStack.copyItemStack(player.inventory.getItemStack());
        m.apply(player, GlassMenu.PUT, 0, 0, null, null);
        check(got != null && got.stackSize == 64 && has(st(Blocks.stone, 1)) == 1000 && player.inventory.getItemStack() == null, "a stack taken and put back through it");
        ((Slot) m.inventorySlots.get(GlassMenu.MATRIX)).putStack(st(Blocks.stone, 3));
        m.detectAndSendChanges();
        m.onContainerClosed(player);
        ItemStack now = player.inventory.mainInventory[2], read = ItemStack.loadItemStackFromNBT(now.writeToNBT(new NBTTagCompound()));
        player.inventory.mainInventory[2] = read;
        GlassMenu again = GlassMenu.open(player, 2);
        ItemStack in = ((Slot) again.inventorySlots.get(GlassMenu.MATRIX)).getStack();
        boolean kept = in != null && in.stackSize == 3;
        again.apply(player, GlassMenu.CLEAR, 0, 0, null, null);
        boolean gone = ((Slot) again.inventorySlots.get(GlassMenu.MATRIX)).getStack() == null && !player.inventory.mainInventory[2].getTagCompound()
            .hasKey("Matrix");
        check(kept && gone && has(st(Blocks.stone, 1)) == 1003, "what lies in its crafting grid is saved with it, and goes into the network once");
        ItemStack locked = again.slotClick(GlassMenu.INV + 27 + 2, 0, 0, player), swapped = again.slotClick(GlassMenu.INV, 2, 2, player);
        check(locked == null && swapped == null && player.inventory.mainInventory[2] == read && player.inventory.getItemStack() == null, "it can't be moved while it is open");
        player.inventory.mainInventory[2] = null;
        check(!again.canInteractWith(player), "gone from the hand, its menu closes");
        again.onContainerClosed(player);
        FakePlayer other = new FakePlayer(world, new GameProfile(UUID.fromString("00000000-0000-4000-8000-00000000ad99"), "Stranger"));
        other.inventory.mainInventory[0] = new ItemStack(ModBlocks.farGlass);
        GlassMenu theirs = GlassMenu.open(other, 0);
        check(theirs != null && theirs.tile.network() != net, "in a stranger's hand it shows their own team's network, not ours");
        theirs.onContainerClosed(other);
        net.take(st(Blocks.stone, 1), 5000, false);
    }

    private void folio() {
        player.inventory.mainInventory[2] = AdnSelfTest.folio(1);
        GlassMenu m = GlassMenu.open(player, 2);
        AdnNet n = m.tile.network();
        player.inventory.setItemStack(st(Blocks.dirt, 64));
        m.apply(player, GlassMenu.PUT, 0, 0, null, null);
        check(n != null && n != net && n.on() && n.amount(st(Blocks.dirt, 1)) == 64, "a folio opened in the hand takes a stack by itself, without a network");
        ItemStack s = player.inventory.mainInventory[2];
        UUID id = ItemFolio.id(s, false);
        ItemStack copy = s.copy();
        vault.inventory.setInventorySlotContents(1, copy);
        check(has(st(Blocks.dirt, 1)) == 64 && n.amount(st(Blocks.dirt, 1)) == 0 && !m.canInteractWith(player), "a copy of it put into a Vault takes it over: the hand's menu closes, and its 64 are there once");
        vault.inventory.setInventorySlotContents(1, null);
        m.onContainerClosed(player);
        s = player.inventory.mainInventory[2];
        player.inventory.mainInventory[2] = null;
        vault.inventory.setInventorySlotContents(1, s);
        check(id != null && has(st(Blocks.dirt, 1)) == 64 && GlassMenu.open(player, 2) == null, "closed and put into a Vault, its 64 are in the network");
        player.inventory.mainInventory[3] = s.copy();
        check(GlassMenu.open(player, 3) == null, "and it doesn't open in the hand while a Vault has it");
        player.inventory.mainInventory[3] = null;
        net.take(st(Blocks.dirt, 1), 64, false);
        vault.inventory.setInventorySlotContents(1, null);
    }

    // ---- priorities and seals --------------------------------------------------------------------------------------------------------

    private TileVault second;

    private static long in(Folio f, ItemStack s) {
        Folio.Cell c = f.cells.get(AdnKey.of(s));
        return c == null ? -1 : c.count;
    }

    private void ranks() {
        second = (TileVault) adn(bx + 2, y, bz, BlockAdn.VAULT, 3);
        second.inventory.setInventorySlotContents(0, AdnSelfTest.folio(0));
        ItemStack a = st(Blocks.cobblestone, 1), b = st(Blocks.sand, 1);
        net.insert(a, 100, false);
        boolean plain = in(vault.folio(0), a) + Math.max(0, in(second.folio(0), a)) == 100;
        AdnNet.Place at = AdnNets.place(second);
        net.priority(at, 10);
        long most = FolioTier.items(0);
        net.insert(b, most + 500, false);
        check(plain && in(second.folio(0), b) == most && in(vault.folio(0), b) == 500, "a Vault with priority 10 fills first (" + in(second.folio(0), b) + "), the rest goes to the next (" + in(vault.folio(0), b) + ")");
        net.take(b, 600, false);
        check(in(vault.folio(0), b) <= 0 && in(second.folio(0), b) == most - 100, "taken from the lowest first: the last " + in(second.folio(0), b) + " are in the preferred one");
        net.priority(at, -10);
        net.take(b, Long.MAX_VALUE, false);
        net.insert(b, 200, false);
        check(in(vault.folio(0), b) == 200 && in(second.folio(0), b) <= 0, "with priority -10 it fills last");
        net.take(b, 200, false);
        net.take(a, 100, false);
    }

    private void seals() {
        ItemStack a = st(Blocks.gravel, 1), b = st(Blocks.clay, 1);
        net.priority(AdnNets.place(second), 10);
        net.insert(a, 50, false);
        Folio f = second.folio(0);
        net.seal(f, true);
        net.insert(b, 70, false);
        boolean closed = in(f, b) < 0 && in(vault.folio(0), b) == 70;
        net.take(a, 50, false);
        boolean empty = in(f, a) == 0 && net.amount(a) == 0 && net.kinds() == 1;
        net.insert(a, 30, false);
        check(closed && empty && in(f, a) == 30, "a sealed folio takes only its own kinds, and keeps the place of one that ran out");
        net.take(a, 30, false);
        ItemStack s = second.slots[0];
        second.inventory.setInventorySlotContents(0, null);
        second.inventory.setInventorySlotContents(0, s);
        f = second.folio(0);
        net.insert(a, 5, false);
        check(f.sealed && in(f, a) == 5, "out of the Vault and back in, it still does");
        net.take(a, 5, false);
        net.seal(f, false);
        check(in(f, a) < 0 && net.kinds() == 1, "opened again, the empty place is gone");
        net.take(b, 70, false);
        second.inventory.setInventorySlotContents(0, null);
    }

    // ---- one ore for another ---------------------------------------------------------------------------------------------------------

    private TileEnvoy envoy;

    private void ores() {
        envoy = (TileEnvoy) adn(bx + 4, y, bz, BlockAdn.ENVOY, 3);
        EnvoyMenu m = new EnvoyMenu(envoy, player, world, bx + 4, y, bz);
        List<Object> any = new ArrayList<>(); // as NEI shows them: the first sixteen
        for (int i = 0; i < 6; i++) any.add(new ItemStack(Blocks.planks, 1, i));
        for (ItemStack s : OreDictionary.getOres("plankWood")) if (any.size() < AdnMessage.Write.EACH && s.getItem() != any.stream()
            .map(o -> ((ItemStack) o).getItem())
            .findFirst()
            .get() && s.getItemDamage() != Short.MAX_VALUE) any.add(s);
        Object[] planks = any.toArray();
        ItemStack oak = new ItemStack(Blocks.planks, 1, 0), birch = new ItemStack(Blocks.planks, 1, 2), spruce = new ItemStack(Blocks.planks, 1, 1);
        Object[][] in = new Object[9][];
        for (int i = 0; i < 4; i++) in[i / 2 * 3 + i % 2] = planks;
        net.insert(oak, 40, false);
        // The pack's own tables want tools: one of our own for the time of the test
        IRecipe own = new ShapedOreRecipe(new ItemStack(Items.painting), "PP", "PP", 'P', "plankWood");
        @SuppressWarnings("unchecked")
        List<IRecipe> known = CraftingManager.getInstance()
            .getRecipeList();
        known.add(0, own);
        Rite r = m.rite(message(true, in, null, null, null));
        String said = envoy.add(r);
        Rite read = r == null ? null : Rite.read(r.any(true)
            .write());
        check(r != null && said == null && r.ores != null && "plankWood".equals(r.ores[0]) && r.in[0].equals(AdnKey.of(oak)) && read.any && read.equals(r) && "plankWood".equals(read.ores[0]),
            "a table of four planks learnt from NEI: of oak, and it knows any plank would do (" + (r == null || r.ores == null ? "-" : r.ores[0]) + "); read again it is the same");
        if (r == null) return;
        net.insert(birch, 10, false);
        net.insert(spruce, 6, false);
        AdnKey table = r.makes();
        boolean no = new Plan(net, table, 11).possible();
        String to = envoy.any(0);
        Plan p = new Plan(net, table, 13), much = new Plan(net, table, 14);
        check(!no && envoy.rites.get(0).any && to != null && p.possible() && !much.possible(), "40 oak make 10; told to take others too, 10 birch and 6 spruce make 3 more, and not a 14th");
        stage("tables of mixed planks", 200, () -> {
            Job j = Job.start(net, p, null);
            NBTTagCompound t = j.write();
            Job k = Job.read(t);
            check(k.tasks.size() == j.tasks.size() && k.write()
                .toString()
                .equals(t.toString()), "a job with other planks saved and read is the same (" + j.tasks.size() + " tasks)");
        }, () -> net.jobs.isEmpty(), () -> {
            check(net.amount(table) == 13 && has(oak) == 0 && has(birch) == 2 && has(spruce) == 2, "13 made: 40 oak, 8 birch and 4 spruce gone (" + net.amount(table) + ", left " + has(oak) + ", " + has(birch) + ", " + has(spruce) + ")");
            envoy.any(0);
            check(!envoy.rites.get(0).any && !new Plan(net, table, 14).possible(), "and only oak again when told so");
            envoy.remove(0);
            known.remove(own);
            AdnTankSelfTest.emptyAll(net);
        });
    }

    // ---- the Sentinel ----------------------------------------------------------------------------------------------------------------

    private TileSentinel eye, far;

    private int power(TileAdn t) {
        return world.isBlockIndirectlyGettingPowered(t.xCoord, t.yCoord - 1, t.zCoord) ? 15 : 0; // as a lamp under it is
    }

    private void sentinel() {
        ItemStack coal = new ItemStack(Items.coal);
        stage("a Sentinel", 30, () -> {
            eye = (TileSentinel) adn(bx + 8, y, bz, BlockAdn.SENTINEL, 3);
            far = (TileSentinel) adn(bx + 12, y, bz, BlockAdn.SENTINEL, 3);
            eye.pick(AdnKey.of(coal));
            eye.level(100);
            net.insert(coal, 99, false);
        }, () -> since > 10, () -> {
            check(power(eye) == 0 && eye.comparator() == 14, "99 of 100 coal: no signal, a comparator reads 14 (" + eye.comparator() + ")");
        });
        stage("it gives a signal", 30, () -> net.insert(coal, 1, false), () -> power(eye) == 15, () -> check(power(eye) == 15 && eye.comparator() == 15 && since <= 6, "with the 100th it gives a signal, " + since + " ticks later"));
        stage("fewer than", 30, () -> eye.mode(TileSentinel.BELOW), () -> since > 6, () -> check(power(eye) == 0, "set to fewer than 100, none"));
        stage("fewer than, taken", 30, () -> net.take(coal, 1, false), () -> power(eye) == 15, () -> check(power(eye) == 15, "until one is taken"));
        long[] looked = new long[1];
        stage("quiet", 400, () -> {}, () -> since > 300, () -> {
            looked[0] = AdnNets.now();
            check(eye.rate == 0 && AdnNets.waiting(eye) == Long.MAX_VALUE, "while nothing moves it isn't called at all");
        });
        stage("signals by name", 40, () -> {
            eye.mode(TileSentinel.SEND);
            eye.signal("alarm");
            far.mode(TileSentinel.HEAR);
            far.signal("alarm");
            world.setBlock(bx + 8, y, bz + 1, Blocks.redstone_block);
        }, () -> power(far) == 15, () -> check(power(far) == 15 && power(eye) == 0, "a signal named alarm goes from one Sentinel to another through the network"));
        stage("the signal ends", 40, () -> world.setBlockToAir(bx + 8, y, bz + 1), () -> power(far) == 0, () -> check(power(far) == 0 && net.signals.isEmpty(), "and ends there when it ends here"));
        stage("the sender is broken", 60, () -> {
            world.setBlock(bx + 8, y, bz + 1, Blocks.redstone_block);
        }, () -> since > 10 && power(far) == 15 || since > 40, () -> {
            boolean on = power(far) == 15;
            world.setBlockToAir(bx + 8, y, bz);
            check(on && net.signals.isEmpty(), "a Sentinel that is broken takes its signal with it");
            world.setBlockToAir(bx + 8, y, bz + 1);
        });
        ItemStack log = new ItemStack(Blocks.log), plank = new ItemStack(Blocks.planks, 4);
        stage("an order by redstone", 100, () -> {
            check(power(far) == 0 || net.signals.isEmpty(), "nobody sends alarm any more");
            Object[][] in = new Object[9][];
            in[0] = new Object[] { log };
            envoy.add(new EnvoyMenu(envoy, player, world, bx + 4, y, bz).rite(message(true, in, null, null, null)));
            net.insert(log, 64, false);
            far.mode(TileSentinel.ORDER);
            far.pick(AdnKey.of(plank));
            far.level(16);
            world.setBlock(bx + 12, y, bz + 1, Blocks.redstone_block);
        }, () -> since > 5 && net.jobs.isEmpty() && has(plank) >= 16, () -> {
            check(has(plank) == 16 && has(log) < 64, "in order mode, a redstone signal has 16 planks made, once (" + has(plank) + ", " + has(log) + " logs left) " + far.why);
            world.setBlockToAir(bx + 12, y, bz + 1);
        });
        stage("a player at the front", 20, () -> {}, () -> since > 2, () -> {
            player.inventory.clearInventory(null, -1);
            long had = has(plank);
            far.take(player, false);
            ItemStack got = player.inventory.mainInventory[0];
            boolean one = got != null && AdnKey.of(got)
                .equals(AdnKey.of(plank)) && got.stackSize == Math.min(64, had) && has(plank) == had - got.stackSize;
            player.inventory.currentItem = 0;
            boolean put = got != null && far.put(player, got) && has(plank) == had && player.inventory.mainInventory[0] == null;
            check(one && put, "a click on its front takes a stack of what it shows, a right-click with that puts it back");
            NBTTagCompound t = new NBTTagCompound(), u = new NBTTagCompound();
            far.writeToNBT(t);
            TileSentinel c = new TileSentinel();
            c.readFromNBT(t);
            c.writeToNBT(u);
            check(t.equals(u), "a Sentinel saved and read is the same");
            AdnTankSelfTest.emptyAll(net);
        });
    }

    // ---- the Gate --------------------------------------------------------------------------------------------------------------------

    private TileGate gate;

    private List<EntityItem> lying() {
        List<EntityItem> l = new ArrayList<>();
        for (Object o : world.getEntitiesWithinAABB(EntityItem.class, AxisAlignedBB.getBoundingBox(bx + 5, y - 6, bz + 5, bx + 12, y + 5, bz + 14))) if (!((EntityItem) o).isDead) l.add((EntityItem) o);
        return l;
    }

    private void gate() {
        ItemStack stone = st(Blocks.cobblestone, 1), chest = st(Blocks.chest, 1);
        int x = bx + 8, z = bz + 8; // before it, to the south
        stage("a Gate breaks", 60, () -> {
            gate = (TileGate) adn(x, y, z - 1, BlockAdn.GATE, 3);
            for (int i = -2; i <= 2; i++) for (int k = -1; k <= 4; k++) world.setBlock(x + i, y - 1, z + k, Blocks.stone);
            gate.set(TileGate.BREAK, 0, false);
            world.setBlock(x, y, z, Blocks.stone);
        }, () -> has(stone) == 1, () -> check(has(stone) == 1 && world.isAirBlock(x, y, z) && since <= 6, "it breaks a stone set before it within " + since + " ticks, and the cobblestone is in the network"));
        stage("what it leaves", 60, () -> {
            world.setBlock(x, y, z, Blocks.chest);
        }, () -> since > 20, () -> {
            check(world.getBlock(x, y, z) == Blocks.chest && !gate.why.isEmpty(), "it leaves a chest alone and says why: " + gate.why);
            gate.filter(0, stone);
            gate.set(TileGate.BREAK, 0, true);
            world.setBlock(x, y, z, Blocks.stone);
        });
        stage("its filter", 60, () -> {}, () -> since > 20, () -> {
            check(world.getBlock(x, y, z) == Blocks.stone, "told all but cobblestone, it leaves the stone");
            gate.set(TileGate.BREAK, 0, false);
        });
        stage("its filter, turned", 60, () -> {}, () -> world.isAirBlock(x, y, z), () -> {
            check(world.isAirBlock(x, y, z) && has(stone) == 2, "told only cobblestone, it breaks it");
            gate.filter(0, null);
            world.setBlock(x, y, z, Blocks.water);
        });
        stage("a spring", 60, () -> {}, () -> net.amount(new FluidStack(FluidRegistry.WATER, 1)) >= 1000, () -> {
            check(net.amount(new FluidStack(FluidRegistry.WATER, 1)) == 1000, "it pumps a water source");
            gate.set(TileGate.PICK, TileGate.WITH, false);
            for (int i = 0; i < 3; i++) {
                EntityItem e = new EntityItem(world, x + .5, y + .3, z + 1.5, new ItemStack(Items.bone, 20));
                e.motionX = e.motionY = e.motionZ = 0;
                world.spawnEntityInWorld(e);
            }
        });
        ItemStack bone = new ItemStack(Items.bone);
        stage("only with a signal", 60, () -> {}, () -> since > 40, () -> {
            check(has(bone) == 0, "set to work with a signal only, it picks nothing up without one");
            world.setBlock(x + 1, y, z - 1, Blocks.redstone_block);
        });
        stage("it picks up", 60, () -> {}, () -> has(bone) == 60, () -> {
            check(has(bone) == 60 && lying().isEmpty(), "with one, all 60 bones lying there are in the network (" + has(bone) + ")");
            world.setBlockToAir(x + 1, y, z - 1);
            gate.set(TileGate.PLACE, 0, false);
            gate.filter(0, stone);
        });
        stage("it places", 60, () -> {}, () -> world.getBlock(x, y, z) == Blocks.cobblestone, () -> {
            check(world.getBlock(x, y, z) == Blocks.cobblestone && has(stone) == 1, "it sets a cobblestone of the network before it");
            gate.set(TileGate.DROP, 0, false);
            world.setBlockToAir(x, y, z);
        });
        stage("it drops", 60, () -> {
            gate.set(TileGate.DROP, 0, false);
            gate.filter(0, bone);
        }, () -> has(bone) == 0, () -> {
            int n = 0;
            for (EntityItem e : lying()) if (e.getEntityItem()
                .getItem() == Items.bone) n += e.getEntityItem().stackSize;
            check(has(bone) == 0 && n == 60, "it drops its 60 bones there (" + n + ")");
            for (EntityItem e : lying()) e.setDead();
            NBTTagCompound t = new NBTTagCompound(), u = new NBTTagCompound();
            gate.writeToNBT(t);
            TileGate c = new TileGate();
            c.readFromNBT(t);
            c.writeToNBT(u);
            check(t.equals(u), "a Gate saved and read is the same");
        });
        if (Loader.isModLoaded("serverutilities")) stage("someone else's land", 260, () -> {
            Su.claim(world, x, z, true);
            gate.filter(0, null);
            gate.set(TileGate.BREAK, 0, false);
            world.setBlock(x, y, z, Blocks.stone);
        }, () -> since > 60, () -> {
            boolean left = world.getBlock(x, y, z) == Blocks.stone;
            String why = gate.why;
            Su.claim(world, x, z, false);
            check(left && !why.isEmpty(), "in a chunk another team claimed it breaks nothing: " + why);
            gate.moved();
        });
        stage("its own again", 60, () -> {}, () -> world.isAirBlock(x, y, z), () -> {
            check(world.isAirBlock(x, y, z), "and goes on once the claim is gone");
            world.setBlockToAir(x, y, z - 1);
            AdnTankSelfTest.emptyAll(net);
        });
    }

    /** A hundred Sentinels and a hundred Gates: with nothing to do, and with the amount they watch moving every tick. */
    private void cost() {
        List<TileAdn> all = new ArrayList<>();
        ItemStack coal = new ItemStack(Items.coal);
        long[] took = new long[2];
        stage("a hundred of each, idle", 500, () -> {
            for (int i = 0; i < 100; i++) {
                TileSentinel s = (TileSentinel) adn(bx + i % 10, y + 5, bz + 6 + i / 10, BlockAdn.SENTINEL, 3);
                s.pick(AdnKey.of(coal));
                s.level(1000);
                all.add(s);
                TileGate g = (TileGate) adn(bx + 12 + i % 10, y + 5, bz + 6 + i / 10, BlockAdn.GATE, 3);
                g.set(TileGate.PICK, 0, false);
                all.add(g);
            }
        }, () -> {
            if (since > 200) took[0] += AdnNets.lastTickNanos;
            return since >= 400;
        }, () -> {});
        stage("a hundred of each, coal coming in", 500, () -> {}, () -> {
            net.insert(coal, 1, false);
            if (since > 100) took[1] += AdnNets.lastTickNanos;
            return since >= 300;
        }, () -> {
            SelfTest.log(String.format("adnmore: 100 Sentinels and 100 Gates picking up take %.1f microseconds a tick with nothing to do, %.1f with their coal moving every tick", took[0] / 200e3, took[1] / 200e3));
            check(took[0] / 200e3 < 30 && took[1] / 200e3 < 60, "100 Sentinels and 100 Gates cost little");
            boolean lit = true;
            for (TileAdn t : all) if (t instanceof TileSentinel) lit &= ((TileSentinel) t).amount >= 270;
            check(lit, "and every Sentinel shows the amount, a second late at most");
            for (TileAdn t : all) world.setBlockToAir(t.xCoord, t.yCoord, t.zCoord);
            check(net.sentinels.stream()
                .noneMatch(all::contains), "taken away, none is left in the network");
            AdnTankSelfTest.emptyAll(net);
        });
    }

    private static final class Su {

        static void claim(WorldServer w, int x, int z, boolean on) {
            serverutils.lib.data.ForgeTeam team = serverutils.lib.data.Universe.get()
                .getTeam("vtweaksore");
            if (team == null || !team.isValid()) MinecraftServer.getServer()
                .getCommandManager()
                .executeCommand(MinecraftServer.getServer(), "team create_server_team vtweaksore");
            team = serverutils.lib.data.Universe.get()
                .getTeam("vtweaksore");
            serverutils.lib.math.ChunkDimPos p = new serverutils.lib.math.ChunkDimPos(x >> 4, z >> 4, w.provider.dimensionId);
            if (on) serverutils.data.ClaimedChunks.instance.addChunk(new serverutils.data.ClaimedChunk(p, serverutils.data.ServerUtilitiesTeamData.get(team)));
            else serverutils.data.ClaimedChunks.instance.removeChunk(p);
            serverutils.data.ClaimedChunks.instance.processQueue();
        }
    }

    // ---- Thaumcraft ----------------------------------------------------------------------------------------------------------------

    private final class Magic {

        static final String WHO = "EnvoyTester";
        thaumcraft.api.crafting.InfusionRecipe infusion;
        Rite infuse, wand;
        TileEntity infuser, altar;
        TileEnvoy by;
        long before;

        void put(String tag, long n) {
            net.insert(AdnKey.aspect(tag), n, false);
        }

        ItemStack one(Object o) {
            ItemStack s = (o instanceof ItemStack ? (ItemStack) o : (ItemStack) ((List<?>) o).get(0)).copy();
            s.stackSize = 1;
            if (s.getItemDamage() == Short.MAX_VALUE) s.setItemDamage(0);
            return s;
        }

        void stages() {
            java.util.Map<String, ArrayList<String>> done = thaumcraft.common.Thaumcraft.proxy.getCompletedResearch();
            stage("the arcane worktable", 200, () -> {
                Arcana.tester = WHO;
                AdnBench.infuserFor(WHO);
                done.put(WHO, new ArrayList<>());
                thaumcraft.api.crafting.ShapedArcaneRecipe r = null;
                for (Object o : thaumcraft.api.ThaumcraftApi.getCraftingRecipes()) if (o instanceof thaumcraft.api.crafting.ShapedArcaneRecipe) {
                    thaumcraft.api.crafting.ShapedArcaneRecipe a = (thaumcraft.api.crafting.ShapedArcaneRecipe) o;
                    boolean fine = a.getRecipeOutput() != null && a.getRecipeOutput()
                        .getItem() != null && a.getResearch() != null && a.getAspects() != null && a.getAspects()
                            .size() > 0 && a.width <= 3 && a.height <= 3;
                    for (Object q : a.getInput()) fine &= q == null || q instanceof ItemStack && ((ItemStack) q).getItem() != null && !((ItemStack) q).getItem()
                        .hasContainerItem((ItemStack) q) || q instanceof List && !((List<?>) q).isEmpty();
                    if (!fine) continue;
                    r = a;
                    break;
                }
                Object[][] in = new Object[r.getInput().length][];
                for (int i = 0; i < in.length; i++) if (r.getInput()[i] != null) in[i] = new Object[] { one(r.getInput()[i]) };
                ItemStack out = r.getRecipeOutput();
                NBTTagCompound t = message(false, in, null, new Object[] { out }, new long[] { out.stackSize });
                t.setBoolean("Arcane", true);
                EnvoyMenu m = new EnvoyMenu(envoy, player, world, envoy.xCoord, envoy.yCoord, envoy.zCoord);
                Object no = Arcana.read(t, m);
                done.get(WHO)
                    .add(r.getResearch());
                Object yes = Arcana.read(t, m);
                check(no instanceof String && yes instanceof Rite, "a recipe of the arcane worktable (" + out.getDisplayName() + ") is learnt only once its research is done: " + no + " / " + (yes instanceof String ? yes : "learnt"));
                wand = (Rite) yes;
                Rite again = Rite.read(wand.write());
                check(again.equals(wand) && again.arcane(), "saved and read it is the same");
                envoy.add(wand);
                long vis = 0, ess = 0;
                for (thaumcraft.api.aspects.Aspect a : r.getAspects()
                    .getAspects()) if (a != null) vis += r.getAspects()
                        .getAmount(a);
                for (int i = 0; i < wand.in.length; i++) {
                    net.insert(wand.in[i], wand.need[i] * 5, false);
                    if (wand.in[i].kind == AdnKey.ESSENTIA) ess += wand.need[i];
                }
                SelfTest.log("adnmore: " + vis + " vis are " + ess + " essentia");
                check(ess >= (vis + 1) / 2 && Job.start(net, new Plan(net, wand.makes(), 5 * wand.make[0]), null) != null, "five of them are ordered, " + ess + " essentia each for " + vis + " vis");
            }, () -> net.jobs.isEmpty(), () -> {
                long left = 0;
                for (AdnKey k : wand.in) left += net.amount(k);
                check(net.amount(wand.makes()) == 5 * wand.make[0] && left == 0, "made by the Envoy: " + net.amount(wand.makes()) + ", nothing left over (" + left + ")");
                AdnTankSelfTest.emptyAll(net);
            });
            stage("an infusion by Infuser", 4000, () -> {
                for (Object o : thaumcraft.api.ThaumcraftApi.getCraftingRecipes()) if (infusion == null && o instanceof thaumcraft.api.crafting.InfusionRecipe) {
                    thaumcraft.api.crafting.InfusionRecipe r = (thaumcraft.api.crafting.InfusionRecipe) o;
                    boolean fine = r.getRecipeOutput() instanceof ItemStack && ((ItemStack) r.getRecipeOutput()).getItem() != null && r.getRecipeInput() != null && r.getRecipeInput()
                        .getItem() != null && r.getRecipeInput()
                            .getMaxStackSize() > 1 && r.getComponents() != null && r.getAspects() != null && r.getAspects()
                                .size() > 1 && r.getResearch() != null;
                    java.util.Set<AdnKey> kinds = new java.util.HashSet<>();
                    if (fine) for (ItemStack c : r.getComponents()) {
                        fine &= c != null && c.getItem() != null && !c.getItem()
                            .hasContainerItem(c);
                        if (fine) kinds.add(AdnKey.of(one(c)));
                    }
                    if (fine && kinds.size() < 7) infusion = r;
                }
                done.get(WHO)
                    .add(infusion.getResearch());
                Object[][] in = new Object[infusion.getComponents().length + 1][];
                in[0] = new Object[] { one(infusion.getRecipeInput()) };
                for (int i = 1; i < in.length; i++) in[i] = new Object[] { one(infusion.getComponents()[i - 1]) };
                ItemStack out = (ItemStack) infusion.getRecipeOutput();
                NBTTagCompound t = message(false, in, null, new Object[] { out }, new long[] { out.stackSize });
                t.setBoolean("Infusion", true);
                infuser = AdnBench.solo(world, bx + 16, y, bz + 4, "INFUSER", 6);
                powered.add(infuser);
                by = (TileEnvoy) adn(bx + 16, y, bz + 5, BlockAdn.ENVOY, 3);
                Object r = Arcana.read(t, new EnvoyMenu(by, player, world, by.xCoord, by.yCoord, by.zCoord));
                check(r instanceof Rite, "an infusion (" + out.getDisplayName() + ") is learnt from NEI, with its aspects: " + (r instanceof String ? r : "yes"));
                infuse = (Rite) r;
                String no = by.add(infuse);
                for (int i = 0; i < infuse.in.length; i++) net.insert(infuse.in[i], infuse.need[i] * 6, false);
                check(no == null && Job.start(net, new Plan(net, infuse.makes(), 6 * infuse.make[0]), null) != null, "six of them are ordered");
            }, () -> net.jobs.isEmpty(), () -> {
                StringBuilder left = new StringBuilder();
                for (AdnKey k : infuse.in) if (net.amount(k) > 0) left.append(net.amount(k))
                    .append(' ')
                    .append(k.title())
                    .append(", ");
                check(net.amount(infuse.makes()) == 6 * infuse.make[0], "an Infuser beside the Envoy, told nothing by hand, makes them: " + net.amount(infuse.makes()) + " (" + AdnBench.state(infuser) + "; left " + left + ")");
                check(AdnBench.essentia(infuser) == 0 && left.length() == 0, "just their essentia went in: none left in it or in the network (" + AdnBench.essentia(infuser) + ")");
                world.setBlockToAir(bx + 16, y, bz + 4);
                AdnTankSelfTest.emptyAll(net);
            });
            stage("essentia into a jar", 200, () -> {
                world.setBlock(bx + 16, y, bz + 4, thaumcraft.common.config.ConfigBlocks.blockJar, 0, 3);
                put("ignis", 100);
            }, () -> since > 2, () -> {
                int took = 0;
                for (Port p : by.ports()) {
                    took = p.essentia("ignis", 40, false);
                    p.essentia("ignis", 40, true);
                }
                thaumcraft.common.tiles.TileJarFillable jar = (thaumcraft.common.tiles.TileJarFillable) world.getTileEntity(bx + 16, y, bz + 4);
                check(took == 40 && jar.amount == 40 && jar.aspect.getTag()
                    .equals("ignis"), "other blocks take essentia of a recipe too: a warded jar 40 (" + jar.amount + ")");
                jar.amount = 0;
                jar.aspect = null;
                world.setBlockToAir(bx + 16, y, bz + 4);
            });
            stage("an infusion altar's essentia", 400, () -> {
                world.setBlock(bx + 16, y + 3, bz + 6, thaumcraft.common.config.ConfigBlocks.blockStoneDevice, 2, 3);
                altar = world.getTileEntity(bx + 16, y + 3, bz + 6);
                before = net.amount(AdnKey.aspect("ignis"));
            }, () -> thaumcraft.common.lib.events.EssentiaHandler.drainEssentia(altar, thaumcraft.api.aspects.Aspect.FIRE, ForgeDirection.UNKNOWN, 12), () -> {
                boolean none = thaumcraft.common.lib.events.EssentiaHandler.drainEssentia(altar, thaumcraft.api.aspects.Aspect.WATER, ForgeDirection.UNKNOWN, 12);
                check(before == 100 && net.amount(AdnKey.aspect("ignis")) == 99 && !none, "an infusion altar draws from an Envoy as from a jar: one ignis, and no aqua, of which there is none (" + net.amount(AdnKey.aspect("ignis")) + ")");
                world.setBlockToAir(bx + 16, y + 3, bz + 6);
                done.remove(WHO);
                Arcana.tester = null;
                AdnBench.infuserFor(null);
            });
        }
    }

    private void finish() {
        try {
            if (net != null) {
                for (Job j : net.jobs.toArray(new Job[0])) j.cancel();
                AdnTankSelfTest.emptyAll(net);
            }
            for (int x = bx - 2; x < bx + 28; x++) for (int z = bz - 2; z < bz + 20; z++) for (int yy = y - 1; yy < y + 8; yy++) {
                TileEntity te = world.getTileEntity(x, yy, z);
                if (te instanceof net.minecraft.inventory.IInventory) for (int i = 0; i < ((net.minecraft.inventory.IInventory) te).getSizeInventory(); i++) ((net.minecraft.inventory.IInventory) te).setInventorySlotContents(i, null);
                if (te instanceof TileVault) for (int i = 0; i < TileVault.SIZE; i++) ((TileVault) te).inventory.setInventorySlotContents(i, null);
                if (!world.isAirBlock(x, yy, z)) world.setBlock(x, yy, z, Blocks.air, 0, 2);
            }
        } catch (Throwable t) {
            ValierTweaks.LOG.error("adnmore clean-up", t);
        }
        SelfTest.summary();
    }
}
