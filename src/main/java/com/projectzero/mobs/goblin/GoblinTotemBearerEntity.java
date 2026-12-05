package com.projectzero.mobs.goblin;

import com.projectzero.combat.PoiseService;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/**
 * Goblin Totem-bearer: channels for 30 ticks (interruptible by a hit) when spotting a player to
 * plant a {@link GoblinWarTotemEntity}, then fights near it with a wooden club.
 */
public class GoblinTotemBearerEntity extends AbstractGoblinEntity {
    private boolean plantedTotem = false;
    private int plantChannelTicks = 0;

    public GoblinTotemBearerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return baseGoblinAttributes(GoblinRules.TOTEM_BEARER_HEALTH, GoblinRules.TOTEM_BEARER_ATTACK);
    }

    @Override
    public GoblinRole role() {
        return GoblinRole.TOTEM_BEARER;
    }

    @Override
    protected double preferredCombatDistance() {
        return 2.5;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        if (this.getMainHandItem().isEmpty()) {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
            this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
        return data;
    }

    @Override
    public void tickIdleBehaviour(@Nullable LivingEntity target) {
        super.tickIdleBehaviour(target);
        if (isFleeing() || PoiseService.isStaggered(this)) {
            cancelPlanting();
            return;
        }
        if (plantChannelTicks > 0) {
            this.getNavigation().stop();
            plantChannelTicks--;
            if (plantChannelTicks == GoblinRules.TOTEM_PLANT_CHANNEL_TICKS / 2
                    && this.level() instanceof ServerLevel sLevel) {
                sLevel.playSound(null, this.getX(), this.getY() + 0.6, this.getZ(),
                        SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.HOSTILE, 0.9F, 0.9F);
            }
            if (plantChannelTicks <= 0) {
                setChanneling(false);
                if (this.level() instanceof ServerLevel sLevel
                        && !GoblinPack.hasActiveTotem(sLevel, packId(), this.position())) {
                    GoblinWarTotemEntity.spawn(sLevel, this, packId());
                    plantedTotem = true;
                }
            }
            return;
        }

        if (!plantedTotem && target != null && target.isAlive()
                && this.distanceToSqr(target) <= 20.0 * 20.0
                && this.level() instanceof ServerLevel sLevel
                && !GoblinPack.hasActiveTotem(sLevel, packId(), this.position())) {
            plantChannelTicks = GoblinRules.TOTEM_PLANT_CHANNEL_TICKS;
            setChanneling(true);
            this.getNavigation().stop();
            sLevel.playSound(null, this.getX(), this.getY() + 0.6, this.getZ(),
                    SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.HOSTILE, 1.0F, 0.65F);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean result = super.hurt(source, amount);
        if (result && !this.level().isClientSide() && plantChannelTicks > 0 && amount > 0.0F) {
            // Any hit during the 30-tick planting channel interrupts and staggers the bearer.
            cancelPlanting();
            ServerPlayer attacker = source.getEntity() instanceof ServerPlayer sp ? sp : null;
            PoiseService.damagePoise(this, PoiseService.maxPoise(this), attacker);
        }
        return result;
    }

    private void cancelPlanting() {
        if (plantChannelTicks > 0) {
            plantChannelTicks = 0;
            setChanneling(false);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("PlantedTotem", plantedTotem);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        plantedTotem = tag.getBoolean("PlantedTotem");
    }
}
