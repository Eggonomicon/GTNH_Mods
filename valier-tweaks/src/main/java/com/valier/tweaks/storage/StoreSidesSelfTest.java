package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.machine.Sides;

import cpw.mods.fml.common.Loader;

/** Part of {@code selftest barrels} (2.33.0): barrels, chests and controllers that fetch and hand over by themselves ({@link StoreSides}). */
final class StoreSidesSelfTest {

    private static final ForgeDirection E = ForgeDirection.EAST, W = ForgeDirection.WEST, U = ForgeDirection.UP, D = ForgeDirection.DOWN;
    private final BarrelSelfTest t;
    private final WorldServer w;
    private final int x, y, z;
    private final List<int[]> mine = new ArrayList<>();

    StoreSidesSelfTest(BarrelSelfTest t) {
        this.t = t;
        w = t.world;
        x = t.bx + 8;
        y = t.y + 6;
        z = t.bz + 8;
    }

    private TileEntity put(int dx, int dy, int dz, Block b, int meta) {
        w.setBlock(x + dx, y + dy, z + dz, b, meta, 2);
        int[] at = { x + dx, y + dy, z + dz };
        mine.add(at);
        return w.getTileEntity(at[0], at[1], at[2]);
    }

    private TileBarrel barrel(int dx, int dy, int dz, int tier) {
        TileBarrel b = (TileBarrel) put(dx, dy, dz, ModBlocks.barrel, tier);
        b.tier = tier;
        b.owner = BarrelSelfTest.OWNER;
        b.store();
        return b;
    }

    private static void set(StoreSides.Host h, ForgeDirection d, int mode) {
        StoreSides s = h.sides();
        s.set(Sides.of(StoreSides.facing((TileEntity) h), d.ordinal()) + 6 * (s.kind() - 1), mode);
    }

    private static int count(IInventory i, ItemStack s) {
        int n = 0;
        for (int k = 0; k < i.getSizeInventory(); k++) {
            ItemStack o = i.getStackInSlot(k);
            if (o != null && o.isItemEqual(s)) n += o.stackSize;
        }
        return n;
    }

    /** As the server's ticks would. */
    private static void ticks(int n) {
        for (int i = 0; i < n; i++) StoreSides.tick(i);
    }

    private void clear() {
        for (int[] p : mine) {
            TileEntity te = w.getTileEntity(p[0], p[1], p[2]);
            if (te instanceof TileBarrel) ((TileBarrel) te).pickedUp = true;
            if (te instanceof TileTankBarrel) ((TileTankBarrel) te).pickedUp = true;
            if (te instanceof TileArcaneChest) ((TileArcaneChest) te).pickedUp = true;
            if (te instanceof IInventory && !(te instanceof StoreSides.Host)) for (int i = 0; i < ((IInventory) te).getSizeInventory(); i++) ((IInventory) te).setInventorySlotContents(i, null);
            w.setBlockToAir(p[0], p[1], p[2]);
        }
        mine.clear();
    }

    void run() {
        int before = StoreSides.listed();
        try {
            items();
            clear();
            round();
            clear();
            many();
            clear();
            fluids();
            clear();
            if (Loader.isModLoaded("gregtech")) Gt.run(this);
            clear();
            perf();
        } finally {
            clear();
        }
        SelfTest.check(StoreSides.listed() == before, "side tabs: with the blocks gone nothing is looked at any more (" + StoreSides.listed() + ")");
    }

