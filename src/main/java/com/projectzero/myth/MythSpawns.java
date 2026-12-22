package com.projectzero.myth;

import com.projectzero.npc.schedule.ScheduledNpc;
import com.projectzero.worldgen.civ.SettlementPlanner;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;

/** Natural spawn checks and town-exclusion rules for §33e Continent-1 myth beasts. */
public final class MythSpawns {
    private MythSpawns() {}

    /** True when {@code pos} is outside any cached settlement plan and clear of town NPCs. */
    public static boolean isOutsideTown(ServerLevelAccessor level, BlockPos pos) {
        if (SettlementPlanner.findCachedPlanCovering(Continent.orFirst(level.getLevel()), pos.getX(), pos.getZ()) != null) {
            return false;
        }
        if (level instanceof ServerLevel sl) {
            double r = MythRules.TOWN_EXCLUSION_RADIUS;
            AABB box = new AABB(pos.getX() - r, pos.getY() - 32, pos.getZ() - r,
                    pos.getX() + r, pos.getY() + 32, pos.getZ() + r);
            if (!sl.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, box, e -> e instanceof ScheduledNpc).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public static boolean canSpawnNightHostile(EntityType<? extends Mob> type, ServerLevelAccessor level,
                                               MobSpawnType reason, BlockPos pos, RandomSource rng) {
        if (reason == MobSpawnType.SPAWNER || reason == MobSpawnType.COMMAND || reason == MobSpawnType.SPAWN_EGG) {
            return true;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (level.getBrightness(LightLayer.BLOCK, pos) > 7) return false;
        if (!isOutsideTown(level, pos)) return false;
        return Mob.checkMobSpawnRules(type, level, reason, pos, rng);
    }

    public static boolean canSpawnDayHostile(EntityType<? extends Mob> type, ServerLevelAccessor level,
                                             MobSpawnType reason, BlockPos pos, RandomSource rng) {
        if (reason == MobSpawnType.SPAWNER || reason == MobSpawnType.COMMAND || reason == MobSpawnType.SPAWN_EGG) {
            return true;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (level.getLevel().isNight()) return false;
        if (!isOutsideTown(level, pos)) return false;
        return Mob.checkMobSpawnRules(type, level, reason, pos, rng);
    }

    public static boolean canSpawnDayFlyer(EntityType<? extends Mob> type, ServerLevelAccessor level,
                                           MobSpawnType reason, BlockPos pos, RandomSource rng) {
        if (reason == MobSpawnType.SPAWNER || reason == MobSpawnType.COMMAND || reason == MobSpawnType.SPAWN_EGG) {
            return true;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (level.getLevel().isNight()) return false;
        if (!level.canSeeSky(pos)) return false;
        if (!isOutsideTown(level, pos)) return false;
        return true;
    }

    public static boolean canSpawnAnyTimeFlyer(EntityType<? extends Mob> type, ServerLevelAccessor level,
                                               MobSpawnType reason, BlockPos pos, RandomSource rng) {
        if (reason == MobSpawnType.SPAWNER || reason == MobSpawnType.COMMAND || reason == MobSpawnType.SPAWN_EGG) {
            return true;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (!level.canSeeSky(pos)) return false;
        if (!isOutsideTown(level, pos)) return false;
        return true;
    }

    public static boolean canSpawnWaterShore(EntityType<? extends Mob> type, ServerLevelAccessor level,
                                             MobSpawnType reason, BlockPos pos, RandomSource rng) {
        if (reason == MobSpawnType.SPAWNER || reason == MobSpawnType.COMMAND || reason == MobSpawnType.SPAWN_EGG) {
            return true;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (!isOutsideTown(level, pos)) return false;
        boolean inOrByWater = level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)
                || level.getFluidState(pos.below()).is(net.minecraft.tags.FluidTags.WATER);
        return inOrByWater && pos.getY() >= level.getLevel().getSeaLevel() - 4;
    }
}
