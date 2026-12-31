package com.projectzero.reach.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.reach.ReachRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The walkers of the hidden realms (§16h). Above: the Plumb Warden, whose line finds whoever does not stand straight, and the
 * Vigil Lion, which lets nobody turn their back. Below: the Ashlistener, blind, which only knows who can be heard, and the
 * Chainhaul, which brings people to itself.
 */
public class ReachBeastEntity extends WaveHostile {
    private Vec3 line = Vec3.ZERO;

    public ReachBeastEntity(EntityType<? extends Monster> type, Level level, String key, int xp) {
        super(type, level, key, xp);
    }

    @Override
    protected void registerGoals() {
        // The key is not set yet while the goals are made, so what differs is asked later.
        standardGoals(1.15, 2.4, true);
    }

    @Override
    protected boolean wantsToHunt(LivingEntity e) {
        return !(e instanceof Player p) || !enemyMobKey().equals("ashlistener") || ReachRules.heard(p, distanceTo(p));
    }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "plumb_swing", "maul" -> "claw";
            case "plumb_drop", "hook_smash" -> "slam";
            case "straighten" -> "invoke";
            case "pounce" -> "pounce";
            case "verdict_roar" -> "call";
            case "rush_bite" -> "dash";
            case "hook_cast" -> "haul";
            case "shoulder" -> "shove";
            default -> "bite";
        };
    }

    @Override
    protected void waveServerTick() {
        if (!enemyMobKey().equals("ashlistener")) return;
        // It loses who stands still and quiet for a while.
        if (tickCount % 20 == 0 && getTarget() instanceof Player p && attackController.isIdle() && !ReachRules.heard(p, distanceTo(p)) && random.nextInt(4) == 0) {
            setTarget(null);
            playAction(ACT_SNIFF, 50);
        }
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (!(level() instanceof ServerLevel sl)) return;
        if (id.equals("hook_cast") && phase == EnemyAttackPhase.SIGNAL && t != null) {
            line = t.position().add(0, t.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
            ReachRules.trail(sl, position().add(0, 1.6, 0), line, 4, ParticleTypes.CRIT);
        }
        if (phase != EnemyAttackPhase.STRIKE) return;
        switch (id) {
            case "plumb_drop" -> ReachRules.burst(this, position().add(look().scale(2.6)), 2.6, 0.5F, ParticleTypes.END_ROD);
            case "straighten" -> {
                // Whoever it looks at stands straight for a moment, whether they like it or not.
                if (t != null && distanceTo(t) < 16 && hasLineOfSight(t)) {
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2));
                    sl.sendParticles(ParticleTypes.END_ROD, t.getX(), t.getY() + 3, t.getZ(), 24, 0.05, 1.4, 0.05, 0.01);
                    sl.playSound(null, t.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 0.8F, 1.7F);
                }
            }
            case "verdict_roar" -> {
                for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(blockPosition()).inflate(14, 6, 14), e -> e instanceof Player && !DenBossEntity.sameSide(this, e))) {
                    boolean faces = e.getLookAngle().dot(position().subtract(e.position()).normalize()) > 0;
                    e.addEffect(new MobEffectInstance(faces ? MobEffects.WEAKNESS : MobEffects.MOVEMENT_SLOWDOWN, 60, faces ? 0 : 3));
                }
                sl.sendParticles(ParticleTypes.SONIC_BOOM, getX() + look().x * 2, getY() + 1.6, getZ() + look().z * 2, 1, 0, 0, 0, 0);
            }
            case "hook_cast" -> {
                Vec3 from = position().add(0, 1.6, 0);
                ReachRules.trail(sl, from, line, 13, ParticleTypes.ENCHANTED_HIT);
                ReachRules.hook(this, from, line, 13, 1.1, (float) getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 0.4F, 2.0);
            }
            case "hook_smash" -> ReachRules.burst(this, position().add(look().scale(2.4)), 2.8, 0.4F, ParticleTypes.LAVA);
            default -> { }
        }
    }

    private Vec3 look() {
        float r = getYRot() * net.minecraft.util.Mth.DEG_TO_RAD;
        return new Vec3(-net.minecraft.util.Mth.sin(r), 0, net.minecraft.util.Mth.cos(r));
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (enemyMobKey().equals("chainhaul")) target.igniteForSeconds(2);
    }

    @Override public boolean removeWhenFarAway(double d) { return d > 110 * 110; }

    private boolean stone() { return enemyMobKey().equals("plumb_warden"); }

    @Override
    protected SoundEvent getAmbientSound() {
        return switch (enemyMobKey()) {
            case "plumb_warden" -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case "vigil_lion" -> SoundEvents.RAVAGER_AMBIENT;
            case "ashlistener" -> SoundEvents.WOLF_PANT;
            default -> SoundEvents.PIGLIN_BRUTE_AMBIENT;
        };
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return stone() ? SoundEvents.IRON_GOLEM_HURT : enemyMobKey().equals("vigil_lion") ? SoundEvents.RAVAGER_HURT : enemyMobKey().equals("ashlistener") ? SoundEvents.WOLF_HURT : SoundEvents.PIGLIN_BRUTE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return stone() ? SoundEvents.IRON_GOLEM_DEATH : enemyMobKey().equals("vigil_lion") ? SoundEvents.RAVAGER_DEATH : enemyMobKey().equals("ashlistener") ? SoundEvents.WOLF_DEATH : SoundEvents.PIGLIN_BRUTE_DEATH;
    }

    @Override public float getVoicePitch() { return enemyMobKey().equals("ashlistener") ? 0.6F : enemyMobKey().equals("vigil_lion") ? 1.3F : 0.8F; }
}
