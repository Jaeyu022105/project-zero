package com.projectzero.wave.nature;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

/**
 * Bracken Doe (nature, forests): a fern-backed deer. Very shy: freezes, flicks its ears, then bounds off. Near
 * corruption it turns Rift-touched: cracked with violet light, and it charges instead of fleeing.
 */
public class BrackenDoeEntity extends NatureAnimal {
    public BrackenDoeEntity(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return animalAttributes(14, 0.27, 3);
    }

    @Override
    protected Ingredient food() {
        return Ingredient.of(Items.SWEET_BERRIES, Items.APPLE);
    }

    @Override
    protected double walkSpeed() {
        return 0.9;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return isRifted() ? SoundEvents.GOAT_SCREAMING_AMBIENT : SoundEvents.GOAT_AMBIENT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.GOAT_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.GOAT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.25F;
    }
}
