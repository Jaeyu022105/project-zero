package com.projectzero.wave.nature;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

/**
 * Glowshell Snail (nature, swamps and lush caves): a slow snail whose shell glows softly. When anyone comes
 * close or strikes it, it pulls into its shell (HIDE) and takes far less damage until it feels safe.
 */
public class GlowshellSnailEntity extends NatureAnimal {
    private int hiding;

    public GlowshellSnailEntity(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return animalAttributes(10, 0.1, 2);
    }

    @Override
    protected Ingredient food() {
        return Ingredient.of(Items.MOSS_BLOCK, Items.GLOW_BERRIES);
    }

    @Override
    protected boolean skittish() {
        return false;
    }

    @Override
    protected double walkSpeed() {
        return 0.6;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !isRifted()) hide(80);
        return super.hurt(source, hiding > 0 ? amount * 0.2F : amount);
    }

    private void hide(int ticks) {
        if (hiding <= 0) {
            playAction(ACT_HIDE, 0);
            playSound(SoundEvents.TURTLE_SHAMBLE, 0.8F, 1.6F);
        }
        hiding = Math.max(hiding, ticks);
        getNavigation().stop();
    }

    @Override
    protected void waveServerTick() {
        if (!isRifted()) {
            Player p = level().getNearestPlayer(this, 2.5);
            if (p != null && !p.isSpectator() && !p.isShiftKeyDown()) hide(40);
        }
        if (hiding > 0) {
            getNavigation().stop();
            if (--hiding == 0) playAction(ACT_SPAWN, 16);
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_HURT_SMALL;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.TURTLE_EGG_BREAK;
    }
}
