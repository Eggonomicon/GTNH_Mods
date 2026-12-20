package com.valier.tweaks.planet;

import static com.valier.tweaks.planet.PlanetBiomes.b;
import static com.valier.tweaks.planet.PlanetFeatures.*;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import com.valier.tweaks.planet.PlanetBiome.Life;

/**
 * 2.11.0: band II's worlds: Io, Mercury, Venus, Enceladus, Titan, Oberon, Miranda, Ross 128 ba, Proteus and Triton.
 * Their biomes (81, from docs/planets), what links them to GalaxySpace's blocks, and what grows in each. Everything
 * under the top four blocks stays each world's own rock, so GregTech's ores form as before.
 */
final class BandTwo {

    private BandTwo() {}

    // ---- biomes ---------------------------------------------------------------------------------------------------

    static void make(Planet p, int[] id) {
        if (!PlanetBiomes.free(p, id, count(p))) return;
        if (p == Planet.IO) io(p, id);
        else if (p == Planet.MERCURY) mercury(p, id);
        else if (p == Planet.VENUS) venus(p, id);
        else if (p == Planet.ENCELADUS) enceladus(p, id);
        else if (p == Planet.TITAN) titan(p, id);
        else if (p == Planet.OBERON) oberon(p, id);
        else if (p == Planet.MIRANDA) miranda(p, id);
        else if (p == Planet.ROSS128BA) ross128ba(p, id);
        else if (p == Planet.PROTEUS) proteus(p, id);
        else if (p == Planet.TRITON) triton(p, id);
    }

    static int count(Planet p) {
        for (int i = 0; i < Planet.BAND2.length; i++) if (Planet.BAND2[i] == p) return com.valier.tweaks.TweaksConfig.BAND2_COUNTS[i];
        return 0;
    }

    private static void done(Planet p, PlanetBiome fallback, PlanetBiome... all) {
        p.all = all;
        p.fallback = fallback;
        p.made = true;
    }

    private static void io(Planet p, int[] id) {
        PlanetBiome sulphur = b(p, id, 0, "Sulphur Plains", 0xE0C040, 14, Life.IO_SULPHUR).land(72, 3, 0).craters(0.8, 1, 1, 1)
            .colours(0xE0C850, 0xD8B840, 0xC89040);
        PlanetBiome ash = b(p, id, 1, "Ash Fields", 0x484848, 14, Life.IO_ASH).land(72, 2, 0).craters(0.6, 1, 1, 1).colours(0x686868, 0x606060, 0xC89040);
        PlanetBiome lava = b(p, id, 2, "Lava Lake Basins", 0xC04010, 14, Life.IO_LAVA_BASINS).land(70, 2, 0).cut(0, 0.03, 10).wet(2)
            .colours(0xD06020, 0xC85820, 0xC89040);
        PlanetBiome plumes = b(p, id, 3, "Plume Fields", 0xF0D060, 8, Life.IO_PLUMES).land(74, 4, 0).colours(0xF0D060, 0xE8C850, 0xC89040);
        PlanetBiome brimcap = b(p, id, 4, "Brimcap Thickets", 0xD05020, 8, Life.IO_BRIMCAP).land(73, 3, 0).colours(0xD86030, 0xE07030, 0xC89040);
        PlanetBiome rifts = b(p, id, 5, "Rift Canyons", 0x903020, 8, Life.IO_RIFTS).land(78, 3, 0).cut(30, 0.08, 0).colours(0xA04828, 0x984020, 0xC89040);
        PlanetBiome frost = b(p, id, 6, "Salt-Frost Flats", 0xE8E8E0, 8, Life.IO_SALT_FROST).land(70, 1, 0).colours(0xF0F0E8, 0xE8E8E0, 0xD8B070);
        PlanetBiome choir = b(p, id, 7, "Ember Choir", 0xF0A020, 4, Life.IO_EMBER_CHOIR).land(74, 3, 0).colours(0xF0B030, 0xF0A020, 0xF0A030);
        PlanetBiome glassfire = b(p, id, 8, "Glassfire Sea", 0x801010, 4, Life.IO_GLASSFIRE).land(66, 1, 0).cut(0, 0.03, 4).wet(1)
            .colours(0x901818, 0x881010, 0xF0A030);
        done(p, sulphur, sulphur, ash, lava, plumes, brimcap, rifts, frost, choir, glassfire);
    }

    private static void mercury(Planet p, int[] id) {
        PlanetBiome plains = b(p, id, 0, "Scorched Plains", 0x8C7860, 14, Life.MER_SCORCHED).land(72, 3, 0).craters(1, 1, 1, 1)
            .colours(0xB09870, 0xA89068, 0xD0A050);
        PlanetBiome caloris = b(p, id, 1, "Caloris Rings", 0x907048, 14, Life.MER_CALORIS).land(70, 2, 0).shape(0, 0, 4, 0).craters(1.4, 1.6, 1, 1.4)
            .colours(0xA88858, 0xA08050, 0xD0A050);
        PlanetBiome scarps = b(p, id, 2, "Lobate Scarps", 0x807060, 14, Life.MER_SCARPS).land(76, 4, 0).shape(0, 0, 0, 1).colours(0xA09078, 0x988870, 0xD0A050);
        PlanetBiome hollows = b(p, id, 3, "Hollows", 0x7088A0, 8, Life.MER_HOLLOWS).land(70, 2, 0).craters(1.2, 0.6, 1.4, 0.4)
            .colours(0x8898B0, 0x8090A8, 0x8898B0);
        PlanetBiome twilight = b(p, id, 4, "Twilight Belt", 0xB09040, 8, Life.MER_TWILIGHT).land(73, 3, 0).colours(0xC0A048, 0xC8A850, 0xB08848);
        PlanetBiome iron = b(p, id, 5, "Iron Glass Flats", 0x404850, 8, Life.MER_IRON_GLASS).land(70, 1, 0).colours(0x505860, 0x485058, 0xD0A050);
        PlanetBiome shadow = b(p, id, 6, "Shadowfrost Craters", 0xB0D0F0, 4, Life.MER_SHADOWFROST).land(68, 2, 0).craters(1.6, 1.2, 1.4, 1).cut(0, 0.03, 6)
            .wet(1).colours(0xB8D8F0, 0xB0D0E8, 0x80B8F0);
        PlanetBiome forge = b(p, id, 7, "Solar Forge", 0xF0C030, 4, Life.MER_SOLAR_FORGE).land(72, 2, 0).colours(0xF0C840, 0xF0C030, 0xF0C030);
        done(p, plains, plains, caloris, scarps, hollows, twilight, iron, shadow, forge);
    }

    private static void venus(Planet p, int[] id) {
        PlanetBiome basalt = b(p, id, 0, "Basalt Lava Plains", 0x302020, 14, Life.VEN_BASALT).land(72, 2, 0).cut(0, 0.03, 5).wet(1)
            .colours(0xA03020, 0x983020, 0xD08840);
        PlanetBiome domes = b(p, id, 1, "Pancake Domes", 0xB06030, 14, Life.VEN_DOMES).land(72, 2, 0).shape(30, 0, 0, 1).colours(0xB87040, 0xB06838, 0xD08840);
        PlanetBiome tessera = b(p, id, 2, "Tessera Highlands", 0xB09050, 14, Life.VEN_TESSERA).land(84, 6, 20).shape(0, 0, 5, 0)
            .colours(0xB89858, 0xB09050, 0xD08840);
        PlanetBiome haze = b(p, id, 3, "Sulphur Haze Lowlands", 0xC8B840, 14, Life.VEN_HAZE).land(68, 2, 0).colours(0xD0C048, 0xC8B840, 0xA8B848);
        PlanetBiome acid = b(p, id, 4, "Acid Glass Flats", 0xA8C030, 8, Life.VEN_ACID).land(70, 1, 0).colours(0xB0C838, 0xA8C030, 0x90C030);
        PlanetBiome corona = b(p, id, 5, "Corona Rings", 0x904828, 8, Life.VEN_CORONA).land(72, 3, 0).craters(0.5, 2.6, 0.8, 2.4).colours(0x985030, 0x904828, 0xD08840);
        PlanetBiome scorch = b(p, id, 6, "Scorchwood Thicket", 0x902830, 8, Life.VEN_SCORCHWOOD).land(73, 3, 0).colours(0xA03838, 0xC09040, 0xD08840);
        PlanetBiome spires = b(p, id, 7, "Thunderglass Spires", 0x7040C0, 4, Life.VEN_THUNDERGLASS).land(74, 3, 0).colours(0x8050D0, 0x7848C8, 0x9060F0);
        PlanetBiome gorge = b(p, id, 8, "Cinderbloom Gorge", 0xE09020, 4, Life.VEN_CINDERBLOOM).land(80, 3, 0).cut(34, 0.12, 0).colours(0xE8A030, 0xE09828, 0xF0A030);
        PlanetBiome caldera = b(p, id, 9, "Veiled Caldera", 0xD8C070, 4, Life.VEN_CALDERA).land(78, 3, 0).cut(0, 0.03, 14).wet(2)
            .colours(0xE0C878, 0xD8C070, 0x60E060);
        done(p, basalt, basalt, domes, tessera, haze, acid, corona, scorch, spires, gorge, caldera);
    }

