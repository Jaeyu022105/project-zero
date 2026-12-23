package com.projectzero.mobs.sentinel;

import com.projectzero.combat.BossAffinity;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.den.shade.Shades;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.gates.BossArenaLockService;
import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateService;
import com.projectzero.gates.MobScaling;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The Riftbound Sentinel: Project Zero's first Souls-like gate boss (DESIGN-DOCUMENT.md §10).
 * Uses the five-phase {@link EnemyAttackController}, transitions to Phase 2 at 50% health,
 * shows a rank-colored boss bar, and locks/resets its dungeon boss cavern.
 */
public class RiftboundSentinelEntity extends Monster implements EnemyAttackMob {
    public static final String MOB_KEY = "riftbound_sentinel";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(RiftboundSentinelEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(RiftboundSentinelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(RiftboundSentinelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BOSS_PHASE =
            SynchedEntityData.defineId(RiftboundSentinelEntity.class, EntityDataSerializers.INT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final ServerBossEvent bossEvent;

    private boolean pendingPhaseTwo = false;
    private @Nullable Vec3 homePos;
    private int barSyncTicks = 0;

    public RiftboundSentinelEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 50;
        this.bossEvent = new ServerBossEvent(
                this.getDisplayName(),
                BossEvent.BossBarColor.BLUE,
                BossEvent.BossBarOverlay.PROGRESS);
        this.bossEvent.setDarkenScreen(false);
        this.bossEvent.setPlayBossMusic(false);
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.CONSTRUCT.name());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, SentinelRules.BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, SentinelRules.BASE_ATTACK_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, SentinelRules.MOVEMENT_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, SentinelRules.KNOCKBACK_RESISTANCE)
                .add(Attributes.ARMOR, SentinelRules.ARMOR)
                .add(Attributes.STEP_HEIGHT, SentinelRules.STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, SentinelRules.FOLLOW_RANGE);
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
        this.goalSelector.addGoal(2, new EnemyApproachGoal(
                this, attackController, 1.0, SentinelRules.PREFERRED_RANGE, 0.25F));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public int getHeadRotSpeed() {
        return SentinelRules.TURN_SPEED;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(2.0, 1.5, 2.0);
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData data) {
        SpawnGroupData res = super.finalizeSpawn(level, difficulty, spawnType, data);
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.CONSTRUCT.name());
        if (this.getMainHandItem().isEmpty()) {
            // Stand-in item for the attack code only; the greatblade is part of the kin model and this item is not drawn.
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
        this.homePos = this.position();
        return res;
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        if (name != null) {
            this.bossEvent.setName(name);
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (attackController.phase() == EnemyAttackPhase.TRANSITION
                && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return true;
        }
        return super.isInvulnerableTo(source);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) return;
        ServerLevel sLevel = (ServerLevel) this.level();

        if (this.homePos == null) {
            this.homePos = this.position();
        }

        // Queue phase 2 once health drops to or below 50%.
        if (bossPhase() == 1 && !Shades.is(this) && !pendingPhaseTwo
                && this.isAlive()
                && this.getHealth() <= this.getMaxHealth() * SentinelRules.PHASE_TWO_HEALTH_RATIO) {
            pendingPhaseTwo = true;
        }

        // Start phase 2 transition once the current attack finishes (back to IDLE).
        if (pendingPhaseTwo && attackController.isIdle() && this.isAlive()) {
            pendingPhaseTwo = false;
            beginPhaseTwoTransition(sLevel);
        }

        attackController.tick();

        // Update boss bar and dungeon arena lock every 5 ticks.
        if (++barSyncTicks >= 5) {
            barSyncTicks = 0;
            if (!Shades.is(this)) updateBossBar(sLevel);
            tickDungeonArenaLock(sLevel);
        }
    }

    private void beginPhaseTwoTransition(ServerLevel level) {
        this.entityData.set(DATA_BOSS_PHASE, 2);
        attackController.startTransition(SentinelRules.TRANSITION_TICKS);

        // Reset poise to full for phase 2.
        PoiseService.endStagger(this);
        PoiseService.PoiseState ps = PoiseService.state(this);
        ps.current = ps.max;

        // Placeholder roar + crystal chime sound.
        level.playSound(null, this.getX(), this.getY() + 1.5, this.getZ(),
                SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.2F, 0.75F);
        level.playSound(null, this.getX(), this.getY() + 1.5, this.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.3F, 0.8F);

        Component line = Component.literal("[System] ")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.translatable("message.projectzero.sentinel.phase_two")
                        .withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : playersForBossBar(level)) {
            p.sendSystemMessage(line);
        }
    }

    private void updateBossBar(ServerLevel level) {
        this.bossEvent.setName(this.getDisplayName());
        this.bossEvent.setColor(bossBarColorForRank(MobScaling.getRank(this)));
        this.bossEvent.setProgress(Math.max(0.0F, Math.min(1.0F, this.getHealth() / this.getMaxHealth())));

        List<ServerPlayer> desired = playersForBossBar(level);
        Set<ServerPlayer> desiredSet = new HashSet<>(desired);
        for (ServerPlayer current : List.copyOf(this.bossEvent.getPlayers())) {
            if (!desiredSet.contains(current)) {
                this.bossEvent.removePlayer(current);
            }
        }
        for (ServerPlayer p : desired) {
            this.bossEvent.addPlayer(p);
        }
    }

    private List<ServerPlayer> playersForBossBar(ServerLevel level) {
        AABB arena = dungeonBossArenaBounds(level);
        if (arena != null) {
            return level.getPlayers(p -> p.isAlive() && !p.isSpectator() && arena.contains(p.position()));
        }
        double rSq = SentinelRules.BOSS_BAR_RADIUS * SentinelRules.BOSS_BAR_RADIUS;
        return level.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.distanceToSqr(this) <= rSq);
    }

