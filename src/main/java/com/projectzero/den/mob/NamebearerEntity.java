package com.projectzero.den.mob;

import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.CalledNames;
import com.projectzero.den.DenRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Namebearer (the Ledger Court): a reaper in a black robe and a wide hat, reading from a slip of paper. It would rather
 * call a name from across the room than come near; the third call carries the sentence out. A Name Bell stops it.
 */
public class NamebearerEntity extends WaveHostile {
    public static final String MOB_KEY = "namebearer";

    public NamebearerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 12);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.NAMEBEARER_HEALTH, DenRules.NAMEBEARER_ATTACK, DenRules.NAMEBEARER_SPEED, 28).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected void registerGoals() { standardGoals(1.0, 5.0, true); }
    @Override protected String styleFor(String id) { return id.equals("call_name") ? "cast" : "claw"; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (!id.equals("call_name") || t == null || !(level() instanceof ServerLevel sl)) return;
        if (phase == EnemyAttackPhase.SIGNAL) for (int i = 1; i < 14; i++) {
            Vec3 p = getEyePosition().lerp(t.getEyePosition(), i / 14.0);
            sl.sendParticles(ParticleTypes.SCULK_SOUL, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.005);
        }
        if (phase == EnemyAttackPhase.STRIKE && hasLineOfSight(t)) CalledNames.call(this, t);   // hide behind something and it cannot find you
    }

    /** A bell nearby: the page is lost and the reaper with it, for a moment. */
    public void hearBell(@Nullable ServerPlayer ringer) {
        PoiseService.forceStagger(this, ringer, DenRules.BELL_STAGGER_TICKS);
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.VEX_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WOOL_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.VEX_DEATH; }
    @Override public float getVoicePitch() { return 0.5F; }
}
