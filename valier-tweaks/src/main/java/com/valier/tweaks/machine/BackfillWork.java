package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidBlock;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.pipe.TeamScope;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;

/**
 * GregTech's Concrete Backfillers without the pipe: it fills what is open below it with concrete, layer by layer from the bottom, 16
 * blocks each way at MV, 32 at HV, 64 from EV on. The circuit sets a smaller reach. It loads no chunk, leaves other teams' land alone,
 * and asks before it places a block, as a player would be asked. Where a player stands it leaves the place open.
 */
final class BackfillWork extends GrandWork {

    static final int DOSE = 144, EUT = 96, TIME = 60, MANY = 16;
    private static final int LOOK = 256;

    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try {
            return ItemList.ConcreteBackfiller1.hasBeenSet() && GregTechAPI.sBlockConcretes != null && Materials.Concrete.getMolten(DOSE) != null;
        } catch (RuntimeException | LinkageError none) {
            return false;
        }
    }

    static int range(TileSoloMachine m) {
        int most = m.tier() < 3 ? 16 : m.tier() == 3 ? 32 : 64;
        return m.circuit > 0 ? Math.min(m.circuit, most) : most;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return false;
    }

    @Override
    boolean takes(Fluid f) {
        return f == Materials.Concrete.getMolten(1).getFluid();
    }

    @Override
    String note(TileSoloMachine m) {
        NBTTagCompound t = ((TileGrandMachine) m).own;
        if (!t.hasKey("Layer")) return range(m) + " blocks each way";
        return t.getBoolean("Full") ? "Everything below is filled. Turn a dial to look again" : "Filling at height " + t.getInteger("Layer") + ", " + range(m) + " blocks each way";
    }

    private static boolean open(Block b, World w, int x, int y, int z, boolean wet) {
        if (b == Blocks.air || b.isAir(w, x, y, z)) return true;
        return wet && (b instanceof IFluidBlock || b == Blocks.water || b == Blocks.flowing_water || b == Blocks.lava || b == Blocks.flowing_lava);
    }

    /** The floor of the hole under it; all the way down for the caves. */
    private static int floor(TileSoloMachine m, World w, int x, int z) {
        if (m.mode == 2) return 1;
        int y = m.yCoord - 1;
        while (y > 1 && open(w.getBlock(x, y - 1, z), w, x, y - 1, z, m.mode == 0)) y--;
        return Math.max(1, y);
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine base) {
        TileGrandMachine m = (TileGrandMachine) base;
        World w = m.getWorldObj();
        if (m.tier() < 2) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        int[] mid = Shape.offset(m.facing, 0, 0, 1);
        int cx = m.xCoord + mid[0], cz = m.zCoord + mid[2], r = range(m), all = (2 * r + 1) * (2 * r + 1), plan = r * 4 + m.mode;
        NBTTagCompound t = m.own;
        if (!t.hasKey("Layer") || t.getInteger("Plan") != plan) {
            t.setInteger("Plan", plan);
            t.setInteger("Layer", floor(m, w, cx, cz));
            t.setInteger("Column", 0);
            t.setBoolean("Full", false);
        }
        if (t.getBoolean("Full")) {
            m.why = TileSoloMachine.DRY;
            return null;
        }
        int credit = t.getInteger("Credit"), have = credit / DOSE; // concrete of places that refused it, when the tank was full
        for (FluidStack f : m.fluidIn) if (f != null && takes(f.getFluid())) have += f.amount / DOSE;
        if (have == 0) {
            m.why = TileRecipeMachine.IDLE;
            return null;
        }
        // 24 ticks a block at MV, half that a tier, and sixteen at once when a tick is too long for one
        double each = Math.max(.5, TIME * .4 / (1 << Math.min(8, m.tier() - 2)));
        int want = Math.min(have, Math.max(1, Math.min(MANY, (int) Math.ceil(20 / each)))), n = 0, look = LOOK, y = t.getInteger("Layer"), at = t.getInteger("Column");
        int[] place = new int[want * 3];
        while (y < m.yCoord && look > 0 && n < want) {
            for (; at < all && look > 0 && n < want; at++) {
                int[] c = Prospector.column(at);
                int x = cx + c[0], z = cz + c[1];
                look--;
                if (!w.blockExists(x, y, z)) continue;
                Chunk chunk = w.getChunkFromBlockCoords(x, z);
                ExtendedBlockStorage part = chunk.getBlockStorageArray()[y >> 4];
                Block b = part == null ? Blocks.air : part.getBlockByExtId(x & 15, y & 15, z & 15);
                if (!open(b, w, x, y, z, m.mode != 1) || !TeamScope.mayMine(m.owner, w, x, z)) continue;
                place[n * 3] = x;
                place[n * 3 + 1] = y;
                place[n++ * 3 + 2] = z;
            }
            if (at >= all) {
                at = 0;
                y++;
            }
        }
        t.setInteger("Layer", y);
        t.setInteger("Column", at);
        if (n == 0) {
            boolean full = y >= m.yCoord;
            t.setBoolean("Full", full);
            m.why = full ? TileSoloMachine.DRY : TileSoloMachine.SEEKING;
            m.changed = !full;
            m.saveSoon();
            return null;
        }
        int left = n * DOSE, spare = Math.min(left, credit);
        left -= spare;
        t.setInteger("Credit", credit - spare);
        for (int i = 0; i < m.fluidIn.length && left > 0; i++) {
            FluidStack f = m.fluidIn[i];
            if (f == null || !takes(f.getFluid())) continue;
            int k = Math.min(left, f.amount);
            f.amount -= k;
            left -= k;
            if (f.amount <= 0) m.fluidIn[i] = null;
        }
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.out = new ItemStack[0];
        j.chance = new int[0];
        j.fluid = new FluidStack[0];
        j.fluidChance = new int[0];
        j.parallel = 1;
        j.eut = EUT;
        j.total = each * n;
        j.power = EUT * TIME * .32 / each; // what a block costs GregTech's at MV, a third of it, at any voltage
        TileSoloMachine.wholeBatch(j);
        j.extra = new NBTTagCompound();
        j.extra.setIntArray("Places", java.util.Arrays.copyOf(place, n * 3));
        m.saveSoon();
        return j;
    }

    @Override
    void done(TileSoloMachine m, TileRecipeMachine.Job j) {
        World w = m.getWorldObj();
        int[] p = j.extra == null ? new int[0] : j.extra.getIntArray("Places");
        int back = 0;
        if (w instanceof WorldServer && m.owner != null) {
            FakePlayer mason = FakePlayerFactory.get((WorldServer) w, new GameProfile(m.owner, "[Grout Spire]"));
            for (int i = 0; i + 2 < p.length; i += 3) if (!pour(m, (WorldServer) w, mason, p[i], p[i + 1], p[i + 2])) back += DOSE;
        }
        if (back > 0) {
            back -= Math.max(0, m.add(m.fluidIn, Materials.Concrete.getMolten(back), back, true));
            NBTTagCompound t = ((TileGrandMachine) m).own;
            t.setInteger("Credit", t.getInteger("Credit") + back);
        }
        m.saveSoon();
    }

    private static boolean pour(TileSoloMachine m, WorldServer w, FakePlayer mason, int x, int y, int z) {
        if (y >= m.yCoord || !w.blockExists(x, y, z) || !TeamScope.mayMine(m.owner, w, x, z)) return false;
        Block b = w.getBlock(x, y, z);
        if (!open(b, w, x, y, z, m.mode != 1)) return false;
        if (!w.getEntitiesWithinAABB(EntityPlayer.class, AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1)).isEmpty()) return false;
        if (MinecraftServer.getServer().isBlockProtected(w, x, y, z, mason) || !w.canMineBlock(mason, x, y, z)) return false;
        BlockSnapshot was = BlockSnapshot.getBlockSnapshot(w, x, y, z);
        if (!w.setBlock(x, y, z, GregTechAPI.sBlockConcretes, 8, 3)) return false;
        if (ForgeEventFactory.onPlayerBlockPlace(mason, was, ForgeDirection.UP).isCanceled()) {
            was.restore(true, false);
            return false;
        }
        return true;
    }
}
