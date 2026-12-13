package com.projectzero.npc.schedule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.LevelReader;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps town NPCs out of walls (owner playtest 2026-12-13): spawn markers can sit in a wall, counter or roof, and an
 * NPC pushed into a block by a crowd or a door used to stay there. Spawns snap to the nearest free spot, and an NPC
 * found inside a block steps out to one.
 */
public final class NpcFooting {
    private NpcFooting() {}

    /** Solid floor under the feet and two free blocks for the body. */
    public static boolean standable(LevelReader level, BlockPos feet) {
        BlockPos below = feet.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                && level.getFluidState(feet).isEmpty();
    }

    /** The standable spot nearest {@code near} (rings outward, a few blocks up and down), or null. */
    public static @Nullable BlockPos nearestStandable(LevelReader level, BlockPos near, int radius) {
        if (standable(level, near)) return near.immutable();
        for (int ring = 1; ring <= radius; ring++) {
            BlockPos best = null;
            double bestD = Double.MAX_VALUE;
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    for (int dy : new int[]{0, 1, -1, 2, -2, 3}) {
                        BlockPos p = near.offset(dx, dy, dz);
                        if (!level.hasChunkAt(p) || !standable(level, p)) continue;
                        double d = dx * dx + dz * dz + dy * dy * 2.0;
                        if (d < bestD) {
                            bestD = d;
                            best = p.immutable();
                        }
                        break;
                    }
                }
            }
            if (best != null) return best;
        }
        return null;
    }

    /** Call every so often on the server: an NPC whose head or feet are inside a block steps out to free ground. */
    public static void unstickIfInWall(PathfinderMob mob) {
        if (mob.isSleeping() || mob.isPassenger()) return;
        BlockPos feet = mob.blockPosition();
        LevelReader level = mob.level();
        boolean blocked = mob.isInWall()
                || !level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                        && level.getBlockState(feet).getCollisionShape(level, feet).max(Direction.Axis.Y) > 0.6;
        if (!blocked) return;
        BlockPos free = nearestStandable(level, feet, 4);
        if (free != null) {
            mob.getNavigation().stop();
            mob.teleportTo(free.getX() + 0.5, free.getY(), free.getZ() + 0.5);
        }
    }
}
