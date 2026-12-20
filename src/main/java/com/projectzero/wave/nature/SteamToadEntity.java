package com.projectzero.wave.nature;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Steam Toad (nature, hot springs, swamps and badlands' water): a squat toad that puffs out its throat and lets
 * off a cloud of steam now and then. A Rift-touched toad's steam scalds whoever stands in it.
 */
public class SteamToadEntity extends NatureAnimal {
    private int puffCd = 200;

    public SteamToadEntity(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return animalAttributes(10, 0.2, 2);
    }

    @Override
    protected Ingredient food() {
        return Ingredient.of(Items.SLIME_BALL, Items.SPIDER_EYE);
    }

    @Override
    protected void waveServerTick() {
        if (--puffCd > 0) return;
        puffCd = isRifted() ? 80 + random.nextInt(60) : 300 + random.nextInt(400);
        playAction(ACT_SPECIAL, 24);
        playSound(SoundEvents.FIRE_EXTINGUISH, 0.5F, 1.4F);
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.5, getZ(), 14, 0.5, 0.3, 0.5, 0.02);
        }
        if (isRifted()) {
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(blockPosition()).inflate(2.5),
                    e -> e instanceof Player || e.getType() != getType())) {
                if (e != this) e.hurt(damageSources().hotFloor(), 3.0F);
            }
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.FROG_AMBIENT;
    }

    @Override
    public float getVoicePitch() {
        return 0.7F;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.FROG_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.FROG_DEATH;
    }
}
