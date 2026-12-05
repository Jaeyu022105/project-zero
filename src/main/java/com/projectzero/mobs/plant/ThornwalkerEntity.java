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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Thornwalker (C-rank Plant): a gnarled thornwood that stands rooted until a player approaches,
 * then pulls up its roots and stalks forward with heavy thorny swings (DESIGN-DOCUMENT.md §22f).
 */
public class ThornwalkerEntity extends Monster implements EnemyAttackMob {
    public static final String MOB_KEY = "thornwalker";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(ThornwalkerEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(ThornwalkerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(ThornwalkerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_UPROOTED =
            SynchedEntityData.defineId(ThornwalkerEntity.class, EntityDataSerializers.BOOLEAN);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private int calmTicks = 0;

    public ThornwalkerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 14;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, PlantRules.THORNWALKER_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, PlantRules.THORNWALKER_ATTACK)
                .add(Attributes.ARMOR, PlantRules.THORNWALKER_ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, PlantRules.THORNWALKER_KB_RESIST)
                .add(Attributes.MOVEMENT_SPEED, PlantRules.THORNWALKER_SPEED)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_UPROOTED, false);
    }

    public boolean isUprooted() {
        return this.entityData.get(DATA_UPROOTED);
    }

    public void uproot(@Nullable LivingEntity trigger) {
        if (isUprooted()) return;
        this.entityData.set(DATA_UPROOTED, true);
        this.calmTicks = 0;
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.playSound(null, this.blockPosition(), SoundEvents.WOOD_BREAK,
                    SoundSource.HOSTILE, 1.1F, 0.7F);
            sLevel.playSound(null, this.blockPosition(), SoundEvents.ROOTED_DIRT_BREAK,
                    SoundSource.HOSTILE, 1.0F, 0.85F);
            sLevel.sendParticles(ParticleTypes.COMPOSTER,
                    this.getX(), this.getY() + 0.5, this.getZ(), 18, 0.5, 0.4, 0.5, 0.06);
        }
        if (trigger != null && !(trigger instanceof Player p && p.isCreative())) {
            this.setTarget(trigger);
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, 2.8, 30.0F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        if (!isUprooted()) {
            this.setDeltaMovement(Vec3.ZERO.add(0.0, this.getDeltaMovement().y, 0.0));
            this.getNavigation().stop();
            Player near = this.level().getNearestPlayer(this, PlantRules.THORNWALKER_WAKE_RANGE);
            if (near != null && !near.isCreative() && !near.isSpectator()) {
                uproot(near);
            }
            return;
        }

        attackController.tick();

        if (this.getTarget() == null) {
            if (++calmTicks > 300) {
                this.entityData.set(DATA_UPROOTED, false);
                calmTicks = 0;
            }
        } else {
            calmTicks = 0;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !isUprooted()) {
            uproot(source.getEntity() instanceof LivingEntity l ? l : null);
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        return isUprooted();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Uprooted", isUprooted());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Uprooted")) {
            this.entityData.set(DATA_UPROOTED, tag.getBoolean("Uprooted"));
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
