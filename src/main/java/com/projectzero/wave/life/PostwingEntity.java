package com.projectzero.wave.life;

import com.projectzero.wave.base.WaveFlyer;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.EnumSet;

/**
 * Postwing (lifestyle): the towns' messenger bird, a long-tailed swift that circles over town squares and lands
 * on roofs. Feed it seeds and it drops one of its long tail feathers in thanks (once in a while).
 */
public class PostwingEntity extends WaveFlyer {
    private int giftCd;

    public PostwingEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return flyerAttributes(6, 0.7);
    }

    @Override
    protected void addOwnGoals() {
        this.goalSelector.addGoal(5, new CircleTownGoal());
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.WHEAT_SEEDS)) {
            if (!level().isClientSide) {
                held.consume(1, player);
                playAction(ACT_EAT, 20);
                playSound(SoundEvents.PARROT_EAT, 1.0F, 1.3F);
                if (giftCd <= 0 && random.nextInt(3) == 0) {
                    spawnAtLocation(Items.FEATHER);
                    giftCd = 2400;
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void waveServerTick() {
        if (giftCd > 0) giftCd--;
    }

    /** Wide, slow circles over the nearest town square. */
    private class CircleTownGoal extends Goal {
        private BlockPos center;
        private double angle;
        private int ticks;

        CircleTownGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!(level() instanceof ServerLevel sl) || getRandom().nextInt(80) != 0) return false;
            var town = TownSavedData.get(sl).findNearest(blockPosition());
            if (town == null || town.center().distSqr(blockPosition()) > 160 * 160) return false;
            center = town.center();
            angle = Math.atan2(getZ() - center.getZ(), getX() - center.getX());
            ticks = 400 + getRandom().nextInt(400);
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return --ticks > 0;
        }

        @Override
        public void tick() {
            angle += 0.012;
            double r = 18;
            int top = level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                    center.getX(), center.getZ());
            getMoveControl().setWantedPosition(center.getX() + Math.cos(angle) * r, top + 14,
                    center.getZ() + Math.sin(angle) * r, 0.9);
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.PARROT_AMBIENT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.PARROT_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.PARROT_DEATH;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
