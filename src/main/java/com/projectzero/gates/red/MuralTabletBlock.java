package com.projectzero.gates.red;

import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Carved Aurelline mural tablet placed across the ruins of The Drowned Colonnade (§9).
 * Right-clicking shows one line of the Aurelline's fall (6 placeholder lang keys marked {@code TODO(claude-text)}).
 * TODO(claude-art): carved pale-marble tablet texture and 3D relief model.
 */
public class MuralTabletBlock extends Block {
    public static final int MURAL_COUNT = 24;
    public static final IntegerProperty INDEX = IntegerProperty.create("index", 0, MURAL_COUNT - 1);

    public MuralTabletBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(INDEX, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(INDEX);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer sp) {
            int idx = state.getValue(INDEX);
            Component header = Component.literal("AURELLINE MURAL " + (idx + 1) + " / " + MURAL_COUNT)
                    .withStyle(ChatFormatting.AQUA);
            Component line = Component.translatable("lore.projectzero.aurelline.mural_" + idx)
                    .withStyle(ChatFormatting.WHITE);
            SystemNotices.system(sp, NoticeType.QUEST, header, line, line);
            level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.BLOCKS, 0.8F, 0.85F);
        }
        return InteractionResult.CONSUME;
    }
}
