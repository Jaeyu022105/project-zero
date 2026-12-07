package com.projectzero.mobs.wyvern;

import com.projectzero.affinity.AilmentService;
import com.projectzero.affinity.DamageTag;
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
 * Fiery wyvern breath bolt (applies Burn, zero block damage).
 */
public class WyvernBoltEntity extends ThrowableProjectile implements ParryableProjectile {
    private float damage = 9.0F;
    private boolean parryable = true;
    private double knockback = 0.4;
    private int ageTicks = 0;

    public WyvernBoltEntity(EntityType<? extends WyvernBoltEntity> type, Level level) {
        super(type, level);
    }

    public WyvernBoltEntity(Level level, LivingEntity shooter, float damage, boolean parryable, double knockback) {
        super(ModEntities.WYVERN_BOLT.get(), shooter, level);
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
        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
        } else if (++ageTicks > 120) {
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
        if (owner instanceof YoungWyvernEntity wyvern && wyvern.isTamed()) {
            if (wyvern.isFriendlyTo(target)) return;
        }

        boolean landed = target.hurt(this.damageSources().thrown(this, owner), this.damage);
        if (landed && target instanceof LivingEntity living) {
            AilmentService.applyElementalAilment(DamageTag.SUN, living,
                    owner instanceof LivingEntity l ? l : null);
            if (this.knockback > 0.0) {
                double rx = -this.getDeltaMovement().x;
                double rz = -this.getDeltaMovement().z;
                if (rx * rx + rz * rz > 1.0E-5) {
                    living.knockback(this.knockback, rx, rz);
                }
            }
        }
        burst();
        this.discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide()) {
            burst();
            this.discard();
        }
    }

    private void burst() {
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(),
                    14, 0.35, 0.35, 0.35, 0.08);
            sLevel.playSound(null, this.blockPosition(), SoundEvents.FIRECHARGE_USE,
                    SoundSource.HOSTILE, 0.9F, 0.9F);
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
