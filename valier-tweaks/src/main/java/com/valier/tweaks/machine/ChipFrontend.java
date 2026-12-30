package com.valier.tweaks.machine;

import java.util.List;

import com.gtnewhorizons.modularui.api.math.Pos2d;

import gregtech.api.recipe.BasicUIPropertiesBuilder;
import gregtech.api.recipe.NEIRecipePropertiesBuilder;
import gregtech.api.recipe.RecipeMapFrontend;
import gregtech.common.gui.modularui.UIHelper;

/** 2.25.0: the Chipworks' page in NEI: up to 28 parts in rows of seven, ten fluids under them. */
public final class ChipFrontend extends RecipeMapFrontend {

    public ChipFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei) {
        super(ui, nei);
    }

    @Override
    public List<Pos2d> getItemInputPositions(int n) {
        return UIHelper.getGridPositions(n, 4, 6, 7);
    }

    @Override
    public List<Pos2d> getFluidInputPositions(int n) {
        return UIHelper.getGridPositions(n, 4, 82, 7);
    }

    @Override
    public List<Pos2d> getItemOutputPositions(int n) {
        return UIHelper.getGridPositions(n, 146, 6, 1);
    }
}
