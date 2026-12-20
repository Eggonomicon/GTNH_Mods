package com.valier.tweaks.planet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.world.World;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.13.0: Seth's Coralkins (slow, branching folk of living coral with glowing polyp eyes). Galacticraft's alien villager underneath (its vanilla villager AI, no air needed), so it
 * trades as the Moon's aliens do (see {@link com.valier.tweaks.moon.AlienTrades}), with its own size, look and voice.
 */
public class EntityCoralkin extends EntityAlienVillager {

    public EntityCoralkin(World w) {
        super(w);
        setSize(0.6F, 1.9F);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityCoralkin child = new EntityCoralkin(worldObj);
        child.onSpawnWithEgg(null);
        return child;
    }

    @Override
    protected float getSoundPitch() {
        return (rand.nextFloat() - rand.nextFloat()) * 0.1F + 0.8F;
    }
}
