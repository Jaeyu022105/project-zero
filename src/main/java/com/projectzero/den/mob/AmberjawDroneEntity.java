package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.den.DenRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Amberjaw Drone: circles overhead and dives sting first; a landed sting numbs the legs for a moment. */
public class AmberjawDroneEntity extends WaveHostile {
    public static final String MOB_KEY = "amberjaw_drone";

    public AmberjawDroneEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 8);
        this.moveControl = new FlyingMoveControl(this, 20, true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.DRONE_HEALTH, DenRules.DRONE_ATTACK, 0.25, 28)
                .add(Attributes.FLYING_SPEED, DenRules.DRONE_FLY_SPEED);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new CircleGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 0.8));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override protected String styleFor(String attackId) { return "sting"; }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && !level().isClientSide && source.getEntity() instanceof LivingEntity foe) AmberjawEntity.raiseAlarm(this, foe);
        return hit;
    }

    /** Rings the target just above head height between dives. */
    private class CircleGoal extends Goal {
        CircleGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return t != null && t.isAlive() && attackController.isIdle();
        }

        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) return;
            double a = tickCount * 0.07 + getId();
            Vec3 spot = t.position().add(Math.cos(a) * 2.6, 1.7 + Math.sin(tickCount * 0.1) * 0.4, Math.sin(a) * 2.6);
            getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, 1.0);
            getLookControl().setLookAt(t, 30F, 30F);
        }
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected void checkFallDamage(double y, boolean ground, BlockState state, BlockPos pos) {}
    @Override public boolean isFlapping() { return !onGround(); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.BEE_LOOP_AGGRESSIVE; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.TURTLE_EGG_CRACK; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
    @Override protected float getSoundVolume() { return 0.5F; }
    @Override public float getVoicePitch() { return 0.7F; }
}
