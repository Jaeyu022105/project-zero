package com.projectzero.transport;

import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModSkyline;
import com.projectzero.transport.block.TrainPartBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The one airliner every continent flies (DESIGN-DOCUMENT §36d): each airport has its own style, the plane is the same
 * block for block everywhere, so a passenger gets up in the cabin they sat down in. Model space: the nose points to
 * +x, x and z are measured from the middle of the plane and y = 0 is the tarmac. Everything from the front door to the
 * cockpit is walkable: the cabin floor is {@link #FLOOR}, level with an airport's upper storey.
 */
public final class Airliner {
    private Airliner() {}

    /** Cabin floor block; passengers stand on y = FLOOR + 1. */
    public static final int FLOOR = 5;
    /** Reach from the middle: nose and tail, wing tips. */
    public static final int HALF_LENGTH = 19, HALF_SPAN = 15;
    /** The front door (two blocks wide, on the -z side) where the boarding bridge meets the hull. */
    public static final int DOOR_X0 = 10, DOOR_X1 = 11, DOOR_Z = -3;
    /** The rear door with its own steps down to the tarmac. */
    private static final int REAR_X0 = -11, REAR_X1 = -10;
    private static final int CABIN_X0 = -11, CABIN_X1 = 12;

    /** One seat: model position of the seat block. Every seat looks forward (+x). */
    public record Seat(int x, int y, int z) {}

    /** The passenger seats, front row first; the two seats in the cockpit are not sold. */
    public static final List<Seat> SEATS = seats();

    private static List<Seat> seats() {
        List<Seat> l = new ArrayList<>();
        for (int x = 8; x >= -8; x -= 2) for (int z : new int[]{-2, -1, 1, 2}) l.add(new Seat(x, FLOOR + 1, z));
        return List.copyOf(l);
    }

    private static Map<BlockPos, BlockState> parked, flying;

    /** The plane on its stand: doors open, gear down, steps at the rear door. States are for a plane facing east. */
    public static synchronized Map<BlockPos, BlockState> parked() {
        if (parked == null) parked = model(false);
        return parked;
    }

    /** The same plane in the air: doors shut, gear up. */
    public static synchronized Map<BlockPos, BlockState> flying() {
        if (flying == null) flying = model(true);
        return flying;
    }

    // ------------------------------------------------------------------ hull

    /** Half width of the hull at a height, before the nose and the tail taper it; -1 outside. */
    private static int bodyWidth(int y) {
        return switch (y) {
            case 3 -> 1;
            case 4, 9 -> 2;
            case 5, 6, 7, 8 -> 3;
            default -> -1;
        };
    }

    /** Half width of the hull at (x, y), or -1 where there is none. */
    private static int width(int x, int y) {
        int cut = 0, lo = 3, hi = 9;
        if (x >= 16) {                       // the nose narrows and droops
            cut = x <= 17 ? 1 : x == 18 ? 1 : 2;
            hi = x == 16 ? 9 : x == 17 ? 6 : 5;  // low enough to look over from the cockpit
            lo = x >= 17 ? 4 : 3;
        } else if (x <= -14) {               // the tail rises to the fin
            cut = x <= -18 ? 2 : x <= -15 ? 1 : 0;
            lo = x <= -19 ? 7 : x <= -17 ? 6 : x == -16 ? 5 : 4;
        }
        if (Math.abs(x) > HALF_LENGTH || y < lo || y > hi) return -1;
        return bodyWidth(y) - cut;
    }

    private static BlockState slab(Block b) {
        return b.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    }

    private static BlockState stair(Direction facing, Half half) {
        return Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, half);
    }

    private static Map<BlockPos, BlockState> model(boolean inFlight) {
        Map<BlockPos, BlockState> m = new LinkedHashMap<>();
        BlockState hull = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState stripe = Blocks.BLUE_CONCRETE.defaultBlockState();
        BlockState steel = ModSkyline.BRUSHED_STEEL.get().defaultBlockState();
        BlockState window = Blocks.GLASS.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        // Hull: solid, with the edges of the belly and the roof rounded off by stairs.
        for (int x = -HALF_LENGTH; x <= HALF_LENGTH; x++) for (int y = 3; y <= 9; y++) {
            int w = width(x, y);
            for (int z = -w; z <= w && w >= 0; z++) {
                m.put(new BlockPos(x, y, z), y == 6 && Math.abs(z) == w ? stripe : hull);
            }
            boolean belly = y == 4 || y == 3, roof = y == 9;
            if (w >= 1 && (belly || roof) && x > -14 && x < 16) {
                m.put(new BlockPos(x, y, -w - 1), stair(Direction.SOUTH, roof ? Half.BOTTOM : Half.TOP));
                m.put(new BlockPos(x, y, w + 1), stair(Direction.NORTH, roof ? Half.BOTTOM : Half.TOP));
            }
        }

        // Cabin: a dark aisle between pairs of seats, windows at eye height, racks and lights overhead.
        BlockState seat = ModBlocks.TRAIN_SEAT.get().defaultBlockState().setValue(TrainPartBlock.FACING, Direction.EAST);
        for (int x = CABIN_X0; x <= 15; x++) for (int z = -2; z <= 2; z++) {
            m.put(new BlockPos(x, FLOOR, z), z == 0 ? Blocks.GRAY_CONCRETE.defaultBlockState() : Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
            for (int y = FLOOR + 1; y <= FLOOR + 3; y++) m.put(new BlockPos(x, y, z), air);
        }
        for (int x = CABIN_X0 + 1; x < CABIN_X1; x++) {
            if (x % 2 == 0) m.put(new BlockPos(x, FLOOR + 3, 0), ModBlocks.TRAIN_CEILING_LIGHT.get().defaultBlockState()
                    .setValue(TrainPartBlock.FACING, Direction.EAST));
            if (x < -9 || x > 9) continue;
            m.put(new BlockPos(x, FLOOR + 3, -2), rack(Direction.SOUTH));
            m.put(new BlockPos(x, FLOOR + 3, 2), rack(Direction.NORTH));
            if (x % 2 == 0) for (int side = -3; side <= 3; side += 6) m.put(new BlockPos(x, FLOOR + 2, side), window);
        }
        for (Seat s : SEATS) m.put(new BlockPos(s.x(), s.y(), s.z()), seat);

        // Galley by the front door, and the wall to the cockpit with the doorway in the aisle.
        m.put(new BlockPos(CABIN_X1 - 1, FLOOR + 1, 2), Blocks.BARREL.defaultBlockState());
        m.put(new BlockPos(CABIN_X1, FLOOR + 1, 2), Blocks.SMOKER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, Direction.NORTH));
        for (int z = -2; z <= 2; z++) for (int y = FLOOR + 1; y <= FLOOR + 3; y++) {
            if (z != 0 || y == FLOOR + 3) m.put(new BlockPos(CABIN_X1 + 1, y, z), steel);
        }

        // Cockpit: two seats, the instrument panel and a wrap of glass.
        for (int side = -1; side <= 1; side += 2) m.put(new BlockPos(14, FLOOR + 1, side), seat);
        for (int z = -2; z <= 2; z++) {
            m.put(new BlockPos(15, FLOOR + 1, z), z == 0 ? Blocks.REDSTONE_LAMP.defaultBlockState() : Blocks.POLISHED_BLACKSTONE.defaultBlockState());
            m.put(new BlockPos(16, FLOOR + 2, z), window);
        }
        for (int z = -1; z <= 1; z++) m.put(new BlockPos(16, FLOOR + 3, z), window);
        for (int side = -3; side <= 3; side += 6) for (int x = 14; x <= 15; x++) m.put(new BlockPos(x, FLOOR + 2, side), window);

        Takeover.yokes(m);

        // Doors.
        if (inFlight) Takeover.fit(m);
        else {
            for (int y = FLOOR + 1; y <= FLOOR + 2; y++) {
                for (int x = DOOR_X0; x <= DOOR_X1; x++) m.put(new BlockPos(x, y, DOOR_Z), air);
                for (int x = REAR_X0; x <= REAR_X1; x++) m.put(new BlockPos(x, y, DOOR_Z), air);
            }
            for (int k = 0; k < FLOOR; k++) for (int x = REAR_X0; x <= REAR_X1; x++) {
                int y = FLOOR - k, z = DOOR_Z - 1 - k;
                m.put(new BlockPos(x, y, z), Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
                for (int yy = y - 1; yy >= 1 && yy >= y - 2; yy--) m.put(new BlockPos(x, yy, z), steel);
            }
        }

        // Wings: swept back, seven blocks deep at the root and three at the tip, with a tip fin and one engine each.
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 3; k <= HALF_SPAN; k++) {
                int lead = 5 - Math.round((k - 3) * 0.7F), chord = 7 - Math.round((k - 3) * 0.35F);
                for (int c = 0; c < chord; c++) {
                    m.put(new BlockPos(lead - c, 4, side * k), k <= 6 ? hull : slab(c == chord - 1 ? Blocks.STONE_BRICK_SLAB : Blocks.SMOOTH_QUARTZ_SLAB));
                }
                if (k == HALF_SPAN) for (int y = 5; y <= 6; y++) m.put(new BlockPos(lead - chord + 6 - y + 1, y, side * k), stripe);
            }
            for (int x = 0; x <= 4; x++) for (int y = 2; y <= 3; y++) for (int k = 8; k <= 9; k++) {
                m.put(new BlockPos(x, y, side * k), x == 4 ? Blocks.BLACK_CONCRETE.defaultBlockState()
                        : x == 3 ? steel : x == 0 ? Blocks.GRAY_CONCRETE.defaultBlockState() : hull);
            }
            // Tailplane.
            for (int k = 2; k <= 7; k++) {
                int lead = -15 - (k - 2) / 2, chord = k <= 4 ? 4 : 3;
                for (int c = 0; c < chord && lead - c >= -HALF_LENGTH; c++) m.put(new BlockPos(lead - c, 8, side * k), slab(Blocks.SMOOTH_QUARTZ_SLAB));
            }
        }
        // Fin.
        for (int y = 10; y <= 16; y++) {
            int front = -12 - (y - 10), back = -HALF_LENGTH;
            if (y == 16) front = -17;
            for (int x = back; x <= Math.max(front, -17); x++) m.put(new BlockPos(x, y, 0), y == 14 ? hull : stripe);
        }

        // Landing gear, up while flying.
        if (!inFlight) for (int[] g : new int[][]{{14, 0}, {0, -2}, {0, 2}, {-1, -2}, {-1, 2}}) {
            m.put(new BlockPos(g[0], 2, g[1]), Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
            m.put(new BlockPos(g[0], 1, g[1]), Blocks.BLACK_CONCRETE.defaultBlockState());
        }
        return m;
    }

    private static BlockState rack(Direction intoAisle) {
        return ModBlocks.LUGGAGE_RACK.get().defaultBlockState().setValue(TrainPartBlock.FACING, intoAisle);
    }
}
