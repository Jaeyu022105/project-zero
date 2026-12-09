package com.projectzero.mobs.ape;

import com.projectzero.combat.PoiseService;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Houzhan, the Cloudstep Ape: B-rank Sky Pillars biome lord (Beast; weak Hex & Blunt,
 * resists Storm; DESIGN-DOCUMENT.md §22c, §22i, §23a). Lives in Mistfall Cave (lair framework)
 * with staged entrance, 50% pillar-slam cave transition, 20% OPEN-arena Pillar Way stretch phase,
 * and a scripted kneel-and-mist-clearing death beat.
 */
public class HouzhanEntity extends Monster implements EnemyAttackMob, LairLord {
    public static final String MOB_KEY = "houzhan";

    public static final int STAGE_THRONE = 0;
    public static final int STAGE_INTRO = 1;
    public static final int STAGE_FIGHT = 2;
    public static final int STAGE_STRETCH = 3;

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

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.projectzero.houzhan.boss_title")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
            BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarOverlay.NOTCHED_10);

    private @Nullable HouzhanArena arena;
    private int mistDoublesCooldown = 0;
    private boolean stretchTriggered = false;
    private boolean wasAirborneAttack = false;
    private boolean macaquesInitialized = false;

    public HouzhanEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 140;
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
    }

    public int fightStage() {
        return this.entityData.get(DATA_STAGE);
    }

    public int stageTick() {
        return this.entityData.get(DATA_STAGE_TICK);
    }

    public boolean isRestingOnThrone() {
        return fightStage() == STAGE_THRONE;
    }

    public boolean isInIntroBeat() {
        return fightStage() == STAGE_INTRO;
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
        return super.getBoundingBoxForCulling().inflate(2.5, 1.5, 2.5);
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
            // If spawned from a Mistfall Cave lair heart, perch Houzhan on the stacked throne facing north.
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
            // Sit still on the throne with staff across knees until a player crosses the arena line.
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
            // 2.5 s non-locking intro pose: player keeps control; neither side can take damage.
            this.getNavigation().stop();
            this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
            int st = stageTick() + 1;
            this.entityData.set(DATA_STAGE_TICK, st);

            Player face = sLevel.getNearestPlayer(this, 36.0);
            if (face != null) {
                this.getLookControl().setLookAt(face, 30.0F, 30.0F);
            }
            // Staff-plant thump near the end of the intro beat.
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

        // Landing dust puff after aerial leap moves (vaulting_drop / cloud_ride).
        if (wasAirborneAttack && this.onGround()) {
            wasAirborneAttack = false;
            HouzhanArena.emitLeapDust(sLevel, this.position());
        }

        // Phase 1 -> 2 transition at 50% HP.
        if (bossPhase() == 1 && this.getHealth() <= this.getMaxHealth() * ApeRules.PHASE_TWO_HP_RATIO
                && attackController.phase() != EnemyAttackPhase.TRANSITION) {
            beginPhaseTwo(sLevel, ar);
        }

        // Phase 2 -> stretch phase at 20% HP: smash mist curtain & move onto Pillar Way in OPEN mode.
        if (bossPhase() >= 2 && !stretchTriggered
                && this.getHealth() <= this.getMaxHealth() * ApeRules.STRETCH_PHASE_HP_RATIO
                && attackController.phase() != EnemyAttackPhase.TRANSITION) {
            beginStretchPhase(sLevel, ar);
        }

        // In OPEN stretch mode, BossArenaLockService enforces centre + radius + leash + 10s reset.
        if (stage == STAGE_STRETCH) {
            BossArenaLockService.tickOpenArena(sLevel, this, () -> resetLairFight(ar.origin().below()));
        }

        // Clear invulnerability aura particles during phase transition.
        if (attackController.phase() == EnemyAttackPhase.TRANSITION && this.tickCount % 3 == 0) {
            sLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + this.getBbHeight() * 0.5, this.getZ(),
                    10, 1.8, 1.5, 1.8, 0.04);
        }

        // Phase 2+: periodic Mist Doubles + audible heavy stone footsteps so real Houzhan is readable by ear.
        if (bossPhase() >= 2 && this.getTarget() != null && this.getTarget().isAlive()) {
            if (mistDoublesCooldown > 0) {
                mistDoublesCooldown--;
            } else if (attackController.isIdle()) {
                spawnMistDoubles();
                mistDoublesCooldown = ApeRules.MIST_DOUBLES_COOLDOWN_TICKS;
            }
            if (this.tickCount % 14 == 0 && this.onGround()) {
                sLevel.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.STONE_STEP, SoundSource.HOSTILE, 0.95F, 0.62F);
            }
        }

        attackController.tick();
    }

    private void beginIntroBeat(ServerLevel sLevel, ServerPlayer trigger) {
        HouzhanArena ar = ensureArena(sLevel);
        this.entityData.set(DATA_STAGE, STAGE_INTRO);
        this.entityData.set(DATA_STAGE_TICK, 0);
        this.bossBar.setProgress(0.0F);
        this.bossBar.setDarkenScreen(false);

        // Seal cave mouth immediately so the fight begins inside Mistfall Cave.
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

        // Leap toward a cave pillar top and slam the staff into it.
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

        // Cave changes: banded rockfall, knee-height mist flood, lowered light.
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

        // Smash through the mist curtain at the cave mouth and switch to OPEN arena mode (§23a).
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

        // Surge outward toward the cave mouth / Pillar Way.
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
        return fightStage() >= STAGE_FIGHT;
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel sLevel)) return;
        // Vaulting Drop & Cloud Ride leap upward on SIGNAL with takeoff rock dust.
        if (phase == EnemyAttackPhase.SIGNAL
                && ("vaulting_drop".equals(attack.id()) || "cloud_ride".equals(attack.id()))) {
            Vec3 cur = this.getDeltaMovement();
            this.setDeltaMovement(cur.x, 0.85, cur.z);
            this.hasImpulse = true;
            wasAirborneAttack = true;
            HouzhanArena.emitLeapDust(sLevel, this.position());
        }
        // Pillar Slam leaves a shockwave dust ring and temporary cracked-stone decals.
        if (phase == EnemyAttackPhase.STRIKE && "pillar_slam".equals(attack.id())) {
            HouzhanArena ar = ensureArena(sLevel);
            HouzhanArena.emitShockwaveRing(sLevel, this.position(), 7.5);
            ar.applySlamCracks(sLevel, this.blockPosition(), ApeRules.FLOOR_CRACK_RADIUS);
            sLevel.playSound(null, this.getX(), this.getY() + 1.0, this.getZ(),
                    ModSounds.HOUZHAN_PILLAR_SLAM.get(), SoundSource.HOSTILE, 1.5F, 0.9F);
        }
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
        return super.hurt(source, amount);
    }

    @Override
    protected void tickDeath() {
        // Scripted 2.5 s death beat: stagger, drop to one knee, staff shrinks back, mist clears & light returns.
        this.deathTime++;
        if (this.level() instanceof ServerLevel sLevel) {
            if (this.deathTime == 1) {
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
            // Return to his stone throne facing the cave mouth.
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
