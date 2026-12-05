package com.projectzero.mobs.rootwalker;

import com.projectzero.combat.ParryableProjectile;
import com.projectzero.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Heavy thrown boulder fired by {@link RootwalkerEntity} and {@link OldMossbackEntity}
 * (zero block damage, heavy knockback).
 */
public class RootBoulderEntity extends ThrowableProjectile implements ParryableProjectile {
    private float damage = 8.0F;
    private boolean parryable = false;
    private double knockback = 0.9;
    private int ageTicks = 0;

    public RootBoulderEntity(EntityType<? extends RootBoulderEntity> type, Level level) {
        super(type, level);
    }

    public RootBoulderEntity(Level level, LivingEntity shooter, float damage, boolean parryable, double knockback) {
        super(ModEntities.ROOT_BOULDER.get(), shooter, level);
        this.damage = Math.max(1.0F, damage);
        this.parryable = parryable;
        this.knockback = Math.max(0.0, knockback);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public boolean isParryable() {
        return parryable;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && ++ageTicks > 140) {
            this.discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (this.level().isClientSide()) return;
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        if (target == owner) return;

        boolean landed = target.hurt(this.damageSources().thrown(this, owner), this.damage);
        if (landed && target instanceof LivingEntity living && this.knockback > 0.0) {
            double rx = -this.getDeltaMovement().x;
            double rz = -this.getDeltaMovement().z;
            if (rx * rx + rz * rz > 1.0E-5) {
                living.knockback(this.knockback, rx, rz);
            }
        }
        shatter();
        this.discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide()) {
            shatter();
            this.discard();
        }
    }

    private void shatter() {
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.playSound(null, this.blockPosition(), SoundEvents.STONE_BREAK,
                    SoundSource.HOSTILE, 1.15F, 0.75F);
            sLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    this.getX(), this.getY(), this.getZ(), 10, 0.35, 0.35, 0.35, 0.04);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", damage);
        tag.putBoolean("Parryable", parryable);
        tag.putDouble("Knockback", knockback);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Damage")) damage = tag.getFloat("Damage");
        if (tag.contains("Parryable")) parryable = tag.getBoolean("Parryable");
        if (tag.contains("Knockback")) knockback = tag.getDouble("Knockback");
    }
}
