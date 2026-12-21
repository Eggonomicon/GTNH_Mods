package com.valier.tweaks.mixin;

import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import thaumcraft.common.tiles.TileArcaneLamp;

/**
 * 2.13.2: Thaumcraft's Arcane Lamp looks at a random spot up to 15 blocks away every tick to place its light, and its
 * isAirBlock check loaded the chunk there from disk when it wasn't loaded. A lamp near the edge of a loaded area kept
 * loading (and the server kept unloading) its neighbours: on live (21 Dec) 164 lamps in a Personal Space took 28% of
 * the server's time. Now a spot in an unloaded chunk counts as not air: the lamp skips it and tries another next tick.
 * Lights inside loaded chunks are placed as before.
 */
@Mixin(value = TileArcaneLamp.class, remap = false)
public abstract class MixinTileArcaneLamp {

    @Redirect(method = "func_145845_h", require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/World;func_147437_c(III)Z"))
    private boolean valiertweaks$loadedOnly(World w, int x, int y, int z) {
        return w.blockExists(x, y, z) && w.isAirBlock(x, y, z);
    }
}
