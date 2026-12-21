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
 * 2.10.0: a band I boss ({@link BossSpec}; 2.11.0: and band II's). A vanilla mob underneath: vanilla targeting and melee, with one ability every
 * 2 to 4 s while it has a target in sight (a slam, a bolt, a flash, a charge, a pull, a snare, a blink, a howl, a call of
 * at most four minions); fliers and swimmers steer like a ghast. It shows a boss bar, and with Galacticraft's
 * {@link IBoss} it can stand in a Galacticraft dungeon spawner's room. Lair bosses never despawn and tell their lair
 * when they die (it re-arms after bossRearmDays); roaming bosses despawn like vanilla mobs.
 */
@cpw.mods.fml.common.Optional.Interface(iface = "com.kuba6000.mobsinfo.api.IMobInfoProvider", modid = "mobsinfo")
public abstract class EntityValierBoss extends EntityMob implements IBossDisplayData, IBoss, micdoodle8.mods.galacticraft.api.entity.IEntityBreathable,
    com.kuba6000.mobsinfo.api.IMobInfoProvider {

    public final BossSpec spec;
    private int cool = 60, swing, shell;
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
        if (!flies() && !spec.is(BossSpec.F.ROOTED)) tasks.addTask(5, new EntityAIWander(this, 0.8));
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
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(s.is(BossSpec.F.ROOTED) ? 1.0 : 0.75);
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
        if (spec.is(BossSpec.F.SWIM)) {
            Block in = worldObj.getBlock(MathHelper.floor_double(posX), MathHelper.floor_double(posY), MathHelper.floor_double(posZ));
            return (in.getMaterial() == net.minecraft.block.material.Material.water || in instanceof net.minecraftforge.fluids.BlockFluidBase) // (2.11.0: or methane)
                && worldObj.checkNoEntityCollision(boundingBox);
        }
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
        if (shell > 0 && --shell % 20 == 0 && shell > 0) motionX = motionZ = 0; // hiding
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
        if (worldObj.isRemote) return super.attackEntityFrom(src, amount);
        // 2.11.0: a shell (after a hard hit it hides for 5 s, taking a quarter) and a crystal hide that turns back a fifth of melee
        if (spec.is(BossSpec.F.SHELL)) {
            if (shell > 0) amount *= 0.25F;
            else if (amount >= 8) shell = 100;
        }
        if (spec.is(BossSpec.F.REFLECT) && src.getEntity() instanceof EntityLivingBase && src.getSourceOfDamage() == src.getEntity() && src.getEntity() != this)
            src.getEntity().attackEntityFrom(DamageSource.causeThornsDamage(this), amount * 0.2F);
        return super.attackEntityFrom(src, amount);
    }

    private void ability(EntityLivingBase t) {
        List<Integer> can = new ArrayList<>();
        for (int bit = 1; bit <= BossSpec.A.LAST; bit <<= 1) if (spec.has(bit)) can.add(bit);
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
            case BossSpec.A.GAZE: // 2.11.0: the Basilisk's gaze
                if (d < 14) {
                    t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 80, 1));
                    t.addPotionEffect(new PotionEffect(Potion.weakness.id, 80, 0));
                }
                playSound("mob.endermen.stare", 0.8F, 1.4F);
                break;
            case BossSpec.A.LIGHTNING: // a vanilla bolt where the target stands (it was warned by the sound a moment before)
                playSound("ambient.weather.thunder", 1.0F, 1.6F);
                worldObj.addWeatherEffect(new net.minecraft.entity.effect.EntityLightningBolt(worldObj, t.posX, t.posY, t.posZ));
                break;
            case BossSpec.A.SPORES:
                for (Object o : worldObj.getEntitiesWithinAABB(EntityPlayer.class, boundingBox.expand(6, 3, 6)))
                    ((EntityPlayer) o).addPotionEffect(new PotionEffect(Potion.confusion.id, 140, 0));
                playSound("mob.slime.big", 1.0F, 0.5F);
                break;
            case BossSpec.A.VANISH:
                addPotionEffect(new PotionEffect(Potion.invisibility.id, 80, 0));
                playSound("mob.bat.takeoff", 0.8F, 0.5F);
                break;
            case BossSpec.A.ROOTS: // roots, or a vent, burst up under the target: hurt and thrown up
                t.attackEntityFrom(DamageSource.causeMobDamage(this), dmg * 0.6F);
                t.addVelocity(0, 0.7, 0);
                t.velocityChanged = true;
                if (spec.bolt == BossSpec.Bolt.SAP) t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 40, 3));
                playSound(spec.bolt == BossSpec.Bolt.SAP ? "dig.wood" : "random.fizz", 1.0F, 0.5F);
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
            case POISON: t.addPotionEffect(new PotionEffect(Potion.poison.id, 80, 0)); break;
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

    /**
     * 2.13.1: NEI's Mob Drops map (MobsInfo) gets the drops straight from the spec, each at its average count per kill,
     * instead of trying every branch of three weighted rolls (minutes at every start with a changed mod list).
     */
    @Override
    @cpw.mods.fml.common.Optional.Method(modid = "mobsinfo")
    public void provideDropsInformation(ArrayList<com.kuba6000.mobsinfo.api.MobDrop> out) {
        for (PlanetBosses.Expected e : PlanetBosses.expectedDrops(spec)) {
            ItemStack one = e.stack.copy();
            one.stackSize = 1;
            out.add(com.kuba6000.mobsinfo.api.MobDrop.create(one).withChance(e.perKill).withHardPlayerRestriction());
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

    // ---- 2.11.0: band II's twenty-six -------------------------------------------------------------------------------

    public static class BrimstoneBehemoth extends EntityValierBoss {

        public BrimstoneBehemoth(World w) {
            super(w, BossSpec.BRIMSTONE_BEHEMOTH);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.BRIMSTONE_BEHEMOTH;
        }
    }

    public static class PlumeWraith extends EntityValierBoss {

        public PlumeWraith(World w) {
            super(w, BossSpec.PLUME_WRAITH);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.PLUME_WRAITH;
        }
    }

    public static class ScarpBasilisk extends EntityValierBoss {

        public ScarpBasilisk(World w) {
            super(w, BossSpec.SCARP_BASILISK);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.SCARP_BASILISK;
        }
    }

    public static class MirrorWraith extends EntityValierBoss {

        public MirrorWraith(World w) {
            super(w, BossSpec.MIRROR_WRAITH);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.MIRROR_WRAITH;
        }
    }

    public static class DomeTortoise extends EntityValierBoss {

        public DomeTortoise(World w) {
            super(w, BossSpec.DOME_TORTOISE);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.DOME_TORTOISE;
        }
    }

    public static class AcidWyrm extends EntityValierBoss {

        public AcidWyrm(World w) {
            super(w, BossSpec.ACID_WYRM);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.ACID_WYRM;
        }
    }

    public static class CinderbloomQueen extends EntityValierBoss {

        public CinderbloomQueen(World w) {
            super(w, BossSpec.CINDERBLOOM_QUEEN);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.CINDERBLOOM_QUEEN;
        }
    }

    public static class PlumeSerpent extends EntityValierBoss {

        public PlumeSerpent(World w) {
            super(w, BossSpec.PLUME_SERPENT);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.PLUME_SERPENT;
        }
    }

    public static class DeepMother extends EntityValierBoss {

        public DeepMother(World w) {
            super(w, BossSpec.DEEP_MOTHER);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.DEEP_MOTHER;
        }
    }

    public static class MethaneKraken extends EntityValierBoss {

        public MethaneKraken(World w) {
            super(w, BossSpec.METHANE_KRAKEN);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.METHANE_KRAKEN;
        }
    }

    public static class AmberSleeper extends EntityValierBoss {

        public AmberSleeper(World w) {
            super(w, BossSpec.AMBER_SLEEPER);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.AMBER_SLEEPER;
        }
    }

    public static class CryovolcanoDrake extends EntityValierBoss {

        public CryovolcanoDrake(World w) {
            super(w, BossSpec.CRYOVOLCANO_DRAKE);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.CRYOVOLCANO_DRAKE;
        }
    }

    public static class DuskcapShambler extends EntityValierBoss {

        public DuskcapShambler(World w) {
            super(w, BossSpec.DUSKCAP_SHAMBLER);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.DUSKCAP_SHAMBLER;
        }
    }

    public static class CrownWarden extends EntityValierBoss {

        public CrownWarden(World w) {
            super(w, BossSpec.CROWN_WARDEN);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.CROWN_WARDEN;
        }
    }

    public static class CliffHunter extends EntityValierBoss {

        public CliffHunter(World w) {
            super(w, BossSpec.CLIFF_HUNTER);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.CLIFF_HUNTER;
        }
    }

    public static class RedEyedStalker extends EntityValierBoss {

        public RedEyedStalker(World w) {
            super(w, BossSpec.RED_EYED_STALKER);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.RED_EYED_STALKER;
        }
    }

    public static class NightrootHeart extends EntityValierBoss {

        public NightrootHeart(World w) {
            super(w, BossSpec.NIGHTROOT_HEART);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.NIGHTROOT_HEART;
        }
    }

    public static class GeyserTitan extends EntityValierBoss {

        public GeyserTitan(World w) {
            super(w, BossSpec.GEYSER_TITAN);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.GEYSER_TITAN;
        }
    }

    public static class Starfallen extends EntityValierBoss {

        public Starfallen(World w) {
            super(w, BossSpec.STARFALLEN);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.STARFALLEN;
        }
    }

    public static class Sunwarden extends EntityValierBoss {

        public Sunwarden(World w) {
            super(w, BossSpec.SUNWARDEN);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.SUNWARDEN;
        }
    }

    public static class Stormcaller extends EntityValierBoss {

        public Stormcaller(World w) {
            super(w, BossSpec.STORMCALLER);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.STORMCALLER;
        }
    }

    public static class HazeColossus extends EntityValierBoss {

        public HazeColossus(World w) {
            super(w, BossSpec.HAZE_COLOSSUS);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.HAZE_COLOSSUS;
        }
    }

    public static class GloamLich extends EntityValierBoss {

        public GloamLich(World w) {
            super(w, BossSpec.GLOAM_LICH);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.GLOAM_LICH;
        }
    }

    public static class Seamstress extends EntityValierBoss {

        public Seamstress(World w) {
            super(w, BossSpec.SEAMSTRESS);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.SEAMSTRESS;
        }
    }

    public static class CinderSmith extends EntityValierBoss {

        public CinderSmith(World w) {
            super(w, BossSpec.CINDER_SMITH);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.CINDER_SMITH;
        }
    }

    public static class Retrograde extends EntityValierBoss {

        public Retrograde(World w) {
            super(w, BossSpec.RETROGRADE);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.RETROGRADE;
        }
    }

    public static class BarrowKing extends EntityValierBoss {

        public BarrowKing(World w) {
            super(w, BossSpec.BARROW_KING);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.BARROW_KING;
        }
    }

    public static class HeartWarden extends EntityValierBoss {

        public HeartWarden(World w) {
            super(w, BossSpec.HEART_WARDEN);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.HEART_WARDEN;
        }
    }

    public static class Hatchling extends EntityValierBoss {

        public Hatchling(World w) {
            super(w, BossSpec.HATCHLING);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.HATCHLING;
        }
    }

    public static class PrismWyrm extends EntityValierBoss {

        public PrismWyrm(World w) {
            super(w, BossSpec.PRISM_WYRM);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.PRISM_WYRM;
        }
    }

    public static class TwinSunPhoenix extends EntityValierBoss {

        public TwinSunPhoenix(World w) {
            super(w, BossSpec.TWIN_SUN_PHOENIX);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.TWIN_SUN_PHOENIX;
        }
    }

    public static class FirethornBehemoth extends EntityValierBoss {

        public FirethornBehemoth(World w) {
            super(w, BossSpec.FIRETHORN_BEHEMOTH);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.FIRETHORN_BEHEMOTH;
        }
    }

    public static class GlareStalker extends EntityValierBoss {

        public GlareStalker(World w) {
            super(w, BossSpec.GLARE_STALKER);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.GLARE_STALKER;
        }
    }

    public static class AbyssLeviathan extends EntityValierBoss {

        public AbyssLeviathan(World w) {
            super(w, BossSpec.ABYSS_LEVIATHAN);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.ABYSS_LEVIATHAN;
        }
    }

    public static class StormGull extends EntityValierBoss {

        public StormGull(World w) {
            super(w, BossSpec.STORM_GULL);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.STORM_GULL;
        }
    }

    public static class FogLeviathan extends EntityValierBoss {

        public FogLeviathan(World w) {
            super(w, BossSpec.FOG_LEVIATHAN);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.FOG_LEVIATHAN;
        }
    }

    public static class StoneShepherd extends EntityValierBoss {

        public StoneShepherd(World w) {
            super(w, BossSpec.STONE_SHEPHERD);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.STONE_SHEPHERD;
        }
    }

    public static class Nestmother extends EntityValierBoss {

        public Nestmother(World w) {
            super(w, BossSpec.NESTMOTHER);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.NESTMOTHER;
        }
    }

    public static class SpinningSentinel extends EntityValierBoss {

        public SpinningSentinel(World w) {
            super(w, BossSpec.SPINNING_SENTINEL);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.SPINNING_SENTINEL;
        }
    }

    public static class OldWyrm extends EntityValierBoss {

        public OldWyrm(World w) {
            super(w, BossSpec.OLD_WYRM);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.OLD_WYRM;
        }
    }

    public static class PressedGiant extends EntityValierBoss {

        public PressedGiant(World w) {
            super(w, BossSpec.PRESSED_GIANT);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.PRESSED_GIANT;
        }
    }

    public static class GreenEyedWarden extends EntityValierBoss {

        public GreenEyedWarden(World w) {
            super(w, BossSpec.GREEN_EYED_WARDEN);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.GREEN_EYED_WARDEN;
        }
    }

    public static class ShatteredChoir extends EntityValierBoss {

        public ShatteredChoir(World w) {
            super(w, BossSpec.SHATTERED_CHOIR);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.SHATTERED_CHOIR;
        }
    }

    public static class Tidelord extends EntityValierBoss {

        public Tidelord(World w) {
            super(w, BossSpec.TIDELORD);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.TIDELORD;
        }
    }

    // 2.13.0: Amun-Ra
    public static class OrchardStag extends EntityValierBoss {

        public OrchardStag(World w) {
            super(w, BossSpec.ORCHARD_STAG);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.ORCHARD_STAG;
        }
    }

    public static class GardenSerpent extends EntityValierBoss {

        public GardenSerpent(World w) {
            super(w, BossSpec.GARDEN_SERPENT);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.GARDEN_SERPENT;
        }
    }

    public static class StarseedSentinel extends EntityValierBoss {

        public StarseedSentinel(World w) {
            super(w, BossSpec.STARSEED_SENTINEL);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.STARSEED_SENTINEL;
        }
    }

    public static class PorcodonBull extends EntityValierBoss {

        public PorcodonBull(World w) {
            super(w, BossSpec.PORCODON_BULL);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.PORCODON_BULL;
        }
    }

    public static class BreathingTree extends EntityValierBoss {

        public BreathingTree(World w) {
            super(w, BossSpec.BREATHING_TREE);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.BREATHING_TREE;
        }
    }

    public static class DustDevil extends EntityValierBoss {

        public DustDevil(World w) {
            super(w, BossSpec.DUST_DEVIL);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.DUST_DEVIL;
        }
    }

    public static class ObsidianSphinx extends EntityValierBoss {

        public ObsidianSphinx(World w) {
            super(w, BossSpec.OBSIDIAN_SPHINX);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.OBSIDIAN_SPHINX;
        }
    }

    public static class LavaDeltaWyrm extends EntityValierBoss {

        public LavaDeltaWyrm(World w) {
            super(w, BossSpec.LAVA_DELTA_WYRM);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.LAVA_DELTA_WYRM;
        }
    }

    public static class LanternMother extends EntityValierBoss {

        public LanternMother(World w) {
            super(w, BossSpec.LANTERN_MOTHER);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.LANTERN_MOTHER;
        }
    }

    public static class IceBreaker extends EntityValierBoss {

        public IceBreaker(World w) {
            super(w, BossSpec.ICE_BREAKER);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.ICE_BREAKER;
        }
    }

    public static class EyelessDeep extends EntityValierBoss {

        public EyelessDeep(World w) {
            super(w, BossSpec.EYELESS_DEEP);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.EYELESS_DEEP;
        }
    }

    public static class LastArchivist extends EntityValierBoss {

        public LastArchivist(World w) {
            super(w, BossSpec.LAST_ARCHIVIST);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.LAST_ARCHIVIST;
        }
    }

    public static class HiveQueen extends EntityValierBoss {

        public HiveQueen(World w) {
            super(w, BossSpec.HIVE_QUEEN);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.HIVE_QUEEN;
        }
    }

    public static class Gatekeeper extends EntityValierBoss {

        public Gatekeeper(World w) {
            super(w, BossSpec.GATEKEEPER);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.GATEKEEPER;
        }
    }

    public static class PaleAbbot extends EntityValierBoss {

        public PaleAbbot(World w) {
            super(w, BossSpec.PALE_ABBOT);
        }

        @Override
        protected BossSpec specEarly() {
            return BossSpec.PALE_ABBOT;
        }
    }

    /** The class of each spec, in BossSpec order. */
    public static final Class<?>[] CLASSES = { BrineAncient.class, PaleLeviathan.class, RimeStag.class, AuroraWyrm.class, IronshellMatriarch.class,
        CairnWight.class, DimrootElder.class, FlareHound.class, DriftWyrm.class, Rimewarden.class, LodestoneColossus.class, UnmovingKing.class,
        FlareWarden.class, RockEater.class,
        // 2.11.0: band II
        BrimstoneBehemoth.class, PlumeWraith.class, ScarpBasilisk.class, MirrorWraith.class, DomeTortoise.class, AcidWyrm.class, CinderbloomQueen.class, PlumeSerpent.class, DeepMother.class, MethaneKraken.class, AmberSleeper.class, CryovolcanoDrake.class, DuskcapShambler.class, CrownWarden.class, CliffHunter.class, RedEyedStalker.class, NightrootHeart.class, GeyserTitan.class, Starfallen.class, Sunwarden.class, Stormcaller.class, HazeColossus.class, GloamLich.class, Seamstress.class, CinderSmith.class, Retrograde.class,
        // 2.12.0: band III
        BarrowKing.class, HeartWarden.class, Hatchling.class, PrismWyrm.class, TwinSunPhoenix.class, FirethornBehemoth.class, GlareStalker.class, AbyssLeviathan.class, StormGull.class, FogLeviathan.class, StoneShepherd.class, Nestmother.class, SpinningSentinel.class, OldWyrm.class, PressedGiant.class, GreenEyedWarden.class, ShatteredChoir.class, Tidelord.class,
        // 2.13.0: Amun-Ra
        OrchardStag.class, GardenSerpent.class, StarseedSentinel.class, PorcodonBull.class, BreathingTree.class, DustDevil.class, ObsidianSphinx.class, LavaDeltaWyrm.class, LanternMother.class, IceBreaker.class, EyelessDeep.class, LastArchivist.class, HiveQueen.class, Gatekeeper.class, PaleAbbot.class };

    public static EntityValierBoss make(BossSpec s, World w) {
        try {
            return (EntityValierBoss) CLASSES[s.ordinal()].getConstructor(World.class).newInstance(w);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Whether it is hiding in its shell (for the self-test). */
    public boolean hiding() {
        return shell > 0;
    }

    /** Band I's bosses live on airless worlds; Galacticraft would suffocate them otherwise. */
    @Override
    public boolean canBreath() {
        return true;
    }
}
