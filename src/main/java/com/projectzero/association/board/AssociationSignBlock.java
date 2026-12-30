package com.projectzero.association.board;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * Association signage (DESIGN-DOCUMENT §16c): a carved plaque three blocks wide naming an area of the
 * building (BOUNTIES, RANKINGS, RECEPTION, QUESTS, APPRAISAL, LOUNGE). Mounted on a wall, or hanging from
 * the ceiling on chains when {@link #HANGING}. The plaque is drawn by the model across the blocks to the
 * left and right; only the center block is solid. In creative, right-click with an empty hand to change
 * the sign's text. Art: tools/textures/association_board.py.
 */
public class AssociationSignBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<AssociationSignBlock> CODEC = simpleCodec(AssociationSignBlock::new);
    public static final EnumProperty<Kind> KIND = EnumProperty.create("kind", Kind.class);
    public static final BooleanProperty HANGING = BooleanProperty.create("hanging");

    private static final Map<Direction, VoxelShape> WALL = new EnumMap<>(Direction.class);
    private static final VoxelShape HANGING_SHAPE = Block.box(0, 2, 6, 16, 12, 10);

    static {
        WALL.put(Direction.NORTH, Block.box(0, 3, 14, 16, 13, 16));
        WALL.put(Direction.SOUTH, Block.box(0, 3, 0, 16, 13, 2));
        WALL.put(Direction.WEST, Block.box(14, 3, 0, 16, 13, 16));
        WALL.put(Direction.EAST, Block.box(0, 3, 0, 2, 13, 16));
    }

    public enum Kind implements StringRepresentable {
        BOUNTIES, RANKINGS, RECEPTION, QUESTS, APPRAISAL, LOUNGE,
        /** Rooms of the bigger halls. */
        STORE, EXCHANGE, TRAINING, BUTCHERY, BRIEFING, RECORDS, MASTER;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public AssociationSignBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(KIND, Kind.BOUNTIES)
                .setValue(HANGING, false));
    }

    @Override
    public MapCodec<AssociationSignBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, KIND, HANGING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction clicked = ctx.getClickedFace();
        if (clicked == Direction.DOWN) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()).setValue(HANGING, true);
        }
        Direction facing = clicked.getAxis().isHorizontal() ? clicked : ctx.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (!state.getValue(HANGING)) return WALL.getOrDefault(state.getValue(FACING), WALL.get(Direction.NORTH));
        Direction f = state.getValue(FACING);
        return f.getAxis() == Direction.Axis.Z ? HANGING_SHAPE : Block.box(6, 2, 0, 10, 12, 16);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(HANGING) ? Shapes.empty() : getShape(state, level, pos, ctx);
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getAbilities().instabuild) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            Kind next = Kind.values()[(state.getValue(KIND).ordinal() + 1) % Kind.values().length];
            level.setBlock(pos, state.setValue(KIND, next), Block.UPDATE_ALL);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
