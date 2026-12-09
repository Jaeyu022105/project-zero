package com.projectzero.mobs.orc;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/**
 * Shared base for Project Zero orc mobs: framework attack controller, {@link CampPostBlock}
 * war-camp home hook, and bone-shield particle indicator (DESIGN-DOCUMENT.md §22f).
 */
public abstract class AbstractOrcEntity extends Monster implements EnemyAttackMob {
    public static final String TAG_BONE_SHIELD_HITS = "pz_bone_shield_hits";
    private static final String TAG_HOME_X = "CampHomeX";
    private static final String TAG_HOME_Y = "CampHomeY";
    private static final String TAG_HOME_Z = "CampHomeZ";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(AbstractOrcEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(AbstractOrcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(AbstractOrcEntity.class, EntityDataSerializers.INT);

    protected final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private @Nullable BlockPos campHome;

    protected AbstractOrcEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 14;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
    }

    public @Nullable BlockPos campHome() {
        return campHome;
    }

    public void setCampHome(@Nullable BlockPos pos) {
        this.campHome = pos == null ? null : pos.immutable();
    }

    /** Scans nearby blocks for a {@link CampPostBlock} and binds it as this orc's war-camp anchor. */
    public void bindNearestCampPost() {
        BlockPos origin = this.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-8, -3, -8), origin.offset(8, 3, 8))) {
            if (this.level().getBlockState(p).is(ModBlocks.CAMP_POST.get())) {
                setCampHome(p);
                return;
            }
        }
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData spawnData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, spawnData);
        if (campHome == null) {
            bindNearestCampPost();
        }
        return data;
    }

    protected double preferredApproachRange() {
        return OrcRules.ORC_PREFERRED_RANGE;
    }

    @Override
    public int getHeadRotSpeed() {
        return OrcRules.ORC_TURN_SPEED;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.05, preferredApproachRange(), 30.0F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, AbstractOrcEntity.class, WargEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        attackController.tick();

        // Gentle return toward war camp post when out of combat.
        if (campHome != null && this.getTarget() == null && this.tickCount % 40 == 0) {
            double distSq = this.blockPosition().distSqr(campHome);
            if (distSq > OrcRules.CAMP_LEASH_RADIUS * OrcRules.CAMP_LEASH_RADIUS) {
                this.getNavigation().moveTo(campHome.getX() + 0.5, campHome.getY(), campHome.getZ() + 0.5, 1.0);
            }
        }

        // Visual bone-shield aura particles while shielded.
        if (this.tickCount % 10 == 0 && getBoneShieldHits(this) > 0 && this.level() instanceof ServerLevel sLevel) {
            sLevel.sendParticles(ParticleTypes.ASH,
                    this.getX(), this.getY() + this.getBbHeight() * 0.55, this.getZ(),
                    4, 0.45, 0.35, 0.45, 0.01);
        }
    }

    public static int getBoneShieldHits(LivingEntity entity) {
        return entity.getPersistentData().getInt(TAG_BONE_SHIELD_HITS);
    }

    public static void applyBoneShield(LivingEntity entity, int hits) {
        entity.getPersistentData().putInt(TAG_BONE_SHIELD_HITS, Math.max(0, hits));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (campHome != null) {
            tag.putInt(TAG_HOME_X, campHome.getX());
            tag.putInt(TAG_HOME_Y, campHome.getY());
            tag.putInt(TAG_HOME_Z, campHome.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(TAG_HOME_X)) {
            this.campHome = new BlockPos(tag.getInt(TAG_HOME_X), tag.getInt(TAG_HOME_Y), tag.getInt(TAG_HOME_Z));
        }
    }

    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String attackId) { this.entityData.set(DATA_ATTACK_ID, attackId); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase phase) { this.entityData.set(DATA_ATTACK_PHASE, phase.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int tick) { this.entityData.set(DATA_PHASE_TICK, tick); }
}