    private void items() {
        ItemStack iron = new ItemStack(Items.iron_ingot), dirt = new ItemStack(Blocks.dirt);
        TileBarrel b = barrel(0, 0, 0, BarrelTier.LV);
        IInventory above = (IInventory) put(0, 1, 0, Blocks.chest, 2), below = (IInventory) put(0, -1, 0, Blocks.chest, 2);
        for (int i = 0; i < 5; i++) above.setInventorySlotContents(i, new ItemStack(Items.iron_ingot, 64));
        above.setInventorySlotContents(9, new ItemStack(Blocks.dirt, 7));
        int listed = StoreSides.listed();
        ticks(40);
        SelfTest.check(listed == StoreSides.listed() && b.store()
            .count() == 0 && count(above, iron) == 320, "side tabs: until a side is set, a barrel fetches nothing and isn't even listed");
        b.store()
            .insert(iron, 1, false);
        set(b, U, Sides.PULL);
        ticks(10);
        SelfTest.check(StoreSides.listed() == listed + 1 && b.store()
            .count() == 321 && count(above, iron) == 0 && count(above, dirt) == 7, "side tabs: Pull in on top fetches the chest's 320 iron in one round and leaves the dirt (" + b.store()
                .count() + ")");
        b.store().keep = 20;
        set(b, D, Sides.PUSH);
        ticks(10);
        SelfTest.check(b.store()
            .count() == 20 && count(below, iron) == 301, "side tabs: Push out at the bottom hands over all but the 20 it keeps (" + b.store()
                .count() + ", " + count(below, iron) + ")");
        // pipes and hoppers still can, on every side
        SelfTest.check(b.canInsertItem(TileBarrel.IN, iron, 0) && b.canExtractItem(TileBarrel.OUT, iron, 1), "side tabs: hoppers may still bring and take on every side");
        // full: nothing is lost
        b.store().keep = 0;
        b.store()
            .insert(iron, 5000, false);
        ticks(80);
        long there = b.store()
            .count() + count(below, iron);
        SelfTest.check(count(below, iron) == 27 * 64 && there == 5321, "side tabs: a full chest takes no more, and none is lost (" + there + ")");
        // saved
        NBTTagCompound n = new NBTTagCompound();
        b.writeToNBT(n);
        TileBarrel o = new TileBarrel();
        o.readFromNBT(n);
        SelfTest.check(Arrays.equals(o.sides()
            .shown(), b.sides()
                .shown()) && o.sides()
                    .shown().length == Sides.ALL, "side tabs: saved and loaded with the barrel");
        w.removeTileEntity(x, y, z);
        b.pickedUp = true;
        int gone = StoreSides.listed();
        w.setTileEntity(x, y, z, o);
        SelfTest.check(gone == listed && StoreSides.listed() == listed + 1, "side tabs: loaded with its chunk it goes on, and one that is gone is not looked at");
        // a double chest, one half beside it
        IInventory half = (IInventory) put(1, 0, 0, Blocks.chest, 2), far = (IInventory) put(2, 0, 0, Blocks.chest, 2);
        for (int i = 0; i < 27; i++) half.setInventorySlotContents(i, new ItemStack(Blocks.dirt, 64));
        set(o, U, Sides.BOTH);
        set(o, D, Sides.BOTH);
        boolean off = o.sides()
            .shown().length == 0 && StoreSides.listed() == listed;
        set(o, E, Sides.PUSH);
        ticks(40);
        SelfTest.check(off && count(far, iron) == 27 * 64, "side tabs: with all sides off it isn't listed; the far half of a double chest fills too (" + count(far, iron) + ")");
        // the menu: a fake one would not open, so its action by itself
        BarrelMenu m = new BarrelMenu(t.player.inventory, o, w, x, y, z);
        t.player.setPosition(x + .5, y, z + .5);
        m.apply(t.player, StoreSides.SET, 0, Sides.PULL, null, null);
        m.apply(t.player, StoreSides.SET, 7, Sides.PULL, null, null);
        m.apply(t.player, StoreSides.SET, 1, Sides.CLOSED, null, null);
        m.apply(t.player, StoreSides.SET, 99, Sides.PULL, null, null);
        int[] l = o.sides()
            .shown();
        m.receive(m.state(t.player));
        SelfTest.check(l.length == Sides.ALL && l[0] == Sides.PULL && l[7] == 0 && l[1] == 0 && Arrays.equals(l, m.sides()), "side tabs: the menu sets a barrel's items only, to fetch, to hand over or neither, and shows it (" + Arrays.toString(l) + ")");
    }

    /** What could go round in circles doesn't. */
    private void round() {
        ItemStack iron = new ItemStack(Items.iron_ingot);
        TileBarrel a = barrel(0, 0, 0, BarrelTier.LV), b = barrel(1, 0, 0, BarrelTier.LV);
        a.store()
            .insert(iron, 9000, false);
        set(a, E, Sides.PUSH);
        ticks(10);
        long one = b.store()
            .count();
        ticks(20);
        SelfTest.check(one == 4096 && a.store()
            .count() == 0 && b.store()
                .count() == 9000, "side tabs: barrel to barrel, 4,096 a round (" + one + ", then " + b.store()
                    .count() + ")");
        BarrelChannels d = BarrelChannels.get();
        d.join(a, "p:" + BarrelSelfTest.OWNER, "selftest-sides");
        d.join(b, "p:" + BarrelSelfTest.OWNER, "selftest-sides");
        boolean still = !a.sides()
            .move();
        SelfTest.check(still && a.store() == b.store() && a.store()
            .count() == 9000, "side tabs: two barrels of one channel hand each other nothing (" + a.store()
                .count() + ")");
        d.leave(a);
        d.leave(b);
        d.channels.values()
            .removeIf(c -> c.name.startsWith("selftest-"));
        TileBarrelController c = (TileBarrelController) put(0, 1, 0, ModBlocks.barrelController, 0);
        set(a, U, Sides.PUSH);
        set(c, D, Sides.PUSH);
        set(a, E, Sides.BOTH);
        long was = a.store()
            .count();
        boolean no = !a.sides()
            .move() && !c.sides()
                .move();
        SelfTest.check(no && a.store()
            .count() == was, "side tabs: nor do a controller and its own barrel");
    }

