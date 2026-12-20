package com.valier.tweaks.planet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.world.World;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.11.0: band II's Nixie (small frost sprites with icicle hair). Galacticraft's alien villager underneath (its vanilla villager AI, no air needed), so it
 * trades as the Moon's aliens do (see {@link com.valier.tweaks.moon.AlienTrades}), with its own size, look and voice.
 */
public class EntityNixie extends EntityAlienVillager {

    public EntityNixie(World w) {
        super(w);
        setSize(0.45F, 1.1F);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityNixie child = new EntityNixie(worldObj);
        child.onSpawnWithEgg(null);
        return child;
    }

    @Override
    protected float getSoundPitch() {
        return (rand.nextFloat() - rand.nextFloat()) * 0.1F + 1.35F;
    }
}
