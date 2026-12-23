package com.projectzero.den.mob;

import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenBlocks;
import com.projectzero.den.DenEntities;
import com.projectzero.den.DenRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * Veyrax, the Heir of the Nest (A and S rank): hatches when {@link OssaraEntity} falls. The opposite of his mother:
 * upright, quick, four blades and wings. He crosses the arena in one lunge, chains three cuts, and in his second
 * half leaps out of reach to come down on a marked spot. Hurt, he screams workers out of the walls and eats one to heal;
 * kill the worker before it reaches him and he chokes on nothing.
 */
public class VeyraxEntity extends DenBossEntity {
    public static final String MOB_KEY = "veyrax";

    public VeyraxEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 420, BossEvent.BossBarColor.WHITE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(DenRules.VEYRAX_HEALTH, DenRules.VEYRAX_ATTACK, DenRules.VEYRAX_SPEED, DenRules.VEYRAX_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.15, 2.6, true); }

    /** He unfolds from the egg before he fights. */
    public void awaken() {
        attackController.startTransition(DenRules.TRANSITION_TICKS);
        playAction(ACT_SPECIAL, DenRules.TRANSITION_TICKS);
    }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "cross_cut" -> "slam";
            case "blade_lunge", "sky_fall" -> "pounce";
            case "tail_pierce" -> "sting";
            case "wing_burst", "royal_screech" -> "call";
            case "devour" -> "bite";
            default -> "claw";
        };
    }

    /** The worker that is on its way to be eaten. */
    private @Nullable Mob meal;

    private @Nullable Mob nearestWorker() {
        return level().getEntitiesOfClass(AmberjawEntity.class, getBoundingBox().inflate(DenRules.DEVOUR_RANGE, 6, DenRules.DEVOUR_RANGE),
                a -> a.isAlive() && a.getType() == DenEntities.AMBERJAW_WORKER.get()).stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return switch (attack.id()) {
            case "devour" -> !isShade() && getHealth() < getMaxHealth() * DenRules.DEVOUR_BELOW && nearestWorker() != null;
            case "royal_screech" -> isShade() || getHealth() < getMaxHealth() * 0.85 && helperCount() < 3;
            default -> true;
        };
    }

    @Override
    protected void fightTick(ServerLevel level) {
        if (meal == null) return;
        EnemyAttack a = attackController.currentAttack();
        if (a == null || !a.id().equals("devour")) { meal = null; return; }
        if (attackController.phase() != EnemyAttackPhase.WINDUP && attackController.phase() != EnemyAttackPhase.SIGNAL) return;
        if (!meal.isAlive()) {
            meal = null;
            PoiseService.forceStagger(this, null, DenRules.DEVOUR_LOST_STAGGER);
            return;
        }
        meal.getNavigation().moveTo(this, 1.7);
        Vec3 from = meal.getEyePosition(), to = getEyePosition();
        if (tickCount % 2 == 0) for (int i = 0; i < 8; i++) {
            Vec3 at = from.lerp(to, i / 8.0);
            level.sendParticles(ParticleTypes.WAX_ON, at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0);
        }
    }

    private void eat(ServerLevel level) {
        if (meal == null || !meal.isAlive() || meal.distanceTo(this) > DenRules.DEVOUR_REACH) return;
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(DenBlocks.AMBERJAW_PLATE.get())), meal.getX(), meal.getY() + 0.7, meal.getZ(), 40, 0.4, 0.4, 0.4, 0.15);
        level.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight(), getZ(), 8, 0.6, 0.3, 0.6, 0);
        meal.discard();
        meal = null;
        heal(getMaxHealth() * DenRules.DEVOUR_HEAL);
        playSound(SoundEvents.PLAYER_BURP, 1.6F, 0.4F);
    }

    /** Heard in every tunnel of the nest: workers come running, and hunters lose their grip for a moment. */
    private void screech(ServerLevel level) {
        for (int i = 0; i < 3; i++) level.sendParticles(ParticleTypes.SONIC_BOOM, getX(), getEyeY(), getZ(), 1, 0.4 * i, 0.3, 0.4 * i, 0);
        for (LivingEntity e : foes(position(), 14, 6)) {
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
        }
        for (int i = 0; i < DenRules.SCREECH_WORKERS; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            callHelper(level, DenEntities.AMBERJAW_WORKER.get(), position().add(Math.cos(a) * 10, 0, Math.sin(a) * 10));
        }
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (id.equals("devour") && phase == EnemyAttackPhase.WINDUP) meal = nearestWorker();
        if (level() instanceof ServerLevel sl && phase == EnemyAttackPhase.STRIKE) {
            if (id.equals("devour")) eat(sl);
            if (id.equals("royal_screech")) screech(sl);
        }
        if (id.equals("blade_lunge") && phase == EnemyAttackPhase.SIGNAL) playSound(SoundEvents.PHANTOM_SWOOP, 1.4F, 0.8F);
        if (id.equals("wing_burst") && phase == EnemyAttackPhase.STRIKE) puff(ParticleTypes.CLOUD, 40, 2.5);
        if (id.equals("sky_fall") && t != null) {
            if (phase == EnemyAttackPhase.SIGNAL) {
                // Up and over: the mark goes off as he lands, a few ticks after the strike begins.
                int air = 16;
                Vec3 d = t.position().subtract(position());
                setDeltaMovement(d.x / air * 1.12, 0.75, d.z / air * 1.12);
                hasImpulse = true;
                mark(t.position(), 3.4, air + 2, 1.25, ParticleTypes.CRIT, null, at -> puff(DUST, 26, 1.8));
                playSound(SoundEvents.PHANTOM_FLAP, 1.6F, 0.6F);
            } else if (phase == EnemyAttackPhase.STRIKE) {
                setDeltaMovement(getDeltaMovement().multiply(1, 0, 1).add(0, -1.1, 0));
            }
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (attack.id().equals("tail_pierce")) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2));
    }

    @Override
    protected void onPhaseTwo(ServerLevel level) {
        puff(ParticleTypes.CRIT, 60, 1.4);
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected void checkFallDamage(double y, boolean ground, BlockState state, BlockPos pos) {}
    @Override protected SoundEvent roar() { return SoundEvents.PHANTOM_DEATH; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.PHANTOM_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.TURTLE_EGG_CRACK; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PHANTOM_DEATH; }
    @Override public float getVoicePitch() { return 0.7F; }
    @Override public String debugLabel() { return "Veyrax"; }
}
