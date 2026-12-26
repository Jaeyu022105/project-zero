package com.projectzero.sea.ship;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.entity.PartEntity;

/** A stretch of a long hull that can be clicked and hit; everything goes to the ship. */
public final class ShipPart extends PartEntity<ShipEntity> {
    final double along;
    private final EntityDimensions size;

    ShipPart(ShipEntity ship, double along, float width, float height) {
        super(ship);
        this.along = along;
        this.size = EntityDimensions.scalable(width, height);
        refreshDimensions();
    }

    @Override
    public boolean isPickable() { return !getParent().isRemoved(); }

    @Override
    public float getPickRadius() { return getParent().getPickRadius(); }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) { return getParent().interact(player, hand); }

    @Override
    public boolean hurt(DamageSource source, float amount) { return getParent().hurt(source, amount); }

    @Override
    public boolean is(Entity entity) { return this == entity || getParent() == entity; }

    @Override
    public EntityDimensions getDimensions(Pose pose) { return size; }

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
