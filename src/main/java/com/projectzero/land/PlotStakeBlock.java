package com.projectzero.land;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A surveyor's stake at the edge of a plot: a red ribbon for sale, a blue one for sold, and one with the sale board. */
public final class PlotStakeBlock extends Block {
    public static final BooleanProperty SOLD = BooleanProperty.create("sold");
    public static final BooleanProperty BOARD = BooleanProperty.create("board");
    private static final VoxelShape STAKE = Block.box(6, 0, 6, 10, 15, 10), SIGN = Block.box(1, 0, 6, 15, 16, 10);

    public PlotStakeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SOLD, false).setValue(BOARD, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(SOLD, BOARD); }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(BOARD) ? SIGN : STAKE;
    }

    /** Reads out whose plot it marks and what it costs. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            Plot p = LandData.get(sl).plotAt(pos);
            if (p != null) {
                sp.displayClientMessage(LandEvents.describe(p), true);
                LandService.show(sp, p);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