    private @Nullable AABB dungeonBossArenaBounds(ServerLevel level) {
        if (!level.dimension().equals(GateService.DUNGEON)) return null;
        if (!this.getPersistentData().contains(GateDungeonArena.DUNGEON_SLOT_KEY)) return null;
        int slot = this.getPersistentData().getInt(GateDungeonArena.DUNGEON_SLOT_KEY);
        DungeonSavedData.DungeonRecord rec = DungeonSavedData.get(level).record(slot);
        if (rec == null || rec.sea) return null;
        return GateDungeonArena.bossArenaBounds(slot, rec.size, rec.sea);
    }

    private void tickDungeonArenaLock(ServerLevel level) {
        if (!level.dimension().equals(GateService.DUNGEON)) return;
        if (!this.getPersistentData().contains(GateDungeonArena.DUNGEON_SLOT_KEY)) return;
        int slot = this.getPersistentData().getInt(GateDungeonArena.DUNGEON_SLOT_KEY);
        DungeonSavedData.DungeonRecord rec = DungeonSavedData.get(level).record(slot);
        if (rec == null || rec.sea || rec.cleared) return;

        AABB arena = GateDungeonArena.bossArenaBounds(slot, rec.size, rec.sea);
        List<ServerPlayer> inside = level.getPlayers(p ->
                p.isAlive() && !p.isSpectator() && !p.isCreative() && arena.contains(p.position()));
        // Also allow creative players for testing if they are targeted or inside.
        List<ServerPlayer> anyInside = level.getPlayers(p ->
                p.isAlive() && !p.isSpectator() && arena.contains(p.position()));

        boolean locked = BossArenaLockService.isLocked(level, slot);
        if (!locked) {
            LivingEntity target = this.getTarget();
            if (target instanceof ServerPlayer sp && sp.isAlive() && arena.contains(sp.position())) {
                BossArenaLockService.lockArena(level, slot);
            }
        } else {
            // If every player in the arena died or left the dimension, lift the seal and reset the boss.
            if (anyInside.isEmpty()) {
                BossArenaLockService.unlockArena(level, slot);
                resetFight();
            } else if (inside.isEmpty() && this.getTarget() == null) {
                // Only creative spectator-like players remain and aggro dropped: keep seal until they leave or kill it.
            }
        }
    }

