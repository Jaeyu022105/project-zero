package com.projectzero.wave.life;

import com.projectzero.wave.base.WaveAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumSet;

/**
 * Granary Nibbler (lifestyle pest): a fat, quick rodent that comes out at night and nibbles grown crops back
 * down. Hearthkits hunt it; it bolts from anyone who comes close.
 */
public class GranaryNibblerEntity extends WaveAnimal {
    public GranaryNibblerEntity(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return animalAttributes(4, 0.3, 1);
    }

    @Override
    protected Ingredient food() {
        return Ingredient.of(Items.WHEAT, Items.CARROT, Items.POTATO);
    }

    @Override
    protected boolean sleepsAtNight() {
        return false;
    }

    @Override
    protected void addOwnGoals() {
        this.goalSelector.addGoal(7, new NibbleCropsGoal());
        this.goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.AvoidEntityGoal<>(this, HearthkitEntity.class,
                8.0F, 1.2, 1.5));
    }

    @Override
    public boolean canBreed() {
        return false;
    }

    /** At night: find a grown crop nearby and eat it back to a sprout. */
    private class NibbleCropsGoal extends Goal {
        private BlockPos crop;
        private int chew;

        NibbleCropsGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (level().isDay() || getRandom().nextInt(40) != 0) return false;
            BlockPos me = blockPosition();
            for (BlockPos p : BlockPos.betweenClosed(me.offset(-10, -2, -10), me.offset(10, 2, 10))) {
                BlockState s = level().getBlockState(p);
                if (s.getBlock() instanceof CropBlock c && c.getAge(s) >= 3) {
                    crop = p.immutable();
                    return true;
                }
            }
            return false;
        }

        @Override
        public void start() {
            chew = 0;
            getNavigation().moveTo(crop.getX() + 0.5, crop.getY(), crop.getZ() + 0.5, 1.1);
        }

        @Override
        public boolean canContinueToUse() {
            return crop != null && chew < 60 && level().getBlockState(crop).getBlock() instanceof CropBlock;
        }

        @Override
        public void tick() {
            getLookControl().setLookAt(crop.getX() + 0.5, crop.getY() + 0.3, crop.getZ() + 0.5);
            if (distanceToSqr(crop.getX() + 0.5, crop.getY(), crop.getZ() + 0.5) < 1.6) {
                getNavigation().stop();
                if (chew++ == 0) playAction(ACT_EAT, 60);
                if (chew == 59) {
                    BlockState s = level().getBlockState(crop);
                    if (s.getBlock() instanceof CropBlock c) {
                        level().setBlock(crop, c.getStateForAge(Math.max(0, c.getAge(s) - 3)), 2);
                        playSound(SoundEvents.GENERIC_EAT, 0.6F, 1.6F);
                    }
                }
            } else if (getNavigation().isDone()) {
                getNavigation().moveTo(crop.getX() + 0.5, crop.getY(), crop.getZ() + 0.5, 1.1);
            }
        }

        @Override
        public void stop() {
            crop = null;
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.RABBIT_AMBIENT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.RABBIT_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.RABBIT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.4F;
    }
}
