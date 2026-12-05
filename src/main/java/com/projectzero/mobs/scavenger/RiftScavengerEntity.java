package com.projectzero.mobs.scavenger;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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

import java.util.List;

/**
 * The Rift Scavenger: Project Zero's first original gate monster, built on the five-phase
 * {@link EnemyAttackController} framework (DESIGN-DOCUMENT.md §10).
 * Circles in packs (at most {@link ScavengerRules#MAX_CONCURRENT_ATTACKERS} attacking at once)
 * and backs off briefly after a whiffed pounce.
 */
public class RiftScavengerEntity extends Monster implements EnemyAttackMob {
    public static final String MOB_KEY = "rift_scavenger";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(RiftScavengerEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(RiftScavengerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(RiftScavengerEntity.class, EntityDataSerializers.INT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private int whiffBackoffTicks = 0;

    public RiftScavengerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, ScavengerRules.BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, ScavengerRules.BASE_ATTACK_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, ScavengerRules.MOVEMENT_SPEED)
                .add(Attributes.FOLLOW_RANGE, ScavengerRules.FOLLOW_RANGE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(
                this, attackController, 1.05, ScavengerRules.CIRCLE_DISTANCE, 0.55F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) return;
        if (whiffBackoffTicks > 0) {
            whiffBackoffTicks--;
        }
        attackController.tick();
    }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        if (whiffBackoffTicks > 0) return false;
        if (!(this.level() instanceof ServerLevel sLevel)) return true;

        // Pack cap: at most MAX_CONCURRENT_ATTACKERS scavengers near the same target may attack at once.
        List<RiftScavengerEntity> nearby = sLevel.getEntitiesOfClass(
                RiftScavengerEntity.class,
                target.getBoundingBox().inflate(ScavengerRules.PACK_CHECK_RADIUS),
                s -> s != this && s.isAlive() && s.attackController.isAttacking());
        return nearby.size() < ScavengerRules.MAX_CONCURRENT_ATTACKERS;
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        // Back off briefly if a pounce finishes its strike without landing a hit.
        if (phase == EnemyAttackPhase.RECOVER
                && "pounce".equals(attack.id())
                && !attackController.hitAnythingThisStrike()) {
            whiffBackoffTicks = ScavengerRules.WHIFF_BACKOFF_TICKS;
            LivingEntity target = this.getTarget();
            if (target != null) {
                Vec3 away = this.position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
                if (away.lengthSqr() > 1.0E-4) {
                    Vec3 dir = away.normalize().scale(ScavengerRules.WHIFF_BACKOFF_IMPULSE);
                    this.setDeltaMovement(dir.x, Math.max(this.getDeltaMovement().y, 0.12), dir.z);
                    this.hasImpulse = true;
                }
            }
        }
    }

    // ---------------------------------------------------------------- EnemyAttackMob

    @Override
    public String enemyMobKey() {
        return MOB_KEY;
    }

    @Override
    public EnemyAttackController attackController() {
        return attackController;
    }

    @Override
    public String syncedAttackId() {
        return this.entityData.get(DATA_ATTACK_ID);
    }

    @Override
    public void setSyncedAttackId(String attackId) {
        this.entityData.set(DATA_ATTACK_ID, attackId);
    }

    @Override
    public EnemyAttackPhase syncedAttackPhase() {
        return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE));
    }

    @Override
    public void setSyncedAttackPhase(EnemyAttackPhase phase) {
        this.entityData.set(DATA_ATTACK_PHASE, phase.ordinal());
    }

    @Override
    public int syncedPhaseTick() {
        return this.entityData.get(DATA_PHASE_TICK);
    }

    @Override
    public void setSyncedPhaseTick(int tick) {
        this.entityData.set(DATA_PHASE_TICK, tick);
    }

    @Override
    public String debugLabel() {
        return "Scavenger";
    }
}
