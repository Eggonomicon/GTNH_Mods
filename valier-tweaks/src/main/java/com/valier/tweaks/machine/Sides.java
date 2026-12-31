package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.BlockChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.inventory.InventoryLargeChest;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

/**
 * 2.30.0: what each side of a machine is for, items and fluids apart: only in, only out, closed, or it fetches from what
 * stands there or hands its products to it. So chests, barrels, tanks and other machines work side by side with no pipe. A
 * multiblock's sides are those of its hatches. Nothing is looked at until a side is set to fetch or to hand out.
 */
public final class Sides {

    public static final int BOTH = 0, IN = 1, OUT = 2, PULL = 3, PUSH = 4, CLOSED = 5, MODES = 6;
    public static final String[] MODE = { "In and out", "Only in", "Only out", "Pull in", "Push out", "Closed" };
    /** As a player sees them who stands before it. */
    public static final String[] SIDE = { "Bottom", "Top", "Front", "Back", "Left", "Right" };
    /** The first six are for items, the others for fluids. */
    public static final int ALL = 12;
    private static final int EVERY = 10, LOOK = 100;

    private Sides() {}

    /** Which of its own sides looks that way; -1: none does. */
    public static int of(int facing, int side) {
        if (side < 0 || side > 5) return -1;
        if (side < 2) return side;
        if (side == facing) return 2;
        if (side == ForgeDirection.OPPOSITES[facing]) return 3;
        ForgeDirection f = ForgeDirection.getOrientation(facing), s = ForgeDirection.getOrientation(side);
        return s.offsetX == f.offsetZ && s.offsetZ == -f.offsetX ? 5 : 4;
    }

