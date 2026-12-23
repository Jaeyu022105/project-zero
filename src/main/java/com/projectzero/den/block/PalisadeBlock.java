package com.projectzero.den.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Four stakes side by side; the topmost block of a stack is sharpened. */
public class PalisadeBlock extends Block {
    public static final BooleanProperty TIP = BooleanProperty.create("tip");

    public PalisadeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(TIP, true));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(TIP); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos above = context.getClickedPos().above();
        return defaultBlockState().setValue(TIP, !holdsDown(context.getLevel().getBlockState(above), context.getLevel(), above));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return side == Direction.UP ? state.setValue(TIP, !holdsDown(other, level, otherPos)) : state;
    }

    private boolean holdsDown(BlockState above, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        return above.is(this) || above.isFaceSturdy(level, pos, Direction.DOWN);
    }
}
