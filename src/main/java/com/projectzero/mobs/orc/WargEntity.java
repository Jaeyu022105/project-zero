package com.projectzero.mobs.orc;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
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

/**
 * Warg (B-rank Beast): fast pack wolf fought solo in packs or ridden by {@link WargRiderEntity}
 * (DESIGN-DOCUMENT.md §22f).
 */
public class WargEntity extends Monster implements EnemyAttackMob {
    public static final String MOB_KEY = "warg";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(WargEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(WargEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(WargEntity.class, EntityDataSerializers.INT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);

    public WargEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 12;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, OrcRules.WARG_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, OrcRules.WARG_ATTACK)
                .add(Attributes.KNOCKBACK_RESISTANCE, OrcRules.WARG_KB_RESIST)
                .add(Attributes.MOVEMENT_SPEED, OrcRules.WARG_SPEED)
                .add(Attributes.STEP_HEIGHT, OrcRules.WARG_STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, 34.0);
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
        this.goalSelector.addGoal(1, new com.projectzero.mobs.beast.WargFlankGoal(this, WargEntity.class));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.15, OrcRules.WARG_PREFERRED_RANGE, 35.0F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.85));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, WargEntity.class, AbstractOrcEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected net.minecraft.world.phys.Vec3 getPassengerAttachmentPoint(
            net.minecraft.world.entity.Entity passenger,
            net.minecraft.world.entity.EntityDimensions dimensions,
            float partialTick) {
        float yawRad = (float) Math.toRadians(net.minecraft.util.Mth.rotLerp(partialTick, this.yBodyRotO, this.yBodyRot));
        double fwdX = -net.minecraft.util.Mth.sin(yawRad) * OrcRules.WARG_RIDER_SEAT_FORWARD;
        double fwdZ = net.minecraft.util.Mth.cos(yawRad) * OrcRules.WARG_RIDER_SEAT_FORWARD;
        return new net.minecraft.world.phys.Vec3(fwdX, OrcRules.WARG_RIDER_SEAT_Y, fwdZ);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            attackController.tick();
        }
    }

    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String attackId) { this.entityData.set(DATA_ATTACK_ID, attackId); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase phase) { this.entityData.set(DATA_ATTACK_PHASE, phase.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int tick) { this.entityData.set(DATA_PHASE_TICK, tick); }
}
