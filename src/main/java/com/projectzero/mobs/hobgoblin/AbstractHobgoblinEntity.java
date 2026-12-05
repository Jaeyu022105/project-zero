package com.projectzero.mobs.hobgoblin;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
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
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Base class for Hobgoblin squad-role monsters (DESIGN-DOCUMENT.md §22f).
 * Handles framework syncing, squad membership, Captain horn armor buff, and formation flags.
 */
public abstract class AbstractHobgoblinEntity extends Monster implements EnemyAttackMob {
    private static final String SQUAD_ID_KEY = "projectzero:hobgoblin_squad_id";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(AbstractHobgoblinEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(AbstractHobgoblinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(AbstractHobgoblinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SHIELD_RAISED =
            SynchedEntityData.defineId(AbstractHobgoblinEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HORN_CHANNELING =
            SynchedEntityData.defineId(AbstractHobgoblinEntity.class, EntityDataSerializers.BOOLEAN);

    protected final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private int hornBuffTicks = 0;
    protected boolean formationActive = false;
    protected @Nullable UUID formationCaptainId;

    protected AbstractHobgoblinEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 14;
    }

    public abstract HobgoblinRole role();

    protected double preferredCombatDistance() {
        return 2.6;
    }

    protected float strafeSpeed() {
        return 0.25F;
    }

    protected boolean shouldUseDefaultApproach() {
        return !formationActive;
    }

    protected static AttributeSupplier.Builder baseHobgoblinAttributes(
            double health, double attackDamage, double speed, double armor, double kbResist) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.ATTACK_DAMAGE, attackDamage)
                .add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.ARMOR, armor)
                .add(Attributes.KNOCKBACK_RESISTANCE, kbResist)
                .add(Attributes.FOLLOW_RANGE, HobgoblinRules.FOLLOW_RANGE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_SHIELD_RAISED, false);
        builder.define(DATA_HORN_CHANNELING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(
                this, attackController, 1.0, preferredCombatDistance(), strafeSpeed()) {
            @Override
            public boolean canUse() {
                return shouldUseDefaultApproach() && !isHornChanneling() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return shouldUseDefaultApproach() && !isHornChanneling() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.75));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public boolean isShieldRaised() {
        return this.entityData.get(DATA_SHIELD_RAISED);
    }

    protected void setShieldRaised(boolean raised) {
        this.entityData.set(DATA_SHIELD_RAISED, raised);
    }

    public boolean isHornChanneling() {
        return this.entityData.get(DATA_HORN_CHANNELING);
    }

    protected void setHornChanneling(boolean channeling) {
        this.entityData.set(DATA_HORN_CHANNELING, channeling);
    }

    public void setSquadId(UUID squadId) {
        this.getPersistentData().putUUID(SQUAD_ID_KEY, squadId);
    }

    public @Nullable UUID squadId() {
        CompoundTag data = this.getPersistentData();
        return data.hasUUID(SQUAD_ID_KEY) ? data.getUUID(SQUAD_ID_KEY) : null;
    }

    public void setFormationActive(boolean active, @Nullable UUID captainId) {
        this.formationActive = active;
        this.formationCaptainId = captainId;
    }

    public void clearFormation() {
        this.formationActive = false;
        this.formationCaptainId = null;
    }

    public @Nullable UUID formationCaptainId() {
        return formationCaptainId;
    }

    public void applyHornBuff(int ticks) {
        this.hornBuffTicks = Math.max(this.hornBuffTicks, ticks);
        AttributeInstance armor = this.getAttribute(Attributes.ARMOR);
        if (armor != null && armor.getModifier(HobgoblinRules.HORN_ARMOR_MOD_ID) == null) {
            armor.addTransientModifier(new AttributeModifier(
                    HobgoblinRules.HORN_ARMOR_MOD_ID, HobgoblinRules.HORN_ARMOR_BONUS,
                    AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) return;

        if (hornBuffTicks > 0) {
            hornBuffTicks--;
            if (hornBuffTicks <= 0) {
                AttributeInstance armor = this.getAttribute(Attributes.ARMOR);
                if (armor != null) {
                    armor.removeModifier(HobgoblinRules.HORN_ARMOR_MOD_ID);
                }
            }
        }

        attackController.tick();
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
