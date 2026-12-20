package com.projectzero.mobs.beast;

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
 * The Loom Matron's thrown web net: a light hit that snares (heavy Slowness) on contact. Parryable.
 */
public class WebSnareEntity extends ThrowableItemProjectile implements ParryableProjectile {
    private float damage = 2.0F;
    private boolean parryable = true;
    private int ageTicks;

    public WebSnareEntity(EntityType<? extends WebSnareEntity> type, Level level) {
        super(type, level);
    }

    public WebSnareEntity(Level level, LivingEntity shooter, float damage, boolean parryable) {
        super(ModEntities.WEB_SNARE.get(), shooter, level);
        this.damage = Math.max(0.5F, damage);
        this.parryable = parryable;
    }

    @Override
    protected Item getDefaultItem() {
        return Items.COBWEB;
    }

    @Override
    public boolean isParryable() {
        return parryable;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.WHITE_ASH, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
        } else if (++ageTicks > 100) {
            this.discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (this.level().isClientSide) return;
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        if (target == owner || target instanceof SilkfangBroodEntity) return;
        if (target.hurt(this.damageSources().thrown(this, owner), damage) && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    BeastRules.SNARE_SLOW_TICKS, BeastRules.SNARE_SLOW_AMPLIFIER));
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
            sLevel.sendParticles(ParticleTypes.WHITE_ASH, this.getX(), this.getY(), this.getZ(), 16, 0.4, 0.4, 0.4, 0.02);
            sLevel.playSound(null, this.blockPosition(), SoundEvents.WOOL_BREAK, SoundSource.HOSTILE, 0.8F, 1.3F);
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
