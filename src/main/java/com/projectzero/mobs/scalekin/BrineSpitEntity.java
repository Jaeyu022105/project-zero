package com.projectzero.mobs.scalekin;

import com.projectzero.combat.ParryableProjectile;
import com.projectzero.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/**
 * The Scalekin Spitter's glob of stinging brine: light damage plus a short Slowness and Weakness. Parryable.
 */
public class BrineSpitEntity extends ThrowableItemProjectile implements ParryableProjectile {
    private float damage = 3.0F;
    private boolean parryable = true;
    private int ageTicks;

    public BrineSpitEntity(EntityType<? extends BrineSpitEntity> type, Level level) {
        super(type, level);
    }

    public BrineSpitEntity(Level level, LivingEntity shooter, float damage, boolean parryable) {
        super(ModEntities.BRINE_SPIT.get(), shooter, level);
        this.damage = Math.max(0.5F, damage);
        this.parryable = parryable;
    }

    @Override
    protected Item getDefaultItem() {
        return Items.SLIME_BALL;
    }

    @Override
    public boolean isParryable() {
        return parryable;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.FALLING_WATER, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
        } else if (++ageTicks > 80) {
            this.discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (this.level().isClientSide) return;
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        if (target == owner || target instanceof ScalekinSpitterEntity || target instanceof ScalekinWarriorEntity
                || target instanceof ScalekinBroodPriestEntity) return;
        if (target.hurt(this.damageSources().thrown(this, owner), damage) && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ScalekinRules.SPIT_STING_TICKS, 0));
            living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ScalekinRules.SPIT_STING_TICKS, 0));
        }
        burst();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide) burst();
    }

    private void burst() {
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY(), this.getZ(), 14, 0.3, 0.3, 0.3, 0.05);
            sLevel.playSound(null, this.blockPosition(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.HOSTILE, 0.8F, 0.8F);
        }
        this.discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", damage);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damage = tag.getFloat("Damage");
    }
}
