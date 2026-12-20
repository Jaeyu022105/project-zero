package com.projectzero.wave.nature;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Stiltwader (nature, rivers and swamps): a tall wading bird on stilt legs. When one startles, the whole flock
 * near it lifts off together with a few heavy wingbeats and glides down further away.
 */
public class StiltwaderEntity extends NatureAnimal {
    private int lift;

    public StiltwaderEntity(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return animalAttributes(10, 0.24, 2);
    }

    @Override
    protected Ingredient food() {
        return Ingredient.of(Items.COD, Items.SALMON, Items.TROPICAL_FISH);
    }

    @Override
    public void playAction(int action, int ticks) {
        super.playAction(action, ticks);
        if (action == ACT_ALERT && !isRifted() && lift <= 0 && !level().isClientSide) takeOff(true);
    }

    private void takeOff(boolean callFlock) {
        lift = 26;
        playSound(SoundEvents.PHANTOM_FLAP, 0.9F, 1.4F);
        if (callFlock) {
            for (StiltwaderEntity s : level().getEntitiesOfClass(StiltwaderEntity.class, getBoundingBox().inflate(10))) {
                if (s != this && s.lift <= 0 && !s.isRifted()) s.takeOff(false);
            }
        }
    }

    @Override
    protected void waveServerTick() {
        Vec3 v = getDeltaMovement();
        if (lift > 0) {
            lift--;
            Vec3 look = Vec3.directionFromRotation(0, getYRot());
            setDeltaMovement(look.x * 0.35, lift > 12 ? 0.32 : Math.max(v.y, -0.05), look.z * 0.35);
            hasImpulse = true;
        } else if (!onGround() && v.y < -0.1) {
            setDeltaMovement(v.x, -0.1, v.z);
        }
    }

    @Override
    public boolean isFlapping() {
        return lift > 0;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.PARROT_AMBIENT;
    }

    @Override
    public float getVoicePitch() {
        return 0.6F;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PARROT_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.PARROT_DEATH;
    }
}
