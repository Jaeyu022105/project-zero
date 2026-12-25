package com.projectzero.transport.track;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Track that is not straight: curves, points and the bends into the platforms (DESIGN-DOCUMENT §16f). Its rails are
 * laid by the railway itself and kept in its {@link TrackBendBlockEntity}, so a curve is a curve and not a staircase.
 */
public class TrackBendBlock extends Block implements EntityBlock {
    /** The way the points are set: 0 the line itself, then its branches. */
    public static final IntegerProperty ROUTE = IntegerProperty.create("route", 0, 6);

    public TrackBendBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(ROUTE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ROUTE);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TrackBendBlockEntity(pos, state);
    }

    private static double lift(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TrackBendBlockEntity e ? e.lift() : 0;
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        double h = lift(level, pos);
        return h <= 0 ? TrackBlock.LEVEL : Shapes.box(0, 0, 0, 1, Math.min(1, h + 0.06), 1);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return lift(level, pos) <= 0 ? Shapes.empty() : getShape(s, level, pos, ctx);
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState s, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }
}
