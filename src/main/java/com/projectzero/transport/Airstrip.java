package com.projectzero.transport;

import com.projectzero.ProjectZero;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModSkyline;
import com.projectzero.worldgen.QuietBuild;
import com.projectzero.worldgen.civ.SettlementPlan;
import com.projectzero.worldgen.civ.SettlementPlanner;
import com.projectzero.worldgen.civ.TreeGround;
import com.projectzero.worldgen.civ.building.Airport;
import com.projectzero.worldgen.continent.Continent;
import com.projectzero.worldgen.path.Footpaths;
import com.projectzero.worldgen.path.PathStyle;
import com.projectzero.worldgen.path.TreeFeller;
import com.projectzero.worldgen.rail.RailNetwork;
import com.projectzero.worldgen.town.FrontierTownStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;


/**
 * The small landing strip by a hamlet where a traveller's first flight to a continent comes down (DESIGN-DOCUMENT §36f):
 * a short runway with lamps, a hut, a wind sock and the plane that flies home. Its place is worked out from the terrain
 * alone; it is built over the finished land when the first plane is on its way there. It uses the airports' lot frame,
 * so the plane stands at the same spot of the lot on both.
 */
public final class Airstrip {
    private Airstrip() {}

    /** Strips are kept among the airports; their ids start with this. */
    static final String PREFIX = "strip_";

    /** The levelled ground in the lot's own coordinates; the plane and its wings stand well inside. */
    private static final int X0 = 26, X1 = 106, Z0 = 2, Z1 = 47, RUN_Z0 = 23, RUN_Z1 = 37, SLOPE = 9;
    private static final int HUT_X = 40, HUT_Z = 5;
    private static final int NEAREST = 60, FARTHEST = 330, STEP = 18, HAMLETS = 5, REACH = 12000;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    static boolean isStrip(String townId) {
        return townId.startsWith(PREFIX);
    }

    // ------------------------------------------------------------------ finding its place

    /** The strip of a continent: by the hamlet nearest its middle that has level ground beside it. Off the server thread. */
    static @Nullable AirportSavedData.Route find(ServerLevel level) {
        Continent continent = Continent.of(level);
        if (continent == null) return null;
        SettlementPlanner.TerrainSampler land = SettlementPlanner.fromGenerator(level.getChunkSource().getGenerator(), level,
                level.getChunkSource().randomState());
        double from = 0;
        for (int k = 0; k < HAMLETS; k++) {
            RailNetwork.Town t = RailNetwork.nearestTown(level, 1, 0, 0, from, REACH);
            if (t == null) return null;
            from = Math.hypot(t.x(), t.z()) + 1;
            FrontierTownStructure.Site hamlet = RailNetwork.planned(level, t).orElse(null);
            if (hamlet == null) continue;
            TrainStationLayout.LotGeom lot = beside(land, hamlet.plan());
            if (lot == null) continue;
            String id = PREFIX + lot.centerX() + "_" + lot.centerZ();
            return new AirportSavedData.Route(continent.number(), id, hamlet.name(), lot);
        }
        return null;
    }

    /** The most level piece of ground close to a hamlet, facing it. */
    private static @Nullable TrainStationLayout.LotGeom beside(SettlementPlanner.TerrainSampler land, SettlementPlan hamlet) {
        int cx = hamlet.squareCenter.getX(), cz = hamlet.squareCenter.getZ();
        TrainStationLayout.LotGeom best = null;
        double least = Double.MAX_VALUE;
        for (int far = hamlet.plannedRadius + NEAREST; far <= hamlet.plannedRadius + FARTHEST; far += STEP) {
            int around = Math.max(12, (int) (far * Math.PI * 2 / 36));
            for (int k = 0; k < around; k++) {
                double a = k * Math.PI * 2 / around;
                int x = cx + (int) Math.round(Math.cos(a) * far), z = cz + (int) Math.round(Math.sin(a) * far);
                int y0 = land.surfaceY(x, z);
                if (Math.abs(land.surfaceY(x + 32, z) - y0) > 14 && Math.abs(land.surfaceY(x, z + 32) - y0) > 14) continue;
                Direction facing = Math.abs(cx - x) > Math.abs(cz - z) ? cx > x ? Direction.EAST : Direction.WEST
                        : cz > z ? Direction.SOUTH : Direction.NORTH;
                for (Direction f : new Direction[]{facing, facing.getClockWise()}) {
                    double cost = level(land, hamlet, x, z, f, least - far * 0.02);
                    if (cost == Double.MAX_VALUE) continue;
                    cost += far * 0.02 + (f == facing ? 0 : 1);
                    if (cost < least) {
                        least = cost;
                        best = new TrainStationLayout.LotGeom(x, floor(land, x, z, f), z, Airport.WIDTH, Airport.DEPTH, f, false);
                    }
                }
            }
        }
        return best;
    }

