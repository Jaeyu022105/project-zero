package com.projectzero.mobs.goblin;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Goblin Cutter: rushes in, circles close, steps back after each attack, and has a 15% chance on
 * {@code knife_rush} to steal one main-inventory stack from a player and flee carrying it.
 * Stolen stacks are persisted in NBT and always dropped on death or escape despawn.
 */
public class GoblinCutterEntity extends AbstractGoblinEntity {
    private boolean hasStolen = false;
    private ItemStack stolenStack = ItemStack.EMPTY;

    public GoblinCutterEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return baseGoblinAttributes(GoblinRules.CUTTER_HEALTH, GoblinRules.CUTTER_ATTACK);
    }

    @Override
    public GoblinRole role() {
        return GoblinRole.CUTTER;
    }

    @Override
    protected double preferredCombatDistance() {
        return 2.3;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        if (this.getMainHandItem().isEmpty()) {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
            this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
        return data;
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        // Retreat a quick step after finishing an attack.
        if (phase == EnemyAttackPhase.RECOVER) {
            LivingEntity target = this.getTarget();
            if (target != null) {
                Vec3 away = this.position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
                if (away.lengthSqr() > 1.0E-4) {
                    Vec3 impulse = away.normalize().scale(0.32);
                    this.setDeltaMovement(impulse.x, Math.max(this.getDeltaMovement().y, 0.1), impulse.z);
                    this.hasImpulse = true;
                }
            }
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (!"knife_rush".equals(attack.id())) return;
        if (hasStolen || !stolenStack.isEmpty()) return;
        if (!(target instanceof ServerPlayer player)) return;
        if (this.random.nextDouble() >= GoblinRules.THEFT_CHANCE) return;

        tryStealFrom(player);
    }

    private void tryStealFrom(ServerPlayer player) {
        Inventory inv = player.getInventory();
        int heldSlot = inv.selected;
        List<Integer> candidates = new ArrayList<>();
        for (int i = 0; i < inv.items.size(); i++) {
            if (i == heldSlot) continue;
            ItemStack stack = inv.items.get(i);
            if (stack.isEmpty()) continue;
            if (EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)) continue;
            candidates.add(i);
        }
        if (candidates.isEmpty()) return;

        int chosenSlot = candidates.get(this.random.nextInt(candidates.size()));
        ItemStack taken = inv.items.get(chosenSlot).copy();
        inv.items.set(chosenSlot, ItemStack.EMPTY);
        inv.setChanged();
        player.inventoryMenu.broadcastChanges();

        this.hasStolen = true;
        this.stolenStack = taken;
        this.setItemSlot(EquipmentSlot.OFFHAND, taken.copy());
        this.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
        startFlee(GoblinRules.THEFT_FLEE_TICKS);

        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.playSound(null, this.getX(), this.getY() + 0.6, this.getZ(),
                    SoundEvents.ITEM_PICKUP, SoundSource.HOSTILE, 0.9F, 1.35F);
        }
        player.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                .append(Component.translatable("message.projectzero.goblin_theft",
                        taken.getHoverName(), taken.getCount()).withStyle(ChatFormatting.YELLOW)));
    }

    @Override
    public void tickIdleBehaviour(@Nullable LivingEntity target) {
        super.tickIdleBehaviour(target);
        if (!stolenStack.isEmpty() && this.level() instanceof ServerLevel sLevel) {
            Player nearest = sLevel.getNearestPlayer(this, GoblinRules.THEFT_ESCAPE_DESPAWN_DIST + 4.0);
            if (nearest == null || nearest.distanceTo(this) > GoblinRules.THEFT_ESCAPE_DESPAWN_DIST) {
                dropStolenStack();
                this.discard();
            }
        }
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide()) {
            dropStolenStack();
        }
        super.die(source);
    }

    @Override
    public void checkDespawn() {
        if (!stolenStack.isEmpty() && !this.level().isClientSide()) {
            Player nearest = this.level().getNearestPlayer(this, GoblinRules.THEFT_ESCAPE_DESPAWN_DIST);
            if (nearest == null) {
                dropStolenStack();
                this.discard();
                return;
            }
        }
        super.checkDespawn();
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!this.level().isClientSide() && reason == RemovalReason.DISCARDED && !stolenStack.isEmpty()) {
            dropStolenStack();
        }
        super.remove(reason);
    }

    private void dropStolenStack() {
        if (stolenStack.isEmpty() || !(this.level() instanceof ServerLevel sLevel)) return;
        ItemStack toDrop = stolenStack.copy();
        stolenStack = ItemStack.EMPTY;
        this.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        ItemEntity drop = new ItemEntity(sLevel, this.getX(), this.getY() + 0.4, this.getZ(), toDrop);
        drop.setDefaultPickUpDelay();
        sLevel.addFreshEntity(drop);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("HasStolen", hasStolen);
        if (!stolenStack.isEmpty()) {
            tag.put("StolenItem", stolenStack.save(this.registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        hasStolen = tag.getBoolean("HasStolen");
        if (tag.contains("StolenItem")) {
            stolenStack = ItemStack.parseOptional(this.registryAccess(), tag.getCompound("StolenItem"));
            this.setItemSlot(EquipmentSlot.OFFHAND, stolenStack.copy());
            this.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
        } else {
            stolenStack = ItemStack.EMPTY;
        }
    }
}
