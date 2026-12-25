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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One cell of a train's front (DESIGN-DOCUMENT §16f), five wide and up to five high: the city train's glass face, or a
 * steam engine's buffer beam and smokebox. FACING points out of the train; COL counts from the left as seen from the
 * track ahead, ROW from the bottom. Models: tools/textures/train_cabs.py.
 */
public class TrainFrontBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<TrainFrontBlock> CODEC = simpleCodec(p -> new TrainFrontBlock(p, false));
    public static final IntegerProperty COL = IntegerProperty.create("col", 0, 4), ROW = IntegerProperty.create("row", 0, 4);
    private static final VoxelShape LAMP = Block.box(4, 0, 4, 12, 13, 12);

    private final boolean steam;

    public TrainFrontBlock(Properties properties, boolean steam) {
        super(properties);
        this.steam = steam;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(COL, 0).setValue(ROW, 0));
    }

    @Override
    public MapCodec<TrainFrontBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COL, ROW);
    }

    /** Both kinds carry their lamps in the outer columns of row 1; the steam engine has one more on the smokebox. */
    public static int light(BlockState s) {
        int col = s.getValue(COL), row = s.getValue(ROW);
        return row == 1 && (col == 0 || col == 4) ? 13 : 0;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction out = ctx.getHorizontalDirection().getOpposite();
        return TrainGrid.join(ctx.getLevel(), ctx.getClickedPos(), defaultBlockState().setValue(FACING, out), out.getClockWise(), COL, ROW);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return steam && light(state) > 0 ? LAMP : Shapes.block();
    }
}
