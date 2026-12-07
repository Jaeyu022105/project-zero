package com.projectzero.mobs.wyvern;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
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
import net.minecraft.world.phys.Vec3;

/**
 * Young Wyvern (A-rank Draconic monster on Shattered Sky Plateau & A/S gates; §22f).
 * Immune to fall damage with gentle wing-glide descent, claw rakes, tail whips, and fire bolts.
 */
public class YoungWyvernEntity extends Monster implements EnemyAttackMob {
    public static final String MOB_KEY = "young_wyvern";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.INT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);

    // Client-only animation state (YoungWyvernModel): how folded the wings are, and a spring that
    // makes the tail and neck swing after the body when it turns.
    private float wingFold = 1F, wingFoldO = 1F;
    private float tailSwing, tailSwingO, tailVel;
    // Flight feel: smoothed airspeed (blocks/tick), climb rate (+ up) and bank (turn rate, radians).
    private float airspeed, airspeedO, climb, climbO, bank, bankO;

    public YoungWyvernEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 40;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, WyvernRules.WYVERN_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, WyvernRules.WYVERN_ATTACK)
                .add(Attributes.ARMOR, WyvernRules.WYVERN_ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, WyvernRules.WYVERN_KB_RESIST)
                .add(Attributes.MOVEMENT_SPEED, WyvernRules.WYVERN_SPEED)
                .add(Attributes.FOLLOW_RANGE, 36.0);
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
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.1, 3.6, 32.0F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        // Wing-glide slow descent over Shattered Sky Plateau chasms.
        Vec3 dm = this.getDeltaMovement();
        if (!this.onGround() && dm.y < -0.18) {
            this.setDeltaMovement(dm.x, -0.18, dm.z);
        }
        if (!this.level().isClientSide) {
            attackController.tick();
        } else {
            tickAnimationState();
        }
    }

    private void tickAnimationState() {
        wingFoldO = wingFold;
        float target = this.onGround() || this.isInWater() ? 1F : 0F;
        wingFold += (target - wingFold) * WyvernRules.WING_FOLD_RATE;

        tailSwingO = tailSwing;
        float turn = net.minecraft.util.Mth.wrapDegrees(this.yBodyRot - this.yBodyRotO) * net.minecraft.util.Mth.DEG_TO_RAD;
        tailVel = tailVel * WyvernRules.TAIL_SPRING_DAMPING - turn * WyvernRules.TAIL_SPRING_PUSH - tailSwing * WyvernRules.TAIL_SPRING_STIFFNESS;
        tailSwing = net.minecraft.util.Mth.clamp(tailSwing + tailVel, -0.9F, 0.9F);

        Vec3 v = this.getDeltaMovement();
        airspeedO = airspeed;
        climbO = climb;
        bankO = bank;
        float k = WyvernRules.FLIGHT_SMOOTHING;
        airspeed += ((float) v.horizontalDistance() - airspeed) * k;
        climb += ((float) v.y - climb) * k;
        bank += (net.minecraft.util.Mth.clamp(turn * WyvernRules.BANK_PER_TURN, -0.8F, 0.8F) - bank) * k;
    }

    /** Smoothed horizontal speed in blocks per tick. Client side. */
    public float airspeed(float partialTick) {
        return net.minecraft.util.Mth.lerp(partialTick, airspeedO, airspeed);
    }

    /** Smoothed vertical speed in blocks per tick, positive when climbing. Client side. */
    public float climb(float partialTick) {
        return net.minecraft.util.Mth.lerp(partialTick, climbO, climb);
    }

    /** Smoothed bank angle from turning, radians. Client side. */
    public float bank(float partialTick) {
        return net.minecraft.util.Mth.lerp(partialTick, bankO, bank);
    }

    /** 1 when standing (wings folded into front legs), 0 in flight. Client side. */
    public float wingFold(float partialTick) {
        return net.minecraft.util.Mth.lerp(partialTick, wingFoldO, wingFold);
    }

    /** Spring lag of the tail and neck after a turn, in radians. Client side. */
    public float tailSwing(float partialTick) {
        return net.minecraft.util.Mth.lerp(partialTick, tailSwingO, tailSwing);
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
