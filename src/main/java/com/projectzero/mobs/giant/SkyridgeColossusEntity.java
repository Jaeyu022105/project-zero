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
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Skyridge Colossus: S-rank ~19.5-block mythical-tier mountain titan (Construct; weak Storm &
 * Blunt, resists Slash, Pierce & Frost; DESIGN-DOCUMENT.md §24b).
 *
 * <p>Uses six {@link TitanPartEntity} multipart hitboxes (left/right feet, torso, left/right hands,
 * crown sigil), emits dust-and-tremor shockwaves on every heavy stride without griefing terrain,
 * pins its right slab-hand on the ground during {@code titan_hand_slam} recovery as a ×1.6 weak point,
 * and fights in a wide OPEN arena (§23a).
 *
 * <p>TODO(titan-climbing): add dynamic limb-climbing up the pinned forearm to reach the crown weak point.
 */
public class SkyridgeColossusEntity extends Monster implements EnemyAttackMob, LairLord {
    public static final String MOB_KEY = "skyridge_colossus";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(SkyridgeColossusEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(SkyridgeColossusEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(SkyridgeColossusEntity.class, EntityDataSerializers.INT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.projectzero.skyridge_colossus")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
            BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarOverlay.NOTCHED_12);

    private final TitanPartEntity leftFoot;
    private final TitanPartEntity rightFoot;
    private final TitanPartEntity torso;
    private final TitanPartEntity leftHand;
    private final TitanPartEntity rightHand;
    private final TitanPartEntity crownSigil;
    private final TitanPartEntity[] parts;

    private @Nullable Vec3 homeCenter;
    private boolean openArenaRegistered = false;
    private int stepShockwaveCooldown = 0;

    public SkyridgeColossusEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 500;
        this.getPersistentData().putString("pz_boss_kind", BossAffinity.Kind.CONSTRUCT.name());

        this.leftFoot = new TitanPartEntity(this, "left_foot", TitanPartEntity.Role.FOOT, 3.4F, 4.5F);
        this.rightFoot = new TitanPartEntity(this, "right_foot", TitanPartEntity.Role.FOOT, 3.4F, 4.5F);
        this.torso = new TitanPartEntity(this, "torso", TitanPartEntity.Role.TORSO, 7.2F, 7.5F);
        this.leftHand = new TitanPartEntity(this, "left_hand", TitanPartEntity.Role.HAND, 3.8F, 3.2F);
        this.rightHand = new TitanPartEntity(this, "right_hand", TitanPartEntity.Role.HAND, 3.8F, 3.2F);
        this.crownSigil = new TitanPartEntity(this, "crown_sigil", TitanPartEntity.Role.CROWN, 4.2F, 4.2F);
        this.parts = new TitanPartEntity[]{leftFoot, rightFoot, torso, leftHand, rightHand, crownSigil};
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        for (int i = 0; i < this.parts.length; i++) {
            this.parts[i].setId(id + i + 1);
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
                .add(Attributes.MAX_HEALTH, GiantRules.COLOSSUS_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, GiantRules.COLOSSUS_ATTACK)
                .add(Attributes.ARMOR, GiantRules.COLOSSUS_ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, GiantRules.COLOSSUS_KB_RESIST)
                .add(Attributes.MOVEMENT_SPEED, GiantRules.COLOSSUS_SPEED)
                .add(Attributes.STEP_HEIGHT, GiantRules.COLOSSUS_STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, 72.0);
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
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, GiantRules.COLOSSUS_PREFERRED_RANGE, 0.12F));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 40.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public int getHeadRotSpeed() {
        return GiantRules.COLOSSUS_TURN_SPEED;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(8.0, 5.0, 8.0);
    }

    /** True while the titan's right slab-hand is pinned on the ground after {@code titan_hand_slam}. */
    public boolean isRightHandPinned() {
        EnemyAttackPhase p = syncedAttackPhase();
        return "titan_hand_slam".equals(syncedAttackId())
                && (p == EnemyAttackPhase.STRIKE || p == EnemyAttackPhase.END_POSE || p == EnemyAttackPhase.RECOVER);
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
        updatePartPositions();

        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel sLevel)) return;

