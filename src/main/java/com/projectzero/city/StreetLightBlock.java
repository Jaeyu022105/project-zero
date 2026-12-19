package com.projectzero.city;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.mojang.serialization.MapCodec;

/**
 * Electric street light head: an arm out of the pole and a shallow lit shade. Placed beside the top of a
 * {@link LampPoleBlock}; {@code facing} points from the pole out over the street.
 */
public class StreetLightBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<StreetLightBlock> CODEC = simpleCodec(StreetLightBlock::new);
    private static final VoxelShape NORTH = Shapes.or(Block.box(4, 7, 2, 12, 12, 10), Block.box(7, 9, 10, 9, 12, 16));

    public StreetLightBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        // Placed against the pole's side: the lamp hangs away from the face clicked.
        Direction face = ctx.getClickedFace();
        Direction f = face.getAxis().isHorizontal() ? face : ctx.getHorizontalDirection();
        return defaultBlockState().setValue(FACING, f);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return rotated(state.getValue(FACING));
    }

    private static VoxelShape rotated(Direction f) {
        return switch (f) {
            case SOUTH -> Shapes.or(Block.box(4, 7, 6, 12, 12, 14), Block.box(7, 9, 0, 9, 12, 6));
            case EAST -> Shapes.or(Block.box(6, 7, 4, 14, 12, 12), Block.box(0, 9, 7, 6, 12, 9));
            case WEST -> Shapes.or(Block.box(2, 7, 4, 10, 12, 12), Block.box(10, 9, 7, 16, 12, 9));
            default -> NORTH;
        };
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
