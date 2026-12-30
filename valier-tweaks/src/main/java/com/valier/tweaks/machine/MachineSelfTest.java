package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidHandler;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.PipeTier;
import com.valier.tweaks.pipe.TeamScope;
import com.valier.tweaks.pipe.TilePipe;
import com.valier.tweaks.storage.BlockTankBarrel;
import com.valier.tweaks.storage.ChannelRig;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code valiertweaks selftest machines} (2.18.0): the Arcane Boiler and the magical fuel makers, in an empty corner of
 * the test world:
 * <ul>
 * <li>the structure at every length and facing: finished, broken and mended, and built from a player's inventory;</li>
 * <li>pipes' ways in and out through any block, the fuel filter, output and fuel at full heat, banking when full;</li>
 * <li>tags: charcoal, water, steam and magic to and from linked barrels, and steam to a Wireless fluid pipe;</li>
 * <li>each overclock level with and without magic, every magical fuel, ember and essentia straight in;</li>
 * <li>saving and loading; the Ember Well and Aetheric Condenser, idle, on steam and full;</li>
 * <li>its cost a tick, and its output and fuel beside a real 36-tank Railcraft boiler.</li>
 * </ul>
 */
public final class MachineSelfTest {

    static final UUID OWNER = UUID.nameUUIDFromBytes("vtweaks-machines".getBytes());
    static final String CH = "selftest-machine-";
    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 52) << 4, bz = (SelfTest.CZ + 40) << 4;
    int y, ticks;
    FakePlayer player;
    TileArcaneBoiler main;
    String scope;
    TilePipe steamPipe;
    Rail rail;

    static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    public void start() {
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 4, (bz >> 4) + 4);
        y = world.getHeightValue(bx + 8, bz + 8) + 12;
        clear();
        ChannelRig.clear(CH);
        player = new FakePlayer(world, new GameProfile(OWNER, "MachineTester"));
        player.setPosition(bx - 5, y, bz - 5);
        scope = String.valueOf(TeamScope.of(OWNER));
        try {
            structure();
            rig();
        } catch (Throwable t) {
            fail(t);
            finish();
            return;
        }
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    private static void fail(Throwable t) {
        com.valier.tweaks.ValierTweaks.LOG.error("[ValierTweaks SelfTest] machines threw", t);
        check(false, "the machine checks ran without an exception (" + t + ")");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ticks++;
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 4, (bz >> 4) + 4);
        if (ticks < 60 || ticks < 300 && rail != null && !rail.formed()) return;
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        try {
            io();
            rates();
            tags();
            recipes();
            overclock();
            saving();
            sources();
            speed();
            if (rail != null) rail.compare(this);
        } catch (Throwable t) {
            fail(t);
        }
        finish();
    }

    void finish() {
        clear();
        ChannelRig.clear(CH);
        SelfTest.summary();
    }

    void clear() {
        for (int x = bx - 4; x < bx + 60; x++) for (int z = bz - 4; z < bz + 60; z++) for (int h = y - 2; h < y + 9; h++)
            if (!world.isAirBlock(x, h, z)) world.setBlock(x, h, z, Blocks.air, 0, 2);
        for (Object o : world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(bx - 8, 0, bz - 8, bx + 64, 256, bz + 64))) ((net.minecraft.entity.Entity) o).setDead();
    }

    // ---- building -------------------------------------------------------------------------------------------------------

    TileArcaneBoiler controller(int x, int z, int facing) {
        world.setBlock(x, y + 1, z, ModBlocks.arcaneBoiler, 0, 3);
        TileArcaneBoiler b = (TileArcaneBoiler) world.getTileEntity(x, y + 1, z);
        b.facing = facing;
        b.owner = OWNER;
        return b;
    }

    void parts(TileArcaneBoiler b, int l) {
        for (int h = 0; h <= 4; h++) for (int d = 0; d < l; d++) for (int a = -1; a <= 1; a++) {
            int k = BoilerShape.part(a, h, d, l);
            if (k < 0) continue;
            int[] o = BoilerShape.offset(b.facing, a, h, d);
            world.setBlock(b.xCoord + o[0], b.yCoord + o[1], b.zCoord + o[2], ModBlocks.machinePart, k, 3);
        }
    }

    TileArcaneBoiler boiler(int x, int z, int facing, int l) {
        TileArcaneBoiler b = controller(x, z, facing);
        parts(b, l);
        run(b, 12);
        return b;
    }

    static void run(TileArcaneBoiler b, int n) {
        for (int i = 0; i < n; i++) b.updateEntity();
    }

    TileEntity part(TileArcaneBoiler b, int a, int h, int d) {
        int[] o = BoilerShape.offset(b.facing, a, h, d);
        return world.getTileEntity(b.xCoord + o[0], b.yCoord + o[1], b.zCoord + o[2]);
    }

    void structure() {
        int[] n5 = BoilerShape.count(5);
        check(n5[0] == 20 && n5[1] == 24 && n5[2] == 2 && n5[3] == 3, "a 5 long boiler: 20 casings, 24 shells, 2 chimneys, 3 tanks ("
            + java.util.Arrays.toString(n5) + ")");
        for (int l = BoilerShape.MIN; l <= BoilerShape.MAX; l++) for (int f = 2; f <= 5; f++) {
            TileArcaneBoiler b = boiler(bx + 10, bz + 10, f, l);
            boolean formed = b.length == l, all = true;
            for (int h = 0; h <= 4; h++) for (int d = 0; d < l; d++) for (int a = -1; a <= 1; a++) if (BoilerShape.part(a, h, d, l) >= 0) {
                TileEntity te = part(b, a, h, d);
                all &= te instanceof TileMachinePart && ((TileMachinePart) te).machine() == b && BlockMachinePart.formed(te.getBlockMetadata());
            }
            if (f == 2 || !formed || !all) check(formed && all, "length " + l + ", facing " + f + ": finished, and every block leads to it (" + b.length + ")");
            world.setBlockToAir(b.xCoord, b.yCoord, b.zCoord);
            boolean loose = true;
            for (int x = bx; x < bx + 22; x++) for (int z = bz; z < bz + 22; z++) for (int h = y; h < y + 6; h++) if (world.getBlock(x, h, z) == ModBlocks.machinePart) {
                loose &= !BlockMachinePart.formed(world.getBlockMetadata(x, h, z));
                world.setBlock(x, h, z, Blocks.air, 0, 2);
            }
            if (!loose) check(false, "length " + l + ", facing " + f + ": its blocks are ordinary again without the controller");
        }
        TileArcaneBoiler b = boiler(bx + 10, bz + 10, 2, 5);
        int[] o = BoilerShape.offset(2, 1, 2, 3);
        world.setBlockToAir(b.xCoord + o[0], b.yCoord + o[1], b.zCoord + o[2]);
        check(b.length == 0, "a block broken: not finished any more");
        world.setBlock(b.xCoord + o[0], b.yCoord + o[1], b.zCoord + o[2], ModBlocks.machinePart, BlockMachinePart.SHELL, 3);
        run(b, 4);
        check(b.length == 5, "and mended: finished again (" + b.length + ")");
        world.setBlockToAir(b.xCoord, b.yCoord, b.zCoord);
        clear();
        // Built from a player's inventory
        b = controller(bx + 10, bz + 10, 2);
        for (int k = 0; k < 4; k++) player.inventory.setInventorySlotContents(k, new ItemStack(ModBlocks.machinePart, 64, k));
        boolean op = player.capabilities.isCreativeMode;
        player.capabilities.isCreativeMode = false;
        int left = b.build(player, 5);
        run(b, 3);
        int[] used = new int[4];
        for (int k = 0; k < 4; k++) used[k] = 64 - (player.inventory.getStackInSlot(k) == null ? 0 : player.inventory.getStackInSlot(k).stackSize);
        check(left == 0 && b.length == 5 && java.util.Arrays.equals(used, java.util.Arrays.copyOf(n5, 4)), "Build it: placed from the player's inventory, exactly the blocks it needs ("
            + left + " missing, used " + java.util.Arrays.toString(used) + ")");
        longer(b);
        player.capabilities.isCreativeMode = op;
        for (int k = 0; k < 4; k++) player.inventory.setInventorySlotContents(k, null);
        clear();
    }

    /** 2.24.3: "Make it longer" on a finished one, 5 to 6 to 7, and what stops it. */
    private void longer(TileArcaneBoiler b) {
        b.steam = 9_000_000;
        player.inventory.clearInventory(null, -1);
        player.inventory.mainInventory[0] = new ItemStack(ModBlocks.machinePart, 6, BlockMachinePart.CASING);
        player.inventory.mainInventory[1] = new ItemStack(ModBlocks.machinePart, 11, BlockMachinePart.SHELL);
        String no = b.extend(player, 6), no2 = b.extend(player, 6);
        check(no == null && b.length == 6 && Shape.is(b.getWorldObj(), b.xCoord + Shape.offset(b.facing, 0, 3, 5)[0], b.yCoord + 2, b.zCoord + Shape.offset(b.facing, 0, 3, 5)[2], BlockMachinePart.TANK)
            && player.inventory.mainInventory[0].stackSize == 3 && player.inventory.mainInventory[1].stackSize == 5,
            "Make it longer: 5 to 6 for 3 casings and 6 shells, its tanks move back (" + no + ")");
        check(no2 != null && b.steam == 9_000_000, "it keeps its steam");
        String lacks = b.extend(player, 7);
        check(lacks != null && lacks.contains("1 x") && b.length == 6 && player.inventory.mainInventory[1].stackSize == 5, "one shell short: nothing is touched (" + lacks + ")");
        player.inventory.mainInventory[1].stackSize = 6;
        int[] o = Shape.offset(b.facing, 1, 2, 6);
        b.getWorldObj().setBlock(b.xCoord + o[0], b.yCoord + o[1], b.zCoord + o[2], net.minecraft.init.Blocks.stone);
        String blocked = b.extend(player, 7);
        check(blocked != null && blocked.contains("in the way") && b.length == 6, "a block in the way: nothing is touched, and it says where (" + blocked + ")");
        b.getWorldObj().setBlockToAir(b.xCoord + o[0], b.yCoord + o[1], b.zCoord + o[2]);
        String last = b.extend(player, 7);
        check(last == null && b.length == 7 && player.inventory.mainInventory[0] == null && player.inventory.mainInventory[1] == null
            && b.steam == 9_000_000 && b.extend(player, 8) != null, "6 to 7, and 7 is the most (" + last + ")");
        // back to 5 for what follows
        b.unform();
        for (int h = 0; h <= 3; h++) for (int d = 5; d < 7; d++) for (int a = -1; a <= 1; a++) {
            int[] q = Shape.offset(b.facing, a, h, d);
            b.getWorldObj().setBlockToAir(b.xCoord + q[0], b.yCoord + q[1], b.zCoord + q[2]);
        }
        for (int a = -1; a <= 1; a++) {
            int[] q = Shape.offset(b.facing, a, 3, 4);
            b.getWorldObj().setBlock(b.xCoord + q[0], b.yCoord + q[1], b.zCoord + q[2], ModBlocks.machinePart, BlockMachinePart.TANK, 3);
        }
        b.find();
        b.steam = 0;
        check(b.length == 5, "and 5 long again without its last two rows");
    }

    /** What the later checks use, so pipes have joined up by then. */
    void rig() {
        main = boiler(bx + 4, bz + 4, 2, 5);
        int px = bx + 20, pz = bz + 4; // the Wireless fluid pipe, a tank barrel on its east
        world.setBlock(px, y, pz, ModBlocks.fluidPipe, PipeTier.WIRELESS, 3);
        steamPipe = (TilePipe) world.getTileEntity(px, y, pz);
        com.valier.tweaks.pipe.BlockPipe.setOwner(steamPipe, OWNER, "MachineTester");
        world.setBlock(px + 1, y, pz, ModBlocks.fluidBarrel, 3, 3);
        steamPipe.updateConnections();
        steamPipe.face(ForgeDirection.EAST.ordinal()).tag = CH + "steampipe";
        steamPipe.face(ForgeDirection.EAST.ordinal()).mode = FaceMode.INSERT;
        steamPipe.faceChanged();
        if (Loader.isModLoaded("Railcraft")) {
            rail = new Rail();
            rail.build(this);
        }
    }

    static void fresh(TileArcaneBoiler b) {
        java.util.Arrays.fill(b.slots, null);
        java.util.Arrays.fill(b.filter, null);
        java.util.Arrays.fill(b.tags, "");
        b.heat = TileArcaneBoiler.COLD;
        b.burn = b.charge = b.saving = 0;
        b.water = b.steam = b.liquid = b.overclock = b.redstone = 0;
    }

    static void hot(TileArcaneBoiler b) {
        fresh(b);
        b.heat = TileArcaneBoiler.MAX_HEAT;
        b.water = TileArcaneBoiler.WATER_CAP;
    }

    // ---- in and out ---------------------------------------------------------------------------------------------------

    void io() {
        TileArcaneBoiler b = main;
        fresh(b);
        ISidedInventory in = (ISidedInventory) part(b, 1, 2, 4);
        ItemStack coal = new ItemStack(Items.coal, 1, 1);
        check(in.getAccessibleSlotsFromSide(0).length == TileArcaneBoiler.SLOTS && in.canInsertItem(0, coal, 0)
            && !in.canInsertItem(0, new ItemStack(Items.apple), 0) && !in.canInsertItem(4, coal, 0), "a pipe on any block puts fuel in the fuel slots only");
        b.filter[0] = new ItemStack(Items.coal, 1, 0);
        check(!in.canInsertItem(0, coal, 0) && in.canInsertItem(0, new ItemStack(Items.coal), 0), "with coal in its filter, charcoal stays out");
        b.filter[0] = null;
        in.setInventorySlotContents(0, new ItemStack(Items.lava_bucket));
        check(!in.canExtractItem(0, b.slots[0], 0), "pipes don't pull its fuel out");
        IFluidHandler fl = (IFluidHandler) part(b, -1, 0, 2);
        int took = fl.fill(ForgeDirection.DOWN, new FluidStack(FluidRegistry.WATER, 5000), true), lava = fl.fill(ForgeDirection.DOWN, new FluidStack(FluidRegistry.LAVA, 1000), true);
        check(took == 5000 && b.water == 5000, "water from a pipe on a bottom block (" + took + " mB)");
        SelfTest.log("lava is a boiler fuel here: " + TileArcaneBoiler.liquidFuel(FluidRegistry.LAVA) + "; took " + lava);
        run(b, 30);
        check(b.burn > 0 && b.slots[0] != null && b.slots[0].getItem() == Items.bucket && in.canExtractItem(0, b.slots[0], 0)
            && b.status == TileArcaneBoiler.HEATING, "a lava bucket burns, its empty bucket can be pulled out, and it heats up (heat " + (int) b.heat + ")");
        int n = 0;
        while (b.heat < TileArcaneBoiler.MAX_HEAT * .98 && n < 20_000) {
            b.water = b.steam = 5000;
            if (b.burn < 100) b.burn = 1000;
            b.updateEntity();
            n++;
        }
        check(n < 5200, "cold to full heat in " + n / 20 + " seconds");
        liquids(fl);
        hot(b);
        FluidStack creosote = FluidRegistry.getFluidStack("creosote", 16_000);
        if (creosote != null && TileArcaneBoiler.liquidFuel(creosote.getFluid()) > 0) {
            took = fl.fill(ForgeDirection.DOWN, creosote, true);
            b.steam = 0;
            run(b, 20);
            check(took == 16_000 && b.liquid < 16_000 && b.made > 2000, "creosote from a pipe burns too (" + b.liquid + " mB left, " + (int) b.made + " mB/t)");
        }
        // Steam out to a neighbour: a fluid barrel on top of a shell, none on a bottom block
        hot(b);
        int[] up = BoilerShape.offset(b.facing, 0, 3, 2), low = BoilerShape.offset(b.facing, 2, 0, 2);
        world.setBlock(b.xCoord + up[0], b.yCoord + up[1], b.zCoord + up[2], ModBlocks.fluidBarrel, 3, 3);
        world.setBlock(b.xCoord + low[0], b.yCoord + low[1], b.zCoord + low[2], ModBlocks.fluidBarrel, 3, 3);
        b.lookAround();
        b.burn = 100_000;
        run(b, 60);
        FluidStack got = ((IFluidHandler) world.getTileEntity(b.xCoord + up[0], b.yCoord + up[1], b.zCoord + up[2])).drain(ForgeDirection.UP, 10_000_000, false);
        FluidStack none = ((IFluidHandler) world.getTileEntity(b.xCoord + low[0], b.yCoord + low[1], b.zCoord + low[2])).drain(ForgeDirection.UP, 10_000_000, false);
        check(got != null && got.getFluid() == TileArcaneBoiler.steam() && got.amount > 100_000 && none == null,
            "steam goes into what touches its upper rows, not its bottom one (" + (got == null ? 0 : got.amount) + " mB in 60 ticks)");
        world.setBlockToAir(b.xCoord + up[0], b.yCoord + up[1], b.zCoord + up[2]);
        world.setBlockToAir(b.xCoord + low[0], b.yCoord + low[1], b.zCoord + low[2]);
        b.lookAround();
        run(b, 5);
    }

    /** GregTech's fuels: all of them go in, each worth its EU as steam, and the best and the thinnest really run it at x4. */
    void liquids(IFluidHandler pipe) {
        if (!Loader.isModLoaded("gregtech")) return;
        TileArcaneBoiler b = main;
        java.util.Map<String, Integer> all = LiquidFuels.gregtech();
        StringBuilder list = new StringBuilder();
        String low = null, high = null, refused = "";
        for (String n : new java.util.TreeSet<>(all.keySet())) {
            net.minecraftforge.fluids.Fluid f = FluidRegistry.getFluid(n);
            int v = LiquidFuels.value(f);
            list.append(new FluidStack(f, 1).getLocalizedName())
                .append(" [")
                .append(n)
                .append("] ")
                .append(v)
                .append(v > all.get(n) ? " (Railcraft's; GregTech's " + all.get(n) + ")" : "")
                .append(", ");
            hot(b);
            if (!pipe.canFill(ForgeDirection.DOWN, f) || pipe.fill(ForgeDirection.DOWN, new FluidStack(f, 1000), true) != 1000 || b.liquid != 1000) refused += n + " ";
            if (low == null || v < LiquidFuels.value(FluidRegistry.getFluid(low))) low = n;
            if (high == null || v > LiquidFuels.value(FluidRegistry.getFluid(high))) high = n;
        }
        SelfTest.log("GregTech fuels: " + list);
        check(all.size() > 20 && refused.isEmpty(), all.size() + " GregTech liquid and gas fuels go in (refused: " + refused + ")");
        for (String n : new String[] { low, high }) {
            hot(b);
            b.addCharge(20_000, 0);
            b.overclock = 3;
            net.minecraftforge.fluids.Fluid f = FluidRegistry.getFluid(n);
            double made = 0, used = 0;
            for (int i = 0; i < 400; i++) {
                b.water = TileArcaneBoiler.WATER_CAP;
                b.steam = 0;
                used += pipe.fill(ForgeDirection.DOWN, new FluidStack(f, 16_000), true);
                b.updateEntity();
                made += b.steam;
            }
            double burnt = (used - b.liquid) * LiquidFuels.value(f) / 1000 - b.burn, per = made / burnt * TileArcaneBoiler.FUEL_PER_MB;
            check(Math.abs(made / 400 - 8640) < 20 && Math.abs(per / 4 - 1) < .01, String.format("%s runs it at x4: %.0f mB of steam a tick for %.1f mB of it, no more than at x1, %.2f EU of steam from each mB",
                n, made / 400, (used - b.liquid) / 400, LiquidFuels.value(f) / LiquidFuels.PER_EU));
        }
        hot(b);
        check(pipe.fill(ForgeDirection.DOWN, new FluidStack(FluidRegistry.LAVA, 1000), false) == 0 || all.containsKey("lava"), "what is no fuel stays out");
    }

    /** Steam and burn ticks a tick over n ticks, water, fuel and a hot start given. */
    double[] measure(TileArcaneBoiler b, int n) {
        double made = 0, burnt = 0;
        for (int i = 0; i < n; i++) {
            b.water = TileArcaneBoiler.WATER_CAP;
            b.steam = 0;
            b.burn = 100_000;
            b.updateEntity();
            made += b.steam;
            burnt += 100_000 - b.burn;
        }
        return new double[] { made / n, burnt / n };
    }

    void rates() {
        TileArcaneBoiler b = main;
        hot(b);
        double[] r = measure(b, 2000);
        check(Math.abs(r[0] - 2160) < 2 && Math.abs(r[1] - 2160 * TileArcaneBoiler.FUEL_PER_MB) < .05,
            String.format("5 long, hot: %.1f mB of steam and %.2f burn ticks a tick (Railcraft's largest: 1,440 and 19.8)", r[0], r[1]));
        hot(b);
        b.steam = b.steamCap();
        b.burn = 1000;
        run(b, 4);
        check(b.status == TileArcaneBoiler.FULL && b.burn == 1000 && b.made == 0, "its steam tank full: it burns nothing");
        hot(b);
        b.water = 0;
        b.burn = 1000;
        run(b, 4);
        check(b.status == TileArcaneBoiler.NO_WATER && b.burn == 1000 && b.steam == 0, "hot and dry: it stops, and nothing explodes");
        b.pour(new FluidStack(FluidRegistry.WATER, 10_000), true);
        run(b, 20);
        check(b.status == TileArcaneBoiler.RUNNING && b.steam > 0, "water poured into it hot: it goes on");
        double water = 10_000 - b.water;
        check(Math.abs(water - b.steam / 160.0) < 2, "160 mB of steam for each of water (" + (int) water + " for " + b.steam + ")");
        hot(b);
        run(b, 4);
        check(b.status == TileArcaneBoiler.NO_FUEL, "without fuel it says so");
        b.redstone = 1;
        b.burn = 1000;
        run(b, 2);
        check(b.status == TileArcaneBoiler.STOPPED && b.burn == 1000, "set to run on a redstone signal, it waits without one");
        // Real charcoal, one by one
        hot(b);
        b.slots[0] = new ItemStack(Items.coal, 64, 1);
        double made = 0;
        int n = 0;
        while ((b.slots[0] != null || b.burn >= 13) && n < 20_000) {
            b.water = TileArcaneBoiler.WATER_CAP;
            b.steam = 0;
            b.updateEntity();
            made += b.steam;
            n++;
        }
        double per = made / 64, want = TileEntityFurnace.getItemBurnTime(new ItemStack(Items.coal, 1, 1)) / TileArcaneBoiler.FUEL_PER_MB;
        check(Math.abs(per / want - 1) < .01, "64 charcoal: " + (int) per + " mB of steam each");
        // A diamond (GregTech lists it as a fuel)
        int gem = TileEntityFurnace.getItemBurnTime(new ItemStack(Items.diamond));
        hot(b);
        b.slots[0] = new ItemStack(Items.diamond);
        made = 0;
        for (n = 0; (b.slots[0] != null || b.burn >= 24) && n < 20_000; n++) {
            b.water = TileArcaneBoiler.WATER_CAP;
            b.steam = 0;
            b.updateEntity();
            made += b.steam;
        }
        check(gem > 0 && b.slots[0] == null && Math.abs(made * TileArcaneBoiler.FUEL_PER_MB / gem - 1) < .01,
            "a diamond burns: " + gem + " burn ticks, " + (long) made + " mB of steam in " + n / 20 + " s");
    }

    /** No new recipe is found with another's inputs, nor another's with ours (both ways, in the assembler and by hand). */
    void recipes() {
        if (!Loader.isModLoaded("gregtech")) return;
        java.util.List<gregtech.api.util.GTRecipe> ours = new java.util.ArrayList<>(), near = new java.util.ArrayList<>();
        java.util.Set<String> keys = new java.util.HashSet<>();
        for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.assemblerRecipes.getAllRecipes())
            if (r.mOutputs.length > 0 && own(r.mOutputs[0])) {
                ours.add(r);
                for (ItemStack s : r.mInputs) if (s != null) keys.add(key(s));
            }
        for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.assemblerRecipes.getAllRecipes())
            for (ItemStack s : r.mInputs) if (s != null && s.getItem() != null && keys.contains(key(s))) {
                near.add(r);
                break;
            }
        String clash = "";
        for (gregtech.api.util.GTRecipe r : near) {
            boolean mine = ours.contains(r);
            java.util.List<gregtech.api.util.GTRecipe> found = gregtech.api.recipe.RecipeMaps.assemblerRecipes.findRecipeQuery()
                .items(r.mInputs)
                .fluids(r.mFluidInputs)
                .voltage(Integer.MAX_VALUE)
                .findAll()
                .collect(java.util.stream.Collectors.toList());
            for (gregtech.api.util.GTRecipe f : found) if (f != r && f.mOutputs.length > 0 && r.mOutputs.length > 0 && (mine || ours.contains(f)) && !(own(f.mOutputs[0]) && own(r.mOutputs[0])
                && f.mOutputs[0].isItemEqual(r.mOutputs[0]))) clash += r.mOutputs[0].getDisplayName() + " / " + f.mOutputs[0].getDisplayName() + "; ";
        }
        check(ours.size() >= 5 && clash.isEmpty(), ours.size() + " new assembler recipes clash with none of the " + near.size() + " that share an input (" + clash + ")");
        int hand = 0;
        clash = "";
        for (Object o : net.minecraft.item.crafting.CraftingManager.getInstance()
            .getRecipeList()) {
            net.minecraft.item.crafting.IRecipe r = (net.minecraft.item.crafting.IRecipe) o;
            if (!(r instanceof net.minecraftforge.oredict.ShapedOreRecipe) || r.getRecipeOutput() == null || !own(r.getRecipeOutput())) continue;
            hand++;
            net.minecraft.inventory.InventoryCrafting grid = new net.minecraft.inventory.InventoryCrafting(new net.minecraft.inventory.Container() {

                @Override
                public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer p) {
                    return true;
                }
            }, 3, 3);
            Object[] in = ((net.minecraftforge.oredict.ShapedOreRecipe) r).getInput();
            for (int i = 0; i < in.length && i < 9; i++) {
                Object x = in[i] instanceof java.util.List ? ((java.util.List<?>) in[i]).isEmpty() ? null : ((java.util.List<?>) in[i]).get(0) : in[i];
                ItemStack s = x == null ? null : ((ItemStack) x).copy();
                if (s != null && s.getItemDamage() == net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE) s.setItemDamage(0);
                grid.setInventorySlotContents(i, s);
            }
            ItemStack out = net.minecraft.item.crafting.CraftingManager.getInstance()
                .findMatchingRecipe(grid, world);
            if (out == null || !out.isItemEqual(r.getRecipeOutput())) clash += r.getRecipeOutput().getDisplayName() + " gives " + (out == null ? "nothing" : out.getDisplayName()) + "; ";
        }
        check(hand >= 16 && clash.isEmpty(), hand + " new crafting recipes give what they should (" + clash + ")");
    }

    static boolean own(ItemStack s) {
        net.minecraft.block.Block b = s == null || s.getItem() == null ? null : net.minecraft.block.Block.getBlockFromItem(s.getItem());
        return b != null && (b == ModBlocks.machinePart || b == ModBlocks.steamMachine || b == ModBlocks.arcaneBoiler || b == ModBlocks.magicSource);
    }

    static String key(ItemStack s) {
        return net.minecraft.item.Item.getIdFromItem(s.getItem()) + ":" + s.getItemDamage();
    }

    void tags() {
        TileArcaneBoiler b = main;
        int x = bx + 30, z = bz + 4;
        String e1 = ChannelRig.items(world, x, y, z, OWNER, CH + "charcoal", new ItemStack(Items.coal, 1, 1), 500),
            e2 = ChannelRig.items(world, x + 1, y, z, OWNER, CH + "stone", new ItemStack(Blocks.stone), 500),
            e3 = ChannelRig.fluid(world, x + 2, y, z, OWNER, CH + "water", new FluidStack(FluidRegistry.WATER, 200_000)),
            e4 = ChannelRig.fluid(world, x + 3, y, z, OWNER, CH + "steam", null);
        check(e1 == null && e2 == null && e3 == null && e4 == null, "test barrels linked (" + e1 + e2 + e3 + e4 + ")");
        hot(b);
        b.water = 0;
        b.setTag(TileArcaneBoiler.TAG_FUEL, CH + "stone, " + CH + "charcoal");
        b.setTag(TileArcaneBoiler.TAG_WATER, CH + "water");
        b.setTag(TileArcaneBoiler.TAG_STEAM, CH + "steam");
        check(b.steamCap() >= 10 * 36 * 32_000, "its tank holds " + b.steamCap() + " mB of steam, Railcraft's largest " + 36 * 32_000);
        run(b, 400);
        long coal = ChannelRig.items(scope, CH + "charcoal"), stone = ChannelRig.items(scope, CH + "stone"), water = ChannelRig.tank(BlockTankBarrel.FLUID, scope, CH + "water"),
            steam = ChannelRig.tank(BlockTankBarrel.FLUID, scope, CH + "steam");
        // a stack in the slot, and what 400 ticks burn (1,600 burn ticks each)
        int burnt = (int) Math.ceil(400 * TileArcaneBoiler.STEAM_RATE * (b.length - 1) * TileArcaneBoiler.FUEL_PER_MB / 1600) + 1;
        check(coal < 500 && coal >= 500 - 64 - burnt && stone == 500 && b.slots[0] != null && b.slots[0].getItem() == Items.coal,
            "Fuel tag: charcoal comes straight from its barrel, a stack at most, and stone doesn't (" + coal + " left)");
        check(water < 200_000 && b.water > 20_000, "Water tag: water comes from its barrel (" + water + " left)");
        check(steam > 2160 * 370 && b.steam < 12_000, "Steam tag: its steam goes to the steam barrel (" + steam + " mB in 400 ticks)");
        b.filter[0] = new ItemStack(Items.coal, 1, 0);
        b.slots[0] = null;
        run(b, 25);
        check(ChannelRig.items(scope, CH + "charcoal") == coal && b.slots[0] == null, "a filter without charcoal stops the tag too");
        b.filter[0] = null;
        b.setTag(TileArcaneBoiler.TAG_STEAM, CH + "steampipe");
        b.burn = 100_000;
        run(b, 100);
        FluidStack piped = ((IFluidHandler) world.getTileEntity(bx + 21, y, bz + 4)).drain(ForgeDirection.UP, 100_000_000, false);
        check(piped != null && piped.getFluid() == TileArcaneBoiler.steam() && piped.amount > 2160 * 80,
            "Steam tag: also straight to a Wireless fluid pipe with that tag (" + (piped == null ? 0 : piped.amount) + " mB in 100 ticks)");
        b.setTag(TileArcaneBoiler.TAG_STEAM, "");
        b.setTag(TileArcaneBoiler.TAG_FUEL, "");
        b.owner = UUID.nameUUIDFromBytes("vtweaks-stranger".getBytes());
        b.setTag(TileArcaneBoiler.TAG_WATER, CH + "water");
        b.water = 0;
        run(b, 25);
        check(b.water == 0, "another player's boiler gets nothing from this team's tags");
        b.owner = OWNER;
        // Magic: items, then essentia
        ChannelRig.items(world, x + 4, y, z, OWNER, CH + "blaze", new ItemStack(Items.blaze_powder), 200);
        b.setTag(TileArcaneBoiler.TAG_MAGIC, CH + "blaze");
        run(b, 12);
        check(b.charge == TileArcaneBoiler.CHARGE_CAP && ChannelRig.items(scope, CH + "blaze") == 100, "Magic tag: blaze powder from its barrel ("
            + (int) b.charge + " charge)");
        if (Loader.isModLoaded("Thaumcraft")) {
            ChannelRig.essentia(world, x + 5, y, z, OWNER, CH + "ignis", "ignis", 64);
            b.charge = 0;
            b.setTag(TileArcaneBoiler.TAG_MAGIC, CH + "ignis");
            run(b, 12);
            check(b.charge == 64 * 20 && ChannelRig.tank(BlockTankBarrel.ESSENTIA, scope, CH + "ignis") == 0, "Magic tag: Ignis from an essentia barrel ("
                + (int) b.charge + " charge)");
        }
        java.util.Arrays.fill(b.tags, "");
    }

    void overclock() {
        TileArcaneBoiler b = main;
        double plain = 2160 * TileArcaneBoiler.FUEL_PER_MB;
        for (int l = 1; l < TileArcaneBoiler.LEVELS; l++) {
            hot(b);
            b.overclock = l;
            double[] r = measure(b, 200);
            check(b.level == 0 && Math.abs(r[0] - 2160) < 3 && Math.abs(r[1] - plain) < .1,
                String.format("level %d without magic: x1, %.0f mB for %.1f burn ticks", l, r[0], r[1]));
            hot(b);
            b.overclock = l;
            b.addCharge(10_000, .25);
            r = measure(b, 1000);
            double used = 10_000 - b.charge, drain = TileArcaneBoiler.DRAIN[l] * 1000;
            check(b.level == l && Math.abs(r[0] - 2160 * TileArcaneBoiler.MULT[l]) < 5 && Math.abs(r[1] - plain * .75) < .1 && Math.abs(used - drain) < 1,
                String.format("level %d on magic: x%d, %.0f mB for %.1f burn ticks, %.0f charge a second", l, TileArcaneBoiler.MULT[l], r[0], r[1], used / 50));
        }
        hot(b);
        b.addCharge(1000, .2);
        measure(b, 100);
        check(b.charge == 1000, "not overclocked, it keeps its charge");
        StringBuilder all = new StringBuilder();
        boolean ok = true;
        for (ItemStack s : MagicFuels.LIST) {
            hot(b);
            MagicFuels.Fuel f = MagicFuels.of(s);
            b.setInventorySlotContents(4, s.copy());
            ok &= b.isItemValidForSlot(4, s);
            b.eatMagicNow();
            ok &= b.slots[4] == null && b.charge == f.charge && Math.abs(b.saving - f.saving) < 1e-9;
            all.append(s.getDisplayName())
                .append(' ')
                .append(f.charge)
                .append('/')
                .append((int) (f.saving * 100))
                .append("%, ");
        }
        check(ok && MagicFuels.LIST.size() >= (Loader.isModLoaded("Thaumcraft") ? 12 : 1), "every magical fuel charges it: " + all);
        if (Loader.isModLoaded("valiermagic")) {
            hot(b);
            com.valier.magic.energy.ember.IEmberStorage e = (com.valier.magic.energy.ember.IEmberStorage) part(b, 1, 1, 3);
            double sim = e.addEmber(500, true), real = e.addEmber(500, false), over = e.addEmber(1e6, false);
            check(e.acceptsEmberFrom(2) && sim == 500 && real == 500 && b.charge == TileArcaneBoiler.CHARGE_CAP && over == TileArcaneBoiler.CHARGE_CAP - 500,
                "an ember receptor on any block charges it (" + (int) b.charge + ")");
        }
        if (Loader.isModLoaded("Thaumcraft")) Tc.tube(this, b);
        fresh(b);
    }

    private static final class Tc {

        static void tube(MachineSelfTest t, TileArcaneBoiler b) {
            hot(b);
            thaumcraft.api.aspects.IEssentiaTransport p = (thaumcraft.api.aspects.IEssentiaTransport) t.part(b, 1, 1, 3);
            int got = p.addEssentia(thaumcraft.api.aspects.Aspect.MAGIC, 3, ForgeDirection.UP), no = p.addEssentia(thaumcraft.api.aspects.Aspect.DEATH, 3, ForgeDirection.UP);
            check(p.isConnectable(ForgeDirection.UP) && p.getSuctionAmount(ForgeDirection.UP) > 0 && got == 3 && no == 0 && b.charge == 120,
                "essentia tubes connect to it, and only useful aspects go in (" + (int) b.charge + " charge)");
        }
    }

    void saving() {
        TileArcaneBoiler b = main;
        hot(b);
        b.slots[1] = new ItemStack(Items.coal, 7, 1);
        b.filter[2] = new ItemStack(Items.coal, 1, 1);
        b.setTag(TileArcaneBoiler.TAG_STEAM, "Steam ");
        b.overclock = 3;
        b.redstone = 2;
        b.addCharge(1234, .2);
        b.steam = 77;
        NBTTagCompound t = new NBTTagCompound();
        b.writeToNBT(t);
        TileArcaneBoiler c = new TileArcaneBoiler();
        c.readFromNBT(t);
        check(c.length == 5 && c.facing == b.facing && c.slots[1].stackSize == 7 && c.filter[2] != null && c.tags[TileArcaneBoiler.TAG_STEAM].equals("Steam")
            && c.overclock == 3 && c.redstone == 2 && c.charge == 1234 && c.saving == .2 && c.steam == 77 && c.water == b.water && c.heat == b.heat
            && OWNER.equals(c.owner), "everything it holds and its settings survive saving and loading");
        fresh(b);
        // Its blocks and it in different chunks, one of them unloaded and loaded again
        TileMachinePart p = (TileMachinePart) part(b, 0, 2, 4);
        b.onChunkUnload();
        FluidStack w = new FluidStack(FluidRegistry.WATER, 1000);
        int into = p.fill(ForgeDirection.UP, w, true);
        b.validate();
        p.owner = null;
        int first = p.fill(ForgeDirection.UP, w, true);
        run(b, 3);
        int then = p.fill(ForgeDirection.UP, w, true);
        check(into == 0 && first == 0 && then == 1000 && b.water == 1000, "nothing goes into a controller whose chunk is unloaded, and its blocks find it again ("
            + into + ", " + first + ", " + then + ")");
        fresh(b);
    }

    void sources() {
        for (int k = 0; k < 2; k++) {
            int x = bx + 40, z = bz + 4 + k * 2;
            world.setBlock(x, y, z, ModBlocks.magicSource, k, 3);
            TileMagicSource s = (TileMagicSource) world.getTileEntity(x, y, z);
            s.owner = OWNER;
            ItemStack p = s.product();
            String name = BlockMagicSource.TITLES[k];
            if (p == null) {
                SelfTest.log(name + ": its mod isn't loaded");
                continue;
            }
            for (int i = 0; i < TileMagicSource.PERIOD[k] * 10; i++) s.updateEntity();
            check(s.total == 10 && s.slots[0] != null && s.slots[0].stackSize == 10 && s.slots[0].isItemEqual(p),
                name + ": 10 " + p.getDisplayName() + " in " + TileMagicSource.PERIOD[k] * 10 + " ticks, from nothing (" + s.total + ")");
            long was = s.total;
            for (int i = 0; i < TileMagicSource.PERIOD[k] * 5; i++) {
                s.fill(ForgeDirection.UP, new FluidStack(TileArcaneBoiler.steam(), 64), true);
                s.updateEntity();
            }
            check(s.total - was >= 19, name + ": four times as fast on steam (" + (s.total - was) + " in the time of 5)");
            ChannelRig.items(world, x + 2, y, z, OWNER, CH + "out" + k, null, 0);
            s.setTag(TileMagicSource.TAG_OUT, CH + "out" + k);
            s.steam = 0;
            for (int i = 0; i < TileMagicSource.PERIOD[k] * 3; i++) s.updateEntity();
            check(ChannelRig.items(scope, CH + "out" + k) == 3, name + ": its tag sends them to a barrel (" + ChannelRig.items(scope, CH + "out" + k) + ")");
            s.setTag(TileMagicSource.TAG_OUT, "");
            for (int i = 0; i < 4; i++) s.slots[i] = new ItemStack(Blocks.stone, 64);
            for (int i = 0; i < TileMagicSource.PERIOD[k] * 2; i++) s.updateEntity();
            check(s.blocked && s.progress <= TileMagicSource.PERIOD[k] + TileMagicSource.EVERY * TileMagicSource.BOOST, name + ": full, it waits");
            java.util.Arrays.fill(s.slots, null);
        }
    }

    void speed() {
        List<TileArcaneBoiler> l = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            TileArcaneBoiler b = boiler(bx + 4 + (i % 10) * 5, bz + 20 + (i / 10) * 12, 2, 5);
            l.add(b);
        }
        ChannelRig.items(world, bx + 34, y, bz + 2, OWNER, CH + "coal2", new ItemStack(Items.coal, 1, 1), 30_000);
        int bad = 0;
        for (TileArcaneBoiler b : l) {
            if (b.length != 5) bad++;
            hot(b);
            b.setTag(TileArcaneBoiler.TAG_FUEL, CH + "coal2");
            b.setTag(TileArcaneBoiler.TAG_WATER, CH + "water");
            b.setTag(TileArcaneBoiler.TAG_STEAM, CH + "steam");
            b.overclock = 3;
        }
        for (int i = 0; i < 2000; i++) for (TileArcaneBoiler b : l) b.updateEntity(); // warm up
        long t0 = System.nanoTime();
        int n = 4000;
        for (int i = 0; i < n; i++) for (TileArcaneBoiler b : l) b.updateEntity();
        double us = (System.nanoTime() - t0) / 1000.0 / n / l.size();
        check(bad == 0 && us < 10, String.format("20 boilers on tags cost %.2f microseconds a tick each (%.3f ms a tick for all 20)", us, us * l.size() / 1000));
    }

    // ---- Railcraft's, beside ours ----------------------------------------------------------------------------------------

    private static final class Rail {

        Object firebox;

        void build(MachineSelfTest t) {
            int x = t.bx + 48, z = t.bz + 4;
            for (int h = 0; h < 5; h++) for (int a = 0; a < 3; a++) for (int c = 0; c < 3; c++) {
                ItemStack s = h == 0 ? mods.railcraft.common.blocks.machine.beta.EnumMachineBeta.BOILER_FIREBOX_SOLID.getItem()
                    : mods.railcraft.common.blocks.machine.beta.EnumMachineBeta.BOILER_TANK_HIGH_PRESSURE.getItem();
                ((net.minecraft.item.ItemBlock) s.getItem()).placeBlockAt(s, t.player, t.world, x + a, t.y + h, z + c, 1, .5F, 1, .5F,
                    s.getItem()
                        .getMetadata(s.getItemDamage()));
            }
            firebox = t.world.getTileEntity(x, t.y, z);
        }

        boolean formed() {
            mods.railcraft.common.blocks.machine.beta.TileBoilerFireboxSolid f = (mods.railcraft.common.blocks.machine.beta.TileBoilerFireboxSolid) firebox;
            return f.isStructureValid() && f.getMasterBlock() != null;
        }

        void compare(MachineSelfTest t) {
            check(formed(), "a real Railcraft boiler, 9 fireboxes under 36 high pressure tanks, is finished");
            if (!formed()) return;
            mods.railcraft.common.blocks.machine.beta.TileBoilerFireboxSolid m = (mods.railcraft.common.blocks.machine.beta.TileBoilerFireboxSolid) ((mods.railcraft.common.blocks.machine.beta.TileBoilerFireboxSolid) firebox)
                .getMasterBlock();
            net.minecraft.inventory.IInventory inv = (net.minecraft.inventory.IInventory) m;
            ItemStack coal = new ItemStack(Items.coal, 1, 1);
            long steam = 0, fuel = 0;
            int n = 16_000;
            for (int i = 0; i < n + 400; i++) {
                if (i == 400) steam = fuel = 0;
                m.boiler.setHeat(1000);
                m.getTankManager()
                    .get(0)
                    .setFluid(new FluidStack(FluidRegistry.WATER, 4000));
                for (int s = 0; s < inv.getSizeInventory(); s++) if (inv.isItemValidForSlot(s, coal)) {
                    ItemStack h = inv.getStackInSlot(s);
                    if (h == null || h.getItem() == Items.coal && h.stackSize < 32) {
                        fuel += 64 - (h == null ? 0 : h.stackSize);
                        inv.setInventorySlotContents(s, new ItemStack(Items.coal, 64, 1));
                    }
                }
                m.updateEntity();
                FluidStack st = m.getTankManager()
                    .get(1)
                    .getFluid();
                if (st != null) steam += st.amount;
                m.getTankManager()
                    .get(1)
                    .setFluid(null);
            }
            double rs = steam / (double) n, rf = fuel * 1600.0 / n;
            hot(t.main);
            double[] o = t.measure(t.main, 2000);
            SelfTest.log(String.format("side by side, hot: Railcraft %.0f mB/t for %.2f burn ticks/t (%.0f mB each), Arcane %.0f mB/t for %.2f (%.0f mB each)", rs, rf,
                rs / rf, o[0], o[1], o[0] / o[1]));
            check(rs > 0 && o[0] > rs * 1.4 && o[0] / o[1] > rs / rf * 1.1, String.format("%.2fx the steam and %.0f%% more from each fuel than Railcraft's largest", o[0] / rs,
                100 * (o[0] / o[1] / (rs / rf) - 1)));
        }
    }
}
