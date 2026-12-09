package com.projectzero.mobs.orc;

import com.projectzero.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/**
 * Warg Rider (B-rank Humanoid): an orc mounted on a {@link WargEntity}. When the warg dies,
 * the rider dismounts automatically and continues fighting on foot (DESIGN-DOCUMENT.md §22f).
 */
public class WargRiderEntity extends AbstractOrcEntity {
    public static final String MOB_KEY = "warg_rider";

    public WargRiderEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 18;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, OrcRules.RIDER_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, OrcRules.RIDER_ATTACK)
                .add(Attributes.KNOCKBACK_RESISTANCE, OrcRules.RIDER_KB_RESIST)
                .add(Attributes.MOVEMENT_SPEED, OrcRules.RIDER_SPEED)
                .add(Attributes.STEP_HEIGHT, OrcRules.RIDER_STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, 34.0);
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType spawnType, @Nullable SpawnGroupData spawnData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, spawnData);
        if (!this.isPassenger() && level instanceof ServerLevel sLevel) {
            WargEntity warg = ModEntities.WARG.get().create(sLevel);
            if (warg != null) {
                warg.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), 0.0F);
                sLevel.addFreshEntity(warg);
                this.startRiding(warg, true);
            }
        }
        return data;
    }

    @Override
    public void tick() {
        super.tick();
        // Keep mount and rider targeting the same enemy.
        if (!this.level().isClientSide && this.getVehicle() instanceof WargEntity warg) {
            if (this.getTarget() != null && warg.getTarget() == null) {
                warg.setTarget(this.getTarget());
            } else if (warg.getTarget() != null && this.getTarget() == null) {
                this.setTarget(warg.getTarget());
            }
        }
    }

    @Override
    public String enemyMobKey() {
        return MOB_KEY;
    }
}
