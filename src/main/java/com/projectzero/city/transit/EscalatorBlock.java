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
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * One block of an escalator's slope (DESIGN-DOCUMENT §37a): one up, one along, like a stair, so it replaces a stair
 * flight block for block. {@code facing} is the way it climbs, {@code up} the way it runs. The moving steps are drawn
 * by the client; what you stand on is a smooth ramp at their height, and {@link EscalatorRide} carries you.
 * Handrails stand only on the outer edges ({@code left}, {@code right}, seen looking up the slope).
 */
public class EscalatorBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<EscalatorBlock> CODEC = simpleCodec(EscalatorBlock::new);
    /** Carries people up when true, down when false. */
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty LEFT = BooleanProperty.create("left");
    public static final BooleanProperty RIGHT = BooleanProperty.create("right");
    /** Height of the handrail above the slope, and thickness of the side panel, in blocks. */
    static final double RAIL = 0.95, PANEL = 1 / 16.0;
    /** Ramp fineness: a tick of travel is exactly three of these, so the ride has no jolts. */
    private static final int SLICES = 32;

    private static final VoxelShape[] SHAPES = new VoxelShape[16];

    public EscalatorBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(UP, true)
                .setValue(LEFT, true).setValue(RIGHT, true));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, UP, LEFT, RIGHT);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EscalatorBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState s = defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
        return joined(s.setValue(UP, EscalatorRide.runsUp(ctx.getLevel(), ctx.getClickedPos(), s.getValue(FACING))),
                ctx.getLevel(), ctx.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level,
                                     BlockPos pos, BlockPos neighbourPos) {
        return dir.getAxis().isHorizontal() ? joined(state, level, pos) : state;
    }

    /** Drops the handrail between two lanes that run together. */
    static BlockState joined(BlockState s, BlockGetter level, BlockPos pos) {
        Direction f = s.getValue(FACING);
        return s.setValue(LEFT, !sameLane(s, level.getBlockState(pos.relative(f.getCounterClockWise()))))
                .setValue(RIGHT, !sameLane(s, level.getBlockState(pos.relative(f.getClockWise()))));
    }

    private static boolean sameLane(BlockState a, BlockState b) {
        return b.is(a.getBlock()) && a.getValue(FACING) == b.getValue(FACING) && a.getValue(UP) == b.getValue(UP);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        Direction f = state.getValue(FACING);
        int i = f.get2DDataValue() * 4 + (state.getValue(LEFT) ? 1 : 0) + (state.getValue(RIGHT) ? 2 : 0);
        VoxelShape s = SHAPES[i];
        return s != null ? s : (SHAPES[i] = ramp(f, state.getValue(LEFT), state.getValue(RIGHT)));
    }

    private static VoxelShape ramp(Direction f, boolean left, boolean right) {
        VoxelShape out = Shapes.empty();
        for (int k = 0; k < SLICES; k++) {
            double a = k / (double) SLICES, b = (k + 1) / (double) SLICES;
            out = Shapes.joinUnoptimized(out, along(f, a, b, 0, 1, 0, b), BooleanOp.OR);
        }
        for (int k = 0; k < 4; k++) {
            double a = k / 4.0, b = a + 0.25;
            if (left) out = Shapes.joinUnoptimized(out, along(f, a, b, 0, PANEL, 0, b + RAIL - 0.125), BooleanOp.OR);
            if (right) out = Shapes.joinUnoptimized(out, along(f, a, b, 1 - PANEL, 1, 0, b + RAIL - 0.125), BooleanOp.OR);
        }
        return out.optimize();
    }

    /** A box given along the climb (a..b), across it from the left (l..r) and in height. */
    static VoxelShape along(Direction f, double a, double b, double l, double r, double y0, double y1) {
        return switch (f) {
            case SOUTH -> Shapes.box(1 - r, y0, a, 1 - l, y1, b);
            case EAST -> Shapes.box(a, y0, l, b, y1, r);
            case WEST -> Shapes.box(1 - b, y0, 1 - r, 1 - a, y1, 1 - l);
            default -> Shapes.box(l, y0, 1 - b, r, y1, 1 - a);
        };
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false; // like a stair: walkers stand on top of it
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        EscalatorRide.carry(state, level, entity);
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
