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
