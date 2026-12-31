package com.projectzero.gates.red.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Wire Crawler (the Underside, §28b): the thing that strings the cables, a spool on its back and bolt cutters for jaws.
 * It climbs, leaps, and throws a loop of cable that hobbles whoever it catches.
 */
public class WireCrawlerEntity extends WaveHostile {
    public static final String MOB_KEY = "wire_crawler";

    /** Where the target stood when the jaws opened. */
    private Vec3 aim = Vec3.ZERO;

    public WireCrawlerEntity(EntityType<? extends Monster> type, Level level) { super(type, level, MOB_KEY, 12); }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(RedMobRules.CRAWLER_HEALTH, RedMobRules.CRAWLER_ATTACK, RedMobRules.CRAWLER_SPEED, 28)
                .add(Attributes.ARMOR, RedMobRules.CRAWLER_ARMOR).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected PathNavigation createNavigation(Level level) { return new WallClimberNavigation(this, level); }
    @Override public boolean onClimbable() { return getTarget() != null && horizontalCollision; }
    @Override public void makeStuckInBlock(BlockState state, Vec3 by) {}
    @Override protected void registerGoals() { standardGoals(1.15, 2.2, true); }
    @Override protected String styleFor(String id) { return id.equals("wire_leap") ? "pounce" : id.equals("cable_loop") ? "shoot" : "bite"; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (phase == EnemyAttackPhase.SIGNAL && t != null) aim = t.getEyePosition();
        if (phase != EnemyAttackPhase.STRIKE || t == null || !(level() instanceof ServerLevel sl)) return;
        Vec3 d = t.position().subtract(position());
        if (id.equals("wire_leap")) {
            double flat = Math.max(0.1, Math.hypot(d.x, d.z)), push = Math.min(1.4, 0.3 + flat * 0.14);
            setDeltaMovement(d.x / flat * push, 0.38 + Math.max(0, d.y) * 0.08, d.z / flat * push);
            hasImpulse = true;
        } else if (id.equals("cable_loop")) {
            // It flies where the target stood when the jaws opened: a step to the side is enough.
            Vec3 from = getEyePosition();
            for (int i = 1; i <= 14; i++) {
                Vec3 p = from.lerp(aim, i / 14.0);
                sl.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0);
            }
            playSound(SoundEvents.CHAIN_PLACE, 1.2F, 0.7F);
            if (d.length() > RedMobRules.SPIT_REACH || !hasLineOfSight(t) || !t.getBoundingBox().inflate(0.5).contains(aim)
                    || !t.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.6F)) return;
            t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
        }
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(SoundEvents.CHAIN_STEP, 0.25F, 1.5F); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SPIDER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.NETHERITE_BLOCK_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
    @Override public float getVoicePitch() { return 0.6F; }
}
