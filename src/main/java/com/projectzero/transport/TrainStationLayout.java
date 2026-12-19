package com.projectzero.transport;

import com.projectzero.worldgen.civ.SettlementPlan;
import com.projectzero.worldgen.civ.building.BuildingType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic local-to-world coordinate layout for Tier 1 {@link BuildingType#TRAIN_HALT} (8 carriage seats)
 * and Tier 2–4 {@link BuildingType#TRAIN_STATION} (16 carriage seats). Lots planned after the station rework
 * read their posts from {@link StationTemplate}; older 11×7 / 21×13 lots keep the constants below.
 *
 * <p>Shared by {@link com.projectzero.worldgen.civ.building.BuildingRecipes},
 * {@link com.projectzero.worldgen.civ.SettlementBuilder}, {@link TrainNetwork}, and {@link TrainService}
 * so block placement, NPC posts, guarded gates, and ungenerated destination seat coordinates always match.
 */
public final class TrainStationLayout {
    private TrainStationLayout() {}

    /** Seat local X positions for the 8-seat Tier 1 halt carriage (along lz = 5, facing south toward lz = 6 windows). */
    public static final int[] HALT_SEAT_XS = {1, 2, 3, 4, 6, 7, 8, 9};
    /** Seat local X positions for each row of the 16-seat Tier 2–4 station carriage (8 north at lz = 9, 8 south at lz = 11). */
    public static final int[] STATION_SEAT_XS = {3, 4, 7, 8, 12, 13, 16, 17};

    public record LotGeom(int centerX, int floorY, int centerZ, int width, int depth, Direction facing, boolean fullStation) {
        public static LotGeom fromLot(SettlementPlan.BuildingLot lot) {
            return new LotGeom(
                    lot.centerX(), lot.floorY(), lot.centerZ(),
                    lot.width(), lot.depth(), lot.facing(),
                    lot.type() == BuildingType.TRAIN_STATION
            );
        }

        /** Mirrors {@link SettlementPlan.BuildingLot#toWorld(int, int, int)} exactly. */
        public BlockPos toWorld(int lx, int ly, int lz) {
            int dx = lx - width / 2;
            int dz = lz - depth / 2;
            return switch (facing) {
                case SOUTH -> new BlockPos(centerX - dx, floorY + ly, centerZ - dz);
                case EAST -> new BlockPos(centerX - dz, floorY + ly, centerZ + dx);
                case WEST -> new BlockPos(centerX + dz, floorY + ly, centerZ - dx);
                default -> new BlockPos(centerX + dx, floorY + ly, centerZ + dz);
            };
        }

        /** Inverse of {@link #toWorld}: lot-local x, y, z of a world block. */
        public int[] toLocal(BlockPos p) {
            int wx = p.getX() - centerX, wz = p.getZ() - centerZ;
            int dx, dz;
            switch (facing) {
                case SOUTH -> { dx = -wx; dz = -wz; }
                case EAST -> { dz = -wx; dx = wz; }
                case WEST -> { dz = wx; dx = -wz; }
                default -> { dx = wx; dz = wz; }
            }
            return new int[]{dx + width / 2, p.getY() - floorY, dz + depth / 2};
        }

        /** Converts a lot-local horizontal direction to world direction (mirrors BuildingKit.worldDir). */
        public Direction worldDir(Direction local) {
            if (local.getAxis().isVertical()) return local;
            return switch (facing) {
                case SOUTH -> local.getOpposite();
                case EAST -> local.getClockWise();
                case WEST -> local.getCounterClockWise();
                default -> local;
            };
        }
    }

    public static int seatCount(LotGeom g) {
        StationTemplate t = StationTemplate.forGeom(g);
        if (t != null) return t.seats.size();
        return g.fullStation() ? TrainRules.STATION_SEAT_COUNT : TrainRules.HALT_SEAT_COUNT;
    }

    /** Standing position for the Ticket Master behind the ticket window counter. */
    public static BlockPos ticketMasterPos(LotGeom g) {
        StationTemplate t = StationTemplate.forGeom(g);
        if (t != null && !t.ticketMasters.isEmpty()) return t.world(g, t.ticketMasters.get(0));
        return g.fullStation() ? g.toWorld(4, 1, 3) : g.toWorld(2, 1, 2);
    }

    /** Standing position for the Station Guard right beside the platform gate on the town side. */
    public static BlockPos stationGuardPos(LotGeom g) {
        StationTemplate t = StationTemplate.forGeom(g);
        if (t != null) return t.world(g, t.guard);
        return g.fullStation() ? g.toWorld(11, 1, 3) : g.toWorld(6, 1, 1);
    }

    /** Bottom BlockPos of the iron platform gate door separating the town side from the platform. */
    public static BlockPos gatePos(LotGeom g) {
        StationTemplate t = StationTemplate.forGeom(g);
        if (t != null && !t.gate.isEmpty()) {
            StationTemplate.GateCell c = t.gate.get(0);
            return g.toWorld(c.x(), c.y(), c.z());
        }
        return g.fullStation() ? g.toWorld(10, 1, 4) : g.toWorld(5, 1, 2);
    }

    /** Town-side standing square right in front of the gate. */
    public static BlockPos gateTownSide(LotGeom g) {
        StationTemplate t = StationTemplate.forGeom(g);
        if (t != null) return t.world(g, t.gateTown);
        return g.fullStation() ? g.toWorld(10, 1, 3) : g.toWorld(5, 1, 1);
    }

    /** Platform-side standing square right past the gate. */
    public static BlockPos gatePlatformSide(LotGeom g) {
        StationTemplate t = StationTemplate.forGeom(g);
        if (t != null) return t.world(g, t.gatePlatform);
        return g.fullStation() ? g.toWorld(10, 1, 5) : g.toWorld(5, 1, 3);
    }

    /** Safe platform standing spot outside the carriage boarding door (used as arrival fallback). */
    public static BlockPos platformArrivalPos(LotGeom g) {
        StationTemplate t = StationTemplate.forGeom(g);
        if (t != null) return t.world(g, t.arrival);
        return g.fullStation() ? g.toWorld(6, 1, 7) : g.toWorld(5, 1, 3);
    }

    /** World position of the seat stair block (1-based seatNumber, 1..8 or 1..16). */
    public static BlockPos seatPos(LotGeom g, int seatNumber) {
        int idx = Math.floorMod(seatNumber - 1, seatCount(g));
        StationTemplate t = StationTemplate.forGeom(g);
        if (t != null) {
            StationTemplate.Seat s = t.seats.get(idx);
            return g.toWorld(s.x(), s.y(), s.z());
        }
        if (!g.fullStation()) {
            return g.toWorld(HALT_SEAT_XS[idx], 1, 5);
        }
        if (idx < STATION_SEAT_XS.length) {
            return g.toWorld(STATION_SEAT_XS[idx], 2, 9);
        }
        return g.toWorld(STATION_SEAT_XS[idx - STATION_SEAT_XS.length], 2, 11);
    }

    /** World direction a passenger in seat {@code seatNumber} faces (looking out the carriage window). */
    public static Direction seatLookDirection(LotGeom g, int seatNumber) {
        int idx = Math.floorMod(seatNumber - 1, seatCount(g));
        StationTemplate t = StationTemplate.forGeom(g);
        if (t != null) return g.worldDir(t.seats.get(idx).look());
        if (!g.fullStation()) {
            return g.worldDir(Direction.SOUTH);
        }
        return idx < STATION_SEAT_XS.length
                ? g.worldDir(Direction.NORTH)
                : g.worldDir(Direction.SOUTH);
    }

    /** Every ticket window post (the old station has two sellers). */
    public static List<BlockPos> ticketMasterPositions(LotGeom g) {
        StationTemplate t = StationTemplate.forGeom(g);
        List<BlockPos> out = new ArrayList<>();
        if (t != null) {
            for (int[] p : t.ticketMasters) out.add(t.world(g, p));
        }
        if (out.isEmpty()) out.add(ticketMasterPos(g));
        return out;
    }

    /** All seat world positions in seat-number order (index 0 = Seat #1). */
    public static List<BlockPos> allSeatPositions(LotGeom g) {
        int count = seatCount(g);
        List<BlockPos> out = new ArrayList<>(count);
        for (int i = 1; i <= count; i++) {
            out.add(seatPos(g, i));
        }
        return out;
    }

    /** Returns 1-based seat number if {@code pos} is one of this station's carriage seats, else -1. */
    public static int seatNumberAt(LotGeom g, BlockPos pos) {
        int count = seatCount(g);
        for (int i = 1; i <= count; i++) {
            if (seatPos(g, i).equals(pos)) return i;
        }
        return -1;
    }
}
