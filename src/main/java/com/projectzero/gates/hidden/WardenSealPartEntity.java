package com.projectzero.gates.hidden;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.entity.PartEntity;

/**
 * One of the three glowing breakable seals mounted on {@link HiddenWardenEntity}'s body
 * (DESIGN-DOCUMENT.md §9). Breaking all three seals passes the Hidden Dungeon trial.
 */
public class WardenSealPartEntity extends PartEntity<HiddenWardenEntity> {
    private static final EntityDimensions ACTIVE_SIZE = EntityDimensions.scalable(1.35F, 1.35F);
    private static final EntityDimensions BROKEN_SIZE = EntityDimensions.scalable(0.1F, 0.1F);

    public final int sealIndex;
    private boolean intact = true;

    public WardenSealPartEntity(HiddenWardenEntity parent, int sealIndex) {
        super(parent);
        this.sealIndex = sealIndex;
        this.refreshDimensions();
    }

    public boolean isIntact() {
        return intact;
    }

    public void setIntact(boolean intact) {
        if (this.intact != intact) {
            this.intact = intact;
            this.refreshDimensions();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean isPickable() {
        return intact;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!intact || this.isInvulnerableTo(source)) return false;
        return this.getParent().hurtSeal(sealIndex, source, amount);
    }

    @Override
    public boolean is(Entity other) {
        return this == other || this.getParent() == other;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return intact ? ACTIVE_SIZE : BROKEN_SIZE;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
