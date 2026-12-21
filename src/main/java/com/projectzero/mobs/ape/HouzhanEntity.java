package com.projectzero.mobs.ape;

import com.projectzero.affinity.AffinityService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.ParryableAttack;
import com.projectzero.combat.PoiseRules;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.ShieldRules;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.WeaponFeelRules;
import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.equipment.AccessoryData;
import com.projectzero.gates.BossArenaLockService;
import com.projectzero.gates.GateRank;
import com.projectzero.jobs.JobRarity;
import com.projectzero.lairs.LairHeartBlockEntity;
import com.projectzero.lairs.LairLord;
import com.projectzero.leveling.Stat;
import com.projectzero.registry.ModItems;
import com.projectzero.registry.ModSounds;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Houzhan, the Cloudstep Ape: B-rank Sky Pillars biome lord (Beast; weak Hex & Blunt,
 * resists Storm; DESIGN-DOCUMENT.md §22c, §22i, §23a). Lives in Mistfall Cave (lair framework)
 * with staged entrance, 50% pillar-slam cave transition, 20% OPEN-arena Pillar Way stretch phase,
 * signature body-and-arena moves (Ledge Relay -> Plunging Staff, Staff Wheel, Tip Perch),
 * and a scripted kneel-and-mist-clearing death beat.
 */
public class HouzhanEntity extends Monster implements EnemyAttackMob, LairLord {
    public static final String MOB_KEY = "houzhan";

    public static final int STAGE_THRONE = 0;
    public static final int STAGE_INTRO = 1;
    public static final int STAGE_FIGHT = 2;
    public static final int STAGE_STRETCH = 3;

