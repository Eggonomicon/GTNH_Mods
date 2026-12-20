package com.valier.tweaks.planet;

import java.util.List;

import net.minecraft.world.biome.BiomeGenBase;

/**
 * 2.12.0: band III's peoples, their village palettes and the biomes their villages stand in: the Rimetrolls (Pluto's long-halls, Makemake's
 * herders' camps and Haumea's crystal-cutter camps), Drakelings (Alpha Centauri Bb), Mosskin seed-domes (Barnarda E and F), Prismfolk
 * (Vega B) and Selkies (T Ceti E's islands).
 */
final class BandThreePeoples {

    private BandThreePeoples() {}

    private static void villages(Planet p, List<BiomeGenBase> to, String... biomes) {
        if (!p.made || p.people == null) return;
        for (String n : biomes) {
            PlanetBiome b = p.biome(n);
            if (b != null && !to.contains(b)) to.add(b);
        }
    }

    static void link(List<BiomeGenBase> villages) {
        Planet.PLUTO.palette(BandThreeBlocks.barrowStone, 0, null, null, BandThreeBlocks.heartglass).people = EntityRimetroll::new;
        villages(Planet.PLUTO, villages, "Rose Frost Plains", "Tan Frost Plains", "Heart Plains");
        Planet.MAKEMAKE.palette(BandThreeBlocks.barrowStone, 0, null, null, BandThreeBlocks.rubyIce).people = EntityRimetroll::new;
        villages(Planet.MAKEMAKE, villages, "Methane Frost Plains", "Featherfrost Steppe");
        Planet.HAUMEA.palette(BandThreeBlocks.barrowStone, 0, null, null, BandThreeBlocks.prismCrystal).people = EntityRimetroll::new;
        villages(Planet.HAUMEA, villages, "Crystal Ice Plains", "Ringlight Terraces");
        Planet.ACENTAURI.palette(BandThreeBlocks.boneArch, 0, BandThreeBlocks.brassLog, BandThreeBlocks.brassPlanks, BandThreeBlocks.sunwellGlass).people =
            EntityDrakeling::new;
        villages(Planet.ACENTAURI, villages, "Slag Ridges", "Firethorn Barrens", "Twin-Sun Wastes");
        Planet.BARNARDA_E.palette(BandThreeBlocks.goldFleck, 0, null, null, BandTwoBlocks.cloudBlock).people = EntityMosskin::new;
        villages(Planet.BARNARDA_E, villages, "Pressed Plains", "Iron Fern Flats");
        Planet.BARNARDA_F.palette(BandThreeBlocks.standingStone, 0, null, null, BandThreeBlocks.radiantCrystal).people = EntityMosskin::new;
        villages(Planet.BARNARDA_F, villages, "Pale Cratered Plains", "Glow-Lichen Steppe");
        Planet.VEGA_B.palette(BandThreeBlocks.prismwoodPlanks, 0, BandThreeBlocks.prismwoodLog, BandThreeBlocks.prismwoodPlanks, BandThreeBlocks.prismCrystal)
            .people = EntityPrismfolk::new;
        villages(Planet.VEGA_B, villages, "Glare Plains", "Prism Forest");
        Planet.TCETI_E.palette(BandThreeBlocks.glyphStone, 0, null, null, BandTwoBlocks.plumeIce).people = EntitySelkie::new;
        villages(Planet.TCETI_E, villages, "Island Chains", "Storm Coast");
    }
}
