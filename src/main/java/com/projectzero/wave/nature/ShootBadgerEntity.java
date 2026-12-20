package com.projectzero.wave.nature;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

/**
 * Shoot Badger (nature, forests and plains): a stout badger with green shoots growing from its back. It digs as
 * it grazes and sometimes turns up something useful. Not shy, and it bites back when struck.
 */
public class ShootBadgerEntity extends NatureAnimal {
    private static final Item[] FINDS = {Items.SWEET_BERRIES, Items.BONE, Items.FLINT, Items.BEETROOT_SEEDS,
            Items.POTATO, Items.CARROT, Items.BROWN_MUSHROOM};

    public ShootBadgerEntity(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return animalAttributes(14, 0.24, 3);
    }

    @Override
    protected Ingredient food() {
        return Ingredient.of(Items.SWEET_BERRIES, Items.BEETROOT);
    }

    @Override
    protected boolean skittish() {
        return false;
    }

    @Override
    public String waveAttackStyle() {
        return "claw";
    }

    @Override
    protected void onRestEnd(int action) {
        if (action == ACT_EAT && !isBaby() && random.nextInt(5) == 0) {
            spawnAtLocation(FINDS[random.nextInt(FINDS.length)]);
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()), getX(), getY() + 0.1,
                        getZ(), 10, 0.3, 0.05, 0.3, 0.05);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && !level().isClientSide && !isRifted() && source.getEntity() instanceof LivingEntity attacker
                && distanceToSqr(attacker) < 9 && random.nextInt(2) == 0) {
            playAction(ACT_STRIKE, 8);
            attacker.hurt(damageSources().mobAttack(this), 2.0F);
        }
        return hit;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.PANDA_AMBIENT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PANDA_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.PANDA_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.3F;
    }
}
