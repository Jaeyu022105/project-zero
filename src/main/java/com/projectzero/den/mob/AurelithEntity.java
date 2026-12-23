package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenEntities;
import com.projectzero.den.DenRules;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Aurelith, the Fallen Star (A and S rank, the Watching Stage). The one performer the watchers never tired of. Stars fall
 * where people stand, constellations are drawn across the floor point by point before they burn, and from half health the
 * finale rolls out over the whole stage in rings.
 */
public class AurelithEntity extends DenBossEntity {
    public static final String MOB_KEY = "aurelith";
    /** Stars still to fall in the running act. */
    private int stars;

    public AurelithEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 420, BossEvent.BossBarColor.PURPLE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(DenRules.AURELITH_HEALTH, DenRules.AURELITH_ATTACK, DenRules.AURELITH_SPEED, DenRules.AURELITH_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.1, 4.6, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "balcony_stars" -> "invoke";
            case "crown_lance" -> "thrust";
            case "wing_shear" -> "sweep";
            case "falling_stars", "borrowed_cast", "curtain_nova" -> "call";
            case "draw_constellation" -> "draw";
            default -> "cast";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return attack.id().equals("balcony_stars") ? !shooting() : !attack.id().equals("borrowed_cast") || helperCount() < 2;
    }

    @Override
    protected void fightTick(ServerLevel level) {
        if (stars <= 0 || tickCount % 5 != 0) return;
        stars--;
        List<LivingEntity> near = foes(position(), 34, 10);
        if (near.isEmpty()) return;
        LivingEntity t = near.get(random.nextInt(near.size()));
        double a = random.nextDouble() * Math.PI * 2, r = stars % 3 == 0 ? 0 : 2 + random.nextDouble() * 4;
        mark(t.position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.7, 20, 1.0, ParticleTypes.END_ROD, null, at -> {
            for (int i = 0; i < 20; i++) level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + i * 0.6, at.z, 1, 0.05, 0, 0.05, 0.01);
        });
    }

    @Override
    public void resetFight() {
        super.resetFight();
        stars = 0;
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (phase != EnemyAttackPhase.STRIKE || t == null || !(level() instanceof ServerLevel sl)) return;
        switch (id) {
            case "comet_fan" -> volley(DenGlobEntity.Kind.STAR, position().add(0, 3.6, 0), bossPhase() >= 2 ? 7 : 5, 10, 0.8, 1.5F);
            case "falling_stars" -> stars = bossPhase() >= 2 ? 14 : 9;
            case "draw_constellation" -> constellation(t);
            case "borrowed_cast" -> {
                for (int i = 0; i < (bossPhase() >= 2 ? 3 : 2); i++) {
                    double a = i * Math.PI * 2 / 3 + random.nextDouble();
                    callHelper(sl, i == 2 ? DenEntities.VOIDHOUND.get() : DenEntities.STARHUSK.get(), position().add(Math.cos(a) * 5, 0, Math.sin(a) * 5));
                }
            }
            case "curtain_nova" -> {
                // Rings roll outwards; the ground a ring has passed is safe again.
                for (int ring = 0; ring < 5; ring++) {
                    double r = 2.5 + ring * 3.4;
                    int n = (int) Math.round(r * Math.PI * 2 / 3.6);
                    for (int i = 0; i < n; i++) {
                        double a = i * Math.PI * 2 / n + ring * 0.3;
                        mark(position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.75, 18 + ring * 13, 1.3, ParticleTypes.END_ROD, null, null);
                    }
                }
            }
            case "balcony_stars" -> balconyStars();
            default -> { }
        }
    }

    /** The circles light up one after another round the balcony. The stars fall in a spiral; every fourth goes for the hunter. */
    private void balconyStars() {
        int n = bossPhase() >= 2 ? 26 : 16;
        double turn = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < n; i++) {
            double a = turn + i * Math.PI / 8, r = 2.5 + (i % 8) * 1.5;
            shot(i * 4, a, i % 4 == 3 ? null : arenaMiddle().add(Math.cos(a + 0.9) * r, 0, Math.sin(a + 0.9) * r), GlyphShardEntity.Kind.STAR, 70);
        }
    }

    /** Six stars round the target, then the lines between them. The figure is never closed: there is a way out. */
    private void constellation(LivingEntity t) {
        Vec3 last = null;
        double turn = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 6; i++) {
            double a = turn + i * Math.PI * 0.72, r = 4 + random.nextDouble() * 3.5;
            Vec3 star = t.position().add(Math.cos(a) * r, 0, Math.sin(a) * r);
            mark(star, 1.5, 16 + i * 2, 0.8, ParticleTypes.END_ROD, null, null);
            if (last != null) {
                int n = (int) Math.ceil(last.distanceTo(star) / 2.1);
                for (int k = 1; k < n; k++) mark(last.lerp(star, k / (double) n), 1.15, 34 + i * 4, 1.2, ParticleTypes.ELECTRIC_SPARK, null, null);
            }
            last = star;
        }
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected SoundEvent roar() { return SoundEvents.BEACON_ACTIVATE; }
    @Override public String debugLabel() { return "Aurelith"; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.AMETHYST_BLOCK_RESONATE; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.AMETHYST_BLOCK_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.AMETHYST_CLUSTER_BREAK; }
    @Override public float getVoicePitch() { return 0.5F; }
}
