package com.projectzero.transport.track;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The lever beside a set of points (DESIGN-DOCUMENT §16f). Pulled, the points lie for its branch; put back, for the
 * line itself. The next train goes that way, unless its platform is taken. Its lamp shows which way it stands.
 */
public class SwitchStandBlock extends Block implements EntityBlock {
    /** The side the lever is worked from. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty THROWN = BooleanProperty.create("thrown");
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 16, 14);

    public SwitchStandBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(THROWN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, THROWN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation rot) {
        return s.setValue(FACING, rot.rotate(s.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SwitchStandBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        ServerLevel sl = (ServerLevel) level;
        BlockPos tip = level.getBlockEntity(pos) instanceof SwitchStandBlockEntity e ? e.tip() : null;
        int branch = level.getBlockEntity(pos) instanceof SwitchStandBlockEntity e ? e.branch() : 0;
        if (tip == null || Points.route(sl, tip) < 0) {
            // a lever a player put up somewhere: it moves, and that is all
            level.setBlock(pos, state.cycle(THROWN), 3);
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6F, 0.6F);
            return InteractionResult.CONSUME;
        }
        if (occupied(sl, tip)) {
            player.displayClientMessage(Component.translatable("message.projectzero.points_locked"), true);
            level.playSound(null, pos, SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 0.7F, 0.6F);
            return InteractionResult.CONSUME;
        }
        boolean over = !state.getValue(THROWN);
        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.7F, over ? 0.6F : 0.5F);
        Points.throwTo(sl, tip, over ? branch : 0, true);
        player.displayClientMessage(Component.translatable(over ? "message.projectzero.points_branch" : "message.projectzero.points_straight"), true);
        return InteractionResult.CONSUME;
    }

    /** A train stands or runs over the points. */
    private static boolean occupied(ServerLevel level, BlockPos tip) {
        return com.projectzero.transport.TrainService.trainAt(level, new AABB(tip).inflate(9, 3, 9));
    }
}
