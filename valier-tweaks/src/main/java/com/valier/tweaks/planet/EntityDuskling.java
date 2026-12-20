package com.valier.tweaks.planet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.world.World;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.11.0: band II's Duskling (small moth-winged folk with folded wing-cloaks). Galacticraft's alien villager underneath (its vanilla villager AI, no air needed), so it
 * trades as the Moon's aliens do (see {@link com.valier.tweaks.moon.AlienTrades}), with its own size, look and voice.
 */
public class EntityDuskling extends EntityAlienVillager {

    public EntityDuskling(World w) {
        super(w);
        setSize(0.5F, 1.2F);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityDuskling child = new EntityDuskling(worldObj);
        child.onSpawnWithEgg(null);
        return child;
    }

    @Override
    protected float getSoundPitch() {
        return (rand.nextFloat() - rand.nextFloat()) * 0.1F + 1.25F;
    }
}
