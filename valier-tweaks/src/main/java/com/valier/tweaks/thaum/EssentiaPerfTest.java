package com.valier.tweaks.thaum;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.BlockPipe;
import com.valier.tweaks.pipe.FaceConfig;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.PipeNetworks;
import com.valier.tweaks.pipe.PipeTier;
import com.valier.tweaks.pipe.TilePipe;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.tiles.TileJarFillable;

/**
 * 2.8.0, {@code valiertweaks selftest essentiaperf}: what Essentia Tubes cost, as pipeperf measures pipes. 512 rigs (jar,
 * tube, tube, jar): 256 shuffling ignis back and forth for ever (Basic, Push/Pull on both jars), 128 with nothing to
 * move (Elite, empty jars: they should sleep), 128 Request faces already stocked. 1,024 faces. After 100 ticks to
 * settle, 200 ticks are measured and checked against 1 ms a tick.
 */
public final class EssentiaPerfTest { // public: Forge calls its tick handler from another class loader

    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 24) << 4, bz = (SelfTest.CZ + 6) << 4;
    int y, ticks;
    final List<int[]> placed = new ArrayList<>();

    public void start() {
        for (int cx = -1; cx < 5; cx++) for (int cz = -1; cz < 5; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz);
        y = world.getHeightValue(bx + 8, bz + 8) + 1;
        int rigs = 0;
        for (int row = 0; row < 32; row++) for (int col = 0; col < 16; col++) {
            rig(bx + col * 4, bz + row * 2, rigs < 256 ? 0 : rigs < 384 ? 1 : 2);
            rigs++;
        }
        SelfTest.log("essentiaperf: built " + rigs + " rigs; settling 100 ticks, then measuring 200");
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    TileJarFillable jar(int x, int z, Aspect a, int n) {
        world.setBlock(x, y, z, ConfigBlocks.blockJar, 0, 2);
        placed.add(new int[] { x, y, z });
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileJarFillable)) return null;
        TileJarFillable j = (TileJarFillable) te;
        if (a != null) {
            j.aspect = a;
            j.amount = n;
        }
        return j;
    }

    TilePipe place(int x, int z, int tier) {
        world.setBlock(x, y, z, ModBlocks.essentiaPipe, tier, 2);
        placed.add(new int[] { x, y, z });
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TilePipe)) return null;
        BlockPipe.setOwner((TilePipe) te, EssentiaSelfTest.OWNER, "EssentiaTester");
        ((TilePipe) te).updateConnections();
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

    void rig(int x, int z, int kind) {
        if (jar(x, z, kind == 1 ? null : kind == 0 ? Aspect.FIRE : Aspect.WATER, 64) == null
            | jar(x + 3, z, kind == 2 ? Aspect.WATER : null, 16) == null) return;
        TilePipe p1 = place(x + 1, z, kind == 0 ? PipeTier.BASIC : PipeTier.ELITE), p2 = place(x + 2, z, kind == 0 ? PipeTier.BASIC : PipeTier.ELITE);
        if (p1 == null || p2 == null) return;
        if (kind == 0) {
            set(p1, ForgeDirection.WEST, FaceMode.PUSH_PULL);
            set(p2, ForgeDirection.EAST, FaceMode.PUSH_PULL);
        } else if (kind == 1) {
            set(p1, ForgeDirection.WEST, FaceMode.EXTRACT);
            set(p2, ForgeDirection.EAST, FaceMode.INSERT);
        } else {
            FaceConfig f = set(p2, ForgeDirection.EAST, FaceMode.REQUEST);
            if (f != null) {
                f.allow.set(0, EssentiaSelfTest.crystal(Aspect.WATER));
                f.allow.setCount(0, 16);
                p2.faceChanged();
            }
        }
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
            List<String> stats = PipeNetworks.stats();
            for (String s : stats) SelfTest.log("essentiaperf: " + s);
            double msTotal = Double.parseDouble(stats.get(2)
                .replaceAll("[^0-9.]", ""));
            double perTick = msTotal / 200.0;
            SelfTest.log(String.format("essentiaperf: %.3f ms a tick on tubes for 1,024 working faces (%.1f µs a face a tick)",
                perTick, perTick * 1000 / 1024));
            SelfTest.check(perTick < 1.0, String.format("1,024 working Essentia Tube faces cost under 1 ms a tick (%.3f ms)", perTick));
            SelfTest.check(stats.get(0)
                .contains("waiting"), "the idle faces are asleep: " + stats.get(0));
            int moving = 0;
            for (int row = 0; row < 16; row++) for (int col = 0; col < 16; col++) {
                TileEntity a = world.getTileEntity(bx + col * 4, y, bz + row * 2), b = world.getTileEntity(bx + col * 4 + 3, y, bz + row * 2);
                if (a instanceof TileJarFillable && b instanceof TileJarFillable
                    && ((TileJarFillable) a).amount + ((TileJarFillable) b).amount == 64) moving++;
            }
            SelfTest.check(moving == 256, "the 256 shuffling rigs kept all their 64 ignis between their two jars (" + moving + ")");
        } catch (Throwable t) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] essentiaperf threw", t);
            SelfTest.check(false, "essentiaperf ran without an exception (" + t + ")");
        } finally {
            for (int i = placed.size() - 1; i >= 0; i--) world.setBlockToAir(placed.get(i)[0], placed.get(i)[1], placed.get(i)[2]);
            SelfTest.summary();
        }
    }
}
