package com.projectzero.mobs.duskborn;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FleeSunGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

/**
 * Base class for Duskborn shadow spirits (DESIGN-DOCUMENT.md §22f).
 * Duskborn avoid bright light: they flee direct sun and recoil (brief Weakness + smoke)
 * whenever standing in light level >= {@link DuskbornRules#BRIGHT_LIGHT_THRESHOLD}.
 */
public abstract class AbstractDuskbornEntity extends Monster implements EnemyAttackMob {
    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(AbstractDuskbornEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(AbstractDuskbornEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(AbstractDuskbornEntity.class, EntityDataSerializers.INT);

    protected final EnemyAttackController attackController = new EnemyAttackController(this, this);

    protected AbstractDuskbornEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 22;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
    }

    protected double preferredApproachRange() {
        return 2.6;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FleeSunGoal(this, 1.15));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.05, preferredApproachRange(), 30.0F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.85));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, AbstractDuskbornEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        attackController.tick();

        // Bright light aversion: weaken & hiss smoke in bright light (>= 12).
        if (this.tickCount % 20 == 0 && this.level() instanceof ServerLevel sLevel) {
            BlockPos pos = this.blockPosition();
            int blockLight = sLevel.getBrightness(LightLayer.BLOCK, pos);
            int skyLight = sLevel.isDay() ? sLevel.getBrightness(LightLayer.SKY, pos) : 0;
            if (Math.max(blockLight, skyLight) >= DuskbornRules.BRIGHT_LIGHT_THRESHOLD) {
                this.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 0, false, false));
                sLevel.sendParticles(ParticleTypes.SMOKE,
                        this.getX(), this.getY() + 1.0, this.getZ(), 5, 0.3, 0.5, 0.3, 0.02);
            }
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
