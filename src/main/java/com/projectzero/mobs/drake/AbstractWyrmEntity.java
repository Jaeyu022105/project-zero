package com.projectzero.mobs.drake;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.combat.enemy.EnemyAttackRegistry;
import com.projectzero.gates.MobScaling;
import com.projectzero.mobs.drake.climb.SurfaceFrame;
import com.projectzero.mobs.drake.habits.WyrmHabit;
import com.projectzero.mobs.drake.habits.WyrmHabitGoal;
import com.projectzero.mobs.wyvern.WyvernSaddleItem;
import com.projectzero.registry.ModItems;
import com.projectzero.worldgen.civ.CivilizationSiteIndex;
import com.projectzero.worldgen.civ.SettlementPlanner;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * Shared base class for all six wild wyvern, drake, and sky-serpent kinds (DESIGN-DOCUMENT.md §26d).
 *
 * <p>Provides:
 * <ul>
 *     <li>Attributes and rank scaling from {@link WyrmKind} + {@link MobScaling}.</li>
 *     <li>Five-phase {@link EnemyAttackController} and {@link EnemyAttackMob} sync.</li>
 *     <li>Body-plan flag ({@code WYVERN}, {@code DRAKE}, {@code SERPENT}), {@code moveState},
 *         {@code wingReach} (0..1; 0.8 for new wyverns), and {@link SurfaceFrame} sync for climbing.</li>
 *     <li>Independent neck &amp; 6-link tail spring-chain state for Claude's upcoming 3D models.</li>
 *     <li>Wild-only policy: not tameable, not rideable in this pass.</li>
 * </ul>
 */
