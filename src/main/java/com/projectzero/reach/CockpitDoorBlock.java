package com.projectzero.reach;

import com.projectzero.transport.Takeover;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.phys.BlockHitResult;

/** The door between the cabin and the cockpit. No hand opens it and no redstone does; the flight decides. */
public class CockpitDoorBlock extends DoorBlock {
    public CockpitDoorBlock(Properties p) { super(BlockSetType.IRON, p); }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) Takeover.onDoor(p, pos);
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override protected void neighborChanged(BlockState s, Level l, BlockPos p, net.minecraft.world.level.block.Block b, BlockPos from, boolean moved) {}
}
