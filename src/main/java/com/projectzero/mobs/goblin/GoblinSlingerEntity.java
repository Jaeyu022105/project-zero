package com.projectzero.mobs.goblin;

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

import java.util.List;

/**
 * Goblin Slinger: keeps 7-12 blocks away, backs off when closed in on, and tries to screen
 * itself behind nearby melee goblins while lobbing sling stones and volleys.
 */
public class GoblinSlingerEntity extends AbstractGoblinEntity {
    public GoblinSlingerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return baseGoblinAttributes(GoblinRules.SLINGER_HEALTH, GoblinRules.SLINGER_ATTACK);
    }

    @Override
    public GoblinRole role() {
        return GoblinRole.SLINGER;
    }

    @Override
    protected double preferredCombatDistance() {
        return GoblinRules.SLINGER_PREFERRED_DIST;
    }

    @Override
    protected float strafeSpeed() {
        return 0.4F;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        if (this.getMainHandItem().isEmpty()) {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STRING));
            this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
        return data;
    }

    @Override
    public void tickIdleBehaviour(@Nullable LivingEntity target) {
        super.tickIdleBehaviour(target);
        if (isFleeing() || target == null || !target.isAlive() || this.tickCount % 8 != 0) return;

        double dist = this.distanceTo(target);
        if (dist < GoblinRules.SLINGER_MIN_COMFORT_DIST) {
            // Back off and try to put a melee goblin between us and the player.
            Vec3 away = this.position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
            if (away.lengthSqr() > 1.0E-4) {
                Vec3 dir = away.normalize();
                List<AbstractGoblinEntity> frontliners = this.level().getEntitiesOfClass(
                        AbstractGoblinEntity.class, this.getBoundingBox().inflate(10.0),
                        g -> g != this && g.isAlive()
                                && (g.role() == GoblinRole.CUTTER || g.role() == GoblinRole.TOTEM_BEARER));
                Vec3 dest = frontliners.isEmpty()
                        ? this.position().add(dir.scale(4.5))
                        : frontliners.get(0).position().add(dir.scale(4.5));
                this.getNavigation().moveTo(dest.x, dest.y, dest.z, 1.15);
            }
        }
    }
}
