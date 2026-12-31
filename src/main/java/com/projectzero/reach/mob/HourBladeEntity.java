package com.projectzero.reach.mob;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * One of the twelve swords on its way down from the Veilkeeper's clock: it hangs point down over the spot, drops, and stands in
 * the floor for a while. Only the look; the mark under it does the harm.
 */
public class HourBladeEntity extends Entity {
    private static final EntityDataAccessor<Integer> HANG = SynchedEntityData.defineId(HourBladeEntity.class, EntityDataSerializers.INT);
    public static final int DROP = 5;
    public static final double HEIGHT = 17;
    private int stay = 40;

    public HourBladeEntity(EntityType<? extends HourBladeEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    /** @param hang ticks until it stands in the floor */
    HourBladeEntity set(int hang, int stay) {
        entityData.set(HANG, hang);
        this.stay = stay;
        return this;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(HANG, 20); }

    /** Height of its point above the floor. */
    public double lift(float partial) {
        double left = entityData.get(HANG) - tickCount - partial;
        if (left <= 0) return -0.9;
        if (left < DROP) return HEIGHT * left / DROP - 0.9;
        return HEIGHT + Math.min(6, (left - DROP) * 0.12);
    }

    /** 0 to 1 while it appears. */
    public float shown(float partial) { return Math.min(1F, (tickCount + partial) / 5F); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        if (tickCount == entityData.get(HANG)) level().playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_HIT_GROUND, SoundSource.HOSTILE, 1.6F, 0.5F);
        if (tickCount > entityData.get(HANG) + stay) discard();
    }

    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 120 * 120; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(3, 26, 3); }
}
