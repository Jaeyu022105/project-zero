package com.projectzero.den.mob;

import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Snowmaw (the Hoarfrost Hold): a bear with ice in its back. Its charge stops for nothing but a wall, and a wall stops it well. */
public class SnowmawEntity extends WaveHostile {
    public static final String MOB_KEY = "snowmaw";

    public SnowmawEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 18);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.SNOWMAW_HEALTH, DenRules.SNOWMAW_ATTACK, DenRules.SNOWMAW_SPEED, 30)
                .add(Attributes.ARMOR, DenRules.SNOWMAW_ARMOR).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected void registerGoals() { standardGoals(1.1, 2.6, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "drift_charge" -> "charge";
            case "ice_break" -> "quake";
            default -> "claw";
        };
    }

    @Override
    protected void waveServerTick() {
        var attack = attackController.currentAttack();
        if (attack == null || !attack.id().equals("drift_charge") || attackController.phase() != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        sl.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.3, getZ(), 8, 0.7, 0.2, 0.7, 0.05);
        if (!horizontalCollision || attackController.phaseTick() < 2) return;
        PoiseService.forceStagger(this, null, DenRules.WALL_CRASH_TICKS);
        playSound(SoundEvents.GLASS_BREAK, 1.6F, 0.6F);
        sl.sendParticles(ParticleTypes.ITEM_SNOWBALL, getX(), getY() + 1.4, getZ(), 40, 0.8, 0.6, 0.8, 0.1);
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (id.equals("ice_break") && phase == EnemyAttackPhase.STRIKE && level() instanceof ServerLevel sl) {
            for (int i = 0; i < 40; i++) {
                double a = i * Math.PI / 20;
                sl.sendParticles(ParticleTypes.CLOUD, getX() + Math.cos(a) * 1.6, getY() + 0.2, getZ() + Math.sin(a) * 1.6, 0, Math.cos(a), 0.05, Math.sin(a), 0.35);
            }
        }
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.POLAR_BEAR_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.POLAR_BEAR_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.POLAR_BEAR_DEATH; }
    @Override public float getVoicePitch() { return 0.6F; }
}
