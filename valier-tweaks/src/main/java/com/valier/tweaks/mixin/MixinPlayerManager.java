package com.valier.tweaks.mixin;

import net.minecraft.server.management.PlayerManager;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.ChunkProviderServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.valier.tweaks.ChunkStream;

/**
 * 2.24.2, dedicated servers: see {@link ChunkStream}. The call is Hodgepodge's (its throttleChunkGeneration replaces
 * the whole method, so this has to be applied after it); without it there is nothing to change.
 */
@Mixin(value = PlayerManager.class, remap = false, priority = 1500)
public abstract class MixinPlayerManager {

    @Redirect(method = "func_72685_d", require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/gen/ChunkProviderServer;func_73154_d(II)Lnet/minecraft/world/chunk/Chunk;"))
    private Chunk valiertweaks$dontWait(ChunkProviderServer cps, int x, int z) {
        return ChunkStream.get(cps, x, z);
    }
}
