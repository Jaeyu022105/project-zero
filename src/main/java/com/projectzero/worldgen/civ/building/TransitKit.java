package com.projectzero.worldgen.civ.building;

import com.projectzero.city.FacingPropBlock;
import com.projectzero.city.VendingMachineBlock;
import com.projectzero.city.transit.ElevatorBaseBlock;
import com.projectzero.city.transit.ElevatorDoorBlock;
import com.projectzero.city.transit.ElevatorShaftBlock;
import com.projectzero.city.transit.EscalatorBlock;
import com.projectzero.city.transit.EscalatorLandingBlock;
import com.projectzero.city.transit.TactilePavingBlock;
import com.projectzero.registry.ModStreetscape;
import com.projectzero.registry.ModTransit;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Escalators, elevators and station fittings for the second continent's modern buildings (DESIGN-DOCUMENT §37), in lot
 * space like the rest of the recipes. The kingdom's buildings never use these.
 */
final class TransitKit {
    private TransitKit() {}

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    /**
     * One escalator lane, {@code x0..x1} wide, along z. The foot plate lies in the lower floor at {@code footZ}, the
     * slope rises one block per block toward {@code dz}, and the head plate lies in the upper floor at
     * {@code footZ + dz * (rise + 1)}. Three blocks above the slope are cleared.
     *
     * @param y0   lower floor level
     * @param up   which way it runs
     * @param fill what the slope stands on down to the lower floor, or null to leave the space under it open
     */
    static void escalator(BuildingKit.BuildCtx ctx, int x0, int x1, int footZ, int dz, int y0, int rise, boolean up, BlockState fill) {
        Direction climb = dz > 0 ? Direction.SOUTH : Direction.NORTH;
        int leftX = dz > 0 ? x1 : x0, rightX = dz > 0 ? x0 : x1;
        for (int x = x0; x <= x1; x++) {
            boolean left = x == leftX, right = x == rightX;
            BlockState plate = ModTransit.ESCALATOR_LANDING.get().defaultBlockState()
                    .setValue(EscalatorLandingBlock.FACING, ctx.worldDir(climb)).setValue(EscalatorLandingBlock.UP, up)
                    .setValue(EscalatorLandingBlock.LEFT, left).setValue(EscalatorLandingBlock.RIGHT, right);
            BlockState slope = ModTransit.ESCALATOR.get().defaultBlockState()
                    .setValue(EscalatorBlock.FACING, ctx.worldDir(climb)).setValue(EscalatorBlock.UP, up)
                    .setValue(EscalatorBlock.LEFT, left).setValue(EscalatorBlock.RIGHT, right);
            ctx.set(x, y0, footZ, plate.setValue(EscalatorLandingBlock.TOP, false));
            ctx.set(x, y0 + rise, footZ + dz * (rise + 1), plate.setValue(EscalatorLandingBlock.TOP, true));
            for (int k = 1; k <= rise; k++) {
                int z = footZ + dz * k;
                for (int y = y0 + k + 1; y <= y0 + k + 3; y++) ctx.set(x, y, z, AIR);
                ctx.set(x, y0 + k, z, slope);
                if (fill != null) for (int y = y0; y < y0 + k; y++) ctx.set(x, y, z, fill);
            }
        }
    }