    /** The way one of its own sides looks. */
    public static ForgeDirection way(int facing, int own) {
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) if (of(facing, d.ordinal()) == own) return d;
        return ForgeDirection.UNKNOWN;
    }

    static int mode(TileMachine m, int side, boolean fluid) {
        int own = m.sides == null ? -1 : of(m.facing, side);
        return own < 0 ? BOTH : m.sides[own + (fluid ? 6 : 0)];
    }

    static boolean in(TileMachine m, int side, boolean fluid) {
        int k = mode(m, side, fluid);
        return k == BOTH || k == IN || k == PULL;
    }

    static boolean out(TileMachine m, int side, boolean fluid) {
        int k = mode(m, side, fluid);
        return k == BOTH || k == OUT || k == PUSH;
    }

    /** A side set anew. All of them as they were at first take no place. */
    static void set(TileMachine m, int i, int mode) {
        if (i < 0 || i >= ALL) return;
        byte[] l = m.sides == null ? new byte[ALL] : m.sides;
        l[i] = (byte) Math.floorMod(mode, MODES);
        boolean any = false;
        for (byte b : l) any |= b != BOTH;
        m.sides = any ? l : null;
        m.doors = null;
        // Pipes that looked before look again
        m.getWorldObj().notifyBlocksOfNeighborChange(m.xCoord, m.yCoord, m.zCoord, m.getBlockType());
        m.saveSoon();
    }

    static byte[] read(byte[] l) {
        if (l == null || l.length != ALL) return null;
        for (byte b : l) if (b < 0 || b >= MODES) return null;
        return l;
    }

    /** A block of it that lets things through, and what stands before one of its sides. */
    static final class Door {

        final TileMachineIO io;
        final ForgeDirection way;
        final int items, fluids;
        /** Rounds it sits out, longer each time that nothing moves. */
        int rest, wait;

        Door(TileMachineIO io, ForgeDirection way, int items, int fluids) {
            this.io = io;
            this.way = way;
            this.items = items;
            this.fluids = fluids;
        }
    }

    private static List<Door> doors(TileMachine m) {
        List<Door> l = new ArrayList<>();
        World w = m.getWorldObj();
        if (m instanceof TileSoloMachine && !(m instanceof TileGrandMachine)) for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) door(l, m, m, d);
        else {
            int[] f = TileMachine.faces(m.shape(), m.length, m.facing);
            for (int i = 0; i < f.length; i += 5) {
                ForgeDirection d = ForgeDirection.getOrientation(f[i + 3]);
                int x = m.xCoord + f[i] - d.offsetX, y = m.yCoord + f[i + 1] - d.offsetY, z = m.zCoord + f[i + 2] - d.offsetZ;
                TileEntity te = w.blockExists(x, y, z) ? w.getTileEntity(x, y, z) : null;
                if (te instanceof TileMachineIO && ((TileMachineIO) te).machine() == m) door(l, m, (TileMachineIO) te, d);
            }
        }
        return l;
    }

    private static void door(List<Door> l, TileMachine m, TileMachineIO io, ForgeDirection d) {
        int a = mode(m, d.ordinal(), false), b = mode(m, d.ordinal(), true);
        if (a == PULL || a == PUSH || b == PULL || b == PUSH) l.add(new Door(io, d, a, b));
    }

    /** Every half second, for a machine with a side set to it. */
    static void move(TileMachine m) {
        if (m.sides == null || m.clock % EVERY != 0) return;
        if (m.doors == null || m.clock - m.doorsAt >= LOOK) {
            m.doors = doors(m);
            m.doorsAt = m.clock;
        }
        World w = m.getWorldObj();
        for (Door d : m.doors) {
            if (d.io.isInvalid()) continue;
            if (d.wait > 0) {
                d.wait--;
                continue;
            }
            int x = d.io.xCoord + d.way.offsetX, y = d.io.yCoord + d.way.offsetY, z = d.io.zCoord + d.way.offsetZ;
            TileEntity te = w.blockExists(x, y, z) ? w.getTileEntity(x, y, z) : null;
            if (te == null || te instanceof TileMachineIO && ((TileMachineIO) te).machine() == m) continue;
            int side = d.way.getOpposite().ordinal();
            boolean any = false;
            if ((d.items == PULL || d.items == PUSH) && te instanceof IInventory) {
                IInventory inv = whole(w, te);
                any = d.items == PUSH ? push(m, d.io, inv, side) : pull(m, d.io, inv, side);
            }
            if ((d.fluids == PULL || d.fluids == PUSH) && te instanceof IFluidHandler) {
                any |= d.fluids == PUSH ? push(m, d.io, (IFluidHandler) te, d.way.getOpposite()) : pull(m, d.io, (IFluidHandler) te, d.way.getOpposite());
            }
            d.wait = d.rest = any ? 0 : Math.min(3, d.rest + 1);
        }
    }

    /** Both halves of a chest, also of one that can't be opened because a machine stands on it. */
    private static IInventory whole(World w, TileEntity te) {
        if (!(te instanceof TileEntityChest) || !(te.getBlockType() instanceof BlockChest)) return (IInventory) te;
        for (int i = 2; i < 6; i++) {
            ForgeDirection d = ForgeDirection.getOrientation(i);
            int x = te.xCoord + d.offsetX, z = te.zCoord + d.offsetZ;
            if (!w.blockExists(x, te.yCoord, z) || w.getBlock(x, te.yCoord, z) != te.getBlockType()) continue;
            TileEntity o = w.getTileEntity(x, te.yCoord, z);
            if (o instanceof TileEntityChest) return i % 2 == 0 ? new InventoryLargeChest("", (IInventory) o, (IInventory) te) : new InventoryLargeChest("", (IInventory) te, (IInventory) o);
        }
        return (IInventory) te;
    }

    private static boolean push(TileMachine m, TileMachineIO io, IInventory to, int side) {
        boolean any = false;
        for (int i = 0; i < m.slots.length; i++) {
            ItemStack s = m.slots[i];
            if (s == null || !io.canExtractItem(i, s, -1)) continue;
            ItemStack left = TileEntityHopper.func_145889_a(to, s.copy(), side);
            int went = s.stackSize - (left == null ? 0 : left.stackSize);
            if (went > 0) m.take(i, went);
            any |= went > 0;
        }
        return any;
    }

    private static boolean pull(TileMachine m, TileMachineIO io, IInventory from, int side) {
        int[] l = from instanceof ISidedInventory ? ((ISidedInventory) from).getAccessibleSlotsFromSide(side) : null;
        int n = l == null ? from.getSizeInventory() : l.length;
        List<ItemStack> refused = new ArrayList<>();
        boolean any = false;
        for (int k = 0; k < n; k++) {
            int i = l == null ? k : l[k];
            ItemStack s = from.getStackInSlot(i);
            if (s == null || s.stackSize <= 0 || from instanceof ISidedInventory && !((ISidedInventory) from).canExtractItem(i, s, side)) continue;
            // Place by place, so that nothing is ever taken that finds none: first to more of its own kind
            boolean known = false;
            for (ItemStack r : refused) known |= TileMachine.same(r, s);
            if (known) continue;
            ItemStack kind = s.copy();
            int before = s.stackSize;
            for (int pass = 0; pass < 2; pass++) for (int q = 0; q < m.slots.length; q++) {
                ItemStack has = m.slots[q];
                s = from.getStackInSlot(i);
                if (s == null || s.stackSize <= 0) break;
                if (pass == 0 ? has == null || !TileMachine.same(has, s) : has != null) continue;
                if (!io.isItemValidForSlot(q, s)) continue;
                int room = Math.min(64, s.getMaxStackSize()) - (has == null ? 0 : has.stackSize);
                if (room <= 0) continue;
                ItemStack got = from.decrStackSize(i, Math.min(room, s.stackSize));
                if (got == null || got.stackSize <= 0) break;
                if (has != null) got.stackSize += has.stackSize;
                m.put(q, got);
                from.markDirty();
                any = true;
            }
            s = from.getStackInSlot(i);
            if (s != null && s.stackSize == before && refused.size() < 16) refused.add(kind); // no place for more of these now
        }
        return any;
    }

    private static boolean push(TileMachine m, TileMachineIO io, IFluidHandler to, ForgeDirection side) {
        boolean any = false;
        for (FluidTankInfo t : m.tanks()) {
            if (t == null || t.fluid == null || t.fluid.amount <= 0 || !io.canDrain(ForgeDirection.UNKNOWN, t.fluid.getFluid()) || !to.canFill(side, t.fluid.getFluid())) continue;
            FluidStack may = m.drain(t.fluid.copy(), t.fluid.amount, false);
            int went = may == null || may.amount <= 0 ? 0 : to.fill(side, may.copy(), true);
            if (went > 0) m.drain(may, went, true);
            any |= went > 0;
        }
        return any;
    }

    private static boolean pull(TileMachine m, TileMachineIO io, IFluidHandler from, ForgeDirection side) {
        FluidTankInfo[] l = from.getTankInfo(side);
        if (l == null) return false;
        boolean any = false;
        for (FluidTankInfo t : l) {
            if (t == null || t.fluid == null || t.fluid.amount <= 0 || !from.canDrain(side, t.fluid.getFluid()) || !io.canFill(ForgeDirection.UNKNOWN, t.fluid.getFluid())) continue;
            FluidStack may = from.drain(side, t.fluid.copy(), false);
            int room = may == null || may.amount <= 0 ? 0 : io.fill(ForgeDirection.UNKNOWN, may.copy(), false);
            if (room <= 0) continue;
            may.amount = Math.min(room, may.amount);
            FluidStack got = from.drain(side, may, true);
            if (got != null && got.amount > 0) io.fill(ForgeDirection.UNKNOWN, got, true);
            any = true;
        }
        return any;
    }
}
