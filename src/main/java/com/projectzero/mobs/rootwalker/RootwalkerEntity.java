package com.projectzero.mobs.rootwalker;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Rootwalker (C-B rank Plant): stands motionless disguised as a tree trunk until a player
 * cuts logs within 16 blocks, passes close at night, or strikes it. Fights slowly and hard
 * (slam, 1 s root snare, boulder throw) and returns to sleep after calm ticks out of combat
 * (DESIGN-DOCUMENT.md §22f).
 */
public class RootwalkerEntity extends Monster implements EnemyAttackMob {
    public static final String MOB_KEY = "rootwalker";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(RootwalkerEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(RootwalkerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(RootwalkerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_AWAKE =
            SynchedEntityData.defineId(RootwalkerEntity.class, EntityDataSerializers.BOOLEAN);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private int calmTicks = 0;

    public RootwalkerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 22;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, RootwalkerRules.ROOTWALKER_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, RootwalkerRules.ROOTWALKER_ATTACK)
                .add(Attributes.ARMOR, RootwalkerRules.ROOTWALKER_ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, RootwalkerRules.ROOTWALKER_KB_RESIST)
                .add(Attributes.MOVEMENT_SPEED, RootwalkerRules.ROOTWALKER_SPEED)
                .add(Attributes.STEP_HEIGHT, RootwalkerRules.ROOTWALKER_STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_AWAKE, false);
    }

    public boolean isAwake() {
        return this.entityData.get(DATA_AWAKE);
    }

    public void wake(@Nullable LivingEntity trigger) {
        if (!isAwake()) {
            this.entityData.set(DATA_AWAKE, true);
            if (this.level() instanceof ServerLevel sLevel) {
                sLevel.playSound(null, this.blockPosition(), SoundEvents.WOOD_BREAK,
                        SoundSource.HOSTILE, 1.3F, 0.55F);
                sLevel.playSound(null, this.blockPosition(), SoundEvents.ROOTED_DIRT_BREAK,
                        SoundSource.HOSTILE, 1.2F, 0.7F);
                sLevel.sendParticles(ParticleTypes.COMPOSTER,
                        this.getX(), this.getY() + 1.0, this.getZ(), 24, 0.65, 0.8, 0.65, 0.06);
            }
        }
        this.calmTicks = 0;
        if (trigger != null && !(trigger instanceof Player p && (p.isCreative() || p.isSpectator()))) {
            this.setTarget(trigger);
        }
    }

    private void goToSleep() {
        this.entityData.set(DATA_AWAKE, false);
        this.setTarget(null);
        this.attackController.reset();
        this.getNavigation().stop();
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.playSound(null, this.blockPosition(), SoundEvents.ROOTED_DIRT_PLACE,
                    SoundSource.HOSTILE, 1.0F, 0.65F);
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0, RootwalkerRules.ROOTWALKER_PREFERRED_RANGE, 22.0F));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public int getHeadRotSpeed() {
        return RootwalkerRules.ROOTWALKER_TURN_SPEED;
    }

    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1.5, 1.0, 1.5);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        if (!isAwake()) {
            this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
            this.getNavigation().stop();
            // Wake at night if a player passes close.
            if (this.tickCount % 10 == 0 && !this.level().isDay()) {
                Player near = this.level().getNearestPlayer(this, RootwalkerRules.NIGHT_PROXIMITY_WAKE_RADIUS);
                if (near != null && !near.isCreative() && !near.isSpectator()) {
                    wake(near);
                }
            }
            return;
        }

        attackController.tick();

        if (this.getTarget() == null || !this.getTarget().isAlive()) {
            if (++calmTicks >= RootwalkerRules.SLEEP_AFTER_CALM_TICKS) {
                goToSleep();
            }
        } else {
            calmTicks = 0;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !isAwake()) {
            wake(source.getEntity() instanceof LivingEntity l ? l : null);
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        return isAwake();
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if ("root_snare".equals(attack.id())) {
            // Root the player for 1 second (20 ticks).
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    RootwalkerRules.ROOT_SNARE_TICKS, 6));
            target.setDeltaMovement(0.0, Math.min(0.0, target.getDeltaMovement().y), 0.0);
            target.hurtMarked = true;
            if (this.level() instanceof ServerLevel sLevel) {
                sLevel.sendParticles(ParticleTypes.COMPOSTER,
                        target.getX(), target.getY() + 0.3, target.getZ(), 14, 0.35, 0.25, 0.35, 0.04);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Awake", isAwake());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Awake")) {
            this.entityData.set(DATA_AWAKE, tag.getBoolean("Awake"));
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
