package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenEntities;
import com.projectzero.den.DenRules;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Corvelle, the Maestra (D and C rank, the Last Playhouse). Long wooden fingers that rake in twos, a string that
 * snatches whoever stands still, a spotlight that follows its star across the stage, and a cast she never stops
 * hiring. From half health she wears her other face and brings the curtain down row by row.
 */
public class CorvelleEntity extends DenBossEntity {
    public static final String MOB_KEY = "corvelle";
    /** Spotlights still to come down in the running act. */
    private int spots;

    public CorvelleEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 180, BossEvent.BossBarColor.RED);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(DenRules.CORVELLE_HEALTH, DenRules.CORVELLE_ATTACK, DenRules.CORVELLE_SPEED, DenRules.CORVELLE_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.1, 3.8, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "needlework" -> "invoke";
            case "finger_rake", "finger_rake_back" -> "claw";
            case "enter_the_cast", "curtain_fall" -> "call";
            default -> "cast";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return attack.id().equals("needlework") ? !shooting() : !attack.id().equals("enter_the_cast") || helperCount() < 3;
    }

    @Override
    protected void fightTick(ServerLevel level) {
        if (spots > 0 && tickCount % 11 == 0) {
            spots--;
            LivingEntity t = getTarget();
            if (t != null) mark(t.position(), 1.8, 17, 0.9, ParticleTypes.END_ROD, null, null);
        }
    }

    @Override
    public void resetFight() {
        super.resetFight();
        spots = 0;
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (phase != EnemyAttackPhase.STRIKE || t == null || !(level() instanceof ServerLevel sl)) return;
        switch (id) {
            case "string_pull" -> {
                Vec3 hand = position().add(0, 3, 0);
                mark(t.position(), 1.7, 13, 0.5, ParticleTypes.END_ROD, this::snatch, at -> {
                    for (int i = 0; i < 24; i++) {
                        Vec3 p = hand.lerp(at.add(0, 1, 0), i / 24.0);
                        sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                    }
                });
            }
            case "spotlight" -> spots = bossPhase() >= 2 ? 7 : 4;
            case "enter_the_cast" -> {
                for (int i = 0; i < 3; i++) {
                    double a = i * Math.PI * 2 / 3 + random.nextDouble();
                    callHelper(sl, i == 2 && bossPhase() >= 2 ? DenEntities.UNDERSTUDY.get() : DenEntities.STRINGLING.get(), position().add(Math.cos(a) * 4.5, 0, Math.sin(a) * 4.5));
                }
            }
            case "curtain_fall" -> {
                // Rows from her to the far seats, each with one gap to stand in.
                Vec3 along = t.position().subtract(position()).multiply(1, 0, 1).normalize(), side = along.yRot(Mth.HALF_PI);
                for (int row = 0; row < 7; row++) {
                    int gap = random.nextInt(7) - 3;
                    for (int i = -4; i <= 4; i++) if (i != gap) mark(position().add(along.scale(3 + row * 3.2)).add(side.scale(i * 2.9)), 1.45,
                            20 + row * 9, 1.0, ParticleTypes.CRIMSON_SPORE, null, null);
                }
            }
            case "needlework" -> needlework(t);
            default -> { }
        }
    }

    /** Stitches: needles come for the hunter from the left, the right, the left. When the seam is done she pulls all of them back to her. */
    private void needlework(LivingEntity t) {
        double front = Mth.atan2(t.getZ() - getZ(), t.getX() - getX());
        int n = bossPhase() >= 2 ? 14 : 9;
        for (int i = 0; i < n; i++) {
            shot(i * 8, front + (i % 2 == 0 ? 1 : -1) * (1.1 + (i / 2) * 0.16), null, GlyphShardEntity.Kind.NEEDLE, 30 + (n - i) * 8);
        }
    }

    private void snatch(LivingEntity e) {
        Vec3 d = position().subtract(e.position());
        double flat = Math.max(0.5, Math.hypot(d.x, d.z)), pull = Math.min(2.0, flat * 0.16);
        e.setDeltaMovement(d.x / flat * pull, 0.35, d.z / flat * pull);
        e.hurtMarked = true;
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected SoundEvent roar() { return SoundEvents.WITCH_CELEBRATE; }
    @Override public String debugLabel() { return "Corvelle"; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.WITCH_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WOOD_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WITCH_DEATH; }
    @Override public float getVoicePitch() { return 0.75F; }
}
