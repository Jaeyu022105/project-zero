package com.projectzero.nature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Glowing bracket fungus on the giant mushroom stems of the Capwood. Solid enough to climb, shelf by shelf. */
public final class GlowcapShelfBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<GlowcapShelfBlock> CODEC = simpleCodec(GlowcapShelfBlock::new);
    /** The shelf grows out toward FACING, so its back sits on the opposite wall. */
    private static final VoxelShape NORTH = Shapes.or(box(1, 8, 6, 15, 11, 16), box(3, 8, 3, 13, 10, 6), box(3, 3, 10, 12, 5, 16));
    private static final VoxelShape SOUTH = Shapes.or(box(1, 8, 0, 15, 11, 10), box(3, 8, 10, 13, 10, 13), box(4, 3, 0, 13, 5, 6));
    private static final VoxelShape WEST = Shapes.or(box(6, 8, 1, 16, 11, 15), box(3, 8, 3, 6, 10, 13), box(10, 3, 4, 16, 5, 13));
    private static final VoxelShape EAST = Shapes.or(box(0, 8, 1, 10, 11, 15), box(10, 8, 3, 13, 10, 13), box(0, 3, 3, 6, 5, 12));

    public GlowcapShelfBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction out = state.getValue(FACING);
        BlockPos wall = pos.relative(out.getOpposite());
        return level.getBlockState(wall).isFaceSturdy(level, wall, out);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (Direction look : context.getNearestLookingDirections()) {
            if (look.getAxis().isVertical()) continue;
            BlockState state = defaultBlockState().setValue(FACING, look.getOpposite());
            if (state.canSurvive(context.getLevel(), context.getClickedPos())) return state;
        }
        return null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }
}