    private static void enceladus(Planet p, int[] id) {
        PlanetBiome snow = b(p, id, 0, "Snowglare Plains", 0xF8F8FF, 14, Life.ENC_SNOWGLARE).land(72, 2, 0).craters(0.6, 1, 1, 1).colours(0xFFFFFF, 0xF8F8FF, 0xA8D0F0);
        PlanetBiome stripes = b(p, id, 1, "Tiger Stripe Rifts", 0x80C0F0, 14, Life.ENC_STRIPES).land(74, 2, 0).shape(0, 0, 8, 0).cut(20, 0.05, 0)
            .colours(0xC0E0FF, 0xB8D8F8, 0x60B0F0);
        PlanetBiome ridges = b(p, id, 2, "Cryo Ridges", 0xB0D0F0, 14, Life.ENC_RIDGES).land(76, 4, 8).shape(0, 6, 0, 0).colours(0xC0D8F0, 0xB8D0E8, 0xA8D0F0);
        PlanetBiome plumes = b(p, id, 3, "Plume Gardens", 0x90E0E8, 8, Life.ENC_PLUME_GARDENS).land(73, 3, 0).colours(0xA0E8F0, 0x98E0E8, 0x90E0F0);
        PlanetBiome crystals = b(p, id, 4, "Crystal Fields", 0x6090E0, 8, Life.ENC_CRYSTALS).land(72, 2, 0).colours(0x80A8F0, 0x78A0E8, 0x90E0F0);
        PlanetBiome brine = b(p, id, 5, "Brine Sinkholes", 0x308890, 8, Life.ENC_BRINE).land(72, 2, 0).craters(1.4, 0.5, 2, 0.2).colours(0x50A0A8, 0x4898A0, 0x307880);
        PlanetBiome vale = b(p, id, 6, "Ringshadow Vale", 0xC0C8D8, 4, Life.ENC_RINGSHADOW).land(70, 3, 0).colours(0xC8D0E0, 0xD0D8E8, 0xC0C8D8);
        PlanetBiome deep = b(p, id, 7, "The Breathing Deep", 0x5030A0, 4, Life.ENC_BREATHING_DEEP).land(72, 2, 0).cut(0, 0.03, 30).wet(2)
            .colours(0x6040B0, 0x5838A8, 0x6050E0);
        done(p, snow, snow, stripes, ridges, plumes, crystals, brine, vale, deep);
    }

    private static void titan(Planet p, int[] id) {
        PlanetBiome seas = b(p, id, 0, "Methane Seas", 0x403020, 14, Life.TIT_SEAS).land(56, 2, 0).wet(2).colours(0xC08040, 0xB87838, 0x302818);
        PlanetBiome dunes = b(p, id, 1, "Hydrocarbon Dunes", 0x604020, 14, Life.TIT_DUNES).land(70, 2, 0).shape(0, 10, 0, 0).colours(0x986030, 0x905828, 0x302818);
        PlanetBiome haze = b(p, id, 2, "Haze Plains", 0xC08030, 14, Life.TIT_HAZE).land(68, 2, 0).colours(0xC89040, 0xC08838, 0x302818);
        PlanetBiome marsh = b(p, id, 3, "Shore Marsh", 0x808040, 14, Life.TIT_MARSH).land(64, 1, 0).cut(0, 0.03, 3).wet(1).colours(0x909048, 0x888840, 0x504020);
        PlanetBiome cryo = b(p, id, 4, "Cryovolcano Fields", 0xC0A888, 8, Life.TIT_CRYOVOLCANO).land(72, 3, 0).shape(40, 0, 0, 0).colours(0xC8B090, 0xC0A888, 0x504020);
        PlanetBiome tarwood = b(p, id, 5, "Tarwood Forest", 0xC08020, 8, Life.TIT_TARWOOD).land(70, 3, 0).colours(0xB08030, 0xD09030, 0x504020);
        PlanetBiome rivers = b(p, id, 6, "River Channels", 0xA08040, 8, Life.TIT_RIVERS).land(72, 2, 0).cut(18, 0.06, 0).colours(0xB09048, 0xA88840, 0x302818);
        PlanetBiome mire = b(p, id, 7, "Lantern Mire", 0xE0B030, 4, Life.TIT_LANTERN_MIRE).land(64, 1, 0).cut(0, 0.03, 3).wet(1).colours(0xE8C040, 0xE0B838, 0xF0B030);
        PlanetBiome amber = b(p, id, 8, "Amber Labyrinth", 0xE0A030, 4, Life.TIT_AMBER).land(72, 2, 0).colours(0xE8B040, 0xE0A838, 0xF0B030);
        PlanetBiome still = b(p, id, 9, "The Still Sea", 0xD8C080, 4, Life.TIT_STILL_SEA).land(56, 1, 0).wet(2).colours(0xE0C888, 0xD8C080, 0x101010);
        done(p, haze, seas, dunes, haze, marsh, cryo, tarwood, rivers, mire, amber, still);
    }

    private static void oberon(Planet p, int[] id) {
        PlanetBiome dark = b(p, id, 0, "Dark Floor Craters", 0x303030, 14, Life.OBE_DARK_FLOOR).land(70, 2, 0).craters(1.4, 1.3, 1.2, 1.2)
            .colours(0x484848, 0x404040, 0x202028);
        PlanetBiome russet = b(p, id, 1, "Russet Plains", 0x805040, 14, Life.OBE_RUSSET).land(72, 3, 0).colours(0x906050, 0x885848, 0x502020);
        PlanetBiome rays = b(p, id, 2, "Ray Fields", 0xC0A0A0, 14, Life.OBE_RAYS).land(72, 2, 0).craters(1.1, 1.2, 1, 1.2).colours(0xC8A8A8, 0xC0A0A0, 0x606070);
        PlanetBiome mountain = b(p, id, 3, "High Mountain", 0x908080, 8, Life.OBE_MOUNTAIN).land(88, 8, 110).colours(0x988888, 0x908080, 0x606070);
        PlanetBiome duskcap = b(p, id, 4, "Duskcap Groves", 0x502860, 8, Life.OBE_DUSKCAP).land(72, 3, 0).colours(0x603870, 0x683878, 0x301838);
        PlanetBiome crown = b(p, id, 5, "Hollow Crown", 0x8040C0, 4, Life.OBE_HOLLOW_CROWN).land(70, 2, 0).craters(0.3, 3, 0.6, 3).colours(0x9050D0, 0x8848C8, 0x8040E0);
        PlanetBiome gloam = b(p, id, 6, "Gloamwater Basin", 0x203050, 4, Life.OBE_GLOAMWATER).land(66, 1, 0).cut(0, 0.03, 8).wet(2)
            .colours(0x304060, 0x283858, 0x101828);
        done(p, russet, dark, russet, rays, mountain, duskcap, crown, gloam);
    }

