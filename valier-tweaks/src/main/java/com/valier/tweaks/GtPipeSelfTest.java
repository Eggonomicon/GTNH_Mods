package com.valier.tweaks;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidHandler;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.pipe.BlockPipe;
import com.valier.tweaks.pipe.FaceConfig;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.GtPipes;
import com.valier.tweaks.pipe.PipeTier;
import com.valier.tweaks.pipe.TilePipe;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaPipeEntity;
import gregtech.api.util.GTOreDictUnificator;

/**
 * {@code valiertweaks selftest gtpipes} (2.4.3): Valier pipes next to GregTech pipes (GT6-style: they connect only
 * where a player connects them). Each GregTech pipe is placed first, connected only to the block on its far side, and
 * the Valier pipe is then placed beside it as a player places one. Over 100 ticks:
 * <ul>
 * <li>items, Valier to GregTech: placing the Valier pipe connects the tin item pipe to it; a Pull face sends 16 iron
 * through the GregTech pipe into the chest beyond it;</li>
 * <li>items, GregTech to Valier: 8 gold in a tin item pipe go into the Valier pipe through its Provide face, on to the
 * chest on its Push face;</li>
 * <li>fluids, both ways, with no connection needed: a Pull face sends liquid XP through a bronze fluid pipe into the
 * crafter beyond it; a Pull face drains a bronze fluid pipe (filled at tick 10) into a crafter.</li>
 * </ul>
 */
