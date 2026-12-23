package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Understudy (the Last Playhouse): a quick masked fencer. Two touches and away again; when it bows to somebody the
 * rapier follows from much further off than looks polite.
 */
public class UnderstudyEntity extends WaveHostile {
    public static final String MOB_KEY = "understudy";

    public UnderstudyEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 11);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.UNDERSTUDY_HEALTH, DenRules.UNDERSTUDY_ATTACK, DenRules.UNDERSTUDY_SPEED, 26);
    }

    @Override protected void registerGoals() { standardGoals(1.1, 3.0, true); }
    @Override protected String styleFor(String id) { return switch (id) { case "stage_flourish" -> "sweep"; case "false_bow" -> "bow"; default -> "thrust"; }; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (t == null || !id.equals("stage_flourish") || phase != EnemyAttackPhase.RECOVER) return;
        Vec3 away = position().subtract(t.position()).multiply(1, 0, 1).normalize().yRot(random.nextBoolean() ? 0.6F : -0.6F);
        setDeltaMovement(away.x * 0.8, 0.28, away.z * 0.8);
        hasImpulse = true;
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.VEX_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WOOD_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.VEX_DEATH; }
    @Override public float getVoicePitch() { return 0.8F; }
}