    private static void miranda(Planet p, int[] id) {
        PlanetBiome patch = b(p, id, 0, "Patchwork Coronae", 0x807890, 14, Life.MIR_PATCHWORK).land(72, 2, 0).shape(0, 0, 6, 0).colours(0x908898, 0x888090, 0x505868);
        PlanetBiome upland = b(p, id, 1, "Cratered Uplands", 0x7080A0, 14, Life.MIR_UPLANDS).land(74, 4, 0).craters(1.2, 1, 1, 1).colours(0x8090A8, 0x7888A0, 0x505868);
        PlanetBiome chevron = b(p, id, 2, "Chevron Ridges", 0xA898C0, 14, Life.MIR_CHEVRON).land(74, 3, 0).shape(0, 8, 0, 0).colours(0xB0A0C8, 0xA898C0, 0x505868);
        PlanetBiome rupes = b(p, id, 3, "Rupes Cliffs", 0x6878A0, 8, Life.MIR_RUPES).land(90, 6, 120).shape(0, 0, 0, 1).colours(0x7888A8, 0x7080A0, 0x687888);
        PlanetBiome shard = b(p, id, 4, "Shardgrass Terraces", 0xC0A8E0, 8, Life.MIR_SHARDGRASS).land(74, 3, 0).shape(0, 0, 0, 1).colours(0xC8B0E8, 0xC0A8E0, 0xC0B0E8);
        PlanetBiome stitched = b(p, id, 5, "Stitched Lands", 0x8040D0, 4, Life.MIR_STITCHED).land(74, 3, 0).cut(0, 0.03, 26).colours(0x9050E0, 0x8848D8, 0x9060F0);
        PlanetBiome veil = b(p, id, 6, "Veil Falls", 0xC8B0E8, 4, Life.MIR_VEIL_FALLS).land(86, 6, 70).colours(0xD0B8F0, 0xC8B0E8, 0xD0B8F0);
        done(p, patch, patch, upland, chevron, rupes, shard, stitched, veil);
    }

    private static void ross128ba(Planet p, int[] id) {
        PlanetBiome regolith = b(p, id, 0, "Rust Regolith", 0x904030, 14, Life.RBA_REGOLITH).land(72, 2, 0).craters(0.8, 1, 1, 1).colours(0xA04838, 0x984030, 0x502020);
        PlanetBiome ridges = b(p, id, 1, "Tidelocked Ridges", 0x803038, 14, Life.RBA_RIDGES).land(76, 4, 0).shape(0, 0, 7, 0).colours(0x903840, 0x883038, 0x502020);
        PlanetBiome ember = b(p, id, 2, "Ember Craters", 0xC04020, 14, Life.RBA_EMBER_CRATERS).land(72, 2, 0).craters(1.5, 1.1, 1.2, 1.2)
            .colours(0xD05028, 0xC84820, 0x502020);
        PlanetBiome shine = b(p, id, 3, "Planetshine Fields", 0xA090C0, 8, Life.RBA_PLANETSHINE).land(72, 2, 0).colours(0xB0A0D0, 0xA898C8, 0x6050A0);
        PlanetBiome thorns = b(p, id, 4, "Cinder Thorns", 0x401818, 8, Life.RBA_CINDER_THORNS).land(73, 3, 0).colours(0x502020, 0x481818, 0x502020);
        PlanetBiome glass = b(p, id, 5, "Red Glass Basin", 0xD02020, 4, Life.RBA_RED_GLASS).land(68, 1, 0).cut(0, 0.03, 6).colours(0xE03028, 0xD82820, 0xF04030);
        PlanetBiome hanging = b(p, id, 6, "Hanging Embers", 0xE09030, 4, Life.RBA_HANGING_EMBERS).land(74, 3, 0).cut(0, 0.03, 26).colours(0xE8A038, 0xE09830, 0xF0A030);
        done(p, regolith, regolith, ridges, ember, shine, thorns, glass, hanging);
    }

    private static void proteus(Planet p, int[] id) {
        PlanetBiome pharos = b(p, id, 0, "Pharos Basin", 0x404040, 14, Life.PRO_PHAROS).land(64, 2, 0).craters(0.4, 2.8, 1.4, 2).colours(0x505050, 0x484848, 0x202028);
        PlanetBiome soot = b(p, id, 1, "Soot Plains", 0x202820, 14, Life.PRO_SOOT).land(72, 2, 0).colours(0x283028, 0x202820, 0x202028);
        PlanetBiome angular = b(p, id, 2, "Angular Ridges", 0x484850, 14, Life.PRO_ANGULAR).land(76, 6, 14).colours(0x505058, 0x484850, 0x202028);
        PlanetBiome gloom = b(p, id, 3, "Gloomgrass Steppes", 0x305030, 8, Life.PRO_GLOOMGRASS).land(72, 2, 0).colours(0x386038, 0x305830, 0x203020);
        PlanetBiome slime = b(p, id, 4, "Slimewell Pits", 0x50C040, 8, Life.PRO_SLIMEWELL).land(72, 2, 0).craters(1.2, 0.6, 1.2, 0.3).colours(0x60D050, 0x58C848, 0x60D050);
        PlanetBiome gel = b(p, id, 5, "Gel Cathedral", 0x70F060, 4, Life.PRO_GEL_CATHEDRAL).land(68, 2, 0).craters(0.6, 2, 1, 1.4).colours(0x80F070, 0x78E868, 0x70F060);
        PlanetBiome night = b(p, id, 6, "Nightroot Expanse", 0x2040A0, 4, Life.PRO_NIGHTROOT).land(72, 3, 0).colours(0x3050B0, 0x2848A8, 0x3060E0);
        done(p, soot, pharos, soot, angular, gloom, slime, gel, night);
    }

    private static void triton(Planet p, int[] id) {
        PlanetBiome melon = b(p, id, 0, "Cantaloupe Terrain", 0xC0A0A0, 14, Life.TRI_CANTALOUPE).land(72, 2, 0).craters(2, 0.4, 0.8, 0.6).shape(0, 0, 3, 0)
            .colours(0xD0B0B0, 0xC8A8A8, 0x908088);
        PlanetBiome frost = b(p, id, 1, "Nitrogen Frost Plains", 0xF0E0E8, 14, Life.TRI_FROST).land(70, 1, 0).colours(0xF8E8F0, 0xF0E0E8, 0x908088);
        PlanetBiome cap = b(p, id, 2, "Polar Cap", 0xE0B8C8, 14, Life.TRI_POLAR_CAP).land(72, 2, 0).colours(0xE8C0D0, 0xE0B8C8, 0xE0C0D0);
        PlanetBiome geysers = b(p, id, 3, "Geyser Streaks", 0x907880, 8, Life.TRI_GEYSERS).land(72, 2, 0).colours(0x988088, 0x907880, 0x908088);
        PlanetBiome terraces = b(p, id, 4, "Frostlake Terraces", 0xA0A8D0, 8, Life.TRI_FROSTLAKE).land(72, 3, 0).shape(0, 0, 0, 1).cut(0, 0.03, 5).wet(1)
            .colours(0xA8B0D8, 0xA0A8D0, 0xD0B0C8);
        PlanetBiome grove = b(p, id, 5, "Retrograde Grove", 0x8050C0, 8, Life.TRI_RETROGRADE).land(72, 3, 0).colours(0x9060D0, 0x9868D8, 0xB090D8);
        PlanetBiome caldera = b(p, id, 6, "Glassheart Caldera", 0x80B0F0, 4, Life.TRI_GLASSHEART).land(76, 3, 0).cut(0, 0.03, 12).colours(0x90C0F8, 0x88B8F0, 0x80B0F0);
        PlanetBiome stars = b(p, id, 7, "Starfall Fields", 0xF0D080, 4, Life.TRI_STARFALL).land(71, 2, 0).colours(0xF8D888, 0xF0D080, 0xF0C0C8);
        done(p, frost, melon, frost, cap, geysers, terraces, grove, caldera, stars);
    }

    // ---- links (with GalaxySpace loaded) --------------------------------------------------------------------------

    private static void rocks(Planet p, Block b, int rock, int dirt, int turf) {
        p.rock = p.dirt = p.turf = b;
        p.rockMeta = rock;
        p.dirtMeta = dirt;
        p.turfMeta = turf;
    }

    private static void tops(Planet p, Block top, String... biomes) {
        for (String n : biomes) {
            PlanetBiome b = p.biome(n);
            if (b != null) b.top(top, 0);
        }
    }

