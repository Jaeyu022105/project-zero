package com.projectzero.mobs.duskborn;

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
 * Shadow/Hex bolt fired by {@link DuskArcherEntity} and {@link HexweaverEntity}.
 */
public class DuskBoltEntity extends ThrowableProjectile implements ParryableProjectile {
    private float damage = 7.0F;
    private boolean parryable = true;
    private double knockback = 0.2;
    private boolean applyCurse = false;
    private int ageTicks = 0;

    public DuskBoltEntity(EntityType<? extends DuskBoltEntity> type, Level level) {
        super(type, level);
    }

    public DuskBoltEntity(Level level, LivingEntity shooter, float damage, boolean parryable,
                          double knockback, boolean applyCurse) {
        super(ModEntities.DUSK_BOLT.get(), shooter, level);
        this.damage = Math.max(1.0F, damage);
        this.parryable = parryable;
        this.knockback = Math.max(0.0, knockback);
        this.applyCurse = applyCurse;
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
            this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
        } else if (++ageTicks > 100) {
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
        if (landed && target instanceof LivingEntity living) {
            if (applyCurse) {
                AilmentService.applyElementalAilment(DamageTag.HEX, living,
                        owner instanceof LivingEntity l ? l : null);
            }
            if (this.knockback > 0.0) {
                double rx = -this.getDeltaMovement().x;
                double rz = -this.getDeltaMovement().z;
                if (rx * rx + rz * rz > 1.0E-5) {
                    living.knockback(this.knockback, rx, rz);
                }
            }
        }
        puff();
        this.discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide()) {
            puff();
            this.discard();
        }
    }

    private void puff() {
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.sendParticles(ParticleTypes.WITCH, this.getX(), this.getY(), this.getZ(),
                    8, 0.2, 0.2, 0.2, 0.04);
            sLevel.playSound(null, this.blockPosition(), SoundEvents.ARROW_HIT,
                    SoundSource.HOSTILE, 0.7F, 0.7F);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", damage);
        tag.putBoolean("Parryable", parryable);
        tag.putDouble("Knockback", knockback);
        tag.putBoolean("ApplyCurse", applyCurse);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Damage")) damage = tag.getFloat("Damage");
        if (tag.contains("Parryable")) parryable = tag.getBoolean("Parryable");
        if (tag.contains("Knockback")) knockback = tag.getDouble("Knockback");
        if (tag.contains("ApplyCurse")) applyCurse = tag.getBoolean("ApplyCurse");
    }
}
