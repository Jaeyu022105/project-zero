package com.projectzero.shrine.guardian;

import com.mojang.serialization.MapCodec;
import com.projectzero.shrine.ShrineContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** The stone a hidden guardian rests on. It faces the way people come from, so that the White Causeway knows its own length. */
public class GuardianHeartBlock extends BaseEntityBlock {
    public static final MapCodec<GuardianHeartBlock> CODEC = simpleCodec(GuardianHeartBlock::new);
    public static final EnumProperty<GuardianKind> GUARDIAN = EnumProperty.create("guardian", GuardianKind.class);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public GuardianHeartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(GUARDIAN, GuardianKind.MOSS_SHELL_SLEEPER).setValue(FACING, Direction.NORTH));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(GUARDIAN, FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()); }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return rotate(s, m.getRotation(s.getValue(FACING))); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isCreative() && player.isSecondaryUseActive()) level.setBlockAndUpdate(pos, state.cycle(GUARDIAN));
        else if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof GuardianHeartBlockEntity heart) heart.touched(sp);
        return InteractionResult.CONSUME;
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new GuardianHeartBlockEntity(pos, state); }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ShrineContent.GUARDIAN_HEART_ENTITY.get(), GuardianHeartBlockEntity::tick);
    }
}
