package com.projectzero.combat.enemy;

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
import net.minecraft.world.phys.HitResult;

/**
 * Small thrown stone fired by ranged enemy attacks (such as Goblin Slingers).
 * Gravity-affected, breaks on impact with no block damage, shield-blockable, and parryable
 * when its originating attack is marked {@code parryable}.
 */
public class SlingStoneEntity extends ThrowableProjectile implements ParryableProjectile {
    private float damage = 3.0F;
    private boolean parryable = true;
    private double knockback = 0.25;
    private int ageTicks = 0;

    public SlingStoneEntity(EntityType<? extends SlingStoneEntity> type, Level level) {
        super(type, level);
    }

    public SlingStoneEntity(Level level, LivingEntity shooter, float damage, boolean parryable, double knockback) {
        super(ModEntities.SLING_STONE.get(), shooter, level);
        this.damage = Math.max(0.5F, damage);
        this.parryable = parryable;
        this.knockback = Math.max(0.0, knockback);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        // No extra synced fields required for the placeholder stone.
    }

    @Override
    public boolean isParryable() {
        return parryable;
    }

    /** Damage this stone deals (read by Perfect Ward reflection). */
    public float damage() {
        return damage;
    }

    public double knockbackStrength() {
        return knockback;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && ++ageTicks > 120) {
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

        // Avoid friendly fire between packmates of the same family (non-player mobs owned by a mob).
        if (owner instanceof LivingEntity && !(target instanceof net.minecraft.world.entity.player.Player)
                && owner instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() != target) {
            this.discard();
            return;
        }

        boolean landed = target.hurt(this.damageSources().thrown(this, owner), this.damage);
        if (landed && target instanceof LivingEntity living && this.knockback > 0.0) {
            double rx = -this.getDeltaMovement().x;
            double rz = -this.getDeltaMovement().z;
            if (rx * rx + rz * rz > 1.0E-5) {
                living.knockback(this.knockback, rx, rz);
            }
        }
        shatterEffects();
        this.discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide()) {
            shatterEffects();
            this.discard();
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
    }

    private void shatterEffects() {
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 0.55F, 1.35F);
            sLevel.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY(), this.getZ(),
                    4, 0.08, 0.08, 0.08, 0.05);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", this.damage);
        tag.putBoolean("Parryable", this.parryable);
        tag.putDouble("Knockback", this.knockback);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Damage")) this.damage = tag.getFloat("Damage");
        if (tag.contains("Parryable")) this.parryable = tag.getBoolean("Parryable");
        if (tag.contains("Knockback")) this.knockback = tag.getDouble("Knockback");
    }
}
