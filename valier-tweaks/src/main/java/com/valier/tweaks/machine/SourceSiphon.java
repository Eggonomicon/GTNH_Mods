package com.valier.tweaks.machine;

import java.util.Collections;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidBlock;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.LootSpawners;
import gregtech.api.util.GTModHandler;

/** A vertical, loaded-column pickup. The paid job carries a preview only. Drain on completion. */
final class SourceSiphon extends SoloWork {

    private static final GameProfile PROFILE = new GameProfile(UUID.fromString("ad3ae784-7849-42e6-beb6-760136fa95a0"), "[ValierSiphon]");
    private final ItemStack pipe = GTModHandler.getIC2Item("miningPipe", 1);

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return s != null && pipe != null && TileMachine.same(pipe, s);
    }

    int reach(TileSoloMachine m) {
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack s = m.slots[i];
            if (takes(null, 0, s)) return 1 + Math.min(15, Math.max(0, s.stackSize));
        }
        return 1;
    }

    static int target(TileSoloMachine m, WorldServer w, int reach) {
        int x = m.xCoord, z = m.zCoord;
        for (int d = 1; d <= reach && d <= m.yCoord; d++) {
            int y = m.yCoord - d;
            if (!w.blockExists(x, y, z)) break;
            Block b = w.getBlock(x, y, z);
            if (b == Blocks.air) continue;
            if (w.getTileEntity(x, y, z) != null) break;
            if (b == Blocks.water || b == Blocks.flowing_water || b == Blocks.lava || b == Blocks.flowing_lava) {
                if (w.getBlockMetadata(x, y, z) != 0) continue;
                return y;
            }
            if (b instanceof IFluidBlock && ((IFluidBlock) b).canDrain(w, x, y, z)) return y;
            break;
        }
        return -1;
    }

    static FluidStack peek(WorldServer w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        if (b instanceof IFluidBlock) {
            int meta = w.getBlockMetadata(x, y, z);
            FluidStack f = ((IFluidBlock) b).drain(w, x, y, z, false);
            // some mods' blocks (flux goo, honey, Railcraft's steam) are gone after a mere look: put it back
            if (w.getBlock(x, y, z) != b || w.getBlockMetadata(x, y, z) != meta) w.setBlock(x, y, z, b, meta, 2);
            return f;
        }
        if (w.getBlockMetadata(x, y, z) != 0) return null;
        if (b == Blocks.lava || b == Blocks.flowing_lava) return new FluidStack(FluidRegistry.LAVA, 1000);
        if (b == Blocks.water || b == Blocks.flowing_water) return new FluidStack(FluidRegistry.WATER, 1000);
        return null;
    }

    private static boolean permitted(WorldServer w, int x, int y, int z) {
        FakePlayer actor = FakePlayerFactory.get(w, PROFILE);
        actor.setPosition(x + .5, y + 1, z + .5);
        return w.canMineBlock(actor, x, y, z) && LootSpawners.mayChange(actor, w, x, y, z);
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        if (!(m.getWorldObj() instanceof WorldServer)) return null;
        WorldServer w = (WorldServer) m.getWorldObj();
        int x = m.xCoord, z = m.zCoord, y = target(m, w, reach(m));
        if (y < 0) return null;
        FluidStack f = peek(w, x, y, z);
        if (f == null || f.getFluid() == null || f.amount <= 0 || f.amount > 1000) return null;
        if (m.add(m.fluidOut, f, f.amount, false) != f.amount) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        if (!permitted(w, x, y, z)) return null;
        TileRecipeMachine.Job j = job(m, Collections.<ItemStack>emptyList(), 1, 30, 25);
        j.extra = new NBTTagCompound();
        j.extra.setInteger("IntakeY", y);
        j.fluid = new FluidStack[] { f.copy() };
        j.fluidChance = new int[] { 10000 };
        return j;
    }

    @Override
    void done(TileSoloMachine m, TileRecipeMachine.Job j) {
        // finish() has already counted this job. An invalidated intake produces nothing and does not count.
        FluidStack expected = j.fluid.length == 1 ? j.fluid[0] : null;
        j.fluid = new FluidStack[0];
        m.finished--;
        if (expected == null || j.extra == null || !j.extra.hasKey("IntakeY") || !(m.getWorldObj() instanceof WorldServer)) return;
        WorldServer w = (WorldServer) m.getWorldObj();
        int x = m.xCoord, z = m.zCoord, y = j.extra.getInteger("IntakeY");
        if (y < 0 || target(m, w, reach(m)) != y || !permitted(w, x, y, z)) return;
        FluidStack f = peek(w, x, y, z);
        if (f == null || f.amount != expected.amount || !expected.isFluidEqual(f)
            || m.add(m.fluidOut, f, f.amount, false) != f.amount) return;
        Block b = w.getBlock(x, y, z);
        if (b instanceof IFluidBlock) {
            // Forge's finite blocks clear themselves first and then report 0 mB: what counts is that the block is gone
            int meta = w.getBlockMetadata(x, y, z);
            ((IFluidBlock) b).drain(w, x, y, z, true);
            if (w.getBlock(x, y, z) == b && w.getBlockMetadata(x, y, z) == meta) return;
        } else if (!w.setBlockToAir(x, y, z)) return;
        j.fluid = new FluidStack[] { f.copy() };
        m.finished++;
        m.markDirty();
    }

    @Override
    String note(TileSoloMachine m) {
        return m.why == TileRecipeMachine.FULL ? "Drain the output" : "Source below, reach " + reach(m);
    }
}
