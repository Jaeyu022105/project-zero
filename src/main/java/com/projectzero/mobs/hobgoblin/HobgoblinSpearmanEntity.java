package com.projectzero.mobs.hobgoblin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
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
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * Hobgoblin Spearman: stands one step behind a nearby {@link HobgoblinShieldbearerEntity} and
 * thrusts past it with a long-reach spear.
 */
public class HobgoblinSpearmanEntity extends AbstractHobgoblinEntity {
    private @Nullable Vec3 cachedBackSlot;
    private int slotTimer = 0;

    public HobgoblinSpearmanEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return baseHobgoblinAttributes(
                HobgoblinRules.SPEARMAN_HEALTH,
                HobgoblinRules.SPEARMAN_ATTACK,
                HobgoblinRules.MOVEMENT_SPEED,
                HobgoblinRules.SPEARMAN_ARMOR,
                HobgoblinRules.SPEARMAN_KB_RESIST);
    }

    @Override
    public HobgoblinRole role() {
        return HobgoblinRole.SPEARMAN;
    }

    @Override
    protected double preferredCombatDistance() {
        return 3.6;
    }

    @Override
    protected boolean shouldUseDefaultApproach() {
        return cachedBackSlot == null;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        if (this.getMainHandItem().isEmpty()) {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TRIDENT));
            this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
        return data;
    }

    @Override
    public void tickIdleBehaviour(@Nullable LivingEntity target) {
        if (target == null || !target.isAlive() || !(this.level() instanceof ServerLevel sLevel)) {
            cachedBackSlot = null;
            return;
        }
        if (--slotTimer <= 0) {
            slotTimer = HobgoblinRules.FORMATION_RECALC_INTERVAL;
            List<HobgoblinShieldbearerEntity> bearers = sLevel.getEntitiesOfClass(
                    HobgoblinShieldbearerEntity.class,
                    this.getBoundingBox().inflate(10.0),
                    s -> s.isAlive());
            HobgoblinShieldbearerEntity nearest = bearers.stream()
                    .min(Comparator.comparingDouble(s -> s.distanceToSqr(this)))
                    .orElse(null);
            if (nearest != null) {
                Vec3 awayFromPlayer = nearest.position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
                if (awayFromPlayer.lengthSqr() > 1.0E-4) {
                    Vec3 slot = nearest.position().add(awayFromPlayer.normalize().scale(HobgoblinRules.SPEARMAN_BEHIND_DIST));
                    if (!sLevel.getBlockState(net.minecraft.core.BlockPos.containing(slot.x, this.getY(), slot.z)).blocksMotion()) {
                        cachedBackSlot = new Vec3(slot.x, this.getY(), slot.z);
                    } else {
                        cachedBackSlot = null;
                    }
                }
            } else {
                cachedBackSlot = null;
            }
        }

        if (cachedBackSlot != null) {
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (this.distanceToSqr(cachedBackSlot) > 0.45) {
                this.getNavigation().moveTo(cachedBackSlot.x, cachedBackSlot.y, cachedBackSlot.z, 1.05);
            } else {
                this.getNavigation().stop();
            }
        }
    }
}
