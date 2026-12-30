package com.valier.tweaks;

import java.lang.reflect.Method;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraftforge.event.world.ChunkEvent;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * 2.24.2: land comes in without holding up the server. When a player crosses into the next chunk, the new strip of land
 * at the edge of their view (21 chunks at view distance 10) is asked for from the game's own background loader.
 * Hodgepodge (2.7.227 to 2.8.19) then asked for each of those chunks once more, only to see whether its trees and ores
 * were still missing, and that second question waited for the disk: a hitch for everyone at every border a flying
 * player crossed. Now it only looks at chunks that are there; the others are looked at when they arrive ({@link #onLoad}).
 * The chunks right around the player are still waited for, so nobody falls through land that isn't there yet.
 */
public final class ChunkStream {

    /** How near a player a chunk is still waited for, in chunks. */
    static final int NEAR = 2;
    /** Chunks not waited for, and waited for, since the start (for the self-test). */
    static int later, waited;

    /** Hodgepodge's question about a chunk of the new strip: the chunk, or null when it is still on its way. */
    public static Chunk get(ChunkProviderServer cps, int x, int z) {
        if (!TweaksConfig.chunkStream || cps.chunkExists(x, z)) return cps.provideChunk(x, z);
        if (near(cps.worldObj, x, z, NEAR)) {
            waited++;
            return cps.provideChunk(x, z);
        }
        later++;
        return null;
    }

    /** Whether a player is within so many chunks. */
    static boolean near(World world, int x, int z, int chunks) {
        List<?> players = world.playerEntities;
        for (int i = 0; i < players.size(); i++) {
            EntityPlayer p = (EntityPlayer) players.get(i);
            if (Math.abs((MathHelper.floor_double(p.posX) >> 4) - x) <= chunks && Math.abs((MathHelper.floor_double(p.posZ) >> 4) - z) <= chunks) return true;
        }
        return false;
    }

    /** Hodgepodge's list of chunks still without trees and ores: ChunkGenScheduler.forDimension(dim).trackIfUnpopulated(chunk, x, z). */
    private Method forDimension, track;

    ChunkStream() {
        if (!Loader.isModLoaded("hodgepodge")) return;
        try {
            Class<?> c = Class.forName("com.mitchej123.hodgepodge.mixins.hooks.ChunkGenScheduler");
            forDimension = c.getMethod("forDimension", int.class);
            track = c.getMethod("trackIfUnpopulated", Chunk.class, int.class, int.class);
        } catch (ReflectiveOperationException | LinkageError e) {
            track = null;
            ValierTweaks.LOG.info("[chunk stream] this Hodgepodge has no chunk list to tell ({})", e.toString());
        }
    }

    boolean tracks() {
        return track != null;
    }

    /** A chunk came in from disk without its trees and ores: Hodgepodge finishes it when its neighbours are there. */
    @SubscribeEvent
    public void onLoad(ChunkEvent.Load e) {
        if (track == null || !TweaksConfig.chunkStream || e.world.isRemote) return;
        Chunk c = e.getChunk();
        if (c.isTerrainPopulated || !near(e.world, c.xPosition, c.zPosition, MinecraftServer.getServer().getConfigurationManager().getViewDistance() + 1)) return;
        try {
            track.invoke(forDimension.invoke(null, e.world.provider.dimensionId), c, c.xPosition, c.zPosition);
        } catch (ReflectiveOperationException x) {
            track = null;
            ValierTweaks.LOG.warn("[chunk stream] Hodgepodge's chunk list can't be told any more", x);
        }
    }
}
