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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Halvorn, the Last Conductor (E to C rank, the Lost Line). He still keeps the timetable: he blows his whistle, and a
 * ghost train runs through wherever you happen to stand; he closes the doors, and two walls of them come together. From
 * half health both tracks are running.
 */
public class HalvornEntity extends DenBossEntity {
    public static final String MOB_KEY = "halvorn";

    public HalvornEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 160, BossEvent.BossBarColor.YELLOW);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(DenRules.HALVORN_HEALTH, DenRules.HALVORN_ATTACK, DenRules.HALVORN_SPEED, DenRules.HALVORN_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.05, 3.6, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "punch_snap" -> "thrust";
            case "punch_drag", "lamp_swing" -> "sweep";
            case "rush_hour", "stand_clear" -> "call";
            default -> "cast";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return !attack.id().equals("rush_hour") || helperCount() < 3;
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (phase != EnemyAttackPhase.STRIKE || t == null || !(level() instanceof ServerLevel sl)) return;
        switch (id) {
            case "stand_clear" -> {
                Vec3 along = flatTo(t).yRot(Mth.HALF_PI + (random.nextFloat() - 0.5F) * 0.8F);
                train(sl, t.position(), along, 26);
                if (bossPhase() >= 2) train(sl, t.position().add(along.scale(2)), along.yRot(Mth.HALF_PI), 40);
            }
            case "closing_doors" -> {
                // Two rows close in on the target from both sides; the ends of the rows stay open.
                Vec3 along = flatTo(t), side = along.yRot(Mth.HALF_PI);
                for (int row = 3; row >= 1; row--) for (int s = -1; s <= 1; s += 2) for (int i = -2; i <= 2; i++) {
                    mark(t.position().add(side.scale(s * (row * 2.5 - 1.2))).add(along.scale(i * 2.5)), 1.35, 12 + (3 - row) * 10, 1.0, ParticleTypes.SOUL_FIRE_FLAME, null, null);
                }
            }
            case "rush_hour" -> {
                for (int i = 0; i < (bossPhase() >= 2 ? 4 : 3); i++) {
                    double a = i * Math.PI / 2 + random.nextDouble();
                    callHelper(sl, DenEntities.STRAPLING.get(), position().add(Math.cos(a) * 4.5, 0, Math.sin(a) * 4.5));
                }
            }
            default -> { }
        }
    }

    /** Waves a train through {@code at}. */
    private void train(ServerLevel level, Vec3 at, Vec3 along, int wait) {
        double half = 18;
        level.addFreshEntity(GhostTrainEntity.called(this, new Vec3(at.x, getY(), at.z).subtract(along.scale(half)), along, half * 2, wait, attackPower(1.4)));
    }

    private Vec3 flatTo(LivingEntity t) {
        Vec3 d = t.position().subtract(position()).multiply(1, 0, 1);
        return d.lengthSqr() < 0.01 ? facing() : d.normalize();
    }

    @Override protected SoundEvent roar() { return SoundEvents.BELL_RESONATE; }
    @Override public String debugLabel() { return "Halvorn"; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.VINDICATOR_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.CHAIN_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.VINDICATOR_DEATH; }
    @Override public float getVoicePitch() { return 0.55F; }
}