    private static int floor(SettlementPlanner.TerrainSampler land, int x, int z, Direction f) {
        TrainStationLayout.LotGeom g = new TrainStationLayout.LotGeom(x, 0, z, Airport.WIDTH, Airport.DEPTH, f, false);
        int[] h = new int[0];
        for (int lx = X0; lx <= X1; lx += 10) for (int lz = Z0; lz <= Z1; lz += 9) {
            BlockPos p = g.toWorld(lx, 0, lz);
            h = java.util.Arrays.copyOf(h, h.length + 1);
            h[h.length - 1] = land.surfaceY(p.getX(), p.getZ());
        }
        java.util.Arrays.sort(h);
        return h[h.length / 2];
    }

    /** How much earth has to be moved for a strip here, or MAX_VALUE where one cannot be. */
    private static double level(SettlementPlanner.TerrainSampler land, SettlementPlan hamlet, int x, int z, Direction f, double most) {
        int y = floor(land, x, z, f), n = 0;
        TrainStationLayout.LotGeom g = new TrainStationLayout.LotGeom(x, 0, z, Airport.WIDTH, Airport.DEPTH, f, false);
        double sum = 0;
        for (int lx = X0 - 6; lx <= X1 + 6; lx += 8) for (int lz = Z0 - 6; lz <= Z1 + 6; lz += 8) {
            BlockPos p = g.toWorld(lx, 0, lz);
            int d = Math.abs(land.surfaceY(p.getX(), p.getZ()) - y);
            if (d > 13 || land.isWater(p.getX(), p.getZ())) return Double.MAX_VALUE;
            double off = Math.hypot(p.getX() - hamlet.squareCenter.getX(), p.getZ() - hamlet.squareCenter.getZ());
            if (off < hamlet.plannedRadius + 24) return Double.MAX_VALUE;
            sum += d;
            n++;
            if (sum / 80 > most) return Double.MAX_VALUE;
        }
        return sum / n;
    }

    // ------------------------------------------------------------------ building it