    /** A compressed chest and a controller: many kinds. */
    private void many() {
        TileArcaneChest c = (TileArcaneChest) put(0, 0, 0, ModBlocks.arcaneChest, 0);
        IInventory from = (IInventory) put(1, 0, 0, Blocks.chest, 2), to = (IInventory) put(-1, 0, 0, Blocks.chest, 2);
        int[] n = new int[16];
        for (int i = 0; i < 16; i++) from.setInventorySlotContents(i, new ItemStack(Blocks.wool, n[i] = 4 * i + 1, i));
        set(c, E, Sides.PULL);
        ticks(10);
        int all = 0;
        for (int k : n) all += k;
        boolean in = c.items() == all && c.kinds() == 16;
        set(c, W, Sides.PUSH);
        ticks(40);
        boolean out = c.items() == 0;
        for (int i = 0; i < 16; i++) out &= count(to, new ItemStack(Blocks.wool, 1, i)) == n[i];
        SelfTest.check(in && out, "side tabs: a compressed chest fetches 16 kinds from the chest on one side and hands them to the one on the other (" + all + ")");

        TileBarrelController b = (TileBarrelController) put(0, 0, 4, ModBlocks.barrelController, 0);
        TileBarrel p = barrel(0, -1, 4, BarrelTier.LV), q = barrel(0, -2, 4, BarrelTier.LV);
        p.store()
            .insert(new ItemStack(Blocks.wool, 1, 3), 10, false);
        q.store()
            .insert(new ItemStack(Blocks.wool, 1, 5), 10, false);
        IInventory box = (IInventory) put(1, 0, 4, Blocks.chest, 2), other = (IInventory) put(-1, 0, 4, Blocks.chest, 2);
        for (int i = 0; i < 16; i++) box.setInventorySlotContents(i, new ItemStack(Blocks.wool, 8, i));
        set(b, E, Sides.PULL);
        ticks(10);
        boolean got = p.store()
            .count() == 18 && q.store()
                .count() == 18 && count(box, new ItemStack(Blocks.wool, 1, 4)) == 8;
        set(b, E, Sides.BOTH);
        set(b, W, Sides.PUSH);
        ticks(10);
        SelfTest.check(got && count(other, new ItemStack(Blocks.wool, 1, 3)) == 18 && count(other, new ItemStack(Blocks.wool, 1, 5)) == 18,
            "side tabs: a Barrel Controller fetches only what its barrels hold, and hands over what they have");
    }

    private void fluids() {
        FluidStack water = new FluidStack(FluidRegistry.WATER, 1000), lava = new FluidStack(FluidRegistry.LAVA, 1000);
        TileFluidBarrel a = (TileFluidBarrel) put(0, 0, 0, ModBlocks.fluidBarrel, BarrelTier.LV), b = (TileFluidBarrel) put(1, 0, 0, ModBlocks.fluidBarrel, BarrelTier.LV),
            c = (TileFluidBarrel) put(-1, 0, 0, ModBlocks.fluidBarrel, BarrelTier.LV);
        a.insert(water, 300_000, false);
        c.insert(lava, 5_000, false);
        set(a, E, Sides.PUSH);
        set(a, W, Sides.PULL);
        ticks(10);
        SelfTest.check(a.amount() == 0 && b.amount() == 300_000 && c.amount() == 5_000, "side tabs: a fluid barrel pumps its 300,000 mB over in one round, and no lava into water (" + b.amount() + ")");
        ticks(10);
        long fetched = a.amount();
        ticks(40);
        SelfTest.check(fetched + c.amount() == 5_000 && a.amount() + b.amount() + c.amount() == 305_000, "side tabs: emptied, it fetches the lava, which the water barrel doesn't take; nothing is lost (" + fetched + ")");
        NBTTagCompound n = new NBTTagCompound();
        a.writeToNBT(n);
        TileFluidBarrel o = new TileFluidBarrel();
        o.readFromNBT(n);
        TankBarrelMenu m = new TankBarrelMenu(t.player.inventory, a, w, x, y, z);
        m.apply(t.player, StoreSides.SET, 0, Sides.PULL, null, null);
        m.apply(t.player, StoreSides.SET, 6, Sides.PULL, null, null);
        int[] l = a.sides()
            .shown();
        SelfTest.check(o.sides()
            .shown().length == Sides.ALL && l[0] == 0 && l[6] == Sides.PULL, "side tabs: a fluid barrel's are saved, and set for fluids only");
        TileFluidController k = (TileFluidController) put(0, 0, 4, ModBlocks.fluidController, 0);
        TileFluidBarrel under = (TileFluidBarrel) put(0, -1, 4, ModBlocks.fluidBarrel, BarrelTier.LV);
        TileEntity tank = put(1, 0, 4, ModBlocks.fluidBarrel, BarrelTier.LV);
        under.insert(water, 64_000, false);
        set(k, D, Sides.PUSH);
        boolean no = !k.sides()
            .move();
        SelfTest.check(no && under.amount() == 64_000 && tank != null, "side tabs: a fluid controller and its own barrels pump nothing round");
        if (ModBlocks.essentiaBarrel != null) {
            TileEntity e = put(0, 3, 0, ModBlocks.essentiaBarrel, 0);
            SelfTest.check(e instanceof TileTankBarrel && ((TileTankBarrel) e).sides() == null, "side tabs: an essentia barrel has none");
        }
    }

