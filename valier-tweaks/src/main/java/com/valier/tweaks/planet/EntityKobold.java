package com.valier.tweaks.planet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.world.World;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.9.0: Phobos' kobolds: small scaly reptilian miners with tails and mining lamps. Galacticraft's alien villager underneath (its vanilla villager AI, no air needed), so it trades as the
 * Moon's aliens do (see {@link com.valier.tweaks.moon.AlienTrades}), with its own size, look and voice.
 */
public class EntityKobold extends EntityAlienVillager {

    public EntityKobold(World w) {
        super(w);
        setSize(0.6F, 1.2F);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityKobold child = new EntityKobold(worldObj);
        child.onSpawnWithEgg(null);
        return child;
    }

    @Override
    protected float getSoundPitch() {
        return (rand.nextFloat() - rand.nextFloat()) * 0.1F + 1.35F;
    }
}
