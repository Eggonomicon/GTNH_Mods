package com.valier.tweaks.planet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.world.World;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.12.0: band III's Drakelings (small wingless dragon folk with copper-red scales, horns and long tails). Galacticraft's alien villager underneath (its vanilla villager AI, no air needed), so it
 * trades as the Moon's aliens do (see {@link com.valier.tweaks.moon.AlienTrades}), with its own size, look and voice.
 */
public class EntityDrakeling extends EntityAlienVillager {

    public EntityDrakeling(World w) {
        super(w);
        setSize(0.6F, 1.6F);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityDrakeling child = new EntityDrakeling(worldObj);
        child.onSpawnWithEgg(null);
        return child;
    }

    @Override
    protected float getSoundPitch() {
        return (rand.nextFloat() - rand.nextFloat()) * 0.1F + 1.15F;
    }
}
