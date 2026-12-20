package com.valier.tweaks.planet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.world.World;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.13.0: Maahes's Mirelings (small frog-like folk with mottled green-violet skin and big gold eyes, in woven-pod cloaks). Galacticraft's alien villager underneath (its vanilla villager AI, no air needed), so it
 * trades as the Moon's aliens do (see {@link com.valier.tweaks.moon.AlienTrades}), with its own size, look and voice.
 */
public class EntityMireling extends EntityAlienVillager {

    public EntityMireling(World w) {
        super(w);
        setSize(0.6F, 1.3F);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityMireling child = new EntityMireling(worldObj);
        child.onSpawnWithEgg(null);
        return child;
    }

    @Override
    protected float getSoundPitch() {
        return (rand.nextFloat() - rand.nextFloat()) * 0.1F + 1.3F;
    }
}
