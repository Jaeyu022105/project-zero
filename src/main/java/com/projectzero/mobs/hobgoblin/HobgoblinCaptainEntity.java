package com.projectzero.mobs.hobgoblin;

import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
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
 * Hobgoblin Captain: leads the squad, blows a 40-tick horn once per fight (interruptible by
 * stagger) to form the shield wall and grant +2 armor for 20 s, and uses heavy 2-token swings.
 */
public class HobgoblinCaptainEntity extends AbstractHobgoblinEntity {
    private boolean blewHorn = false;
    private int hornChannelTicks = 0;

    public HobgoblinCaptainEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 28;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return baseHobgoblinAttributes(
                HobgoblinRules.CAPTAIN_HEALTH,
                HobgoblinRules.CAPTAIN_ATTACK,
                HobgoblinRules.MOVEMENT_SPEED,
                HobgoblinRules.CAPTAIN_ARMOR,
                HobgoblinRules.CAPTAIN_KB_RESIST);
    }

    @Override
    public HobgoblinRole role() {
        return HobgoblinRole.CAPTAIN;
    }

    @Override
    protected double preferredCombatDistance() {
        return 3.0;
    }

    @Override
    public int attackTokenCost(EnemyAttack attack) {
        return HobgoblinRules.CAPTAIN_TOKEN_COST;
    }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        return hornChannelTicks <= 0;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        if (this.getMainHandItem().isEmpty()) {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
            this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
        return data;
    }

    @Override
    public void tickIdleBehaviour(@Nullable LivingEntity target) {
        if (PoiseService.isStaggered(this)) {
            if (hornChannelTicks > 0) {
                hornChannelTicks = 0;
                setHornChanneling(false);
            }
            return;
        }

        if (hornChannelTicks > 0) {
            this.getNavigation().stop();
            hornChannelTicks--;
            if (hornChannelTicks <= 0) {
                setHornChanneling(false);
                blewHorn = true;
                if (this.level() instanceof ServerLevel sLevel) {
                    sLevel.playSound(null, this.getX(), this.getY() + 1.4, this.getZ(),
                            SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.5F, 0.9F);
                }
                HobgoblinPack.onCaptainHorn(this);
            }
            return;
        }

        if (!blewHorn && target != null && target.isAlive() && this.distanceToSqr(target) <= 22.0 * 22.0) {
            hornChannelTicks = HobgoblinRules.HORN_CHANNEL_TICKS;
            setHornChanneling(true);
            this.getNavigation().stop();
            if (this.level() instanceof ServerLevel sLevel) {
                sLevel.playSound(null, this.getX(), this.getY() + 1.4, this.getZ(),
                        SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(2).value(), SoundSource.HOSTILE, 1.2F, 0.8F);
            }
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide()) {
            HobgoblinPack.onCaptainDied(this);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("BlewHorn", blewHorn);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        blewHorn = tag.getBoolean("BlewHorn");
    }
}