public abstract class AbstractWyrmEntity extends Monster implements EnemyAttackMob {
    private static final EntityDataAccessor<Integer> DATA_MOVE_STATE =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_WING_REACH =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_SURF_NX =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_SURF_NY =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_SURF_NZ =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_CLIMB_ATTACHED =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_SPECIAL_FLASH =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<java.util.Optional<java.util.UUID>> DATA_OWNER =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> DATA_GROWTH =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SADDLED =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_FLIGHT_STAMINA =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_RIDDEN_FLYING =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FREE_FLIGHT =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FLAPPING =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_FLIGHT_PITCH =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_FLIGHT_ROLL =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_FLIGHT_SPEED =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_TRUST =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_HABIT =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_HABIT_TICK =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_HABIT_LOOK_ENTITY =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockPos> DATA_HABIT_LOOK_POS =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.BLOCK_POS);

    /** Growth stages for the new kinds, as fractions of the adult size (owner 2026-12-14: tame and grow them). */
    public enum Growth {
        HATCHLING("hatchling", 0.30F), YOUNG("young", 0.50F), JUVENILE("juvenile", 0.75F), ADULT("adult", 1.0F);
        public final String id;
        public final float scale;
        Growth(String id, float scale) { this.id = id; this.scale = scale; }
        public Growth next() {
            return switch (this) {
                case HATCHLING -> YOUNG;
                case YOUNG -> JUVENILE;
                case JUVENILE, ADULT -> ADULT;
            };
        }
        public static @Nullable Growth byId(String id) {
            for (Growth g : values()) if (g.id.equalsIgnoreCase(id)) return g;
            return null;
        }
    }

    public static final int TAIL_SPRING_LINKS = 6;

    protected final WyrmKind kind;
    protected final EnemyAttackController attackController = new EnemyAttackController(this, this);
    protected final SurfaceFrame surfaceFrame = new SurfaceFrame();
    protected final WyrmRiding riding = new WyrmRiding(this);
    protected final WyrmTrust trustController = new WyrmTrust(this);
    protected final WyrmHabitGoal habitGoal;

    // Growth-over-time & nest-guarding persistence.
    private long lastFedDay = -1L;
    private int fedDaysCount = 0;
    private @Nullable BlockPos nestPos = null;
    private int habitDuration = 0;

    // Independent neck & tail secondary-motion spring chain (read by Claude's upcoming models).
    private float prevBodyYawForSpring = 0.0F;
    private float neckYaw = 0.0F, neckYawVel = 0.0F, prevNeckYaw = 0.0F;
    private float neckPitch = 0.0F, neckPitchVel = 0.0F, prevNeckPitch = 0.0F;
    private final float[] tailYaw = new float[TAIL_SPRING_LINKS];
    private final float[] prevTailYaw = new float[TAIL_SPRING_LINKS];
    private final float[] tailPitch = new float[TAIL_SPRING_LINKS];
    private final float[] prevTailPitch = new float[TAIL_SPRING_LINKS];

    protected AbstractWyrmEntity(EntityType<? extends Monster> type, Level level, WyrmKind kind) {
        super(type, level);
        this.kind = kind;
        this.xpReward = 45;
        this.entityData.set(DATA_WING_REACH, kind.defaultWingReach());
        this.habitGoal = new WyrmHabitGoal(this);
        this.goalSelector.addGoal(2, new FollowOwnerGoal(this));
        this.goalSelector.addGoal(4, this.habitGoal);
        applySize();
    }

    public static AttributeSupplier.Builder attributesFor(WyrmKind kind) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, kind.maxHealth())
                .add(Attributes.ATTACK_DAMAGE, kind.attackDamage())
                .add(Attributes.ARMOR, kind.armor())
                .add(Attributes.MOVEMENT_SPEED, kind.moveSpeed())
                .add(Attributes.FLYING_SPEED, kind.moveSpeed() * 1.45)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, kind.bodyPlan() == WyrmKind.BodyPlan.DRAKE ? 0.85 : 0.65);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MOVE_STATE, WyrmKind.MoveState.GROUND.ordinal());
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_WING_REACH, WyrmRules.NEW_WYVERN_WING_REACH);
        builder.define(DATA_SURF_NX, 0.0F);
        builder.define(DATA_SURF_NY, 1.0F);
        builder.define(DATA_SURF_NZ, 0.0F);
        builder.define(DATA_CLIMB_ATTACHED, false);
        builder.define(DATA_SPECIAL_FLASH, 0);
        builder.define(DATA_OWNER, java.util.Optional.empty());
        builder.define(DATA_GROWTH, Growth.ADULT.ordinal());
        builder.define(DATA_SADDLED, false);
        builder.define(DATA_FLIGHT_STAMINA, WyrmRiding.MAX_FLIGHT_STAMINA);
        builder.define(DATA_RIDDEN_FLYING, false);
        builder.define(DATA_FREE_FLIGHT, false);
        builder.define(DATA_FLAPPING, false);
        builder.define(DATA_FLIGHT_PITCH, 0.0F);
        builder.define(DATA_FLIGHT_ROLL, 0.0F);
        builder.define(DATA_FLIGHT_SPEED, 0.0F);
        builder.define(DATA_TRUST, 0);
        builder.define(DATA_HABIT, WyrmHabit.NONE.ordinal());
        builder.define(DATA_HABIT_TICK, 0);
        builder.define(DATA_HABIT_LOOK_ENTITY, -1);
        builder.define(DATA_HABIT_LOOK_POS, BlockPos.ZERO);
    }

    // ---- taming and growth (commands for now; the trust/egg process is prompts/gemini-wyrm-taming-habits.md)

    public boolean isTamed() { return this.entityData.get(DATA_OWNER).isPresent(); }

    public @Nullable java.util.UUID ownerId() { return this.entityData.get(DATA_OWNER).orElse(null); }

    public @Nullable Player owner() {
        java.util.UUID id = ownerId();
        return id == null ? null : this.level().getPlayerByUUID(id);
    }

    /** Tames this wyrm to {@code player}: it stops hunting players, follows them and never despawns. */
    public void tameTo(Player player) {
        this.entityData.set(DATA_OWNER, java.util.Optional.of(player.getUUID()));
        this.setTarget(null);
        this.setLastHurtByMob(null);
        this.setPersistenceRequired();
    }

    public Growth growth() {
        int i = this.entityData.get(DATA_GROWTH);
        return Growth.values()[Mth.clamp(i, 0, Growth.values().length - 1)];
    }

    /** Sets the growth stage; size (hitbox and model) follows through the SCALE attribute. */
    public void setGrowth(Growth g) {
        this.entityData.set(DATA_GROWTH, g.ordinal());
        applySize();
    }

    /** Adult size for the kind (WyrmRules.adultSize) times the growth stage, on the SCALE attribute. */
    private void applySize() {
        var scale = this.getAttribute(Attributes.SCALE);
        if (scale != null) scale.setBaseValue(WyrmRules.adultSize(kind) * growth().scale);
        this.refreshDimensions();
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        java.util.UUID id = ownerId();
        if (id != null) tag.putUUID("WyrmOwner", id);
        tag.putString("WyrmGrowth", growth().id);
        tag.putBoolean("WyrmSaddled", isSaddled());
        tag.putInt("WyrmTrust", trust());
        tag.putLong("WyrmFedDay", lastFedDay);
        tag.putInt("WyrmFedDays", fedDaysCount);
        if (nestPos != null) {
            tag.putInt("WyrmNestX", nestPos.getX());
            tag.putInt("WyrmNestY", nestPos.getY());
            tag.putInt("WyrmNestZ", nestPos.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("WyrmOwner")) this.entityData.set(DATA_OWNER, java.util.Optional.of(tag.getUUID("WyrmOwner")));
        Growth g = tag.contains("WyrmGrowth") ? Growth.byId(tag.getString("WyrmGrowth")) : null;
        setGrowth(g != null ? g : Growth.ADULT);
        setSaddled(tag.getBoolean("WyrmSaddled"));
        setTrust(tag.getInt("WyrmTrust"));
        this.lastFedDay = tag.contains("WyrmFedDay") ? tag.getLong("WyrmFedDay") : -1L;
        this.fedDaysCount = Math.max(0, tag.getInt("WyrmFedDays"));
        if (tag.contains("WyrmNestX")) {
            this.nestPos = new BlockPos(tag.getInt("WyrmNestX"), tag.getInt("WyrmNestY"), tag.getInt("WyrmNestZ"));
        }
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return !isTamed();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !isTamed() && super.removeWhenFarAway(distance);
    }

    /** A tamed wyrm never turns on players; anything else it may still fight. */
    @Override
    public void setTarget(@Nullable net.minecraft.world.entity.LivingEntity target) {
        if (isTamed() && target instanceof Player) target = null;
        super.setTarget(target);
    }

    /** Walks (or flies) after its owner; teleports to them when left far behind. */
    private static final class FollowOwnerGoal extends net.minecraft.world.entity.ai.goal.Goal {
        private final AbstractWyrmEntity wyrm;
        private int repath;

        FollowOwnerGoal(AbstractWyrmEntity wyrm) {
            this.wyrm = wyrm;
            this.setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (wyrm.isVehicle()) return false;
            Player o = wyrm.owner();
            return o != null && !o.isSpectator() && wyrm.getTarget() == null && wyrm.distanceToSqr(o) > 64.0;
        }

        @Override
        public boolean canContinueToUse() {
            if (wyrm.isVehicle()) return false;
            Player o = wyrm.owner();
            return o != null && wyrm.getTarget() == null && wyrm.distanceToSqr(o) > 16.0;
        }

        @Override
        public void tick() {
            Player o = wyrm.owner();
            if (o == null) return;
            wyrm.getLookControl().setLookAt(o, 10.0F, wyrm.getMaxHeadXRot());
            if (wyrm.distanceToSqr(o) > 1024.0 && o.onGround()) {
                wyrm.moveTo(o.getX(), o.getY(), o.getZ(), wyrm.getYRot(), wyrm.getXRot());
                wyrm.getNavigation().stop();
                return;
            }
            if (--repath <= 0) {
                repath = 10;
                wyrm.getNavigation().moveTo(o, 1.1);
            }
        }

        @Override
        public void stop() {
            wyrm.getNavigation().stop();
        }
    }

    public WyrmKind wyrmKind() { return kind; }
    public WyrmKind.BodyPlan bodyPlan() { return kind.bodyPlan(); }
    public SurfaceFrame surfaceFrame() { return surfaceFrame; }

    public WyrmKind.MoveState moveState() {
        return WyrmKind.MoveState.byOrdinal(this.entityData.get(DATA_MOVE_STATE));
    }

    public void setMoveState(WyrmKind.MoveState state) {
        int ord = state != null ? state.ordinal() : 0;
        if (this.entityData.get(DATA_MOVE_STATE) != ord) {
            this.entityData.set(DATA_MOVE_STATE, ord);
        }
    }

    /** Forward reach of folded wing-arms while walking (0..1; defaults to 0.8 for all new wyvern kinds). */
    public float wingReach() {
        return this.entityData.get(DATA_WING_REACH);
    }

    public void setWingReach(float reach) {
        this.entityData.set(DATA_WING_REACH, Mth.clamp(reach, 0.0F, 1.0F));
    }

    public int specialFlashTicks() {
        return this.entityData.get(DATA_SPECIAL_FLASH);
    }

    public void setSpecialFlashTicks(int ticks) {
        this.entityData.set(DATA_SPECIAL_FLASH, Math.max(0, ticks));
    }

    /** Pushes the server's current {@link SurfaceFrame} normal &amp; attachment flag into synched entity data. */
    public void syncSurfaceFrame() {
        Vec3 n = surfaceFrame.targetNormal();
        this.entityData.set(DATA_SURF_NX, (float) n.x);
        this.entityData.set(DATA_SURF_NY, (float) n.y);
        this.entityData.set(DATA_SURF_NZ, (float) n.z);
        this.entityData.set(DATA_CLIMB_ATTACHED, surfaceFrame.isAttached());
    }

    public float neckYaw(float partialTick) { return Mth.lerp(partialTick, prevNeckYaw, neckYaw); }
    public float neckPitch(float partialTick) { return Mth.lerp(partialTick, prevNeckPitch, neckPitch); }
    public float tailYaw(int link, float partialTick) {
        int i = Mth.clamp(link, 0, TAIL_SPRING_LINKS - 1);
        return Mth.lerp(partialTick, prevTailYaw[i], tailYaw[i]);
    }
    public float tailPitch(int link, float partialTick) {
        int i = Mth.clamp(link, 0, TAIL_SPRING_LINKS - 1);
        return Mth.lerp(partialTick, prevTailPitch[i], tailPitch[i]);
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData res = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        this.setWingReach(kind.defaultWingReach());
        MobScaling.apply(this, kind.rank(), kind.rank().minLevel());
        if ((spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION)
                && level.getLevel() instanceof ServerLevel sl) {
            WyrmTrust.tryPlaceNaturalNest(sl, this);
        }
        return res;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) {
            surfaceFrame.syncFromServer(
                    this.entityData.get(DATA_SURF_NX),
                    this.entityData.get(DATA_SURF_NY),
                    this.entityData.get(DATA_SURF_NZ),
                    this.entityData.get(DATA_CLIMB_ATTACHED));
            surfaceFrame.tickSmooth();
            riding.syncFromServer(
                    this.entityData.get(DATA_RIDDEN_FLYING),
                    this.entityData.get(DATA_FREE_FLIGHT),
                    this.entityData.get(DATA_FLIGHT_PITCH),
                    this.entityData.get(DATA_FLIGHT_ROLL),
                    this.entityData.get(DATA_FLIGHT_SPEED));
            tickSpringChain();
        } else {
            int flash = specialFlashTicks();
            if (flash > 0) setSpecialFlashTicks(flash - 1);
            if (!this.isVehicle()) {
                riding.tickUnridden();
            } else {
                onRidingTickServer();
            }
            if (habit() != WyrmHabit.NONE) {
                int nextTick = habitTick() + 1;
                if (habitDuration > 0 && nextTick > habitDuration) {
                    clearHabit();
                } else {
                    this.entityData.set(DATA_HABIT_TICK, nextTick);
                }
            }
            trustController.tickServer();
            tickSpringChain();
            attackController.tick();
        }
    }

    /** Hook for climbing subclasses to immediately detach whenever a player mounts them. */
    protected void onRidingTickServer() {}

    // ---- Synced riding, trust, nest & habit accessors (read by client camera, HUD, and Claude's models) ----

    public boolean isSaddled() { return this.entityData.get(DATA_SADDLED); }
    public void setSaddled(boolean saddled) { this.entityData.set(DATA_SADDLED, saddled); }

    /** Only tamed JUVENILE and ADULT wyverns/drakes can wear a saddle; serpents are not rideable in this pass. */
    public boolean canBeSaddled() {
        if (kind.bodyPlan() == WyrmKind.BodyPlan.SERPENT) return false;
        if (!isTamed()) return false;
        Growth g = growth();
        return g == Growth.JUVENILE || g == Growth.ADULT;
    }

    public boolean canBeRidden() {
        return isSaddled() && canBeSaddled();
    }

    /** Only saddled ADULTS fly while ridden; JUVENILES ride on the ground only. */
    public boolean canFlyMounted() {
        return canBeRidden() && growth() == Growth.ADULT;
    }

    public float flightStamina() { return this.entityData.get(DATA_FLIGHT_STAMINA); }
    public void setFlightStamina(float v) { this.entityData.set(DATA_FLIGHT_STAMINA, Mth.clamp(v, 0.0F, WyrmRiding.MAX_FLIGHT_STAMINA)); }
    public float flightStaminaRatio() { return Mth.clamp(flightStamina() / WyrmRiding.MAX_FLIGHT_STAMINA, 0.0F, 1.0F); }

    void setSyncedFlightState(boolean airborne, boolean free, boolean flapping, float pitch, float roll, float speed) {
        this.entityData.set(DATA_RIDDEN_FLYING, airborne);
        this.entityData.set(DATA_FREE_FLIGHT, free);
        this.entityData.set(DATA_FLAPPING, flapping);
        this.entityData.set(DATA_FLIGHT_PITCH, pitch);
        this.entityData.set(DATA_FLIGHT_ROLL, roll);
        this.entityData.set(DATA_FLIGHT_SPEED, speed);
    }

    public boolean isAirborneFlying() { return this.entityData.get(DATA_RIDDEN_FLYING) || riding.isAirborneFlying(); }
    public boolean isFreeFlying() { return riding.isFreeFlying() || this.entityData.get(DATA_FREE_FLIGHT); }
    public boolean isFlapping() { return this.entityData.get(DATA_FLAPPING) || riding.isFlapping(); }
    public float airspeed(float partial) { return riding.airspeed(partial); }
    public float flightTiltPitch() { return riding.flightTiltPitch(); }
    public float flightTiltRoll() { return riding.flightTiltRoll(); }
    public float bank(float partial) { return riding.bank(partial); }
    public Quaternionf aim() { return riding.aim(); }
    public void turnAim(float dYaw, float dPitch) { riding.turnAim(dYaw, dPitch); }
    public void turnAimRoll(float dRoll) { riding.turnAimRoll(dRoll); }
    public float relativeBankDeg(float partial) { return riding.relativeBankDeg(partial); }
    public Quaternionf bodyTilt(float partial, float heading) { return riding.bodyTilt(partial, heading); }
    public Vec3 riderUp(float partial) { return riding.riderUp(partial); }
    public float visualScale() { return this.getScale(); }
    public boolean shouldBlockSneakDismount() { return riding.shouldBlockSneakDismount(); }

    public Vec3 riderSeat(float partial) {
        double x = Mth.lerp(partial, this.xo, this.getX());
        double y = Mth.lerp(partial, this.yo, this.getY()) + this.getBbHeight() * 0.72;
        double z = Mth.lerp(partial, this.zo, this.getZ());
        return new Vec3(x, y, z);
    }

    public void applyRiderControls(boolean flap, boolean brake, float lookYaw, float lookPitch, float roll) {
        riding.setControls(flap, brake, lookYaw, lookPitch, roll);
    }

    public void setLocalRiderControls(boolean flap, boolean brake, float lookYaw, float lookPitch) {
        riding.setLocalControls(flap, brake, lookYaw, lookPitch);
    }

    /** Triggers the kind's own primary melee (0) or breath/ranged special (1) attack while ridden. */
    public void triggerRiderAttack(ServerPlayer rider, byte attackKind) {
        if (this.getControllingPassenger() != rider) return;
        String atkId = attackKind == 1 ? riderSpecialAttackId() : riderPrimaryAttackId();
        attackController.tryStartAttack(atkId);
    }

    private String riderPrimaryAttackId() {
        return switch (kind) {
            case GLOOMHOLLOW_WYVERN -> "wing_rake";
            case REEDMIRE_WYVERN -> "lunge_bite";
            case RIMECREST_WYVERN -> "wing_buffet";
            case CRAGBACK_DRAKE -> "claw_combo_1";
            case CINDERHORN_DRAKE -> "tail_slam";
            case STORMTHREAD_SERPENT -> "bite_dive";
        };
    }

    private String riderSpecialAttackId() {
        return switch (kind) {
            case GLOOMHOLLOW_WYVERN -> "blinding_shriek";
            case REEDMIRE_WYVERN -> "venom_glob";
            case RIMECREST_WYVERN -> "ice_shard_breath";
            case CRAGBACK_DRAKE -> "rock_fling";
            case CINDERHORN_DRAKE -> "fire_breath";
            case STORMTHREAD_SERPENT -> "lightning_arcs";
        };
    }

    public int trust() { return this.entityData.get(DATA_TRUST); }
    public void setTrust(int trust) { this.entityData.set(DATA_TRUST, Mth.clamp(trust, 0, WyrmRules.TRUST_MAX)); }
    public @Nullable BlockPos nestPos() { return nestPos; }
    public void setNestPos(@Nullable BlockPos pos) { this.nestPos = pos != null ? pos.immutable() : null; }

    /** Wild adults with a guarded nest stay neutral unless provoked or a player steps within 6 blocks of the nest. */
    public boolean canAutoAggroPlayer(LivingEntity candidate) {
        if (isTamed()) return false;
        if (growth() == Growth.HATCHLING || growth() == Growth.YOUNG || growth() == Growth.JUVENILE) return false;
        if (nestPos != null && this.getLastHurtByMob() == null) {
            return candidate.blockPosition().distSqr(nestPos) <= WyrmRules.NEST_GUARD_RADIUS * WyrmRules.NEST_GUARD_RADIUS;
        }
        return true;
    }

    public WyrmHabit habit() { return WyrmHabit.byOrdinal(this.entityData.get(DATA_HABIT)); }
    public int habitTick() { return this.entityData.get(DATA_HABIT_TICK); }
    public int habitLookEntityId() { return this.entityData.get(DATA_HABIT_LOOK_ENTITY); }
    public BlockPos habitLookPos() { return this.entityData.get(DATA_HABIT_LOOK_POS); }

    public void startHabit(WyrmHabit habit, int durationTicks, int lookEntityId, BlockPos lookPos) {
        this.habitDuration = Math.max(1, durationTicks);
        this.entityData.set(DATA_HABIT, habit.ordinal());
        this.entityData.set(DATA_HABIT_TICK, 0);
        this.entityData.set(DATA_HABIT_LOOK_ENTITY, lookEntityId);
        this.entityData.set(DATA_HABIT_LOOK_POS, lookPos != null ? lookPos.immutable() : BlockPos.ZERO);
    }

    public void setHabitLookPos(BlockPos pos) {
        this.entityData.set(DATA_HABIT_LOOK_POS, pos != null ? pos.immutable() : BlockPos.ZERO);
    }

    public void clearHabit() {
        this.habitDuration = 0;
        this.entityData.set(DATA_HABIT, WyrmHabit.NONE.ordinal());
        this.entityData.set(DATA_HABIT_TICK, 0);
        this.entityData.set(DATA_HABIT_LOOK_ENTITY, -1);
        this.entityData.set(DATA_HABIT_LOOK_POS, BlockPos.ZERO);
    }

    public void triggerStartle(BlockPos sourcePos) {
        habitGoal.triggerStartle(sourcePos);
    }

    // ---- Passenger / riding overrides ----

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        if (!canBeRidden()) return null;
        Entity first = this.getFirstPassenger();
        if (first instanceof Player player && player.getUUID().equals(ownerId())) {
            return player;
        }
        return null;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dims, float scale) {
        float s = this.getScale();
        return new Vec3(0.0, dims.height() * 0.72, -0.18 * s);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!this.isVehicle()) {
            riding.resetOnDismount();
        }
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isAlive() && this.getControllingPassenger() instanceof Player rider) {
            riding.travelRidden(rider, travelVector);
            return;
        }
        super.travel(travelVector);
    }

    void callSuperTravel(Vec3 vec) {
        super.travel(vec);
    }

    @Override
    public float maxUpStep() {
        if (this.isVehicle()) {
            return Math.max(1.2F, 1.2F * this.getScale());
        }
        return super.maxUpStep();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean res = super.hurt(source, amount);
        if (res && !this.level().isClientSide() && source.getEntity() instanceof Player attacker) {
            trustController.onHurtByPlayer(attacker);
        }
        return res;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (isSaddled()) {
            setSaddled(false);
            this.spawnAtLocation(ModItems.WYVERN_SADDLE.get());
        }
    }

    @Override
    public boolean isValidAttackVictim(LivingEntity candidate, boolean defaultValid) {
        if (candidate == this) return false;
        if (isTamed()) {
            if (candidate instanceof Player p && p.getUUID().equals(ownerId())) return false;
            if (candidate instanceof AbstractWyrmEntity other && other.isTamed()
                    && ownerId() != null && ownerId().equals(other.ownerId())) return false;
        }
        return defaultValid;
    }

    @Override
    public @Nullable Vec3 customAimDirection(EnemyAttack attack) {
        if (this.getControllingPassenger() instanceof Player rider) {
            return rider.getLookAngle().normalize();
        }
        return null;
    }

    @Override
    public @Nullable Vec3 customProjectileOrigin(EnemyAttack attack) {
        if (this.getControllingPassenger() != null) {
            Vec3 fwd = Vec3.directionFromRotation(this.getXRot(), this.getYRot());
            return this.getEyePosition().add(fwd.scale(1.4 * this.getScale()));
        }
        return null;
    }

    private void tickSpringChain() {
        prevNeckYaw = neckYaw;
        prevNeckPitch = neckPitch;
        System.arraycopy(tailYaw, 0, prevTailYaw, 0, TAIL_SPRING_LINKS);
        System.arraycopy(tailPitch, 0, prevTailPitch, 0, TAIL_SPRING_LINKS);

        float dYaw = Mth.wrapDegrees(this.yBodyRot - prevBodyYawForSpring);
        prevBodyYawForSpring = this.yBodyRot;
        float vy = (float) Mth.clamp(this.getDeltaMovement().y, -1.0, 1.0);

        // Neck leads slightly into turns and settles with spring damping.
        neckYawVel = (neckYawVel - dYaw * 0.28F - neckYaw * 0.22F) * 0.72F;
        neckYaw = Mth.clamp(neckYaw + neckYawVel, -35.0F, 35.0F);
        neckPitchVel = (neckPitchVel + vy * 18.0F - neckPitch * 0.25F) * 0.74F;
        neckPitch = Mth.clamp(neckPitch + neckPitchVel, -28.0F, 28.0F);

        // Tail wave propagates backward down 6 links.
        float leadYaw = Mth.clamp(-dYaw * 1.4F, -28.0F, 28.0F);
        float leadPitch = Mth.clamp(-vy * 22.0F, -22.0F, 22.0F);
        for (int i = TAIL_SPRING_LINKS - 1; i >= 1; i--) {
            tailYaw[i] = Mth.lerp(0.38F, tailYaw[i], tailYaw[i - 1]);
            tailPitch[i] = Mth.lerp(0.38F, tailPitch[i], tailPitch[i - 1]);
        }
        tailYaw[0] = Mth.lerp(0.42F, tailYaw[0], leadYaw);
        tailPitch[0] = Mth.lerp(0.42F, tailPitch[0], leadPitch);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);

        // 1. Wild YOUNG / JUVENILE trust taming (food or empty-hand touch at 100 trust).
        if (!isTamed()) {
            if (!this.level().isClientSide() && trustController.handleWildInteract(player, held)) {
                return InteractionResult.SUCCESS;
            }
            if (trustController.canBuildTrust() && (WyrmRules.isFavouriteFood(kind, held) || (trust() >= WyrmRules.TRUST_MAX && held.isEmpty()))) {
                return InteractionResult.sidedSuccess(this.level().isClientSide());
            }
            return InteractionResult.PASS;
        }

        // Only the owner interacts with a tamed wyrm.
        if (!player.getUUID().equals(ownerId())) return InteractionResult.PASS;

        // 2. Equip Wyvern Saddle.
        if (held.getItem() instanceof WyvernSaddleItem) {
            if (kind.bodyPlan() == WyrmKind.BodyPlan.SERPENT) {
                if (!this.level().isClientSide()) {
                    player.displayClientMessage(Component.literal("Stormthread Serpents cannot be saddled.").withStyle(ChatFormatting.GRAY), true);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide());
            }
            if (!canBeSaddled()) {
                if (!this.level().isClientSide()) {
                    player.displayClientMessage(Component.literal(kind.displayName() + " is still too small to wear a saddle.").withStyle(ChatFormatting.GRAY), true);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide());
            }
            if (!isSaddled()) {
                if (!this.level().isClientSide()) {
                    setSaddled(true);
                    if (!player.getAbilities().instabuild) held.shrink(1);
                    this.level().playSound(null, this.blockPosition(), SoundEvents.HORSE_SADDLE, SoundSource.NEUTRAL, 0.9F, 1.0F);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide());
            }
        }

        // 3. Shears remove saddle.
        if (held.is(Items.SHEARS) && isSaddled()) {
            if (!this.level().isClientSide()) {
                setSaddled(false);
                if (this.isVehicle()) this.ejectPassengers();
                ItemStack drop = new ItemStack(ModItems.WYVERN_SADDLE.get());
                if (!player.getInventory().add(drop)) {
                    player.drop(drop, false);
                }
                this.level().playSound(null, this.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.NEUTRAL, 0.85F, 1.0F);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }

        // 4. Favourite food feeding: heals & counts toward 2-day growth per stage (Task 2).
        if (WyrmRules.isFavouriteFood(kind, held)) {
            if (!this.level().isClientSide()) {
                if (!player.getAbilities().instabuild) held.shrink(1);
                this.heal(8.0F);
                this.level().playSound(null, this.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.9F, 0.95F);
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + this.getBbHeight() * 0.7, this.getZ(),
                            6, 0.4, 0.3, 0.4, 0.03);
                }
                long today = this.level().getDayTime() / WyrmRules.DAY_TICKS;
                if (growth() != Growth.ADULT && today != lastFedDay) {
                    lastFedDay = today;
                    fedDaysCount++;
                    if (fedDaysCount >= WyrmRules.DAYS_PER_GROWTH_STAGE) {
                        fedDaysCount = 0;
                        Growth next = growth().next();
                        setGrowth(next);
                        this.level().playSound(null, this.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.7F, 1.2F);
                        player.displayClientMessage(Component.literal(
                                kind.displayName() + " grew to " + next.id + "!").withStyle(ChatFormatting.AQUA), true);
                    } else {
                        player.displayClientMessage(Component.literal(
                                kind.displayName() + " fed (" + fedDaysCount + "/" + WyrmRules.DAYS_PER_GROWTH_STAGE + " days toward next stage)")
                                .withStyle(ChatFormatting.GREEN), true);
                    }
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }

        // 5. Sneak + empty hand: PURR habit (+1 trust/loyalty).
        if (held.isEmpty() && player.isShiftKeyDown()) {
            if (!this.level().isClientSide()) {
                habitGoal.triggerPurr(player);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }

        // 6. Empty hand: mount if saddled, else inform if too small.
        if (held.isEmpty() && !player.isShiftKeyDown()) {
            if (canBeRidden()) {
                if (!this.level().isClientSide()) {
                    player.startRiding(this);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide());
            } else if (kind.bodyPlan() != WyrmKind.BodyPlan.SERPENT && (growth() == Growth.HATCHLING || growth() == Growth.YOUNG)) {
                if (!this.level().isClientSide()) {
                    player.displayClientMessage(Component.literal(kind.displayName() + " is too young to ride yet.").withStyle(ChatFormatting.GRAY), true);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide());
            }
        }

        return InteractionResult.PASS;
    }

    // ---- Shared wild overworld spawn rules (rare, never near towns, cap 1 per kind within 128 blocks) ----

    public static boolean canSpawnWild(WyrmKind kind, ServerLevelAccessor level, MobSpawnType spawnType,
                                       BlockPos pos, RandomSource random) {
        if (spawnType == MobSpawnType.SPAWN_EGG || spawnType == MobSpawnType.COMMAND || spawnType == MobSpawnType.SPAWNER) {
            return true;
        }
        ServerLevel sl = null;
        if (level instanceof ServerLevel direct) {
            sl = direct;
        } else if (level.getLevel() instanceof ServerLevel unwrapped) {
            sl = unwrapped;
        }
        if (sl == null) return false;
        if (isNearAnyTown(sl, pos)) return false;

        // Cap: at most 1 of this kind within 128 blocks.
        AABB capBox = new AABB(pos).inflate(WyrmRules.SAME_KIND_CAP_RADIUS);
        int existing = sl.getEntitiesOfClass(AbstractWyrmEntity.class, capBox,
                e -> e.isAlive() && e.wyrmKind() == kind).size();
        if (existing >= WyrmRules.SAME_KIND_CAP) return false;

        // Basic hitbox headroom check so large creatures don't spawn inside cliffs.
        AABB body = new AABB(
                pos.getX() + 0.5 - kind.width() * 0.45, pos.getY() + 0.1, pos.getZ() + 0.5 - kind.width() * 0.45,
                pos.getX() + 0.5 + kind.width() * 0.45, pos.getY() + kind.height() + 0.1, pos.getZ() + 0.5 + kind.width() * 0.45);
        return level.noCollision(body);
    }

    /** Matches GateService's town check + 128-block safety margin around every town's planned radius. */
    public static boolean isNearAnyTown(ServerLevel level, BlockPos pos) {
        int px = pos.getX();
        int pz = pos.getZ();

        // 1. Cached settlement plans (includes planned radius).
        var cached = SettlementPlanner.findCachedPlanCovering(px, pz);
        if (cached != null) return true;

        // 2. Deterministic Tier 2-4 sites (check within town radius + 128).
        var cp = new net.minecraft.world.level.ChunkPos(pos);
        for (var site : CivilizationSiteIndex.findSitesCoveringBeyondReach(
                level, cp, level.getChunkSource().getGenerator(), level, level.getChunkSource().randomState())) {
            var center = site.plan().squareCenter;
            double safeR = site.plan().plannedRadius + WyrmRules.TOWN_EXCLUSION_MARGIN;
            double dx = px - center.getX();
            double dz = pz - center.getZ();
            if (dx * dx + dz * dz <= safeR * safeR) return true;
        }

        // 3. Saved Frontier Towns & legacy towns.
        for (var town : TownSavedData.get(level).all()) {
            double safeR = town.radius() + WyrmRules.TOWN_EXCLUSION_MARGIN;
            double dx = px - town.center().getX();
            double dz = pz - town.center().getZ();
            if (dx * dx + dz * dz <= safeR * safeR) return true;
        }
        return false;
    }

    // ---- EnemyAttackMob ----

    @Override public String enemyMobKey() { return kind.id(); }
    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String attackId) { this.entityData.set(DATA_ATTACK_ID, attackId != null ? attackId : ""); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase phase) { this.entityData.set(DATA_ATTACK_PHASE, phase != null ? phase.ordinal() : 0); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int tick) { this.entityData.set(DATA_PHASE_TICK, tick); }
    @Override public String debugLabel() { return kind.displayName(); }
}
