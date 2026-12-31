package com.projectzero.gates.red.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Wire Shrike (the Quiet After, §29f): they sit in rows on the power lines and do not move. When one leaves, all of them
 * leave.
 */
public class WireShrikeEntity extends WaveHostile {
    public static final String MOB_KEY = "wire_shrike";
    private static final EntityDataAccessor<Boolean> DATA_PERCHED = SynchedEntityData.defineId(WireShrikeEntity.class, EntityDataSerializers.BOOLEAN);

    public WireShrikeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 9);
        this.moveControl = new FlyingMoveControl(this, 20, true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(RedMobRules.SHRIKE_HEALTH, RedMobRules.SHRIKE_ATTACK, 0.25, 34).add(Attributes.FLYING_SPEED, RedMobRules.SHRIKE_FLY_SPEED);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PERCHED, false);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new WheelGoal());
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override protected String styleFor(String id) { return "sting"; }

    /** Sits still where it is until something stirs the flock. */
    public void perch() {
        entityData.set(DATA_PERCHED, true);
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
    }

    public boolean isPerched() { return entityData.get(DATA_PERCHED); }

    @Override
    protected void waveServerTick() {
        if (isPerched()) {
            setDeltaMovement(Vec3.ZERO);
            if (tickCount % 10 != getId() % 10) return;
            Player p = level().getNearestPlayer(this, RedMobRules.SHRIKE_NOTICE);
            if (p != null && !p.isCreative() && !p.isSpectator() && Math.hypot(p.getX() - getX(), p.getZ() - getZ()) < (p.isCrouching() ? 4 : 11)) rouse(p);
        } else if (getTarget() == null && tickCount % 20 == 0) {
            Player p = level().getNearestPlayer(getX(), getY(), getZ(), 30, e -> e instanceof Player q && !q.isCreative() && !q.isSpectator());
            if (p != null) setTarget(p);
            else getMoveControl().setWantedPosition(getX() + random.nextInt(9) - 4, getY() + random.nextInt(3) - 1, getZ() + random.nextInt(9) - 4, 0.6);
        }
    }

    /** The whole line takes wing at once. */
    private void rouse(LivingEntity at) {
        playSound(SoundEvents.PARROT_FLY, 2F, 0.5F);
        for (WireShrikeEntity s : level().getEntitiesOfClass(WireShrikeEntity.class, getBoundingBox().inflate(26, 12, 26))) {
            if (!s.isPerched()) continue;
            s.entityData.set(DATA_PERCHED, false);
            s.setNoGravity(false);
            s.setDeltaMovement((random.nextDouble() - 0.5) * 0.5, 0.45, (random.nextDouble() - 0.5) * 0.5);
            s.setTarget(at);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && !level().isClientSide && isPerched()) rouse(source.getEntity() instanceof LivingEntity foe ? foe : null);
        return hit;
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (phase != EnemyAttackPhase.STRIKE || t == null) return;
        setDeltaMovement(t.getEyePosition().subtract(0, 0.4, 0).subtract(position()).normalize().scale(1.15));
        hasImpulse = true;
    }

    /** Wheels high over the target between dives, each at its own place in the ring. */
    private class WheelGoal extends Goal {
        WheelGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override public boolean canUse() { return !isPerched() && getTarget() != null && getTarget().isAlive() && attackController.isIdle(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) return;
            double a = tickCount * 0.055 + getId() * 1.3;
            Vec3 spot = t.position().add(Math.cos(a) * 5, 3.4 + Math.sin(tickCount * 0.09 + getId()) * 0.8, Math.sin(a) * 5);
            getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, 1.1);
            getLookControl().setLookAt(t, 30F, 30F);
        }
    }

    @Override protected boolean canFightNow() { return !isPerched(); }
    @Override public boolean onGround() { return isPerched() || super.onGround(); }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Perched", isPerched());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_PERCHED, tag.getBoolean("Perched"));
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected void checkFallDamage(double y, boolean ground, BlockState state, BlockPos pos) {}
    @Override public boolean isFlapping() { return !isPerched(); }
    @Override protected SoundEvent getAmbientSound() { return isPerched() ? null : SoundEvents.PARROT_IMITATE_VEX; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PARROT_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PARROT_DEATH; }
    @Override public float getVoicePitch() { return 0.5F; }
}
