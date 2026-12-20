package com.valier.tweaks.planet;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.valier.tweaks.TweaksConfig;

import micdoodle8.mods.galacticraft.api.vector.Vector3;
import micdoodle8.mods.galacticraft.core.entities.IBoss;
import micdoodle8.mods.galacticraft.core.tile.TileEntityDungeonSpawner;

/**
 * 2.10.0: a band I boss ({@link BossSpec}). A vanilla mob underneath: vanilla targeting and melee, with one ability every
 * 2 to 4 s while it has a target in sight (a slam, a bolt, a flash, a charge, a pull, a snare, a blink, a howl, a call of
 * at most four minions); fliers and swimmers steer like a ghast. It shows a boss bar, and with Galacticraft's
 * {@link IBoss} it can stand in a Galacticraft dungeon spawner's room. Lair bosses never despawn and tell their lair
 * when they die (it re-arms after bossRearmDays); roaming bosses despawn like vanilla mobs.
 */
public abstract class EntityValierBoss extends EntityMob implements IBossDisplayData, IBoss, micdoodle8.mods.galacticraft.api.entity.IEntityBreathable {

    public final BossSpec spec;
    private int cool = 60, swing;
    private boolean awake, packed;
    /** Where it last stood on the ground (not saved), for a fall out of the world. */
    private double[] safe;

    /** A loaded block to stand on within 3 below. */
    private boolean groundBelow(double x, double y, double z) {
        int bx = MathHelper.floor_double(x), by = MathHelper.floor_double(y), bz = MathHelper.floor_double(z);
        if (!worldObj.blockExists(bx, by, bz)) return false;
        for (int dy = 1; dy <= 3; dy++) if (worldObj.getBlock(bx, by - dy, bz).getMaterial().blocksMovement()) return true;
        return false;
    }

    /** The lair it guards (x, y, z), or none. */
    public int[] lair;
    private TileEntityDungeonSpawner spawner;
    private Vector3 roomAt, roomSize;
    final List<Entity> minions = new ArrayList<>();
    /** Fliers' and swimmers' goal. */
    private double gx, gy, gz;
    private int diving;

