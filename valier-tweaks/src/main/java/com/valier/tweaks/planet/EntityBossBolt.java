package com.valier.tweaks.planet;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

/** 2.10.0: a boss's slow straight bolt (salt shard, shock, rune, gravel, fire): damage and one effect on a hit; it never breaks or lights blocks. */
public class EntityBossBolt extends EntityThrowable {

    static final int KIND = 20;
    private float damage = 4;

    public EntityBossBolt(World w) {
        super(w);
        setSize(0.4F, 0.4F);
    }

    public EntityBossBolt(World w, EntityLivingBase by, BossSpec.Bolt kind, float damage) {
        super(w, by);
        setSize(0.4F, 0.4F);
        this.damage = damage;
        dataWatcher.updateObject(KIND, (byte) kind.ordinal());
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(KIND, (byte) 0);
    }

    public BossSpec.Bolt kind() {
        int i = dataWatcher.getWatchableObjectByte(KIND);
        return BossSpec.Bolt.values()[Math.max(0, Math.min(BossSpec.Bolt.values().length - 1, i))];
    }

    @Override
    protected float getGravityVelocity() {
        return 0.005F;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote && ticksExisted > 100) setDead();
    }

    @Override
    protected void onImpact(MovingObjectPosition hit) {
        if (worldObj.isRemote) return;
        if (hit.entityHit instanceof EntityLivingBase && hit.entityHit != getThrower()) {
            EntityLivingBase t = (EntityLivingBase) hit.entityHit;
            t.attackEntityFrom(DamageSource.causeThrownDamage(this, getThrower()), damage);
            switch (kind()) {
                case SALT: t.addPotionEffect(new PotionEffect(Potion.blindness.id, 40, 0)); break;
                case SHOCK: t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 40, 1)); break;
                case RUNE: t.addPotionEffect(new PotionEffect(Potion.wither.id, 60, 0)); break;
                case FIRE: t.setFire(3); break;
                // 2.11.0: band II's
                case ASH: case DARK: t.addPotionEffect(new PotionEffect(Potion.blindness.id, 50, 0)); break;
                case ACID: t.addPotionEffect(new PotionEffect(Potion.poison.id, 60, 0)); break;
                case FROST: case CRYSTAL: case SAP: t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 50, 1)); break;
                case RESIN: case NEEDLE: t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 60, 2)); break;
                case STAR: t.addPotionEffect(new PotionEffect(Potion.weakness.id, 60, 0)); break;
                default:
            }
        }
        setDead();
    }
}
