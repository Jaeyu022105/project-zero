package com.projectzero.city.transit;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Comb plate at either end of an escalator (DESIGN-DOCUMENT §37a), laid flush in the floor. It draws people onto the
 * steps or clear of them, and carries the last bit of the handrail.
 */
public class EscalatorLandingBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<EscalatorLandingBlock> CODEC = simpleCodec(EscalatorLandingBlock::new);
    public static final BooleanProperty UP = EscalatorBlock.UP, LEFT = EscalatorBlock.LEFT, RIGHT = EscalatorBlock.RIGHT;
    /** The plate at the head of the slope when true, at its foot when false. */
    public static final BooleanProperty TOP = BooleanProperty.create("top");
    private static final double LENGTH = 13 / 16.0;

    public EscalatorLandingBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(UP, true)
                .setValue(LEFT, true).setValue(RIGHT, true).setValue(TOP, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, UP, LEFT, RIGHT, TOP);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return joined(defaultBlockState().setValue(FACING, ctx.getHorizontalDirection()), ctx.getLevel(), ctx.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level,
                                     BlockPos pos, BlockPos neighbourPos) {
        return dir.getAxis().isHorizontal() ? joined(state, level, pos) : state;
    }

    /** Takes its direction from the slope it touches, and drops the handrail beside a plate of the same lane. */
    private BlockState joined(BlockState s, BlockGetter level, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState head = level.getBlockState(pos.relative(d.getOpposite()));
            BlockState foot = level.getBlockState(pos.relative(d).above());
            BlockState slope = isSlope(head, d) ? head : isSlope(foot, d) ? foot : null;
            if (slope == null) continue;
            s = s.setValue(FACING, d).setValue(UP, slope.getValue(UP)).setValue(TOP, slope == head);
            break;
        }
        Direction f = s.getValue(FACING);
        return s.setValue(LEFT, !sameLane(s, level.getBlockState(pos.relative(f.getCounterClockWise()))))
                .setValue(RIGHT, !sameLane(s, level.getBlockState(pos.relative(f.getClockWise()))));
    }

    private static boolean isSlope(BlockState s, Direction climb) {
        return s.getBlock() instanceof EscalatorBlock && s.getValue(FACING) == climb;
    }

    private static boolean sameLane(BlockState a, BlockState b) {
        return b.is(a.getBlock()) && a.getValue(FACING) == b.getValue(FACING) && a.getValue(UP) == b.getValue(UP)
                && a.getValue(TOP) == b.getValue(TOP);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        Direction f = state.getValue(FACING);
        boolean top = state.getValue(TOP);
        double a = top ? 0 : 1 - LENGTH, b = top ? LENGTH : 1;
        VoxelShape s = Shapes.block();
        double h = 1 + EscalatorBlock.RAIL;
        if (state.getValue(LEFT)) s = Shapes.or(s, EscalatorBlock.along(f, a, b, 0, EscalatorBlock.PANEL, 1, h));
        if (state.getValue(RIGHT)) s = Shapes.or(s, EscalatorBlock.along(f, a, b, 1 - EscalatorBlock.PANEL, 1, 1, h));
        return s;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        EscalatorRide.carry(state, level, entity);
        super.stepOn(level, pos, state, entity);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return EscalatorRide.reverse(level, pos, player);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState s = state.rotate(mirror.getRotation(state.getValue(FACING)));
        return mirror == Mirror.NONE ? s : s.setValue(LEFT, state.getValue(RIGHT)).setValue(RIGHT, state.getValue(LEFT));
    }
}
