package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Webstalker (the Pale Hollow): a leaping spider. It keeps a jump's length away, crouches, and springs with its
 * front legs wide; webs do not slow it.
 */
public class WebstalkerEntity extends WaveHostile {
    public static final String MOB_KEY = "webstalker";

    public WebstalkerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 9);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.STALKER_HEALTH, DenRules.STALKER_ATTACK, DenRules.STALKER_SPEED, 24);
    }

    @Override protected void registerGoals() { standardGoals(1.15, 4.5, true); }
    @Override protected PathNavigation createNavigation(Level level) { return new WallClimberNavigation(this, level); }
    @Override public boolean onClimbable() { return horizontalCollision; }

    @Override
    public void makeStuckInBlock(BlockState state, Vec3 slow) {
        if (!state.is(Blocks.COBWEB)) super.makeStuckInBlock(state, slow);
    }

    @Override protected String styleFor(String id) { return id.equals("spring") ? "pounce" : "snap"; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (id.equals("spring") && phase == EnemyAttackPhase.STRIKE && t != null) {
            Vec3 d = t.position().subtract(position());
            double flat = Math.max(0.1, Math.hypot(d.x, d.z));
            double push = Math.min(1.25, 0.35 + flat * 0.13);
            setDeltaMovement(d.x / flat * push, 0.36 + Math.max(0, d.y) * 0.08, d.z / flat * push);
            hasImpulse = true;
        }
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected void checkFallDamage(double y, boolean ground, BlockState state, BlockPos pos) {}
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SPIDER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SPIDER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
    @Override public float getVoicePitch() { return 1.2F; }
}
