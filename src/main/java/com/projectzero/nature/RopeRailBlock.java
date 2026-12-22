package com.projectzero.nature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A rope handrail (DESIGN-DOCUMENT §35). A {@code post} block is a worn stake with the rope lashed to its head and
 * drooping to both sides; the block between two posts is the low middle of the rope. Placed in a row it alternates
 * by itself: post, span, post. It stops you from walking off like a fence does.
 *
 * <p>The rope in the block models only suits a level rail seen from afar. Near you {@code client.RopeBridges} hides the
 * block and draws one unbroken rope from stake to stake, whatever their heights (owner, 2026-12-22: "the rope on the
 * bridge is disconnected").
 */
public class RopeRailBlock extends Block {
    public static final MapCodec<RopeRailBlock> CODEC = simpleCodec(RopeRailBlock::new);
    /** The way the rope runs. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty POST = BooleanProperty.create("post");
    /** Set by the client alone, never saved: the moving bridge is drawing this block, so the chunk leaves it out. */
    public static final BooleanProperty LIVE = BooleanProperty.create("live");

    private static final VoxelShape SHAPE_X = box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape SHAPE_Z = box(6, 0, 0, 10, 16, 16);
    private static final VoxelShape WALL_X = box(0, 0, 6, 16, 24, 10);
    private static final VoxelShape WALL_Z = box(6, 0, 0, 10, 24, 16);

    public RopeRailBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X).setValue(POST, true).setValue(LIVE, false));
    }

    @Override
    protected MapCodec<? extends RopeRailBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, POST, LIVE);
    }

    /** Continues a rail it is set down beside; on its own it runs across the way you look. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState n = ctx.getLevel().getBlockState(ctx.getClickedPos().relative(d));
            if (n.is(this) && n.getValue(AXIS) == d.getAxis()) {
                return defaultBlockState().setValue(AXIS, d.getAxis()).setValue(POST, !n.getValue(POST));
            }
        }
        return defaultBlockState().setValue(AXIS, ctx.getHorizontalDirection().getClockWise().getAxis());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(AXIS) == Direction.Axis.X ? SHAPE_X : SHAPE_Z;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(AXIS) == Direction.Axis.X ? WALL_X : WALL_Z;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(LIVE) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) { return false; }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        boolean turn = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        if (!turn) return state;
        return state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) { return state; }
}
