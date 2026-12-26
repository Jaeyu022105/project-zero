package com.projectzero.wave.base;

import com.projectzero.wave.WaveActionState;
import com.projectzero.wave.WaveAnimated;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Base for the wave's living animals (lifestyle and nature mobs): breeding with their food, grazing, sleeping
 * at night, startling and fleeing, and the Rift-touched form. In between they live their day (DESIGN-DOCUMENT §17g):
 * they sniff the ground, groom, lie down and chew, stretch when they get up, drink where there is water, keep to their
 * herd, warn each other, and come to look at someone who stands still. An animal born or spawned near a dungeon break's
 * corruption turns Rift-touched: cracked and glowing, faster and hostile, until it dies (it never turns back).
 */
public abstract class WaveAnimal extends Animal implements WaveAnimated {
    private static final EntityDataAccessor<Integer> DATA_ACTION =
            SynchedEntityData.defineId(WaveAnimal.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_RIFT =
            SynchedEntityData.defineId(WaveAnimal.class, EntityDataSerializers.BOOLEAN);

    protected final WaveActionState actions = new WaveActionState(this, DATA_ACTION);

    protected WaveAnimal(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder animalAttributes(double health, double speed, double attack) {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.ATTACK_DAMAGE, attack).add(Attributes.FOLLOW_RANGE, 16.0);
    }

    // ---- per-mob knobs

    /** What it eats (tempt and breed). */
    protected abstract Ingredient food();

    /** Shy animals startle at a sprinting or sneaking-up player and bolt. */
    protected boolean skittish() {
        return true;
    }

    /** Sleeps through the night when left alone. */
    protected boolean sleepsAtNight() {
        return true;
    }

    /** Can turn Rift-touched near corruption (nature mobs). */
    protected boolean canBeRifted() {
        return false;
    }

    protected double walkSpeed() {
        return 1.0;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        WaveActionState.define(builder, DATA_ACTION);
        builder.define(DATA_RIFT, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (actions != null) actions.onSynced(key);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new RiftAttackGoal());
        this.goalSelector.addGoal(2, new PanicGoal(this, 1.6) {
            @Override
            public boolean canUse() {
                return !isRifted() && super.canUse();
            }
        });
        this.goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        this.goalSelector.addGoal(4, new TemptGoal(this, 1.1, food(), false));
        this.goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        this.goalSelector.addGoal(6, new StartleGoal());
        addOwnGoals();
        this.goalSelector.addGoal(7, new HerdGoal());
        this.goalSelector.addGoal(8, new DrinkGoal());
        this.goalSelector.addGoal(8, new CuriousGoal());
        this.goalSelector.addGoal(8, new RestGoal());
        this.goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, walkSpeed()));
        this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(11, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return isRifted() && super.canUse();
            }
        });
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                p -> isRifted()));
    }

    /** Extra goals at priority 7 (between startle and rest). */
    protected void addOwnGoals() {}

    @Override
    public boolean isFood(ItemStack stack) {
        return food().test(stack);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide) {
            actions.serverTick();
            if (waveAction() == ACT_SLEEP && (getLastHurtByMob() != null || level().isDay() || isInWater())) {
                boolean morning = getLastHurtByMob() == null && !isInWater();
                actions.set(morning ? ACT_STRETCH : ACT_ALERT, morning ? 38 : 12);
            }
            waveServerTick();
        }
    }

    protected void waveServerTick() {}

    public void playAction(int action, int ticks) {
        actions.set(action, ticks);
    }

    @Override
    public int waveAction() {
        return actions.action();
    }

    @Override
    public float waveActionTime(float partialTick) {
        return actions.time(partialTick);
    }

    // ---- Rift-touched

    public boolean isRifted() {
        return this.entityData.get(DATA_RIFT);
    }

    public void setRifted(boolean rift) {
        this.entityData.set(DATA_RIFT, rift);
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        var dmg = getAttribute(Attributes.ATTACK_DAMAGE);
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (rift && speed != null && dmg != null && hp != null) {
            speed.setBaseValue(speed.getBaseValue() * 1.25);
            dmg.setBaseValue(Math.max(3.0, dmg.getBaseValue() * 2.0));
            hp.setBaseValue(hp.getBaseValue() * 1.5);
            setHealth(getMaxHealth());
        }
    }

    @Override
    public boolean waveVariant() {
        return isRifted();
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType reason, @Nullable SpawnGroupData data) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data);
        if (canBeRifted() && level instanceof ServerLevel sl && WaveWorld.nearCorruption(sl, blockPosition())) {
            setRifted(true);
        }
        return out;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        actions.set(ACT_STRIKE, 8);
        return super.doHurtTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && !level().isClientSide && waveAction() == ACT_SLEEP) actions.set(ACT_ALERT, 10);
        if (hit && !level().isClientSide && source.getEntity() instanceof LivingEntity by) alarmHerd(by);
        return hit;
    }

    @Override
    public boolean canBreed() {
        return !isRifted() && super.canBreed();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("RiftTouched", isRifted());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getBoolean("RiftTouched")) this.entityData.set(DATA_RIFT, true);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return isRifted() && distance > 96 * 96;
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        Entity baby = getType().create(level);
        return baby instanceof AgeableMob a ? a : null;
    }

    // ---- the herd

    /** Lives in a herd: keeps near its own kind and passes an alarm on. */
    protected boolean herds() {
        return true;
    }

    /** Whoever startled one of them has startled them all, each a moment after the other. */
    private void alarmHerd(LivingEntity threat) {
        if (!herds() || !skittish() || isRifted()) return;
        for (WaveAnimal mate : level().getEntitiesOfClass(WaveAnimal.class, getBoundingBox().inflate(11.0), a -> a != this && a.getType() == getType() && !a.isRifted()))
            if (mate.alarm == null) {
                mate.alarm = threat;
                mate.alarmIn = 3 + mate.getRandom().nextInt(12);
            }
    }

    private @Nullable LivingEntity alarm;
    private int alarmIn;

    // ---- goals

    /** Rift-touched only: charge and bite. */
    private class RiftAttackGoal extends MeleeAttackGoal {
        RiftAttackGoal() {
            super(WaveAnimal.this, 1.3, true);
        }

        @Override
        public boolean canUse() {
            return isRifted() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return isRifted() && super.canContinueToUse();
        }
    }

    /** A player running up, or anyone hitting a herd-mate nearby: freeze, look, then run. */
    private class StartleGoal extends Goal {
        private @Nullable LivingEntity threat;
        private int timer;

        StartleGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!skittish() || isRifted() || isBaby() && getRandom().nextInt(3) != 0) return false;
            if (alarm != null) {
                if (--alarmIn > 0) return false;
                threat = alarm;
                alarm = null;
                return threat.isAlive() && threat.distanceToSqr(WaveAnimal.this) < 24 * 24;
            }
            if (getRandom().nextInt(10) != 0) return false;
            Player near = level().getNearestPlayer(WaveAnimal.this, 9.0);
            threat = near;
            boolean scared = near != null && !near.isCreative() && !near.isSpectator()
                    && (near.isSprinting() || near.getDeltaMovement().horizontalDistanceSqr() > 0.03)
                    && !food().test(near.getMainHandItem());
            if (scared) alarmHerd(near);
            return scared;
        }

        @Override
        public void start() {
            timer = 0;
            actions.set(ACT_ALERT, 14);
            getNavigation().stop();
        }

        @Override
        public boolean canContinueToUse() {
            return threat != null && threat.isAlive() && timer < 70;
        }

        @Override
        public void tick() {
            timer++;
            if (threat == null) return;
            if (timer < 12) {
                getLookControl().setLookAt(threat, 40F, 40F);
            } else if (timer == 12 || getNavigation().isDone()) {
                var away = position().subtract(threat.position()).normalize().scale(10);
                getNavigation().moveTo(getX() + away.x, getY(), getZ() + away.z, 1.6);
            }
        }
    }

    /** Graze by day, lie down at night. */
    private class RestGoal extends Goal {
        private int ticks, doing;

        private void begin(int action, int howLong) {
            doing = action;
            ticks = howLong;
            actions.set(action, 0);
        }

        RestGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isRifted() || !onGround() || isInWater() || getTarget() != null || waveAction() != ACT_NONE) return false;
            boolean night = !level().isDay();
            if (night && sleepsAtNight()) return getRandom().nextInt(60) == 0;
            return getRandom().nextInt(150) == 0;
        }

        @Override
        public void start() {
            getNavigation().stop();
            boolean night = !level().isDay() && sleepsAtNight();
            int what = getRandom().nextInt(20);
            if (night) begin(ACT_SLEEP, 1200 + getRandom().nextInt(1200));
            else if (what < 9) begin(ACT_EAT, 50 + getRandom().nextInt(60));
            else if (what < 14) begin(ACT_SNIFF, 40 + getRandom().nextInt(40));
            else if (what < 17) begin(ACT_GROOM, 40 + getRandom().nextInt(30));
            else begin(ACT_LIE, 240 + getRandom().nextInt(360));
        }

        @Override
        public boolean canContinueToUse() {
            int a = waveAction();
            return ticks > 0 && a == doing && getLastHurtByMob() == null;
        }

        @Override
        public void tick() {
            ticks--;
            getNavigation().stop();
        }

        @Override
        public void stop() {
            int a = waveAction();
            boolean lay = doing == ACT_SLEEP || doing == ACT_LIE;
            // nobody hurried it: it gets up, stretches and yawns
            if (a == doing) actions.set(lay && getLastHurtByMob() == null ? ACT_STRETCH : ACT_NONE, lay ? 38 : 0);
            onRestEnd(a);
        }
    }

    /** Strayed from the others: it walks back to them. */
    private class HerdGoal extends Goal {
        private @Nullable WaveAnimal mate;

        HerdGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!herds() || isRifted() || isBaby() || getRandom().nextInt(100) != 0) return false;
            mate = null;
            double nearest = 24 * 24;
            for (WaveAnimal a : level().getEntitiesOfClass(WaveAnimal.class, getBoundingBox().inflate(24.0, 8.0, 24.0), x -> x != WaveAnimal.this && x.getType() == getType() && !x.isBaby())) {
                double d = distanceToSqr(a);
                if (d < nearest) { nearest = d; mate = a; }
            }
            return mate != null && nearest > 9 * 9;
        }

        @Override
        public void start() {
            if (mate != null) getNavigation().moveTo(mate, walkSpeed());
        }

        @Override
        public boolean canContinueToUse() {
            return mate != null && mate.isAlive() && !getNavigation().isDone() && distanceToSqr(mate) > 4.5 * 4.5;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    /** Walks to the water's edge and drinks. */
    private class DrinkGoal extends Goal {
        private @Nullable BlockPos water;
        private int left, walking;

        DrinkGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isRifted() || !onGround() || isInWater() || waveAction() != ACT_NONE || getRandom().nextInt(700) != 0) return false;
            BlockPos at = blockPosition();
            water = null;
            double nearest = Double.MAX_VALUE;
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-9, -2, -9), at.offset(9, 0, 9))) {
                double d = p.distSqr(at);
                if (d < nearest && level().getFluidState(p).is(FluidTags.WATER) && level().getBlockState(p.above()).isAir() && shore(p)) {
                    nearest = d;
                    water = p.immutable();
                }
            }
            return water != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        /** Somewhere dry to stand right beside it. */
        private boolean shore(BlockPos p) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos side = p.relative(d);
                if (level().getBlockState(side).isFaceSturdy(level(), side, Direction.UP) && level().getBlockState(side.above()).getCollisionShape(level(), side.above()).isEmpty()) return true;
            }
            return false;
        }

        @Override
        public void start() {
            left = 70 + getRandom().nextInt(50);
            walking = 160;
            getNavigation().moveTo(getNavigation().createPath(water, 1), walkSpeed());
        }

        @Override
        public boolean canContinueToUse() {
            return water != null && left > 0 && walking > 0 && getLastHurtByMob() == null && !isInWater();
        }

        @Override
        public void tick() {
            if (water == null) return;
            getLookControl().setLookAt(water.getX() + 0.5, water.getY() + 0.8, water.getZ() + 0.5);
            double dx = water.getX() + 0.5 - getX(), dz = water.getZ() + 0.5 - getZ();
            if (waveAction() != ACT_DRINK) {
                if (dx * dx + dz * dz < Math.pow(1.35 + getBbWidth() * 0.5, 2)) {
                    getNavigation().stop();
                    actions.set(ACT_DRINK, 0);
                } else if (--walking > 0 && getNavigation().isDone()) walking = 0;
                return;
            }
            left--;
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90F, 8F));
            yBodyRot = getYRot();
            if (left % 17 == 0 && level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SPLASH, water.getX() + 0.5 - dx * 0.25, water.getY() + 1.0, water.getZ() + 0.5 - dz * 0.25, 3, 0.1, 0, 0.1, 0);
                playSound(SoundEvents.GENERIC_DRINK, 0.25F, 0.8F + getRandom().nextFloat() * 0.3F);
            }
        }

        @Override
        public void stop() {
            if (waveAction() == ACT_DRINK) actions.set(ACT_NONE, 0);
            getNavigation().stop();
        }
    }

    /** Someone has stood still for a while: it comes closer, a few steps at a time, and has a sniff. */
    private class CuriousGoal extends Goal {
        private @Nullable Player who;
        private int time;

        CuriousGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean calm(@Nullable Player p) {
            return p != null && p.isAlive() && !p.isSpectator() && !p.isSprinting() && p.getDeltaMovement().horizontalDistanceSqr() < 0.004;
        }

        @Override
        public boolean canUse() {
            if (isRifted() || waveAction() != ACT_NONE || getLastHurtByMob() != null || getRandom().nextInt(320) != 0) return false;
            who = level().getNearestPlayer(WaveAnimal.this, 11.0);
            return calm(who) && distanceTo(who) > 3.5F && hasLineOfSight(who);
        }

        @Override
        public void start() {
            time = 0;
        }

        @Override
        public boolean canContinueToUse() {
            return calm(who) && time < 220;
        }

        @Override
        public void tick() {
            if (who == null) return;
            time++;
            getLookControl().setLookAt(who, 20F, 30F);
            boolean close = distanceTo(who) < 2.2F + getBbWidth();
            if (close || time < 25) {
                getNavigation().stop();
                if (close && time < 190) time = 190;           // a last look, and off again
            } else if (time % 45 < 24) {
                if (getNavigation().isDone()) getNavigation().moveTo(who, walkSpeed() * 0.65);
            } else getNavigation().stop();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    /** After grazing or sleeping (hens lay, wool regrows...). */
    protected void onRestEnd(int action) {}

    @Override
    public boolean isSleeping() {
        return false;
    }

    protected static boolean nearPlayer(LivingEntity e, double r) {
        return e.level().getNearestPlayer(e, r) != null;
    }

    protected static BlockPos below(Entity e) {
        return e.blockPosition().below();
    }
}
