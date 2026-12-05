package com.projectzero.mobs.plant;

import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Rift-vine (D-rank Plant): grows on corrupted ground near dungeon breaks and lashes nearby
 * players. Dies automatically when its dungeon break ends (DESIGN-DOCUMENT.md §22f).
 */
public class RiftVineEntity extends Monster implements EnemyAttackMob {
    public static final String MOB_KEY = "rift_vine";
    private static final String TAG_ANCHOR_X = "BreakAnchorX";
    private static final String TAG_ANCHOR_Y = "BreakAnchorY";
    private static final String TAG_ANCHOR_Z = "BreakAnchorZ";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(RiftVineEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(RiftVineEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(RiftVineEntity.class, EntityDataSerializers.INT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private @Nullable BlockPos breakAnchor;

    public RiftVineEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, PlantRules.RIFT_VINE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, PlantRules.RIFT_VINE_ATTACK)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 10.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
    }

    public void setBreakAnchor(@Nullable BlockPos anchor) {
        this.breakAnchor = anchor == null ? null : anchor.immutable();
    }

    public @Nullable BlockPos breakAnchor() {
        return breakAnchor;
    }

    /** Withers and kills all Rift-vines tied to a dungeon break when that break ends. */
    public static void killForBreak(ServerLevel level, BlockPos anchorPos) {
        AABB scan = new AABB(anchorPos).inflate(48.0);
        List<RiftVineEntity> vines = level.getEntitiesOfClass(RiftVineEntity.class, scan,
                v -> v.isAlive() && anchorPos.equals(v.breakAnchor()));
        for (RiftVineEntity vine : vines) {
            level.sendParticles(ParticleTypes.SMOKE,
                    vine.getX(), vine.getY() + 0.9, vine.getZ(), 12, 0.25, 0.5, 0.25, 0.03);
            vine.kill();
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        Vec3 dm = this.getDeltaMovement();
        this.setDeltaMovement(0.0, dm.y, 0.0);
        LivingEntity target = this.getTarget();
        if (target != null && target.isAlive()) {
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
        attackController.tick();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (breakAnchor != null) {
            tag.putInt(TAG_ANCHOR_X, breakAnchor.getX());
            tag.putInt(TAG_ANCHOR_Y, breakAnchor.getY());
            tag.putInt(TAG_ANCHOR_Z, breakAnchor.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(TAG_ANCHOR_X)) {
            this.breakAnchor = new BlockPos(tag.getInt(TAG_ANCHOR_X), tag.getInt(TAG_ANCHOR_Y), tag.getInt(TAG_ANCHOR_Z));
        }
    }

    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public String syncedAttackId() { return this.entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String attackId) { this.entityData.set(DATA_ATTACK_ID, attackId); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(this.entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase phase) { this.entityData.set(DATA_ATTACK_PHASE, phase.ordinal()); }
    @Override public int syncedPhaseTick() { return this.entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int tick) { this.entityData.set(DATA_PHASE_TICK, tick); }
}
