package com.projectzero.guilds;

import com.mojang.serialization.MapCodec;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Shared Guild Chest block (§23d). Opens the guild's permission-checked shared vault, whose rows
 * grow as the guild unlocks storage perks.
 * TODO(claude-art): custom Guild Chest block texture and model.
 */
public class GuildChestBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<GuildChestBlock> CODEC = simpleCodec(GuildChestBlock::new);

    public GuildChestBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GuildChestBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && placer instanceof ServerPlayer sp
                && level.getBlockEntity(pos) instanceof GuildChestBlockEntity be) {
            GuildData guild = GuildService.guildOf(sp);
            if (guild != null) {
                be.setGuildId(guild.id());
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp) || sp.getServer() == null) return InteractionResult.PASS;
        if (com.projectzero.gates.red.RedGateService.isTrapped(sp)) {
            SystemNotices.system(sp, NoticeType.WARNING, Component.literal("RED GATE SEALED"),
                    Component.literal("The sealed red gate cuts off guild vault access.").withStyle(ChatFormatting.RED), null);
            return InteractionResult.CONSUME;
        }

        GuildData playerGuild = GuildService.guildOf(sp);
        if (playerGuild == null) {
            SystemNotices.system(sp, NoticeType.WARNING, Component.literal("GUILD CHEST"),
                    Component.literal("You must belong to a guild to open a Guild Chest.").withStyle(ChatFormatting.WHITE), null);
            return InteractionResult.CONSUME;
        }
        if (level.getBlockEntity(pos) instanceof GuildChestBlockEntity be) {
            if (be.guildId() == null) {
                be.setGuildId(playerGuild.id());
            } else if (!be.guildId().equals(playerGuild.id())) {
                SystemNotices.system(sp, NoticeType.WARNING, Component.literal("GUILD CHEST"),
                        Component.literal("This Guild Chest belongs to another guild.").withStyle(ChatFormatting.WHITE), null);
                return InteractionResult.CONSUME;
            }
        }
        if (!playerGuild.hasPermission(sp.getUUID(), GuildPermission.USE_BANK)) {
            SystemNotices.system(sp, NoticeType.WARNING, Component.literal("GUILD CHEST"),
                    Component.literal("Your guild rank does not have permission to access the Guild Chest.")
                            .withStyle(ChatFormatting.WHITE), null);
            return InteractionResult.CONSUME;
        }

        int rows = playerGuild.unlockedVaultRows();
        GuildSavedData saved = GuildSavedData.get(sp.getServer());
        GuildChestMenu.GuildVaultContainer container = new GuildChestMenu.GuildVaultContainer(playerGuild, saved, rows);
        sp.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new GuildChestMenu(id, inv, container, rows),
                Component.literal("[" + playerGuild.tag() + "] Guild Vault")
        ), buf -> buf.writeVarInt(rows));
        level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.7F, 0.95F);
        return InteractionResult.CONSUME;
    }
}
