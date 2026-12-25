package com.projectzero.city;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/**
 * The floor of a cargo wagon, a block's height off the ground so cargo blocks stand on it. A side that meets another
 * piece of the bed is open; every other side carries a board, drawn just outside the block so a full block of cargo
 * fits between the boards.
 */
public class WagonBedBlock extends Block {
    private static final VoxelShape FLOOR = Block.box(0, 12, 0, 16, 16, 16);
    private static final Map<Direction, VoxelShape> BOARDS = Map.of(
            Direction.NORTH, Block.box(0, 12, 0, 16, 24, 1), Direction.SOUTH, Block.box(0, 12, 15, 16, 24, 16),
            Direction.WEST, Block.box(0, 12, 0, 1, 24, 16), Direction.EAST, Block.box(15, 12, 0, 16, 24, 16));

    public WagonBedBlock(Properties props) {
        super(props);
        BlockState s = stateDefinition.any();
        for (Direction d : Direction.Plane.HORIZONTAL) s = s.setValue(joined(d), false);
        registerDefaultState(s);
    }

    /** True where the bed goes on in that direction. */
    public static BooleanProperty joined(Direction d) {
        return PipeBlock.PROPERTY_BY_DIRECTION.get(d);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        for (Direction d : Direction.Plane.HORIZONTAL) builder.add(joined(d));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState s = defaultBlockState();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            s = s.setValue(joined(d), ctx.getLevel().getBlockState(ctx.getClickedPos().relative(d)).is(this));
        }
        return s;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        return dir.getAxis().isHorizontal() ? state.setValue(joined(dir), neighbor.is(this)) : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        VoxelShape shape = FLOOR;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!state.getValue(joined(d))) shape = Shapes.or(shape, BOARDS.get(d));
        }
        return shape;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rot) {
        BlockState s = state;
        for (Direction d : Direction.Plane.HORIZONTAL) s = s.setValue(joined(rot.rotate(d)), state.getValue(joined(d)));
        return s;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState s = state;
        for (Direction d : Direction.Plane.HORIZONTAL) s = s.setValue(joined(mirror.mirror(d)), state.getValue(joined(d)));
        return s;
    }
}
