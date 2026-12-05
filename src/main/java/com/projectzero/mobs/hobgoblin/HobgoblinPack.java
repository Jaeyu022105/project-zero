package com.projectzero.mobs.hobgoblin;

import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Lightweight squad coordinator for Hobgoblins: shared squad IDs, Captain horn armor buff +
 * shield-wall formation slots, and formation breakup when the Captain falls.
 */
public final class HobgoblinPack {
    private HobgoblinPack() {}

    public static UUID assignSquad(List<AbstractHobgoblinEntity> members) {
        UUID squadId = UUID.randomUUID();
        for (AbstractHobgoblinEntity h : members) {
            h.setSquadId(squadId);
        }
        return squadId;
    }

    /** Called when a Captain finishes blowing its horn: grants +2 armor for 20s and enables shield-wall formation. */
    public static void onCaptainHorn(HobgoblinCaptainEntity captain) {
        if (!(captain.level() instanceof ServerLevel level)) return;
        UUID squadId = captain.squadId();
        AABB box = captain.getBoundingBox().inflate(HobgoblinRules.HORN_RADIUS);
        List<AbstractHobgoblinEntity> squad = level.getEntitiesOfClass(
                AbstractHobgoblinEntity.class, box,
                h -> h.isAlive() && (squadId == null || squadId.equals(h.squadId())));
        for (AbstractHobgoblinEntity member : squad) {
            member.applyHornBuff(HobgoblinRules.HORN_BUFF_TICKS);
            member.setFormationActive(true, captain.getUUID());
        }
    }

    /** Called when a Captain dies: dissolves the shield-wall formation. */
    public static void onCaptainDied(HobgoblinCaptainEntity captain) {
        if (!(captain.level() instanceof ServerLevel level)) return;
        UUID captainId = captain.getUUID();
        AABB box = captain.getBoundingBox().inflate(HobgoblinRules.HORN_RADIUS * 1.5);
        List<AbstractHobgoblinEntity> squad = level.getEntitiesOfClass(
                AbstractHobgoblinEntity.class, box,
                h -> h.isAlive() && captainId.equals(h.formationCaptainId()));
        for (AbstractHobgoblinEntity member : squad) {
            member.clearFormation();
        }
    }

    /**
     * Computes a shield-wall slot for {@code shieldbearer} on a line perpendicular to the
     * Captain-to-Target direction, spaced {@link HobgoblinRules#FORMATION_SPACING} apart.
     * Returns null if no valid (non-wall) slot is available.
     */
    public static @Nullable Vec3 computeShieldSlot(HobgoblinShieldbearerEntity shieldbearer,
                                                   HobgoblinCaptainEntity captain,
                                                   LivingEntity target) {
        if (!(shieldbearer.level() instanceof ServerLevel level)) return null;
        UUID squadId = shieldbearer.squadId();
        AABB box = captain.getBoundingBox().inflate(HobgoblinRules.HORN_RADIUS);
        List<HobgoblinShieldbearerEntity> bearers = level.getEntitiesOfClass(
                HobgoblinShieldbearerEntity.class, box,
                s -> s.isAlive() && (squadId == null || squadId.equals(s.squadId())));
        bearers.sort(Comparator.comparing(s -> s.getUUID().toString()));
        int index = bearers.indexOf(shieldbearer);
        if (index < 0) return null;

        Vec3 toTarget = target.position().subtract(captain.position()).multiply(1.0, 0.0, 1.0);
        if (toTarget.lengthSqr() < 1.0E-4) return null;
        Vec3 fwd = toTarget.normalize();
        Vec3 right = new Vec3(-fwd.z, 0.0, fwd.x);

        // Place the wall line ~2.5 blocks ahead of the Captain toward the player, but no closer than 2.2 blocks to player.
        double distToTarget = Math.hypot(toTarget.x, toTarget.z);
        double advance = Math.min(Math.max(1.5, distToTarget - 2.4), 3.5);
        double offset = (index - (bearers.size() - 1) * 0.5) * HobgoblinRules.FORMATION_SPACING;
        Vec3 slot = captain.position().add(fwd.scale(advance)).add(right.scale(offset));

        BlockPos bp = BlockPos.containing(slot.x, shieldbearer.getY(), slot.z);
        if (level.getBlockState(bp).blocksMotion() || level.getBlockState(bp.above()).blocksMotion()) {
            return null;
        }
        return new Vec3(slot.x, shieldbearer.getY(), slot.z);
    }