    /** Whether the plane and its strip stand; builds them once all of their land is there. */
    static boolean ready(ServerLevel level, AirportSavedData.Route strip, boolean now) {
        TrainStationLayout.LotGeom lot = strip.lot();
        Airliner.Seat s = Airliner.SEATS.get(0);
        BlockPos seat = FlightService.planeToWorld(lot, s.x(), s.y(), s.z());
        if (level.getChunkSource().getChunkNow(seat.getX() >> 4, seat.getZ() >> 4) != null
                && level.getBlockState(seat).is(ModBlocks.TRAIN_SEAT.get())) return true;
        for (int lx = X0 - 24; lx <= X1 + 24; lx += 8) for (int lz = Z0 - 24; lz <= Z1 + 24; lz += 8) {
            BlockPos p = lot.toWorld(lx, 0, lz);
            if (now) level.getChunk(p.getX() >> 4, p.getZ() >> 4);
            else if (level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) == null) return false;
        }
        QuietBuild.run(() -> build(level, lot));
        ProjectZero.LOGGER.info("Airstrip by {} built at {}", strip.townName(), lot.toWorld(Airport.PLANE_X, 0, Airport.PLANE_Z).toShortString());
        BlockPos gate = lot.toWorld(HUT_X + 14, 0, Z0 - 2);
        Footpaths.toHamlet(level, "strip:" + strip.townId(), gate.getX(), gate.getZ());
        return true;
    }

    private static void build(ServerLevel level, TrainStationLayout.LotGeom lot) {
        PathStyle style = PathStyle.of(Continent.orFirst(level));
        for (int lx = X0 - SLOPE; lx <= X1 + SLOPE; lx++) for (int lz = Z0 - SLOPE; lz <= Z1 + SLOPE; lz++) trees(level, lot, lx, lz);
        for (int lx = X0 - SLOPE; lx <= X1 + SLOPE; lx++) for (int lz = Z0 - SLOPE; lz <= Z1 + SLOPE; lz++) {
            int out = Math.max(Math.max(X0 - lx, lx - X1), Math.max(Z0 - lz, lz - Z1));
            shape(level, lot, lx, lz, Math.max(0, out));
        }
        for (int lx = X0 + 1; lx < X1; lx++) for (int lz = RUN_Z0; lz <= RUN_Z1; lz++) {
            BlockPos p = lot.toWorld(lx, 0, lz);
            boolean ragged = (lx <= X0 + 2 || lx >= X1 - 2) && (lx * 7 + lz * 13) % 5 < 2;
            if (!ragged) level.setBlock(p, style.runway(p.getX(), p.getZ()), FLAGS);
        }
        BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState();
        for (int lx = X0 + 6; lx < X1 - 5; lx++) {                       // a dashed middle line and the bars at both ends
            boolean dash = Math.floorMod(lx - X0, 8) < 4 && lx > X0 + 14 && lx < X1 - 13;
            if (dash) level.setBlock(lot.toWorld(lx, 0, Airport.PLANE_Z), white, FLAGS);
        }
        for (int end = 0; end < 2; end++) for (int lz = RUN_Z0 + 2; lz <= RUN_Z1 - 2; lz += 2) for (int k = 0; k < 4; k++) {
            level.setBlock(lot.toWorld(end == 0 ? X0 + 5 + k : X1 - 5 - k, 0, lz), white, FLAGS);
        }
        BlockState lamp = style.lamp().setValue(LanternBlock.HANGING, false);
        for (int lx = X0 + 4; lx <= X1 - 4; lx += 12) for (int lz : new int[]{RUN_Z0 - 2, RUN_Z1 + 2}) {
            if (Math.abs(lx - Airport.PLANE_X - Airliner.DOOR_X0) < 5 && lz < Airport.PLANE_Z) continue;
            level.setBlock(lot.toWorld(lx, 1, lz), Blocks.STONE_BRICK_WALL.defaultBlockState(), FLAGS);
            level.setBlock(lot.toWorld(lx, 2, lz), lamp, FLAGS);
        }
        plane(level, lot);
        steps(level, lot, style);
        hut(level, lot, style);
        sock(level, lot, style);
        for (int lz = Z0 - 1; lz < RUN_Z0; lz++) for (int k = 0; k < 3; k++) {         // the way out past the hut
            BlockPos p = lot.toWorld(HUT_X + 13 + k, 0, lz);
            level.setBlock(p, style.runway(p.getX(), p.getZ()), FLAGS);
        }
        for (int lx = HUT_X + 14; lx <= Airport.PLANE_X + Airliner.DOOR_X1 + 1; lx++) for (int lz = 18; lz <= 20; lz++) {
            BlockPos p = lot.toWorld(lx, 0, lz);
            level.setBlock(p, style.runway(p.getX(), p.getZ()), FLAGS);
        }
    }

    private static boolean soft(BlockState s) {
        return s.isAir() || s.canBeReplaced() || !s.getFluidState().isEmpty() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS)
                || s.is(BlockTags.FLOWERS) || s.is(Blocks.BAMBOO);
    }

    private static void trees(ServerLevel level, TrainStationLayout.LotGeom lot, int lx, int lz) {
        BlockPos p = lot.toWorld(lx, 0, lz);
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, p.getX(), p.getZ());
        for (int y = top; y > p.getY() - 14; y--) {
            BlockPos q = p.atY(y);
            BlockState s = level.getBlockState(q);
            if (s.is(BlockTags.LOGS)) TreeFeller.fell(level, q);
            else if (TreeGround.isNaturalGround(s)) return;
        }
    }

    /** Levels a column of the strip, or slopes one beside it to meet the land. */
    private static void shape(ServerLevel level, TrainStationLayout.LotGeom lot, int lx, int lz, int out) {
        BlockPos p = lot.toWorld(lx, 0, lz);
        int x = p.getX(), z = p.getZ(), floor = p.getY();
        int g = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        while (g > floor - 40 && soft(level.getBlockState(p.atY(g)))) g--;
        BlockState top = level.getBlockState(p.atY(g));
        int want = out == 0 ? floor : Math.max(floor - out, Math.min(floor + out, g));
        boolean soil = !top.is(BlockTags.SAND) && !top.is(Blocks.SNOW_BLOCK);
        BlockState cover = soil ? Blocks.GRASS_BLOCK.defaultBlockState() : top;
        int clear = Math.max(g, out == 0 ? floor + 22 : g) + 1;
        for (int y = want + 1; y <= clear; y++) {
            if (!level.getBlockState(p.atY(y)).isAir()) level.setBlock(p.atY(y), Blocks.AIR.defaultBlockState(), FLAGS);
        }
        for (int y = Math.min(g, want - 1); y < want; y++) {
            level.setBlock(p.atY(y), (want - y > 3 ? Blocks.STONE : Blocks.DIRT).defaultBlockState(), FLAGS);
        }
        if (g != want || out == 0) level.setBlock(p.atY(want), cover, FLAGS);
    }

    private static void plane(ServerLevel level, TrainStationLayout.LotGeom lot) {
        var rot = StationTemplate.rotationFor(lot.facing());
        for (int pass = 0; pass < 2; pass++) {
            boolean attached = pass == 1;
            Airliner.parked().forEach((p, s) -> {
                if (s.isAir() || s.canOcclude() == attached) return;
                level.setBlock(FlightService.planeToWorld(lot, p.getX(), p.getY(), p.getZ()), s.rotate(rot), FLAGS);
            });
        }
    }

    /** Wooden steps up to the plane's front door. */
    private static void steps(ServerLevel level, TrainStationLayout.LotGeom lot, PathStyle style) {
        Block plank = style == PathStyle.TEMPLE ? Blocks.MANGROVE_PLANKS : Blocks.SPRUCE_PLANKS;
        Block stair = style == PathStyle.TEMPLE ? Blocks.MANGROVE_STAIRS : Blocks.SPRUCE_STAIRS;
        Block fence = style == PathStyle.TEMPLE ? Blocks.MANGROVE_FENCE : Blocks.SPRUCE_FENCE;
        Direction in = lot.worldDir(Direction.SOUTH);
        for (int k = 0; k <= Airliner.FLOOR; k++) {
            int z = Airport.PLANE_Z + Airliner.DOOR_Z - 1 - k, y = k == 0 ? Airliner.FLOOR : Airliner.FLOOR + 1 - k;
            for (int x = Airliner.DOOR_X0 - 1; x <= Airliner.DOOR_X1 + 1; x++) {
                boolean side = x < Airliner.DOOR_X0 || x > Airliner.DOOR_X1;
                BlockState tread = k == 0 || side ? plank.defaultBlockState() : stair.defaultBlockState().setValue(StairBlock.FACING, in);
                level.setBlock(lot.toWorld(Airport.PLANE_X + x, y, z), tread, FLAGS);
                if (side) {
                    BlockPos rail = lot.toWorld(Airport.PLANE_X + x, y + 1, z);
                    level.setBlock(rail, fence.defaultBlockState(), FLAGS);
                    if (k == 0 || k == Airliner.FLOOR) for (int u = 1; u < y; u++) {
                        level.setBlock(lot.toWorld(Airport.PLANE_X + x, u, z), style.post().defaultBlockState(), FLAGS);
                    }
                }
            }
        }
        for (int k = 0; k <= Airliner.FLOOR; k++) for (int x : new int[]{Airliner.DOOR_X0 - 1, Airliner.DOOR_X1 + 1}) {
            BlockPos p = lot.toWorld(Airport.PLANE_X + x, (k == 0 ? Airliner.FLOOR : Airliner.FLOOR + 1 - k) + 1, Airport.PLANE_Z + Airliner.DOOR_Z - 1 - k);
            join(level, p);
        }
    }

    private static void join(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p), now = Block.updateFromNeighbourShapes(s, level, p);
        if (now != s) level.setBlock(p, now, FLAGS);
    }

    /** A hut with a bench, open toward the runway. */
    private static void hut(ServerLevel level, TrainStationLayout.LotGeom lot, PathStyle style) {
        int w = 11, d = 7;
        BlockState post = style.post().defaultBlockState(), wall = style.wall().defaultBlockState();
        BlockState beam = post.setValue(RotatedPillarBlock.AXIS, lot.worldDir(Direction.EAST).getAxis());
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            BlockPos floor = lot.toWorld(HUT_X + x, 0, HUT_Z + z);
            level.setBlock(floor, Blocks.POLISHED_ANDESITE.defaultBlockState(), FLAGS);
            boolean corner = (x == 0 || x == w - 1) && (z == 0 || z == d - 1), side = x == 0 || x == w - 1, back = z == 0, front = z == d - 1;
            for (int y = 1; y <= 4; y++) {
                BlockState s = null;
                if (corner || front && (x == 3 || x == w - 4)) s = post;
                else if (y == 4 && (side || back || front)) s = front || back ? beam
                        : post.setValue(RotatedPillarBlock.AXIS, lot.worldDir(Direction.SOUTH).getAxis());
                else if (side || back) s = y == 2 && (back ? x % 3 == 2 : z == 3) ? Blocks.GLASS.defaultBlockState() : wall;
                if (s != null) level.setBlock(floor.above(y), s, FLAGS);
            }
        }
        // a gable roof along the hut with its eaves a block out
        BlockState up = style.roof().stairs().get().defaultBlockState(), full = style.roof().full().get().defaultBlockState();
        for (int x = -1; x <= w; x++) for (int k = 0; k <= d / 2 + 1; k++) {
            int z0 = -1 + k, z1 = d - k, y = 4 + k;
            if (z0 == z1) {
                level.setBlock(lot.toWorld(HUT_X + x, y, HUT_Z + z0), full, FLAGS);
                continue;
            }
            if (z0 > z1) break;
            level.setBlock(lot.toWorld(HUT_X + x, y, HUT_Z + z0), up.setValue(StairBlock.FACING, lot.worldDir(Direction.SOUTH)), FLAGS);
            level.setBlock(lot.toWorld(HUT_X + x, y, HUT_Z + z1), up.setValue(StairBlock.FACING, lot.worldDir(Direction.NORTH)), FLAGS);
            if ((x == 0 || x == w - 1) && k > 0) for (int z = z0 + 1; z < z1; z++) level.setBlock(lot.toWorld(HUT_X + x, y, HUT_Z + z), wall, FLAGS);
        }
        Block seat = style == PathStyle.TEMPLE ? Blocks.MANGROVE_STAIRS : Blocks.SPRUCE_STAIRS;
        for (int x = 2; x <= w - 3; x++) {
            level.setBlock(lot.toWorld(HUT_X + x, 1, HUT_Z + 1), seat.defaultBlockState().setValue(StairBlock.FACING, lot.worldDir(Direction.NORTH)), FLAGS);
        }
        level.setBlock(lot.toWorld(HUT_X + 1, 1, HUT_Z + 1), Blocks.BARREL.defaultBlockState(), FLAGS);
        level.setBlock(lot.toWorld(HUT_X + w - 2, 1, HUT_Z + 1), Blocks.BARREL.defaultBlockState(), FLAGS);
        level.setBlock(lot.toWorld(HUT_X + w / 2, 5, HUT_Z + 3), beam, FLAGS);
        level.setBlock(lot.toWorld(HUT_X + w / 2, 4, HUT_Z + 3), style.lamp().setValue(LanternBlock.HANGING, true), FLAGS);
    }

    /** A wind sock on a mast, striped. */
    private static void sock(ServerLevel level, TrainStationLayout.LotGeom lot, PathStyle style) {
        for (int y = 1; y <= 7; y++) level.setBlock(lot.toWorld(HUT_X + 40, y, 12), Blocks.IRON_BARS.defaultBlockState(), FLAGS);
        for (int k = 1; k <= 5; k++) {
            level.setBlock(lot.toWorld(HUT_X + 40 + k, k > 3 ? 6 : 7, 12), (k % 2 == 1 ? Blocks.ORANGE_WOOL : Blocks.WHITE_WOOL).defaultBlockState(), FLAGS);
        }
        level.setBlock(lot.toWorld(HUT_X + 40, 0, 12), ModSkyline.BRUSHED_STEEL.get().defaultBlockState(), FLAGS);
    }

    /** Where passengers are put when the plane is not there: in front of the hut. */
    static BlockPos arrivals(TrainStationLayout.LotGeom lot) {
        return lot.toWorld(HUT_X + 5, 1, HUT_Z + 9);
    }
}
