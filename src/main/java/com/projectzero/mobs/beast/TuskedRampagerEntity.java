package com.projectzero.mobs.beast;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * Tusked Rampager (D-rank Beast, roster round 1): a moss-backed boar the size of a cart with a rift crack
 * glowing along its spine. Its {@code rampage_charge} is telegraphed by a long hoof-scrape wind-up, then it
 * runs a straight line; whoever is in the way is tossed. If it rams a wall it stands dazed for
 * {@link BeastRules#RAMPAGER_WALL_STUN_TICKS} ticks: the punish window. Up close it hooks with its tusks
 * ({@code tusk_hook}).
 */
public class TuskedRampagerEntity extends AbstractBeastEntity {
    public static final String MOB_KEY = "tusked_rampager";
    public static final int STATE_CHARGING = 1;
    public static final int STATE_DAZED = 2;

    private int chargeTicks;
    private int dazedTicks;
    private Vec3 chargeDir = Vec3.ZERO;
    private final Set<Integer> chargeHits = new HashSet<>();

    public TuskedRampagerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 14);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, BeastRules.RAMPAGER_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, BeastRules.RAMPAGER_ATTACK)
                .add(Attributes.MOVEMENT_SPEED, BeastRules.RAMPAGER_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, BeastRules.RAMPAGER_KB_RESIST)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, 5.0, 0.2F) {
            @Override public boolean canUse() { return dazedTicks <= 0 && chargeTicks <= 0 && super.canUse(); }
        });
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public boolean isDazed() {
        return dazedTicks > 0;
    }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        return dazedTicks <= 0 && chargeTicks <= 0;
    }

    @Override
    public boolean applyLungeDuringAttack(EnemyAttack attack) {
        return !"rampage_charge".equals(attack.id());
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!"rampage_charge".equals(attack.id())) return;
        if (phase == EnemyAttackPhase.STRIKE) {
            float yaw = this.getYRot() * Mth.DEG_TO_RAD;
            chargeDir = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
            chargeTicks = BeastRules.RAMPAGER_CHARGE_TICKS;
            chargeHits.clear();
            this.playSound(SoundEvents.HOGLIN_ANGRY, 1.4F, 0.7F);
        }
    }

    @Override
    protected void beastServerTick() {
        if (!(this.level() instanceof ServerLevel sLevel)) return;
        if (dazedTicks > 0) {
            dazedTicks--;
            this.getNavigation().stop();
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1, 0.2));
            if (this.tickCount % 6 == 0) {
                sLevel.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + this.getBbHeight() + 0.3, this.getZ(),
                        3, 0.3, 0.05, 0.3, 0.0);
            }
            setBeastState(STATE_DAZED);
            return;
        }
        if (chargeTicks > 0) {
            tickCharge(sLevel);
            return;
        }
        setBeastState(STATE_NONE);
    }

    private void tickCharge(ServerLevel sLevel) {
        chargeTicks--;
        setBeastState(STATE_CHARGING);
        double speed = BeastRules.RAMPAGER_CHARGE_SPEED;
        this.setDeltaMovement(chargeDir.x * speed, this.getDeltaMovement().y, chargeDir.z * speed);
        this.hasImpulse = true;
        this.setYRot((float) (Mth.atan2(chargeDir.z, chargeDir.x) * Mth.RAD_TO_DEG) - 90F);
        this.yBodyRot = this.getYRot();
        if (this.tickCount % 2 == 0) {
            sLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, this.getBlockStateOn()),
                    this.getX(), this.getY() + 0.1, this.getZ(), 6, 0.6, 0.05, 0.6, 0.1);
        }
        float dmg = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * BeastRules.RAMPAGER_CHARGE_DAMAGE_MULT;
        for (LivingEntity v : sLevel.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.4),
                e -> e != this && e.isAlive() && !(e instanceof TuskedRampagerEntity) && !chargeHits.contains(e.getId()))) {
            chargeHits.add(v.getId());
            if (v.hurt(this.damageSources().mobAttack(this), dmg)) {
                v.knockback(1.4, -chargeDir.x, -chargeDir.z);
                v.setDeltaMovement(v.getDeltaMovement().add(0, 0.35, 0));
                v.hurtMarked = true;
                sLevel.playSound(null, v.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 1.2F, 0.6F);
            }
        }
        if (this.horizontalCollision) {
            // Rammed a wall: it reels, the punish window opens.
            chargeTicks = 0;
            dazedTicks = BeastRules.RAMPAGER_WALL_STUN_TICKS;
            attackController.cancelCurrentAttack();
            this.setDeltaMovement(-chargeDir.x * 0.35, 0.2, -chargeDir.z * 0.35);
            sLevel.playSound(null, this.blockPosition(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.HOSTILE, 1.4F, 0.5F);
            sLevel.sendParticles(ParticleTypes.EXPLOSION, this.getX() + chargeDir.x, this.getY() + 0.8, this.getZ() + chargeDir.z,
                    1, 0, 0, 0, 0);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // A dazed rampager has its guard down.
        return super.hurt(source, isDazed() ? amount * 1.25F : amount);
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.HOGLIN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.HOGLIN_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.HOGLIN_DEATH; }
    @Override public float getVoicePitch() { return 0.7F; }
    @Override public String debugLabel() { return "Rampager"; }
}