    /** Spawns a standard C-rank test squad: 1 Captain, 2 Shieldbearers, 2 Spearmen. */
    public static List<AbstractHobgoblinEntity> spawnStandardSquad(ServerLevel level, Vec3 center,
                                                                   GateRank rank, int explicitLevel,
                                                                   MobSpawnType spawnType) {
        List<EntityType<? extends AbstractHobgoblinEntity>> roles = List.of(
                ModEntities.HOBGOBLIN_CAPTAIN.get(),
                ModEntities.HOBGOBLIN_SHIELDBEARER.get(),
                ModEntities.HOBGOBLIN_SHIELDBEARER.get(),
                ModEntities.HOBGOBLIN_SPEARMAN.get(),
                ModEntities.HOBGOBLIN_SPEARMAN.get());
        return spawnRoleSquad(level, center, roles, rank, explicitLevel, spawnType);
    }

    /** Spawns a gate squad of 3-4 hobgoblins (Captain included only when {@code includeCaptain} is true). */
    public static List<AbstractHobgoblinEntity> spawnGateSquad(ServerLevel level, Vec3 center,
                                                               int count, boolean includeCaptain,
                                                               GateRank rank, int explicitLevel,
                                                               MobSpawnType spawnType) {
        int clamped = Math.max(3, Math.min(4, count));
        List<EntityType<? extends AbstractHobgoblinEntity>> roles = new ArrayList<>(clamped);
        if (includeCaptain) {
            roles.add(ModEntities.HOBGOBLIN_CAPTAIN.get());
        }
        roles.add(ModEntities.HOBGOBLIN_SHIELDBEARER.get());
        roles.add(ModEntities.HOBGOBLIN_SPEARMAN.get());
        while (roles.size() < clamped) {
            roles.add(roles.size() % 2 == 0
                    ? ModEntities.HOBGOBLIN_SHIELDBEARER.get()
                    : ModEntities.HOBGOBLIN_SPEARMAN.get());
        }
        return spawnRoleSquad(level, center, roles, rank, explicitLevel, spawnType);
    }

    public static List<AbstractHobgoblinEntity> spawnRoleSquad(ServerLevel level, Vec3 center,
                                                               List<EntityType<? extends AbstractHobgoblinEntity>> roles,
                                                               GateRank rank, int explicitLevel,
                                                               MobSpawnType spawnType) {
        List<AbstractHobgoblinEntity> spawned = new ArrayList<>(roles.size());
        RandomSource rnd = level.getRandom();
        for (int i = 0; i < roles.size(); i++) {
            AbstractHobgoblinEntity h = roles.get(i).create(level);
            if (h == null) continue;
            double angle = (Math.PI * 2.0 * i) / Math.max(1, roles.size());
            double radius = roles.size() > 1 ? 1.8 : 0.0;
            h.moveTo(center.x + Math.cos(angle) * radius, center.y, center.z + Math.sin(angle) * radius,
                    rnd.nextFloat() * 360.0F, 0.0F);
            h.finalizeSpawn(level, level.getCurrentDifficultyAt(h.blockPosition()), spawnType, null);
            int mobLevel = explicitLevel > 0 ? explicitLevel : rank.randomLevel(rnd);
            MobScaling.apply(h, rank, mobLevel);
            spawned.add(h);
        }
        assignSquad(spawned);
        for (AbstractHobgoblinEntity h : spawned) {
            level.addFreshEntity(h);
        }
        return spawned;
    }
}
