package com.projectzero.mobs.goblin;

import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Lightweight pack coordinator for Goblins: assigns shared pack IDs, chooses a leader
 * (first Totem-bearer, else highest-HP goblin), triggers morale flees, and prevents
 * duplicate war totems per pack.
 */
public final class GoblinPack {
    private GoblinPack() {}

    /** Assigns a fresh shared pack id and leader to {@code members}. */
    public static UUID assignPack(List<AbstractGoblinEntity> members) {
        UUID packId = UUID.randomUUID();
        int initialSize = members.size();
        AbstractGoblinEntity leader = pickLeader(members);
        for (AbstractGoblinEntity g : members) {
            g.setPackInfo(packId, initialSize, g == leader);
        }
        return packId;
    }

    private static @Nullable AbstractGoblinEntity pickLeader(List<AbstractGoblinEntity> members) {
        for (AbstractGoblinEntity g : members) {
            if (g.role() == GoblinRole.TOTEM_BEARER) return g;
        }
        return members.stream()
                .max(Comparator.comparingDouble(AbstractGoblinEntity::getMaxHealth))
                .orElse(null);
    }

    /** True if this pack already has a living {@link GoblinWarTotemEntity} nearby. */
    public static boolean hasActiveTotem(ServerLevel level, @Nullable UUID packId, Vec3 center) {
        AABB box = AABB.ofSize(center, 48.0, 24.0, 48.0);
        List<GoblinWarTotemEntity> totems = level.getEntitiesOfClass(GoblinWarTotemEntity.class, box, Entity -> Entity.isAlive());
        if (packId == null) {
            return !totems.isEmpty();
        }
        for (GoblinWarTotemEntity t : totems) {
            if (packId.equals(t.packId())) return true;
        }
        return false;
    }

    /** Called when any goblin dies; checks leader death and half-pack-dead flee triggers. */
    public static void onMemberDied(AbstractGoblinEntity dead) {
        if (!(dead.level() instanceof ServerLevel level)) return;
        UUID packId = dead.packId();
        if (packId == null) return;

        AABB box = dead.getBoundingBox().inflate(GoblinRules.PACK_ALERT_RADIUS);
        List<AbstractGoblinEntity> survivors = level.getEntitiesOfClass(
                AbstractGoblinEntity.class, box,
                g -> g != dead && g.isAlive() && packId.equals(g.packId()));
        if (survivors.isEmpty()) return;

        boolean leaderDied = dead.isPackLeader();
        int initialSize = Math.max(dead.initialPackSize(), survivors.size() + 1);
        boolean halfDead = survivors.size() <= initialSize / 2;

        for (AbstractGoblinEntity ally : survivors) {
            if (leaderDied && ally.getHealth() < ally.getMaxHealth() * GoblinRules.LEADER_DEATH_FLEE_HP_RATIO) {
                ally.startFlee(GoblinRules.PACK_FLEE_TICKS);
            }
            if (halfDead && (ally.role() == GoblinRole.SLINGER || ally.role() == GoblinRole.HEXER)) {
                ally.startFlee(GoblinRules.PACK_FLEE_TICKS);
            }
        }
    }

    /**
     * Spawns a standard 5-goblin test pack (2 Cutters, 1 Slinger, 1 Hexer, 1 Totem-bearer)
     * around {@code center}, scaled to {@code rank}.
     */
    public static List<AbstractGoblinEntity> spawnStandardPack(ServerLevel level, Vec3 center,
                                                             GateRank rank, int explicitLevel,
                                                             MobSpawnType spawnType) {
        List<EntityType<? extends AbstractGoblinEntity>> roles = List.of(
                ModEntities.GOBLIN_CUTTER.get(),
                ModEntities.GOBLIN_CUTTER.get(),
                ModEntities.GOBLIN_SLINGER.get(),
                ModEntities.GOBLIN_HEXER.get(),
                ModEntities.GOBLIN_TOTEM_BEARER.get());
        return spawnRolePack(level, center, roles, rank, explicitLevel, spawnType);
    }

    /** Spawns a random 3-5 goblin pack (mostly Cutters, mixed support roles) for gates and biomes. */
    public static List<AbstractGoblinEntity> spawnRandomPack(ServerLevel level, Vec3 center,
                                                           int count, GateRank rank, int explicitLevel,
                                                           MobSpawnType spawnType) {
        RandomSource rnd = level.getRandom();
        int clamped = Math.max(3, Math.min(5, count));
        List<EntityType<? extends AbstractGoblinEntity>> roles = new ArrayList<>(clamped);
        roles.add(ModEntities.GOBLIN_CUTTER.get());
        roles.add(ModEntities.GOBLIN_CUTTER.get());
        if (clamped >= 3) {
            roles.add(rnd.nextBoolean() ? ModEntities.GOBLIN_SLINGER.get() : ModEntities.GOBLIN_CUTTER.get());
        }
        if (clamped >= 4) {
            int roll = rnd.nextInt(3);
            roles.add(roll == 0 ? ModEntities.GOBLIN_HEXER.get()
                    : roll == 1 ? ModEntities.GOBLIN_TOTEM_BEARER.get()
                    : ModEntities.GOBLIN_SLINGER.get());
        }
        if (clamped >= 5) {
            roles.add(roles.contains(ModEntities.GOBLIN_TOTEM_BEARER.get())
                    ? ModEntities.GOBLIN_HEXER.get()
                    : ModEntities.GOBLIN_TOTEM_BEARER.get());
        }
        return spawnRolePack(level, center, roles, rank, explicitLevel, spawnType);
    }

    public static List<AbstractGoblinEntity> spawnRolePack(ServerLevel level, Vec3 center,
                                                           List<EntityType<? extends AbstractGoblinEntity>> roles,
                                                           GateRank rank, int explicitLevel,
                                                           MobSpawnType spawnType) {
        List<AbstractGoblinEntity> spawned = new ArrayList<>(roles.size());
        RandomSource rnd = level.getRandom();
        for (int i = 0; i < roles.size(); i++) {
            AbstractGoblinEntity g = roles.get(i).create(level);
            if (g == null) continue;
            double angle = (Math.PI * 2.0 * i) / Math.max(1, roles.size());
            double radius = roles.size() > 1 ? 1.5 + rnd.nextDouble() * 1.2 : 0.0;
            g.moveTo(center.x + Math.cos(angle) * radius, center.y, center.z + Math.sin(angle) * radius,
                    rnd.nextFloat() * 360.0F, 0.0F);
            g.finalizeSpawn(level, level.getCurrentDifficultyAt(g.blockPosition()), spawnType, null);
            int mobLevel = explicitLevel > 0 ? explicitLevel : rank.randomLevel(rnd);
            MobScaling.apply(g, rank, mobLevel);
            spawned.add(g);
        }
        assignPack(spawned);
        for (AbstractGoblinEntity g : spawned) {
            level.addFreshEntity(g);
        }
        return spawned;
    }
}
