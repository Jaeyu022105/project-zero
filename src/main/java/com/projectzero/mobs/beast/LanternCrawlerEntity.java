package com.projectzero.mobs.beast;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Lantern Crawler (E-rank Beast, roster round 1): a long armored centipede whose segments glow like paper
 * lanterns. The lit segments that lead it are armored, so hits from the front glance off; the dark joints
 * along its flanks and tail are the weak spots. It climbs walls like a spider and, from up a wall, drops
 * onto its prey ({@code ceiling_drop}).
 */
public class LanternCrawlerEntity extends AbstractBeastEntity {
    public static final String MOB_KEY = "lantern_crawler";
    public static final int STATE_CLIMBING = 1;

    public LanternCrawlerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 6);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, BeastRules.CRAWLER_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, BeastRules.CRAWLER_ATTACK)
                .add(Attributes.MOVEMENT_SPEED, BeastRules.CRAWLER_SPEED)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.1, 1.8, 0.4F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean onClimbable() {
        return this.horizontalCollision;
    }

    @Override
    protected void beastServerTick() {
        boolean climbing = this.horizontalCollision && !this.onGround();
        setBeastState(climbing ? STATE_CLIMBING : STATE_NONE);
    }

    /** The drop only makes sense from above the target; the bite only up close. */
    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        if ("ceiling_drop".equals(attack.id())) {
            return this.getY() - target.getY() > 1.5;
        }
        return true;
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (phase == EnemyAttackPhase.STRIKE && "ceiling_drop".equals(attack.id())) {
            LivingEntity target = this.getTarget();
            if (target != null) {
                Vec3 to = target.position().subtract(this.position());
                this.setDeltaMovement(to.x * 0.18, -0.2, to.z * 0.18);
                this.hasImpulse = true;
            }
        }
    }

    /** Armored lantern segments in front, soft dark joints along the flanks and tail. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || amount <= 0.0F) return super.hurt(source, amount);
        Entity attacker = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
        if (attacker != null && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)) {
            Vec3 toAttacker = attacker.position().subtract(this.position());
            float facing = this.yBodyRot * Mth.DEG_TO_RAD;
            Vec3 forward = new Vec3(-Mth.sin(facing), 0, Mth.cos(facing));
            Vec3 flat = new Vec3(toAttacker.x, 0, toAttacker.z);
            if (flat.lengthSqr() > 1.0E-4) {
                double cos = flat.normalize().dot(forward);
                boolean front = cos > Math.cos(Math.toRadians(BeastRules.CRAWLER_ARMOR_HALF_ANGLE_DEG));
                if (this.level() instanceof ServerLevel sLevel) {
                    if (front) {
                        sLevel.playSound(null, this.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 0.6F, 1.4F);
                        sLevel.sendParticles(ParticleTypes.SMALL_FLAME, this.getX(), this.getY() + 0.4, this.getZ(),
                                4, 0.3, 0.1, 0.3, 0.01);
                    } else {
                        sLevel.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + 0.4, this.getZ(),
                                6, 0.3, 0.1, 0.3, 0.1);
                    }
                }
                amount *= front ? BeastRules.CRAWLER_FRONT_MULT : BeastRules.CRAWLER_WEAK_MULT;
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;   // it lets go of ceilings on purpose
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SILVERFISH_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SILVERFISH_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SILVERFISH_DEATH; }
    @Override public float getVoicePitch() { return 0.55F; }
    @Override public String debugLabel() { return "Crawler"; }
}
