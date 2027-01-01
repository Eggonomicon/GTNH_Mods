package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidContainerItem;
import net.minecraftforge.fluids.IFluidHandler;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * 2.14.0, {@code valiertweaks selftest tankbarrels}: Valier fluid and essentia barrels.
 * <ul>
 * <li>Fluid: Forge's tank calls (fill, drain, the wrong fluid refused, full, void overflow, lock, comparator), a
 * bucket and a GregTech large cell by hand, Barrel Upgrades (right and wrong), the menu (lock, void, look), picked up
 * with its fluid and placed again, AE2's fluid storage bus handler (sees, puts in, takes out), and a GregTech bronze
 * fluid pipe delivering into it.</li>
 * <li>Essentia (with Thaumcraft): the container and transport calls (suction 32, 64 locked, 0 full), phials by hand,
 * the infusion matrix drawing from it (TC's EssentiaHandler, from a real matrix), a TC tube from a jar into it (as a
 * labelled jar draws), a TC tube out of it into a labelled jar, an alembic beside it, Valier Essentia Tubes seeing it,
 * Thaumic Energistics putting in and taking out, an upgrade and a pick-up; only barrels with a TC block beside them
 * are on the pull list.</li>
 * </ul>
 * <ul>
 * <li>2.17.0, channels: two fluid barrels on one share its water and capacity; lava, another kind and another team kept
 * out; lock, upgrade, a controller counting it once; picked up (what the rest can't hold goes along) and placed again,
 * also when Forge undoes the placement; saved and loaded; essentia barrels the same.</li>
 * </ul>
 * Builds, runs {@value #TICKS} ticks, checks, clears.
 */
public final class TankBarrelSelfTest { // public: Forge calls its tick handler from another class loader

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-00000007a4b1");
    static final int TICKS = 300;
    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 40) << 4, bz = (SelfTest.CZ + 40) << 4;
    int y, ticks, filledPipe = -1;
    final List<int[]> placed = new ArrayList<>();
    final String[] said = new String[1];
    FakePlayer player;
    int[] gtBarrel, gtPipe;
    Object tc; // the essentia rigs (Tc), only with Thaumcraft

    public void start() {
        for (int cx = -1; cx <= 2; cx++) for (int cz = -1; cz <= 2; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz);
        y = world.getHeightValue(bx + 8, bz + 8) + 2;
        player = new FakePlayer(world, new GameProfile(OWNER, "TankTester")) {

            @Override
            public void addChatMessage(IChatComponent message) {
                said[0] = message.getUnformattedText();
            }
        };
        player.setPosition(bx + 8.5, y, bz + 8.5);
        clear();
        try {
            fluidCalls();
            fluidHands();
            fluidUpgradeMenuPickup();
            channels();
            ae2();
            gtRig();
            if (Loader.isModLoaded("Thaumcraft") && ModBlocks.essentiaBarrel != null) {
                Tc t = new Tc();
                tc = t;
                t.immediate();
                t.linked();
                t.build();
            } else SelfTest.log("tankbarrels: Thaumcraft isn't loaded; no essentia checks");
        } catch (Throwable e) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] tankbarrels threw", e);
            SelfTest.check(false, "tankbarrels' first checks ran without an exception (" + e + ")");
        }
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        SelfTest.log("tankbarrels: rigs built; waiting " + TICKS + " ticks");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 2, (bz >> 4) + 2);
        if (++ticks == 10) { // a GregTech pipe takes no fluid until it has ticked a few times
            TileEntity p = world.getTileEntity(gtPipe[0], gtPipe[1], gtPipe[2]);
            filledPipe = p instanceof IFluidHandler ? ((IFluidHandler) p).fill(ForgeDirection.UNKNOWN, new FluidStack(FluidRegistry.WATER, 1000), true)
                : 0;
        }
        if (ticks < TICKS) return;
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        try {
            gtCheck();
            if (tc != null) ((Tc) tc).later();
        } catch (Throwable e) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] tankbarrels threw", e);
            SelfTest.check(false, "tankbarrels' later checks ran without an exception (" + e + ")");
        } finally {
            clear();
            SelfTest.summary();
        }
    }

    // ---- fluid ----------------------------------------------------------------------------------------------------

    static FluidStack water(int n) {
        return new FluidStack(FluidRegistry.WATER, n);
    }

    void fluidCalls() {
        TileFluidBarrel f = (TileFluidBarrel) barrel(at(1, 1), ModBlocks.fluidBarrel, 0);
        FluidTankInfo[] info = f.getTankInfo(ForgeDirection.UP);
        SelfTest.check(info.length == 1 && info[0].capacity == 64_000 && info[0].fluid == null,
            "an empty Basic fluid barrel is one Forge tank of 64,000 mB (" + (info.length > 0 ? info[0].capacity : -1) + ")");
        int in = f.fill(ForgeDirection.NORTH, water(10_000), true);
        boolean lavaNo = f.fill(ForgeDirection.NORTH, new FluidStack(FluidRegistry.LAVA, 1000), true) == 0
            && !f.canFill(ForgeDirection.UP, FluidRegistry.LAVA) && f.canFill(ForgeDirection.UP, FluidRegistry.WATER);
        SelfTest.check(in == 10_000 && lavaNo, "it takes 10,000 mB of water from any side, and no lava with water in it");
        FluidStack out = f.drain(ForgeDirection.DOWN, 3000, true);
        FluidStack wrong = f.drain(ForgeDirection.DOWN, new FluidStack(FluidRegistry.LAVA, 100), true);
        SelfTest.check(out != null && out.amount == 3000 && out.getFluid() == FluidRegistry.WATER && wrong == null && f.amount() == 7000,
            "draining gives 3,000 mB of water, asking for lava gives nothing (" + f.amount() + " left)");
        int more = f.fill(ForgeDirection.EAST, water(100_000), true);
        SelfTest.check(more == 57_000 && f.amount() == 64_000 && f.fill(ForgeDirection.EAST, water(1), false) == 0
            && f.comparator() == 15, "full, it takes only what fits (57,000), then nothing; the comparator reads 15");
        f.store().voidOverflow = true;
        int voided = f.fill(ForgeDirection.EAST, water(5000), true);
        SelfTest.check(voided == 5000 && f.amount() == 64_000, "void overflow on: full, it still takes water and destroys it");
        f.store().voidOverflow = false;
        f.drain(ForgeDirection.UP, 32_000, true);
        SelfTest.check(f.comparator() == 8, "half full, the comparator reads 8 (" + f.comparator() + ")");
        f.drain(ForgeDirection.UP, Integer.MAX_VALUE, true);
        SelfTest.check(f.fluid() == null && f.fill(ForgeDirection.UP, new FluidStack(FluidRegistry.LAVA, 1000), true) == 1000,
            "emptied, it forgets water and takes lava");
        f.store().setLocked(true);
        f.drain(ForgeDirection.UP, 1000, true);
        SelfTest.check(f.fluid() != null && f.fluid()
            .getFluid() == FluidRegistry.LAVA && f.fill(ForgeDirection.UP, water(10), true) == 0
            && f.fill(ForgeDirection.UP, new FluidStack(FluidRegistry.LAVA, 10), true) == 10, "locked, empty, it keeps lava: water is refused");
        // Gases: GregTech's are fluids (oxygen, if there).
        net.minecraftforge.fluids.Fluid oxygen = FluidRegistry.getFluid("oxygen");
        if (oxygen != null) {
            TileFluidBarrel g = (TileFluidBarrel) barrel(at(1, 3), ModBlocks.fluidBarrel, 0);
            int put = g.fill(ForgeDirection.UP, new FluidStack(oxygen, 4000), true);
            FluidStack back = g.drain(ForgeDirection.UP, 1000, true);
            SelfTest.check(put == 4000 && back != null && back.getFluid() == oxygen && back.amount == 1000,
                "a gas (GregTech oxygen, gaseous: " + oxygen.isGaseous() + ") goes in and out the same way");
        }
    }

    void fluidHands() {
        TileFluidBarrel f = (TileFluidBarrel) barrel(at(3, 1), ModBlocks.fluidBarrel, 0);
        hold(new ItemStack(Items.water_bucket));
        TankBarrelClicks.rightClick(player, f);
        boolean emptied = player.getHeldItem() != null && player.getHeldItem()
            .getItem() == Items.bucket;
        SelfTest.check(f.amount() == 1000 && emptied, "right-click with a water bucket empties it in (" + f.amount() + " mB)");
        f.fill(ForgeDirection.UP, water(5000), true);
        TankBarrelClicks.rightClick(player, f);
        boolean full = player.getHeldItem() != null && player.getHeldItem()
            .getItem() == Items.water_bucket;
        SelfTest.check(f.amount() == 5000 && full, "right-click with an empty bucket fills it from the barrel (" + f.amount() + " left)");
        ItemStack inHand = player.getHeldItem(); // 2.32.4: the same from the mouse, on the menu's square
        TankBarrelMenu sq = (TankBarrelMenu) TankBarrelMenu.server(player, world, f.xCoord, f.yCoord, f.zCoord);
        player.inventory.setItemStack(new ItemStack(Items.water_bucket));
        sq.apply(player, BarrelMenu.DROP, 0, 0, null, null);
        boolean in = f.amount() == 6000 && player.inventory.getItemStack()
            .getItem() == Items.bucket;
        sq.apply(player, BarrelMenu.DROP, 0, 0, null, null);
        SelfTest.check(in && f.amount() == 5000 && player.inventory.getItemStack()
            .getItem() == Items.water_bucket && player.getHeldItem() == inHand, "a bucket on the mouse empties and fills on the menu's square, the hand stays as it is");
        player.inventory.setItemStack(null);
        if (Loader.isModLoaded("gregtech")) {
            ItemStack cell = gregtech.api.enums.ItemList.Large_Fluid_Cell_Steel.get(1);
            if (cell != null && cell.getItem() instanceof IFluidContainerItem) {
                hold(cell);
                TankBarrelClicks.rightClick(player, f);
                FluidStack inCell = ((IFluidContainerItem) player.getHeldItem()
                    .getItem()).getFluid(player.getHeldItem());
                int n = inCell == null ? 0 : inCell.amount;
                SelfTest.check(n > 0 && n + f.amount() == 5000, "right-click with an empty GregTech large steel cell fills it (" + n
                    + " mB in the cell, " + f.amount() + " left)");
                TankBarrelClicks.rightClick(player, f);
                inCell = ((IFluidContainerItem) player.getHeldItem()
                    .getItem()).getFluid(player.getHeldItem());
                SelfTest.check((inCell == null || inCell.amount == 0) && f.amount() == 5000, "and again with it full empties it back ("
                    + f.amount() + " mB)");
            } else SelfTest.check(false, "GregTech's large steel fluid cell is a Forge tank item");
        }
        hold(null);
    }

    void fluidUpgradeMenuPickup() {
        int[] p = at(5, 1);
        TileFluidBarrel f = (TileFluidBarrel) barrel(p, ModBlocks.fluidBarrel, 0);
        f.fill(ForgeDirection.UP, water(20_000), true);
        hold(new ItemStack(ModBlocks.barrelUpgrade, 1, 3));
        TankBarrelClicks.rightClick(player, f);
        SelfTest.check(f.tier == 0 && player.getHeldItem() != null, "an HV upgrade is refused by a Basic fluid barrel (\"" + said[0] + "\")");
        hold(new ItemStack(ModBlocks.barrelUpgrade, 1, 1));
        TankBarrelClicks.rightClick(player, f);
        SelfTest.check(f.tier == 1 && f.capacity() == 512_000 && f.amount() == 20_000 && player.getHeldItem() == null
            && world.getBlockMetadata(p[0], p[1], p[2]) == 1, "an LV Barrel Upgrade makes it LV where it stands: 512,000 mB, its water kept");
        TankBarrelMenu m = new TankBarrelMenu(player.inventory, f, world, p[0], p[1], p[2]);
        m.apply(player, BarrelMenu.LOCK, 0, 0, null, null);
        m.apply(player, BarrelMenu.VOID, 0, 0, null, null);
        m.apply(player, BarrelMenu.SKIN, 1, 0, null, null);
        NBTTagCompound st = m.state(null);
        SelfTest.check(f.locked() && f.voids() && f.skin == BarrelSkin.DARK && st.getBoolean("Locked") && st.getLong("Amount") == 20_000
            && st.hasKey("Fluid"), "its menu locks it, turns void overflow on and gives it the next look, and shows it all");
        ItemStack item = TankBarrelClicks.toItem(f);
        f.pickedUp = true;
        world.setBlockToAir(p[0], p[1], p[2]);
        NBTTagCompound tag = ItemBlockTankBarrel.tag(item);
        SelfTest.check(tag != null && tag.getLong("Amount") == 20_000 && item.getItemDamage() == 1 && BarrelSkin.of(item) == BarrelSkin.DARK
            && item.getMaxStackSize() == 1, "picked up, its item holds the 20,000 mB, its tier and its look (and doesn't stack)");
        int[] q = at(7, 1);
        world.setBlock(q[0], q[1] - 1, q[2], Blocks.stone);
        placed.add(new int[] { q[0], q[1] - 1, q[2] });
        placed.add(q);
        boolean put = item.tryPlaceItemIntoWorld(player, world, q[0], q[1] - 1, q[2], 1, 0.5F, 1F, 0.5F);
        TileEntity te = world.getTileEntity(q[0], q[1], q[2]);
        TileFluidBarrel g = te instanceof TileFluidBarrel ? (TileFluidBarrel) te : null;
        SelfTest.check(put && g != null && g.amount() == 20_000 && g.tier == 1 && g.skin == BarrelSkin.DARK && g.locked() && g.voids(),
            "placed again, it holds the same water, tier, look, lock and void setting");
    }

    /** The screenshot tool's: links the barrel there. */
    public static void linkForShots(net.minecraft.world.World w, int x, int y, int z, String name) {
        TileEntity te = w.getTileEntity(x, y, z);
        TankChannels d = TankChannels.get();
        if (te instanceof TileTankBarrel && d != null) d.join((TileTankBarrel) te, ((TileTankBarrel) te).scopeOf(null), name);
    }

    /** The menu's Link button (or Unlink, name null); returns its note. */
    String link(TileTankBarrel t, String name) {
        TankBarrelMenu m = new TankBarrelMenu(player.inventory, t, world, t.xCoord, t.yCoord, t.zCoord);
        m.apply(player, name == null ? BarrelMenu.UNLINK : BarrelMenu.LINK, 0, 0, null, name);
        return m.note;
    }

    void channels() {
        String ch = "selftest-tank";
        ForgeDirection up = ForgeDirection.UP;
        TankChannels d = TankChannels.get();
        d.channels.values()
            .removeIf(x -> x.name.startsWith("selftest-tank")); // left in the world by a run that failed or was stopped
        int[] pa = at(1, 8), pb = at(2, 8), pc = at(5, 8);
        TileFluidBarrel a = (TileFluidBarrel) barrel(pa, ModBlocks.fluidBarrel, 0), b = (TileFluidBarrel) barrel(pb, ModBlocks.fluidBarrel, 0),
            c = (TileFluidBarrel) barrel(pc, ModBlocks.fluidBarrel, 0);
        a.fill(up, water(10_000), true);
        b.fill(up, water(5000), true);
        c.fill(up, new FluidStack(FluidRegistry.LAVA, 1000), true);
        String n1 = link(a, ch), n2 = link(b, ch), n3 = link(c, ch);
        SelfTest.check(n1.isEmpty() && n2.isEmpty() && a.amount() == 15_000 && b.amount() == 15_000 && a.capacity() == 128_000
            && a.store() == b.store(), "two fluid barrels linked on one channel share 15,000 of 128,000 mB (" + a.amount() + ", " + b.amount() + ")");
        SelfTest.check(!n3.isEmpty() && c.channel()
            .isEmpty() && c.amount() == 1000, "a barrel of lava can't join it, and keeps its lava (\"" + n3 + "\")");
        b.drain(up, 4000, true);
        SelfTest.check(a.amount() == 11_000 && a.getTankInfo(up)[0].fluid.amount == 11_000, "4,000 mB drained from one is gone from the other ("
            + a.amount() + ")");
        NBTTagCompound menu = new TankBarrelMenu(player.inventory, a, world, pa[0], pa[1], pa[2]).state(player);
        SelfTest.check(ch.equals(menu.getString("Channel")) && menu.getInteger("Barrels") == 2 && menu.getTagList("Channels", 10)
            .tagCount() == 1, "the menu says its channel, its 2 barrels, and lists the team's channels");
        // Another team, and another kind, don't see it.
        String mine = a.scope;
        SelfTest.check(d.find(BlockTankBarrel.FLUID, mine, ch) != null && d.find(BlockTankBarrel.ESSENTIA, mine, ch) == null
            && d.of(BlockTankBarrel.FLUID, "someone-else")
                .isEmpty(), "another team has no such channel, nor do essentia barrels");
        // A controller beside both counts the channel once.
        int[] pk = at(1, 9);
        put(pk, ModBlocks.fluidController, 0);
        TileFluidController k = (TileFluidController) world.getTileEntity(pk[0], pk[1], pk[2]);
        FluidTankInfo[] info = k.getTankInfo(up);
        SelfTest.check(k.barrels.size() == 2 && k.stores.size() == 1 && k.holds(water(1)) == 11_000 && info.length == 1
            && info[0].capacity == 128_000 && k.drain(up, water(1000), true).amount == 1000 && a.amount() == 10_000,
            "a Fluid Controller touching both counts their channel once (" + k.holds(water(1)) + " mB)");
        // Lock and upgrade.
        link(b, null);
        SelfTest.check(b.channel()
            .isEmpty() && b.amount() == 0 && a.amount() == 10_000 && a.capacity() == 64_000 && k.getTankInfo(up).length == 2,
            "unlinked, one leaves the 10,000 mB to the other (the rest can hold it), and the controller sees both apart");
        link(b, ch);
        a.store()
            .setLocked(true);
        hold(new ItemStack(ModBlocks.barrelUpgrade, 1, 1));
        TankBarrelClicks.rightClick(player, a);
        hold(null);
        SelfTest.check(b.locked() && b.capacity() == 576_000, "a lock and an LV upgrade on one count for the channel (" + b.capacity() + " mB)");
        // More than b alone holds; then a is picked up: it takes what b can't hold.
        b.fill(up, water(290_000), true);
        long had = b.amount();
        TankBarrelClicks.pickUp(player, a, null);
        ItemStack item = take(ModBlocks.fluidBarrel);
        NBTTagCompound tag = item == null ? null : ItemBlockTankBarrel.tag(item);
        long in = tag == null ? -1 : tag.getLong("Amount");
        SelfTest.check(had == 300_000 && b.amount() == 64_000 && in == 236_000 && ch.equals(tag.getString("Channel")),
            "picked up, one takes along what the other can't hold (" + b.amount() + " + " + in + " mB) and remembers the channel");
        if (item != null) {
            world.setBlock(pa[0], pa[1] - 1, pa[2], Blocks.stone); // what the placing clicks on
            // Forge undoes this placement: the item keeps it all, the channel gets nothing.
            world.captureBlockSnapshots = true;
            boolean put = item.copy()
                .tryPlaceItemIntoWorld(player, world, pa[0], pa[1] - 1, pa[2], 1, 0.5F, 1F, 0.5F);
            world.captureBlockSnapshots = false;
            long during = b.amount();
            TileEntity te = world.getTileEntity(pa[0], pa[1], pa[2]);
            put &= te instanceof TileFluidBarrel && ((TileFluidBarrel) te).amount() == 236_000; // it stands there, not joined yet
            if (te instanceof TileTankBarrel) ((TileTankBarrel) te).pickedUp = true;
            world.capturedBlockSnapshots.clear();
            world.setBlockToAir(pa[0], pa[1], pa[2]);
            BarrelSync.flushPlaced();
            SelfTest.check(put && during == 64_000 && b.amount() == 64_000 && d.find(BlockTankBarrel.FLUID, mine, ch)
                .barrels() == 1, "a placement Forge undoes puts nothing in the channel (" + b.amount() + " mB)");
            world.captureBlockSnapshots = true;
            item.tryPlaceItemIntoWorld(player, world, pa[0], pa[1] - 1, pa[2], 1, 0.5F, 1F, 0.5F);
            world.captureBlockSnapshots = false;
            world.capturedBlockSnapshots.clear();
            BarrelSync.flushPlaced();
            te = world.getTileEntity(pa[0], pa[1], pa[2]);
            SelfTest.check(te instanceof TileFluidBarrel && ch.equals(((TileFluidBarrel) te).channel()) && b.amount() == 300_000,
                "placed again, it is back on its channel with its water (" + b.amount() + " mB)");
        }
        // Saved and loaded.
        NBTTagCompound saved = new NBTTagCompound(), tile = new NBTTagCompound();
        d.writeToNBT(saved);
        TankChannels copy = new TankChannels(TankChannels.NAME);
        copy.readFromNBT(saved);
        TankChannels.Channel cc = copy.find(BlockTankBarrel.FLUID, mine, ch);
        b.writeToNBT(tile);
        TileFluidBarrel again = new TileFluidBarrel();
        again.readFromNBT(tile);
        SelfTest.check(cc != null && cc.barrels() == 2 && cc.store.amount == 300_000 && cc.store.locked && cc.store.capacity() == 576_000
            && ch.equals(again.channel) && again.own.amount == 0, "the channel and its barrels' links are saved and loaded");
        // Cost: a linked barrel's fill and drain.
        long t0 = System.nanoTime();
        for (int i = 0; i < 100_000; i++) {
            b.fill(up, water(10), true);
            b.drain(up, 10, true);
        }
        long ns = (System.nanoTime() - t0) / 200_000;
        SelfTest.check(ns < 2000 && b.amount() == 300_000, "a fill or drain of a linked barrel costs " + ns + " ns");
        // The last ones leave: all of it stays with the last, and the channel is gone.
        TileEntity te = world.getTileEntity(pa[0], pa[1], pa[2]);
        if (te instanceof TileTankBarrel) {
            link(b, null);
            link((TileTankBarrel) te, null);
            SelfTest.check(b.amount() + ((TileTankBarrel) te).amount() == 300_000 && d.find(BlockTankBarrel.FLUID, mine, ch) == null,
                "all unlinked, the 300,000 mB are in the barrels and the channel is gone");
        }
        c.pickedUp = b.pickedUp = true;
        for (int[] p : new int[][] { pk, pa, pb, pc }) {
            TileEntity x = world.getTileEntity(p[0], p[1], p[2]);
            if (x instanceof TileTankBarrel) ((TileTankBarrel) x).pickedUp = true;
            world.setBlockToAir(p[0], p[1], p[2]);
        }
    }

    /** Takes a block's item out of the player's inventory. */
    ItemStack take(Block b) {
        for (int i = 0; i < player.inventory.mainInventory.length; i++) {
            ItemStack s = player.inventory.mainInventory[i];
            if (s != null && Block.getBlockFromItem(s.getItem()) == b) {
                player.inventory.mainInventory[i] = null;
                return s;
            }
        }
        return null;
    }

    void ae2() {
        if (!Loader.isModLoaded("appliedenergistics2")) return;
        TileFluidBarrel f = (TileFluidBarrel) barrel(at(9, 1), ModBlocks.fluidBarrel, 0);
        f.fill(ForgeDirection.UP, water(8000), true);
        SelfTest.check(Ae.check(f), "an AE2 fluid storage bus sees its 8,000 mB of water, puts 1,000 in and takes 2,500 out ("
            + f.amount() + " mB now)");
    }

    /** AE2 (only touched with it loaded): what a fluid storage bus on the barrel uses. */
    static final class Ae {

        static boolean check(TileFluidBarrel f) {
            appeng.api.networking.security.BaseActionSource src = new appeng.api.networking.security.BaseActionSource();
            appeng.util.item.AEFluidStackType type = appeng.util.item.AEFluidStackType.FLUID_STACK_TYPE;
            appeng.core.features.registries.entries.AEFluidTankHandler h = appeng.core.features.registries.entries.AEFluidTankHandler.INSTANCE;
            if (!h.canHandle(f, ForgeDirection.UP, type, src)) return false;
            appeng.me.storage.MEMonitorIFluidHandler m = new appeng.me.storage.MEMonitorIFluidHandler(f, ForgeDirection.UP);
            m.onTick(); // the bus's first look
            long seen = 0;
            for (appeng.api.storage.data.IAEFluidStack s : m.getStorageList()) seen += s.getStackSize();
            appeng.api.storage.data.IAEFluidStack left = m.injectItems(appeng.util.item.AEFluidStack.create(water(1000)),
                appeng.api.config.Actionable.MODULATE, src);
            appeng.api.storage.data.IAEFluidStack out = m.extractItems(appeng.util.item.AEFluidStack.create(water(2500)),
                appeng.api.config.Actionable.MODULATE, src);
            return seen == 8000 && (left == null || left.getStackSize() == 0) && out != null && out.getStackSize() == 2500
                && f.amount() == 6500;
        }
    }

    /** Barrel | bronze fluid pipe (joined to it); 1,000 mB of water goes into the pipe at tick 10. */
    void gtRig() {
        if (!Loader.isModLoaded("gregtech")) return;
        gtBarrel = at(1, 6);
        barrel(gtBarrel, ModBlocks.fluidBarrel, 0);
        gtPipe = at(2, 6);
        world.setBlock(gtPipe[0], gtPipe[1] - 1, gtPipe[2], Blocks.stone);
        placed.add(new int[] { gtPipe[0], gtPipe[1] - 1, gtPipe[2] });
        placed.add(gtPipe);
        ItemStack s = gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.pipeMedium,
            gregtech.api.enums.Materials.Bronze, 1);
        if (s != null) s.tryPlaceItemIntoWorld(player, world, gtPipe[0], gtPipe[1] - 1, gtPipe[2], 1, 0.5F, 1F, 0.5F);
        TileEntity te = world.getTileEntity(gtPipe[0], gtPipe[1], gtPipe[2]);
        if (te instanceof gregtech.api.interfaces.tileentity.IGregTechTileEntity
            && ((gregtech.api.interfaces.tileentity.IGregTechTileEntity) te)
                .getMetaTileEntity() instanceof gregtech.api.metatileentity.MetaPipeEntity)
            ((gregtech.api.metatileentity.MetaPipeEntity) ((gregtech.api.interfaces.tileentity.IGregTechTileEntity) te).getMetaTileEntity())
                .connect(ForgeDirection.WEST);
        SelfTest.check(te instanceof gregtech.api.interfaces.tileentity.IGregTechTileEntity, "a GregTech bronze fluid pipe was placed");
    }

    void gtCheck() {
        if (gtBarrel == null) return;
        TileEntity te = world.getTileEntity(gtBarrel[0], gtBarrel[1], gtBarrel[2]);
        long n = te instanceof TileFluidBarrel ? ((TileFluidBarrel) te).amount() : -1;
        TileEntity p = world.getTileEntity(gtPipe[0], gtPipe[1], gtPipe[2]);
        int inPipe = 0;
        if (p instanceof IFluidHandler) {
            FluidTankInfo[] info = ((IFluidHandler) p).getTankInfo(ForgeDirection.UNKNOWN);
            if (info != null) for (FluidTankInfo i : info) if (i != null && i.fluid != null) inPipe += i.fluid.amount;
        }
        SelfTest.check(filledPipe > 0 && n > 0 && n + inPipe == filledPipe, "a GregTech bronze fluid pipe delivers water into the barrel ("
            + n + " of " + filledPipe + " mB, " + inPipe + " still in the pipe)");
    }

    // ---- essentia (only loaded with Thaumcraft) ---------------------------------------------------------------------

    final class Tc {

        final thaumcraft.api.aspects.Aspect IGNIS = thaumcraft.api.aspects.Aspect.FIRE, AQUA = thaumcraft.api.aspects.Aspect.WATER;
        int[] inBarrel, inJar, outBarrel, outJar, alBarrel;
        thaumcraft.common.tiles.TileAlembic alembic;
        int pullersBefore;

        void immediate() {
            TileEssentiaBarrel e = (TileEssentiaBarrel) barrel(at(1, 10), ModBlocks.essentiaBarrel, 0);
            int left = e.addToContainer(IGNIS, 100);
            int over = e.addToContainer(IGNIS, 1000);
            SelfTest.check(left == 0 && over == 588 && e.amount() == 512 && e.capacity() == 512,
                "a Basic essentia barrel holds 512 ignis: 100 go in, then 412 of 1,000 (" + over + " back)");
            SelfTest.check(!e.doesContainerAccept(AQUA) && e.addToContainer(AQUA, 5) == 5 && e.getSuctionAmount(ForgeDirection.UP) == 0,
                "it refuses aqua while it holds ignis; full, its suction is 0");
            boolean took = e.takeFromContainer(IGNIS, 12);
            boolean tooMuch = e.takeFromContainer(IGNIS, 10_000);
            SelfTest.check(took && !tooMuch && e.containerContains(IGNIS) == 500 && e.getAspects()
                .getAmount(IGNIS) == 500 && e.getEssentiaType(ForgeDirection.NORTH) == IGNIS,
                "it gives 12 ignis to a container call, refuses more than it has, and reads 500");
            SelfTest.check(e.getSuctionAmount(ForgeDirection.UP) == 32 && e.takeEssentia(IGNIS, 20, ForgeDirection.EAST) == 20
                && e.addEssentia(IGNIS, 5, ForgeDirection.WEST) == 5 && e.amount() == 485,
                "as a transport: suction 32 (a jar's), 20 out and 5 in through its sides");
            e.store().setLocked(true);
            SelfTest.check(e.getSuctionAmount(ForgeDirection.UP) == 64 && e.getSuctionType(ForgeDirection.UP) == IGNIS,
                "locked, its suction is a labelled jar's: 64 for ignis");
            e.store().setLocked(false);
            // Phials by hand.
            hold(new ItemStack(thaumcraft.common.config.ConfigItems.itemEssence, 1, 0));
            TankBarrelClicks.rightClick(player, e);
            ItemStack ph = player.getHeldItem();
            thaumcraft.api.aspects.AspectList in = ph == null ? null : ((thaumcraft.api.aspects.IEssentiaContainerItem) ph.getItem()).getAspects(ph);
            SelfTest.check(ph != null && ph.getItemDamage() == 1 && in != null && in.getAmount(IGNIS) == 8 && e.amount() == 477,
                "right-click with an empty phial fills it with 8 ignis (" + e.amount() + " left)");
            TankBarrelClicks.rightClick(player, e);
            SelfTest.check(player.getHeldItem() != null && player.getHeldItem()
                .getItemDamage() == 0 && e.amount() == 485, "and with the full phial puts the 8 back");
            TankBarrelMenu sq = (TankBarrelMenu) TankBarrelMenu.server(player, world, e.xCoord, e.yCoord, e.zCoord);
            player.inventory.setItemStack(new ItemStack(thaumcraft.common.config.ConfigItems.itemEssence, 1, 0));
            sq.apply(player, BarrelMenu.DROP, 0, 0, null, null);
            ItemStack filled = player.inventory.getItemStack();
            boolean named = filled != null && filled.getItemDamage() == 1 && "ignis".equals(Essence.tag(filled)) && e.amount() == 477;
            sq.apply(player, BarrelMenu.DROP, 0, 0, null, null);
            SelfTest.check(named && player.inventory.getItemStack()
                .getItemDamage() == 0 && e.amount() == 485, "a phial on the mouse fills and empties on the menu's square");
            player.inventory.setItemStack(null);
            hold(null);
            // The infusion matrix draws from it, as from the jars round an altar.
            int[] mp = at(4, 10);
            put(mp, thaumcraft.common.config.ConfigBlocks.blockStoneDevice, 2);
            TileEntity matrix = world.getTileEntity(mp[0], mp[1], mp[2]);
            int drawn = 0;
            for (int i = 0; i < 5; i++)
                if (thaumcraft.common.lib.events.EssentiaHandler.drainEssentia(matrix, IGNIS, ForgeDirection.UNKNOWN, 12)) drawn++;
            SelfTest.check(matrix instanceof thaumcraft.common.tiles.TileInfusionMatrix && drawn == 5 && e.amount() == 480,
                "a runic infusion matrix 3 blocks away draws 5 ignis from it, one at a time, as from a jar (" + drawn + ", "
                    + e.amount() + " left)");
            // Valier Essentia Tubes and Thaumic Energistics see it.
            SelfTest.check(com.valier.tweaks.pipe.EssentiaMover.isTarget(e, ForgeDirection.WEST), "a Valier Essentia Tube joins it");
            if (Loader.isModLoaded("thaumicenergistics")) SelfTest.check(The.check(e, IGNIS),
                "Thaumic Energistics may fill and drain it: 20 in (it has room for 32), 50 refused past the room, 30 out, capacity 512 ("
                + e.amount() + " left)");
            // Upgrade and pick-up.
            long had = e.amount();
            hold(new ItemStack(ModBlocks.barrelUpgrade, 1, 1));
            TankBarrelClicks.rightClick(player, e);
            SelfTest.check(e.tier == 1 && e.capacity() == 4096 && e.amount() == had, "an LV Barrel Upgrade makes it hold 4,096 essentia, its "
                + "ignis kept (" + e.amount() + ")");
            ItemStack item = TankBarrelClicks.toItem(e);
            e.pickedUp = true;
            int[] p = at(1, 10);
            world.setBlockToAir(p[0], p[1], p[2]);
            int[] q = at(1, 12);
            world.setBlock(q[0], q[1] - 1, q[2], Blocks.stone);
            placed.add(new int[] { q[0], q[1] - 1, q[2] });
            placed.add(q);
            item.tryPlaceItemIntoWorld(player, world, q[0], q[1] - 1, q[2], 1, 0.5F, 1F, 0.5F);
            TileEntity te = world.getTileEntity(q[0], q[1], q[2]);
            SelfTest.check(te instanceof TileEssentiaBarrel && ((TileEssentiaBarrel) te).amount() == had && ((TileEssentiaBarrel) te).aspect() == IGNIS
                && ((TileEssentiaBarrel) te).tier == 1, "picked up and placed again, it holds the same " + had + " ignis at LV");
        }

        /** 2.17.0: essentia barrels on one channel. */
        void linked() {
            String ch = "selftest-tank-e";
            int[] pa = at(12, 1), pb = at(14, 1);
            TileEssentiaBarrel a = (TileEssentiaBarrel) barrel(pa, ModBlocks.essentiaBarrel, 0),
                b = (TileEssentiaBarrel) barrel(pb, ModBlocks.essentiaBarrel, 0);
            a.addToContainer(IGNIS, 100);
            String n1 = link(a, ch), n2 = link(b, ch);
            SelfTest.check(n1.isEmpty() && n2.isEmpty() && b.containerContains(IGNIS) == 100 && b.capacity() == 1024
                && !b.doesContainerAccept(AQUA) && b.getSuctionType(ForgeDirection.UP) == IGNIS && b.takeFromContainer(IGNIS, 30)
                && a.amount() == 70 && a.getAspects()
                    .getAmount(IGNIS) == 70, "two essentia barrels linked on one channel share their ignis: 30 taken from one leave 70 in both ("
                        + a.amount() + ", " + b.amount() + ")");
            link(a, null);
            link(b, null);
            SelfTest.check(a.amount() + b.amount() == 70, "unlinked, the 70 ignis are still there");
            for (int[] p : new int[][] { pa, pb }) {
                ((TileTankBarrel) world.getTileEntity(p[0], p[1], p[2])).pickedUp = true;
                world.setBlockToAir(p[0], p[1], p[2]);
            }
        }

        /** The rigs the next {@value #TICKS} ticks run. */
        void build() {
            pullersBefore = BarrelSync.pullers();
            // In: a plain jar of 20 ignis, a TC tube over it, a locked (labelled-jar suction) barrel beside the tube.
            inJar = at(7, 10);
            jar(inJar, IGNIS, 20, null);
            put(up(inJar, 1), thaumcraft.common.config.ConfigBlocks.blockTube, 0);
            inBarrel = up(at(8, 10), 1);
            TileEssentiaBarrel a = (TileEssentiaBarrel) barrel(inBarrel, ModBlocks.essentiaBarrel, 0);
            a.store().what = IGNIS;
            a.store().locked = true;
            a.store()
                .changed();
            // Out: an unlocked barrel of 40 ignis beside a TC tube over an ignis-labelled jar.
            outJar = at(11, 10);
            jar(outJar, null, 0, IGNIS);
            put(up(outJar, 1), thaumcraft.common.config.ConfigBlocks.blockTube, 0);
            outBarrel = up(at(12, 10), 1);
            TileEssentiaBarrel b = (TileEssentiaBarrel) barrel(outBarrel, ModBlocks.essentiaBarrel, 0);
            b.insert(IGNIS, 40, false);
            // An alembic (facing north) with 10 ignis, the barrel on its east side.
            int[] al = at(7, 14);
            put(al, thaumcraft.common.config.ConfigBlocks.blockMetalDevice, 1);
            TileEntity ate = world.getTileEntity(al[0], al[1], al[2]);
            if (ate instanceof thaumcraft.common.tiles.TileAlembic) {
                alembic = (thaumcraft.common.tiles.TileAlembic) ate;
                alembic.facing = 2;
                alembic.aspect = IGNIS;
                alembic.amount = 10;
            }
            alBarrel = at(8, 14);
            barrel(alBarrel, ModBlocks.essentiaBarrel, 0);
            // A lone barrel: never on the pull list.
            barrel(at(12, 14), ModBlocks.essentiaBarrel, 0);
        }

        void later() {
            SelfTest.check(BarrelSync.pullers() - pullersBefore == 3, "only the three essentia barrels beside a TC tube or alembic draw "
                + "each 5 ticks; a lone one never ticks (" + (BarrelSync.pullers() - pullersBefore) + ")");
            long a = amount(inBarrel);
            int j = jarAmount(inJar);
            SelfTest.check(a == 20 && j == 0, "a locked barrel draws a jar's 20 ignis through a TC tube, as a labelled jar would (" + a
                + " in the barrel, " + j + " left in the jar)");
            long b = amount(outBarrel);
            int k = jarAmount(outJar);
            SelfTest.check(k > 0 && b < 40, "a labelled jar draws ignis out of a barrel through a TC tube (" + k + " in the jar, " + b
                + " left in the barrel)");
            long c = amount(alBarrel);
            SelfTest.check(alembic != null && c > 0 && c + alembic.amount == 10, "a barrel beside an alembic draws its ignis (" + c
                + " in the barrel, " + (alembic == null ? -1 : alembic.amount) + " left)");
        }

        void jar(int[] p, thaumcraft.api.aspects.Aspect a, int n, thaumcraft.api.aspects.Aspect label) {
            put(p, thaumcraft.common.config.ConfigBlocks.blockJar, 0);
            TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
            if (!(te instanceof thaumcraft.common.tiles.TileJarFillable)) return;
            thaumcraft.common.tiles.TileJarFillable j = (thaumcraft.common.tiles.TileJarFillable) te;
            if (a != null) {
                j.aspect = a;
                j.amount = n;
            }
            j.aspectFilter = label;
        }

        int jarAmount(int[] p) {
            TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
            return te instanceof thaumcraft.common.tiles.TileJarFillable ? ((thaumcraft.common.tiles.TileJarFillable) te).amount : -1;
        }
    }

    /** Thaumic Energistics (only touched with it loaded): what its essentia storage bus does to a container. */
    static final class The {

        static boolean check(TileEssentiaBarrel e, thaumcraft.api.aspects.Aspect a) {
            thaumicenergistics.common.integration.tc.EssentiaTileContainerHelper h = thaumicenergistics.common.integration.tc.EssentiaTileContainerHelper.INSTANCE;
            long before = e.amount();
            boolean may = h.perms.canInjectToAspectContainerTile(e) && h.perms.canExtractFromAspectContainerTile(e);
            long in = h.injectEssentiaIntoContainer(e, 20, a, appeng.api.config.Actionable.MODULATE); // 480 of 512: room for 32
            long past = h.injectEssentiaIntoContainer(e, 50, a, appeng.api.config.Actionable.SIMULATE);
            long out = h.extractFromContainer(e, 30, a, appeng.api.config.Actionable.MODULATE);
            return may && in == 20 && past == 12 && out == 30 && h.getContainerCapacity(e) == 512 && e.amount() == before - 10;
        }
    }

    // ---- helpers ------------------------------------------------------------------------------------------------------

    int[] at(int dx, int dz) {
        return new int[] { bx + dx, y, bz + dz };
    }

    static int[] up(int[] p, int dy) {
        return new int[] { p[0], p[1] + dy, p[2] };
    }

    void put(int[] p, Block b, int meta) {
        world.setBlock(p[0], p[1], p[2], b, meta, 3);
        placed.add(p);
    }

    TileTankBarrel barrel(int[] p, Block b, int tier) {
        put(p, b, tier);
        TileTankBarrel t = (TileTankBarrel) world.getTileEntity(p[0], p[1], p[2]);
        t.owner = OWNER;
        return t;
    }

    long amount(int[] p) {
        TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
        return te instanceof TileTankBarrel ? ((TileTankBarrel) te).amount() : -1;
    }

    void hold(ItemStack s) {
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, s);
    }

    void clear() {
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) for (int yy = y - 1; yy < y + 3; yy++) {
            TileEntity te = world.getTileEntity(x, yy, z);
            if (te instanceof TileTankBarrel) ((TileTankBarrel) te).pickedUp = true; // no drops
            if (!world.isAirBlock(x, yy, z)) world.setBlockToAir(x, yy, z);
        }
        placed.clear();
        for (Object o : world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(bx - 2, y - 3, bz - 2, bx + 18, y + 6, bz + 18)))
            ((net.minecraft.entity.Entity) o).setDead();
    }
}
