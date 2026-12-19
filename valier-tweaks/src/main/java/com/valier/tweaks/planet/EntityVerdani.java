package com.valier.tweaks.planet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.world.World;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.9.0: Mars' Verdani: tall green-skinned humanoids in red-ochre robes, gold and copper jewellery. Galacticraft's alien villager underneath (its vanilla villager AI, no air needed), so it trades as the
 * Moon's aliens do (see {@link com.valier.tweaks.moon.AlienTrades}), with its own size, look and voice.
 */
public class EntityVerdani extends EntityAlienVillager {

    public EntityVerdani(World w) {
        super(w);
        setSize(0.6F, 1.95F);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityVerdani child = new EntityVerdani(worldObj);
        child.onSpawnWithEgg(null);
        return child;
    }

    @Override
    protected float getSoundPitch() {
        return (rand.nextFloat() - rand.nextFloat()) * 0.1F + 0.85F;
    }
}
