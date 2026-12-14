package com.projectzero.mobs.drake;

import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.gates.MobScaling;
import com.projectzero.mobs.drake.climb.SurfaceFrame;
import com.projectzero.worldgen.civ.CivilizationSiteIndex;
import com.projectzero.worldgen.civ.SettlementPlanner;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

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

    /** Growth stages for the new kinds, as fractions of the adult size (owner 2026-12-14: tame and grow them). */
    public enum Growth {
        HATCHLING("hatchling", 0.30F), YOUNG("young", 0.50F), JUVENILE("juvenile", 0.75F), ADULT("adult", 1.0F);
        public final String id;
        public final float scale;
        Growth(String id, float scale) { this.id = id; this.scale = scale; }
        public static @Nullable Growth byId(String id) {
            for (Growth g : values()) if (g.id.equalsIgnoreCase(id)) return g;
            return null;
        }
    }

    public static final int TAIL_SPRING_LINKS = 6;

    protected final WyrmKind kind;
    protected final EnemyAttackController attackController = new EnemyAttackController(this, this);
    protected final SurfaceFrame surfaceFrame = new SurfaceFrame();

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
        this.goalSelector.addGoal(2, new FollowOwnerGoal(this));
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
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("WyrmOwner")) this.entityData.set(DATA_OWNER, java.util.Optional.of(tag.getUUID("WyrmOwner")));
        Growth g = tag.contains("WyrmGrowth") ? Growth.byId(tag.getString("WyrmGrowth")) : null;
        setGrowth(g != null ? g : Growth.ADULT);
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
            Player o = wyrm.owner();
            return o != null && !o.isSpectator() && wyrm.getTarget() == null && wyrm.distanceToSqr(o) > 64.0;
        }

        @Override
        public boolean canContinueToUse() {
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
            tickSpringChain();
        } else {
            int flash = specialFlashTicks();
            if (flash > 0) setSpecialFlashTicks(flash - 1);
            tickSpringChain();
            attackController.tick();
        }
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

    /** Wild kinds are NOT tameable and NOT rideable in this pass (Task 3). */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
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
