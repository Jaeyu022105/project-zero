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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Two thin planks of a rope bridge's deck (DESIGN-DOCUMENT §15 and §35e). They lie across the way the bridge runs, at
 * the top or the middle of the block, so a deck can sag in half steps. Near you the client hides the block and draws
 * the same planks riding the moving bridge; what you stand on stays put.
 */
public class BridgeBoardBlock extends Block {
    public static final MapCodec<BridgeBoardBlock> CODEC = simpleCodec(BridgeBoardBlock::new);
    /** The way the bridge runs. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** The deck is at the top of the block; otherwise at its middle. */
    public static final BooleanProperty TOP = BooleanProperty.create("top");
    /** Which of the four weathered board drawings. */
    public static final IntegerProperty TONE = IntegerProperty.create("tone", 0, 3);

    private static final VoxelShape HIGH = box(0, 12, 0, 16, 16, 16);
    private static final VoxelShape LOW = box(0, 4, 0, 16, 8, 16);

    public BridgeBoardBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X).setValue(TOP, false)
                .setValue(TONE, 0).setValue(RopeRailBlock.LIVE, false));
    }

    @Override
    protected MapCodec<? extends BridgeBoardBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, TOP, TONE, RopeRailBlock.LIVE);
    }

    /** Runs on from a board beside it, otherwise the way you look; the half follows where you point, like a slab. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        Direction.Axis axis = ctx.getHorizontalDirection().getAxis();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState n = ctx.getLevel().getBlockState(pos.relative(d));
            if (n.is(this)) axis = n.getValue(AXIS);
        }
        Direction face = ctx.getClickedFace();
        boolean top = face == Direction.DOWN || face != Direction.UP && ctx.getClickLocation().y - pos.getY() > 0.5;
        return defaultBlockState().setValue(AXIS, axis).setValue(TOP, top).setValue(TONE, ctx.getLevel().random.nextInt(4));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(TOP) ? HIGH : LOW;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(RopeRailBlock.LIVE) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        boolean turn = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        if (!turn) return state;
        return state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) { return state; }
}
