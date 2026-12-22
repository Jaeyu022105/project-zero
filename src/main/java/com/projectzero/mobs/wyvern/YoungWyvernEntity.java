package com.projectzero.mobs.wyvern;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.network.WyvernAttackPacket;
import com.projectzero.registry.ModItems;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Young Wyvern (A-rank Draconic monster on Shattered Sky Plateau & A/S gates; §22f, §23f, §23h).
 *
 * <p>Wild young wyverns can be subdued below 1/3 HP (calm for 20s) and fed raw beast meat 4-6 times
 * to tame. Wild adults can never be tamed. Tamed wyverns grow over 3 in-game days while fed
 * (young -> juvenile -> adult), accept a saddle, and can be ridden: young and juvenile glide on the
 * ground/hops, while adults fly with a momentum-based flight model.
 */
public class YoungWyvernEntity extends Monster implements EnemyAttackMob, OwnableEntity, HasCustomInventoryScreen {
    public static final String MOB_KEY = "young_wyvern";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER_UUID =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> DATA_TRUST =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TRUST_REQUIRED =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CALM_TICKS =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SITTING =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WILD_ADULT =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_GROWTH_TICKS =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_GROWTH_STAGE =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SADDLED =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_FLIGHT_STAMINA =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_FIRE_RESERVE =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_BREATHING_FIRE =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FIRE_EXHAUSTED =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FLAPPING =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_AIRBORNE_FLIGHT =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.BOOLEAN);
    /** Free-flight body pitch and roll in degrees (relative to the heading), sent by the rider for other viewers. */
    private static final EntityDataAccessor<Float> DATA_FLIGHT_PITCH =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_FLIGHT_ROLL =
            SynchedEntityData.defineId(YoungWyvernEntity.class, EntityDataSerializers.FLOAT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final SimpleContainer mountInventory = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            syncSaddleFromInventory();
        }
    };

    private int calmRetryCooldown = 0;
    private int fedTicks = 0;

    // Rider input & momentum flight state (client controlling instance + server validation).
    private boolean riderFlapHeld = false;
    private boolean riderBrakeHeld = false;
    private boolean prevJumpHeld = false;
    private float riderLookYaw = 0.0F;
    private float riderLookPitch = 0.0F;

    private double airspeed = 0.0;
    private double airspeedO = 0.0;
    private float flightPitch = 0.0F;
    private float bank = 0.0F;
    private float bankO = 0.0F;
    private float climb = 0.0F;
    private float climbO = 0.0F;
    private float clientStamina = WyvernRidingRules.MAX_FLIGHT_STAMINA;
    /** Held-R flame stream (server): last tick the key counts as held, ticks to next bolt, regen pause. */
    private long fireHeldUntil = 0L;
    private int fireStreamCooldown = 0;
    private int fireRegenDelay = 0;
    private int fireStreamShots = 0;
    private boolean clientFlapping = false;
    private int flapSoundTicks = 0;
    private int wallCrashCooldown = 0;
    private int landingGraceTicks = 0;
    private boolean wasBrakingInAir = false;
    // Free flight (adult, controlling client): the wyvern's full 3D orientation, turned by the mouse
    // in its own frame (mouse up/down pitches, left/right yaws, A/D rolls), so loops, rolls and
    // upside-down flight are all flown by hand (owner, 2026-12-07: no scripted moves).
    // Frame: local +z = nose, +y = back, +x = left wing; world = orient * local.
    private final Quaternionf orient = new Quaternionf();
    private final Quaternionf orientO = new Quaternionf();
    private boolean freeFlight = false;
    private boolean hoverTransition = false;
    private int hoverTransitionTicks = 0;
    private double hoverStartSpeed = 0.0;
    private boolean serverFreeFlight = false;
    // Look to steer (owner, 2026-12-07, reference flight video): the mouse turns the rider's view
    // (`aim`, a free camera orientation that can go over the top), and the wyvern smoothly turns,
    // with momentum, toward where the rider looks, banking into the turn. Client side only.
    private final Quaternionf aim = new Quaternionf();
    private float yawVel = 0.0F;     // degrees/tick, + = left (local frame)
    private float pitchVel = 0.0F;   // degrees/tick, + = nose down
    private float rollVel = 0.0F;    // degrees/tick, + = right wing down
    private float turnRate = 0.0F;   // smoothed for effects
    /** True while S or Shift rights the body (half-roll, pull-out) before it can flare. */
    private boolean recovering = false;
    /** The air on the wings and tail, for the model (client). */
    private final com.projectzero.mobs.flight.AeroState aero = new com.projectzero.mobs.flight.AeroState();
    // What other viewers (and the model) see: pitch and roll relative to the heading, in degrees.
    private float tiltPitch = 0.0F, tiltPitchO = 0.0F;
    private float tiltRoll = 0.0F, tiltRollO = 0.0F;
    // Client animation: smoothed attack wind-up / strike weights, and swimming.
    private String animAttackId = "";
    private float attackWindup = 0.0F, attackWindupO = 0.0F;
    private float attackStrike = 0.0F, attackStrikeO = 0.0F;
    private float swim = 0.0F, swimO = 0.0F;
    private Vec3 lastServerPos = Vec3.ZERO;
    private double lastServerHorizSpeed = 0.0;

    // Client-only animation state (YoungWyvernModel): how folded the wings are, and a spring that
    // makes the tail and neck swing after the body when it turns.
    private float wingFold = 1F, wingFoldO = 1F;
    private float tailSwing, tailSwingO, tailVel;
    // Client-only exact world-space wingtip positions recorded in YoungWyvernRenderer each frame.
    private Vec3 lastWingtipL;
    private Vec3 lastWingtipR;
    private long lastWingtipNanos;

    public void recordWingtips(Vec3 leftWorld, Vec3 rightWorld, long nanos) {
        this.lastWingtipL = leftWorld;
        this.lastWingtipR = rightWorld;
        this.lastWingtipNanos = nanos;
    }

    public Vec3 lastWingtipL() {
        return lastWingtipL;
    }

    public Vec3 lastWingtipR() {
        return lastWingtipR;
    }

    public boolean hasFreshWingtips(long nowNanos, long maxAgeNanos) {
        return lastWingtipL != null && lastWingtipR != null && (nowNanos - lastWingtipNanos) <= maxAgeNanos;
    }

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
                .add(Attributes.STEP_HEIGHT, WyvernRidingRules.RIDDEN_STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, 36.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_FLIGHT_PITCH, 0.0F);
        builder.define(DATA_FLIGHT_ROLL, 0.0F);
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_OWNER_UUID, Optional.empty());
        builder.define(DATA_TRUST, 0);
        builder.define(DATA_TRUST_REQUIRED, 0);
        builder.define(DATA_CALM_TICKS, 0);
        builder.define(DATA_SITTING, false);
        builder.define(DATA_WILD_ADULT, false);
        builder.define(DATA_GROWTH_TICKS, 0);
        builder.define(DATA_GROWTH_STAGE, WyvernGrowthStage.YOUNG.index());
        builder.define(DATA_SADDLED, false);
        builder.define(DATA_FLIGHT_STAMINA, WyvernRidingRules.MAX_FLIGHT_STAMINA);
        builder.define(DATA_FIRE_RESERVE, WyvernRidingRules.MAX_FIRE);
        builder.define(DATA_BREATHING_FIRE, false);
        builder.define(DATA_FIRE_EXHAUSTED, false);
        builder.define(DATA_FLAPPING, false);
        builder.define(DATA_AIRBORNE_FLIGHT, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new WyvernSitGoal(this));
        this.goalSelector.addGoal(2, new WyvernApproachGoal(this, attackController, 1.1, 3.6, 32.0F));
        this.goalSelector.addGoal(4, new WyvernFollowOwnerGoal(this));
        this.goalSelector.addGoal(6, new WyvernStrollGoal(this, 0.9));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new WyvernOwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new WyvernOwnerHurtTargetGoal(this));
        this.targetSelector.addGoal(3, new WyvernHurtByTargetGoal(this));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(
                this, Player.class, 10, true, false,
                player -> !this.isTamed() && !this.isCalm()));
    }

    // ---- Ownership, taming & calm state ----

    @Override
    public @Nullable UUID getOwnerUUID() {
        return this.entityData.get(DATA_OWNER_UUID).orElse(null);
    }

    public void setOwnerUUID(@Nullable UUID uuid) {
        this.entityData.set(DATA_OWNER_UUID, Optional.ofNullable(uuid));
    }

    public boolean isTamed() {
        return getOwnerUUID() != null;
    }

    public boolean isOwnedBy(LivingEntity entity) {
        UUID ownerId = getOwnerUUID();
        return ownerId != null && entity != null && ownerId.equals(entity.getUUID());
    }

    /** Wild adult wyverns (if spawned/flagged as such) can never be tamed or saddled (§23f). */
    public boolean isWildAdult() {
        return !isTamed() && this.entityData.get(DATA_WILD_ADULT);
    }

    public void setWildAdult(boolean wildAdult) {
        this.entityData.set(DATA_WILD_ADULT, wildAdult);
        this.refreshDimensions();
    }

    // ---- Growth stages (§23f) ----

    public int growthTicks() {
        return this.entityData.get(DATA_GROWTH_TICKS);
    }

    public WyvernGrowthStage growthStage() {
        if (isWildAdult()) return WyvernGrowthStage.ADULT;
        return WyvernGrowthStage.byIndex(this.entityData.get(DATA_GROWTH_STAGE));
    }

    /** Visual & hitbox scale multiplier read by both {@link #getDefaultDimensions(Pose)} and Claude's renderer. */
    public float growthScale() {
        return growthStage().scale();
    }

    /** Normalized growth progress from 0.0 (freshly tamed young) to 1.0 (full adult). */
    public float growthProgress() {
        return Mth.clamp(growthTicks() / (float) WyvernRules.GROWTH_ADULT_TICKS, 0.0F, 1.0F);
    }

    /** Only tamed adult wyverns can sustain full flight; young and juvenile glide only (§23f). */
    public boolean canFly() {
        return isTamed() && growthStage().canFly();
    }

    public int fedTicks() {
        return fedTicks;
    }

    public boolean isFed() {
        return fedTicks > 0;
    }

    // ---- Saddle & mount inventory (§23f) ----

    public SimpleContainer mountInventory() {
        return mountInventory;
    }

    public boolean isSaddled() {
        return this.entityData.get(DATA_SADDLED);
    }

    public ItemStack saddleStack() {
        return mountInventory.getItem(WyvernInventoryMenu.SADDLE_SLOT);
    }

    public void setSaddleStack(ItemStack stack) {
        mountInventory.setItem(WyvernInventoryMenu.SADDLE_SLOT, stack);
        syncSaddleFromInventory();
    }

    private void syncSaddleFromInventory() {
        if (!this.level().isClientSide()) {
            boolean hasSaddle = !mountInventory.getItem(WyvernInventoryMenu.SADDLE_SLOT).isEmpty();
            this.entityData.set(DATA_SADDLED, hasSaddle);
            if (!hasSaddle && this.isVehicle()) {
                this.ejectPassengers();
            }
        }
    }

    @Override
    public void openCustomInventoryScreen(Player player) {
        if (!this.level().isClientSide() && player instanceof ServerPlayer sp && isTamed() && isOwnedBy(sp)) {
            sp.openMenu(new SimpleMenuProvider(
                    (id, inv, p) -> new WyvernInventoryMenu(id, inv, this),
                    Component.translatable("screen.projectzero.wyvern.title")),
                    buf -> buf.writeVarInt(this.getId()));
        }
    }

    // ---- Flight telemetry & stamina getters (for HUD, WyvernCameraHooks & Claude's model polish) ----

    public float flightStamina() {
        if (this.level().isClientSide() && this.isControlledByLocalInstance()) {
            return clientStamina;
        }
        return this.entityData.get(DATA_FLIGHT_STAMINA);
    }

    public float flightStaminaRatio() {
        return Mth.clamp(flightStamina() / WyvernRidingRules.MAX_FLIGHT_STAMINA, 0.0F, 1.0F);
    }

    /** Fire left for the rider's held-R flame stream, 0..1 (HUD line under MP). */
    public float fireReserveRatio() {
        return Mth.clamp(this.entityData.get(DATA_FIRE_RESERVE) / WyvernRidingRules.MAX_FIRE, 0.0F, 1.0F);
    }

    /** True while the flame stream is pouring out (model holds the jaw open, neck forward). */
    public boolean isBreathingFire() {
        return this.entityData.get(DATA_BREATHING_FIRE);
    }

    /** True after the fire ran dry, until it has refilled to {@link WyvernRidingRules#FIRE_RESUME}. */
    public boolean isFireExhausted() {
        return this.entityData.get(DATA_FIRE_EXHAUSTED);
    }

    /** True while the rider is actively flapping the wyvern's wings (synced for Claude's model). */
    public boolean isFlapping() {
        if (this.level().isClientSide() && this.isControlledByLocalInstance()) {
            return clientFlapping;
        }
        return this.entityData.get(DATA_FLAPPING);
    }

    /** True while the wyvern is airborne in ridden flight or glide. */
    public boolean isAirborneFlying() {
        if (this.level().isClientSide() && this.isControlledByLocalInstance()) {
            return !this.onGround() && !this.isInWater() && this.isVehicle();
        }
        return this.entityData.get(DATA_AIRBORNE_FLIGHT);
    }

    /** Current forward airspeed in blocks/tick, interpolated for camera hooks & renderer. */
    public float airspeed(float partialTick) {
        return (float) Mth.lerp(partialTick, airspeedO, airspeed);
    }

    /** Current flight bank angle in degrees (positive = banking right), interpolated for camera hooks & renderer. */
    public float bank(float partialTick) {
        return Mth.lerp(partialTick, bankO, bank);
    }

    /** Current vertical climb rate in blocks/tick, interpolated for renderer. */
    public float climb(float partialTick) {
        return Mth.lerp(partialTick, climbO, climb);
    }

    /** True while the controlling rider flies it freely (the orientation drives body, rider and camera). */
    public boolean isFreeFlying() {
        return freeFlight;
    }

    /** How the air acts on the wings and tail this tick (client side, for the model). */
    public com.projectzero.mobs.flight.AeroState aero() {
        return aero;
    }

    /** True while flaring nose-up with wings spread to brake from free flight into hover. */
    public boolean isHoverTransitioning() {
        return hoverTransition;
    }

    /**
     * The body's turn relative to its heading (yaw {@code headingDeg}), in the local frame (+z nose,
     * +y back, +x left wing): pitch and roll during free flight, identity otherwise.
     */
    public Quaternionf bodyTilt(float partialTick, float headingDeg) {
        if (freeFlight) {
            Quaternionf q = new Quaternionf(orientO).slerp(orient, partialTick);
            return new Quaternionf().rotationY(headingDeg * Mth.DEG_TO_RAD).mul(q);
        }
        float pitch = Mth.rotLerp(partialTick, tiltPitchO, tiltPitch);
        float roll = Mth.rotLerp(partialTick, tiltRollO, tiltRoll);
        if (pitch == 0.0F && roll == 0.0F) return new Quaternionf();
        return new Quaternionf().rotationX(pitch * Mth.DEG_TO_RAD).rotateZ(roll * Mth.DEG_TO_RAD);
    }

    /** True when the renderer turns the whole body (free flight), so the model adds no tilt of its own. */
    public boolean bodyTurnedByRenderer() {
        return freeFlight || Math.abs(tiltPitch) > 0.5F || Math.abs(tiltRoll) > 0.5F;
    }

    /** The full world orientation for the camera: heading, pitch and roll in degrees (Minecraft camera angles). */
    public float[] cameraAngles(float partialTick) {
        float heading = Mth.rotLerp(partialTick, this.yBodyRotO, this.yBodyRot);
        Quaternionf q = new Quaternionf().rotationY(-heading * Mth.DEG_TO_RAD).mul(bodyTilt(partialTick, heading));
        Vector3f f = q.transform(new Vector3f(0, 0, 1));
        Vector3f u = q.transform(new Vector3f(0, 1, 0));
        float pitch = (float) Math.toDegrees(Math.asin(Mth.clamp(-f.y, -1F, 1F)));
        float yaw = f.x * f.x + f.z * f.z > 1.0E-4F ? (float) Math.toDegrees(Math.atan2(-f.x, f.z)) : heading;
        float yr = yaw * Mth.DEG_TO_RAD, pr = pitch * Mth.DEG_TO_RAD;
        Vector3f u0 = new Vector3f(-Mth.sin(yr) * Mth.sin(pr), Mth.cos(pr), Mth.cos(yr) * Mth.sin(pr));
        Vector3f c = new Vector3f(u0).cross(u);
        float roll = (float) Math.toDegrees(Math.atan2(c.dot(f), u0.dot(u)));
        return new float[]{yaw, pitch, roll};
    }

    /**
     * Mouse turn of the rider's view in free flight, in degrees (positive yaw = right, positive pitch
     * = down), applied every frame by the camera so the view is smooth. The view turns in its own
     * frame, so looking up and over the top keeps going (a loop); its roll eases back to the horizon.
     */
    public void turnAim(float dYaw, float dPitch) {
        float sens = WyvernRidingRules.AIM_SENSITIVITY;
        aim.rotateY(-dYaw * sens * Mth.DEG_TO_RAD);
        aim.rotateX(dPitch * sens * Mth.DEG_TO_RAD);
        aim.normalize();
    }

    /** A/D in free flight roll the view (degrees, + = right); the wyvern rolls with it and stays there. */
    public void turnAimRoll(float degrees) {
        aim.rotateZ(degrees * Mth.DEG_TO_RAD);
        aim.normalize();
    }

    /** The rider's free-flight view orientation (world = aim * local, +z forward). */
    public Quaternionf aim() {
        return aim;
    }

    /** How hard the wyvern is turning, 0..1, for wingtip trails. */
    public float turnIntensity() {
        return turnRate;
    }

    /**
     * Wrap-free bank of the wyvern body relative to the rider's free-flight view (degrees, + = right).
     * Computed directly from quaternion axes so it never wraps at ±180° when flying inverted and
     * rolling with A/D (replaces the old {@code flightTiltRoll() * 0.15F} term that snapped by 54°).
     */
    public float relativeBankDeg(float partialTick) {
        if (!freeFlight) return 0.0F;
        Quaternionf qBody = new Quaternionf(orientO).slerp(orient, partialTick).normalize();
        Vector3f viewFwd = aim.transform(new Vector3f(0, 0, 1));
        Vector3f viewUp = aim.transform(new Vector3f(0, 1, 0));
        Vector3f bodyBack = qBody.transform(new Vector3f(0, 1, 0));
        // Project bodyBack onto the plane perpendicular to the camera's forward axis.
        bodyBack.sub(new Vector3f(viewFwd).mul(bodyBack.dot(viewFwd)));
        if (bodyBack.lengthSquared() < 1.0E-4F) return 0.0F;
        bodyBack.normalize();
        float deg = (float) Math.toDegrees(Math.atan2(
                new Vector3f(viewUp).cross(bodyBack).dot(viewFwd),
                viewUp.dot(bodyBack)));
        return Mth.clamp(deg, -WyvernRidingRules.STEER_MAX_BANK_DEG, WyvernRidingRules.STEER_MAX_BANK_DEG);
    }

    /** Free-flight pitch and roll to send to the server (degrees, relative to the heading). */
    public float flightTiltPitch() { return tiltPitch; }
    public float flightTiltRoll() { return tiltRoll; }

    /** Smoothed attack wind-up (0..1) and strike (0..1) weights for the model, and which attack. */
    public float attackWindup(float partialTick) { return Mth.lerp(partialTick, attackWindupO, attackWindup); }
    public float attackStrike(float partialTick) { return Mth.lerp(partialTick, attackStrikeO, attackStrike); }
    public String animAttackId() { return animAttackId; }

    /** 1 while swimming, eased. Client side. */
    public float swimAmount(float partialTick) { return Mth.lerp(partialTick, swimO, swim); }

    /** Render scale of the model: the renderer's base size times the growth stage. */
    public float visualScale() {
        return WyvernRules.RENDER_SCALE * growthScale();
    }

    /** Height of the body's centre above the feet in blocks; free flight turns the body around it. */
    public float stuntPivotHeight() {
        return 1.22F * visualScale();
    }

    /** World position of the saddle seat (where the rider sits), interpolated for the camera. */
    public Vec3 riderSeat(float partialTick) {
        Vec3 base = new Vec3(Mth.lerp(partialTick, this.xo, this.getX()), Mth.lerp(partialTick, this.yo, this.getY()),
                Mth.lerp(partialTick, this.zo, this.getZ()));
        return base.add(getPassengerAttachmentPoint(this, this.getDimensions(this.getPose()), partialTick));
    }

    /** The rider's "up" direction, which turns over in loops and rolls without Euler heading wrap. */
    public Vec3 riderUp(float partialTick) {
        if (freeFlight) {
            Vector3f u = new Quaternionf(orientO).slerp(orient, partialTick).normalize().transform(new Vector3f(0, 1, 0));
            return new Vec3(u.x, u.y, u.z);
        }
        float heading = Mth.rotLerp(partialTick, this.yBodyRotO, this.yBodyRot);
        Vector3f u = bodyTilt(partialTick, heading).transform(new Vector3f(0, 1, 0));
        return new Vec3(u.x, u.y, u.z).yRot(-heading * Mth.DEG_TO_RAD);
    }

    /**
     * True when sneak should brake/flare instead of dismounting the rider: only while really in the air
     * or during the short touchdown grace after a braked landing. The server's onGround flag is not
     * reliable for a rider-controlled mount (the rider's client moves it), so this checks for ground
     * or water just under the hitbox instead.
     */
    public boolean shouldBlockSneakDismount() {
        if (!this.isAlive()) return false;
        if (landingGraceTicks > 0) return true;
        return !nearGroundOrWater(0.6);
    }

    /** Bigger wyverns stride over taller ledges (an adult steps up almost three blocks). */
    @Override
    public float maxUpStep() {
        return Math.max(super.maxUpStep(), WyvernRidingRules.STEP_PER_GROWTH * growthScale());
    }

    /** Ground or water within {@code reach} blocks under the hitbox (or already standing or swimming). */
    public boolean nearGroundOrWater(double reach) {
        if (this.onGround() || this.isInWater()) return true;
        AABB below = this.getBoundingBox().expandTowards(0.0, -reach, 0.0);
        return !this.level().noCollision(this, below) || this.level().containsAnyLiquid(below);
    }

    /** Called by {@code ClientWyvernInput} on the controlling client each tick. */
    public void setLocalRiderControls(boolean flapHeld, boolean brakeHeld, float lookYaw, float lookPitch) {
        this.riderFlapHeld = flapHeld;
        this.riderBrakeHeld = brakeHeld;
        this.riderLookYaw = lookYaw;
        this.riderLookPitch = lookPitch;
        if (!brakeHeld && this.onGround()) {
            this.wasBrakingInAir = false;
        }
    }

    /** Called by {@link com.projectzero.network.WyvernControlPacket} on the server. */
    public void applyRiderControls(boolean flapHeld, boolean brakeHeld, float lookYaw, float lookPitch, float roll) {
        this.riderFlapHeld = flapHeld;
        this.riderBrakeHeld = brakeHeld;
        this.riderLookYaw = lookYaw;
        this.riderLookPitch = Mth.clamp(lookPitch, -180.0F, 180.0F);
        // The rider's client sends a finite roll only while flying freely (NaN otherwise).
        boolean free = canFly() && Float.isFinite(roll) && Float.isFinite(lookPitch);
        this.serverFreeFlight = free;
        float pitch = free ? Mth.wrapDegrees(lookPitch) : 0.0F;
        float r = free ? Mth.wrapDegrees(roll) : 0.0F;
        this.tiltPitch = pitch;
        this.tiltRoll = r;
        this.entityData.set(DATA_FLIGHT_PITCH, pitch);
        this.entityData.set(DATA_FLIGHT_ROLL, r);
        if (!brakeHeld && this.onGround()) {
            this.wasBrakingInAir = false;
        }
    }

    /** Server-side rider attack trigger reusing {@link EnemyAttackController} so model poses play (§23f). */
    public void triggerRiderAttack(ServerPlayer rider, byte kind) {
        if (!isTamed() || !isOwnedBy(rider) || getControllingPassenger() != rider) return;
        // Rider attacks use quicker rider versions so holding the button keeps attacking (owner, 2026-12-07).
        // Fire: the client repeats this packet while R is held; each one keeps the flame stream going a few
        // ticks longer, and the stream pours bolts until R is let go or the fire runs out (owner, 2026-12-12).
        if (kind == WyvernAttackPacket.FIREBALL) {
            fireHeldUntil = this.level().getGameTime() + WyvernRidingRules.FIRE_HOLD_GRACE;
            return;
        }
        // Primary left-click: tail whip if an enemy is behind and none in front, otherwise bite in front.
        if (hasEnemyBehind() && !hasEnemyInFront()) {
            if (!attackController.tryStartAttack("tail_whip")) {
                attackController.tryStartAttack("rider_bite");
            }
        } else {
            attackController.tryStartAttack("rider_bite");
        }
    }

    private boolean hasEnemyBehind() {
        return hasEnemyInCone(-1.0, WyvernRidingRules.REAR_ENEMY_RANGE, 0.25);
    }

    private boolean hasEnemyInFront() {
        return hasEnemyInCone(1.0, WyvernRidingRules.FRONT_ENEMY_RANGE, 0.35);
    }

    private boolean hasEnemyInCone(double dirSign, double range, double minDot) {
        float rad = this.getYRot() * Mth.DEG_TO_RAD;
        double fwdX = -Mth.sin(rad) * dirSign;
        double fwdZ = Mth.cos(rad) * dirSign;
        AABB box = this.getBoundingBox().inflate(range, 2.5, range);
        List<LivingEntity> candidates = this.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != this && e.isAlive() && !isFriendlyTo(e) && !(e instanceof Player p && (p.isCreative() || p.isSpectator())));
        for (LivingEntity e : candidates) {
            double dx = e.getX() - this.getX();
            double dz = e.getZ() - this.getZ();
            double d = Math.hypot(dx, dz);
            if (d > range + e.getBbWidth() * 0.5 || d < 0.05) continue;
            double dot = (dx * fwdX + dz * fwdZ) / d;
            if (dot >= minDot) return true;
        }
        return false;
    }

    // ---- Growth helpers ----

    /** Sets the growth stage directly (used by `/pz wyvern grow` and stage transitions). */
    public void setGrowthStage(WyvernGrowthStage stage) {
        int ticks = switch (stage) {
            case YOUNG -> 0;
            case JUVENILE -> WyvernRules.GROWTH_JUVENILE_TICKS;
            case ADULT -> WyvernRules.GROWTH_ADULT_TICKS;
        };
        this.entityData.set(DATA_GROWTH_TICKS, ticks);
        applyGrowthStage(stage, false);
    }

    private void addGrowthTicks(int amount, boolean notifyOwner) {
        if (!isTamed() || amount <= 0) return;
        int current = growthTicks();
        if (current >= WyvernRules.GROWTH_ADULT_TICKS) return;
        int next = Math.min(WyvernRules.GROWTH_ADULT_TICKS, current + amount);
        this.entityData.set(DATA_GROWTH_TICKS, next);
        WyvernGrowthStage targetStage = WyvernGrowthStage.fromGrowthTicks(next);
        if (targetStage != growthStage()) {
            applyGrowthStage(targetStage, notifyOwner);
        }
    }

    private void applyGrowthStage(WyvernGrowthStage stage, boolean celebrate) {
        float prevMax = this.getMaxHealth();
        this.entityData.set(DATA_GROWTH_STAGE, stage.index());
        applyGrowthAttributes(stage);
        float hpGain = this.getMaxHealth() - prevMax;
        if (hpGain > 0.0F) {
            this.heal(hpGain);
        } else if (this.getHealth() > this.getMaxHealth()) {
            this.setHealth(this.getMaxHealth());
        }
        this.refreshDimensions();

        if (celebrate && this.level() instanceof ServerLevel sLevel) {
            sLevel.sendParticles(ParticleTypes.CLOUD,
                    getX(), getY() + getBbHeight() * 0.5, getZ(),
                    18, getBbWidth() * 0.45, getBbHeight() * 0.35, getBbWidth() * 0.45, 0.05);
            sLevel.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_GROWL,
                    SoundSource.NEUTRAL, 0.9F, stage == WyvernGrowthStage.ADULT ? 0.8F : 1.05F);
            if (getOwner() instanceof ServerPlayer sp) {
                String key = stage == WyvernGrowthStage.ADULT
                        ? "notice.projectzero.wyvern.grew_adult"
                        : "notice.projectzero.wyvern.grew_juvenile";
                SystemNotices.system(sp, NoticeType.LEVEL_UP,
                        Component.translatable("notice.projectzero.wyvern.grew.title"),
                        Component.translatable(key),
                        Component.translatable(key));
            }
        }
    }

    private void applyGrowthAttributes(WyvernGrowthStage stage) {
        applyModifier(Attributes.MAX_HEALTH, WyvernRules.GROWTH_HEALTH_MOD, stage.bonusHealth());
        applyModifier(Attributes.ATTACK_DAMAGE, WyvernRules.GROWTH_ATTACK_MOD, stage.bonusAttack());
        applyModifier(Attributes.ARMOR, WyvernRules.GROWTH_ARMOR_MOD, stage.bonusArmor());
    }

    private void applyModifier(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr,
                               net.minecraft.resources.ResourceLocation id, double amount) {
        AttributeInstance inst = this.getAttribute(attr);
        if (inst == null) return;
        inst.removeModifier(id);
        if (amount != 0.0) {
            inst.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_GROWTH_STAGE.equals(key) || DATA_WILD_ADULT.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        float scale = growthScale();
        return EntityDimensions.scalable(Math.min(WyvernRules.MAX_HITBOX_WIDTH, WyvernRules.WYVERN_WIDTH * scale),
                Math.min(WyvernRules.MAX_HITBOX_HEIGHT, WyvernRules.WYVERN_HEIGHT * scale));
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        // The model outgrows the capped hitbox (wingspan about 7 blocks per growth step).
        float g = growthScale();
        return this.getBoundingBox().inflate(3.6 * g, 2.2 * g, 3.6 * g);
    }

    public int trust() {
        return this.entityData.get(DATA_TRUST);
    }

    public int trustRequired() {
        int req = this.entityData.get(DATA_TRUST_REQUIRED);
        if (req <= 0 && !this.level().isClientSide()) {
            req = WyvernRules.TAME_FEEDINGS_MIN
                    + this.random.nextInt(WyvernRules.TAME_FEEDINGS_MAX - WyvernRules.TAME_FEEDINGS_MIN + 1);
            this.entityData.set(DATA_TRUST_REQUIRED, req);
        }
        return req <= 0 ? WyvernRules.TAME_FEEDINGS_MIN : req;
    }

    public int calmTicks() {
        return this.entityData.get(DATA_CALM_TICKS);
    }

    public boolean isCalm() {
        return !isTamed() && calmTicks() > 0;
    }

    public boolean isSitting() {
        return this.entityData.get(DATA_SITTING);
    }

    public void setSitting(boolean sitting) {
        this.entityData.set(DATA_SITTING, sitting);
        if (sitting) {
            this.getNavigation().stop();
            this.setTarget(null);
            this.attackController.reset();
        }
    }

    /** True if {@code other} is the owner, a rider/passenger, or another pet owned by the same player. */
    public boolean isFriendlyTo(@Nullable Entity other) {
        if (other == null) return false;
        if (other == this || this.hasPassenger(other)) return true;
        UUID ownerId = getOwnerUUID();
        if (ownerId == null) return false;
        if (ownerId.equals(other.getUUID())) return true;
        if (other instanceof OwnableEntity ownable && ownerId.equals(ownable.getOwnerUUID())) {
            return true;
        }
        return false;
    }

    /** Tames this wyvern to {@code player} immediately (used by feeding completion and `/pz wyvern tame`). */
    public boolean tameTo(Player player) {
        if (isWildAdult()) return false;
        int req = trustRequired();
        setOwnerUUID(player.getUUID());
        this.entityData.set(DATA_TRUST, req);
        this.entityData.set(DATA_CALM_TICKS, 0);
        this.entityData.set(DATA_WILD_ADULT, false);
        setSitting(false);
        setTarget(null);
        attackController.reset();
        setPersistenceRequired();
        this.fedTicks = Math.max(this.fedTicks, WyvernRules.FED_TICKS_PER_MEAT);
        applyGrowthStage(WyvernGrowthStage.fromGrowthTicks(growthTicks()), false);
        setHealth(getMaxHealth());

        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.sendParticles(ParticleTypes.HEART,
                    getX(), getY() + getBbHeight() * 0.65, getZ(),
                    14, getBbWidth() * 0.45, 0.5, getBbWidth() * 0.45, 0.04);
            sLevel.playSound(null, blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.NEUTRAL, 0.9F, 1.15F);
        }
        if (player instanceof ServerPlayer sp) {
            SystemNotices.system(sp, NoticeType.ITEM,
                    Component.translatable("notice.projectzero.wyvern.tamed.title"),
                    Component.translatable("notice.projectzero.wyvern.tamed.body"),
                    Component.translatable("notice.projectzero.wyvern.tamed.chat"));
            com.projectzero.guide.GuideService.bump(sp, "wyverns_tamed", 1);
        }
        return true;
    }

    private void enterCalm(@Nullable Player subduer) {
        this.entityData.set(DATA_CALM_TICKS, WyvernRules.TAME_CALM_TICKS);
        this.setTarget(null);
        this.attackController.reset();
        this.getNavigation().stop();
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.sendParticles(ParticleTypes.CLOUD,
                    getX(), getY() + 0.8, getZ(),
                    12, getBbWidth() * 0.4, 0.35, getBbWidth() * 0.4, 0.03);
            sLevel.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_GROWL,
                    SoundSource.NEUTRAL, 0.6F, 1.4F);
        }
        if (subduer instanceof ServerPlayer sp) {
            trustRequired();   // the taming meter shows from the first moment of calm (no chat text)
            alertNearbyWildWyverns(sp);
        }
    }

    /** Nearby wild wyverns within 24 blocks target the player who is taming a young wyvern (§23f). */
    private void alertNearbyWildWyverns(Player tamer) {
        if (tamer.isCreative() || tamer.isSpectator()) return;
        AABB search = this.getBoundingBox().inflate(WyvernRules.WILD_PROTECT_RADIUS);
        List<YoungWyvernEntity> nearby = this.level().getEntitiesOfClass(
                YoungWyvernEntity.class, search,
                other -> other != this && other.isAlive() && !other.isTamed() && !other.isCalm());
        for (YoungWyvernEntity wild : nearby) {
            wild.setTarget(tamer);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean wasCalm = isCalm();
        float prevHealth = this.getHealth();
        boolean hurt = super.hurt(source, amount);
        if (!hurt || this.level().isClientSide()) return hurt;

        Entity attacker = source.getEntity();
        if (!isTamed() && isAlive()) {
            if (wasCalm) {
                this.entityData.set(DATA_TRUST, 0);
                this.entityData.set(DATA_CALM_TICKS, 0);
                this.calmRetryCooldown = WyvernRules.TAME_CALM_RETRY_COOLDOWN;
                if (this.level() instanceof ServerLevel sLevel) {
                    sLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER,
                            getX(), getY() + getBbHeight() * 0.7, getZ(),
                            6, 0.5, 0.4, 0.5, 0.02);
                }
                if (attacker instanceof Player p) {
                    if (!p.isCreative() && !p.isSpectator()) {
                        this.setTarget(p);
                    }
                }
            } else if (!isWildAdult() && calmRetryCooldown <= 0) {
                float threshold = this.getMaxHealth() * WyvernRules.TAME_CALM_HEALTH_FRACTION;
                if (this.getHealth() <= threshold && (prevHealth > threshold || attacker instanceof Player)) {
                    enterCalm(attacker instanceof Player p ? p : null);
                }
            }
        } else if (isTamed() && isSitting() && attacker instanceof LivingEntity living && !isFriendlyTo(living)) {
            setSitting(false);
        }
        return true;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Wild adult wyverns reject all taming food and saddles (§23f).
        if (isWildAdult()) {
            if (!this.level().isClientSide()
                    && (WyvernRules.isTamingMeat(stack) || stack.is(ModItems.WYVERN_SADDLE.get()))) {
                player.displayClientMessage(Component.translatable("notice.projectzero.wyvern.wild_adult_reject")
                        .withStyle(ChatFormatting.RED), true);
                return InteractionResult.CONSUME;
            }
            return super.mobInteract(player, hand);
        }

        // Wild young wyvern: feed raw beast meat while calm to build trust.
        if (!isTamed()) {
            if (WyvernRules.isTamingMeat(stack)) {
                if (this.level().isClientSide()) {
                    return InteractionResult.SUCCESS;
                }
                if (!isCalm()) {
                    player.displayClientMessage(Component.translatable("notice.projectzero.wyvern.too_hostile")
                            .withStyle(ChatFormatting.GRAY), true);
                    return InteractionResult.CONSUME;
                }
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                int nextTrust = trust() + 1;
                int required = trustRequired();
                this.entityData.set(DATA_TRUST, nextTrust);
                this.entityData.set(DATA_CALM_TICKS, WyvernRules.TAME_CALM_TICKS);
                this.heal(WyvernRules.TAME_FEED_HEAL);
                this.level().playSound(null, blockPosition(), SoundEvents.GENERIC_EAT,
                        SoundSource.NEUTRAL, 0.9F, 0.95F + this.random.nextFloat() * 0.15F);
                alertNearbyWildWyverns(player);

                if (nextTrust >= required) {
                    tameTo(player);
                } else {
                    if (this.level() instanceof ServerLevel sLevel) {
                        sLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                                getX(), getY() + getBbHeight() * 0.6, getZ(),
                                7, 0.5, 0.35, 0.5, 0.02);
                    }
                }
                return InteractionResult.CONSUME;
            }
            return super.mobInteract(player, hand);
        }

        // Tamed wyvern interactions (owner only).
        if (!isOwnedBy(player)) {
            return super.mobInteract(player, hand);
        }

        // Feed raw beast meat to heal, keep fed, and speed up growth (§23f).
        if (WyvernRules.isTamingMeat(stack) && hand == InteractionHand.MAIN_HAND) {
            if (this.level().isClientSide()) return InteractionResult.SUCCESS;
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            this.heal(WyvernRules.TAMED_FEED_HEAL);
            this.fedTicks = Math.min(WyvernRules.MAX_FED_TICKS, this.fedTicks + WyvernRules.FED_TICKS_PER_MEAT);
            boolean growing = growthStage() != WyvernGrowthStage.ADULT;
            if (growing) {
                addGrowthTicks(WyvernRules.FEED_GROWTH_BOOST_TICKS, true);
            }
            this.level().playSound(null, blockPosition(), SoundEvents.GENERIC_EAT,
                    SoundSource.NEUTRAL, 0.9F, 1.0F);
            if (this.level() instanceof ServerLevel sLevel) {
                sLevel.sendParticles(ParticleTypes.HEART,
                        getX(), getY() + getBbHeight() * 0.65, getZ(),
                        5, 0.4, 0.3, 0.4, 0.02);
            }
            if (growing) {
                int pct = Math.round(growthProgress() * 100.0F);
                player.displayClientMessage(Component.translatable(
                        "notice.projectzero.wyvern.fed_growth",
                        Component.translatable("wyvern.projectzero.stage." + growthStage().id()), pct)
                        .withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResult.CONSUME;
        }

        // Put saddle on with use (owner only, tamed, not yet saddled).
        if (stack.is(ModItems.WYVERN_SADDLE.get()) && !isSaddled() && hand == InteractionHand.MAIN_HAND) {
            if (this.level().isClientSide()) return InteractionResult.SUCCESS;
            ItemStack equipped = stack.copyWithCount(1);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            setSaddleStack(equipped);
            this.level().playSound(null, blockPosition(), SoundEvents.HORSE_SADDLE,
                    SoundSource.NEUTRAL, 0.9F, 0.95F);
            player.displayClientMessage(Component.translatable("notice.projectzero.wyvern.saddled")
                    .withStyle(ChatFormatting.AQUA), true);
            return InteractionResult.CONSUME;
        }

        // Remove saddle with shears (owner only, saddled).
        if (stack.getItem() instanceof ShearsItem && isSaddled() && hand == InteractionHand.MAIN_HAND) {
            if (this.level().isClientSide()) return InteractionResult.SUCCESS;
            ItemStack removed = saddleStack().copy();
            setSaddleStack(ItemStack.EMPTY);
            if (!removed.isEmpty() && !player.getInventory().add(removed)) {
                this.spawnAtLocation(removed);
            }
            if (!player.getAbilities().instabuild) {
                stack.hurtAndBreak(1, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
            }
            this.level().playSound(null, blockPosition(), SoundEvents.SHEEP_SHEAR,
                    SoundSource.NEUTRAL, 0.9F, 1.0F);
            player.displayClientMessage(Component.translatable("notice.projectzero.wyvern.unsaddled")
                    .withStyle(ChatFormatting.AQUA), true);
            return InteractionResult.CONSUME;
        }

        // Sneak + empty main hand toggles sitting.
        if (player.isShiftKeyDown() && stack.isEmpty() && hand == InteractionHand.MAIN_HAND) {
            if (!this.level().isClientSide()) {
                boolean nextSit = !isSitting();
                setSitting(nextSit);
                player.displayClientMessage(Component.translatable(
                        nextSit ? "notice.projectzero.wyvern.sit" : "notice.projectzero.wyvern.stand")
                        .withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }

        // Sneak + non-empty hand opens the tiny wyvern inventory screen (also opens with E while riding).
        if (player.isShiftKeyDown() && !stack.isEmpty() && hand == InteractionHand.MAIN_HAND) {
            if (!this.level().isClientSide()) {
                openCustomInventoryScreen(player);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }

        // Mount with use (owner only, saddled, not sneaking).
        if (isSaddled() && !this.isVehicle() && hand == InteractionHand.MAIN_HAND) {
            if (!this.level().isClientSide()) {
                setSitting(false);
                setTarget(null);
                player.setYRot(this.getYRot());
                player.setXRot(this.getXRot());
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }

        return super.mobInteract(player, hand);
    }

    // ---- Vanilla rideable & momentum flight (§23f, §23h) ----

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        if (isSaddled() && this.getFirstPassenger() instanceof Player player && isOwnedBy(player)) {
            return player;
        }
        return null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().isEmpty()
                && isSaddled()
                && passenger instanceof Player player
                && isOwnedBy(player);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dimensions, float partialTick) {
        // On the saddle seat between the wing shoulders. The seat top is 27.2 model px above the feet
        // (tools/mobs/wyvern.py saddle) = 1.70 model blocks, about 3 px ahead of the entity centre.
        // The point is in world axes, so it turns with the body; during stunts it also turns around
        // the body's centre so the rider stays on the saddle upside down.
        float v = visualScale();
        float pivot = stuntPivotHeight();
        Vector3f seat = new Vector3f(0.0F, WyvernRules.SEAT_HEIGHT * v - pivot, WyvernRules.SEAT_FORWARD * v);
        if (freeFlight) {
            new Quaternionf(orientO).slerp(orient, partialTick).normalize().transform(seat);
            return new Vec3(seat.x, seat.y + pivot, seat.z);
        }
        float heading = partialTick >= 1.0F ? this.yBodyRot : Mth.rotLerp(partialTick, this.yBodyRotO, this.yBodyRot);
        bodyTilt(partialTick, heading).transform(seat);
        return new Vec3(seat.x, seat.y + pivot, seat.z).yRot(-heading * Mth.DEG_TO_RAD);
    }

    @Override
    protected void tickRidden(Player rider, Vec3 travelVector) {
        super.tickRidden(rider, travelVector);
        if (this.isControlledByLocalInstance()) {
            this.riderLookYaw = rider.getYRot();
            this.riderLookPitch = rider.getXRot();
        }
        if (this.onGround() || this.isInWater()) {
            float yawDelta = Mth.clamp(Mth.wrapDegrees(riderLookYaw - this.getYRot()),
                    -WyvernRidingRules.GROUND_TURN_RATE_DEG, WyvernRidingRules.GROUND_TURN_RATE_DEG);
            this.setRot(this.getYRot() + yawDelta, Mth.clamp(riderLookPitch * 0.35F, -30.0F, 30.0F));
            this.yRotO = this.yBodyRot = this.yHeadRot = this.getYRot();
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 travelVector) {
        float strafe = rider.xxa * 0.5F;
        float forward = rider.zza;
        if (forward < 0.0F) {
            forward *= 0.4F;
        }
        return new Vec3(strafe, 0.0, forward);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        float base = WyvernRidingRules.GROUND_SPEED * (0.92F + 0.08F * growthScale());
        return rider.isSprinting() ? base * 1.25F : base;
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isAlive() && this.getControllingPassenger() instanceof Player rider && this.isControlledByLocalInstance()) {
            travelRiddenWyvern(rider, travelVector);
            return;
        }
        super.travel(travelVector);
    }

    private void travelRiddenWyvern(Player rider, Vec3 travelVector) {
        airspeedO = airspeed;
        bankO = bank;
        climbO = climb;
        orientO.set(orient);
        tiltPitchO = tiltPitch;
        tiltRollO = tiltRoll;

        boolean jumpJustPressed = riderFlapHeld && !prevJumpHeld;
        prevJumpHeld = riderFlapHeld;

        // Reconcile local stamina gently toward server stamina to prevent drift.
        float serverStamina = this.entityData.get(DATA_FLIGHT_STAMINA);
        if (Math.abs(clientStamina - serverStamina) > 10.0F) {
            clientStamina = Mth.lerp(0.25F, clientStamina, serverStamina);
        }

        // Ground tolerance: a slow wyvern a hair above the ground (a step, a slab, server jitter) counts as
        // standing, so it never drops into the glide code that keeps moving forward.
        boolean grounded = this.onGround() || this.isInWater()
                || (this.getDeltaMovement().y <= 0.0 && airspeed < 0.35 && nearGroundOrWater(0.2));
        if (grounded) {
            leaveFreeFlightSoft(rider);
            // Landing transition from air: start grace window if rider was holding sneak to brake.
            if (wasBrakingInAir && riderBrakeHeld) {
                landingGraceTicks = WyvernRidingRules.LANDING_DISMOUNT_GRACE_TICKS;
            }
            if (!riderBrakeHeld) {
                wasBrakingInAir = false;
            }
            if (landingGraceTicks > 0) landingGraceTicks--;

            airspeed = Mth.lerp(0.35, airspeed, 0.0);
            flightPitch = Mth.lerp(0.22F, flightPitch, 0.0F);
            tiltPitch = Mth.lerp(0.22F, tiltPitch, 0.0F);
            tiltRoll = Mth.lerp(0.22F, tiltRoll, 0.0F);
            bank = Mth.lerp(0.25F, bank, 0.0F);
            if (Math.abs(tiltPitch) < 0.15F) tiltPitch = 0.0F;
            if (Math.abs(tiltRoll) < 0.15F) tiltRoll = 0.0F;
            orient.slerp(new Quaternionf().rotationY(-this.getYRot() * Mth.DEG_TO_RAD), 0.25F).normalize();
            climb = 0.0F;
            clientFlapping = false;
            clientStamina = Math.min(WyvernRidingRules.MAX_FLIGHT_STAMINA,
                    clientStamina + WyvernRidingRules.STAMINA_REGEN_GROUND);

            // Water: float with the back above the surface and paddle; the wings beat on the water.
            if (this.isInWater()) {
                double depth = this.getFluidHeight(FluidTags.WATER);
                double floatLine = 0.85 * growthScale();
                Vec3 dm = this.getDeltaMovement();
                if (depth > floatLine) {
                    this.setDeltaMovement(dm.x, Math.min(dm.y + 0.05, 0.14), dm.z);
                } else if (dm.y < 0.0) {
                    this.setDeltaMovement(dm.x, dm.y * 0.5, dm.z);
                }
            }

            // Jump to take off (adults, also from water) or hop-glide (young/juvenile).
            if (jumpJustPressed) {
                if (canFly() && clientStamina >= WyvernRidingRules.TAKEOFF_STAMINA_COST) {
                    clientStamina = Math.max(0.0F, clientStamina - WyvernRidingRules.TAKEOFF_STAMINA_COST);
                    airspeed = Math.max(airspeed, WyvernRidingRules.ADULT_TAKEOFF_SPEED);
                    if (this.isInWater()) {
                        splash(18);
                    }
                    flightPitch = Mth.clamp(riderLookPitch, -35.0F, 15.0F);
                    float rad = this.getYRot() * Mth.DEG_TO_RAD;
                    double vx = -Mth.sin(rad) * airspeed;
                    double vz = Mth.cos(rad) * airspeed;
                    this.setDeltaMovement(vx, WyvernRidingRules.ADULT_TAKEOFF_LIFT, vz);
                    this.hasImpulse = true;
                    this.setOnGround(false);
                    clientFlapping = true;
                    playLocalFlapSound(0.85F);
                    this.move(MoverType.SELF, this.getDeltaMovement());
                    return;
                } else if (!canFly() && !this.isInWater()) {
                    double hopLift = growthStage() == WyvernGrowthStage.JUVENILE
                            ? WyvernRidingRules.JUVENILE_HOP_LIFT
                            : WyvernRidingRules.YOUNG_HOP_LIFT;
                    double glideSpeed = growthStage() == WyvernGrowthStage.JUVENILE
                            ? WyvernRidingRules.JUVENILE_GLIDE_SPEED
                            : WyvernRidingRules.YOUNG_GLIDE_SPEED;
                    float rad = this.getYRot() * Mth.DEG_TO_RAD;
                    airspeed = glideSpeed;
                    this.setDeltaMovement(-Mth.sin(rad) * glideSpeed * 0.7, hopLift, Mth.cos(rad) * glideSpeed * 0.7);
                    this.hasImpulse = true;
                    this.setOnGround(false);
                    playLocalFlapSound(1.2F);
                    this.move(MoverType.SELF, this.getDeltaMovement());
                    return;
                }
            }

            // Standard 4-legged ground walk/run through vanilla rideable travel.
            super.travel(travelVector);
            return;
        }

        // ---- AIRBORNE ----
        if (riderBrakeHeld) {
            wasBrakingInAir = true;
        }

        // A short drop (off a ledge, down a slope) is just a fall on its legs, never a switch into flight.
        // The wings open when you press Space or the ground is more than a few blocks below.
        if (!freeFlight && airspeed < WyvernRidingRules.LEDGE_FALL_MAX_SPEED && !riderFlapHeld
                && nearGroundOrWater(WyvernRidingRules.LEDGE_FALL_BLOCKS * Math.max(1.0F, growthScale()))) {
            super.travel(travelVector);
            return;
        }

        if (!canFly()) {
            // Young & juvenile: short controlled glide only (cannot flap to gain height).
            tickYoungGlide(rider);
            return;
        }

        // ---- ADULT FREE FLIGHT ----
        if (rider.zza < 0.0F && !riderBrakeHeld) {
            if (freeFlight) {
                // Upside down, on a knife edge or in a steep dive, S first rights the body: a half-roll onto
                // its belly and a pull-out to the horizon, wings spread. Then it flares (owner 2026-12-19).
                if (!hoverTransition && (recovering || com.projectzero.mobs.flight.FlightFeel.needsRecovery(orient))) {
                    if (tickRecovery(rider)) return;
                }
                if (!hoverTransition) {
                    hoverTransition = true;
                    hoverTransitionTicks = 0;
                    hoverStartSpeed = airspeed;
                }
                tickHoverFlareTransition(rider);
                return;
            }
            hoverTransition = false;
            hoverTransitionTicks = 0;
            tickAdultHover(rider);
            return;
        }
        if (riderBrakeHeld && freeFlight
                && (recovering || com.projectzero.mobs.flight.FlightFeel.needsRecovery(orient))) {
            if (tickRecovery(rider)) return;
        }
        recovering = false;
        if (hoverTransition) {
            // Player released S or pressed W mid-flare: seamlessly resume free flight from current attitude.
            hoverTransition = false;
            hoverTransitionTicks = 0;
        }
        if (!freeFlight) {
            // Enter free flight smoothly from the current heading, pitch, roll and rider view.
            freeFlight = true;
            orient.rotationY(-this.getYRot() * Mth.DEG_TO_RAD)
                    .rotateX(flightPitch * Mth.DEG_TO_RAD)
                    .rotateZ(tiltRoll * Mth.DEG_TO_RAD)
                    .normalize();
            orientO.set(orient);
            aim.rotationY(-rider.getYRot() * Mth.DEG_TO_RAD)
                    .rotateX(rider.getXRot() * Mth.DEG_TO_RAD)
                    .normalize();
            yawVel = pitchVel = rollVel = 0.0F;
        }
        double prevSpeed = airspeed;
        if (airspeed < WyvernRidingRules.MIN_FLIGHT_SPEED) {
            airspeed = Math.max(airspeed, getDeltaMovement().length());
            if (airspeed < WyvernRidingRules.MIN_FLIGHT_SPEED) {
                airspeed = WyvernRidingRules.MIN_FLIGHT_SPEED;
            }
        }
        float speedFrac = (float) Mth.clamp(
                (airspeed - WyvernRidingRules.MIN_FLIGHT_SPEED)
                        / (WyvernRidingRules.MAX_DIVE_SPEED - WyvernRidingRules.MIN_FLIGHT_SPEED),
                0.0, 1.0);

        // Look to steer: find where the rider looks in the wyvern's own frame and turn toward it
        // with momentum (a spring on the turn rates), so it settles on a heading and holds it.
        float rateScale = 1.0F - 0.3F * speedFrac;
        Vector3f look = new Quaternionf(orient).conjugate().transform(aim.transform(new Vector3f(0, 0, 1)));
        float errLeft, errUp;   // + = the look is to the left / above
        if (look.z < 0.0F && Math.abs(look.y) >= Math.abs(look.x)) {
            // Looking back over the top (or under): pull through in pitch, which flies a loop.
            errUp = (float) Math.toDegrees(Math.atan2(look.y, look.z));
            errLeft = (float) Math.toDegrees(Math.atan2(look.x, Math.abs(look.y)));
        } else {
            errLeft = (float) Math.toDegrees(Math.atan2(look.x, look.z));
            errUp = (float) Math.toDegrees(Math.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)));
        }
        // Ease in and out (owner 2026-12-19: turns felt "rigid like a robot input"): the asked-for rate
        // saturates softly, the air gives less authority when slow, and the turn builds and dies at a limit.
        float auth = com.projectzero.mobs.flight.FlightFeel.authority(airspeed, WyvernRidingRules.CRUISE_SPEED);
        float wantYaw = com.projectzero.mobs.flight.FlightFeel.shapeRate(errLeft, WyvernRidingRules.STEER_GAIN,
                WyvernRidingRules.STEER_YAW_RATE_DEG * rateScale * auth);
        float wantPitch = com.projectzero.mobs.flight.FlightFeel.shapeRate(-errUp, WyvernRidingRules.STEER_GAIN,
                WyvernRidingRules.STEER_PITCH_RATE_DEG * rateScale * auth);
        if (riderBrakeHeld) {
            wantPitch = Mth.clamp(wantPitch, -2.0F, 2.0F);
        }
        float accel = com.projectzero.mobs.flight.FlightFeel.TURN_ACCEL_DEG * auth;
        yawVel = com.projectzero.mobs.flight.FlightFeel.easeRate(yawVel, wantYaw, WyvernRidingRules.STEER_INERTIA, accel);
        pitchVel = com.projectzero.mobs.flight.FlightFeel.easeRate(pitchVel, wantPitch, WyvernRidingRules.STEER_INERTIA, accel);
        orient.rotateY(yawVel * Mth.DEG_TO_RAD);
        orient.rotateX(pitchVel * Mth.DEG_TO_RAD);
        // Rough air: gusts bump the pitch and roll a little; the steering above settles it again.
        org.joml.Vector3f bump = com.projectzero.mobs.flight.FlightFeel.bumps(this.level(), this.position(),
                this.getId(), airspeed, 1.0F);
        orient.rotateX(bump.x * Mth.DEG_TO_RAD);
        orient.rotateZ(bump.y * Mth.DEG_TO_RAD);
        orient.rotateY(bump.z * Mth.DEG_TO_RAD);
        turnRate += (Mth.clamp(Math.abs(yawVel) / WyvernRidingRules.STEER_YAW_RATE_DEG + Math.abs(pitchVel)
                / WyvernRidingRules.STEER_PITCH_RATE_DEG * 0.6F, 0F, 1F) - turnRate) * 0.2F;

        // Roll: keep the back toward the rider's view "up" (A/D roll that view, see turnAimRoll), plus a
        // lean into turns. Rotate viewUp by lean in axis-angle space so roll error always takes the
        // shortest wrap-free arc and never snaps backward when upside down and rolling continuously.
        Vector3f nose = orient.transform(new Vector3f(0, 0, 1));
        Vector3f back = orient.transform(new Vector3f(0, 1, 0));
        Vector3f viewUp = aim.transform(new Vector3f(0, 1, 0));
        viewUp.sub(new Vector3f(nose).mul(viewUp.dot(nose)));   // onto the plane across the nose
        float wantRoll;
        if (viewUp.lengthSquared() > 1.0E-4F) {
            viewUp.normalize();
            float lean = Mth.clamp(-yawVel * WyvernRidingRules.STEER_BANK_PER_DEG, -WyvernRidingRules.STEER_MAX_BANK_DEG,
                    WyvernRidingRules.STEER_MAX_BANK_DEG);
            Vector3f desiredUp = new Quaternionf().fromAxisAngleRad(nose, lean * Mth.DEG_TO_RAD)
                    .transform(new Vector3f(viewUp));
            float rollErr = (float) Math.toDegrees(Math.atan2(
                    new Vector3f(back).cross(desiredUp).dot(nose), back.dot(desiredUp)));
            // If rolling rapidly near ±180°, keep turning in the current roll direction instead of flipping.
            if (Math.abs(rollErr) > 165.0F && Math.abs(rollVel) > 1.0F) {
                rollErr = Math.copySign(Math.abs(rollErr), rollVel);
            }
            wantRoll = Mth.clamp(rollErr * 0.35F, -WyvernRidingRules.FREE_ROLL_RATE_DEG * 1.4F,
                    WyvernRidingRules.FREE_ROLL_RATE_DEG * 1.4F);
        } else {
            wantRoll = 0.0F;
        }
        rollVel = com.projectzero.mobs.flight.FlightFeel.easeRate(rollVel, wantRoll, 0.3F,
                com.projectzero.mobs.flight.FlightFeel.ROLL_ACCEL_DEG * auth);
        orient.rotateZ(rollVel * Mth.DEG_TO_RAD);

        // The view is never levelled for you (owner: hold it like a jet in GTA V); A/D roll the view itself.
        if (riderBrakeHeld) {
            // Sneak = flare: pull level, brake, and settle down to land.
            Quaternionf level = new Quaternionf().rotationY(-headingOf(orient) * Mth.DEG_TO_RAD)
                    .rotateX(-8.0F * Mth.DEG_TO_RAD);
            orient.slerp(level, 0.15F);
        }
        orient.normalize();

        Vector3f fwd = orient.transform(new Vector3f(0, 0, 1));
        float heading = headingOf(orient);
        float[] t2 = tiltOf(orient);
        tiltPitch = t2[0];
        tiltRoll = t2[1];
        flightPitch = tiltPitch;
        this.setRot(heading, Mth.clamp(tiltPitch, -90.0F, 90.0F));
        this.yBodyRot = heading;
        this.yHeadRot = heading;
        bank = 0.0F;   // the whole body rolls now; no extra model bank

        // Energy conversion: diving converts height -> speed; climbing spends speed.
        float sinPitch = -fwd.y;   // > 0 diving, < 0 climbing
        boolean canFlapNow = riderFlapHeld && !riderBrakeHeld && clientStamina > 0.0F;
        clientFlapping = canFlapNow;

        double vertAdjust;
        if (riderBrakeHeld) {
            airspeed *= WyvernRidingRules.BRAKE_SPEED_DRAG;
            if (airspeed < 0.08) airspeed = 0.08;
            vertAdjust = -WyvernRidingRules.BRAKE_FLARE_SINK;
            clientStamina = Math.min(WyvernRidingRules.MAX_FLIGHT_STAMINA,
                    clientStamina + WyvernRidingRules.STAMINA_REGEN_GLIDE);
        } else {
            if (sinPitch > 0.05F) {
                airspeed += sinPitch * WyvernRidingRules.DIVE_SPEED_GAIN;
            } else if (sinPitch < -0.05F) {
                airspeed -= (-sinPitch) * WyvernRidingRules.CLIMB_SPEED_COST;
            }
            // Lift comes from the wings and grows with speed: at cruise it holds height in level flight,
            // faster it climbs a little, slower it sinks. It pushes along the back, so on its back it sinks.
            Vector3f up = orient.transform(new Vector3f(0, 1, 0));
            double lift = Math.min(airspeed * airspeed, 1.6) * WyvernRidingRules.LIFT_PER_SPEED2;
            boolean cruising = !canFlapNow && rider.zza > 0.0F && airspeed < WyvernRidingRules.CRUISE_SPEED
                    && clientStamina > 0.0F;
            if (cruising) {
                // W keeps it beating gently to hold cruise speed (cheap on stamina).
                clientFlapping = true;
                clientStamina = Math.max(0.0F, clientStamina - WyvernRidingRules.STAMINA_DRAIN_CRUISE);
                airspeed = Math.min(WyvernRidingRules.CRUISE_SPEED, airspeed + WyvernRidingRules.FLAP_THRUST * 0.6);
                if (++flapSoundTicks >= WyvernRidingRules.FLAP_SOUND_INTERVAL + 6) {
                    flapSoundTicks = 0;
                    playLocalFlapSound(0.8F);
                }
            }
            if (canFlapNow) {
                clientStamina = Math.max(0.0F, clientStamina - WyvernRidingRules.STAMINA_DRAIN_FLAP);
                if (airspeed < WyvernRidingRules.FLAP_SPEED_CAP) {
                    airspeed = Math.min(WyvernRidingRules.FLAP_SPEED_CAP, airspeed + WyvernRidingRules.FLAP_THRUST);
                }
                vertAdjust = (WyvernRidingRules.FLAP_LIFT + lift - WyvernRidingRules.FLIGHT_GRAVITY) * up.y;
                if (++flapSoundTicks >= WyvernRidingRules.FLAP_SOUND_INTERVAL) {
                    flapSoundTicks = 0;
                    playLocalFlapSound(0.85F + speedFrac * 0.15F);
                }
            } else {
                if (!cruising) {
                    flapSoundTicks = WyvernRidingRules.FLAP_SOUND_INTERVAL - 2;
                    clientStamina = Math.min(WyvernRidingRules.MAX_FLIGHT_STAMINA,
                            clientStamina + WyvernRidingRules.STAMINA_REGEN_GLIDE);
                }
                double bleed = airspeed > WyvernRidingRules.CRUISE_SPEED
                        ? WyvernRidingRules.GLIDE_BLEED_ABOVE_CRUISE
                        : WyvernRidingRules.GLIDE_BLEED_LEVEL;
                airspeed = Math.max(WyvernRidingRules.MIN_FLIGHT_SPEED, airspeed - bleed);
                double stallPenalty = airspeed < (WyvernRidingRules.MIN_FLIGHT_SPEED + 0.12)
                        ? WyvernRidingRules.STALL_EXTRA_SINK
                        : 0.0;
                vertAdjust = (lift * up.y) - WyvernRidingRules.FLIGHT_GRAVITY - stallPenalty;
            }
            airspeed = Mth.clamp(airspeed, WyvernRidingRules.MIN_FLIGHT_SPEED, WyvernRidingRules.MAX_DIVE_SPEED);
        }

        // Banked and pulled turns bleed speed.
        float turnFrac = Mth.clamp(Math.abs(yawVel) / WyvernRidingRules.STEER_YAW_RATE_DEG
                + Math.abs(pitchVel) / WyvernRidingRules.STEER_PITCH_RATE_DEG * 0.5F, 0F, 1F);
        airspeed = Math.max(WyvernRidingRules.MIN_FLIGHT_SPEED * 0.5,
                com.projectzero.mobs.flight.FlightFeel.inducedDrag(airspeed, turnFrac));

        double vx = fwd.x * airspeed;
        double vz = fwd.z * airspeed;
        double vy = Mth.clamp(fwd.y * airspeed + vertAdjust,
                -WyvernRidingRules.MAX_DIVE_VY, WyvernRidingRules.MAX_DIVE_SPEED);
        if (riderBrakeHeld) {
            vy = Mth.lerp(0.35, this.getDeltaMovement().y, -WyvernRidingRules.BRAKE_FLARE_SINK);
        }
        // Momentum: the flight path swings onto the nose a little behind it, and the wind drifts it.
        Vec3 path = com.projectzero.mobs.flight.FlightFeel.carry(this.getDeltaMovement(), new Vec3(vx, vy, vz),
                airspeed, WyvernRidingRules.MAX_DIVE_SPEED)
                .add(com.projectzero.mobs.flight.WindField.drift(this.level(), this.position()));
        vx = path.x;
        vy = path.y;
        vz = path.z;

        climb = (float) vy;
        this.setDeltaMovement(vx, vy, vz);
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.calculateEntityAnimation(false);
        skimWater(airspeed);

        // Client-side immediate stop on high-speed wall hit (server applies damage).
        if (this.horizontalCollision && prevSpeed >= WyvernRidingRules.WALL_CRASH_SPEED) {
            airspeed = 0.0;
            this.setDeltaMovement(-vx * 0.25, Math.min(0.1, vy), -vz * 0.25);
        }
    }

    /** Heading (Minecraft yaw, degrees) of an orientation's nose; keeps the old one when pointing straight up/down. */
    private float headingOf(Quaternionf q) {
        Vector3f f = q.transform(new Vector3f(0, 0, 1));
        if (f.x * f.x + f.z * f.z < 1.0E-4F) {
            // Nose straight up or down: use the back (or belly) direction instead.
            Vector3f u = q.transform(new Vector3f(0, 1, 0));
            float sign = f.y > 0 ? 1.0F : -1.0F;
            return (float) Math.toDegrees(Math.atan2(sign * u.x, -sign * u.z));
        }
        return (float) Math.toDegrees(Math.atan2(-f.x, f.z));
    }

    /** Pitch and roll (degrees) of an orientation relative to its own heading: q = Ry(-heading) Rx(pitch) Rz(roll). */
    private float[] tiltOf(Quaternionf q) {
        float heading = headingOf(q);
        Quaternionf r = new Quaternionf().rotationY(heading * Mth.DEG_TO_RAD).mul(q);
        // r = Rx(pitch) Rz(roll) (heading removed): the nose gives the pitch, then the left wing the roll.
        Vector3f f = r.transform(new Vector3f(0, 0, 1));
        float pitch = (float) Math.atan2(-f.y, f.z);
        Vector3f x = new Quaternionf().rotationX(-pitch).mul(r).transform(new Vector3f(1, 0, 0));
        float roll = (float) Math.toDegrees(Math.atan2(x.y, x.x));
        pitch = (float) Math.toDegrees(pitch);
        return new float[]{pitch, roll};
    }

    /**
     * S or Shift while upside down, on a knife edge or in a steep dive (owner 2026-12-19: "what if we're upside
     * down and pressed S to glide"): the wings spread, the body half-rolls onto its belly the short way round and
     * pulls out to the horizon in its own frame, carrying its speed through the arc, and the view follows. Returns
     * false once it is upright and level, so the caller goes on into the flare.
     */
    private boolean tickRecovery(Player rider) {
        if (!com.projectzero.mobs.flight.FlightFeel.needsRecovery(orient)
                && com.projectzero.mobs.flight.FlightFeel.uprightness(orient) > 0.75F) {
            recovering = false;
            return false;
        }
        recovering = true;
        hoverTransition = false;
        hoverTransitionTicks = 0;
        float auth = com.projectzero.mobs.flight.FlightFeel.authority(airspeed, WyvernRidingRules.CRUISE_SPEED);
        float[] rates = {yawVel, pitchVel, rollVel};
        com.projectzero.mobs.flight.FlightFeel.recoverStep(orient, rates, auth);
        yawVel = rates[0];
        pitchVel = rates[1];
        rollVel = rates[2];
        // the rider's view rides along, so nothing yanks back when the flare starts
        aim.slerp(orient, 0.18F).normalize();
        turnRate += (Mth.clamp(Math.abs(pitchVel) / WyvernRidingRules.STEER_PITCH_RATE_DEG, 0F, 1F) - turnRate) * 0.2F;

        Vector3f fwd = orient.transform(new Vector3f(0, 0, 1));
        Vector3f up = orient.transform(new Vector3f(0, 1, 0));
        float heading = headingOf(orient);
        float[] t2 = tiltOf(orient);
        tiltPitch = t2[0];
        tiltRoll = t2[1];
        flightPitch = tiltPitch;
        this.setRot(heading, Mth.clamp(tiltPitch, -90.0F, 90.0F));
        this.yBodyRot = heading;
        this.yHeadRot = heading;
        bank = 0.0F;

        // spread wings: a dive still trades height for speed, a climb spends it, and the air brakes a little
        float sinPitch = -fwd.y;
        if (sinPitch > 0.05F) airspeed += sinPitch * WyvernRidingRules.DIVE_SPEED_GAIN * 0.7;
        else if (sinPitch < -0.05F) airspeed -= -sinPitch * WyvernRidingRules.CLIMB_SPEED_COST;
        airspeed = Mth.clamp(airspeed * 0.985, WyvernRidingRules.MIN_FLIGHT_SPEED, WyvernRidingRules.MAX_DIVE_SPEED);
        double lift = Math.min(airspeed * airspeed, 1.6) * WyvernRidingRules.LIFT_PER_SPEED2;
        double vertAdjust = lift * up.y - WyvernRidingRules.FLIGHT_GRAVITY;
        clientFlapping = false;
        clientStamina = Math.min(WyvernRidingRules.MAX_FLIGHT_STAMINA, clientStamina + WyvernRidingRules.STAMINA_REGEN_GLIDE);
        Vec3 target = new Vec3(fwd.x * airspeed,
                Mth.clamp(fwd.y * airspeed + vertAdjust, -WyvernRidingRules.MAX_DIVE_VY, WyvernRidingRules.MAX_DIVE_SPEED),
                fwd.z * airspeed);
        Vec3 path = com.projectzero.mobs.flight.FlightFeel.carry(this.getDeltaMovement(), target, airspeed,
                WyvernRidingRules.MAX_DIVE_SPEED).add(com.projectzero.mobs.flight.WindField.drift(this.level(), this.position()));
        climb = (float) path.y;
        this.setDeltaMovement(path);
        this.move(MoverType.SELF, path);
        this.calculateEntityAnimation(false);
        skimWater(airspeed);
        return true;
    }

    /** True while S or Shift is righting the body before the flare. */
    public boolean isRecovering() {
        return recovering;
    }

    /**
     * Blended S-brake transition from free flight into hover: flares nose up, spreads wings,
     * bleeds airspeed with an ease-out curve, and slerps orientation + aim gently toward level
     * without snapping. Only enters hover once speed is low.
     */
    private void tickHoverFlareTransition(Player rider) {
        hoverTransitionTicks++;
        float t = Mth.clamp(hoverTransitionTicks / (float) WyvernRidingRules.HOVER_TRANSITION_TICKS, 0.0F, 1.0F);
        float easeOut = 1.0F - (1.0F - t) * (1.0F - t);
        airspeed = Math.max(0.0, Mth.lerp(easeOut, hoverStartSpeed, 0.10));

        float heading = headingOf(orient);
        float flarePitch = WyvernRidingRules.FLARE_PITCH_UP_DEG * (1.0F - t * 0.75F);
        Quaternionf levelFlare = new Quaternionf()
                .rotationY(-heading * Mth.DEG_TO_RAD)
                .rotateX(flarePitch * Mth.DEG_TO_RAD);
        orient.slerp(levelFlare, WyvernRidingRules.HOVER_ORIENT_SLERP).normalize();

        // Gently level the view roll during this S-brake transition ONLY (never during normal free flight),
        // preserving the player's viewing yaw and pitch so nothing snaps when hover begins.
        Vector3f af = aim.transform(new Vector3f(0, 0, 1));
        float aimYaw = headingOf(aim);
        float aimPitch = (float) Math.toDegrees(Math.asin(Mth.clamp(-af.y, -1.0F, 1.0F)));
        Quaternionf levelAim = new Quaternionf()
                .rotationY(-aimYaw * Mth.DEG_TO_RAD)
                .rotateX(Mth.clamp(aimPitch, -70.0F, 70.0F) * Mth.DEG_TO_RAD);
        aim.slerp(levelAim, WyvernRidingRules.HOVER_ORIENT_SLERP).normalize();

        yawVel *= 0.75F;
        pitchVel *= 0.75F;
        rollVel *= 0.75F;
        turnRate *= 0.85F;

        float[] t2 = tiltOf(orient);
        tiltPitch = t2[0];
        tiltRoll = t2[1];
        flightPitch = tiltPitch;
        float newHeading = headingOf(orient);
        this.setRot(newHeading, Mth.clamp(tiltPitch, -90.0F, 90.0F));
        this.yBodyRot = newHeading;
        this.yHeadRot = newHeading;
        bank = 0.0F;

        Vector3f fwd = orient.transform(new Vector3f(0, 0, 1));
        double vx = fwd.x * airspeed;
        double vz = fwd.z * airspeed;
        double targetVy = (riderFlapHeld && clientStamina > 0.0F)
                ? WyvernRidingRules.HOVER_RISE
                : Mth.lerp(t, 0.04, -WyvernRidingRules.HOVER_SINK);
        double vy = Mth.lerp(0.25, this.getDeltaMovement().y, targetVy);
        // the body keeps some of its old path for a moment instead of turning on a dime
        Vec3 dmPrev = this.getDeltaMovement();
        vx = Mth.lerp(0.35, dmPrev.x, vx);
        vz = Mth.lerp(0.35, dmPrev.z, vz);
        clientFlapping = true;
        if (++flapSoundTicks >= WyvernRidingRules.FLAP_SOUND_INTERVAL + 2) {
            flapSoundTicks = 0;
            playLocalFlapSound(0.78F);
        }
        climb = (float) vy;
        this.setDeltaMovement(vx, vy, vz);
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.calculateEntityAnimation(false);
        skimWater(airspeed);

        boolean slowEnough = airspeed <= WyvernRidingRules.HOVER_ENTER_SPEED
                && hoverTransitionTicks >= (WyvernRidingRules.HOVER_TRANSITION_TICKS / 2);
        if (slowEnough || hoverTransitionTicks >= WyvernRidingRules.HOVER_TRANSITION_TICKS) {
            leaveFreeFlightSoft(rider);
        }
    }

    /** Leaves free flight cleanly without resetting orientation or snapping the rider's view. */
    private void leaveFreeFlightSoft(Player rider) {
        if (freeFlight) {
            Vector3f af = aim.transform(new Vector3f(0, 0, 1));
            float aimYaw = headingOf(aim);
            float aimPitch = Mth.clamp((float) Math.toDegrees(Math.asin(Mth.clamp(-af.y, -1.0F, 1.0F))), -80.0F, 80.0F);
            rider.setYRot(aimYaw);
            rider.yRotO = aimYaw;
            rider.setXRot(aimPitch);
            rider.xRotO = aimPitch;
            riderLookYaw = aimYaw;
            riderLookPitch = aimPitch;
        }
        freeFlight = false;
        hoverTransition = false;
        hoverTransitionTicks = 0;
        yawVel = pitchVel = rollVel = 0.0F;
        turnRate = 0.0F;
    }

    /** Back to normal riding: hard reset only used on dismount or external state clear. */
    private void leaveFreeFlight() {
        if (freeFlight) {
            flightPitch = 0.0F;
        }
        freeFlight = false;
        hoverTransition = false;
        hoverTransitionTicks = 0;
        orient.rotationY(-this.getYRot() * Mth.DEG_TO_RAD);
        orientO.set(orient);
        tiltPitch = tiltPitchO = 0.0F;
        tiltRoll = tiltRollO = 0.0F;
        yawVel = pitchVel = rollVel = 0.0F;
        turnRate = 0.0F;
    }

    private void tickYoungGlide(Player rider) {
        boolean juvenile = growthStage() == WyvernGrowthStage.JUVENILE;
        double maxSpeed = juvenile ? WyvernRidingRules.JUVENILE_GLIDE_SPEED : WyvernRidingRules.YOUNG_GLIDE_SPEED;
        double sink = juvenile ? WyvernRidingRules.JUVENILE_GLIDE_SINK : WyvernRidingRules.YOUNG_GLIDE_SINK;
        if (riderBrakeHeld) {
            maxSpeed *= 0.45;
            sink = WyvernRidingRules.BRAKE_FLARE_SINK;
        }

        float yawDelta = Mth.clamp(Mth.wrapDegrees(riderLookYaw - this.getYRot()), -8.0F, 8.0F);
        float newYaw = this.getYRot() + yawDelta;
        this.setRot(newYaw, 6.0F);
        this.yBodyRot = newYaw;
        this.yHeadRot = newYaw;

        float targetBank = Mth.clamp(yawDelta * 3.0F, -22.0F, 22.0F);
        bank += (targetBank - bank) * WyvernRidingRules.BANK_SMOOTH;
        clientFlapping = false;

        // Forward input keeps the glide going; letting go slows it, back stalls it to a near-vertical drop.
        double target = rider.zza > 0.0F ? maxSpeed : rider.zza < 0.0F ? 0.0 : maxSpeed * 0.3;
        airspeed = Mth.lerp(0.12, airspeed, target);
        float yawRad = newYaw * Mth.DEG_TO_RAD;
        double vx = -Mth.sin(yawRad) * airspeed;
        double vz = Mth.cos(yawRad) * airspeed;
        double vy = Math.max(this.getDeltaMovement().y - 0.035, -sink);
        climb = (float) vy;

        this.setDeltaMovement(vx, vy, vz);
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.calculateEntityAnimation(false);
    }

    /** Adult hover (hold back in the air): brakes to a stop and holds height; jump flaps upward. */
    private void tickAdultHover(Player rider) {
        float yawDelta = Mth.clamp(Mth.wrapDegrees(riderLookYaw - this.getYRot()),
                -WyvernRidingRules.TURN_RATE_LOW_SPEED_DEG, WyvernRidingRules.TURN_RATE_LOW_SPEED_DEG);
        float newYaw = this.getYRot() + yawDelta;
        flightPitch = Mth.lerp(0.2F, flightPitch, 0.0F);
        tiltPitch = Mth.lerp(0.22F, tiltPitch, 0.0F);
        tiltRoll = Mth.lerp(0.22F, tiltRoll, 0.0F);
        if (Math.abs(tiltPitch) < 0.15F) tiltPitch = 0.0F;
        if (Math.abs(tiltRoll) < 0.15F) tiltRoll = 0.0F;
        this.setRot(newYaw, flightPitch);
        this.yBodyRot = newYaw;
        this.yHeadRot = newYaw;
        bank += (Mth.clamp(yawDelta * 2.0F, -15.0F, 15.0F) - bank) * WyvernRidingRules.BANK_SMOOTH;

        airspeed = Math.max(0.0, airspeed * WyvernRidingRules.HOVER_SPEED_DRAG);
        float yawRad = newYaw * Mth.DEG_TO_RAD;
        double sideIn = rider.xxa * WyvernRidingRules.HOVER_STRAFE_SPEED;
        double vx = -Mth.sin(yawRad) * airspeed + Mth.cos(yawRad) * sideIn;
        double vz = Mth.cos(yawRad) * airspeed + Mth.sin(yawRad) * sideIn;
        // hovering bodies drift: ease into the strafe and let the wind push a little
        Vec3 drift = com.projectzero.mobs.flight.WindField.drift(this.level(), this.position()).scale(0.6);
        vx = Mth.lerp(0.2, this.getDeltaMovement().x, vx + drift.x);
        vz = Mth.lerp(0.2, this.getDeltaMovement().z, vz + drift.z);
        double dy = this.getDeltaMovement().y;
        double vy;
        boolean flapUp = riderFlapHeld && clientStamina > 0.0F;
        if (flapUp) {
            clientStamina = Math.max(0.0F, clientStamina - WyvernRidingRules.STAMINA_DRAIN_FLAP);
            vy = Mth.lerp(0.25, dy, WyvernRidingRules.HOVER_RISE);
        } else {
            vy = Mth.lerp(0.25, dy, -WyvernRidingRules.HOVER_SINK);
        }
        clientFlapping = true;
        if (++flapSoundTicks >= WyvernRidingRules.FLAP_SOUND_INTERVAL + 4) {
            flapSoundTicks = 0;
            playLocalFlapSound(0.8F);
        }
        climb = (float) vy;
        this.setDeltaMovement(vx, vy, vz);
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.calculateEntityAnimation(false);
        skimWater(0.6);
    }

    /** Spray off the water when flying fast and low over it (client side, controlling rider). */
    private void skimWater(double speed) {
        if (!this.level().isClientSide() || speed < 0.45) return;
        BlockPos.MutableBlockPos pos = this.blockPosition().mutable();
        for (int i = 0; i < 4; i++) {
            pos.move(0, -1, 0);
            if (!this.level().getFluidState(pos).is(FluidTags.WATER)) continue;
            if (!this.level().getBlockState(pos.above()).isAir()) return;
            double surface = pos.getY() + 1.0;
            float yawRad = this.getYRot() * Mth.DEG_TO_RAD;
            for (int k = 0; k < 3 + (int) (speed * 4); k++) {
                double off = (this.random.nextDouble() - 0.5) * this.getBbWidth() * 1.6;
                double px = this.getX() + Mth.cos(yawRad) * off;
                double pz = this.getZ() + Mth.sin(yawRad) * off;
                this.level().addParticle(ParticleTypes.SPLASH, px, surface, pz, 0.0, 0.2, 0.0);
                if (i <= 1) {
                    // low enough to plough the surface: a wake thrown up behind it
                    Vec3 dm = this.getDeltaMovement();
                    this.level().addParticle(ParticleTypes.CLOUD, px - dm.x * 2.0, surface + 0.2, pz - dm.z * 2.0,
                            -dm.x * 0.1, 0.06, -dm.z * 0.1);
                    this.level().addParticle(ParticleTypes.FISHING, px, surface, pz, 0.0, 0.0, 0.0);
                }
                if (i == 0 && this.random.nextInt(3) == 0) {
                    this.level().addParticle(ParticleTypes.BUBBLE_POP, px, surface + 0.1, pz, 0.0, 0.05, 0.0);
                }
            }
            if (i <= 1 && this.random.nextInt(6) == 0) {
                this.level().playLocalSound(this.getX(), surface, this.getZ(), SoundEvents.GENERIC_SPLASH,
                        SoundSource.NEUTRAL, 0.35F, 1.2F + this.random.nextFloat() * 0.3F, false);
            }
            return;
        }
    }

    private boolean wasInWaterFx = false;
    private int dripTicks = 0;

    /**
     * Air and water effects (client, every wyvern; owner's reference flight video): wingtip vapour
     * trails in fast flight and hard turns, wisps when cutting through the cloud layer, a big splash
     * when it hits the water at speed, and water dripping off it for a few seconds after.
     */
    private void tickFlightEffects() {
        boolean inWater = this.isInWater();
        double speed = this.getDeltaMovement().length();
        if (inWater && !wasInWaterFx && speed > 0.4) {
            splash(20 + (int) (speed * 30));
        }
        if (!inWater && wasInWaterFx) {
            dripTicks = 80;
        }
        wasInWaterFx = inWater;
        float g = growthScale();
        if (dripTicks > 0) {
            dripTicks--;
            if (this.random.nextInt(2) == 0) {
                double ox = (this.random.nextDouble() - 0.5) * this.getBbWidth();
                double oz = (this.random.nextDouble() - 0.5) * this.getBbWidth();
                this.level().addParticle(ParticleTypes.FALLING_WATER, this.getX() + ox,
                        this.getY() + this.getBbHeight() * (0.3 + 0.4 * this.random.nextDouble()), this.getZ() + oz, 0, 0, 0);
            }
        }
        if (wingFold > 0.4F || inWater) return;

        // Wingtip vortex streaks are now rendered as smooth camera-facing ribbons in WingtipTrailRenderer.
        // Cloud layer (overworld clouds sit at y 192): tear wisps along the actual wing span drifting back in the slipstream.
        if (com.projectzero.worldgen.continent.Continent.isContinent(this.level()) && Math.abs(this.getY() + this.getBbHeight() * 0.5 - 192.5) < 3.5
                && speed > 0.35 && lastWingtipL != null && lastWingtipR != null) {
            Vec3 dm = this.getDeltaMovement();
            for (int k = 0; k < 5; k++) {
                double t = this.random.nextDouble();
                double wx = Mth.lerp(t, lastWingtipL.x, lastWingtipR.x);
                double wy = Mth.lerp(t, lastWingtipL.y, lastWingtipR.y);
                double wz = Mth.lerp(t, lastWingtipL.z, lastWingtipR.z);
                this.level().addParticle(ParticleTypes.CLOUD,
                        wx, wy, wz,
                        -dm.x * 0.38, -dm.y * 0.35, -dm.z * 0.38);
            }
        }
    }

    private void splash(int count) {
        if (!this.level().isClientSide()) return;
        for (int k = 0; k < count; k++) {
            double ox = (this.random.nextDouble() - 0.5) * this.getBbWidth() * 1.5;
            double oz = (this.random.nextDouble() - 0.5) * this.getBbWidth() * 1.5;
            this.level().addParticle(ParticleTypes.SPLASH, this.getX() + ox, this.getY() + 0.5, this.getZ() + oz,
                    0.0, 0.3, 0.0);
        }
        this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_SPLASH,
                SoundSource.NEUTRAL, 0.8F, 0.9F, false);
    }

    private void playLocalFlapSound(float pitch) {
        this.level().playLocalSound(this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENDER_DRAGON_FLAP, SoundSource.NEUTRAL, 0.75F, pitch, false);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return !isTamed();
    }

    @Override
    public boolean shouldDropExperience() {
        return !isTamed();
    }

    @Override
    protected boolean shouldDropLoot() {
        return !isTamed();
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        ItemStack saddle = saddleStack();
        if (!saddle.isEmpty()) {
            this.spawnAtLocation(saddle.copy());
            setSaddleStack(ItemStack.EMPTY);
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() && !this.isVehicle() && freeFlight) {
            leaveFreeFlight();
        }
        // Wild/unridden wing-glide slow descent over Shattered Sky Plateau chasms.
        if (!this.isVehicle()) {
            Vec3 dm = this.getDeltaMovement();
            if (!this.onGround() && dm.y < -0.18) {
                this.setDeltaMovement(dm.x, -0.18, dm.z);
            }
        }
        if (!this.level().isClientSide) {
            tickServerState();
            attackController.tick();
        } else {
            tickAnimationState();
        }
    }

    private void tickServerState() {
        if (calmRetryCooldown > 0) calmRetryCooldown--;
        if (wallCrashCooldown > 0) wallCrashCooldown--;
        if (landingGraceTicks > 0) landingGraceTicks--;

        int calm = calmTicks();
        if (calm > 0) {
            if (isTamed()) {
                this.entityData.set(DATA_CALM_TICKS, 0);
            } else {
                this.entityData.set(DATA_CALM_TICKS, calm - 1);
                this.setTarget(null);
                this.getNavigation().stop();
            }
        }

        if (isTamed()) {
            // Passive growth while fed (3 in-game days to adult; pauses when unfed).
            if (fedTicks > 0) {
                fedTicks--;
                if (growthStage() != WyvernGrowthStage.ADULT) {
                    addGrowthTicks(1, true);
                }
            }
            LivingEntity target = this.getTarget();
            if (target != null && (isFriendlyTo(target) || (target instanceof Player && target != getLastHurtByMob()))) {
                LivingEntity owner = getOwner();
                if (owner == null || (owner.getLastHurtByMob() != target && owner.getLastHurtMob() != target)) {
                    this.setTarget(null);
                }
            }
        }

        // Authoritative server stamina, flight state, speed validation, and wall-impact check.
        LivingEntity controller = getControllingPassenger();
        boolean ridden = controller instanceof ServerPlayer;
        boolean airborne = ridden && !nearGroundOrWater(0.3);
        this.entityData.set(DATA_AIRBORNE_FLIGHT, airborne);

        float stamina = this.entityData.get(DATA_FLIGHT_STAMINA);
        if (ridden) {
            // The rider steers; drop any follow/wander path the AI picked before mounting.
            this.getNavigation().stop();
            if (airborne && riderBrakeHeld) {
                wasBrakingInAir = true;
            } else if (!airborne) {
                if (wasBrakingInAir && riderBrakeHeld) {
                    landingGraceTicks = WyvernRidingRules.LANDING_DISMOUNT_GRACE_TICKS;
                }
                if (!riderBrakeHeld) {
                    wasBrakingInAir = false;
                }
            }

            if (airborne && canFly() && riderFlapHeld && !riderBrakeHeld && stamina > 0.0F) {
                stamina = Math.max(0.0F, stamina - WyvernRidingRules.STAMINA_DRAIN_FLAP);
                this.entityData.set(DATA_FLAPPING, true);
            } else {
                this.entityData.set(DATA_FLAPPING, false);
                float regen = airborne ? WyvernRidingRules.STAMINA_REGEN_GLIDE : WyvernRidingRules.STAMINA_REGEN_GROUND;
                stamina = Math.min(WyvernRidingRules.MAX_FLIGHT_STAMINA, stamina + regen);
            }

            // Server speed & wall-collision check using displacement since previous tick.
            Vec3 nowPos = this.position();
            if (lastServerPos != Vec3.ZERO) {
                Vec3 diff = nowPos.subtract(lastServerPos);
                double horiz = Math.hypot(diff.x, diff.z);
                double maxAllowed = (canFly() ? WyvernRidingRules.MAX_DIVE_SPEED : WyvernRidingRules.JUVENILE_GLIDE_SPEED)
                        + WyvernRidingRules.SERVER_SPEED_TOLERANCE;
                if (airborne && diff.length() > maxAllowed + 0.8) {
                    Vec3 clamped = lastServerPos.add(diff.normalize().scale(maxAllowed));
                    this.setPos(clamped.x, clamped.y, clamped.z);
                    this.hurtMarked = true;
                }
                // High-speed wall crash: sudden horizontal stop while airborne near a solid wall.
                if (airborne && wallCrashCooldown <= 0
                        && lastServerHorizSpeed >= WyvernRidingRules.WALL_CRASH_SPEED
                        && (this.horizontalCollision || (horiz < 0.20 && hasWallInFront()))) {
                    wallCrashCooldown = WyvernRidingRules.WALL_CRASH_COOLDOWN;
                    this.hurt(this.damageSources().flyIntoWall(), WyvernRidingRules.WALL_CRASH_DAMAGE);
                    this.setDeltaMovement(0.0, Math.min(0.0, this.getDeltaMovement().y), 0.0);
                    this.level().playSound(null, this.blockPosition(), SoundEvents.PLAYER_BIG_FALL,
                            SoundSource.NEUTRAL, 1.0F, 0.8F);
                }
                lastServerHorizSpeed = horiz;
            }
            lastServerPos = this.position();
        } else {
            riderFlapHeld = false;
            riderBrakeHeld = false;
            wasBrakingInAir = false;
            if (serverFreeFlight || tiltPitch != 0.0F || tiltRoll != 0.0F) {
                serverFreeFlight = false;
                tiltPitch = tiltRoll = 0.0F;
                this.entityData.set(DATA_FLIGHT_PITCH, 0.0F);
                this.entityData.set(DATA_FLIGHT_ROLL, 0.0F);
            }
            this.entityData.set(DATA_FLAPPING, false);
            stamina = Math.min(WyvernRidingRules.MAX_FLIGHT_STAMINA,
                    stamina + WyvernRidingRules.STAMINA_REGEN_GROUND);
            lastServerPos = this.position();
            lastServerHorizSpeed = 0.0;
        }
        this.entityData.set(DATA_FLIGHT_STAMINA, stamina);
        tickFireStream(ridden ? controller : null);
    }

    /**
     * Held-R flame stream: a bolt every {@link WyvernRidingRules#FIRE_STREAM_INTERVAL} ticks out of the mouth
     * while the rider holds the key, each costing fire; empty means exhausted until it refills to
     * {@link WyvernRidingRules#FIRE_RESUME}. Fire refills after a short pause once the stream stops.
     */
    private void tickFireStream(@Nullable LivingEntity rider) {
        long now = this.level().getGameTime();
        float fire = this.entityData.get(DATA_FIRE_RESERVE);
        boolean exhausted = this.entityData.get(DATA_FIRE_EXHAUSTED);
        if (fireStreamCooldown > 0) fireStreamCooldown--;
        boolean held = rider != null && isTamed() && now <= fireHeldUntil;
        boolean breathing = held && !exhausted && fire >= WyvernRidingRules.FIRE_COST_PER_BOLT;
        if (breathing) {
            fireRegenDelay = WyvernRidingRules.FIRE_REGEN_DELAY;
            if (fireStreamCooldown <= 0) {
                fireStreamCooldown = WyvernRidingRules.FIRE_STREAM_INTERVAL;
                fire -= WyvernRidingRules.FIRE_COST_PER_BOLT;
                shootStreamBolt(rider);
                if (fire < WyvernRidingRules.FIRE_COST_PER_BOLT) {
                    exhausted = true;
                    breathing = false;
                    this.level().playSound(null, this.blockPosition(), SoundEvents.FIRE_EXTINGUISH,
                            SoundSource.NEUTRAL, 0.7F, 0.8F);
                }
            }
        } else if (fireRegenDelay > 0) {
            fireRegenDelay--;
        } else {
            fire = Math.min(WyvernRidingRules.MAX_FIRE, fire + WyvernRidingRules.FIRE_REGEN);
            if (exhausted && fire >= WyvernRidingRules.FIRE_RESUME) exhausted = false;
        }
        if (!held) fireHeldUntil = 0L;
        this.entityData.set(DATA_FIRE_RESERVE, Math.max(0.0F, fire));
        this.entityData.set(DATA_FIRE_EXHAUSTED, exhausted);
        this.entityData.set(DATA_BREATHING_FIRE, breathing);
    }

    private void shootStreamBolt(LivingEntity rider) {
        if (!(this.level() instanceof ServerLevel level)) return;
        Vec3 origin = mouthPosition();
        Vec3 dir = riderFireDirection(rider);
        float dmg = (float) Math.max(0.5, this.getAttributeValue(Attributes.ATTACK_DAMAGE)
                * WyvernRidingRules.FIRE_STREAM_DAMAGE);
        WyvernBoltEntity bolt = new WyvernBoltEntity(level, this, dmg, true, WyvernRidingRules.FIRE_STREAM_KNOCKBACK);
        bolt.setPos(origin.x, origin.y, origin.z);
        bolt.setNoGravity(true);
        bolt.shoot(dir.x, dir.y, dir.z, WyvernRidingRules.FIRE_STREAM_SPEED, WyvernRidingRules.FIRE_STREAM_SPREAD);
        // carry the wyvern's own speed so the stream doesn't fall behind in a dive
        bolt.setDeltaMovement(bolt.getDeltaMovement().add(this.getDeltaMovement()));
        level.addFreshEntity(bolt);
        if ((++fireStreamShots & 1) == 0) {
            level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.BLAZE_SHOOT, SoundSource.NEUTRAL,
                    0.55F, 0.75F + this.random.nextFloat() * 0.2F);
        }
    }

    private Vec3 riderFireDirection(LivingEntity rider) {
        if (serverFreeFlight && canFly()) return Vec3.directionFromRotation(tiltPitch, this.getYRot());
        return rider.getLookAngle();
    }

    private boolean hasWallInFront() {
        float rad = this.getYRot() * Mth.DEG_TO_RAD;
        double dx = -Mth.sin(rad) * 0.9;
        double dz = Mth.cos(rad) * 0.9;
        return !this.level().noCollision(this, this.getBoundingBox().move(dx, 0.0, dz));
    }

    private void tickAnimationState() {
        if (!this.isControlledByLocalInstance()) {
            tiltPitchO = tiltPitch;
            tiltRollO = tiltRoll;
            tiltPitch = this.entityData.get(DATA_FLIGHT_PITCH);
            tiltRoll = this.entityData.get(DATA_FLIGHT_ROLL);
        }
        // Attacks: ease into the wind-up, snap into the strike, ease back out (YoungWyvernModel).
        attackWindupO = attackWindup;
        attackStrikeO = attackStrike;
        EnemyAttackPhase phase = syncedAttackPhase();
        String id = syncedAttackId();
        if (!id.isEmpty()) animAttackId = id;
        boolean wind = phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL;
        boolean hit = phase == EnemyAttackPhase.STRIKE || phase == EnemyAttackPhase.END_POSE;
        attackWindup += ((wind || hit ? 1F : 0F) - attackWindup) * (wind ? 0.35F : 0.18F);
        attackStrike += ((hit ? 1F : 0F) - attackStrike) * (hit ? 0.65F : 0.15F);
        if (attackWindup < 0.01F && attackStrike < 0.01F && id.isEmpty()) animAttackId = "";
        swimO = swim;
        swim += ((this.isInWater() ? 1F : 0F) - swim) * 0.15F;
        tickFlightEffects();

        wingFoldO = wingFold;
        boolean folded = this.onGround() || this.isInWater() || this.isCalm() || this.isSitting();
        float target = folded ? 1F : 0F;
        wingFold += (target - wingFold) * WyvernRules.WING_FOLD_RATE;

        // The air on the wings and tail (owner 2026-12-19), from the body's real motion, for every viewer.
        if (this.level().isClientSide()) {
            float heading = this.yBodyRot;
            Quaternionf world = new Quaternionf().rotationY(-heading * Mth.DEG_TO_RAD).mul(bodyTilt(1.0F, heading));
            Vec3 vel = new Vec3(this.getX() - this.xo, this.getY() - this.yo, this.getZ() - this.zo);
            boolean airborne = !folded && !this.onGround() && !this.isInWater();
            boolean beating = isFlapping();
            boolean hard = beating && (vel.y > 0.03 || airspeed < 0.7 || hoverTransition || !freeFlight);
            boolean braking = hoverTransition || recovering
                    || (this.isControlledByLocalInstance() && riderBrakeHeld && airborne)
                    || (airborne && !freeFlight && this.isVehicle() && airspeed < 0.3);
            double below = nearGroundOrWater(2.0) ? 1.0 : nearGroundOrWater(4.5) ? 3.5 : 99.0;
            aero.tick(this.level(), this.position(), this.getId(), new com.projectzero.mobs.flight.AeroState.Input(
                    world, vel, Math.max(airspeed, vel.length()), WyvernRidingRules.CRUISE_SPEED, airborne,
                    wingFold < 0.6F, hard, beating && !hard, braking, below));
            com.projectzero.mobs.flight.Downdraft.tick(this, aero, airborne, vel, this.getBbWidth() * 1.2,
                    growthScale());
        }

        tailSwingO = tailSwing;
        float turnDeg = Mth.wrapDegrees(this.yBodyRot - this.yBodyRotO);
        float turn = Math.abs(turnDeg) > 60.0F ? 0.0F : turnDeg * Mth.DEG_TO_RAD;   // heading flips over the top of a loop
        tailVel = tailVel * WyvernRules.TAIL_SPRING_DAMPING - turn * WyvernRules.TAIL_SPRING_PUSH - tailSwing * WyvernRules.TAIL_SPRING_STIFFNESS;
        tailSwing = Mth.clamp(tailSwing + tailVel, -0.9F, 0.9F);

        // Riders drive airspeed/climb/bank in their own flight code; everyone else (wild wyverns,
        // other players' mounts) smooths them from the real motion so the wings read the wind.
        if (!this.isControlledByLocalInstance()) {
            Vec3 v = this.getDeltaMovement();
            airspeedO = airspeed;
            climbO = climb;
            bankO = bank;
            float k = WyvernRules.FLIGHT_SMOOTHING;
            airspeed += (v.horizontalDistance() - airspeed) * k;
            climb += ((float) v.y - climb) * k;
            float targetBank = Mth.clamp(
                    Mth.wrapDegrees(this.yBodyRot - this.yBodyRotO) * WyvernRidingRules.BANK_PER_TURN_DEG,
                    -WyvernRidingRules.MAX_BANK_DEG, WyvernRidingRules.MAX_BANK_DEG);
            bank += ((folded ? 0.0F : targetBank) - bank) * k;
        }
    }

    /** 1 when standing/calm/sitting (wings folded into front legs), 0 in flight. Client side. */
    public float wingFold(float partialTick) {
        return Mth.lerp(partialTick, wingFoldO, wingFold);
    }

    /** Spring lag of the tail and neck after a turn, in radians. Client side. */
    public float tailSwing(float partialTick) {
        return Mth.lerp(partialTick, tailSwingO, tailSwing);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        UUID ownerId = getOwnerUUID();
        if (ownerId != null) {
            tag.putUUID("Owner", ownerId);
        }
        tag.putInt("Trust", trust());
        tag.putInt("TrustRequired", this.entityData.get(DATA_TRUST_REQUIRED));
        tag.putInt("CalmTicks", calmTicks());
        tag.putBoolean("Sitting", isSitting());
        tag.putBoolean("WildAdult", this.entityData.get(DATA_WILD_ADULT));
        tag.putInt("GrowthTicks", growthTicks());
        tag.putInt("GrowthStage", this.entityData.get(DATA_GROWTH_STAGE));
        tag.putInt("FedTicks", fedTicks);
        tag.putFloat("FlightStamina", this.entityData.get(DATA_FLIGHT_STAMINA));
        tag.putFloat("FireReserve", this.entityData.get(DATA_FIRE_RESERVE));
        ItemStack saddle = saddleStack();
        if (!saddle.isEmpty()) {
            tag.put("Saddle", saddle.save(this.registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) {
            setOwnerUUID(tag.getUUID("Owner"));
        } else {
            setOwnerUUID(null);
        }
        this.entityData.set(DATA_TRUST, tag.getInt("Trust"));
        this.entityData.set(DATA_TRUST_REQUIRED, tag.getInt("TrustRequired"));
        this.entityData.set(DATA_CALM_TICKS, tag.getInt("CalmTicks"));
        this.entityData.set(DATA_SITTING, tag.getBoolean("Sitting"));
        this.entityData.set(DATA_WILD_ADULT, tag.getBoolean("WildAdult"));
        int savedGrowth = tag.getInt("GrowthTicks");
        this.entityData.set(DATA_GROWTH_TICKS, savedGrowth);
        WyvernGrowthStage stage = tag.contains("GrowthStage")
                ? WyvernGrowthStage.byIndex(tag.getInt("GrowthStage"))
                : WyvernGrowthStage.fromGrowthTicks(savedGrowth);
        this.fedTicks = tag.getInt("FedTicks");
        this.entityData.set(DATA_GROWTH_STAGE, stage.index());
        float savedStamina = tag.contains("FlightStamina")
                ? Mth.clamp(tag.getFloat("FlightStamina"), 0.0F, WyvernRidingRules.MAX_FLIGHT_STAMINA)
                : WyvernRidingRules.MAX_FLIGHT_STAMINA;
        this.entityData.set(DATA_FLIGHT_STAMINA, savedStamina);
        this.clientStamina = savedStamina;
        this.entityData.set(DATA_FIRE_RESERVE, tag.contains("FireReserve")
                ? Mth.clamp(tag.getFloat("FireReserve"), 0.0F, WyvernRidingRules.MAX_FIRE)
                : WyvernRidingRules.MAX_FIRE);
        if (tag.contains("Saddle", CompoundTag.TAG_COMPOUND)) {
            setSaddleStack(ItemStack.parseOptional(this.registryAccess(), tag.getCompound("Saddle")));
        } else {
            setSaddleStack(ItemStack.EMPTY);
        }
        applyGrowthAttributes(stage);
        this.refreshDimensions();
        if (isTamed()) {
            setPersistenceRequired();
        }
    }

    // ---- EnemyAttackMob implementation ----

    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String enemyMobKey() { return MOB_KEY; }

    /** Real synced attack id (for future Claude model pose support on {@code wyvern_bite}). */
    public String rawSyncedAttackId() {
        return this.entityData.get(DATA_ATTACK_ID);
    }

    @Override
    public String syncedAttackId() {
        return this.entityData.get(DATA_ATTACK_ID);
    }

    @Override public void setSyncedAttackId(String attackId) { this.entityData.set(DATA_ATTACK_ID, attackId); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase phase) { this.entityData.set(DATA_ATTACK_PHASE, phase.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int tick) { this.entityData.set(DATA_PHASE_TICK, tick); }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        if (isCalm() || isSitting() || isVehicle()) return false;
        if (isTamed() && isFriendlyTo(target)) return false;
        return true;
    }

    @Override
    public boolean isValidAttackVictim(LivingEntity candidate, boolean defaultValid) {
        if (!isTamed()) return defaultValid;
        if (isFriendlyTo(candidate)) return false;
        if (this.isVehicle()) {
            if (candidate instanceof Player p) {
                return !p.isCreative() && !p.isSpectator()
                        && (candidate == this.getTarget() || (this.level().getServer() != null && this.level().getServer().isPvpAllowed()));
            }
            return true;
        }
        return candidate == this.getTarget();
    }

    @Override
    public @Nullable Vec3 customAimDirection(EnemyAttack attack) {
        LivingEntity rider = getControllingPassenger();
        if (rider != null) {
            // In flight the wyvern breathes fire out of its nose; on the ground it follows the rider's aim.
            if (serverFreeFlight && canFly()) {
                return Vec3.directionFromRotation(tiltPitch, this.getYRot());
            }
            return rider.getLookAngle();
        }
        return null;
    }

    /**
     * Fire leaves the mouth, not the middle of the body (which put the bolt at the rider's chest). The jaw tip
     * sits about 2.6 model blocks ahead of and 0.36 above the body's turning centre at rest (tools/mobs/wyvern.py),
     * times the render scale; in free flight it follows the nose pitch.
     */
    @Override
    public @Nullable Vec3 customProjectileOrigin(EnemyAttack attack) {
        if (attack.projectile() == null) return null;
        return mouthPosition();
    }

    /** Jaw tip in world space (see {@link #customProjectileOrigin}). */
    private Vec3 mouthPosition() {
        float s = visualScale();
        boolean flying = getControllingPassenger() != null && serverFreeFlight && canFly();
        Vec3 nose = Vec3.directionFromRotation(flying ? tiltPitch : 0.0F, flying ? this.getYRot() : this.yBodyRot);
        double reach = 2.6 * s;
        LivingEntity target = this.getTarget();
        if (target != null) {
            // Never spawn the bolt past a target standing under the wyvern's chin.
            reach = Math.min(reach, Math.max(0.6, Math.sqrt(this.distanceToSqr(target)) * 0.5));
        }
        return this.position().add(0.0, stuntPivotHeight() + 0.36 * s, 0.0).add(nose.scale(reach));
    }

    @Override
    public boolean lockFacingDuringAttack() {
        return !this.isVehicle();
    }

    @Override
    public boolean applyLungeDuringAttack(EnemyAttack attack) {
        return !this.isVehicle();
    }

    @Override
    public boolean invertAttackFacing(EnemyAttack attack) {
        return this.isVehicle() && "tail_whip".equals(attack.id());
    }

    // ---- Wyvern AI goals ----

    private static final class WyvernSitGoal extends Goal {
        private final YoungWyvernEntity wyvern;

        private WyvernSitGoal(YoungWyvernEntity wyvern) {
            this.wyvern = wyvern;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (wyvern.isVehicle()) return false;
            return (wyvern.isTamed() && wyvern.isSitting()) || wyvern.isCalm();
        }

        @Override
        public void start() {
            wyvern.getNavigation().stop();
        }

        @Override
        public void tick() {
            wyvern.getNavigation().stop();
            wyvern.setDeltaMovement(wyvern.getDeltaMovement().multiply(0.5, 1.0, 0.5));
        }
    }

    private static final class WyvernApproachGoal extends EnemyApproachGoal {
        private final YoungWyvernEntity wyvern;

        private WyvernApproachGoal(YoungWyvernEntity wyvern, EnemyAttackController controller,
                                   double speedModifier, double preferredDistance, float strafeSpeed) {
            super(wyvern, controller, speedModifier, preferredDistance, strafeSpeed);
            this.wyvern = wyvern;
        }

        @Override
        public boolean canUse() {
            if (wyvern.isCalm() || wyvern.isSitting() || wyvern.isVehicle()) return false;
            return super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            if (wyvern.isCalm() || wyvern.isSitting() || wyvern.isVehicle()) return false;
            return super.canContinueToUse();
        }
    }

    private static final class WyvernStrollGoal extends WaterAvoidingRandomStrollGoal {
        private final YoungWyvernEntity wyvern;

        private WyvernStrollGoal(YoungWyvernEntity wyvern, double speed) {
            super(wyvern, speed);
            this.wyvern = wyvern;
        }

        @Override
        public boolean canUse() {
            if (wyvern.isCalm() || wyvern.isSitting() || wyvern.isVehicle()) return false;
            return super.canUse();
        }
    }

    private static final class WyvernFollowOwnerGoal extends Goal {
        private final YoungWyvernEntity wyvern;
        private @Nullable LivingEntity owner;
        private int timeToRecalcPath;

        private WyvernFollowOwnerGoal(YoungWyvernEntity wyvern) {
            this.wyvern = wyvern;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!wyvern.isTamed() || wyvern.isSitting() || wyvern.isVehicle()) return false;
            if (wyvern.getTarget() != null) return false;
            LivingEntity o = wyvern.getOwner();
            if (o == null || o.isSpectator() || o.level() != wyvern.level()) return false;
            if (wyvern.distanceToSqr(o) < WyvernRules.FOLLOW_START_DIST * WyvernRules.FOLLOW_START_DIST) return false;
            this.owner = o;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            if (!wyvern.isTamed() || wyvern.isSitting() || wyvern.isVehicle() || wyvern.getTarget() != null) return false;
            if (owner == null || !owner.isAlive() || owner.level() != wyvern.level()) return false;
            return wyvern.distanceToSqr(owner) > WyvernRules.FOLLOW_STOP_DIST * WyvernRules.FOLLOW_STOP_DIST;
        }

        @Override
        public void start() {
            timeToRecalcPath = 0;
        }

        @Override
        public void stop() {
            owner = null;
            wyvern.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (owner == null) return;
            wyvern.getLookControl().setLookAt(owner, 15.0F, (float) wyvern.getMaxHeadXRot());
            if (--timeToRecalcPath > 0) return;
            timeToRecalcPath = 10;

            double distSq = wyvern.distanceToSqr(owner);
            if (distSq >= WyvernRules.FOLLOW_TELEPORT_DIST * WyvernRules.FOLLOW_TELEPORT_DIST) {
                tryTeleportNearOwner(owner);
            } else {
                wyvern.getNavigation().moveTo(owner, WyvernRules.FOLLOW_SPEED_MOD);
            }
        }

        private void tryTeleportNearOwner(LivingEntity o) {
            BlockPos center = o.blockPosition();
            for (int i = 0; i < 12; i++) {
                int dx = wyvern.getRandom().nextIntBetweenInclusive(-4, 4);
                int dz = wyvern.getRandom().nextIntBetweenInclusive(-4, 4);
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                int dy = wyvern.getRandom().nextIntBetweenInclusive(-2, 2);
                BlockPos pos = center.offset(dx, dy, dz);
                BlockState below = wyvern.level().getBlockState(pos.below());
                if (below.isFaceSturdy(wyvern.level(), pos.below(), net.minecraft.core.Direction.UP)
                        && wyvern.level().noCollision(wyvern, wyvern.getBoundingBox().move(
                        pos.getX() + 0.5 - wyvern.getX(), pos.getY() - wyvern.getY(), pos.getZ() + 0.5 - wyvern.getZ()))) {
                    wyvern.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, wyvern.getYRot(), wyvern.getXRot());
                    wyvern.getNavigation().stop();
                    return;
                }
            }
        }
    }

    private static final class WyvernOwnerHurtByTargetGoal extends TargetGoal {
        private final YoungWyvernEntity wyvern;
        private @Nullable LivingEntity ownerLastHurtBy;
        private int timestamp;

        private WyvernOwnerHurtByTargetGoal(YoungWyvernEntity wyvern) {
            super(wyvern, false);
            this.wyvern = wyvern;
            this.setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (!wyvern.isTamed() || wyvern.isSitting() || wyvern.isVehicle()) return false;
            LivingEntity owner = wyvern.getOwner();
            if (owner == null) return false;
            this.ownerLastHurtBy = owner.getLastHurtByMob();
            int i = owner.getLastHurtByMobTimestamp();
            return i != this.timestamp
                    && this.ownerLastHurtBy != null
                    && !wyvern.isFriendlyTo(this.ownerLastHurtBy)
                    && this.canAttack(this.ownerLastHurtBy, TargetingConditions.DEFAULT);
        }

        @Override
        public void start() {
            this.mob.setTarget(this.ownerLastHurtBy);
            LivingEntity owner = wyvern.getOwner();
            if (owner != null) {
                this.timestamp = owner.getLastHurtByMobTimestamp();
            }
            super.start();
        }
    }

    private static final class WyvernOwnerHurtTargetGoal extends TargetGoal {
        private final YoungWyvernEntity wyvern;
        private @Nullable LivingEntity ownerLastHurt;
        private int timestamp;

        private WyvernOwnerHurtTargetGoal(YoungWyvernEntity wyvern) {
            super(wyvern, false);
            this.wyvern = wyvern;
            this.setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (!wyvern.isTamed() || wyvern.isSitting() || wyvern.isVehicle()) return false;
            LivingEntity owner = wyvern.getOwner();
            if (owner == null) return false;
            this.ownerLastHurt = owner.getLastHurtMob();
            int i = owner.getLastHurtMobTimestamp();
            return i != this.timestamp
                    && this.ownerLastHurt != null
                    && !wyvern.isFriendlyTo(this.ownerLastHurt)
                    && this.canAttack(this.ownerLastHurt, TargetingConditions.DEFAULT);
        }

        @Override
        public void start() {
            this.mob.setTarget(this.ownerLastHurt);
            LivingEntity owner = wyvern.getOwner();
            if (owner != null) {
                this.timestamp = owner.getLastHurtMobTimestamp();
            }
            super.start();
        }
    }

    private static final class WyvernHurtByTargetGoal extends HurtByTargetGoal {
        private final YoungWyvernEntity wyvern;

        private WyvernHurtByTargetGoal(YoungWyvernEntity wyvern) {
            super(wyvern);
            this.wyvern = wyvern;
        }

        @Override
        public boolean canUse() {
            if (wyvern.isCalm() || wyvern.isVehicle()) return false;
            LivingEntity attacker = wyvern.getLastHurtByMob();
            if (wyvern.isTamed() && wyvern.isFriendlyTo(attacker)) return false;
            return super.canUse();
        }
    }
}
