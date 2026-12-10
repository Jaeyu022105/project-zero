package com.projectzero.mobs.ape;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.entity.PartEntity;

/**
 * Hitbox at the planted foot of Houzhan's lengthened staff during {@code tip_perch}
 * (DESIGN-DOCUMENT.md §22c, §22i). Hitting this base with a blunt weapon or heavy attack
 * shakes Houzhan off his perch into a stagger.
 */
public class HouzhanStaffPartEntity extends PartEntity<HouzhanEntity> {
    private static final EntityDimensions ACTIVE_SIZE = EntityDimensions.scalable(1.8F, 3.0F);
    private static final EntityDimensions INACTIVE_SIZE = EntityDimensions.scalable(0.1F, 0.1F);

    private boolean active = false;

    public HouzhanStaffPartEntity(HouzhanEntity parent) {
        super(parent);
        this.refreshDimensions();
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        if (this.active != active) {
            this.active = active;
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
        return active;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!active || this.isInvulnerableTo(source)) return false;
        return this.getParent().hurtFromStaffBase(source, amount);
    }

    @Override
    public boolean is(Entity other) {
        return this == other || this.getParent() == other;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return active ? ACTIVE_SIZE : INACTIVE_SIZE;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
