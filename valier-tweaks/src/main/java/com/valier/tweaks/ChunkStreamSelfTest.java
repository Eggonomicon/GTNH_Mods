package com.valier.tweaks;

import static com.valier.tweaks.SelfTest.check;
import static com.valier.tweaks.SelfTest.log;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code valiertweaks selftest chunkstream} (2.24.2, {@link ChunkStream}): a player flies two chunks a second over land
 * that is saved but not loaded, on two fresh strips each with and without the change (off, on, off, on), and what the
 * border crossings cost the server's tick is measured. The land must be in the world's folder already: x -1900..-1000,
 * z 0..1900 of the overworld (the run copies region files there), otherwise the step says so and fails.
 */
public final class ChunkStreamSelfTest {

    static final int STEPS = 32, EVERY = 10, X0 = -114;
    final WorldServer world = DimensionManager.getWorld(0);
    final ChunkProviderServer cps = world.theChunkProviderServer;
    FakePlayer p;
    int lane = -1, step, ticks, wait;
    long tickStart;
    final double[][] cross = new double[4][STEPS];
    final double[] worstTick = new double[4];
    final int[] missing = new int[4], unsent = new int[4], late = new int[4];
    final boolean[] away = new boolean[4], finished = new boolean[4];
    boolean was;

    static int z(int lane) {
        return 14 + lane * 25;
    }

    void start() {
        was = TweaksConfig.chunkStream;
        int saved = 0;
        for (int l = 0; l < 4; l++) for (int i = 0; i <= STEPS; i++)
            if (((net.minecraft.world.chunk.storage.AnvilChunkLoader) cps.currentChunkLoader).chunkExists(world, X0 + i, z(l))) saved++;
        check(saved == 4 * (STEPS + 1), "the land to fly over is saved: " + saved + " of " + 4 * (STEPS + 1) + " chunks on the way");
        check(new ChunkStream().tracks(), "Hodgepodge's list of unfinished chunks can be told");
        // At the end of every strip, one chunk is saved as if its trees and ores were still missing.
        for (int l = 0; l < 4; l++) {
            net.minecraft.world.chunk.Chunk c = cps.loadChunk(X0 + STEPS, z(l));
            c.isTerrainPopulated = false;
            c.setChunkModified();
            cps.unloadChunksIfNotNearSpawn(X0 + STEPS, z(l));
        }
        FMLCommonHandler.instance().bus().register(this);
    }

    void begin() {
        lane++;
        step = ticks = 0;
        TweaksConfig.chunkStream = lane % 2 == 1;
        p = new FakePlayer(world, new GameProfile(UUID.fromString("00000000-0000-4000-8000-000000000d2" + lane), "Flyer" + lane));
        new net.minecraft.network.NetHandlerPlayServer(MinecraftServer.getServer(), new net.minecraft.network.NetworkManager(false), p);
        p.setPosition((X0 << 4) + 8, 200, (z(lane) << 4) + 8);
        world.playerEntities.add(p); // so "near a player" and Hodgepodge's range see them
        world.getPlayerManager().addPlayer(p);
        wait = 60; // the first view comes in before the flight
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.START) {
            tickStart = System.nanoTime();
            if (lane < 0) begin();
            if (wait > 0) {
                wait--;
                return;
            }
            if (ticks++ % EVERY != 0 || step >= STEPS) return;
            if (step > 0) look();
            if (step == 5) away[lane] = !cps.chunkExists(X0 + STEPS, z(lane));
            p.setPosition(((X0 + step + 1) << 4) + 8, 200, (z(lane) << 4) + 8);
            long t = System.nanoTime();
            world.getPlayerManager().updatePlayerPertinentChunks(p);
            cross[lane][step] = (System.nanoTime() - t) / 1e6;
            step++;
            return;
        }
        if (lane < 0 || wait > 0) return;
        worstTick[lane] = Math.max(worstTick[lane], (System.nanoTime() - tickStart) / 1e6);
        if (step < STEPS || ticks < STEPS * EVERY + 40) return;
        end();
    }

    /** Half a second after a crossing: is the strip there? */
    void look() {
        int r = MinecraftServer.getServer().getConfigurationManager().getViewDistance(), x = X0 + step + r;
        for (int dz = -r; dz <= r; dz++) if (!cps.chunkExists(x, z(lane) + dz)) late[lane]++;
    }

    void end() {
        int r = MinecraftServer.getServer().getConfigurationManager().getViewDistance(), x = X0 + STEPS;
        Set<Object> waiting = new HashSet<>(p.loadedChunks);
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (!cps.chunkExists(x + dx, z(lane) + dz)) missing[lane]++;
            else if (!waiting.contains(new ChunkCoordIntPair(x + dx, z(lane) + dz))) unsent[lane]++;
        }
        finished[lane] = cps.chunkExists(x, z(lane)) && cps.provideChunk(x, z(lane)).isTerrainPopulated;
        world.getPlayerManager().removePlayer(p);
        world.playerEntities.remove(p);
        if (lane < 3) {
            begin();
            return;
        }
        FMLCommonHandler.instance().bus().unregister(this);
        TweaksConfig.chunkStream = was;
        for (int l = 0; l < 4; l++) {
            double[] c = cross[l].clone();
            Arrays.sort(c);
            log(String.format(Locale.ROOT, "strip %d, %s: a border crossing holds the tick %.1f ms (median), %.1f average, %.1f worst; worst tick %.1f ms; %d chunks later than half a second, %d missing at the end, %d not on the send list",
                l + 1, l % 2 == 1 ? "with the change" : "as it was", c[c.length / 2], Arrays.stream(c).average().orElse(0), c[c.length - 1], worstTick[l], late[l], missing[l], unsent[l]));
        }
        double before = avg(0) + avg(2), after = avg(1) + avg(3);
        check(after * 5 < before, String.format(Locale.ROOT, "crossing a border costs the tick at most a fifth: %.2f ms instead of %.2f", after / 2, before / 2));
        check(missing[1] + missing[3] == 0, "all land in view is loaded after the flight");
        check(unsent[1] + unsent[3] == 0, "all of it is on the player's list to be sent");
        check(late[1] + late[3] <= late[0] + late[2] + 21, "it doesn't come in later: " + (late[1] + late[3]) + " chunks over half a second, " + (late[0] + late[2]) + " before");
        check(away[1] && away[3] && finished[1] && finished[3], "a chunk saved without its trees and ores gets them on arrival (unloaded before: "
            + Arrays.toString(away) + ", finished: " + Arrays.toString(finished) + ")");
        check(ChunkStream.later > 0, "land was left to the background loader: " + ChunkStream.later + " chunks, " + ChunkStream.waited + " waited for near the player");
        SelfTest.summary();
    }

    double avg(int lane) {
        return Arrays.stream(cross[lane]).average().orElse(0);
    }
}