    /** Resets the Sentinel back to full health, phase 1, and its spawn spot (Souls boss reset). */
    public void resetFight() {
        this.setHealth(this.getMaxHealth());
        this.entityData.set(DATA_BOSS_PHASE, 1);
        this.pendingPhaseTwo = false;
        this.setTarget(null);
        this.attackController.reset();
        PoiseService.endStagger(this);
        PoiseService.PoiseState ps = PoiseService.state(this);
        ps.current = ps.max;
        if (this.homePos != null) {
            this.teleportTo(this.homePos.x, this.homePos.y, this.homePos.z);
            this.setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        if (this.level() instanceof ServerLevel sLevel) {
            this.bossEvent.removeAllPlayers();
            if (sLevel.dimension().equals(GateService.DUNGEON)
                    && this.getPersistentData().contains(GateDungeonArena.DUNGEON_SLOT_KEY)) {
                int slot = this.getPersistentData().getInt(GateDungeonArena.DUNGEON_SLOT_KEY);
                BossArenaLockService.unlockArena(sLevel, slot);
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide()) {
            this.bossEvent.removeAllPlayers();
        }
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BossPhase", bossPhase());
        tag.putBoolean("PendingPhaseTwo", pendingPhaseTwo);
        if (homePos != null) {
            tag.putDouble("HomeX", homePos.x);
            tag.putDouble("HomeY", homePos.y);
            tag.putDouble("HomeZ", homePos.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("BossPhase")) {
            this.entityData.set(DATA_BOSS_PHASE, Math.max(1, tag.getInt("BossPhase")));
        }
        this.pendingPhaseTwo = tag.getBoolean("PendingPhaseTwo");
        if (tag.contains("HomeX")) {
            this.homePos = new Vec3(tag.getDouble("HomeX"), tag.getDouble("HomeY"), tag.getDouble("HomeZ"));
        }
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.CONSTRUCT.name());
        if (this.hasCustomName()) {
            this.bossEvent.setName(this.getDisplayName());
        }
    }

    private static BossEvent.BossBarColor bossBarColorForRank(@Nullable GateRank rank) {
        if (rank == null) return BossEvent.BossBarColor.BLUE;
        return switch (rank) {
            case E -> BossEvent.BossBarColor.BLUE;
            case D -> BossEvent.BossBarColor.GREEN;
            case C -> BossEvent.BossBarColor.YELLOW;
            case B -> BossEvent.BossBarColor.YELLOW;
            case A -> BossEvent.BossBarColor.PURPLE;
            case S -> BossEvent.BossBarColor.RED;
        };
    }

    // ---------------------------------------------------------------- EnemyAttackMob

    @Override
    public String enemyMobKey() {
        return MOB_KEY;
    }

    @Override
    public EnemyAttackController attackController() {
        return attackController;
    }

    @Override
    public String syncedAttackId() {
        return this.entityData.get(DATA_ATTACK_ID);
    }

    @Override
    public void setSyncedAttackId(String attackId) {
        this.entityData.set(DATA_ATTACK_ID, attackId);
    }

    @Override
    public EnemyAttackPhase syncedAttackPhase() {
        return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE));
    }

    @Override
    public void setSyncedAttackPhase(EnemyAttackPhase phase) {
        this.entityData.set(DATA_ATTACK_PHASE, phase.ordinal());
    }

    @Override
    public int syncedPhaseTick() {
        return this.entityData.get(DATA_PHASE_TICK);
    }

    @Override
    public void setSyncedPhaseTick(int tick) {
        this.entityData.set(DATA_PHASE_TICK, tick);
    }

    @Override
    public int bossPhase() {
        return this.entityData.get(DATA_BOSS_PHASE);
    }

    @Override
    public int windupAdjustment(EnemyAttack attack) {
        // Phase 2 speeds up Phase 1 attacks slightly (harder through timing, not damage).
        if (bossPhase() >= 2 && attack.minPhase() == 1) {
            return -SentinelRules.PHASE_TWO_WINDUP_REDUCTION;
        }
        return 0;
    }

    @Override
    public String debugLabel() {
        return "Sentinel";
    }
}
