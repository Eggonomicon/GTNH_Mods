package com.valier.tweaks.machine;

/** Written by tools/grand_layouts.py: how the large machines are built (see there for the letters). */
final class GrandLayouts {

    private GrandLayouts() {}

    static String of(String id) {
        switch (id) {
            case "alchemical_dissection_apparatus":
                return "BBBCBB/BBBBBB/BBBBBB/BHBBHB|....../..GG../GGGGGG/..GG..|....../..GG../GGGGGG/..GG..|....../..GG../GGGGGG/..GG..|....../..GG../..GG../..GG..";
            case "alchemical_dissolution_tank":
                return "BBCBB/BBBBB/BBBBB/BHBHB|...../.GGG./FGGGF/FGGGF|...../.GGG./FGGGF/FGGGF|...../.GGG./FGGGF/FGGGF";
            case "arcane_cleanroom":
                return "BBCBB/BBBBB/BBBBB/BHBHB|FG.GF/...../...../F...F|FG.GF/...../...../F...F|FFFFF/..F../..F../FFFFF|...../...../..G../..K..";
            case "arcane_fluid_drilling_station":
                return "BBBCBB/BBBBBB/BBBBBB/BHBBHB|....../GKKKKK/GKKKKK/.KKKKK|....../GKKKKK/GKKKKK/.KKKKK|....../GKKKKK/GKKKKK/.KKKKK";
            case "arcane_molecular_assembler":
                return "BBCBB/BBBBB/BBBBB/BHBHB|...../..K../F.K.F/.....|...../..K../F.K.F/.....|...../..K../F.K.F/.....|...../FFFFF/FFFFF/.....";
            case "arcane_neutralization_basin":
                return "BBCBB/BBBBB/BBBBB/BBBBB/BHBHB|...../.KKK./.KKK./.KKK./.F.F.|...../...../...../...../.F.F.|...../...../...../...../.F.F.";
            case "arcane_particle_cyclotron":
                return "BBBCBBB/BBBBBBB/BBBBBBB/BHBBBHB|......./..FFFFF/..FFFFF/.......|......./..FFFFF/..FFFFF/.......|......./KKKFFFF/KKKFFFF/.......|......./..FFFFF/..FFFFF/.......|......./..FFFFF/..FFFFF/.......";
            case "arcane_vacuum_sifter":
                return "BBCBB/BBBBB/BBBBB/BHBHB|...../.KKK./FKKKF/F...F|...../.KKK./FKKKF/F...F|...../.KKK./FKKKF/F...F";
            case "astral_material_scanner":
                return "BBCBB/BBBBB/BBBBB/BHBHB|...../.KKK./FKKKF/.....|...../.KKK./FKKKF/.....|...../.KKK./FKKKF/.....|...../.KKK./.KKK./.....";
            case "celestial_beam_line":
                return "BBBCBBB/BBBBBBB/BBBBBBB/BHBBBHB|......./.KK.KKK/FKK.KKK/.KK.KKK|......./.KK.KKK/FKK.KKK/.KK.KKK|......./.KK.KKK/FKK.KKK/.KK.KKK";
            case "crystal_data_bank":
                return "BBCBB/BBBBB/BBBBB/BHBHB|...../.KKK./FKKKF/F...F|...../.KKK./FKKKF/F...F|...../.KKK./FKKKF/F...F|...../.KKK./FKKKF/F...F|...../...../..G../.....";
            case "enchanted_brewery":
                return "BBBCBB/BBBBBB/BBBBBB/BHBBHB|....../GGGGGG/GGGGGG/......|....../GGGGGG/GGGGGG/......|....../FFFFFF/GGGGGG/......|....../....../..GG../......";
            case "enchanted_gas_collector":
                return "BBBCBB/BBBBBB/BBBBBB/BHBBHB|....../GGGGGG/GGGGGG/......|....../GGGGGG/GGGGGG/......|....../GGGGGG/GGGGGG/......|....../..GG../..GG../......";
            case "magical_fluid_shaper":
                return "BBCBB/BBBBB/BBBBB/BHBHB|...../GGGGG/GGGGG/.....|...../GGGGG/GGGGG/.....|...../GGGGG/GGKGG/.....|...../.GGG./.GGG./.....";
            case "magical_purification_array":
                return "BBBBCBBB/BBBBBBBB/BBBBBBBB/BHBBBBHB|......../......../GGGGGGGG/........|......../......../GGGGGGGG/........|......../......../GGGGGGGG/........|......../......../...GG.../........";
            case "prismatic_fractionator":
                return "BBCBB/BBBBB/BBBBB/BHBHB|...../.GGG./GGGG./.GGG.|...../.GGG./GGGG./.GGG.|...../.GGG./GGGG./.GGG.|...../.GGG./.GGG./.GGG.|...../.GGG./.GGG./.GGG.|...../...../..G../..G..";
            case "runic_cryogenic_condenser":
                return "BBBCBB/BBBBBB/BBBBBB/BHBBHB|....../GGGGGG/GGGGGG/......|....../GGGGGG/GGGGGG/......|....../GGGGGG/GGGGGG/......|....../..KK../..KK../......|....../..KK../..KK../......";
            case "runic_laser_engraver":
                return "BBCBB/BBBBB/BBBBB/BHBHB|.KKK./FKKKF/.KKK./F...F|...../F...F/...../F...F|...../FFKFF/...../F...F|...../..G../...../.....";
            case "runic_polarizer":
                return "BBCBB/BBBBB/BBBBB/BHBHB|...../.KKK./FKKKF/F...F|...../.KKK./FKKKF/F...F|...../.KKK./FKKKF/F...F|...../...../..G../.....";
            case "stellar_neutron_activator":
                return "BBBCBB/BBBBBB/BBBBBB/BHBBHB|....../..KK../F.KK.F/F....F|....../..KK../F.KK.F/F....F|....../..KK../F.KK.F/F....F|....../..KK../FFKKFF/F....F|....../..KK../..KK../......";
            case "thaumic_heat_exchanger":
                return "BBBCBB/BBBBBB/BBBBBB/BHBBHB|....../.KKKK./FKKKKF/......|....../.KKKK./FKKKKF/......|....../.KKKK./FKKKKF/......|....../....../FFFFFF/......";
            case "thaumic_ore_drilling_rig":
                return "BBCBB/B...B/B...B/B...B/BHBHB|...../FFFFF/..K../.F.F./.....|...../FF.FF/..K../.F.F./.....|...../.FFF./..K../.F.F./.....|...../.FFF./..K../.F.F./.....|...../.F.F./..K../.FGF./.....|...../...../..G../..G../.....";
            case "thaumic_solidification_chamber":
                return "BBCBB/BBBBB/BBBBB/BHBHB|...../.KKK./FKKKF/F...F|...../.KKK./FKKKF/F...F|...../.KKK./FKKKF/F...F|...../...../FFGFF/.....";
            case "void_matter_condenser":
                return "BBBCBB/BBBBBB/BBBBBB/BHBBHB|F....F/.KKKK./FKKKKF/F....F|F....F/.KKKK./FKKKKF/F....F|F....F/.KKKK./FKKKKF/F....F|FFFFFF/.KKKK./FKKKKF/F....F|....../....../..GG../......";
            default:
                throw new IllegalArgumentException(id);
        }
    }
}
