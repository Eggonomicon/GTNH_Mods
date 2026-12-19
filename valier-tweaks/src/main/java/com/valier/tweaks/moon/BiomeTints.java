package com.valier.tweaks.moon;

import net.minecraft.world.IBlockAccess;
import net.minecraft.world.biome.BiomeGenBase;

/**
 * 2.8.0: our planets' biome colours. A biome that is {@link Tinted} gives our grass, moss, leaves and plants a tint
 * (multiplied with their own texture, so near-white tints keep the art and only shift its hue); the blocks blend the
 * 3 by 3 columns around them, as vanilla grass does, so colours fade across biome edges. Water takes the biome's
 * {@code waterColorMultiplier} (vanilla blends that itself). Anywhere else the blocks keep their own colours.
 */
public final class BiomeTints {

    /** A biome with its own grass and foliage tints. */
    public interface Tinted {

        int grassTint();

        int foliageTint();
    }

    private BiomeTints() {}

    /** The blended tint at a block: grass (true) or foliage (false); white where no biome around is ours. */
    public static int at(IBlockAccess w, int x, int z, boolean grass) {
        int r = 0, g = 0, b = 0, n = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            BiomeGenBase bio = w.getBiomeGenForCoords(x + dx, z + dz);
            int c = bio instanceof Tinted ? grass ? ((Tinted) bio).grassTint() : ((Tinted) bio).foliageTint() : 0xFFFFFF;
            r += c >> 16 & 255;
            g += c >> 8 & 255;
            b += c & 255;
            n++;
        }
        return (r / n & 255) << 16 | (g / n & 255) << 8 | b / n & 255;
    }
}