    private static void villages(Planet p, List<BiomeGenBase> to, String... biomes) {
        if (!p.made || p.people == null) return;
        for (String n : biomes) if (p.biome(n) != null) to.add(p.biome(n));
    }

    static void link(List<BiomeGenBase> villages) {
        BiomeGenBase space = galaxyspace.core.world.GSBiomeGenBase.SPACE;
        Planet io = Planet.IO, me = Planet.MERCURY, ve = Planet.VENUS, en = Planet.ENCELADUS, ti = Planet.TITAN, ob = Planet.OBERON,
            mi = Planet.MIRANDA, rb = Planet.ROSS128BA, pr = Planet.PROTEUS, tr = Planet.TRITON;
        rocks(io, galaxyspace.core.register.GSBlocks.IoBlocks, 2, 0, 0);
        rocks(me, galaxyspace.core.register.GSBlocks.MercuryBlocks, 2, 1, 0);
        rocks(ve, galaxyspace.core.register.GSBlocks.VenusBlocks, 1, 1, 0);
        rocks(en, galaxyspace.core.register.GSBlocks.EnceladusBlocks, 1, 3, 0);
        rocks(ti, galaxyspace.core.register.GSBlocks.TitanBlocks, 2, 1, 0); // GT's Titan veins replace meta 2 and 1
        rocks(ob, galaxyspace.core.register.GSBlocks.OberonBlocks, 2, 1, 0);
        rocks(mi, galaxyspace.core.register.GSBlocks.MirandaBlocks, 2, 1, 0);
        rocks(pr, galaxyspace.core.register.GSBlocks.ProteusBlocks, 2, 1, 0);
        rocks(tr, galaxyspace.core.register.GSBlocks.TritonBlocks, 2, 1, 0);
        // Ross 128 ba: Galacticraft's Moon rock (its chunk provider is the Moon's), GregTech's Moon stone type
        rocks(rb, micdoodle8.mods.galacticraft.core.blocks.GCBlocks.blockMoon, 4, 3, 5);
        for (Planet p : Planet.BAND2) if (p.made && p != rb) for (PlanetBiome b : p.all) b.copySpawns(space);
        if (rb.made) for (PlanetBiome b : rb.all) b.copySpawns(micdoodle8.mods.galacticraft.core.world.gen.BiomeGenBaseMoon.moonFlat);
        // what low wet ground fills with
        io.wetBlock = Blocks.lava;
        ve.wetBlock = Blocks.lava;
        me.wetBlock = Blocks.packed_ice;
        en.wetBlock = Blocks.water;
        ob.wetBlock = Blocks.ice;
        tr.wetBlock = Blocks.packed_ice;
        ti.wetBlock = methane();
        // the surface of each biome
        tops(io, BandTwoBlocks.sulphurCrust, "Sulphur Plains", "Plume Fields", "Ember Choir");
        tops(io, BandTwoBlocks.ioAsh, "Ash Fields", "Rift Canyons", "Lava Lake Basins", "Brimcap Thickets", "Glassfire Sea");
        tops(io, BandTwoBlocks.saltFrost, "Salt-Frost Flats");
        tops(me, BandTwoBlocks.scorchedTurf, "Scorched Plains", "Caloris Rings", "Lobate Scarps", "Twilight Belt", "Solar Forge");
        tops(me, BandTwoBlocks.slagGlass, "Iron Glass Flats");
        tops(me, Blocks.snow, "Shadowfrost Craters");
        tops(ve, BandTwoBlocks.basaltCrust, "Basalt Lava Plains", "Pancake Domes", "Corona Rings", "Scorchwood Thicket", "Cinderbloom Gorge");
        tops(ve, BandTwoBlocks.sulphurDust, "Sulphur Haze Lowlands", "Tessera Highlands", "Veiled Caldera");
        tops(ve, BandTwoBlocks.acidGlass, "Acid Glass Flats");
        tops(ve, BandTwoBlocks.basaltCrust, "Thunderglass Spires");
        tops(en, BandTwoBlocks.frostGrass, "Plume Gardens", "Crystal Fields", "Ringshadow Vale");
        tops(en, Blocks.snow, "Snowglare Plains");
        tops(en, Blocks.packed_ice, "Cryo Ridges", "Tiger Stripe Rifts");
        tops(ti, BandTwoBlocks.hazeSand, "Hydrocarbon Dunes", "Haze Plains", "Methane Seas", "The Still Sea", "River Channels", "Amber Labyrinth");
        tops(ti, BandTwoBlocks.tarMarsh, "Shore Marsh", "Lantern Mire", "Tarwood Forest");
        tops(ti, PlanetBlocks.iceMud, "Cryovolcano Fields");
        tops(ob, BandTwoBlocks.russetTurf, "Russet Plains", "Duskcap Groves", "Ray Fields", "High Mountain", "Hollow Crown");
        tops(ob, BandTwoBlocks.gloamFrost, "Gloamwater Basin");
        tops(mi, BandTwoBlocks.mirandaTurf, "Patchwork Coronae", "Cratered Uplands", "Chevron Ridges", "Rupes Cliffs", "Shardgrass Terraces", "Stitched Lands",
            "Veil Falls");
        tops(rb, BandTwoBlocks.emberMoss, "Ember Craters", "Hanging Embers");
        tops(rb, BandTwoBlocks.violetTurf, "Planetshine Fields");
        tops(rb, BandTwoBlocks.redGlass, "Red Glass Basin");
        tops(pr, BandTwoBlocks.sootTurf, "Soot Plains", "Pharos Basin", "Gloomgrass Steppes", "Angular Ridges", "Nightroot Expanse", "Slimewell Pits",
            "Gel Cathedral");
        tops(tr, BandTwoBlocks.nitrogenFrost, "Nitrogen Frost Plains", "Cantaloupe Terrain", "Geyser Streaks", "Retrograde Grove", "Starfall Fields");
        tops(tr, BandTwoBlocks.pinkIce, "Polar Cap", "Frostlake Terraces", "Glassheart Caldera");
        // floating islands: Miranda's Stitched Lands, Ross 128 ba's Hanging Embers
        mi.islands = Life.MIR_STITCHED;
        mi.islandTop = BandTwoBlocks.mirandaTurf;
        mi.islandBody = BandTwoBlocks.seamstone;
        rb.islands = Life.RBA_HANGING_EMBERS;
        rb.islandTop = BandTwoBlocks.emberMoss;
        // peoples and their villages
        BandTwoPeoples.link(villages);
    }

    /** GalaxySpace's liquid methane (Titan's seas), or water if it is missing. */
    static Block methane() {
        try {
            Block b = galaxyspace.core.register.GSFluids.BlockLiquidMethane;
            return b != null ? b : Blocks.water;
        } catch (Throwable t) {
            return Blocks.water;
        }
    }

    // ---- what grows ------------------------------------------------------------------------------------------------

