package com.projectzero.sect;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Mist Wraith: Spirit-kind framework mob that drifts in during the Stillness trial on the
 * waterfall ledge (and later Sky Pillars at night). Slow parryable claw strikes + an unparryable
 * slowing wail.
 */
public class MistWraithEntity extends Monster implements EnemyAttackMob {
    public static final String MOB_KEY = "mist_wraith";

    // Affinity 2.0: planned kind and elemental leanings from §22c/§22f (wired by Affinity 2.0 pass).
    // Weak: Sun, Soul | Resist: Physical
    public static final String KIND = "spirit";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(MistWraithEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(MistWraithEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(MistWraithEntity.class, EntityDataSerializers.INT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);

    public MistWraithEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 12;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, SectRules.WRAITH_BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, SectRules.WRAITH_BASE_ATTACK)
                .add(Attributes.MOVEMENT_SPEED, SectRules.WRAITH_MOVEMENT_SPEED)
                .add(Attributes.FOLLOW_RANGE, 28.0);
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
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, 2.4, 0.35F));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) {
            attackController.tick();
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if ("mist_wail".equals(attack.id())) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SectRules.WRAITH_WAIL_SLOW_TICKS, 0));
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
        return "MistWraith";
    }
}
