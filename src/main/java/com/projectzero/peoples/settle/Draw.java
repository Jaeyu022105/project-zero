package com.projectzero.peoples.settle;

import com.projectzero.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/** Shapes and furniture the peoples' settlements have in common, drawn on a {@link Blueprint}. */
abstract class Draw {
    final Blueprint bp = new Blueprint();
    final Random rnd;
    /** Which settlement the folk drawn here belong to. */
    final String town;

    Draw(long seed, String town) {
        this.rnd = new Random(seed);
        this.town = town;
    }

    static BlockState st(Block b) { return b.defaultBlockState(); }

    static BlockState leaves(Block b) { return b.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true); }

    static BlockState log(Block b, Direction.Axis axis) { return b.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis); }

    static BlockState slab(Block b, boolean top) { return b.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM); }

    static BlockState stair(Block b, Direction rises, boolean upsideDown) {
        return b.defaultBlockState().setValue(StairBlock.FACING, rises).setValue(StairBlock.HALF, upsideDown ? Half.TOP : Half.BOTTOM);
    }

    static BlockState hanging(Block lantern) { return lantern.defaultBlockState().setValue(LanternBlock.HANGING, true); }

    static int hash(int x, int y, int z) {
        int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return h & 0x7fffffff;
    }

    /** The compass direction nearest to an angle (0 = east, a quarter turn = south). */
    static Direction facing(double angle) {
        return Direction.fromYRot(Math.toDegrees(angle) - 90);
    }

    static float yaw(double angle) { return (float) (Math.toDegrees(angle) - 90); }

    static double turn(double a) {
        double t = a % (Math.PI * 2);
        return t < 0 ? t + Math.PI * 2 : t;
    }

    /** Difference of two angles, -pi to pi. */
    static double diff(double a, double b) {
        double d = turn(a - b);
        return d > Math.PI ? d - Math.PI * 2 : d;
    }

    interface Column { void at(int x, int z, double r, double angle); }

    /** Every column between two radii round a point. */
    static void ring(double cx, double cz, double from, double to, Column c) {
        for (int x = Mth.floor(cx - to); x <= Mth.ceil(cx + to); x++) for (int z = Mth.floor(cz - to); z <= Mth.ceil(cz + to); z++) {
            double dx = x + 0.5 - cx, dz = z + 0.5 - cz, r = Math.sqrt(dx * dx + dz * dz);
            if (r > from && r <= to) c.at(x, z, r, turn(Math.atan2(dz, dx)));
        }
    }

    void ball(double x, double y, double z, double r, BlockState s, Blueprint.Mode mode) {
        for (int i = Mth.floor(x - r); i <= Mth.ceil(x + r); i++) for (int j = Mth.floor(y - r); j <= Mth.ceil(y + r); j++) for (int k = Mth.floor(z - r); k <= Mth.ceil(z + r); k++) {
            double dx = i + 0.5 - x, dy = j + 0.5 - y, dz = k + 0.5 - z;
            if (dx * dx + dy * dy + dz * dz <= r * r) bp.put(i, j, k, s, mode);
        }
    }

    /** A round beam from one point to another. */
    void beam(double ax, double ay, double az, double bx, double by, double bz, double r0, double r1, BlockState s, Blueprint.Mode mode) {
        double dx = bx - ax, dy = by - ay, dz = bz - az, len2 = dx * dx + dy * dy + dz * dz, rm = Math.max(r0, r1);
        for (int x = Mth.floor(Math.min(ax, bx) - rm); x <= Mth.ceil(Math.max(ax, bx) + rm); x++)
            for (int y = Mth.floor(Math.min(ay, by) - rm); y <= Mth.ceil(Math.max(ay, by) + rm); y++)
                for (int z = Mth.floor(Math.min(az, bz) - rm); z <= Mth.ceil(Math.max(az, bz) + rm); z++) {
                    double qx = x + 0.5 - ax, qy = y + 0.5 - ay, qz = z + 0.5 - az;
                    double t = len2 == 0 ? 0 : Mth.clamp((qx * dx + qy * dy + qz * dz) / len2, 0, 1), rr = r0 + (r1 - r0) * t;
                    double ex = qx - dx * t, ey = qy - dy * t, ez = qz - dz * t;
                    if (ex * ex + ey * ey + ez * ez <= rr * rr) bp.put(x, y, z, s, mode);
                }
    }

    /** One tread at walking height {@code s} (whole or half blocks), solid underneath. */
    void tread(int x, int z, double s, BlockState full, Block slab, Blueprint.Mode mode) {
        int whole = Mth.floor(s);
        if (s - whole > 0.25) bp.put(x, whole, z, slab(slab, false), mode);
        bp.put(x, whole - 1, z, full, mode);
    }

    static double half(double s) { return Math.floor(s * 2) / 2; }

    // ------------------------------------------------------------------ people

    /**
     * A name stone with somebody's name on it: whoever has one lives here ({@code peoples/FolkMarkerBlock}).
     * Places are where they stand, except the bed.
     */
    void folk(BlockPos stone, String role, @Nullable BlockPos bed, BlockPos work, BlockPos meal, BlockPos leisure, @Nullable BlockPos dawn, float yaw) {
        CompoundTag t = new CompoundTag();
        t.putString("Role", role);
        t.putString("Town", town);
        if (bed != null) t.putLong("Home", bed.asLong());
        t.putLong("Work", work.asLong());
        t.putLong("Meal", meal.asLong());
        t.putLong("Leisure", leisure.asLong());
        if (dawn != null) t.putLong("Dawn", dawn.asLong());
        t.putFloat("Yaw", yaw);
        bp.put(stone.getX(), stone.getY(), stone.getZ(), nameStone(), t);
    }

    abstract BlockState nameStone();

    /** The free floor of a room, and what goes along its walls. */
    final class Room {
        final Set<Long> free = new HashSet<>();
        final int floor;            // y somebody's feet are at
        final double cx, cz, reach;

        Room(double cx, double cz, int floor, double reach) {
            this.cx = cx;
            this.cz = cz;
            this.floor = floor;
            this.reach = reach;
        }

        void open(int x, int z) { free.add(BlockPos.asLong(x, floor, z)); }

        void taken(int x, int z) { free.remove(BlockPos.asLong(x, floor, z)); }

        boolean has(int x, int z) { return free.contains(BlockPos.asLong(x, floor, z)); }

        boolean byWall(int x, int z) {
            for (Direction d : Direction.Plane.HORIZONTAL) if (!isRoom(x + d.getStepX(), z + d.getStepZ())) return true;
            return false;
        }

        final Set<Long> room = new HashSet<>();

        boolean isRoom(int x, int z) { return room.contains(BlockPos.asLong(x, floor, z)); }

        /** Call once the floor is known: remembers its outline, so furniture finds the walls. */
        void done() { room.addAll(free); }

        /** The free spot along the wall nearest to a direction. */
        @Nullable BlockPos wall(double angle) {
            BlockPos best = null;
            double bestD = 9;
            for (long l : free.stream().sorted().toList()) {
                BlockPos p = BlockPos.of(l);
                if (!byWall(p.getX(), p.getZ())) continue;
                double d = Math.abs(diff(Math.atan2(p.getZ() + 0.5 - cz, p.getX() + 0.5 - cx), angle));
                if (d < bestD) {
                    bestD = d;
                    best = p;
                }
            }
            return best;
        }

        /** Puts a piece of furniture against the wall and returns where it stands. */
        @Nullable BlockPos put(double angle, BlockState s) {
            BlockPos p = wall(angle);
            if (p == null) return null;
            Direction in = towardMiddle(p);
            if (s.hasProperty(HorizontalDirectionalBlock.FACING)) s = s.setValue(HorizontalDirectionalBlock.FACING, in);
            if (s.hasProperty(BarrelBlock.FACING)) s = s.setValue(BarrelBlock.FACING, Direction.UP);
            bp.put(p.getX(), p.getY(), p.getZ(), s);
            taken(p.getX(), p.getZ());
            return p;
        }

        /** Puts something on top of what stands there. */
        void on(@Nullable BlockPos p, BlockState s) {
            if (p != null) bp.put(p.getX(), p.getY() + 1, p.getZ(), s);
        }

        Direction towardMiddle(BlockPos p) {
            return Direction.getNearest(cx - p.getX() - 0.5, 0, cz - p.getZ() - 0.5);
        }

        /** A bed with its head to the wall; the spot of its head. */
        @Nullable BlockPos bed(double angle, Block bed) {
            BlockPos best = null;
            Direction bestDir = null;
            double bestD = 9;
            for (long l : free.stream().sorted().toList()) {
                BlockPos p = BlockPos.of(l);
                if (!byWall(p.getX(), p.getZ())) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    if (!has(p.getX() + d.getStepX(), p.getZ() + d.getStepZ())) continue;
                    double a = Math.abs(diff(Math.atan2(p.getZ() + 0.5 - cz, p.getX() + 0.5 - cx), angle)) + (isRoom(p.getX() - d.getStepX(), p.getZ() - d.getStepZ()) ? 0.4 : 0);
                    if (a < bestD) {
                        bestD = a;
                        best = p;
                        bestDir = d;
                    }
                }
            }
            if (best == null) return null;
            BlockPos foot = best.relative(bestDir);
            BlockState s = bed.defaultBlockState().setValue(BedBlock.FACING, bestDir.getOpposite());
            bp.put(best.getX(), best.getY(), best.getZ(), s.setValue(BedBlock.PART, BedPart.HEAD));
            bp.put(foot.getX(), foot.getY(), foot.getZ(), s.setValue(BedBlock.PART, BedPart.FOOT));
            taken(best.getX(), best.getZ());
            taken(foot.getX(), foot.getZ());
            return best;
        }

        /** Somewhere to stand, next to {@code by} if it is given, else near the middle. */
        BlockPos stand(@Nullable BlockPos by) {
            BlockPos best = null;
            double bestD = 1e9;
            for (long l : free.stream().sorted().toList()) {
                BlockPos p = BlockPos.of(l);
                double d = by != null ? p.distSqr(by) + (Math.abs(p.getX() - by.getX()) + Math.abs(p.getZ() - by.getZ()) == 1 ? 0 : 1)
                        : Mth.square(p.getX() + 0.5 - cx) + Mth.square(p.getZ() + 0.5 - cz);
                if (d < bestD) {
                    bestD = d;
                    best = p;
                }
            }
            return best != null ? best : BlockPos.containing(cx, floor, cz);
        }
    }

    static BlockState nameStone(com.projectzero.peoples.People people) {
        return ModBlocks.NAME_STONE.get().defaultBlockState().setValue(com.projectzero.peoples.FolkMarkerBlock.PEOPLE, people);
    }
}
