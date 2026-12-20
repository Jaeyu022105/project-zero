package com.projectzero.wave.base;

import com.projectzero.wave.WaveActionState;
import com.projectzero.wave.WaveAnimated;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Base for the wave's small passive flyers (Petal Wisps, Driftmotes, Postwings): they drift and hover, never
 * take fall damage, and scatter away from a player who runs at them.
 */
public abstract class WaveFlyer extends PathfinderMob implements WaveAnimated {
    private static final EntityDataAccessor<Integer> DATA_ACTION =
            SynchedEntityData.defineId(WaveFlyer.class, EntityDataSerializers.INT);

    protected final WaveActionState actions = new WaveActionState(this, DATA_ACTION);

    protected WaveFlyer(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
    }

    public static AttributeSupplier.Builder flyerAttributes(double health, double flySpeed) {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, health)
                .add(Attributes.FLYING_SPEED, flySpeed).add(Attributes.MOVEMENT_SPEED, flySpeed * 0.5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        WaveActionState.define(builder, DATA_ACTION);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (actions != null) actions.onSynced(key);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new ScatterGoal());
        addOwnGoals();
        this.goalSelector.addGoal(8, new WaterAvoidingRandomFlyingGoal(this, 0.8));
    }

    protected void addOwnGoals() {}

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide) {
            actions.serverTick();
            waveServerTick();
        }
    }

    protected void waveServerTick() {}

    public void playAction(int action, int ticks) {
        actions.set(action, ticks);
    }

    @Override
    public int waveAction() {
        return actions.action();
    }

    @Override
    public float waveActionTime(float partialTick) {
        return actions.time(partialTick);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean isFlapping() {
        return !onGround();
    }

    /** A running player within 6 blocks: dart away up and to the side. */
    private class ScatterGoal extends Goal {
        private @Nullable Player threat;
        private int ticks;

        ScatterGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (getRandom().nextInt(5) != 0) return false;
            threat = level().getNearestPlayer(WaveFlyer.this, 6.0);
            return threat != null && !threat.isSpectator() && (threat.isSprinting() || threat.swinging);
        }

        @Override
        public void start() {
            ticks = 30;
            actions.set(ACT_ALERT, 10);
            if (threat == null) return;
            Vec3 away = position().subtract(threat.position()).normalize();
            Vec3 to = position().add(away.x * 7 + getRandom().nextGaussian(), 3 + getRandom().nextInt(3), away.z * 7 + getRandom().nextGaussian());
            getMoveControl().setWantedPosition(to.x, to.y, to.z, 1.6);
        }

        @Override
        public boolean canContinueToUse() {
            return --ticks > 0;
        }
    }
}
