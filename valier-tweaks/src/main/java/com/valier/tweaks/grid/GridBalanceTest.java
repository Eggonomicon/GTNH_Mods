package com.valier.tweaks.grid;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.tileentity.IBasicEnergyContainer;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;

/**
 * {@code valiertweaks selftest gridbalance} (2.4.5): where a Grid's EU goes, measured against a source, over 60 s. A
 * live report: "1 LV machine drained reserves quickly" and "plugs didn't send power to cables to power machines".
 * <p>
 * Each source feeds its plug as a GregTech LV battery buffer with two batteries does (32 V, 2 A a tick, through
 * {@code injectEnergyUnits}), and counts only what the plug takes: that is what the source loses.
 * <ul>
 * <li>A, an idle machine (an LV hull): the source loses exactly what the plug holds plus what the hull stored, and once
 * the hull is full the plug takes nothing more.</li>
 * <li>B, a working LV electric furnace: what left the source, less what the plug still holds, is what the furnace
 * stored plus what it used while smelting (its EU/t on each working tick).</li>
 * <li>C, plugs and nothing else (no point, no cell): they fill their own small buffers (4 ticks each) and stop. A plug
 * limited to 64 EU/t takes no more in a tick; one set under a single packet (16 EU/t at 32 V) takes one packet, where
 * before 2.4.5 it took nothing at all.</li>
 * <li>D, an idle hull and a cell: the rest is stored in the cell, none lost.</li>
 * <li>E, a loop: a cell, and a point whose GregTech tin cable goes back into a plug of the same network. Before 2.4.5
 * the cell fed the point, the cable handed it back to the plug less its loss (1 EU an amp), and the plug's surplus went
 * back into the cell: about 4 EU a tick lost for ever with nothing running. Now nothing goes round.</li>
 * </ul>
 */
public final class GridBalanceTest { // public: Forge calls its tick handler from another class loader

