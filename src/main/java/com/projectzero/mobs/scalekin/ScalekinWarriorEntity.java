package com.projectzero.mobs.scalekin;

import com.projectzero.affinity.AffinityService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.beast.AbstractBeastEntity;
import com.projectzero.combat.sound.HitSounds;
import com.projectzero.combat.sound.Surface;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Scalekin Warrior (C-rank, roster round 2): a squat swamp lizard in salt-crusted shell armor with a
 * stone-headed club. Between swings it braces behind its shell ({@link #STATE_GUARD}): frontal hits that are
 * not Blunt glance off. A Blunt blow on the braced shell cracks the guard open and staggers it.
 * Attacks: {@code club_smash} (overhead) and {@code shell_rush} (a shoulder charge).
 * The Brood-priest's hatchlings are young warriors (smaller, half health).
 */
public class ScalekinWarriorEntity extends AbstractBeastEntity {
    public static final String MOB_KEY = "scalekin_warrior";
    public static final int STATE_GUARD = 1;

    private int guardTicks;
    private int guardCooldown = 40;

    public ScalekinWarriorEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 22);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, ScalekinRules.WARRIOR_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, ScalekinRules.WARRIOR_ATTACK)
                .add(Attributes.ARMOR, ScalekinRules.WARRIOR_ARMOR)
                .add(Attributes.MOVEMENT_SPEED, ScalekinRules.WARRIOR_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, 2.4, 0.25F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, ScalekinWarriorEntity.class,
                ScalekinSpitterEntity.class, ScalekinBroodPriestEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public boolean isGuarding() {
        return guardTicks > 0;
    }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        return !isGuarding();
    }

    @Override
    protected void beastServerTick() {
        if (guardTicks > 0) {
            guardTicks--;
            this.getNavigation().stop();
            setBeastState(STATE_GUARD);
            if (guardTicks == 0) guardCooldown = ScalekinRules.GUARD_COOLDOWN_TICKS;
            return;
        }
        setBeastState(STATE_NONE);
        if (guardCooldown > 0) {
            guardCooldown--;
            return;
        }
        LivingEntity target = this.getTarget();
        // Brace when the hunter is close and the warrior is between swings.
        if (target != null && attackController.isIdle() && this.distanceTo(target) < 4.5F && this.random.nextInt(12) == 0) {
            guardTicks = ScalekinRules.GUARD_TICKS;
            this.playSound(SoundEvents.ARMOR_EQUIP_TURTLE.value(), 1.0F, 0.8F);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && isGuarding() && fromFront(source)) {
            if (AffinityService.incomingTags(source, this).contains(DamageTag.BLUNT)) {
                // The club-proof shell cracks under a heavy blow.
                guardTicks = 0;
                guardCooldown = ScalekinRules.GUARD_COOLDOWN_TICKS * 2;
                Player p = source.getEntity() instanceof Player pl ? pl : null;
                PoiseService.forceStagger(this, p instanceof net.minecraft.server.level.ServerPlayer sp ? sp : null,
                        ScalekinRules.GUARD_BREAK_STAGGER_TICKS);
                if (this.level() instanceof ServerLevel sLevel) {
                    sLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState()),
                            this.getX(), this.getY() + 1.0, this.getZ(), 18, 0.35, 0.4, 0.35, 0.1);
                    sLevel.playSound(null, this.blockPosition(), SoundEvents.TURTLE_EGG_CRACK, SoundSource.HOSTILE, 1.3F, 0.6F);
                }
                return super.hurt(source, amount * 1.2F);
            }
            HitSounds.guard(this, source, Surface.CHITIN);
            return super.hurt(source, amount * ScalekinRules.GUARD_FRONT_MULT);
        }
        return super.hurt(source, amount);
    }

    private boolean fromFront(DamageSource source) {
        Entity src = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
        if (src == null) return false;
        Vec3 to = src.position().subtract(this.position());
        double yaw = Math.toDegrees(Math.atan2(-to.x, to.z));
        return Math.abs(Mth.wrapDegrees(yaw - this.yBodyRot)) <= ScalekinRules.GUARD_ARC_DEG;
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if ("club_smash".equals(attack.id()) && phase == EnemyAttackPhase.STRIKE && this.level() instanceof ServerLevel sLevel) {
            Vec3 f = Vec3.directionFromRotation(0, this.getYRot()).scale(1.4);
            sLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, this.getBlockStateOn()),
                    this.getX() + f.x, this.getY() + 0.1, this.getZ() + f.z, 10, 0.3, 0.05, 0.3, 0.1);
        }
    }

    /** True for a hatchling (laid by a Brood-priest): drawn smaller by the scale attribute. */
    public boolean isHatchling() {
        return this.getScale() < 0.9F;
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.TURTLE_AMBIENT_LAND; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.TURTLE_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.TURTLE_DEATH; }
    @Override public float getVoicePitch() { return isHatchling() ? 1.1F : 0.6F; }
    @Override public String debugLabel() { return "Scalekin Warrior"; }
}
