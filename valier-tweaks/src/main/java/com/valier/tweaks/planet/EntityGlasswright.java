package com.valier.tweaks.planet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.world.World;

import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;

/**
 * 2.13.0: Horus's Glasswrights (tall, lean folk with glossy obsidian-black skin and lava-orange eyes, in white linen and gold-glass). Galacticraft's alien villager underneath (its vanilla villager AI, no air needed), so it
 * trades as the Moon's aliens do (see {@link com.valier.tweaks.moon.AlienTrades}), with its own size, look and voice.
 */
public class EntityGlasswright extends EntityAlienVillager {

    public EntityGlasswright(World w) {
        super(w);
        setSize(0.6F, 2.0F);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityGlasswright child = new EntityGlasswright(worldObj);
        child.onSpawnWithEgg(null);
        return child;
    }

    @Override
    protected float getSoundPitch() {
        return (rand.nextFloat() - rand.nextFloat()) * 0.1F + 0.9F;
    }
}
