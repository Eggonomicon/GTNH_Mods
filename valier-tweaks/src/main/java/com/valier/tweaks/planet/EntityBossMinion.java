package com.valier.tweaks.planet;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/**
 * 2.10.0: a boss's small helper (frost-wisp, beetle young, sapling-sprite, flare pup, stone minion): weak, vanilla
 * melee AI, drawn as a small copy of its boss. It drops nothing and despawns like a vanilla mob.
 */
public class EntityBossMinion extends EntityMob implements micdoodle8.mods.galacticraft.api.entity.IEntityBreathable {

    static final int KIND = 20;

    public EntityBossMinion(World w) {
        super(w);
        setSize(0.6F, 0.8F);
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(2, new EntityAIAttackOnCollide(this, EntityPlayer.class, 1.1, false));
        tasks.addTask(5, new EntityAIWander(this, 0.9));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
    }

    public EntityBossMinion(World w, BossSpec boss) {
        this(w);
        dataWatcher.updateObject(KIND, (byte) boss.ordinal());
        isImmuneToFire = boss.is(BossSpec.F.FIREPROOF);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(KIND, (byte) 0);
    }

    public BossSpec boss() {
        int i = dataWatcher.getWatchableObjectByte(KIND);
        return BossSpec.values()[Math.max(0, Math.min(BossSpec.values().length - 1, i))];
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(3);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.3);
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {}

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setByte("VtBoss", dataWatcher.getWatchableObjectByte(KIND));
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        dataWatcher.updateObject(KIND, n.getByte("VtBoss"));
    }

    @Override
    protected String getLivingSound() {
        return "mob.silverfish.say";
    }

    @Override
    protected String getHurtSound() {
        return "mob.silverfish.hit";
    }

    @Override
    protected String getDeathSound() {
        return "mob.silverfish.kill";
    }

    @Override
    public boolean canBreath() {
        return true;
    }
}