    // Synced maneuver modes for body-and-arena signature moves (§22i)
    public static final int MANEUVER_NONE = 0;
    public static final int MANEUVER_LEDGE_LEAP = 1;
    public static final int MANEUVER_LEDGE_CLING = 2;
    public static final int MANEUVER_PLUNGE_WINDUP = 3;
    public static final int MANEUVER_PLUNGE_DIVE = 4;
    public static final int MANEUVER_FALL_OFF = 5;
    public static final int MANEUVER_PERCH_CLIMB = 6;
    public static final int MANEUVER_PERCH_BALANCE = 7;

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(HouzhanEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(HouzhanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(HouzhanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BOSS_PHASE =
            SynchedEntityData.defineId(HouzhanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STAGE =
            SynchedEntityData.defineId(HouzhanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STAGE_TICK =
            SynchedEntityData.defineId(HouzhanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MANEUVER =
            SynchedEntityData.defineId(HouzhanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MANEUVER_TICK =
            SynchedEntityData.defineId(HouzhanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_PERCH_BASE_Y =
            SynchedEntityData.defineId(HouzhanEntity.class, EntityDataSerializers.FLOAT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.projectzero.houzhan.boss_title")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
            BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarOverlay.NOTCHED_10);

    private final HouzhanStaffPartEntity staffBasePart;
    private final PartEntity<?>[] parts;

    private @Nullable HouzhanArena arena;
    private int mistDoublesCooldown = 0;
    private boolean stretchTriggered = false;
    private boolean wasAirborneAttack = false;
    private boolean macaquesInitialized = false;

    // ---- Ledge Relay -> Plunging Staff runtime state ----
    private int relayHopsRemaining = 0;
    private int clingDuration = 0;
    private double clingPoiseAccum = 0.0;
    private boolean relayLastBehindPlayer = false;
    private @Nullable HouzhanArena.WallAnchor currentAnchor;
    private @Nullable Vec3 leapStartPos;
    private @Nullable Vec3 plungeTargetPos;
    private boolean plungeImpacted = false;

    // ---- Tip Perch runtime state ----
    private @Nullable Vec3 perchBasePos;
    private double perchTargetHeight = ApeRules.TIP_PERCH_HEIGHT;
    private int perchBalanceDuration = 0;
    private @Nullable Vec3 heelDropTargetPos;
    private boolean felledStaffStruck = false;

    // ---- Knockdown / fall-off runtime state ----
    private @Nullable ServerPlayer fallOffAttacker;
    private int fallOffStaggerTicks = ApeRules.LEDGE_KNOCKDOWN_STAGGER_TICKS;

    public HouzhanEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 140;
        this.staffBasePart = new HouzhanStaffPartEntity(this);
        this.parts = new PartEntity<?>[]{staffBasePart};
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (this.parts != null) {
            for (int i = 0; i < this.parts.length; i++) {
                this.parts[i].setId(id + i + 1);
            }
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public @Nullable PartEntity<?>[] getParts() {
        return this.parts;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, ApeRules.HOUZHAN_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, ApeRules.HOUZHAN_ATTACK)
                .add(Attributes.ARMOR, ApeRules.HOUZHAN_ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, ApeRules.HOUZHAN_KB_RESIST)
                .add(Attributes.MOVEMENT_SPEED, ApeRules.HOUZHAN_SPEED)
                .add(Attributes.STEP_HEIGHT, ApeRules.HOUZHAN_STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_BOSS_PHASE, 1);
        builder.define(DATA_STAGE, STAGE_THRONE);
        builder.define(DATA_STAGE_TICK, 0);
        builder.define(DATA_MANEUVER, MANEUVER_NONE);
        builder.define(DATA_MANEUVER_TICK, 0);
        builder.define(DATA_PERCH_BASE_Y, 0.0F);
    }

    public int fightStage() { return this.entityData.get(DATA_STAGE); }
    public int stageTick() { return this.entityData.get(DATA_STAGE_TICK); }
    public int maneuver() { return this.entityData.get(DATA_MANEUVER); }
    public int maneuverTick() { return this.entityData.get(DATA_MANEUVER_TICK); }
    public float perchBaseY() { return this.entityData.get(DATA_PERCH_BASE_Y); }

    public boolean isRestingOnThrone() { return fightStage() == STAGE_THRONE; }
    public boolean isInIntroBeat() { return fightStage() == STAGE_INTRO; }

    private void setManeuver(int mode) {
        this.entityData.set(DATA_MANEUVER, mode);
        this.entityData.set(DATA_MANEUVER_TICK, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.05, ApeRules.HOUZHAN_PREFERRED_RANGE, 0.35F));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public int getHeadRotSpeed() {
        return ApeRules.HOUZHAN_TURN_SPEED;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(4.0, 9.0, 4.0);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        // Cloudstep Ape never takes vanilla fall damage from his own leaps or plunges.
        return false;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData res = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        this.getPersistentData().putString("pz_boss_kind", "BEAST");
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.PILLARSTONE_STAFF.get()));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        this.entityData.set(DATA_STAGE, STAGE_THRONE);
        this.entityData.set(DATA_STAGE_TICK, 0);
        return res;
    }

    private HouzhanArena ensureArena(ServerLevel level) {
        if (arena == null) {
            BlockPos heartPos = lairHeartPos();
            BlockPos origin = heartPos != null ? heartPos.above() : this.blockPosition();
            arena = new HouzhanArena(origin);
            if (heartPos != null && fightStage() == STAGE_THRONE) {
                Vec3 throne = arena.throneSpot();
                if (level.getBlockState(BlockPos.containing(throne.x, throne.y - 1, throne.z)).isSolid()) {
                    this.moveTo(throne.x, throne.y, throne.z, 180.0F, 0.0F);
                    this.yBodyRot = 180.0F;
                    this.yHeadRot = 180.0F;
                }
            }
        }
        return arena;
    }

    private @Nullable BlockPos lairHeartPos() {
        CompoundTag data = this.getPersistentData();
        if (!data.contains(LairHeartBlockEntity.LAIR_HEART_X)) return null;
        return new BlockPos(
                data.getInt(LairHeartBlockEntity.LAIR_HEART_X),
                data.getInt(LairHeartBlockEntity.LAIR_HEART_Y),
                data.getInt(LairHeartBlockEntity.LAIR_HEART_Z));
    }

    private @Nullable LairHeartBlockEntity lairHeart(ServerLevel level) {
        BlockPos hp = lairHeartPos();
        if (hp == null) return null;
        return level.getBlockEntity(hp) instanceof LairHeartBlockEntity be ? be : null;
    }

    /** True only inside Mistfall Cave before the 20% open stretch phase when cave wall anchors exist. */
    private boolean canUseLedgeRelay(ServerLevel sLevel) {
        if (fightStage() != STAGE_FIGHT) return false;
        if (lairHeartPos() == null) return false;
        return ensureArena(sLevel).hasWallAnchors(sLevel);
    }

    private void syncStaffBasePart() {
        int m = maneuver();
        boolean perchActive = (m == MANEUVER_PERCH_CLIMB || m == MANEUVER_PERCH_BALANCE) && this.isAlive();
        staffBasePart.setActive(perchActive);
        if (perchActive) {
            double bx = perchBasePos != null ? perchBasePos.x : this.getX();
            double by = perchBasePos != null ? perchBasePos.y : this.perchBaseY();
            double bz = perchBasePos != null ? perchBasePos.z : this.getZ();
            staffBasePart.setPos(bx, by, bz);
            staffBasePart.xo = bx;
            staffBasePart.yo = by;
            staffBasePart.zo = bz;
        } else {
            staffBasePart.setPos(this.getX(), this.getY(), this.getZ());
        }
    }

    @Override
    public void tick() {
        super.tick();
        syncStaffBasePart();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel sLevel)) return;

        HouzhanArena ar = ensureArena(sLevel);
        ar.tick(sLevel);

        if (!macaquesInitialized && fightStage() == STAGE_THRONE) {
            macaquesInitialized = true;
            if (lairHeartPos() != null) {
                ar.spawnMacaqueTroop(sLevel);
            }
        }

        int stage = fightStage();
        if (stage == STAGE_THRONE) {
            this.setTarget(null);
            this.getNavigation().stop();
            this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
            bossBar.removeAllPlayers();

            Player challenger = sLevel.getNearestPlayer(this, ApeRules.INTRO_TRIGGER_RADIUS);
            if (challenger instanceof ServerPlayer sp && !sp.isCreative() && !sp.isSpectator()) {
                beginIntroBeat(sLevel, sp);
            }
            return;
        }

        if (stage == STAGE_INTRO) {
            this.getNavigation().stop();
            this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
            int st = stageTick() + 1;
            this.entityData.set(DATA_STAGE_TICK, st);

            Player face = sLevel.getNearestPlayer(this, 36.0);
            if (face != null) {
                this.getLookControl().setLookAt(face, 30.0F, 30.0F);
            }
            if (st == ApeRules.INTRO_TICKS - 8) {
                HouzhanArena.emitLeapDust(sLevel, this.position());
                sLevel.playSound(null, this.getX(), this.getY() + 1.0, this.getZ(),
                        ModSounds.HOUZHAN_PILLAR_SLAM.get(), SoundSource.HOSTILE, 0.85F, 0.9F);
            }
            bossBar.setProgress(Math.min(1.0F, st / (float) ApeRules.INTRO_TICKS));
            updateBossBarPlayers(sLevel);

            if (st >= ApeRules.INTRO_TICKS) {
                this.entityData.set(DATA_STAGE, STAGE_FIGHT);
                this.entityData.set(DATA_STAGE_TICK, 0);
                if (face instanceof ServerPlayer sp && !sp.isCreative() && !sp.isSpectator()) {
                    this.setTarget(sp);
                }
            }
            return;
        }

        // Active fight (STAGE_FIGHT or STAGE_STRETCH).
        bossBar.setProgress(this.getHealth() / Math.max(1.0F, this.getMaxHealth()));
        updateBossBarPlayers(sLevel);

        if (wasAirborneAttack && this.onGround() && maneuver() == MANEUVER_NONE) {
            wasAirborneAttack = false;
            HouzhanArena.emitLeapDust(sLevel, this.position());
        }

        // Phase 1 -> 2 transition at 50% HP.
        if (bossPhase() == 1 && this.getHealth() <= this.getMaxHealth() * ApeRules.PHASE_TWO_HP_RATIO
                && attackController.phase() != EnemyAttackPhase.TRANSITION) {
            clearManeuver();
            beginPhaseTwo(sLevel, ar);
        }

        // Phase 2 -> stretch phase at 20% HP: smash mist curtain & move onto Pillar Way in OPEN mode.
        if (bossPhase() >= 2 && !stretchTriggered
                && this.getHealth() <= this.getMaxHealth() * ApeRules.STRETCH_PHASE_HP_RATIO
                && attackController.phase() != EnemyAttackPhase.TRANSITION) {
            clearManeuver();
            beginStretchPhase(sLevel, ar);
        }

        if (stage == STAGE_STRETCH) {
            BossArenaLockService.tickOpenArena(sLevel, this, () -> resetLairFight(ar.origin().below()));
        }

        if (attackController.phase() == EnemyAttackPhase.TRANSITION && this.tickCount % 3 == 0) {
            sLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + this.getBbHeight() * 0.5, this.getZ(),
                    10, 1.8, 1.5, 1.8, 0.04);
        }

        // Signature maneuver state machine (pauses attackController while hopping walls, balancing on staff tip, or falling off).
        if (tickSignatureManeuver(sLevel, ar)) {
            syncStaffBasePart();
            return;
        }

        // Phase 2+: periodic Mist Doubles + audible heavy stone footsteps so real Houzhan is readable by ear.
        if (bossPhase() >= 2 && this.getTarget() != null && this.getTarget().isAlive()) {
            if (mistDoublesCooldown > 0) {
                mistDoublesCooldown--;
            } else if (attackController.isIdle() && maneuver() == MANEUVER_NONE) {
                spawnMistDoubles();
                mistDoublesCooldown = ApeRules.MIST_DOUBLES_COOLDOWN_TICKS;
            }
            if (this.tickCount % 14 == 0 && this.onGround() && maneuver() == MANEUVER_NONE) {
                sLevel.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.STONE_STEP, SoundSource.HOSTILE, 0.95F, 0.62F);
            }
        }

        attackController.tick();
        tickActiveAttackMovement(sLevel, ar);
        syncStaffBasePart();
    }

    /**
     * Drives Houzhan's multi-beat signature maneuvers (Ledge Relay hops/clings, Tip Perch climb/balance,
     * and wall/perch fall-off stagger). Returns true while the maneuver owns movement and pauses
     * {@link EnemyAttackController}.
     */
    private boolean tickSignatureManeuver(ServerLevel sLevel, HouzhanArena ar) {
        int m = maneuver();
        if (m == MANEUVER_NONE || m == MANEUVER_PLUNGE_WINDUP || m == MANEUVER_PLUNGE_DIVE) {
            return false;
        }

        int mt = maneuverTick() + 1;
        this.entityData.set(DATA_MANEUVER_TICK, mt);
        this.getNavigation().stop();

        if (m == MANEUVER_FALL_OFF) {
            this.setNoGravity(false);
            if (this.onGround() || mt >= 24) {
                HouzhanArena.emitLeapDust(sLevel, this.position());
                sLevel.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 1.4F, 0.55F);
                int staggerTicks = fallOffStaggerTicks;
                ServerPlayer credit = fallOffAttacker;
                clearManeuver();
                PoiseService.forceStagger(this, credit, staggerTicks);
            }
            return true;
        }

        // If staggered externally while in a maneuver, fall cleanly.
        if (PoiseService.isStaggered(this)) {
            clearManeuver();
            return false;
        }

        LivingEntity target = this.getTarget();

        if (m == MANEUVER_LEDGE_LEAP) {
            if (currentAnchor == null || leapStartPos == null) {
                clearManeuver();
                return false;
            }
            this.setNoGravity(true);
            float t = Mth.clamp(mt / (float) ApeRules.LEDGE_LEAP_TICKS, 0.0F, 1.0F);
            Vec3 end = currentAnchor.perchPos();
            double arcLift = Mth.sin(t * Mth.PI) * 3.0;
            Vec3 pos = leapStartPos.lerp(end, t).add(0.0, arcLift, 0.0);
            this.setPos(pos.x, pos.y, pos.z);
            this.setDeltaMovement(Vec3.ZERO);
            facePoint(end);

            if (mt >= ApeRules.LEDGE_LEAP_TICKS) {
                this.setPos(end.x, end.y, end.z);
                setManeuver(MANEUVER_LEDGE_CLING);
                clingDuration = Mth.nextInt(this.random, ApeRules.LEDGE_CLING_MIN_TICKS, ApeRules.LEDGE_CLING_MAX_TICKS);
                clingPoiseAccum = 0.0;
                ar.applyWallScuff(sLevel, currentAnchor);
            }
            return true;
        }

        if (m == MANEUVER_LEDGE_CLING) {
            if (currentAnchor == null) {
                clearManeuver();
                return false;
            }
            this.setNoGravity(true);
            Vec3 p = currentAnchor.perchPos();
            this.setPos(p.x, p.y, p.z);
            this.setDeltaMovement(Vec3.ZERO);
            if (target != null && target.isAlive()) {
                facePoint(target.position());
            } else {
                facePoint(p.add(currentAnchor.inwardNormal()));
            }
            if (mt % 4 == 0) {
                HouzhanArena.emitClingDustTrickle(sLevel, currentAnchor);
            }
            if (mt >= clingDuration) {
                relayHopsRemaining--;
                if (relayHopsRemaining > 0 && target != null && target.isAlive()) {
                    Vec3 playerPos = target.position();
                    Vec3 playerLook = target.getLookAngle();
                    HouzhanArena.WallAnchor next = ar.pickNextWallAnchor(
                            sLevel, this.random, currentAnchor, playerPos, playerLook, relayLastBehindPlayer);
                    if (next != null) {
                        relayLastBehindPlayer = HouzhanArena.isBehindPlayerView(next.perchPos(), playerPos, playerLook);
                        HouzhanArena.emitLeapDust(sLevel, p);
                        leapStartPos = p;
                        currentAnchor = next;
                        setManeuver(MANEUVER_LEDGE_LEAP);
                        return true;
                    }
                }
                // Final anchor: launch Plunging Staff directly from the wall.
                setManeuver(MANEUVER_PLUNGE_WINDUP);
                plungeTargetPos = target != null && target.isAlive() ? target.position() : Vec3.atBottomCenterOf(ar.origin());
                plungeImpacted = false;
                attackController.forceNextAttack("plunging_staff");
                return false;
            }
            return true;
        }

        if (m == MANEUVER_PERCH_CLIMB) {
            if (perchBasePos == null) {
                clearManeuver();
                return false;
            }
            this.setNoGravity(true);
            float t = Mth.clamp(mt / (float) ApeRules.TIP_PERCH_CLIMB_TICKS, 0.0F, 1.0F);
            float eased = t * t * (3.0F - 2.0F * t);
            double y = perchBasePos.y + perchTargetHeight * eased;
            this.setPos(perchBasePos.x, y, perchBasePos.z);
            this.setDeltaMovement(Vec3.ZERO);
            if (target != null && target.isAlive()) {
                facePoint(target.position());
            }
            if (mt % 3 == 0) {
                emitStaffShaftDust(sLevel, perchBasePos, y);
            }
            if (mt >= ApeRules.TIP_PERCH_CLIMB_TICKS) {
                setManeuver(MANEUVER_PERCH_BALANCE);
                perchBalanceDuration = Mth.nextInt(this.random, ApeRules.TIP_PERCH_MIN_TICKS, ApeRules.TIP_PERCH_MAX_TICKS);
            }
            return true;
        }

        if (m == MANEUVER_PERCH_BALANCE) {
            if (perchBasePos == null) {
                clearManeuver();
                return false;
            }
            this.setNoGravity(true);
            double topY = perchBasePos.y + perchTargetHeight;
            this.setPos(perchBasePos.x, topY, perchBasePos.z);
            this.setDeltaMovement(Vec3.ZERO);
            if (target != null && target.isAlive()) {
                facePoint(target.position());
            }
            if (mt % 4 == 0) {
                emitStaffShaftDust(sLevel, perchBasePos, topY);
            }
            if (mt >= perchBalanceDuration) {
                setManeuver(MANEUVER_NONE);
                double dist = target != null ? Math.hypot(target.getX() - perchBasePos.x, target.getZ() - perchBasePos.z) : 8.0;
                boolean pickHeel = dist <= 8.5 && (dist < 5.5 || this.random.nextBoolean());
                if (pickHeel) {
                    heelDropTargetPos = target != null && target.isAlive() ? target.position() : perchBasePos;
                    attackController.forceNextAttack("tip_perch_heel");
                } else {
                    felledStaffStruck = false;
                    attackController.forceNextAttack("tip_perch_fell");
                }
                return false;
            }
            return true;
        }

        return false;
    }

    /** Handles aerial/diving motion and custom line/slam impacts during active controller attacks. */
    private void tickActiveAttackMovement(ServerLevel sLevel, HouzhanArena ar) {
        EnemyAttack atk = attackController.currentAttack();
        EnemyAttackPhase phase = attackController.phase();
        if (atk == null) {
            if (maneuver() == MANEUVER_PLUNGE_WINDUP || maneuver() == MANEUVER_PLUNGE_DIVE) {
                clearManeuver();
            }
            return;
        }

        String id = atk.id();
        if ("plunging_staff".equals(id)) {
            if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
                if (currentAnchor != null) {
                    Vec3 p = currentAnchor.perchPos();
                    this.setNoGravity(true);
                    this.setPos(p.x, p.y, p.z);
                    this.setDeltaMovement(Vec3.ZERO);
                }
                if (phase == EnemyAttackPhase.WINDUP && this.getTarget() != null && this.getTarget().isAlive()) {
                    plungeTargetPos = this.getTarget().position();
                }
                // Stone-grating glint sparks at the overhead staff tip during the readable SIGNAL tell.
                if (phase == EnemyAttackPhase.SIGNAL && this.tickCount % 2 == 0) {
                    sLevel.sendParticles(ParticleTypes.CRIT,
                            this.getX(), this.getY() + this.getBbHeight() + 1.2, this.getZ(),
                            4, 0.35, 0.35, 0.35, 0.08);
                    BlockParticleOption grit = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState());
                    sLevel.sendParticles(grit,
                            this.getX(), this.getY() + this.getBbHeight() + 1.0, this.getZ(),
                            3, 0.25, 0.25, 0.25, 0.05);
                }
            } else if (phase == EnemyAttackPhase.STRIKE) {
                if (!plungeImpacted) {
                    Vec3 goal = plungeTargetPos != null ? plungeTargetPos : Vec3.atBottomCenterOf(ar.origin());
                    Vec3 delta = goal.subtract(this.position());
                    double dist = delta.length();
                    int remaining = Math.max(1, atk.strike() - attackController.phaseTick());
                    double diveSpeed = Math.max(ApeRules.PLUNGE_DIVE_SPEED, dist / remaining);
                    if (dist <= diveSpeed + 0.8 || this.onGround() || remaining <= 1) {
                        this.setNoGravity(false);
                        this.setPos(goal.x, Math.max(goal.y, ar.origin().getY()), goal.z);
                        this.setDeltaMovement(Vec3.ZERO);
                        plungeImpacted = true;
                        setManeuver(MANEUVER_NONE);
                        performPlungeImpact(sLevel, ar);
                    } else {
                        this.setNoGravity(true);
                        Vec3 step = delta.scale(diveSpeed / dist);
                        this.setPos(this.getX() + step.x, this.getY() + step.y, this.getZ() + step.z);
                        this.setDeltaMovement(Vec3.ZERO);
                        sLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.5, this.getZ(),
                                4, 0.4, 0.4, 0.4, 0.03);
                    }
                }
            } else {
                this.setNoGravity(false);
                if (maneuver() != MANEUVER_NONE) setManeuver(MANEUVER_NONE);
            }
            return;
        }

        if ("tip_perch_heel".equals(id)) {
            if ((phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) && perchBasePos != null) {
                this.setNoGravity(true);
                this.setPos(perchBasePos.x, perchBasePos.y + perchTargetHeight, perchBasePos.z);
                this.setDeltaMovement(Vec3.ZERO);
                if (phase == EnemyAttackPhase.WINDUP && this.getTarget() != null && this.getTarget().isAlive()) {
                    heelDropTargetPos = this.getTarget().position();
                }
            } else if (phase == EnemyAttackPhase.STRIKE) {
                this.setNoGravity(false);
                wasAirborneAttack = true;
                Vec3 goal = heelDropTargetPos != null ? heelDropTargetPos
                        : (perchBasePos != null ? perchBasePos : this.position());
                Vec3 delta = goal.subtract(this.position());
                double dist = delta.length();
                int remaining = Math.max(1, atk.strike() - attackController.phaseTick() - 1);
                if (dist > 1.2 && !this.onGround()) {
                    double dropSpeed = Math.max(2.2, dist / Math.max(1, remaining));
                    Vec3 v = delta.normalize().scale(Math.min(3.5, dropSpeed));
                    this.setDeltaMovement(v.x, Math.min(-1.6, v.y), v.z);
                    this.hasImpulse = true;
                }
            } else {
                this.setNoGravity(false);
            }
            return;
        }

        if ("tip_perch_fell".equals(id)) {
            if ((phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) && perchBasePos != null) {
                this.setNoGravity(true);
                double lean = phase == EnemyAttackPhase.SIGNAL ? 1.5 : 0.0;
                float rad = this.getYRot() * Mth.DEG_TO_RAD;
                this.setPos(perchBasePos.x - Mth.sin(rad) * lean,
                        perchBasePos.y + perchTargetHeight * (phase == EnemyAttackPhase.SIGNAL ? 0.72 : 1.0),
                        perchBasePos.z + Mth.cos(rad) * lean);
                this.setDeltaMovement(Vec3.ZERO);
            } else if (phase == EnemyAttackPhase.STRIKE) {
                this.setNoGravity(false);
                if (perchBasePos != null && !felledStaffStruck) {
                    felledStaffStruck = true;
                    this.setPos(perchBasePos.x, perchBasePos.y, perchBasePos.z);
                    this.setDeltaMovement(Vec3.ZERO);
                    performFelledStaffImpact(sLevel, ar);
                }
            } else {
                this.setNoGravity(false);
            }
            return;
        }

        // Vaulting Drop & Cloud Ride: drive downward during STRIKE so the drop connects at ground height.
        if ("vaulting_drop".equals(id) || "cloud_ride".equals(id)) {
            if ("cloud_ride".equals(id) && !this.onGround() && this.tickCount % 2 == 0) {
                sLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.2, this.getZ(),
                        6, 0.9, 0.15, 0.9, 0.03);
            }
            if (phase == EnemyAttackPhase.STRIKE && !this.onGround()) {
                Vec3 cur = this.getDeltaMovement();
                this.setDeltaMovement(cur.x, Math.min(cur.y, -1.15), cur.z);
                this.hasImpulse = true;
            }
        }
    }

    private void performPlungeImpact(ServerLevel sLevel, HouzhanArena ar) {
        HouzhanArena.emitShockwaveRing(sLevel, this.position(), ApeRules.PLUNGE_SHOCKWAVE_RADIUS);
        ar.applySlamCracks(sLevel, this.blockPosition(), 4);
        sLevel.playSound(null, this.getX(), this.getY() + 1.0, this.getZ(),
                ModSounds.HOUZHAN_PILLAR_SLAM.get(), SoundSource.HOSTILE, 1.5F, 0.95F);

        double baseDmg = this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float dmg = (float) (baseDmg * 1.45);
        double r = ApeRules.PLUNGE_SHOCKWAVE_RADIUS + 0.8;
        AABB box = this.getBoundingBox().inflate(r, 2.5, r);
        for (LivingEntity victim : sLevel.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != this && e.isAlive() && !e.isSpectator() && isValidPlungeVictim(e))) {
            double dist = Math.hypot(victim.getX() - this.getX(), victim.getZ() - this.getZ());
            if (dist > r + victim.getBbWidth() * 0.5) continue;
            if (victim.hurt(this.damageSources().mobAttack(this), dmg)) {
                victim.knockback(1.15, this.getX() - victim.getX(), this.getZ() - victim.getZ());
            }
        }
    }

    private void performFelledStaffImpact(ServerLevel sLevel, HouzhanArena ar) {
        float rad = this.getYRot() * Mth.DEG_TO_RAD;
        Vec3 dir = new Vec3(-Mth.sin(rad), 0.0, Mth.cos(rad));
        Vec3 start = perchBasePos != null ? perchBasePos : this.position();
        ar.applyLineCracks(sLevel, start, dir, ApeRules.TIP_PERCH_FELL_LENGTH);
        sLevel.playSound(null, start.x + dir.x * 4.0, start.y + 1.0, start.z + dir.z * 4.0,
                ModSounds.HOUZHAN_PERCH_TOPPLE.get(), SoundSource.HOSTILE, 1.55F, 0.85F);

        double baseDmg = this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float dmg = (float) (baseDmg * 1.4);
        AABB box = new AABB(start, start.add(dir.scale(ApeRules.TIP_PERCH_FELL_LENGTH)))
                .inflate(ApeRules.TIP_PERCH_FELL_HALF_WIDTH + 1.5, 2.5, ApeRules.TIP_PERCH_FELL_HALF_WIDTH + 1.5);
        for (LivingEntity victim : sLevel.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != this && e.isAlive() && !e.isSpectator() && isValidPlungeVictim(e))) {
            // Jumpable or sidesteppable line: airborne players clear the felled staff.
            if (!victim.onGround()) continue;
            double relX = victim.getX() - start.x;
            double relZ = victim.getZ() - start.z;
            double along = relX * dir.x + relZ * dir.z;
            double side = Math.abs(-relX * dir.z + relZ * dir.x);
            if (along < -0.5 || along > ApeRules.TIP_PERCH_FELL_LENGTH + victim.getBbWidth() * 0.5) continue;
            if (side > ApeRules.TIP_PERCH_FELL_HALF_WIDTH + victim.getBbWidth() * 0.5) continue;
            if (victim.hurt(this.damageSources().mobAttack(this), dmg)) {
                victim.knockback(1.1, start.x - victim.getX(), start.z - victim.getZ());
            }
        }
    }

    private boolean isValidPlungeVictim(LivingEntity candidate) {
        if (candidate instanceof Player p) {
            return !p.isCreative() && !p.isSpectator();
        }
        return candidate == this.getTarget();
    }

    private static void emitStaffShaftDust(ServerLevel sLevel, Vec3 base, double topY) {
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
        for (double y = base.y + 0.5; y < topY; y += 2.0) {
            sLevel.sendParticles(dust, base.x, y, base.z, 2, 0.2, 0.25, 0.2, 0.02);
        }
        sLevel.sendParticles(dust, base.x, base.y + 0.35, base.z, 4, 0.55, 0.15, 0.55, 0.04);
    }

    private void facePoint(Vec3 point) {
        double dx = point.x - this.getX();
        double dz = point.z - this.getZ();
        if (dx * dx + dz * dz < 1.0E-4) return;
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    private void clearManeuver() {
        setManeuver(MANEUVER_NONE);
        this.setNoGravity(false);
        this.relayHopsRemaining = 0;
        this.clingPoiseAccum = 0.0;
        this.currentAnchor = null;
        this.leapStartPos = null;
        this.plungeTargetPos = null;
        this.plungeImpacted = false;
        this.perchBasePos = null;
        this.heelDropTargetPos = null;
        this.felledStaffStruck = false;
        this.fallOffAttacker = null;
        this.staffBasePart.setActive(false);
    }

    private void beginIntroBeat(ServerLevel sLevel, ServerPlayer trigger) {
        HouzhanArena ar = ensureArena(sLevel);
        this.entityData.set(DATA_STAGE, STAGE_INTRO);
        this.entityData.set(DATA_STAGE_TICK, 0);
        this.bossBar.setProgress(0.0F);
        this.bossBar.setDarkenScreen(false);

        LairHeartBlockEntity heart = lairHeart(sLevel);
        if (heart != null) {
            heart.forceSealState(sLevel, true);
        }

        ar.scatterMacaquesUpWalls(sLevel);
        sLevel.playSound(null, this.getX(), this.getY() + 3.0, this.getZ(),
                ModSounds.HOUZHAN_INTRO.get(), SoundSource.HOSTILE, 1.4F, 1.0F);
        sLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 2.5, this.getZ(),
                26, 1.6, 1.4, 1.6, 0.05);

        Component bossTitle = Component.translatable("entity.projectzero.houzhan.boss_title")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
        Component subTitle = Component.translatable("entity.projectzero.houzhan.boss_subtitle")
                .withStyle(ChatFormatting.GRAY);
        for (ServerPlayer sp : nearbyPlayers(sLevel, 56.0)) {
            bossBar.addPlayer(sp);
            sp.connection.send(new ClientboundSetTitlesAnimationPacket(10, 45, 15));
            sp.connection.send(new ClientboundSetTitleTextPacket(bossTitle));
            sp.connection.send(new ClientboundSetSubtitleTextPacket(subTitle));
            SystemNotices.send(sp, NoticeType.WARNING,
                    Component.literal("BIOME LORD"),
                    Component.translatable("entity.projectzero.houzhan.boss_title"));
        }
    }

    private void beginPhaseTwo(ServerLevel sLevel, HouzhanArena ar) {
        this.entityData.set(DATA_BOSS_PHASE, 2);
        PoiseService.endStagger(this);
        attackController.startTransition(ApeRules.PHASE_TRANSITION_TICKS);

        Vec3 pillarTop = ar.pickLeapPillarTop(this.random);
        Vec3 toPillar = pillarTop.subtract(this.position());
        double horiz = Math.hypot(toPillar.x, toPillar.z);
        if (horiz > 1.0 && horiz <= 28.0) {
            this.setDeltaMovement(toPillar.x * 0.14, 0.95, toPillar.z * 0.14);
        } else {
            this.setDeltaMovement(0.0, 0.85, 0.0);
        }
        this.hasImpulse = true;
        HouzhanArena.emitLeapDust(sLevel, this.position());

        ar.spawnPhaseTwoRockfall(sLevel);
        this.bossBar.setDarkenScreen(true);

        sLevel.playSound(null, this.getX(), this.getY() + 3.0, this.getZ(),
                ModSounds.HOUZHAN_PHASE_TWO.get(), SoundSource.HOSTILE, 1.5F, 1.0F);
        sLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 2.5, this.getZ(),
                48, 2.5, 1.8, 2.5, 0.09);

        Component notice = Component.translatable("message.projectzero.houzhan.phase2");
        for (ServerPlayer sp : nearbyPlayers(sLevel, 56.0)) {
            SystemNotices.system(sp, NoticeType.WARNING, Component.literal("PHASE II"), notice,
                    Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                            .append(notice.copy().withStyle(ChatFormatting.GREEN)));
        }
    }

    private void beginStretchPhase(ServerLevel sLevel, HouzhanArena ar) {
        stretchTriggered = true;
        this.entityData.set(DATA_STAGE, STAGE_STRETCH);
        this.entityData.set(DATA_STAGE_TICK, 0);
        this.bossBar.setDarkenScreen(false);

        LairHeartBlockEntity heart = lairHeart(sLevel);
        if (heart != null) {
            heart.setOpenMode(sLevel, true, ApeRules.STRETCH_OPEN_RADIUS);
        }

        Vec3 mouth = ar.mouthSpot();
        Vec3 openCenter = mouth.lerp(ar.outerPillarSpot(), 0.35);
        BossArenaLockService.registerOpenArena(this, openCenter, ApeRules.STRETCH_OPEN_RADIUS,
                ApeRules.OPEN_ARENA_RESET_GRACE_TICKS);

        // TODO(physics-bridge): once §15 swaying physics bridges exist, let Houzhan slice the rope bridge here.
        sLevel.playSound(null, mouth.x, mouth.y + 3.0, mouth.z,
                ModSounds.HOUZHAN_STRETCH.get(), SoundSource.HOSTILE, 1.6F, 1.0F);
        sLevel.sendParticles(ParticleTypes.CLOUD, mouth.x, mouth.y + 4.0, mouth.z,
                70, 4.5, 4.0, 2.0, 0.16);
        sLevel.sendParticles(ParticleTypes.SPLASH, mouth.x, mouth.y + 4.0, mouth.z,
                40, 4.0, 3.5, 1.5, 0.2);

        Vec3 push = mouth.subtract(this.position());
        double len = Math.hypot(push.x, push.z);
        if (len > 2.0 && len < 35.0) {
            this.setDeltaMovement((push.x / len) * 1.2, 0.72, (push.z / len) * 1.2);
            this.hasImpulse = true;
        }
        HouzhanArena.emitLeapDust(sLevel, this.position());

        Component msg = Component.translatable("message.projectzero.houzhan.stretch");
        for (ServerPlayer sp : nearbyPlayers(sLevel, 64.0)) {
            SystemNotices.system(sp, NoticeType.WARNING, Component.literal("MIST SHATTERED"), msg,
                    Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                            .append(msg.copy().withStyle(ChatFormatting.YELLOW)));
        }
    }

    @Override
    public void onTransitionComplete() {
        spawnMistDoubles();
        mistDoublesCooldown = ApeRules.MIST_DOUBLES_COOLDOWN_TICKS;
    }

    private void spawnMistDoubles() {
        if (!(this.level() instanceof ServerLevel sLevel)) return;
        for (int side : new int[]{-1, 1}) {
            double angle = Math.toRadians(this.getYRot()) + side * 1.1;
            double sx = this.getX() - Math.sin(angle) * 5.0;
            double sz = this.getZ() + Math.cos(angle) * 5.0;
            MistDoubleEntity.spawnForHouzhan(sLevel, this, sx, this.getY(), sz);
        }
        sLevel.playSound(null, this.getX(), this.getY() + 2.5, this.getZ(),
                SoundEvents.BREEZE_INHALE, SoundSource.HOSTILE, 1.2F, 0.72F);
    }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        return fightStage() >= STAGE_FIGHT && maneuver() == MANEUVER_NONE;
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        if (!(this.level() instanceof ServerLevel sLevel)) return true;
        if ("ledge_relay".equals(attack.id())) {
            return canUseLedgeRelay(sLevel);
        }
        if ("tip_perch".equals(attack.id())) {
            return bossPhase() >= 2 && this.onGround();
        }
        return true;
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel sLevel)) return;
        String id = attack.id();
        HouzhanArena ar = ensureArena(sLevel);

        // Ledge Relay: outside Mistfall Cave (no anchors), fall back directly to Vaulting Drop.
        if ("ledge_relay".equals(id)) {
            if (phase == EnemyAttackPhase.WINDUP && !canUseLedgeRelay(sLevel)) {
                attackController.cancelCurrentAttack();
                attackController.forceNextAttack("vaulting_drop");
                return;
            }
            if (phase == EnemyAttackPhase.SIGNAL) {
                LivingEntity target = this.getTarget();
                Vec3 pPos = target != null ? target.position() : null;
                Vec3 pLook = target != null ? target.getLookAngle() : null;
                HouzhanArena.WallAnchor first = ar.pickNextWallAnchor(sLevel, this.random, null, pPos, pLook, false);
                if (first == null) {
                    attackController.cancelCurrentAttack();
                    attackController.forceNextAttack("vaulting_drop");
                    return;
                }
                attackController.putCooldown("ledge_relay", attack.cooldown());
                attackController.cancelCurrentAttack();
                relayHopsRemaining = bossPhase() >= 2
                        ? Mth.nextInt(this.random, ApeRules.LEDGE_HOPS_PHASE_TWO_MIN, ApeRules.LEDGE_HOPS_PHASE_TWO_MAX)
                        : ApeRules.LEDGE_HOPS_PHASE_ONE;
                relayLastBehindPlayer = pPos != null && pLook != null
                        && HouzhanArena.isBehindPlayerView(first.perchPos(), pPos, pLook);
                leapStartPos = this.position();
                currentAnchor = first;
                setManeuver(MANEUVER_LEDGE_LEAP);
                HouzhanArena.emitLeapDust(sLevel, this.position());
                return;
            }
        }

        // Plunging Staff: stone-grating glint at SIGNAL, straight-line dive at STRIKE.
        if ("plunging_staff".equals(id)) {
            if (phase == EnemyAttackPhase.SIGNAL) {
                LivingEntity target = this.getTarget();
                if (target != null && target.isAlive()) {
                    plungeTargetPos = target.position();
                }
                ParryableAttack.markUnparryable(this, attack.signal() + attack.strike() + 2);
                sLevel.playSound(null, this.getX(), this.getY() + 2.0, this.getZ(),
                        ModSounds.HOUZHAN_PLUNGE_WINDUP.get(), SoundSource.HOSTILE, 1.5F, 0.9F);
            } else if (phase == EnemyAttackPhase.STRIKE) {
                setManeuver(MANEUVER_PLUNGE_DIVE);
                plungeImpacted = false;
                HouzhanArena.emitLeapDust(sLevel, this.position());
            }
            return;
        }

        // Staff Wheel: planted upright staff dust + spinning sweep wind ring.
        if ("staff_wheel".equals(id)) {
            if (phase == EnemyAttackPhase.WINDUP) {
                HouzhanArena.emitLeapDust(sLevel, this.position());
            } else if (phase == EnemyAttackPhase.STRIKE) {
                HouzhanArena.emitShockwaveRing(sLevel, this.position(), ApeRules.STAFF_WHEEL_REACH);
                sLevel.playSound(null, this.getX(), this.getY() + 1.2, this.getZ(),
                        ModSounds.HOUZHAN_STAFF_WHEEL.get(), SoundSource.HOSTILE, 1.35F, 0.95F);
            }
            return;
        }
        if ("staff_wheel_out".equals(id)) {
            if (phase == EnemyAttackPhase.STRIKE) {
                sLevel.playSound(null, this.getX(), this.getY() + 1.5, this.getZ(),
                        ModSounds.HOUZHAN_STAFF_WHEEL.get(), SoundSource.HOSTILE, 1.25F, 1.15F);
            } else if (phase == EnemyAttackPhase.END_POSE) {
                HouzhanArena.emitLeapDust(sLevel, this.position());
            }
            return;
        }

        // Tip Perch: plant staff, rise 8 blocks to the tip, track player, then strike down.
        if ("tip_perch".equals(id)) {
            if (phase == EnemyAttackPhase.WINDUP) {
                HouzhanArena.emitLeapDust(sLevel, this.position());
            } else if (phase == EnemyAttackPhase.SIGNAL) {
                perchBasePos = this.position();
                this.entityData.set(DATA_PERCH_BASE_Y, (float) perchBasePos.y);
                // Keep headroom clear inside Mistfall Cave while extending ~8 blocks.
                double maxClear = ApeRules.TIP_PERCH_HEIGHT;
                for (int dy = 2; dy <= (int) Math.ceil(ApeRules.TIP_PERCH_HEIGHT) + 5; dy++) {
                    BlockPos check = BlockPos.containing(perchBasePos.x, perchBasePos.y + dy, perchBasePos.z);
                    if (sLevel.getBlockState(check).isSolid()) {
                        maxClear = Math.max(4.5, dy - 6.0);
                        break;
                    }
                }
                perchTargetHeight = Math.min(ApeRules.TIP_PERCH_HEIGHT, maxClear);
                attackController.putCooldown("tip_perch", attack.cooldown());
                attackController.cancelCurrentAttack();
                setManeuver(MANEUVER_PERCH_CLIMB);
                sLevel.playSound(null, perchBasePos.x, perchBasePos.y + 1.0, perchBasePos.z,
                        ModSounds.HOUZHAN_PERCH_EXTEND.get(), SoundSource.HOSTILE, 1.4F, 0.9F);
                return;
            }
        }

        if ("tip_perch_heel".equals(id) && phase == EnemyAttackPhase.SIGNAL) {
            if (this.getTarget() != null && this.getTarget().isAlive()) {
                heelDropTargetPos = this.getTarget().position();
            }
        }

        if ("tip_perch_fell".equals(id) && phase == EnemyAttackPhase.SIGNAL) {
            ParryableAttack.markUnparryable(this, attack.signal() + attack.strike() + 2);
            sLevel.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.HOUZHAN_PERCH_TOPPLE.get(), SoundSource.HOSTILE, 1.35F, 0.72F);
        }

        // Vaulting Drop & Cloud Ride vault upward on WINDUP so they arc through SIGNAL and drop into STRIKE.
        if (phase == EnemyAttackPhase.WINDUP
                && ("vaulting_drop".equals(id) || "cloud_ride".equals(id))) {
            Vec3 cur = this.getDeltaMovement();
            this.setDeltaMovement(cur.x, 0.72, cur.z);
            this.hasImpulse = true;
            wasAirborneAttack = true;
            HouzhanArena.emitLeapDust(sLevel, this.position());
        }
        // Pillar Slam leaves a shockwave dust ring and temporary cracked-stone decals.
        if (phase == EnemyAttackPhase.STRIKE && "pillar_slam".equals(id)) {
            HouzhanArena.emitShockwaveRing(sLevel, this.position(), 7.5);
            ar.applySlamCracks(sLevel, this.blockPosition(), ApeRules.FLOOR_CRACK_RADIUS);
            sLevel.playSound(null, this.getX(), this.getY() + 1.0, this.getZ(),
                    ModSounds.HOUZHAN_PILLAR_SLAM.get(), SoundSource.HOSTILE, 1.5F, 0.9F);
        }
    }

    /** Called by {@link HouzhanStaffPartEntity} when a player strikes the planted base of his staff during Tip Perch. */
    public boolean hurtFromStaffBase(DamageSource source, float amount) {
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel sLevel)) return false;
        int m = maneuver();
        if (m != MANEUVER_PERCH_CLIMB && m != MANEUVER_PERCH_BALANCE) {
            return false;
        }
        Vec3 base = perchBasePos != null ? perchBasePos : this.position();
        boolean heavyOrBlunt = isBluntOrHeavyHit(source, amount);
        ServerPlayer attacker = source.getEntity() instanceof ServerPlayer sp ? sp : null;
        if (heavyOrBlunt) {
            shakeOffPerch(sLevel, base, attacker);
            return super.hurt(source, Math.max(1.0F, amount * 0.75F));
        } else {
            // Light slash/poke clinks off the stone shaft without toppling him.
            sLevel.playSound(null, base.x, base.y + 1.0, base.z,
                    SoundEvents.STONE_HIT, SoundSource.HOSTILE, 1.1F, 1.35F);
            sLevel.sendParticles(ParticleTypes.CRIT, base.x, base.y + 1.0, base.z, 6, 0.3, 0.4, 0.3, 0.08);
            return super.hurt(source, Math.max(0.5F, amount * 0.35F));
        }
    }

    private boolean isBluntOrHeavyHit(DamageSource source, float amount) {
        Set<DamageTag> tags = AffinityService.incomingTags(source, this);
        if (tags.contains(DamageTag.BLUNT)) return true;
        if (ShieldRules.isBashHitThisTick(this)) return true;
        if (source.getEntity() instanceof Player player) {
            ItemStack held = player.getMainHandItem();
            double atkSpeed = WeaponFeelRules.attackSpeed(player);
            WeaponClass wc = WeaponClassRules.classify(held, atkSpeed);
            if (wc != null) {
                if (DamageTag.physicalFor(wc) == DamageTag.BLUNT) return true;
                if (wc == WeaponClass.HAMMER || wc == WeaponClass.MACE || wc == WeaponClass.GREATSWORD
                        || wc == WeaponClass.GREAT_AXE || wc == WeaponClass.AXE) {
                    return true;
                }
            }
            if (PoiseRules.meleePoiseDamage(held, atkSpeed) >= ApeRules.TIP_PERCH_HEAVY_POISE) {
                return true;
            }
            if (player.fallDistance > 0.0F && !player.onGround()) return true;
        }
        return amount >= ApeRules.TIP_PERCH_HEAVY_DAMAGE;
    }

    private void shakeOffPerch(ServerLevel sLevel, Vec3 base, @Nullable ServerPlayer attacker) {
        sLevel.playSound(null, base.x, base.y + 1.2, base.z,
                SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.2F, 0.72F);
        sLevel.playSound(null, base.x, base.y + 1.2, base.z,
                SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F);
        BlockParticleOption stone = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
        sLevel.sendParticles(stone, base.x, base.y + 1.2, base.z, 28, 0.6, 0.9, 0.6, 0.18);

        attackController.cancelCurrentAttack();
        staffBasePart.setActive(false);
        this.setNoGravity(false);
        this.setDeltaMovement((this.random.nextDouble() - 0.5) * 0.35, -0.25, (this.random.nextDouble() - 0.5) * 0.35);
        this.hasImpulse = true;
        this.fallOffAttacker = attacker;
        this.fallOffStaggerTicks = ApeRules.TIP_PERCH_STAGGER_TICKS;
        setManeuver(MANEUVER_FALL_OFF);
    }

    private void knockOffWall(ServerLevel sLevel, @Nullable ServerPlayer attacker) {
        Vec3 push = currentAnchor != null ? currentAnchor.inwardNormal().scale(0.55) : Vec3.ZERO;
        sLevel.playSound(null, this.getX(), this.getY() + 2.0, this.getZ(),
                SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 1.5F, 0.62F);
        BlockParticleOption stone = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
        sLevel.sendParticles(stone, this.getX(), this.getY() + 1.5, this.getZ(), 26, 0.8, 0.8, 0.8, 0.16);

        attackController.cancelCurrentAttack();
        this.setNoGravity(false);
        this.setDeltaMovement(push.x, -0.15, push.z);
        this.hasImpulse = true;
        this.currentAnchor = null;
        this.fallOffAttacker = attacker;
        this.fallOffStaggerTicks = ApeRules.LEDGE_KNOCKDOWN_STAGGER_TICKS;
        setManeuver(MANEUVER_FALL_OFF);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Resting on throne: any hit triggers the intro beat instead of damaging him early.
        if (fightStage() == STAGE_THRONE && !this.level().isClientSide() && this.level() instanceof ServerLevel sLevel) {
            if (source.getEntity() instanceof ServerPlayer sp) {
                beginIntroBeat(sLevel, sp);
            }
            return false;
        }
        // Invulnerable during the intro beat and 50% phase transition.
        if (fightStage() == STAGE_INTRO || attackController.phase() == EnemyAttackPhase.TRANSITION) {
            return false;
        }

        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide() && this.level() instanceof ServerLevel sLevel) {
            int m = maneuver();
            ServerPlayer attacker = source.getEntity() instanceof ServerPlayer sp ? sp : null;

            // Ranged/spell poise knockdown while clinging to a cave wall anchor (§22i).
            if (m == MANEUVER_LEDGE_CLING || m == MANEUVER_PLUNGE_WINDUP) {
                double poiseHit;
                if (source.getDirectEntity() instanceof Projectile
                        || (source.getDirectEntity() != source.getEntity())) {
                    poiseHit = Math.max(4.0, amount * ApeRules.LEDGE_RANGED_POISE_PER_DAMAGE);
                } else if (attacker != null) {
                    poiseHit = PoiseRules.meleePoiseDamage(attacker.getMainHandItem(), WeaponFeelRules.attackSpeed(attacker));
                } else {
                    poiseHit = amount * ApeRules.LEDGE_RANGED_POISE_PER_DAMAGE;
                }
                clingPoiseAccum += poiseHit;
                PoiseService.damagePoise(this, poiseHit, attacker);
                if (clingPoiseAccum >= ApeRules.LEDGE_KNOCKDOWN_POISE || PoiseService.isStaggered(this)) {
                    knockOffWall(sLevel, attacker);
                }
            } else if ((m == MANEUVER_PERCH_CLIMB || m == MANEUVER_PERCH_BALANCE) && perchBasePos != null) {
                // Fallback if a ground-level heavy/blunt skill hits Houzhan near the staff foot directly.
                Entity src = source.getEntity();
                if (src != null
                        && Math.hypot(src.getX() - perchBasePos.x, src.getZ() - perchBasePos.z)
                                <= ApeRules.TIP_PERCH_BASE_CHECK_RADIUS + 2.0
                        && Math.abs(src.getY() - perchBasePos.y) <= 3.0
                        && isBluntOrHeavyHit(source, amount)) {
                    shakeOffPerch(sLevel, perchBasePos, attacker);
                }
            }
        }
        return hurt;
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.level() instanceof ServerLevel sLevel) {
            if (this.deathTime == 1) {
                clearManeuver();
                this.bossBar.setProgress(0.0F);
                this.bossBar.setDarkenScreen(false);
                BossArenaLockService.unregisterOpenArena(this.getUUID());
                HouzhanArena ar = ensureArena(sLevel);
                ar.emitMistClearing(sLevel);
                sLevel.playSound(null, this.getX(), this.getY() + 2.5, this.getZ(),
                        ModSounds.HOUZHAN_DEATH.get(), SoundSource.HOSTILE, 1.5F, 1.0F);
            } else if (this.deathTime % 8 == 0 && this.deathTime < ApeRules.DEATH_BEAT_TICKS) {
                sLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 2.0, this.getZ(),
                        12, 2.2, 1.2, 2.2, 0.06);
            }
        }
        if (this.deathTime >= ApeRules.DEATH_BEAT_TICKS && !this.level().isClientSide() && !this.isRemoved()) {
            if (this.level() instanceof ServerLevel sLevel && arena != null) {
                arena.resetArena(sLevel, false);
            }
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(Entity.RemovalReason.KILLED);
        }
    }

    @Override
    public void resetLairFight(BlockPos heartPos) {
        clearManeuver();
        attackController.reset();
        this.entityData.set(DATA_BOSS_PHASE, 1);
        this.entityData.set(DATA_STAGE, STAGE_THRONE);
        this.entityData.set(DATA_STAGE_TICK, 0);
        this.mistDoublesCooldown = 0;
        this.stretchTriggered = false;
        this.wasAirborneAttack = false;
        this.bossBar.setDarkenScreen(false);
        this.bossBar.removeAllPlayers();
        PoiseService.endStagger(this);
        BossArenaLockService.unregisterOpenArena(this.getUUID());
        if (this.level() instanceof ServerLevel sLevel) {
            HouzhanArena ar = ensureArena(sLevel);
            ar.resetArena(sLevel, true);
            LairHeartBlockEntity heart = lairHeart(sLevel);
            if (heart != null) {
                heart.setOpenMode(sLevel, false, ApeRules.CAVE_RADIUS + 4.0);
                heart.forceSealState(sLevel, false);
            }
            Vec3 throne = ar.throneSpot();
            if (sLevel.getBlockState(BlockPos.containing(throne.x, throne.y - 1, throne.z)).isSolid()) {
                this.moveTo(throne.x, throne.y, throne.z, 180.0F, 0.0F);
                this.yBodyRot = 180.0F;
                this.yHeadRot = 180.0F;
            }
        }
    }

    @Override
    public void grantFirstKillTrophy(ServerPlayer player) {
        giveOrDrop(player, new ItemStack(ModItems.PILLARSTONE_STAFF.get()));
        giveOrDrop(player, createRolledStoneCirclet());
        giveOrDrop(player, new ItemStack(ModItems.FOUNDING_SCRIPTURE.get()));
        giveOrDrop(player, new ItemStack(ModItems.AWAKENING_SHARD.get()));
    }

    private ItemStack createRolledStoneCirclet() {
        ItemStack circlet = new ItemStack(ModItems.STONE_CIRCLET.get());
        Map<Stat, Integer> stats = new EnumMap<>(Stat.class);
        stats.put(Stat.AGILITY, 4);
        stats.put(Stat.SENSE, 3);
        stats.put(Stat.VITALITY, 2);
        circlet.set(com.projectzero.registry.ModDataComponents.ACCESSORY_DATA.get(), new AccessoryData(
                JobRarity.EPIC, GateRank.B, stats,
                Optional.of(new AccessoryData.SpecialLine(AccessoryData.AffixType.CRIT_CHANCE, 0.06))));
        return circlet;
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private List<ServerPlayer> nearbyPlayers(ServerLevel sLevel, double radius) {
        double rSq = radius * radius;
        return sLevel.getPlayers(sp -> sp.isAlive() && !sp.isSpectator() && sp.distanceToSqr(this) <= rSq);
    }

    private void updateBossBarPlayers(ServerLevel sLevel) {
        double rSq = 56.0 * 56.0;
        for (ServerPlayer sp : sLevel.players()) {
            if (sp.distanceToSqr(this) <= rSq) {
                bossBar.addPlayer(sp);
            } else {
                bossBar.removePlayer(sp);
            }
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        super.remove(reason);
        bossBar.removeAllPlayers();
        BossArenaLockService.unregisterOpenArena(this.getUUID());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BossPhase", bossPhase());
        tag.putInt("FightStage", fightStage());
        tag.putBoolean("StretchTriggered", stretchTriggered);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_BOSS_PHASE, Math.max(1, tag.getInt("BossPhase")));
        if (tag.contains("FightStage")) {
            this.entityData.set(DATA_STAGE, tag.getInt("FightStage"));
        }
        this.stretchTriggered = tag.getBoolean("StretchTriggered");
        clearManeuver();
    }

    // ---------------------------------------------------------------- EnemyAttackMob

    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public int bossPhase() { return this.entityData.get(DATA_BOSS_PHASE); }
    @Override public int windupAdjustment(EnemyAttack attack) {
        return bossPhase() >= 2 && attack.minPhase() == 1 ? ApeRules.PHASE_TWO_WINDUP_REDUCTION : 0;
    }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String id) { this.entityData.set(DATA_ATTACK_ID, id); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase p) { this.entityData.set(DATA_ATTACK_PHASE, p.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int tick) { this.entityData.set(DATA_PHASE_TICK, tick); }
    @Override public String debugLabel() { return "Houzhan"; }
}
