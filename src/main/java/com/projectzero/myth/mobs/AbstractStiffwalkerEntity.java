package com.projectzero.myth.mobs;

import com.projectzero.myth.MythEvents;
import com.projectzero.myth.MythRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Base for the Stiffwalker family (D Stiffwalker, C Gravewrapped, B Talisman-Torn — DESIGN-DOCUMENT.md §33e).
 * Hops instead of walking, detects players by breath (sneaking + still for 1 s makes you invisible),
 * and freezes for 10 s when hit with a Binding Talisman (until damaged).
 *
 * <p>Parts for Claude's model: {@code body, head, arm_l, arm_r, leg_l, leg_r, talisman_strip, wraps}.
 * Synced state: {@code frozen} (boolean), action byte from {@link WaveHostile}.
 * TODO(claude-sound): replace vanilla husk/zombie sounds with dry papery hop and rasp sounds.
 */
public abstract class AbstractStiffwalkerEntity extends WaveHostile {
    private static final EntityDataAccessor<Boolean> DATA_FROZEN =
            SynchedEntityData.defineId(AbstractStiffwalkerEntity.class, EntityDataSerializers.BOOLEAN);

    private int frozenTicks = 0;
    private int hopCooldown = 0;
    private @Nullable Vec3 lastBreathPos = null;

    protected AbstractStiffwalkerEntity(EntityType<? extends Monster> type, Level level, int xp) {
        super(type, level, "stiffwalker", xp);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FROZEN, false);
    }

    /** Model form: 2 lights the Binding Talisman seal on the forehead (f2_seal) while frozen. */
    @Override
    public int waveForm() {
        return isFrozen() ? 2 : 1;
    }

    public boolean isFrozen() {
        return entityData.get(DATA_FROZEN);
    }

    public void freezeFromTalisman(int ticks) {
        frozenTicks = ticks;
        entityData.set(DATA_FROZEN, true);
        getNavigation().stop();
        attackController.reset();
        setDeltaMovement(Vec3.ZERO);
    }

    public void breakFreeze() {
        if (frozenTicks > 0 || isFrozen()) {
            frozenTicks = 0;
            entityData.set(DATA_FROZEN, false);
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.FloatGoal(this));
        this.goalSelector.addGoal(2, new com.projectzero.combat.enemy.EnemyApproachGoal(this, attackController, 1.0, 2.0, 0.4F) {
            @Override public boolean canUse() { return !isFrozen() && super.canUse(); }
            @Override public boolean canContinueToUse() { return !isFrozen() && super.canContinueToUse(); }
        });
        this.goalSelector.addGoal(5, new SearchLastBreathGoal());
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F) {
            @Override public boolean canUse() { return !isFrozen() && super.canUse(); }
        });
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this) {
            @Override public boolean canUse() { return !isFrozen() && super.canUse(); }
        });
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::canSenseBreath));
    }

    private boolean canSenseBreath(LivingEntity target) {
        if (isFrozen()) return false;
        if (target instanceof Player p && MythEvents.isHoldingBreath(p)) return false;
        return true;
    }

    @Override
    protected boolean canFightNow() {
        return !isFrozen();
    }

    @Override
    protected boolean canWanderNow() {
        return !isFrozen();
    }

    @Override
    protected void waveServerTick() {
        if (isFrozen()) {
            frozenTicks--;
            getNavigation().stop();
            setDeltaMovement(0.0, Math.min(0.0, getDeltaMovement().y), 0.0);
            if (frozenTicks <= 0) {
                entityData.set(DATA_FROZEN, false);
            }
            return;
        }

        // Lose targets who begin holding their breath, remembering where they stood.
        LivingEntity target = getTarget();
        if (target instanceof Player p) {
            if (MythEvents.isHoldingBreath(p)) {
                lastBreathPos = p.position();
                setTarget(null);
                target = null;
            } else {
                lastBreathPos = p.position();
            }
        }

        // Hopping locomotion (1-block vertical arcs when moving toward a target or last heard breath).
        if (hopCooldown > 0) hopCooldown--;
        Vec3 moveTarget = target != null ? target.position() : lastBreathPos;
        if (onGround() && hopCooldown <= 0 && moveTarget != null) {
            Vec3 delta = moveTarget.subtract(position());
            double hDist = Math.hypot(delta.x, delta.z);
            if (hDist > 1.2) {
                hopCooldown = MythRules.STIFFWALKER_HOP_INTERVAL;
                double step = Math.min(0.42, 0.25 + hDist * 0.02);
                setDeltaMovement((delta.x / hDist) * step, 0.44, (delta.z / hDist) * step);
                hasImpulse = true;
                playSound(SoundEvents.HUSK_STEP, 0.7F, 0.85F);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("FrozenTicks", frozenTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        frozenTicks = tag.getInt("FrozenTicks");
        entityData.set(DATA_FROZEN, frozenTicks > 0);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.HUSK_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.HUSK_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.HUSK_DEATH;
    }

    private final class SearchLastBreathGoal extends Goal {
        private int timer;

        SearchLastBreathGoal() {
            setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !isFrozen() && getTarget() == null && lastBreathPos != null;
        }

        @Override
        public void start() {
            timer = 100;
        }

        @Override
        public boolean canContinueToUse() {
            return !isFrozen() && getTarget() == null && lastBreathPos != null && --timer > 0;
        }

        @Override
        public void tick() {
            if (lastBreathPos == null) return;
            getLookControl().setLookAt(lastBreathPos.x, lastBreathPos.y + 1.0, lastBreathPos.z);
            if (blockPosition().distToCenterSqr(lastBreathPos) < 4.0) {
                lastBreathPos = null;
            }
        }
    }
}
