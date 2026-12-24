package com.projectzero.transport.block;

import com.mojang.serialization.MapCodec;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * The bell cord along the wall over the seats of a passenger train (DESIGN-DOCUMENT §16f). On a moving train a pull
 * rings the bell and skips the rest of the ride for everyone aboard ({@link com.projectzero.transport.WalkableTrain});
 * on a train that stands, or on a wall someone put it on, it only rings. FACING points from the wall into the aisle;
 * HANDLE hangs a grip from this piece.
 */
public class TrainCordBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<TrainCordBlock> CODEC = simpleCodec(TrainCordBlock::new);
    public static final BooleanProperty HANDLE = BooleanProperty.create("handle");

    /** Easier to hit than the thin cord looks. */
    private static final Map<Direction, VoxelShape> PLAIN = new EnumMap<>(Direction.class), GRIP = new EnumMap<>(Direction.class);

    static {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            PLAIN.put(d, TrainPartBlock.rotated(new double[]{0, 9, 11, 16, 16, 16}, d));
            GRIP.put(d, Shapes.or(PLAIN.get(d), TrainPartBlock.rotated(new double[]{4, 2, 11, 11, 9, 16}, d)));
        }
    }

    public TrainCordBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HANDLE, false));
    }

    @Override
    public MapCodec<TrainCordBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HANDLE);
    }

    /** Runs along the wall it is put on; every third piece carries a grip. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction face = ctx.getClickedFace();
        Direction d = face.getAxis().isHorizontal() ? face : ctx.getHorizontalDirection().getOpposite();
        BlockPos p = ctx.getClickedPos();
        int along = d.getAxis() == Direction.Axis.Z ? p.getX() : p.getZ();
        return defaultBlockState().setValue(FACING, d).setValue(HANDLE, Math.floorMod(along, 3) == 0);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return (state.getValue(HANDLE) ? GRIP : PLAIN).get(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp) {
            level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.2F, 1.25F);
            SystemNotices.system(sp, NoticeType.QUEST, Component.translatable("notice.projectzero.train.cord_standing"));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
