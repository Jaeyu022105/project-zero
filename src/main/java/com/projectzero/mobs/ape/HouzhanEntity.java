package com.projectzero.mobs.ape;

import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.equipment.AccessoryData;
import com.projectzero.gates.GateRank;
import com.projectzero.jobs.JobRarity;
import com.projectzero.lairs.LairLord;
import com.projectzero.leveling.Stat;
import com.projectzero.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Houzhan, the Cloudstep Ape: B-rank Sky Pillars biome lord (Beast; weak Hex & Blunt,
 * resists Storm; DESIGN-DOCUMENT.md §22c). Lives in Mistfall Cave (lair framework) and is
 * never spawned by gates or dungeon breaks.
 */
public class HouzhanEntity extends Monster implements EnemyAttackMob, LairLord {
    public static final String MOB_KEY = "houzhan";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(HouzhanEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(HouzhanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(HouzhanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BOSS_PHASE =
            SynchedEntityData.defineId(HouzhanEntity.class, EntityDataSerializers.INT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.projectzero.houzhan"),
            BossEvent.BossBarColor.GREEN,
            BossEvent.BossBarOverlay.PROGRESS);

    private int mistDoublesCooldown = 0;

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
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.05, ApeRules.HOUZHAN_PREFERRED_RANGE, 0.35F));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 20.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public int getHeadRotSpeed() {
        return ApeRules.HOUZHAN_TURN_SPEED;
    }

    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(2.5, 1.5, 2.5);
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData res = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        this.getPersistentData().putString("pz_boss_kind", "BEAST");
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.PILLARSTONE_STAFF.get()));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        return res;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) return;

        bossBar.setProgress(this.getHealth() / Math.max(1.0F, this.getMaxHealth()));
        updateBossBarPlayers();

        // Phase 2 trigger under 50% HP.
        if (bossPhase() == 1 && this.getHealth() <= this.getMaxHealth() * ApeRules.PHASE_TWO_HP_RATIO
                && attackController.phase() != EnemyAttackPhase.TRANSITION) {
            beginPhaseTwo();
        }

        // Hook for <20% bridge stretch phase (implemented when §15 physics bridges exist).
        if (bossPhase() >= 2 && this.getHealth() <= this.getMaxHealth() * ApeRules.STRETCH_PHASE_HP_RATIO) {
            onStretchPhaseHook();
        }

        // Phase 2: periodic Mist Doubles + audible heavy stone footsteps so real Houzhan is readable by ear.
        if (bossPhase() >= 2 && this.getTarget() != null && this.getTarget().isAlive()) {
            if (mistDoublesCooldown > 0) {
                mistDoublesCooldown--;
            } else if (attackController.isIdle()) {
                spawnMistDoubles();
                mistDoublesCooldown = ApeRules.MIST_DOUBLES_COOLDOWN_TICKS;
            }
            if (this.tickCount % 14 == 0 && this.onGround() && this.level() instanceof ServerLevel sLevel) {
                sLevel.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.STONE_STEP, SoundSource.HOSTILE, 0.85F, 0.65F);
            }
        }

        attackController.tick();
    }

    protected void onStretchPhaseHook() {
        // TODO: burst onto the Pillar Way bridges once §15 physics bridges exist.
    }

    private void beginPhaseTwo() {
        this.entityData.set(DATA_BOSS_PHASE, 2);
        PoiseService.endStagger(this);
        attackController.startTransition(ApeRules.PHASE_TRANSITION_TICKS);
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.playSound(null, this.getX(), this.getY() + 1.6, this.getZ(),
                    SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.3F, 0.85F);
            sLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.5, this.getZ(),
                    32, 1.4, 1.2, 1.4, 0.08);
            for (ServerPlayer sp : sLevel.players()) {
                if (sp.distanceToSqr(this) <= 48.0 * 48.0) {
                    sp.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                            .append(Component.translatable("message.projectzero.houzhan.phase2")
                                    .withStyle(ChatFormatting.GREEN)));
                }
            }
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
            double sx = this.getX() - Math.sin(angle) * 3.5;
            double sz = this.getZ() + Math.cos(angle) * 3.5;
            MistDoubleEntity.spawnForHouzhan(sLevel, this, sx, this.getY(), sz);
        }
        sLevel.playSound(null, this.getX(), this.getY() + 1.2, this.getZ(),
                SoundEvents.BREEZE_INHALE, SoundSource.HOSTILE, 1.1F, 0.75F);
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        // Vaulting Drop & Cloud Ride leap upward on SIGNAL for readable aerial telegraph.
        if (phase == EnemyAttackPhase.SIGNAL
                && ("vaulting_drop".equals(attack.id()) || "cloud_ride".equals(attack.id()))) {
            Vec3 cur = this.getDeltaMovement();
            this.setDeltaMovement(cur.x, 0.55, cur.z);
            this.hasImpulse = true;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (attackController.phase() == EnemyAttackPhase.TRANSITION) return false;
        return super.hurt(source, amount);
    }

    @Override
    public void resetLairFight(BlockPos heartPos) {
        this.entityData.set(DATA_BOSS_PHASE, 1);
        this.mistDoublesCooldown = 0;
        PoiseService.endStagger(this);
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

    private void updateBossBarPlayers() {
        if (!(this.level() instanceof ServerLevel sLevel)) return;
        for (ServerPlayer sp : sLevel.players()) {
            if (sp.distanceToSqr(this) <= 48.0 * 48.0) {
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
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BossPhase", bossPhase());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_BOSS_PHASE, Math.max(1, tag.getInt("BossPhase")));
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
