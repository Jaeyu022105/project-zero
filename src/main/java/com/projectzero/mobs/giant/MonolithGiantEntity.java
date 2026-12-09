package com.projectzero.mobs.giant;

import com.projectzero.combat.BossAffinity;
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
import com.projectzero.lairs.LairLord;
import com.projectzero.leveling.Stat;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Quarry-Gaze, the Monolith Giant: A-rank ~9-block overworld quarry boss (Construct; weak Blunt &
 * Storm, resists Slash & Pierce; DESIGN-DOCUMENT.md §24a). Fights in an OPEN arena (§23a), drags a
 * chained standing-stone menhir, hurls boulders, stomps shockwaves without griefing terrain, and
 * exposes its cracked mana-geode eye lantern as a ×1.75 weak point on high hits or poise stagger.
 */
public class MonolithGiantEntity extends Monster implements EnemyAttackMob, LairLord {
    public static final String MOB_KEY = "monolith_giant";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(MonolithGiantEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(MonolithGiantEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(MonolithGiantEntity.class, EntityDataSerializers.INT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.projectzero.monolith_giant")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.NOTCHED_10);

    private @Nullable Vec3 homeCenter;
    private boolean openArenaRegistered = false;

    public MonolithGiantEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 220;
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.CONSTRUCT.name());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, GiantRules.MONOLITH_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, GiantRules.MONOLITH_ATTACK)
                .add(Attributes.ARMOR, GiantRules.MONOLITH_ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, GiantRules.MONOLITH_KB_RESIST)
                .add(Attributes.MOVEMENT_SPEED, GiantRules.MONOLITH_SPEED)
                .add(Attributes.STEP_HEIGHT, GiantRules.MONOLITH_STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, 56.0);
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
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, GiantRules.MONOLITH_PREFERRED_RANGE, 0.2F));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 28.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public int getHeadRotSpeed() {
        return GiantRules.MONOLITH_TURN_SPEED;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(4.0, 2.5, 4.0);
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData res = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.CONSTRUCT.name());
        this.homeCenter = this.position();
        return res;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel sLevel)) return;

        if (homeCenter == null) {
            homeCenter = this.position();
        }
        if (!openArenaRegistered) {
            openArenaRegistered = true;
            BossArenaLockService.registerOpenArena(this, homeCenter,
                    GiantRules.MONOLITH_OPEN_ARENA_RADIUS, GiantRules.MONOLITH_RESET_GRACE_TICKS);
        }

        bossBar.setProgress(Math.max(0.0F, Math.min(1.0F, this.getHealth() / Math.max(1.0F, this.getMaxHealth()))));
        updateBossBarPlayers(sLevel);
        BossArenaLockService.tickOpenArena(sLevel, this, () -> resetLairFight(BlockPos.containing(homeCenter)));
        attackController.tick();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel sLevel && amount > 0.0F) {
            boolean eyeHit = PoiseService.isStaggered(this);
            if (!eyeHit) {
                Vec3 hitPos = source.getSourcePosition();
                if (hitPos == null && source.getDirectEntity() != null) {
                    hitPos = source.getDirectEntity().position();
                }
                if (hitPos != null && hitPos.y >= this.getY() + this.getBbHeight() * GiantRules.MONOLITH_EYE_HEIGHT_FRAC) {
                    eyeHit = true;
                }
            }
            if (eyeHit) {
                amount *= GiantRules.MONOLITH_EYE_WEAKPOINT_MULT;
                double eyeY = this.getY() + this.getBbHeight() * (PoiseService.isStaggered(this) ? 0.45 : 0.80);
                sLevel.playSound(null, this.getX(), eyeY, this.getZ(),
                        SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.3F, 1.15F);
                sLevel.sendParticles(ParticleTypes.CRIT, this.getX(), eyeY, this.getZ(),
                        18, 0.9, 0.6, 0.9, 0.25);
                sLevel.sendParticles(ParticleTypes.FLAME, this.getX(), eyeY, this.getZ(),
                        10, 0.6, 0.4, 0.6, 0.08);
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !(this.level() instanceof ServerLevel sLevel)) return;
        if ("seismic_stomp".equals(attack.id()) || "menhir_crush".equals(attack.id())) {
            double r = "seismic_stomp".equals(attack.id()) ? 10.5 : 7.0;
            emitStoneShockwave(sLevel, this.position(), r);
            sLevel.playSound(null, this.getX(), this.getY() + 1.0, this.getZ(),
                    SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 1.5F, 0.52F);
        } else if ("menhir_sweep".equals(attack.id())) {
            emitStoneShockwave(sLevel, this.position(), 8.5);
        }
    }

    private static void emitStoneShockwave(ServerLevel level, Vec3 center, double radius) {
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState());
        int pts = 32;
        for (int i = 0; i < pts; i++) {
            double a = (i / (double) pts) * Math.PI * 2.0;
            double px = center.x + Math.cos(a) * radius;
            double pz = center.z + Math.sin(a) * radius;
            level.sendParticles(dust, px, center.y + 0.3, pz, 5, 0.3, 0.2, 0.3, 0.14);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, px, center.y + 0.25, pz, 1, 0.15, 0.08, 0.15, 0.03);
        }
    }

    @Override
    public void resetLairFight(BlockPos heartPos) {
        this.setTarget(null);
        this.attackController.reset();
        PoiseService.endStagger(this);
        this.setHealth(this.getMaxHealth());
    }

    @Override
    public void grantFirstKillTrophy(ServerPlayer player) {
        // TODO(claude-art): add dedicated geode_eye_core trophy accessory & monster part once art is drawn.
        ItemStack charm = new ItemStack(ModItems.HUNTER_CHARM.get());
        Map<Stat, Integer> stats = new EnumMap<>(Stat.class);
        stats.put(Stat.STRENGTH, 7 + player.getRandom().nextInt(3));
        stats.put(Stat.VITALITY, 6 + player.getRandom().nextInt(3));
        charm.set(ModDataComponents.ACCESSORY_DATA.get(),
                new AccessoryData(JobRarity.EPIC, GateRank.A, stats, Optional.empty()));
        if (!player.addItem(charm)) player.drop(charm, false);

        ItemStack shard = new ItemStack(ModItems.AWAKENING_SHARD.get());
        if (!player.addItem(shard)) player.drop(shard, false);
    }

    private void updateBossBarPlayers(ServerLevel sLevel) {
        double rSq = (GiantRules.MONOLITH_OPEN_ARENA_RADIUS + 16.0) * (GiantRules.MONOLITH_OPEN_ARENA_RADIUS + 16.0);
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

    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String id) { this.entityData.set(DATA_ATTACK_ID, id); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase p) { this.entityData.set(DATA_ATTACK_PHASE, p.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int tick) { this.entityData.set(DATA_PHASE_TICK, tick); }
    @Override public String debugLabel() { return "MonolithGiant"; }
}
