package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Stringling (the Last Playhouse): a stage puppet that will not stay down. Cut one down and its strings go slack; hit it
 * again while it lies there, or a moment later they pull it back onto its feet, once.
 */
public class StringlingEntity extends WaveHostile {
    public static final String MOB_KEY = "stringling";
    /** Ticks left on the floor; 0 while up. */
    private int down;
    private boolean encore;

    public StringlingEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 6);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.STRINGLING_HEALTH, DenRules.STRINGLING_ATTACK, DenRules.STRINGLING_SPEED, 22);
    }

    @Override protected void registerGoals() { standardGoals(1.15, 1.8, true); }
    @Override protected boolean canFightNow() { return down == 0; }
    @Override protected boolean canWanderNow() { return down == 0; }
    @Override public boolean canStartAttack(LivingEntity target) { return down == 0; }
    @Override public boolean isPushable() { return down == 0 && super.isPushable(); }
    @Override protected String styleFor(String id) { return id.equals("jerked_lunge") ? "slam" : "claw"; }

    @Override
    protected void waveServerTick() {
        if (down == 0) return;
        getNavigation().stop();
        if (--down > 0) return;
        setHealth(getMaxHealth() * DenRules.STRINGLING_RISE_RATIO);
        playAction(ACT_ALERT, 12);
        playSound(SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 1.2F, 1.5F);
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2, getZ(), 10, 0.2, 0.8, 0.2, 0.01);
    }

    @Override
    public void die(DamageSource source) {
        if (encore || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !(level() instanceof ServerLevel)) {
            super.die(source);
            return;
        }
        encore = true;
        down = DenRules.STRINGLING_DOWN_TICKS;
        setHealth(1);                                                           // anything that touches it now ends it
        attackController.reset();
        playAction(ACT_SLEEP, 0);
        playSound(SoundEvents.SCAFFOLDING_BREAK, 1.2F, 0.7F);
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (id.equals("jerked_lunge") && phase == EnemyAttackPhase.STRIKE && t != null) {
            Vec3 d = t.position().subtract(position()).multiply(1, 0, 1).normalize();
            setDeltaMovement(d.x * 0.95, 0.42, d.z * 0.95);                      // yanked off its feet by the strings
            hasImpulse = true;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Down", down);
        tag.putBoolean("Encore", encore);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        down = tag.getInt("Down");
        encore = tag.getBoolean("Encore");
        if (down > 0) playAction(ACT_SLEEP, 0);
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SCAFFOLDING_STEP; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WOOD_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WOOD_BREAK; }
    @Override public float getVoicePitch() { return 1.3F; }
}