    /**
     * An elevator: a walled shaft of 4 by 4 blocks from {@code (x0, z0)} with a 2 by 2 car inside, sliding doors and a
     * call button at every stop. The two spots before each door are cleared and lit.
     *
     * @param front     local side the doors are on, {@code NORTH} (toward the street) or {@code SOUTH}
     * @param stops     floor levels, lowest first
     * @param ceiling   level that closes the shaft over the top stop, at least 4 above it
     * @param basements how many of the stops are below the ground floor
     */
    static void elevator(BuildingKit.BuildCtx ctx, int x0, int z0, Direction front, int[] stops, int ceiling, int basements, BlockState wall) {
        boolean north = front == Direction.NORTH;
        int base = stops[0];
        // Seen from inside facing the door: part 0 on the left, part 1 clockwise of the front.
        int leftX = north ? x0 + 1 : x0 + 2, rightX = north ? x0 + 2 : x0 + 1;
        int doorZ = north ? z0 : z0 + 3, frontZ = north ? z0 + 1 : z0 + 2, backZ = north ? z0 + 2 : z0 + 1;
        int out = north ? -1 : 1;
        Direction worldFront = ctx.worldDir(front);
        for (int y = base; y <= ceiling; y++) {
            for (int x = x0; x < x0 + 4; x++) {
                for (int z = z0; z < z0 + 4; z++) {
                    boolean inside = x > x0 && x < x0 + 3 && z > z0 && z < z0 + 3;
                    if (!inside || y == ceiling) {
                        if (y > base) ctx.set(x, y, z, wall);
                        continue;
                    }
                    if (y == base) {
                        int part = (x == rightX ? 1 : 0) + (z == backZ ? 2 : 0);
                        ctx.set(x, y, z, ModTransit.ELEVATOR_BASE.get().defaultBlockState()
                                .setValue(ElevatorBaseBlock.FACING, worldFront).setValue(ElevatorBaseBlock.PART, part)
                                .setValue(ElevatorBaseBlock.BASEMENTS, basements));
                    } else {
                        ctx.set(x, y, z, ModTransit.ELEVATOR_SHAFT.get().defaultBlockState().setValue(ElevatorShaftBlock.FACING,
                                ctx.worldDir(x == x0 + 1 ? Direction.WEST : Direction.EAST)));
                    }
                }
            }
        }
        for (int stop : stops) {
            for (int x : new int[]{leftX, rightX}) {
                BlockState door = ModTransit.ELEVATOR_DOOR.get().defaultBlockState()
                        .setValue(ElevatorDoorBlock.FACING, worldFront).setValue(ElevatorDoorBlock.RIGHT, x == rightX);
                ctx.set(x, stop + 1, doorZ, door);
                ctx.set(x, stop + 2, doorZ, door.setValue(ElevatorDoorBlock.HALF, DoubleBlockHalf.UPPER));
                for (int y = stop + 1; y <= stop + 3; y++) ctx.set(x, y, doorZ + out, AIR);
            }
            for (int y = stop + 1; y <= stop + 3; y++) ctx.set(x0, y, doorZ + out, AIR);
            ctx.set(x0, stop + 2, doorZ + out, facing(ctx, ModTransit.ELEVATOR_PANEL.get(), front));
        }
    }

    /** Which goods a machine sells: 0 cold and hot drinks, 1 tea, 2 snacks. */
    static void vendingMachine(BuildingKit.BuildCtx ctx, int x, int y, int z, Direction front, int kind) {
        Block block = switch (Math.floorMod(kind, 3)) {
            case 1 -> ModTransit.TEA_VENDING_MACHINE.get();
            case 2 -> ModTransit.SNACK_VENDING_MACHINE.get();
            default -> ModStreetscape.VENDING_MACHINE.get();
        };
        BlockState s = facing(ctx, block, front);
        ctx.set(x, y, z, s);
        ctx.set(x, y + 1, z, s.setValue(VendingMachineBlock.HALF, DoubleBlockHalf.UPPER));
    }

    static void bin(BuildingKit.BuildCtx ctx, int x, int y, int z, Direction front) {
        ctx.set(x, y, z, facing(ctx, ModTransit.RECYCLING_BIN.get(), front));
    }

    /** Bars that lead the way along one local axis. */
    static void guideLine(BuildingKit.BuildCtx ctx, int x, int y, int z, Direction along) {
        ctx.set(x, y, z, ModTransit.TACTILE_GUIDE.get().defaultBlockState().setValue(TactilePavingBlock.FACING, ctx.worldDir(along)));
    }

    /** A fitting turned to a local side. */
    static BlockState facing(BuildingKit.BuildCtx ctx, Block fitting, Direction localFront) {
        return fitting.defaultBlockState().setValue(FacingPropBlock.FACING, ctx.worldDir(localFront));
    }
}
