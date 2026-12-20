package com.valier.tweaks.planet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.world.World;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.10.0: Ceres' Saltdelvers: stocky bearded dwarves with salt-white braids and lamp-helmets, who cut hill-halls into crater walls. Galacticraft's alien villager underneath (its vanilla villager AI, no air needed), so it trades as the
 * Moon's aliens do (see {@link com.valier.tweaks.moon.AlienTrades}), with its own size, look and voice.
 */
public class EntitySaltdelver extends EntityAlienVillager {

    public EntitySaltdelver(World w) {
        super(w);
        setSize(0.75F, 1.4F);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntitySaltdelver child = new EntitySaltdelver(worldObj);
        child.onSpawnWithEgg(null);
        return child;
    }

    @Override
    protected float getSoundPitch() {
        return (rand.nextFloat() - rand.nextFloat()) * 0.1F + 1.0F;
    }
}