public final class GtPipeSelfTest { // public: Forge calls its tick handler from another class loader

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-0000000ba243");
    static final int TICKS = 100;

    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 26) << 4, bz = (SelfTest.CZ + 2) << 4;
    int y, ticks;
    FakePlayer player;
    final List<int[]> placed = new ArrayList<>();
    int[] s1, d1, g1, d2, g2, t1, t2, gf1, t4, gf2;
    boolean g1LooseBefore, g2LooseBefore;
    int g1Joined = -1, g2Joined = -1, filled = -1;

    public void start() {
        for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz);
        y = world.getHeightValue(bx + 8, bz + 8) + 1;
        player = new FakePlayer(world, new GameProfile(OWNER, "GtPipeTester"));
        player.setPosition(bx + 8.5, y, bz + 8.5);
        clear();

        // 1. Items, Valier to GregTech: chest S | Valier pipe | tin item pipe | chest D.
        s1 = at(1, 1);
        d1 = at(4, 1);
        IInventory s = chest(s1);
        chest(d1);
        s.setInventorySlotContents(0, new ItemStack(Items.iron_ingot, 16));
        g1 = at(3, 1);
        TileEntity gp1 = gtPipe(g1, OrePrefixes.pipeMedium, Materials.Tin);
        connect(gp1, ForgeDirection.EAST); // to chest D, as placing it against the chest does
        g1LooseBefore = gp1 != null && !GtPipes.connectedAt(gp1, ForgeDirection.WEST);
        TilePipe a = placeValier(at(2, 1), true);
        g1Joined = GtPipes.connectedAt(gp1, ForgeDirection.WEST) ? 1 : 0;
        mode(a, ForgeDirection.WEST, FaceMode.EXTRACT);
        mode(a, ForgeDirection.EAST, FaceMode.INSERT);

        // 2. Items, GregTech to Valier: tin item pipe holding 8 gold | Valier pipe (Provide on it) | chest D2 (Push).
        d2 = at(1, 4);
        chest(d2);
        g2 = at(3, 4);
        TileEntity gp2 = gtPipe(g2, OrePrefixes.pipeMedium, Materials.Tin);
        g2LooseBefore = gp2 != null && !GtPipes.connectedAt(gp2, ForgeDirection.WEST);
        TilePipe b = placeValier(at(2, 4), true);
        g2Joined = GtPipes.connectedAt(gp2, ForgeDirection.WEST) ? 1 : 0;
        mode(b, ForgeDirection.WEST, FaceMode.INSERT); // its face on the GregTech pipe stays on Provide (the default)
        if (gp2 instanceof IInventory) ((IInventory) gp2).setInventorySlotContents(0, new ItemStack(Items.gold_ingot, 8));

        // 3. Fluids, Valier to GregTech: crafter T1 (8,000 mB) | Valier fluid pipe | bronze fluid pipe | crafter T2.
        t1 = at(1, 8);
        t2 = at(4, 8);
        crafter(t1).fill(xp(8000), true);
        crafter(t2);
        gf1 = at(3, 8);
        TileEntity gfp1 = gtPipe(gf1, OrePrefixes.pipeMedium, Materials.Bronze);
        connect(gfp1, ForgeDirection.EAST);
        TilePipe f = placeValier(at(2, 8), false);
        mode(f, ForgeDirection.WEST, FaceMode.EXTRACT);
        mode(f, ForgeDirection.EAST, FaceMode.INSERT);

        // 4. Fluids, GregTech to Valier: bronze fluid pipe holding liquid XP | Valier fluid pipe (Pull on it) | crafter T4.
        t4 = at(1, 11);
        crafter(t4);
        gf2 = at(3, 11);
        TileEntity gfp2 = gtPipe(gf2, OrePrefixes.pipeMedium, Materials.Bronze);
        TilePipe f2 = placeValier(at(2, 11), false);
        mode(f2, ForgeDirection.EAST, FaceMode.EXTRACT);
        mode(f2, ForgeDirection.WEST, FaceMode.INSERT);

        FMLCommonHandler.instance()
            .bus()
            .register(this);
        SelfTest.log("gtpipes: built; running " + TICKS + " ticks");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 1, (bz >> 4) + 1);
        if (++ticks == 10) { // a GregTech pipe takes no fluid until it has ticked a few times
            TileEntity gfp2 = world.getTileEntity(gf2[0], gf2[1], gf2[2]);
            filled = gfp2 instanceof IFluidHandler ? ((IFluidHandler) gfp2).fill(ForgeDirection.UNKNOWN, xp(1000), true) : 0;
        }
        if (ticks < TICKS) return;
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        try {
            check();
        } catch (Throwable t) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] gtpipes threw", t);
            SelfTest.check(false, "the GregTech pipe checks ran without an exception (" + t + ")");
        } finally {
            clear();
            SelfTest.summary();
        }
    }

    void check() {
        int iron = count(inv(d1), Items.iron_ingot), ironLeft = count(inv(s1), Items.iron_ingot);
        SelfTest.check(g1LooseBefore && g1Joined == 1, "placing a Valier item pipe connects the GregTech item pipe beside it "
            + "(GT6-style pipes don't by themselves) (loose before: " + g1LooseBefore + ", joined: " + g1Joined + ")");
        SelfTest.check(iron == 16 && ironLeft == 0, "a Pull face sends items through a GregTech item pipe into the chest "
            + "beyond it, none lost (" + iron + " there, " + ironLeft + " left)");
        int gold = count(inv(d2), Items.gold_ingot);
        SelfTest.check(g2LooseBefore && g2Joined == 1 && gold == 8, "a GregTech item pipe delivers into a Valier pipe through "
            + "its Provide face, on to the chest on its Push face (" + gold + " of 8 gold)");
        int a1 = amount(t1), a2 = amount(t2), inPipe = amount(gf1);
        SelfTest.check(a2 > 0 && a1 + a2 + inPipe == 8000, "a Valier fluid pipe fills a GregTech fluid pipe (no connection "
            + "needed), which passes it to the crafter beyond (" + a1 + " + " + inPipe + " in the pipe + " + a2 + " mB)");
        int a4 = amount(t4), left = amount(gf2);
        SelfTest.check(filled > 0 && a4 > 0 && a4 + left == filled, "a Valier fluid pipe's Pull face drains a GregTech fluid "
            + "pipe (" + a4 + " of " + filled + " mB out, " + left + " left)");
    }

    // ---- helpers -------------------------------------------------------------------------------------------------------

    int[] at(int dx, int dz) {
        return new int[] { bx + dx, y, bz + dz };
    }

    IInventory chest(int[] p) {
        world.setBlock(p[0], p[1], p[2], Blocks.chest);
        placed.add(p);
        return (IInventory) world.getTileEntity(p[0], p[1], p[2]);
    }

    TileXpCrafter crafter(int[] p) {
        world.setBlock(p[0], p[1], p[2], ModBlocks.xpCrafter);
        placed.add(p);
        return (TileXpCrafter) world.getTileEntity(p[0], p[1], p[2]);
    }

    /** A GregTech pipe placed as a player places one, on stone (it joins nothing it was placed against). */
    TileEntity gtPipe(int[] p, OrePrefixes prefix, Materials m) {
        world.setBlock(p[0], p[1] - 1, p[2], Blocks.stone);
        world.setBlockToAir(p[0], p[1], p[2]);
        ItemStack s = GTOreDictUnificator.get(prefix, m, 1);
        if (s != null) s.tryPlaceItemIntoWorld(player, world, p[0], p[1] - 1, p[2], 1, 0.5F, 1F, 0.5F);
        placed.add(p);
        placed.add(new int[] { p[0], p[1] - 1, p[2] });
        TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
        SelfTest.check(te instanceof IGregTechTileEntity, "a GregTech " + m.mName + " pipe was placed at " + p[0] + " " + p[1] + " " + p[2]);
        return te;
    }

    static void connect(TileEntity te, ForgeDirection side) {
        if (te instanceof IGregTechTileEntity && ((IGregTechTileEntity) te).getMetaTileEntity() instanceof MetaPipeEntity)
            ((MetaPipeEntity) ((IGregTechTileEntity) te).getMetaTileEntity()).connect(side);
    }

    /** A Valier item (or fluid) pipe placed by the test player, as a player places one (BlockPipe.onBlockPlacedBy). */
    TilePipe placeValier(int[] p, boolean items) {
        BlockPipe block = items ? ModBlocks.itemPipe : ModBlocks.fluidPipe;
        world.setBlock(p[0], p[1], p[2], block, PipeTier.BASIC, 3);
        placed.add(p);
        block.onBlockPlacedBy(world, p[0], p[1], p[2], player, new ItemStack(block, 1, PipeTier.BASIC));
        TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
        return te instanceof TilePipe ? (TilePipe) te : null;
    }

    void mode(TilePipe p, ForgeDirection side, FaceMode m) {
        FaceConfig f = p == null ? null : p.face(side.ordinal());
        if (f == null) {
            SelfTest.check(false, "the Valier pipe touches the block on its " + side + " side");
            return;
        }
        f.mode = m;
        p.faceChanged();
    }

    static FluidStack xp(int mb) {
        return new FluidStack(FluidRegistry.getFluid("xpjuice"), mb);
    }

    int amount(int[] p) {
        TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
        if (te instanceof TileXpCrafter) {
            FluidStack fs = ((TileXpCrafter) te).getFluid();
            return fs == null ? 0 : fs.amount;
        }
        if (te instanceof IFluidHandler) {
            net.minecraftforge.fluids.FluidTankInfo[] info = ((IFluidHandler) te).getTankInfo(ForgeDirection.UNKNOWN);
            int n = 0;
            if (info != null) for (net.minecraftforge.fluids.FluidTankInfo i : info) if (i != null && i.fluid != null) n += i.fluid.amount;
            return n;
        }
        return 0;
    }

    IInventory inv(int[] p) {
        TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
        return te instanceof IInventory ? (IInventory) te : null;
    }

    static int count(IInventory inv, Item item) {
        int n = 0;
        if (inv == null) return 0;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s != null && s.getItem() == item) n += s.stackSize;
        }
        return n;
    }

    void clear() {
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) for (int yy = y - 1; yy < y + 3; yy++) {
            TileEntity te = world.getTileEntity(x, yy, z);
            if (te instanceof IInventory && !(te instanceof TileXpCrafter)) {
                IInventory i = (IInventory) te;
                for (int s = 0; s < i.getSizeInventory(); s++) i.setInventorySlotContents(s, null);
            }
            if (te instanceof TileXpCrafter) ((TileXpCrafter) te).moving = true;
        }
        for (int[] p : placed) if (!world.isAirBlock(p[0], p[1], p[2])) world.setBlockToAir(p[0], p[1], p[2]);
        placed.clear();
        for (Object o : world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(bx - 2, y - 2, bz - 2, bx + 18, y + 4, bz + 18)))
            ((net.minecraft.entity.Entity) o).setDead();
    }
}