    /** What it costs: 256 barrels that have work, then the same with nowhere to put it. */
    private void perf() {
        ItemStack iron = new ItemStack(Items.iron_ingot);
        List<TileBarrel> l = new ArrayList<>();
        for (int i = 0; i < 256; i++) {
            TileBarrel b = barrel(-8 + i % 16, 4 + 2 * (i / 64), -8 + 2 * (i / 16 % 4), BarrelTier.LV), to = barrel(-8 + i % 16, 5 + 2 * (i / 64), -8 + 2 * (i / 16 % 4), BarrelTier.BASIC);
            b.store()
                .insert(iron, 30_000, false);
            to.store().voidOverflow = true;
            set(b, U, Sides.PUSH);
            l.add(b);
        }
        ticks(10);
        long t0 = System.nanoTime();
        ticks(50);
        double busy = (System.nanoTime() - t0) / 50 / 1000.0;
        long went = 0;
        for (TileBarrel b : l) went += 30_000 - b.store()
            .count();
        for (TileBarrel b : l) b.store()
            .extract(Integer.MAX_VALUE, false, false);
        ticks(100);
        t0 = System.nanoTime();
        ticks(200);
        double idle = (System.nanoTime() - t0) / 200 / 1000.0;
        SelfTest.log(String.format("side tabs: 256 barrels handing over 4,096 each twice a second: %.1f us a tick; with nothing to move: %.1f us a tick", busy, idle));
        SelfTest.check(went == 256L * 6 * 4096 && busy < 500 && idle < 100, String.format("side tabs: 256 busy barrels cost under 500 us a tick (%.1f), idle ones under 100 (%.1f; %d moved)", busy, idle, went));
    }

    /** With GregTech: into a machine's input, out of its output. */
    private static final class Gt {

        static void run(StoreSidesSelfTest s) {
            s.w.setBlock(s.x, s.y - 1, s.z, Blocks.stone);
            s.mine.add(new int[] { s.x, s.y - 1, s.z });
            ItemStack item = gregtech.api.enums.ItemList.Machine_LV_E_Furnace.get(1);
            item.tryPlaceItemIntoWorld(s.t.player, s.w, s.x, s.y - 1, s.z, 1, .5F, 1F, .5F);
            s.mine.add(new int[] { s.x, s.y, s.z });
            TileEntity te = s.w.getTileEntity(s.x, s.y, s.z);
            gregtech.api.metatileentity.implementations.MTEBasicMachine m = (gregtech.api.metatileentity.implementations.MTEBasicMachine) ((gregtech.api.interfaces.tileentity.IGregTechTileEntity) te).getMetaTileEntity();
            ItemStack ore = new ItemStack(Blocks.iron_ore), iron = new ItemStack(Items.iron_ingot);
            TileBarrel in = s.barrel(0, 1, 0, BarrelTier.LV), out = s.barrel(0, 0, 1, BarrelTier.LV);
            in.store()
                .insert(ore, 100, false);
            set(in, D, Sides.PUSH);
            set(out, ForgeDirection.NORTH, Sides.PULL);
            ticks(10);
            int got = count((IInventory) te, ore);
            SelfTest.check(got == 64 && in.store()
                .count() == 36, "side tabs: a barrel on a GregTech furnace fills its input (" + got + ")");
            m.setInventorySlotContents(m.getOutputSlot(), new ItemStack(Items.iron_ingot, 12));
            ticks(40);
            SelfTest.check(out.store()
                .count() == 12 && out.store()
                    .matches(iron) && count((IInventory) te, ore) == 64 + 0 * got, "side tabs: and one behind it fetches what it made, not what it is to work on (" + out.store()
                        .count() + ")");
        }
    }
}
