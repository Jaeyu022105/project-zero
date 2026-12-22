package com.projectzero.myth.projectile;

import com.projectzero.myth.MythEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Marblewidow's stone spit projectile: hits for moderate damage and leaves a slowing rubble patch (§33e). */
public class StoneSpitEntity extends ThrowableItemProjectile {
    public StoneSpitEntity(EntityType<? extends StoneSpitEntity> type, Level level) {
        super(type, level);
    }

    public StoneSpitEntity(Level level, LivingEntity owner) {
        super(MythEntities.STONE_SPIT.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        // TODO(claude-art): swap for dedicated marble rubble projectile model/item.
        return Items.COBBLESTONE;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        Entity owner = getOwner();
        if (!level().isClientSide) {
            target.hurt(damageSources().mobProjectile(this, owner instanceof LivingEntity le ? le : null), 7.0F);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel sl) {
            AreaEffectCloud cloud = new AreaEffectCloud(sl, getX(), getY(), getZ());
            if (getOwner() instanceof LivingEntity le) cloud.setOwner(le);
            cloud.setRadius(2.6F);
            cloud.setRadiusOnUse(-0.2F);
            cloud.setWaitTime(0);
            cloud.setDuration(100);
            cloud.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            cloud.setParticle(ParticleTypes.ASH);
            sl.addFreshEntity(cloud);
            sl.playSound(null, blockPosition(), SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 1.0F, 0.7F);
            sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.2, getZ(), 10, 0.6, 0.2, 0.6, 0.04);
            discard();
        }
    }
}
