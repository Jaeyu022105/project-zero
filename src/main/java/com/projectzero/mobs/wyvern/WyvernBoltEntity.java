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
import net.minecraft.world.phys.Vec3;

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
            trailParticles();
        } else if (++ageTicks > 120) {
            this.discard();
        }
    }

    /** The rider's stream never hits its own wyvern or whoever is riding it. */
    @Override
    protected boolean canHitEntity(Entity target) {
        Entity owner = this.getOwner();
        if (owner != null && (target == owner || target.getVehicle() == owner)) return false;
        return super.canHitEntity(target);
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

    /**
     * Client trail: a puff of flame at the mouth on launch, then licking flames, drifting smoke and the odd
     * falling ember along the path (the bolt itself is drawn by FlameBoltRenderer).
     */
    private void trailParticles() {
        Level lvl = this.level();
        Vec3 v = this.getDeltaMovement();
        double x = this.getX(), y = this.getY() + this.getBbHeight() * 0.5, z = this.getZ();
        if (this.tickCount == 1) {
            for (int i = 0; i < 10; i++) {
                lvl.addParticle(ParticleTypes.FLAME, x, y, z, v.x * 0.25 + rnd(0.08), v.y * 0.25 + rnd(0.08),
                        v.z * 0.25 + rnd(0.08));
            }
            lvl.addParticle(ParticleTypes.LARGE_SMOKE, x, y, z, v.x * 0.1, 0.02, v.z * 0.1);
        }
        for (int i = 0; i < 3; i++) {
            double t = i / 3.0;
            lvl.addParticle(ParticleTypes.FLAME, x - v.x * t + rnd(0.12), y - v.y * t + rnd(0.12), z - v.z * t + rnd(0.12),
                    rnd(0.015), rnd(0.015), rnd(0.015));
        }
        if (this.tickCount % 2 == 0) {
            lvl.addParticle(ParticleTypes.SMOKE, x - v.x * 0.8, y - v.y * 0.8, z - v.z * 0.8, rnd(0.01), 0.02, rnd(0.01));
        }
        if (this.random.nextInt(5) == 0) {
            lvl.addParticle(ParticleTypes.LAVA, x, y, z, 0, 0, 0);
        }
    }

    private double rnd(double spread) {
        return (this.random.nextDouble() - 0.5) * 2.0 * spread;
    }

    private void burst() {
        if (this.level() instanceof ServerLevel sLevel) {
            double y = this.getY() + this.getBbHeight() * 0.5;
            sLevel.sendParticles(ParticleTypes.FLAME, this.getX(), y, this.getZ(), 28, 0.45, 0.45, 0.45, 0.12);
            sLevel.sendParticles(ParticleTypes.LAVA, this.getX(), y, this.getZ(), 6, 0.3, 0.3, 0.3, 0.0);
            sLevel.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), y, this.getZ(), 8, 0.4, 0.3, 0.4, 0.03);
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
