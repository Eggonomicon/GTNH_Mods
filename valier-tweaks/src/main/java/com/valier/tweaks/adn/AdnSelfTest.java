package com.valier.tweaks.adn;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.pipe.BlockPipe;
import com.valier.tweaks.pipe.FaceConfig;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.TilePipe;
import com.valier.tweaks.storage.TileBarrel;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/**
 * {@code valiertweaks selftest adn} (2.25.0): the Arcane Dimensional Network. Storing and taking exactly, folios' limits,
 * moving full folios, two of the same number, another dimension, files after a restart, a damaged file, the Scrying Glass
 * with its crafting grid, Valier pipes and a hopper on the Loom, and an ME network's storage bus on it.
 */
public final class AdnSelfTest {

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-00000000ad01");
    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 60) << 4, bz = (SelfTest.CZ + 30) << 4;
    int y, ticks;
    FakePlayer player;
    TileLoom loom;
    TileVault vault;
    TileGlass glass;
    TileBarrel from, to;
    TileEntityHopper hopper;
    long pipedBefore;
    Ae ae;

    public void start() {
        for (int cx = -1; cx <= 2; cx++) for (int cz = -1; cz <= 2; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz);
        y = world.getHeightValue(bx + 8, bz + 8) + 6;
        player = new FakePlayer(world, new GameProfile(OWNER, "LoomTester"));
        player.setPosition(bx + 8.5, y, bz + 8.5);
        clear();
        try {
            recipes();
            blocks();
            storing();
            limits();
            moving();
            files();
            commands();
            glass();
            wire();
            machines();
        } catch (Throwable t) {
            com.valier.tweaks.ValierTweaks.LOG.error("adn self-test", t);
            SelfTest.check(false, "it ran: " + t);
            finish();
            return;
        }
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    TileAdn put(int x, int yy, int z, int kind) {
        return put(world, x, yy, z, kind);
    }

    TileAdn put(WorldServer w, int x, int yy, int z, int kind) {
        w.setBlock(x, yy, z, ModBlocks.adn, kind, 3);
        TileAdn t = (TileAdn) w.getTileEntity(x, yy, z);
        t.setOwner(OWNER);
        return t;
    }

    // ---- a real restart ------------------------------------------------------------------------------------------------------

    private void at() {
        for (int cx = -1; cx <= 2; cx++) for (int cz = -1; cz <= 2; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz + 4);
        y = 200;
    }

    private static ItemStack kept(int i) {
        return i % 3 == 0 ? nbt(i) : new ItemStack(Items.dye, 1, i);
    }

    /** {@code adnsave}: a network with 2,000 kinds stays in the world. */
    public void save() {
        at();
        TileVault v = (TileVault) put(bx + 4, y, bz + 68, BlockAdn.VAULT);
        put(bx + 6, y, bz + 68, BlockAdn.GLASS);
        TileLoom l = (TileLoom) put(bx + 2, y, bz + 68, BlockAdn.LOOM);
        for (TileAdn t : new TileAdn[] { v, l, (TileAdn) world.getTileEntity(bx + 6, y, bz + 68) }) t.rename("Kept");
        v.inventory.setInventorySlotContents(3, folio(2));
        for (int i = 0; i < 2000; i++) l.net()
            .insert(kept(i), 7L + i * 50, false);
        SelfTest.check(l.net()
            .kinds() == 2000, "a network with 2,000 kinds is left for the restart");
        TileEnvoy e = (TileEnvoy) put(bx + 8, y, bz + 68, BlockAdn.ENVOY);
        e.rename("Kept");
        world.setBlock(bx + 9, y, bz + 68, net.minecraft.init.Blocks.chest, 0, 3);
        java.util.Map<AdnKey, Long> in = new java.util.HashMap<>(), out = new java.util.HashMap<>();
        in.put(AdnKey.of(nbt(-1)), 1L);
        out.put(AdnKey.of(nbt(-2)), 1L);
        e.add(Rite.machine(in, out, 0, new ArrayList<>()));
        l.net()
            .insert(nbt(-1), 200, false);
        Job j = Job.start(l.net(), new Plan(l.net(), AdnKey.of(nbt(-2)), 200), null);
        run(5);
        turned(40);
        run(30);
        // Kept in stock: one at work, one that can't be made yet, one a player stopped
        AdnNet n = l.net();
        n.keep(AdnKey.of(nbt(-3)), 64);
        n.keep(AdnKey.of(nbt(-4)), 10);
        n.levels.get(AdnKey.of(nbt(-4))).paused = true;
        AdnNets.changed();
        // A second Vault with a priority and a sealed folio, a Sentinel and a Gate as set
        TileVault w = (TileVault) put(bx + 4, y, bz + 70, BlockAdn.VAULT);
        w.rename("Kept");
        w.inventory.setInventorySlotContents(2, folio(1));
        n.priority(AdnNets.place(w), 25);
        n.insert(nbt(-9), 5, false);
        n.seal(w.folio(2), true);
        n.take(nbt(-9), 5, false);
        TileSentinel s = (TileSentinel) put(bx + 6, y, bz + 70, BlockAdn.SENTINEL);
        s.rename("Kept");
        s.pick(AdnKey.of(kept(3)));
        s.level(150);
        s.mode(TileSentinel.BELOW);
        s.signal("left on");
        TileGate g = (TileGate) put(bx + 8, y, bz + 70, BlockAdn.GATE);
        g.rename("Kept");
        g.filter(4, kept(1));
        g.set(TileGate.DROP, TileGate.WITH, true);
        TileLarder r = (TileLarder) put(bx + 10, y, bz + 70, BlockAdn.LARDER); // 2.26.0
        r.rename("Kept");
        n.insert(nbt(-20), 30, false);
        r.pick(4, AdnKey.of(nbt(-20)));
        r.keep(4, 30);
        run(5);
        SelfTest.check(w.folio(2).sealed && w.folio(2).cells.size() == 1 && !s.power, "a sealed folio with one empty place, a Vault of priority 25, a Sentinel and a Gate are left too");
        SelfTest.check(j != null && j.done == 40 && l.net().jobs.size() == 1, "a job of 200 is left in the middle, 40 of it done");
        SelfTest.summary();
    }

    /** {@code adnload}: it is all there after a real restart, before and after its chunks load. */
    public void load() {
        AdnNet n = AdnNets.of("p:" + OWNER, "Kept");
        Level a = n.levels.get(AdnKey.of(nbt(-3))), b = n.levels.get(AdnKey.of(nbt(-4)));
        SelfTest.check(n.levels.size() == 2 && a != null && a.keep == 64 && !a.paused && b != null && b.keep == 10 && b.paused, "what is kept in stock is known after a real restart, and what was stopped is still stopped");
        SelfTest.check(n.on() && n.vaults.size() == 2 && n.priorities.containsValue(25) && right(n) && n.jobs.size() == 1 && n.jobs.get(0).done == 40, "after a real restart the network is there to the item before its chunks load (" + n.kinds() + " kinds, a job at 40 of 200)");
        at();
        TileAdn l = (TileAdn) world.getTileEntity(bx + 2, y, bz + 68), v = (TileAdn) world.getTileEntity(bx + 4, y, bz + 68), g = (TileAdn) world.getTileEntity(bx + 6, y, bz + 68);
        for (TileAdn t : new TileAdn[] { l, v, g }) AdnNets.join(t);
        SelfTest.check(l.on && v.on && g.on && ((TileLoom) l).net() == n && ((TileVault) v).folio(3) != null && ((TileVault) v).folio(3).net == n && right(n),
            "and its blocks are part of it again, the folio in its place");
        TileVault w = (TileVault) world.getTileEntity(bx + 4, y, bz + 70);
        TileSentinel s = (TileSentinel) world.getTileEntity(bx + 6, y, bz + 70);
        TileGate g2 = (TileGate) world.getTileEntity(bx + 8, y, bz + 70);
        for (TileAdn t : new TileAdn[] { w, s, g2 }) AdnNets.join(t);
        TileLarder r = (TileLarder) world.getTileEntity(bx + 10, y, bz + 70);
        AdnNets.join(r);
        boolean whole = r.held[4] != null && r.held[4].stackSize == 30 && r.keep[4] == 30 && n.amount(nbt(-20)) == 0;
        r.decrStackSize(5, 5);
        n.insert(nbt(-20), 12, false);
        run(6);
        SelfTest.check(whole && r.held[4].stackSize == 30 && n.amount(nbt(-20)) == 7, "an Astral Larder has on its shelf what it had, and fills it on");
        world.setBlockToAir(r.xCoord, r.yCoord, r.zCoord);
        n.take(nbt(-20), 50, false);
        n.insert(nbt(-9), 3, false);
        Folio f = w.folio(2);
        SelfTest.check(f != null && f.sealed && f.priority == 25 && f.cells.size() == 1 && f.cells.get(AdnKey.of(nbt(-9))).count == 3, "the sealed folio is still sealed, kept its empty place, and its Vault its priority");
        n.take(nbt(-9), 3, false);
        n.seal(f, false);
        run(5);
        boolean full = !s.power;
        n.take(kept(3), 10, false);
        run(6);
        boolean low = s.power;
        n.insert(kept(3), 10, false);
        SelfTest.check(full && low && s.mode == TileSentinel.BELOW && s.level == 150 && s.signal.equals("left on") && g2.mode == TileGate.DROP && g2.redstone == TileGate.WITH && g2.except && g2.filter[4] != null,
            "the Sentinel and the Gate work on as they were set");
        w.inventory.setInventorySlotContents(2, null);
        for (TileAdn t : new TileAdn[] { w, s, g2 }) world.setBlockToAir(t.xCoord, t.yCoord, t.zCoord);
        TileAdn e4 = (TileAdn) world.getTileEntity(bx + 8, y, bz + 68);
        AdnNets.join(e4);
        for (int i = 0; i < 20 && !n.jobs.isEmpty(); i++) {
            turned(200);
            run(30);
        }
        SelfTest.check(n.jobs.isEmpty() && n.amount(nbt(-2)) == 200 && n.amount(nbt(-1)) == 0, "the job goes on where it was: 200 of 200 made (" + n.amount(nbt(-2)) + ")");
        java.util.Map<AdnKey, Long> in = new java.util.HashMap<>(), out = new java.util.HashMap<>();
        in.put(AdnKey.of(nbt(-1)), 1L);
        out.put(AdnKey.of(nbt(-3)), 1L);
        ((TileEnvoy) e4).add(Rite.machine(in, out, 0, new ArrayList<>()));
        n.insert(nbt(-1), 100, false);
        for (int i = 0; i < 30 && n.amount(nbt(-3)) < 64; i++) {
            run(30);
            turned(200, -3);
        }
        run(30);
        SelfTest.check(n.amount(nbt(-3)) == 64 && n.amount(nbt(-1)) == 36 && n.jobs.isEmpty(), "and it is filled up when there is something to make it of (" + n.amount(nbt(-3)) + " of 64)");
        n.keep(AdnKey.of(nbt(-3)), 0);
        n.keep(AdnKey.of(nbt(-4)), 0);
        for (AdnNet.Entry e : n.entries.toArray(new AdnNet.Entry[0])) n.take(e, Long.MAX_VALUE, false);
        world.setBlockToAir(bx + 9, y, bz + 68);
        for (TileAdn t : new TileAdn[] { l, v, g, e4 }) world.setBlockToAir(t.xCoord, t.yCoord, t.zCoord);
        SelfTest.summary();
    }

    /** The network's own ticks, as the server gives them. */
    private static void run(int n) {
        AdnNets nets = new AdnNets();
        for (int i = 0; i < n; i++) nets.onServerTick(new cpw.mods.fml.common.gameevent.TickEvent.ServerTickEvent(cpw.mods.fml.common.gameevent.TickEvent.Phase.END));
    }

    /** The chest stands for a machine: that many of what lies in it are done. */
    private void turned(int n) {
        turned(n, -2);
    }

    private void turned(int n, int to) {
        net.minecraft.inventory.IInventory c = (net.minecraft.inventory.IInventory) world.getTileEntity(bx + 9, y, bz + 68);
        for (int i = 0; i < c.getSizeInventory() && n > 0; i++) {
            ItemStack s = c.getStackInSlot(i);
            if (s == null || s.getTagCompound() == null || s.getTagCompound()
                .getInteger("n") != -1) continue;
            int k = Math.min(n, s.stackSize);
            n -= k;
            ItemStack made = nbt(to);
            made.stackSize = k;
            c.decrStackSize(i, k);
            for (int q = c.getSizeInventory() - 1; q >= 0; q--) if (c.getStackInSlot(q) == null) {
                c.setInventorySlotContents(q, made);
                break;
            }
        }
    }

    private static boolean right(AdnNet n) {
        boolean ok = n.kinds() == 2000 + (n.amount(nbt(-2)) > 0 ? 1 : 0);
        for (int i = 0; i < 2000; i++) ok &= n.amount(kept(i)) == 7L + i * 50;
        return ok;
    }

    static ItemStack folio(int tier) {
        return new ItemStack(ModBlocks.folio, 1, tier);
    }

    static ItemStack nbt(int i) {
        ItemStack s = new ItemStack(Items.paper);
        s.setTagCompound(new NBTTagCompound());
        s.getTagCompound()
            .setInteger("n", i);
        return s;
    }

    void recipes() {
        List<String> bad = new ArrayList<>();
        for (int k = 0; k <= BlockAdn.KINDS + FolioTier.COUNT + 1; k++) {
            Item item = k < BlockAdn.KINDS ? Item.getItemFromBlock(ModBlocks.adn) : k == BlockAdn.KINDS + FolioTier.COUNT ? ModBlocks.thread : k > BlockAdn.KINDS + FolioTier.COUNT ? ModBlocks.farGlass : ModBlocks.folio;
            int d = k < BlockAdn.KINDS ? k : k >= BlockAdn.KINDS + FolioTier.COUNT ? 0 : k - BlockAdn.KINDS;
            int[] n = com.valier.tweaks.grid.TierSelfTest.made(item, d);
            String name = new ItemStack(item, 1, d).getDisplayName();
            if (n[0] < 1 || n[1] < 1 || name.contains(".name") || name.contains("tile.")) bad.add(name + " " + n[0] + "/" + n[1]);
        }
        SelfTest.check(bad.isEmpty(), "every block of the network, the Thread, the Far Glass and nine folios have names, and recipes by hand and in the assembler" + (bad.isEmpty() ? "" : "; not: " + bad));
    }

    void blocks() {
        vault = (TileVault) put(bx + 4, y, bz + 4, BlockAdn.VAULT);
        glass = (TileGlass) put(bx + 6, y, bz + 4, BlockAdn.GLASS);
        boolean dark = !vault.on && !glass.on && vault.network()
            .insert(new ItemStack(Blocks.stone), 1, false) == 0;
        vault.inventory.setInventorySlotContents(0, folio(2));
        boolean still = vault.network()
            .insert(new ItemStack(Blocks.stone), 1, false) == 0;
        loom = (TileLoom) put(bx + 2, y, bz + 4, BlockAdn.LOOM);
        SelfTest.check(dark && still && loom.on && vault.on && glass.on, "without a Loom nothing goes in; placed, it lights the Vault and Glass of its team at once");
        TileLoom second = (TileLoom) put(bx + 2, y, bz + 10, BlockAdn.LOOM);
        boolean idle = !second.on && second.net() == null && second.manyRoom(new ItemStack(Blocks.stone), 64) == 0;
        second.rename("Other");
        boolean own = second.on && second.net() != loom.net();
        world.setBlockToAir(bx + 2, y, bz + 10);
        SelfTest.check(idle && own && loom.on, "a second Loom on the network stands idle; with another name it holds a network of its own");
        boolean ticking = false;
        for (Object t : world.loadedTileEntityList) if (t instanceof TileAdn && ((TileAdn) t).canUpdate()) ticking = true;
        SelfTest.check(!ticking, "none of its blocks ticks");
    }

    void storing() {
        AdnNet n = loom.net();
        ItemStack stone = new ItemStack(Blocks.stone), wool = new ItemStack(Blocks.wool, 1, 5);
        long sim = n.insert(stone, 1000, true);
        boolean empty = n.amount(stone) == 0 && n.kinds() == 0;
        n.insert(stone, 1000, false);
        n.insert(wool, 7, false);
        for (int i = 0; i < 20; i++) n.insert(nbt(i), 10 + i, false);
        boolean apart = n.amount(nbt(3)) == 13 && n.amount(new ItemStack(Items.paper)) == 0 && n.anyNbt(new ItemStack(Items.paper))
            .size() == 20 && n.amount(new ItemStack(Blocks.wool, 1, 4)) == 0;
        SelfTest.check(sim == 1000 && empty && n.amount(stone) == 1000 && apart && n.kinds() == 22, "items go in by kind, damage and NBT; a trial changes nothing (" + n.kinds()
            + " kinds)");
        long got = n.take(stone, 400, false), over = n.take(wool, 100, false), none = n.take(new ItemStack(Blocks.dirt), 5, false);
        SelfTest.check(got == 400 && over == 7 && none == 0 && n.amount(stone) == 600 && n.entry(wool) == null && n.kinds() == 21, "exactly what is there comes out: 400 of 1,000, 7 of 7 asked as 100, 0 of nothing");
        for (int i = 0; i < 20; i++) n.take(nbt(i), 100, false);
        n.take(stone, 600, false);
        SelfTest.check(n.kinds() == 0 && n.amounts()[0] == 0 && vault.folio(0).used[0] == 0 && vault.folio(0).cells.isEmpty(), "emptied, nothing is left over anywhere");
    }

    void limits() {
        AdnNet n = loom.net();
        vault.inventory.setInventorySlotContents(0, null);
        vault.inventory.setInventorySlotContents(0, folio(0));
        long took = n.insert(new ItemStack(Blocks.stone), 5_000_000, false);
        boolean full = took == FolioTier.items(0) && n.insert(new ItemStack(Blocks.dirt), 1, true) == 0;
        vault.inventory.setInventorySlotContents(1, folio(8));
        long rest = n.insert(new ItemStack(Blocks.stone), 5_000_000_000_000L, false);
        SelfTest.check(full && rest == 5_000_000_000_000L && n.amount(new ItemStack(Blocks.stone)) == took + rest, String.format(
            "a Linen Folio stops at %,d items; an Eternal one beside it takes 5,000,000,000,000 more of the same kind", took));
        long out = n.take(new ItemStack(Blocks.stone), Long.MAX_VALUE, false);
        SelfTest.check(out == took + rest && n.kinds() == 0, String.format("and all %,d come out again", out));
        vault.inventory.setInventorySlotContents(1, null);
        int kinds = 0;
        for (int i = 0; i < 600; i++) kinds += (int) n.insert(new ItemStack(Items.paper, 1, i), 1, false);
        boolean more = n.insert(new ItemStack(Items.paper, 1, 3), 100, false) == 100;
        SelfTest.check(kinds == 512 && more, "it stops at 512 kinds, and still takes more of those (" + kinds + ")");
        vault.inventory.setInventorySlotContents(1, folio(3));
        long moved = n.empty(vault.folio(0));
        SelfTest.check(moved == 612 && vault.folio(0).cells.isEmpty() && vault.folio(1).cells.size() == 512 && vault.folio(1).used[0] == 612 && n.amount(new ItemStack(Items.paper, 1, 3)) == 101,
            "one folio empties into another, nothing lost (" + moved + " items)");
    }

    void moving() {
        AdnNet n = loom.net();
        ItemStack f = vault.inventory.decrStackSize(1, 1);
        boolean gone = n.kinds() == 0 && f.getTagCompound()
            .getLong("Items") == 612 && f.getTagCompound()
                .getInteger("Kinds") == 512;
        ItemStack twin = f.copy();
        int size = f.writeToNBT(new NBTTagCompound())
            .toString()
            .length();
        TileVault v2 = (TileVault) put(bx + 4, y, bz + 8, BlockAdn.VAULT);
        v2.inventory.setInventorySlotContents(5, f);
        boolean back = n.kinds() == 512;
        vault.inventory.setInventorySlotContents(1, twin);
        boolean shut = vault.shut[1] && vault.folio(1) == null && n.kinds() == 512 && n.amount(new ItemStack(Items.paper, 1, 3)) == 101;
        SelfTest.check(gone && back && shut, "a full folio moves to another Vault with everything in it, its item " + size + " characters of NBT; a second item of the same number stays shut");
        vault.inventory.setInventorySlotContents(1, null);
        world.func_147480_a(bx + 4, y, bz + 8, true);
        List<?> drops = world.getEntitiesWithinAABB(EntityItem.class, AxisAlignedBB.getBoundingBox(bx, y - 8, bz, bx + 16, y + 6, bz + 16));
        ItemStack dropped = null;
        for (Object o : drops) {
            ItemStack s = ((EntityItem) o).getEntityItem();
            if (s.getItem() == ModBlocks.folio && ItemFolio.id(f, false)
                .equals(ItemFolio.id(s, false))) dropped = s;
            ((EntityItem) o).setDead();
        }
        boolean out = n.kinds() == 0;
        vault.inventory.setInventorySlotContents(1, dropped);
        SelfTest.check(out && dropped != null && n.kinds() == 512, "a broken Vault drops its folios; back in another, everything is there");
        WorldServer nether = net.minecraft.server.MinecraftServer.getServer()
            .worldServerForDimension(-1);
        nether.theChunkProviderServer.loadChunk(20, 20);
        TileVault far = (TileVault) put(nether, 328, 200, 328, BlockAdn.VAULT);
        far.inventory.setInventorySlotContents(0, folio(1));
        n.insert(new ItemStack(Blocks.netherrack), 999, false);
        for (int i = 0; i < 511; i++) n.insert(new ItemStack(Items.book, 1, i), 1, false);
        boolean there = far.on && far.folio(0).net == n;
        // Its chunk sleeps: what is in its folios still serves
        far.onChunkUnload();
        SelfTest.check(there && n.vaults.size() == 2 && n.amount(new ItemStack(Blocks.netherrack)) == 999, "a Vault in the Nether is part of it, also while its chunk sleeps");
        nether.setBlockToAir(328, 200, 328);
        for (Object o : nether.getEntitiesWithinAABB(EntityItem.class, AxisAlignedBB.getBoundingBox(320, 190, 320, 336, 210, 336))) ((EntityItem) o).setDead();
    }

    private static List<String> list(AdnNet n) {
        List<String> out = new ArrayList<>();
        for (AdnNet.Entry e : n.entries) out.add(Item.itemRegistry.getNameForObject(e.key.item) + ":" + e.key.damage + e.key.tag + "x" + e.total);
        java.util.Collections.sort(out);
        return out;
    }

    private NBTTagCompound nets;

    /** The server stops: everything is written and forgotten. */
    private void off() {
        nets = new NBTTagCompound();
        world.mapStorage.loadData(AdnNets.Data.class, AdnNets.Data.NAME)
            .writeToNBT(nets);
        AdnNets.stopped();
    }

    /** And starts: everything is read again (the networks' own file is for adnsave and adnload). */
    private void on() {
        AdnNets.Data d = new AdnNets.Data(AdnNets.Data.NAME);
        d.readFromNBT(nets);
        world.mapStorage.setData(AdnNets.Data.NAME, d);
        d.markDirty();
        AdnNets.started();
    }

    private void restart() {
        off();
        on();
    }

    void files() throws Exception {
        AdnNet n = loom.net();
        for (int i = 0; i < 300; i++) n.insert(nbt(i), 1_000_000_000L / (i + 1), false);
        for (AdnNet.Entry e : n.entries.toArray(new AdnNet.Entry[0])) if (e.key.item == Items.paper && e.key.tag == null && e.key.damage % 2 == 0) n.take(e, Long.MAX_VALUE, false);
        List<String> before = list(n);
        UUID id = ItemFolio.id(vault.slots[1], false);
        restart();
        AdnNet again = loom.net();
        SelfTest.check(again != null && again != n && !before.isEmpty() && before.equals(list(again)), "after a restart everything is there to the item (" + before.size() + " kinds, "
            + new File(Folios.folder(), id + ".dat").length() + " bytes)");
        again.insert(new ItemStack(Items.apple), 5, false);
        restart(); // so there is a file and the one before it
        File dat = new File(Folios.folder(), id + ".dat"), old = new File(Folios.folder(), id + ".old");
        byte[] good = Files.readAllBytes(dat.toPath());
        off();
        Files.write(dat.toPath(), java.util.Arrays.copyOf(good, good.length / 2));
        on();
        boolean kept = old.exists() && before.equals(list(loom.net()));
        off();
        byte[] was = Files.readAllBytes(old.toPath());
        Files.write(old.toPath(), new byte[] { 1, 2, 3 });
        on();
        Folio f = Folios.ALL.get(id);
        boolean shut = f != null && f.broken && f.net == null && loom.net()
            .amount(new ItemStack(Items.apple)) == 0;
        off();
        boolean alone = Files.readAllBytes(old.toPath()).length == 3;
        Files.write(dat.toPath(), good);
        Files.write(old.toPath(), was);
        on();
        SelfTest.check(kept && shut && alone && loom.net()
            .amount(new ItemStack(Items.apple)) == 5, "a cut-off file gives way to the one before it; with both unreadable the folio stays shut and neither is written over");
        for (TileAdn t : new TileAdn[] { loom, vault, glass }) AdnNets.join(t);
        AdnNet now = loom.net();
        for (AdnNet.Entry e : now.entries.toArray(new AdnNet.Entry[0])) now.take(e, Long.MAX_VALUE, false);
    }

    /** A folio's item is gone for good: an operator makes it again, with all that was in it. */
    void commands() {
        ItemStack here = folio(1);
        vault.inventory.setInventorySlotContents(4, here);
        AdnNet n = loom.net();
        n.take(new ItemStack(Items.cookie), Long.MAX_VALUE, false);
        for (int i = 0; i < 3; i++) if (vault.folio(i) != null) vault.inventory.setInventorySlotContents(i, null); // so it goes into this one
        n.insert(new ItemStack(Items.cookie), 4321, false);
        String id = String.valueOf(ItemFolio.id(here, false));
        java.util.Arrays.fill(player.inventory.mainInventory, null);
        List<String> no = AdnNets.command(player, new String[] { "folios", "give", id.substring(0, 13) });
        boolean refused = count(player, ModBlocks.folio, 1) == 0;
        vault.inventory.setInventorySlotContents(4, null); // burned
        List<String> all = AdnNets.command(player, new String[] { "folios" }), yes = AdnNets.command(player, new String[] { "folios", "give", id.substring(0, 13) });
        ItemStack back = null;
        for (ItemStack s : player.inventory.mainInventory) if (s != null && s.getItem() == ModBlocks.folio) back = s;
        vault.inventory.setInventorySlotContents(4, back);
        SelfTest.check(refused && back != null && n.amount(new ItemStack(Items.cookie)) == 4321 && all.stream()
            .anyMatch(l -> l.startsWith(id)), "a burned folio's item is made again by command with all in it, and never while the first is in a Vault (" + no.get(no.size() - 1) + " / " + yes.get(yes.size() - 1) + ")");
        n.take(new ItemStack(Items.cookie), Long.MAX_VALUE, false);
        java.util.Arrays.fill(player.inventory.mainInventory, null);
    }

    private static int count(FakePlayer p, Item item, int damage) {
        int n = 0;
        for (ItemStack s : p.inventory.mainInventory) if (s != null && s.getItem() == item && s.getItemDamage() == damage) n += s.stackSize;
        return n;
    }

    void glass() {
        AdnNet n = loom.net();
        java.util.Arrays.fill(player.inventory.mainInventory, null);
        player.inventory.setItemStack(null);
        ItemStack log = new ItemStack(Blocks.log), plank = new ItemStack(Blocks.planks);
        n.insert(log, 200, false);
        n.insert(new ItemStack(Items.diamond), 40, false);
        GlassMenu m = new GlassMenu(glass, player, world, glass.xCoord, glass.yCoord, glass.zCoord);
        player.setPosition(glass.xCoord + .5, y, glass.zCoord + 2);
        int id = n.entry(new ItemStack(Items.diamond)).id;
        m.apply(player, GlassMenu.TAKE, id, 1, null, null);
        boolean half = player.inventory.getItemStack().stackSize == 20 && n.amount(new ItemStack(Items.diamond)) == 20;
        m.apply(player, GlassMenu.PUT, 0, 1, null, null);
        boolean one = player.inventory.getItemStack().stackSize == 19 && n.amount(new ItemStack(Items.diamond)) == 21;
        m.apply(player, GlassMenu.TAKE, id, 3, null, null);
        m.apply(player, GlassMenu.PUT, 0, 0, null, null);
        boolean all = player.inventory.getItemStack() == null && n.amount(new ItemStack(Items.diamond)) == 40;
        m.apply(player, GlassMenu.TAKE, id, 2, null, null);
        boolean shift = count(player, Items.diamond, 0) == 40 && n.amount(new ItemStack(Items.diamond)) == 0;
        SelfTest.check(half && one && all && shift, "at the Glass: half a stack onto the hand, one back, one more, all back, and by shift-click into the inventory, exact each time");
        for (int i = GlassMenu.INV; i < GlassMenu.END; i++) m.transferStackInSlot(player, i);
        SelfTest.check(count(player, Items.diamond, 0) == 0 && n.amount(new ItemStack(Items.diamond)) == 40, "shift-click puts the inventory's things into the network");
        ItemStack[][] recipe = new ItemStack[9][];
        recipe[4] = new ItemStack[] { new ItemStack(Blocks.log, 1, Short.MAX_VALUE) };
        m.lay(player, recipe);
        ItemStack makes = ((net.minecraft.inventory.Slot) m.inventorySlots.get(0)).getStack();
        boolean laid = glass.matrix[4] != null && n.amount(log) == 199 && makes != null && makes.getItem() == Item.getItemFromBlock(Blocks.planks);
        int per = makes == null ? 0 : makes.stackSize;
        m.transferStackInSlot(player, 0);
        int made = count(player, Item.getItemFromBlock(Blocks.planks), 0);
        long left = n.amount(log) + (glass.matrix[4] == null ? 0 : glass.matrix[4].stackSize);
        SelfTest.check(laid && per > 0 && made == 64 / per * per && left == 200 - made / per && glass.matrix[4] != null, "a recipe from NEI lays itself from the network; shift-click makes a stack ("
            + made + " planks from " + (200 - left) + " logs) and the grid fills itself again");
        m.apply(player, GlassMenu.CLEAR, 0, 0, null, null);
        SelfTest.check(glass.matrix[4] == null && n.amount(log) == left, "the grid empties into the network");
        GlassMenu other = new GlassMenu(glass, player, world, glass.xCoord, glass.yCoord, glass.zCoord);
        ((net.minecraft.inventory.Slot) m.inventorySlots.get(1)).putStack(new ItemStack(Blocks.log));
        boolean same = ((net.minecraft.inventory.Slot) other.inventorySlots.get(0)).getStack() != null;
        ((net.minecraft.inventory.Slot) other.inventorySlots.get(1)).putStack(null);
        SelfTest.check(same && ((net.minecraft.inventory.Slot) m.inventorySlots.get(0)).getStack() == null, "two players at one Glass share its grid: nothing is there twice");
        m.onContainerClosed(player);
        other.onContainerClosed(player);
        SelfTest.check(n.viewers.isEmpty() && glass.open.isEmpty(), "closed, nobody is told anything more");
        java.util.Arrays.fill(player.inventory.mainInventory, null);
        n.take(plank, 1000, false);
        n.take(log, 1000, false);
        n.take(new ItemStack(Items.diamond), 1000, false);
    }

    void wire() {
        AdnMessage m = new AdnMessage(7, true, 3);
        m.add(1, 1_234_567_890_123L, nbt(4));
        m.add(900_000, 1, new ItemStack(Blocks.wool, 1, 5));
        m.add(3, 0, null);
        ByteBuf b = Unpooled.buffer();
        m.toBytes(b);
        AdnMessage r = new AdnMessage();
        r.fromBytes(b);
        SelfTest.check(r.window == 7 && r.fresh && r.n == 3 && r.counts[0] == 1_234_567_890_123L && ItemStack.areItemStacksEqual((ItemStack) r.items[0], nbt(4)) && r.ids[1] == 900_000
            && ((ItemStack) r.items[1]).getItemDamage() == 5 && r.items[2] == null && r.counts[2] == 0 && b.readableBytes() == 0, "what the Glass is told arrives whole");
        GlassMenu c = new GlassMenu(null, player, world, 0, 0, 0);
        c.heard(r);
        boolean two = c.shown.size() == 2 && c.shown.get(1).count == 1_234_567_890_123L && c.shown.get(900_000)
            .mod()
            .equals("minecraft");
        AdnMessage less = new AdnMessage(7, false, 2);
        less.add(1, 0, null);
        less.add(900_000, 77, null);
        c.heard(less);
        SelfTest.check(two && c.shown.size() == 1 && c.shown.get(900_000).count == 77, "and a change needs only its number");
    }

    // ---- pipes, a hopper, AE2 ----------------------------------------------------------------------------------------------

    void machines() {
        AdnNet n = loom.net();
        if (vault.slots[2] == null) vault.inventory.setInventorySlotContents(2, folio(7)); // room for thousands of millions
        n.insert(new ItemStack(Items.iron_ingot), 100_000, false);
        // Out of the Loom into a barrel, and out of a barrel into the Loom
        to = barrel(bx, null);
        pipe(bx + 1, loom.xCoord, FaceMode.EXTRACT, FaceMode.INSERT);
        world.setBlock(loom.xCoord, y + 1, loom.zCoord, Blocks.hopper, 0, 3);
        hopper = (TileEntityHopper) world.getTileEntity(loom.xCoord, y + 1, loom.zCoord);
        hopper.setInventorySlotContents(0, new ItemStack(Items.gold_ingot, 5));
        from = null;
        if (cpw.mods.fml.common.Loader.isModLoaded("appliedenergistics2")) (ae = new Ae()).build();
    }

    TileBarrel barrel(int x, ItemStack s) {
        world.setBlock(x, y, loom.zCoord, ModBlocks.barrel, 6, 3);
        TileBarrel b = (TileBarrel) world.getTileEntity(x, y, loom.zCoord);
        if (s != null) b.store()
            .insert(s, s.stackSize, false);
        return b;
    }

    /** One pipe between the barrel (west) and the Loom (east). */
    void pipe(int x, int loomX, FaceMode atLoom, FaceMode atBarrel) {
        world.setBlock(x, y, loom.zCoord, ModBlocks.itemPipe, 6, 3);
        TilePipe p = (TilePipe) world.getTileEntity(x, y, loom.zCoord);
        BlockPipe.setOwner(p, OWNER, "LoomTester");
        p.updateConnections();
        face(p, ForgeDirection.EAST, atLoom);
        face(p, ForgeDirection.WEST, atBarrel);
    }

    static void face(TilePipe p, ForgeDirection side, FaceMode m) {
        FaceConfig f = p.face(side.ordinal());
        if (f == null) {
            SelfTest.check(false, "a Valier pipe joins on its " + side + " side");
            return;
        }
        f.mode = m;
        p.faceChanged();
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        ticks++;
        try {
            if (ticks == 100) {
                AdnNet n = loom.net();
                long in = to.store()
                    .count(), here = n.amount(new ItemStack(Items.iron_ingot));
                SelfTest.check(in > 1000 && in + here == 100_000, "a Valier pipe pulls from the Loom at its full speed, nothing lost (" + in + " + " + here + ")");
                SelfTest.check(n.amount(new ItemStack(Items.gold_ingot)) == 5 && hopper.getStackInSlot(0) == null, "a hopper over the Loom empties into the network");
                TilePipe p = (TilePipe) world.getTileEntity(bx + 1, y, loom.zCoord);
                face(p, ForgeDirection.EAST, FaceMode.INSERT);
                face(p, ForgeDirection.WEST, FaceMode.EXTRACT);
                if (ae != null) ae.sees();
            }
            if (ticks == 200) {
                AdnNet n = loom.net();
                long in = to.store()
                    .count(), here = n.amount(new ItemStack(Items.iron_ingot));
                SelfTest.check(in == 0 && here == 100_000, "and pushes a barrel back into it (" + here + " of 100,000)");
                if (ae != null) ae.hears();
                loom.rename("Elsewhere");
            }
            if (ticks == 240) {
                SelfTest.check(!vault.on && loom.on && loom.net()
                    .kinds() == 0 && vault.network()
                        .insert(new ItemStack(Blocks.stone), 1, false) == 0, "a Loom given another name leaves the network dark, and what was in it stays there");
                if (ae != null) ae.empty();
                loom.rename(TileAdn.DEFAULT);
            }
            if (ticks == 280) {
                SelfTest.check(vault.on && loom.net()
                    .amount(new ItemStack(Items.iron_ingot)) == 100_000, "its old name again, and it all is there");
                if (ae != null) ae.back();
                finish();
            }
        } catch (Throwable t) {
            com.valier.tweaks.ValierTweaks.LOG.error("adn self-test", t);
            SelfTest.check(false, "it ran: " + t);
            finish();
        }
    }

    void finish() {
        try {
            FMLCommonHandler.instance()
                .bus()
                .unregister(this);
        } catch (RuntimeException e) {} // it wasn't registered yet
        clear();
        SelfTest.summary();
    }

    void clear() {
        for (AdnNet n : AdnNets.all()
            .toArray(new AdnNet[0])) if (n.scope.contains(OWNER.toString())) for (Folio f : n.folios.toArray(new Folio[0])) {
                f.cells.clear();
                java.util.Arrays.fill(f.used, 0);
                f.changed();
            }
        for (int x = bx - 2; x < bx + 24; x++) for (int z = bz - 2; z < bz + 24; z++) for (int yy = y - 1; yy < y + 4; yy++) {
            Block b = world.getBlock(x, yy, z);
            if (b.hasTileEntity(world.getBlockMetadata(x, yy, z))) {
                if (world.getTileEntity(x, yy, z) instanceof TileBarrel) ((TileBarrel) world.getTileEntity(x, yy, z)).store()
                    .insert(null, 0, true);
                world.setBlockToAir(x, yy, z);
            }
        }
        for (Object o : world.getEntitiesWithinAABB(EntityItem.class, AxisAlignedBB.getBoundingBox(bx - 4, y - 12, bz - 4, bx + 28, y + 8, bz + 28))) ((EntityItem) o).setDead();
    }

    /** An ME network with a storage bus on the Loom (only touched with AE2 loaded). */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    private final class Ae {

        private long heard, said;

        private appeng.api.storage.IMEMonitor<appeng.api.storage.data.IAEItemStack> monitor() {
            appeng.api.parts.IPart p = ((appeng.api.parts.IPartHost) world.getTileEntity(loom.xCoord, y, loom.zCoord + 1)).getPart(ForgeDirection.UNKNOWN);
            appeng.api.networking.IGrid g = p.getGridNode()
                .getGrid();
            return ((appeng.api.networking.storage.IStorageGrid) g.getCache(appeng.api.networking.storage.IStorageGrid.class)).getItemInventory();
        }

        void build() {
            int x = loom.xCoord, z = loom.zCoord + 1;
            appeng.api.definitions.IDefinitions d = appeng.api.AEApi.instance()
                .definitions();
            world.setBlock(x, y, z, d.blocks()
                .multiPart()
                .maybeBlock()
                .get(), 0, 3);
            appeng.api.parts.IPartHost h = (appeng.api.parts.IPartHost) world.getTileEntity(x, y, z);
            h.addPart(d.parts()
                .cableGlass()
                .stack(appeng.api.util.AEColor.Transparent, 1), ForgeDirection.UNKNOWN, player);
            h.addPart(d.parts()
                .storageBus()
                .maybeStack(1)
                .get(), ForgeDirection.NORTH, player);
            world.setBlock(x, y + 1, z, d.blocks()
                .energyCellCreative()
                .maybeBlock()
                .get(), 0, 3);
        }

        private appeng.api.storage.data.IAEItemStack ae(ItemStack s, long n) {
            appeng.api.storage.data.IAEItemStack a = appeng.api.AEApi.instance()
                .storage()
                .createItemStack(s);
            a.setStackSize(n);
            return a;
        }

        private long listed(ItemStack s) {
            appeng.api.storage.data.IAEItemStack a = monitor().getStorageList()
                .findPrecise(ae(s, 1));
            return a == null ? 0 : a.getStackSize();
        }

        void sees() {
            AdnNet n = loom.net();
            ItemStack iron = new ItemStack(Items.iron_ingot), emerald = new ItemStack(Items.emerald);
            long now = n.amount(iron);
            listed(emerald); // AE2 has its list ready: it must hear of what follows
            appeng.api.networking.security.BaseActionSource src = new appeng.api.networking.security.BaseActionSource();
            appeng.api.storage.data.IAEItemStack left = monitor().injectItems(ae(emerald, 5_000_000_000L), appeng.api.config.Actionable.MODULATE, src);
            appeng.api.storage.data.IAEItemStack got = monitor().extractItems(ae(emerald, 1_999_999_999L), appeng.api.config.Actionable.MODULATE, src);
            SelfTest.check(left == null && got != null && got.getStackSize() == 1_999_999_999L && n.amount(emerald) == 3_000_000_001L && n.amount(iron) == now,
                "an ME network with a storage bus on the Loom puts 5,000,000,000 in and takes 1,999,999,999 out at once, exact");
            heard = 0;
            monitor().addListener(new appeng.api.storage.IMEMonitorHandlerReceiver() {

                @Override
                public boolean isValid(Object token) {
                    return true;
                }

                @Override
                public void postChange(appeng.api.networking.storage.IBaseMonitor m, Iterable change, appeng.api.networking.security.BaseActionSource s) {
                    said++;
                    for (Object o : change) if (o instanceof appeng.api.storage.data.IAEItemStack && ((appeng.api.storage.data.IAEItemStack) o).getItem() == Items.apple)
                        heard += ((appeng.api.storage.data.IAEItemStack) o).getStackSize();
                }

                @Override
                public void onListUpdate() {}
            }, this);
            n.insert(new ItemStack(Items.apple), 70, false);
            n.take(new ItemStack(Items.apple), 7, false);
        }

        void hears() {
            AdnNet n = loom.net();
            SelfTest.check(heard == 63 && listed(new ItemStack(Items.apple)) == 63 && listed(new ItemStack(Items.iron_ingot)) == n.amount(new ItemStack(Items.iron_ingot)),
                "it hears what changes there (63 apples in " + said + " messages) and lists the same amounts");
        }

        void empty() {
            SelfTest.check(listed(new ItemStack(Items.emerald)) == 0, "with the Loom on another network the ME network lists nothing of the old one");
        }

        void back() {
            SelfTest.check(listed(new ItemStack(Items.emerald)) == 3_000_000_001L, "and lists it again when it is back");
        }
    }
}
