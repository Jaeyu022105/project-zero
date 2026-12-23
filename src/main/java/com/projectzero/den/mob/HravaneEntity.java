package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenEntities;
import com.projectzero.den.DenRules;
import com.projectzero.den.HoarCold;
import com.projectzero.den.block.ThawBrazierBlock;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
 * Hravane, the First Frost (B and A rank, the Hoarfrost Hold). The oldest tree of the wood, crowned with antlers. Fights
 * with a branch and with winter itself; from half health the storm comes in and blows out every fire in the hall, so the
 * hunters have to choose between the boss and the brazier.
 */
public class HravaneEntity extends DenBossEntity {
    public static final String MOB_KEY = "hravane";

    public HravaneEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 320, BossEvent.BossBarColor.BLUE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(DenRules.HRAVANE_HEALTH, DenRules.HRAVANE_ATTACK, DenRules.HRAVANE_SPEED, DenRules.HRAVANE_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.05, 4.6, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "branch_sweep" -> "sweep";
            case "branch_thrust" -> "thrust";
            case "glacier_line", "permafrost" -> "slam";
            case "white_step" -> "dash";
            case "call_the_hunt" -> "call";
            case "hanging_winter", "whiteout" -> "invoke";
            default -> "cast";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return attack.id().equals("hanging_winter") ? !shooting() : !attack.id().equals("call_the_hunt") || helperCount() < 2;
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (t == null || !(level() instanceof ServerLevel sl)) return;
        if (id.equals("white_step") && phase == EnemyAttackPhase.SIGNAL) stepThroughSnow(sl, t);
        if (phase != EnemyAttackPhase.STRIKE) return;
        switch (id) {
            case "frost_lances" -> volley(DenGlobEntity.Kind.FROST, getEyePosition().add(facing().scale(1.6)), bossPhase() >= 2 ? 7 : 5, 9, 0.75, 1.5F);
            case "glacier_line" -> {
                Vec3 along = flatTo(t);
                for (int l = bossPhase() >= 2 ? -1 : 0; l <= (bossPhase() >= 2 ? 1 : 0); l++) for (int i = 1; i <= 10; i++) {
                    mark(position().add(along.yRot(l * 0.42F).scale(1.5 + i * 2.1)), 1.6, 8 + i * 2, 1.1, ParticleTypes.SNOWFLAKE, this::freeze, this::spikes);
                }
            }
            case "permafrost" -> {
                // Safe at arm's length and far away; the ring between them is the trap, and it widens.
                for (int ring = 0; ring < 3; ring++) for (int i = 0; i < 9 + ring * 4; i++) {
                    double a = i * Math.PI * 2 / (9 + ring * 4), r = 4.2 + ring * 3.2;
                    mark(position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.7, 16 + ring * 12, 1.2, ParticleTypes.SNOWFLAKE, this::freeze, ring == 1 ? this::spikes : null);
                }
            }
            case "call_the_hunt" -> {
                for (int i = 0; i < (bossPhase() >= 2 ? 3 : 2); i++) {
                    double a = i * Math.PI * 2 / 3 + random.nextDouble();
                    callHelper(sl, i == 1 ? DenEntities.HOARKIN_BLADE.get() : DenEntities.HOARKIN_ARCHER.get(), position().add(Math.cos(a) * 7, 0, Math.sin(a) * 7));
                }
            }
            case "hanging_winter" -> {
                // Icicles come down in a spiral that closes on whoever stands still in the middle of it.
                int n = bossPhase() >= 2 ? 30 : 20;
                for (int i = 0; i < n; i++) {
                    double a = i * 2.4, r = 9.5 * (1 - i / (double) n) + 0.6;
                    shot(i * 4, a, t.position().add(Math.cos(a) * r, 0, Math.sin(a) * r), GlyphShardEntity.Kind.ICICLE, 30 + (n - i) * 2);
                }
            }
            case "whiteout" -> whiteout(sl);
            default -> { }
        }
    }

    private void freeze(LivingEntity e) {
        HoarCold.chill(e, DenRules.FROST_ARROW_COLD);
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
    }

    private void spikes(Vec3 at) {
        if (level() instanceof ServerLevel sl) for (int i = 0; i < 7; i++) sl.sendParticles(ParticleTypes.CLOUD, at.x, at.y + i * 0.35, at.z, 2, 0.25, 0.05, 0.25, 0.01);
    }

    /** Is snow, then stands on the far side of his prey. */
    private void stepThroughSnow(ServerLevel level, LivingEntity t) {
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 2.2, getZ(), 120, 0.9, 2, 0.9, 0.08);
        Vec3 to = t.position().add(flatTo(t).scale(3.4));
        if (!randomTeleport(to.x, to.y, to.z, false)) return;
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 2.2, getZ(), 120, 0.9, 2, 0.9, 0.08);
        playSound(SoundEvents.PLAYER_HURT_FREEZE, 1.8F, 0.5F);
        lookAt(t, 360, 90);
        yBodyRot = yHeadRot = getYRot();
    }

    /** The storm: every fire goes out, and everybody in the hall is a good deal colder. */
    private void whiteout(ServerLevel level) {
        HoarCold.braziers(level, arenaMiddle(), 30, 4, (at, s) -> { if (s.getValue(ThawBrazierBlock.LIT)) ThawBrazierBlock.putOut(level, at, s); });
        for (LivingEntity e : foes(position(), 34, 12)) {
            HoarCold.chill(e, DenRules.FROST_ARROW_COLD);
            Vec3 away = e.position().subtract(position()).multiply(1, 0, 1).normalize();
            e.push(away.x * 0.9, 0.25, away.z * 0.9);
            e.hurtMarked = true;
        }
        level.playSound(null, blockPosition(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.HOSTILE, 3F, 0.5F);
        for (int i = 0; i < 160; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1 + random.nextDouble() * 3, getZ(), 0, Math.cos(a), 0.05, Math.sin(a), 0.9);
        }
    }

    @Override protected void onPhaseTwo(ServerLevel level) { whiteout(level); }

    @Override
    protected void fightTick(ServerLevel level) {
        if (tickCount % 4 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + getBbHeight(), getZ(), bossPhase() >= 2 ? 4 : 1, 0.8, 0.4, 0.8, 0.01);
    }

    private Vec3 flatTo(LivingEntity t) {
        Vec3 d = t.position().subtract(position()).multiply(1, 0, 1);
        return d.lengthSqr() < 0.01 ? facing() : d.normalize();
    }

    @Override public void onAttackHit(EnemyAttack attack, LivingEntity target) { HoarCold.chill(target, DenRules.FROST_KNIFE_COLD); }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected SoundEvent roar() { return SoundEvents.BREEZE_DEATH; }
    @Override public String debugLabel() { return "Hravane"; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.BREEZE_IDLE_GROUND; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WOOD_BREAK; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.BREEZE_DEATH; }
    @Override public float getVoicePitch() { return 0.5F; }
}
