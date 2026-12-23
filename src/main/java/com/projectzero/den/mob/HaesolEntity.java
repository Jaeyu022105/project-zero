package com.projectzero.den.mob;

import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.CalledNames;
import com.projectzero.den.DenEntities;
import com.projectzero.den.DenRules;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import org.jetbrains.annotations.Nullable;

/**
 * Haesol, Keeper of the Ledger (B and A rank, the Ledger Court). The judge reads every name in the room aloud, and
 * the third reading is the sentence; a bell rung in the middle of it makes Haesol lose the page. From half health ten
 * courts sit at once, first the odd ones, then the even.
 */
public class HaesolEntity extends DenBossEntity {
    public static final String MOB_KEY = "haesol";

    public HaesolEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 300, BossEvent.BossBarColor.RED);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(DenRules.HAESOL_HEALTH, DenRules.HAESOL_ATTACK, DenRules.HAESOL_SPEED, DenRules.HAESOL_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.0, 4.4, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "nailed_decree" -> "invoke";
            case "brush_sweep" -> "sweep";
            case "brush_stroke", "red_seal" -> "slam";
            case "summon_bailiffs", "ten_courts" -> "call";
            case "ink_line" -> "draw";
            default -> "cast";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return attack.id().equals("nailed_decree") ? !shooting() : !attack.id().equals("summon_bailiffs") || helperCount() < 2;
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (phase != EnemyAttackPhase.STRIKE || t == null || !(level() instanceof ServerLevel sl)) return;
        switch (id) {
            case "read_the_page" -> { for (LivingEntity e : foes(position(), 32, 10)) CalledNames.call(this, e); }
            case "red_seal" -> {
                for (int i = 0; i < (bossPhase() >= 2 ? 4 : 1); i++) {
                    double a = random.nextDouble() * Math.PI * 2, r = i == 0 ? 0 : 4.5;
                    mark(t.position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 2.4, 18 + i * 5, 1.4, ParticleTypes.CRIMSON_SPORE,
                            e -> e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0)), null);
                }
            }
            case "ink_line" -> {
                Vec3 along = flatTo(t);
                for (int l = 0; l < (bossPhase() >= 2 ? 2 : 1); l++) for (int i = 1; i <= 10; i++) {
                    // One long stroke, bent the way a brush bends it.
                    Vec3 d = along.yRot((l == 0 ? 1 : -1) * 0.35F * Mth.sin(i * 0.6F));
                    mark(position().add(d.scale(1.5 + i * 2.2)), 1.5, 9 + i * 2 + l * 14, 1.0, ParticleTypes.SQUID_INK,
                            e -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1)), null);
                }
            }
            case "summon_bailiffs" -> {
                for (int i = 0; i < (bossPhase() >= 2 ? 3 : 2); i++) {
                    double a = i * Math.PI * 2 / 3 + random.nextDouble();
                    callHelper(sl, i == 0 ? DenEntities.NAMEBEARER.get() : DenEntities.CUDGELKIN.get(), position().add(Math.cos(a) * 5, 0, Math.sin(a) * 5));
                }
            }
            case "ten_courts" -> {
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI / 5;
                    int when = i % 2 == 0 ? 26 : 50;
                    for (int ring = 0; ring < 3; ring++) mark(position().add(Math.cos(a) * (4 + ring * 4.5), 0, Math.sin(a) * (4 + ring * 4.5)), 1.4 + ring * 1.1, when, 1.2, ParticleTypes.SOUL_FIRE_FLAME, null, null);
                }
            }
            case "nailed_decree" -> nailedDecree(t);
            default -> { }
        }
    }

    /** Nails come down the way a page is written: column by column, right to left. A finished column is safe ground. */
    private void nailedDecree(LivingEntity t) {
        Vec3 along = flatTo(t), side = along.yRot(-Mth.HALF_PI);
        int columns = bossPhase() >= 2 ? 7 : 5;
        for (int c = 0; c < columns; c++) for (int row = 0; row < 5; row++) {
            Vec3 at = t.position().add(side.scale(((columns - 1) * 0.5 - c) * 2.8)).add(along.scale((2 - row) * 2.4));
            shot(c * 15 + row * 3, Mth.atan2(side.z, side.x) + (c % 2) * Math.PI + (row - 2) * 0.3 + c * 0.1, at, GlyphShardEntity.Kind.NAIL, 110);
        }
    }

    /** Rung while the page is being read, a bell breaks the reading off; at any other time it only puts it back. */
    public void hearBell(@Nullable ServerPlayer ringer) {
        var reading = attackController.currentAttack();
        if (reading != null && reading.id().equals("read_the_page") && attackController.phase() != EnemyAttackPhase.RECOVER) {
            PoiseService.forceStagger(this, ringer, DenRules.BELL_STAGGER_TICKS);
        } else attackController.putCooldown("read_the_page", DenRules.BELL_PAUSE);
    }

    private Vec3 flatTo(LivingEntity t) {
        Vec3 d = t.position().subtract(position()).multiply(1, 0, 1);
        return d.lengthSqr() < 0.01 ? facing() : d.normalize();
    }

    @Override protected SoundEvent roar() { return SoundEvents.EVOKER_PREPARE_SUMMON; }
    @Override public String debugLabel() { return "Haesol"; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.EVOKER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WOOL_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.EVOKER_DEATH; }
    @Override public float getVoicePitch() { return 0.55F; }
}