        if (homeCenter == null) {
            homeCenter = this.position();
        }
        if (!openArenaRegistered) {
            openArenaRegistered = true;
            BossArenaLockService.registerOpenArena(this, homeCenter,
                    GiantRules.COLOSSUS_OPEN_ARENA_RADIUS, GiantRules.COLOSSUS_RESET_GRACE_TICKS);
        }

        bossBar.setProgress(Math.max(0.0F, Math.min(1.0F, this.getHealth() / Math.max(1.0F, this.getMaxHealth()))));
        updateBossBarPlayers(sLevel);
        BossArenaLockService.tickOpenArena(sLevel, this, () -> resetLairFight(BlockPos.containing(homeCenter)));
        attackController.tick();

        // Every deliberate stride on solid ground sends a small dust shockwave and tremor around its feet.
        if (stepShockwaveCooldown > 0) stepShockwaveCooldown--;
        double horizSpeedSq = this.getDeltaMovement().x * this.getDeltaMovement().x
                + this.getDeltaMovement().z * this.getDeltaMovement().z;
        if (this.onGround() && horizSpeedSq > 0.004 && stepShockwaveCooldown <= 0) {
            stepShockwaveCooldown = GiantRules.TITAN_STEP_COOLDOWN_TICKS;
            emitFootstepShockwave(sLevel);
        }
    }

    /** Moves all six multipart hitboxes into alignment with the titan's current facing and attack pose. */
    private void updatePartPositions() {
        float rad = this.yBodyRot * Mth.DEG_TO_RAD;
        double fwdX = -Mth.sin(rad);
        double fwdZ = Mth.cos(rad);
        double rightX = -fwdZ;
        double rightZ = fwdX;
        boolean staggered = syncedAttackPhase() == EnemyAttackPhase.STAGGER;
        boolean handPinned = isRightHandPinned();

        placePart(leftFoot, this.getX() - rightX * 2.1, this.getY(), this.getZ() - rightZ * 2.1);
        placePart(rightFoot, this.getX() + rightX * 2.1, this.getY(), this.getZ() + rightZ * 2.1);
        placePart(torso, this.getX(), this.getY() + (staggered ? 5.5 : 7.5), this.getZ());

        placePart(leftHand,
                this.getX() - rightX * 5.2 + fwdX * 2.2,
                this.getY() + (staggered ? 1.5 : 4.2),
                this.getZ() - rightZ * 5.2 + fwdZ * 2.2);

        // During titan_hand_slam recovery, the right slab-hand sits pinned on the ground in front as a weak point.
        // TODO(titan-climbing): expose climbable surface along the right forearm when handPinned is true.
        if (handPinned) {
            placePart(rightHand,
                    this.getX() + rightX * 2.4 + fwdX * 7.5,
                    this.getY() + 0.1,
                    this.getZ() + rightZ * 2.4 + fwdZ * 7.5);
        } else {
            placePart(rightHand,
                    this.getX() + rightX * 5.2 + fwdX * 2.2,
                    this.getY() + (staggered ? 1.5 : 4.2),
                    this.getZ() + rightZ * 5.2 + fwdZ * 2.2);
        }

        placePart(crownSigil,
                this.getX() + fwdX * (staggered ? 5.0 : 2.2),
                this.getY() + (staggered ? 6.5 : 15.2),
                this.getZ() + fwdZ * (staggered ? 5.0 : 2.2));
    }

    private static void placePart(TitanPartEntity part, double x, double y, double z) {
        part.xo = part.getX();
        part.yo = part.getY();
        part.zo = part.getZ();
        part.xOld = part.getX();
        part.yOld = part.getY();
        part.zOld = part.getZ();
        part.setPos(x, y, z);
    }

    /** Routes damage from any {@link TitanPartEntity} hitbox with weak-point multipliers and feedback. */
    public boolean hurtFromPart(TitanPartEntity part, DamageSource source, float amount) {
        if (amount <= 0.0F) return false;
        float mult = switch (part.role) {
            case FOOT -> GiantRules.TITAN_FOOT_MULT;
            case TORSO -> GiantRules.TITAN_TORSO_MULT;
            case HAND -> (part == rightHand && isRightHandPinned())
                    ? GiantRules.TITAN_HAND_WEAKPOINT_MULT
                    : GiantRules.TITAN_FOOT_MULT;
            case CROWN -> GiantRules.TITAN_CROWN_WEAKPOINT_MULT;
        };
        boolean weakHit = mult > 1.05F;
        if (weakHit && this.level() instanceof ServerLevel sLevel) {
            sLevel.playSound(null, part.getX(), part.getY() + 1.5, part.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.4F, 0.9F);
            sLevel.sendParticles(ParticleTypes.GLOW, part.getX(), part.getY() + 1.5, part.getZ(),
                    16, 1.0, 0.8, 1.0, 0.12);
            sLevel.sendParticles(ParticleTypes.CRIT, part.getX(), part.getY() + 1.5, part.getZ(),
                    14, 0.9, 0.8, 0.9, 0.25);
        }
        return super.hurt(source, amount * mult);
    }

    private void emitFootstepShockwave(ServerLevel level) {
        emitRing(level, this.position(), GiantRules.TITAN_STEP_SHOCKWAVE_RADIUS);
        level.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.DEEPSLATE_STEP, SoundSource.HOSTILE, 1.6F, 0.42F);
        AABB box = this.getBoundingBox().inflate(GiantRules.TITAN_STEP_SHOCKWAVE_RADIUS, 1.5, GiantRules.TITAN_STEP_SHOCKWAVE_RADIUS);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e instanceof Player p && !p.isCreative() && !p.isSpectator() && p.onGround())) {
            double dist = Math.hypot(victim.getX() - this.getX(), victim.getZ() - this.getZ());
            if (dist <= GiantRules.TITAN_STEP_SHOCKWAVE_RADIUS) {
                victim.hurt(this.damageSources().mobAttack(this), GiantRules.TITAN_STEP_TREMOR_DAMAGE);
                victim.knockback(0.55, this.getX() - victim.getX(), this.getZ() - victim.getZ());
            }
        }
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !(this.level() instanceof ServerLevel sLevel)) return;
        switch (attack.id()) {
            case "titan_hand_slam" -> {
                Vec3 handPos = rightHand.position();
                emitRing(sLevel, handPos, 9.0);
                sLevel.playSound(null, handPos.x, handPos.y, handPos.z,
                        SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.6F, 0.48F);
            }
            case "tremor_stomp" -> {
                emitRing(sLevel, this.position(), 11.0);
                emitRing(sLevel, this.position(), 16.0);
                sLevel.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.8F, 0.42F);
            }
            case "ridge_sweep" -> emitRing(sLevel, this.position(), 12.0);
            default -> {}
        }
    }

    private static void emitRing(ServerLevel level, Vec3 center, double radius) {
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BASALT.defaultBlockState());
        int pts = 40;
        for (int i = 0; i < pts; i++) {
            double a = (i / (double) pts) * Math.PI * 2.0;
            double px = center.x + Math.cos(a) * radius;
            double pz = center.z + Math.sin(a) * radius;
            level.sendParticles(dust, px, center.y + 0.4, pz, 5, 0.4, 0.25, 0.4, 0.16);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, px, center.y + 0.3, pz, 1, 0.2, 0.1, 0.2, 0.04);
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
        // TODO(claude-art): add dedicated titan_keystone mythical trophy item once art is drawn.
        ItemStack charm = new ItemStack(ModItems.MANA_CHARM.get());
        Map<Stat, Integer> stats = new EnumMap<>(Stat.class);
        stats.put(Stat.VITALITY, 10 + player.getRandom().nextInt(4));
        stats.put(Stat.STRENGTH, 8 + player.getRandom().nextInt(4));
        charm.set(ModDataComponents.ACCESSORY_DATA.get(),
                new AccessoryData(JobRarity.LEGENDARY, GateRank.S, stats, Optional.empty()));
        if (!player.addItem(charm)) player.drop(charm, false);

        ItemStack shard = new ItemStack(ModItems.AWAKENING_SHARD.get());
        if (!player.addItem(shard)) player.drop(shard, false);
    }

    private void updateBossBarPlayers(ServerLevel sLevel) {
        double rSq = (GiantRules.COLOSSUS_OPEN_ARENA_RADIUS + 24.0) * (GiantRules.COLOSSUS_OPEN_ARENA_RADIUS + 24.0);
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
    @Override public String debugLabel() { return "SkyridgeColossus"; }
}
