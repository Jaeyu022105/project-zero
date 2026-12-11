package com.projectzero.guilds;

import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;

/**
 * Guild Hall Charter item bought at the Association receptionist once a guild is founded (§23d).
 * Marks a chunk-sized guild hall claim (outside Frontier Towns and other claims) and grants a Guild Chest.
 * TODO(claude-art): dedicated 16x16 Guild Hall Charter parchment texture and item model.
 */
public class GuildHallCharterItem extends Item {
    public GuildHallCharterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel() instanceof ServerLevel level) || !(ctx.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide());
        }
        String err = GuildService.charterGuildHall(player, level, ctx.getClickedPos());
        if (err != null) {
            SystemNotices.system(player, NoticeType.WARNING, Component.literal("GUILD HALL"),
                    Component.literal(err).withStyle(ChatFormatting.WHITE), null);
            return InteractionResult.FAIL;
        }
        if (!player.getAbilities().instabuild) {
            ctx.getItemInHand().shrink(1);
        }
        level.playSound(null, ctx.getClickedPos(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT,
                SoundSource.PLAYERS, 1.0F, 1.0F);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Right-click ground outside towns to charter your Guild Hall.")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Marks a 1-chunk hall claim and grants a Guild Chest.")
                .withStyle(ChatFormatting.AQUA));
    }
}