    static final UUID OWNER = GridSelfTest.OWNER;
    static final String SCOPE = GridSelfTest.SCOPE;
    static final int RUN = 1200, LV = 0;
    static final long LOOP_EU = 100_000;

    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 20) << 4, bz = (SelfTest.CZ + 18) << 4;
    final List<int[]> placed = new ArrayList<>();
    FakePlayer player;
    int y, ticks;
    TileGridPlug plugA, plugB, plugC1, plugC2, plugC3, plugD, plugE;
    TileGridCell cellD, cellE;
    TileEntity hullA, furnaceB, hullD, cableE;
    long srcA, srcB, srcC, srcD, srcLateA, srcLateC, maxTickC2, maxTickC3, usedB, startHullA, startFurnaceB, startHullD;
    int workingTicks;

    public void start() {
        for (int cx = -1; cx < 3; cx++)
            for (int cz = -1; cz < 3; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz);
        player = FakePlayerFactory.get(world, new GameProfile(OWNER, "GridBalanceTester"));
        y = world.getHeightValue(bx + 8, bz + 8) + 2;
        // A: plug -> point -> idle LV hull
        plugA = grid(ModBlocks.gridPlug, bx + 1, bz + 1, "bal-a");
        TileGridPoint pa = grid(ModBlocks.gridPoint, bx + 3, bz + 1, "bal-a");
        hullA = machine(ItemList.Hull_LV.get(1), bx + 4, bz + 1);
        // B: plug -> point -> LV electric furnace smelting cobblestone
        plugB = grid(ModBlocks.gridPlug, bx + 1, bz + 4, "bal-b");
        TileGridPoint pb = grid(ModBlocks.gridPoint, bx + 3, bz + 4, "bal-b");
        furnaceB = machine(ItemList.Machine_LV_E_Furnace.get(1), bx + 4, bz + 4);
        MTEBasicMachine m = basic(furnaceB);
        if (m != null) ((IGregTechTileEntity) furnaceB).setInventorySlotContents(m.getInputSlot(), new ItemStack(Blocks.cobblestone, 64));
        // C: three plugs, nothing else; the second limited to 64 EU/t (2 A) and offered 4 A, the third set to 16 EU/t
        // (under one 32 V packet: before 2.4.5 it took nothing at all)
        plugC1 = grid(ModBlocks.gridPlug, bx + 1, bz + 7, "bal-c");
        plugC2 = grid(ModBlocks.gridPlug, bx + 3, bz + 7, "bal-c");
        plugC2.limit = 64;
        plugC3 = grid(ModBlocks.gridPlug, bx + 5, bz + 7, "bal-c");
        plugC3.limit = 16;
        // D: plug -> point -> idle hull, and a cell
        plugD = grid(ModBlocks.gridPlug, bx + 1, bz + 10, "bal-d");
        TileGridPoint pd = grid(ModBlocks.gridPoint, bx + 3, bz + 10, "bal-d");
        hullD = machine(ItemList.Hull_LV.get(1), bx + 4, bz + 10);
        cellD = grid(ModBlocks.gridCell, bx + 6, bz + 10, "bal-d");
        // E: a point, a tin cable, a plug of the same network: a loop
        plugE = grid(ModBlocks.gridPlug, bx + 1, bz + 13, "bal-e");
        cableE = cable(bx + 2, bz + 13);
        TileGridPoint pe = grid(ModBlocks.gridPoint, bx + 3, bz + 13, "bal-e");
        cellE = grid(ModBlocks.gridCell, bx + 6, bz + 13, "bal-e");
        cellE.stored = LOOP_EU;
        GridEnergy.connectCables(plugE, null);
        GridEnergy.connectCables(pe, null);
        for (TileGrid t : new TileGrid[] { pa, pb, pd, pe }) t.nearDirty = true;
        startHullA = stored(hullA);
        startFurnaceB = stored(furnaceB);
        startHullD = stored(hullD);
        SelfTest.log("gridbalance: five Grid networks built (idle hull, working furnace, plugs only, a cell, a loop); "
            + RUN + " ticks");
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    <T extends TileGrid> T grid(net.minecraft.block.Block b, int x, int z, String net) {
        world.setBlock(x, y, z, b, LV, 3);
        placed.add(new int[] { x, y, z });
        @SuppressWarnings("unchecked")
        T t = (T) world.getTileEntity(x, y, z);
        t.setOwner(OWNER);
        GridNets.link(t, SCOPE, net);
        return t;
    }

    TileEntity machine(ItemStack s, int x, int z) {
        world.setBlock(x, y - 1, z, Blocks.stone);
        world.setBlockToAir(x, y, z);
        s.tryPlaceItemIntoWorld(player, world, x, y - 1, z, 1, 0.5F, 1F, 0.5F);
        placed.add(new int[] { x, y, z });
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof IGregTechTileEntity) ((IGregTechTileEntity) te).setFrontFacing(ForgeDirection.EAST);
        return te;
    }

    TileEntity cable(int x, int z) {
        world.setBlock(x, y - 1, z, Blocks.stone);
        world.setBlockToAir(x, y, z);
        ItemStack s = gregtech.api.util.GTOreDictUnificator
            .get(gregtech.api.enums.OrePrefixes.cableGt01, gregtech.api.enums.Materials.Tin, 1);
        if (s != null) s.tryPlaceItemIntoWorld(player, world, x, y - 1, z, 1, 0.5F, 1F, 0.5F);
        placed.add(new int[] { x, y, z });
        return world.getTileEntity(x, y, z);
    }

    static MTEBasicMachine basic(TileEntity te) {
        return te instanceof IGregTechTileEntity && ((IGregTechTileEntity) te).getMetaTileEntity() instanceof MTEBasicMachine
            ? (MTEBasicMachine) ((IGregTechTileEntity) te).getMetaTileEntity()
            : null;
    }

    static long stored(TileEntity te) {
        return te instanceof IBasicEnergyContainer ? ((IBasicEnergyContainer) te).getStoredEU() : 0;
    }

    /** A GregTech LV source with two batteries, into a plug: EU the plug took (what the source lost). */
    static long feed(TileGridPlug p) {
        return p.injectEnergyUnits(ForgeDirection.UP, 32, 2) * 32;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) { // after the machines worked this tick
            if (ticks > 0 && furnaceB != null && ((IGregTechTileEntity) furnaceB).isActive()) {
                MTEBasicMachine m = basic(furnaceB);
                if (m != null && m.mEUt > 0) {
                    usedB += m.mEUt;
                    workingTicks++;
                }
            }
            return;
        }
        ticks++;
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 2, (bz >> 4) + 2);
        if (ticks <= RUN) {
            long a = feed(plugA), c1 = feed(plugC1), c2 = plugC2.injectEnergyUnits(ForgeDirection.UP, 32, 4) * 32,
                c3 = feed(plugC3);
            srcA += a;
            srcB += feed(plugB);
            srcC += c1 + c2 + c3;
            srcD += feed(plugD);
            maxTickC2 = Math.max(maxTickC2, c2);
            maxTickC3 = Math.max(maxTickC3, c3);
            if (ticks > RUN - 100) {
                srcLateA += a;
                srcLateC += c1 + c2 + c3;
            }
            return;
        }
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        try {
            check();
        } catch (Throwable e) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] gridbalance threw", e);
            SelfTest.check(false, "gridbalance ran without an exception (" + e + ")");
        } finally {
            clear();
            SelfTest.summary();
        }
    }

    void check() {
        long hullA1 = stored(hullA) - startHullA;
        SelfTest.check(
            srcA > 0 && srcA == plugA.eu + hullA1,
            String.format(
                "A, an idle LV machine: the source lost exactly what the hull stored plus what the plug holds (%,d = %,d + %,d EU)",
                srcA,
                hullA1,
                plugA.eu));
        IBasicEnergyContainer h = (IBasicEnergyContainer) hullA;
        SelfTest.check(
            srcLateA == 0 && h.getStoredEU() >= h.getEUCapacity() - 32,
            "A: once the hull is full nothing more leaves the source (" + srcLateA + " EU in the last 5 s; the hull holds "
                + h.getStoredEU() + " of " + h.getEUCapacity() + ")");
        long furnace = stored(furnaceB) - startFurnaceB, toFurnace = srcB - plugB.eu;
        long gap = Math.abs(toFurnace - (furnace + usedB)), slack = 2 * 64 + 2L * (basic(furnaceB) == null ? 0 : basic(furnaceB).mEUt);
        ItemStack out = basic(furnaceB) == null ? null
            : ((IGregTechTileEntity) furnaceB).getStackInSlot(basic(furnaceB).getOutputSlot());
        SelfTest.check(
            workingTicks > 100 && gap <= slack,
            String.format(
                "B, a working LV furnace: what left the source (less the plug's %,d) is what the furnace stored plus used "
                    + "(%,d sent, %,d stored + %,d used over %d working ticks; %s smelted)",
                plugB.eu,
                toFurnace,
                furnace,
                usedB,
                workingTicks,
                out == null ? "nothing" : out.stackSize + " " + out.getDisplayName()));
        long capC = plugC1.euCap() + plugC2.euCap() + plugC3.euCap();
        SelfTest.check(
            srcC <= capC && srcLateC == 0 && plugC1.eu + plugC2.eu + plugC3.eu == srcC,
            String.format(
                "C, plugs with no point and no cell: they fill their own buffers (%,d EU, at most %,d) and take nothing more",
                srcC,
                capC));
        SelfTest.check(
            maxTickC2 == 64,
            "C: a plug limited to 64 EU/t, offered 128 a tick, took 64 at most (" + maxTickC2 + ")");
        SelfTest.check(
            maxTickC3 == 32,
            "C: a plug set to 16 EU/t, under one 32 V packet, takes one packet a tick (" + maxTickC3
                + "; before 2.4.5: nothing at all)");
        long hullD1 = stored(hullD) - startHullD;
        SelfTest.check(
            srcD > 0 && cellD.stored > 0 && srcD == plugD.eu + cellD.stored + hullD1,
            String.format(
                "D, an idle hull and a cell: the rest is in the cell, none lost (%,d = %,d plug + %,d cell + %,d hull)",
                srcD,
                plugD.eu,
                cellD.stored,
                hullD1));
        long e = cellE.stored + plugE.eu;
        SelfTest.check(
            e == LOOP_EU,
            String.format(
                "E, a cell and a point whose cable goes back into the network's own plug: nothing goes round, nothing is lost "
                    + "(%,d EU at the start, %,d after 60 s)",
                LOOP_EU,
                e));
    }

    void clear() {
        for (int[] p : placed) {
            TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
            if (te instanceof TileGrid) ((TileGrid) te).pickedUp = true;
            if (te instanceof net.minecraft.inventory.IInventory inv)
                for (int i = 0; i < inv.getSizeInventory(); i++) inv.setInventorySlotContents(i, null);
            world.setBlockToAir(p[0], p[1], p[2]);
            world.setBlockToAir(p[0], p[1] - 1, p[2]);
        }
        for (String n : new String[] { "bal-a", "bal-b", "bal-c", "bal-d", "bal-e" }) GridNets.NETS.remove(GridNets.key(SCOPE, n));
    }
}
