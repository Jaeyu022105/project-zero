package com.projectzero.mobs.drake;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.combat.enemy.EnemyAttackRegistry;
import com.projectzero.gates.MobScaling;
import com.projectzero.mobs.drake.climb.SurfaceFrame;
import com.projectzero.mobs.drake.habits.WyrmHabit;
import com.projectzero.anim.SpringChain;
import com.projectzero.mobs.drake.habits.WyrmHabitGoal;
import com.projectzero.mobs.flight.BreathStream;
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
import org.joml.Vector3f;

/**
 * Shared base class for all wild wyvern, drake, and sky-serpent kinds (DESIGN-DOCUMENT.md §26d).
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
public abstract class AbstractWyrmEntity extends Monster implements EnemyAttackMob, BreathStream.Breather {
    private static final EntityDataAccessor<Float> DATA_BREATH =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_BREATHING =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.BOOLEAN);
    /** Slope of a breath without a rider, degrees down. */
    private static final EntityDataAccessor<Float> DATA_BREATH_PITCH =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.FLOAT);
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
    private static final EntityDataAccessor<Integer> DATA_TRUST_REQUIRED =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_HABIT =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_HABIT_TICK =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_HABIT_LOOK_ENTITY =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockPos> DATA_HABIT_LOOK_POS =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.BLOCK_POS);
    // Ember-Wyvern-style taming (owner 2026-12-14: tame, grow and ride them like the young wyvern).
    private static final EntityDataAccessor<Integer> DATA_CALM_TICKS =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SITTING =
            SynchedEntityData.defineId(AbstractWyrmEntity.class, EntityDataSerializers.BOOLEAN);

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
        /** Growth ticks at which a tamed, fed wyrm reaches this stage (Ember Wyvern clock: adult in 3 days). */
        public int ticks() {
            return switch (this) {
                case HATCHLING -> 0;
                case YOUNG -> com.projectzero.mobs.wyvern.WyvernRules.GROWTH_JUVENILE_TICKS / 3;
                case JUVENILE -> com.projectzero.mobs.wyvern.WyvernRules.GROWTH_JUVENILE_TICKS;
                case ADULT -> com.projectzero.mobs.wyvern.WyvernRules.GROWTH_ADULT_TICKS;
            };
        }
        public static Growth fromTicks(int ticks) {
            Growth out = HATCHLING;
            for (Growth g : values()) if (ticks >= g.ticks()) out = g;
            return out;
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
    private int growthTicks = Growth.ADULT.ticks();
    private int fedTicks = 0;
    private int trustRequired = 0;
    private int calmRetryCooldown = 0;
    private @Nullable BlockPos nestPos = null;
    private int habitDuration = 0;

    // Independent neck & tail secondary-motion spring chain, read by WyrmModel
    private float prevBodyYawForSpring = 0.0F;
    // (com.projectzero.anim.SpringChain, §32c): the neck leads into turns and settles; the tail swing runs back link by link.
    private final SpringChain.Joint neckYaw = new SpringChain.Joint(new SpringChain.Tuning(0.22F, 0.72F, 35.0F));
    private final SpringChain.Joint neckPitch = new SpringChain.Joint(new SpringChain.Tuning(0.25F, 0.74F, 28.0F));
    private final SpringChain.Links tailYaw = new SpringChain.Links(TAIL_SPRING_LINKS, 0.42F, 0.38F, 28.0F);
    private final SpringChain.Links tailPitch = new SpringChain.Links(TAIL_SPRING_LINKS, 0.42F, 0.38F, 22.0F);

    protected AbstractWyrmEntity(EntityType<? extends Monster> type, Level level, WyrmKind kind) {
        super(type, level);
        this.kind = kind;
        this.xpReward = 45;
        this.entityData.set(DATA_WING_REACH, kind.defaultWingReach());
        this.habitGoal = new WyrmHabitGoal(this);
        this.goalSelector.addGoal(1, new SitGoal(this));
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
        builder.define(DATA_BREATH, BreathStream.MAX);
        builder.define(DATA_BREATHING, false);
        builder.define(DATA_BREATH_PITCH, 0.0F);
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
        builder.define(DATA_CALM_TICKS, 0);
        builder.define(DATA_SITTING, false);
        builder.define(DATA_FLIGHT_STAMINA, WyrmRiding.MAX_FLIGHT_STAMINA);
        builder.define(DATA_RIDDEN_FLYING, false);
        builder.define(DATA_FREE_FLIGHT, false);
        builder.define(DATA_FLAPPING, false);
        builder.define(DATA_FLIGHT_PITCH, 0.0F);
        builder.define(DATA_FLIGHT_ROLL, 0.0F);
        builder.define(DATA_FLIGHT_SPEED, 0.0F);
        builder.define(DATA_TRUST, 0);
        builder.define(DATA_TRUST_REQUIRED, 0);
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
        this.entityData.set(DATA_CALM_TICKS, 0);
        this.entityData.set(DATA_SITTING, false);
        this.fedTicks = Math.max(this.fedTicks, com.projectzero.mobs.wyvern.WyvernRules.FED_TICKS_PER_MEAT);
        this.attackController.reset();
        this.getNavigation().stop();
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
        // Natural growth carries on from the start of this stage.
        if (Growth.fromTicks(growthTicks) != g) growthTicks = g.ticks();
        applySize();
    }

    public int growthTicks() { return growthTicks; }

    /** 0..1 from hatchling to adult. */
    public float growthProgress() {
        return Mth.clamp(growthTicks / (float) Growth.ADULT.ticks(), 0.0F, 1.0F);
    }

    public int calmTicks() { return this.entityData.get(DATA_CALM_TICKS); }
    public boolean isCalm() { return !isTamed() && calmTicks() > 0; }
    public boolean isSitting() { return this.entityData.get(DATA_SITTING); }

    public void setSitting(boolean sitting) {
        this.entityData.set(DATA_SITTING, sitting);
        if (sitting) {
            this.getNavigation().stop();
            this.setTarget(null);
            this.attackController.reset();
        }
    }

    /** Feedings a calm young one needs before it is tamed (rolled once, like the Ember Wyvern's 4-6). */
    public int trustRequired() {
        if (this.level().isClientSide()) {
            int synced = this.entityData.get(DATA_TRUST_REQUIRED);
            return synced > 0 ? synced : com.projectzero.mobs.wyvern.WyvernRules.TAME_FEEDINGS_MIN;
        }
        if (trustRequired <= 0) {
            trustRequired = com.projectzero.mobs.wyvern.WyvernRules.TAME_FEEDINGS_MIN + this.random.nextInt(
                    com.projectzero.mobs.wyvern.WyvernRules.TAME_FEEDINGS_MAX - com.projectzero.mobs.wyvern.WyvernRules.TAME_FEEDINGS_MIN + 1);
        }
        // Synced for the taming meter (client/mount/TamingMeter).
        if (this.entityData.get(DATA_TRUST_REQUIRED) != trustRequired) this.entityData.set(DATA_TRUST_REQUIRED, trustRequired);
        return trustRequired;
    }

    /** Wild adults are never tamed, exactly like wild adult Ember Wyverns. */
    public boolean isWildAdult() {
        return !isTamed() && growth() == Growth.ADULT;
    }

    /** Raw beast meat (the Ember Wyvern's food) or this kind's favourite food. */
    public boolean isTamingFood(ItemStack stack) {
        return com.projectzero.mobs.wyvern.WyvernRules.isTamingMeat(stack) || WyrmRules.isFavouriteFood(kind, stack);
    }

    private void enterCalm(@Nullable Player subduer) {
        this.entityData.set(DATA_CALM_TICKS, com.projectzero.mobs.wyvern.WyvernRules.TAME_CALM_TICKS);
        this.setTarget(null);
        this.attackController.reset();
        this.getNavigation().stop();
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.8, getZ(),
                    12, getBbWidth() * 0.4, 0.35, getBbWidth() * 0.4, 0.03);
            sl.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.NEUTRAL, 0.6F, 1.4F);
        }
        trustRequired();   // the meter shows the pips from the first moment of calm (no chat text)
    }

    /** Ember-Wyvern clock: calm countdown, and growth while fed (pauses when hungry). Server side. */
    private void tickTaming() {
        if (calmRetryCooldown > 0) calmRetryCooldown--;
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
        if (isSitting()) {
            this.getNavigation().stop();
        }
        if (isTamed() && growth() != Growth.ADULT && fedTicks > 0) {
            fedTicks--;
            addGrowthTicks(1, true);
        }
    }

    private void addGrowthTicks(int amount, boolean announce) {
        Growth before = growth();
        growthTicks = Math.min(Growth.ADULT.ticks(), growthTicks + amount);
        Growth after = Growth.fromTicks(growthTicks);
        if (after.ordinal() > before.ordinal()) {
            this.entityData.set(DATA_GROWTH, after.ordinal());
            applySize();
            this.level().playSound(null, blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.7F, 1.2F);
            Player o = owner();
            if (announce && o != null) {
                o.displayClientMessage(Component.literal(kind.displayName() + " grew to "
                        + after.id + "!").withStyle(ChatFormatting.AQUA), false);
            }
        }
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
        tag.putFloat("WyrmBreath", breath.reserve());
        tag.putLong("WyrmFedDay", lastFedDay);
        tag.putInt("WyrmFedDays", fedDaysCount);
        tag.putInt("WyrmGrowthTicks", growthTicks);
        tag.putInt("WyrmFedTicks", fedTicks);
        tag.putInt("WyrmTrustRequired", trustRequired);
        tag.putInt("WyrmCalmTicks", calmTicks());
        tag.putBoolean("WyrmSitting", isSitting());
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
        if (tag.contains("WyrmGrowthTicks")) this.growthTicks = tag.getInt("WyrmGrowthTicks");
        setGrowth(g != null ? g : Growth.ADULT);
        this.fedTicks = tag.getInt("WyrmFedTicks");
        this.trustRequired = tag.getInt("WyrmTrustRequired");
        this.entityData.set(DATA_CALM_TICKS, tag.getInt("WyrmCalmTicks"));
        this.entityData.set(DATA_SITTING, tag.getBoolean("WyrmSitting"));
        setSaddled(tag.getBoolean("WyrmSaddled"));
        setTrust(tag.getInt("WyrmTrust"));
        breath.setReserve(tag.contains("WyrmBreath") ? tag.getFloat("WyrmBreath") : BreathStream.MAX);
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
        if (isSitting() || isCalm()) target = null;
        super.setTarget(target);
    }

    /** Holds position while told to sit: nothing else that moves it runs (strolls, habits, following). */
    private static final class SitGoal extends net.minecraft.world.entity.ai.goal.Goal {
        private final AbstractWyrmEntity wyrm;

        SitGoal(AbstractWyrmEntity wyrm) {
            this.wyrm = wyrm;
            this.setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return wyrm.isTamed() && wyrm.isSitting() && !wyrm.isVehicle();
        }

        @Override
        public void start() {
            wyrm.getNavigation().stop();
        }

        @Override
        public void tick() {
            wyrm.getNavigation().stop();
        }
    }

    /**
     * A tamed wyrm drops its wild routine (patrol circles in the sky, cave roosting, ambush waits, fleeing
     * daylight) and behaves like the tamed Ember Wyvern: it walks after its owner (fliers fly after them),
     * sits where told, and keeps its habits. Owner playtest 2026-12-14: tamed ones broke off to patrol or
     * roost instead of following or holding position. Server side, called by each kind's aiStep.
     *
     * @return true when tamed (the kind's wild logic is skipped).
     */
    protected boolean runTamedCompanion() {
        if (!isTamed()) return false;
        if (surfaceFrame.isAttached()) {
            surfaceFrame.detach();
            syncSurfaceFrame();
        }
        if (formationTicks > 0 && !isSitting()) {
            formationTicks--;
            return true;
        }
        boolean flier = this.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
        boolean airborneNav = flier && !isSitting() && !this.onGround() && this.getNavigation().isInProgress();
        this.setNoGravity(airborneNav);
        if (isSitting()) {
            Vec3 dm = this.getDeltaMovement();
            this.setDeltaMovement(0.0, Math.min(dm.y, 0.0), 0.0);
        }
        if (this.isInWater()) {
            setMoveState(WyrmKind.MoveState.SWIMMING);
        } else if (this.onGround()) {
            setMoveState(WyrmKind.MoveState.GROUND);
        } else if (airborneNav) {
            setMoveState(this.getDeltaMovement().y < -0.05 ? WyrmKind.MoveState.GLIDING : WyrmKind.MoveState.FLYING);
        } else if (this.getDeltaMovement().y < -0.25) {
            setMoveState(WyrmKind.MoveState.GLIDING);
            Vec3 dm = this.getDeltaMovement();
            this.setDeltaMovement(dm.x, Math.max(dm.y, -0.3), dm.z);   // wings out to land, as the wild ones glide
        }
        return true;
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
            if (wyrm.isVehicle() || wyrm.isSitting()) return false;
            Player o = wyrm.owner();
            return o != null && !o.isSpectator() && wyrm.getTarget() == null && wyrm.distanceToSqr(o) > 64.0;
        }

        @Override
        public boolean canContinueToUse() {
            if (wyrm.isVehicle() || wyrm.isSitting()) return false;
            Player o = wyrm.owner();
            return o != null && wyrm.getTarget() == null && (wyrm.distanceToSqr(o) > 16.0 || flying(o));
        }

        @Override
        public void tick() {
            Player o = wyrm.owner();
            if (o == null || wyrm.flyInFormation(o)) return;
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

        private static boolean flying(Player o) {
            return o.getVehicle() instanceof LivingEntity mount && !mount.onGround() && !mount.isInWater();
        }

        @Override
        public void stop() {
            wyrm.getNavigation().stop();
        }
    }

    /**
     * Flying behind its owner's mount as geese fly (owner 2026-12-26): a wedge, left and right in turn, each a little
     * back and above, in the smooth air off the wingtip ahead. Keeps up by flying as fast as the leader does.
     *
     * @return false when the owner is not in the air on a mount, or this kind cannot fly
     */
    private boolean flyInFormation(Player owner) {
        if (!kind.canFly() || !(owner.getVehicle() instanceof LivingEntity lead) || lead == this
                || lead.onGround() || lead.isInWater()) return false;
        int place = 0;
        for (AbstractWyrmEntity other : this.level().getEntitiesOfClass(AbstractWyrmEntity.class,
                lead.getBoundingBox().inflate(72.0), w -> w != this && w.kind.canFly() && !w.isVehicle()
                        && !w.isSitting() && owner.getUUID().equals(w.ownerId()))) {
            if (other.getId() < this.getId()) place++;
        }
        int row = place / 2 + 1;
        double side = (place % 2 == 0 ? 1 : -1) * row * (4.5 + this.getBbWidth() + lead.getBbWidth() * 0.5);
        Vec3 ahead = Vec3.directionFromRotation(0F, lead.yBodyRot);
        Vec3 slot = lead.position().subtract(ahead.scale(row * (3.5 + this.getBbWidth())))
                .add(-ahead.z * side, 0.8 * row, ahead.x * side);
        Vec3 leadMove = new Vec3(lead.getX() - lead.xo, lead.getY() - lead.yo, lead.getZ() - lead.zo);
        Vec3 off = slot.subtract(this.position());
        double gap = off.length();
        // matching the leader keeps the place; the rest closes the gap, never faster than half again
        Vec3 want = leadMove.add(gap < 0.2 ? Vec3.ZERO : off.scale(Math.min(gap * 0.09, 0.55 + leadMove.length() * 0.5) / gap));
        this.getNavigation().stop();
        this.setNoGravity(true);
        this.setDeltaMovement(this.getDeltaMovement().lerp(want, 0.22));
        this.hasImpulse = true;
        float yaw = gap > 9.0 ? (float) (Mth.atan2(off.z, off.x) * Mth.RAD_TO_DEG) - 90F : lead.yBodyRot;
        this.setYRot(Mth.approachDegrees(this.getYRot(), Mth.rotLerp(0.2F, this.getYRot(), yaw), 10F));
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
        formationTicks = 5;
        setMoveState(want.y < -0.12 ? WyrmKind.MoveState.GLIDING : WyrmKind.MoveState.FLYING);
        return true;
    }

    /** Just flew in formation: the companion routine leaves gravity and the pose alone. */
    private int formationTicks;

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
    /** The support side of the wall/ceiling the ridden climber clings to, for WyvernControlPacket. */
    public int riderSurfaceCode() {
        if (!surfaceFrame.isAttached()) return com.projectzero.network.WyvernControlPacket.NO_SURFACE;
        Vec3 n = surfaceFrame.targetNormal();
        return com.projectzero.network.WyvernControlPacket.packNormal(n.x, n.y, n.z);
    }

    /** Server: the rider's client says which surface the mount clings to (it moves the mount itself). */
    public void applyRiderSurface(int surface) {
        if (!kind.canClimb()) return;
        Vec3 normal = com.projectzero.network.WyvernControlPacket.unpackNormal(surface);
        if (normal == null || normal.lengthSqr() < 0.25) {
            if (surfaceFrame.isAttached()) surfaceFrame.detach();
            this.setNoGravity(false);
            if (moveState() == WyrmKind.MoveState.CLIMBING) setMoveState(WyrmKind.MoveState.GROUND);   // observers stop the crawl
        } else {
            surfaceFrame.attachNormal(normal);
            this.setNoGravity(true);
            this.fallDistance = 0.0F;
            setMoveState(WyrmKind.MoveState.CLIMBING);
        }
        syncSurfaceFrame();
    }

    public void syncSurfaceFrame() {
        Vec3 n = surfaceFrame.targetNormal();
        this.entityData.set(DATA_SURF_NX, (float) n.x);
        this.entityData.set(DATA_SURF_NY, (float) n.y);
        this.entityData.set(DATA_SURF_NZ, (float) n.z);
        this.entityData.set(DATA_CLIMB_ATTACHED, surfaceFrame.isAttached());
    }

    public float neckYaw(float partialTick) { return neckYaw.get(partialTick); }
    public float neckPitch(float partialTick) { return neckPitch.get(partialTick); }
    public float tailYaw(int link, float partialTick) { return tailYaw.get(link, partialTick); }
    public float tailPitch(int link, float partialTick) { return tailPitch.get(link, partialTick); }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData res = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        this.setWingReach(kind.defaultWingReach());
        MobScaling.apply(this, kind.rank(), kind.rank().minLevel());
        // A spawn egg gives a wild young one, like the Ember Wyvern's egg, so it can be tamed and raised.
        if (spawnType == MobSpawnType.SPAWN_EGG && kind.bodyPlan() != WyrmKind.BodyPlan.SERPENT) {
            setGrowth(Growth.YOUNG);
        }
        if ((spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION)
                && level.getLevel() instanceof ServerLevel sl) {
            WyrmTrust.tryPlaceNaturalNest(sl, this);
        }
        return res;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide() && this.isControlledByLocalInstance() && kind.canClimb()) {
            // The local rider steers the climb: keep our own frame (sent to the server in WyvernControlPacket).
            surfaceFrame.tickSmooth();
            riding.syncFromServer(
                    this.entityData.get(DATA_RIDDEN_FLYING),
                    this.entityData.get(DATA_FREE_FLIGHT),
                    this.entityData.get(DATA_FLIGHT_PITCH),
                    this.entityData.get(DATA_FLIGHT_ROLL),
                    this.entityData.get(DATA_FLIGHT_SPEED));
            tickSpringChain();
        } else if (this.level().isClientSide()) {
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
            // Touchdown grace for Shift (see shouldBlockSneakDismount).
            if (this.isVehicle() && !surfaceFrame.isGripping() && !nearGroundOrWater(0.6)) airGraceTicks = 14;
            else if (airGraceTicks > 0) airGraceTicks--;
            if (habit() != WyrmHabit.NONE) {
                int nextTick = habitTick() + 1;
                if (habitDuration > 0 && nextTick > habitDuration) {
                    clearHabit();
                } else {
                    this.entityData.set(DATA_HABIT_TICK, nextTick);
                }
            }
            trustController.tickServer();
            tickTaming();
            tickSpringChain();
            attackController.tick();
            tickBreathFx();
        }
        tickContactShift();
    }

    // ---- Climbing contact (owner 2026-12-15: the ridden climb "looks weird"). The hitbox is a box that never
    // turns, and the body turns about its middle, so on a wall the belly stood a few tenths of a block off the
    // stone and the claws hung in the air. Each tick the stone under the turned body is felt with short rays
    // and the model (and the rider's seat) is moved onto it. ----
    private Vec3 contactShift = Vec3.ZERO, prevContactShift = Vec3.ZERO;

    /** World-space move that sets the turned body's belly on the stone it clings to (render and seat). */
    public Vec3 contactShift(float partial) {
        return prevContactShift.lerp(contactShift, Mth.clamp(partial, 0.0F, 1.0F));
    }

    private void tickContactShift() {
        prevContactShift = contactShift;
        Vec3 target = Vec3.ZERO;
        if (kind.canClimb() && surfaceFrame.isAttached()) {
            Vec3 n = surfaceFrame.currentNormal();
            if (n.y < 0.97) {
                double hh = this.getBbHeight() * 0.5;
                Vec3 c = this.position().add(0.0, hh, 0.0);
                Vec3 a = n.cross(new Vec3(0.0, 1.0, 0.0));
                if (a.lengthSqr() < 0.01) a = n.cross(new Vec3(1.0, 0.0, 0.0));
                a = a.normalize();
                Vec3 b = n.cross(a).normalize();
                double spread = Math.min(0.7, this.getBbWidth() * 0.35);
                Vec3[] offsets = {Vec3.ZERO, a.scale(spread), a.scale(-spread), b.scale(spread), b.scale(-spread)};
                double nearest = Double.MAX_VALUE;
                for (Vec3 o : offsets) {
                    Vec3 from = c.add(o);
                    Vec3 to = from.subtract(n.scale(hh + 1.6));
                    net.minecraft.world.phys.BlockHitResult hit = this.level().clip(new net.minecraft.world.level.ClipContext(
                            from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                            net.minecraft.world.level.ClipContext.Fluid.NONE, this));
                    if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                        nearest = Math.min(nearest, hit.getLocation().distanceTo(from));
                    }
                }
                if (nearest < Double.MAX_VALUE) {
                    // The belly is hh below the middle along the turned up axis; the stone is `nearest` away.
                    double s = Mth.clamp(nearest - hh, -0.4, 1.0);
                    target = n.scale(-s);
                }
            }
        }
        contactShift = contactShift.lerp(target, 0.35);
        if (contactShift.lengthSqr() < 1.0E-6 && target == Vec3.ZERO) contactShift = Vec3.ZERO;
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
        return growth() != Growth.HATCHLING;    // like the Ember Wyvern: young ones ride (ground and glides)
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
    public Quaternionf bodyWorldRotation(float partial) { return riding.bodyWorldRotation(partial); }
    public boolean isRiderClimbing() { return riding.isRiderClimbing(); }
    public Quaternionf climbView(float partial) { return riding.climbView(partial); }
    public void turnClimbView(float dYaw, float dPitch) { riding.turnClimbView(dYaw, dPitch); }
    public float visualScale() { return this.getScale(); }
    /**
     * Server: Shift brakes instead of dismounting only while really in the air, or for a moment after
     * touching down (so a braked landing doesn't drop the rider). The rider's client moves the mount, so the
     * server can't use its own flight state (it was never set there) or onGround; it checks for ground or
     * water under the hitbox. Holding a wall or ceiling, Shift lets go of the mount (owner 2026-12-14: "I
     * can't shift to get off").
     */
    public boolean shouldBlockSneakDismount() {
        if (!this.isAlive() || surfaceFrame.isGripping()) return false;
        return !nearGroundOrWater(0.6) || airGraceTicks > 0;
    }

    public boolean nearGroundOrWater(double reach) {
        if (this.onGround() || this.isInWater()) return true;
        net.minecraft.world.phys.AABB below = this.getBoundingBox().expandTowards(0.0, -reach, 0.0);
        return !this.level().noCollision(this, below) || this.level().containsAnyLiquid(below);
    }

    private int airGraceTicks = 0;

    public Vec3 riderSeat(float partial) {
        Vec3 base = new Vec3(Mth.lerp(partial, this.xo, this.getX()), Mth.lerp(partial, this.yo, this.getY()),
                Mth.lerp(partial, this.zo, this.getZ()));
        return base.add(seatOffset(partial));
    }

    /**
     * The saddle seat from the feet, turned with the whole body (flight pitch and roll, walls and ceilings)
     * about the middle of the hitbox, where WyrmRenderer turns the model, so the rider stays in the saddle.
     */
    private Vec3 seatOffset(float partial) {
        float pivot = this.getBbHeight() * 0.5F;
        Vector3f seat = new Vector3f(0.0F, this.getBbHeight() * SEAT_HEIGHT - pivot, seatForward() * this.getScale());
        riding.bodyWorldRotation(partial).transform(seat);
        Vec3 contact = contactShift(partial);   // the body set onto the stone it climbs
        return new Vec3(seat.x + contact.x, seat.y + pivot + contact.y, seat.z + contact.z);
    }

    /**
     * The saddle sits on top of the back, over the middle of the torso (owner playtest 2026-12-14: the
     * rider sat sunk into the body and too far back). The model's back stands at 85% of the hitbox
     * (tools/mobs/wyrms.py fits each rig so); the torso middle is (depth/2 - 8) px ahead of the origin,
     * times the rig's scale.
     */
    private static final float SEAT_HEIGHT = 0.90F;

    private float seatForward() {
        return switch (kind) {
            case GLOOMHOLLOW_WYVERN -> 0.0F;
            case REEDMIRE_WYVERN -> 0.114F;
            case RIMECREST_WYVERN -> 0.059F;
            case CRAGBACK_DRAKE -> 0.17F;
            case CINDERHORN_DRAKE -> 0.289F;
            case HAILWING -> 0.103F;
            case SUNCOWL_DRAKE -> 0.158F;
            case BELLMANE_DRAKE -> 0.183F;
            case SKERRYFIN_DRAKE -> 0.447F;
            case KILNHEART_DRAKE -> 0.371F;
            default -> 0.0F;
        };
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
        if (attackKind == 1) {
            // Kinds with a breath pour it for as long as the key is held; the others have one big special.
            if (breathElement() != null) breath.hold();
            else attackController.tryStartAttack(riderSpecialAttackId());
            return;
        }
        if (kind.bodyPlan() == WyrmKind.BodyPlan.SERPENT) {
            attackController.tryStartAttack(riderPrimaryAttackId());
            return;
        }
        // Held bites run as a combo: right, left, then the kind's own heavy blow.
        long now = this.level().getGameTime();
        if (now - riderComboAt > 30L) riderCombo = 0;
        String next = riderCombo == 0 ? "rider_bite" : riderCombo == 1 ? "rider_left_bite" : riderPrimaryAttackId();
        if (!attackController.tryStartAttack(next)) {
            if (riderCombo == 2 && attackController.cooldownRemaining(next) > 0) riderCombo = 0;
            return;
        }
        riderComboAt = now;
        riderCombo = (riderCombo + 1) % 3;
    }

    // ---- the held breath (BreathStream)
    private final BreathStream breath = new BreathStream(this, this, WyrmRules.RIDER_BREATH_DAMAGE);
    private int riderCombo;
    private long riderComboAt;

    @Override public BreathStream breath() { return breath; }
    @Override public boolean isBreathing() { return this.entityData.get(DATA_BREATHING); }
    @Override public float breathReserve() { return Mth.clamp(this.entityData.get(DATA_BREATH) / BreathStream.MAX, 0F, 1F); }

    @Override
    public @Nullable BreathStream.Element breathElement() {
        return switch (kind) {
            case CINDERHORN_DRAKE, KILNHEART_DRAKE -> BreathStream.Element.FIRE;
            case SUNCOWL_DRAKE -> BreathStream.Element.DUST;
            case SKERRYFIN_DRAKE -> BreathStream.Element.BRINE;
            case RIMECREST_WYVERN, HAILWING -> BreathStream.Element.FROST;
            case REEDMIRE_WYVERN -> BreathStream.Element.VENOM;
            default -> null;
        };
    }

    @Override
    public Vec3 breathMouth() {
        return this.getEyePosition().add(breathAim().scale(this.getBbWidth() * 0.7));
    }

    /** Along the nose in free flight, where the rider looks otherwise, at the prey when wild. */
    @Override
    public Vec3 breathAim() {
        LivingEntity rider = this.getControllingPassenger();
        if (rider == null) return Vec3.directionFromRotation(this.entityData.get(DATA_BREATH_PITCH), this.getYRot());
        if (riding.isFreeFlying()) return Vec3.directionFromRotation(riding.flightTiltPitch(), this.getYRot());
        return rider.getLookAngle();
    }

    @Override
    public boolean breathSpares(Entity other) {
        if (other == this || this.hasPassenger(other)) return true;
        java.util.UUID owner = ownerId();
        if (owner == null) return other instanceof AbstractWyrmEntity;
        return owner.equals(other.getUUID())
                || other instanceof net.minecraft.world.entity.OwnableEntity pet && owner.equals(pet.getOwnerUUID())
                || other instanceof AbstractWyrmEntity w && owner.equals(w.ownerId());
    }

    private String riderPrimaryAttackId() {
        return switch (kind) {
            case GLOOMHOLLOW_WYVERN -> "wing_rake";
            case REEDMIRE_WYVERN -> "lunge_bite";
            case RIMECREST_WYVERN -> "wing_buffet";
            case CRAGBACK_DRAKE -> "claw_combo_1";
            case CINDERHORN_DRAKE -> "tail_slam";
            case STORMTHREAD_SERPENT -> "bite_dive";
            case HAILWING -> "wing_buffet";
            case SUNCOWL_DRAKE -> "sprint_rake";
            case BELLMANE_DRAKE, SKERRYFIN_DRAKE -> "claw_combo_1";
            case KILNHEART_DRAKE -> "tail_slam";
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
            case HAILWING -> "frost_puff_breath";
            case SUNCOWL_DRAKE -> "dust_breath";
            case BELLMANE_DRAKE -> "bell_roar";
            case SKERRYFIN_DRAKE -> "brine_breath";
            case KILNHEART_DRAKE -> "fire_breath";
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
        // asleep: only a step close by wakes it, and a crouching one can come much closer
        if (habit() == WyrmHabit.REST && this.getLastHurtByMob() == null
                && this.distanceToSqr(candidate) > (candidate.isShiftKeyDown() ? 9.0 : 81.0)) return false;
        if (nestPos != null && this.getLastHurtByMob() == null) {
            return candidate.blockPosition().distSqr(nestPos) <= WyrmRules.NEST_GUARD_RADIUS * WyrmRules.NEST_GUARD_RADIUS;
        }
        return warnedOrLoom(candidate);
    }

    private int loomWarnedId = -1;
    private long loomWarnedAt = Long.MIN_VALUE / 2;

    /**
     * The menace loom (DESIGN §32j, owner reference 2026-12-21): before a wild adult on the ground goes for
     * a player it has not hurt or been hurt by, it rears up once on its wing-arms, wings half spread, neck
     * high and jaws open ({@link WyrmHabit#THREAT_LOOM}). Back off and it lets you go; stay and it attacks
     * when the loom ends. Nest guarding and revenge skip the warning.
     */
    private boolean warnedOrLoom(LivingEntity candidate) {
        if (this.getLastHurtByMob() != null) return true;
        long now = this.level().getGameTime();
        if (candidate.getId() == loomWarnedId && now - loomWarnedAt <= WyrmRules.LOOM_WARNING_MEMORY_TICKS) {
            return habit() != WyrmHabit.THREAT_LOOM;
        }
        if (moveState() != WyrmKind.MoveState.GROUND || !this.onGround()) return true;
        if (!habitGoal.triggerLoom(candidate)) return true;
        loomWarnedId = candidate.getId();
        loomWarnedAt = now;
        return false;
    }

    /** Whether it can start one of its idle habits here: habits need the ground, except the serpent's. */
    public boolean canIdleHabit() {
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

    /** For tests: poses the habit at once. */
    public void forceHabit(WyrmHabit habit) {
        habitGoal.force(habit);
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
        // World axes (LivingEntity adds it to the position as is), so it turns with the body. The last
        // argument is the entity scale, not a partial tick.
        return seatOffset(1.0F);
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        // Mounting starts from the ground pose; the rider can walk it back onto a wall.
        if (!this.level().isClientSide() && surfaceFrame.isAttached()) {
            surfaceFrame.detach();
            this.setNoGravity(false);
            syncSurfaceFrame();
        }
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

    /** Climbing moves up and down walls, so the crawl's stride counts vertical travel too. */
    @Override
    public void calculateEntityAnimation(boolean includeHeight) {
        super.calculateEntityAnimation(includeHeight || moveState() == WyrmKind.MoveState.CLIMBING);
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
        boolean wasCalm = isCalm();
        float prevHealth = this.getHealth();
        boolean res = super.hurt(source, amount);
        if (!res || this.level().isClientSide()) return res;
        Entity attacker = source.getEntity();
        if (!isTamed() && isAlive()) {
            // The Ember Wyvern's way: beat a wild young one down below a third of its health and it calms
            // for 20 s; hitting it while calm breaks the calm and the feedings so far.
            if (wasCalm) {
                setTrust(0);
                this.entityData.set(DATA_CALM_TICKS, 0);
                this.calmRetryCooldown = com.projectzero.mobs.wyvern.WyvernRules.TAME_CALM_RETRY_COOLDOWN;
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getY() + getBbHeight() * 0.7, getZ(),
                            6, 0.5, 0.4, 0.5, 0.02);
                }
                if (attacker instanceof Player p && !p.isCreative() && !p.isSpectator()) this.setTarget(p);
            } else if (!isWildAdult() && calmRetryCooldown <= 0) {
                float threshold = this.getMaxHealth() * com.projectzero.mobs.wyvern.WyvernRules.TAME_CALM_HEALTH_FRACTION;
                if (this.getHealth() <= threshold && (prevHealth > threshold || attacker instanceof Player)) {
                    enterCalm(attacker instanceof Player p ? p : null);
                }
            }
        } else if (isTamed() && isSitting() && attacker instanceof LivingEntity living
                && !living.getUUID().equals(ownerId())) {
            setSitting(false);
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

    /** The air on the wings and tail (client side, for WyrmModel). */
    private final com.projectzero.mobs.flight.AeroState aero = new com.projectzero.mobs.flight.AeroState();

    public com.projectzero.mobs.flight.AeroState aero() {
        return aero;
    }

    private @Nullable WyrmGenes genes;
    private @Nullable java.util.UUID genesFor;

    /** This animal's own looks. */
    public WyrmGenes genes() {
        if (genes == null || !this.getUUID().equals(genesFor)) genes = WyrmGenes.of(genesFor = this.getUUID());
        return genes;
    }

    // ---- wild flight (owner 2026-12-26): maneuvers on the server, and a body that tilts with its own path
    /** How this kind fights in the air, or null for kinds that don't. */
    protected @Nullable WyrmManeuvers maneuvers;
    private float wildPitch, wildPitchO, wildRoll, wildRollO, wildYawO;

    /** A flying hunter chooses its own attacks (WyrmManeuvers); on foot the usual picker does. */
    @Override
    public boolean canStartAttack(LivingEntity target) {
        return maneuvers == null || isTamed() || isVehicle() || maneuvers.landed();
    }

    /** A breath from the air reaches the ground under it, and a dive hits on the way through. */
    @Override
    public double verticalReach(EnemyAttack attack) {
        return attack.id().contains("breath") ? 7.0 : attack.id().startsWith("dive") || isVehicle() ? 2.5 : 0.8;
    }

    /** Client: an unridden flyer's nose follows its path and it banks into its turns. */
    private void tickWildTilt(boolean airborne, Vec3 vel) {
        wildPitchO = wildPitch;
        wildRollO = wildRoll;
        float dYaw = Mth.wrapDegrees(this.yBodyRot - wildYawO);
        wildYawO = this.yBodyRot;
        float pitch = 0F, roll = 0F;
        if (airborne && !this.isVehicle()) {
            double flat = vel.horizontalDistance();
            pitch = flat < 0.14 ? -14F : Mth.clamp((float) (-Mth.atan2(vel.y, flat) * Mth.RAD_TO_DEG) * 0.85F, -45F, 68F);
            roll = Mth.clamp(dYaw * 7F, -58F, 58F) * (float) Mth.clamp(flat / 0.3, 0.0, 1.0);
        }
        wildPitch += (pitch - wildPitch) * 0.16F;
        wildRoll += (roll - wildRoll) * 0.12F;
    }

    public Quaternionf wildTilt(float partial) {
        float p = Mth.lerp(partial, wildPitchO, wildPitch), r = Mth.lerp(partial, wildRollO, wildRoll);
        if (Math.abs(p) < 0.1F && Math.abs(r) < 0.1F) return new Quaternionf();
        return new Quaternionf().rotateX(p * Mth.DEG_TO_RAD).rotateZ(r * Mth.DEG_TO_RAD);
    }

    /**
     * The breath as it builds and blows: sparks gather in the open jaws all through the wind-up, so it can be read
     * from the ground, then the stream runs for the whole strike. A rider's held breath runs here too.
     */
    private void tickBreathFx() {
        if (!(this.level() instanceof ServerLevel sl)) return;
        boolean held = breath.tickServer(this.isVehicle() && breathElement() != null);
        EnemyAttack atk = attackController.currentAttack();
        EnemyAttackPhase phase = attackController.phase();
        boolean attack = atk != null && atk.id().contains("breath");
        // A wild one's breath is an attack with a wind-up; the stream itself looks the same.
        boolean blowing = attack && (phase == EnemyAttackPhase.STRIKE || phase == EnemyAttackPhase.END_POSE);
        this.entityData.set(DATA_BREATHING, held || blowing);
        this.entityData.set(DATA_BREATH, blowing ? BreathStream.MAX : breath.reserve());
        if (!attack) return;
        Vec3 look = breathDirection();
        this.entityData.set(DATA_BREATH_PITCH, (float) (-Math.asin(Mth.clamp(look.y, -1.0, 1.0)) * Mth.RAD_TO_DEG));
        if (phase != EnemyAttackPhase.WINDUP && phase != EnemyAttackPhase.SIGNAL) return;
        var spark = breathElement() == null ? ParticleTypes.CLOUD : switch (breathElement()) {
            case FIRE -> ParticleTypes.FLAME;
            case FROST -> ParticleTypes.SNOWFLAKE;
            case VENOM -> ParticleTypes.ITEM_SLIME;
            case DUST -> ParticleTypes.WHITE_ASH;
            case BRINE -> ParticleTypes.SPLASH;
        };
        Vec3 mouth = this.getEyePosition().add(look.scale(this.getBbWidth() * 0.55));
        float k = phase == EnemyAttackPhase.SIGNAL ? 1F : Math.min(1F, attackController.phaseTick() / 10F);
        double r = 0.7 * (1.2 - k);
        sl.sendParticles(spark, mouth.x, mouth.y, mouth.z, 1 + (int) (k * 4), r, r, r, 0.01);
        if (phase == EnemyAttackPhase.SIGNAL) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, mouth.x, mouth.y, mouth.z, 3, 0.2, 0.2, 0.2, 0.05);
        }
    }

    /** Where a breath goes: down at the target from the air, or straight along the look. */
    protected Vec3 breathDirection() {
        LivingEntity t = this.getTarget();
        Vec3 look = this.getLookAngle();
        if (this.isVehicle() || t == null) return look.normalize();
        Vec3 to = t.getEyePosition().subtract(this.getEyePosition());
        double flat = Math.max(0.1, to.horizontalDistance());
        Vec3 ahead = Vec3.directionFromRotation(0F, this.getYRot());
        return new Vec3(ahead.x, Mth.clamp(to.y / flat, -1.6, 0.8), ahead.z).normalize();
    }

    /** Client tick of the shared aero state and downdraft (owner 2026-12-19), for every viewer. */
    private void tickAero() {
        if (!this.level().isClientSide()) return;
        breath.tickClient(isBreathing() && this.isVehicle());
        if (kind.bodyPlan() == WyrmKind.BodyPlan.SERPENT) return;
        WyrmKind.MoveState ms = moveState();
        boolean airborne = (ms == WyrmKind.MoveState.FLYING || ms == WyrmKind.MoveState.GLIDING)
                && !this.onGround() && !this.isInWater();
        Vec3 vel = new Vec3(this.getX() - this.xo, this.getY() - this.yo, this.getZ() - this.zo);
        tickWildTilt(airborne, vel);
        boolean beating = isFlapping() || (ms == WyrmKind.MoveState.FLYING && !this.isVehicle());
        double speed = Math.max(riding.airspeed(1.0F), vel.length());
        boolean braking = riding.isRecovering() || riding.isFlaring() || riding.isBraking()
                || (airborne && this.isVehicle() && !riding.isFreeFlying());
        boolean hard = beating && (vel.y > 0.03 || speed < 0.65 || braking);
        double below = nearGroundOrWater(2.0) ? 1.0 : nearGroundOrWater(4.5) ? 3.5 : 99.0;
        aero.tick(this.level(), this.position(), this.getId(), new com.projectzero.mobs.flight.AeroState.Input(
                riding.bodyWorldRotation(1.0F), vel, speed, WyrmRiding.CRUISE_SPEED, airborne, airborne,
                hard, beating && !hard, braking, below));
        com.projectzero.mobs.flight.Downdraft.tick(this, aero, airborne, vel, this.getBbWidth() * 1.3, this.getScale());
    }

    private void tickSpringChain() {
        tickAero();
        float dYaw = Mth.wrapDegrees(this.yBodyRot - prevBodyYawForSpring);
        prevBodyYawForSpring = this.yBodyRot;
        float vy = (float) Mth.clamp(this.getDeltaMovement().y, -1.0, 1.0);

        // Neck leads slightly into turns and climbs, then settles.
        neckYaw.tick(-dYaw * 0.28F);
        neckPitch.tick(vy * 18.0F);
        // Tail swings against the turn and the climb; the wave runs back down the links.
        tailYaw.tick(-dYaw * 1.4F);
        tailPitch.tick(-vy * 22.0F);
    }

    /**
     * The Ember Wyvern's interactions, one for one (owner 2026-12-14: "should be like the young wyvern"):
     * wild adults refuse food and saddles; a wild young one takes food only while calm and is tamed after
     * 4-6 feedings; the owner feeds to heal and speed growth, saddles with a Wyvern Saddle, unsaddles with
     * shears, sneaks with an empty hand to sit or stand, and uses it to mount.
     */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        boolean client = this.level().isClientSide();

        if (isWildAdult()) {
            if (!client && (isTamingFood(stack) || stack.getItem() instanceof WyvernSaddleItem)) {
                player.displayClientMessage(Component.translatable("notice.projectzero.wyvern.wild_adult_reject")
                        .withStyle(ChatFormatting.RED), true);
                return InteractionResult.CONSUME;
            }
            return super.mobInteract(player, hand);
        }

        if (!isTamed()) {
            if (!isTamingFood(stack)) return super.mobInteract(player, hand);
            if (client) return InteractionResult.SUCCESS;
            if (!isCalm()) {
                player.displayClientMessage(Component.translatable("notice.projectzero.wyvern.too_hostile")
                        .withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.CONSUME;
            }
            if (!player.getAbilities().instabuild) stack.shrink(1);
            int next = trust() + 1;
            int required = trustRequired();
            setTrust(next);
            this.entityData.set(DATA_CALM_TICKS, com.projectzero.mobs.wyvern.WyvernRules.TAME_CALM_TICKS);
            this.heal(com.projectzero.mobs.wyvern.WyvernRules.TAME_FEED_HEAL);
            this.level().playSound(null, blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL,
                    0.9F, 0.95F + this.random.nextFloat() * 0.15F);
            if (next >= required) {
                tameTo(player);
                setHealth(getMaxHealth());
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight() * 0.7, getZ(),
                            14, 0.5, 0.4, 0.5, 0.04);
                }
                player.displayClientMessage(Component.literal(kind.displayName() + " is now yours!")
                        .withStyle(ChatFormatting.AQUA), true);
            } else {
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + getBbHeight() * 0.6, getZ(),
                            7, 0.5, 0.35, 0.5, 0.02);
                }
            }
            return InteractionResult.CONSUME;
        }

        if (!player.getUUID().equals(ownerId())) return super.mobInteract(player, hand);

        // Feed: heal, keep fed, and speed up growth.
        if (isTamingFood(stack)) {
            if (client) return InteractionResult.SUCCESS;
            if (!player.getAbilities().instabuild) stack.shrink(1);
            this.heal(com.projectzero.mobs.wyvern.WyvernRules.TAMED_FEED_HEAL);
            fedTicks = Math.min(com.projectzero.mobs.wyvern.WyvernRules.MAX_FED_TICKS,
                    fedTicks + com.projectzero.mobs.wyvern.WyvernRules.FED_TICKS_PER_MEAT);
            boolean growing = growth() != Growth.ADULT;
            if (growing) addGrowthTicks(com.projectzero.mobs.wyvern.WyvernRules.FEED_GROWTH_BOOST_TICKS, true);
            this.level().playSound(null, blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.9F, 1.0F);
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight() * 0.65, getZ(),
                        5, 0.4, 0.3, 0.4, 0.02);
            }
            if (growing) {
                int pct = Math.round(growthProgress() * 100.0F);
                player.displayClientMessage(Component.translatable("notice.projectzero.wyvern.fed_growth",
                        Component.translatable("wyvern.projectzero.stage." + growth().id), pct)
                        .withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResult.CONSUME;
        }

        // Saddle on.
        if (stack.getItem() instanceof WyvernSaddleItem && !isSaddled()) {
            if (client) return InteractionResult.SUCCESS;
            if (!canBeSaddled()) {
                player.displayClientMessage(Component.literal(kind.bodyPlan() == WyrmKind.BodyPlan.SERPENT
                        ? kind.displayName() + " can't wear a saddle."
                        : kind.displayName() + " is still too small to wear a saddle.").withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.CONSUME;
            }
            if (!player.getAbilities().instabuild) stack.shrink(1);
            setSaddled(true);
            this.level().playSound(null, blockPosition(), SoundEvents.HORSE_SADDLE, SoundSource.NEUTRAL, 0.9F, 0.95F);
            player.displayClientMessage(Component.translatable("notice.projectzero.wyvern.saddled")
                    .withStyle(ChatFormatting.AQUA), true);
            return InteractionResult.CONSUME;
        }

        // Saddle off with shears.
        if (stack.is(Items.SHEARS) && isSaddled()) {
            if (client) return InteractionResult.SUCCESS;
            setSaddled(false);
            if (this.isVehicle()) this.ejectPassengers();
            ItemStack drop = new ItemStack(ModItems.WYVERN_SADDLE.get());
            if (!player.getInventory().add(drop)) player.drop(drop, false);
            if (!player.getAbilities().instabuild) stack.hurtAndBreak(1, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
            this.level().playSound(null, blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.NEUTRAL, 0.9F, 1.0F);
            player.displayClientMessage(Component.translatable("notice.projectzero.wyvern.unsaddled")
                    .withStyle(ChatFormatting.AQUA), true);
            return InteractionResult.CONSUME;
        }

        // Sneak + empty hand: sit / stand (a happy purr when it settles down).
        if (player.isShiftKeyDown() && stack.isEmpty()) {
            if (!client) {
                boolean sit = !isSitting();
                setSitting(sit);
                if (sit) habitGoal.triggerPurr(player);
                player.displayClientMessage(Component.translatable(
                        sit ? "notice.projectzero.wyvern.sit" : "notice.projectzero.wyvern.stand")
                        .withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResult.sidedSuccess(client);
        }

        // Use: mount when saddled.
        if (isSaddled() && !this.isVehicle() && !player.isShiftKeyDown()) {
            if (!client) {
                setSitting(false);
                setTarget(null);
                player.setYRot(this.getYRot());
                player.setXRot(this.getXRot());
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(client);
        }
        return super.mobInteract(player, hand);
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
        var cached = SettlementPlanner.findCachedPlanCovering(com.projectzero.worldgen.continent.Continent.orFirst(level), px, pz);
        if (cached != null) return true;

        // 2. Deterministic Tier 2-4 sites (check within town radius + 128).
        var cp = new net.minecraft.world.level.ChunkPos(pos);
        var plans = CivilizationSiteIndex.plansCoveringNow(level, cp);
        if (plans == null) return true;     // a town may stand here: no wyrm until that is known
        for (var plan : plans) {
            var center = plan.squareCenter;
            double safeR = plan.plannedRadius + WyrmRules.TOWN_EXCLUSION_MARGIN;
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
