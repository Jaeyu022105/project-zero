package com.projectzero.transport.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * A shaped piece of train furniture (seat, table, luggage rack, ceiling light, bogie frame).
 * Models come from tools/textures/train_parts.py; every base model faces NORTH and the
 * blockstate turns it with y rotation, so the collision boxes here turn the same way.
 *
 * Seats: FACING is the way the sitter looks (backrest on the opposite side).
 * Tables and racks: FACING points from the carriage wall into the aisle.
 * Bogies: FACING is the outer side of the train.
 */
public class TrainPartBlock extends HorizontalDirectionalBlock {
    public enum Kind {
        // as tall as they look: backs that ended at the top of their own block let people climb through the upholstery
        SEAT(new double[][]{{0, 0, 1, 16, 8, 16}, {0, 8, 1, 1.5, 12, 15}, {14.5, 8, 1, 16, 12, 15}, {0, 8, 12, 16, 20, 16}}),
        PLUSH_SEAT(new double[][]{{0, 0, 1, 16, 8, 16}, {0, 8, 1, 1.5, 12, 15}, {14.5, 8, 1, 16, 12, 15}, {0, 8, 12, 16, 24, 16},
                {3, 24, 13, 13, 28, 16}}),
        DRIVER_SEAT(new double[][]{{2, 0, 1.5, 14, 8, 13}, {0.4, 8, 4.5, 2, 12.4, 13}, {14, 8, 4.5, 15.6, 12.4, 13}, {2, 8, 12, 14, 24, 15}}),
        TABLE(new double[][]{{0, 11, 3, 16, 12.5, 16}, {7, 0, 9, 9, 11, 11}}),
        RACK(new double[][]{{0, 8, 6, 16, 11, 16}}),
        CEILING_LIGHT(new double[][]{{0, 14.5, 4, 16, 16, 12}}),
        BOGIE(new double[][]{{0, 0, 0, 16, 16, 3}, {0, 0, 3, 16, 4, 13}});

        final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

        Kind(double[][] parts) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                VoxelShape shape = Shapes.empty();
                for (double[] p : parts) shape = Shapes.or(shape, rotated(p, d));
                shapes.put(d, shape.optimize());
            }
        }
    }

    public static final MapCodec<TrainPartBlock> CODEC = simpleCodec(p -> new TrainPartBlock(p, Kind.SEAT));

    private final Kind kind;

    public TrainPartBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public MapCodec<TrainPartBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Seats face the player who places them; wall pieces point away from the clicked wall. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction d = ctx.getHorizontalDirection().getOpposite();
        if (kind == Kind.TABLE || kind == Kind.RACK) {
            Direction face = ctx.getClickedFace();
            if (face.getAxis().isHorizontal()) d = face;
        } else if (kind == Kind.BOGIE) {
            d = ctx.getHorizontalDirection();
        }
        return defaultBlockState().setValue(FACING, d);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return kind.shapes.get(state.getValue(FACING));
    }

    /** Turns a north-facing box clockwise (seen from above) to match the blockstate's y rotation. */
    static VoxelShape rotated(double[] b, Direction facing) {
        double x0 = b[0], z0 = b[2], x1 = b[3], z1 = b[5];
        int turns = switch (facing) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
        for (int i = 0; i < turns; i++) {
            double nx0 = 16 - z1, nx1 = 16 - z0;
            z0 = x0;
            z1 = x1;
            x0 = nx0;
            x1 = nx1;
        }
        return Block.box(x0, b[1], z0, x1, b[4], z1);
    }
}
