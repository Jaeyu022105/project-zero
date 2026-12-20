package com.projectzero.wave.nature;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Shardhare (nature, mountains and caves' mouths): a hare with amethyst growths on its back. Frighten or hit it
 * and it dives into the ground (HIDE), then pops up somewhere a few blocks away.
 */
public class ShardhareEntity extends NatureAnimal {
    private int burrowed = -1;

    public ShardhareEntity(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return animalAttributes(6, 0.33, 2);
    }

    @Override
    protected Ingredient food() {
        return Ingredient.of(Items.CARROT, Items.GOLDEN_CARROT);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (burrowed >= 0 && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && !isRifted() && !level().isClientSide) dig();
        return hit;
    }

    private void dig() {
        if (burrowed >= 0 || !onGround()) return;
        burrowed = 30;
        getNavigation().stop();
        playAction(ACT_HIDE, 0);
        playSound(SoundEvents.ROOTED_DIRT_BREAK, 1.0F, 1.3F);
        grit();
    }

    @Override
    protected void waveServerTick() {
        if (burrowed < 0) {
            if (!isRifted() && waveAction() == ACT_ALERT && random.nextInt(6) == 0) dig();
            return;
        }
        getNavigation().stop();
        if (--burrowed == 0) {
            burrowed = -1;
            for (int i = 0; i < 8; i++) {
                int x = getBlockX() + random.nextInt(17) - 8;
                int z = getBlockZ() + random.nextInt(17) - 8;
                int y = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos p = new BlockPos(x, y, z);
                if (Math.abs(y - getBlockY()) < 5 && level().getBlockState(p.below()).isSolid()) {
                    teleportTo(x + 0.5, y, z + 0.5);
                    break;
                }
            }
            playAction(ACT_SPAWN, 12);
            grit();
        }
    }

    private void grit() {
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()), getX(), getY() + 0.1, getZ(),
                    12, 0.25, 0.05, 0.25, 0.05);
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.3, getZ(), 2, 0.2, 0.1, 0.2, 0.01);
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RABBIT_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_BLOCK_BREAK;
    }
}
