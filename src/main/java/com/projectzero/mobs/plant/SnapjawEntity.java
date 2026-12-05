package com.projectzero.mobs.plant;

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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Snapjaw (D-rank Plant): disguised as a bush until a player passes close, then snaps open
 * with a crisp jaw sound and lunges to bite (DESIGN-DOCUMENT.md §22f).
 */
public class SnapjawEntity extends Monster implements EnemyAttackMob {
    public static final String MOB_KEY = "snapjaw";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(SnapjawEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(SnapjawEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(SnapjawEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_REVEALED =
            SynchedEntityData.defineId(SnapjawEntity.class, EntityDataSerializers.BOOLEAN);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private int calmTicks = 0;

    public SnapjawEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, PlantRules.SNAPJAW_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, PlantRules.SNAPJAW_ATTACK)
                .add(Attributes.MOVEMENT_SPEED, PlantRules.SNAPJAW_SPEED)
                .add(Attributes.FOLLOW_RANGE, 18.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.25);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_REVEALED, false);
    }

    public boolean isRevealed() {
        return this.entityData.get(DATA_REVEALED);
    }

    public void reveal(@org.jetbrains.annotations.Nullable LivingEntity trigger) {
        if (isRevealed()) return;
        this.entityData.set(DATA_REVEALED, true);
        this.calmTicks = 0;
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.playSound(null, this.blockPosition(), SoundEvents.EVOKER_FANGS_ATTACK,
                    SoundSource.HOSTILE, 1.0F, 1.15F);
            sLevel.playSound(null, this.blockPosition(), SoundEvents.GRASS_BREAK,
                    SoundSource.HOSTILE, 0.9F, 0.85F);
            sLevel.sendParticles(ParticleTypes.COMPOSTER,
                    this.getX(), this.getY() + 0.4, this.getZ(), 12, 0.35, 0.25, 0.35, 0.05);
        }
        if (trigger != null && !(trigger instanceof Player p && p.isCreative())) {
            this.setTarget(trigger);
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.1, 2.0, 30.0F));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        if (!isRevealed()) {
            this.setDeltaMovement(Vec3.ZERO.add(0.0, this.getDeltaMovement().y, 0.0));
            this.getNavigation().stop();
            Player near = this.level().getNearestPlayer(this, PlantRules.SNAPJAW_AMBUSH_RANGE);
            if (near != null && !near.isCreative() && !near.isSpectator()) {
                reveal(near);
            }
            return;
        }

        attackController.tick();

        if (this.getTarget() == null) {
            if (++calmTicks > 200) {
                this.entityData.set(DATA_REVEALED, false);
                calmTicks = 0;
            }
        } else {
            calmTicks = 0;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !isRevealed()) {
            reveal(source.getEntity() instanceof LivingEntity l ? l : null);
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        return isRevealed();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Revealed", isRevealed());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Revealed")) {
            this.entityData.set(DATA_REVEALED, tag.getBoolean("Revealed"));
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
