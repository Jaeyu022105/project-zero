package com.projectzero.gates.red.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.den.mob.DenGlobEntity;
import com.projectzero.gates.red.RedEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * The Last Keeper (the Quiet After, §29f): somebody went on lighting the lamp after there were no ships, then no sea,
 * and in the end the lamp was all that was left of them. It fights with a boat hook and the fog bell; its light goes
 * round as it always did, and in the second half it walks into the fog and comes out behind you.
 */
public class LastKeeperEntity extends DenBossEntity {
    public static final String MOB_KEY = "last_keeper";
    private int beam;
    private double beamAngle;
    private int beamWay = 1;

    public LastKeeperEntity(EntityType<? extends Monster> type, Level level) { super(type, level, MOB_KEY, 320, BossEvent.BossBarColor.WHITE); }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(RedMobRules.KEEPER_HEALTH, RedMobRules.KEEPER_ATTACK, RedMobRules.KEEPER_SPEED, RedMobRules.KEEPER_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.1, 4.6, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "hook_sweep" -> "sweep";
            case "hook_fall" -> "slam";
            case "hook_haul" -> "haul";
            case "toll" -> "call";
            case "turning_light" -> "invoke";
            case "into_the_fog" -> "dash";
            default -> "cast";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return switch (attack.id()) {
            case "call_shrikes" -> helperCount() < 2;
            case "turning_light" -> beam <= 0;
            default -> true;
        };
    }

    private Vec3 lamp() { return position().add(0, getBbHeight() * 0.86, 0); }

    @Override
    protected void fightTick(ServerLevel level) {
        if (beam <= 0) return;
        beam--;
        // The light goes round once and burns whoever it finds; crouch behind something, or run ahead of it.
        beamAngle += beamWay * (bossPhase() >= 2 ? 0.075 : 0.058);
        Vec3 l = lamp(), out = new Vec3(Math.cos(beamAngle), 0, Math.sin(beamAngle));
        for (int r = 1; r < 20; r += 2) level.sendParticles(ParticleTypes.END_ROD, l.x + out.x * r, l.y - r * r * 0.0095, l.z + out.z * r, 1, 0.04, 0.04, 0.04, 0.001);
        if (beam % 14 == 0) level.playSound(null, l.x, l.y, l.z, SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 2F, 1.7F);
        for (LivingEntity e : foes(position(), 20, 5)) {
            Vec3 d = e.position().subtract(position()).multiply(1, 0, 1);
            double far = d.length();
            if (far < 1.4 || d.scale(1 / far).dot(out) < Math.cos(Math.atan2(0.9 + e.getBbWidth() * 0.5, far)) || !hasLineOfSight(e)) continue;
            if (e.hurt(damageSources().mobAttack(this), attackPower(0.9))) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0));
        }
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (t == null || !(level() instanceof ServerLevel sl)) return;
        if (id.equals("into_the_fog") && phase == EnemyAttackPhase.SIGNAL) {
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 2, getZ(), 70, 1.0, 1.8, 1.0, 0.01);
            Vec3 behind = t.position().subtract(t.getLookAngle().multiply(1, 0, 1).normalize().scale(3.4));
            if (level().noCollision(this, getBoundingBox().move(behind.x - getX(), behind.y + 0.1 - getY(), behind.z - getZ()))) teleportTo(behind.x, behind.y + 0.1, behind.z);
            lookAt(t, 360F, 90F);
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 2, getZ(), 50, 1.0, 1.8, 1.0, 0.01);
            sl.playSound(null, getX(), getY() + 2, getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.4F, 0.6F);
        }
        if (phase != EnemyAttackPhase.STRIKE) return;
        switch (id) {
            case "toll" -> {
                sl.playSound(null, getX(), getY() + 2, getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 3F, 0.5F);
                // Each ring of the bell has one gap, and the gaps do not line up.
                for (int ring = 0; ring < (bossPhase() >= 2 ? 6 : 4); ring++) {
                    double r = 3 + ring * 3.2, gap = random.nextDouble() * Math.PI * 2;
                    int n = (int) Math.round(r * Math.PI * 2 / 3.2);
                    for (int i = 0; i < n; i++) {
                        double a = i * Math.PI * 2 / n;
                        if (Math.abs(Math.IEEEremainder(a - gap, Math.PI * 2)) * r < 2.6) continue;
                        mark(position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.6, 16 + ring * 12, 1.1, ParticleTypes.CLOUD, null, null);
                    }
                }
            }
            case "turning_light" -> {
                beam = 118;
                beamWay = random.nextBoolean() ? 1 : -1;
                Vec3 d = t.position().subtract(position());
                beamAngle = Math.atan2(d.z, d.x) - beamWay * 1.3;
            }
            case "lamp_flare" -> {
                Vec3 l = lamp();
                sl.sendParticles(ParticleTypes.FLASH, l.x, l.y, l.z, 1, 0, 0, 0, 0);
                volley(DenGlobEntity.Kind.STAR, l, bossPhase() >= 2 ? 7 : 5, 11, 0.75, 1.4F);
            }
            case "call_shrikes" -> {
                sl.playSound(null, getX(), getY() + 2, getZ(), SoundEvents.PARROT_IMITATE_PHANTOM, SoundSource.HOSTILE, 2F, 0.6F);
                for (int i = 0; i < 3; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    var m = callHelper(sl, RedEntities.WIRE_SHRIKE.get(), position().add(Math.cos(a) * 6, 0, Math.sin(a) * 6));
                    if (m != null) m.setDeltaMovement(0, 0.7, 0);
                }
            }
            default -> { }
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (!attack.id().equals("hook_haul")) return;
        Vec3 in = position().subtract(target.position()).multiply(1, 0, 1).normalize();
        target.setDeltaMovement(in.x * 1.2, 0.35, in.z * 1.2);
        target.hurtMarked = true;
    }

    /** The fog comes in from a sea that is not there. */
    @Override
    protected void onPhaseTwo(ServerLevel level) {
        puff(ParticleTypes.CAMPFIRE_COSY_SMOKE, 120, 6);
        for (ServerPlayer p : fighters(level)) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, false, false));
    }

    @Override
    public void resetFight() {
        super.resetFight();
        beam = 0;
    }

    @Override protected SoundEvent roar() { return SoundEvents.BELL_RESONATE; }
    @Override public String debugLabel() { return "Last Keeper"; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.LANTERN_HIT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.GLASS_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.GLASS_BREAK; }
    @Override public float getVoicePitch() { return 0.5F; }
}
