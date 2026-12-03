package com.projectzero.association;

import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenAssociationPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class AssociationDeskBlock extends Block {
    public AssociationDeskBlock(Properties p) { super(p); }
    @Override public InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) ModNetwork.sendToPlayer(sp,new OpenAssociationPacket(pos));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
