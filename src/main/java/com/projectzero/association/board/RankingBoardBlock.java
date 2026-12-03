package com.projectzero.association.board;

import com.mojang.serialization.MapCodec;
import com.projectzero.association.AssociationRankingData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Wall-mounted Hunter Association Ranking Board displaying the top 10 hunters by level
 * (DESIGN-DOCUMENT.md §16c). TODO(claude-art): placeholder texture & model.
 */
public class RankingBoardBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<RankingBoardBlock> CODEC = simpleCodec(RankingBoardBlock::new);

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        SHAPES.put(Direction.NORTH, Block.box(0, 0, 14, 16, 16, 16));
        SHAPES.put(Direction.SOUTH, Block.box(0, 0, 0, 16, 16, 2));
        SHAPES.put(Direction.WEST, Block.box(14, 0, 0, 16, 16, 16));
        SHAPES.put(Direction.EAST, Block.box(0, 0, 0, 2, 16, 16));
    }

    public RankingBoardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public MapCodec<RankingBoardBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction clicked = ctx.getClickedFace();
        Direction facing = clicked.getAxis().isHorizontal() ? clicked : ctx.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES.getOrDefault(state.getValue(FACING), SHAPES.get(Direction.NORTH));
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide() || !(player instanceof ServerPlayer sp) || sp.getServer() == null) {
            return InteractionResult.SUCCESS;
        }
        AssociationRankingData.record(sp);
        List<AssociationRankingData.Entry> all = AssociationRankingData.get(sp.getServer()).sortedAll();
        sp.sendSystemMessage(Component.literal("══ HUNTER ASSOCIATION RANKINGS ══").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        int top = Math.min(10, all.size());
        int selfIndex = -1;
        for (int i = 0; i < all.size(); i++) {
            AssociationRankingData.Entry e = all.get(i);
            if (e.id().equals(sp.getUUID())) selfIndex = i;
            if (i < top) {
                boolean isSelf = e.id().equals(sp.getUUID());
                sp.sendSystemMessage(Component.literal((i + 1) + ". " + e.name() + " · Lv " + e.level() + " · " + e.rank())
                        .withStyle(isSelf ? ChatFormatting.GOLD : ChatFormatting.WHITE));
            }
        }
        if (selfIndex >= top) {
            AssociationRankingData.Entry self = all.get(selfIndex);
            sp.sendSystemMessage(Component.literal("...").withStyle(ChatFormatting.DARK_GRAY));
            sp.sendSystemMessage(Component.literal((selfIndex + 1) + ". " + self.name() + " · Lv " + self.level() + " · " + self.rank() + " (You)")
                    .withStyle(ChatFormatting.GOLD));
        }
        return InteractionResult.SUCCESS;
    }
}
