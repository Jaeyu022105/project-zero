package com.projectzero.mobs.goblin;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Base class for all Goblin pack-role monsters (DESIGN-DOCUMENT.md §22f).
 * Handles shared framework syncing, pack membership, war-totem buffing, and morale fleeing.
 */
public abstract class AbstractGoblinEntity extends Monster implements EnemyAttackMob {
    private static final String PACK_ID_KEY = "projectzero:goblin_pack_id";
    private static final String PACK_SIZE_KEY = "projectzero:goblin_pack_size";
    private static final String PACK_LEADER_KEY = "projectzero:goblin_pack_leader";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(AbstractGoblinEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(AbstractGoblinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(AbstractGoblinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_FLEEING =
            SynchedEntityData.defineId(AbstractGoblinEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_CHANNELING =
            SynchedEntityData.defineId(AbstractGoblinEntity.class, EntityDataSerializers.BOOLEAN);

    protected final EnemyAttackController attackController = new EnemyAttackController(this, this);
    protected int fleeTicks = 0;
    private boolean totemBuffActive = false;

    protected AbstractGoblinEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 6;
    }

    public abstract GoblinRole role();

    protected double preferredCombatDistance() {
        return 2.6;
    }

    protected float strafeSpeed() {
        return 0.45F;
    }

    protected static AttributeSupplier.Builder baseGoblinAttributes(double health, double attackDamage) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.ATTACK_DAMAGE, attackDamage)
                .add(Attributes.MOVEMENT_SPEED, GoblinRules.MOVEMENT_SPEED)
                .add(Attributes.FOLLOW_RANGE, GoblinRules.FOLLOW_RANGE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_FLEEING, false);
        builder.define(DATA_CHANNELING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(
                this, attackController, 1.05, preferredCombatDistance(), strafeSpeed()) {
            @Override
            public boolean canUse() {
                return !isFleeing() && !isChanneling() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !isFleeing() && !isChanneling() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.85));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public boolean isFleeing() {
        return this.level().isClientSide() ? this.entityData.get(DATA_FLEEING) : fleeTicks > 0;
    }

    public boolean isChanneling() {
        return this.entityData.get(DATA_CHANNELING);
    }

    protected void setChanneling(boolean channeling) {
        this.entityData.set(DATA_CHANNELING, channeling);
    }

    public void startFlee(int ticks) {
        this.fleeTicks = Math.max(this.fleeTicks, ticks);
        this.entityData.set(DATA_FLEEING, true);
    }

    public void setPackInfo(UUID packId, int initialSize, boolean leader) {
        CompoundTag data = this.getPersistentData();
        data.putUUID(PACK_ID_KEY, packId);
        data.putInt(PACK_SIZE_KEY, initialSize);
        data.putBoolean(PACK_LEADER_KEY, leader);
    }

    public @Nullable UUID packId() {
        CompoundTag data = this.getPersistentData();
        return data.hasUUID(PACK_ID_KEY) ? data.getUUID(PACK_ID_KEY) : null;
    }

    public int initialPackSize() {
        return Math.max(1, this.getPersistentData().getInt(PACK_SIZE_KEY));
    }

    public boolean isPackLeader() {
        return this.getPersistentData().getBoolean(PACK_LEADER_KEY);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) return;

        if (fleeTicks > 0) {
            fleeTicks--;
            if (fleeTicks <= 0) {
                this.entityData.set(DATA_FLEEING, false);
            }
        }

        if (this.tickCount % 10 == 0) {
            updateTotemBuff();
        }

        attackController.tick();
    }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        return fleeTicks <= 0 && !isChanneling();
    }

    @Override
    public void tickIdleBehaviour(@Nullable LivingEntity target) {
        if (fleeTicks > 0 && target != null && target.isAlive()) {
            Vec3 away = this.position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
            if (away.lengthSqr() < 1.0E-4) {
                away = new Vec3(1.0, 0.0, 0.0);
            }
            Vec3 dest = this.position().add(away.normalize().scale(8.0));
            if (this.tickCount % 5 == 0) {
                this.getNavigation().moveTo(dest.x, dest.y, dest.z, 1.25);
            }
        }
    }

    private void updateTotemBuff() {
        if (!(this.level() instanceof ServerLevel sLevel)) return;
        double r = GoblinRules.TOTEM_BUFF_RADIUS;
        List<GoblinWarTotemEntity> totems = sLevel.getEntitiesOfClass(
                GoblinWarTotemEntity.class,
                this.getBoundingBox().inflate(r),
                t -> t.isAlive() && t.distanceToSqr(this) <= r * r);
        boolean shouldBuff = !totems.isEmpty();

        AttributeInstance atk = this.getAttribute(Attributes.ATTACK_DAMAGE);
        AttributeInstance spd = this.getAttribute(Attributes.MOVEMENT_SPEED);

        if (shouldBuff) {
            if (atk != null && atk.getModifier(GoblinRules.TOTEM_ATK_MOD_ID) == null) {
                atk.addTransientModifier(new AttributeModifier(
                        GoblinRules.TOTEM_ATK_MOD_ID, GoblinRules.TOTEM_DAMAGE_BONUS,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
            if (spd != null && spd.getModifier(GoblinRules.TOTEM_SPD_MOD_ID) == null) {
                spd.addTransientModifier(new AttributeModifier(
                        GoblinRules.TOTEM_SPD_MOD_ID, GoblinRules.TOTEM_SPEED_BONUS,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
            if (!totemBuffActive) {
                // One-shot vanilla puff when the buff lands; no lingering aura overlay.
                sLevel.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + 0.9, this.getZ(),
                        5, 0.2, 0.2, 0.2, 0.06);
            }
            totemBuffActive = true;
        } else if (totemBuffActive) {
            if (atk != null) atk.removeModifier(GoblinRules.TOTEM_ATK_MOD_ID);
            if (spd != null) spd.removeModifier(GoblinRules.TOTEM_SPD_MOD_ID);
            totemBuffActive = false;
        }
    }

    public static final class GoblinPackGroupData implements net.minecraft.world.entity.SpawnGroupData {
        public final UUID packId = UUID.randomUUID();
        public int members = 0;
    }

    @Override
    public @Nullable net.minecraft.world.entity.SpawnGroupData finalizeSpawn(
            net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty,
            net.minecraft.world.entity.MobSpawnType spawnType,
            @Nullable net.minecraft.world.entity.SpawnGroupData groupData) {
        net.minecraft.world.entity.SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        if (spawnType == net.minecraft.world.entity.MobSpawnType.NATURAL) {
            GoblinPackGroupData packData = groupData instanceof GoblinPackGroupData existing
                    ? existing
                    : new GoblinPackGroupData();
            boolean leader = packData.members == 0 || role() == GoblinRole.TOTEM_BEARER;
            packData.members++;
            setPackInfo(packData.packId, Math.max(3, packData.members), leader);
            if (!com.projectzero.gates.MobScaling.isScaled(this)) {
                com.projectzero.gates.MobScaling.apply(this, com.projectzero.gates.GateRank.E,
                        com.projectzero.gates.GateRank.E.randomLevel(level.getRandom()));
            }
            return packData;
        }
        return result;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide()) {
            GoblinPack.onMemberDied(this);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("FleeTicks", fleeTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        fleeTicks = tag.getInt("FleeTicks");
        this.entityData.set(DATA_FLEEING, fleeTicks > 0);
    }

    // ---------------------------------------------------------------- EnemyAttackMob

    @Override
    public String enemyMobKey() {
        return role().id();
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
    public String debugLabel() {
        return role().id();
    }
}
