package com.projectzero.association.board;

import com.mojang.serialization.MapCodec;
import com.projectzero.association.AssociationRankingData;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenRankingPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Wall-mounted Hunter Association Ranking Board displaying the top 10 hunters by level
 * (DESIGN-DOCUMENT.md §16c). Art: tools/textures/association_board.py.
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
        int top = Math.min(OpenRankingPacket.MAX_ROWS, all.size());
        List<OpenRankingPacket.Row> rows = new ArrayList<>(top);
        int selfIndex = -1;
        for (int i = 0; i < all.size(); i++) {
            AssociationRankingData.Entry e = all.get(i);
            boolean isSelf = e.id().equals(sp.getUUID());
            if (isSelf) selfIndex = i;
            if (i < top) rows.add(row(i, e, isSelf));
        }
        OpenRankingPacket.Row self = selfIndex >= top ? row(selfIndex, all.get(selfIndex), true) : null;

        // Guild rankings tab (§23d): top guilds by clears, highest gate rank cleared, and level.
        var guildSaved = com.projectzero.guilds.GuildSavedData.get(sp.getServer());
        var myGuild = guildSaved.byPlayer(sp.getUUID());
        var allGuilds = guildSaved.sortedForRanking();
        int gTop = Math.min(OpenRankingPacket.MAX_ROWS, allGuilds.size());
        List<OpenRankingPacket.GuildRow> guildRows = new ArrayList<>(gTop);
        for (int i = 0; i < gTop; i++) {
            var g = allGuilds.get(i);
            boolean yours = myGuild != null && myGuild.id().equals(g.id());
            guildRows.add(new OpenRankingPacket.GuildRow(
                    i + 1, g.name(), g.tag(), g.level(), g.gatesCleared(),
                    g.highestGateRank() == null ? "-" : g.highestGateRank().name(), yours));
        }

        ModNetwork.sendToPlayer(sp, new OpenRankingPacket(
                rows, self != null ? selfIndex + 1 : 0, self, all.size(), guildRows, allGuilds.size()));
        return InteractionResult.SUCCESS;
    }

    private static OpenRankingPacket.Row row(int index, AssociationRankingData.Entry e, boolean you) {
        return new OpenRankingPacket.Row(index + 1, e.name(), e.level(), e.rank(), you);
    }
}
