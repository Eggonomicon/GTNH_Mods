package com.valier.tweaks.machine;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.world.BlockEvent;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.pipe.TeamScope;

import gregtech.common.ores.OreManager;

/**
 * GregTech's miners without the pipe: the natural ore below it, the column under it first and then ring by ring, 12 blocks each way at
 * LV and 8 more a tier. Four times as fast as theirs at a fifth of the EU. It loads no chunk, leaves other teams' land alone, and
 * asks spawn protection and the break event before it takes a block; one it may not take is left behind.
 */
final class Prospector extends SoloWork {

    private static final int EUT = 8, TIME = 50, LOOK = 128;

    static int range(int tier) {
        return Math.min(40, 4 + 8 * tier);
    }

    private static int columns(TileSoloMachine m) {
        int side = 2 * range(m.tier()) + 1;
        return side * side;
    }

    /** Where the n-th column is: rings round the middle, nearest first. */
    static int[] column(int n) {
        if (n == 0) return new int[] { 0, 0 };
        int r = (int) Math.ceil((Math.sqrt(n + 1.0) - 1) / 2), i = n - (2 * r - 1) * (2 * r - 1), side = i / (2 * r), at = i % (2 * r);
        switch (side) {
            case 0:
                return new int[] { -r + at, -r };
            case 1:
                return new int[] { r, -r + at };
            case 2:
                return new int[] { r - at, r };
            default:
                return new int[] { -r, r - at };
        }
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return false;
    }

    @Override
    String note(TileSoloMachine m) {
        int all = columns(m);
        return m.prospectAt >= all ? "All ore in reach is mined" : "Looking: " + 100L * m.prospectAt / all + "% of " + range(m.tier()) + " blocks each way";
    }

    private static boolean may(TileSoloMachine m, World w, int x, int z) {
        return m.owner != null && w instanceof WorldServer && w.blockExists(x, 64, z) && TeamScope.mayMine(m.owner, w, x, z);
    }

    private static Random luck(World w, int x, int y, int z) {
        return new Random(w.getSeed() ^ x * 315782527L ^ z * 82365119L ^ y);
    }

    private static void next(TileSoloMachine m) {
        m.prospectAt++;
        m.prospectY = -1;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        World w = m.getWorldObj();
        int all = columns(m), look = LOOK;
        while (m.prospectAt < all && look > 0) {
            int[] c = column(m.prospectAt);
            int x = m.xCoord + c[0], z = m.zCoord + c[1];
            if (!may(m, w, x, z)) {
                look -= 8;
                next(m);
                continue;
            }
            Chunk chunk = w.getChunkFromBlockCoords(x, z);
            ExtendedBlockStorage[] parts = chunk.getBlockStorageArray();
            if (m.prospectY < 0 || m.prospectY >= m.yCoord) m.prospectY = m.yCoord - 1;
            for (; m.prospectY > 0 && look > 0; m.prospectY--) {
                int y = m.prospectY;
                look--;
                if (parts[y >> 4] == null) {
                    m.prospectY = y & ~15; // air to the next section
                    continue;
                }
                Block b = parts[y >> 4].getBlockByExtId(x & 15, y & 15, z & 15);
                int meta = parts[y >> 4].getExtBlockMetadata(x & 15, y & 15, z & 15);
                if (!GrandDrills.Ore.ore(b, meta)) continue;
                List<ItemStack> drops = OreManager.mineBlock(luck(w, x, y, z), w, x, y, z, true, 0, true, true);
                if (drops.isEmpty() || drops.size() > 9) continue;
                if (!m.fits(drops.toArray(new ItemStack[0]), null, 1)) {
                    m.why = TileRecipeMachine.FULL;
                    return null;
                }
                TileRecipeMachine.Job job = job(m, drops, 1, EUT, TIME);
                // 40 ticks at LV, half that a tier down to 5: more breaking than that is only lag. 256 EU an ore, as fast as it goes
                job.total = Math.max(5, TIME * .8 / (1 << Math.min(3, m.tier() - 1)));
                job.power = EUT * TIME * .64 / job.total;
                job.extra = new NBTTagCompound();
                job.extra.setInteger("X", x);
                job.extra.setInteger("Y", y);
                job.extra.setInteger("Z", z);
                job.extra.setString("Target", Block.blockRegistry.getNameForObject(b));
                job.extra.setInteger("Meta", meta);
                return job;
            }
            if (m.prospectY <= 0) next(m);
        }
        m.why = m.prospectAt < all ? TileSoloMachine.SEEKING : TileSoloMachine.DRY;
        m.changed = m.prospectAt < all;
        return null;
    }

    @Override
    void done(TileSoloMachine m, TileRecipeMachine.Job job) {
        if (!mine(m, job)) {
            m.finished -= job.count();
            job.out = new ItemStack[0];
        }
        if (m.prospectY > 0) m.prospectY--; // taken, or left behind for good
        m.saveSoon();
    }

    private static boolean mine(TileSoloMachine m, TileRecipeMachine.Job job) {
        World w = m.getWorldObj();
        if (job.extra == null || !m.fits(job.out, null, 1)) return false;
        int x = job.extra.getInteger("X"), y = job.extra.getInteger("Y"), z = job.extra.getInteger("Z");
        if (!may(m, w, x, z) || !is(w, x, y, z, job.extra)) return false;
        WorldServer server = (WorldServer) w;
        FakePlayer miner = FakePlayerFactory.get(server, new GameProfile(m.owner, "[Arcane Prospector]"));
        if (MinecraftServer.getServer()
            .isBlockProtected(server, x, y, z, miner) || !server.canMineBlock(miner, x, y, z)
            || MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(x, y, z, server, w.getBlock(x, y, z), job.extra.getInteger("Meta"), miner))) return false;
        if (m.isInvalid() || !is(w, x, y, z, job.extra)) return false; // whoever was asked changed it
        OreManager.mineBlock(luck(w, x, y, z), w, x, y, z, true, 0, false, true);
        return !is(w, x, y, z, job.extra);
    }

    private static boolean is(World w, int x, int y, int z, NBTTagCompound t) {
        Block b = w.getBlock(x, y, z);
        int meta = w.getBlockMetadata(x, y, z);
        return meta == t.getInteger("Meta") && t.getString("Target")
            .equals(Block.blockRegistry.getNameForObject(b)) && GrandDrills.Ore.ore(b, meta);
    }
}
