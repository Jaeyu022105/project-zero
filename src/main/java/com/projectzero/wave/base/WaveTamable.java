package com.projectzero.wave.base;

import com.projectzero.wave.WaveActionState;
import com.projectzero.wave.WaveAnimated;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Base for owned creatures (summons and the Hearthkit pet) with the wave's animation contract. */
public abstract class WaveTamable extends TamableAnimal implements WaveAnimated {
    private static final EntityDataAccessor<Integer> DATA_ACTION =
            SynchedEntityData.defineId(WaveTamable.class, EntityDataSerializers.INT);

    protected final WaveActionState actions = new WaveActionState(this, DATA_ACTION);

    protected WaveTamable(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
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

    public int actionElapsed() {
        return actions.elapsed();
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
    public boolean doHurtTarget(Entity target) {
        actions.set(ACT_STRIKE, 8);
        return super.doHurtTarget(target);
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }
}
