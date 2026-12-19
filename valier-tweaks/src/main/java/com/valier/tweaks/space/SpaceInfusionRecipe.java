package com.valier.tweaks.space;

import java.util.ArrayList;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.kentington.thaumichorizons.common.lib.SelfInfusionRecipe;

import thaumcraft.api.aspects.AspectList;

/** A space infusion's Vat recipe (2.7.0): as Thaumic Horizons' own, and a tier needs the one below it, not itself or higher. */
public class SpaceInfusionRecipe extends SelfInfusionRecipe {

    public final SpaceInfusions.Line line;
    public final int tier;

    public SpaceInfusionRecipe(String research, int instability, AspectList aspects, ItemStack[] parts, int id, SpaceInfusions.Line line,
        int tier) {
        super(research, instability, aspects, parts, id);
        this.line = line;
        this.tier = tier;
    }

    @Override
    public boolean matches(ArrayList<ItemStack> input, World world, EntityPlayer player) {
        int has = SpaceInfusions.level(player, line);
        if (has >= tier || tier > line.minTier && has < tier - 1) return false;
        return super.matches(input, world, player);
    }
}
