package com.valier.tweaks.planet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.world.World;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.10.0: Ross 128 b's Hearthkin: short, round, ruddy farmers and tinkers in straw hats, the one people of band I who live in the open air. Galacticraft's alien villager underneath (its vanilla villager AI, no air needed), so it trades as the
 * Moon's aliens do (see {@link com.valier.tweaks.moon.AlienTrades}), with its own size, look and voice.
 */
public class EntityHearthkin extends EntityAlienVillager {

    public EntityHearthkin(World w) {
        super(w);
        setSize(0.6F, 1.3F);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityHearthkin child = new EntityHearthkin(worldObj);
        child.onSpawnWithEgg(null);
        return child;
    }

    @Override
    protected float getSoundPitch() {
        return (rand.nextFloat() - rand.nextFloat()) * 0.1F + 1.25F;
    }
}
