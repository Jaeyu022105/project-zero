package com.projectzero.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The inside of a moving train as something to walk in (DESIGN-DOCUMENT §16f). A moving train is one entity, not
 * blocks, so the game's own collision knows nothing of its floor and seats: this answers for them, in the consist's
 * own frame ({@link TrainConsist}: x back from the head, z across, y up from the car floor).
 */
public final class TrainBox {
    private TrainBox() {}

    public static final double WIDTH = 0.6, HEIGHT = 1.8, STEP = 0.6;

    private static final Map<String, Map<Long, VoxelShape>> SOLID = new HashMap<>();

    /** The block of a cell as it stands on the move: doors shut. */
    public static @Nullable BlockState state(TrainConsist c, int x, int y, int z) {
        BlockState s = c.stateAt(x, y, z);
        return s == null ? null : TrainConsist.worldState(new TrainConsist.Cell(x, y, z, s), Direction.WEST, false, false);
    }

    private static synchronized Map<Long, VoxelShape> solids(TrainConsist c, int open) {
        return SOLID.computeIfAbsent(c.id + open, k -> {
            Map<Long, VoxelShape> out = new HashMap<>();
            for (TrainConsist.Cell cell : c.cells()) {
                BlockState s = TrainConsist.worldState(cell, Direction.WEST, open == 1, open == 2);
                VoxelShape v = s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, CollisionContext.empty());
                if (!v.isEmpty()) out.put(BlockPos.asLong(cell.x(), cell.y(), cell.z()), v.move(cell.x(), cell.y(), cell.z()));
            }
            return out;
        });
    }

    /** A person's box with their feet at (x, y, z). */
    public static AABB person(double x, double y, double z) {
        return new AABB(x - WIDTH / 2, y, z - WIDTH / 2, x + WIDTH / 2, y + HEIGHT, z + WIDTH / 2);
    }

    /** Whether a point stands in the doorway of an open side door ({@link WalkableTrain#openDoors}). */
    public static boolean doorway(TrainConsist c, int open, double x, double z) {
        if (open == 0 || (open == 1 ? z > 1.0 : z < 4.0)) return false;
        BlockState s = c.stateAt(floor(x), 1, open == 1 ? 0 : 4);
        return s != null && s.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF);
    }

    private static List<VoxelShape> near(TrainConsist c, AABB box) {
        return near(c, box, 0);
    }

    private static List<VoxelShape> near(TrainConsist c, AABB box, int open) {
        Map<Long, VoxelShape> solids = solids(c, open);
        List<VoxelShape> out = new ArrayList<>();
        // one lower than the box: fences and walls stand taller than their cell
        for (int y = floor(box.minY - 1.0); y <= floor(box.maxY); y++) {
            for (int z = floor(box.minZ); z <= floor(box.maxZ); z++) {
                for (int x = floor(box.minX); x <= floor(box.maxX); x++) {
                    VoxelShape v = solids.get(BlockPos.asLong(x, y, z));
                    if (v != null) out.add(v);
                }
            }
        }
        return out;
    }

    private static int floor(double v) {
        return (int) Math.floor(v);
    }

    /** True when nothing of the train is in the box. */
    public static boolean free(TrainConsist c, AABB box) {
        return free(c, box, 0);
    }

    public static boolean free(TrainConsist c, AABB box, int open) {
        AABB b = box.deflate(1.0E-4);
        for (VoxelShape v : near(c, b, open)) {
            for (AABB a : v.toAabbs()) if (a.intersects(b)) return false;
        }
        return true;
    }

    /** How far from {@code from} toward {@code to} nothing of the train is in the way. */
    public static double clip(TrainConsist c, Vec3 from, Vec3 to) {
        double best = from.distanceTo(to);
        for (VoxelShape v : near(c, new AABB(from, to))) {
            BlockHitResult hit = v.clip(from, to, BlockPos.ZERO);
            if (hit != null) best = Math.min(best, hit.getLocation().distanceTo(from));
        }
        return best;
    }

    /** True when there is something to stand on within {@code depth} under feet at (x, y, z). */
    public static boolean floorUnder(TrainConsist c, double x, double y, double z, double depth) {
        AABB feet = new AABB(x - 0.15, y - depth, z - 0.15, x + 0.15, y + 0.01, z + 0.15);
        return !free(c, feet);
    }

    /** The people of the train who keep their place, for {@link #collide}: those who sit. */
    public static List<VoxelShape> people(WalkableTrain t) {
        TrainConsist c = t.consist();
        if (c == null || t.crew() == 0L) return List.of();
        List<VoxelShape> out = new ArrayList<>();
        java.util.Set<Integer> booked = t.ticketSeats();
        for (TrainCrew.Member m : TrainCrew.of(c, t.crew(), booked).members) {
            // those on their feet let people by: the aisle and the engine's cab are too narrow for two
            if (m.seat() < 0 && !m.act().seated() || booked.contains(m.seat())) continue;
            out.add(Shapes.create(person(m.x() + 0.5, m.y(), m.z() + 0.5)));
        }
        return out;
    }

    /** How much of {@code move} a box can make, stepping up onto low things while {@code onGround}. */
    public static Vec3 collide(TrainConsist c, AABB box, Vec3 move, boolean onGround) {
        return collide(c, box, move, onGround, List.of(), 0);
    }

    /** The same with more in the way ({@code others}, in the train's frame) and side doors that may stand open. */
    public static Vec3 collide(TrainConsist c, AABB box, Vec3 move, boolean onGround, List<VoxelShape> others, int open) {
        List<VoxelShape> shapes = near(c, box.expandTowards(move.x, move.y, move.z).expandTowards(0, STEP, 0).inflate(1.0E-3), open);
        shapes.addAll(others);
        Vec3 got = slide(shapes, box, move);
        boolean blocked = got.x != move.x || got.z != move.z;
        if (!blocked || !onGround) return got;
        double up = Shapes.collide(Direction.Axis.Y, box, shapes, STEP);
        Vec3 over = slide(shapes, box.move(0, up, 0), new Vec3(move.x, 0, move.z));
        double down = Shapes.collide(Direction.Axis.Y, box.move(over.x, up, over.z), shapes, -up);
        return over.x * over.x + over.z * over.z > got.x * got.x + got.z * got.z + 1.0E-7
                ? new Vec3(over.x, up + down, over.z) : got;
    }

    private static Vec3 slide(List<VoxelShape> shapes, AABB box, Vec3 move) {
        double y = move.y == 0 ? 0 : Shapes.collide(Direction.Axis.Y, box, shapes, move.y);
        AABB b = box.move(0, y, 0);
        boolean zFirst = Math.abs(move.z) > Math.abs(move.x);
        double x = 0, z = 0;
        if (zFirst) {
            z = move.z == 0 ? 0 : Shapes.collide(Direction.Axis.Z, b, shapes, move.z);
            b = b.move(0, 0, z);
        }
        x = move.x == 0 ? 0 : Shapes.collide(Direction.Axis.X, b, shapes, move.x);
        b = b.move(x, 0, 0);
        if (!zFirst) z = move.z == 0 ? 0 : Shapes.collide(Direction.Axis.Z, b, shapes, move.z);
        return new Vec3(x, y, z);
    }

    /** Room to stand up next to a seat: feet {x, y, z} in the consist's frame, or null in a train with no aisle. */
    public static double @Nullable [] standBeside(TrainConsist c, StationTemplate.Seat seat) {
        double[] best = null;
        double bestD = Double.MAX_VALUE;
        for (int dx = -2; dx <= 2; dx++) {
            for (double z : new double[]{c.width / 2.0, c.width / 2.0 - 1, c.width / 2.0 + 1}) {
                double x = seat.x() + 0.5 + dx;
                double y = seat.y() + 1.0;                   // fall from here onto whatever the floor is
                AABB box = person(x, y, z);
                if (!free(c, box)) continue;
                y += collide(c, box, new Vec3(0, -1.5, 0), false).y;
                if (!floorUnder(c, x, y, z, 0.05) || y < 0.9) continue;
                // one along from the seat, the way it looks: the conductor stops right beside it to see the ticket
                double d = Math.abs(dx - seat.look().getStepX()) * 2 + (z - seat.z() - 0.5) * (z - seat.z() - 0.5) + (z == c.width / 2.0 ? 0 : 3);
                if (d < bestD) {
                    bestD = d;
                    best = new double[]{x, y, z};
                }
            }
        }
        return best;
    }
}
