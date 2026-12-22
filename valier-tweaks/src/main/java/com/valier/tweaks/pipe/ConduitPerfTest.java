package com.valier.tweaks.pipe;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.storage.TileFluidBarrel;
import com.valier.tweaks.storage.TileTankBarrel;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code valiertweaks selftest conduitperf} (2.16.0): what conduits cost, as {@code pipeperf} measures pipes. 512 rigs
 * in a 4 by 4 chunk corner, each a chest and a conduit and a conduit and a chest, with a fluid barrel on top of each
 * conduit, so every rig works its items lane and its fluids lane: 256 moving all the time (Basic: cobblestone and
 * water), 128 with nothing to move (Elite, empty: they should sleep), 128 Request faces already stocked (items and
 * water). 1,024 working faces, as pipeperf has. After 100 ticks to settle, 200 are measured, against the same limit (1 ms
 * a tick). Then the time to find the networks again: a 32 by 32 field of 1,024 conduits (three lanes each) against the
 * same field of item pipes.
 */
public final class ConduitPerfTest { // public: Forge calls its tick handler from another class loader

    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 48) << 4, bz = (SelfTest.CZ + 52) << 4;
    int y, ticks, rigs;

    public void start() {
        for (int cx = -1; cx < 5; cx++) for (int cz = -1; cz < 5; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz);
        y = world.getHeightValue(bx + 8, bz + 8) + 1;
        clear();
        for (int row = 0; row < 32; row++) for (int col = 0; col < 16; col++) {
            rig(bx + col * 4, bz + row * 2, rigs < 256 ? 0 : rigs < 384 ? 1 : 2);
            rigs++;
        }
        SelfTest.log("conduitperf: built " + rigs + " rigs; settling 100 ticks, then measuring 200");
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    /** kind 0: moving (Basic, a full chest and barrel); 1: nothing to move (Elite, empty); 2: Request faces stocked. */
    void rig(int x, int z, int kind) {
        world.setBlock(x, y, z, Blocks.chest);
        world.setBlock(x + 3, y, z, Blocks.chest);
        TileEntity ta = world.getTileEntity(x, y, z), tb = world.getTileEntity(x + 3, y, z);
        if (!(ta instanceof IInventory) || !(tb instanceof IInventory)) return;
        IInventory a = (IInventory) ta, b = (IInventory) tb;
        TileFluidBarrel fa = barrel(x + 1, z), fb = barrel(x + 2, z);
        int tier = kind == 0 ? PipeTier.BASIC : PipeTier.ELITE;
        TileConduit c1 = place(x + 1, z, tier), c2 = place(x + 2, z, tier);
        if (c1 == null || c2 == null || fa == null || fb == null) return;
        int w = ForgeDirection.WEST.ordinal(), e = ForgeDirection.EAST.ordinal(), up = ForgeDirection.UP.ordinal();
        TilePipe i1 = c1.lane(PipeKind.ITEM), f1 = c1.lane(PipeKind.FLUID), i2 = c2.lane(PipeKind.ITEM), f2 = c2.lane(PipeKind.FLUID);
        if (kind == 0) {
            for (int i = 0; i < a.getSizeInventory(); i++) a.setInventorySlotContents(i, new ItemStack(Blocks.cobblestone, 64));
            fa.fill(ForgeDirection.UNKNOWN, new FluidStack(FluidRegistry.WATER, 64000), true);
            set(i1, w, FaceMode.EXTRACT);
            set(f1, up, FaceMode.EXTRACT);
            set(i2, e, FaceMode.INSERT);
            set(f2, up, FaceMode.INSERT);
        } else if (kind == 1) {
            set(i1, w, FaceMode.EXTRACT);
            set(f1, up, FaceMode.EXTRACT);
            set(i2, e, FaceMode.INSERT);
            set(f2, up, FaceMode.INSERT);
        } else {
            a.setInventorySlotContents(0, new ItemStack(Blocks.dirt, 64));
            b.setInventorySlotContents(0, new ItemStack(Blocks.dirt, 16));
            fa.fill(ForgeDirection.UNKNOWN, new FluidStack(FluidRegistry.WATER, 8000), true);
            fb.fill(ForgeDirection.UNKNOWN, new FluidStack(FluidRegistry.WATER, 1000), true);
            FaceConfig f = i2.face(e);
            f.allow.set(0, new ItemStack(Blocks.dirt));
            f.allow.setCount(0, 16);
            set(i2, e, FaceMode.REQUEST);
            FaceConfig g = f2.face(up);
            g.allow.set(0, new ItemStack(net.minecraft.init.Items.water_bucket));
            g.allow.setCount(0, 1000);
            set(f2, up, FaceMode.REQUEST);
        }
    }

    TileFluidBarrel barrel(int x, int z) {
        world.setBlock(x, y + 1, z, ModBlocks.fluidBarrel, 0, 2);
        TileEntity te = world.getTileEntity(x, y + 1, z);
        return te instanceof TileFluidBarrel ? (TileFluidBarrel) te : null;
    }

    TileConduit place(int x, int z, int tier) {
        world.setBlock(x, y, z, ModBlocks.conduit, tier, 2);
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileConduit)) return null;
        ((TileConduit) te).setOwner(ConduitSelfTest.OWNER, "ConduitTester");
        ((TileConduit) te).updateConnections();
        return (TileConduit) te;
    }

    void set(TilePipe p, int side, FaceMode m) {
        p.conduit()
            .updateConnections();
        FaceConfig f = p.face(side);
        if (f == null) return;
        f.mode = m;
        p.faceChanged();
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ticks++;
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 4, (bz >> 4) + 4);
        if (ticks == 100) {
            PipeNetworks.resetStats();
            return;
        }
        if (ticks < 300) return;
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        try {
            java.util.List<String> stats = PipeNetworks.stats();
            for (String s : stats) SelfTest.log("conduitperf: " + s);
            double msTotal = Double.parseDouble(stats.get(2)
                .replaceAll("[^0-9.]", ""));
            double perTick = msTotal / 200.0;
            SelfTest.log(String.format("conduitperf: %.3f ms a tick on pipes for 1,024 working conduit faces (%.1f µs a face a tick)",
                perTick, perTick * 1000 / 1024));
            SelfTest.check(perTick < 1.0, String.format("1,024 working conduit faces (items and fluids lanes) cost under 1 ms a tick (%.3f ms)",
                perTick));
            SelfTest.check(stats.get(0)
                .contains("waiting"), "the idle conduit faces are asleep: " + stats.get(0));
            long moved = movedSample();
            SelfTest.check(moved > 0, "the moving rigs moved items and water while measured (" + moved + " mB of water in a sample barrel)");
            clear();
            double conduits = field(ModBlocks.conduit), pipes = field(ModBlocks.itemPipe);
            SelfTest.log(String.format("conduitperf: finding the networks of 1,024 conduits took %.2f ms; 1,024 item pipes %.2f ms", conduits,
                pipes));
            SelfTest.check(conduits < 50 && conduits < pipes * 4 + 2, String.format("a field of 1,024 conduits (three lanes each) is found "
                + "again in under 50 ms and under 4 x the time of 1,024 pipes (%.2f ms against %.2f ms)", conduits, pipes));
        } catch (Throwable t) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] conduitperf threw", t);
            SelfTest.check(false, "conduitperf ran without an exception (" + t + ")");
        } finally {
            clear();
            SelfTest.summary();
        }
    }

    /** Water in the first moving rig's far barrel. */
    long movedSample() {
        TileEntity te = world.getTileEntity(bx + 2, y + 1, bz);
        return te instanceof TileTankBarrel ? ((TileTankBarrel) te).amount() : -1;
    }

    /** A 32 x 32 field of a pipe block; the ms its networks took to find. Cleared after. */
    double field(Block b) {
        for (int x = 0; x < 32; x++) for (int z = 0; z < 32; z++) {
            world.setBlock(bx + x, y, bz + z, b, PipeTier.BASIC, 2);
            TileEntity te = world.getTileEntity(bx + x, y, bz + z);
            if (te instanceof TileConduit) ((TileConduit) te).setOwner(ConduitSelfTest.OWNER, "ConduitTester");
            else if (te instanceof TilePipe) BlockPipe.setOwner((TilePipe) te, ConduitSelfTest.OWNER, "ConduitTester");
        }
        for (int x = 0; x < 32; x++) for (int z = 0; z < 32; z++) TilePipe.refresh(world.getTileEntity(bx + x, y, bz + z));
        PipeNetworks.rebuildNow(world); // what placing them marked
        for (int x = 0; x < 32; x++) for (int z = 0; z < 32; z++) PipeNetworks.dirty(world, bx + x, y, bz + z);
        double ms = PipeNetworks.rebuildNow(world) / 1e6;
        PipeNetwork n = PipeNetworks.networkAt(world, bx, y, bz);
        SelfTest.log("conduitperf: the " + b.getLocalizedName() + " field is one network of " + (n == null ? 0 : n.pipeCount()));
        for (int x = 0; x < 32; x++) for (int z = 0; z < 32; z++) world.setBlock(bx + x, y, bz + z, Blocks.air, 0, 2);
        PipeNetworks.rebuildNow(world);
        return ms;
    }

    void clear() {
        for (int x = bx; x < bx + 64; x++) for (int z = bz; z < bz + 64; z++) for (int yy = y; yy <= y + 1; yy++) {
            TileEntity te = world.getTileEntity(x, yy, z);
            if (te instanceof IInventory) {
                IInventory i = (IInventory) te;
                for (int s = 0; s < i.getSizeInventory(); s++) i.setInventorySlotContents(s, null);
            }
            if (te instanceof TileTankBarrel) ((TileTankBarrel) te).pickedUp = true;
            if (!world.isAirBlock(x, yy, z)) world.setBlock(x, yy, z, Blocks.air, 0, 2);
        }
    }
}