    /** Band II's part of {@link PlanetFeatures#populate}: false if the biome isn't band II's. */
    static boolean features(World w, PlanetTerrain terrain, Planet p, PlanetBiome b, int cx, int cz, Random r) {
        int x0 = (cx << 4) + 8, z0 = (cz << 4) + 8;
        switch (b.life) {
            // ---- Io ----
            case IO_SULPHUR:
                speckle(w, r, x0, z0, 4, BandTwoBlocks.sulphurCrystal);
                return true;
            case IO_ASH:
                if (r.nextInt(3) == 0) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                return true;
            case IO_LAVA_BASINS:
                pools(w, r, x0, z0, Blocks.lava); // small pools besides the deep basins
                rim(w, r, x0, z0, Blocks.lava, BandTwoBlocks.blackGlass);
                return true;
            case IO_PLUMES:
                for (int n = 1 + r.nextInt(3), i = 0; i < n; i++) spike(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 8 + r.nextInt(14), 2,
                    BandTwoBlocks.sulphurCrystal);
                return true;
            case IO_BRIMCAP:
                for (int n = 2 + r.nextInt(3), i = 0; i < n; i++) {
                    int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16);
                    mushroom(w, r, x, w.getHeightValue(x, z), z, BandTwoBlocks.brimcapStem, BandTwoBlocks.brimcapCap, 4 + r.nextInt(5), 2 + r.nextInt(2));
                }
                return true;
            case IO_RIFTS:
                speckle(w, r, x0, z0, 3, BandTwoBlocks.blackGlass);
                return true;
            case IO_SALT_FROST:
                speckle(w, r, x0, z0, 6, BandTwoBlocks.saltFrost);
                return true;
            case IO_EMBER_CHOIR:
                for (int n = 2 + r.nextInt(3), i = 0; i < n; i++) pipe(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 6 + r.nextInt(12), BandTwoBlocks.glowpipeGlass);
                if (cacheChunk(terrain, w, p, cx, cz, Life.IO_EMBER_CHOIR)) ringCache(w, r, cx, cz, p, BandTwoBlocks.glowpipeGlass, 5);
                return true;
            case IO_GLASSFIRE:
                crust(w, r, x0, z0, Blocks.lava, BandTwoBlocks.blackGlass, 3);
                if (cacheChunk(terrain, w, p, cx, cz, Life.IO_GLASSFIRE)) ringCache(w, r, cx, cz, p, BandTwoBlocks.blackGlass, 2);
                return true;
            // ---- Mercury ----
            case MER_SCORCHED:
            case MER_CALORIS:
                if (r.nextInt(3) == 0) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                return true;
            case MER_SCARPS:
                return true;
            case MER_HOLLOWS:
                speckle(w, r, x0, z0, 5, Blocks.packed_ice);
                return true;
            case MER_TWILIGHT:
                trees(w, r, x0, z0, 2 + r.nextInt(3), Tree.SUNVINE);
                plants(w, r, x0, z0, 3, BandTwoBlocks.shadowFern);
                return true;
            case MER_IRON_GLASS:
                speckle(w, r, x0, z0, 4, BandTwoBlocks.slagGlass);
                return true;
            case MER_SHADOWFROST:
                plants(w, r, x0, z0, 8, BandTwoBlocks.shadowFern);
                return true;
            case MER_SOLAR_FORGE:
                plants(w, r, x0, z0, 18, BandTwoBlocks.mirrorFlower);
                if (cacheChunk(terrain, w, p, cx, cz, Life.MER_SOLAR_FORGE)) ringCache(w, r, cx, cz, p, BandTwoBlocks.slagGlass, 2);
                return true;
            // ---- Venus ----
            case VEN_BASALT:
                speckle(w, r, x0, z0, 3, Blocks.obsidian);
                return true;
            case VEN_DOMES:
            case VEN_TESSERA:
            case VEN_CORONA:
                if (r.nextInt(3) == 0) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                return true;
            case VEN_HAZE:
                speckle(w, r, x0, z0, 4, BandTwoBlocks.sulphurDust);
                return true;
            case VEN_ACID:
                pools(w, r, x0, z0, BandTwoBlocks.acidGlass);
                return true;
            case VEN_SCORCHWOOD:
                trees(w, r, x0, z0, 3 + r.nextInt(4), Tree.SCORCHWOOD);
                return true;
            case VEN_THUNDERGLASS:
                for (int n = 2 + r.nextInt(4), i = 0; i < n; i++) shard(w, r, x0 + r.nextInt(16), z0 + r.nextInt(16), 4 + r.nextInt(10), BandTwoBlocks.fulguriteGlass);
                return true;
            case VEN_CINDERBLOOM:
                plants(w, r, x0, z0, 14, BandTwoBlocks.cinderbloom);
                if (cacheChunk(terrain, w, p, cx, cz, Life.VEN_CINDERBLOOM)) ringCache(w, r, cx, cz, p, BandTwoBlocks.basaltBrick, 2);
                return true;
            case VEN_CALDERA:
                cloud(w, r, x0, z0, BandTwoBlocks.cloudBlock);
                return true;
            // ---- Enceladus ----
            case ENC_SNOWGLARE:
            case ENC_RIDGES:
                return true;
            case ENC_STRIPES:
                speckle(w, r, x0, z0, 4, BandTwoBlocks.plumeIce);
                return true;
            case ENC_PLUME_GARDENS:
                for (int n = 1 + r.nextInt(2), i = 0; i < n; i++) spike(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 6 + r.nextInt(10), 1,
                    BandTwoBlocks.plumeIce);
                plants(w, r, x0, z0, 10, BandTwoBlocks.frostFlower);
                return true;
            case ENC_CRYSTALS:
                plants(w, r, x0, z0, 6, BandTwoBlocks.frostFlower);
                return true;
            case ENC_BRINE:
                return true;
            case ENC_RINGSHADOW:
                trees(w, r, x0, z0, 3 + r.nextInt(4), Tree.RINGFROST);
                plants(w, r, x0, z0, 4, BandTwoBlocks.frostFlower);
                if (cacheChunk(terrain, w, p, cx, cz, Life.ENC_RINGSHADOW)) ringCache(w, r, cx, cz, p, BandTwoBlocks.plumeIce, 2);
                return true;
            case ENC_BREATHING_DEEP:
                underwater(w, r, x0, z0, 12, BandTwoBlocks.deepbloom);
                if (cacheChunk(terrain, w, p, cx, cz, Life.ENC_BREATHING_DEEP)) ringCache(w, r, cx, cz, p, BandTwoBlocks.plumeIce, 2);
                return true;
            // ---- Titan ----
            case TIT_SEAS:
            case TIT_RIVERS:
            case TIT_HAZE:
                return true;
            case TIT_DUNES:
                return true;
            case TIT_MARSH:
                marshReeds(w, r, x0, z0, 10, BandTwoBlocks.tarreed);
                mats(w, r, x0, z0, BandTwoBlocks.floatingMat);
                return true;
            case TIT_CRYOVOLCANO:
                speckle(w, r, x0, z0, 4, Blocks.packed_ice);
                return true;
            case TIT_TARWOOD:
                trees(w, r, x0, z0, 3 + r.nextInt(4), Tree.TARWOOD);
                return true;
            case TIT_LANTERN_MIRE:
                marshReeds(w, r, x0, z0, 6, BandTwoBlocks.tarreed);
                bladders(w, r, x0, z0, BandTwoBlocks.gasBladder);
                if (cacheChunk(terrain, w, p, cx, cz, Life.TIT_LANTERN_MIRE)) ringCache(w, r, cx, cz, p, BandTwoBlocks.tarwoodPlanks, 2);
                return true;
            case TIT_AMBER:
                for (int n = 2 + r.nextInt(3), i = 0; i < n; i++) spike(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 8 + r.nextInt(12), 1,
                    BandTwoBlocks.amberSpire);
                if (cacheChunk(terrain, w, p, cx, cz, Life.TIT_AMBER)) ringCache(w, r, cx, cz, p, BandTwoBlocks.amberSpire, 4);
                return true;
            case TIT_STILL_SEA:
                if (r.nextInt(4) == 0) shard(w, r, x0 + r.nextInt(16), z0 + r.nextInt(16), 3 + r.nextInt(5), Blocks.glass);
                return true;
            // ---- Oberon ----
            case OBE_DARK_FLOOR:
            case OBE_RAYS:
                if (r.nextInt(3) == 0) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                return true;
            case OBE_RUSSET:
            case OBE_MOUNTAIN:
                return true;
            case OBE_DUSKCAP:
                for (int n = 2 + r.nextInt(3), i = 0; i < n; i++) {
                    int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16);
                    mushroom(w, r, x, w.getHeightValue(x, z), z, BandTwoBlocks.duskcapStem, BandTwoBlocks.duskcapCap, 6 + r.nextInt(6), 3 + r.nextInt(2));
                }
                return true;
            case OBE_HOLLOW_CROWN:
                speckle(w, r, x0, z0, 6, BandTwoBlocks.crownCrystal);
                if (cacheChunk(terrain, w, p, cx, cz, Life.OBE_HOLLOW_CROWN)) ringCache(w, r, cx, cz, p, BandTwoBlocks.crownCrystal, 3);
                return true;
            case OBE_GLOAMWATER:
                if (cacheChunk(terrain, w, p, cx, cz, Life.OBE_GLOAMWATER)) ringCache(w, r, cx, cz, p, BandTwoBlocks.gloamFrost, 2);
                return true;
            // ---- Miranda ----
            case MIR_PATCHWORK:
                bands(w, x0, z0, p);
                return true;
            case MIR_UPLANDS:
            case MIR_CHEVRON:
            case MIR_RUPES:
                return true;
            case MIR_SHARDGRASS:
                plants(w, r, x0, z0, 18, BandTwoBlocks.shardgrass);
                return true;
            case MIR_STITCHED:
                speckle(w, r, x0, z0, 8, BandTwoBlocks.seamstone);
                if (cacheChunk(terrain, w, p, cx, cz, Life.MIR_STITCHED)) ringCache(w, r, cx, cz, p, BandTwoBlocks.seamstone, 2);
                return true;
            case MIR_VEIL_FALLS:
                for (int n = 2 + r.nextInt(3), i = 0; i < n; i++) spike(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 5 + r.nextInt(8), 1,
                    BandTwoBlocks.veilIce);
                if (cacheChunk(terrain, w, p, cx, cz, Life.MIR_VEIL_FALLS)) ringCache(w, r, cx, cz, p, BandTwoBlocks.veilIce, 2);
                return true;
            // ---- Ross 128 ba ----
            case RBA_REGOLITH:
            case RBA_RIDGES:
                return true;
            case RBA_EMBER_CRATERS:
                speckle(w, r, x0, z0, 4, BandTwoBlocks.emberMoss);
                return true;
            case RBA_PLANETSHINE:
                plants(w, r, x0, z0, 14, BandTwoBlocks.violetTuft);
                return true;
            case RBA_CINDER_THORNS:
                trees(w, r, x0, z0, 4 + r.nextInt(4), Tree.CINDERTHORN);
                return true;
            case RBA_RED_GLASS:
                if (cacheChunk(terrain, w, p, cx, cz, Life.RBA_RED_GLASS)) ringCache(w, r, cx, cz, p, BandTwoBlocks.redGlass, 2);
                return true;
            case RBA_HANGING_EMBERS:
                trees(w, r, x0, z0, 1 + r.nextInt(2), Tree.CINDERTHORN);
                if (cacheChunk(terrain, w, p, cx, cz, Life.RBA_HANGING_EMBERS)) ringCache(w, r, cx, cz, p, BandTwoBlocks.redGlass, 2);
                return true;
            // ---- Proteus ----
            case PRO_PHAROS:
            case PRO_SOOT:
            case PRO_ANGULAR:
                return true;
            case PRO_GLOOMGRASS:
                plants(w, r, x0, z0, 16, BandTwoBlocks.gloomgrass);
                return true;
            case PRO_SLIMEWELL:
                pools(w, r, x0, z0, BandTwoBlocks.gelBlock);
                return true;
            case PRO_GEL_CATHEDRAL:
                for (int n = 1 + r.nextInt(3), i = 0; i < n; i++) spike(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 10 + r.nextInt(14), 2,
                    BandTwoBlocks.gelBlock);
                if (cacheChunk(terrain, w, p, cx, cz, Life.PRO_GEL_CATHEDRAL)) ringCache(w, r, cx, cz, p, BandTwoBlocks.gelBlock, 3);
                return true;
            case PRO_NIGHTROOT:
                for (int n = 1 + r.nextInt(2), i = 0; i < n; i++) arch(w, r, x0 + 3 + r.nextInt(10), z0 + 3 + r.nextInt(10), BandTwoBlocks.nightroot, BandTwoBlocks.sapLamp);
                plants(w, r, x0, z0, 4, BandTwoBlocks.gloomgrass);
                if (cacheChunk(terrain, w, p, cx, cz, Life.PRO_NIGHTROOT)) ringCache(w, r, cx, cz, p, BandTwoBlocks.nightroot, 2);
                return true;
            // ---- Triton ----
            case TRI_CANTALOUPE:
            case TRI_FROST:
            case TRI_POLAR_CAP:
                return true;
            case TRI_GEYSERS:
                streaks(w, r, x0, z0, Blocks.obsidian);
                return true;
            case TRI_FROSTLAKE:
                return true;
            case TRI_RETROGRADE:
                trees(w, r, x0, z0, 3 + r.nextInt(4), Tree.RETROGRADE);
                return true;
            case TRI_GLASSHEART:
                for (int n = 2 + r.nextInt(3), i = 0; i < n; i++) shard(w, r, x0 + r.nextInt(16), z0 + r.nextInt(16), 3 + r.nextInt(8), BandTwoBlocks.glassheartCrystal);
                if (cacheChunk(terrain, w, p, cx, cz, Life.TRI_GLASSHEART)) ringCache(w, r, cx, cz, p, BandTwoBlocks.glassheartCrystal, 2);
                return true;
            case TRI_STARFALL:
                speckle(w, r, x0, z0, 3, BandTwoBlocks.starStone);
                if (cacheChunk(terrain, w, p, cx, cz, Life.TRI_STARFALL)) ringCache(w, r, cx, cz, p, BandTwoBlocks.starStone, 2);
                return true;
            default:
                return false;
        }
    }

    // ---- shapes ---------------------------------------------------------------------------------------------------

    /** A fungus tree: a stem and a round cap, the cap's edge hanging one block. */
    static boolean mushroom(World w, Random r, int x, int y, int z, Block stem, Block cap, int h, int rad) {
        if (y < 2 || y + h + 2 >= 250 || !ground(w, x, y - 1, z)) return false;
        for (int i = 0; i < h + 1; i++) if (!w.isAirBlock(x, y + i, z) && !(w.getBlock(x, y + i, z) instanceof BlockPlanetDeco)) return false;
        for (int i = 0; i < h; i++) w.setBlock(x, y + i, z, stem, 0, 2);
        for (int l = 0; l < 2; l++) {
            int rr = rad - l, ly = y + h + l;
            for (int ax = -rr; ax <= rr; ax++) for (int az = -rr; az <= rr; az++)
                if (ax * ax + az * az <= rr * rr + 1 && w.isAirBlock(x + ax, ly, z + az)) w.setBlock(x + ax, ly, z + az, cap, 0, 2);
        }
        for (int ax = -rad; ax <= rad; ax++) for (int az = -rad; az <= rad; az++) {
            int d = ax * ax + az * az;
            if (d <= rad * rad + 1 && d >= (rad - 1) * (rad - 1) && w.isAirBlock(x + ax, y + h - 1, z + az)) w.setBlock(x + ax, y + h - 1, z + az, cap, 0, 2);
        }
        return true;
    }

    /** A rim of a block round a fluid's edge in the 16x16 area. */
    static void rim(World w, Random r, int x0, int z0, Block fluid, Block edge) {
        for (int i = 0; i < 40; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = w.getHeightValue(x, z) - 1;
            if (y < 2 || w.getBlock(x, y, z) == fluid) continue;
            for (int d = 0; d < 4; d++) if (w.getBlock(x + (d == 0 ? 1 : d == 1 ? -1 : 0), y, z + (d == 2 ? 1 : d == 3 ? -1 : 0)) == fluid) {
                w.setBlock(x, y, z, edge, 0, 2);
                break;
            }
        }
    }

    /** Panes of a block over a fluid, every few blocks (walkable crust). */
    static void crust(World w, Random r, int x0, int z0, Block fluid, Block pane, int every) {
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            int y = w.getHeightValue(x, z) - 1;
            if (y > 2 && w.getBlock(x, y, z) == fluid && (x * 31 + z * 17 + r.nextInt(every)) % every != 0) w.setBlock(x, y, z, pane, 0, 2);
        }
    }

    /** A hollow glowing pipe standing up. */
    static void pipe(World w, Random r, int x, int z, int tall, Block glass) {
        int y = w.getHeightValue(x, z);
        if (y < 2 || y + tall >= 250) return;
        for (int i = 0; i < tall; i++) w.setBlock(x, y + i, z, glass, 0, 2);
        w.setBlock(x, y - 1, z, Blocks.obsidian, 0, 2);
    }

    /** A few small pools of a solid block (acid glass, gel) set into the ground. */
    static void pools(World w, Random r, int x0, int z0, Block b) {
        for (int n = 1 + r.nextInt(2), i = 0; i < n; i++) {
            int cx = x0 + 3 + r.nextInt(10), cz = z0 + 3 + r.nextInt(10), rad = 1 + r.nextInt(3);
            for (int ax = -rad; ax <= rad; ax++) for (int az = -rad; az <= rad; az++) {
                if (ax * ax + az * az > rad * rad) continue;
                int y = w.getHeightValue(cx + ax, cz + az) - 1;
                if (y > 2) w.setBlock(cx + ax, y, cz + az, b, 0, 2);
            }
        }
    }

    /** Reeds on tar marsh, or by any liquid (Titan's is methane, which vanilla reeds don't know). */
    static void marshReeds(World w, Random r, int x0, int z0, int n, Block reed) {
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = w.getHeightValue(x, z);
            while (y < 253 && w.getBlock(x, y, z).getMaterial().isLiquid()) y++;
            if (y < 2 || y > 253 || !w.isAirBlock(x, y, z)) continue;
            Block under = w.getBlock(x, y - 1, z);
            boolean wet = under == BandTwoBlocks.tarMarsh;
            for (int d = 0; d < 4 && !wet && under.getMaterial().isSolid(); d++)
                wet = w.getBlock(x + (d == 0 ? 1 : d == 1 ? -1 : 0), y - 1, z + (d == 2 ? 1 : d == 3 ? -1 : 0)).getMaterial().isLiquid();
            if (!wet) continue;
            w.setBlock(x, y, z, reed, 0, 2);
            if (r.nextBoolean() && w.isAirBlock(x, y + 1, z)) w.setBlock(x, y + 1, z, reed, 0, 2);
        }
    }

    /** Low static cloud blocks a few blocks over the ground (the Veiled Caldera's fog layer). */
    static void cloud(World w, Random r, int x0, int z0, Block c) {
        if (r.nextInt(2) != 0) return;
        int cx = x0 + r.nextInt(16), cz = z0 + r.nextInt(16), y = w.getHeightValue(cx, cz) + 6 + r.nextInt(4), rad = 2 + r.nextInt(3);
        if (y >= 250) return;
        for (int ax = -rad; ax <= rad; ax++) for (int az = -rad; az <= rad; az++)
            if (ax * ax + az * az <= rad * rad && w.isAirBlock(cx + ax, y, cz + az)) w.setBlock(cx + ax, y, cz + az, c, 0, 2);
    }

    /** Plants under water (or the world's wet block): the Breathing Deep's deepbloom. */
    static void underwater(World w, Random r, int x0, int z0, int n, Block plant) {
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16);
            for (int y = w.getHeightValue(x, z) - 1; y > 4; y--) {
                Block b = w.getBlock(x, y, z);
                if (b.getMaterial().isLiquid()) continue;
                if (w.getBlock(x, y + 1, z).getMaterial() == net.minecraft.block.material.Material.water && b.getMaterial().isSolid())
                    w.setBlock(x, y + 1, z, plant, 0, 2);
                break;
            }
        }
    }

    /** Floating mats on a fluid's top. */
    static void mats(World w, Random r, int x0, int z0, Block mat) {
        for (int i = 0; i < 12; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = w.getHeightValue(x, z);
            while (y < 250 && w.getBlock(x, y, z).getMaterial().isLiquid()) y++; // Titan's methane lets light through: the height map is under it
            if (y > 2 && y < 250 && w.getBlock(x, y - 1, z).getMaterial().isLiquid()) w.setBlock(x, y - 1, z, mat, 0, 2);
        }
    }

    /** Glowing gas-bladders on short stalks of tarreed, over the mire. */
    static void bladders(World w, Random r, int x0, int z0, Block bladder) {
        for (int n = 2 + r.nextInt(3), i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = w.getHeightValue(x, z) + 2 + r.nextInt(3);
            if (y < 250 && w.isAirBlock(x, y, z)) w.setBlock(x, y, z, bladder, 0, 2);
        }
    }

    /** Miranda's light and dark bands: every other 4-block band of the ground is the world's dirt. */
    static void bands(World w, int x0, int z0, Planet p) {
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            if (Math.floorMod(x + z * 2, 16) >= 4) continue;
            int y = w.getHeightValue(x, z) - 1;
            if (y > 2 && w.getBlock(x, y, z) == BandTwoBlocks.mirandaTurf) w.setBlock(x, y, z, p.dirt, p.dirtMeta, 2);
        }
    }

    /** An arch of a log-like root over the ground, with a glowing lamp at its top. */
    static void arch(World w, Random r, int x, int z, Block root, Block lamp) {
        int y = w.getHeightValue(x, z), span = 3 + r.nextInt(4), h = 4 + r.nextInt(4);
        if (y < 2 || y + h + 2 >= 250) return;
        boolean ax = r.nextBoolean();
        for (int i = -span; i <= span; i++) {
            double t = (double) i / span;
            int yy = y + (int) Math.round(h * (1 - t * t));
            int bx = ax ? x + i : x, bz = ax ? z : z + i;
            for (int k = w.getHeightValue(bx, bz); k <= yy && k < 250; k++) if (Math.abs(i) == span || k >= yy - 1) w.setBlock(bx, k, bz, root, 0, 2);
        }
        if (y + h + 1 < 250) w.setBlock(x, y + h + 1, z, lamp, 0, 2);
    }

    /** Dark streak lines on the ground (Triton's geyser fallout). */
    static void streaks(World w, Random r, int x0, int z0, Block b) {
        int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), dx = r.nextInt(3) - 1, dz = dx == 0 ? 1 : r.nextInt(3) - 1;
        for (int i = 0; i < 12; i++, x += dx, z += dz) {
            int y = w.getHeightValue(x, z) - 1;
            if (y > 2 && r.nextInt(3) != 0) w.setBlock(x, y, z, b, 0, 2);
        }
    }

    // ---- the self-test's part ----------------------------------------------------------------------------------------

    /** The rare biome of each band II world whose patches the self-test checks for a cache. */
    static Life cacheLife(Planet p) {
        if (p == Planet.IO) return Life.IO_EMBER_CHOIR;
        if (p == Planet.MERCURY) return Life.MER_SOLAR_FORGE;
        if (p == Planet.VENUS) return Life.VEN_CINDERBLOOM;
        if (p == Planet.ENCELADUS) return Life.ENC_RINGSHADOW;
        if (p == Planet.TITAN) return Life.TIT_LANTERN_MIRE;
        if (p == Planet.OBERON) return Life.OBE_HOLLOW_CROWN;
        if (p == Planet.MIRANDA) return Life.MIR_VEIL_FALLS;
        if (p == Planet.ROSS128BA) return Life.RBA_RED_GLASS;
        if (p == Planet.PROTEUS) return Life.PRO_GEL_CATHEDRAL;
        if (p == Planet.TRITON) return Life.TRI_GLASSHEART;
        return null;
    }

    /** Glass-like tops band II lays as ground (the self-test reads the ground under them). */
    static boolean groundBlock(Block b) {
        return b == BandTwoBlocks.slagGlass || b == BandTwoBlocks.acidGlass || b == BandTwoBlocks.redGlass || b == BandTwoBlocks.blackGlass
            || b == BandTwoBlocks.gelBlock || b == Blocks.obsidian;
    }

    static net.minecraft.world.chunk.IChunkProvider ownGenerator(Planet p, World w, long sd) {
        if (p == Planet.IO) return new galaxyspace.SolarSystem.moons.io.dimension.ChunkProviderIo(w, sd, true);
        if (p == Planet.MERCURY) return new galaxyspace.SolarSystem.planets.mercury.dimension.ChunkProviderMercury(w, sd, true);
        if (p == Planet.VENUS) return new galaxyspace.SolarSystem.planets.venus.dimension.ChunkProviderVenus(w, sd, true);
        if (p == Planet.ENCELADUS) return new galaxyspace.SolarSystem.moons.enceladus.dimension.ChunkProviderEnceladus(w, sd, true);
        if (p == Planet.TITAN) return new galaxyspace.SolarSystem.moons.titan.dimension.ChunkProviderTitan(w, sd, true);
        if (p == Planet.OBERON) return new galaxyspace.SolarSystem.moons.oberon.dimension.ChunkProviderOberon(w, sd, true);
        if (p == Planet.MIRANDA) return new galaxyspace.SolarSystem.moons.miranda.dimension.ChunkProviderMiranda(w, sd, true);
        if (p == Planet.ROSS128BA) return new bwcrossmod.galacticraft.planets.ross128ba.ChunkProviderRoss128ba(w, sd, true);
        if (p == Planet.PROTEUS) return new galaxyspace.SolarSystem.moons.proteus.dimension.ChunkProviderProteus(w, sd, true);
        return new galaxyspace.SolarSystem.moons.triton.dimension.ChunkProviderTriton(w, sd, true);
    }

    static net.minecraft.world.chunk.IChunkProvider ourGenerator(Planet p, World w, long sd) {
        if (p == Planet.IO) return new ValierIoChunkProvider(w, sd, true);
        if (p == Planet.MERCURY) return new ValierMercuryChunkProvider(w, sd, true);
        if (p == Planet.VENUS) return new ValierVenusChunkProvider(w, sd, true);
        if (p == Planet.ENCELADUS) return new ValierEnceladusChunkProvider(w, sd, true);
        if (p == Planet.TITAN) return new ValierTitanChunkProvider(w, sd, true);
        if (p == Planet.OBERON) return new ValierOberonChunkProvider(w, sd, true);
        if (p == Planet.MIRANDA) return new ValierMirandaChunkProvider(w, sd, true);
        if (p == Planet.ROSS128BA) return new ValierRoss128baChunkProvider(w, sd, true);
        if (p == Planet.PROTEUS) return new ValierProteusChunkProvider(w, sd, true);
        return new ValierTritonChunkProvider(w, sd, true);
    }

    private static int count(java.util.Map<Block, Integer> n, Block b) {
        return n.getOrDefault(b, 0);
    }

    /** A band II biome's ground and features, from the blocks counted round it (true for other bands' biomes). */
    static boolean looksRight(PlanetBiome b, java.util.Map<Block, Integer> n, int top, int lo, int hi, int high) {
        switch (b.life) {
            case IO_SULPHUR: return top > 100 && count(n, BandTwoBlocks.sulphurCrystal) > 0;
            case IO_LAVA_BASINS: case IO_GLASSFIRE: return count(n, Blocks.lava) > 50 && count(n, BandTwoBlocks.blackGlass) > 0;
            case IO_PLUMES: return count(n, BandTwoBlocks.sulphurCrystal) > 10;
            case IO_BRIMCAP: return count(n, BandTwoBlocks.brimcapCap) > 20 && count(n, BandTwoBlocks.brimcapStem) > 3;
            case IO_RIFTS: return hi - lo >= 15;
            case IO_SALT_FROST: return count(n, BandTwoBlocks.saltFrost) > 100;
            case IO_EMBER_CHOIR: return count(n, BandTwoBlocks.glowpipeGlass) > 10;
            case MER_SCARPS: return top > 100 && hi - lo >= 4;
            case MER_HOLLOWS: return count(n, Blocks.packed_ice) > 0;
            case MER_TWILIGHT: return count(n, BandTwoBlocks.sunvineLog) > 3 && count(n, BandTwoBlocks.sunvineLeaves) > 20;
            case MER_IRON_GLASS: return count(n, BandTwoBlocks.slagGlass) > 100;
            case MER_SHADOWFROST: return count(n, Blocks.snow) + count(n, Blocks.packed_ice) > 100 && count(n, BandTwoBlocks.shadowFern) > 0;
            case MER_SOLAR_FORGE: return count(n, BandTwoBlocks.mirrorFlower) > 10;
            case VEN_BASALT: return count(n, BandTwoBlocks.basaltCrust) > 100;
            case VEN_TESSERA: return hi - lo >= 8;
            case VEN_ACID: return count(n, BandTwoBlocks.acidGlass) > 100;
            case VEN_SCORCHWOOD: return count(n, BandTwoBlocks.scorchwoodLog) > 5;
            case VEN_THUNDERGLASS: return count(n, BandTwoBlocks.fulguriteGlass) > 10;
            case VEN_CINDERBLOOM: return count(n, BandTwoBlocks.cinderbloom) > 5 && hi - lo >= 10;
            case VEN_CALDERA: return count(n, BandTwoBlocks.sulphurDust) > 50;
            case ENC_SNOWGLARE: return count(n, Blocks.snow) > 100;
            case ENC_STRIPES: case ENC_RIDGES: return count(n, Blocks.packed_ice) > 100;
            case ENC_PLUME_GARDENS: return count(n, BandTwoBlocks.plumeIce) > 5 && count(n, BandTwoBlocks.frostFlower) > 0;
            case ENC_CRYSTALS: return count(n, BandTwoBlocks.frostFlower) > 0;
            case ENC_RINGSHADOW: return count(n, BandTwoBlocks.ringfrostLog) > 5;
            case ENC_BREATHING_DEEP: return count(n, Blocks.water) > 100;
            case TIT_SEAS: case TIT_STILL_SEA: return count(n, methane()) > 100;
            case TIT_DUNES: case TIT_HAZE: return count(n, BandTwoBlocks.hazeSand) > 100;
            case TIT_MARSH: return count(n, BandTwoBlocks.tarMarsh) > 50 && count(n, BandTwoBlocks.tarreed) + count(n, BandTwoBlocks.floatingMat) > 0;
            case TIT_LANTERN_MIRE: return count(n, BandTwoBlocks.tarMarsh) > 50 && count(n, BandTwoBlocks.tarreed) > 0;
            case TIT_TARWOOD: return count(n, BandTwoBlocks.tarwoodLog) > 5;
            case TIT_AMBER: return count(n, BandTwoBlocks.amberSpire) > 10;
            case TIT_RIVERS: return hi - lo >= 8;
            case OBE_MOUNTAIN: return hi - lo >= 20;
            case OBE_DUSKCAP: return count(n, BandTwoBlocks.duskcapCap) > 20;
            case OBE_HOLLOW_CROWN: return count(n, BandTwoBlocks.crownCrystal) > 0;
            case OBE_GLOAMWATER: return count(n, Blocks.ice) > 50;
            case MIR_RUPES: case MIR_VEIL_FALLS: return hi - lo >= 20;
            case MIR_SHARDGRASS: return count(n, BandTwoBlocks.shardgrass) > 10;
            case MIR_STITCHED: return high > 0 || count(n, BandTwoBlocks.seamstone) > 0;
            case RBA_PLANETSHINE: return count(n, BandTwoBlocks.violetTurf) > 100 && count(n, BandTwoBlocks.violetTuft) > 5;
            case RBA_CINDER_THORNS: return count(n, BandTwoBlocks.cinderthornLog) > 5;
            case RBA_RED_GLASS: return count(n, BandTwoBlocks.redGlass) > 100;
            case RBA_HANGING_EMBERS: return high > 0 || count(n, BandTwoBlocks.emberMoss) > 50;
            case RBA_EMBER_CRATERS: return count(n, BandTwoBlocks.emberMoss) > 100;
            case PRO_GLOOMGRASS: return count(n, BandTwoBlocks.gloomgrass) > 10;
            case PRO_SLIMEWELL: case PRO_GEL_CATHEDRAL: return count(n, BandTwoBlocks.gelBlock) > 10;
            case PRO_NIGHTROOT: return count(n, BandTwoBlocks.nightroot) > 5;
            case PRO_ANGULAR: return hi - lo >= 8;
            case TRI_POLAR_CAP: case TRI_FROSTLAKE: return count(n, BandTwoBlocks.pinkIce) > 100;
            case TRI_RETROGRADE: return count(n, BandTwoBlocks.retrogradeLog) > 5;
            case TRI_GLASSHEART: return count(n, BandTwoBlocks.glassheartCrystal) > 5;
            case TRI_STARFALL: return count(n, BandTwoBlocks.starStone) > 0;
            case TRI_GEYSERS: return count(n, Blocks.obsidian) > 0;
            default:
                return b.planet == null || !java.util.Arrays.asList(Planet.BAND2).contains(b.planet) || top > 100;
        }
    }
}
