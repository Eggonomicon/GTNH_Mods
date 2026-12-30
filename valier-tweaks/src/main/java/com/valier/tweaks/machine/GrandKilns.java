package com.valier.tweaks.machine;

/** Bottom first. W and R are lined masonry, V is an interchangeable tap. */
final class GrandKilns {
    private GrandKilns() {}

    static String layout(String id) {
        if ("ember_cokery".equals(id)) return "WCW/WWW/WVW|WWW/W.W/WVW|WWW/WWW/WWW";
        if ("firebrick_bloomery".equals(id)) return "RCR/RRR/RVR|RRR/R.R/RVR|RRR/R.R/RRR|RRR/R.R/RRR";
        if ("infernal_furnace".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BHHBB|FGBGF/GKKKG/BKKKB/GKKKG/FGBGF|FGBGF/GKKKG/BKKKB/GKKKG/FGBGF|BBFBB/BFGFB/FGKGF/BFGFB/BBFBB|...../.BBB./.BKB./.BBB./.....";
        if ("arcane_coke_retort".equals(id)) return "BBCBB/BBBBB/BBBBB/BHHBB|FGBGF/GKKKG/GKKKG/FBGBF|FGBGF/GKKKG/GKKKG/FBGBF|BBBBB/BFKFB/BFKFB/BBBBB";
        if ("crucible_of_alloys".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BHHBB|FGBGF/GKKKG/BKBKB/GKKKG/FGBGF|FGBGF/GKKKG/BKBKB/GKKKG/FGBGF|BBFBB/BFGFB/FGKGF/BFGFB/BBFBB";
        if ("tempest_steam_turbine".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BHHBB|FGBGF/GKKKG/BKKKB/GKKKG/FGBGF|FGBGF/GFKFG/BKKKB/GFKFG/FGBGF|BBFBB/BFGFB/FGKGF/BFGFB/BBFBB";
        if ("starfire_gas_turbine".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BBBBB/BBBBB/BHHBB|FGBGF/GKKKG/FBKBF/GKKKG/FBKBF/GKKKG/FGBGF|FGBGF/GBKBG/FGKGF/GBKBG/FGKGF/GBKBG/FGBGF|BBFBB/BFGFB/FGKGF/BBFBB/FGKGF/BFGFB/BBFBB";
        if ("duskwood_pyrolyser".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BHHBB|FBGBF/GKKKG/GKKKG/GKKKG/FBGBF|FGBGF/GKBKG/BKBKB/GKBKG/FGBGF|BBFBB/FBGBF/BKFKB/FBGBF/BBFBB";
        if ("aether_oil_cracker".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BBBBB/BHHBB|FGBGF/GKKKG/FBKBF/FBKBF/GKKKG/FGBGF|FGBGF/GKBKG/GKBKG/FBGBF/GKBKG/FGBGF|BBFBB/BFKFB/BFKFB/BBFBB/BFKFB/BBFBB";
        if ("rainspire_coolant_tower".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BHHBB|FBGBF/BKKKB/GKKKG/BKKKB/FBGBF|FGGGF/GKBKG/GBKBG/GKBKG/FGGGF|FGGGF/GBBBG/GBKBG/GBBBG/FGGGF|FGBGF/GKKKG/BKBKB/GKKKG/FGBGF|BBFBB/BBGBB/FGKGF/BBGBB/BBFBB";
        if ("lapidary_works".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BBBBB/BBBBB/BHHBB|FGBGF/GKKKG/BKKKB/GKKKG/BKKKB/GKKKG/FGBGF|FGBGF/GFKFG/BKKKB/GFKFG/BKKKB/GFKFG/FGBGF|BBFBB/BFGFB/FGKGF/BFGFB/FGKGF/BFGFB/BBFBB";
        if ("moonfall_mill".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BHHBB|FGBGF/GKKKG/BKKKB/GKKKG/FGBGF|FGBGF/GFKFG/BKKKB/GFKFG/FGBGF|BBFBB/BFGFB/FGKGF/BFGFB/BBFBB";
        if ("foamglass_cell".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BBBBB/BHHBB|FBGBF/GKKKG/GKKKG/GKKKG/GKKKG/FBGBF|FGGGF/GBKBG/GBKBG/GBKBG/GBKBG/FGGGF|BBFBB/BFKFB/BBFBB/BBFBB/BFKFB/BBFBB";
        if ("arcane_farm".equals(id)) return "BBBCBBB/B-----B/B-----B/B-----B/B-----B/B-----B/BBHHBBB|FGK-KGF/G-----G/K-----K/G-----G/K-----K/G-----G/FGKGKGF|F-----F/-------/-------/K-----K/-------/-------/F-----F";
        if ("arcane_greenhouse".equals(id)) return "BBCBB/B---B/B---B/B---B/BHHBB|FG-GF/G---G/G---G/G---G/FGKGF|FK-KF/G---G/G---G/G---G/FGGGF|FGGGF/G---G/G---G/G---G/FGGGF|-FFF-/FGGGF/FGKGF/FGGGF/-FFF-";
        if ("verdant_arboretum".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BHHBB|FGBGF/GKKKG/BKKKB/GKKKG/FGBGF|FGGGF/G-K-G/GKKKG/G-K-G/FGGGF|FGGGF/G-K-G/GKKKG/G-K-G/FGGGF|BBFBB/BFGFB/FGKGF/BFGFB/BBFBB";
        if ("arcane_copier".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BHHBB|FGBGF/GKKKG/BKKKB/GKKKG/FGBGF|FGGGF/GFKFG/GKKKG/GFKFG/FGGGF|FGBGF/GFKFG/BKKKB/GFKFG/FGBGF|BBFBB/BFGFB/FGKGF/BFGFB/BBFBB";
        if ("runic_pcb_factory".equals(id)) return "BBBCBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBHHBBB|FGBBBGF/GKKKKKG/G-----G/G-----G/G-----G/GKKKKKG/FGBBBGF|FGGGGGF/GKKKKKG/GKKKKKG/GKKKKKG/GKKKKKG/GKKKKKG/FGGGGGF|FGBGBGF/GFKKKFG/BKGGGKB/GKGKGKG/BKGGGKB/GFKKKFG/FGBGBGF|BBFFFBB/BFGGGFB/FGKKKGF/FGKKKGF/FGKKKGF/BFGGGFB/BBFFFBB";
        if ("arcane_circuit_line".equals(id)) return "BBBCBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBHHBBB|FGBBBGF/GKKKKKG/G-----G/G-----G/G-----G/GKKKKKG/FGBBBGF|FGBGBGF/GFKKKFG/BKGGGKB/GKGKGKG/BKGGGKB/GFKKKFG/FGBGBGF|FGGGGGF/GKKKKKG/GKKKKKG/GKKKKKG/GKKKKKG/GKKKKKG/FGGGGGF|BBFFFBB/BGKKKGB/BGKKKGB/BGKKKGB/BGKKKGB/BGKKKGB/BBFFFBB";
        if ("astral_research_station".equals(id)) return "BBBCBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBHHBBB|FGBGBGF/GFKKKFG/BKGGGKB/GKGKGKG/BKGGGKB/GFKKKFG/FGBGBGF|FGGGGGF/GKKKKKG/GKKKKKG/GKKKKKG/GKKKKKG/GKKKKKG/FGGGGGF|FGBGBGF/GFKKKFG/BKGGGKB/GKGKGKG/BKGGGKB/GFKKKFG/FGBGBGF|BBFFFBB/BFGGGFB/FGKKKGF/FGKKKGF/FGKKKGF/BFGGGFB/BBFFFBB";
        if ("arcane_assembly_line".equals(id)) return "BBBCBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBHHBBB|FBBBBBF/GKFGFKG/GKFGFKG/GKFGFKG/GKFGFKG/GKFGFKG/FBBBBBF|FGGGGGF/GKKKKKG/GKKKKKG/GKKKKKG/GKKKKKG/GKKKKKG/FGGGGGF|FBBBBBF/GKFGFKG/GKFGFKG/GKFGFKG/GKFGFKG/GKFGFKG/FBBBBBF|FGBGBGF/GFKKKFG/BKGGGKB/GKGKGKG/BKGGGKB/GFKKKFG/FGBGBGF";
        if ("lumen_component_line".equals(id)) return "BBBCBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBHHBBB|FBGGGBF/G-----G/F-----F/G-----G/F-----F/G-----G/FBGGGBF|FBGGGBF/G-----G/F-----F/G-----G/F-----F/G-----G/FBGGGBF|FBGGGBF/G-----G/F-----F/G-----G/F-----F/G-----G/FBGGGBF|FBBBBBF/GKFGFKG/GKFGFKG/GKFGFKG/GKFGFKG/GKFGFKG/FBBBBBF";
        if ("astral_pattern_loom".equals(id)) return "BBBCBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBHHBBB|FGGGGGF/GKKKKKG/GKKKKKG/GKKKKKG/GKKKKKG/GKKKKKG/FGGGGGF|FGBGBGF/GFKKKFG/BKGGGKB/GKGKGKG/BKGGGKB/GFKKKFG/FGBGBGF|FGGGGGF/GKKKKKG/GKKKKKG/GKKKKKG/GKKKKKG/GKKKKKG/FGGGGGF|BBFFFBB/BFGGGFB/FGKKKGF/FGKKKGF/FGKKKGF/BFGGGFB/BBFFFBB";
        if ("astral_gas_siphon".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BHBHB|KBBBK/B---B/G---G/B---B/KBBBK|FGGGF/G---G/B---B/G---G/FGGGF|KBBBK/B---B/G---G/B---B/KBBBK|FGGGF/G---G/B---B/G---G/FGGGF|FGGGF/G---G/B---B/G---G/FGGGF|FBGBF/BKKKB/GKGKG/BKKKB/FBGBF";
        if ("aether_elevator_relay".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BHBHB|KBBBK/BFGFB/BGKGB/BFGFB/KBBBK|FGGGF/GKKKG/GKGKG/GKKKG/FGGGF|FGGGF/GKKKG/GKGKG/GKKKG/FGGGF|KBBBK/BFGFB/BGKGB/BFGFB/KBBBK|FGGGF/GKKKG/GKGKG/GKKKG/FGGGF|BFKFB/FGBGF/KBBBK/FGBGF/BFKFB";
        if ("aether_fusion_ring".equals(id)) return "BBBBCBBBB/HBBBBBBBH/HBBBBBBBH/HBBBBBBBH/HBBBBBBBH/HBBBBBBBH/HBBBBBBBH/HBBBBBBBH/BHHHHHHHB|FGBGGGBGF/G-------G/B-------B/G-------G/G-------G/G-------G/B-------B/G-------G/FGBGGGBGF|BFFBBBFFB/F-------F/F-------F/B-------B/B-------B/B-------B/F-------F/F-------F/BFFBBBFFB|FGBGGGBGF/G-------G/B-------B/G-------G/G-------G/G-------G/B-------B/G-------G/FGBGGGBGF|BBFFGFFBB/BFGGGGGFB/FGKKKKKGF/FGKGGGKGF/GGKGKGKGG/FGKGGGKGF/FGKKKKKGF/BFGGGGGFB/BBFFGFFBB";
        if ("stellar_fuel_chalice".equals(id)) return "BBBCBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBHHBBB|FBBBBBF/GKFGFKG/GKFGFKG/GKFGFKG/GKFGFKG/GKFGFKG/FBBBBBF|FGBGBGF/GFKKKFG/BKGGGKB/GKGKGKG/BKGGGKB/GFKKKFG/FGBGBGF|FGGGGGF/GKKKKKG/GKKKKKG/GKKKKKG/GKKKKKG/GKKKKKG/FGGGGGF|BBFFFBB/BFGGGFB/FGKKKGF/FGKKKGF/FGKKKGF/BFGGGFB/BBFFFBB";
        if ("aether_harmony_feeder".equals(id)) return "BBBCBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBBBBBB/BBHHBBB|FGBGBGF/GFKKKFG/BKGGGKB/GKGKGKG/BKGGGKB/GFKKKFG/FGBGBGF|FGGGGGF/GKKKKKG/GKKKKKG/GKKKKKG/GKKKKKG/GKKKKKG/FGGGGGF|FBBBBBF/GKFGFKG/GKFGFKG/GKFGFKG/GKFGFKG/GKFGFKG/FBBBBBF|FGBGBGF/GFKKKFG/BKGGGKB/GKGKGKG/BKGGGKB/GFKKKFG/FGBGBGF";
        if ("rime_condenser".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BHHBB|FBBBF/BFGFB/BGKGB/BFGFB/FBBBF|FGGGF/GKKKG/GKKKG/GKKKG/FGGGF|FGGGF/GKKKG/GKKKG/GKKKG/FGGGF|FBGBF/GFKFG/BKKKB/GFKFG/FBGBF|FGBGF/BFKFB/GKKKG/BFKFB/FGBGF|BBFBB/BGGGB/FGKGF/BGGGB/BBFBB";
        if ("emberfall_exchanger".equals(id)) return "BBCBB/BBBBB/BBBBB/HBBBH/BHHHB|FBGBF/GFKFG/BKKKB/GFKFG/FBGBF|FGBGF/BFKFB/GKKKG/BFKFB/FGBGF|FBBBF/BFGFB/BGKGB/BFGFB/FBBBF|FGGGF/GKKKG/GKKKG/GKKKG/FGGGF|FGBGF/BFKFB/GKKKG/BFKFB/FGBGF|FBBBF/BFGFB/BGKGB/BFGFB/FBBBF";
        if ("brimstone_boiler".equals(id)) return "BBCBB/HBBBH/BBBBB/HBBBH/BHHHB|FBBBF/BFGFB/BGKGB/BFGFB/FBBBF|FGGGF/GKKKG/GKKKG/GKKKG/FGGGF|FGGGF/GKKKG/GKKKG/GKKKG/FGGGF|BBFBB/BGGGB/FGKGF/BGGGB/BBFBB";
        if ("zephyr_sanctum".equals(id)) return "BCB/BBB/HBH|FGF/G.G/FGF|FGF/G.G/FGF|BBB/BKB/BBB";
        if ("gale_turbine".equals(id)) return "BCB/.F./.F./BHB/BHB/F.F|BKB/FKF/FKF/HKH/HKH/FKF|BBB/.F./.F./BGB/BGB/F.F";
        if ("sunspire_turbine".equals(id)) return "BCB/.F./.F./BHB/BHB/F.F|BKB/FKF/FKF/HKH/HKH/FKF|BBB/.F./.F./BGB/BGB/F.F";
        if ("astral_turbine".equals(id)) return "BCB/.F./.F./BHB/BHB/F.F|BKB/FKF/FKF/HKH/HKH/FKF|BBB/.F./.F./BGB/BGB/F.F";
        if ("cinderheart_engine".equals(id)) return "BCB/HBH/BBB/BBB/BBB/BBB/BBB/HBH|FKF/GKG/FKF/GKG/FKF/GKG/FKF/FKF|BBB/FBF/BBB/FBF/BBB/FBF/BKB/FBF";
        if ("wyrmheart_engine".equals(id)) return "BBCBB/HBBBH/BBBBB/BBBBB/BBBBB/BBBBB/BBBBB/BBBBB/BBBBB/HBBBH|FBKBF/GBKBG/FBKBF/GBKBG/FBKBF/GBKBG/FBKBF/GBKBG/FBKBF/FBKBF|FBKBF/GBKBG/FBKBF/GBKBG/FBKBF/GBKBG/FBKBF/GBKBG/FBKBF/FBKBF|FBKBF/GBKBG/FBKBF/GBKBG/FBKBF/GBKBG/FBKBF/GBKBG/FBKBF/FBKBF|BBBBB/FBBBF/BBBBB/FBBBF/BBBBB/FBBBF/BBBBB/FBBBF/BBKBB/FBBBF";
        if ("pitchfire_burner".equals(id)) return "BCB/HBH/BBB/HBH|FKF/GKG/FKF/FKF|BBB/FBF/BKB/FBF";
        if ("celestial_crucible".equals(id)) return "..BCB../.BBBBB./BBBBBBB/BBBBBBB/BBBBBBB/.HHHHH./..BBB..|...B.../..BFB../.BFBFB./BFB.BFB/.BFBFB./..BFB../...B...|...F.../......./...B.../F.B.B.F/...B.../......./...F...|...F.../...B.../..KKK../FBKKKBF/..KKK../...B.../...F...|...B.../..KKK../.KKKKK./BKKKKKB/.KKKKK./..KKK../...B...|..BBB../.BKKKB./BKKKKKB/BKKKKKB/BKKKKKB/.BKKKB./..BBB..|...B.../..KKK../.KKKKK./BKKKKKB/.KKKKK./..KKK../...B...|...F.../...B.../..KKK../FBKKKBF/..KKK../...B.../...F...|...F.../......./...B.../F.B.B.F/...B.../......./...F...|...B.../..BFB../.BFBFB./BFBBBFB/.BFBFB./..BFB../...B...|..BBB../.BBBBB./BBBBBBB/BBBBBBB/BBBBBBB/.BBBBB./..BBB..";
        if ("astral_fractionator".equals(id)) return "BBBBCBBBB/BBBBBBBBB/BBBBBBBBB/BBBBBBBBB/BBBBBBBBB/BBBBBBBBB/BBBBBBBBB/BBBBBBBBB/BHHHBHHHB|FGGGGGGGF/GKKKKKKKG/GK.....KG/GK.....KG/GK..B..KG/GK.....KG/GK.....KG/GKKKKKKKG/FGGGGGGGF|F...B...F/....B..../....B..../....B..../BBBBBBBBB/....B..../....B..../....B..../F...B...F|F...G...F/........./........./...BBB.../G..BGB..G/...BBB.../........./........./F...G...F|FGGGGGGGF/GKKKKKKKG/GK.....KG/GK.....KG/GK..B..KG/GK.....KG/GK.....KG/GKKKKKKKG/FGGGGGGGF|F...G...F/........./........./...BBB.../G..BGB..G/...BBB.../........./........./F...G...F|F...B...F/....B..../....B..../....B..../BBBBBBBBB/....B..../....B..../....B..../F...B...F|FGGGGGGGF/GKKKKKKKG/GK.....KG/GK.....KG/GK..B..KG/GK.....KG/GK.....KG/GKKKKKKKG/FGGGGGGGF|FBBBBBBBF/BGGGGGGGB/BGBBBBBGB/BGBGGGBGB/BGBGBGBGB/BGBGGGBGB/BGBBBBBGB/BGGGGGGGB/FBBBBBBBF";
        if ("bloom_chamber".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BBBBB/BBBBB/BBBBB/BBBBB/BBBBB|FBGBF/G...G/FGKGF/G...G/BKKKB/G...G/FGKGF/G...G/FBGBF|FBGBF/G...G/FGKGF/G...G/BKKKB/G...G/FGKGF/G...G/FBGBF|FBGBF/G...G/FGKGF/G...G/BKKKB/G...G/FGKGF/G...G/FBGBF|FBGBF/G...G/FGKGF/G...G/BKKKB/G...G/FGKGF/G...G/FBGBF|FBGBF/G...G/FGKGF/G...G/BKKKB/G...G/FGKGF/G...G/FBGBF|BBBBB/BBBBB/BBKBB/BBBBB/BBBBB/BBBBB/BBKBB/BBBBB/BBBBB";
        if ("gale_mill".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BHHBB|FBGBF/BKKKB/GKKKG/BKKKB/FBGBF|FGBGF/GFKFG/BKKKB/GFKFG/FGBGF|FGBGF/GFKFG/BKKKB/GFKFG/FGBGF|FBKBF/GFKFG/KKKKK/GFKFG/FBKBF|FGBGF/GFKFG/BKKKB/GFKFG/FGBGF|FBKBF/BKKKB/GKKKG/BKKKB/FBKBF|FK-KF/GFKFG/BKKKB/GFKFG/FGBGF|-FFF-/FGBGF/FBKBF/FGBGF/-FFF-";
        if ("prismatic_assembler".equals(id)) return "BBBBCBBBB/B-------B/B-------B/B-------B/BHHHHHHHB|F.......F/B-------B/B.......B/B-------B/F.......F|F.......F/B-------B/B.......B/B-------B/F.......F|F.......F/B-------B/B.......B/B-------B/F.......F|---------/---------/---KKK---/---------/---------";
        if ("earthfire_retort".equals(id)) return "BBCBB/BBBBB/BBBBB/BBBBB/BHHBB|FBBBF/BKKKB/BKKKB/BKKKB/FBBBF|FBGBF/BKKKB/GKKKG/BKKKB/FBGBF|FBBBF/BKKKB/BKKKB/BKKKB/FBBBF|BBFBB/BFBFB/FBKBF/BFBFB/BBFBB";
        if ("prism_inverter".equals(id)) return "..BCB../.BBBBB./BBBBBBB/BBBBBBB/BBBBBBB/.BHHHB./..HHH..|...B.../..BBB../.BBKBB./BFKKKFB/.BBKBB./..BBB../...B...|......./...-.../..-K-../.FKKKF./..-K-../...-.../.......|......./...-.../..-K-../.FKKKF./..-K-../...-.../.......|......./...-.../..-K-../.FKKKF./..-K-../...-.../.......|......./...-.../..-K-../.FKKKF./..-K-../...-.../.......|......./...-.../..-K-../.FKKKF./..-K-../...-.../.......|...B.../..BBB../.BBKBB./BFKKKFB/.BBKBB./..BBB../...B...|..BBB../.BBBBB./BBBBBBB/BBBBBBB/BBBBBBB/.BBBBB./..BBB..";
        if ("tideglass_fishery".equals(id)) return "BBBBCBBBB/BBBBBBBBB/BBBBBBBBB/BBBBBBBBB/BBBBBBBBB/BBBBBBBBB/BBBBBBBBB/BBBBBBBBB/BBBBBBBBB|BBBBBBBBB/B-------B/B-------B/B--BBB--B/B--BBB--B/B--BBB--B/B-------B/B-------B/BBBBBBBBB|BBBBBBBBB/B.......B/B..FFF..B/B.FBBBF.B/B.FBBBF.B/B.FBBBF.B/B..FFF..B/B.......B/BBHHHHHBB|........./........./...KKK.../..KBBBK../..KBBBK../..KBBBK../...KKK.../........./.........";
        if ("solstice_digester".equals(id)) return ".BBCBB./BFFFFFB/BFKKKFB/BFKKKFB/BFKKKFB/BFFFFFB/.HHBHH.|.H---H./B-...-B/-.....-/-.....-/-.....-/B-...-B/.H---H.|..BBB../.B...B./B.....B/B.....B/B.....B/.B...B./..BBB..|......./.BBBBB./.B...B./.B...B./.B...B./.BBBBB./.......";
        if ("alembic_court".equals(id)) return "BBBCBBB/B-----B/B-----B/B-----B/B-----B/B-----B/-HBBBH-|-------/-------/-------/-------/-------/-------/-------|-------/-------/-------/-------/-------/-------/-------|-------/-------/-------/-------/-------/-------/-------|-------/-------/-------/-------/-------/-------/-------|-------/-------/-------/-------/-------/-------/-------|-------/-------/-------/-------/-------/-------/-------";
        if ("grout_spire".equals(id)) return "BCB/BKB/BHH|FKF/.K./F.F|F.F/.K./F.F|F.F/.K./F.F|F.F/.K./F.F|.K./.K./.K.|.../.K./...";
        if ("mantle_well".equals(id)) return "BCB/BKB/BHH|FGF/.K./F.F|F.F/.K./F.F|F.F/.K./F.F|F.F/.K./F.F|.K./.K./.K.|.../.K./...";
        if ("runic_step_tower".equals(id)) return "BCB/BBB/HBH|FGF/GKG/FGF|FGF/GKG/FGF|BBB/BBB/BBB";
        if ("aether_oxide_cell".equals(id)) return "BCB/HBH/BBB/BBB/HBH|FBF/GKG/GKG/GKG/FBF|BBB/FBF/BKB/FBF/BBB";
        if ("heliostat_spire".equals(id)) return "BBCBB/BBBBB/BBKBB/BBBBB/BHBHB|FGGGF/GBBBG/GBKBG/GBBBG/FGGGF|...../.FGF./.GKG./.FGF./.....|...../.FGF./.GKG./.FGF./.....|...../.FGF./.GKG./.FGF./.....|...../.FGF./.GKG./.FGF./.....|...../.FGF./.GKG./.FGF./.....|FBBBF/BGGGB/BGKGB/BGGGB/FBBBF|FGGGF/G...G/G.K.G/G...G/FGGGF|..F../.BGB./FGKGF/.BGB./..F..";
        if ("aether_sparge_tower".equals(id)) return "BCB/HBH/BHH|FGF/G.G/FHF|FGF/G.G/FHF|FGF/G.G/FHF|FGF/G.G/FHF|FGF/G.G/FHF|FGF/G.G/FHF|FBF/BKB/FHF";
        if ("prismatic_salt_works".equals(id)) return "BBBBCBBBB/BKBBKBBKB/BHBBBBBHB|FGFGBGFGF/GKGFKFGKG/FGFGBGFGF|FGFGBGFGF/GKGFKFGKG/FGFGBGFGF|FGFGBGFGF/GKGFKFGKG/FGFGBGFGF|FBFBBBFBF/BKBGKGBKB/FBFBBBFBF";
        if ("aether_fuel_refinery".equals(id)) return "BCB/HBH/HHH|FHF/KBK/FHF|.G./GKG/.G.|.G./GKG/.G.|.F./FKF/.F.|.G./GKG/.G.|.G./GKG/.G.|.../.B./...";
        return GrandLayouts.of(id);
    }

    static void plan(TileRecipeMachine.Job job, double duration) {
        job.eut = 0;
        job.power = 0;
        job.total = Math.max(1, duration);
    }

    static int boost(int requested, double available, double cost) {
        return requested > 0 && available >= cost ? requested : 0;
    }
}
