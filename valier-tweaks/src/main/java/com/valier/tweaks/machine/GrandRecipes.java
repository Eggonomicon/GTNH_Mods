package com.valier.tweaks.machine;

import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gtnhlanth.api.recipe.LanthanidesRecipeMaps;

/** 2.22.0: the large machines' recipes: GregTech's own maps. Only used with GregTech there. */
final class GrandRecipes {

    private GrandRecipes() {}

    static RecipeMap<?> map(GrandKind k, int mode) {
        if (k.focus58(mode)) return null;
        switch (k) {
            case PYRO:
                return RecipeMaps.pyrolyseRecipes;
            case OIL:
                return RecipeMaps.crackingRecipes;
            case INFERNAL:
                return RecipeMaps.blastFurnaceRecipes;
            case RETORT:
                return RecipeMaps.industrialCokeOvenRecipes;
            case ALLOY_CRUCIBLE:
                return RecipeMaps.alloyBlastSmelterRecipes;
            case COKERY:
                return RecipeMaps.cokeOvenRecipes;
            case BLOOM:
                return RecipeMaps.primitiveBlastRecipes;
            case METALWORKS:
                return mode == 1 ? RecipeMaps.latheRecipes : mode == 2 ? RecipeMaps.wiremillRecipes : mode == 3 ? RecipeMaps.cutterRecipes
                    : mode == 4 ? RecipeMaps.formingPressRecipes : mode == 5 ? RecipeMaps.hammerRecipes : mode == 6 ? RecipeMaps.maceratorRecipes : RecipeMaps.benderRecipes;
            case SEPARATORIUM:
                return mode == 1 ? RecipeMaps.electrolyzerNonCellRecipes : mode == 2 ? RecipeMaps.mixerNonCellRecipes : mode == 3 ? RecipeMaps.chemicalBathRecipes
                    : mode == 4 ? RecipeMaps.oreWasherRecipes : mode == 5 ? RecipeMaps.simpleWasherRecipes : mode == 6 ? RecipeMaps.autoclaveRecipes
                    : mode == 7 ? RecipeMaps.thermalCentrifugeRecipes : RecipeMaps.centrifugeNonCellRecipes;
            case MANUFACTORY:
                return mode == 1 ? RecipeMaps.cannerRecipes : mode == 2 ? RecipeMaps.arcFurnaceRecipes : mode == GrandKind.SMELT ? RecipeMaps.furnaceRecipes
                    : mode == 4 ? RecipeMaps.alloySmelterRecipes : mode == 5 ? RecipeMaps.cableRecipes : RecipeMaps.assemblerRecipes;
            case SIFTER:
                return RecipeMaps.sifterRecipes;
            case DISSECTOR:
                return mode == 1 ? RecipeMaps.unpackagerRecipes : RecipeMaps.extractorRecipes;
            case BREWERY:
                return mode == 1 ? RecipeMaps.fermentingRecipes : mode == 2 ? RecipeMaps.fluidHeaterRecipes : RecipeMaps.brewingRecipes;
            case SHAPER:
                return mode == 1 ? RecipeMaps.fluidExtractionRecipes : RecipeMaps.extruderRecipes;
            case POLARIZER:
                return mode == 1 ? RecipeMaps.electroMagneticSeparatorRecipes : RecipeMaps.polarizerRecipes;
            case ENGRAVER:
                return RecipeMaps.laserEngraverRecipes;
            case FRACTIONATOR:
                return mode == 1 ? RecipeMaps.distilleryRecipes : RecipeMaps.distillationTowerRecipes;
            case CRYO:
                return RecipeMaps.vacuumFreezerRecipes;
            case SOLIDIFIER:
                return RecipeMaps.fluidSolidifierRecipes;
            case DISSOLVER:
                return LanthanidesRecipeMaps.dissolutionTankRecipes;
            case CONDENSER:
                return mode == 1 ? RecipeMaps.compressorRecipes : RecipeMaps.neutroniumCompressorRecipes;
            default:
                return null;
        }
    }

    static void nei() {
        for (GrandKind k : GrandKind.ALL) {
            String item = "valiertweaks:" + BlockGrandMachine.name(k.ordinal() / GrandKind.PAGE) + ":" + k.ordinal() % GrandKind.PAGE;
            SoloWork w = SoloWork.latePages(k) == null ? GrandWork.of(k) : null;
            if (SoloWork.latePages(k) != null) for (String p : SoloWork.latePages(k)) SteamRecipes.nei(p, item);
            else if (w != null) for (String p : w.pages()) SteamRecipes.nei(p, item);
            else for (int i = 0; i < Math.max(1, k.modes().length); i++) if (map(k, i) != null) SteamRecipes.nei(k == GrandKind.MANUFACTORY && i == GrandKind.SMELT ? "smelting" : map(k, i).unlocalizedName, item);
        }
    }
}