    protected EntityValierBoss(World w, BossSpec spec) {
        super(w);
        this.spec = spec;
        setSize(spec.width, spec.height);
        isImmuneToFire = spec.is(BossSpec.F.FIREPROOF);
        experienceValue = spec.kind == BossSpec.Kind.GUARD ? 80 : 50;
        awake = !spec.is(BossSpec.F.STILL) && !spec.is(BossSpec.F.DORMANT);
        tasks.addTask(0, new EntityAISwimming(this));
        if (!flies()) tasks.addTask(2, new EntityAIAttackOnCollide(this, EntityPlayer.class, 1.0, false));
        if (!flies()) tasks.addTask(5, new EntityAIWander(this, 0.8));
        tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 12F));
        tasks.addTask(7, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
        if (spec.kind != BossSpec.Kind.ROAM) func_110163_bv(); // persistent
    }

    public boolean flies() {
        return spec.is(BossSpec.F.FLY);
    }

    boolean swims() {
        return spec.is(BossSpec.F.SWIM) && isInWater();
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        BossSpec s = specEarly();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(Math.max(20, s.health * TweaksConfig.bossHealthScale));
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(Math.max(1, s.damage * TweaksConfig.bossDamageScale));
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(s.speed);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.75);
    }

    /** The constructor's super() calls applyEntityAttributes before spec is set: the subclass names its own. */
    protected abstract BossSpec specEarly();

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected boolean canDespawn() {
        return spec.kind == BossSpec.Kind.ROAM && lair == null;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    protected void fall(float distance) {
        if (!flies()) super.fall(distance * 0.5F);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (spec.is(BossSpec.F.SWIM)) return worldObj.getBlock(MathHelper.floor_double(posX), MathHelper.floor_double(posY), MathHelper.floor_double(posZ))
            .getMaterial() == net.minecraft.block.material.Material.water && worldObj.checkNoEntityCollision(boundingBox);
        return worldObj.checkNoEntityCollision(boundingBox) && worldObj.getCollidingBoundingBoxes(this, boundingBox).isEmpty() && !worldObj.isAnyLiquid(boundingBox);
    }

    // ---- moving ---------------------------------------------------------------------------------------------------

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!flies() && !swims()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        // ghast-style: steer at the goal, no gravity (swimmers only while in water)
        if (!worldObj.isRemote) {
            double dx = gx - posX, dy = gy - posY, dz = gz - posZ, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double accel = (diving > 0 ? 0.12 : 0.06) * (spec.speed / 0.35);
            if (d > 0.5) {
                motionX += dx / d * accel;
                motionY += dy / d * accel;
                motionZ += dz / d * accel;
            }
            double v = Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ), max = diving > 0 ? 0.9 : 0.5;
            if (v > max) {
                motionX *= max / v;
                motionY *= max / v;
                motionZ *= max / v;
            }
            if (Math.abs(motionX) + Math.abs(motionZ) > 0.01) renderYawOffset = rotationYaw = -(float) Math.atan2(motionX, motionZ) * 180F / (float) Math.PI;
        }
        moveEntity(motionX, motionY, motionZ);
        motionX *= 0.91;
        motionY *= 0.91;
        motionZ *= 0.91;
        prevLimbSwingAmount = limbSwingAmount;
        limbSwingAmount += (0.6F - limbSwingAmount) * 0.4F;
        limbSwing += limbSwingAmount;
    }

    private void steer(EntityLivingBase t) {
        if (diving > 0) diving--;
        if (t != null) {
            double a = ticksExisted * 0.05;
            if (diving > 0) {
                gx = t.posX;
                gy = t.posY + t.height * 0.5;
                gz = t.posZ;
            } else {
                gx = t.posX + Math.cos(a) * 7;
                gy = t.posY + (swims() ? 0 : 5);
                gz = t.posZ + Math.sin(a) * 7;
            }
            if (getDistanceSqToEntity(t) < (width + 1.5) * (width + 1.5) && swing <= 0) {
                attackEntityAsMob(t);
                swing = 20;
            }
        } else if (ticksExisted % 80 == 0 || gy == 0) {
            gx = posX + (rand.nextDouble() - 0.5) * 24;
            gy = posY + (rand.nextDouble() - 0.5) * 6;
            gz = posZ + (rand.nextDouble() - 0.5) * 24;
            int floor = worldObj.getHeightValue(MathHelper.floor_double(gx), MathHelper.floor_double(gz));
            if (flies() && gy < floor + 4) gy = floor + 4;
        }
    }

    // ---- fighting -------------------------------------------------------------------------------------------------

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote) return;
        if (swing > 0) swing--;
        if (onGround && ticksExisted % 20 == 0) safe = new double[] { posX, posY, posZ };
        if (posY < 1) { // fell out of the world (off an asteroid, through a hole): back to its lair or its last ground
            double[] to = lair != null ? new double[] { lair[0] + 0.5, lair[1] + 1, lair[2] + 0.5 } : safe;
            if (to != null) {
                setPositionAndUpdate(to[0], to[1], to[2]);
                motionX = motionY = motionZ = 0;
                fallDistance = 0;
            }
        }
        if (!packed && spec.is(BossSpec.F.PACK)) { // the Flare Hound runs with two pups
            packed = true;
            for (int i = 0; i < 2; i++) call();
        }
        EntityLivingBase t = getAttackTarget();
        if (!awake) {
            if (spec.is(BossSpec.F.DORMANT) && ticksExisted % 10 == 0 && worldObj.getClosestPlayerToEntity(this, 5) != null) wake();
            setAttackTarget(null);
            motionX = motionZ = 0;
            return;
        }
        if (flies() || swims()) steer(t);
        if (t == null || t.isDead) return;
        if (--cool > 0) return;
        cool = 40 + rand.nextInt(40);
        if (getDistanceSqToEntity(t) > 24 * 24 || !canEntityBeSeen(t)) return;
        ability(t);
    }

    void wake() {
        if (awake) return;
        awake = true;
        playSound("mob.wither.idle", 1.0F, 0.6F);
    }

    @Override
    public void setAttackTarget(EntityLivingBase t) {
        super.setAttackTarget(awake ? t : null);
    }

    @Override
    public boolean attackEntityFrom(DamageSource src, float amount) {
        if (src.getEntity() instanceof EntityPlayer) wake();
        if (src == DamageSource.inWall && flies()) return false;
        return super.attackEntityFrom(src, amount);
    }

    private void ability(EntityLivingBase t) {
        List<Integer> can = new ArrayList<>();
        for (int bit = 1; bit <= BossSpec.A.FIRE_FLOOR; bit <<= 1) if (spec.has(bit)) can.add(bit);
        if (can.isEmpty()) return;
        int a = can.get(rand.nextInt(can.size()));
        double dx = t.posX - posX, dz = t.posZ - posZ, d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
        float dmg = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        switch (a) {
            case BossSpec.A.SLAM: // knockback round it
                playSound("random.explode", 0.7F, 0.6F);
                for (Object o : worldObj.getEntitiesWithinAABB(EntityPlayer.class, boundingBox.expand(4, 2, 4))) {
                    EntityPlayer p = (EntityPlayer) o;
                    double ex = p.posX - posX, ez = p.posZ - posZ, ed = Math.max(0.1, Math.sqrt(ex * ex + ez * ez));
                    p.attackEntityFrom(DamageSource.causeMobDamage(this), dmg * 0.6F);
                    p.addVelocity(ex / ed * 1.2, 0.5, ez / ed * 1.2);
                    p.velocityChanged = true;
                }
                break;
            case BossSpec.A.FLASH:
                if (d < 12) t.addPotionEffect(new PotionEffect(Potion.blindness.id, 60, 0));
                playSound("random.fizz", 1.0F, 1.6F);
                break;
            case BossSpec.A.SHARDS: case BossSpec.A.DIVE:
                if (a == BossSpec.A.DIVE && flies()) {
                    diving = 30;
                    break;
                }
                EntityBossBolt b = new EntityBossBolt(worldObj, this, spec.bolt, dmg * 0.5F);
                double by = t.posY + t.getEyeHeight() - 0.5 - b.posY;
                b.setThrowableHeading(dx, by + d * 0.1, dz, 1.2F, 2F);
                worldObj.spawnEntityInWorld(b);
                playSound("mob.ghast.fireball", 0.6F, 1.4F);
                break;
            case BossSpec.A.CHARGE:
                motionX = dx / d * 1.1;
                motionZ = dz / d * 1.1;
                motionY = 0.25;
                playSound("mob.horse.angry", 1.0F, 0.5F);
                break;
            case BossSpec.A.FROST: case BossSpec.A.SNARE:
                if (d < 8) t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 80, 1));
                playSound(a == BossSpec.A.FROST ? "random.glass" : "dig.grass", 1.0F, 0.7F);
                break;
            case BossSpec.A.MINIONS:
                if (spec == BossSpec.UNMOVING_KING && getHealth() > getMaxHealth() / 2) break; // at half health
                minions.removeIf(m -> m.isDead);
                for (int i = 0; i < 2 && minions.size() < 4; i++) call();
                break;
            case BossSpec.A.BLINK: // enderman-style, beside the target
                for (int i = 0; i < 8; i++) {
                    double nx = t.posX + (rand.nextDouble() - 0.5) * 8, nz = t.posZ + (rand.nextDouble() - 0.5) * 8, ny = t.posY;
                    double ox = posX, oy = posY, oz = posZ;
                    setPosition(nx, ny, nz);
                    if (worldObj.getCollidingBoundingBoxes(this, boundingBox).isEmpty() && !worldObj.isAnyLiquid(boundingBox) && groundBelow(nx, ny, nz)) {
                        playSound("mob.endermen.portal", 1.0F, 0.8F);
                        break;
                    }
                    setPosition(ox, oy, oz);
                }
                break;
            case BossSpec.A.PULL: // a short knockback toward it
                t.addVelocity(-dx / d * 1.1, 0.3, -dz / d * 1.1);
                t.velocityChanged = true;
                playSound("mob.irongolem.throw", 1.0F, 0.6F);
                break;
            case BossSpec.A.HOWL:
                for (Object o : worldObj.getEntitiesWithinAABB(EntityPlayer.class, boundingBox.expand(10, 4, 10)))
                    ((EntityPlayer) o).addPotionEffect(new PotionEffect(Potion.weakness.id, 120, 0));
                playSound("mob.wolf.howl", 1.5F, 0.6F);
                break;
            case BossSpec.A.FIRE_FLOOR: // vanilla fire round it, on the floor
                for (int i = 0; i < 4; i++) {
                    int fx = MathHelper.floor_double(posX) + rand.nextInt(5) - 2, fz = MathHelper.floor_double(posZ) + rand.nextInt(5) - 2,
                        fy = MathHelper.floor_double(posY);
                    if (worldObj.isAirBlock(fx, fy, fz) && worldObj.getBlock(fx, fy - 1, fz).isOpaqueCube()) worldObj.setBlock(fx, fy, fz, Blocks.fire);
                }
                break;
            default:
        }
    }

    private void call() {
        if (spec.minion == BossSpec.Minion.NONE) return;
        EntityBossMinion m = new EntityBossMinion(worldObj, spec);
        m.setLocationAndAngles(posX + (rand.nextDouble() - 0.5) * 3, posY + 0.5, posZ + (rand.nextDouble() - 0.5) * 3, rand.nextFloat() * 360F, 0);
        if (getAttackTarget() != null) m.setAttackTarget(getAttackTarget());
        worldObj.spawnEntityInWorld(m);
        minions.add(m);
    }

    @Override
    public boolean attackEntityAsMob(Entity e) {
        boolean hit = super.attackEntityAsMob(e);
        if (!hit || !(e instanceof EntityLivingBase)) return hit;
        EntityLivingBase t = (EntityLivingBase) e;
        switch (spec.hit) {
            case SLOW: t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 60, 1)); break;
            case WITHER: t.addPotionEffect(new PotionEffect(Potion.wither.id, 80, 0)); break;
            case FIRE: t.setFire(4); break;
            case KNOCK:
                t.addVelocity(-MathHelper.sin(rotationYaw * (float) Math.PI / 180F) * 1.2, 0.3, MathHelper.cos(rotationYaw * (float) Math.PI / 180F) * 1.2);
                break;
            default:
        }
        return true;
    }

    // ---- dying ----------------------------------------------------------------------------------------------------

    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        if (!byPlayer) return;
        for (ItemStack s : PlanetBosses.drops(spec, rand)) {
            EntityItem it = entityDropItem(s, 0.5F);
            if (it != null) it.delayBeforeCanPickup = 10;
        }
    }

    @Override
    public void onDeath(DamageSource src) {
        super.onDeath(src);
        if (worldObj.isRemote) return;
        if (lair != null) PlanetBosses.lairKilled(worldObj, lair);
        if (spawner != null) {
            spawner.isBossDefeated = true;
            spawner.boss = null;
            spawner.spawned = false;
        }
        for (Entity m : minions) if (!m.isDead) m.setDead();
    }

    // ---- Galacticraft's dungeon spawner -----------------------------------------------------------------------------

    @Override
    public void setRoom(Vector3 at, Vector3 size) {
        roomAt = at;
        roomSize = size;
    }

    @Override
    public void onBossSpawned(TileEntityDungeonSpawner s) {
        spawner = s;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("VtAwake", awake);
        n.setBoolean("VtPacked", packed);
        if (lair != null) n.setIntArray("VtLair", lair);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        awake = n.getBoolean("VtAwake") || !spec.is(BossSpec.F.STILL) && !spec.is(BossSpec.F.DORMANT);
        packed = n.getBoolean("VtPacked");
        if (n.hasKey("VtLair")) lair = n.getIntArray("VtLair");
    }

    @Override
    protected String getLivingSound() {
        return spec.shape == BossSpec.Shape.QUAD ? "mob.wolf.growl" : spec.shape == BossSpec.Shape.SERPENT ? "mob.blaze.breathe" : "mob.irongolem.walk";
    }

    @Override
    protected String getHurtSound() {
        return spec.shape == BossSpec.Shape.GOLEM ? "mob.irongolem.hit" : spec.shape == BossSpec.Shape.TREE ? "dig.wood" : "mob.zombie.hurt";
    }

    @Override
    protected String getDeathSound() {
        return spec.shape == BossSpec.Shape.GOLEM ? "mob.irongolem.death" : "mob.wither.death";
    }

    @Override
    protected float getSoundPitch() {
        return 0.6F + rand.nextFloat() * 0.1F;
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block b) { // footsteps
        if (!flies()) playSound(spec.shape == BossSpec.Shape.GOLEM ? "mob.irongolem.walk" : "mob.cow.step", 0.4F, 0.7F);
    }

    public boolean awake() {
        return awake;
    }

    // ---- the fourteen ---------------------------------------------------------------------------------------------

    public static class BrineAncient extends EntityValierBoss {

        public BrineAncient(World w) {
            super(w, BossSpec.BRINE_ANCIENT);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.BRINE_ANCIENT;
        }
    }

    public static class PaleLeviathan extends EntityValierBoss {

        public PaleLeviathan(World w) {
            super(w, BossSpec.PALE_LEVIATHAN);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.PALE_LEVIATHAN;
        }
    }

    public static class RimeStag extends EntityValierBoss {

        public RimeStag(World w) {
            super(w, BossSpec.RIME_STAG);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.RIME_STAG;
        }
    }

    public static class AuroraWyrm extends EntityValierBoss {

        public AuroraWyrm(World w) {
            super(w, BossSpec.AURORA_WYRM);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.AURORA_WYRM;
        }
    }

    public static class IronshellMatriarch extends EntityValierBoss {

        public IronshellMatriarch(World w) {
            super(w, BossSpec.IRONSHELL_MATRIARCH);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.IRONSHELL_MATRIARCH;
        }
    }

    public static class CairnWight extends EntityValierBoss {

        public CairnWight(World w) {
            super(w, BossSpec.CAIRN_WIGHT);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.CAIRN_WIGHT;
        }
    }

    public static class DimrootElder extends EntityValierBoss {

        public DimrootElder(World w) {
            super(w, BossSpec.DIMROOT_ELDER);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.DIMROOT_ELDER;
        }
    }

    public static class FlareHound extends EntityValierBoss {

        public FlareHound(World w) {
            super(w, BossSpec.FLARE_HOUND);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.FLARE_HOUND;
        }
    }

    public static class DriftWyrm extends EntityValierBoss {

        public DriftWyrm(World w) {
            super(w, BossSpec.DRIFT_WYRM);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.DRIFT_WYRM;
        }
    }

    public static class Rimewarden extends EntityValierBoss {

        public Rimewarden(World w) {
            super(w, BossSpec.RIMEWARDEN);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.RIMEWARDEN;
        }
    }

    public static class LodestoneColossus extends EntityValierBoss {

        public LodestoneColossus(World w) {
            super(w, BossSpec.LODESTONE_COLOSSUS);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.LODESTONE_COLOSSUS;
        }
    }

    public static class UnmovingKing extends EntityValierBoss {

        public UnmovingKing(World w) {
            super(w, BossSpec.UNMOVING_KING);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.UNMOVING_KING;
        }
    }

    public static class FlareWarden extends EntityValierBoss {

        public FlareWarden(World w) {
            super(w, BossSpec.FLARE_WARDEN);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.FLARE_WARDEN;
        }
    }

    public static class RockEater extends EntityValierBoss {

        public RockEater(World w) {
            super(w, BossSpec.ROCK_EATER);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.ROCK_EATER;
        }
    }

    /** The class of each spec, in BossSpec order. */
    public static final Class<?>[] CLASSES = { BrineAncient.class, PaleLeviathan.class, RimeStag.class, AuroraWyrm.class, IronshellMatriarch.class,
        CairnWight.class, DimrootElder.class, FlareHound.class, DriftWyrm.class, Rimewarden.class, LodestoneColossus.class, UnmovingKing.class,
        FlareWarden.class, RockEater.class };

    public static EntityValierBoss make(BossSpec s, World w) {
        try {
            return (EntityValierBoss) CLASSES[s.ordinal()].getConstructor(World.class).newInstance(w);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Band I's bosses live on airless worlds; Galacticraft would suffocate them otherwise. */
    @Override
    public boolean canBreath() {
        return true;
    }
}
