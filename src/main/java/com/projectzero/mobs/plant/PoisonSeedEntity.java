package com.projectzero.mobs.plant;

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
 * Blight poison seed projectile fired by {@link SpitbloomEntity} (DESIGN-DOCUMENT.md §22f).
 */
public class PoisonSeedEntity extends ThrowableProjectile implements ParryableProjectile {
    private float damage = 4.0F;
    private boolean parryable = true;
    private double knockback = 0.15;
    private int ageTicks = 0;

    public PoisonSeedEntity(EntityType<? extends PoisonSeedEntity> type, Level level) {
        super(type, level);
    }

    public PoisonSeedEntity(Level level, LivingEntity shooter, float damage, boolean parryable, double knockback) {
        super(ModEntities.POISON_SEED.get(), shooter, level);
        this.damage = Math.max(0.5F, damage);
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
            this.level().addParticle(ParticleTypes.SPORE_BLOSSOM_AIR,
                    this.getX(), this.getY(), this.getZ(), 0.0, 0.0, 0.0);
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

        boolean landed = target.hurt(this.damageSources().thrown(this, owner), this.damage);
        if (landed && target instanceof LivingEntity living) {
            AilmentService.applyElementalAilment(DamageTag.BLIGHT, living,
                    owner instanceof LivingEntity l ? l : null);
            if (owner instanceof com.projectzero.mobs.drake.ReedmireWyvernEntity) {
                living.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,
                        com.projectzero.mobs.drake.WyrmRules.REEDMIRE_VENOM_SLOW_TICKS, 0));
            }
            if (this.knockback > 0.0) {
                double rx = -this.getDeltaMovement().x;
                double rz = -this.getDeltaMovement().z;
                if (rx * rx + rz * rz > 1.0E-5) {
                    living.knockback(this.knockback, rx, rz);
                }
            }
        }
        burstEffects();
        this.discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide()) {
            burstEffects();
            this.discard();
        }
    }

    private void burstEffects() {
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.sendParticles(ParticleTypes.SNEEZE, this.getX(), this.getY(), this.getZ(),
                    8, 0.2, 0.2, 0.2, 0.04);
            sLevel.playSound(null, this.blockPosition(), SoundEvents.SLIME_SQUISH_SMALL,
                    SoundSource.HOSTILE, 0.7F, 1.3F);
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
