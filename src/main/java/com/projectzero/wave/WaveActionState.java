package com.projectzero.wave;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;

/**
 * The synced action half of {@link WaveAnimated}, shared by every base class: the server sets an action for a
 * number of ticks and it falls back to {@link WaveAnimated#ACT_NONE}; the client notes the tick each new action
 * arrived so poses start from zero without syncing a timer.
 */
public final class WaveActionState {
    private final Entity owner;
    private final EntityDataAccessor<Integer> data;
    private int serverTicksLeft;
    private int clientStart;
    private int serverStart;

    public WaveActionState(Entity owner, EntityDataAccessor<Integer> data) {
        this.owner = owner;
        this.data = data;
    }

    public static void define(SynchedEntityData.Builder builder, EntityDataAccessor<Integer> data) {
        builder.define(data, WaveAnimated.ACT_NONE);
    }

    public int action() {
        return owner.getEntityData().get(data);
    }

    /** Server: play {@code action} for {@code ticks} (0 = until changed). */
    public void set(int action, int ticks) {
        owner.getEntityData().set(data, action);
        serverTicksLeft = ticks;
        serverStart = owner.tickCount;
    }

    /** Ticks since the action started, on either side. */
    public int elapsed() {
        return owner.tickCount - (owner.level().isClientSide ? clientStart : serverStart);
    }

    public float time(float partial) {
        return Math.max(0, owner.tickCount - clientStart) + partial;
    }

    public void serverTick() {
        if (serverTicksLeft > 0 && --serverTicksLeft == 0) owner.getEntityData().set(data, WaveAnimated.ACT_NONE);
    }

    /** Call from {@code onSyncedDataUpdated}. */
    public void onSynced(EntityDataAccessor<?> key) {
        if (key.equals(data)) clientStart = owner.tickCount;
    }
}
