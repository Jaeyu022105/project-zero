package com.projectzero.mobs.drake;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.entity.PartEntity;

/**
 * One trailing body link of {@link StormthreadSerpentEntity} (DESIGN-DOCUMENT.md §26d), sized
 * {@link WyrmRules#SERPENT_SEGMENT_SIZE} times its girth ({@link WyrmRules#serpentTaper}).
 *
 * <p>The links follow the head along a smooth trailing path (about 25 blocks at size 1).
 * Hits on any segment deal {@code 1.0x} damage to the serpent's shared health pool; direct hits on
 * the head deal {@code 1.5x}.
 */
public class SerpentSegmentEntity extends PartEntity<StormthreadSerpentEntity> {
    public final int segmentIndex;
    private final EntityDimensions size;

    public SerpentSegmentEntity(StormthreadSerpentEntity parent, int segmentIndex) {
        super(parent);
        this.segmentIndex = segmentIndex;
        this.size = EntityDimensions.scalable(WyrmRules.SERPENT_SEGMENT_SIZE * WyrmRules.serpentTaper(segmentIndex),
                WyrmRules.SERPENT_SEGMENT_SIZE * WyrmRules.serpentTaper(segmentIndex));
        this.refreshDimensions();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isInvulnerableTo(source)) return false;
        return this.getParent().hurtFromSegment(this, source, amount);
    }

    @Override
    public boolean is(Entity other) {
        return this == other || this.getParent() == other;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return this.size.scale(this.getParent().getScale());
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
