package com.projectzero.reach;

import com.projectzero.transport.Takeover;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A part of the plane that can be used while it flies: the yoke in the cockpit and the hatch in the cabin wall. */
public class PlanePartBlock extends HorizontalDirectionalBlock {
    private static final com.mojang.serialization.MapCodec<PlanePartBlock> CODEC = simpleCodec(PlanePartBlock::new);

    public PlanePartBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(FACING, net.minecraft.core.Direction.WEST));
    }

    @Override protected com.mojang.serialization.MapCodec<PlanePartBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return this == ReachBlocks.FLIGHT_YOKE.get() ? box(0, 0, 0, 16, 14, 16) : box(0, 0, 0, 16, 16, 16);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) {
            if (this == ReachBlocks.CABIN_HATCH.get()) Takeover.onHatch(p, pos);
            else Takeover.onYoke(p, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
