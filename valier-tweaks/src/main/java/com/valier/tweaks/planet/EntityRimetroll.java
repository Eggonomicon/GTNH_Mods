package com.valier.tweaks.planet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.world.World;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.12.0: band III's Rimetrolls (big, gentle, slow trolls with blue-white hide and frost beards). Galacticraft's alien villager underneath (its vanilla villager AI, no air needed), so it
 * trades as the Moon's aliens do (see {@link com.valier.tweaks.moon.AlienTrades}), with its own size, look and voice.
 */
public class EntityRimetroll extends EntityAlienVillager {

    public EntityRimetroll(World w) {
        super(w);
        setSize(1.2F, 2.4F);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityRimetroll child = new EntityRimetroll(worldObj);
        child.onSpawnWithEgg(null);
        return child;
    }

    @Override
    protected float getSoundPitch() {
        return (rand.nextFloat() - rand.nextFloat()) * 0.1F + 0.6F;
    }
}
