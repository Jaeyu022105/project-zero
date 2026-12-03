package com.projectzero.association.building;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Creative/op charter item that places a Hunter Association Frontier Office on flat ground
 * (DESIGN-DOCUMENT.md §16c). First right-click confirms footprint; second click within 10s builds.
 * Art: tools/textures/association_board.py (rolled charter with ribbon and seal).
 */
public class AssociationCharterItem extends Item {
    private static final int CONFIRM_WINDOW_TICKS = 200;

    private record PendingBuild(BlockPos anchor, Direction facing, long expiresAt) {}

    private static final Map<UUID, PendingBuild> PENDING = new ConcurrentHashMap<>();

    public AssociationCharterItem(Properties properties) {
        super(properties);
    }

    public static void clearPending() {
        PENDING.clear();
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        if (!(ctx.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.PASS;
        }

        BlockPos anchor = ctx.getClickedPos();
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        AssociationTier tier = AssociationTier.FRONTIER_OFFICE;
        long now = serverLevel.getGameTime();

        String blocked = AssociationBuilder.checkFootprint(serverLevel, anchor, facing, tier);
        if (blocked != null) {
            player.sendSystemMessage(Component.literal("[Association] Cannot build here: " + blocked)
                    .withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }

        PendingBuild prev = PENDING.get(player.getUUID());
        if (prev != null && now <= prev.expiresAt() && prev.anchor().equals(anchor) && prev.facing() == facing) {
            PENDING.remove(player.getUUID());
            AssociationBuilder.build(serverLevel, anchor, facing, tier);
            serverLevel.playSound(null, anchor, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 0.8F, 1.0F);
            player.sendSystemMessage(Component.literal("[Association] Built " + tier.displayName
                    + " (" + tier.width + "x" + tier.depth + ", facing " + facing.getName() + ").")
                    .withStyle(ChatFormatting.AQUA));
            if (!player.getAbilities().instabuild) {
                ctx.getItemInHand().shrink(1);
            }
            return InteractionResult.CONSUME;
        }

        PENDING.put(player.getUUID(), new PendingBuild(anchor.immutable(), facing, now + CONFIRM_WINDOW_TICKS));
        player.sendSystemMessage(Component.literal("[Association] Ready to build " + tier.displayName
                + " (" + tier.width + "x" + tier.depth + ", facing " + facing.getName()
                + "). Right-click the same spot again within 10s to confirm.")
                .withStyle(ChatFormatting.YELLOW));
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Places a Hunter Association Frontier Office (23x17).")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Right-click flat ground twice to confirm.")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
