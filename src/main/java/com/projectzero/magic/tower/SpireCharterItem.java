package com.projectzero.magic.tower;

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
 * Creative/op charter that raises an Azure Spire (MAGIC-COMBAT-PLAN §10c), like the Association
 * charter: the clicked block becomes the trial courtyard's centre, the tower stands behind it. The
 * first click shows what will happen; a second click on the same spot within 10 s builds.
 */
public class SpireCharterItem extends Item {
    private record Pending(BlockPos anchor, Direction facing, long expires) {}

    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();

    public SpireCharterItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(ctx.getPlayer() instanceof ServerPlayer p)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos anchor = ctx.getClickedPos();
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        long now = sl.getGameTime();
        Pending prev = PENDING.get(p.getUUID());
        if (prev != null && now <= prev.expires() && prev.anchor().equals(anchor) && prev.facing() == facing) {
            PENDING.remove(p.getUUID());
            SpireBuilder.build(sl, anchor, facing);
            sl.playSound(null, anchor, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 0.8F, 1.0F);
            p.sendSystemMessage(Component.translatable("item.projectzero.spire_charter.built").withStyle(ChatFormatting.AQUA));
            if (!p.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
            return InteractionResult.CONSUME;
        }
        PENDING.put(p.getUUID(), new Pending(anchor.immutable(), facing, now + 200));
        p.sendSystemMessage(Component.translatable("item.projectzero.spire_charter.confirm").withStyle(ChatFormatting.YELLOW));
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.projectzero.spire_charter.desc").withStyle(ChatFormatting.GRAY));
    }

    public static void clearPending() {
        PENDING.clear();
    }
}
