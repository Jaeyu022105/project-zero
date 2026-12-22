package com.projectzero.city.transit;

import com.projectzero.city.FacingPropBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Call button beside an elevator's doors, with a small screen that shows which floor the car is on. */
public class ElevatorPanelBlock extends FacingPropBlock implements EntityBlock {
    public ElevatorPanelBlock(Properties props) {
        super(props, new double[][]{{4, 2, 14.5, 12, 16, 16}});
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ElevatorPanelBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return press(level, pos);
    }

    static InteractionResult press(Level level, BlockPos pos) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ElevatorBlockEntity car = ElevatorBlockEntity.near(level, pos);
        if (car == null || !car.callAt(pos.getY())) return InteractionResult.PASS;
        level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.4F, 1.5F);
        return InteractionResult.SUCCESS;
    }
}
