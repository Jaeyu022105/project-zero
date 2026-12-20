package com.projectzero.wave.life;

import com.projectzero.wave.base.WaveAnimal;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

/**
 * Packstrider (lifestyle): a tall, long-legged pack beast that caravans use. Strap a chest on it (use a chest on
 * it) and it carries 27 slots of goods; sneak-use opens the packs. Lead it on a lead like any animal.
 */
public class PackstriderEntity extends WaveAnimal {
    private final SimpleContainer packs = new SimpleContainer(27);
    private boolean hasChest;

    public PackstriderEntity(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return animalAttributes(26, 0.24, 2);
    }

    @Override
    protected Ingredient food() {
        return Ingredient.of(Items.HAY_BLOCK, Items.APPLE);
    }

    @Override
    protected boolean skittish() {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!isBaby() && !hasChest && held.is(Items.CHEST)) {
            if (!level().isClientSide) {
                hasChest = true;
                held.consume(1, player);
                playSound(SoundEvents.DONKEY_CHEST, 1.0F, 0.9F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (hasChest && player.isSecondaryUseActive()) {
            if (!level().isClientSide) {
                player.openMenu(new SimpleMenuProvider((id, inv, p) -> ChestMenu.threeRows(id, inv, packs),
                        Component.translatable("entity.projectzero.packstrider")));
                playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.8F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        if (hasChest) {
            Containers.dropContents(level(), this, packs);
            spawnAtLocation(Items.CHEST);
            hasChest = false;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("PackChest", hasChest);
        tag.put("Packs", packs.createTag(registryAccess()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        hasChest = tag.getBoolean("PackChest");
        if (tag.contains("Packs")) packs.fromTag(tag.getList("Packs", 10), registryAccess());
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.LLAMA_AMBIENT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.LLAMA_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.LLAMA_DEATH;
    }
}
