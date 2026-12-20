package com.projectzero.wave.life;

import com.projectzero.wave.base.WaveAnimal;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Downhen (lifestyle): a round, fluffy farm fowl. Lays an egg every few minutes, puffs up its down when startled,
 * and flutters down slowly instead of falling.
 */
public class DownhenEntity extends WaveAnimal {
    private int eggTime;

    public DownhenEntity(EntityType<? extends Animal> type, Level level) {
        super(type, level);
        eggTime = random.nextInt(6000) + 6000;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return animalAttributes(6, 0.25, 1);
    }

    @Override
    protected Ingredient food() {
        return Ingredient.of(Items.WHEAT_SEEDS, Items.BEETROOT_SEEDS, Items.MELON_SEEDS, Items.PUMPKIN_SEEDS, Items.TORCHFLOWER_SEEDS);
    }

    @Override
    protected void waveServerTick() {
        if (!isBaby() && isAlive() && --eggTime <= 0) {
            playSound(SoundEvents.CHICKEN_EGG, 1.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 0.9F);
            spawnAtLocation(Items.EGG);
            if (random.nextInt(3) == 0) spawnAtLocation(Items.FEATHER);
            gameEvent(net.minecraft.world.level.gameevent.GameEvent.ENTITY_PLACE);
            eggTime = random.nextInt(6000) + 6000;
        }
        Vec3 v = getDeltaMovement();
        if (!onGround() && v.y < -0.08) setDeltaMovement(v.x, -0.08, v.z);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.CHICKEN_AMBIENT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.CHICKEN_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.CHICKEN_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.8F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("EggLayTime", eggTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("EggLayTime")) eggTime = tag.getInt("EggLayTime");
    }
}
