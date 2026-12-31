package com.valier.tweaks.adn;

import java.io.DataOutputStream;
import java.io.File;
import java.nio.file.Files;
import java.util.UUID;
import java.util.zip.GZIPOutputStream;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.pipe.BlockPipe;
import com.valier.tweaks.pipe.EssentiaMover;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.TilePipe;
import com.valier.tweaks.storage.OuterStore;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/**
 * {@code valiertweaks selftest adntanks} (2.25.0): fluids and essentia in an Arcane Dimensional Network, and Valier barrels
 * of all three kinds in it by channel and by controller: their locks, kept amounts and void overflow, changed from outside,
 * emptied, broken; buckets, cells and phials at the Glass; pipes and AE2's buses on the Loom.
 */
public final class AdnTankSelfTest {

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-00000000ad03");
    static final String SCOPE = "p:" + OWNER;
    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 66) << 4, bz = (SelfTest.CZ + 30) << 4;
    int y, ticks;
    FakePlayer player;
    TileLoom loom;
    TileVault vault;
    TileGlass glass;
    TileEntity stoneA, stoneB, water, ignis, tankTo, essentiaTo;
    Ae ae;

    static final FluidStack WATER = new FluidStack(FluidRegistry.WATER, 1000), LAVA = new FluidStack(FluidRegistry.LAVA, 1000);
    static final ItemStack COBBLE = new ItemStack(Blocks.cobblestone), DIRT = new ItemStack(Blocks.dirt);

    public void start() {
        for (int cx = -1; cx <= 2; cx++) for (int cz = -1; cz <= 2; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz);
        y = world.getHeightValue(bx + 8, bz + 8) + 6;
        player = new FakePlayer(world, new GameProfile(OWNER, "TankTester"));
        player.setPosition(bx + 8.5, y, bz + 8.5);
        clear();
        try {
            vault = (TileVault) adn(bx + 4, bz + 4, BlockAdn.VAULT);
            glass = (TileGlass) adn(bx + 6, bz + 4, BlockAdn.GLASS);
            loom = (TileLoom) adn(bx + 2, bz + 4, BlockAdn.LOOM);
            storing();
            files();
            sides();
            hands();
            wire();
            channels();
            controllers();
            machines();
        } catch (Throwable t) {
            fail(t);
            return;
        }
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    void fail(Throwable t) {
        com.valier.tweaks.ValierTweaks.LOG.error("adntanks self-test", t);
        SelfTest.check(false, "it ran: " + t);
        finish();
    }

    TileAdn adn(int x, int z, int kind) {
        world.setBlock(x, y, z, ModBlocks.adn, kind, 3);
        TileAdn t = (TileAdn) world.getTileEntity(x, y, z);
        t.setOwner(OWNER);
        return t;
    }

    TileEntity put(int x, int z, Block b, int meta) {
        world.setBlock(x, y, z, b, meta, 3);
        return world.getTileEntity(x, y, z);
    }

    static void emptyAll(AdnNet n) {
        for (java.util.List<AdnNet.Entry> l : n.lists) for (AdnNet.Entry e : l.toArray(new AdnNet.Entry[0])) n.take(e, Long.MAX_VALUE, false);
    }

    // ---- folios ------------------------------------------------------------------------------------------------------------

    void storing() {
        AdnNet n = loom.net();
        vault.inventory.setInventorySlotContents(0, AdnSelfTest.folio(0));
        FluidStack tagged = WATER.copy();
        tagged.tag = new NBTTagCompound();
        tagged.tag.setInteger("heat", 3);
        long sim = n.insert(WATER, 5_000_000_000L, true), took = n.insert(WATER, 5_000_000_000L, false);
        long more = n.insert(LAVA, 1, false), other = n.insert(COBBLE, 1_048_576, false);
        SelfTest.check(sim == 1_048_576_000L && took == sim && more == 0 && other == 1_048_576 && n.amount(WATER) == took && n.amount(tagged) == 0,
            "a Linen Folio holds 1,048,576,000 mB of fluid beside 1,048,576 items; neither takes the other's room");
        vault.inventory.setInventorySlotContents(1, AdnSelfTest.folio(4));
        n.insert(tagged, 77, false);
        long rest = n.insert(WATER, 5_000_000_000_000L, false), out = n.take(WATER, 5_000_000_000_500L, false);
        SelfTest.check(rest == 5_000_000_000_000L && out == 5_000_000_000_500L && n.amount(WATER) == took + rest - out && n.amount(tagged) == 77 && n.kinds() == 3,
            "a Celestial Folio beside it takes 5,000,000,000,000 mB more, and as much comes out at once; water with a tag is another kind");
        if (EssentiaMover.TC) {
            long e = n.insert(AdnKey.aspect("ignis"), 3_000_000_000L, false), g = n.take(AdnKey.aspect("ignis"), 1_234, false);
            SelfTest.check(e == 3_000_000_000L && g == 1_234 && n.amount(AdnKey.aspect("ignis")) == 2_999_998_766L && n.amount(AdnKey.aspect("aqua")) == 0 && n.aspects.size() == 1,
                "3,000,000,000 ignis go in and 1,234 out");
        }
        long left = n.amount(WATER);
        Folio a = vault.folio(1);
        vault.inventory.setInventorySlotContents(1, null);
        SelfTest.check(n.amount(WATER) <= 1_048_576_000L && n.amount(tagged) == 0 && a.used[1] + n.amount(WATER) == left + 77, "a folio takes its fluids along");
        vault.inventory.setInventorySlotContents(1, ItemFolio.stack(4, a.id));
        SelfTest.check(n.amount(WATER) == left && n.amount(tagged) == 77, "and brings them back");
    }

    void files() throws Exception {
        AdnNet n = loom.net();
        String before = text(n);
        NBTTagCompound nets = new NBTTagCompound();
        world.mapStorage.loadData(AdnNets.Data.class, AdnNets.Data.NAME)
            .writeToNBT(nets);
        AdnNets.stopped();
        // A folio of the first version, written as it was then: items only
        UUID old = UUID.randomUUID();
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(new File(Folios.folder(), old + ".dat").toPath())))) {
            out.writeInt(0x56464F4C);
            out.writeInt(1);
            out.writeInt(2);
            out.writeInt(3);
            out.writeInt(-1);
            out.writeUTF("minecraft:apple");
            out.writeInt(0);
            out.writeLong(41);
            out.writeBoolean(false);
            out.writeInt(0);
            out.writeInt(5);
            out.writeLong(42);
            out.writeBoolean(false);
            out.writeInt(-2);
            out.writeUTF("gone:thing");
            out.writeInt(1);
            out.writeLong(43);
            out.writeBoolean(false);
            out.writeInt(0x56464F4C);
        }
        AdnNets.Data d = new AdnNets.Data(AdnNets.Data.NAME);
        d.readFromNBT(nets);
        world.mapStorage.setData(AdnNets.Data.NAME, d);
        d.markDirty();
        AdnNets.started();
        for (TileAdn t : new TileAdn[] { loom, vault, glass }) AdnNets.join(t);
        n = loom.net();
        SelfTest.check(before.equals(text(n)), "after a restart every fluid, aspect and item is there: " + before);
        vault.inventory.setInventorySlotContents(2, ItemFolio.stack(2, old));
        Folio f = vault.folio(2);
        boolean read = f != null && n.amount(new ItemStack(Items.apple)) == 41 && n.amount(new ItemStack(Items.apple, 1, 5)) == 42 && f.used[0] == 126 && f.lost.size() == 1;
        f.changed();
        Folios.save();
        Folios.drain();
        vault.inventory.setInventorySlotContents(2, null);
        Folios.ALL.remove(old);
        vault.inventory.setInventorySlotContents(2, ItemFolio.stack(2, old));
        f = vault.folio(2);
        SelfTest.check(read && f.used[0] == 126 && f.lost.size() == 1 && f.lost.get(0).count == 43 && n.amount(new ItemStack(Items.apple)) == 41,
            "a folio written by the first version is read, and written anew nothing is lost, not even of a mod that is gone");
        vault.inventory.setInventorySlotContents(2, null);
        emptyAll(n);
        SelfTest.check(n.kinds() == 0 && vault.folio(1).used[1] == 0 && vault.folio(1).used[2] == 0, "emptied, nothing is left over");
    }

    private static String text(AdnNet n) {
        java.util.List<String> l = new java.util.ArrayList<>();
        for (java.util.List<AdnNet.Entry> k : n.lists) for (AdnNet.Entry e : k) l.add((e.key.item != null ? e.proto.getUnlocalizedName() : e.fluid != null ? e.fluid.getFluid()
            .getName() : e.key.aspect()) + (e.key.tag == null ? "" : e.key.tag) + " " + e.total);
        java.util.Collections.sort(l);
        return l.toString();
    }

    // ---- the Loom's sides ----------------------------------------------------------------------------------------------------

    void sides() {
        AdnNet n = loom.net();
        ForgeDirection up = ForgeDirection.UP;
        int in = loom.fill(up, new FluidStack(FluidRegistry.WATER, 7000), true), try_ = loom.fill(up, new FluidStack(FluidRegistry.LAVA, 500), false);
        FluidStack any = loom.drain(up, 1000, false), out = loom.drain(up, new FluidStack(FluidRegistry.WATER, 9000), true);
        SelfTest.check(in == 7000 && try_ == 500 && any != null && any.amount == 1000 && out != null && out.amount == 7000 && n.fluids.isEmpty() && loom.canFill(up, FluidRegistry.LAVA)
            && !loom.canDrain(up, FluidRegistry.WATER), "other mods' pipes fill and drain the Loom as a tank, exact");
        n.insert(WATER, 3000, false);
        n.insert(LAVA, 4_000_000_000L, false);
        SelfTest.check(loom.drain(up, 1000, true) == null && loom.getTankInfo(up).length == 3 && loom.getTankInfo(up)[1].fluid.amount == Integer.MAX_VALUE && loom.getTankInfo(up) == loom.getTankInfo(up),
            "with several fluids in it, only a fluid asked for by name comes out; its tanks are listed once until a fluid changes");
        if (EssentiaMover.TC) Tc.sides(this);
        emptyAll(n);
    }

    // ---- by hand ------------------------------------------------------------------------------------------------------------

    void hands() {
        AdnNet n = loom.net();
        GlassMenu m = new GlassMenu(glass, player, world, glass.xCoord, glass.yCoord, glass.zCoord);
        player.setPosition(glass.xCoord + .5, y, glass.zCoord + 2);
        java.util.Arrays.fill(player.inventory.mainInventory, null);
        player.inventory.setItemStack(new ItemStack(Items.water_bucket));
        m.apply(player, GlassMenu.POUR, 0, 0, null, null);
        boolean in = n.amount(WATER) == 1000 && player.inventory.getItemStack() != null && player.inventory.getItemStack()
            .getItem() == Items.bucket;
        player.inventory.setItemStack(new ItemStack(Items.bucket, 3));
        n.insert(WATER, 1500, false);
        int id = n.fluids.get(0).id;
        m.apply(player, GlassMenu.POUR, id, 0, null, null);
        int full = 0;
        for (ItemStack s : player.inventory.mainInventory) if (s != null && s.getItem() == Items.water_bucket) full += s.stackSize;
        SelfTest.check(in && full == 2 && player.inventory.getItemStack().stackSize == 1 && n.amount(WATER) == 500,
            "at the Glass: a water bucket empties into the network; of three buckets two are filled from 2,500 mB, the third stays empty and 500 mB stay");
        ItemStack cell = gregtech.api.enums.ItemList.Large_Fluid_Cell_Steel.get(1);
        n.insert(LAVA, 5000, false);
        player.inventory.setItemStack(cell);
        int lava = n.fluids.get(1).id;
        m.apply(player, GlassMenu.POUR, lava, 1, null, null);
        ItemStack held = player.inventory.getItemStack();
        FluidStack got = held == null ? null : ((IFluidContainerItem) held.getItem()).getFluid(held);
        boolean filled = got != null && got.amount > 0 && got.getFluid() == FluidRegistry.LAVA && got.amount + n.amount(LAVA) == 5000;
        m.apply(player, GlassMenu.POUR, 0, 1, null, null);
        SelfTest.check(filled && n.amount(LAVA) == 5000, "a GregTech large steel cell takes " + (got == null ? 0 : got.amount) + " mB of lava and gives it back");
        if (EssentiaMover.TC) Tc.phials(this, m);
        m.onContainerClosed(player);
        player.inventory.setItemStack(null);
        java.util.Arrays.fill(player.inventory.mainInventory, null);
        emptyAll(n);
    }

    void wire() {
        AdnMessage m = new AdnMessage(7, true, 3);
        FluidStack t = LAVA.copy();
        t.tag = new NBTTagCompound();
        t.tag.setInteger("a", 1);
        m.add(1, 5_000_000_000L, t);
        m.add(2, 8, "ignis");
        m.add(3, 9, COBBLE);
        ByteBuf b = Unpooled.buffer();
        m.toBytes(b);
        AdnMessage r = new AdnMessage();
        r.fromBytes(b);
        SelfTest.check(r.n == 3 && t.isFluidEqual((FluidStack) r.items[0]) && r.counts[0] == 5_000_000_000L && "ignis".equals(r.items[1]) && ((ItemStack) r.items[2]).isItemEqual(COBBLE)
            && b.readableBytes() == 0, "fluids and essentia reach the Glass's player whole");
    }

    // ---- barrels by channel ----------------------------------------------------------------------------------------------------

    private void fill(TileEntity barrel, Object what, long n) {
        if (barrel instanceof com.valier.tweaks.storage.TileBarrel) ((com.valier.tweaks.storage.TileBarrel) barrel).store()
            .insert((ItemStack) what, n, false);
        else if (what instanceof FluidStack) for (long left = n; left > 0; left -= 1_000_000_000) {
            FluidStack f = ((FluidStack) what).copy();
            f.amount = (int) Math.min(left, 1_000_000_000);
            ((net.minecraftforge.fluids.IFluidHandler) barrel).fill(ForgeDirection.UP, f, true);
        }
        else Tc.fill(barrel, (String) what, (int) n);
    }

    private long inFolios(int kind) {
        long k = 0;
        for (Folio f : loom.net().folios) k += f.used[kind];
        return k;
    }

    void channels() {
        AdnNet n = loom.net();
        stoneA = put(bx + 12, bz + 2, ModBlocks.barrel, 0);
        stoneB = put(bx + 12, bz + 4, ModBlocks.barrel, 0);
        water = put(bx + 12, bz + 6, ModBlocks.fluidBarrel, 2);
        fill(stoneA, COBBLE, 1000);
        fill(water, WATER, 60_000);
        String why = OuterStore.link(stoneA, SCOPE, "Stone") + OuterStore.link(stoneB, SCOPE, "Stone") + OuterStore.link(water, SCOPE, "Wet");
        AdnMenu menu = new AdnMenu(loom, BlockAdn.LOOM, player, world, loom.xCoord, loom.yCoord, loom.zCoord);
        player.setPosition(loom.xCoord + .5, y, loom.zCoord + 2);
        boolean none = n.kinds() == 0 && n.links.isEmpty();
        menu.apply(player, AdnMenu.CHANNEL, 0, 0, null, OuterStore.id(OuterStore.ITEM, "Stone"));
        boolean one = n.amount(COBBLE) == 1000 && n.amount(WATER) == 0 && n.links.size() == 1;
        menu.apply(player, AdnMenu.EVERY, 0, 0, null, null);
        SelfTest.check("nullnullnull".equals(why) && none && one && n.amount(WATER) == 60_000 && n.links.size() == 2,
            "a channel chosen at the Loom joins with its 1,000 cobblestone (two barrels, one store); with all chosen the fluid barrel's 60,000 mB too");
        OuterStore a = OuterStore.at(stoneA);
        long in = n.insert(COBBLE, 500, false), used = inFolios(0);
        long out = n.take(COBBLE, 1100, false);
        SelfTest.check(in == 500 && used == 0 && out == 1100 && a.amount() == 400 && n.amount(COBBLE) == 400, "what a barrel holds goes into that barrel, not into folios, and comes out of it");
        ((com.valier.tweaks.storage.TileBarrel) stoneB).store()
            .extract(150, false, false); // a player at the other barrel
        boolean now = n.amount(COBBLE) == 250;
        a.rules(true, false, 100);
        long got = n.take(COBBLE, 1000, false);
        SelfTest.check(now && got == 150 && a.amount() == 0 && n.amount(COBBLE) == 0 && ((com.valier.tweaks.storage.TileBarrel) stoneA).store()
            .count() == 100, "taken from the barrel by hand, the network has less at once; the 100 the barrel keeps are not given");
        a.rules(true, false, 0);
        n.take(COBBLE, 1000, false);
        in = n.insert(COBBLE, 30, false);
        SelfTest.check(a.amount() == 30 && in == 30, "emptied but locked, it still is the place for cobblestone");
        a.rules(true, true, 0);
        in = n.insert(COBBLE, 1_000_000, false);
        long held = a.amount();
        SelfTest.check(in == 1_000_000 && held > 1000 && held < 1_000_000 && n.amount(COBBLE) == held && inFolios(0) == 0,
            "with void overflow its excess is destroyed and never fills the folios (" + held + " stay)");
        a.rules(true, false, 0);
        in = n.insert(COBBLE, 5000, false);
        SelfTest.check(in == 5000 && n.amount(COBBLE) == held + 5000 && inFolios(0) == 5000, "without it, what doesn't fit goes into the folios");
        n.take(COBBLE, 5000, false);
        SelfTest.check(inFolios(0) == 0 && a.amount() == held, "and comes out of the folios first");
        a.rules(false, false, 0);
        n.take(COBBLE, held, false);
        fill(stoneB, DIRT, 64); // emptied and not locked: it holds something else now
        for (AdnNet.Link l : n.links.values()
            .toArray(new AdnNet.Link[0])) l.run(); // told within half a second
        SelfTest.check(n.amount(DIRT) == 64 && n.amount(COBBLE) == 0 && n.kinds() == 2, "emptied without a lock and filled with dirt by hand, it is dirt's barrel in the network");
        OuterStore w = OuterStore.at(water);
        in = n.insert(WATER, 5_000, false);
        out = n.take(WATER, 15_000, false);
        SelfTest.check(in == 5000 && out == 15_000 && w.amount() == 50_000 && inFolios(1) == 0, "a fluid barrel's water goes in and out of it the same way");
        if (EssentiaMover.TC) Tc.barrel(this);
        world.setBlockToAir(water.xCoord, y, water.zCoord);
        AdnNets.barrels(); // what the next tick does
        boolean gone = n.amount(WATER) == 0;
        menu.apply(player, AdnMenu.EVERY, 0, 0, null, null);
        menu.apply(player, AdnMenu.CHANNEL, 0, 0, null, OuterStore.id(OuterStore.ITEM, "Stone"));
        SelfTest.check(gone && n.links.isEmpty() && n.kinds() == 0 && OuterStore.at(stoneB)
            .amount() == 64, "a broken barrel is gone from the network at once; a channel taken out keeps what it holds");
        for (TileEntity t : new TileEntity[] { stoneA, stoneB, water, ignis }) if (t != null) world.setBlockToAir(t.xCoord, y, t.zCoord);
    }

    // ---- barrels by controller -------------------------------------------------------------------------------------------------

    void controllers() {
        AdnNet n = loom.net();
        int x = loom.xCoord, z = loom.zCoord;
        put(x, z - 1, ModBlocks.barrelController, 0);
        TileEntity a = put(x, z - 2, ModBlocks.barrel, 1), b = put(x + 1, z - 2, ModBlocks.barrel, 1);
        fill(a, COBBLE, 700);
        fill(b, COBBLE, 300);
        world.notifyBlocksOfNeighborChange(x, y, z - 1, ModBlocks.barrelController);
        AdnNets.barrels();
        boolean in = n.amount(COBBLE) == 1000 && n.links.size() == 2;
        OuterStore.link(a, SCOPE, "Twice");
        n.everyChannel = true;
        AdnNets.barrels();
        boolean once = n.amount(COBBLE) == 1000 && n.links.size() == 2;
        n.everyChannel = false;
        AdnNets.barrels();
        SelfTest.check(in && once, "barrels of a controller against the Loom are in the network without a channel; one that also has a channel counts once");
        long out = n.take(COBBLE, 800, false);
        SelfTest.check(out == 800 && OuterStore.at(a)
            .amount() + OuterStore.at(b)
                .amount() == 200, "800 cobblestone come out of both barrels together");
        b.onChunkUnload();
        long after = n.amount(COBBLE);
        b.validate();
        AdnNets.barrels();
        SelfTest.check(after <= 1000 && n.links.size() >= 1, "a barrel whose chunk goes to sleep is let go before anything is taken from it (" + after + ")");
        world.setBlockToAir(x, y, z - 1);
        AdnNets.barrels();
        SelfTest.check(n.links.isEmpty() && n.amount(COBBLE) == 0, "without the controller they are out again, with what they hold");
        for (TileEntity t : new TileEntity[] { a, b }) world.setBlockToAir(t.xCoord, y, t.zCoord);
    }

    // ---- pipes and AE2, over time ----------------------------------------------------------------------------------------------

    void machines() {
        AdnNet n = loom.net();
        n.insert(LAVA, 1_000_000, false);
        n.insert(WATER, 9_000, false);
        tankTo = put(loom.xCoord - 2, loom.zCoord, ModBlocks.fluidBarrel, 6);
        pipe(ModBlocks.fluidPipe, loom.xCoord - 1, loom.zCoord, ForgeDirection.EAST, FaceMode.EXTRACT, ForgeDirection.WEST, FaceMode.INSERT);
        if (EssentiaMover.TC) {
            n.insert(AdnKey.aspect("aqua"), 5_000, false);
            // Essentia Tubes: up on the Loom, then beside it into a barrel
            world.setBlock(loom.xCoord, y + 1, loom.zCoord, ModBlocks.essentiaPipe, 6, 3);
            world.setBlock(loom.xCoord + 1, y + 1, loom.zCoord, ModBlocks.essentiaBarrel, 6, 3);
            essentiaTo = world.getTileEntity(loom.xCoord + 1, y + 1, loom.zCoord);
            TilePipe p = (TilePipe) world.getTileEntity(loom.xCoord, y + 1, loom.zCoord);
            BlockPipe.setOwner(p, OWNER, "TankTester");
            p.updateConnections();
            AdnSelfTest.face(p, ForgeDirection.DOWN, FaceMode.EXTRACT);
            AdnSelfTest.face(p, ForgeDirection.EAST, FaceMode.INSERT);
        }
        if (cpw.mods.fml.common.Loader.isModLoaded("appliedenergistics2") && cpw.mods.fml.common.Loader.isModLoaded("ae2fc")) (ae = new Ae()).build();
    }

    void pipe(Block b, int x, int z, ForgeDirection s1, FaceMode m1, ForgeDirection s2, FaceMode m2) {
        world.setBlock(x, y, z, b, 6, 3);
        TilePipe p = (TilePipe) world.getTileEntity(x, y, z);
        BlockPipe.setOwner(p, OWNER, "TankTester");
        p.updateConnections();
        AdnSelfTest.face(p, s1, m1);
        AdnSelfTest.face(p, s2, m2);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        ticks++;
        try {
            AdnNet n = loom.net();
            if (ticks == 100) {
                OuterStore t = OuterStore.at(tankTo);
                FluidStack kind = (FluidStack) t.what();
                long there = t.amount(), here = kind == null ? 0 : n.amount(kind);
                SelfTest.check(there >= 9_000 && (kind.isFluidEqual(WATER) ? there + here == 9_000 : there + here == 1_000_000), "a Valier fluid pipe pulls out of the Loom into a barrel, nothing lost ("
                    + (kind == null ? "nothing" : kind.getLocalizedName()) + " " + there + " + " + here + " mB)");
                if (essentiaTo != null) {
                    long got = OuterStore.at(essentiaTo)
                        .amount();
                    SelfTest.check(got > 0 && got + n.amount(AdnKey.aspect("aqua")) == 5_000, "a Valier Essentia Tube draws aqua out of the Loom (" + got + " of 5,000)");
                    TilePipe p = (TilePipe) world.getTileEntity(loom.xCoord, y + 1, loom.zCoord);
                    AdnSelfTest.face(p, ForgeDirection.DOWN, FaceMode.INSERT);
                    AdnSelfTest.face(p, ForgeDirection.EAST, FaceMode.EXTRACT);
                }
                TilePipe p = (TilePipe) world.getTileEntity(loom.xCoord - 1, y, loom.zCoord);
                AdnSelfTest.face(p, ForgeDirection.EAST, FaceMode.INSERT);
                AdnSelfTest.face(p, ForgeDirection.WEST, FaceMode.EXTRACT);
                if (ae != null) ae.sees();
            }
            if (ticks == 200) {
                SelfTest.check(OuterStore.at(tankTo)
                    .amount() == 0 && n.amount(LAVA) == 1_000_000 && n.amount(WATER) == 9_000, "and pushes it all back into the network");
                if (essentiaTo != null) SelfTest.check(n.amount(AdnKey.aspect("aqua")) == 5_000, "and so does the tube");
                if (ae != null) ae.hears();
                finish();
            }
        } catch (Throwable t) {
            fail(t);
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
            .toArray(new AdnNet[0])) if (n.scope.contains(OWNER.toString())) {
                n.everyChannel = false;
                n.channels.clear();
                for (Folio f : n.folios.toArray(new Folio[0])) {
                    f.cells.clear();
                    java.util.Arrays.fill(f.used, 0);
                    f.changed();
                }
            }
        for (int x = bx - 2; x < bx + 24; x++) for (int z = bz - 2; z < bz + 24; z++) for (int yy = y - 1; yy < y + 4; yy++) if (!world.isAirBlock(x, yy, z)) world.setBlockToAir(x, yy, z);
        for (Object o : world.getEntitiesWithinAABB(EntityItem.class, AxisAlignedBB.getBoundingBox(bx - 4, y - 12, bz - 4, bx + 28, y + 8, bz + 28))) ((EntityItem) o).setDead();
    }

    /** Only touched with Thaumcraft loaded. */
    private static final class Tc {

        static thaumcraft.api.aspects.Aspect of(String tag) {
            return thaumcraft.api.aspects.Aspect.getAspect(tag);
        }

        static void fill(TileEntity t, String tag, int n) {
            ((thaumcraft.api.aspects.IAspectContainer) t).addToContainer(of(tag), n);
        }

        static void sides(AdnTankSelfTest t) {
            thaumcraft.api.aspects.IAspectContainer c = t.loom;
            int left = c.addToContainer(of("ignis"), 500);
            boolean took = c.takeFromContainer(of("ignis"), 120), more = c.takeFromContainer(of("ignis"), 1000);
            SelfTest.check(left == 0 && took && !more && c.containerContains(of("ignis")) == 380 && c.getAspects()
                .getAmount(of("ignis")) == 380 && c.doesContainerAccept(of("aqua")) && EssentiaMover.isTarget(t.loom, ForgeDirection.UP), "the Loom gives and takes essentia as a container, exact");
        }

        static void phials(AdnTankSelfTest t, GlassMenu m) {
            AdnNet n = t.loom.net();
            n.insert(AdnKey.aspect("ignis"), 20, false);
            t.player.inventory.setItemStack(new ItemStack(thaumcraft.common.config.ConfigItems.itemEssence, 1, 0));
            m.apply(t.player, GlassMenu.POUR, n.aspects.get(0).id, 0, null, null);
            ItemStack s = t.player.inventory.getItemStack();
            boolean full = s != null && s.getItemDamage() == 1 && n.amount(AdnKey.aspect("ignis")) == 12;
            m.apply(t.player, GlassMenu.POUR, 0, 0, null, null);
            s = t.player.inventory.getItemStack();
            SelfTest.check(full && s != null && s.getItemDamage() == 0 && n.amount(AdnKey.aspect("ignis")) == 20, "a phial is filled with 8 ignis, and emptied back");
        }

        static void barrel(AdnTankSelfTest t) {
            AdnNet n = t.loom.net();
            t.ignis = t.put(t.bx + 12, t.bz + 8, ModBlocks.essentiaBarrel, 2);
            t.fill(t.ignis, "ignis", 300);
            OuterStore.link(t.ignis, SCOPE, "Fire");
            AdnNets.barrels(); // what the next tick does: a new channel, and all are chosen
            boolean in = n.amount(AdnKey.aspect("ignis")) == 300;
            long a = n.insert(AdnKey.aspect("ignis"), 50, false), b = n.take(AdnKey.aspect("ignis"), 100, false);
            SelfTest.check(in && a == 50 && b == 100 && OuterStore.at(t.ignis)
                .amount() == 250, "an essentia barrel linked to a new channel joins by itself, and its ignis goes in and out of it");
        }
    }

    /** An ME network with a fluid storage bus on the Loom. */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    private final class Ae {

        final appeng.api.networking.security.BaseActionSource src = new appeng.api.networking.security.BaseActionSource();
        long heard;

        private appeng.api.storage.IMEMonitor<appeng.api.storage.data.IAEFluidStack> monitor() {
            appeng.api.networking.IGrid g = ((appeng.api.parts.IPartHost) world.getTileEntity(loom.xCoord, y, loom.zCoord + 1)).getPart(ForgeDirection.UNKNOWN)
                .getGridNode()
                .getGrid();
            return ((appeng.api.networking.storage.IStorageGrid) g.getCache(appeng.api.networking.storage.IStorageGrid.class)).getFluidInventory();
        }

        private appeng.api.storage.data.IAEFluidStack of(FluidStack f, long n) {
            appeng.api.storage.data.IAEFluidStack a = appeng.api.AEApi.instance()
                .storage()
                .createFluidStack(f);
            a.setStackSize(n);
            return a;
        }

        private long listed(FluidStack f) {
            appeng.api.storage.data.IAEFluidStack a = monitor().getStorageList()
                .findPrecise(of(f, 1));
            return a == null ? 0 : a.getStackSize();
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
            h.addPart(new ItemStack(cpw.mods.fml.common.registry.GameRegistry.findItem("ae2fc", "part_fluid_storage_bus")), ForgeDirection.NORTH, player);
            world.setBlock(x, y + 1, z, d.blocks()
                .energyCellCreative()
                .maybeBlock()
                .get(), 0, 3);
        }

        void sees() {
            AdnNet n = loom.net();
            listed(LAVA);
            FluidStack f = new FluidStack(FluidRegistry.getFluid("creosote"), 1000);
            Object left = monitor().injectItems(of(f, 7_000_000_000L), appeng.api.config.Actionable.MODULATE, src);
            appeng.api.storage.data.IAEFluidStack got = monitor().extractItems(of(f, 2_999_999_999L), appeng.api.config.Actionable.MODULATE, src);
            SelfTest.check(left == null && got != null && got.getStackSize() == 2_999_999_999L && n.amount(f) == 4_000_000_001L,
                "an ME Fluid Storage Bus on the Loom puts 7,000,000,000 mB in and takes 2,999,999,999 out at once, exact");
            n.take(f, 1, false);
        }

        void hears() {
            FluidStack f = new FluidStack(FluidRegistry.getFluid("creosote"), 1000);
            SelfTest.check(listed(f) == 4_000_000_000L && listed(LAVA) == 1_000_000, "and lists the network's fluids as they change (" + listed(f) + " and " + listed(LAVA) + " mB)");
        }
    }
}
