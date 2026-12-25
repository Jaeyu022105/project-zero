package com.projectzero.transport.track;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * Straight railway track, level or on a slope of one in {@value TrackShape#RAMP} (DESIGN-DOCUMENT §16f). Two of these
 * side by side, with a block between them, make the track: each draws the rail and the sleeper ends on its own side.
 * On a slope the ballast rises with it, over the full width of the bed.
 */
public class TrackBlock extends Block {
    public enum Part implements StringRepresentable {
        RAIL("rail"), GRAVEL("gravel"), DIRT("dirt");

        private final String name;

        Part(String name) { this.name = name; }

        @Override
        public String getSerializedName() { return name; }
    }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    /** Along the track; uphill on a slope. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Which side of the middle this is, looking along {@link #FACING}. */
    public static final BooleanProperty LEFT = BooleanProperty.create("left");
    /** How far up the slope: {@value TrackShape#RAMP} is level track. */
    public static final IntegerProperty STEP = IntegerProperty.create("step", 0, TrackShape.RAMP);
    /** Concrete sleepers (the city lines), else timber. */
    public static final BooleanProperty CONCRETE = BooleanProperty.create("concrete");

    static final VoxelShape LEVEL = Block.box(0, 0, 0, 16, 2, 16);
    private static final VoxelShape[] SLOPE = new VoxelShape[TrackShape.RAMP];

    static {
        for (int i = 0; i < SLOPE.length; i++) SLOPE[i] = Block.box(0, 0, 0, 16, Math.min(16, 16.0 * (i + 0.5) / TrackShape.RAMP + 1), 16);
    }

    public TrackBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(PART, Part.RAIL).setValue(FACING, Direction.NORTH)
                .setValue(LEFT, false).setValue(STEP, TrackShape.RAMP).setValue(CONCRETE, false));
    }

    /** Any railway track, the game's own included. */
    public static boolean isTrack(BlockState s) {
        return s.getBlock() instanceof TrackBlock || s.getBlock() instanceof TrackBendBlock || s.getBlock() instanceof BaseRailBlock;
    }

    public static List<int[]> parts(BlockState s) {
        Direction f = s.getValue(FACING);
        return TrackShape.straight(s.getValue(PART).ordinal(), f.getStepX(), f.getStepZ(), s.getValue(LEFT), s.getValue(STEP), s.getValue(CONCRETE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, FACING, LEFT, STEP, CONCRETE);
    }

    /** Laid along the way the player looks; the second one goes a block to the side and turns to face the first. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction f = ctx.getHorizontalDirection(), l = f.getCounterClockWise();
        BlockState other = ctx.getLevel().getBlockState(ctx.getClickedPos().relative(l, 2));
        BlockState behind = ctx.getLevel().getBlockState(ctx.getClickedPos().relative(f.getOpposite()));
        if (behind.is(this) && behind.getValue(PART) == Part.RAIL && behind.getValue(FACING).getAxis() == f.getAxis()) {
            return behind.setValue(STEP, TrackShape.RAMP);
        }
        return defaultBlockState().setValue(FACING, f).setValue(LEFT, !other.is(this));
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return s.getValue(STEP) < TrackShape.RAMP ? SLOPE[s.getValue(STEP)] : LEVEL;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return s.getValue(STEP) < TrackShape.RAMP ? SLOPE[s.getValue(STEP)] : Shapes.empty();
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState s, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation rot) {
        return s.setValue(FACING, rot.rotate(s.getValue(FACING)));
    }
}
