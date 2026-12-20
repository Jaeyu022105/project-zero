package com.projectzero.wave.life;

import com.projectzero.wave.base.WaveAnimal;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

/**
 * Burrwool (lifestyle): a short-legged sheep wrapped in thick, burr-studded wool. Shear it for wool, whose
 * colour follows the land it grazed (white in the cold, brown in hot lands, grey elsewhere). The wool grows back
 * after a good graze.
 */
public class BurrwoolEntity extends WaveAnimal {
    private boolean sheared;

    public BurrwoolEntity(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return animalAttributes(10, 0.23, 1);
    }

    @Override
    protected Ingredient food() {
        return Ingredient.of(Items.WHEAT);
    }

    private Item woolHere() {
        float t = level().getBiome(blockPosition()).value().getBaseTemperature();
        if (t < 0.25F) return Items.WHITE_WOOL;
        if (t > 1.0F) return Items.BROWN_WOOL;
        return Items.LIGHT_GRAY_WOOL;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.SHEARS)) {
            if (sheared || isBaby()) return InteractionResult.PASS;
            if (!level().isClientSide) {
                sheared = true;
                level().playSound(null, this, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.0F, 0.9F);
                int n = 1 + random.nextInt(3);
                for (int i = 0; i < n; i++) {
                    ItemEntity drop = spawnAtLocation(woolHere(), 1);
                    if (drop != null) drop.setDeltaMovement(drop.getDeltaMovement().add(
                            (random.nextFloat() - random.nextFloat()) * 0.1F, random.nextFloat() * 0.05F,
                            (random.nextFloat() - random.nextFloat()) * 0.1F));
                }
                if (random.nextInt(4) == 0) spawnAtLocation(Items.STICK);
                held.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
                playAction(ACT_ALERT, 12);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void onRestEnd(int action) {
        if (action == ACT_EAT && sheared && random.nextInt(2) == 0) sheared = false;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.SHEEP_AMBIENT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.SHEEP_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.SHEEP_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.75F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Sheared", sheared);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        sheared = tag.getBoolean("Sheared");
    }
}
