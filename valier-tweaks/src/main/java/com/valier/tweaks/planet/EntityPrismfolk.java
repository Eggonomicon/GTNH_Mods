package com.valier.tweaks.planet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.world.World;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.12.0: band III's Prismfolks (tall, faceless folk of translucent crystal that splits the light). Galacticraft's alien villager underneath (its vanilla villager AI, no air needed), so it
 * trades as the Moon's aliens do (see {@link com.valier.tweaks.moon.AlienTrades}), with its own size, look and voice.
 */
public class EntityPrismfolk extends EntityAlienVillager {

    public EntityPrismfolk(World w) {
        super(w);
        setSize(0.6F, 2.1F);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityPrismfolk child = new EntityPrismfolk(worldObj);
        child.onSpawnWithEgg(null);
        return child;
    }

    @Override
    protected float getSoundPitch() {
        return (rand.nextFloat() - rand.nextFloat()) * 0.1F + 1.2F;
    }
}
