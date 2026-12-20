package com.projectzero.wave.base;

import com.projectzero.wave.WaveActionState;
import com.projectzero.wave.WaveAnimated;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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
 * at night, startling and fleeing, and the Rift-touched form. An animal born or spawned near a dungeon break's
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
                actions.set(ACT_ALERT, 12);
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
        private @Nullable Player threat;
        private int timer;

        StartleGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!skittish() || isRifted() || isBaby() && getRandom().nextInt(3) != 0) return false;
            if (getRandom().nextInt(10) != 0) return false;
            threat = level().getNearestPlayer(WaveAnimal.this, 9.0);
            return threat != null && !threat.isCreative() && !threat.isSpectator()
                    && (threat.isSprinting() || threat.getDeltaMovement().horizontalDistanceSqr() > 0.03)
                    && !food().test(threat.getMainHandItem());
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
        private int ticks;

        RestGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isRifted() || !onGround() || isInWater() || getTarget() != null) return false;
            boolean night = !level().isDay();
            if (night && sleepsAtNight()) return getRandom().nextInt(60) == 0;
            return getRandom().nextInt(220) == 0;
        }

        @Override
        public void start() {
            getNavigation().stop();
            boolean night = !level().isDay() && sleepsAtNight();
            ticks = night ? 1200 + getRandom().nextInt(1200) : 50 + getRandom().nextInt(40);
            actions.set(night ? ACT_SLEEP : ACT_EAT, 0);
        }

        @Override
        public boolean canContinueToUse() {
            int a = waveAction();
            return ticks > 0 && (a == ACT_SLEEP || a == ACT_EAT) && getLastHurtByMob() == null;
        }

        @Override
        public void tick() {
            ticks--;
            getNavigation().stop();
        }

        @Override
        public void stop() {
            int a = waveAction();
            if (a == ACT_SLEEP || a == ACT_EAT) actions.set(ACT_NONE, 0);
            onRestEnd(a);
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
