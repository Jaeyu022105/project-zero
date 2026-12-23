package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenEntities;
import com.projectzero.den.DenRules;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Ghorrum, the Buried Heart (B to S rank, the Swallowed Deep). It never moves: two arteries sweep everything near it,
 * bile rains on those who stay away, and every beat runs out along the floor as a ring that has to be jumped. From half
 * health the beats come in pairs.
 */
public class GhorrumEntity extends DenBossEntity {
    public static final String MOB_KEY = "ghorrum";
    /** One heartbeat on its way out: how far it has come, and whom it has already thrown. */
    private static final class Beat {
        double r = 2;
        int wait;
        final List<Entity> hit = new ArrayList<>();

        Beat(int wait) { this.wait = wait; }
    }

    private final List<Beat> beats = new ArrayList<>();

    public GhorrumEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 260, BossEvent.BossBarColor.RED);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(DenRules.GHORRUM_HEALTH, DenRules.GHORRUM_ATTACK, 0, DenRules.GHORRUM_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.0, 6.0, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "artery_lash" -> "sweep";
            case "artery_crush" -> "slam";
            case "heartbeat" -> "quake";
            case "bile_volley" -> "spit";
            default -> "call";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return !attack.id().equals("white_tide") || helperCount() < 3;
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (phase != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        switch (id) {
            case "heartbeat" -> {
                beats.add(new Beat(0));
                if (bossPhase() >= 2) beats.add(new Beat(14));
                sl.playSound(null, blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 4F, 0.5F);
            }
            case "bile_volley" -> volley(DenGlobEntity.Kind.ACID, position().add(0, 5.6, 0), bossPhase() >= 2 ? 5 : 3, 12, 0.7, 1.35F);
            case "white_tide" -> {
                for (int i = 0; i < 3; i++) {
                    double a = i * Math.PI * 2 / 3 + random.nextDouble();
                    callHelper(sl, DenEntities.PALECELL.get(), position().add(Math.cos(a) * 6, 0, Math.sin(a) * 6));
                }
            }
            case "vein_burst" -> {
                if (t == null) return;
                // A vein swells under the floor from the heart to its target and past it.
                Vec3 d = t.position().subtract(position()).multiply(1, 0, 1);
                double far = Math.min(30, d.length() + 6);
                Vec3 dir = d.lengthSqr() < 0.01 ? facing() : d.normalize();
                for (int arm = -1; arm <= 1; arm++) for (double r = 5; r <= far; r += 2.6) {
                    mark(position().add(dir.yRot(arm * 0.5F).scale(r)), 1.5, 14 + (int) r, 0.9, ParticleTypes.CRIMSON_SPORE, null, null);
                }
            }
            default -> { }
        }
    }

    @Override
    protected void fightTick(ServerLevel level) {
        for (var it = beats.iterator(); it.hasNext(); ) {
            Beat b = it.next();
            if (b.wait-- > 0) continue;
            b.r += DenRules.BEAT_SPEED;
            if (b.r > DenRules.BEAT_RANGE) { it.remove(); continue; }
            int n = (int) (b.r * 5);
            for (int i = 0; i < n; i++) {
                double a = i * Math.PI * 2 / n;
                level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, getX() + Math.cos(a) * b.r, getY() + 0.15, getZ() + Math.sin(a) * b.r, 0, 0, 0.12, 0, 0.3);
            }
            for (LivingEntity e : foes(position(), b.r + 0.6, 3)) {
                double r = Math.hypot(e.getX() - getX(), e.getZ() - getZ());
                if (Math.abs(r - b.r) > 0.8 || !e.onGround() || b.hit.contains(e)) continue;
                b.hit.add(e);
                if (!e.hurt(damageSources().mobAttack(this), attackPower(0.9))) continue;
                e.setDeltaMovement(e.getDeltaMovement().add(0, 0.55, 0));
                e.hurtMarked = true;
            }
        }
    }

    @Override
    public void resetFight() {
        super.resetFight();
        beats.clear();
    }

    // Rooted: it turns, it never walks, and nothing moves it.
    @Override public boolean isPushable() { return false; }
    @Override public void push(double x, double y, double z) {}
    @Override public void knockback(double strength, double x, double z) {}
    @Override protected SoundEvent roar() { return SoundEvents.WARDEN_ROAR; }
    @Override public String debugLabel() { return "Ghorrum"; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.WARDEN_HEARTBEAT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SLIME_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WARDEN_DEATH; }
    @Override public float getVoicePitch() { return 0.5F; }
}
