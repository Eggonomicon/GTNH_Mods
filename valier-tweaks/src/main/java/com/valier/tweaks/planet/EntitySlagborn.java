package com.valier.tweaks.planet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.world.World;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.11.0: band II's Slagborn (squat stony folk with basalt skin and glowing cracks). Galacticraft's alien villager underneath (its vanilla villager AI, no air needed), so it
 * trades as the Moon's aliens do (see {@link com.valier.tweaks.moon.AlienTrades}), with its own size, look and voice.
 */
public class EntitySlagborn extends EntityAlienVillager {

    public EntitySlagborn(World w) {
        super(w);
        setSize(0.7F, 2.0F);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntitySlagborn child = new EntitySlagborn(worldObj);
        child.onSpawnWithEgg(null);
        return child;
    }

    @Override
    protected float getSoundPitch() {
        return (rand.nextFloat() - rand.nextFloat()) * 0.1F + 0.75F;
    }
}
