package com.valier.tweaks.planet;

import java.util.List;

import net.minecraft.world.biome.BiomeGenBase;

/**
 * 2.13.0: the peoples of Amun-Ra's worlds, their village palettes and the biomes their villages stand in: the Thalwen's garden towns (Neper),
 * the Mirelings' pod-huts (Maahes), the Glasswrights' workshops (Horus) and the Coralkin's reef halls on Seth's ice. Anubis keeps Amun-Ra's own
 * villagers and villages, and gets none of ours.
 */
final class BandFourPeoples {

    private BandFourPeoples() {}

    private static void villages(Planet p, List<BiomeGenBase> to, String... biomes) {
        if (!p.made || p.people == null) return;
        for (String n : biomes) {
            PlanetBiome b = p.biome(n);
            if (b != null && !to.contains(b)) to.add(b);
        }
    }

    static void link(List<BiomeGenBase> villages) {
        Planet.NEPER.palette(BandFourBlocks.whiteTowerStone, 0, BandFourBlocks.silverbarkLog, BandFourBlocks.silverbarkPlanks, null).people =
            EntityThalwen::new;
        villages(Planet.NEPER, villages, "Golden Meadows", "Ancient Orchards", "Old Concrete Plains");
        Planet.MAAHES.palette(BandFourBlocks.giantPod, 0, null, null, BandFourBlocks.glowpod).people = EntityMireling::new;
        villages(Planet.MAAHES, villages, "Pod Fields", "Basalt Lowlands");
        Planet.HORUS.palette(BandFourBlocks.goldGlyph, 0, null, null, BandFourBlocks.emberGlass).people = EntityGlasswright::new;
        villages(Planet.HORUS, villages, "Glass Plains", "Obsidian Dunes");
        Planet.SETH.palette(BandFourBlocks.coralSpire, 0, null, null, BandFourBlocks.lanternJelly).people = EntityCoralkin::new;
        villages(Planet.SETH, villages, "Ice Shelf", "Clay Deeps");
    }
}
