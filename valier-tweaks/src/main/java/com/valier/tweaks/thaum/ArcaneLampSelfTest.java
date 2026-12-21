package com.valier.tweaks.thaum;

import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.DimensionManager;

import com.valier.tweaks.SelfTest;

/**
 * {@code valiertweaks selftest lamps} (2.13.2): an Arcane Lamp at the east edge of a loaded chunk, whose neighbour to
 * the east isn't loaded, ticks 400 times; the neighbour must stay unloaded (Thaumcraft's own code loaded it), and the
 * lamp must run without an error. The lamp is a bare tile entity, never placed, so nothing is left in the world.
 */
public final class ArcaneLampSelfTest {

    public void run() {
        if (!cpw.mods.fml.common.Loader.isModLoaded("Thaumcraft")) {
            SelfTest.check(false, "lamps: Thaumcraft is loaded");
            SelfTest.summary();
            return;
        }
        boolean patched = false;
        for (java.lang.reflect.Method m : thaumcraft.common.tiles.TileArcaneLamp.class.getDeclaredMethods())
            if (m.getName()
                .contains("loadedOnly")) patched = true;
        SelfTest.check(patched, "lamps: the patch is in Thaumcraft's Arcane Lamp");
        WorldServer w = DimensionManager.getWorld(0);
        Chunk edge = null;
        for (Object o : w.theChunkProviderServer.loadedChunks) {
            Chunk c = (Chunk) o;
            if (!w.theChunkProviderServer.chunkExists(c.xPosition + 1, c.zPosition)
                && !w.theChunkProviderServer.chunkExists(c.xPosition + 1, c.zPosition + 1)
                && !w.theChunkProviderServer.chunkExists(c.xPosition + 1, c.zPosition - 1)) {
                edge = c;
                break;
            }
        }
        SelfTest.check(edge != null, "lamps: found a loaded chunk with no loaded chunk east of it");
        if (edge == null) {
            SelfTest.summary();
            return;
        }
        int nx = edge.xPosition + 1, nz = edge.zPosition;
        thaumcraft.common.tiles.TileArcaneLamp lamp = new thaumcraft.common.tiles.TileArcaneLamp();
        lamp.setWorldObj(w);
        lamp.xCoord = edge.xPosition * 16 + 15;
        lamp.yCoord = 200;
        lamp.zCoord = edge.zPosition * 16 + 8;
        Throwable err = null;
        try {
            for (int i = 0; i < 400; i++) lamp.updateEntity();
        } catch (Throwable t) {
            err = t;
        }
        SelfTest.check(err == null, "lamps: 400 lamp ticks ran without an error (" + err + ")");
        boolean loaded = w.theChunkProviderServer.chunkExists(nx, nz)
            || w.theChunkProviderServer.chunkExists(nx, nz + 1)
            || w.theChunkProviderServer.chunkExists(nx, nz - 1);
        SelfTest.check(!loaded, "lamps: the unloaded chunks east of the lamp stayed unloaded");
        SelfTest.summary();
    }
}
