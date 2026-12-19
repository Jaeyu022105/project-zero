package com.projectzero.npc.schedule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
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

    // ------------------------------------------------------------------ stuck watchdog (owner playtest 2026-12-19)

    private static final class Watch {
        Vec3 last = Vec3.ZERO;
        int still;      // checks in a row without moving
        int wet;        // checks in a row in water
    }

    private record HeldDoor(ServerLevel level, BlockPos lower, long closeAt) {}

    private static final Map<UUID, Watch> WATCH = new ConcurrentHashMap<>();
    private static final List<HeldDoor> HELD = new ArrayList<>();

    public static void clearServerCaches() {
        WATCH.clear();
        HELD.clear();
    }

    /**
     * Call once a second on the server for a town NPC. NPCs were seen standing at a shut door, floating in a pond, or
     * stood on a fence post for minutes: an NPC that has stopped while it still has somewhere to go opens the wooden
     * door it is up against (and it swings shut behind them), swims to the nearest dry ground, or steps off the post.
     */
    public static void watchdog(PathfinderMob mob, @Nullable BlockPos destination) {
        if (!(mob.level() instanceof ServerLevel level)) return;
        closeHeldDoors(level);
        if (mob.isSleeping() || mob.isPassenger()) return;
        Watch w = WATCH.computeIfAbsent(mob.getUUID(), k -> new Watch());
        Vec3 pos = mob.position();
        w.still = pos.distanceToSqr(w.last) < 0.04 ? w.still + 1 : 0;
        w.last = pos;
        w.wet = mob.isInWater() ? w.wet + 1 : 0;
        BlockPos feet = mob.blockPosition();
        boolean wantsToGo = destination != null && destination.distSqr(feet) > 9;

        if (w.wet >= 4) {
            BlockPos dry = nearestStandable(level, feet, 10);
            if (dry != null) mob.getNavigation().moveTo(dry.getX() + 0.5, dry.getY(), dry.getZ() + 0.5, 1.0);
            if (w.wet >= 20 && dry != null) {        // twenty seconds and still in: climb out
                mob.teleportTo(dry.getX() + 0.5, dry.getY(), dry.getZ() + 0.5);
                w.wet = 0;
            }
            return;
        }
        BlockState under = level.getBlockState(BlockPos.containing(pos.x, pos.y - 0.2, pos.z));
        if (under.getBlock() instanceof FenceBlock || under.getBlock() instanceof WallBlock
                || under.getBlock() instanceof FenceGateBlock) {
            BlockPos off = nearestStandable(level, feet.below(), 3);
            if (off != null) {
                mob.getNavigation().stop();
                mob.teleportTo(off.getX() + 0.5, off.getY(), off.getZ() + 0.5);
            }
            return;
        }
        if (w.still >= 2 && wantsToGo) {
            BlockPos door = closedWoodenDoorNear(level, feet);
            if (door != null) {
                BlockState ds = level.getBlockState(door);
                ((DoorBlock) ds.getBlock()).setOpen(mob, level, ds, door, true);
                HELD.add(new HeldDoor(level, door, level.getGameTime() + 60));
                mob.getNavigation().moveTo(destination.getX() + 0.5, destination.getY(), destination.getZ() + 0.5, 1.0);
                w.still = 0;
            } else if (w.still >= 8 && mob.getNavigation().isDone()) {
                // Stood still for eight seconds short of where it is going: ask for a fresh path.
                mob.getNavigation().moveTo(destination.getX() + 0.5, destination.getY(), destination.getZ() + 0.5, 1.0);
                w.still = 0;
            }
        }
    }

    public static void forget(PathfinderMob mob) {
        WATCH.remove(mob.getUUID());
    }

    private static @Nullable BlockPos closedWoodenDoorNear(LevelReader level, BlockPos feet) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (BlockPos p : new BlockPos[]{feet.relative(d), feet.relative(d).relative(d.getClockWise())}) {
                BlockState s = level.getBlockState(p);
                if (s.getBlock() instanceof DoorBlock door && door.type().canOpenByHand()
                        && !s.getValue(DoorBlock.OPEN)) {
                    return s.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? p.below() : p;
                }
            }
        }
        return null;
    }

    private static void closeHeldDoors(ServerLevel level) {
        if (HELD.isEmpty()) return;
        long now = level.getGameTime();
        Iterator<HeldDoor> it = HELD.iterator();
        while (it.hasNext()) {
            HeldDoor h = it.next();
            if (h.level() != level || now < h.closeAt()) continue;
            it.remove();
            BlockState s = level.getBlockState(h.lower());
            if (!(s.getBlock() instanceof DoorBlock door) || !s.getValue(DoorBlock.OPEN)) continue;
            // leave it open while someone is still standing in the doorway
            if (!level.getEntities((net.minecraft.world.entity.Entity) null,
                    new net.minecraft.world.phys.AABB(h.lower()).expandTowards(0, 1, 0)).isEmpty()) {
                HELD.add(new HeldDoor(level, h.lower(), now + 20));
                return;
            }
            door.setOpen(null, level, s, h.lower(), false);
        }
    }
}
