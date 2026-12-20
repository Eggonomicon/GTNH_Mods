package com.valier.tweaks.planet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.world.World;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.10.0: Ganymede's Lodekin (and Callisto's white-crested elders): tall thin grey folk with copper antler-crests that feel the moon's field. Galacticraft's alien villager underneath (its vanilla villager AI, no air needed), so it trades as the
 * Moon's aliens do (see {@link com.valier.tweaks.moon.AlienTrades}), with its own size, look and voice.
 */
public class EntityLodekin extends EntityAlienVillager {

    public EntityLodekin(World w) {
        super(w);
        setSize(0.6F, 2.1F);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityLodekin child = new EntityLodekin(worldObj);
        child.onSpawnWithEgg(null);
        return child;
    }

    @Override
    protected float getSoundPitch() {
        return (rand.nextFloat() - rand.nextFloat()) * 0.1F + 0.85F;
    }
}
