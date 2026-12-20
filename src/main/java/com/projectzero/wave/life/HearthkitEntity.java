package com.projectzero.wave.life;

import com.projectzero.wave.base.WaveTamable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NonTameRandomTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

/**
 * Hearthkit (lifestyle pet): a small fox-cat that lives around town hearths and hunts Granary Nibblers. Win one
 * over with raw fish; a tamed kit follows you, sits when told (use it with an empty hand), and defends you.
 */
public class HearthkitEntity extends WaveTamable {
    private static final Ingredient FOOD = Ingredient.of(Items.COD, Items.SALMON);

    public HearthkitEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return TamableAnimal.createMobAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(3, new LeapAtTargetGoal(this, 0.35F));
        this.goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.25, true));
        this.goalSelector.addGoal(5, new TemptGoal(this, 1.0, FOOD, true));
        this.goalSelector.addGoal(6, new FollowOwnerGoal(this, 1.1, 8.0F, 2.0F));
        this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.9));
        this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NonTameRandomTargetGoal<>(this, GranaryNibblerEntity.class, false, null));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return FOOD.test(stack);
    }

    @Override
    public String waveAttackStyle() {
        return "pounce";
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!isTame() && FOOD.test(held)) {
            if (!level().isClientSide) {
                held.consume(1, player);
                if (random.nextInt(3) == 0 && !net.minecraftforge.event.ForgeEventFactory.onAnimalTame(this, player)) {
                    tame(player);
                    getNavigation().stop();
                    setOrderedToSit(true);
                    level().broadcastEntityEvent(this, (byte) 7);
                } else {
                    level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isTame() && isOwnedBy(player)) {
            if (FOOD.test(held) && getHealth() < getMaxHealth()) {
                if (!level().isClientSide) {
                    held.consume(1, player);
                    heal(4.0F);
                    playAction(ACT_EAT, 20);
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            if (held.isEmpty()) {
                if (!level().isClientSide) {
                    setOrderedToSit(!isOrderedToSit());
                    playAction(isOrderedToSit() ? ACT_SLEEP : ACT_ALERT, isOrderedToSit() ? 0 : 10);
                    getNavigation().stop();
                    setTarget(null);
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void waveServerTick() {
        if (!isOrderedToSit() && waveAction() == ACT_SLEEP) playAction(ACT_NONE, 0);
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return isTame() ? SoundEvents.CAT_PURR : SoundEvents.FOX_AMBIENT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.FOX_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.FOX_DEATH;
    }
}
