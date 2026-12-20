package com.valier.tweaks.planet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.world.World;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.10.0: Europa's Merrow: slim blue-grey merfolk with fin-crests and webbed hands, who walk the ice as well as swim. Galacticraft's alien villager underneath (its vanilla villager AI, no air needed), so it trades as the
 * Moon's aliens do (see {@link com.valier.tweaks.moon.AlienTrades}), with its own size, look and voice.
 */
public class EntityMerrow extends EntityAlienVillager {

    public EntityMerrow(World w) {
        super(w);
        setSize(0.6F, 1.9F);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityMerrow child = new EntityMerrow(worldObj);
        child.onSpawnWithEgg(null);
        return child;
    }

    @Override
    protected float getSoundPitch() {
        return (rand.nextFloat() - rand.nextFloat()) * 0.1F + 1.15F;
    }
}
