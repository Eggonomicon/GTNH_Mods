package com.valier.tweaks.planet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.world.World;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.12.0: band III's Mosskins (tall, gentle plant folk of bark and moss, with leaf crowns and glowing seed-pods). Galacticraft's alien villager underneath (its vanilla villager AI, no air needed), so it
 * trades as the Moon's aliens do (see {@link com.valier.tweaks.moon.AlienTrades}), with its own size, look and voice.
 */
public class EntityMosskin extends EntityAlienVillager {

    public EntityMosskin(World w) {
        super(w);
        setSize(0.7F, 2.2F);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityMosskin child = new EntityMosskin(worldObj);
        child.onSpawnWithEgg(null);
        return child;
    }

    @Override
    protected float getSoundPitch() {
        return (rand.nextFloat() - rand.nextFloat()) * 0.1F + 0.85F;
    }
}
