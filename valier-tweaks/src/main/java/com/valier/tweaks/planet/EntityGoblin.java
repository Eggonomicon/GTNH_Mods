package com.valier.tweaks.planet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.world.World;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.9.0: Deimos' goblins: short green-grey folk with big ears and patched leather coats. Galacticraft's alien villager underneath (its vanilla villager AI, no air needed), so it trades as the
 * Moon's aliens do (see {@link com.valier.tweaks.moon.AlienTrades}), with its own size, look and voice.
 */
public class EntityGoblin extends EntityAlienVillager {

    public EntityGoblin(World w) {
        super(w);
        setSize(0.6F, 1.2F);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityGoblin child = new EntityGoblin(worldObj);
        child.onSpawnWithEgg(null);
        return child;
    }

    @Override
    protected float getSoundPitch() {
        return (rand.nextFloat() - rand.nextFloat()) * 0.1F + 1.25F;
    }
}
